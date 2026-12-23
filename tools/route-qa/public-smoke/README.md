# Opt-in public headless smoke (Agartha 1.0)

This small suite makes three checks from the 1.0.0-rc.1 verification reproducible without private QA paths, user worlds or large test data. The Java sources are the exact selected fixtures used in that release's successful isolated GameTestServer run. The independent, newly portable Gradle launcher must itself be verified in the target checkout before claiming a successful rerun.

## 1) Static archive smoke (no Minecraft)

Requires Python 3.11+ (standard library only). Build the mod with the pinned wrapper and run from the repository root:

```text
python tools/route-qa/check_package.py
```

For a known older artifact, give both its path and expected version:

```text
python tools/route-qa/check_package.py build/libs/agartha-1.0.0-rc.1.jar --version 1.0.0-rc.1 --sha256 8567a897fc4e7e9f51e40efb90b046fa0c538c03d4fd723d6e78387a24a25ceb
```

The checker reads but does not modify the JAR. It detects archive CRC/path/duplicate-entry failures, JSON duplicate keys, missing local resource references, locale mismatches, missing decoration recipes/loot/unlocks, PNG chunk corruption and unreviewed metadata, and known QA/private packaging paths. It checks metadata version and optionally SHA-256. It does not decode all Minecraft registries, determine artwork licensing from pixels, render textures, benchmark performance, or execute gameplay.

## 2) Actual Minecraft GameTestServer smoke

Requires Java 25. From the repository root:

Windows:

```powershell
.\gradlew.bat -I tools/route-qa/public-smoke/smoke.init.gradle runGameTestServer --no-daemon --no-configuration-cache --stacktrace --max-workers=2
```

Linux/macOS:

```bash
./gradlew -I tools/route-qa/public-smoke/smoke.init.gradle runGameTestServer --no-daemon --no-configuration-cache --stacktrace --max-workers=2
```

This opt-in init script builds the normal mod JAR, compiles the separate fixture JAR and stages exactly those two in `build/public-smoke/<mod-version>/gametest/mods`. It loads packaged mods, not the normal developer profile. The test game directory is confined to the ignored `build/public-smoke/<mod-version>/gametest` tree; never point it at a real game or save profile. It refuses unexpected files in its dedicated mods directory rather than deleting them. Do not combine this init script with the older route-qa init script. A normal Gradle build does not compile or package the test fixture.

The intended required checks are:

- `agartha:decor_recipe_book`: 13 actual advancements and 40 recipe IDs, real inventory menu broadcasts award only the correct group, negative/repeat/XP/item-count checks.
- `agartha:balance_recipe`: real registered crafting match/assemble, four star sand + one shard = four star dust, incorrect recipes rejected, no catalyst remainder.
- `agartha:balance_salvage`: real registered loot tables, twelve real seeded player kills, exact original and extra rewards, wrong-slot/no-player/defense controls.

The test actors are mocked server players with simulated vanilla client-ready flags. The only included structure fixture is a tiny empty air palette with no entities or player data. These tests are not ordinary-client or natural-spawn gameplay/visual verification. Require the registered checks and explicit GameTest success; a successful compile, zero tests or a static checker alone is not a pass. These three selected checks are not equivalent to the full 57-test release suite or the extra terrain/city/legacy measurements.
