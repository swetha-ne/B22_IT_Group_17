@224047D @purchases @ui
Feature: My Purchases UI
  Signed-in Clients inspect their purchase history, empty state, historical unit prices, read-only layout, and pagination.

  @BPD-UI-09
  Scenario: BPD-UI-09 - Show the empty purchase history message
    Given I browse as a Client
    When the buyer opens the My Purchases history page
    Then the My Purchases page displays empty message "You have not made any purchases yet."

  @BPD-UI-10 @knownBug @BUG-009
  Scenario: BPD-UI-10 - Show purchase details at the original price
    Given the purchases test plant "Fern" is available at price 7.50 with stock 5
    And the primary purchases buyer has bought 2 units of "Fern"
    And the Admin updates the price of purchases plant "Fern" to 8.00
    And I browse as a Client
    When the buyer opens the My Purchases history page
    Then the My Purchases row for "Fern" shows quantity "2", unit price "7.50", total "15.00", and the purchase date in Sri Lanka time

  @BPD-UI-11
  Scenario: BPD-UI-11 - Keep purchase history read-only
    Given the purchases test plant "ReadOnlyFern" is available at price 7.50 with stock 5
    And the primary purchases buyer has bought 1 unit of "ReadOnlyFern"
    And I browse as a Client
    When the buyer opens the My Purchases history page
    Then the My Purchases table has no edit or cancel purchase actions

  @BPD-UI-12
  Scenario: BPD-UI-12 - Page through a customer's purchases
    Given the primary purchases buyer has 11 distinct purchases recorded in chronological order
    And I browse as a Client
    When the buyer opens the My Purchases history page
    Then My Purchases page 1 displays the 10 newest purchases
    When the buyer goes to My Purchases page 2
    Then My Purchases page 2 displays the oldest purchase
