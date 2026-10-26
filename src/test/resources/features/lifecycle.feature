@lifecycle
Feature: Interruptions
  Real users rotate the phone, switch apps and lose network (P2).

  @severity=normal
  Scenario: Main screen survives background and foreground
    Given the main screen is open
    When the app goes to the background and comes back
    And the user taps Download on "Earth 1"
    Then the paywall is shown

  @severity=normal
  Scenario: Main screen survives rotation
    Given the main screen is open
    When the device is rotated to landscape
    And the user taps Download on "Earth 1"
    Then the paywall is shown

  @network @severity=normal
  Scenario: App works offline
    Given the device is offline
    And the main screen is open
    When the user taps Download on "Earth 1"
    And the user taps "Subscribe" on the paywall
    Then the toast "Test paywall: subscribe (no-op)" is shown
