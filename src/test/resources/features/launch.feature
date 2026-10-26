@launch
Feature: App launch
  The app must start and get the user to the main list without crashing (P0).

  @smoke @severity=critical
  Scenario: Splash screen is shown on launch
    When the app is launched
    Then the splash screen shows "Interview Project"

  @smoke @severity=critical
  Scenario: Splash hands over to the main screen
    When the app is launched
    Then the main screen is shown after the splash
    And the splash screen is no longer shown

  @smoke @severity=critical
  Scenario: Main screen lists all items
    Given the main screen is open
    Then the list contains "Earth 1" to "Earth 11"

  @lifecycle @severity=normal
  Scenario: Back during splash exits without opening the main screen
    When the app is launched
    And the user presses Back while the splash is shown
    Then the main screen does not open
