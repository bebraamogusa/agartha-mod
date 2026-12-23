# Agartha 0.13.0 — Solar Core

**Minecraft 26.1.2 · NeoForge 26.1.2.109 · Java 25 · Gradle 9.2.1**

Agartha expands beyond the inhabited ice capital and Lower Agartha: the final three chapters, three solar-core encounters, legendary rewards, five dynamic world events and layered return passages now complement the existing city and frontier.

## Artifact

- Filename: `agartha-0.13.0.jar`
- Size: **5,569,703 bytes**
- SHA-256: `f3b56dc68ce374c95a193f1aecc14468b300dbd2f783f6b6e828803c928d6835`

The exact byte-identical JAR was used for the final headless regression run. To check a downloaded artifact on Windows: `Get-FileHash .\agartha-0.13.0.jar -Algorithm SHA256`.

## Verification

| Check | Result | Scope |
| --- | --- | --- |
| Gradle wrapper build | PASS | Exact pinned Java/NeoForge build, package generated successfully |
| NeoForge GameTestServer with isolated QA fixtures | **50/50 required tests passed** | Actual headless Minecraft runtime; included older regressions and all new registered checks. Test run took approximately 82 seconds. |
| Generated lower/core dimensions and encounter routes | PASS | Actual generated chunks and traversable route checks; controlled test actors |
| Nested travel, return data and progression | PASS | Actual server transfer with warmed target chunks and simulated client-ready acknowledgement; original surface return preserved |
| Combat, city defense, boss rewards and world events | PASS | Actual server APIs, item drops, effects and advancements; some states/timing initialized deliberately for deterministic tests |
| Archive integrity and resource references | PASS | Static packaged audit; not a substitute for in-game visuals |
| Ordinary-client visual walkthrough of the new 0.11–0.13 content | NOT RUN | Client render appearance, shaders, audiovisual boss feedback and a complete manual expedition require follow-up |
| All cold internal passages in an ordinary client, and a final 0.13 upgrade of an older normal save | NOT RUN | Earlier 0.10 client/isolated-copy checks do not establish this broader claim |

The final GameTestServer output reported “All 50 required tests passed” and “BUILD SUCCESSFUL.” All covered dimensions were saved cleanly. The JAR was audited independently for CRC, JSON/resource references and identity. The public checkout does not yet include every isolated historical test fixture; the 50/50 statement records that specific completed run, not the result of a generic clean checkout or CI compile.

## Known behavior and limitations

- The Light Eater applies perceived darkness; it does not physically destroy or extinguish lamps. Crystal Spider traps apply slowing effects without permanently placing ice blocks.
- Skald's decorative tail is not a separate multipart hitbox. The Sun Festival includes a trade and atmospheric effects, not a temporary decorated building.
- Boss/event visuals and full manual combat balance remain to be checked in an ordinary client.
- New generated content does not retroactively replace old chunks. Back up existing worlds before upgrading; old or custom world configurations may not include the new generation.
- Never mix the JAR with another mod version in the same profile or downgrade a save containing newer registered content.

See the [changelog](../CHANGELOG.md) for historical development versions. This release's tag should point only to its matching source commit.
