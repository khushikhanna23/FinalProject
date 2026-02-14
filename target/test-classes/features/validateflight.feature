Feature: MakeMyTrip Flight Search

  Scenario: Search flight using properties data
    Given user opens MakeMyTrip website
    When user searches flight using property data
    Then flight result should be displayed