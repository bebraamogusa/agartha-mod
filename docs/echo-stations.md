# Echo stations · 1.1 integration

Optional Solar Fields exploration for the NeoForge 26.1.2 branch. The baseline is the detached RC2 commit `6eb7553d8c05e2c0ca7874666f0bb2954e19d757`.

## Playing

Follow the southern road to Z 900–1135. Walk roughly 60–580 blocks east or west. Look for an illuminated marble court with a star in the middle. Run `/agartha echo` to see the field notes and the nearest unfinished, exposed station in loaded chunks within 96 blocks. The command also works outside Agartha to read collected notes. The existing frontier guide mentions it.

Use the central star with the main hand. Three floor tiles light up. Match their pictures to the three raised keys. The reader repeats the floor order in text, so damaged decorative tiles and low particle settings do not hide the clues.

| Station | Reading order |
| --- | --- |
| Sun gate | From gilded marble towards blue tile |
| Broken spire | From blue tile back towards gilded marble |
| Glass wings | Middle, gold end, blue end |

A wrong note produces smoke and resets that player's sequence at this location. Touching the star repeats the clue without losing progress. Return later or leave at any time. A full inventory preserves the last step. Each player receives one coin per station and one previously unread field note until all six are known. Additional sites still pay one coin each. Repeat visits to a solved reader display its note.

## Merge contract

* Keep the registration call in `Agartha.java`, the `echo` command branch in `AgarthaCommand.java`, the EN/RU keys and the extra sentence in `frontier.agartha.route`. No root command replacement, quest changes, new chapter, NPC hooks or client tick handlers.
* `agartha:echo_station` is a feature, configured feature, placed feature and NeoForge biome modifier in separate registries. It appends to the Solar Fields top layer only. Do not also append it to the biome JSON. The Java guard requires an upper Agartha world generation region with `agartha:frontier` noise settings. Old FULL chunks receive no pass. A world with no unexplored eligible terrain may have no stations.
* For settlement or ecology planning, reserve `EchoSites.candidate(seed, chunkX, chunkZ)` before placing conflicting structures. It is a pure conservative reservation, including sites where the court later fails to fit. Range is chunk Z 56–70 and absolute chunk X 4–36. Priority maxima have a Chebyshev separation of at least three chunks. RC2 scenic chunks are excluded. The candidate calculation does not inspect neighbouring chunks. Keep reservations acyclic.
* The 7×7 open deck has clipped corners and a possible one-block entrance step. Local coordinates stay inside the generator chunk, including a landing probe at radius five. It accepts natural dry supports, up to two blocks of relief, air, loose snow and ordinary dawn flowers. It never carves terrain. Preserve dry land below the solar field canopy if changing terrain. Placing competing features after this one requires the same reservation.
* The four functional nodes are `agartha:echo_reader`, `agartha:echo_sun`, `agartha:echo_moon` and `agartha:echo_aurora`. They are immovable survival landmarks without block items, loot, crafting recipes or ticking block entities. All other masonry can be mined. Decorative damage cannot erase the server's sequence. Models reuse the existing original Agartha mosaics and materials with a recessed socket. No outside graphics, lore sources or audio files are used.
* Keep the site hash, rotation, local centres and glyph order stable for already generated stations. Eligibility can change for future generation. Existing interactions inspect the four actual blocks in one loaded chunk. Changing the layout algorithm requires versioning before deployment.
* Per-player NeoForge persistent data under `agartha:echo_stations` uses `cx,cz` for the step (absent, 1 active, 2 or 3 partial, 4 paid), `cx,cz/leaf` for the note index and `leaves` for a six-bit collection. The clone event copies the subtree. Payment and the receipt are part of the same player's saved data. No mutable public switches, shared cooldowns, delayed grants or dropped rewards. No world tickets, scans on tick, terrain edits on login or transport hooks.

## Verification

Run the static check from the worktree root with `python -X utf8 tools/echo-qa/static.py`. It independently projects placement and traversal rules without loading Minecraft. Its counts describe possible sites before terrain checks.

When this worktree has the build window, set Java 25 and run the following in PowerShell.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-25.0.4.1'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
$env:JAVA_TOOL_OPTIONS = '-XX:ActiveProcessorCount=2'
.\gradlew.bat --offline --no-daemon --max-workers=2 '-Pmod_version=1.1.0-dev' build --stacktrace
python -X utf8 tools/echo-qa/run.py build/libs/agartha-1.1.0-dev.jar
```

See [the isolated fixture](../tools/echo-qa/README.md) for what the server checks cover. Retain the SHA, test markers, failures and profile location. Also verify the actual light, models, audio, two-player reconnect and a full world save/restart before a release.
