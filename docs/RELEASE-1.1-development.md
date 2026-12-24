# Agartha 1.1.0-dev.3 — development checkpoint

**Not a public release or stable build.** Public release remains 1.0.0-rc.2. Exact Minecraft 26.1.2 / NeoForge 26.1.2.109 / Java 25 / Gradle 9.2.1; do not install different JARs simultaneously. This is a new development candidate; results for its predecessor and independently tested patches are not automatically results for this combined JAR.

## Content and behavior
- New distant terrain: coherent seeded climate mosaics, terrain slopes and 3D caves; authored city, roads, fixed anchors and old chunks retained. Floating islands are irregular, independently placed, and tapered at climate/vertical edges. New terrain beside older terrain may have seams; no retrogen.
- Five natural marked caches + [Expedition Journal](expedition-journal.md); [Echo Stations](echo-stations.md) offer optional lore and individually tracked one-time rewards. Neither bypasses the existing 13-chapter story.
- Sparse native wildlife in newly generated eligible provinces, at most one deterministic entity per selected chunk, game rule respected. Existing fixed habitats remain. No ongoing global respawn ledger or forced chunk generation.
- Holding relevant supplies opens the existing resident market. Crouch with berries for the gardener contract; ordinary berry-to-honey exchange remains. `/agartha supplies` explains materials for repairing the lower forge, and `/agartha sun` updates next unmet objectives. Challenge failures explain location/rune/difficulty/progression/loading/cooldown without changing mechanics.
- Updated weapon idle/charge/block presentation, shield grip, three matching item sprites, polished fictional public can geometry and metal atlas. Private real-brand references are excluded. Existing optional effect modes and transition illustrations remain; Starfall phase continuity corrected.
- No arbitrary combat-stat or price changes. Balance needs ordinary survival encounter timings and broader playtest feedback, not fabricated DPS.

## Evidence available before exact final candidate QA
- Prior exact 1.1 visual-polish `7e2e43249a63dbef7e9df2e5897eb4cee05b36f6eb903ee39198d6bff4acc445`: 11/11 new official server tests + 69/69 historical tests after migrating obsolete test assumptions (original failures retained). Real same-UUID save/eject/login, old protected anchors, five cache types, two Echo sites and combat packet checks. Actual ordinary client in isolated profile captured entry, scenery, all five cache GUIs, journal, Echo and combat effects; owner rejected previous weapon aesthetics. Not proof for the final candidate.
- Isolated economy/forge patch: original 1/3 vs patched 3/3 official GameTests; actual six vanilla menu trades and material-count messages. Isolated solar guidance patch: original 1/3 vs patched 3/3 official GameTests; actual server-player command messages and refusal state. Seeded advancement fixture isolates states, not full natural route.
- Wildlife: actual server 3/3 + 2/2 aquatic tests in isolated candidate, six newly generated species, saved entity UUIDs, home/roost and NBT, rule-off negative control. No process restart for aquatic test unless later recorded. No long-term population stress claim.
- Optimized density: 61,440 actual NoiseChunk values bit-identical, 100,000 sampled scalar tuples equal, three seeded fields unchanged; controlled calculation timing ~5–17% faster, not client FPS or whole-chunk latency. Island edge probe at seed 0 observed 110→0 facing cliffs ≥10 blocks at tested site, old/new protected anchors equal. Visual check of actual new candidate still required.
- Fabric 26.1.2 development baseline 16/16 official KnotServer; NeoForge 26.4.1 development baseline 4/4 official GameTestServer. Separate source/loader artifacts, not yet synchronized to all final changes and no graphical parity claim. NeoForge 1.21.1 under development.

## Final acceptance still required
- Exact merged JAR build/SHA, static package check, full server suites, ordinary client with new weapon poses, new island silhouette and six sky/FX modes, transitions, reload, and older save copy. Full natural 13-chapter playthrough, independent client visual approval, real multiplayer and measured FPS are outstanding unless explicitly recorded in a subsequent exact-candidate QA report.
- No public release before acceptance, no private label art or test worlds in GitHub assets.
