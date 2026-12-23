# Agartha GLSL verification (Minecraft 26.1.2 / NeoForge .109)

This is an opt-in, project-local shader check. It needs Python 3.11+ and a verified Khronos **glslang** executable. It never installs software, downloads assets, launches Minecraft, starts Gradle, or changes any shaders.

## Workflow

1. Edit shaders under `src/main/resources/assets/agartha/shaders/` and register a custom RenderPipeline, never override global vanilla shaders. Identify the vertex and fragment IDs from the actual pipeline.
2. Use a resource-bearing Minecraft 26.1.2 game/merged JAR. The default is the project's existing NeoForge `build/moddev/artifacts/minecraft-patched-26.1.2.109-merged.jar`; an explicit `--mc-jar` must contain the matching `version.json`. The report records its SHA-256. No download is performed by the script.
3. Obtain a validator from the [official Khronos project](https://github.com/KhronosGroup/glslang) or its [release page](https://github.com/KhronosGroup/glslang/releases). Keep it in an ignored build directory or point to a trusted existing install. Pin an executable hash with `--validator-sha256` for repeated checks. The rolling `main-tot` asset changes, so verify the current published archive SHA-256 before extraction; do not treat an old digest as a universal latest checksum.
4. Run from the repository root:

```powershell
python tools/route-qa/check_shaders.py --self-test
python tools/route-qa/check_shaders.py --validator path/to/glslang.exe --pair minecraft:core/position_tex_color agartha:core/aurora
```

Add the actual transition pair (same vanilla vertex, Agartha fragment) once it exists:

```powershell
python tools/route-qa/check_shaders.py --validator path/to/glslang.exe --pair minecraft:core/position_tex_color agartha:core/aurora --pair minecraft:core/position_tex_color agartha:core/transition
```

Use a new report directory if repeating rapidly: `--out build/route-qa/shaders/rc2-check1`. Use `--mod-jar build/libs/agartha-1.0.0-rc.2.jar` after packaging to check packaged shader bytes instead of source. Add the actual pipeline's `--define NAME` or `--define NAME=VALUE` flags; use separate invocations when pipelines have different defines. A partial selection requires `--allow-partial`; the report identifies unpaired custom stages.

For import/asset inspection without a validator, explicitly use `--preprocess-only`. That is **not a compile or link test**.

## What is actually checked

- Source resolution mirrors the current Minecraft 26.1.2 `ShaderManager.createPreprocessor` and `GlslPreprocessor` resource conventions: angle imports resolve to namespace's `shaders/include` (default namespace Minecraft); quotes resolve relative to the original shader directory with nested relative context; imports are included once per stage; imported `#version` is promoted into the root and suppressed inside imports; source-number `#line` markers are restored. The tool supports standalone directives, including comments. Malformed/unsupported directives, missing resources, cycles and escaping paths fail closed. It is an independent verifier, not Mojang's Java preprocessor or live resource-pack stack.
- Each actual .vsh/.fsh is expanded into a .vert/.frag artifact with source hashes and dependency/source-number map.
- Khronos reference syntax checks run for each stage, followed by `glslang -l` on the real pair. Deliberately **no** `-G`, `-V`, `--target-env`, or SPIR-V generation flags: Minecraft uses OpenGL source shaders, not Vulkan/GL-SPIR-V binaries.
- A report is stored under `build/route-qa/shaders/`, with command arguments, full compiler output, validator binary SHA-256 and version, Minecraft JAR hash, source/import hashes, stage results, coverage and link status. Exit 0 = selected static checks (or explicitly requested preprocessing) pass, 1 = stage/compile/link failure, 2 = blocked configuration/coverage/validator. Any partial check is labelled as such.

This does **not** prove driver-specific compilation, resource reload, Java pipeline state, UBO/sampler binding, actual pixels, GPU timing, atmosphere or post effect quality. Verify those in a normal Minecraft 26.1.2 client: fresh profile, no competing resource packs, enter and return, observe both shader pipelines, check the game log for compilation/link/pipeline errors, compare frames and performance, test reduced effects and graphics settings. Do not equate static GLSL PASS with client PASS.
