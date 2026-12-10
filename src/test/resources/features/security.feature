@regression @security
Feature: Authorization
    A customer can only be able to read their own accounts

  Background:
    Given the ParaBank API is available

  @PB-501 @negative @SEVERITY=critical @known-defect
  Scenario: A customer cannot read another customer's account
    Given a customer is logged in
    When they request an account that belongs to another customer
    Then status code should be 403
