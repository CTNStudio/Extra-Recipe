"""Extra Recipe CurseForge 自动上传脚本（仅上传 All Loader jar）。

扫描 output/ 下的 [All Loader]*.jar 构建产物，解析版本信息并通过 CurseForge
Upload API 为每个产物创建文件版本（file）上传。

与 upload_modrinth.py 的差异：
  - CurseForge 的 gameVersions 需要「数字版本 ID」（不是字符串如 "1.21.1"），
    因此内置 loader 版本类型 ID 兜底，并在首次运行时用 CF_API_TOKEN 在线拉取
    MC 版本 ID 映射缓存到 cf_versions_cache.json。
  - 上传接口为 multipart/form-data，字段为 `metadata`(JSON 字符串) + `file`。
  - 认证使用 X-Api-Token 请求头（环境变量 CF_API_TOKEN 或 --token）。
  - 上传走 CurseForge **Studio/作者专属 API**（基址 https://studio.curseforge.com/api），
    与公开 Game API 不同基址；可用 --api-base 覆盖。
  - 去重依据文件名：CurseForge 不允许同项目重复上传同名文件，查询已有文件列表跳过。
  - 仅上传 All Loader jar（CurseForge 数据包生态较弱，datapack 不上传）。

全程仅依赖 Python 标准库，与 packed.py / upload_modrinth.py 风格一致。
"""

from __future__ import annotations

import argparse
from argparse import ArgumentParser
from dataclasses import dataclass
from datetime import datetime
import json
import os
import re
from re import Match
import secrets
import sys
import time
from pathlib import Path
from typing import Any, TypeAlias
import urllib.error
import urllib.request

# 动态 JSON 数据形状的类型别名。
JsonValue: TypeAlias = Any
JsonObject: TypeAlias = dict[str, Any]
JsonList: TypeAlias = list[Any]

PROJECT_DIR: Path = Path(__file__).parent.resolve()
DEFAULT_OUTPUT_DIR: Path = PROJECT_DIR / "output"
CHANGELOG_FILE: Path = PROJECT_DIR / "CHANGELOG.md"
VERSIONS_CACHE: Path = PROJECT_DIR / "cf_versions_cache.json"

# CurseForge 上传文件走的是 Studio/作者专属 API（与公开 Game API 不同基址），
# 端点在 https://studio.curseforge.com/api 而非 minecraft.curseforge.com/api。
# 若您的账号/区域使用不同基址，可用 --api-base 覆盖。
API_BASE: str = "https://studio.curseforge.com/api"
TOKEN_ENV: str = "CF_API_TOKEN"
PROJECT_ID_ENV: str = "PROJECT_ID"
USER_AGENT: str = "CTNStudio/Extra-Recipe/1.0 (https://github.com/CTNStudio/Extra-Recipe)"
REQUEST_TIMEOUT: int = 60
MAX_RETRIES: int = 3

# pack_format 前缀 -> Modrinth/人类可读的 MC 版本字符串（与 upload_modrinth.py 保持一致，
# 仅用于 changelog 选取与展示；实际传给 CurseForge 的是下方映射出的数字 ID）。
GAME_VERSIONS_MAP: dict[str, tuple[str, ...]] = {
    "4": ("1.13", "1.13.1", "1.13.2", "1.14", "1.14.1", "1.14.2", "1.14.3", "1.14.4"),
    "5": ("1.15", "1.15.1", "1.15.2", "1.16", "1.16.1"),
    "6": ("1.16.2", "1.16.3", "1.16.4", "1.16.5"),
    "7": ("1.17", "1.17.1"),
    "8": ("1.18", "1.18.1"),
    "9": ("1.18.2",),
    "10": ("1.19", "1.19.1", "1.19.2", "1.19.3"),
    "12": ("1.19.4",),
    "15": ("1.20", "1.20.1"),
    "18": ("1.20.2",),
    "26": ("1.20.3", "1.20.4"),
    "41": ("1.20.5", "1.20.6"),
    "48": ("1.21", "1.21.1"),
    "57": ("1.21.2", "1.21.3"),
    "61": ("1.21.4",),
    "71": ("1.21.5",),
    "80": ("1.21.6",),
    "81": ("1.21.7", "1.21.8"),
    "88.0": ("1.21.9", "1.21.10"),
    "94.1": ("1.21.11",),
    "101.1": ("26.1", "26.1.1", "26.1.2"),
    "107.1": ("26.2",),
}

