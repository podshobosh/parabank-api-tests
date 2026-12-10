@regression @login
Feature: Testing login functionality

  Background:
    Given the ParaBank API is available

  @PB-101 @positive @smoke @SEVERITY=critical
  Scenario: User logs in using correct authentication
    Given a user has an existing account with valid credentials
    When user calls a login request using their username and password
    Then status code should be 200

  @PB-102 @negative @SEVERITY=normal
  Scenario Outline: Login fails with invalid credentials
    Given a user has invalid credentials for "<case>"
    When user calls a login request using their username and password
    Then status code should be 400
    And the response message should be "Invalid username and/or password"

    Examples:
      | case           |
      | wrong password |
      | unknown user   |
