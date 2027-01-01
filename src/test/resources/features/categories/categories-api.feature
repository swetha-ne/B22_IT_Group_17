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

  @CAT-API-003
  Scenario: Filter to the children of one main category
    Given these main categories exist in order: "Indoor,Outdoor"
    And the category "Cactus" exists under "Indoor"
    And the category "Roses" exists under "Outdoor"
    When the Admin filters the category API by "Indoor"
    Then the category API returns 200 with success true and message "Categories retrieved successfully"
    And the category results are exactly "Cactus" in order
    And the first category result has parent "Indoor"
    And the category result count is 1

  @CAT-API-004
  Scenario: Reject page zero
    When the Admin requests category API page 0
    Then the category API returns 400 with success false and message "Page must be 1 or greater"

  @CAT-API-005
  Scenario: Create a main category with three characters after trimming
    Given no category named "Ivy" exists at the main level
    When the Admin submits the main category name "  Ivy  "
    Then the category API returns 201 with success true and message "Category created successfully"
    And the created category is named "Ivy" with no parent
    And its saved category name is "Ivy" with no parent

  @CAT-API-006
  Scenario: Reject an eleven-character category name
    Given the Admin records the category count
    When the Admin submits the main category name "ABCDEFGHIJK"
    Then the category API returns 400 with success false and message "Validation failed"
    And the category API field "name" has error "Category name must be between 3 and 10 characters"
    And the stored category count is unchanged

  @CAT-API-007
  Scenario: Reject a case-insensitive duplicate under the same parent
    Given these main categories exist in order: "Indoor"
    And the category "Cactus" exists under "Indoor"
    And the Admin records the category count
    When the Admin submits category name "cAcTuS" under "Indoor"
    Then the category API returns 409 with success false and message "Validation failed"
    And the category API field "name" has error "Category name already exists"
    And the stored category count is unchanged

  @CAT-API-008 @BUG-003
  Scenario: Reject a JSON number as a category name
    Given no category named "123" exists at the main level
    And the Admin records the category count
    When the Admin submits JSON number 123 as the category name
    Then the category API returns 400 with success false and message "Validation failed"
    And the category API reports an error for field "name"
    And the stored category count is unchanged

  @CAT-API-009
  Scenario: Rename a leaf category and move it to a different main parent
    Given these main categories exist in order: "Indoor,Outdoor"
    And the category "Cactus" exists under "Indoor"
    When the Admin updates category "Cactus" to "Aloe" under "Outdoor"
    Then the category API returns 200 with success true and message "Category updated successfully"
    And the category response retains the ID of "Cactus" with name "Aloe" and parent "Outdoor"
    And category "Cactus" is stored as "Aloe" under "Outdoor"

  @CAT-API-010
  Scenario: Reject moving a main category that already has a child
    Given these main categories exist in order: "Indoor,Outdoor"
    And the category "Cactus" exists under "Indoor"
    When the Admin updates category "Indoor" to "Indoor" under "Outdoor"
    Then the category API returns 400 with success false and message "Validation failed"
    And the category API field "parentId" has error "A category with sub-categories cannot be moved under another category"
    And category "Indoor" is stored as "Indoor" with no parent

  @CAT-API-011
  Scenario: Reject making a subcategory with a plant into a main category
    Given these main categories exist in order: "Indoor"
    And the category "Cactus" exists under "Indoor"
    And a plant named "Rose Test" costing 12.50 with quantity 3 exists in category "Cactus"
    When the Admin updates category "Cactus" to main category "Cactus"
    Then the category API returns 400 with success false and message "Validation failed"
    And the category API field "parentId" has error "A category with plants must stay a sub-category"
    And category "Cactus" is stored as "Cactus" under "Indoor"

  @CAT-API-012
  Scenario: Save an accented name alongside the unaccented spelling
    Given these main categories exist in order: "Cafe,Veranda"
    When the Admin updates category "Veranda" to main category "Café"
    Then the category API returns 200 with success true and message "Category updated successfully"
    And the category response retains the ID of "Veranda" with name "Café" and no parent
    And category "Veranda" is stored as "Café" with no parent

  @CAT-API-013
  Scenario: Delete an unused category
    Given these main categories exist in order: "Bamboo"
    When the Admin deletes category "Bamboo" through the API
    Then the category API returns 200 with success true and message "Category deleted successfully"
    And the category response omits the data field
    And the category API returns 404 with "Category not found" for the old ID of "Bamboo"

  @CAT-API-014
  Scenario: Report the singular dependency when a category has one child
    Given these main categories exist in order: "Indoor"
    And the category "Cactus" exists under "Indoor"
    When the Admin deletes category "Indoor" through the API
    Then the category API returns 409 with success false and message "Category cannot be deleted because it has 1 sub-category."
    And category "Indoor" is stored as "Indoor" with no parent

  @CAT-API-015
  Scenario: Report the plural dependency when a category has two plants
    Given these main categories exist in order: "Indoor"
    And the category "Cactus" exists under "Indoor"
    And a plant named "Rose Test" costing 12.50 with quantity 3 exists in category "Cactus"
    And a plant named "Aloe Test" costing 15.00 with quantity 2 exists in category "Cactus"
    When the Admin deletes category "Cactus" through the API
    Then the category API returns 409 with success false and message "Category cannot be deleted because it has 2 plants."
    And category "Cactus" is stored as "Cactus" under "Indoor"
