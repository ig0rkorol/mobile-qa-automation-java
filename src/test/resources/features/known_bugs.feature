@known-bug
Feature: Known bugs
  Each scenario asserts the CORRECT behaviour for a bug from BUGS.md, so it is red while the
  bug is still present and shows up in the Allure report under "Known bugs — still present".
  CI does not fail on these known failures, only on new ones; when a known-bug scenario turns
  green the bug is fixed and CI asks to remove the tag.

  Background:
    Given the main screen is open

  @issue=BUG-1 @severity=normal
  Scenario: BUG-1 — double tap on Download must open only one paywall
    When the user double taps Download on "Earth 1"
    Then one Back closes the paywall

  @issue=BUG-2 @severity=normal
  Scenario: BUG-2 — paywall must survive rotation
    When the user taps Download on "Earth 1"
    And the paywall is shown
    And the device is rotated to landscape
    Then the paywall is still shown

  @issue=BUG-3 @severity=normal
  Scenario: BUG-3 — Not now must be fully visible in landscape
    When the device is rotated to landscape
    And the user taps Download on "Earth 1"
    Then "Not now" is fully visible on the paywall
