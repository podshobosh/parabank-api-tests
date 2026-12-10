# ParaBank API Test Automation

![CI](https://github.com/podshobosh/parabank-api-tests/actions/workflows/ci.yml/badge.svg)

**[Latest Allure report](https://podshobosh.github.io/parabank-api-tests/)**, published to GitHub Pages from the last run on `main`. **[Defects found in ParaBank](DEFECTS.md)**, each backed by a failing test and proven fixable.

BDD-style REST API test automation framework built against [ParaBank](https://github.com/parasoft/parabank), Parasoft's open-source demo banking application.

Written as a working example of a production-shaped API automation stack: Cucumber for readable specifications, REST Assured for HTTP, TestNG as the engine, and ExtentReports plus Log4j2 for reporting and diagnostics.

---

## Stack

| Layer | Technology |
| --- | --- |
| Language | Java 21 |
| Build | Maven |
| API client | REST Assured 6.0.1 |
| BDD | Cucumber 7.33 (`cucumber-java`, `cucumber-testng`) |
| Test engine | TestNG 7.12 |
| Dependency injection | Cucumber PicoContainer |
| Reporting | ExtentReports 5.1.2 (Cucumber 7 adapter), Cucumber HTML/JSON/JUnit |
| Logging | Log4j2 |
| JSON | Jackson Databind |
| Boilerplate | Lombok |
| CI | GitHub Actions |

---

## Prerequisites

- **JDK 21+**
- **Maven 3.8+**
- A running **ParaBank** instance (the system under test)

### Start ParaBank

```bash
docker run -d --name parabank -p 8080:8080 -p 9001:9001 parasoft/parabank
```

Port 9001 exposes ParaBank's embedded HSQLDB so the tests can verify API results directly in the database. Without it the `the deposit is recorded in the database` and `the database balance has increased by` steps cannot connect.

Give it a minute to boot, then **seed the demo database**. ParaBank starts with no schema and no data, so every endpoint returns `400 Could not find customer #12212` until this runs:

```bash
curl -X POST http://localhost:8080/parabank/services/bank/initializeDB
```

Confirm it worked — this should return account XML rather than a 400:

```bash
curl http://localhost:8080/parabank/services/bank/customers/12212/accounts
```

The default `base.url` in `config.properties` points at `http://localhost:8080/parabank/services/bank`. The database settings (`db.url`, `db.user`, `db.password`) default to the HSQLDB on port 9001 and can be overridden the same way.

---

## Running the tests

Run everything (the default run skips scenarios tagged `@known-defect`, see below):

```bash
mvn clean test
```

### Filtering by tag

Tags are **not** hardcoded in the runner. The default filter lives in `src/test/resources/cucumber.properties` (`not @known-defect`), and any `-Dcucumber.filter.tags` on the command line overrides it:

```bash
mvn test -Dcucumber.filter.tags="@smoke"
```

```bash
mvn test -Dcucumber.filter.tags="@login or @accounts"
```

```bash
mvn test -Dcucumber.filter.tags="@deposit and not @known-defect"
```

Tags follow one convention: lowercase, one category per kind of tag.

| Kind | Tags | Meaning |
| --- | --- | --- |
| Suite | `@regression` | Every scenario; the full regression suite |
| Suite | `@smoke` | Fast happy-path checks on the core flows (login, lookup, create, deposit, withdraw, transfer) |
| Area | `@login` `@accounts` `@deposit` `@withdraw` `@transfer` `@security` `@validation` | The feature a scenario belongs to (set once per feature file) |
| Type | `@positive` / `@negative` | Expected behaviour vs rejection of bad input |
| Severity | `@SEVERITY=critical` / `normal` / `minor` | Shown as the Severity chart in the Allure report: critical = money movement and security, normal = the rest, minor = cosmetic (for example status-code choice) |
| Traceability | `@PB-nnn` | One unique id per scenario (see the table below) |
| Status | `@known-defect` | Correct expected behaviour that ParaBank currently violates; excluded by default |

Combine them with `and`, `or` and `not`:

```bash
mvn test -Dcucumber.filter.tags="@smoke"
mvn test -Dcucumber.filter.tags="@transfer and @negative"
mvn test -Dcucumber.filter.tags="@SEVERITY=critical and not @known-defect"
```

### Re-running failures

The runner writes failed scenarios to `target/failed_scenarios.txt`. Re-run just those (without `clean`, or the file is wiped first):

```bash
mvn test -Dtest=FailedTestRunner
```

### Parallel execution

Scenarios run in parallel on 4 threads by default. The thread count comes from `parallel.threads` in `pom.xml` and can be overridden per run:

```bash
mvn clean test                          # 4 threads
mvn clean test -Dparallel.threads=1     # sequential, handy when debugging
mvn clean test -Dparallel.threads=8
```

`TestRunner` makes Cucumber's scenario data provider parallel, and surefire passes the thread count to TestNG as `dataproviderthreadcount`. Threads form a pool: as soon as one finishes a scenario it takes the next waiting one.

Scenarios stay independent because each gets its own `ScenarioContext` from PicoContainer and its own `ThreadLocal` API log buffer.

**ParaBank is not safe under concurrent writes.** Firing six `createAccount` calls at once against a clean instance returned `400 Could not create new account` for some of them, while sequential calls always succeeded. Locking only account creation was not enough: once transfers were added, creates collided with other threads' deposits and transfers and failed intermittently in CI. `AccountService` therefore runs every state-changing call (`createAccount`, `deposit`, `transfer`) behind one shared `WRITE_LOCK`, so writes are serialized while reads, lookups, assertions and database checks still run in parallel. If a new intermittent failure ever shows up, check whether a new write endpoint is missing from the lock.

### Pointing at a different environment

`ConfigReader` resolves each property in precedence order — **system property → environment variable → `.env` file → `config.properties`** — so no file edit is needed to change environments:

```bash
mvn test -Dbase.url=http://qa-host:8080/parabank/services/bank
```

The environment-variable form uppercases the key and replaces dots with underscores, so `base.url` becomes `BASE_URL`.

Secrets go in a `.env` file in the project root (copy `.env.example`). It is gitignored, uses the same uppercase names (`DB_POSTGRES_PASSWORD`), and is only read when it exists, so CI can supply the same values as real environment variables.

---

## Test coverage

| Feature | Scenarios | Covers |
| --- | --- | --- |
| `login.feature` | 1 scenario, 1 outline (2 examples) | Valid login (200); invalid credentials (400 + error message), bad pairs loaded from `testdata/invalidLogins.json` |
| `createAccount.feature` | 1 | Creating a CHECKING account from an existing funding account |
| `accountLookUp.feature` | 2 | Account lookup (200, JSON, response time, schema); non-existent account (expects 404) |
| `depositValidAmount.feature` | 3 scenarios, 1 outline (2 examples) | Valid deposit checked through the API and the database; deposit into a missing account; deposit appears in the transaction history; invalid amounts (`0.00`, `-50.00`) |
| `withdraw.feature` | 5 | Valid withdrawal and balance change; over-balance, zero and negative amounts; withdrawal appears in the transaction history |
| `transfer.feature` | 3 scenarios, 1 outline (2 examples) | Transfer between a customer's own accounts with both balances checked; zero, negative, over-balance and same-account transfers |
| `invalidRequests.feature` | 2 outlines (4 examples) | Data-driven negative tests: a required field missing (deposit, withdraw, transfer) and a bad value (`newAccountType=9`) must give `400`, not `500` |
| `security.feature` | 1 | A customer must not read another customer's account (expects `403`) |

**26 scenarios in total.** The default run executes **11 scenarios plus a database connection smoke test** (12 tests). The other **15 are `@known-defect`** and run only on request, see [DEFECTS.md](DEFECTS.md).

### Traceability

Every scenario carries one unique `@PB-nnn` tag, written in the style of a Jira key (`PB` is a placeholder project key; in a real project the tag holds the ticket id, and test-management tools such as Xray read it from there). Run a single requirement with `mvn test -Dcucumber.filter.tags="@PB-401"`.

| ID | Scenario | Endpoint | Status |
| --- | --- | --- | --- |
| `PB-101` | User logs in with valid credentials | `GET /login/{user}/{pass}` | Active |
| `PB-102` | Login fails with invalid credentials (outline) | `GET /login/{user}/{pass}` | Active |
| `PB-201` | Account lookup returns 200, JSON, matches schema | `GET /accounts/{id}` | Active |
| `PB-202` | Non-existent account is rejected with 404 | `GET /accounts/{id}` | Known defect (returns 400) |
| `PB-301` | User creates a new checking account | `POST /createAccount` | Active |
| `PB-401` | Customer deposits a valid amount (API and database) | `POST /deposit` | Active |
| `PB-402` | Customer cannot deposit `0.00` or `-50.00` | `POST /deposit` | Known defect |
| `PB-403` | Cannot deposit into a non-existent account | `POST /deposit` | Active |
| `PB-404` | A deposit appears in the transaction history | `GET /accounts/{id}/transactions` | Active |
| `PB-405` | A request missing a required field is rejected (outline) | `POST /deposit`, `/withdraw`, `/transfer` | Known defect (returns 500) |
| `PB-501` | A customer cannot read another customer's account | `GET /accounts/{id}` | Known defect (not fixed) |
| `PB-601` | Customer transfers between their own accounts | `POST /transfer` | Active |
| `PB-602` | Cannot transfer `0.00` or `-50.00` (outline) | `POST /transfer` | Known defect |
| `PB-603` | Cannot transfer more than the source holds | `POST /transfer` | Known defect |
| `PB-604` | Cannot transfer to the same account | `POST /transfer` | Known defect |
| `PB-701` | Withdrawal within the balance | `POST /withdraw` | Active |
| `PB-702` | Cannot withdraw more than the balance | `POST /withdraw` | Known defect |
| `PB-703` | Cannot withdraw `0.00` | `POST /withdraw` | Known defect |
| `PB-704` | Cannot withdraw `-50.00` | `POST /withdraw` | Known defect |
| `PB-705` | A withdrawal appears in the transaction history | `GET /accounts/{id}/transactions` | Active |
| `PB-801` | A request with a bad value is rejected (`newAccountType=9`) | `POST /createAccount` | Known defect (returns 500) |

Each feature that changes money creates its own checking account in a `Background` step, so no scenario depends on the state of a shared seed account, and balances are asserted as a *change* instead of an absolute value.

---

## Known defects found in ParaBank

[DEFECTS.md](DEFECTS.md) lists every finding with expected vs actual behaviour. In short: ParaBank accepts zero and negative amounts, allows overdrafts, crashes with a `500` on missing or invalid parameters, answers `400` where `404` is correct, and has no authorization.

Each defect is a scenario written for the **correct** behaviour and tagged `@known-defect`, so the default run and CI stay meaningful while the findings stay executable. To prove the tests are right and not just failing, a patched local copy of ParaBank on port 8081 fixes them: **all 15 fail on the stock app, 14 pass on the patched one** (the authorization defect needs a real authentication design, so it stays open).

```bash
# stock ParaBank (port 8080): all 15 fail
mvn clean test -Dcucumber.filter.tags="@known-defect"

# patched copy (port 8081): 14 pass, PB-501 fails
mvn clean test -Dbase.url=http://localhost:8081/parabank/services/bank \
  -Ddb.hsqldb.url=jdbc:hsqldb:hsql://localhost:9002/parabank \
  -Dcucumber.filter.tags="@known-defect"
```

---

## Project structure

```text
src/
├── main/java/com/podsho/parabank/
│   ├── client/
│   │   ├── ApiClient.java           # REST Assured wrapper — GET/POST/PUT/DELETE + query params
│   │   ├── Endpoints.java           # ParaBank endpoint paths in one place
│   │   └── AccountService.java      # ParaBank operations (login, accounts, deposit) with a shared status check
│   ├── models/
│   │   ├── Account.java             # Lombok POJO for deserialization
│   │   └── AccountType.java         # CHECKING / SAVINGS enum carrying ParaBank's numeric code
│   └── utils/
│       ├── ApiLogContext.java       # Per-thread request/response capture
│       ├── ConfigReader.java        # Layered config resolution
│       ├── Log.java                 # Log4j2 facade
│       ├── ScenarioContext.java     # State shared across step definitions (DI-scoped)
│       └── TestDataHelper.java      # Test data generation
│
└── test/
    ├── java/com/podsho/parabank/
    │   ├── db/
    │   │   ├── TransactionDao.java       # JDBC lookup of an account's latest transaction (ParaBank's HSQLDB)
    │   │   ├── AccountDao.java           # JDBC lookup of an account's stored balance
    │   │   ├── DbUtils.java              # Opens connections from the db.* properties
    │   │   └── Transaction.java          # Row model: type, amount, description
    │   ├── testdata/
    │   │   ├── TestData.java             # Loads named cases from JSON test data files
    │   │   └── LoginCase.java            # Model for one bad-login case
    │   ├── hooks/Hooks.java              # @Before / @After — log context lifecycle, failure attachment
    │   ├── runners/
    │   │   ├── TestRunner.java           # Cucumber + TestNG entry point
    │   │   └── FailedTestRunner.java     # Re-runs scenarios that failed last time
    │   └── stepdefinitions/              # Login, CreateAccount, AccountLookUp, Deposit, Withdraw, Transfer, InvalidRequests, Security, CommonSteps (shared steps)
    └── resources/
        ├── features/                     # Gherkin specifications
        ├── testdata/invalidLogins.json   # Bad credential pairs used by the negative login outline
        ├── testdata/validRequests.json   # Valid request per endpoint, with {accountId}/{customerId} placeholders, broken one field at a time by the negative outlines
        ├── schemas/account.json          # JSON schema for the account response (contract test)
        ├── cucumber.properties           # Default tag filter
        ├── extent.properties             # ExtentReports configuration and system info
        ├── extent-config.xml             # Extent theme and titles
        └── log4j2.xml                    # Logging configuration

.github/workflows/ci.yml                  # Starts ParaBank, seeds it, runs the suite, uploads reports
```

---

## Reports and diagnostics

After a run:

| Output | Location |
| --- | --- |
| ExtentReports HTML (primary) | `test-output/ExtentReport/extent-report.html` |
| Cucumber HTML (fallback) | `target/cucumber-reports.html` |
| Cucumber JSON / JUnit XML (for CI tooling) | `target/cucumber.json`, `target/cucumber.xml` |
| Execution logs | `logs/` |

### Failure diagnostics

`ApiLogContext` captures the full request and response for each scenario through REST Assured's logging filters. On failure, `Hooks` attaches that transcript directly to the report:

```java
if (scenario.isFailed()) {
    String apiLog = asHtml(ApiLogContext.getLog());
    scenario.attach(apiLog, "text/html", "API Log");
    ExtentCucumberAdapter.addTestStepLog(apiLog);
}
```

It is attached twice deliberately: `scenario.attach` is Cucumber's own API and feeds the Cucumber HTML report, while the Extent adapter ignores scenario attachments entirely and has to be fed through its own call.

A failed scenario therefore carries the exact HTTP exchange that caused it — no re-running with logging enabled to find out what happened. Passing scenarios stay clean, and the buffer is a `ThreadLocal` cleared per scenario, so it is safe for parallel execution.

---

## Continuous integration

`.github/workflows/ci.yml` runs on every push and pull request to `main`, and on manual dispatch:

1. Starts ParaBank in Docker (publishing ports 8080 and 9001) and waits for it to accept connections.
2. Seeds the demo database, retrying until the data endpoint returns 200.
3. Runs `mvn -B test`.
4. Uploads the reports (`test-output/`, Allure, Cucumber HTML/JSON/XML, `logs/`) as a build artifact, even when tests fail.
5. On `main`, publishes the Allure report to GitHub Pages in a separate `deploy-report` job, at <https://podshobosh.github.io/parabank-api-tests/>.

A second job, `known-defects`, runs only the `@known-defect` scenarios against a fresh stock ParaBank. It is marked `continue-on-error`, so the 15 expected failures show in the Actions run (and in the `known-defect-reports` artifact) without turning the build red. Its results are not published to GitHub Pages, so the public report stays the clean regression run.

---

## Design notes

**Shared state via DI, not statics.** `ScenarioContext` is injected through PicoContainer, so step definition classes exchange data without static fields — keeping scenarios isolated and safe to run in parallel.

**Thin client layer.** `ApiClient` centralizes base URL resolution, content negotiation, and logging filters, so step definitions stay declarative and no `given()` chains leak into them.

**Service layer over the client.** `AccountService` owns the ParaBank operations (log in, find the funding account, create an account, deposit, read a balance), so endpoints and parameter names live in one place and steps read as intent. It is injected into step classes through PicoContainer. Methods that return a value (`login`, `getBalance`) fail fast through one shared `requireOk` check that names the operation, status and body; methods that return the raw `Response` (`deposit`) leave assertions to the steps.

**Typed domain values.** Account types are an `AccountType` enum, so a typo in a feature file fails loudly instead of silently becoming a checking account. Money is `BigDecimal` end to end and is compared with `compareTo`, never with a `double` and a tolerance.

**The database is checked directly, not assumed.** After a deposit, a step reads the newest row for that account through JDBC and compares type, amount and description with what the API reported. A second step reads the ACCOUNT table through `AccountDao` and checks the stored balance rose by the deposited amount, so an API that reports success without saving is caught. The query uses a `PreparedStatement`, and the connection comes from the `db.*` properties, so the same code can target another database by changing the driver and URL. The account under test is created per scenario, so its newest row is always the deposit and the shared funding account's transfers don't interfere.

**Contract tests alongside value assertions.** The account response is validated against `schemas/account.json` (field names, types, required keys, no extra fields), so an API change that keeps the values but breaks the shape is caught.

**Shared steps live in one place.** Steps reused across features (for example `status code should be {int}`) are in `CommonSteps`, so no feature depends on another feature's step class.

**Config precedence over config files.** Environment switching happens through system properties or environment variables, so the same artifact runs against local, CI, or a hosted instance unchanged.

**Tests own their data and assert deltas.** Scenarios create the account they need and assert how a value changes (balance after = balance before + amount) rather than comparing to a hardcoded number. An earlier version asserted a fixed balance and broke CI the moment another test changed it.

**Known product defects are quarantined, not hidden.** A scenario that documents correct behaviour the system violates is tagged `@known-defect` and excluded from the default run, instead of being deleted or rewritten to pass.

**Test data lives in files, not in steps.** The bad-login matrix is a JSON file (`src/test/resources/testdata/invalidLogins.json`) read by `TestData` with Jackson. The feature names a case (`"wrong password"`) in its `Examples` table and the step looks it up, so adding a case means adding one JSON entry and one table row, and a misspelled case name fails with a clear error. Valid credentials stay in `config.properties` and can be overridden by environment variables, because they are the part that would be secret in a real project.

---

## Roadmap

- [x] CI pipeline (GitHub Actions) publishing the Extent report as a build artifact
- [x] Machine-readable results (Cucumber JSON and JUnit XML)
- [x] Service layer (`AccountService`) injected via PicoContainer
- [x] Shared steps moved into `CommonSteps`
- [x] `AccountType` enum and `BigDecimal` for money
- [x] Base URI set in `ApiClient.baseRequest()`, which builds a fresh request per call so per-scenario logging stays intact
- [x] JSON schema validation for response contract testing
- [x] Database verification of API effects (JDBC against ParaBank's HSQLDB)
- [x] Data-driven scenarios loaded from JSON test data (invalid login cases)
- [ ] `Jenkinsfile` alongside the GitHub Actions workflow
- [x] Jira-style tags and a traceability table (requirement to scenario)
- [ ] Maven wrapper (`mvnw`) so the repo is clone-and-run without a local Maven install
- [x] Parallel execution via surefire thread configuration (writes serialized)
- [x] Fund transfers, withdrawals and transaction-history checks
- [x] Known defects documented ([DEFECTS.md](DEFECTS.md)) and proven against a patched build
- [x] Data-driven negative tests (missing field, bad value) from a JSON fixture
- [x] `@known-defect` CI job that reports without failing the build
- [ ] Bill pay and loan requests
- [ ] Schema validation for every endpoint, not only account lookup
