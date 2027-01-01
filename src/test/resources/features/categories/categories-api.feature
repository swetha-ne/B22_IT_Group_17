@224134R @categories @api
Feature: Admin category management API

  @CAT-API-001 @smoke
  Scenario: List categories in ascending ID order using the default page
    Given the category list is empty
    And these main categories exist in order: "Zebra,Acacia"
    When the Admin requests the default category list
    Then the category API returns 200 with success true and message "Categories retrieved successfully"
    And the category results are exactly "Zebra,Acacia" in order
    And the category response has page 1, size 10, 2 records and 1 pages

  @CAT-API-002
  Scenario: Treat an underscore as a literal character in category search
    Given these main categories exist in order: "Fern_A,FernXA"
    When the Admin searches the category API for "Fern_"
    Then the category API returns 200 with success true and message "Categories retrieved successfully"
    And the category results are exactly "Fern_A" in order
    And the category result count is 1
