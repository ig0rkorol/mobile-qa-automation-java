@known-bug
Feature: Known bugs
  Each scenario asserts that a bug from BUGS.md is still present. It stays green while the
  bug exists and fails with "seems fixed" once it is fixed — then the scenario loses the
  known-bug tag and asserts the correct behaviour instead.

  Background:
    Given the main screen is open

  @issue=BUG-1 @severity=normal
  Scenario: BUG-1 — double tap on Download opens two stacked paywalls
    When the user double taps Download on "Earth 1"
    Then BUG-1 is still present: a second paywall is still shown after one Back

  @issue=BUG-2 @severity=normal
  Scenario: BUG-2 — paywall is lost on rotation
    When the user taps Download on "Earth 1"
    And the paywall is shown
    And the device is rotated to landscape
    Then BUG-2 is still present: the paywall is gone after rotation

  @issue=BUG-3 @severity=normal
  Scenario: BUG-3 — Not now is cut off in landscape
    When the device is rotated to landscape
    And the user taps Download on "Earth 1"
    Then BUG-3 is still present: "Not now" is not fully visible
