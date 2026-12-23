# Agartha: art-direction and visual QA standard

This is the project art standard adopted after the 0.11 first texture pass was rejected for generic/recoloured-looking sprites. Visual quality is a separate release condition from Java/Gradle/GameTest success.

## Design language

- Arctic ivory, silver and deep ultramarine establish the identity; solar gold, muted turquoise and astral violet indicate function. Maintain readable dark undertones and selective highlights; avoid blanket cyan saturation.
- Distinguish material by construction and silhouettes, not colour alone. Polar gear uses irregular ivory fur, warm leather straps/buckles and lamellar silver. Solarite uses articulated warm ivory metal and sculpted gold rails. Aurorite uses faceted cyan crystal on dark navy. Guardian gear is heavyweight dark steel with layered plates, rivets and gold rails. Astral fabric is asymmetric and purple-black with restrained celestial embroidery.
- Weapon silhouettes must be individually legible at native inventory size: long ivory blade with sun crossguard; icy crescent spear; curved crystal bow; heavy three-plane hammer; long teal crystal staff; hooked twilight dagger; beveled round solar disk shield.
- Machines read as physical structures rather than interchangeable GUI icons: recessed furnace opening/crucible, carved marble altar with crystal socket, copper/bronze resonator with coherent energy channels and visibly larger active-state change.
- Natural ores use irregular clusters/veins in host rock with local edge shadow, not identical jewel stickers. Item minerals have sharp facets; metals have plane changes, cast shadows and small highlights; liquid/glass has a meniscus and reflections.

## Production and compatibility

- Blocks retain the project's native 16×16 pixel dimensions. Standard gear/material inventory textures are 32×32. Armor textures are 128×64 (2× logical 64×32 humanoid UV), both humanoid and humanoid_leggings. Entity meshes use their exact generated model atlas dimensions.
- Inventory art requires intentional silhouette, non-antialiased binary alpha and limited hue-shifted shade clusters. Use generated art as visual reference or original source only after individually separating shapes, fitting them to the intended texel grid, quantizing and manually checking/correcting. The 0.11 R2 inventory source matrices are retained in tools/FrontierArt011R2Sprites.json. The 10 worn UV maps are independently drawn by exact cube-face rectangles in tools/FrontierArt011R2.py; they are not resized inventory images or unverified AI atlas output.
- Use only original or appropriately licensed asset pixels. Vanilla assets are visual-language/API references, not copied texture bytes. Do not silently overwrite ordinary Agarthan resident skins or existing registry IDs. Model JSON, atlas dimensions, save-compatible IDs and mechanics remain separate from visual replacement.
- Entity silhouettes must remain recognisable from 3/4 and side angles. Verify each model face has correct UV, orientation, deliberate material and expected alpha; translucency only where intentional. No unrequested global shader override, photo overlay or blur.

## Release gates

1. Compare R1/R2 at original 16px inventory display on light and dark backgrounds, then at 32px enlarged without smoothing. Each major object must be distinguishable by construction, not only title/palette. Avoid overly thick uniform outlines, repeated stripes/identical frame symbols, procedural noise and isolated speckle.
2. Check exact asset name/path, model chain, dimensions, opacity/transparent gaps, UV bounds and overlap, active/idle variants and SHA manifest. Preserve unrelated source assets and real saves.
3. For armor verify helmet face opening (or intentional closed visor), shoulders/chest front/back, waist, articulated legs and boots. Static UV face projections are labelled as such; they do not prove actual game rendering. Actual normal Minecraft client player captures should show front/side/back and held weapons in first/third person, equipped gear, shield raised, bow drawing, and the machines placed in normal light; no shaders required.
4. For mobs preview textured actual geometry in front + side/3/4, especially face/eyes, broad silhouette, joints and active shape. In-game captures of command-summoned fixtures verify renderer appearance only, not natural behaviour; test normal spawning separately.
5. For 0.13 check shader compile/log, ordinary upper Agartha sky, each event state, fade/reset when returning to other dimensions, no flicker or unintended effect while submerged/blinded. Shader-only appearance is not proof of server mechanics.
6. Do not present generated concepts, enlarged sprites, UV sheets, offline model projections or static asset inspections as screenshots from Minecraft. State runtime failures and limitations explicitly. Preserve user active profile/saves and avoid launching visible clients without approval.

## 0.11 R2 evidence

The original 0.11 R1 asset manifest was preserved. R2 replaces 66 exact PNGs in place with unchanged dimensions and binary/opaque alpha as appropriate. All 66 visible-pixel union hashes differ and all 77 R1 JSON definitions/models remain byte-identical. Independent energy and artifact redesigns plus the native equipment remaster are consolidated in build/qa011-art-r2/all-66-r2-manifest.json. The all-assets-r1-r2.png and worn-r1-r2.png are verified static comparative previews; they deliberately do not claim in-game lighting/render correctness.

