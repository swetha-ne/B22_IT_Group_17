@224168A @sales @ui @allure.label.owner:224168A
Feature: Sales list page
  The Admin views, searches, filters and sorts all sales (SRS 6.5.1).

  Background:
    Given I browse as an Admin

  @TC-SALES-UI-01 @smoke
  Scenario: The Sales page shows every sale with its details and actions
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
    And each sale has a Delete button
    And the "Sell Plant" button is shown
    And "Sales" is highlighted in the menu

  @TC-SALES-UI-02
  Scenario: The Sales page shows the newest sales first, 10 per page
    Given a plant priced 20.00 with 50 in stock
    And the Admin sells 1 of the plant 12 times
    When the Admin opens the Sales page and finds this test's sales
    And the Admin goes to page 2 of the Sales page
    Then page 1 lists the newest 10 sales, newest first
    And page 2 lists the oldest 2 sales

  @TC-SALES-UI-03
  Scenario: The Admin can search by plant name or customer
    Given these sales exist:
      | plant       | price | quantity | customer |
      | Red Rose    | 12.50 | 2        | Admin    |
      | Boston Fern | 20.00 | 1        | Client   |
    And the Admin opens the Sales page
    When the Admin searches the Sales page by plant name for "ROSE"
    And the Admin searches the Sales page for "admin"
    And the Admin searches the Sales page for "zzzz"
    Then the Sales page lists these sales for each choice:
      | choice | plant          | quantity | total price | customer |
      | ROSE   | Red Rose       | 2        | 25.00       | Admin    |
      | zzzz   | No sales found |          |             |          |
    And the search for "admin" lists only Admin sales

  # The page starts with the customer type "All".
  @TC-SALES-UI-04
  Scenario: The Admin can filter the sales by customer type
    Given these sales exist:
      | plant       | price | quantity | customer |
      | Red Rose    | 12.50 | 2        | Admin    |
      | Boston Fern | 20.00 | 1        | Client   |
    When the Admin opens the Sales page and finds this test's sales
    And the Admin selects the customer type "Client"
    And the Admin selects the customer type "Admin"
    And the Admin selects the customer type "All"
    Then the Sales page lists these sales for each choice:
      | choice | plant       | quantity | total price | customer |
      | All    | Boston Fern | 1        | 20.00       | Client   |
      | All    | Red Rose    | 2        | 25.00       | Admin    |
      | Client | Boston Fern | 1        | 20.00       | Client   |
      | Admin  | Red Rose    | 2        | 25.00       | Admin    |
      | All    | Boston Fern | 1        | 20.00       | Client   |
      | All    | Red Rose    | 2        | 25.00       | Admin    |

  # Today comes before the wrong dates, so the list has sales that must stay.
  @TC-SALES-UI-05
  Scenario: The Admin can filter the sales by sold date
    Given these sales exist:
      | plant       | price | quantity | customer |
      | Red Rose    | 12.50 | 2        | Admin    |
      | Boston Fern | 20.00 | 1        | Client   |
    And the Admin opens the Sales page and finds this test's sales
    When the Admin selects sold dates from "tomorrow" to "tomorrow"
    And the Admin selects sold dates from "today" to "today"
    And the Admin selects sold dates from "2026-12-01" to "2026-11-01"
    Then the Sales page lists these sales for each choice:
      | choice     | plant          | quantity | total price | customer |
      | tomorrow   | No sales found |          |             |          |
      | today      | Boston Fern    | 1        | 20.00       | Client   |
      | today      | Red Rose       | 2        | 25.00       | Admin    |
      | 2026-12-01 | Boston Fern    | 1        | 20.00       | Client   |
      | 2026-12-01 | Red Rose       | 2        | 25.00       | Admin    |
    And the Sold to error is '"Sold to" must be on or after "Sold from"'

  @TC-SALES-UI-06
  Scenario: The Admin can sort the sales by total price
    Given these sales exist:
      | plant       | price | quantity | customer |
      | Red Rose    | 12.50 | 2        | Admin    |
      | Boston Fern | 20.00 | 1        | Admin    |
      | Boston Fern | 20.00 | 5        | Admin    |
    And the Admin opens the Sales page and finds this test's sales
    When the Admin sorts the sales by "Total price" in ascending order
    And the Admin sorts the sales by "Total price" in descending order
    Then the total prices in ascending order are "20.00, 25.00, 100.00"
    And the total prices in descending order are "100.00, 25.00, 20.00"
