Feature: Account lookup by account ID

  Background:
    Given the ParaBank API is available

  @lookUp @PB-201
  Scenario: Account lookup returns expected status code
    Given a customer with a checking account
    When the account is requested
    Then status code should be 200
    And the response time is under 2000 milliseconds
    And response is JSON
    And the response matches the account schema

  @negativelookUp @PB-202 @known-defect
  Scenario: Non-existent account is rejected
    Given non-existent account
    When the account is requested
    Then status code should be 404
