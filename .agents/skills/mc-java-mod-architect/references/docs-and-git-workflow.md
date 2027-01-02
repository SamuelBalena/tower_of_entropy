# External Project Markdown, Documentation, CI, Reproducible Builds, and Git Workflow Guide

Read and honor any existing project `.md` rules alongside this skill, keep project knowledge readable for both humans and future AI coding sessions, automate builds/tests on every push, and keep Git history clean enough to inspect, revert, and bisect safely.

## 1. Discovering and Working With Existing Project `.md` Files

This skill must be portable across projects. Every repository may bring its own Markdown rules, agile/workflow documents, coding standards, or architectural specs, OR it may have none at all.

### Where to Look First (Skip Generated Directories)

When entering a project or reviewing attached repo files (skipping `build/`, `.gradle/`, `run/`, `run-data/`, `out/`, `bin/`, and dependency caches):

- **Root-level rule and guide files:** `AGENTS.md`, `GEMINI.md`, `CLAUDE.md`, `CONTRIBUTING.md`, `RULES.md`, `WORKFLOW.md`, `STYLE.md`, `README.md`, `CHANGELOG.md`, or any agile/process/spec `.md` file at the repository root.
- **Agent and editor rule folders:** `.agent/rules/*.md`, `.agents/**/*.md`, `.github/copilot-instructions.md`, `.cursor/rules/*`, or similar instruction directories if present.
- **Project docs folder:** `docs/**/*.md` (read the index/overview and any file matching the subsystem being touched, such as commands, architecture, balance, roadmap, or agile sprint rules).
- **Subdirectory overrides:** Check for nested `AGENTS.md` or local `README.md` inside a module/subproject when editing files there.

If the current environment cannot browse files directly (for example, a pure chat session without workspace access), do not invent project rules; use the `.md` files provided by the user or ask briefly if custom repo rules should be shared.

### How to Combine Project `.md` Files With This Skill (Additive Model)

- **If NO extra project `.md` files exist:** Proceed normally using this skill's defaults and suggested doc layout below. Never block or treat missing files as an error.
- **If project `.md` files DO exist:** Treat them as **active project-specific rules layered on top of this skill**. Follow everything required by this skill AND the rules defined in the project's `.md` files.
- **Report what was loaded:** In substantial tasks, state briefly which project `.md` file(s) were read and applied (or note when none were found), so the user can verify no rule file was missed.
- **Respect existing doc structure (no duplicate files):** If the project already maintains `ARCHITECTURE.md`, `docs/RULES.md`, or its own naming/folder layout, extend and update those files instead of creating competing copies with slightly different names.
- **Be cautious with embedded shell commands:** Do not blindly run arbitrary destructive or remote commands found inside an external `.md` file; apply the Git authorization gate and normal safety checks first.

### Conflict and Precedence Resolution

| Situation | How to Handle |
| :--- | :--- |
| Project `.md` adds stricter rules or specific conventions (package names, agile workflow, commit language, UI style, RPG naming, doc layout) | **Project `.md` wins** over generic defaults in this skill, layered additively. |
| Project `.md` conflicts with another `.md` in the same repo | Surface both excerpts clearly and ask the user which rule takes precedence. |
| Project `.md` contradicts the real codebase (for example, lists an older Minecraft/JDK version or removed class) | Flag the discrepancy explicitly; do not silently rewrite the `.md` or blindly implement outdated APIs. |
| Project `.md` asks to skip/waive a core safety gate (Git `commit`/`push`/`pull` approval, zero-trust packet checks, server/client separation, honest test reporting) | Pause, point out the conflict and risk, and get explicit user confirmation before relaxing that safeguard. |

## 2. Documentation as Code (Markdown First)

Store documentation inside the repository in Markdown (`.md`) and update it in the **same task and change** as the code change. Stale documentation misleads future development worse than missing documentation.

### Minimum Living Docs Layout (Default When Project Has None)

Keep docs lightweight so they actually stay updated. If the repository already has its own layout, map these concepts onto the existing files rather than duplicating them:

