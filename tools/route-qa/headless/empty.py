from pathlib import Path
import struct, gzip
def string(s):
    return struct.pack(">H",len(s))+s.encode()
def integer(i):
    return struct.pack(">i",i)
def tag(kind,name):
    return bytes([kind])+string(name)
data=tag(10,"")+tag(3,"DataVersion")+integer(4790)
data+=tag(9,"size")+bytes([3])+integer(3)+integer(3)*3
data+=tag(9,"palette")+bytes([10])+integer(1)+tag(8,"Name")+string("minecraft:air")+bytes([0])
for field in ("blocks","entities"):
    data+=tag(9,field)+bytes([10])+integer(0)
f=Path("tools/route-qa/headless/resources/data/gardenchecks/structure/empty.nbt")
f.parent.mkdir(parents=True,exist_ok=True)
f.write_bytes(gzip.compress(data+bytes([0]),mtime=0))

# Larger fixture for the slope integration test.
f.with_name("slope.nbt").write_bytes(gzip.compress(data.replace(
    tag(9,"size")+bytes([3])+integer(3)+integer(3)*3,
    tag(9,"size")+bytes([3])+integer(3)+integer(32)+integer(32)+integer(32)
)+bytes([0]),mtime=0))
