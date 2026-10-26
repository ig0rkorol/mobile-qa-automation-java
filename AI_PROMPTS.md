# AI prompts used

## 1. AI assistant used to build the project

Tool: **Claude Code** (desktop app, model Claude Opus 5.5) with shell access to the emulator, a physical Samsung device, adb, Maven and git.
My prompts (originally in Ukrainian, translated):

1. *"Break down the task and give me a short execution plan."* — assignment zip attached.
   → Claude read the brief, inspected the APK manifest with `aapt` and proposed a plan.
2. *"Start an emulator with Google Play, install the APK, explore the 3 screens and start writing TEST_PLAN.md."*
   → Exploration via `adb`, `uiautomator dump` and screenshots (all screens, all paywall buttons, rotation, Back/Home during splash, double tap, offline, process death, monkey). Bugs 1–6 found, test plan written.
3. *"Here is the job description — what matters, and what should change in this implementation?"*
   → Conclusions: the role is mostly manual testing + monetization + AI for bug reports, so the AI step here produces **bug-report drafts**, not just summaries.
4. *"Do the task in Java too, in a separate repository: Java + Spring + Cucumber + Appium + Allure report."*
   → This repository. A first prototype was written in Python (pytest + Appium); this Java version (my main stack) is the one submitted. Same test plan and bugs; the core was re-designed for Spring DI and Cucumber.
5. *"Run it on my local device"* (Samsung Galaxy A40, Android 11) → BUG-7 (dark theme) found there; *"add BUG-7 with a screenshot and a regression test"*.
6. *"Publish the Allure report on GitHub with a badge that opens the latest run, like in my other project."*
   → GitHub Pages needs a public repo on the free plan, and this repo must stay private, so only the generated report is pushed to a separate public repo with a fine-grained token (*Contents: read and write* on that repo only). History is kept for trend charts.
7. *"If a bug is current, it must be failed in the report."* + *"mark known-bug scenarios separately and show GitHub Actions as executor."*
   → `@known-bug` scenarios now assert the correct behaviour (red while the bug exists); an Allure listener + `categories.json` group them as "Known bugs — still present"; the run verdict moved to `scripts/known_bug_gate.py` (fails only on new failures, crashes/ANRs or a fixed known bug); report built with the Allure CLI so the executor is GitHub Actions.
8. *"Add instructions like `.claude/` so AI is used more effectively in the project."*
   → `.claude/CLAUDE.md` (commands, rules), four skills (`triage-failure`, `known-bug`, `add-scenario`, `run-on-device`) and `settings.json` with shared permissions. Writing `settings.json` was first blocked by Claude Code's own guard against the assistant widening its permissions; it was created after I explicitly confirmed it.
9. *"Analyse the README against the assignment and remove what is excessive"* + *"check everything is committed and every point of the assignment is covered."*
   → README cut from 194 to 121 lines without losing required content; three statements in TEST_PLAN.md that no longer matched the code were corrected.

### How I steered / checked the AI output
- Every bug was reproduced at least twice; wrong early reproductions (double tap landing between rows) were discarded, not reported.
- Each `@known-bug` scenario was checked to fail for the documented reason; BUG-7 contrast was measured (1.12:1 vs 21:1), not estimated.
- The crash guard was proven against a real crash (`am crash`), and the result gate against fake results (new failure, fixed known bug, crash) before being trusted.
- A red CI run was diagnosed from the logs (Back-during-splash racing the splash timer on a slow emulator) instead of being retried until green.
- I decided **not** to let AI fix locators or commit on its own: a changed id may be the regression itself (see README, *AI in the framework*).
- Library versions were looked up on Maven Central and SDK class names checked in the jar, not guessed; README commands were tried in a clean copy of the repo.
- The AI step inside the framework has **not** run yet (no `ANTHROPIC_API_KEY`); this is stated in the README rather than claimed as working.
- Numbers in the README come from actual runs.

## 2. Prompt used inside the framework (AI bug-report draft)

`ai/BugReportDrafter.java`, sent with the failure screenshot, Gherkin steps (failed step marked), error, `logcat_app.txt` and `page_source.xml`:

```text
You are a senior mobile QA engineer. A UI test scenario for an Android app failed.
You get: the Gherkin scenario with the step that failed, the error, the app's logcat
for the scenario, the UI hierarchy and a screenshot taken at the moment of failure.

First decide whether this is an app bug. Then write a bug-report draft in markdown:
**Verdict:** APP BUG | TEST/FRAMEWORK ISSUE | ENVIRONMENT ISSUE | UNCLEAR
**Title:** one line, what is broken and where
**Severity:** Critical | High | Medium | Low — with a short reason
**Steps to reproduce:** numbered, user-level (derived from the Gherkin steps)
**Expected result:** / **Actual result:**
**Evidence:** up to 3 bullets quoting the decisive log line or UI fact
**Notes:** suspected cause or what to check next, one or two sentences

Use only the evidence given. If the verdict is not APP BUG, say why in Notes and keep
the rest short. Prefer UNCLEAR to guessing.
```

Design notes: the structure matches the bug format in BUGS.md so a draft can be pasted with light edits; the verdict comes first so test/environment failures are not filed as app bugs; evidence quotes and "UNCLEAR" limit confident guessing.
