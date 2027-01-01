@224047D @purchases @api
Feature: My Purchases API
  Clients retrieve and sort only their own purchase history through the My Purchases API.

  @BPD-API-08 @knownBug @KNOWN-PURCHASES-ISOLATION
  Scenario: BPD-API-08 - Return only the current customer's purchases
    Given the purchases test plant "IsolLily" is available at price 8.50 with stock 5
    And the purchases test plant "IsolMint" is available at price 6.00 with stock 5
    And a second active purchases buyer account is ready
    And the primary purchases buyer has bought 1 unit of "IsolLily"
    And the second purchases buyer has bought 1 unit of "IsolMint"
    When the buyer requests their purchase history
    Then the purchases API responds with status 200, success true, and message "Purchases retrieved successfully"
    And the purchase history lists only the primary buyer's purchase of "IsolLily" and excludes "IsolMint"

  @BPD-API-09
  Scenario: BPD-API-09 - Sort purchase history by total
    Given the purchases test plant "SmallLily" is available at price 8.50 with stock 5
    And the purchases test plant "LargeFern" is available at price 9.50 with stock 5
    And the primary purchases buyer has bought 1 unit of "SmallLily"
    And the primary purchases buyer has bought 2 units of "LargeFern"
    When the buyer requests their purchase history sorted by "totalPrice" in "desc" order
    Then the purchases API responds with status 200, success true, and message "Purchases retrieved successfully"
    And the purchase history shows total 19.00 before total 8.50
