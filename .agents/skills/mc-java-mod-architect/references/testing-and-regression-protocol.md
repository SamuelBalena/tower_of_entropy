# Automated Testing and Regression Protection Protocol

This protocol exists to stop silent regressions (for example, a `/kit` command granting armor and weapons stopping working after unrelated features are added) and to prevent skipping tests or running only a subset of them.

## 1. Core Mandate: Zero Unprotected Features

- **Tests are part of the implementation, not a follow-up task.** Never write production code without the matching automated tests in the same turn/commit.
- **Never trust memory or "looks right."** A feature that matters to gameplay is only guaranteed to stay alive if an automated test fails the moment someone breaks it.
- **No silent "done" reports.** Never declare a task finished or stable if:
  - Tests were not written for the new/changed behavior.
  - Only a single test class was run instead of the full suite.
  - Any test failed, was `@Disabled` without explicit user approval, or was skipped.
  - An environment limitation prevented running Gradle/GameTests (in that case, state clearly what could NOT be executed and give the exact command the user should run).

## 2. Testing Pyramid for Minecraft Java Mods

Choose the lowest layer that genuinely verifies the behavior, and combine layers when a feature touches both math and Minecraft runtime wiring.

| Layer | Tooling | What It Must Verify | Speed |
| --- | --- | --- | --- |
| **1. Unit Tests** | JUnit 5 (no game boot) | Pure `domain/` logic: damage/XP/cooldown formulas, passive skill tree graph rules, kit item definitions, defensive config validation (bounds, `NaN`, `Infinity`, div-by-zero), edge cases (`0`, negative, null, empty, max cap, duplicate IDs). | Milliseconds |
| **2. Contract / Serialization / Resource Tests** | JUnit 5 (+ Fabric Loader JUnit if needed) | `Codec` / `StreamCodec` round-trips, default values for missing fields in older save schemas, deprecated ID migration/alias handling, registry ID consistency (lowercase, no broken references), `en_us.json` / `pt_br.json` translation key parity, packet size caps and invalid-input rejection. | Seconds |
| **3. Server Integration / GameTests** | Fabric GameTest (`fabric-gametest`) or NeoForge GameTest (`runGameTestServer`) | Real Minecraft world wiring: command registration and execution, `/kit` armor/weapon grants, block/item interactions, hoppers/pipes, entity damage/death/respawn persistence, `SavedData` dirty/reload behavior, loading older-version persisted payloads, Data Attachment copying, serverbound packet handlers. | Seconds to ~1 min |
| **4. Client / Multiplayer Smoke Checks** | Fabric `runClientGameTest` (if configured) or dedicated server boot check | Dedicated server startup without `net.minecraft.client.*` crashes, client-server packet sync, visual GUI/HUD checks (manual if headless client tests are absent). | ~1 to 2 min |

## 3. Loader and Version-Specific Setup Rules

Always check the project's `build.gradle`, `gradle.properties`, and loader metadata before writing or running tests. Do not assume task names from another loader or older version:

- **Fabric:**
  - Unit tests live in `src/test/java/` (JUnit 5; optional `fabric-loader-junit` when registries/Minecraft classes are needed).
  - Server GameTests live in `src/gametest/java/` with the `fabric-gametest` entrypoint kept in sync inside `src/gametest/resources/fabric.mod.json`. Run server GameTests via the project's configured Gradle task (commonly included in `build` or the Loom-configured GameTest task).
  - Client GameTests (when configured in Loom) run via `runClientGameTest`.
  - Remember Minecraft 26.x+ moved to unobfuscated Mojang official names and requires JDK 25+ for newer releases (such as Fabric 26.2); 1.21.x uses JDK 21 and Yarn or Mojang mappings depending on project setup.
- **NeoForge (1.21.5+ and 26.x):**
  - Uses data-driven `test_environment` and `test_instance` JSON definitions under `data/<modid>/test_environment/` and `data/<modid>/test_instance/`, NOT the legacy `@GameTestHolder` registration annotation.
  - Execute server GameTests via `./gradlew runGameTestServer`.
- **NeoForge (1.21.1 to 1.21.3 legacy):**
  - Uses annotation-based `@GameTest` with `@GameTestHolder(MODID)` or `RegisterGameTestsEvent` (never register a `@GameTestHolder` class a second time on the mod event bus).
  - Execute server GameTests via `./gradlew runGameTestServer`.
- **Forge / older versions:**
  - Verify the exact Forge MDK GameTest run config in `build.gradle` before assuming task names.

## 4. Mandatory Command and Kit Integration Testing

