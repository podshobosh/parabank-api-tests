@regression @deposit
Feature: Deposit funds into an account
    As a bank customer
    I want to deposit money into the account
    So that my balance reflects the funds I added

  Background:
    Given the ParaBank API is available
    Given a customer with a checking account

  @PB-401 @positive @smoke @SEVERITY=critical
  Scenario: Customer deposits a valid amount
    Given the account balance is recorded
    When the customer deposits 200.00 into their account
    Then the deposit is confirmed
    And the account balance has increased by 200.00
    Then the deposit is recorded in the database
    And the database balance has increased by 200.00
  # ParaBank returns 200 and applies these amounts (a -50 deposit lowers the balance),
  # so this scenario fails until the API validates input. Excluded from the default
  # run via cucumber.properties; run it with -Dcucumber.filter.tags="@known-defect".

  @PB-402 @negative @SEVERITY=critical @known-defect
  Scenario Outline: Customer cannot deposit an invalid amount
    Given the account balance is recorded
    When the customer deposits <amount> into their account
    Then the deposit is rejected
    And the account balance is unchanged

    Examples:
      | amount |
      |   0.00 |
      | -50.00 |

  @PB-403 @negative @SEVERITY=normal
  Scenario: Customer cannot deposit into a non-existing account
    Given non-existent account
    When the customer deposits 200.00 into their account
    Then the deposit is rejected
    And the response says the account was not found

  @PB-404 @positive @SEVERITY=normal
  Scenario: A deposit appears in the transaction history
    When the customer deposits 30.00 into their account
    Then the transactions history contains a "Credit" of 30.00
