---
name: known-bug
description: Add a newly found bug to BUGS.md with a red @known-bug regression scenario, or retire a known bug that is fixed. Use when a bug is confirmed in this app, when a @known-bug scenario starts passing ("seems fixed"), or when the user asks to document a bug.
---

# Known bugs: add or retire

How known bugs work here: a `@known-bug @issue=BUG-n` scenario asserts the **correct** behaviour, so it is red while the bug exists. `KnownBugReportListener` files it under "Known bugs — still present" in Allure; `scripts/known_bug_gate.py` keeps the run green for it and fails the run when it passes.

## Add a bug

1. **Reproduce twice** (see the `triage-failure` skill) and note the device, Android version and theme.
2. **BUGS.md** — next free number `BUG-n`, same format as the existing entries:
   - title (what is broken, where), **Severity** with a one-line reason (monetization/paywall issues rank higher), reproducibility if not 100%;
   - **Steps**, **Expected**, **Actual** (with numbers: px, contrast ratio, log line);
   - evidence: screenshot in `docs/bugs/<short_name>.png`, logcat line if relevant.
3. **Scenario** — in `src/test/resources/features/known_bugs.feature` (or the feature of that area), tagged `@known-bug @issue=BUG-n @severity=<level>`, name `BUG-n — <what must be true>`, steps asserting the correct behaviour. Reuse existing steps; new assertions go to `KnownBugSteps` / page objects.
4. **Prove it fails for the right reason**: run only it and read the message.
   ```bash
   ./scripts/run_tests.sh -Dcucumber.filter.tags="@issue=BUG-n"
   ```
   The failure must describe the bug (e.g. "contrast 1.12:1"), not a missing element or a timeout. The gate must say `GATE PASS` with the bug listed under "Known bugs still present".
5. If the bug can't be checked automatically (performance, pure cosmetics), document it in BUGS.md only and say why.

## Retire a fixed bug

Trigger: the gate reports "Known bugs that now PASS" / Allure category "Known bug seems fixed".

1. Verify the fix manually on a device — a pass can also mean the check got weaker.
2. Remove `@known-bug` (keep `@issue=BUG-n` for traceability). The scenario becomes a normal regression check.
3. In BUGS.md mark the bug **Fixed in <version/date>**; keep the entry.
4. Run the scenario and the gate again.
