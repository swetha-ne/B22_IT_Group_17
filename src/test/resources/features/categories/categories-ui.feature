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

  @CAT-UI-002
  Scenario: Find partial category names without matching case
    Given these main categories exist in order: "FernLeaf,FernPot,Moss"
    When the Admin opens the category list
    And the Admin searches the category list for "fErN"
    Then the category table shows exactly "FernLeaf,FernPot" in order

  @CAT-UI-003
  Scenario: Show only the selected parent's children
    Given these main categories exist in order: "Tropical,Desert"
    And the category "Orchid" exists under "Tropical"
    And the category "Yucca" exists under "Desert"
    When the Admin opens the category list
    And the Admin filters the category table by parent "Tropical"
    Then the category table shows exactly "Orchid" in order
    And the category table shows "Tropical" as the parent of "Orchid"

  @CAT-UI-004
  Scenario: Place main categories last when sorting by parent descending
    Given the category list is empty
    And these main categories exist in order: "Acacia,Zebra"
    And the category "Lily" exists under "Acacia"
    And the category "Cactus" exists under "Zebra"
    When the Admin opens the category list
    And the Admin sorts the category list by parent descending
    Then the category table shows exactly "Cactus,Lily,Acacia,Zebra" in order
    And the category table shows "Acacia" as a main category
    And the category table shows "Zebra" as a main category

  @CAT-UI-005
  Scenario: Display the empty state when no category names match
    Given these main categories exist in order: "Fern"
    When the Admin opens the category list
    And the Admin searches the category list for "ZzzNoHit"
    Then the category list shows "No category found" and contains no category rows

  @CAT-UI-006
  Scenario: Save a main category after trimming its three-character name
    Given no category named "Oak" exists at the main level
    When the Admin opens the category list
    And the Admin clicks Add Category
    Then the category form is open for a new category
    When the Admin enters category name "  Oak  "
    And the Admin saves the category form
    Then the category list displays a success message "Category created successfully"
    And the category table shows "Oak" as a main category

  @CAT-UI-007
  Scenario: Save a ten-character subcategory under a main category
    Given these main categories exist in order: "Outdoor"
    And no category named "SilverFern" exists under "Outdoor"
    When the Admin opens the new category form directly
    And the Admin enters category name "SilverFern"
    And the Admin chooses "Outdoor" in the category form
    And the Admin saves the category form
    Then the category list displays a success message "Category created successfully"
    And the category table shows "Outdoor" as the parent of "SilverFern"

  @CAT-UI-008
  Scenario: Show a required-field error when the name contains only spaces
    When the Admin opens the new category form directly
    And the Admin enters category name "   "
    And the Admin saves the category form
    Then the new category form shows a red name error "Category name is required"

  @CAT-UI-009
  Scenario: Show a length error for an eleven-character name
    When the Admin opens the new category form directly
    And the Admin enters category name "LongFernOne"
    And the Admin saves the category form
    Then the new category form shows a red name error "Category name must be between 3 and 10 characters"

  @CAT-UI-010
  Scenario: Show a duplicate-name error for a case variant under the same parent
    Given these main categories exist in order: "Shade"
    And the category "Ferns" exists under "Shade"
    When the Admin opens the new category form directly
    And the Admin enters category name "fErNs"
    And the Admin chooses "Shade" in the category form
    And the Admin saves the category form
    Then the new category form shows a red name error "Category name already exists"

  @CAT-UI-011
  Scenario: Save a new name from the Edit Category form
    Given these main categories exist in order: "Moss"
    And no category named "Mossy" exists at the main level
    When the Admin opens the category list
    And the Admin clicks Edit for category "Moss"
    Then the edit form for category "Moss" prefills its name
    When the Admin enters category name "Mossy"
    And the Admin saves the category form
    Then the category list displays a success message "Category updated successfully"
    And the category row for "Moss" now shows "Mossy"

  @CAT-UI-012
  Scenario: Keep the original category name when cancelling an edit
    Given these main categories exist in order: "Jade"
    And no category named "JadeNew" exists at the main level
    When the Admin opens the edit form directly for category "Jade"
    And the Admin enters category name "JadeNew"
    And the Admin cancels the category form
    Then the category list is displayed
    And the category row for "Jade" now shows "Jade"

  @CAT-UI-013
  Scenario: Keep the category when cancelling deletion
    Given these main categories exist in order: "Lotus"
    When the Admin opens the category list
    And the Admin clicks Delete for category "Lotus"
    Then the category delete dialog names "Lotus"
    When the Admin cancels the category deletion
    Then the category deletion dialog closes
    And the category row for "Lotus" now shows "Lotus"

  @CAT-UI-014
  Scenario: Remove an unused category after confirming deletion
    Given these main categories exist in order: "Tulip"
    When the Admin opens the category list
    And the Admin clicks Delete for category "Tulip"
    Then the category delete dialog names "Tulip"
    When the Admin confirms the category deletion
    Then the category list displays a success message "Category deleted successfully"
    And the category row for "Tulip" is gone

  @CAT-UI-015
  Scenario: Explain why a main category with one child cannot be deleted
    Given these main categories exist in order: "Aquatic"
    And the category "Lotus" exists under "Aquatic"
    When the Admin opens the category list
    And the Admin clicks Delete for category "Aquatic"
    And the Admin confirms the category deletion
    Then the category list displays an error message "Category cannot be deleted because it has 1 sub-category."
    And the category row for "Aquatic" now shows "Aquatic"
