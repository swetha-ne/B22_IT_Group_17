# B22_IT_Group_17

## 224002L · Plant catalog, plant details and category lists

This branch automates the 30 cases assigned to 224002L in the Group 17 Task 1 submission (pages 6–11). The original case IDs are Cucumber tags. The API feature covers eight catalog, two details and five category cases. The UI feature covers ten catalog, four details and one category case. Gaps in the original case numbering are intentional.

| Run target | Example |
| --- | --- |
| All member cases | `mvn clean test "-Dcucumber.filter.tags=@224002L"` |
| The two Cedar search smoke tests | `mvn test "-Dcucumber.filter.tags=@smoke"` |
| API only | `mvn test "-Dcucumber.filter.tags=@api"` |
| One UI case in a visible browser | `mvn test "-Dcucumber.filter.tags=@CATALOG-UI-004" "-Dheadless=false"` |
| Full suite using Edge | `mvn clean test "-Dcucumber.filter.tags=@224002L" "-Dbrowser=edge"` |

### Prepare the application and data

Use the **UI-enabled Task 3 release**, Java 21, MySQL 8, Maven and Chrome or Edge. Keep the supplied JAR and its matching `application.yml` together outside the repository. Leave the app's seed account settings as supplied. These tests exercise the real web UI and REST endpoints.

1. In MySQL create a dedicated schema named `qa_g17_224002l` and give the application database account access to that schema. Use a fresh schema for initial setup. Point only your test application at it.
2. From the directory containing the Task 3 JAR and configuration, start the app. For a local MySQL server on port 3306, the PowerShell example below overrides the JDBC URL and app port. If your database credentials differ from the supplied configuration, set `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` in that shell.
3. After Flyway has created the tables, run `fixtures/224002l.sql` once in MySQL Workbench or the MySQL client. The script inserts the five categories and thirteen plants with the IDs and ordering used in the submitted tests. A newly installed app has no catalog data. The inserts use a transaction and unique primary keys. Use an empty catalog on first import.
4. Check `/api/health`, `/client/plants` and `/admin` on the test app. The published catalog should have 13 plants. Reuse the fixture for subsequent runs. Dedicate it to one run at a time. The refresh case temporarily sets Cedar's stock to 5 and restores it to 4 in teardown. If a build is forcibly killed during that case, check Cedar before running again.

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:mysql://127.0.0.1:3306/qa_g17_224002l?serverTimezone=UTC'
java -jar qa-training-app.jar --server.port=8187
```

### Run locally

Open PowerShell in the test repository. Set `QA_BASE_URL` to the running test app. Supply the two seeded application accounts from the **private local** configuration. Password prompts keep passwords out of shell history. Set `JAVA_HOME` to your JDK 21 installation and check it with `mvn -version`.

```powershell
$env:QA_BASE_URL = 'http://127.0.0.1:8187'
$client = Get-Credential -Message 'Enter the QA Training App client account'
$admin = Get-Credential -Message 'Enter the QA Training App admin account'
$env:QA_CLIENT_USERNAME = $client.UserName
$env:QA_CLIENT_PASSWORD = $client.GetNetworkCredential().Password
$env:QA_ADMIN_USERNAME = $admin.UserName
$env:QA_ADMIN_PASSWORD = $admin.GetNetworkCredential().Password
mvn clean test "-Dcucumber.filter.tags=@224002L" "-Dbrowser=edge"
```

Chrome is the Maven default. Selenium Manager resolves the driver when available. For a preinstalled matching driver, set `QA_EDGEDRIVER` or `QA_CHROMEDRIVER` to its absolute executable path. Every UI scenario gets a fresh browser and explicit waits. API scenarios log in as their specified role or issue an anonymous guest request.

Open `target/cucumber.html` for steps and embedded failure screenshots. Machine-readable results are in `target/cucumber.json` and `target/surefire-reports/TEST-*.xml`. Maven returns a failure for any failed expectation. In this release, the Task 3 execution log associates two submitted cases with BUG-006: `CATALOG-UI-002` and `CATALOG-UI-008` expect Aster's red **Out of Stock** badge and disabled Buy button. Their assertions remain active so a later fix can be detected.

### Connect only this branch to Jenkins

1. On a Windows agent labelled `qa-windows`, install Git, Java 21, Maven and the chosen browser. Make Maven and Java available to the Jenkins service user. Give this test environment one executor or a dedicated fixture so another job cannot change the catalog during a run.
2. In Jenkins credentials, create two **Username with password** entries named `qa-224002l-client` and `qa-224002l-admin`. Use the QA app accounts. These credentials are needed by the tests only.
3. Create a **Multibranch Pipeline** with a GitHub branch source for `swetha-ne/B22_IT_Group_17`. Enable branch discovery, add **Filter by name (with wildcards)** and include only `feature/224002l-catalog-details`. Set the script path to `Jenkinsfile`. The agent must be able to reach the test app at the configured URL.
4. Use **Scan Multibranch Pipeline Now**. For a private local Jenkins controller enable periodic branch indexing. A reachable controller can receive GitHub webhook events. Select the discovered branch and build it. `QA_APP_URL` defaults to port 8187 and the job's browser is selectable.
5. View **Test Result** for per-case outcomes and download the archived Cucumber report for screenshots. A build with only the documented BUG-006 signature is marked **unstable**. A missing case, failed hook, unavailable app or unexpected failure fails the build. When all 30 pass, the build is successful.

### Project structure

- `src/test/resources/features/224002l/` contains the submitted scenarios, tags and data-driven catalog queries.
- `src/test/java/group17/steps/` implements the steps and assertions.
- `src/test/java/group17/pages/` contains browser interactions, locators and waits. `api/` contains REST Assured requests and role-specific login.
- `fixtures/224002l.sql` provisions the catalog. `ci/check-results.ps1` checks completion and the known failure signature for Jenkins.