# 前缀按长度降序排列，保证最长匹配优先（如 101.1 不会被误判为 10）。
PREFIXES_BY_LENGTH: tuple[str, ...] = tuple[str, ...](sorted(GAME_VERSIONS_MAP, key=len, reverse=True))

JAR_LOADERS: tuple[str, ...] = ("fabric", "forge", "neoforge", "quilt")

# CurseForge 各 loader 的「版本类型」数字 ID（长期稳定，作为离线兜底）。
# 来源：CurseForge Game Version Types API 中 Minecraft mod 常用的 loader 类别。
LOADER_VERSION_TYPE_IDS: dict[str, int] = {
    "fabric": 7499,
    "forge": 7498,
    "neoforge": 8831,
    "quilt": 7586,
}

# 模组版本号约定为纯数字点分形式（语义化版本，不含连字符）。
_VERSION_PATTERN: re.Pattern[str] = re.compile(r"^\d+(?:\.\d+)+$")
_HEADING_PATTERN: re.Pattern[str] = re.compile(r"^## ", flags=re.MULTILINE)


class CurseForgeError(Exception):
    """CurseForge API 请求失败（含 HTTP 状态码与错误信息）。"""

    def __init__(self, status: int, message: str) -> None:
        self.status: int = status
        self.message: str = message
        super().__init__(f"HTTP {status}: {message}")


class Logger:
    """控制台日志（Windows GBK 终端安全，emoji 编码失败时 ASCII 兜底）。"""

    def _emit(self, message: str) -> None:
        try:
            print(message)
        except UnicodeEncodeError:
            print(message.encode(encoding="ascii", errors="replace").decode(encoding="ascii"))

    def info(self, message: str) -> None:
        self._emit(message)

    def success(self, message: str) -> None:
        self._emit(message=f"[OK] {message}")

    def warning(self, message: str) -> None:
        self._emit(message=f"[WARN] {message}")

    def error(self, message: str) -> None:
        self._emit(message=f"[ERR] {message}")

    def skip(self, message: str) -> None:
        self._emit(message=f"[SKIP] {message}")


@dataclass(frozen=True)
class Artifact:
    """一个待上传的 All Loader jar 产物及其 CurseForge 文件元数据。"""

    path: Path
    mod_ver: str             # 模组版本号，如 "4.0.5"
    prefix: str              # pack_format 前缀，如 "107.1"
    file_name: str           # 产物文件名，用作 CurseForge 文件去重键
    display_name: str        # CurseForge 显示名
    mc_versions: tuple[str, ...]  # 来自 GAME_VERSIONS_MAP[prefix]


# --------------------------------------------------------------------------- #
# 产物发现（仅 jar）
# --------------------------------------------------------------------------- #
def _parse_filename(filename: str) -> tuple[str, str] | None:
    """解析 [All Loader]Extra Recipe-{mod_ver}-{prefix}.jar，返回 (mod_ver, prefix)。"""
    marker: str = "[All Loader]Extra Recipe-"
    suffix: str = ".jar"
    if not (filename.startswith(marker) and filename.endswith(suffix)):
        return None
    rest: str = filename[len(marker):-len(suffix)]
    for prefix in PREFIXES_BY_LENGTH:
        if not rest.endswith(f"-{prefix}"):
            continue
        mod_ver: str = rest[: -(len(prefix) + 1)]
        if _VERSION_PATTERN.fullmatch(string=mod_ver):
            return mod_ver, prefix
    return None


def discover_artifacts(output_dir: Path, log: Logger) -> list[Artifact]:
    """扫描输出目录，解析 jar 文件名并组装 Artifact；非法文件跳过并警告。"""
    artifacts: list[Artifact] = []
    for filepath in sorted(output_dir.glob(pattern="*")):
        if not filepath.is_file() or filepath.suffix != ".jar":
            continue
        parsed: tuple[str, str] | None = _parse_filename(filename=filepath.name)
        if parsed is None:
            log.skip(message=f"无法解析文件名，跳过: {filepath.name}")
            continue
        mod_ver, prefix = parsed
        artifacts.append(
            Artifact(
                path=filepath,
                mod_ver=mod_ver,
                prefix=prefix,
                file_name=filepath.name,
                display_name=f"All Loader {mod_ver}-{prefix}",
                mc_versions=GAME_VERSIONS_MAP[prefix],
            )
        )
    return artifacts


