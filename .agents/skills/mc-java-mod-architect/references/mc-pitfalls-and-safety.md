# Minecraft Modding Pitfalls and Stability Reference

Concrete traps gathered from official Fabric/NeoForge documentation and real-world crash, compatibility, and performance patterns.

## 1. Version, Loader, and JDK Alignment

- Always match four items together: Minecraft version, mod loader (Fabric, NeoForge, Forge), mappings/API version, and JDK version.
  - 1.21.x modding generally targets Java 21.
  - Newer 26.x releases (such as Fabric 26.2) require Java 25 or newer; always check the matching loader docs before copying `gradle.properties` or metadata values.
- Use a unique lowercase `modid` and reverse-domain package (`com.example.mymod`). Replace all template placeholders (`examplemod`, `example-mod`) immediately.
- Verify actual class names, method signatures, events, and Gradle task names against the current repository and resolved dependency sources instead of assuming APIs match older Minecraft releases.
- Do not change multiple dependencies at once when updating; keep clean Git commits so regressions can be bisected.

## 2. Physical vs. Logical Sides

Minecraft splits execution along two axes. Confusing them is a top cause of mod crashes and desync:

- **Physical side** (JVM distribution):
  - Physical client includes rendering, audio, GUI, and `net.minecraft.client.*`.
  - Physical server (dedicated server) omits client-only classes completely (a subset of client classes). Calling client classes here throws `ClassNotFoundException` or `NoClassDefFoundError`.
  - Guard with dedicated client entrypoints (Fabric), split client source sets, or separate `@Mod(value = ..., dist = Dist.CLIENT)` / `FMLEnvironment#getDist()` checks (NeoForge).
- **Logical side** (simulation vs. display):
  - Logical server owns world truth: entities, inventories, stats, cooldowns, spawning, time, weather, damage, and persistence.
  - Logical client renders the state synced to it.
  - In singleplayer, the physical client launches an integrated logical server on the same machine, so checking only physical side is NOT enough for gameplay logic. Always check `!level.isClientSide()` when a `Level` is available.

## 3. Networking Security and Thread Safety

