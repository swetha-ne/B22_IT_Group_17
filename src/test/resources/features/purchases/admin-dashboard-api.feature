@224047D @purchases @api
Feature: Admin Dashboard API
  Admins retrieve accurate aggregate counts and revenue from the Dashboard Summary API, while Clients are denied access.

  @BPD-API-10
  Scenario: BPD-API-10 - Restrict dashboard figures to Admins
    When the buyer requests the Admin dashboard summary
    Then the purchases API responds with status 403, success false, and message "You do not have permission to access this resource"

  @BPD-API-11
  Scenario: BPD-API-11 - Verify category totals against the category list
    Given the dashboard fixture contains these categories:
      | name    | parent  |
      | Indoor  | -       |
      | Outdoor | -       |
      | Herbs   | Indoor  |
      | Ferns   | Indoor  |
      | Shrubs  | Outdoor |
    When the Admin requests the Admin dashboard summary
    Then the purchases API responds with status 200, success true, and message "Dashboard summary retrieved successfully"
    And the dashboard summary reports 2 main categories and 3 sub-categories matching the category list

  @BPD-API-12
  Scenario: BPD-API-12 - Verify total plants and low stock against quantities
    Given the dashboard fixture contains these plants:
      | name   | price | quantity |
      | Aloe   | 5.00  | 0        |
      | Fern   | 6.00  | 1        |
      | Moss   | 4.50  | 3        |
      | Ivy    | 7.00  | 4        |
      | Mint   | 3.50  | 5        |
      | Sage   | 4.00  | 6        |
      | Bamboo | 9.00  | 8        |
    When the Admin requests the Admin dashboard summary
    Then the purchases API responds with status 200, success true, and message "Dashboard summary retrieved successfully"
    And the dashboard summary reports 7 total plants and 4 low-stock plants matching the plant list

  @BPD-API-13
  Scenario: BPD-API-13 - Verify sale count and revenue for both customer types
    Given the purchases test plant "RevPalm" is available at price 12.50 with stock 10
    And the Admin records a direct sale of 1 unit of "RevPalm" for dashboard verification
    And the primary purchases buyer has bought 2 units of "RevPalm"
    When the Admin requests the Admin dashboard summary
    Then the purchases API responds with status 200, success true, and message "Dashboard summary retrieved successfully"
    And the dashboard summary reports 2 sales and revenue 37.50 matching the sales list

  @BPD-API-14
  Scenario: BPD-API-14 - Verify client totals exclude Admin accounts
    When the Admin requests the Admin dashboard summary
    Then the purchases API responds with status 200, success true, and message "Dashboard summary retrieved successfully"
    And the dashboard summary reports 1 total client, 1 active client, and 0 inactive clients excluding Admin accounts

  @BPD-API-15
  Scenario: BPD-API-15 - Verify a later plant price change preserves historical revenue
    Given the purchases test plant "HistOrchid" is available at price 12.50 with stock 10
    And the Admin records a direct sale of 1 unit of "HistOrchid" for dashboard verification
    And the primary purchases buyer has bought 2 units of "HistOrchid"
    And the Admin records the baseline dashboard sales summary
    And the Admin updates the price of purchases plant "HistOrchid" to 97.50
    When the Admin requests the Admin dashboard summary
    Then the purchases API responds with status 200, success true, and message "Dashboard summary retrieved successfully"
    And the dashboard summary sales figures remain 2 sales and revenue 37.50 matching the baseline