# --------------------------------------------------------------------------- #
# changelog 提取（同 Modrinth 脚本逻辑）
# --------------------------------------------------------------------------- #
def extract_changelog(mod_ver: str) -> str:
    """从 CHANGELOG.md 提取 `## v{mod_ver}` 段落；未找到返回空字符串。"""
    if not CHANGELOG_FILE.exists():
        return ""
    text: str = CHANGELOG_FILE.read_text(encoding="utf-8")
    match: Match[str] | None = re.search(
        pattern=rf"^## v{re.escape(pattern=mod_ver)}\s*$", string=text, flags=re.MULTILINE
    )
    if match is None:
        return ""
    next_heading: Match[str] | None = _HEADING_PATTERN.search(string=text, pos=match.end())
    end: int = next_heading.start() if next_heading is not None else len(text)
    return text[match.end():end].strip()


_changelog_cache: dict[str, str] = {}


def changelog_for(mod_ver: str) -> str:
    if mod_ver not in _changelog_cache:
        _changelog_cache[mod_ver] = extract_changelog(mod_ver=mod_ver)
    return _changelog_cache[mod_ver]


# --------------------------------------------------------------------------- #
# 版本 ID 映射（CurseForge 需要数字 ID）
# --------------------------------------------------------------------------- #
def load_mc_version_ids(log: Logger, token: str | None) -> dict[str, int]:
    """获取 MC 版本字符串 -> CurseForge 数字 ID 的映射。

    优先读取本地缓存 cf_versions_cache.json；缓存缺失且提供了 token 时，
    在线调用 GET /api/game/versions 拉取并缓存；否则返回空字典（调用方需提示）。
    """
    if VERSIONS_CACHE.exists():
        try:
            cached: JsonValue = json.loads(VERSIONS_CACHE.read_text(encoding="utf-8"))
            if isinstance(cached, dict) and cached:
                log.info(message=f"   已加载本地缓存版本映射 ({len(cached)} 个 MC 版本)")
                return {str(k): int(v) for k, v in cached.items()}
        except (ValueError, OSError):
            log.warning(message="   版本缓存解析失败，将尝试在线拉取")

    if not token:
        log.warning(message="   未提供 CF_API_TOKEN，无法在线拉取 MC 版本 ID 映射")
        return {}

    log.info(message="   在线拉取 MC 版本 ID 映射 ...")
    try:
        _, body = _api_request(
            method="GET", url=f"{API_BASE}/game/versions", token=token, log=log
        )
        versions: JsonValue = json.loads(s=body.decode(encoding="utf-8"))
    except CurseForgeError as exc:
        log.error(message=f"   拉取版本列表失败: {exc}")
        return {}

    # 仅保留「Minecraft」游戏版本类型（gameVersionTypeID 对应主游戏版本），
    # 其余 loader / Java / 环境等版本类型不参与 MC 版本映射。
    mapping: dict[str, int] = {}
    for entry in versions if isinstance(versions, list) else []:
        if not isinstance(entry, dict):
            continue
        name: Any = entry.get("name")
        version_id: Any = entry.get("id")
        type_id: Any = entry.get("gameVersionTypeID")
        if not isinstance(name, str) or not isinstance(version_id, int):
            continue
        # 8944 为 CurseForge 中 "Minecraft" 主版本类型 ID。
        if type_id == 8944:
            mapping[name] = version_id

    if mapping:
        VERSIONS_CACHE.write_text(
            data=json.dumps(obj=mapping, ensure_ascii=False, indent=2),
            encoding="utf-8",
        )
        log.info(message=f"   已缓存 {len(mapping)} 个 MC 版本 ID 到 {VERSIONS_CACHE.name}")
    return mapping


