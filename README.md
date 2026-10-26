# Mobile QA Automation — Interview Project (Java)

[![Android UI tests](https://github.com/ig0rkorol/mobile-qa-automation-java/actions/workflows/android-tests.yml/badge.svg)](https://github.com/ig0rkorol/mobile-qa-automation-java/actions/workflows/android-tests.yml)
[![Allure Report](https://img.shields.io/badge/Allure-Report-orange)](https://ig0rkorol.github.io/mobile-qa-automation-java-report/)

Automated UI test suite for the 3-screen Android app `com.zipo.interviewproject`
(Splash → Main list → Paywall), built with **Java 21 + Appium (UiAutomator2) + Cucumber + Spring + Allure**.

<a href="docs/allure-report-overview.png" title="Open full size"><img src="docs/allure-report-overview.png" alt="Allure report overview: 24 scenarios, 20 passed, 4 failed — all 4 in the 'Known bugs — still present' category; trend, suites, environment, GitHub Actions executor" width="480"></a>

<sub>Allure report of a CI run (click to open full size): the 4 red scenarios are the known bugs BUG-1/2/3/7, grouped under "Known bugs — still present". Live report: badge above.</sub>

| Document | What's inside |
|---|---|
| [TEST_PLAN.md](TEST_PLAN.md) | Risks, priorities, automate-vs-manual, coverage criteria (committed before any test code) |
| [BUGS.md](BUGS.md) | 7 bugs with steps, expected/actual, severity + observations (BUG-7 found only on a real device) |
| [AI_PROMPTS.md](AI_PROMPTS.md) | Prompts used while building this and the prompt used inside the framework |

## Summary for the reviewer

- **Main risks covered:** app start (no crash/ANR), DOWNLOAD → paywall from every row, paywall content, every paywall action gives feedback, the paywall can always be left, interruptions (background, rotation, offline), readability in both themes.
- **Bugs:** 7 found — the most relevant for monetization are BUG-1 (double tap opens two paywalls → on a real billing build that can mean two purchase flows), BUG-2 (offer lost on rotation) and BUG-3 (Not now not reachable in landscape). BUG-7 (titles invisible in dark theme) was found only on a physical Samsung device.
- **Manual on a signed-in device:** real prices, purchase sheet, restore, cancelled/pending purchases — see TEST_PLAN.md §4 and "Paywall: what to check on a signed-in device" below.
- **AI step is implemented but has not run yet:** the `ANTHROPIC_API_KEY` secret is **not added** to this repo, so no local or CI run has exercised the AI bug-report drafts so far (details in "AI in the framework").

## Run it — one command

Prerequisites: JDK 21, Maven 3.6+, Android SDK (`ANDROID_HOME`), Node.js 18+, a **booted emulator or connected device**.

```bash
./scripts/run_tests.sh
```

Installs Appium 3 + UiAutomator2 if missing, checks the device, runs all scenarios (Appium is started and stopped by the suite) and builds the Allure report. Maven args pass through:

```bash
./scripts/run_tests.sh -Dcucumber.filter.tags="@smoke"          # P0 only
./scripts/run_tests.sh -Dcucumber.filter.tags="@paywall and not @known-bug"
mvn test -Punit                                                   # framework unit tests, no device
```

Reports: `target/site/allure-maven-plugin/` (Allure), `target/cucumber-report.html` (Cucumber), `artifacts/<scenario>/` for every failed scenario.

### Allure report — generate and open

**Online (no setup):** the **Allure Report** badge at the top opens the report of the latest CI run on `main`.

**Locally, after `./scripts/run_tests.sh`:** the report is already generated in `target/site/allure-maven-plugin/` (with the "Known bugs — still present" category). Open it through a local web server — **double-clicking `index.html` does not work**: Allure loads its data with browser requests that browsers block for `file://` pages, so the page stays empty / "Loading…".

```bash
python3 -m http.server 8090 --directory target/site/allure-maven-plugin
```
Then open http://localhost:8090 in a browser; stop the server with Ctrl+C.

**Regenerate from existing results** (e.g. after `mvn test`, or exactly like CI does it):

```bash
cp allure/categories.json target/allure-results/
npx --yes allure-commandline@2.36.0 generate target/allure-results --clean -o target/allure-report
python3 -m http.server 8090 --directory target/allure-report
```

Copying `allure/categories.json` first matters: without it known bugs are mixed into the generic "Product defects". `mvn allure:serve` is a one-step alternative (it builds a temporary report and opens the browser itself), but it skips the categories copy unless you do it first.

Env vars (all optional): `ANDROID_SERIAL` (pick a device), `APPIUM_URL` (external Appium server), `TIMEOUT_SCALE` (slow machines/CI), `APP_PATH`, `ANTHROPIC_API_KEY` (enables AI bug-report drafts), `AI_FAILURE_SUMMARY=0` (disable them). Defaults live in `src/main/resources/framework.properties`.

## Current result

| Device | Result |
|---|---|
| Emulator Pixel 3a, API 30 Play image | **20 scenarios passed, 4 failed = known bugs BUG-1/2/3/7; 10 unit tests passed; result gate PASS** — ~4 min |
| Physical Samsung Galaxy A40, Android 11 (dark theme) | same scenarios; all green while known bugs were asserted as "still present" (before the switch to red known bugs) — ~4 min |

The 24 scenarios include 4 `@known-bug` ones (red while BUG-1/2/3/7 exist) and the crash-guard self-test.
The failure path was checked with a throw-away feature (wrong expectation + unexpected crash): both scenarios failed, artifacts were saved, the crash guard failed a scenario whose steps had all passed, and the Allure report showed screenshot, logcat and UI tree under the scenario's tear-down.

## Why this stack

- **Appium (UiAutomator2):** black box — only a debug APK, no sources, so Espresso is out. The same approach works for iOS (XCUITest driver) and on device clouds.
- **Cucumber:** scenarios are readable by developers and product people; paywall behaviour is exactly the kind of thing discussed with non-QA people. `Scenario Outline`s cover "every row / every button / every way to close" without copy-paste.
- **Spring (cucumber-spring):** page objects, adb, driver and diagnostics are beans injected into thin step classes; one Appium session per run, per-scenario state in a `@ScenarioScope` bean. The `src/main` core does not depend on Cucumber, so it can be reused by another app or another runner.
- **Allure:** one report with steps, severity, links to bugs (`@issue=BUG-n`) and, for failed scenarios, screenshot + logcat + UI tree + AI bug-report draft attached.
- Trade-off: heavier than plain JUnit/pytest (more files, Spring context start ~1 s). Acceptable for the readability and reuse it buys; for a one-off check a plain JUnit test would be enough.

## Structure

```
src/main/java/io/github/ig0rkorol/qa/   reusable core (no Cucumber dependency)
  config/       FrameworkConfig (Spring), Settings (framework.properties + env vars)
  driver/       DriverManager (Appium server + session), AppControl (cold start, background, rotation)
  device/       Adb: logcat window, pid, network, system theme
  health/       HealthChecker: crash / ANR / native crash detection from logcat
  diagnostics/  FailureArtifacts: screenshot, logcat, UI tree
  visual/       ContrastChecker: WCAG text contrast on element screenshots
  ai/           BugReportDrafter: optional AI bug-report draft for failures
  pages/        SplashPage, MainPage, PaywallPage — the only place that knows locators
src/test/java/io/github/ig0rkorol/qa/
  RunCucumberTest          JUnit Platform suite
  steps/                   AppSteps, PaywallSteps, KnownBugSteps, SelfTestSteps,
                           Hooks (safety nets), ScenarioState, ScenarioJournal (plugin)
  unit/                    device-free tests of the core
src/test/resources/features/   launch, paywall, lifecycle, appearance, known_bugs, selftest
```

**To add a test:** write a scenario with existing steps; add a step method (and a page-object method if a new element is involved) only when needed. Crash detection, artifacts and Allure attachments come for free from `Hooks`.

## Working on this repo with an AI assistant

The repo carries its own instructions for Claude Code, so an assistant follows the project's rules instead of guessing:

All Claude Code files live in [`.claude/`](.claude):

- [`.claude/CLAUDE.md`](.claude/CLAUDE.md) — project instructions, loaded automatically at the start of every session (Claude Code reads `CLAUDE.md` from the repo root or from `.claude/`): commands, layout, rules (locators only in page objects, no sleeps, known bugs stay red, no self-healing of locators, git identity, what "done" means).
- [`.claude/skills/`](.claude/skills) — step-by-step procedures the assistant loads when a task matches (or on `/name`):
  - `triage-failure` — classify a red scenario as app bug / locator / timing / environment from the artifacts before touching any test;
  - `known-bug` — add a bug to BUGS.md with a red `@known-bug` scenario, or retire a fixed one;
  - `add-scenario` — add a scenario the project's way (Gherkin first, page objects, explicit waits, device-state restore);
  - `run-on-device` — run on a given emulator/phone and leave its settings exactly as they were.
- [`.claude/settings.json`](.claude/settings.json) — shared permissions (an example of team-wide guard rails; personal overrides go to the git-ignored `.claude/settings.local.json`):
  - **allowed without asking** — only safe, repeatable commands: build and tests (`mvn -B test`, `./scripts/run_tests.sh`), the result gate, read-only device queries (`adb devices`, `adb shell getprop`/`dumpsys`, `adb logcat -d`) and read-only git (`status`, `diff`, `log`);
  - **denied** — history-destroying git (`push --force`, `reset --hard`) and reading `.env` files;
  - everything else (pushing, installing tools, changing device settings, editing files) still asks for confirmation.

## Key decisions

- **Locators** are `resource-id`s (every interactive element has one). No coordinates. XPath only for the row title (business data) and toasts.
- **No fixed sleeps.** `WebDriverWait`/`FluentWait` with explicit conditions; timeouts in one place, scaled by `TIMEOUT_SCALE`.
- **Cold start per scenario** (`terminateApp` + `activateApp`): scenarios are independent and order-free; costs ~5 s each because of the splash, worth it for isolation.
- **Known bugs are red while they exist.** `@known-bug` scenarios assert the *correct* behaviour, so BUG-1/2/3/7 fail in every run and the report honestly shows the app's open defects. `KnownBugReportListener` prefixes their message with "Known bug BUG-n is still present" and `allure/categories.json` files them under **Categories → "Known bugs — still present"**, separate from new product defects. Each one fails for the documented reason (e.g. BUG-7: contrast 1.12:1).
- **Result gate instead of Maven's verdict** (`scripts/known_bug_gate.py`, used by CI and `run_tests.sh`): the run fails on any *new* failed scenario, on any crash/ANR (even inside a known-bug scenario), or when a known-bug scenario *passes* (bug fixed → remove the tag). Known bugs that still fail are listed but don't fail the run, so the CI badge stays meaningful. Plain `mvn test` reports those 4 known failures as test failures — use `./scripts/run_tests.sh`.
- **Device state is restored** after every scenario: orientation, network, system theme (the theme scenario remembers the device's own setting).
- **Timing-sensitive scenario is inconclusive, not red, when its precondition can't be created.** "Back during splash" needs Back to land while the ~4 s splash timer runs. On the slow CI emulator `SplashActivity` sometimes becomes active only at the very end of the timer (seen in CI: MainActivity was already on screen right after Back), so the scenario is reported as *skipped* with that reason. When Back does land in time it is a full check. Locally and on the Samsung device it always runs.

## Failure diagnostics

For every failed scenario (or one where the app crashed), `Hooks` saves `artifacts/<scenario>/` and attaches the same to Allure:

| File | Content |
|---|---|
| `screenshot.png` | screen at the moment of failure (adb fallback if the Appium session is dead) |
| `logcat.txt` | full device logcat **for this scenario only** (window cut by device time, not `logcat -c`) |
| `logcat_app.txt` | only lines from the app's processes — usually the first thing to read |
| `page_source.xml` | UI hierarchy |
| `error.txt` | failed step and stack trace (captured by the `ScenarioJournal` plugin) |
| `bug_report_draft.md` | AI bug-report draft (if enabled) |

**Crash / ANR guard.** After every scenario the hook scans that scenario's logcat for `FATAL EXCEPTION` of the app's process, `ANR in com.zipo.interviewproject` and native crashes, and **fails the scenario even if all steps passed**. Crashes of other apps are ignored (SystemUI ANR'd under monkey during exploration). The guard is tested itself: unit tests on sample logs and `selftest.feature`, which crashes the app with `am crash` and checks the guard sees it.

## AI in the framework

> **Status: not run yet.** The `ANTHROPIC_API_KEY` secret has **not been added** to this repository, and there was no key on the development machine. So **none of the test runs so far — local, physical device or CI — had the AI step enabled**: every run took the "disabled" branch and produced no `bug_report_draft.md`. What is verified: the code compiles against the Anthropic Java SDK and the suite runs normally with AI off. Not verified: a real API call, the quality of the drafts, and the API-error fallback. To enable it: create a key in the Claude Console (separate from a claude.ai subscription) and add it as the `ANTHROPIC_API_KEY` repository secret (Settings → Secrets and variables → Actions); locally, `export ANTHROPIC_API_KEY=…` before `./scripts/run_tests.sh`.

**Where:** `ai/BugReportDrafter` — when a scenario fails, the Gherkin steps (with the failed one marked), error, app-only logcat, UI tree and screenshot are sent to Claude (`claude-opus-5-5`, low effort). It returns a **bug-report draft**: verdict (app bug / test issue / environment / unclear), title, severity, steps to reproduce (from the Gherkin), expected/actual, evidence lines, notes. It is attached to the Allure report and printed in the CI job summary.

**Why there:** turning a red run into a bug report is the slowest part of triage, and writing bug reports is a daily QA task. Cucumber steps already read like reproduction steps, which gives the model a strong starting point.

**Guard rails / trade-offs**
- *Advisory only* — never changes a result, never retries or "heals" a test; a human reviews and files the report.
- *Optional & fail-safe* — off without `ANTHROPIC_API_KEY` or with `AI_FAILURE_SUMMARY=0`; any API error is logged to `ai_error.txt` and ignored.
- *Cost* — one call per **failed** scenario only; zero on a green run.
- *Privacy* — only the app's own logcat lines and screen are sent.
- *Hallucination* — the prompt requires evidence quotes and allows "UNCLEAR"; the raw artifacts sit next to the draft.
- *Not verified against the live API* — see the status note at the top of this section.

**Where I deliberately did not use AI:** locators and assertions (stable ids; AI would add latency and non-determinism) and visual checks — BUG-3 is a geometry check, BUG-7 a deterministic WCAG contrast calculation; both give the same answer every run.

## CI

`.github/workflows/android-tests.yml`: `unit` job (seconds) → `ui` job on an API 30 Google Play emulator (`reactivecircus/android-emulator-runner`, KVM, AVD snapshot cache, disk clean-up).

- **Allure report of the latest `main` run is published to GitHub Pages** (badge at the top): the report is generated with the Allure CLI even when scenarios fail, keeps history from the previous report (trend charts), shows environment info and the GitHub Actions run as executor, and groups known bugs in their own category.
- **Why a separate repo:** this code repo stays private (as the assignment asks), and on the free plan GitHub Pages works only for public repos. So only the generated report goes to the public repo [`mobile-qa-automation-java-report`](https://github.com/ig0rkorol/mobile-qa-automation-java-report) (branch `gh-pages`), pushed with a fine-grained token (`REPORT_REPO_TOKEN` secret, *Contents: read and write* on that one repo). Without the secret the publish step is skipped with a warning, the rest of CI is unaffected.
- The job's verdict comes from the result gate: red on new failures, crashes/ANRs or a fixed known bug; known bugs alone keep it green (they are red in the report). The test step continues on failure only so the report always gets published.
- Cucumber HTML report and failure artifacts are uploaded as `test-results-api30`; AI drafts would appear in the job summary once `ANTHROPIC_API_KEY` is added (it is not yet — see "AI in the framework").

## Paywall: what to check on a signed-in device (manual)

This build's paywall is a stub. With real billing on a device signed in with a **license-tester** account: prices load and are localized; Subscribe/Purchase open the Play purchase sheet with the right product; successful, cancelled, pending and failed purchases are handled; Restore returns existing entitlements; premium unlocks the download and survives reinstall; no network during purchase; double tap does not start two billing flows (BUG-1).

## Known limitations / next steps

1. AI bug-report drafts have never run: the `ANTHROPIC_API_KEY` secret is not added, so all runs so far had the AI step off. Next: add the key and check a draft on a deliberately broken scenario (e.g. a changed locator → expected verdict "TEST/FRAMEWORK ISSUE").
1. API 34 emulator in CI failed in the Python version of this suite (app never reached the splash, emulator GPU errors) — not re-tried here; to investigate with HW GPU before adding it to the matrix.
2. Real billing scenarios with Play test products once a billing-enabled build exists.
3. Performance budget for cold start and paywall open (BUG-4) with Macrobenchmark/`am start -W`.
4. Accessibility: content descriptions, touch target sizes, font scale.

## Scaling to 20 apps and several devices / OS versions

- **Core as a library.** `src/main` becomes a versioned internal Maven artifact; each app repo holds only page objects, steps, features and `framework.properties`. Shared flows (paywall, onboarding, permission dialogs) live as shared step libraries, because apps built on one SDK repeat them.
- **Config-driven targets.** App × device × OS is data: a matrix per app consumed by CI; selection via properties/env vars as today.
- **Devices.** Emulators on KVM runners for PRs; a real-device cloud nightly for OEM-specific issues (BUG-7 shows why real devices matter). Only `APPIUM_URL` changes.
- **Speed.** Parallel execution per device (Cucumber parallel + one Appium session per worker); tiers by tag: `@smoke` on every PR, full on merge, device matrix nightly.
- **Stability.** Allure history/TestOps for flaky-test tracking and quarantine instead of retries; AI drafts grouped across apps to spot shared root causes.
