@224168A @sales @ui @allure.label.owner:224168A
Feature: Access to the Sales pages
  Only an Admin who is logged in can open the Sales pages (SRS 3.4).

  Scenario Outline: A visitor who opens <page> is sent to the Admin login page
    Given I browse as a Guest
    When the visitor opens "<page>"
    Then the visitor is sent to "/admin/login"
    And no sales are shown

    @TC-SALES-UI-14 @TC-SALES-UI-14-1
    Examples:
      | page             |
      | /admin/sales     |

    @TC-SALES-UI-14 @TC-SALES-UI-14-2
    Examples:
      | page             |
      | /admin/sales/new |
