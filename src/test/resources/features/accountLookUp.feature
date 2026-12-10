@regression @accounts
Feature: Account lookup by account ID

  Background:
    Given the ParaBank API is available

  @PB-201 @positive @smoke @SEVERITY=normal
  Scenario: Account lookup returns expected status code
    Given a customer with a checking account
    When the account is requested
    Then status code should be 200
    And the response time is under 2000 milliseconds
    And response is JSON
    And the response matches the account schema

  @PB-202 @negative @SEVERITY=minor @known-defect
  Scenario: Non-existent account is rejected
    Given non-existent account
    When the account is requested
    Then status code should be 404
