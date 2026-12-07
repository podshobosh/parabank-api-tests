package com.podsho.parabank.stepdefinitions;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import org.testng.Assert;
import com.podsho.parabank.client.AccountService;
import com.podsho.parabank.db.AccountDao;
import com.podsho.parabank.db.Transaction;
import com.podsho.parabank.db.TransactionDao;
import com.podsho.parabank.utils.ScenarioContext;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

public class DepositStepDefs {

    private final ScenarioContext context;
    private final AccountService service;
    private final TransactionDao transactionDao;
    private final AccountDao accountDao;

    public DepositStepDefs(ScenarioContext context, AccountService service, TransactionDao transactionDao,
            AccountDao accountDao) {
        this.context = context;
        this.service = service;
        this.transactionDao = transactionDao;
        this.accountDao = accountDao;
    }

    @Given("the account balance is recorded")
    public void the_account_balance_is_recorded() {

        BigDecimal balance = service.getBalance(context.getAccountId());
        context.setBalance(balance);
    }

    @When("the customer deposits {bigdecimal} into their account")
    public void the_customer_deposits_into_their_account(BigDecimal amount) {
        context.setAmount(amount);
        context.setResponse(service.deposit(context.getAccountId(), amount));
    }

    @Then("the deposit is confirmed")
    public void the_deposit_is_confirmed() {
        Assert.assertEquals(context.getResponse().getStatusCode(), 200);
        Assert.assertEquals(context.getResponse().asString().trim(),
                "Successfully deposited $" + context.getAmount() + " to account #" + context.getAccountId());
    }

    @Then("the account balance has increased by {bigdecimal}")
    public void the_account_balance_has_increased_by(BigDecimal amount) {
        Assert.assertEquals(service.getBalance(context.getAccountId()).compareTo(context.getBalance().add(amount)), 0);
    }

    @Then("the deposit is rejected")
    public void the_deposit_is_rejected() {
        int status = context.getResponse().getStatusCode();
        Assert.assertTrue(status >= 400 && status < 500,
                "expected a 4xx rejection but got " + status + ": " + context.getResponse().asString());
    }

    @Then("the account balance is unchanged")
    public void the_account_balance_is_unchanged() {
        Assert.assertEquals(service.getBalance(context.getAccountId()).compareTo(context.getBalance()), 0);

    }

    @When("the customer deposits {bigdecimal} into account {string}")
    public void the_customer_deposits_into_account(BigDecimal amount, String accountId) {
        context.setResponse(service.deposit(accountId, amount));
    }

    @Then("the deposit is recorded in the database")
    public void the_deposit_is_recorded_in_the_database() throws SQLException {
        Transaction latest = transactionDao.getLatest(context.getAccountId());

        Assert.assertEquals(latest.getType(), 0);
        Assert.assertEquals(latest.getAmount().compareTo(context.getAmount()), 0);
        Assert.assertEquals(latest.getDescription(), "Deposit via Web Service");
    }

    @Then("the database balance has increased by {bigdecimal}")
    public void the_database_balance_has_increased_by(BigDecimal amount) throws SQLException {
        BigDecimal updateBalance = accountDao.getBalance(context.getAccountId());
        Assert.assertEquals(updateBalance.subtract(context.getBalance()).compareTo(amount), 0);
    }

    @Then("the transactions history contains a {string} of {bigdecimal}")
    public void the_transactions_history_contains_a_of(String expectedType, BigDecimal expectedAmount) {

        context.setResponse(service.getTransactions(context.getAccountId()));

        List<Map<String, Object>> entries = context.getResponse().jsonPath().getList("$");

        boolean found = false;

        for (Map<String, Object> entry : entries) {
            String actualType = String.valueOf(entry.get("type"));
            BigDecimal actualAmount = new BigDecimal(String.valueOf(entry.get("amount")));

            if (actualType.equals(expectedType) && actualAmount.compareTo(expectedAmount) == 0) {
                found = true;
            }

        }
        Assert.assertTrue(found, "Expected a " + expectedType + " of " + expectedAmount
                + " in the transaction history, but the list was: " + context.getResponse().asString());
    }
}
