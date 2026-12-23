# Agartha 1.0.0-rc.2 - Generation and atmosphere

**Minecraft 26.1.2 · NeoForge 26.1.2.109 · Java 25 · Gradle 9.2.1**

This is a **pre-release**, not stable 1.0.0. It keeps the existing city, connected dimensions, thirteen chapters, progression and registry identities, adds scenic features and new client atmosphere, and targets redundant generation and runtime work.

## Changes

- The frontier density function reuses a height sample across a column only when its opt-in, bound graph is proven to be Y-invariant. Unsupported/custom graphs and unsuitable contexts retain the conservative path. City ridge/foothill and regional shape calculations also skip unused contributions; world generation is not reduced to a lower resolution.
- Five sparse scenic varieties in newly generated terrain: a Silver Forest shrine, Crystal Caves crystal outcrop, Frozen Lake ice arch (or rooted ice spires if the span cannot fit), Solar Fields sundial ruin, and Floating Islands beacon. Placement is bounded and checked before committing, avoids reserved quest landmarks and trails, and does not excavate the terrain or force chunks.
- Avoid redundant resident/trade, gear, wildlife and encounter work. Retry bookkeeping for failed loaded habitats is transient; old saved-data ledgers and IDs remain. The client journal caches localized text layout; route planning uses a fresh per-plan collision cache, so later plans still see doors and terrain changes.
- A 4096×2048 starfield and three slow aurora curtains, with the original artificial sun and five event states: Great Aurora amplifies the curtains, Polar Storm dims them and adds atmospheric haze, Starfall adds moving streaks at intervals, Sun Festival adds a subtle amber horizon tint (not a different sun disk), and Eclipse darkens the sky and covers the solar disk.
- Two original 1600×900 cinematic illustrations, one for entering and one for returning, with a registered transition-only GLSL shader for restrained moving light/refraction/glints. The reduced-effects path uses the vanilla GUI texture pipeline; the off path remains status-only. Aspect-aware crops keep the entry sun in common ultrawide framing. These illustrations are artwork, not screenshots of actual generated structures.
- Three contextual particle types (crystal mote, aurora wisp, frost spark), each with four original RGBA sprites. Respect scope and particle settings; these are decorative, not a change to the authoritative transfer/event logic.
- Optional portable static package checker, small headless smoke suite and shader validator. CI is still a build check, not a release/runtime proof.

## Exact artifact

- Filename: `agartha-1.0.0-rc.2.jar`
- Size: **6,602,696 bytes**
- SHA-256: `a094418c731149e85225384959c74e474b53eadbfd9668ea0e50581ea127c88d`

The final GameTestServer profile used a byte-identical JAR. Verify a downloaded artifact on Windows with `Get-FileHash .\agartha-1.0.0-rc.2.jar -Algorithm SHA256`.

## Verification

| Check | Result | Scope |
| --- | --- | --- |
| Gradle wrapper build | PASS | Exact pinned Java/NeoForge build, final ordinary JAR generated |
| Full NeoForge GameTestServer regression suite | **62/62 required tests passed** | Exact final SHA, 44.37 s test time, 1m04s overall Gradle run; all dimensions saved. Actual headless runtime, controlled/mock actors and isolated fixture mods. |
| Packaged resource and privacy audit | PASS | 1,217 file entries, 835 JSON resources, 178 PNGs. CRC, prior resource paths preserved, all 163 original PNGs besides the intentional sky refresh byte-identical. Two cinematic textures, both GLSL files and twelve new particle frames match/resolve; no private assets or QA fixture files shipped. |
| Actual packaged GLSL stage pairs | PASS (static) | Khronos glslang 16.7.0; four stage compiles + two vertex/fragment links return 0 after Minecraft import expansion. Actual vanilla `core/position_tex_color` + Agartha aurora/transition fragments; no driver execution claim. |
| Route memoization fixture | PASS (synthetic) | Extracted exact old/new Java Trail methods, 102 equal paths in deterministic mock worlds; reopening a door changed 6 to 19 steps in both. Block reads 98,127→62,212, shape reads 94,602→59,973, max-height calls 76,831→27,925. Not Minecraft/client FPS. |
| Transition crop checks and visual inspection | PASS (offline) | Entry/return artwork and shader-equation projections, 22 direction/size crop bounds; source texture coordinates valid. Render-state submissions rather than actual GPU draw counts. |
| Extra actual frontier route | **2/2 PASS** | 26.37 s, 1,792 generated FULL road columns; no bad or steep joins, 111 ramp columns, two actual tiered shrines. |
| Extra legacy fixed-biome progression | **3/3 PASS** | 8.841 s, newly generated legacy fixed-biome terrain and actual VI → VII progression; not migration of a real older player save. |
| Extra structure-enabled city comparison | **2/2 PASS** | 8.322 s, 32 FULL overlap chunks, 64 structure references and 32 dual overlaps; exact block-content hash `-5971284116305342902` preserved. |
| Exact-final repeated generation timing | **6/6 PASS** | Three isolated two-check runs; city 7,228/7,221/7,379 ms, junction 5,051/5,076/5,004 ms. Identical sample hash `3210648233726680314` and checked raw slopes. |
| Opt-in portable headless smoke | **4/4 PASS** | Actual selected registered checks on exact final artifact, 1.055 s check time, 22 s build/run. Does not constitute the full 62-test suite. |
| Ordinary-client visual/rendering, FPS/frame time, full updated route | NOT RUN | No manual graphical client run for this candidate. Offline art, glslang and synthetic checks are not a client rendering test. |
| Real connected multiplayer clients / all old-world variants | NOT RUN | Controlled headless tests do not establish normal multiplayer or universal save compatibility. |

