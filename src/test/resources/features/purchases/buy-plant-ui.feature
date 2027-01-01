@224047D @purchases @ui
Feature: Buy Plant UI
  Signed-in Clients view stock, calculate totals, handle validation, confirm, or cancel purchases on the Buy Plant page.

  @BPD-UI-01
  Scenario: BPD-UI-01 - Initialize quantity and show available stock
    Given the purchases test plant "Basil" is available at price 6.50 with stock 8
    And I browse as a Client
    When the buyer opens the Buy Plant page for "Basil"
    Then the Buy Plant page shows name "Basil", unit price "6.50", available stock "8", and default quantity "1"

  @BPD-UI-02
  Scenario: BPD-UI-02 - Recalculate total when quantity changes
    Given the purchases test plant "BasilCalc" is available at price 6.50 with stock 8
    And I browse as a Client
    When the buyer opens the Buy Plant page for "BasilCalc"
    And the buyer changes the Buy Plant quantity to "3"
    Then the Buy Plant total price displays "19.50"
    When the buyer changes the Buy Plant quantity to "2"
    Then the Buy Plant total price displays "13.00"

  @BPD-UI-03
  Scenario: BPD-UI-03 - Disable confirmation when opening a sold-out plant
    Given the purchases test plant "SoldOutPlant" is available at price 6.50 with stock 0
    And I browse as a Client
    When the buyer opens the Buy Plant page for "SoldOutPlant"
    Then the Buy Plant page shows out-of-stock message "This plant is out of stock" with Confirm Purchase disabled

  @BPD-UI-04
  Scenario: BPD-UI-04 - Show the required purchase quantity error
    Given the purchases test plant "BlankQtyPlant" is available at price 6.50 with stock 8
    And I browse as a Client
    When the buyer opens the Buy Plant page for "BlankQtyPlant"
    And the buyer clears the Buy Plant quantity and confirms purchase
    Then the browser remains on the Buy Plant page for "BlankQtyPlant" with quantity error "Quantity is required"

  @BPD-UI-05
  Scenario: BPD-UI-05 - Show the remaining quantity after a stock change
    Given the purchases test plant "StaleStockPlant" is available at price 6.50 with stock 5
    And the purchases buyer has recorded their current purchase count
    And I browse as a Client
    When the buyer opens the Buy Plant page for "StaleStockPlant"
    And another sale reduces the stock of "StaleStockPlant" by 3
    And the buyer enters quantity "4" and confirms purchase
    Then the browser remains on the Buy Plant page for "StaleStockPlant" with quantity error "Only 2 items available in stock"
    And no purchase was added for the buyer

  @BPD-UI-06
  Scenario: BPD-UI-06 - Complete a purchase and navigate to history
    Given the purchases test plant "SageBuy" is available at price 4.00 with stock 5
    And I browse as a Client
    When the buyer opens the Buy Plant page for "SageBuy"
    And the buyer enters quantity "2" and confirms purchase
    Then the browser redirects to My Purchases with message "Purchase completed successfully." and lists "SageBuy" with quantity "2" and total "8.00"

  @BPD-UI-07
  Scenario: BPD-UI-07 - Cancel a purchase
    Given the purchases test plant "CancelMint" is available at price 4.00 with stock 5
    And the purchases buyer has recorded their current purchase count
    And I browse as a Client
    When the buyer opens the Buy Plant page for "CancelMint"
    And the buyer enters quantity "2" and clicks Cancel on the Buy Plant page
    Then the browser opens the Plant Details page for "CancelMint", no purchase is recorded, and stock stays 5

  @BPD-UI-08
  Scenario: BPD-UI-08 - Return to the originally requested page
    Given the purchases test plant "ReturnFern" is available at price 5.50 with stock 5
    And I browse as a Guest
    When the guest opens the Buy Plant URL for "ReturnFern" directly and signs in as the active Client
    Then the browser returns to the Buy Plant page for "ReturnFern"
