@224168A @sales @ui @allure.label.owner:224168A
Feature: Access to the Sales pages
  Only an Admin who is logged in can open the Sales pages (SRS 3.4).

  @TC-SALES-UI-14
  Scenario: A visitor who opens a Sales page is sent to the Admin login page
    Given I browse as a Guest
    When the visitor opens "/admin/sales"
    And the visitor opens "/admin/sales/new"
    Then the visitor is sent to "/admin/login" each time
    And no sales are shown
