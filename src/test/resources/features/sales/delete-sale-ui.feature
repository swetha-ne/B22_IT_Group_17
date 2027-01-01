@224168A @sales @ui @allure.label.owner:224168A
Feature: Deleting a sale on the Sales page
  The Admin deletes a sale after a confirmation. Its quantity goes back to stock (SRS 6.5.1).

  Background:
    Given I browse as an Admin

  @TC-SALES-UI-13 @TC-SALES-UI-13-1
  Scenario: The Admin is asked to confirm before a sale is deleted
    Given a plant priced 12.50 with 10 in stock
    And the Admin sells 4 of the plant
    When the Admin clicks Delete on the sale
    Then the Admin is asked to confirm deleting 4 of the plant sold to "Admin"

  @TC-SALES-UI-13 @TC-SALES-UI-13-2
  Scenario: Cancel keeps the sale
    Given a plant priced 12.50 with 10 in stock
    And the Admin sells 4 of the plant
    And the Admin clicks Delete on the sale
    When the Admin chooses "Cancel"
    Then the sale is still listed and no message is shown
    And the plant has 6 left in stock

  @TC-SALES-UI-13 @TC-SALES-UI-13-3 @smoke
  Scenario: Delete removes the sale
    Given a plant priced 12.50 with 10 in stock
    And the Admin sells 4 of the plant
    And the Admin clicks Delete on the sale
    When the Admin chooses "Delete"
    Then the Sales page shows the message "Sale deleted successfully"
    And the Sales page shows "No sales found" and no sales

  @TC-SALES-UI-13 @TC-SALES-UI-13-4
  Scenario: A deleted sale returns its quantity to the Plant list
    Given a plant priced 12.50 with 10 in stock
    And the Admin sells 4 of the plant
    And the Admin clicks Delete on the sale
    And the Admin chooses "Delete"
    When the Admin clicks Sell Plant on the Sales page
    Then the Plant list shows the plant with 10 in stock

  @TC-SALES-UI-15 @TC-SALES-UI-15-1
  Scenario: A deleted purchase is gone from the client's My Purchases page
    Given a plant priced 12.50 with 10 in stock
    And the Client buys 2 of the plant
    And I browse as a Client
    And the Client sees the purchase on the My Purchases page
    And the Admin clicks Delete on the sale
    When the Admin chooses "Delete"
    Then the purchase is gone from the My Purchases page

  # Known defect: My Purchases also shows the purchases of other clients.
  @TC-SALES-UI-15 @TC-SALES-UI-15-2 @BUG-016 @knownBug
  Scenario: After a delete, a client sees only their own purchases
    Given a plant priced 12.50 with 10 in stock
    And the Client buys 2 of the plant
    And I browse as a Client
    And the Admin clicks Delete on the sale
    And the Admin chooses "Delete"
    When the Client opens the My Purchases page
    Then the My Purchases page shows only the Client's own purchases

  # Known defect: buying does not reduce the stock, so the delete leaves too many.
  @TC-SALES-UI-15 @TC-SALES-UI-15-3 @BUG-021 @knownBug
  Scenario: A deleted purchase returns its quantity to the Plant list
    Given a plant priced 12.50 with 10 in stock
    And the Client buys 2 of the plant
    And the Admin clicks Delete on the sale
    And the Admin chooses "Delete"
    When the Admin clicks Sell Plant on the Sales page
    Then the Plant list shows the plant with 10 in stock