- **Zero trust for serverbound packets:** Clients can be modified or malicious. Send only minimal intent (for example, "request to activate skill ID X") rather than outcomes (for example, "deal 999 damage" or "set mana to 100").
- **Cap collection/array allocations:** Reading an unbounded count from a client packet before allocating a `List`, `Map`, or array enables a Denial-of-Service OOM crash (Memory Allocation with Excessive Size Value, highlighted in NeoForge's May 2026 network vulnerability advisory). Always enforce explicit maximum bounds when decoding collections or maps from client packets.
- **Thread safety:** Netty network I/O and parallel setup events do not always execute on the main game/render thread. Mutate world, entity, or recipe state only on the main thread (for example, via `enqueueWork` during setup events or the loader's server/client executor in packet handlers).
- **Do not share raw mutable objects across threads:** Transfer state between sides exclusively through packets (`StreamCodec` / custom payloads).

## 4. Data Persistence, Save Migration, and Reloading

### Data Components (Items, 1.20.5+ / 1.21.x / 26.x)

- Prefer `DataComponentType` over legacy raw NBT tags for `ItemStack` data.
- Implement custom component values as immutable Java `record`s so `equals` and `hashCode` are automatic and safe (both prototype and patch maps depend on component hashes).
- Never mutate an object retrieved from a component map in place; construct a new record and call `set(...)`.
- Configure `persistent` (`Codec`) and/or `networkSynchronized` (`StreamCodec`). Omitting both throws a `NullPointerException`; if no network sync is needed, pass `StreamCodec.unit(defaultValue)`.
- Enable `cacheEncoding` only for components that rarely or never change.

### Data Attachments and SavedData

- Use **Data Attachments** for extra data on entities, chunks, block entities, and levels (use Data Components for `ItemStack`s).
- Omit the serializer for purely transient (non-persistent) attachments.
- Remember player death: entity attachments are not automatically copied on respawn unless `copyOnDeath` is enabled or copied explicitly in `PlayerEvent.Clone` (NeoForge) / respawn copy events (Fabric).
- Always mark dirty after mutation:
  - Calling `setData(...)` marks chunks/block entities unsaved automatically.
  - Mutating an object obtained via `getData(...)` requires calling `setChanged()` / `setUnsaved(true)` manually.
  - Call `hasData(...)` first when you do not want a read to lazily attach a default instance.
- Use **SavedData** for global/level-wide state and call `setDirty()` after every state change; otherwise changes disappear when the world unloads.

### Save Migration and ID Deprecation

- **Include `schemaVersion` on complex persisted payloads:** Use `optionalFieldOf(..., defaultValue)` in `Codec`s for newly added optional fields so older saves keep loading cleanly.
- **Keep aliases/deprecation when renaming or removing IDs:** When an item, block, entity, component, or saved key must change name or be retired, keep a migration alias or loader remapping fallback for at least one full release cycle rather than deleting it outright (otherwise existing inventories silently lose items or worlds fail to load).
- **Safe fallback for corrupted/unknown data:** Log a clear `WARN` with the offending key/ID and fall back to a safe default instead of crashing the whole world load.
- **Validate upgrades against old saves:** Document breaking changes in `CHANGELOG.md` and an ADR, and keep a migration round-trip test (plus a manual load check on a backup copy of a previous-version world).

### Reload Listeners

- Keep client reload listeners (`assets/` resource packs, `F3+T`) separate from server reload listeners (`data/` data packs, `/reload`).
- Prefix custom data folders with your `modid` (`data/<modid>/...` or `mymod/my_listener`) to avoid registry/path collisions with other mods.
- Server-side reload listeners that hold no external state should be disposable; never retain stale world-specific data inside a client singleton listener after leaving a world (prevents memory leaks).

## 5. Mixin Hygiene and Inter-Mod Compatibility

- **Hierarchy of modification:** Official API/loader hooks -> PR/event -> Mixin (last resort).
- Avoid `@Overwrite` (breaks every other mod targeting that method).
- Never write an unconditional `@Inject` cancel (silently acts like `@Overwrite`). Cancel only under explicit, narrow conditions.
- Name every injected/helper method with a `modid$` prefix so crash reports point directly to the owning mod.
- Annotate newly added fields with `@Unique` (prevents field-name collisions with other mods). Use `@Shadow` only for existing target fields; for `final` shadowed fields, remove `final` and add `@Final`.
- Make Mixin classes `abstract` when declaring abstract `@Shadow` methods (avoids dummy bodies and eases parent casts).
- Use `remap = false` only for classes/methods that are not obfuscated/remapped (third-party libraries).
- Use `require = 0` only for genuinely optional compatibility tweaks where silent skip + log is acceptable.
- Debug conflicts by passing `-Dmixin.debug` JVM args to inspect which mixins transformed target classes.

## 6. Tick Budget (20 TPS), Crashes, Loops, and Memory Leaks

### Respecting the 20 TPS Budget (50 ms Total Server Tick)

- Minecraft runs at **20 ticks per second**, meaning the entire server tick (all chunks, entities, mods, redstone, and AI combined) shares a **50 ms budget** before MSPT climbs and TPS drops.
- **Prefer event-driven logic and scheduled ticks over always-ticking `BlockEntity`s:** Do not attach a `tick()` ticker to blocks that only react occasionally (use `scheduleTick`, neighbor changes, or server events).
- **Constrain spatial queries:** Bound calls like `getEntitiesOfClass` / `getEntities` to the smallest practical `AABB`, filter tightly, and never scan whole chunks/worlds repeatedly every tick.
- **Invalidate caches on demand:** Store derived graphs, passive skill bonuses, or neighbor networks and mark them dirty on change instead of recomputing them every tick.
- **Keep `tick()` allocation-light:** Avoid streams, capturing lambdas, temporary collections, or excessive string formatting inside tight hot loops. Measure with `spark`, JFR, or VisualVM before micro-optimizing.

### Preventing Ticking Entity / Block Entity Crashes

- Guard against incompatible items inserted into modded blocks by hoppers, pipes, or other mods (validate null, empty stacks, item types, and missing components).
- Guard against infinite recursion in connected block networks (pipes, cables, redstone-like relays) using visited-position sets or hop/depth limits.
- Guard entity interactions against dead/removed entities, unloaded chunks, and foreign mod entities implementing unexpected subtypes.
- Never allow an unhandled `NullPointerException` inside `tick()` to take down an entire server world.

### Preventing Memory Leaks in Java / Minecraft

- Avoid `static` collections (`List`, `Map`, `Set`) that accumulate `Entity`, `Player`, `Level`, `Chunk`, `BlockEntity`, or `UUID -> heavyweight object` entries without bounded eviction or explicit cleanup on world unload / server stop / player disconnect.
- Clear client-side render/UI caches on disconnect and resource reload.
- Use profiling tools (`spark`, VisualVM, Eclipse MAT) and monitor F3 memory trends (healthy JVM memory oscillates in a sawtooth after GC; a leak climbs steadily toward 95-100% until `OutOfMemoryError`).
- Watch for entity/item clutter spawns (avoid unbounded entity spawning or dropped items on looping ticks).

### Classic Java Bugs to Catch in Review

- **`NullPointerException`:** Guard nullable lookups (world/chunk/registry/component reads); use `Optional` for return values that may be absent and early returns to avoid deep nesting.
- **`ConcurrentModificationException`:** Never add/remove from a `List`/`Map`/`Set` inside a `for-each` loop. Use `Iterator#remove()`, `collection.removeIf(...)`, or iterate over a snapshot copy when callbacks can mutate the collection.
- **`ClassCastException`:** Prefer pattern matching `instanceof` (`if (entity instanceof ServerPlayer player)`) over blind casts.
- **Swallowed exceptions:** Never leave empty `catch (Exception e) {}` blocks. Log with SLF4J including context (modid, registry ID, block pos, entity UUID/type) or rethrow when recovery is unsafe.
- **Asset/resource path mismatches:** Verify exact lowercase alignment across registry IDs, `blockstates/*.json`, `models/block/*.json`, `models/item/*.json`, and textures. Loaders often show purple-black checkerboards instead of throwing an error.

## 7. Modpack Compatibility, Tags, and Localization (i18n)

- **Use tags instead of hardcoded vanilla classes/items:** Prefer common tags (`#c:...` on Fabric/NeoForge conventions) and custom data-pack tags so modded ores, tools, foods, ingots, and weapons work naturally in modpacks without special-case hacks.
- **Localize all player-facing text:** Do not hardcode user-visible sentences with `Component.literal(...)` in items, tooltips, GUIs, or command feedback. Use `Component.translatable("...")` keys stored in `assets/<modid>/lang/en_us.json` and `assets/<modid>/lang/pt_br.json` (keeping keys synchronized across supported locales). Reserve `Component.literal` for dynamic raw values such as numbers, coordinates, or player names.
- **Respect `assets/` vs `data/` boundaries:**
  - `assets/<modid>/`: client resources (`lang/`, `textures/`, `models/`, `blockstates/`, `sounds/`).
  - `data/<modid>/`: server data (`recipes/`, `loot_table/`, `tags/`, `test_instance/`, custom `Codec` data packs).
  - Verify exact folder names match the target Minecraft version (for example, singular vs plural resource directories shifted in 1.21.x updates).

## 8. Defensive Config Validation and Observability

- **Validate every config value on load/reload:**
  - Check numeric bounds explicitly: reject or clamp negative values where invalid (cooldowns, multipliers, drop weights), reject `NaN` / `Infinity` on floats/doubles, and guard divisors against `0`.
  - Check strings/IDs against valid lowercase `ResourceLocation` / `Identifier` formats and handle missing registry entries gracefully.
  - When clamping or falling back to a default, log a clear `WARN` naming the config key, the rejected value, and the fallback used.
- **SLF4J logging level discipline:**
  - `ERROR`: unrecoverable failures or corrupted critical state (include relevant IDs/coordinates/exception).
  - `WARN`: recoverable bad input, deprecated IDs, invalid config values, missing optional compat.
  - `INFO`: rare lifecycle milestones (startup, reload summary), never per-player-action spam.
  - `DEBUG`/`TRACE`: verbose diagnostics disabled by default in production.
  - **Never spam logs inside `tick()`** or tight loops (rate-limit warnings if a broken block repeats the same error every tick).
- **Clean player-facing errors:** Send concise, translatable feedback messages to players when something fails; keep raw Java stack traces and internal paths inside the server logs, not player chat.
- **OP-gated diagnostic command:** For complex mods (RPG stats, skill trees, custom caches, networks), consider exposing a small `/<modid> debug ...` subcommand restricted to operator permission level to inspect internal state safely without attaching a debugger.
