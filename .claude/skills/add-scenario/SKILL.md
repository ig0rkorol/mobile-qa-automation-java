---
name: add-scenario
description: Add or change a Cucumber scenario in this suite following its conventions (page objects, thin steps, explicit waits, cold start, device-state restore, tags). Use when the user asks to cover a new behaviour, screen or risk with an automated test.
---

# Add a scenario

## 1. Decide if it belongs in automation

Check `TEST_PLAN.md` §2–4: what priority (P0–P3) the behaviour has and whether it is listed as manual. Real purchases, visual polish and performance stay manual — say so instead of automating them.

## 2. Write the Gherkin first

- Pick the feature by area: `launch`, `paywall`, `lifecycle`, `appearance`, `known_bugs`, `selftest` (in `src/test/resources/features/`).
- Start from a cold app: `Given the main screen is open` or `When the app is launched`.
- Use user language; one behaviour per scenario; `Scenario Outline` + `Examples` for "every row / every button".
- Tags: area tag comes from the feature; add `@smoke` only for P0, `@severity=critical|normal|minor`, `@issue=BUG-n` when it relates to a bug.
- Reuse existing phrases first:
  ```bash
  grep -rhn '@Given\|@When\|@Then' src/test/java/io/github/ig0rkorol/qa/steps/
  ```

## 3. Implement missing pieces (in this order)

1. **Locator** → the page object in `src/main/java/.../pages/` (`id("resource_id")`; find ids with `adb shell uiautomator dump`). Never in steps.
2. **Action/query** → a page-object method with an explicit wait (`find`, `waitGone`, `isShown(timeout)`); no `Thread.sleep`.
3. **Step** → a thin method in the matching steps class (`AppSteps`, `PaywallSteps`, `KnownBugSteps`), AssertJ with an `.as("…")` message that explains the failure in user terms.
4. **Device changes** (rotation, network, theme, settings) → record in `ScenarioState` and undo in `Hooks.restoreDevice()`.

## 4. Verify

```bash
mvn -B -q test-compile
./scripts/run_tests.sh -Dcucumber.filter.tags="@<your tag or feature tag>"
```
- Run it 3 times (flakiness) and, if it asserts a failure path, make it fail once on purpose to see the message and the artifacts.
- Update `README.md` (scenario count, coverage) and `TEST_PLAN.md` if a new risk is covered.
