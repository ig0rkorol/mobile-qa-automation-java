# CLAUDE.md — instructions for AI assistants working in this repo

Android UI test suite for `com.zipo.interviewproject` (Splash → Main list → Paywall).
Stack: Java 21, Maven, Appium 3 (UiAutomator2), Cucumber 7 + Spring (cucumber-spring), JUnit 6, Allure 2.
Read `README.md` for the why; this file is the how.

## Commands

| What | Command |
|---|---|
| Framework unit tests (no device) | `mvn -B test -Punit` |
| Full suite + Allure report + verdict | `./scripts/run_tests.sh` |
| Subset by tag | `./scripts/run_tests.sh -Dcucumber.filter.tags="@smoke"` |
| Pick a device | `ANDROID_SERIAL=<serial> ./scripts/run_tests.sh` (`adb devices`) |
| Run verdict on existing results | `python3 scripts/known_bug_gate.py target/allure-results` |
| Compile only | `mvn -B -q test-compile` |

- A UI run needs a booted emulator or a connected device and takes ~4–5 min. Run long commands in the background.
- **Plain `mvn test` always fails**: the 4 `@known-bug` scenarios are red on purpose. The run verdict comes from `scripts/known_bug_gate.py` (used by `run_tests.sh` and CI), not from Maven.

## Layout

- `src/main/java/io/github/ig0rkorol/qa/` — reusable core, **no Cucumber imports here**: `config/` (Settings ← `framework.properties` + env vars), `driver/` (DriverManager, AppControl), `device/Adb`, `health/HealthChecker` (crash/ANR from logcat), `diagnostics/FailureArtifacts`, `visual/ContrastChecker`, `ai/BugReportDrafter`, `pages/` (page objects).
- `src/test/java/.../steps/` — thin step classes, `Hooks` (safety nets), `ScenarioState` (@ScenarioScope), `ScenarioJournal` (plugin), `KnownBugReportListener` (Allure).
- `src/test/resources/features/*.feature` — scenarios. `allure/categories.json` — report categories.
- `BUGS.md` — bug reports (source of truth for `@issue=BUG-n` tags). `TEST_PLAN.md` — risks and priorities.

## Rules

1. **Locators live only in page objects** (`pages/`). Prefer `resource-id` via `id("…")`. No coordinates, no index-based XPath. Steps never call `driver().findElement` directly.
2. **No fixed sleeps** (`Thread.sleep`, `sleep` in scripts). Use `WebDriverWait`/`FluentWait` with a condition; timeouts come from `Settings` and are scaled by `TIMEOUT_SCALE`.
3. **Steps stay thin**: one step = one user action or one assertion; logic goes into page objects or the core. Reuse existing step phrases before adding new ones (`grep -rn "@When\|@Then\|@Given" src/test/java`).
4. **Every scenario starts from a cold app** (`Given the main screen is open` / `When the app is launched`). No scenario may depend on another.
5. **Device state must be restored**: anything a step changes on the device (rotation, network, theme) is recorded in `ScenarioState` and undone in `Hooks.restoreDevice()`.
6. **Known bugs**: `@known-bug @issue=BUG-n` scenarios assert the *correct* behaviour and are red while the bug exists. Never "fix" such a scenario by asserting the buggy behaviour. Never remove the tag unless the bug is verified fixed. Use the `known-bug` skill.
7. **Never weaken an assertion to make a test pass.** If a test fails, find out why first (`triage-failure` skill): app bug, test issue, or environment.
8. **No self-healing**: do not auto-change locators to make CI green. A changed id may be the regression; propose the change and let a human confirm.
9. **AI in the framework is advisory**: `BugReportDrafter` never changes results. It runs only for failed, non-known-bug scenarios and only with `ANTHROPIC_API_KEY`.

## Git

- Commit as `ig0rkorol <16192023+ig0rkorol@users.noreply.github.com>` (repo-local config). Never use other identities.
- Never commit `target/`, `artifacts/`, `.allure/`, API keys or tokens. Secrets live only in GitHub Actions secrets: `ANTHROPIC_API_KEY` (not added yet), `REPORT_REPO_TOKEN`.
- Pushing to `main` triggers CI and publishes the Allure report to the public repo `ig0rkorol/mobile-qa-automation-java-report`. This code repo stays private.

## Before you say "done"

- `mvn -B -q test-compile` passes; `mvn -B test -Punit` passes.
- Changed scenarios were run on a device/emulator, and `known_bug_gate.py` says `GATE PASS`.
- README / BUGS.md / TEST_PLAN.md updated if behaviour, bugs or coverage changed.
