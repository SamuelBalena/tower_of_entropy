# Modern Java, Clean Code, and Pragmatic Clean Architecture for Mods

How to keep a Minecraft mod readable, testable, and maintainable for years without burying simple gameplay under enterprise boilerplate.

## 1. Modern Java Idioms (Java 21 / Java 25+)

Write idiomatic modern Java rather than Java 8-era boilerplate (while checking target JDK compatibility for the Minecraft version in use):

- **`record` for immutable data:** Use records for DTOs, network payloads, Data Component values, config snapshots, and calculated stat bundles. Records generate `equals`, `hashCode`, `toString`, and immutable fields automatically.
- **Immutability by default:** Prefer `final` fields, immutable collections (`List.of`, `Map.copyOf`, unmodifiable views), and value replacement over shared mutable state. Immutability drastically simplifies thread safety and prevents aliasing bugs.
- **`switch` expressions and pattern matching:** Use exhaustive `switch` expressions (with `sealed` interfaces/hierarchies for finite variants like skill node types or packet actions) and pattern matching `instanceof` to eliminate redundant casts and missing-branch bugs.
- **Structured SLF4J logging:** Pass parameterized placeholders (`LOGGER.warn("Invalid skill {} for player {} at {}", id, uuid, pos);`) instead of string concatenation so disabled log levels avoid allocation.
- **Dependency hygiene:** Periodically review `build.gradle` for unused, outdated, or transitive heavy dependencies. Avoid bundling libraries already provided by the loader or Minecraft.

## 2. Clean Code Guidelines (High Signal, Low Dogma)

- **Intent-revealing names:** If a variable or method name needs a comment to explain what it holds or does, rename it instead.
- **Small, focused units (heuristics, not hard laws):**
  - Reconsider splitting a method once it exceeds ~20-25 lines or mixes distinct concerns (for example, packet validation + combat math + spawning particles).
  - Reconsider splitting a class once it passes ~300 lines or handles unrelated responsibilities (for example, registration + rendering + persistence).
  - Keep method parameter lists small (~1-4 parameters); group related values into an immutable `record` instead of passing 6-8 loose primitives or booleans.
- **Flatten control flow:** Prefer guard clauses and early returns over deeply nested `if`/`else` blocks ("arrow code").
- **Command-Query Separation (CQS):** Keep query/calculation methods free of hidden side effects (reading cooldown or damage math should not silently mutate inventory, stats, or world state).
- **No magic numbers or dead code:** Extract tunable gameplay constants into named constants or data-driven configs (`Codec`/JSON). Remove commented-out code and unused imports/variables rather than leaving them "just in case" (Git preserves history).
- **Balanced DRY (avoid premature abstraction):** Remove duplication when the exact same business rule repeats across multiple places, but do not merge two unrelated features into a brittle shared helper just because three lines look similar today.
- **Comments and Javadoc:** Inline comments explain *why*, never *what* (vanilla quirks, loader ordering, balance invariants). Add Javadoc on public APIs, domain contracts, and side/thread constraints. See `references/docs-and-git-workflow.md` for Markdown project documentation standards.
- **Explicit error handling:** Validate inputs at the boundary with guard clauses (fail fast with clear contextual logs or safe fallback). Avoid returning magic values (`-1`, `null`) without clear documentation; prefer `Optional` or typed result records for domain logic.
- **SOLID applied practically:**
  - **S (Single Responsibility):** One clear reason to change per class/service.
  - **O (Open/Closed):** Add new items, skills, enemies, or effects via data/registries/strategies instead of editing giant `if/else` chains.
  - **L (Liskov Substitution):** Subtypes must honor parent contracts (do not override a block/item method to throw `UnsupportedOperationException` unexpectedly).
  - **I (Interface Segregation):** Prefer narrow interfaces (`CooldownProvider`, `ManaConsumer`) over one bloated `GameEntityAPI`.
  - **D (Dependency Inversion):** Domain rules depend on plain Java abstractions or data values, not directly on `MinecraftServer` or `LocalPlayer`.