The final exact-artifact checks yielded 79 successful executions across distinct runs: 62 required, 2 route, 3 legacy, 2 city, 6 repeated timing checks and 4 portable smoke checks. They are not 79 distinct gameplay features or a single 79-test suite. A successful build, static package check or zero-test launch is not a full GameTest result.

## Controlled generation benchmark

The following three-run medians compare the earlier RC1 density implementation with an isolated optimized-density candidate on the same controlled cold headless fixture. These demonstrate the targeted generation improvement, not final client FPS or every game configuration.

| Measured interval | RC1 median | Optimized density median | Change |
| --- | ---: | ---: | ---: |
| 32 city overlap chunks, structures disabled | 33,086 ms | 7,284 ms | −78.0% |
| Junction site generation | 23,286 ms | 5,087 ms | −78.2% |
| Structure-enabled 32-chunk city overlap | 33,614 ms | 7,671 ms | −77.2% |

Real NoiseChunk comparison demonstrated 128→16 height samples per 4×4×8 cell, with 173,056 positions × four raw-double expressions identical on seeds 0, 2029, 732091 and 314159. Legacy and 3D overrides reject the fast path. Persisted MCA comparisons for the controlled terrain fixtures matched 76 FULL chunks and 4,980,736 block positions exactly, including respective biomes, heightmaps and 10 structure-enabled block entities. This is not a test of a real user save. The isolated optimized-density candidate is not this final JAR. The exact final JAR was also retested independently with three cold runs, preserving the sampled city hash and slopes:

| Exact-final repeat interval | RC1 median | RC2 final median | Change |
| --- | ---: | ---: | ---: |
| 32 city overlap chunks, structures disabled | 33,086 ms | 7,228 ms | −78.15% (4.58×) |
| Junction site generation | 23,286 ms | 5,051 ms | −78.31% (4.61×) |

The exact final structure-enabled city comparison took 7,571 ms in its separate one-run side check; the 7,671 ms three-run structure-enabled median belongs to the isolated density comparison above, not three final structure-enabled repeats.

The test did not measure ordinary-client FPS, frame time, normal server MSPT/TPS, complete memory use, or all possible seeds/datapacks. Scene art/shader changes are not the cause of these server-side timings.

## Reproducing selected checks

From the repository root with Java 25 and the pinned wrapper:

```powershell
.\gradlew.bat build --stacktrace
python tools/route-qa/check_package.py build/libs/agartha-1.0.0-rc.2.jar --version 1.0.0-rc.2 --sha256 a094418c731149e85225384959c74e474b53eadbfd9668ea0e50581ea127c88d
```

See [public smoke](../tools/route-qa/public-smoke/README.md) for the opt-in selected runtime checks and isolation requirements. The full 62-test fixture set is not all present in the clean public checkout. See [shader verification](../tools/route-qa/SHADERS.md) for the official validator and exact pair command. CI actions use full pinned revision hashes (checkout v7.0.1, setup-java v6.3.0, setup-gradle v6.5.0), read-only permissions, wrapper validation and a pinned Gradle distribution checksum; no publishing, build scan or gameplay verification is performed by that workflow.

## Safe upgrading and remaining limitations

- Back up your world. Generated scenery and ores are added only in newly generated chunks, not retroactively placed into existing builds. Do not downgrade a save containing newer registered content.
- Shader syntax/link and offline art inspection do not guarantee driver-specific resource reload, correct UBO state or visual quality in a normal client. Check entry/return, both effect modes plus off, all world-event visuals, language changes and graphics settings in an isolated profile before claiming graphical acceptance.
- The measured density improvement concerns controlled cold generation. No FPS/heap/TPS guarantee is made.
- Use only one Agartha JAR per matching Minecraft/NeoForge profile. Release candidates can change before stable 1.0.0.

See [CHANGELOG.md](../CHANGELOG.md), [CONTRIBUTING.md](../CONTRIBUTING.md) and [reference/provenance notes](REFERENCES.md). Any prerelease tag must match the exact tested source commit.
