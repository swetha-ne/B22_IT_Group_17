@224134R @categories @ui
Feature: Admin category management in the browser

  Background:
    Given I browse as an Admin

  @CAT-UI-001 @smoke
  Scenario: Show the eleventh category on the second page
    Given the category list is empty
    And these main categories exist in order: "Cat01,Cat02,Cat03,Cat04,Cat05,Cat06,Cat07,Cat08,Cat09,Cat10,Cat11"
    When the Admin opens the category list
    Then the category table shows exactly "Cat01,Cat02,Cat03,Cat04,Cat05,Cat06,Cat07,Cat08,Cat09,Cat10" in order
    When the Admin opens category list page 2
    Then the category table shows exactly "Cat11" in order
