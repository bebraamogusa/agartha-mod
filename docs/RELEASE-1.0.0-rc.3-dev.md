# Agartha 1.0.0-rc.3 — development candidates

The public GitHub release remains rc.2. This candidate consolidates the previously tested development content and responds directly to a player's ordinary playthrough feedback. It is not a stable release and has not been published.

## Gameplay and content
- See [the complete quest route](quest-service-route.md). The story retains all existing advancement IDs; investigation and calibration provide local alternatives to needless travel. Original long-distance route remains legal. No existing player advancement reset. Physical defense activation and discovered service transit replace command-only navigation. The journal includes context instead of only a direction and uses actual surface coordinates for the defense field.
- Each solar arena has a distinct readable architecture and floor motif, with improved lighting and preserved challenge/exit nodes. Existing chunks are not regenerated. Old cubic arenas remain functional and no world is destroyed or rebuilt automatically.
- Helion has solar cross and expanding annular flare; Skald has sweeping frost walls and directional frost wake; Nameless has cone scythe and two-stage eclipse safe lanes. Warning geometry matches hit geometry, distinct cue assets and shaders, windup and recovery windows; no automatic damage inflation or unfair full-screen effects. Bosses preserve ownership and prior save compatibility. Essential attack cues remain in reduced/off modes.
- Equipment uses vanilla-native held/draw/block poses with original art; native spear/shield special renderers keep their custom silhouettes. Armor atlas edges revised. Public can remains fictional Polar Ultra 01, private real-brand pack excluded.
- Existing star field texture repaired at its baked horizontal discontinuity; Starfall gradient now fades smoothly at its range boundary.

## Verification before combined candidate
Independent stages: real quest I–X on natural seed-zero ordinary server through actual survival interactions (QA teleport and initial supplies/trader; not a blind manual walk), real official XI defense / Skald transit / return and older partial state, real R4 field height check; three generated solar arenas and lower dungeon geometry/lighting (actual GameTests and saved chunk evidence); native item codec/model bake and SDK compile; boss models/UV/particle shader compile/link on actual software GL. Actual combined final JAR needs its own dedicated regressions and ordinary graphical client captures. Source and logs are recorded separately. Do not equate static or geometry probes with playing through all bosses. No FPS or complete visual acceptance claim.

Dev.2 additionally carries remaining server warning duration in the existing particle vector auxiliary so stale warning/safe marks expire before the next compound stage. No new network payload or registry ID.

Dev.3 adds visual corrections from real client feedback: three original weapon textures and two native model refinements; distinct elongated high-contrast ground telegraphs aligned with authoritative server tangent, no new packet/registry. Actual client acceptance pending.

## Dev.4 source-only checkpoint
Seven original civic building blocks, serialized palette 2 for new city starts, new cultural palettes for generated structures, and the polar spear cutout head are staged in source. Previous palettes and interaction markers remain supported. Existing generated chunks are not changed. No build, client, server or GameTests were run for this checkpoint; the previous dev.2 exact artifact is independently verified, and dev.3 was only built. Dev.4 must be compiled and tested on disposable worlds after the owner resumes testing. No stable release or release JAR exists for this checkpoint.
