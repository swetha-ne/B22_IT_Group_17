@224168A @sales @ui @allure.label.owner:224168A
Feature: Names and numbers on the pages
  The application name is spelt correctly, and big numbers are easy to read (SRS 2.1 and 2.5).

  Background:
    Given I browse as an Admin

  # Known defect: the letter "i" is missing from "Training" in the top bar.
  @TC-SALES-UI-16 @BUG-017 @knownBug
  Scenario: The application name is spelt correctly on the Dashboard
    When the Admin opens the Dashboard
    Then the browser tab shows "Dashboard | QA Training App Admin"
    And the top bar shows "QA Training App · Admin"

  # Known defect: the totals have no comma, for example "1038 plants".
  @TC-SALES-UI-17 @BUG-018 @knownBug
  Scenario: Big plant totals are shown with a thousands separator
    Given there are 1000 or more plants
    When the Admin opens the Plants page
    And a visitor opens the Plant Catalog
    Then both pages show the total number of plants with a thousands separator
