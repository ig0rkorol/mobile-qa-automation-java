# Mobile QA Automation — Interview Project (Java)

[![Android UI tests](https://github.com/ig0rkorol/mobile-qa-automation-java/actions/workflows/android-tests.yml/badge.svg)](https://github.com/ig0rkorol/mobile-qa-automation-java/actions/workflows/android-tests.yml)
[![Allure Report](https://img.shields.io/badge/Allure-Report-orange)](https://ig0rkorol.github.io/mobile-qa-automation-java-report/)

Automated UI test suite for the 3-screen Android app `com.zipo.interviewproject`
(Splash → Main list → Paywall), built with **Java 21 + Appium (UiAutomator2) + Cucumber + Spring + Allure**.

<a href="docs/allure-report-overview.png" title="Open full size"><img src="docs/allure-report-overview.png" alt="Allure report: 24 scenarios, 20 passed, 4 failed — the 4 known bugs" width="480"></a>

| Document | What's inside |
|---|---|
| [TEST_PLAN.md](TEST_PLAN.md) | Risks, priorities, automate-vs-manual, coverage criteria (committed before any test code) |
| [BUGS.md](BUGS.md) | 7 bugs: steps, expected/actual, severity, screenshots |
| [AI_PROMPTS.md](AI_PROMPTS.md) | Prompts used to build this + the prompt used inside the framework |

## Summary

- **Covered:** app start without crash/ANR, DOWNLOAD → paywall from every row, paywall content, feedback for every paywall action, the paywall can always be left, background/rotation/offline, readability in both themes.
- **Bugs:** 7 found, all in [BUGS.md](BUGS.md). 4 are automated and red in the Allure report (category *Known bugs — still present*); 3 are documented only — performance and cosmetics are checked with a profiler or by eye, not by UI tests.
  - **BUG-1** (Medium, automated) — double tap on DOWNLOAD opens two paywalls → two purchase flows on a real billing build.
  - **BUG-2** (Medium, automated) — the paywall is lost on rotation (`WindowLeaked`).
  - **BUG-3** (Medium, automated) — NOT NOW is cut off in landscape; on the Samsung phone it is not on screen at all.
  - **BUG-7** (Medium, automated) — row titles are unreadable in dark theme (contrast 1.12:1); found only on a physical phone.
  - **BUG-4** (Low–Medium, documented) — ~1.4 s UI freeze when the paywall opens.
  - **BUG-5** (Low, documented) — DOWNLOAD buttons misaligned in rows "Earth 10/11".
  - **BUG-6** (Low, documented) — the splash screen shows the app bar.
- **Result:** 24 scenarios — 20 pass, 4 fail = the known bugs BUG-1/2/3/7 (red on purpose, see *Known bugs*). CI is green because only new failures fail the run.
- **AI step is implemented but has not run yet** — no `ANTHROPIC_API_KEY` was available (see *AI in the framework*).
- **Scope & time:** this goes beyond a minimal solution (report publishing, result gate, AI assistant setup); with a strict timebox I would stop after the suite, diagnostics, CI and README.

## Run it — one command

Prerequisites: JDK 21, Maven 3.6+, Android SDK (`ANDROID_HOME`), Node.js 18+, a booted emulator or a connected phone.

```bash
./scripts/run_tests.sh
```

Installs Appium + UiAutomator2 if missing, runs all scenarios (Appium is started by the suite), builds the Allure report and prints the verdict (`GATE PASS/FAIL`).

```bash
ANDROID_SERIAL=<serial> ./scripts/run_tests.sh                     # pick a device (adb devices)
./scripts/run_tests.sh -Dcucumber.filter.tags="@smoke"             # P0 only
mvn -B test -Punit                                                 # framework unit tests, no device
```

Other env vars: `APPIUM_URL` (external Appium server), `TIMEOUT_SCALE` (slow machines/CI), `APP_PATH`, `ANTHROPIC_API_KEY`. Defaults: `src/main/resources/framework.properties`.

**Allure report:** online via the badge above (latest `main` run). Locally, after a test run:

```bash
mvn allure:serve       # opens report in browser automatically

# Or generate static files:
mvn allure:report      # → target/allure-report/index.html
```

Open the static report via `allure:serve` or any local web server — double-clicking `index.html` shows an empty page (browsers block its data on `file://`). Report categories, incl. *Known bugs — still present*, are added by the build automatically.

## Why this stack

- **Appium (UiAutomator2):** only a debug APK, no sources — Espresso is out. Same approach works for iOS and device clouds.
- **Cucumber:** paywall behaviour is discussed with devs and product; scenarios read as specs, `Scenario Outline` covers "every row / every button / every way to close".
- **Spring:** page objects, adb, driver and diagnostics are injected into thin steps; the `src/main` core has no Cucumber dependency and can be reused.
- **Allure:** steps, severity, bug links, and screenshot + logcat + UI tree on every failure.
- **Trade-off — heavier than plain JUnit tests.** For three screens plain JUnit would be enough.
  - *Cost:* one test = a `.feature` line + a step method + a page-object method; more dependencies to keep compatible (Cucumber, Spring, Allure); longer debugging path (step text → step method) and a steeper start for newcomers.
  - *Gain:* scenarios readable by devs and product (paywall behaviour is discussed outside QA); `Scenario Outline` instead of copy-paste; a Cucumber-free core reusable across many apps (see *Scaling*).

## Structure

```
src/main/java/io/github/ig0rkorol/qa/     reusable core (no Cucumber)
├── config/                               Spring config, settings from framework.properties + env vars
├── driver/                               Appium session, app control (cold start, rotation)
├── device/Adb                            logcat, network, system theme
├── health/HealthChecker                  crash / ANR detection
├── diagnostics/                          screenshot, logcat, UI tree on failure
├── visual/ContrastChecker                WCAG text contrast
├── ai/BugReportDrafter                   AI bug-report draft
└── pages/                                Splash, Main, Paywall — the only place with locators

src/test/java/io/github/ig0rkorol/qa/
├── steps/                                thin step classes
│   ├── Hooks                             safety nets: crash guard, artifacts, device restore
│   └── KnownBugReportListener            marks known bugs in the Allure report
└── unit/                                 device-free tests of the core

src/test/resources/features/              launch, paywall, lifecycle, appearance,
                                          known_bugs, selftest

scripts/
├── run_tests.sh                          one-command run
└── known_bug_gate.py                     run verdict (fails only on new problems)

allure/categories.json                    report categories
.claude/                                  instructions for AI assistants
```

**To add a test:** write a scenario with existing steps; new locators go to a page object, new checks to a step. Diagnostics and crash detection come from `Hooks`.

## Key decisions

- **Locators:** `resource-id` only, no coordinates; XPath only for row titles and toasts.
- **No fixed sleeps:** explicit waits; timeouts in one place, scaled by `TIMEOUT_SCALE`.
- **Cold start per scenario:** independent, order-free scenarios (~5 s each for the splash — worth it).
- **Known bugs are red.** `@known-bug` scenarios assert the *correct* behaviour, so BUG-1/2/3/7 fail while the bugs exist and Allure files them under *Known bugs — still present*. The run verdict comes from `scripts/known_bug_gate.py`, not Maven: it fails on new failures, on any crash/ANR, or when a known bug starts passing (fixed → remove the tag). Plain `mvn test` therefore always reports the 4 known failures.
- **Device state is restored** after every scenario (rotation, network, theme).
- **Timing:** "Back during splash" is reported as *skipped*, not failed, when a slow emulator ends the splash before Back can land — its precondition can't be created there.

## Failure diagnostics

Every failed scenario gets `artifacts/<scenario>/`, also attached to Allure: `screenshot.png`, `logcat.txt` (this scenario only), `logcat_app.txt` (the app's lines — read first), `page_source.xml`, `error.txt` (failed step + stack trace), `bug_report_draft.md` (AI, if enabled).

<a href="docs/allure-report-failure.png" title="Open full size"><img src="docs/allure-report-failure.png" alt="Allure test page of BUG-3: steps, the failed step with 'Known bug BUG-3 is still present', and Tear down attachments: screenshot, logcat (app), logcat (full), UI hierarchy" width="480"></a>

<sub>A failed scenario in Allure (click for full size): the failed step with its message, and under *Tear down* the screenshot, app and full logcat and UI hierarchy captured at the moment of failure.</sub>

### What the report shows when a test fails

1. **Overview / Categories** — failures are grouped: *Known bugs — still present* (expected), *Product defects* (new), *App crash / ANR*.
2. **Click the red scenario** — the steps are listed and the failed one is marked, with the message (e.g. `'Not now' is clipped or not on screen`).
3. **Tear down → attachments:**
   - `screenshot` — the screen at the moment of failure;
   - `logcat (app)` — only the app's log lines for this scenario, read this first;
   - `logcat (full)` — the whole device log for this scenario;
   - `UI hierarchy` — element ids and texts, to tell a changed locator from a real bug.
4. The same files are in `artifacts/<scenario>/` locally and in the `test-results-api30` artifact of the CI run.

**Crash/ANR guard:** after every scenario its logcat is scanned for the app's `FATAL EXCEPTION`, `ANR in …` and native crashes; the scenario fails even if all steps passed. Other apps' crashes are ignored. The guard is tested itself (unit tests + `selftest.feature` crashing the app with `am crash`).

## AI in the framework

**Where:** `ai/BugReportDrafter`. When a (non-known-bug) scenario fails, its Gherkin steps, error, app logcat, UI tree and screenshot go to Claude; it returns a **bug-report draft**: verdict (app bug / test issue / environment / unclear), title, severity, steps, expected/actual, evidence. Attached to Allure and the CI job summary.

**Why there:** turning a red run into a bug report is the slowest part of triage, and Cucumber steps already read like reproduction steps.

**Guard rails:** advisory only — never changes a result, never "heals" a locator; off without the key; one call per failed scenario, nothing on a green run; only the app's own logcat and screen are sent; the prompt demands evidence and allows "UNCLEAR".

**Not used for:** locators, assertions and visual checks (BUG-3 is a geometry check, BUG-7 a WCAG contrast calculation) — they must give the same answer every run.

> **Status: not run yet.** No `ANTHROPIC_API_KEY` was available, so every run so far had the AI step off. Verified: it compiles against the Anthropic Java SDK and the suite runs normally without it. Not verified: a real call and draft quality. To enable: add the key as the `ANTHROPIC_API_KEY` Actions secret (or `export` it locally).

**For AI assistants working on the repo:** `.claude/` holds project instructions (`CLAUDE.md`), skills (`triage-failure`, `known-bug`, `add-scenario`, `run-on-device`) and shared permissions (`settings.json`).

## CI

`.github/workflows/android-tests.yml`: unit tests → UI tests on an API 30 Google Play emulator (KVM, AVD cache). The Allure report of `main` is published to GitHub Pages with run history. Because this repo must stay private and free-plan Pages need a public repo, only the generated report goes to the public repo [`mobile-qa-automation-java-report`](https://github.com/ig0rkorol/mobile-qa-automation-java-report). Failure artifacts are uploaded as `test-results-api30`.

## Paywall: what to check on a signed-in device (manual)

With a license-tester account and real billing: prices load and are localized; Subscribe/Purchase open the Play sheet with the right product; success, cancel, pending and failure are handled; Restore returns entitlements; premium survives reinstall; no network during purchase; a double tap doesn't start two purchases (BUG-1).

## Known limitations / next steps

1. **AI drafts never ran** — add the key, then check a draft on a deliberately broken scenario (changed locator → "TEST/FRAMEWORK ISSUE").
2. **Only API 30 in CI** — an API 34 emulator run failed earlier (app never reached the splash, emulator GPU errors); investigate with a hardware GPU before adding it.
3. **Physical phone only locally:** the suite was run on a Samsung Galaxy A40 (Android 11, dark theme) during development — that is where BUG-7 was found and BUG-3 turned out worse; CI covers only the emulator.
4. Real billing scenarios once a billing-enabled build exists; performance budget for cold start / paywall open (BUG-4); accessibility checks.

## Scaling to 20 apps and several devices / OS versions

- **Core as a library:** `src/main` becomes a versioned Maven artifact; each app repo keeps only page objects, steps, features and config. Shared flows (paywall, onboarding, permissions) become shared step libraries.
- **Config-driven targets:** app × device × OS is data — a CI matrix per app.
- **Devices:** emulators on KVM runners for PRs, a real-device cloud nightly (BUG-7 shows why). Only `APPIUM_URL` changes.
- **Speed:** parallel workers, one device each; `@smoke` on every PR, full suite on merge, device matrix nightly.
- **Stability:** flaky-test tracking and quarantine from Allure history instead of retries; AI drafts grouped across apps to spot shared root causes.
