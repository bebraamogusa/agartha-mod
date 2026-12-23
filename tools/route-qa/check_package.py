#!/usr/bin/env python3
"""Read-only public Agartha JAR smoke audit (Python 3.11+, standard library).
This checks packaged data and links; it does not load Minecraft or render assets.
"""
import argparse
from collections import Counter
import hashlib
import json
from pathlib import Path, PurePosixPath
import re
import struct
import sys
import tomllib
import zipfile
import zlib

ROOT = Path(__file__).resolve().parents[2]
A = "assets/agartha/"
D = "data/agartha/"
FAMILIES = ("frosted_marble_tile", "solar_marble_tile", "deep_agarthan_brick", "ancient_bronze_tile")
DECOR = {stem + suffix for stem in FAMILIES for suffix in ("s", "_stairs", "_slab", "_wall")} | {
    "carved_frieze", "carved_frieze_slab", "bronze_pillar", "bronze_grille",
    "aurorite_glass", "aurorite_glass_pane", "sun_mosaic", "moon_mosaic",
    "aurora_mosaic", "sun_cage_lantern", "aurora_cage_lantern",
}
FORBIDDEN = {
    "routeqa", "gardenchecks", "decorbookchecks", "balancechecks", "candidatechecks",
    "public-smoke", "private100", "agartha-white-private", "white-personal",
    "white_monster_private", "white-monster-private", "level.dat", "session.lock",
}
PRIVATE_PNG = {b"tEXt", b"zTXt", b"iTXt", b"eXIf", b"tIME"}


def unique_json(raw):
    def pairs(items):
        result = {}
        for key, value in items:
            if key in result:
                raise ValueError(f"duplicate JSON key {key!r}")
            result[key] = value
        return result
    return json.loads(raw.decode("utf-8-sig"), object_pairs_hook=pairs)


def png_size(raw):
    if raw[:8] != b"\x89PNG\r\n\x1a\n":
        raise ValueError("invalid PNG signature")
    i = 8
    width = height = 0
    idat = False
    while i + 12 <= len(raw):
        n = struct.unpack_from(">I", raw, i)[0]
        if i + 12 + n > len(raw):
            raise ValueError("truncated PNG chunk")
        tag = raw[i + 4:i + 8]
        payload = raw[i + 8:i + 8 + n]
        crc = struct.unpack_from(">I", raw, i + 8 + n)[0]
        if zlib.crc32(tag + payload) & 0xFFFFFFFF != crc:
            raise ValueError(f"PNG chunk CRC mismatch {tag!r}")
        if tag in PRIVATE_PNG:
            raise ValueError(f"private/unreviewed PNG metadata {tag!r}")
        if i == 8:
            if tag != b"IHDR" or n != 13:
                raise ValueError("missing PNG IHDR")
            width, height = struct.unpack_from(">II", payload)
            if not width or not height:
                raise ValueError("empty PNG dimensions")
        if tag == b"IDAT":
            idat = True
        i += n + 12
        if tag == b"IEND":
            if n or i != len(raw) or not idat:
                raise ValueError("invalid PNG terminal chunk")
            return width, height
    raise ValueError("missing PNG IEND")


def strings(value):
    if isinstance(value, str):
        yield value
    elif isinstance(value, list):
        for x in value:
            yield from strings(x)
    elif isinstance(value, dict):
        for x in value.values():
            yield from strings(x)


def objects(value):
    if isinstance(value, dict):
        yield value
        for x in value.values():
            yield from objects(x)
    elif isinstance(value, list):
        for x in value:
            yield from objects(x)


def project_version():
    text = (ROOT / "gradle.properties").read_text(encoding="utf-8")
    match = re.search(r"^mod_version\s*=\s*(\S+)\s*$", text, re.M)
    if not match:
        raise ValueError("mod_version missing in gradle.properties")
    return match[1]


