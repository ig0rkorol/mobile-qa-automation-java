# Home Assignment - Mobile QA Automation Engineer

## Mobile QA Automation - Home Assignment

Design, plan, and implement an automated test suite for a 3-screen mobile app. You decide what to test, how to structure it, and what coverage means.

**Timebox:** up to 7 hours. This is a maximum, not a target, so you don't need to use all of it. We care more about your decisions and how you explain them than about the number of tests. If you run out of time, write down what you would do next and why. That counts as part of the work.

### The app

You will be given access to a simple Android app with three screens. Explore it, understand how it works, and build automation around it. The APK (`app-debug.apk`) is included in the downloadable assignment files.

- **Splash screen:** shows on launch, before the main content loads.
- **Main screen:** the main app UI, with a Download button.
- **Paywall:** opens when the user taps the Download button.

Use an emulator image that includes Google Play services so the paywall behaves as it would on a real device. You are not expected to complete a real purchase.

**Note on the paywall:** if the emulator isn't signed in to a Google Play account (this is typical on CI), the paywall may show an error or a limited state instead of prices. That's expected, so don't spend time working around it. Test what the app shows in that state, and note in your README what you would also check on a signed-in device.

### What to deliver

Part of the exercise is deciding what matters and why. Keep each item short and focused.

1. **Test plan (write it first).** Before you write a single test, write a short test plan and commit it before your test code, so we can see it in the git history. It should answer:
   - What are the most important things this app must get right?
   - What could break, and what is the impact if it does?
   - What will you automate, and what would you leave for manual or exploratory testing? Why?
   - How will you know when you have enough coverage?
2. **Automated test suite.** Use any tool you like (for example Appium, Maestro or Espresso) and explain why you chose it. Structure the code so another engineer could extend it.
3. **Failure diagnostics.** When a test fails, save a screenshot and the device logcat for that test. Your tests should also fail if the app crashes or stops responding (ANR).
4. **CI.** Add a GitHub Actions workflow that runs the suite on an Android emulator. If you can't get it fully green in the timebox, commit what you have and explain what is left.
5. **AI in the framework.** We encourage AI tools for writing code. On top of that, use AI in at least one part of the framework or test workflow itself, for example locating elements, checking screens visually, or summarizing failures. Keep it small and explain the trade-offs.
6. **Bugs found.** List any issues you found while exploring or testing. For each one, give steps to reproduce, expected vs. actual result, and severity.
7. **README.** Explain your decisions and considerations, and include:
   - How to run the suite locally with one command.
   - A short section: how would this framework scale to 20 apps and several devices or OS versions? No code needed.
8. **AI prompts.** Attach the prompts you used as a .md file.

### Optional extras

Only if you have time left. Skipping these won't count against you.

- Run the suite on more than one API level or screen size.
- Add a simple test report (for example Allure or an HTML report) as a CI artifact.
- Test the app under poor network or offline conditions.

### What we look at

- **Test thinking:** how well your plan finds risks and sets priorities.
- **Framework design:** structure, readability, and how easy it is to extend.
- **Test quality:** stable tests, meaningful checks, no fixed sleeps.
- **Debuggability and CI:** how quickly someone can understand a failure.
- **AI use:** where AI helps, and where you choose not to rely on it.
- **Communication:** a clear README and clear bug reports.

### Submitting

- Download the attached APK.
- Keep your GitHub repository private. When you're done, give read access to these users:
  - `zipoappsAdmin`
  - `orylrounds`
  - `eden-rounds`
  - `hidayat-rounds`