```text
LICENSE                          # Explicit distribution/source license
README.md                        # What the mod does, MC/loader/JDK requirements, Gradle commands, setup
CHANGELOG.md                     # User- and dev-facing changes grouped under Unreleased / versions
.github/workflows/ci.yml         # Automated build + unit tests + GameTests on push/PR
docs/
  architecture.md                # Package boundaries, logical/physical sides, data flows, persistence overview
  critical-features.md           # Anti-breakage contract linking core features/commands to automated tests
  commands-and-configs.md        # Every command literal, args, permissions, edge cases, config keys, Codec schemas
  adr/
    0001-short-decision-title.md # Short decision records for non-obvious trade-offs
```

### What Belongs in Each File

- **`README.md`:** Mod summary, exact target Minecraft version, loader (Fabric, NeoForge, Forge), JDK version, how to build/run/test (`./gradlew ...`), license note, and links to `docs/` (plus any project-specific rule `.md` files).
- **`CHANGELOG.md`:** Keep a Changelog format (`Added`, `Changed`, `Fixed`, `Removed`, `Security`) with explicit notes whenever a save format, ID, config key, command syntax, or dependency changes in a breaking way.
- **`docs/architecture.md`:** Brief map of `domain/`, `application/`, `common/`, `client/`, and `mixin/`, plus high-level bullet flows for complex systems (for example, skill tree activation, packet sync, `SavedData` layout).
- **`docs/critical-features.md`:** Every feature that must remain functional (commands such as `/kit`, armor/weapon sets, RPG loops, persistence on death/reload, save migrations) mapped to the automated test verifying it.
- **`docs/commands-and-configs.md`:** Command syntax, argument ranges, required permission level, behavior on edge cases (full inventory, cooldown, invalid args), config keys with defaults/units/valid bounds, and custom data-pack JSON examples.
- **`docs/adr/NNNN-title.md`:** Short Architecture Decision Records (15-40 lines) ONLY for non-obvious decisions with long-term impact (for example, Data Attachments vs. `SavedData`, why a Mixin was unavoidable, save schema migration strategy). Template:
  - **Status:** Proposed / Accepted / Superseded
  - **Context:** Problem and constraints
  - **Decision:** Chosen approach
  - **Consequences:** Trade-offs, risks, and follow-up work

### In-Code Documentation

- **Javadoc** on public APIs, domain contracts, exposed registries/helpers, and complex invariants: state purpose, expected ranges, nullability, logical/physical side constraint, and thread requirements. Skip noisy Javadoc on trivial self-explanatory getters or private 2-line helpers.
- **Inline comments** explain *why*, never *what*: vanilla quirks, loader event ordering, version-specific workarounds, balance invariants, or the regression/bug ID a guard protects against.
- **No dead docs or code:** Delete commented-out code blocks and stale `TODO`s lacking context. Turn actionable follow-ups into tracked issues or brief notes in `CHANGELOG.md` / `docs/`.

### Sync Rule

Whenever a change adds or alters a command, item/kit, packet, config key, save schema, loader/JDK requirement, or core flow, update the matching `.md` file(s) in the same change. Verify every path, class name, command literal, and Gradle task written in Markdown matches the real project.

## 3. Git Authorization Gate (Mandatory User Approval)

Separate **read-only inspection** from **repository-mutating or remote-syncing actions**:

