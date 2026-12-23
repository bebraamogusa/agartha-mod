# Contributing to Agartha

Thank you for helping improve the mod. English and Russian reports are welcome.

## Report bugs

Please provide the mod, Minecraft, NeoForge and Java versions; your operating system; reproduction steps; expected and actual behavior; and a **sanitized**, relevant log excerpt. For world generation, include a seed, coordinates and whether the area was generated before the upgrade, when safe to share. For visual issues, include a screenshot if possible.

Do not upload your private world, player data, full launcher logs, access tokens, account details, local paths or proprietary reference images. If a world is needed to reproduce a bug, use a minimal disposable test world.

## Changes and review

- Build using the pinned Gradle wrapper, Java 25 and the versions in `gradle.properties`. Explain any proposed platform or dependency change.
- Preserve existing registry IDs, advancement criteria, saved-data keys, and player return coordinates. Design explicit migrations for incompatible changes. Never overwrite existing worlds or rebuild already-generated chunks silently.
- Keep gameplay server-authoritative, bound chunk loads and spawning, and avoid permanent force-loaded chunks. Test disconnect, reload, death, invalid requests and duplicate interactions as applicable.
- Keep common/server code free of client-only classes. Verify the actual model, texture, recipe and loot paths and maintain matching `en_us` and `ru_ru` localization.
- Use only original or appropriately licensed asset pixels, sound and text. Document the provenance; a reference image is not permission to redistribute it.
- Add a reproducible regression test for gameplay bugs when feasible. Write any external fixture so it only acts in a disposable QA profile, never a personal world.

## Verified-release policy

Git commits and successful builds are not automatically releases. The public release process is a deliberate gate:

1. Choose a version and freeze the exact source candidate. Review the diff, preserve prior release binaries and audit registry/world compatibility.
2. Run `gradlew build --stacktrace` and required server/GameTests with an isolated profile. Record the registered test names, expected result, actual result and failures. Missing fixtures, zero executed tests or a green compilation alone do not count as a gameplay pass.
3. Run ordinary-client smoke tests for the changed route, UI, assets and effects; test save/reopen and relevant upgrade copies. Add dedicated-server/client coverage as appropriate. If a check cannot be done, explicitly document the limitation and keep any release that lacks required feature coverage clearly identified as a development/pre-release build.
4. Audit the candidate JAR: metadata version, valid archive, resource/model/texture/recipe/loot references, server-side classloading and absence of QA-only files, private assets or credentials. Verify the bytes of the JAR actually used for tests are the bytes being released.
5. Prepare a changelog, exact filename, byte count and SHA-256, commands/results and known limitations. Review the staged publication allowlist; do not stage the entire working directory blindly and do not upload logs, caches, personal profiles or save folders.
6. Only after the required verification passes and the maintainer approves, tag the exact matching source commit (e.g. `v0.13.0`) and attach the already-verified JAR to its GitHub Release. Never move a published tag, replace its JAR silently, or create an older tag that points at newer source. A correction gets a new patch version and its own verification.

Run a standard build from the repository root using the included wrapper. Historical regression-suite runs used dedicated isolated fixtures; publish or document a portable fixture before claiming a new contributor can reproduce the complete suite from a clean checkout. GitHub Actions verifies compilation/build only. The maintainer runs isolated gameplay checks manually and publishes releases only after the verification gate. The workflow never publishes a release.

## Public repository hygiene

This repository publishes runtime source/resources, build configuration, curated documentation and explicitly reviewed helpers. Local development notes, test logs, saved worlds, private branded overlays, external development tool clones, caches and credentials remain outside version control. The original Agartha can art in the public runtime is a fictional design.
