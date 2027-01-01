@224002L @catalog @task3 @allure.label.owner:224002L
Feature: Recheck defects reported by 224002L in the final Task 3 report

  @ui @BUG-007 @REG-UI-001
  Scenario: REG-UI-001 - Compare the sold-out card with Aster's details
    Given I browse as a Guest
    When I open "/client/plants/13"
    Then the "Aster" details show "Out of Stock" in red with Buy disabled

  @api @BUG-008 @knownBug
  Scenario Outline: <id> - Valid page <page> beyond the catalog
    Given the API caller is a Guest
    When I request "/api/client/public/plants" with query "page=<page>&size=<size>"
    Then the public catalog returns an empty successful page

    @REG-API-001
    Examples:
      | id          | page     | size |
      | REG-API-001 | 21474838 | 100  |

    @REG-API-002
    Examples:
      | id          | page      | size |
      | REG-API-002 | 179000000 | 12   |

  @ui @BUG-008 @knownBug @REG-UI-002
  Scenario: REG-UI-002 - A valid oversized page selects the last catalog page
    Given I browse as a Guest
    When I open "/client/plants?page=179000000"
    Then the catalog resolves to page 2 with "Showing 13 of 13 plants" and "Mint"

  @api @BUG-009 @REG-API-003
  Scenario: REG-API-003 - Check the API rejection for a zero purchase quantity
    Given the API caller is a Client
    When the client submits a zero quantity for Cedar
    Then the API rejects the quantity with "Quantity must be greater than 0"

  @ui @BUG-009 @knownBug @REG-UI-003
  Scenario: REG-UI-003 - The Buy form uses the specified quantity message
    Given I browse as a Client
    When I enter zero on Cedar's Buy form and confirm
    Then the Buy form quantity error is "Quantity must be greater than 0"

  @ui @BUG-010
  Scenario Outline: <id> - Invalid page <value> defaults to the first page
    Given I browse as a Guest
    When I open "/client/plants?page=<value>"
    Then the catalog resolves to page 1 with "Showing 1–12 of 13 plants" and "Aster,Basil,Cedar,Dill,Elm,Fig,Grape,Holly,Iris,Jade,Kale,Lime"

    @REG-UI-004
    Examples:
      | id         | value |
      | REG-UI-004 | abc   |

    @REG-UI-005 @knownBug
    Examples:
      | id         | value |
      | REG-UI-005 | 2abc  |

    @REG-UI-006 @knownBug
    Examples:
      | id         | value |
      | REG-UI-006 | 2.5   |
