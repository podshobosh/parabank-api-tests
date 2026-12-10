@regression @transfer
Feature: Transfer funds between a customer's accounts

  Background:
    Given the ParaBank API is available

  @PB-601 @positive @smoke @SEVERITY=critical
  Scenario: A customer wants to move money from one account to another
    Given a customer with two checking accounts
    And the balance of both accounts is recorded
    When user transfers 20.00 dollars from the first account to the second
    Then the transfer is confirmed
    And the first account balance is decreased by 20.00
    And the second account balance is increased by 20.00

  # ParaBank accepts all of the transfers below and moves the money (a negative
  # amount, an overdraft and a transfer to the same account all return 200), so
  # these scenarios fail until the API validates input. Excluded from the default
  # run via cucumber.properties; run them with -Dcucumber.filter.tags="@known-defect".

  @PB-602 @negative @SEVERITY=critical @known-defect
  Scenario Outline: A customer cannot transfer an invalid amount
    Given a customer with two checking accounts
    And the balance of both accounts is recorded
    When user transfers <amount> dollars from the first account to the second
    Then the transfer is rejected
    And the balances of both accounts are unchanged

    Examples:
      | amount |
      |   0.00 |
      | -50.00 |

  @PB-603 @negative @SEVERITY=critical @known-defect
  Scenario: A customer cannot transfer more than the source account holds
    Given a customer with two checking accounts
    And the balance of both accounts is recorded
    When user transfers 1000000.00 dollars from the first account to the second
    Then the transfer is rejected
    And the balances of both accounts are unchanged

  @PB-604 @negative @SEVERITY=critical @known-defect
  Scenario: A customer cannot transfer money to the same account
    Given a customer with two checking accounts
    And the balance of both accounts is recorded
    When user transfers 10.00 dollars from the first account to itself
    Then the transfer is rejected
    And the balances of both accounts are unchanged