Commands (such as `/kit` granting full armor sets and weapons) are classic silent-regression targets: an item gets renamed, a Data Component changes, a registration hook moves, or a permission check breaks.

For every custom command in the mod, maintain an integration/GameTest that verifies:

1. **Registration check:** The command literal exists in the server's Brigadier command dispatcher with the intended permission level and argument structure.
2. **Execution success:** Executing the command against a test `ServerPlayer` (check the exact dispatcher method signature for the target Minecraft version, since `performPrefixedCommand` and helpers can change across versions) succeeds without throwing exceptions or returning failure.
3. **Concrete outcome assertions:** Assert every expected result explicitly:
   - Exact items and counts were added to inventory or equipped slots (never empty/air stacks, never missing armor pieces or weapons).
   - Required Data Components, enchantments, attributes, or custom tags are intact on the granted `ItemStack`s.
   - Expected state changes (cooldowns, flags, mana, XP, `SavedData`) were applied.
4. **Edge-case checks:**
   - Full inventory behavior (drops safely or warns without crashing or silently losing items).
   - Insufficient permission rejection (non-OP player cannot execute admin/debug commands).
   - Invalid arguments fail gracefully with clear error feedback.
   - Re-execution / cooldown behavior works as designed.

## 5. Regression-First Bug Fix Workflow

Whenever the user reports that something stopped working or you uncover a bug:

1. **Write a failing test first** (unit or GameTest) that reproduces the exact broken symptom.
2. **Run it to confirm it fails for the right reason** (never fix blindly first and assume a green test actually exercises the bug).
3. **Apply the minimal root-cause fix** to production code.
4. **Re-run the new regression test plus the FULL test suite** to confirm the bug is gone and nothing else broke.
5. **Keep the regression test permanently** in a clearly named class/package (for example, `regression/` or next to the feature test) with a short comment naming the bug it prevents.

## 6. Critical Features Manifest (Anti-Breakage Contract)

Maintain a lightweight `docs/critical-features.md` (or a `@Tag("critical")` / `smoke` test suite) in every mod project listing every core feature that must stay working at all times, for example:

- Every public command (including `/kit` and OP-only debug/utility commands).
- All registered items, blocks, entities, armor sets, weapons, tags, and Data Components.
- Core RPG loops (skill tree activation, XP/leveling, damage/cooldown calculation).
- Config validation rules and safe fallback defaults.
- Persistence across save/reload, player death/respawn, and previous-version save migrations.
- Network packet round-trips and invalid-packet bounds checks.

Whenever a new feature is added, verify every item in this manifest still has at least one passing automated test.

## 7. Mandatory Full-Suite Execution Rule

Before finishing ANY task that touches Java code, resources, datapacks, Gradle, or registries:

1. **Run ALL configured test tasks**, not just `--tests SingleClass`:
   - Always run the full unit test suite (`./gradlew test`).
   - Always run the full server GameTest / integration suite configured for the loader (`./gradlew runGameTestServer`, Fabric GameTest task, or `./gradlew check` / `./gradlew build` when GameTests are wired there).
   - If the change touches client classes or assets and `runClientGameTest` exists, run it too.
   - If Gradle cannot run inside the current environment or fails to start, report the exact failure reason and list the exact commands the user must run locally.
2. **Report real test evidence.** Include in the final response:
   - Exact Gradle command(s) executed.
   - Pass / fail / skipped counts (or exact error line if something failed).
   - List of any new tests added (unit, integration/GameTest, regression).
   - List of what remains unverified automatically (for example, visual rendering, dedicated multiplayer server with real client, manual `/reload`, loading a backup save from a previous version).

## 8. Test Writing Quality Rules

- Use **Arrange-Act-Assert** structure and descriptive method names explaining behavior and condition (for example, `shouldGrantAllArmorAndWeaponsWhenInventoryHasSpace()`).
- Keep tests deterministic: avoid random seeds without fixing the seed, wall-clock `Thread.sleep`, or dependence on execution order between tests.
- Isolate state: clean up or use fresh test structures/entities/worlds so one passing test does not mask another failing test.
- Test boundaries explicitly: `0`, negative numbers, `NaN`/`Infinity` configs, empty collections, null inputs, max caps, duplicate IDs, full inventories, and missing optional fields in saved data.
- Never write "tautology tests" that only check `assertNotNull(new Object())` or mock away the exact logic you are supposed to verify.
- Do not swallow exceptions inside test code; let unexpected failures fail the test loudly.
- When a test fails after an unrelated edit, **fix the regression (or update the contract only if requirements intentionally changed)**; never delete, weaken, or `@Disabled` a failing test just to turn the build green.
