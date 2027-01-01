@224168A @sales @ui @allure.label.owner:224168A
Feature: Sell Plant page
  The Admin sells plants from the stock (SRS 6.5.2).

  Background:
    Given I browse as an Admin

  @TC-SALES-UI-07
  Scenario: Only plants in stock can be chosen, sorted by name
    Given these plants exist:
      | name          | price | stock |
      | Red Rose      | 12.50 | 10    |
      | Peace Lily    | 8.00  | 3     |
      | Barrel Cactus | 5.00  | 0     |
      | Boston Fern   | 20.00 | 50    |
    When the Admin opens the Sell Plant page
    Then the Plant list offers these plants, in this order:
      | name        | stock |
      | Boston Fern | 50    |
      | Peace Lily  | 3     |
      | Red Rose    | 10    |

  @TC-SALES-UI-08 @TC-SALES-UI-08-1 @smoke
  Scenario: A new sale is shown first on the Sales page
    Given a plant priced 12.50 with 10 in stock
    When the Admin sells "2" of the plant on the Sell Plant page
    Then the Sales page shows the message "Sale completed successfully"
    And the newest sale listed is 2 of the plant for "25.00" to "Admin"

  @TC-SALES-UI-08 @TC-SALES-UI-08-2
  Scenario: A new sale reduces the stock in the Plant list
    Given a plant priced 12.50 with 10 in stock
    And the Admin sells "2" of the plant on the Sell Plant page
    When the Admin clicks Sell Plant on the Sales page
    Then the Plant list shows the plant with 8 in stock

  Scenario Outline: A sale is refused when the quantity is <reason>
    Given a plant priced <price> with <stock> in stock
    When the Admin sells "<quantity>" of the plant on the Sell Plant page
    Then the Sell Plant page shows the Quantity error "<error>"
    And the Sell Plant page stays open
    And the plant has <stock> left in stock
    And no sale is recorded for the plant

    @TC-SALES-UI-09
    Examples:
      | reason              | price | stock | quantity | error                           |
      | more than the stock | 8.00  | 3     | 4        | Only 3 items available in stock |

    @TC-SALES-UI-10 @TC-SALES-UI-10-1
    Examples:
      | reason    | price | stock | quantity | error                           |
      | zero      | 12.50 | 10    | 0        | Quantity must be greater than 0 |

    @TC-SALES-UI-10 @TC-SALES-UI-10-2
    Examples:
      | reason    | price | stock | quantity | error                           |
      | a decimal | 12.50 | 10    | 1.5      | Quantity must be a whole number |

  @TC-SALES-UI-11
  Scenario: An empty form is refused
    Given the Admin opens the Sell Plant page
    When the Admin submits the Sell Plant page
    Then the Sell Plant page shows the Plant error "Plant is required"
    And the Sell Plant page shows the Quantity error "Quantity is required"
    And the Sell Plant page stays open

  @TC-SALES-UI-12
  Scenario: A sale is refused when another tab has already sold the stock
    Given a plant priced 8.00 with 3 in stock
    And the Admin fills in "3" of the plant on the Sell Plant page
    And a second browser tab sells "3" of the plant
    When the Admin submits the Sell Plant page
    Then the Sell Plant page shows the message "This plant is out of stock"
    And the Sell Plant page stays open
    And the plant has 0 left in stock
    And only 1 sale is recorded for the plant
