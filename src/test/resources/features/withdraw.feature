@regression @withdraw
Feature: Withdraw funds from an account

  Background:
    Given the ParaBank API is available

  @PB-701 @positive @smoke @SEVERITY=critical
  Scenario: Withdraw an amount within the account balance
    Given an account exists with a balance greater than 25.00
    When I submit a withdrawal of 25.00 from that account
    Then the withdraw is confirmed
    And the account balance should be reduced by 25.00

  @PB-702 @negative @SEVERITY=critical @known-defect
  Scenario: Reject a withdrawal that exceeds the account balance
    Given an account exists with a balance greater than 25.00
    When I submit a withdrawal of 1000000.00 from that account
    Then the withdrawal response status should be 400
    And the account balance should be reduced by 0.00

  @PB-703 @negative @SEVERITY=critical @known-defect
  Scenario: Reject a withdrawal with a non-positive amount
    Given an account exists with a balance greater than 25.00
    When I submit a withdrawal of 0.00 from that account
    Then the withdrawal response status should be 400
    And the account balance should be reduced by 0.00

  @PB-704 @negative @SEVERITY=critical @known-defect
  Scenario: Reject a withdrawal with a non-positive amount
    Given an account exists with a balance greater than 25.00
    When I submit a withdrawal of -50.00 from that account
    Then the withdrawal response status should be 400
    And the account balance should be reduced by 0.00

  @PB-705 @positive @SEVERITY=normal
  Scenario: A withdrawal appears in the transaction history
    Given an account exists with a balance greater than 25.00
    When I submit a withdrawal of 25.00 from that account
    Then the transactions history contains a "Debit" of 25.00
