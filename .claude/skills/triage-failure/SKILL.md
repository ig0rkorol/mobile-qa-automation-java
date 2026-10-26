---
name: triage-failure
description: Analyse a failed scenario of this Android suite and decide whether it is an app bug, a test/locator issue, a timing issue or an environment problem; then propose the fix or a bug report. Use when a run or CI is red, when the user asks "why did this test fail", or before changing any failing test.
---

# Triage a failed scenario

Goal: a verdict backed by evidence — **APP BUG**, **TEST/LOCATOR ISSUE**, **TIMING ISSUE**, **ENVIRONMENT ISSUE** or **UNCLEAR** — and the next action. Never change a test before the verdict.

## 1. Collect the evidence

- Local run: `artifacts/<Scenario_name>/` → `error.txt` (failed step + stack trace), `logcat_app.txt` (read first), `logcat.txt`, `page_source.xml`, `screenshot.png` (look at it), `bug_report_draft.md` if AI was enabled.
- CI run: the `test-results-api30` artifact has the same folders; the public Allure report is at https://ig0rkorol.github.io/mobile-qa-automation-java-report/ (Categories tab first).
- Is the scenario tagged `@known-bug`? Then a failure is expected — check that the message still describes the bug from `BUGS.md`, and stop.
- Run the gate on the results: `python3 scripts/known_bug_gate.py target/allure-results`.

## 2. Classify

| Signal | Likely verdict | Check |
|---|---|---|
| `App health check failed`, `FATAL EXCEPTION`, `ANR in com.zipo.interviewproject` | APP BUG (crash/ANR) | stack trace in `logcat_app.txt` |
| `Element … not found`, and `page_source.xml` shows the same widget with a **different** `resource-id`/text | TEST/LOCATOR ISSUE | grep the old and the new id in `page_source.xml` |
| `Element … not found`, the screen in `screenshot.png` is still the splash / previous screen | TIMING ISSUE | durations in `logcat.txt` (`Displayed …: +Ns`), `TIMEOUT_SCALE` |
| Element is there but behaviour is wrong (two dialogs, wrong text, dialog gone) | APP BUG | reproduce manually with adb (step 3) |
| `no such device`, Appium session errors, `adb: device offline`, emulator GPU errors | ENVIRONMENT ISSUE | `adb devices`, emulator log |
| Passes on re-run without changes | flaky → TIMING or ENVIRONMENT | run it 3× before concluding |

## 3. Reproduce before deciding "app bug"

```bash
adb shell am force-stop com.zipo.interviewproject
adb shell am start -W -n com.zipo.interviewproject/.SplashActivity
adb exec-out screencap -p > /tmp/now.png
adb shell uiautomator dump /sdcard/d.xml && adb shell cat /sdcard/d.xml
```
Reproduce at least twice. Discard reproductions that were caused by your own mistakes (wrong coordinates, app already in the background).

## 4. Act on the verdict

- **APP BUG** → write it in `BUGS.md` format (title, severity with reason, steps, expected, actual, evidence) — use the `known-bug` skill to add it.
- **TEST/LOCATOR ISSUE** → fix the locator **only in `src/main/java/.../pages/`**; say in the summary which id changed and why that is not a regression. Do not change locators automatically to make CI green — ask the user when unsure.
- **TIMING ISSUE** → replace the race with an explicit wait for the right condition; never add a sleep, never just raise timeouts.
- **ENVIRONMENT ISSUE** → do not touch the tests; report what is wrong with the device/CI.

## 5. Report

State the verdict, the 1–3 lines of evidence that decided it, and what you changed (or why nothing).
