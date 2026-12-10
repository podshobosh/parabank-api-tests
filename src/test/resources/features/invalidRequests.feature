@regression @validation
Feature: Invalid requests are rejected cleanly
    As an API consumer
    I want malformed requests to get a clear 4xx answer
    So that bad input never crashes the server

  Background:
    Given the ParaBank API is available
    Given a customer with a checking account

  @PB-405 @negative @SEVERITY=normal @known-defect
  Scenario Outline: A request missing a required field is rejected, not crashed
    When a POST to "<endpoint>" is sent without "<field>"
    Then status code should be 400

    Examples:
      | endpoint  | field  |
      | /deposit  | amount |
      | /withdraw | amount |
      | /transfer | amount |

  @PB-801 @negative @SEVERITY=normal @known-defect
  Scenario Outline: A request containing bad values is rejected
    When a POST to "<endpoint>" is sent with "<field>" and set to "<value>"
    Then status code should be 400

    Examples:
      | endpoint       | field          | value |
      | /createAccount | newAccountType |     9 |