- **Optional automated enforcement:** When a repo grows, consider Spotless (formatting) and static checks (Checkstyle, SpotBugs, or Error Prone) wired into `./gradlew check` so style debates never slow reviews down.
- **Refactor continuously in small steps:** Improve messy code when you touch it for a feature or bug fix (Boy Scout rule), keeping refactors in clean, isolated commits rather than mixing massive rewrites into bug fixes.

## 3. Pragmatic Clean Architecture for Minecraft Mods

Full four-project enterprise Clean Architecture (DTOs -> Mappers -> Interactors -> Presenters -> Repositories for every single item) slows solo/indie modding down and can add overhead in hot loops. Use a **lightweight layered separation of concerns** tailored to Minecraft:

### Recommended Package Boundaries

```text
com.example.mymod/
  domain/       # Pure Java: RPG formulas, skill tree graph rules, cooldown math, loot rules, kit specs, value records. NO net.minecraft.client.*, minimal/zero Minecraft imports.
  application/  # Use cases & orchestration: SkillActivationService, ProgressionService (coordinates domain rules + server interfaces).
  common/       # Minecraft integration: registries (Items, Blocks, DataComponents, Attachments, Entities), commands, world interactions, SavedData, serverbound/clientbound packets, codecs.
  client/       # Strictly physical client: renderers, screens/GUI, HUD overlays, particles, keybinds, models, client reload listeners.
  mixin/        # Minimal surgical Mixins, grouped by side (common vs client) and clearly prefixed.
```

### Dependency Direction Rule

- `client` may depend on `common` (read-only synced state/DTOs) and `domain`.
- `common` may depend on `application` and `domain`.
- `application` depends on `domain` (and small port interfaces when persistence/randomness/time must be mocked).
- `domain` depends ONLY on standard Java (plus immutable math/data types if strictly needed).
- **`domain` and `common` never import `client`.**

### Balance: Separation of Concerns vs. Locality of Behavior vs. Performance

- **Coarse boundaries, direct internals:** Separate concerns clearly between `domain`, `common`, and `client`. Inside a cohesive small feature (for example, one block behavior or one vertical slice), keep related logic close together rather than scattering 10 tiny 5-line classes across 6 packages.
- **Hot-path exception (`tick()`, rendering, chunk gen):** Optimize hot paths based on measurement/profiling (`spark` / JFR / VisualVM), not guesses. Avoid allocating streams, lambdas capturing variables, temporary `List`s, or boxed primitives inside tight per-tick loops over thousands of blocks/entities. Plain `for` loops, primitive arrays/fields, cached lookups, and dirty flags often beat overly abstracted OOP pipelines on hot paths.
- **Data-driven longevity:** Move tunable gameplay numbers (stats, costs, recipes, drops, skill node effects, curves) into `Codec`-backed JSON/data packs or configs. This lets players, modpacks, and future updates rebalance without recompiling Java code.
- **Schema versioning for long-lived worlds:** Include a version field in custom saved configs/complex `SavedData` or `Codec` payloads, provide defaults for newly added optional fields (`optionalFieldOf(..., defaultValue)`), and plan migration paths before removing or renaming stored keys so updates do not corrupt existing player worlds.

## 4. Testing Strategy

Automated testing is mandatory and never deferred. See `references/testing-and-regression-protocol.md` for the full rules, including:

- JUnit 5 unit tests for `domain/` and contract/serialization round-trips.
- Loader-specific GameTests (Fabric `fabric-gametest` / NeoForge `runGameTestServer`) covering commands, kits, inventory grants, registries, persistence, and packet handlers.
- Regression-first bug fixes (failing test first, permanent regression test kept).
- Mandatory FULL test suite execution before finishing any task, with exact command output reported.