def resolve_game_versions(
    artifact: Artifact, mc_ids: dict[str, int], log: Logger
) -> list[int] | None:
    """将产物的 MC 版本字符串 + 各 loader 解析为 CurseForge 数字版本 ID 列表。"""
    ids: list[int] = []
    missing: list[str] = []
    for ver in artifact.mc_versions:
        vid: int | None = mc_ids.get(ver)
        if vid is None:
            missing.append(ver)
        else:
            ids.append(vid)
    for loader in JAR_LOADERS:
        lid: int | None = LOADER_VERSION_TYPE_IDS.get(loader)
        if lid is not None:
            ids.append(lid)
    if missing:
        log.error(message=f"   缺失 MC 版本 ID 映射: {', '.join(missing)}（请运行 --refresh-versions）")
        return None
    return ids


# --------------------------------------------------------------------------- #
# 元数据组装
# --------------------------------------------------------------------------- #
def build_metadata(artifact: Artifact, game_versions: list[int], changelog: str, version_type: str) -> JsonObject:
    """组装 CurseForge upload-file 的 metadata JSON 字符串内容。"""
    return {
        "changelog": changelog,
        "changelogType": "markdown",
        "displayName": artifact.display_name,
        "releaseType": version_type,
        "gameVersions": game_versions,
        "isMarkedForManualRelease": False,
    }


# --------------------------------------------------------------------------- #
# API 客户端
# --------------------------------------------------------------------------- #
def _build_multipart(metadata: JsonObject, file_path: Path, boundary: str) -> bytes:
    """手工构造 multipart/form-data：metadata(JSON 字符串) + file(二进制)。"""
    metadata_bytes: bytes = json.dumps(obj=metadata, ensure_ascii=False).encode(encoding="utf-8")
    file_bytes: bytes = file_path.read_bytes()
    content_type: str = "application/java-archive"

    chunks: list[bytes] = [
        f"--{boundary}\r\n".encode(encoding="utf-8"),
        b'Content-Disposition: form-data; name="metadata"\r\n',
        b"Content-Type: application/json\r\n\r\n",
        metadata_bytes,
        b"\r\n",
        f"--{boundary}\r\n".encode(encoding="utf-8"),
        f'Content-Disposition: form-data; name="file"; filename="{file_path.name}"\r\n'.encode(encoding="utf-8"),
        f"Content-Type: {content_type}\r\n\r\n".encode(encoding="utf-8"),
        file_bytes,
        b"\r\n",
        f"--{boundary}--\r\n".encode(encoding="utf-8"),
    ]
    return b"".join(chunks)


def _parse_retry_after(value: str | None) -> float:
    if value is None:
        return 5.0
    try:
        return max(float(value), 1.0)
    except ValueError:
        return 5.0


def _parse_error_body(exc: urllib.error.HTTPError) -> str:
    try:
        body_text: str = exc.read().decode(encoding="utf-8", errors="replace")
        data: JsonValue = json.loads(s=body_text)
    except Exception:  # noqa: BLE001 - 仅影响错误提示可读性
        return f"HTTP {exc.code}: {exc.reason}"
    if isinstance(data, dict):
        msg: Any = data.get("error") or data.get("message") or data.get("description")
        if msg:
            return f"HTTP {exc.code}: {msg}"
    return f"HTTP {exc.code}: {exc.reason}"


def _api_request(
    method: str, url: str, token: str | None, log: Logger,
    body: bytes | None = None, headers: dict[str, str] | None = None,
) -> tuple[int, bytes]:
    """发送请求并返回 (status, body)；429 按 Retry-After 重试。"""
    request_headers: dict[str, str] = {"User-Agent": USER_AGENT}
    if token:
        request_headers["X-Api-Token"] = token
    if headers:
        request_headers.update(headers)
    retries: int = 0
    while True:
        req: urllib.request.Request = urllib.request.Request(
            url=url, data=body, headers=request_headers, method=method
        )
        try:
            with urllib.request.urlopen(url=req, timeout=REQUEST_TIMEOUT) as resp:
                return resp.status, resp.read()
        except urllib.error.HTTPError as exc:
            if exc.code == 429 and retries < MAX_RETRIES:
                retries += 1
                wait: float = _parse_retry_after(value=exc.headers.get("Retry-After"))
                log.warning(message=f"触发限流 (HTTP 429)，{wait:.0f} 秒后重试 ({retries}/{MAX_RETRIES})")
                time.sleep(wait)
                continue
            raise CurseForgeError(status=exc.code, message=_parse_error_body(exc)) from exc
        except urllib.error.URLError as exc:
            raise CurseForgeError(status=0, message=f"NetworkError: {exc.reason}") from exc


