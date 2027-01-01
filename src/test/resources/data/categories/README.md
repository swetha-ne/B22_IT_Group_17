# 224134R Category Management

The module contains all 30 Task 1 cases for 224134R. The original case IDs appear as Cucumber tags. The additional UI scenarios cover the two category regressions reported after Task 1. Bug IDs use the submitted Task 3 PDF.

| Task 3 bug | Scenario |
| --- | --- |
| BUG-002 | Reset restores the list and clears the search term |
| BUG-003 | CAT-API-008 rejects a JSON number for the name |
| BUG-006 | A deleted main category disappears from the Parent filter |

## Test environment

Run against the UI-enabled Task 3 build with a dedicated MySQL test schema, an empty category list, and a working Admin account. Check /api/health for application and database status UP. Set QA_BASE_URL, QA_ADMIN_USERNAME and QA_ADMIN_PASSWORD in the shell or Jenkins credentials. Use an installed Chrome or Edge and a matching WebDriver. The shared configuration also accepts QA_CHROMEDRIVER or QA_EDGEDRIVER.

Scenarios create fixtures through the Admin API and remove the created records by ID in a Cucumber teardown hook. Run the module without other suites modifying the same schema. The default paging and sorting cases require exact row counts.

## Run

~~~powershell
mvn test "-Dcucumber.filter.tags=@224134R" "-Dcucumber.execution.dry-run=true"
mvn clean test "-Dcucumber.filter.tags=@224134R"
~~~

Jenkins can pass @224134R as the Cucumber tag filter and publish target/allure-results. The shared browser hook attaches screenshots of failed UI scenarios. The category hook attaches an API response when available. Assertions retain the Task 1 expected behavior, so a reproduced defect fails its scenario.
