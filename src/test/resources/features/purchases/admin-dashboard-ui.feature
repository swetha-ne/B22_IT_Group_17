@224047D @purchases @ui
Feature: Admin Dashboard UI
  Signed-in Admins verify that Dashboard summary cards match the Admin category, plant, and sales lists.

  @BPD-UI-13
  Scenario: BPD-UI-13 - Match main and sub-category counts to the category list
    Given the dashboard fixture contains these categories:
      | name    | parent  |
      | Indoor  | -       |
      | Outdoor | -       |
      | Herbs   | Indoor  |
      | Ferns   | Indoor  |
      | Shrubs  | Outdoor |
    And I browse as an Admin
    When the Admin counts main and sub-categories on the Admin Categories list and opens the Admin Dashboard
    Then the Admin Dashboard displays 2 main categories and 3 sub-categories matching the category list

  @BPD-UI-14
  Scenario: BPD-UI-14 - Count zero stock and the low-stock boundary on the dashboard
    Given the dashboard fixture contains these plants:
      | name | price | quantity |
      | Aloe | 5.00  | 0        |
      | Fern | 6.00  | 4        |
      | Mint | 4.50  | 5        |
    And I browse as an Admin
    When the Admin counts total and low-stock plants on the Admin Plants list and opens the Admin Dashboard
    Then the Admin Dashboard displays 3 total plants and 2 low-stock plants matching the plant list

  @BPD-UI-15
  Scenario: BPD-UI-15 - Include both types of sale in total revenue
    Given the purchases test plant "AdminSalePalm" is available at price 12.50 with stock 10
    And the purchases test plant "ClientBuyHerb" is available at price 10.00 with stock 10
    And the Admin records a direct sale of 2 units of "AdminSalePalm" for dashboard verification
    And the primary purchases buyer has bought 1 unit of "ClientBuyHerb"
    And I browse as an Admin
    When the Admin inspects the Admin Sales list and opens the Admin Dashboard
    Then the Admin Dashboard displays 2 sales and revenue "35.00" matching the sales list