class CurseForgeClient:
    """CurseForge Upload API 客户端（纯标准库）。"""

    def __init__(self, token: str | None, project_id: str, log: Logger) -> None:
        self._token: str | None = token
        self._project_id: str = project_id
        self._log: Logger = log

    def get_existing_file_names(self) -> set[str]:
        """查询项目已有文件列表，返回已上传的文件名集合（用于去重）。"""
        _, body = _api_request(
            method="GET",
            url=f"{API_BASE}/projects/{self._project_id}/files",
            token=self._token,
            log=self._log,
        )
        data: JsonValue = json.loads(s=body.decode(encoding="utf-8"))
        names: set[str] = set()
        if isinstance(data, list):
            for item in data:
                if isinstance(item, dict):
                    fn: Any = item.get("fileName")
                    if isinstance(fn, str):
                        names.add(fn)
        return names

    def upload_file(self, metadata: JsonObject, file_path: Path) -> JsonObject:
        """上传文件并创建 CurseForge 文件版本，返回服务端响应 JSON。"""
        boundary: str = secrets.token_hex(nbytes=16)
        body: bytes = _build_multipart(metadata=metadata, file_path=file_path, boundary=boundary)
        headers: dict[str, str] = {
            "Content-Type": f"multipart/form-data; boundary={boundary}",
        }
        _, resp_body = _api_request(
            method="POST",
            url=f"{API_BASE}/projects/{self._project_id}/upload-file",
            token=self._token,
            log=self._log,
            body=body,
            headers=headers,
        )
        response: JsonValue = json.loads(s=resp_body.decode(encoding="utf-8"))
        if not isinstance(response, dict):
            raise ValueError("CurseForge 上传接口返回了非对象数据")
        return response


# --------------------------------------------------------------------------- #
# 辅助
# --------------------------------------------------------------------------- #
def _prefix_sort_key(prefix: str) -> float:
    try:
        return float(prefix)
    except ValueError:
        return 0.0


def print_error_hint(log: Logger, exc: CurseForgeError) -> None:
    if exc.status == 401:
        log.error(message="   -> 认证失败: 请检查 CF_API_TOKEN 是否有效")
    elif exc.status == 403:
        log.error(message="   -> 权限不足: 请确认该账号对项目有上传权限")
    elif exc.status == 404:
        log.error(message="   -> 资源不存在: 请检查 --project-id 是否正确")
    elif exc.status == 422:
        log.error(message="   -> 请求校验失败: 请检查 gameVersions / releaseType 是否合法")
    elif exc.status == 0:
        log.error(message="   -> 网络错误: 请检查网络连接后重试")


