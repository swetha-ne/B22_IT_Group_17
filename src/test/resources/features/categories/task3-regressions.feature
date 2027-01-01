@224134R @categories @ui
Feature: Task 3 category regression checks

  Background:
    Given I browse as an Admin
    And the category list is empty

  @BUG-002 @task3-regression
  Scenario: Reset clears the search field and restores the category results
    Given these main categories exist in order: "Ferns,Moss"
    When the Admin opens the category list
    And the Admin searches the category list for "Ferns"
    Then the category table shows exactly "Ferns" in order
    When the Admin resets the category filters
    Then the category table shows exactly "Ferns,Moss" in order
    And the category search field is empty and the URL has no search parameter
