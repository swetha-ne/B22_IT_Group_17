@224002L @task1 @catalog @api @allure.label.owner:224002L
Feature: Plant catalog, details and category API

  Scenario Outline: <id> - <role> lists plants with <query>
    Given the API caller is a <role>
    When I request "/api/client/public/plants" with query "<query>"
    Then the API returns 200, true and "Plants retrieved successfully"
    And the catalog contains "<plants>" in order
    And pagination is page <page>, size <size>, total <total>, pages <pages>

    @CATALOG-API-001
    Examples:
      | id | role | query | plants | page | size | total | pages |
      | CATALOG-API-001 | Guest |  | Aster,Basil,Cedar,Dill,Elm,Fig,Grape,Holly,Iris,Jade,Kale,Lime | 1 | 12 | 13 | 2 |

    @CATALOG-API-002
    Examples:
      | id | role | query | plants | page | size | total | pages |
      | CATALOG-API-002 | Guest | page=2 | Mint | 2 | 12 | 13 | 2 |

    @CATALOG-API-003 @smoke
    Examples:
      | id | role | query | plants | page | size | total | pages |
      | CATALOG-API-003 | Client | search=eDa | Cedar | 1 | 12 | 1 | 1 |

    @CATALOG-API-004
    Examples:
      | id | role | query | plants | page | size | total | pages |
      | CATALOG-API-004 | Guest | categoryId=2 | Aster,Cedar,Dill,Fig,Grape,Iris,Jade,Lime,Mint | 1 | 12 | 9 | 1 |

    @CATALOG-API-005
    Examples:
      | id | role | query | plants | page | size | total | pages |
      | CATALOG-API-005 | Guest | categoryId=4 | Cedar,Fig,Iris,Lime | 1 | 12 | 4 | 1 |

    @CATALOG-API-006
    Examples:
      | id | role | query | plants | page | size | total | pages |
      | CATALOG-API-006 | Client | sortBy=price&sortDir=desc&size=100 | Iris,Basil,Mint,Dill,Jade,Fig,Aster,Holly,Lime,Elm,Cedar,Grape,Kale | 1 | 100 | 13 | 1 |

  @CATALOG-API-007
  Scenario: CATALOG-API-007 - Reject a page size above 100
    Given the API caller is a Guest
    When I request "/api/client/public/plants" with query "size=101"
    Then the API returns 400, false and "Size must be between 1 and 100"

  @CATALOG-API-008
  Scenario: CATALOG-API-008 - Disclose exact quantities only for low stock
    Given the API caller is a Guest
    When I request "/api/client/public/plants" with query "size=13"
    Then the API returns 200, true and "Plants retrieved successfully"
    And every fixture plant has its specified public stock fields

  @DETAILS-API-001
  Scenario: DETAILS-API-001 - Show Cedar details at four units
    Given the API caller is a Client
    When I request "/api/client/public/plants/11" with query ""
    Then the API returns 200, true and "Plant retrieved successfully"
    And Cedar has the submitted identity, price, category and stock fields

  @DETAILS-API-002
  Scenario: DETAILS-API-002 - Unknown plant
    Given the API caller is a Guest
    When I request "/api/client/public/plants/999999" with query ""
    Then the API returns 404, false and "Plant not found"

  @CATEGORY-API-001
  Scenario: CATEGORY-API-001 - Public category hierarchy
    Given the API caller is a Guest
    When I request "/api/client/public/categories" with query ""
    Then the API returns 200, true and "Categories retrieved successfully"
    And the public hierarchy matches the fixture in order

  @CATEGORY-API-002
  Scenario: CATEGORY-API-002 - Main category options
    Given the API caller is a Admin
    When I request "/api/admin/categories/main" with query ""
    Then the API returns 200, true and "<nonempty>"
    And the main options have the submitted identities and parents

  @CATEGORY-API-004
  Scenario: CATEGORY-API-004 - Subcategory options
    Given the API caller is a Admin
    When I request "/api/admin/categories/sub" with query ""
    Then the API returns 200, true and "<nonempty>"
    And the sub options have the submitted identities and parents

  @CATEGORY-API-005
  Scenario: CATEGORY-API-005 - Guest requests admin main categories
    Given the API caller is a Guest
    When I request "/api/admin/categories/main" with query ""
    Then the API returns 401, false and "Authentication required"

  @CATEGORY-API-006
  Scenario: CATEGORY-API-006 - Client requests admin subcategories
    Given the API caller is a Client
    When I request "/api/admin/categories/sub" with query ""
    Then the API returns 403, false and "You do not have permission to access this resource"
