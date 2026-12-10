# Defects found in ParaBank

Findings about the system under test (ParaBank, Parasoft's demo bank), not framework bugs. Each one has a scenario tagged `@known-defect`, written for the **correct** behaviour, so it fails on the stock app and passes once the app is fixed.

- **Original:** the stock `parasoft/parabank` image on port 8080.
- **Fixed copy:** a local patched build of ParaBank on port 8081, used to prove each test goes green once the behaviour is corrected. Fixes live in `ParaBankServiceImpl` and `ErrorController`, each with unit tests.

Last verified by running the full `@known-defect` suite against both: **15 scenarios, 15 fail on the original, 14 pass on the fixed copy** (the one remaining failure is the authorization defect, which was not fixed).

## Summary

| ID | Area | Defect | Expected | Original | Fixed copy |
| --- | --- | --- | --- | --- | --- |
| `PB-702` | Withdraw | Withdrawal larger than the balance is accepted | `400` | `200`, balance goes negative | `400` |
| `PB-703` | Withdraw | Withdrawal of `0.00` is accepted | `400` | `200` | `400` |
| `PB-704` | Withdraw | Negative withdrawal (`-50.00`) is accepted | `400` | `200`, balance increases | `400` |
| `PB-402` | Deposit | Deposits of `0.00` and `-50.00` are accepted | `4xx`, balance unchanged | `200`, `-50.00` lowers the balance | `400` |
| `PB-602` | Transfer | Transfers of `0.00` and `-50.00` are accepted | `400` | `200` | `400` |
| `PB-603` | Transfer | Transfer larger than the source balance is accepted | `400` | `200`, source goes negative | `400` |
| `PB-604` | Transfer | Transfer from an account to itself is accepted | `400` | `200` | `400` |
| `PB-405` | Validation | Deposit, withdraw or transfer with no `amount` crashes the server | `400` | `500` (HTML error page) | `400` |
| `PB-801` | Validation | `createAccount` with `newAccountType=9` crashes the server | `400` | `500` | `400` |
| `PB-202` | Status codes | Unknown account or customer answers `400`, not `404` | `404` | `400` | `404` |
| `PB-501` | Security | Any caller can read another customer's account | `403` | `200` with the account data | `200` (not fixed) |

## Details

### Money movement accepts invalid amounts (`PB-402`, `PB-602`, `PB-703`, `PB-704`)

`/deposit`, `/withdraw` and `/transfer` apply any amount they are given. A zero or negative amount returns `200`, and a negative one reverses the operation (a deposit of `-50` lowers the balance, a withdrawal of `-60` raises it). Example, from the original:

```
POST /withdraw?accountId=12345&amount=-60   ->   200  "Successfully withdrew $-60 from account #12345"
```

**Impact:** a customer can create money out of nothing, or move it in the wrong direction.
**Fix:** reject `amount <= 0` in the service layer with a `400` and a clear message.

### Balances are not checked (`PB-702`, `PB-603`)

A withdrawal or transfer larger than the balance succeeds and leaves the account negative (one account reached `-898,809.00`). This is a **business rule** gap, so it matters more than a status code: it is the difference between a bank and an unlimited overdraft.
**Fix:** reject when `balance < amount` with `400` ("Insufficient funds").

### Transfer to the same account (`PB-604`)

`fromAccountId == toAccountId` returns `200`. Nothing is lost, but the request is meaningless and it hides client bugs.
**Fix:** reject with `400`.

### Missing parameters crash the server (`PB-405`)

Omitting `amount` on `/deposit`, `/withdraw` or `/transfer` returns `500` with an HTML error page. A malformed client request should be a `4xx`, and an HTML stack-trace page leaks internals.
**Fix:** validate the parameter and return `400`. The scenario is a data-driven outline (`invalidRequests.feature`), one row per endpoint.

### Invalid account type crashes the server (`PB-801`)

`POST /createAccount?...&newAccountType=9` returns `500`. The code indexes an enum (`AccountType.values()[type]`) and throws `ArrayIndexOutOfBounds`.
**Fix:** check the value is within the enum's range and return `400`.

### Not-found answers `400` instead of `404` (`PB-202`)

`GET /accounts/99999` returns `400 Could not find account #99999`. A missing resource is a `404`; `400` is for a malformed request, and clients use the difference to decide whether to retry.
**Fix:** a dedicated `ParaBankNotFoundException`, mapped to `404` in `ErrorController`; all other service errors stay `400`.

### No authorization (`PB-501`) — not fixed

`GET /accounts/{id}` returns any account to any caller, including one owned by a different customer. There is no per-request identity (login issues no token or session), so the app cannot decide who is asking. A real fix needs an authentication mechanism, which is a design change, not a one-line validation. This test therefore keeps failing against the fixed copy by design.

## Observed, no dedicated test yet

- `POST /createAccount` without `newAccountType` returns `200` and silently creates a CHECKING account, instead of rejecting the request.
- A non-numeric `amount` (for example `abc`) returns `404` with an empty body on both builds, instead of `400`.
- `GET /customers/{id}` and `GET /accounts/{id}` return `200` with no credentials at all, and `GET /login/{user}/{password}` puts the credentials in the URL (they end up in logs and proxies).

## Reproduce

```bash
# On the original (port 8080), all 15 fail:
mvn clean test -Dcucumber.filter.tags="@known-defect"

# On the fixed copy (port 8081), 14 pass and PB-501 fails:
mvn clean test -Dbase.url=http://localhost:8081/parabank/services/bank \
  -Ddb.hsqldb.url=jdbc:hsqldb:hsql://localhost:9002/parabank \
  -Dcucumber.filter.tags="@known-defect"

# One defect by id:
mvn clean test -Dcucumber.filter.tags="@PB-702"
```
