# Test Plan — Interview Project (`com.zipo.interviewproject`)

Written after ~1h of exploratory testing on an API 30 Google Play emulator, **before** any test code.

## 1. What the app is (as observed)

| Screen | Implementation | Key facts |
|---|---|---|
| Splash | `SplashActivity` (launcher) | Title "Interview Project" + spinner. Timer-based (~4–6 s incl. cold start), goes to Main also when offline. Back during splash exits the app and cancels navigation. |
| Main | `MainActivity`, `RecyclerView` `list_rv` | 11 rows "Earth 1…11", each with a `DOWNLOAD` button (`my_adapter_item_btn`). |
| Paywall | `AlertDialog` over `MainActivity` (no own activity) | Title "Premium", message says billing is disabled. 4 buttons: `SUBSCRIBE`, `PURCHASE`, `RESTORE PURCHASES`, `NOT NOW`. The first three close the dialog and show a toast `Test paywall: <action> (no-op)`; `NOT NOW`, Back and tap-outside close it silently. |

All interactive elements have stable `resource-id`s — locators will be id-based, not text/xpath based.

## 2. What the app must get right (priorities)

| Pri | Capability | Why it matters |
|---|---|---|
| **P0** | App starts, Splash → Main without crash/ANR | Nothing else matters if launch fails; first-impression & store vitals. |
| **P0** | `DOWNLOAD` opens the paywall, from any row | This is the monetization entry point — a broken paywall = zero revenue. |
| **P0** | Paywall shows its offer content & all 4 actions are reachable | User must be able to buy **and** to leave. |
| **P1** | Each paywall action gives the right outcome (feedback toast / dismissal) and returns to a usable Main | Dead-end or silent failure on purchase/restore = lost revenue + support tickets. |
| **P1** | Paywall can always be dismissed (Not now / Back / outside tap) | A non-dismissable paywall is a store-policy and UX problem. |
| **P1** | No crash/ANR across the core journey | Android vitals thresholds affect store ranking. |
| **P2** | State survives lifecycle: rotation, background/foreground, process death | Common real-world interruptions. |
| **P2** | Works offline / poor network | Splash and paywall must not hang. |
| **P3** | Layout/cosmetics in landscape and small screens, performance (jank) | Quality, but lower business impact. |

## 3. Risks — what could break and the impact

| Risk | Likelihood | Impact | Covered by |
|---|---|---|---|
| Crash on launch / splash never finishes (stuck spinner) | Low | **Critical** — app unusable | Auto (smoke) |
| Download tap does nothing / wrong row handler | Med | **High** — no monetization | Auto (parametrized over rows, incl. last row after scroll) |
| Paywall cannot be closed, or Back exits the app instead | Low | High | Auto |
| Paywall action buttons silently fail | Med | High | Auto (toast text check) |
| Double tap opens several paywalls / several billing flows | **Observed** | Med–High (duplicate purchase flows on a real device) | Auto (regression test for the bug) |
| Paywall lost/leaked on rotation | **Observed** | Med — user loses the offer, `WindowLeaked` | Auto |
| Paywall buttons clipped in landscape | **Observed** | Med — "Not now" unreachable | Auto (element fully visible check) |
| Splash timer fires while app is backgrounded (pre-API 29 pops Main over other apps) | Med | Low–Med | Manual on API ≤ 28 |
| Main-thread jank on Download tap (35–45 skipped frames) | **Observed** | Low–Med | Manual / perf tooling, not functional suite |
| Real billing (prices, purchase, restore, pending, refunds) | n/a in this build | **Critical** in production | Manual on signed-in device / license testers |

## 4. Automate vs. manual

**Automate** (deterministic, high-value, run on every build):
- Smoke: cold launch → splash visible → main list loaded; no crash/ANR.
- Paywall open from first, middle and last (scrolled) rows.
- Paywall content: title, message, all 4 buttons present, enabled and fully on-screen.
- Each action: Subscribe / Purchase / Restore → expected toast + dialog closed; Not now / Back / tap-outside → closed, still on Main.
- Lifecycle: rotation with paywall open, background/foreground, Back during splash.
- Bug regressions (`@known-bug`): double tap (BUG-1), rotation (BUG-2), landscape clipping (BUG-3), dark-theme readability (BUG-7, WCAG contrast check).
- Offline launch → reaches Main and paywall still opens.
- Global guard on **every** test: fail on `FATAL EXCEPTION`, `ANR in com.zipo…` or a native crash of the app in that test's logcat.

**Leave manual / exploratory** (and why):
- Real purchase flows and price display — needs a signed-in Play account + license tester; can't run on CI.
- Visual polish (alignment, colors, typography) — cheaper by eye; automated pixel diffs are flaky across emulators. Exception: text contrast, which is measurable (WCAG ratio) and stable → automated for BUG-7. No AI visual checks: their answer is not deterministic.
- Performance/jank — needs dedicated tooling (Macrobenchmark / Perfetto), not functional UI tests.
- Accessibility (TalkBack, font scale), OEM-specific behavior, real-device interruptions (calls, low memory).
- Random stress (monkey) — useful for exploration, too noisy to gate CI.

## 5. Tool choice (summary — details in README)

**Java + Appium (UiAutomator2) + Cucumber + Spring + Allure.** Black-box: we only have the APK, so Espresso is out; UiAutomator2 drives the real app. Cucumber scenarios make the test intent readable for the whole team (devs, product) — useful for a monetization flow that is discussed with non-QA people. Spring wires page objects, device/driver services and config via DI, so steps stay thin and the core can be reused across apps. Allure gives a report with screenshots, logcat and the AI bug-report draft attached to each failed scenario.

## 6. When is coverage "enough"

- Every **P0 and P1** row in §2 has at least one automated, stable test, and every risk marked *Auto* in §3 has a test.
- Every bug that can be checked deterministically has a regression test (BUG-1/2/3/7, tagged `@known-bug`: the scenario asserts the correct behaviour, so it is red while the bug exists and is listed under "Known bugs" in the report; CI fails only on new failures, and when the scenario turns green the tag is removed). BUG-4/5/6 (performance, cosmetics) are documented in BUGS.md only, for the reasons in §4.
- The run verdict is a pass 3 times in a row on CI with no retries (only the known bugs red), and the suite runs in < 10 min.
- What remains is consciously listed as manual above — coverage is "enough" when the remaining risk is explicitly owned, not when a % is reached.

## 7. Environment

- Emulator: Pixel 3a profile, **API 30, `google_apis_playstore` x86**, not signed in to Play (paywall is a test stub in this build anyway).
- CI: GitHub Actions, `reactivecircus/android-emulator-runner`.
- Signed-in device checks (not automated): real prices load, purchase sheet opens, restore with a previous purchase, cancelled/pending purchase handling.
