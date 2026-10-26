# Bugs found

Environment: Android Emulator Pixel 3a, API 30 (`google_apis_playstore`, x86), not signed in to Play. App `com.zipo.interviewproject` 1.0 (1), debug build.

Severity scale: **Critical** (blocks core flow / data loss) · **High** (core flow broken with workaround) · **Medium** (wrong behavior, limited impact) · **Low** (cosmetic / minor).

---

## BUG-1 — Rapid double tap on DOWNLOAD opens two stacked paywalls

**Severity:** Medium (High once real billing is wired — may start two purchase flows)
**Reproducibility:** ~50% (2/4 attempts with two taps < 100 ms apart)

**Steps**
1. Launch the app, wait for the Main list.
2. Double-tap quickly on `DOWNLOAD` in the "Earth 1" row.
3. Press Back once.

**Expected:** One paywall opens; one Back closes it and returns to the list.
**Actual:** Two paywall dialogs are stacked; after the first Back a second identical paywall is still shown, a second Back is needed.

**Note:** Button is not debounced / dialog is not guarded by "already showing" state.

---

## BUG-2 — Paywall is lost on screen rotation (`WindowLeaked`)

**Severity:** Medium

**Steps**
1. Launch the app, tap `DOWNLOAD` on any row — paywall opens.
2. Rotate the device (portrait ↔ landscape).

**Expected:** Paywall is still shown after rotation (state preserved).
**Actual:** Paywall disappears, user is back on the list. Logcat:
```
E WindowManager: android.view.WindowLeaked: Activity com.zipo.interviewproject.MainActivity has leaked window DecorView@…[MainActivity] that was originally added here
```

**Note:** Dialog is a plain `AlertDialog` not managed by a `DialogFragment`, so it is neither restored nor dismissed on configuration change.

---

## BUG-3 — In landscape the "NOT NOW" button on the paywall is cut off

**Severity:** Medium (the user can still leave via Back / outside tap, but the explicit dismiss action is not visible)

**Steps**
1. Rotate the device to landscape.
2. Tap `DOWNLOAD` on any row.

**Expected:** All 4 paywall buttons are fully visible, or the dialog content is scrollable.
**Actual:** `NOT NOW` is clipped at the bottom of the dialog (visible bounds 47 px of 132 px; text not visible) and the dialog is not scrollable.

![landscape](docs/bugs/landscape_not_now_clipped.png)

---

## BUG-4 — UI freezes for ~1.4 s when the paywall opens

**Severity:** Low–Medium (perceived lag; risk of ANR on low-end devices)

**Steps**
1. Launch the app, tap `DOWNLOAD`.
2. Watch logcat for the app process.

**Expected:** Dialog opens within one or two frames.
**Actual:** Each time the paywall opens:
```
I Choreographer: Skipped 37–45 frames!  The application may be doing too much work on its main thread.
I OpenGLRenderer: Davey! duration=1403ms
```
Reproduced on every open (emulator; needs confirming on a real device with a profiler).

---

## BUG-5 — DOWNLOAD button is misaligned for rows "Earth 10" and "Earth 11"

**Severity:** Low (cosmetic)

**Steps**
1. Launch the app, scroll to the bottom of the list.

**Expected:** All `DOWNLOAD` buttons are aligned in one column.
**Actual:** Buttons in two-digit rows are shifted ~22 px to the right (button position depends on label width: x=332 vs 354).

![misaligned](docs/bugs/row_button_misaligned.png)

---

## BUG-6 — Splash screen shows the app bar

**Severity:** Low (cosmetic)

**Steps:** Launch the app.
**Expected:** Full-screen splash without toolbar (title is already shown in the center).
**Actual:** The purple ActionBar with "Interview Project" is shown above the splash content, so the title appears twice.

![splash](docs/screens/splash.png)

---

## Observations (not bugs, worth confirming with the product team)

- **Splash is timer-based** — it takes the same time online and offline; nothing seems to be loaded. A fixed ~4 s delay is pure waiting time for the user.
- **Splash timer keeps running in the background.** If the user presses Home during the splash, `SplashActivity` still tries to start `MainActivity` (`Background activity start` warning, blocked on API 29+). On API ≤ 28 this would pop the app over whatever the user switched to — to be checked manually on API 28.
- **Paywall does not say which item** ("Earth N") the user tried to download — unclear whether the purchase is per item or a subscription.
- `main_activity_iv` (full-screen `ImageView` behind the list) renders nothing — maybe an unused/missing background image.