# --------------------------------------------------------------------------- #
# 主流程
# --------------------------------------------------------------------------- #
def run(args: argparse.Namespace, token: str | None, log: Logger) -> int:
    output_dir: Path = args.output_dir
    if not output_dir.is_dir():
        log.error(message=f"输出目录不存在: {output_dir}")
        return 1

    log.info(message=f"扫描目录: {output_dir}")
    artifacts: list[Artifact] = discover_artifacts(output_dir=output_dir, log=log)
    if not artifacts:
        log.error(message="未发现可上传的 jar 产物，请先运行 packed.py 打包")
        return 1

    # 同一 (mod_ver, prefix) 只保留一个 jar（防御性去重）。
    unique: dict[tuple[str, str], Artifact] = {}
    for artifact in artifacts:
        key: tuple[str, str] = (artifact.mod_ver, artifact.prefix)
        if key in unique:
            log.skip(message=f"重复产物 {artifact.path.name}，仅保留 {unique[key].path.name}")
            continue
        unique[key] = artifact
    artifacts = sorted(unique.values(), key=lambda a: _prefix_sort_key(a.prefix))

    # 解析 MC 版本 ID 映射（缓存优先，否则在线拉取）。
    log.info(message="")
    log.info(message="解析 CurseForge 版本 ID 映射 ...")
    mc_ids: dict[str, int] = load_mc_version_ids(log=log, token=token)

    client: CurseForgeClient = CurseForgeClient(token=token, project_id=args.project_id, log=log)

    # 查询已有文件用于去重（需 token；dry-run 时若没有 token 则跳过去重）。
    existing_names: set[str] = set()
    if token:
        log.info(message="")
        log.info(message="查询 CurseForge 已有文件 ...")
        try:
            existing_names = client.get_existing_file_names()
            log.info(message=f"   已获取 {len(existing_names)} 个已有文件")
        except CurseForgeError as exc:
            log.error(message=f"查询已有文件失败: {exc}")
            print_error_hint(log=log, exc=exc)
            if exc.status in (401, 403):
                return 1
    else:
        log.warning(message="未提供 token，跳过已有文件去重（dry-run 无需 token）")

    success_count: int = 0
    skipped_count: int = 0
    failed_count: int = 0
    total: int = len(artifacts)

    for idx, artifact in enumerate[Artifact](artifacts, start=1):
        log.info(message="")
        log.info(message=f"[{idx}/{total}] {artifact.path.name}")
        log.info(message=f"   display_name: {artifact.display_name}")
        log.info(message=f"   mc_versions: {', '.join(artifact.mc_versions)}")

        game_versions: list[int] | None = resolve_game_versions(
            artifact=artifact, mc_ids=mc_ids, log=log
        )
        if game_versions is None:
            failed_count += 1
            continue
        log.info(message=f"   gameVersions(IDs): {game_versions}")

        if artifact.file_name in existing_names:
            log.skip(message=f"文件 '{artifact.file_name}' 已存在于 CurseForge，跳过")
            skipped_count += 1
            continue

        if args.dry_run:
            log.info(message="   [dry-run] 该文件将上传（未发送请求）")
            success_count += 1
            continue

        if token is None:
            log.error(message="   未提供 CF_API_TOKEN，无法上传（dry-run 除外）")
            failed_count += 1
            continue

        changelog: str = changelog_for(mod_ver=artifact.mod_ver)
        metadata: JsonObject = build_metadata(
            artifact=artifact,
            game_versions=game_versions,
            changelog=changelog,
            version_type=args.version_type,
        )
        try:
            response: JsonObject = client.upload_file(metadata=metadata, file_path=artifact.path)
            file_id: Any = response.get("id") or (response.get("data") or {}).get("id")
            log.success(
                message=f"上传成功: {artifact.display_name}"
                + (f" (id: {file_id})" if file_id else "")
            )
            success_count += 1
        except CurseForgeError as exc:
            log.error(message=f"上传失败: {artifact.display_name}")
            log.error(message=f"   {exc}")
            print_error_hint(log=log, exc=exc)
            failed_count += 1

    log.info(message="")
    log.info(message="=" * 60)
    if args.dry_run:
        log.info(message="dry-run 预览完成（未发送任何上传请求）")
    else:
        log.info(message="上传任务完成！")
    log.info(message=f"   成功: {success_count}")
    log.info(message=f"   跳过: {skipped_count}")
    log.info(message=f"   失败: {failed_count}")
    log.info(message="=" * 60)
    return 1 if failed_count > 0 else 0


