@224047D @purchases @api
Feature: Buy Plant API
  Clients retrieve exact stock details and purchase plants through the Buy Plant API.

  @BPD-API-01
  Scenario: BPD-API-01 - Provide exact stock on the Buy page
    Given the purchases test plant "LotusStock" is available at price 8.50 with stock 14
    When the buyer requests buy-info for "LotusStock"
    Then the purchases API responds with status 200, success true, and message "Purchase details retrieved successfully"
    And the buy-info details show unit price 8.50, available stock 14, and outOfStock false

  @BPD-API-02 @knownBug @BUG-002
  Scenario: BPD-API-02 - Purchase a plant and record the customer
    Given the purchases test plant "LotusBuy" is available at price 8.50 with stock 5
    When the buyer submits a purchase of 2 units for "LotusBuy"
    Then the purchases API responds with status 201, success true, and message "Purchase completed successfully."
    And the purchase response shows quantity 2, unit price 8.50, and total price 17.00
    And the Admin sales list records the buyer's purchase of "LotusBuy" and buy-info stock becomes 3

  @BPD-API-03
  Scenario: BPD-API-03 - Reject a purchase after available stock falls
    Given the purchases test plant "SageStock" is available at price 8.50 with stock 3
    And the purchases buyer has recorded their current purchase count
    And another sale reduces the stock of "SageStock" by 2
    When the buyer submits a purchase of 3 units for "SageStock"
    Then the purchases API rejects the request with status 400 and quantity error "Only 1 items available in stock"
    And buy-info for "SageStock" still shows stock 1 and no purchase was added for the buyer

  @BPD-API-04
  Scenario: BPD-API-04 - Reject buying a sold-out plant
    Given the purchases test plant "DryFern" is available at price 8.50 with stock 0
    And the purchases buyer has recorded their current purchase count
    When the buyer submits a purchase of 1 unit for "DryFern"
    Then the purchases API responds with status 409, success false, and message "This plant is out of stock"
    And no purchase was added for the buyer

  @BPD-API-05
  Scenario: BPD-API-05 - Reject fractional purchase quantity
    Given the purchases test plant "FracHerb" is available at price 8.50 with stock 8
    When the buyer submits a fractional purchase of 1.5 units for "FracHerb"
    Then the purchases API rejects the request with status 400 and quantity error "Quantity must be a whole number"

  @BPD-API-06
  Scenario: BPD-API-06 - Reject zero purchase quantity
    Given the purchases test plant "ZeroHerb" is available at price 8.50 with stock 8
    When the buyer submits a purchase of 0 units for "ZeroHerb"
    Then the purchases API rejects the request with status 400 and quantity error "Quantity must be greater than 0"

  @BPD-API-07 @knownBug @BUG-002
  Scenario: BPD-API-07 - Allow only one purchase of the final unit
    Given the purchases test plant "FinalLily" is available at price 8.50 with stock 1
    And the purchases buyer has recorded their current purchase count
    And a second active purchases buyer account is ready
    When both active buyers submit concurrent purchases of 1 unit for "FinalLily"
    Then exactly one concurrent purchase succeeds with 201, the other gets 409 out of stock, and stock of "FinalLily" becomes 0
