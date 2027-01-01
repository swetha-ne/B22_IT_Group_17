@224168A @sales @ui @allure.label.owner:224168A
Feature: Deleting a sale on the Sales page
  The Admin deletes a sale after a confirmation. Its quantity goes back to stock (SRS 6.5.1).

  Background:
    Given I browse as an Admin

  @TC-SALES-UI-13 @smoke
  Scenario: A sale is deleted only after the Admin confirms it
    Given a plant priced 12.50 with 10 in stock
    And the Admin sells 4 of the plant
    When the Admin clicks Delete on the sale and chooses "Cancel"
    And the Admin clicks Delete on the sale and chooses "Delete"
    Then the Admin is asked each time to confirm deleting 4 of the plant sold to "Admin"
    And Cancel keeps the sale and the stock of 6, and shows no message
    And the Sales page shows the message "Sale deleted successfully"
    And the Sales page shows "No sales found" and no sales
    And the Sell Plant button opens a Plant list with 10 of the plant in stock

  # Two known defects, checked together in the last step because Jenkins allows only one failed step:
  # BUG-016: My Purchases also shows the purchases of other clients.
  # BUG-021: buying does not reduce the stock, so the delete leaves too many.
  @TC-SALES-UI-15 @BUG-016 @BUG-021 @knownBug
  Scenario: A deleted purchase is gone from My Purchases and returns to stock
    Given a plant priced 12.50 with 10 in stock
    And the Client buys 2 of the plant
    And I browse as a Client
    And the Client sees the purchase on the My Purchases page
    When the Admin clicks Delete on the sale and chooses "Delete"
    Then the Sales page shows the message "Sale deleted successfully"
    And the Sales page shows "No sales found" and no sales
    And the purchase is gone from the My Purchases page
    And the Client sees only their own purchases, and the Plant list has 10 of the plant in stock
