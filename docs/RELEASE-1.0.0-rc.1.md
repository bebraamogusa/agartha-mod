# Agartha 1.0.0-rc.1 — Release candidate

**Minecraft 26.1.2 · NeoForge 26.1.2.109 · Java 25 · Gradle 9.2.1**

This is a **pre-release**, not the completed stable 1.0.0. It expands the city building palette and the frontier ecosystem and refines navigation, progression, economy and combat.

## New content and changes

- 27 additional decorative blocks/items, including four complete masonry families, carved friezes, bronze pillars and grilles, aurorite glass/panes, sun/moon/aurora mosaics and animated cage lanterns.
- 40 corresponding crafting/stonecutting recipes and 13 recipe-book unlock groups, discoverable through inventory changes. The complete candidate contains 75 registered block IDs.
- Four new frontier wildlife species: Crystal Moth, Glassfin, Winter Hare and Cloud Ray. Eight persistent species slots are tied to appropriate generated landmarks. The existing six species remain available.
- Refined quest HUD route selection and particle settings, frontier road grading and wayfinding, old fixed-biome exploration fallback, resident offer migration, dungeon loot and equipment/encounter balance.
- The six original Lower Agartha enemies now have additional player-kill rewards in their original encounters; repeat reward paths and unrelated summoned mobs are constrained. Star dust production now converts four star sand and one aurorite shard into four dust.
- New and refreshed original pixel art, including higher-resolution UV artwork for the four new species. The public fictional Polar Ultra 01 can remains unchanged.

## Exact artifact

- Filename: `agartha-1.0.0-rc.1.jar`
- Size: **5,734,203 bytes**
- SHA-256: `8567a897fc4e7e9f51e40efb90b046fa0c538c03d4fd723d6e78387a24a25ceb`

The final GameTestServer profile used a byte-identical JAR. Verify a downloaded artifact on Windows with `Get-FileHash .\agartha-1.0.0-rc.1.jar -Algorithm SHA256`.

## Verification

| Check | Result | Scope |
| --- | --- | --- |
| Gradle wrapper build | PASS | Exact pinned Java/NeoForge build, package generated successfully (7 seconds, reusing cached setup) |
| Full NeoForge GameTestServer regression suite | **57/57 required tests passed** | Actual headless Minecraft runtime with isolated QA fixture mods; test time 148.56 seconds, total Gradle run 2m48s |
| Decor registry/loot/recipe book | PASS | 27 real block/item registrations and loot; 40 real recipe registrations, 13 advancement groups, actual vanilla inventory menu unlocks, negative control and repeat checks |
| Four new frontier species | PASS | Eight registered habitat slots 200–207, immediate roost/phase NBT, full-water/shallow-water fish checks, stable UUID persistence; controlled headless actor/chunks, not a manual client wildlife expedition |
| Route grading | PASS | Controlled headless profiles with seeds 2029, 732091 and 314159; reported maximum adjacent grade one block across checked columns |
| Combat/equipment | PASS | Real directional shield control and area-hazard damage (8.0 bare versus about 2.24 in guardian armor in the fixture), plus existing boss/gear regressions |
| Prior progression, nested travel, events and persistence | PASS | Existing required headless checks; some simulated client-ready acknowledgement, warmed chunks or seeded event states. Not a complete ordinary-client walkthrough |
| Packaged resource and privacy audit | PASS | ZIP CRC; 1,186 file entries, 826 JSON plus four animation metadata files, 164 PNGs, 139 recipes, 456 matching localization keys and zero reported static audit errors. No QA fixture or private overlay shipped |
| Extra actual frontier route and shrines | **2/2 PASS** | Headless seed 0, 1,792 generated FULL road-center columns; zero bad columns/steep joins, 111 marble ramp columns; both wayside shrines at x = -648/+648, z = 24 generated with star mosaic centers at y = 90/91 and two real lantern/pedestal endpoints each. Test time 108.66s |
| Extra legacy fixed-biome progression | **3/3 PASS** | Actual test-generated old fixed-biome terrain and chest; VI then VII accepted for eligible survival actor, wrong terrain/location/order rejected; shield hazard also tested. Test time 7.563s; not an actual older player save |
| Extra structure-enabled city comparison | **2/2 PASS** | Seed 0, 32 overlapping chunks, 64 structure references and 32 dual overlaps; sampled actual block-content hash `-5971284116305342902`, identical to the 0.13 baseline. Test time 34.18s; does not establish resident population equivalence |
| Comparable generation timing | **2/2 PASS** | Structure-disabled seed 0, same headless fixture on 0.13 and this candidate; test time 82.26s. Actual timings below. Single run per artifact, no statistically demonstrated improvement or FPS claim |
| Ordinary-client visual/animation, complete new routes and FPS/frame time | NOT RUN | No manual gameplay or visual rendering verification of this candidate is claimed |
| Real connected multiplayer clients / all old-world variants | NOT RUN | The headless tests use controlled/mock players; do not treat them as normal multiplayer or universal save compatibility |