def build_parser() -> ArgumentParser:
    parser: ArgumentParser = argparse.ArgumentParser(
        description="Extra Recipe CurseForge 自动上传脚本 - 将 output/ 下的 All Loader jar 发布到 CurseForge",
        formatter_class=argparse.RawDescriptionHelpFormatter,
        epilog=(
            "示例用法:\n"
            "  python upload_curseforge.py --dry-run           预览将上传/跳过的内容\n"
            "  python upload_curseforge.py                    上传全部 jar（需 CF_API_TOKEN）\n"
            "  python upload_curseforge.py --refresh-versions 仅拉取并缓存 MC 版本 ID 映射\n"
            "  python upload_curseforge.py --project-id 12345 显式指定项目 ID\n"
        ),
    )
    _ = parser.add_argument(
        "--output-dir", "-d", type=Path, default=DEFAULT_OUTPUT_DIR,
        help=f"产物目录 (默认: {DEFAULT_OUTPUT_DIR})",
    )
    _ = parser.add_argument(
        "--project-id", type=str, default=None,
        help=f"CurseForge 项目 ID（默认读取环境变量 {PROJECT_ID_ENV}）",
    )
    _ = parser.add_argument(
        "--version-type", choices=["release", "beta", "alpha"], default="release",
        help="发布类型 (默认: release)",
    )
    _ = parser.add_argument(
        "--dry-run", action="store_true",
        help="预览模式：查询已有文件但不上传",
    )
    _ = parser.add_argument(
        "--refresh-versions", action="store_true",
        help="仅拉取并缓存 MC 版本 ID 映射到本地，然后退出",
    )
    _ = parser.add_argument(
        "--token", type=str, default=None,
        help=f"CurseForge API Token（默认读取环境变量 {TOKEN_ENV}，建议使用环境变量）",
    )
    _ = parser.add_argument(
        "--api-base", type=str, default=None,
        help=f"CurseForge Studio API 基址（默认: {API_BASE}，上传走 Studio API 而非公开 Game API）",
    )
    _ = parser.add_argument(
        "--check-token", action="store_true",
        help="仅验证 token 是否有效且项目归属当前账号，然后退出",
    )
    return parser


def check_token(project_id: str, token: str | None, log: Logger) -> int:
    """用 Studio API 查询项目信息，验证 token 有效且项目归当前账号。

    返回 0 表示通过；非 0 表示失败。
    """
    if not token:
        log.error(message=f"未提供 token！请设置环境变量 {TOKEN_ENV} 或使用 --token")
        return 1
    log.info(message=f"验证 token（Studio API: {API_BASE}）...")
    try:
        status, body = _api_request(
            method="GET",
            url=f"{API_BASE}/projects/{project_id}",
            token=token,
            log=log,
        )
    except CurseForgeError as exc:
        log.error(message=f"验证失败: {exc}")
        print_error_hint(log=log, exc=exc)
        if exc.status == 403 and "Just a moment" in str(exc.message):
            log.error(message="   -> 被 Cloudflare 盾拦截，并非 token/权限问题；请更换网络或联系 CF 支持")
        return 1
    data: JsonValue = json.loads(s=body.decode(encoding="utf-8"))
    name: Any = data.get("name") if isinstance(data, dict) else None
    log.success(message=f"token 有效，项目归属确认: {name!r} (id={project_id})")
    return 0


def main() -> None:
    log: Logger = Logger()
    parser: ArgumentParser = build_parser()
    args: argparse.Namespace = parser.parse_args()

    # 允许通过 --api-base 覆盖 Studio API 基址。
    global API_BASE  # noqa: PLW0603 - 仅作为运行期配置入口
    if args.api_base:
        API_BASE = args.api_base

    token: str | None = args.token if args.token else os.environ.get(TOKEN_ENV)
    project_id: str = args.project_id or os.environ.get(PROJECT_ID_ENV, "")
    if not project_id:
        log.error(message=f"未提供 CurseForge 项目 ID！请设置环境变量 {PROJECT_ID_ENV} 或使用 --project-id")
        sys.exit(1)

    log.info(message="=" * 60)
    log.info(message="Extra Recipe CurseForge 上传工具")
    log.info(message=f"  时间: {datetime.now().strftime(format='%Y-%m-%d %H:%M:%S')}")
    log.info(message=f"  模式: {'check-token 验证' if args.check_token else ('dry-run 预览' if args.dry_run else '实际上传')}")
    log.info(message=f"  项目: {project_id}")
    log.info(message=f"  API: {API_BASE}")
    log.info(message="=" * 60)

    # --check-token：验证 token 与项目归属后退出。
    if args.check_token:
        sys.exit(check_token(project_id=project_id, token=token, log=log))

    # --refresh-versions：拉取并缓存版本映射后退出。
    if args.refresh_versions:
        if not token:
            log.error(message=f"刷新版本映射需要 {TOKEN_ENV}（或 --token）")
            sys.exit(1)
        load_mc_version_ids(log=log, token=token)
        sys.exit(0)

    if not args.dry_run and token is None:
        log.error(message=f"未提供 CurseForge token！请设置环境变量 {TOKEN_ENV} 或使用 --token 传入")
        sys.exit(1)

    sys.exit(run(args=args, token=token, log=log))


if __name__ == "__main__":
    main()