def audit(path, expected_version, expected_sha=None):
    errors = []
    sha = hashlib.sha256(path.read_bytes()).hexdigest()
    if expected_sha and sha.lower() != expected_sha.lower():
        errors.append("artifact SHA-256 differs from requested value")
    with zipfile.ZipFile(path) as archive:
        all_names = archive.namelist()
        for name, count in Counter(all_names).items():
            if count > 1:
                errors.append(f"{name}: duplicate archive path ({count})")
            lower = name.lower()
            posix = PurePosixPath(name)
            if posix.is_absolute() or "\\" in name or ":" in name or ".." in posix.parts:
                errors.append(f"{name}: unsafe archive path")
            if any(word in lower for word in FORBIDDEN) or any(
                part in {"saves", "logs", "screenshots", "worlds", "profiles"} for part in posix.parts
            ) or lower.endswith((".mca", ".log", ".bbmodel")):
                errors.append(f"{name}: private or QA-only path")
            if lower.endswith(".class") and not name.startswith("com/agartha/"):
                errors.append(f"{name}: unexpected non-runtime class")
        names = {n for n in all_names if not n.endswith("/")}
        bad = archive.testzip()
        if bad:
            errors.append(f"{bad}: archive CRC failed")
        parsed = {}
        pngs = {}
        for name in sorted(names):
            try:
                if name.endswith((".json", ".mcmeta")):
                    parsed[name] = unique_json(archive.read(name))
                elif name.endswith(".png"):
                    pngs[name] = png_size(archive.read(name))
            except (ValueError, UnicodeError, zipfile.BadZipFile) as exc:
                errors.append(f"{name}: {exc}")
        try:
            mod = tomllib.loads(archive.read("META-INF/neoforge.mods.toml").decode("utf-8"))
            records = mod.get("mods", [])
            if len(records) != 1 or records[0].get("modId") != "agartha":
                errors.append("metadata: expected exactly Agartha runtime mod")
            elif records[0].get("version") != expected_version:
                errors.append(f"metadata: expected version {expected_version}, got {records[0].get('version')}")
            if mod.get("license") != "MIT":
                errors.append("metadata: missing MIT project license")
        except (KeyError, ValueError, UnicodeError) as exc:
            errors.append(f"metadata: {exc}")
        en = parsed.get(A + "lang/en_us.json", {})
        ru = parsed.get(A + "lang/ru_ru.json", {})
        if not en or en.keys() != ru.keys():
            errors.append("locale en_us/ru_ru key sets missing or different")
        if en.get("item.agartha.white_monster") != "Polar Ultra 01" or ru.get("item.agartha.white_monster") != "Polar Ultra 01":
            errors.append("public can locale is not fictional Polar Ultra 01")

        items = {n[len(A+"items/"):-5] for n in parsed if n.startswith(A+"items/") and n.endswith(".json")}
        blocks = {n[len(A+"blockstates/"):-5] for n in parsed if n.startswith(A+"blockstates/") and n.endswith(".json")}
        recipes = {n[len(D+"recipe/"):-5] for n in parsed if n.startswith(D+"recipe/") and n.endswith(".json")}
        models = {n for n in parsed if n.startswith(A+"models/") and n.endswith(".json")}

        def local_ref(ref, kind, owner):
            if isinstance(ref, str) and ref.startswith("agartha:"):
                relative = ref.split(":", 1)[1]
                target = A + kind + "/" + relative + (".png" if kind == "textures" else ".json")
                if target not in names:
                    errors.append(f"{owner}: missing {kind} ref {ref}")

        def item_ref(ref, owner):
            if ref.startswith("agartha:") and ref.split(":", 1)[1] not in items:
                errors.append(f"{owner}: missing local item definition {ref}")
            if ref.startswith("#agartha:") and D+"tags/item/"+ref.split(":", 1)[1]+".json" not in names:
                errors.append(f"{owner}: missing local item tag {ref}")

        unlocks = {}
        deco_results = set()
        for name, value in parsed.items():
            if name in models and isinstance(value, dict):
                local_ref(value.get("parent"), "models", name)
                for ref in strings(value.get("textures", {})):
                    local_ref(ref, "textures", name)
            elif name.startswith((A+"blockstates/", A+"items/")):
                for obj in objects(value):
                    local_ref(obj.get("model"), "models", name)
            elif name.startswith(D+"recipe/"):
                for field in ("ingredient", "ingredients", "key", "result"):
                    for ref in strings(value.get(field, {})):
                        item_ref(ref, name)
                for ref in strings(value.get("result", {})):
                    if ref.startswith("agartha:"):
                        deco_results.add(ref.split(":", 1)[1])
            elif name.startswith(D+"loot_table/"):
                for obj in objects(value):
                    if obj.get("type") == "minecraft:item" and isinstance(obj.get("name"), str):
                        item_ref(obj["name"], name)
                    if obj.get("type") == "minecraft:loot_table" and isinstance(obj.get("value"), str) and obj["value"].startswith("agartha:"):
                        if D+"loot_table/"+obj["value"].split(":", 1)[1]+".json" not in names:
                            errors.append(f"{name}: missing local nested loot table")
            elif name.startswith(D+"advancement/"):
                rewards = value.get("rewards", {}).get("recipes", [])
                for ref in rewards:
                    if ref.startswith("agartha:") and ref.split(":", 1)[1] not in recipes:
                        errors.append(f"{name}: missing rewarded recipe {ref}")
                if name.startswith(D+"advancement/recipes/decor10_agartha_"):
                    unlocks[name] = rewards
            if name.endswith(".png.mcmeta"):
                dims = pngs.get(name[:-7])
                animation = value.get("animation", {})
                if dims is None:
                    errors.append(f"{name}: missing animated PNG")
                    continue
                default = min(dims)
                w, h = animation.get("width", default), animation.get("height", default)
                if not isinstance(w, int) or not isinstance(h, int) or w <= 0 or h <= 0 or dims[0] % w or dims[1] % h:
                    errors.append(f"{name}: invalid animation frame dimensions {dims}/{w}x{h}")
                    continue
                n = (dims[0]//w)*(dims[1]//h)
                for frame in animation.get("frames", []):
                    i = frame.get("index") if isinstance(frame, dict) else frame
                    if not isinstance(i, int) or not 0 <= i < n:
                        errors.append(f"{name}: out-of-bounds animation frame {i}")

        if expected_version.startswith("1.") or unlocks:
            missing = DECOR - blocks
            if missing:
                errors.append(f"decor blockstates missing: {sorted(missing)}")
            for block in sorted(DECOR):
                if block not in items or D+"loot_table/blocks/"+block+".json" not in names or block not in deco_results:
                    errors.append(f"decor {block}: missing item/loot/recipe output")
                if f"block.agartha.{block}" not in en or f"block.agartha.{block}" not in ru:
                    errors.append(f"decor {block}: missing locale")
            flattened = [r for refs in unlocks.values() for r in refs]
            if len(unlocks) != 13 or len(flattened) != 40 or len(set(flattened)) != 40:
                errors.append("decor recipe advancement baseline requires 13 groups / 40 unique rewards")
        print(f"Static package: {path.name} ({path.stat().st_size} bytes)")
        print(f"SHA-256: {sha}")
        print(f"{len(names)} files, {len(parsed)} JSON/metadata, {len(pngs)} PNG, "
              f"{len(blocks)} blockstates, {len(items)} item definitions, {len(recipes)} recipes, "
              f"{len(en)} locale keys, {len(unlocks)} decor unlock groups")
    if errors:
        print(f"FAIL ({len(errors)} static issues)", file=sys.stderr)
        for error in errors:
            print(" - " + error, file=sys.stderr)
        return 1
    print("PASS static package audit only; no Minecraft runtime or visual checks were performed.")
    return 0


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("jar", type=Path, nargs="?", help="candidate JAR (default: current version under build/libs)")
    parser.add_argument("--version", help="expected metadata version (default: gradle.properties)")
    parser.add_argument("--sha256", help="optional expected artifact hash")
    args = parser.parse_args()
    version = args.version or project_version()
    jar = args.jar or ROOT/"build"/"libs"/f"agartha-{version}.jar"
    try:
        return audit(jar, version, args.sha256)
    except (OSError, ValueError, zipfile.BadZipFile) as exc:
        print(f"FAIL: {exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