The final regression output reported “All 57 required tests passed,” “BUILD SUCCESSFUL,” and saved all tested dimensions. These extra runs are distinct from the 57/57 suite; their counts should not be combined into a larger unique-suite claim. Some fixtures simulate a server-side player and deliberately arrange conditions for deterministic checks. The public checkout does not yet include every isolated QA fixture; the 57/57 records that completed run, not the result of a generic source checkout or build-only CI.

## Comparable headless timing observations

The same controlled structure-disabled seed 0 fixture measured generation of 32 city overlap chunks, the tested junction sites, a save, and elapsed wall time across 100 accelerated GameTest ticks. The separate structure-enabled test measured the actual city overlap chunks. These are one measurement per artifact, not a repeated benchmark.

| Measured interval | 0.13.0 | 1.0.0-rc.1 |
| --- | ---: | ---: |
| 32 city overlap chunks, structures disabled | 32,779 ms | 32,571 ms |
| Junction generation | 23,133 ms | 23,174 ms |
| Save interval | 70 ms | 103 ms |
| 100 accelerated GameTest ticks | 219 ms | 116 ms |
| Structure-enabled 32-chunk city overlap | 32,242 ms | 33,564 ms |

The sampled disabled-structure city block hash was also identical (`3210648233726680314`); obstructing posts at the sampled old lane positions changed from 15 to 0 (intentional relocation away from the routes, not removal of all waymarks). The independent raw base-terrain profiles for seeds 2029, 732091 and 314159 kept maximum step 2 and steep-join counts 52, 44 and 43 respectively. The final graded profiles had maximum step 1 and zero steep joins for all three seeds; the separate seed 0 road test verified 1,792 actual generated FULL route columns.

These results establish equivalence of the sampled city blocks and improved tested road clearance, **not an overall performance improvement**. A single accelerated tick interval is not normal server TPS/MSPT, and no client FPS, frame time, heap peak or timing variance was measured. The structure-enabled sample was slower. No statistically supported speedup is claimed.

## Known limitations and safe upgrading

- Back up existing worlds. Added generated content does not retroactively regenerate existing chunks. Newly registered blocks/entities are not safe to use in a downgraded world.
- The quest fallback for certain old fixed-biome locations requires standing on valid old terrain at the designated bearings; it is not a blanket biome bypass.
- Natural encounters, improved artwork and client graphical effects still need ordinary-client verification; static texture/UV checks are not render tests. No FPS or frame-time improvement is claimed.
- The four extra species have finite habitat slots, not a new unlimited natural-spawn system.
- Release candidates may change before stable 1.0.0. Use only one Agartha JAR per matching Minecraft/NeoForge profile.

See [CHANGELOG.md](../CHANGELOG.md) for historical versions and [CONTRIBUTING.md](../CONTRIBUTING.md) for the verified-release policy. This prerelease tag must match the exact tested source commit.
