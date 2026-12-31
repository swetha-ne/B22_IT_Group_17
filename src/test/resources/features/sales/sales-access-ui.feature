@224168A @sales @ui
Feature: Access to the Sales pages
  Only an Admin who is logged in can open the Sales pages (SRS 3.4).

  @TC-SALES-UI-14
  Scenario Outline: A visitor who opens <page> is sent to the Admin login page
    Given I browse as a Guest
    When the visitor opens "<page>"
    Then the visitor is sent to "/admin/login"
    And no sales are shown

    Examples:
      | page             |
      | /admin/sales     |
      | /admin/sales/new |
