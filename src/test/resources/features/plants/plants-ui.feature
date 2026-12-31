@224222K @plants @ui
Feature: Plant Management UI Test Suite (224222K)

  @TC-PLANT-UI-01 @smoke
  Scenario: TC-PLANT-UI-01 - Admin views plant list columns, category, quantity, two-decimal price, and Edit/Delete actions
    Given a seeded test plant exists with price 45.00 and quantity 14
    And the Admin is logged in for plant UI tests
    When the Admin opens the Admin Plant List page and searches for that plant
    Then the Plant List table should display columns "Name", "Category", "Price", "Quantity", "Actions"
    And the plant row should display price "45.00", quantity "14", and Edit and Delete buttons

  @TC-PLANT-UI-02
  Scenario: TC-PLANT-UI-02 - Admin views plants sorted alphabetically (A-Z) by name by default
    Given at least 3 plants exist in the plant list
    And the Admin is logged in for plant UI tests
    When the Admin opens the Admin Plant List page
    Then the visible plant names on Page 1 should be sorted alphabetically in ascending order

  @TC-PLANT-UI-03 @BUG-013
  Scenario: TC-PLANT-UI-03 (BUG-013) - Admin sees Low stock badge for quantities 0 and 2, and not for quantity 5
    Given three test plants exist with quantities 0, 2, and 5
    And the Admin is logged in for plant UI tests
    When the Admin opens the Admin Plant List page
    Then the plant with quantity 0 should display a "Low" stock badge
    And the plant with quantity 2 should display a "Low" stock badge
    And the plant with quantity 5 should not display a "Low" stock badge

  @TC-PLANT-UI-04
  Scenario: TC-PLANT-UI-04 - Admin finds matching plants when searching by a lowercase partial name
    Given two matching "Mint" plants and one non-matching "Dahlia" plant exist for search
    And the Admin is logged in for plant UI tests
    When the Admin opens the Admin Plant List page and searches for the unique mint keyword
    Then both matching plants should be visible and the non-matching plant should be excluded

  @TC-PLANT-UI-05
  Scenario: TC-PLANT-UI-05 - Admin sees "No plants found" when searching with a non-matching keyword
    Given the Admin is logged in for plant UI tests
    When the Admin opens the Admin Plant List page and searches for "lotus_no_match_999"
    Then zero plant rows should be displayed and the message "No plants found" should appear

  @TC-PLANT-UI-06
  Scenario: TC-PLANT-UI-06 - Admin can select only sub-categories in the Category dropdown on Add Plant page
    Given a plant test main category with two sub-categories exists via API
    And the Admin is logged in for plant UI tests
    When the Admin opens the Add Plant page
    Then the Category dropdown should list both sub-categories as selectable options and exclude the main category

  @TC-PLANT-UI-07
  Scenario: TC-PLANT-UI-07 - Admin sees all four required-field validation errors when submitting an empty Add Plant form
    Given the Admin is logged in for plant UI tests
    When the Admin opens the Add Plant page and clicks Save with all fields blank
    Then the Add Plant page should show validation errors:
      | Plant name is required |
      | Category is required   |
      | Price is required      |
      | Quantity is required   |

  @TC-PLANT-UI-08
  Scenario: TC-PLANT-UI-08 - Admin sees validation error when entering a negative quantity on Add Plant page
    Given a valid plant sub-category with known name exists via API
    And the Admin is logged in for plant UI tests
    When the Admin submits the Add Plant form with price "18.00" and quantity "-5"
    Then the Add Plant page should display validation error "Quantity cannot be negative"

  @TC-PLANT-UI-09 @smoke
  Scenario: TC-PLANT-UI-09 - Admin creates a new plant on Add Plant page and sees two-decimal price on Plant List
    Given a valid plant sub-category with known name exists via API
    And the Admin is logged in for plant UI tests
    When the Admin submits the Add Plant form with valid name, price "58.5", and quantity "9"
    Then the browser should redirect to the Plant List with message "Plant created successfully"
    And searching for the newly created plant should show price "58.50" and quantity "9"

  @TC-PLANT-UI-10
  Scenario: TC-PLANT-UI-10 - Admin updates an existing plant's price on Edit Plant page
    Given a seeded test plant exists with price 15.00 and quantity 5
    And the Admin is logged in for plant UI tests
    When the Admin edits that plant on the UI and updates the price to "16.75"
    Then the browser should redirect to the Plant List with message "Plant updated successfully"
    And searching for that plant should show price "16.75"

  @TC-PLANT-UI-11
  Scenario: TC-PLANT-UI-11 - Admin sees "Plant not found" when opening Edit Plant page with a non-existent ID
    Given the Admin is logged in for plant UI tests
    When the Admin navigates directly to Edit Plant page for ID 450
    Then the Edit Plant page should display "Plant not found" and no edit form

  @TC-PLANT-UI-12
  Scenario: TC-PLANT-UI-12 - Client sees updated plant price in Client Catalog after Admin updates the price
    Given a seeded test plant exists with price 25.00 and quantity 9
    And the Admin is logged in for plant UI tests
    When the Admin edits that plant on the UI and updates the price to "29.95"
    And the Client Catalog is opened as Guest and searched for that plant
    Then the Client Catalog card should display price "29.95"

  @TC-PLANT-UI-13
  Scenario: TC-PLANT-UI-13 - Admin keeps plant unchanged when cancelling the delete confirmation dialog
    Given a seeded test plant exists with price 28.50 and quantity 8
    And the Admin is logged in for plant UI tests
    When the Admin clicks Delete for that plant and clicks Cancel on the confirmation dialog
    Then that plant should still be visible on the Plant List page

  @TC-PLANT-UI-14
  Scenario: TC-PLANT-UI-14 - Admin deletes a plant with zero sales when confirming the delete dialog
    Given a seeded test plant exists with price 22.00 and quantity 6
    And the Admin is logged in for plant UI tests
    When the Admin clicks Delete for that plant and confirms deletion
    Then the Plant List page should display message "Plant deleted successfully"
    And that plant should no longer appear on the Plant List page

  @TC-PLANT-UI-15
  Scenario: TC-PLANT-UI-15 - Admin cannot delete a plant with sales records when confirming deletion
    Given a seeded test plant with a sale record exists
    And the Admin is logged in for plant UI tests
    When the Admin clicks Delete for that plant and confirms deletion
    Then the Plant List page should display message "Plant cannot be deleted because it has sales records."
    And that plant should still be visible on the Plant List page

  @TC-PLANT-UI-16 @BUG-012
  Scenario: TC-PLANT-UI-16 (BUG-012) - Page 2 of Admin Plant List must display all remaining plants beyond the first 10
    Given at least 11 plants exist in the plant list
    And the Admin is logged in for plant UI tests
    When the Admin opens the Admin Plant List page
    Then Plant List Page 1 should display 10 plant records
    When the Admin navigates to Page 2 of the Plant List
    Then Plant List Page 2 should display all remaining plant records for that page
