"""Static checks only. Run from the repository root after Gradle build."""
from pathlib import Path
import json
import re
import zipfile
import itertools

version = re.search(r"^mod_version=(.+)$", Path("gradle.properties").read_text(), re.M)[1]
jar = Path(f"build/libs/agartha-{version}.jar")
source = Path("src/main/java/com/agartha/worldgen/Archive.java").read_text()
nodes = re.findall(r'new Node\("([a-z]+)"', source)
assert len(nodes) == len(set(nodes)) == 4
with zipfile.ZipFile(jar) as z:
    assert z.testzip() is None
    assert "com/agartha/worldgen/Archive.class" in z.namelist()
    assert not any("routeqa" in p.lower() for p in z.namelist())
    data = {p: json.loads(z.read(p).decode("utf-8-sig")) for p in z.namelist() if p.endswith(".json")}
    root = data["data/agartha/advancement/archive/root.json"]
    signals = data["data/agartha/advancement/archive/signals.json"]
    assert root["criteria"]["enter"]["conditions"]["to"] == "agartha:agartha"
    assert signals["parent"] == "agartha:archive/root"
    assert set(signals["criteria"]) == set(nodes)
    for bits in itertools.product([False, True], repeat=4):
        found = dict(zip(nodes, bits))
        assert all(any(found[k] for k in group) for group in signals["requirements"]) == all(bits)
    for lang in ("ru_ru", "en_us"):
        strings = data[f"assets/agartha/lang/{lang}.json"]
        assert strings["garden.agartha.archive"]
        for key in nodes + [n+".hint" for n in nodes] + ["help","count","final","offline","root","root.desc","signals","signals.desc"]:
            assert strings["archive.agartha."+key].strip()
        assert strings["archive.agartha.count"].count("%s") == 2
    print(jar, len(data), "JSON files, 16 combinations, 2 languages OK")
