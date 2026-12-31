# REDIX web automation

The REDIX web's functional tests (redix-api #161): Java 25, TestNG and Playwright, with an Extent or Allure report, the twin of
[redix-api-automation](https://github.com/MutebAlMughyiri/redix-api-automation). They drive the web in Chrome as a person does, and check
what it shows. axe-core, through the same Playwright page, checks a page's accessibility for the redesign (redix-api #231): `AccessibilityCheckTest`.

## How the tests are written

The test cases are managed in [Testin](https://github.com/MutebAlMughyiri/test-in), in their own repository,
[redix-web-test-cases](https://github.com/MutebAlMughyiri/redix-web-test-cases). `testin.yml` links the two, so whoever opens this
project in IntelliJ with Testin lands on that test project.

| In Testin | Here |
| --- | --- |
| A test set | A class under `src/test/java/redixweb`, which Testin writes |
| A test case | A `@Test` method in that class, which Testin writes with its `description`, `testName` and `priority` |
| The steps | The method's body, which the tester writes |

A body finds every element by its id, `Web.element("signIn.login")`: Playwright's `getByTestId`, set to read `id`. Where the app has the
same element, the id is the app's key name, as Patrol finds the app's widgets; elsewhere it is the web's own, under `web.`. redix-api's
[the web's design](https://github.com/MutebAlMughyiri/redix-api/blob/main/docs/web/DESIGN.md) lists every id.

What a case finds already in place is made through the API, so only the case goes through the screens: `People.inAProject()` is a new person
in a project of their own; `People.newcomer()` one with an account and no project yet. A person signs in with the code the server's email
brought, which the tests read from the Dev server's email folder (`Emails`). `Ledger` makes a project with tables, an account and entries. A case
checks a page by the app's own words, `Words.of("ar", "signIn.codeWrong")`.

```java
final Person person = People.inAProject();
Web.page();
Web.signIn(person);
assertThat(element("web.person")).hasText(person.displayName());
```

## Running them

| Variable | What | Default |
| --- | --- | --- |
| `REDIX_WEB_URL` | The web the tests open | `http://127.0.0.1:5020`, the Dev server's web on this machine |
| `REDIX_API_URL` | The API that makes what a case finds in place | `http://127.0.0.1:5010`, the same Dev server |
| `REDIX_ADMIN_EMAIL` | The admin's email, that server's `REDIX_Admin__Email` | required |
| `REDIX_EMAIL_FOLDER` | The Dev server's email folder (its `REDIX_Email__Folder`), where the tests read the codes it would have sent | `emails` |
| `REDIX_HEADLESS` | `false` shows Chrome while the tests run | `true` |
| `REDIX_WEB_THEME` | The theme the browser asks for, `light` or `dark`, which the web follows until Settings chooses one; CI runs the suite in both (redix-api #158) | `light` |

Start the Dev server from redix-api (`go-backend`, `REDIX_Environment=Dev`, which serves its web on 5020), then run `mvn test`, or a test
from Testin with `F5`. Never point them at qa: they make projects and people. They drive the Chrome installed on the machine; Playwright
downloads no browser of its own.

Each test case's Testin file lists its feature in `groups`, its module such as `UC-077`, and its `@Test` carries the same groups. After a change,
run only that feature's cases: `mvn test -Dgroups=UC-077 -DexcludedGroups=telegram`. The whole suite runs once at the day's end, and in CI every night at midnight
in Riyadh (the owner, 15 Dec 2026).

Each run keeps its record in `reports/<its start>/allure-results`, Allure's open results format (redix-api #216): each case, named by its test case and carrying its UUID, each step a named helper of `Web` took, each request that made its data with the JSON it sent and was answered (a route under `/auth/` only as its line), the page as the case ended, pass or fail, and how it ended. After the run, redix-api-automation's `ReportPage`, from a checkout beside this one, draws the page `REDIX_REPORT` names: `extent` (the default) in `reports/<run>/extent/index.html`, or `allure`, Allure's classic page in `reports/<run>/allure`: `mvn -q -f ../redix-api-automation/pom.xml compile exec:java -Dexec.args=$PWD/reports`. The last 10 runs are kept. A whole suite's run, on CI and from the PC's scripts with no case named, sets `allure`: its Extent page holds every body and passed 200 MB for the API's 955 cases, while Allure's reads each case only when it is opened (findings row 570).

CI (`.github/workflows/web-tests.yml`) builds the API from redix-api's `main`, starts it as Dev on an empty database and runs every test, on
every push, nightly and on demand; the report is the run's artifact. `ci/run-against-api.sh` holds that run, and redix-api's CI calls it too on
every push, against a server built for coverage (redix-api #141).
