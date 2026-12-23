# Changelog

Changes are listed newest first. Historical entries describe verified development artifacts, not necessarily public Git tags or releases. The initial public source snapshot matches 0.13.0.

## 1.0.0-rc.2 - Generation and atmosphere

- Reduced redundant height/density work in the frontier noise graph; the faster per-column path is enabled only for a proven Y-invariant supported graph. Unknown or replaced graphs retain the conservative path.
- Added sparse, biome-specific scenic features: a Silver Forest shrine, Crystal Caves outcrop, Frozen Lake ice arch/spire, Solar Fields sundial ruin and Floating Islands beacon. They do not replace quest landmarks or regenerate existing terrain.
- Refined wildlife/encounter retries, resident and gear lookups, and client route/text caching while preserving existing identities and progression.
- Redesigned directional entry/return screens with different original cinematic illustrations, an isolated animated GLSL transition, a reduced-effects static alternative, and preserved effects-off behavior.
- Refreshed the starfield and animated aurora, while keeping Great Aurora, Polar Storm, Starfall, Sun Festival and Eclipse; added crystal mote, aurora wisp and frost spark particles with bounded context-aware spawning.
- Added portable opt-in package/smoke and GLSL validation tools; pinned CI action revisions and Gradle wrapper checksum.

**Verification:** exact clean build; 62/62 required headless GameTests; both packaged GLSL fragment/vertex pairs passed static syntax/link checks; independent packaged art and privacy audit passed. Controlled three-run headless tests on the exact final artifact reduced median cold city generation from 33,086 to 7,228 ms and junction generation from 23,286 to 5,051 ms, with identical checked terrain; a separate density-only comparison also reduced structure-enabled generation by 77.2%. No client FPS, driver-rendering or complete manual route claim. See [release evidence](docs/RELEASE-1.0.0-rc.2.md).

## 1.0.0-rc.1 - Release candidate

- Added 27 decorative blocks/items, 40 crafting/stonecutting recipes and 13 recipe-book unlock groups.
- Added Crystal Moth, Glassfin, Winter Hare and Cloud Ray, with eight persistent landmark-gated habitats and original redesigned UV artwork.
- Refined quest hints, route HUD/particles, road grading and wayside markers; added a constrained fallback for certain old fixed-biome expedition locations.
- Extended resident stock migration, dungeon rewards, star dust crafting and equipment/encounter balance. Existing registry IDs and Chapters I-XIII remain.
- Preserved the fictional Polar Ultra 01 public can art.

**Verification:** clean pinned build and 57/57 required headless GameTests on the exact artifact. Extra side checks are reported separately. Ordinary-client visual/complete-route and FPS checks remain outstanding. This is a **pre-release**, not stable 1.0.0; see [release evidence](docs/RELEASE-1.0.0-rc.1.md).

## 0.13.0 — Solar Core

- Introduced Chapters XI–XIII: defend the city, challenge the Solar Core and uncover its final records.
- Added Helion, the ice serpent Skald and Nameless, with distinct combat phases, arenas, rewards and repeat-encounter cooldowns.
- Added Great Aurora, Polar Storm, Starfall, Sun Festival and Eclipse; persistent local event/reward state and server-authoritative gameplay effects.
- Added legendary equipment, new client event effects, and nested dimension-travel safety guards.
- Retained prior registry IDs and quest milestones. New content is additive rather than a replacement of the city.

**Verification:** clean build; 50/50 required headless GameTests on the exact artifact. Tests cover new generated arenas, warmed asynchronous dimension travel, defense and rewards, real combat hooks, events and persistence. Mock server players/synthetic event timing were used in some checks. The new visuals and complete cold ordinary-client route have not been manually verified. See [release evidence](docs/RELEASE-0.13.0.md).

## 0.12.0 — Lower Agartha

- Added Lower Agartha, a separate connected underground dimension with a return lift, traversable dungeon rooms, archives, caches and an ancient forge.
- Added Chapters VI–X: Whisper of Crystals, Lost Expedition, City Under City, Forgotten Names and Last Forge; original Chapters I–V remain intact.
- Added six underground enemies: Corrupted Guardian, Ice Wraith, Light Eater, Crystal Spider, Forgotten Automaton and Agartha Shadow.
- Kept progression per player and made internal travel preserve the original surface return point.

**Verification:** clean build, 39/39 required headless GameTests. Actual generation, quest interactions, damage/status mechanics and warmed server-side lift travel passed. No manual ordinary-client visual test of this release is claimed.

## 0.11.0 — Energy and equipment

- Added naturally generated Solarite and Aurorite ores and processing materials.
- Introduced the Resonator, Sun Forge and Altar of Aurora, with charge consumption, transfer, recipes and persistent block state.
- Added new weapons, armor, artifacts, recipes, and redesigned original inventory/block textures.
- Ore generation is limited to designated new frontier terrain.

**Verification:** clean build, 33/33 required headless GameTests. Art was audited offline and in the packaged resources; additional ordinary-client visual verification remains outstanding.

## 0.10.0 — Frontier

- Added five distinct generated frontier biomes, landmarks, trails, crystal caverns, a frozen lake, solar fields and floating islands.
- Added silver spruce, polar flora, crystal clusters, new natural blocks and additional wildlife habitats.
- Redesigned fauna and specialist resident art while retaining the existing ordinary resident skins.
- Preserved the central city's original layout, quests and older entity identities.

**Verification:** clean build, 25/25 required headless GameTests, ordinary-client exploration of all five regions and a cold arrival/return smoke test. An isolated copy of a 0.9 QA save was reopened, visited the newly generated frontier, retained prior progress and entities, and returned successfully. The original source save was not modified; this was not a test of every possible player save or custom world preset.

## Verified artifacts

The following SHA-256 values identify the locally verified distribution binaries. They are historical records, not a claim that every version currently has its own public GitHub release or source tag.

| Version | JAR | Bytes | SHA-256 |
| --- | --- | ---: | --- |
| 0.10.0 | `agartha-0.10.0.jar` | 4,916,113 | `0f161e8143b2a23f1e694d0e6d45c11c20e098e82e2f6b04747a5343fba5b34c` |
| 0.11.0 | `agartha-0.11.0.jar` | 5,125,428 | `e4abad7fa591aa434d347343dd0b614d09d172fee4505758f9b8af62cf38af5e` |
| 0.12.0 | `agartha-0.12.0.jar` | 5,283,082 | `67fe55e63502afc7f494b022123aaa30025ee5f296afa45f1cea9797ff66f5e7` |
| 0.13.0 | `agartha-0.13.0.jar` | 5,569,703 | `f3b56dc68ce374c95a193f1aecc14468b300dbd2f783f6b6e828803c928d6835` |
| 1.0.0-rc.1 | `agartha-1.0.0-rc.1.jar` | 5,734,203 | `8567a897fc4e7e9f51e40efb90b046fa0c538c03d4fd723d6e78387a24a25ceb` |
| 1.0.0-rc.2 | `agartha-1.0.0-rc.2.jar` | 6,602,696 | `a094418c731149e85225384959c74e474b53eadbfd9668ea0e50581ea127c88d` |
