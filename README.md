# Agartha

[![Build](https://github.com/bebraamogusa/agartha-mod/actions/workflows/build.yml/badge.svg)](https://github.com/bebraamogusa/agartha-mod/actions/workflows/build.yml)

An atmospheric exploration and adventure mod for Minecraft Java Edition. Journey into a fictional hidden civilization beneath the world: follow an illuminated ice causeway to a monumental citadel, meet its inhabitants, restore forgotten machinery and uncover the mystery of its inner sun.

**Current version: 1.0.0-rc.2 (pre-release) · Minecraft 26.1.2 · NeoForge 26.1.2.109 · MIT**

[**Download RC2 JAR (pre-release)**](../../releases/download/v1.0.0-rc.2/agartha-1.0.0-rc.2.jar) · [All releases](../../releases)

> **Development branch: 1.0.0-rc.3-dev.4 (source-only, untested, not released).** Includes natural outer-frontier terrain, wildlife, marked survey caches, expedition journal and Echo stations, more contextual quest/market guidance, and updated item/weapon presentation. Do not mix the development build with RC2 or ports. [Development notes](docs/RELEASE-1.0.0-rc.3-dev.md).

## What is inside

- Three connected dimensions: Agartha, Lower Agartha and the Solar Core.
- An inhabited arctic city with markets, ten resident professions, monumental architecture, a garden, an archive and a structured story.
- Five frontier regions: Silver Forest, Crystal Caves, Frozen Lake, Solar Fields and Floating Islands.
- Ten friendly or neutral animal species, including four new frontier species, plus six hostile creatures in the underground chapters.
- Original architectural blocks (including 27 new decor IDs), minerals, energy machinery, tools, weapons, armor and artifacts.
- Thirteen narrative chapters, three major boss encounters and five timed world events.
- A star-filled custom sky with three animated aurora ribbons, five world-event variations, three contextual particle types and distinct illustrated entry/return transitions; English and Russian localization.
- Five additional scenic frontier decorations in newly generated chunks, plus more efficient terrain generation and client route planning.

Agartha is a fictional adventure inspired by subterranean-world literature and modern hollow-world imagery. It is not a historical or geographical claim.

## Install and play

1. Install Minecraft Java Edition **26.1.2** with **NeoForge 26.1.2.109**. Use Java 25; keep the server and client on matching versions.
2. Download `agartha-1.0.0-rc.2.jar` from the [GitHub Releases](../../releases) page and put it in your profile's `mods/` directory. No separate shader pack or additional mod is required by the declared dependencies.
3. Start with a new world, or back up an existing world before upgrading. In a survival crafting grid combine a glass bottle, sugar, a snowball and an amethyst shard to craft **Polar Ultra 01**. Drink it to enter Agartha.
4. Follow the lights to the settlement. Use `/agartha quests` for the journal, `/agartha frontier` for directions and `/agartha reputation` to check your standing. The deeper story is introduced as you progress.
5. Use `/agartha return` to leave the current realm safely when eligible. From Lower Agartha or the Solar Core it returns you to the preceding realm first, without overwriting the original surface return point.

The public can is the fictional **Polar Ultra 01**, not an official energy-drink asset. This project is not affiliated with Mojang, Microsoft, NeoForged or other rights holders.

### Compatibility

The mod targets the exact Minecraft version above. Do not mix JARs from different releases in one profile. New terrain, ores and generated structures appear in newly generated chunks; existing terrain is not retroactively regenerated. Back up saves before upgrades and do not downgrade a world after entering new dimensions or using new registry content.

This is a **1.0.0 release candidate**, not stable 1.0.0. The exact artifact passed 62 required headless GameTests and the two packaged GLSL stage pairs passed static syntax/link checks. In controlled three-run headless comparisons against RC1, the exact final artifact reduced median cold city generation from 33.086 s to 7.228 s and junction generation from 23.286 s to 5.051 s, with identical checked terrain. This is not a client FPS or general server performance claim. Ordinary-client visual verification, a full updated client route, and comprehensive old-world/multiplayer compatibility checks remain outstanding. Extra headless side checks are reported separately. See [1.0.0-rc.2 verification and limitations](docs/RELEASE-1.0.0-rc.2.md) before reporting compatibility.

## Build from source

Install a Java 25 JDK and use the included Gradle 9.2.1 wrapper. From the repository root:

```powershell
.\gradlew.bat --version
.\gradlew.bat build --stacktrace
```

On Linux/macOS, substitute `./gradlew` for `.\gradlew.bat`. The output is `build/libs/agartha-1.0.0-rc.2.jar` for this checkout.

For local development, `runClient` and `runServer` are available through the wrapper; use a disposable profile/world, not your personal saves. The project declares a GameTestServer run configuration. The full historical regression suite was run using additional isolated QA fixtures; a clean source checkout and a successful compilation are **not** by themselves proof that all 62 checks have run. An opt-in [portable headless smoke suite](tools/route-qa/public-smoke/README.md) and [shader validator](tools/route-qa/SHADERS.md) are available, separate from the full historical suite. GitHub Actions runs a pinned build-only check on main and pull requests; gameplay verification and release approval remain manual.

- [Release candidate verification](docs/RELEASE-1.0.0-rc.2.md)
- [Changelog](CHANGELOG.md)
- [Contributing and release policy](CONTRIBUTING.md)
- [References and asset provenance](docs/REFERENCES.md)
- [Art-direction notes](docs/agartha-art-style.md)

## По-русски

**Агарта** — атмосферный мод о вымышленной подземной цивилизации. Исследуйте ледяную столицу, её жителей и пять удалённых регионов; развивайте репутацию, восстанавливайте древние технологии и постепенно раскрывайте историю из тринадцати глав. Последние главы ведут в Нижнюю Агарту и к Солнечному Ядру.

Для Minecraft Java 26.1.2 нужен NeoForge 26.1.2.109. Установите один JAR в папку `mods` выбранного профиля. Создайте Polar Ultra 01 из бутылочки, сахара, снежка и осколка аметиста, выпейте напиток и следуйте по освещённой дороге. `/agartha quests` открывает журнал, `/agartha frontier` подсказывает направления, `/agartha return` помогает вернуться. Перед обновлением сделайте резервную копию мира.

Версия 1.0.0-rc.2 является предварительной: 62 обязательных серверных GameTest пройдены, статическая компиляция и линковка двух пар GLSL прошли, но полноценная визуальная проверка в обычном клиенте и замеры FPS ещё не выполнялись.

## License

The project's original source and assets are provided under [MIT](LICENSE). Upstream NeoForge template components retain their [original template license](TEMPLATE_LICENSE.txt). Minecraft, NeoForge and their respective assets and tooling are governed by their own licenses; no third-party game assets are relicensed here.
