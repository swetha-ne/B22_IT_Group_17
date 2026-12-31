@224222K @plants @api
Feature: Plant Management API Test Suite (224222K)

  Background:
    Given the Admin is authenticated for plant API tests

  @TC-PLANT-API-01 @smoke
  Scenario: TC-PLANT-API-01 - Admin retrieves plants of all sub-categories when filtering by a main category ID
    Given a plant test main category with two sub-categories each containing a plant exists
    When the Admin sends GET /api/admin/plants filtered by that main category ID
    Then the plant API response status should be 200
    And the plant API response should have success true and message "Plants retrieved successfully"
    And the returned plants should include both sub-category plants sorted by name ascending

  @TC-PLANT-API-02
  Scenario: TC-PLANT-API-02 - Admin receives 404 Not Found when requesting a non-existent plant ID
    When the Admin sends GET /api/admin/plants/88888
    Then the plant API response status should be 404
    And the plant API response should have success false and message "Plant not found"
    And the plant API response should not contain a data field

  @TC-PLANT-API-03
  Scenario: TC-PLANT-API-03 - Client receives 403 Forbidden when attempting to create a plant via Admin API
    Given a valid plant sub-category exists
    And the Client is authenticated for plant API tests
    When the Client sends POST /api/admin/plants with valid plant details
    Then the plant API response status should be 403
    And the plant API response should have success false and message "You do not have permission to access this resource"

  @TC-PLANT-API-04
  Scenario: TC-PLANT-API-04 - Admin receives 400 with all required-field errors when sending an empty JSON body
    When the Admin sends POST /api/admin/plants with an empty JSON body
    Then the plant API response status should be 400
    And the plant API response should have success false and message "Validation failed"
    And the plant API response should have field error "name" with message "Plant name is required"
    And the plant API response should have field error "price" with message "Price is required"
    And the plant API response should have field error "quantity" with message "Quantity is required"
    And the plant API response should have field error "categoryId" with message "Category is required"

  @TC-PLANT-API-05
  Scenario: TC-PLANT-API-05 - Admin receives 400 length error when plant name has fewer than 3 characters after trimming
    Given a valid plant sub-category exists
    When the Admin sends POST /api/admin/plants with name "  Iv  ", price 15.0, and quantity 4
    Then the plant API response status should be 400
    And the plant API response should have field error "name" with message "Plant name must be between 3 and 25 characters"

  @TC-PLANT-API-06
  Scenario: TC-PLANT-API-06 - Admin receives 400 error when assigning a main category ID instead of a sub-category ID
    Given a plant test main category exists via API
    When the Admin sends POST /api/admin/plants using the main category ID
    Then the plant API response status should be 400
    And the plant API response should have field error "categoryId" with message "Category must be a sub-category"

  @TC-PLANT-API-07
  Scenario: TC-PLANT-API-07 - Admin receives 400 error when submitting a decimal quantity on plant creation
    Given a valid plant sub-category exists
    When the Admin sends POST /api/admin/plants with a unique plant name, price 19.5, and decimal quantity 4.75
    Then the plant API response status should be 400
    And the plant API response should have only field error "quantity" with message "Quantity must be a whole number"

  @TC-PLANT-API-08
  Scenario: TC-PLANT-API-08 - Admin receives 400 error when plant price exceeds the 10000.00 maximum
    Given a valid plant sub-category exists
    When the Admin sends POST /api/admin/plants with a unique plant name, price 10000.01, and quantity 2
    Then the plant API response status should be 400
    And the plant API response should have field error "price" with message "Price cannot exceed 10000.00"

  @TC-PLANT-API-09
  Scenario: TC-PLANT-API-09 - Admin receives 400 error when plant price has more than two decimal places
    Given a valid plant sub-category exists
    When the Admin sends POST /api/admin/plants with a unique plant name, price 24.789, and quantity 6
    Then the plant API response status should be 400
    And the plant API response should have field error "price" with message "Price can have at most 2 decimal places"

  @TC-PLANT-API-10 @BUG-014
  Scenario: TC-PLANT-API-10 (BUG-014) - Admin saves a price with trailing zeros normalized to two decimals (14.800 -> 14.80)
    Given a valid plant sub-category exists
    When the Admin sends POST /api/admin/plants with a unique plant name, raw price "14.800", and quantity 8
    Then the plant API response status should be 201
    And the plant API response should have success true and message "Plant created successfully"
    And the raw plant JSON response should contain "price" formatted as "14.80"

  @TC-PLANT-API-11
  Scenario: TC-PLANT-API-11 - Admin creates a plant at the exact maximum boundary price 10000.00 with lowStock true
    Given a valid plant sub-category exists
    When the Admin sends POST /api/admin/plants with a unique plant name, price 10000.00, and quantity 2
    Then the plant API response status should be 201
    And the plant API response should have success true and message "Plant created successfully"
    And the created plant response should have price 10000.00, quantity 2, and lowStock true

  @TC-PLANT-API-12 @smoke
  Scenario: TC-PLANT-API-12 - Admin creates a valid plant and receives PlantResponse with lowStock false
    Given a valid plant sub-category exists
    When the Admin sends POST /api/admin/plants with a unique plant name, price 48.25, and quantity 18
    Then the plant API response status should be 201
    And the plant API response should have success true and message "Plant created successfully"
    And the created plant response should have price 48.25, quantity 18, and lowStock false

  @TC-PLANT-API-13
  Scenario: TC-PLANT-API-13 - Admin receives 409 Conflict when creating a plant with an existing name in uppercase
    Given a valid plant sub-category exists
    And an existing test plant is created via API with price 45.00 and quantity 14
    When the Admin sends POST /api/admin/plants with the existing plant name in uppercase
    Then the plant API response status should be 409
    And the plant API response should have field error "name" with message "Plant name already exists"

  @TC-PLANT-API-14
  Scenario: TC-PLANT-API-14 - Admin updates an existing plant's price via PUT /api/admin/plants/{id}
    Given a valid plant sub-category exists
    And an existing test plant is created via API with price 45.00 and quantity 14
    When the Admin sends PUT /api/admin/plants/{id} with updated price 32.25
    Then the plant API response status should be 200
    And the plant API response should have success true and message "Plant updated successfully"
    And the updated plant response should have price 32.25

  @TC-PLANT-API-15
  Scenario: TC-PLANT-API-15 - Admin receives 409 Conflict when deleting a plant that has sales records
    Given a valid plant sub-category exists
    And an existing test plant is created via API with price 45.00 and quantity 14
    And a sale record exists for that test plant via API
    When the Admin sends DELETE /api/admin/plants/{id}
    Then the plant API response status should be 409
    And the plant API response should have success false and message "Plant cannot be deleted because it has sales records."
    And sending GET /api/admin/plants/{id} should still return 200

  @TC-PLANT-API-16 @BUG-011
  Scenario: BUG-011 (Create) - Creating a plant with price 0 must be rejected with 400 Bad Request
    Given a valid plant sub-category exists
    When the Admin sends POST /api/admin/plants with a unique plant name, price 0, and quantity 10
    Then the plant API response status should be 400
    And the plant API response should have field error "price" with message "Price must be greater than 0"

  @TC-PLANT-API-17 @BUG-011
  Scenario: BUG-011 (Update) - Updating an existing plant with price 0 must be rejected with 400 Bad Request
    Given a valid plant sub-category exists
    And an existing test plant is created via API with price 25.00 and quantity 10
    When the Admin sends PUT /api/admin/plants/{id} with updated price 0
    Then the plant API response status should be 400
    And the plant API response should have field error "price" with message "Price must be greater than 0"
