# Group 17 – QA Training App Test Automation

**IS4600 – IT Quality Assurance**  
Faculty of Information Technology, University of Moratuwa

## Team members

| Index number | Name | Module | Test cases |
| --- | --- | --- | ---: |
| 224134R | J.A.S. Nethmi | Category Management | 32 |
| 224002L | D.M.R.L. Abenayake | Plant Catalog and Details | 39 |
| 224222K | T.M.H.M. Yatigammana | Plant Management | 33 |
| 224168A | V.B.J. Samarasinghe | Sales Management | 33 |
| 224007G | W.A.B. Alwis | User Management | 32 |
| 224047D | E.A.D.M. Edirisinghe | Purchases and Admin Dashboard | 30 |
| | | **Total** | **199** |

## Project overview

This repository contains Group 17’s automated UI and API tests for the **QA Training App**. The suite covers the Admin and Client applications, including the test cases designed in Task 1 and additional regression checks for defects reported in Task 3.

Both UI and API tests run in one Java 21 Maven project.

- **Cucumber** connects Gherkin scenarios to Java step definitions.
- **Selenium WebDriver** runs browser tests using the Page Object Model.
- **REST Assured** sends API requests and reads responses.
- **Maven and JUnit Platform** manage dependencies and run the test suite.
- **Jenkins and Allure** run the team’s automated checks and publish results with failure evidence.

## Repository structure

```text
B22_IT_Group_17/
├── pom.xml                         Maven dependencies and build configuration
├── Jenkinsfile                     Repository pipeline
├── ci/
│   ├── docker/                     Test runner, application and MySQL containers
│   ├── jenkins/                    Shared Jenkins pipeline and setup guide
│   ├── profiles/                   Member case IDs and known failure rules
│   ├── run_lab.py                  Runs one member’s suite in isolation
│   └── validate_results.py         Checks results against the member profile
└── src/test/
    ├── java/group17/
    │   ├── RunCucumberTest.java    Cucumber test runner
    │   ├── api/                    REST Assured API clients
    │   ├── pages/                  Selenium page objects
    │   ├── steps/                  Step definitions and hooks
    │   ├── base/                   Shared page and API client classes
    │   ├── config/                 Browser and application settings
    │   ├── context/                Data shared within a scenario
    │   └── utils/                  Test checks and evidence collection
    └── resources/
        ├── features/               Gherkin feature files
        ├── data/                   SQL setup files for each member
        └── config.properties       Default URL and browser settings
```

## Getting started

Clone the repository and open the project folder.

```bash
git clone https://github.com/swetha-ne/B22_IT_Group_17.git
cd B22_IT_Group_17
```

Choose **Docker** for an isolated member run or **local Maven** if you already run the app and MySQL yourself. Both options use the course-provided Task 3 files. Keep `qa-training-app.jar` and `application.yml` outside the repository.

## Option 1 – Run one member’s tests with Docker

Install Git, Python 3.11 or later, and Docker with Docker Compose v2. Start Docker with Linux containers enabled. The runner provides Java, Maven, Chromium and MySQL.

The following PowerShell example runs Category Management. Set `$app` to the folder containing both course files. Change `$member` to any index number in the team table to run another module.

```powershell
$member = "224134R"
$app = "C:\qa-training-app"
$results = "ci-results/$member-$(Get-Date -Format 'yyyyMMdd-HHmmss')"

python ci/run_lab.py --member $member --checkout . --app-jar "$app\qa-training-app.jar" --app-config "$app\application.yml" --results $results
python ci/validate_results.py --member $member --results $results --manifest "ci/profiles/$member.json"
```

The runner starts the application and a temporary MySQL database, checks both health statuses, loads the member’s SQL file and runs the selected scenarios. It removes the temporary database after the run. Each run needs a new results folder.

Run the validation command even if Maven reports failures. The validator returns `0` when all cases pass, `2` when only documented failures match, and `1` for an unexpected failure or incomplete results.

## Option 2 – Run against a local application with Maven

### 1. Install the prerequisites

- Java JDK 21 and Maven 3.9 or later
- MySQL Server 8.0, using port `3306` by default
- Google Chrome or Microsoft Edge for UI tests

### 2. Prepare the database and start the app

Use a dedicated test database. The course configuration uses `qa_training_app` by default. If you already use that name for another project, choose a different test database and update the database URL in your local `application.yml`.

```sql
CREATE DATABASE IF NOT EXISTS qa_training_app;
```

Check that the MySQL account configured in `application.yml` has access to the test database. In a terminal, open the folder containing both course files and start the app.

```powershell
java -jar qa-training-app.jar
```

Keep the terminal open. Check the following links before running tests.

| Service | Local URL |
| --- | --- |
| Application and database health | [Health check](http://localhost:8080/api/health) |
| API documentation | [Swagger UI](http://localhost:8080/swagger-ui.html) |
| Admin application | [Admin login](http://localhost:8080/admin/login) |
| Client application | [Client login](http://localhost:8080/client/login) |

The health response should show `data.status` and `data.database` as `UP`.

### 3. Prepare the selected module

After the app creates its tables, run the selected member’s SQL file from `src/test/resources/data/<module>/` against the test database. Use a fresh database for modules that need different starting data.

For example, `categories/224134r.sql` checks the category and plant counts. Start with empty category and plant tables for this module. Its scenarios create and clean up their own test records.

Open a second PowerShell terminal in the repository root. Set the required account details for the current session. The example prompts for credentials so you can keep passwords out of the README and Git history.

```powershell
$env:QA_BASE_URL = "http://localhost:8080"
$admin = Get-Credential -Message "Enter the QA Training App admin credentials"
$env:QA_ADMIN_USERNAME = $admin.UserName
$env:QA_ADMIN_PASSWORD = $admin.GetNetworkCredential().Password
$client = Get-Credential -Message "Enter the QA Training App client credentials"
$env:QA_CLIENT_USERNAME = $client.UserName
$env:QA_CLIENT_PASSWORD = $client.GetNetworkCredential().Password
```

### 4. Run the tests

Check that Cucumber can match the scenario steps to Java methods without contacting the app.

```powershell
mvn clean test "-Dcucumber.execution.dry-run=true"
```

Run one of the following examples with the application running and the selected module’s data ready.

```powershell
# All Category Management scenarios
mvn clean test "-Dcucumber.filter.tags=@224134R"

# Only Category Management API tests
mvn clean test "-Dcucumber.filter.tags=@224134R and @api"

# Only Category Management UI tests with a visible Chrome window
mvn clean test "-Dcucumber.filter.tags=@224134R and @ui" "-Dheadless=false"
```

Replace `@224134R` with another member’s tag to select their scenarios. Chrome runs in headless mode by default. Add `"-Dbrowser=edge"` to use Edge.

## Test reports and Jenkins

The shared Jenkins pipeline runs member suites in isolated environments and publishes Allure reports. Use the [Group 17 Jenkins setup guide](ci/jenkins/README.md) for the team pipeline and full-suite runs.

Local Maven runs write Allure results to `target/allure-results/`, Cucumber results to `target/cucumber.json` and Maven test reports to `target/surefire-reports/`. Docker runs save results in the folder specified by `--results`.

Failed UI scenarios can include browser screenshots. API failures can include request or response details. Review the failed step and the expected and actual values before classifying a failure as a known defect.
