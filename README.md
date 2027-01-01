# B22 IT Group 17 | QA automation

One Java 21 Maven project for Cucumber, Selenium and REST Assured. The starter branch contains shared infrastructure and empty module folders. Git tracks these folders using .gitkeep files. Leave them in place when adding files.

## Start a task

After the framework is merged, clone the team repository and run these commands from its root. Replace the example branch name with your own student ID and task. If you already have a branch, commit your work there and merge the latest origin/main into it instead.

    git switch main
    git pull --ff-only origin main
    git switch -c feature/studentid-task
    mvn -version
    mvn clean test-compile

Use JDK 21 and Maven 3.9+. The last command verifies the empty framework without a running app. The test runner requires actual scenarios. A zero-test run is a configuration error.

## Add your module

Choose one folder name across all five module locations. The modules are `categories`, `catalog`, `plants`, `sales`, `users` and `purchases`. Use `purchases` for dashboard tests too.

| Location | What belongs here |
| --- | --- |
| src/test/resources/features/MODULE/ | Gherkin files such as `plants-api.feature` and `plants-ui.feature` |
| src/test/java/group17/steps/MODULE/ | Module-specific step definitions, scenario state, and cleanup hooks (e.g. `PlantUiSteps.java`, `PlantHooks.java`) |
| src/test/resources/data/MODULE/ | Test data and fixture setup notes. Keep real credentials out of Git. |
| src/test/java/group17/pages/MODULE/ | Module-specific Selenium page objects extending `BasePage`, including locators, waits and actions (`LoginPage.java` and `AdminLoginPage.java` remain shared in `group17/pages/`) |
| src/test/java/group17/api/MODULE/ | Module-specific REST Assured clients extending `BaseApiClient` (`AuthApi.java` remains shared in `group17/api/`) |
| src/test/java/group17/steps/common/ | Reusable login steps and browser hooks |
| src/test/java/group17/context/ | `TestContext` shared by constructor injection within one scenario |
| src/test/java/group17/utils/ | Failure screenshots and `TestDataUtils.read("sales/input.json")` |

### Project Folder Structure

```text
src/test/
├── java/group17/
│   ├── RunCucumberTest.java
│   ├── api/
│   │   ├── AuthApi.java
│   │   └── {catalog, categories, plants, purchases, sales, users}/
│   ├── base/
│   │   ├── BaseApiClient.java
│   │   └── BasePage.java
│   ├── config/
│   │   ├── Browser.java
│   │   └── Settings.java
│   ├── context/
│   │   └── TestContext.java
│   ├── pages/
│   │   ├── LoginPage.java
│   │   ├── AdminLoginPage.java
│   │   └── {catalog, categories, plants, purchases, sales, users}/
│   ├── steps/
│   │   ├── common/ (Hooks.java, LoginSteps.java)
│   │   └── {catalog, categories, plants, purchases, sales, users}/
│   └── utils/
│       ├── ScreenshotUtils.java
│       └── TestDataUtils.java
└── resources/
    ├── config.properties
    ├── junit-platform.properties
    ├── data/{catalog, categories, plants, purchases, sales, users}/
    └── features/{catalog, categories, plants, purchases, sales, users}/
```

1. Tag each feature with your student ID, module and either @api or @ui. Give each scenario its original case ID tag. Add @smoke or a bug ID where appropriate. Keep checks for the expected behaviour active.
2. Use package group17.steps.MODULE with your lower-case module name. Cucumber scans all packages under group17.steps. Search existing expressions before adding a step. Tags do not isolate matching expressions.
3. For @ui, inject TestContext through the constructor. Access context.driver() inside a step or after the shared order-0 hook. Reuse "Given I browse as a Guest", "Given I browse as a Client" or "Given I browse as an Admin". Do not write another login page. The Admin login needs QA_ADMIN_USERNAME and QA_ADMIN_PASSWORD. Shared hooks start and quit the browser and attach failure screenshots. Keep data cleanup in your module with a specific tag.
4. For API clients, the shared roles are Guest, Client and Admin. Guest makes anonymous requests. Share scenario state with PicoContainer, avoid static mutable fields and keep assertions in Then steps.
5. Coordinate changes to shared classes. Assign one editor per page object and use one runner, pom.xml and Jenkinsfile for the team.

## Run scenarios locally

Start the UI-enabled QA Training App with an isolated test database and the data required by your module. Set QA_BASE_URL in your shell if the app is outside http://localhost:8080. For authenticated tests, set QA_CLIENT_USERNAME, QA_CLIENT_PASSWORD, QA_ADMIN_USERNAME and QA_ADMIN_PASSWORD as needed in the process environment. Never commit passwords, app configuration or local database files.

Install Chrome or Edge for UI cases. Selenium Manager resolves drivers, or set QA_EDGEDRIVER or QA_CHROMEDRIVER to a matching executable. Defaults live in src/test/resources/config.properties. Java system properties override QA environment variables, which override the file.

    mvn clean test "-Dcucumber.execution.dry-run=true"
    mvn clean test "-Dcucumber.filter.tags=@YOUR_ID"
    mvn clean test "-Dcucumber.filter.tags=@api"
    mvn clean test "-Dcucumber.filter.tags=@ui" "-Dbrowser=edge" "-Dheadless=false"
    mvn clean test

Replace @YOUR_ID with your own tag. The dry run checks step discovery without invoking the app. The final command runs every scenario. Review target/allure-results for Allure, target/cucumber.json for CI results, and target/surefire-reports for Maven results. Record known defects separately from setup failures. Restore any changed data and keep incompatible fixtures on separate test instances.

## Pull requests and Jenkins

Sync with origin/main before pushing. Check your diff, commit only relevant files, push your task branch and request a teammate review. Every member should have a reviewed pull request. Keep main available for combined runs.

The shared Linux/AWS test pipeline uses Docker Compose, the supplied UI-enabled course JAR, one Linux Jenkins agent and Allure. See [Linux Jenkins lab and member enrollment](ci/jenkins/README.md) for the fixture, case manifest and pipeline instructions.

Pull requests from the enrolled group branches targeting `dev` or `main` are discovered by the Group17 GitHub App and the `Group17-pull-requests` Jenkins Multibranch Pipeline. Opening, reopening or updating an eligible pull request triggers validation of the proposed merge, publishes Allure results in its PR job and reports the build status on GitHub. Push webhooks trigger the corresponding member job, and pushes or merges to `dev` and `main` trigger `Group17-dev` and `Group17-main`. The `Group17-branch-events` Multibranch Pipeline routes the discovered commit to the existing jobs and waits for their result. To run a member job manually, select Build with Parameters and leave `WEBHOOK_COMMIT` empty. The scheduled five-minute polling has been removed.

Use a trusted Jenkins multibranch job with script path Jenkinsfile and a Windows agent labelled qa-windows. Install Java 21, Maven, Git and the chosen browser. The starter build compiles only. Once feature files exist, the pipeline checks /api/health, runs Maven and publishes JUnit and Cucumber results. Set QA_BASE_URL on the agent and supply Jenkins username/password credential IDs through QA_CLIENT_ID and QA_ADMIN_ID if needed. Bind credentials only for trusted code and test servers.

Leave TAGS blank for the full team run or enter a Cucumber expression. A task branch may provide ci/profiles/BRANCH.properties with optional url, tags, client and admin keys. Replace every character outside letters, digits, underscores and hyphens in the branch name with a hyphen. The client and admin values are Jenkins credential IDs. A matching .ps1 validator runs only for that profile's default tags. The generic checker rejects empty runs and unexpected failures.
