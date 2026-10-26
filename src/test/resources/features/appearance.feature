@appearance
Feature: Appearance
  The main list must be readable in both system themes (WCAG AA contrast 4.5:1).

  @severity=normal
  Scenario: Row titles are readable in light theme
    Given the system theme is light
    And the main screen is open
    Then the title of "Earth 1" is readable

  @known-bug @issue=BUG-7 @severity=normal
  Scenario: BUG-7 — row titles are unreadable in dark theme
    Given the system theme is dark
    And the main screen is open
    Then BUG-7 is still present: the title of "Earth 1" is unreadable
