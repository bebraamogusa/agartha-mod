#!/usr/bin/env python3
"""Opt-in OpenGL GLSL reference validation for Agartha's Minecraft 26.1.2 shader pairs.

No game launch, Gradle invocation, network requests or installation. See SHADERS.md.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import posixpath
import re
import shutil
import subprocess
import sys
import tempfile
import zipfile
from dataclasses import dataclass
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
MC_VERSION = "26.1.2"
DEFAULT_MC_JAR = Path("build/moddev/artifacts/minecraft-patched-26.1.2.109-merged.jar")
NS_RE = re.compile(r"[a-z0-9._-]+")
PATH_RE = re.compile(r"[a-z0-9._/-]+")
IMPORT_RE = re.compile(r'^\s*#\s*moj_import\s*(?:"([^"\r\n]+)"|<([^>\r\n]+)>)\s*$')
VERSION_RE = re.compile(r"^\s*#\s*version\s+(\d+)(?:\s+(?:core|compatibility|es))?\s*$")
DEFINE_RE = re.compile(r"[A-Za-z_][A-Za-z0-9_]*(?:=[^\r\n]+)?")
ACTIVE_IMPORT_RE = re.compile(r"^\s*#\s*moj_import\b")
ACTIVE_VERSION_RE = re.compile(r"^\s*#\s*version\b")
STAGE_EXT = {"vert": ".vsh", "frag": ".fsh"}


class CheckError(Exception):
    pass


def sha(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def file_sha(path: Path) -> str:
    with path.open("rb") as f:
        return hashlib.file_digest(f, "sha256").hexdigest()


@dataclass(frozen=True)
class Asset:
    namespace: str
    path: str

    def __post_init__(self):
        if not NS_RE.fullmatch(self.namespace) or not PATH_RE.fullmatch(self.path):
            raise CheckError(f"invalid shader resource identifier {self.namespace}:{self.path}")
        if not self.path.startswith("shaders/") or any(p in {"", ".", ".."} for p in self.path.split("/")):
            raise CheckError(f"shader resource escapes or is not canonical: {self.namespace}:{self.path}")

    @property
    def member(self) -> str:
        return f"assets/{self.namespace}/{self.path}"

    def __str__(self):
        return f"{self.namespace}:{self.path}"

    @staticmethod
    def stage(identifier: str, stage: str) -> Asset:
        namespace, path = split_id(identifier)
        if path.startswith("shaders/") or path.endswith((".vsh", ".fsh")):
            raise CheckError(f"pair takes Minecraft shader IDs without shaders/ or extension: {identifier}")
        return Asset(namespace, "shaders/" + path + STAGE_EXT[stage])


def split_id(value: str) -> tuple[str, str]:
    if ":" in value:
        namespace, path = value.split(":", 1)
    else:
        namespace, path = "minecraft", value
    return namespace, path


class Resources:
    """Pack priority: explicitly provided Agartha resources first, exact MC JAR second."""
    def __init__(self, mc: Path, mod: Path):
        self.mc_path = mc
        self.mod_path = mod
        self.mc = zipfile.ZipFile(mc)
        self.mod = zipfile.ZipFile(mod) if mod.is_file() else None
        try:
            actual = json.loads(self.mc.read("version.json"))
        except (KeyError, json.JSONDecodeError) as exc:
            self.close()
            raise CheckError(f"{mc}: cannot establish Minecraft version.json") from exc
        if actual.get("id") != MC_VERSION:
            self.close()
            raise CheckError(f"expected Minecraft {MC_VERSION}, got {actual.get('id')!r} in {mc}")
        if self.mod is None and not mod.is_dir():
            self.close()
            raise CheckError(f"mod resources directory missing: {mod}")

    def close(self):
        self.mc.close()
        if self.mod is not None:
            self.mod.close()

    def read(self, key: Asset) -> tuple[bytes, str]:
        member = key.member
        if self.mod is not None:
            try:
                return self.mod.read(member), f"{self.mod.filename}!/{member}"
            except KeyError:
                pass
        else:
            p = self.mod_path / member
            if p.is_file():
                if not p.resolve().is_relative_to(self.mod_path.resolve()):
                    raise CheckError(f"mod resource escapes its root: {member}")
                return p.read_bytes(), str(p)
        try:
            return self.mc.read(member), f"{self.mc_path.name}!/{member}"
        except KeyError as exc:
            raise CheckError(f"unresolved shader/import: {key} ({member})") from exc

    def custom_stages(self) -> set[Asset]:
        prefix = "assets/agartha/shaders/"
        if self.mod is not None:
            members = [x for x in self.mod.namelist() if x.startswith(prefix)]
        else:
            folder = self.mod_path / prefix
            members = [p.relative_to(self.mod_path).as_posix() for p in folder.rglob("*") if p.is_file()] if folder.exists() else []
        return {Asset("agartha", x.removeprefix("assets/agartha/")) for x in members if x.endswith((".vsh", ".fsh"))}


def mask_comments(source: str) -> str:
    """Replace comments with whitespace while preserving newlines and offsets.

    Preserve quotes in import directives; GLSL has no general string literals.
    """
    out = list(source)
    mode = "code"
    quote = ""
    i = 0
    while i < len(source):
        c = source[i]
        n = source[i + 1] if i + 1 < len(source) else ""
        if mode == "line":
            if c in "\r\n":
                mode = "code"
            else:
                out[i] = " "
        elif mode == "block":
            if c == "*" and n == "/":
                out[i:i+2] = "  "
                i += 1
                mode = "code"
            elif c not in "\r\n":
                out[i] = " "
        elif mode == "quoted":
            if c == "\\" and n:
                i += 1
            elif c == quote:
                mode = "code"
        elif c == "/" and n == "/":
            out[i:i+2] = "  "
            i += 1
            mode = "line"
        elif c == "/" and n == "*":
            out[i:i+2] = "  "
            i += 1
            mode = "block"
        elif c in "\"'":
            mode = "quoted"
            quote = c
        i += 1
    if mode == "block":
        raise CheckError("unterminated GLSL block comment")
    return "".join(out)


class MojangImports:
    """MC 26.1.2 ShaderManager/GlslPreprocessor-compatible resource resolution.

    Mirrors shader-local import deduplication, quoted relative paths rooted at the
    original shader resource directory (including nested relative paths), angle
    includes under the supplied/default namespace's shaders/include/, imported
    #version promotion and source-number #line restoration. This checker handles
    standalone directives, including comments. Nonstandard/malformed directives
    and cycles are errors rather than silently accepted; it is not Mojang's Java
    preprocessor nor a replacement for the real client's resource-pack stack.
    """
    def __init__(self, resources, root: Asset, defines: list[str]):
        self.resources = resources
        self.root = root
        self.root_parent = posixpath.dirname(root.path) + "/"
        self.defines = defines
        self.seen: set[Asset] = set()
        self.stack: list[Asset] = []
        self.dependencies: list[dict] = []
        self.versions: list[int] = []

    def resolve(self, value: str, relative: bool, context: str) -> tuple[Asset, str]:
        # GlslPreprocessor passes parentPath+path for both forms. Its ShaderManager
        # keeps root shader parent fixed; only nested relative includes accumulate paths.
        path = context + value
        if relative:
            canonical = posixpath.normpath(self.root_parent + path)
            key = Asset(self.root.namespace, canonical)
            new_context = posixpath.dirname(path)
            return key, (new_context + "/") if new_context else ""
        ns, name = split_id(path)
        key = Asset(ns, "shaders/include/" + name)
        return key, ""

    def expand(self) -> tuple[str, list[dict], int]:
        lines, source_id = self._expand(self.root, "", True)
        if source_id != 0:
            raise CheckError("internal source ID mismatch")
        if not self.versions:
            raise CheckError(f"missing active #version: {self.root}")
        max_version = max(self.versions)
        # Keep root #version and profile, promote only its numeric field.
        masks = mask_comments("".join(lines)).splitlines(keepends=True)
        version_indices = [i for i, line in enumerate(masks) if VERSION_RE.fullmatch(line.rstrip("\r\n"))]
        if len(version_indices) != 1:
            raise CheckError(f"expected one active expanded root #version, got {len(version_indices)}")
        i = version_indices[0]
        numeric = re.search(r"#\s*version\s+(\d+)", masks[i])
        if numeric is None:
            raise CheckError("cannot locate root #version number")
        start, end = numeric.span(1)
        lines[i] = lines[i][:start] + str(max_version) + lines[i][end:]
        if self.defines:
            defs = []
            for value in self.defines:
                if not DEFINE_RE.fullmatch(value):
                    raise CheckError(f"invalid --define {value!r}")
                name, sep, replacement = value.partition("=")
                defs.append(f"#define {name}{' ' + replacement if sep else ''}\n")
            lines[i+1:i+1] = defs + ["#line 1 0\n"]
        result = "".join(lines)
        for line in mask_comments(result).splitlines():
            if ACTIVE_IMPORT_RE.match(line):
                raise CheckError("unexpanded active #moj_import")
        return result, self.dependencies, max_version

    def _expand(self, key: Asset, context: str, root: bool) -> tuple[list[str], int]:
        if key in self.stack:
            raise CheckError("cyclic shader import: " + " -> ".join(map(str, self.stack + [key])))
        data, origin = self.resources.read(key)
        try:
            source = data.decode("utf-8-sig")
        except UnicodeDecodeError as exc:
            raise CheckError(f"GLSL is not UTF-8: {key}") from exc
        if "\0" in source:
            raise CheckError(f"NUL character in GLSL: {key}")
        source = source.replace("\r\n", "\n").replace("\r", "\n")
        if not source.endswith("\n"):
            source += "\n"
        source_id = len(self.dependencies)
        self.dependencies.append({"source_id": source_id, "id": str(key), "origin": origin, "sha256": sha(data)})
        self.stack.append(key)
        lines = source.splitlines(keepends=True)
        masks = mask_comments(source).splitlines(keepends=True)
        result = []
        active_versions = 0
        for line_no, (line, mask) in enumerate(zip(lines, masks), 1):
            m = VERSION_RE.fullmatch(mask.rstrip("\r\n"))
            if m:
                active_versions += 1
                self.versions.append(int(m.group(1)))
                if not root:
                    result.append("\n")  # Imported #version cannot remain a real directive.
                else:
                    result.append(line)
                continue
            if ACTIVE_VERSION_RE.match(mask):
                raise CheckError(f"malformed #version in {key}:{line_no}")
            m = IMPORT_RE.fullmatch(mask.rstrip("\r\n"))
            if m:
                value = m.group(1) if m.group(1) is not None else m.group(2)
                child, next_context = self.resolve(value, m.group(1) is not None, context)
                if child in self.stack:
                    raise CheckError("cyclic shader import: " + " -> ".join(map(str, self.stack + [child])))
                if child in self.seen:
                    result.append("\n")
                else:
                    self.seen.add(child)
                    expanded, child_id = self._expand(child, next_context, False)
                    result.append(f"#line 0 {child_id}\n")
                    result.extend(expanded)
                    # Restore the parent physical line after this consumed directive.
                    result.append(f"#line {line_no+1} {source_id}\n")
                continue
            if ACTIVE_IMPORT_RE.match(mask):
                raise CheckError(f"unsupported/malformed #moj_import in {key}:{line_no}")
            if re.match(r"^\s*#\s*include\b", mask):
                raise CheckError(f"ordinary #include not handled by Minecraft shader resource loader: {key}:{line_no}")
            result.append(line)
        self.stack.pop()
        if (root and active_versions != 1) or active_versions > 1:
            raise CheckError(f"unexpected #version count {active_versions} in {key}")
        return result, source_id


def self_test() -> None:
    class Fake:
        def __init__(self, source):
            self.source = source

        def read(self, asset):
            if asset.member not in self.source:
                raise CheckError(f"missing {asset}")
            return self.source[asset.member].encode(), asset.member

    root = Asset.stage("agartha:core/check", "frag")
    sources = {
        root.member: '#version 150\n// #moj_import <minecraft:absent.glsl>\n'
                     '#moj_import <minecraft:common.glsl>\n'
                     '#moj_import "parts/piece.glsl"\n'
                     '#moj_import <minecraft:common.glsl>\n'
                     'void main() {}\n',
        "assets/minecraft/shaders/include/common.glsl": "#version 330\nconst float testCommon=1.;\n",
        "assets/agartha/shaders/core/parts/piece.glsl": '#moj_import "nested.glsl"\nconst float testPiece=2.;\n',
        "assets/agartha/shaders/core/parts/nested.glsl": "#version 330\nconst float testNested=3.;\n",
    }
    text, deps, version = MojangImports(Fake(sources), root, ["AGARTHA_TEST=2"]).expand()
    assert version == 330 and text.startswith("#version 330\n#define AGARTHA_TEST 2\n")
    assert len(deps) == 4 and text.count("const float testCommon") == 1
    assert "const float testNested" in text and "// #moj_import <minecraft:absent.glsl>" in text
    assert "#line 0 1" in text and "#line 0 2" in text
    for extra in ('#moj_import <minecraft:missing.glsl>\n', '#moj_import "../../../outside.glsl"\n',
                  '#moj_import "check.fsh"\n', '#moj_import INVALID\n'):
        altered = dict(sources)
        altered[root.member] += extra
        try:
            MojangImports(Fake(altered), root, []).expand()
        except CheckError:
            pass
        else:
            raise AssertionError(f"expected fail-closed synthetic case {extra!r}")
    print("SHADERQA preprocessing self-tests PASS (comments, version promotion, dedup, nested relative, missing/cycle/escape/malformed)")


def run_command(args: list[str], cwd: Path, timeout: int = 45) -> dict:
    try:
        p = subprocess.run(args, cwd=cwd, shell=False, stdin=subprocess.DEVNULL,
                           stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                           encoding="utf-8", errors="replace", timeout=timeout)
    except (OSError, subprocess.TimeoutExpired) as exc:
        raise CheckError(f"validator command failed to execute: {exc}") from exc
    return {"argv": args, "returncode": p.returncode, "output": p.stdout}


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--root", type=Path, default=ROOT)
    ap.add_argument("--mc-jar", type=Path, help="exact Minecraft 26.1.2 resource-bearing merged/game JAR")
    source = ap.add_mutually_exclusive_group()
    source.add_argument("--mod-assets", type=Path, help="resource root containing assets/ (default src/main/resources)")
    source.add_argument("--mod-jar", type=Path, help="validate packaged release resources rather than source")
    ap.add_argument("--pair", nargs=2, metavar=("VERTEX_ID","FRAGMENT_ID"), action="append",
                    help="exact pipeline IDs, e.g. minecraft:core/position_tex_color agartha:core/aurora; repeat for each")
    ap.add_argument("--define", action="append", default=[], metavar="NAME[=VALUE]",
                    help="pipeline ShaderDefines, applied to all pairs in this invocation")
    ap.add_argument("--allow-partial", action="store_true", help="explicitly permit other untested mod shader stages")
    ap.add_argument("--validator", type=Path, help="path to verified glslang or glslangValidator executable (no auto-install)")
    ap.add_argument("--validator-sha256", help="required executable digest for a pinned workflow")
    ap.add_argument("--preprocess-only", action="store_true", help="only import resolution; NEVER report compile/link pass")
    ap.add_argument("--self-test", action="store_true", help="test preprocessor error controls; without pairs only run these")
    ap.add_argument("--out", type=Path, help="new report directory (existing paths rejected)")
    args=ap.parse_args()
    if args.self_test:
        self_test()
        if not args.pair:
            return 0
    if not args.pair:
        ap.error("at least one --pair is required (or --self-test alone)")
    root=args.root.resolve()
    mc=(args.mc_jar or (root/DEFAULT_MC_JAR)).resolve()
    mod=(args.mod_jar or args.mod_assets or (root/"src/main/resources")).resolve()
    out=(args.out or (root/"build/route-qa/shaders"/datetime.now(timezone.utc).strftime("%Y%m%dT%H%M%SZ"))).resolve()
    if out.exists():
        ap.error(f"output directory already exists: {out}")
    try:
        out.mkdir(parents=True, exist_ok=False)
    except OSError as exc:
        print(f"SHADERQA CONFIG ERROR: {exc}",file=sys.stderr)
        return 2
    report={"scope":"OpenGL GLSL reference syntax and stage interfaces (not GL driver or Minecraft runtime)",
            "minecraft_target":MC_VERSION,"mc_jar":str(mc),"mod_resources":str(mod),"defines":args.define,
            "pairs":[],"compile_requested":not args.preprocess_only,"coverage_complete":False}
    rc=2
    resources=None
    try:
        resources=Resources(mc,mod)
        report["mc_jar_sha256"]=file_sha(mc)
        if mod.is_file():report["mod_jar_sha256"]=file_sha(mod)
        pairs=[(Asset.stage(v,"vert"),Asset.stage(f,"frag")) for v,f in args.pair]
        covered={stage for pair in pairs for stage in pair}
        custom=resources.custom_stages()
        omitted=custom-covered
        report["custom_stages"]=sorted(map(str,custom))
        report["untested_custom_stages"]=sorted(map(str,omitted))
        report["coverage_complete"]=bool(custom) and not omitted
        if omitted and not args.allow_partial:
            raise CheckError("unpaired custom shader stages (supply exact --pair or explicit --allow-partial): "+", ".join(sorted(map(str,omitted))))
        if not custom:raise CheckError("no Agartha .vsh/.fsh stages in supplied mod resources")
        validator=None
        if not args.preprocess_only:
            path=args.validator
            if path is None:
                found=shutil.which("glslang") or shutil.which("glslangValidator")
                path=Path(found) if found else None
            if path is None or not path.is_file():
                raise CheckError("glslang executable unavailable; pass --validator or explicitly use --preprocess-only")
            validator=str(path.resolve())
            digest=file_sha(Path(validator))
            if args.validator_sha256 and digest.lower()!=args.validator_sha256.lower():
                raise CheckError(f"validator SHA256 mismatch: {digest}; refusing execution")
            report["validator"]={"path":validator,"sha256":digest}
            vers=run_command([validator,"--version"],out)
            report["validator"]["version"]=vers
            if vers["returncode"] or "glslang" not in vers["output"].lower():
                raise CheckError("validator --version did not identify glslang successfully")
        failed=False
        for index,(vert,frag) in enumerate(pairs,1):
            rec={"vertex_id":str(vert),"fragment_id":str(frag),"stages":[]}
            report["pairs"].append(rec)
            filenames=[]
            try:
                for stage,key in (("vert",vert),("frag",frag)):
                    stage_rec={"stage":stage,"id":str(key)}
                    rec["stages"].append(stage_rec)
                    expanded,deps,version=MojangImports(resources,key,args.define).expand()
                    fpath=out/f"pair{index:02}.{stage}"
                    fpath.write_text(expanded,encoding="utf-8",newline="\n")
                    stage_rec.update({"expanded":str(fpath),"expanded_sha256":file_sha(fpath),"version":version,"dependencies":deps})
                    filenames.append(str(fpath))
                    if validator is not None:
                        # DO NOT use -G, -V, --client or --target-env: those request SPIR-V.
                        result=run_command([validator,str(fpath)],out)
                        stage_rec["static_compile"]=result
                        failed |= result["returncode"]!=0
                    else:stage_rec["static_compile"]="NOT RUN (preprocess-only)"
                if validator is not None:
                    result=run_command([validator,"-l",*filenames],out)
                    rec["static_link"]=result
                    failed |= result["returncode"]!=0
                else:rec["static_link"]="NOT RUN (preprocess-only)"
            except CheckError as exc:
                rec["error"]=str(exc)
                failed=True
            print(f"SHADERQA {vert} + {frag}: "+("FAIL: "+rec["error"] if "error" in rec else
                  "PREPROCESS ONLY" if validator is None else
                  "STATIC PASS" if rec.get("static_link",{}).get("returncode")==0 and all(s["static_compile"]["returncode"]==0 for s in rec["stages"]) else "STATIC FAIL"))
        rc=1 if failed else 0
        report["status"]="FAIL" if failed else "PREPROCESS ONLY" if args.preprocess_only else "STATIC PASS"
    except (CheckError,OSError,zipfile.BadZipFile) as exc:
        report["status"]="BLOCKED"
        report["error"]=str(exc)
        print(f"SHADERQA BLOCKED: {exc}",file=sys.stderr)
    finally:
        if resources is not None:resources.close()
        (out/"report.json").write_text(json.dumps(report,indent=2,ensure_ascii=False)+"\n",encoding="utf-8")
        print(f"SHADERQA report: {out/'report.json'}")
    return rc


if __name__=="__main__":
    sys.exit(main())