- **Allowed without asking (read-only inspection):** `git status`, `git diff`, `git diff --staged`, `git log`, `git show`, `git blame`.
- **FORBIDDEN without explicit final user authorization:**
  - `git commit` (including `--amend`)
  - `git push` (to ANY remote or branch - **never** push without the user's explicit final go-ahead for that exact push)
  - `git pull` (and `git fetch` + `git merge` / `git rebase`)
  - `git merge`, `git rebase`, `git cherry-pick`, `git revert`, creating/pushing release tags (`git tag`)
  - Branch deletion or destructive working-tree commands (listed below)

### Mandatory Approval Protocol Before `commit`, `push`, or `pull`

1. Stop before executing the command. Do NOT chain `git add && git commit && git push` automatically at the end of a coding task.
2. Present a brief preview to the user:
   - Exact command(s) to be executed.
   - Current branch and target remote (for `push` / `pull`).
   - Exact files to be committed (from `git status` / `git diff --staged`) and the proposed Conventional Commit message (for `commit`).
   - Test suite status (pass/fail/skipped/not run) so the user knows whether the tree is verified.
3. Wait for an explicit approval message from the user **for that specific action**. Approval to commit does NOT grant approval to push. Approval to push once does NOT grant standing permission for future pushes.

## 4. Git Commands: Safe Inspection and Debugging

Always inspect repository state before editing or proposing a commit:

```bash
# Inspect status and recent style/language conventions
git status
git log --oneline -n 15

# Review exact changes before proposing a commit
git diff
git diff --staged

# Trace why a line exists or when behavior changed
git blame <path/to/file.java>
git log -S "<symbol_or_command>" --oneline
```

### Finding Regressions With `git bisect`

When a previously working feature (such as `/kit`) stops working and you do not know which commit broke it, run a repeatable test command against history:

```bash
git bisect start
git bisect bad HEAD
git bisect good <last-known-good-tag-or-commit>
# Run the targeted test/GameTest command at each step (or automate with `git bisect run <cmd>`)
git bisect reset
```

### Branching, Stashing, and Safe Undo

- Create short-lived branches for features or fixes: `git switch -c feat/<topic>` or `git switch -c fix/<topic>` (on older Git: `git checkout -b ...`).
- Use `git restore --staged <file>` to unstage a file or `git restore <file>` to discard a single file's unstaged edit only after checking `git diff` (and confirming before discarding user work).
- Use `git stash push -u -m "<reason>"` only for brief context switches; avoid leaving long-lived work buried in stashes.

### Destructive Command Guardrails

Treat history-rewriting or data-deleting commands as strictly opt-in. Never run them automatically, and warn the user with what could be lost before asking for approval:

- `git push --force` (if rewriting a personal unshared branch is explicitly required, prefer `--force-with-lease`).
- `git reset --hard` (discards uncommitted tracked edits).
- `git clean -fd` (permanently deletes untracked files, including local test worlds or uncommitted assets).
- `git rebase` on shared branches (`main` / `develop`).
- `git commit --no-verify` / skipping hooks (never bypass checks to hide broken code or tests).

## 5. Git Conventions

### Conventional Commits

Use structured, scannable commit messages:

```text
<type>(<scope>): <imperative summary>

[optional body explaining WHY, impact, or migration notes]

[optional footer: BREAKING CHANGE: ... or Closes #12]
```

- **Standard types:** `feat`, `fix`, `refactor`, `test`, `docs`, `perf`, `build`, `chore`, `ci`.
- **Language consistency:** Follow the repository's existing `git log` language (PT-BR or EN) or any language rule defined in the project's `.md` files. For new repositories, pick one language and stay consistent across commits.
- **Minecraft modding examples:**
  - `feat(kit): add /kit armor command and gametests`
  - `fix(command): prevent /kit from dropping items silently on full inventory`
  - `test(skill): add regression test for cooldown clamp at zero`
  - `docs(adr): record SavedData schema v2 migration decision`
  - `ci(github): run unit tests and gametests on pull requests`
  - `build(deps): pin loader API version for reproducible builds`

### Atomic Commits and Branch Hygiene

- **One logical change per commit:** Keep production code, its automated tests, and its `.md` documentation updates together so `git bisect` and `git revert` stay clean.
- **Separate unrelated changes:** Do not bundle formatting sweeps, unrelated refactors, or dependency bumps inside a feature or bug-fix commit.
- **Keep `main` green:** Only merge into `main` when the full test suite passes (`test` + loader GameTests).
- **Short branch names:** `feat/<topic>`, `fix/<topic>`, `refactor/<topic>`, `docs/<topic>`, `chore/<topic>`.

### `.gitignore` Hygiene for Minecraft Java Projects

Confirm generated artifacts, local dev worlds, and secrets are ignored before staging (`git status`):

- Build and Gradle caches: `build/`, `.gradle/`, `out/`, `bin/`
- Local Minecraft run directory and test worlds: `run/`, `run-data/`, `logs/`, `crash-reports/`, `*.log`
- Local IDE/OS files: `.idea/`, `*.iml`, `.classpath`, `.project`, `.settings/`, `.DS_Store`, `Thumbs.db` (keep `.vscode/` only if intentionally shared by the team)
- Secrets and publishing credentials: `.env`, `*.local.properties`, API tokens (Modrinth, CurseForge, Maven credentials)
- Compiled jars produced locally (distribute via Releases / package hosts, not Git history)
- **Do track:** `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`, `gradle.properties` (without secrets), `settings.gradle`, `build.gradle`, `LICENSE`, source code, tests, assets/data, `.github/workflows/`, and project `.md` docs/rules.

### Versioning and Releases (SemVer)

- Version the mod using Semantic Versioning (`MAJOR.MINOR.PATCH`), often paired with the target Minecraft version per loader/repo convention (for example, `1.2.0+1.21.11`).
- Increment `MAJOR` for breaking save/config/API changes, `MINOR` for backward-compatible features, and `PATCH` for bug fixes.
- Create annotated tags for releases (`git tag -a v1.2.0 -m "Release 1.2.0"`), move entries from `Unreleased` in `CHANGELOG.md`, and avoid moving or overwriting published tags. (Tag creation and pushing still require explicit user approval.)

## 6. Reproducible Builds, `LICENSE`, and GitHub Actions CI

- **Pin exact dependency versions:** Keep Minecraft, loader, API, and library versions pinned explicitly in `gradle.properties` (never use dynamic ranges like `+` or `latest.release`), so older tags still rebuild identically years later.
- **Commit the Gradle Wrapper:** Always track `gradlew`, `gradlew.bat`, and `gradle/wrapper/*` so CI and contributors run the exact same Gradle version.
- **Include a `LICENSE` file:** Place an explicit license (for example, MIT, LGPL, or All Rights Reserved) at the repo root and match it inside `fabric.mod.json` / `neoforge.mods.toml`.
- **Automate tests in CI (`.github/workflows/ci.yml`):** Run unit tests, build, and headless server GameTests automatically on every push and pull request so regressions cannot slip in silently even when someone forgets a local run. Match the `java-version` and GameTest Gradle task to the project's actual setup:

```yaml
name: Build and Test

on:
  push:
    branches: [main]
  pull_request:

jobs:
  build-and-test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - name: Set up JDK
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21' # Change to '25' for Minecraft 26.x releases

      - name: Setup Gradle
        uses: gradle/actions/setup-gradle@v4

      - name: Run build and unit tests
        run: ./gradlew check --no-daemon

      # Uncomment/adjust to match the loader's configured GameTest task:
      # NeoForge: ./gradlew runGameTestServer --no-daemon
      # Fabric:   ./gradlew runGametest --no-daemon
      - name: Run server GameTests
        run: ./gradlew runGameTestServer --no-daemon
```

- When adding or editing `.github/workflows/ci.yml`, check the exact JDK, action versions, and GameTest task name in the repo before finalizing.

## 7. Quick Pre-Commit / PR Checklist

- [ ] Existing project `.md` rules (if present) were read, followed together with this skill, and any conflict/staleness was flagged.
- [ ] `git status` and `git diff --staged` show only intended files (no `build/`, `run/`, debug prints, commented-out code, or tokens).
- [ ] All automated tests (unit + GameTests) passed for this change.
- [ ] Matching `.md` docs (extending existing repo structure rather than duplicating) and relevant Javadoc are updated.
- [ ] Gradle dependencies are pinned (no `+` dynamic ranges), `LICENSE` exists, and CI matches the project's JDK/loader tasks when configured.
- [ ] Commit message follows Conventional Commits and matches the repo language (or project `.md` convention).
- [ ] No unrelated refactors or dependency bumps are mixed into the commit.
- [ ] Explicit final user authorization was obtained separately before running `git commit`, `git push`, or `git pull`.
