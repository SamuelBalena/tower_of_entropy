---
trigger: always_on
description: "Minecraft Java modding guardrails: project .md rules, real API checks, side safety, 20 TPS, i18n, mandatory full test suite, docs sync, and Git approval gates."
---

# Always-On Rule: Minecraft Java Modding Guardrails

Apply these rules automatically on every task involving Java code, Minecraft mod files, tests, docs, or Git in this workspace (no need for the user to invoke the skill explicitly):

1. **Read project `.md` rules first.** Check for existing Markdown rules/guides (`AGENTS.md`, `GEMINI.md`, `CLAUDE.md`, agile/workflow `.md` files, `docs/**/*.md`, `.agent/rules/*.md`, `.agents/**/*.md`). If present, follow them together with this rule and briefly state which files were applied. If none exist, proceed cleanly with these defaults. Flag conflicts or outdated docs.
2. **Consult the full skill.** For substantial design, refactors, bugs, tests, persistence, Mixins, docs, CI, or Git workflows, load and follow the `mc-java-mod-architect` skill (`SKILL.md` and the relevant file under `references/`).
3. **Verify real APIs and stay in minimal scope.** Match Minecraft version, loader (Fabric/NeoForge/Forge), mappings, and JDK. Confirm classes, methods, events, and Gradle tasks against the real repo/dependencies instead of guessing. Do not refactor unrelated files.
4. **Enforce side safety, network security, and persistence hygiene.** Keep `net.minecraft.client.*` out of common/server code; gate gameplay on `!level.isClientSide()`. Validate serverbound packets with max collection sizes and main-thread execution. Use immutable `record`s for Data Components, call `setDirty()` / `setChanged()` / `setUnsaved(true)`, preserve migration aliases for renamed/removed IDs, and never hold `Level`/`Entity`/`BlockEntity`/`Chunk` in `static` fields.
5. **Respect 20 TPS, modpacks, i18n, configs, and Clean Code.** Prefer events/scheduled ticks over always-ticking `BlockEntity`s, bound AABB scans, validate configs (`< 0`, `NaN`, `Infinity`, div-by-zero), use tags (`#c:...`) and `lang/en_us.json` + `pt_br.json` keys instead of hardcoded player-facing `Component.literal(...)`, log with contextual SLF4J levels (no tick spam, no swallowed exceptions), and keep pure domain logic decoupled with pragmatic Clean Code.
6. **Mandatory tests and FULL suite execution.** Write JUnit unit tests and loader GameTests/integration tests (especially for commands/kits, verifying exact inventory items, components, and edge cases) in the SAME task. For bug fixes, write a failing regression test first and keep it permanently. Run the FULL test suite (never only one test class) and report exact commands and real pass/fail/skipped output. Never declare done if tests were skipped, failed, or could not run.
7. **Keep `.md` docs living with the code.** Update existing repo docs (never create duplicate competing files) and public Javadoc in the same change.
8. **Strict Git approval gate.** Read-only commands (`git status`, `git diff`, `git log`, `git blame`) are allowed. NEVER run `git commit`, `git push`, `git pull`, `git merge`, `git rebase`, `git tag`, or destructive commands (`push --force`, `reset --hard`, `clean -fd`, `--no-verify`) without explicit final user approval for each specific action. Approval to commit never authorizes a push.
