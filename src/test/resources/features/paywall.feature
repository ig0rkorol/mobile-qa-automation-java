@paywall
Feature: Paywall
  DOWNLOAD is the monetization entry point: it must open the paywall from every row,
  the offer must be visible, every action must give feedback and the user must always
  be able to leave (P0/P1). In this build billing is disabled — actions show a toast.

  Background:
    Given the main screen is open

  @smoke @severity=critical
  Scenario Outline: Download opens the paywall from <row>
    When the user taps Download on "<row>"
    Then the paywall is shown

    Examples:
      | row      |
      | Earth 1  |
      | Earth 6  |
      | Earth 11 |

  @smoke @severity=critical
  Scenario: Paywall shows the offer and all actions
    When the user taps Download on "Earth 1"
    Then the paywall title is "Premium"
    And the paywall message mentions "Billing is disabled"
    And the paywall buttons are shown and enabled:
      | Subscribe         |
      | Purchase          |
      | Restore purchases |
      | Not now           |

  @severity=critical
  Scenario Outline: <button> gives feedback and closes the paywall
    When the user taps Download on "Earth 1"
    And the user taps "<button>" on the paywall
    Then the toast "<toast>" is shown
    And the paywall is closed
    And the main screen is shown

    Examples:
      | button            | toast                           |
      | Subscribe         | Test paywall: subscribe (no-op) |
      | Purchase          | Test paywall: purchase (no-op)  |
      | Restore purchases | Test paywall: restore (no-op)   |

  @severity=critical
  Scenario Outline: Paywall can be dismissed by <how>
    When the user taps Download on "Earth 1"
    And the user dismisses the paywall by "<how>"
    Then the paywall is closed
    And the main screen is shown

    Examples:
      | how             |
      | tapping Not now |
      | pressing Back   |
      | tapping outside |

  @severity=normal
  Scenario: Paywall can be reopened after dismissing
    When the user taps Download on "Earth 1"
    And the user dismisses the paywall by "tapping Not now"
    Then the paywall is closed
    When the user taps Download on "Earth 2"
    Then the paywall is shown
