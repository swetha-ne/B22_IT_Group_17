@224168A @sales @ui @allure.label.owner:224168A
Feature: Sales list page
  The Admin views, searches, filters and sorts all sales (SRS 6.5.1).

  Background:
    Given I browse as an Admin

  @TC-SALES-UI-01 @TC-SALES-UI-01-1 @smoke
  Scenario: The Sales page shows the details of each sale
    Given these sales exist:
      | plant       | price | quantity | customer |
      | Red Rose    | 12.50 | 2        | Admin    |
      | Boston Fern | 20.00 | 1        | Client   |
    When the Admin opens the Sales page and finds this test's sales
    Then the Sales page has these columns:
      | Plant       |
      | Quantity    |
      | Total price |
      | Sold date   |
      | Customer    |
      | Actions     |
    And the Sales page lists these sales:
      | plant       | quantity | total price | customer |
      | Boston Fern | 1        | 20.00       | Client   |
      | Red Rose    | 2        | 25.00       | Admin    |
    And each sale shows when it was sold, in Sri Lanka time

  @TC-SALES-UI-01 @TC-SALES-UI-01-2
  Scenario: The Admin can sell and delete from the Sales page
    Given these sales exist:
      | plant       | price | quantity | customer |
      | Red Rose    | 12.50 | 2        | Admin    |
      | Boston Fern | 20.00 | 1        | Client   |
    When the Admin opens the Sales page
    Then each sale has a Delete button
    And the "Sell Plant" button is shown
    And "Sales" is highlighted in the menu

  @TC-SALES-UI-02 @TC-SALES-UI-02-1
  Scenario: The first page shows the 10 newest sales
    Given a plant priced 20.00 with 50 in stock
    And the Admin sells 1 of the plant 12 times
    When the Admin opens the Sales page
    Then the Sales page lists the newest 10 sales, newest first

  @TC-SALES-UI-02 @TC-SALES-UI-02-2
  Scenario: The second page shows the remaining sales
    Given a plant priced 20.00 with 50 in stock
    And the Admin sells 1 of the plant 12 times
    And the Admin opens the Sales page and finds this test's sales
    When the Admin goes to page 2 of the Sales page
    Then the Sales page lists the oldest 2 sales

  @TC-SALES-UI-03 @TC-SALES-UI-03-1
  Scenario: Part of a plant name in capital letters finds its sales
    Given these sales exist:
      | plant       | price | quantity | customer |
      | Red Rose    | 12.50 | 2        | Admin    |
      | Boston Fern | 20.00 | 1        | Client   |
    And the Admin opens the Sales page
    When the Admin searches the Sales page by plant name for "ROSE"
    Then the Sales page lists these sales:
      | plant       | quantity | total price | customer |
      | Red Rose    | 2        | 25.00       | Admin    |

  @TC-SALES-UI-03 @TC-SALES-UI-03-2
  Scenario: Searching for "admin" finds only Admin sales
    Given these sales exist:
      | plant       | price | quantity | customer |
      | Red Rose    | 12.50 | 2        | Admin    |
      | Boston Fern | 20.00 | 1        | Client   |
    And the Admin opens the Sales page
    When the Admin searches the Sales page for "admin"
    Then the Sales page lists only Admin sales

  @TC-SALES-UI-03 @TC-SALES-UI-03-3
  Scenario: A search without a match shows a message
    Given the Admin opens the Sales page
    When the Admin searches the Sales page for "zzzz"
    Then the Sales page shows "No sales found" and no sales

  @TC-SALES-UI-04 @TC-SALES-UI-04-1
  Scenario: All customer types are shown at first
    Given these sales exist:
      | plant       | price | quantity | customer |
      | Red Rose    | 12.50 | 2        | Admin    |
      | Boston Fern | 20.00 | 1        | Client   |
    When the Admin opens the Sales page and finds this test's sales
    Then the selected customer type is "All"
    And the Sales page lists these sales:
      | plant       | quantity | total price | customer |
      | Boston Fern | 1        | 20.00       | Client   |
      | Red Rose    | 2        | 25.00       | Admin    |

  Scenario Outline: Customer type <type> shows only sales to <customer>
    Given these sales exist:
      | plant       | price | quantity | customer |
      | Red Rose    | 12.50 | 2        | Admin    |
      | Boston Fern | 20.00 | 1        | Client   |
    And the Admin opens the Sales page and finds this test's sales
    When the Admin selects the customer type "<type>"
    Then the Sales page lists these sales:
      | plant       | quantity | total price | customer |
      | <plant>     | <quantity> | <total>  | <customer> |

    @TC-SALES-UI-04 @TC-SALES-UI-04-2
    Examples:
      | type   | plant       | quantity | total | customer |
      | Client | Boston Fern | 1        | 20.00 | Client   |

    @TC-SALES-UI-04 @TC-SALES-UI-04-3
    Examples:
      | type   | plant       | quantity | total | customer |
      | Admin  | Red Rose    | 2        | 25.00 | Admin    |

  @TC-SALES-UI-04 @TC-SALES-UI-04-4
  Scenario: Choosing All again shows every sale
    Given these sales exist:
      | plant       | price | quantity | customer |
      | Red Rose    | 12.50 | 2        | Admin    |
      | Boston Fern | 20.00 | 1        | Client   |
    And the Admin opens the Sales page and finds this test's sales
    And the Admin selects the customer type "Client"
    When the Admin selects the customer type "All"
    Then the Sales page lists these sales:
      | plant       | quantity | total price | customer |
      | Boston Fern | 1        | 20.00       | Client   |
      | Red Rose    | 2        | 25.00       | Admin    |

  @TC-SALES-UI-05 @TC-SALES-UI-05-1
  Scenario: Filtering by today shows today's sales
    Given these sales exist:
      | plant       | price | quantity | customer |
      | Red Rose    | 12.50 | 2        | Admin    |
      | Boston Fern | 20.00 | 1        | Client   |
    And the Admin opens the Sales page and finds this test's sales
    When the Admin selects sold dates from "today" to "today"
    Then the Sales page lists these sales:
      | plant       | quantity | total price | customer |
      | Boston Fern | 1        | 20.00       | Client   |
      | Red Rose    | 2        | 25.00       | Admin    |

  @TC-SALES-UI-05 @TC-SALES-UI-05-2
  Scenario: Filtering by tomorrow shows no sales
    Given these sales exist:
      | plant       | price | quantity | customer |
      | Red Rose    | 12.50 | 2        | Admin    |
      | Boston Fern | 20.00 | 1        | Client   |
    And the Admin opens the Sales page and finds this test's sales
    When the Admin selects sold dates from "tomorrow" to "tomorrow"
    Then the Sales page shows "No sales found" and no sales

  @TC-SALES-UI-05 @TC-SALES-UI-05-3
  Scenario: A Sold from date after the Sold to date is refused
    Given these sales exist:
      | plant       | price | quantity | customer |
      | Red Rose    | 12.50 | 2        | Admin    |
      | Boston Fern | 20.00 | 1        | Client   |
    And the Admin opens the Sales page and finds this test's sales
    When the Admin selects sold dates from "2026-12-01" to "2026-11-01"
    Then the Sold to error is '"Sold to" must be on or after "Sold from"'
    And the Sales page lists these sales:
      | plant       | quantity | total price | customer |
      | Boston Fern | 1        | 20.00       | Client   |
      | Red Rose    | 2        | 25.00       | Admin    |

  Scenario Outline: Sales can be sorted by total price in <direction> order
    Given these sales exist:
      | plant       | price | quantity | customer |
      | Red Rose    | 12.50 | 2        | Admin    |
      | Boston Fern | 20.00 | 1        | Admin    |
      | Boston Fern | 20.00 | 5        | Admin    |
    And the Admin opens the Sales page and finds this test's sales
    When the Admin sorts the sales by "Total price" in <direction> order
    Then the total prices are listed as "<totals>"

    @TC-SALES-UI-06 @TC-SALES-UI-06-1
    Examples:
      | direction  | totals               |
      | ascending  | 20.00, 25.00, 100.00 |

    @TC-SALES-UI-06 @TC-SALES-UI-06-2
    Examples:
      | direction  | totals               |
      | descending | 100.00, 25.00, 20.00 |
