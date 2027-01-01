@224168A @sales @api @allure.label.owner:224168A
Feature: Sales list API
  The Admin lists, searches and filters sales, and sees which plants can be sold (SRS 6.5).

  Background:
    Given the Admin is logged in to the Sales API

  @TC-SALES-API-09 @smoke
  Scenario: The sales list shows the newest sales first, 10 per page
    Given a plant priced 12.50 with 10 in stock
    And the Admin sells 1 of the plant 3 times
    When the Admin lists the sales
    Then page 1 of the sales list shows up to 10 sales
    And the newest sales are listed first

  @TC-SALES-API-10
  Scenario: Searching for "admin" in small or capital letters finds the Admin's sales
    Given a plant priced 12.50 with 10 in stock
    And the Admin sells 1 of the plant
    And the Client buys 1 of the plant
    When the Admin searches the sales for "admin"
    And the Admin searches the sales for "ADMIN"
    Then each search lists every Admin sale and no Client purchase

  @TC-SALES-API-11
  Scenario: The sales can be filtered by customer type
    Given a plant priced 12.50 with 10 in stock
    And the Admin sells 1 of the plant
    And the Client buys 1 of the plant
    When the Admin filters the sales by each of these customer types:
      | CLIENT |
      | ADMIN  |
      | ALL    |
      | VIP    |
    Then these sales are listed for each customer type:
      | customer type | sales            |
      | CLIENT        | Client           |
      | ADMIN         | Admin            |
      | ALL           | Client and Admin |
    And the API answers with these errors:
      | status |
      | 400    |

  @TC-SALES-API-12
  Scenario: The From date cannot be after the To date, but it can be the same day
    Given a plant priced 12.50 with 10 in stock
    And the Admin sells 1 of the plant
    When the Admin filters the sales from "2026-12-01" to "2026-11-01"
    And the Admin filters the sales from "today" to "today"
    Then the API answers with these errors:
      | status | message                              |
      | 400    | soldFrom must be on or before soldTo |
    And only the sale of the plant is listed

  @TC-SALES-API-14
  Scenario: Only plants in stock are offered for sale, sorted by name
    Given these plants exist:
      | name | price | stock |
      | ZZ-B | 5.00  | 7     |
      | ZZ-A | 5.00  | 2     |
      | ZZ-C | 5.00  | 0     |
    When the Admin lists the plants in stock
    Then only these plants are offered, in this order:
      | name | stock |
      | ZZ-A | 2     |
      | ZZ-B | 7     |

  @TC-SALES-API-15
  Scenario: A sale keeps its price when the plant's price changes later
    Given a plant priced 12.50 with 10 in stock
    And the Admin sells 2 of the plant
    And the Admin changes the price of the plant to 15.00
    When the Admin sells 2 of the plant
    Then the sales of the plant show these prices, newest first:
      | unit price | total price |
      | 15.00      | 30.00       |
      | 12.50      | 25.00       |

  # Known defect: the app answers 500 for 29 February.
  @TC-SALES-API-16 @BUG-015 @knownBug
  Scenario: Sales can be filtered by a leap day
    When the Admin filters the sales from "2024-02-29" to "2024-02-29"
    Then the sales list is empty
