@selftest
Feature: Framework self-test
  The crash/ANR guard is a safety net for every scenario, so it is tested itself:
  the app is crashed on purpose and the guard must see it.

  Scenario: Crash guard detects a crash of the app
    Given the main screen is open
    When the app crashes
    Then the crash guard reports a crash of the app
