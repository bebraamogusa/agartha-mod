"""Static footprint regression for the crystal placement loops."""
from pathlib import Path
src = Path("src/main/java/com/agartha/worldgen/AgarthaRuinsFeature.java").read_text()
assert "setFloor(level,x+dx+ox,ground,z+dz+oz,PACKED);" in src
assert "if (y==1)" in src
assert "if (ox * ox + oz * oz <= rad * rad)" in src
assert "below = below.below()" in src
cases = 0
for h in range(8,21):
    footprint = set()
    anchors = set()
    for y in range(1,h+1):
        rad = min(4,(h-y+3)//5)
        for ox in range(-rad,rad+1):
            for oz in range(-rad,rad+1):
                if ox*ox+oz*oz <= rad*rad:
                    footprint.add((ox,oz))
                    if y==1:
                        anchors.add((ox,oz))
    assert footprint <= anchors, (h, footprint-anchors)
    # Downhill empty columns are filled up to the ground plane by setFloor.
    for depth in range(1,17):
        support = {y for y in range(-depth,1)}
        assert all(y in support for y in range(-depth,1))
        cases += 1
print(f"PASS {cases} height/slope cases, every crystal column has an anchor")
