@224134R @categories @ui
Feature: Task 3 category regression checks

  Background:
    Given I browse as an Admin
    And the category list is empty

  @CAT-UI-016 @BUG-002 @task3-regression @knownBug
  Scenario: Reset clears the search field and restores the category results
    Given these main categories exist in order: "Ferns,Moss"
    When the Admin opens the category list
    And the Admin searches the category list for "Ferns"
    Then the category table shows exactly "Ferns" in order
    When the Admin resets the category filters
    Then the category table shows exactly "Ferns,Moss" in order
    And the category search field is empty and the URL has no search parameter

  @CAT-UI-017 @BUG-006 @task3-regression @knownBug
  Scenario: Remove a deleted main category from the parent filter immediately
    Given these main categories exist in order: "Orchids,Moss"
    When the Admin opens the category list
    Then the category parent filter offers "Orchids"
    When the Admin clicks Delete for category "Orchids"
    And the Admin confirms the category deletion
    Then the category list displays a success message "Category deleted successfully"
    And the category table shows exactly "Moss" in order
    And the category parent filter omits "Orchids" and still offers "Moss"
