@224002L @task1 @catalog @ui @allure.label.owner:224002L
Feature: Browse the plant catalog and details

  @CATALOG-UI-001
  Scenario: CATALOG-UI-001 - Guest navigation
    Given I browse as a Guest
    When I open "/client"
    Then the path is "/client/plants"
    And the header shows Login and Register

  @CATALOG-UI-002 @BUG-007 @knownBug
  Scenario: CATALOG-UI-002 - Default cards
    Given I browse as a Guest
    When I open "/client/plants"
    Then the cards are "Aster,Basil,Cedar,Dill,Elm,Fig,Grape,Holly,Iris,Jade,Kale,Lime"
    And Aster shows Ferns and price 7.50
    And the "Aster" card shows "Out of Stock" in red with Buy disabled

  @CATALOG-UI-003
  Scenario: CATALOG-UI-003 - Second page
    Given I browse as a Guest
    When I open "/client/plants"
    And I remember the first page and select page two
    Then the cards are "Mint"
    And no first-page plant appears

  @CATALOG-UI-004 @smoke
  Scenario: CATALOG-UI-004 - Mixed-case name search
    Given I browse as a Client
    When I open "/client/plants"
    And I search for "eDa"
    Then the cards are "Cedar"

  @CATALOG-UI-005
  Scenario: CATALOG-UI-005 - Unmatched name
    Given I browse as a Guest
    When I open "/client/plants"
    And I search for "QuartzBloom"
    Then the catalog shows No plants found and zero cards

  @CATEGORY-UI-001
  Scenario: CATEGORY-UI-001 - Grouped category filter
    Given I browse as a Guest
    When I open "/client/plants"
    And I open the category filter
    Then Indoor groups Ferns and Vines and Outdoor groups Herbs

  @CATALOG-UI-006
  Scenario: CATALOG-UI-006 - Filter by parent
    Given I browse as a Guest
    When I open "/client/plants"
    And I choose category "All Indoor"
    Then the cards are "Aster,Cedar,Dill,Fig,Grape,Iris,Jade,Lime,Mint"

  @CATALOG-UI-007
  Scenario: CATALOG-UI-007 - Herbs by ascending price
    Given I browse as a Client
    When I open "/client/plants"
    And I choose category "Herbs"
    And I sort by ascending price
    Then the cards are "Kale,Elm,Holly,Basil"
    And their prices are "1.50,4.75,6.00,12.00"

  @CATALOG-UI-008 @BUG-007 @knownBug
  Scenario: CATALOG-UI-008 - Sold-out card
    Given I browse as a Guest
    When I open "/client/plants"
    Then the exact quantity is hidden on the "Aster" card
    And the "Aster" card shows "Out of Stock" in red with Buy disabled

  @DETAILS-UI-001
  Scenario: DETAILS-UI-001 - One unit left
    Given I browse as a Client
    When I open "/client/plants/12"
    Then the "Basil" details show "Only 1 left" in orange with Buy enabled

  @CATALOG-UI-009
  Scenario: CATALOG-UI-009 - Four units left
    Given I browse as a Client
    When I open "/client/plants"
    Then the "Cedar" card shows "Only 4 left" in orange with Buy enabled

  @DETAILS-UI-002
  Scenario: DETAILS-UI-002 - Five units available
    Given I browse as a Guest
    When I open "/client/plants/10"
    Then the "Dill" details show "In Stock" in green with Buy enabled
    And the exact quantity is hidden on the details page

  @DETAILS-UI-003
  Scenario: DETAILS-UI-003 - Follow a plant name
    Given I browse as a Guest
    When I open "/client/plants"
    And I open the plant named "Cedar"
    Then the path is "/client/plants/11"
    And the details category path is "Indoor > Vines"

  @DETAILS-UI-004
  Scenario: DETAILS-UI-004 - Missing plant
    Given I browse as a Guest
    When I open "/client/plants/999999"
    Then the missing-plant message is "Plant not found"

  @CATALOG-UI-011
  Scenario: CATALOG-UI-011 - Refresh after stock changes
    Given I browse as a Guest
    When I open "/client/plants"
    Then the "Cedar" card shows "Only 4 left" in orange with Buy enabled
    When the fixture operator changes Cedar stock from four to five
    And I refresh the catalog
    Then the "Cedar" card shows "In Stock" in green with Buy enabled
    And the exact quantity is hidden on the "Cedar" card
