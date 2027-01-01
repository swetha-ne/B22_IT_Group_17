@224168A @sales @api @allure.label.owner:224168A
Feature: Sales Management API
  The Admin sells plants and deletes sales through the API, and the stock always follows (SRS 6.5).

  Background:
    Given the Admin is logged in to the Sales API

  @TC-SALES-API-01 @smoke
  Scenario: Selling a plant reduces its stock
    Given a plant priced 12.50 with 10 in stock
    When the Admin sells 3 of the plant
    Then the sale is accepted with a total price of 37.50
    And the plant has 7 left in stock

  Scenario Outline: A sale is refused when the quantity is <reason>
    Given a plant priced <price> with <stock> in stock
    When the Admin sells <quantity> of the plant
    Then the request is refused with status 400 and message "Validation failed"
    And the "quantity" field error is "<error>"
    And the plant has <stock> left in stock
    And no sale is recorded for the plant

    @TC-SALES-API-02
    Examples:
      | reason               | price | stock | quantity | error                           |
      | more than the stock  | 8.00  | 3     | 4        | Only 3 items available in stock |

    @TC-SALES-API-05 @TC-SALES-API-05-1
    Examples:
      | reason | price | stock | quantity | error                           |
      | zero   | 12.50 | 10    | 0        | Quantity must be greater than 0 |

  @TC-SALES-API-03
  Scenario: A plant that is out of stock cannot be sold
    Given a plant priced 5.00 with 0 in stock
    When the Admin sells 1 of the plant
    Then the request is refused with status 409 and message "This plant is out of stock"
    And the plant has 0 left in stock

  @TC-SALES-API-04
  Scenario: Selling the whole stock takes the plant off the in-stock list
    Given a plant priced 8.00 with 3 in stock
    When the Admin sells 3 of the plant
    Then the sale is accepted with a total price of 24.00
    And the plant has 0 left in stock
    And the plant is not on the in-stock list

  @TC-SALES-API-05 @TC-SALES-API-05-2
  Scenario: A sale without a plant and quantity is refused
    When the Admin sells without giving a plant or a quantity
    Then the request is refused with status 400 and message "Validation failed"
    And the "plantId" field error is "Plant is required"
    And the "quantity" field error is "Quantity is required"

  @TC-SALES-API-06 @TC-SALES-API-06-1
  Scenario: A plant that does not exist cannot be sold
    Given a plant that does not exist
    When the Admin sells 1 of the plant
    Then the request is refused with status 400 and message "Validation failed"
    And the "plantId" field error is "Plant not found"

  @TC-SALES-API-06 @TC-SALES-API-06-2
  Scenario: A sale that does not exist cannot be deleted
    Given a sale that does not exist
    When the Admin deletes the sale
    Then the request is refused with status 404 and message "Sale not found"

  @TC-SALES-API-07 @smoke
  Scenario: Deleting a sale returns its quantity to stock
    Given a plant priced 12.50 with 10 in stock
    And the Admin sells 4 of the plant
    When the Admin deletes the sale
    Then the sale is deleted
    And the plant has 10 left in stock
    And no sale is recorded for the plant

  @TC-SALES-API-08 @TC-SALES-API-08-1
  Scenario: Deleting a client's purchase removes it from the client's purchases
    Given a plant priced 12.50 with 10 in stock
    And the Client buys 2 of the plant
    When the Admin deletes the sale
    Then the sale is deleted
    And no sale is recorded for the plant
    And the purchase is no longer in the Client's purchases

  # Known defect: buying does not reduce the stock, so the delete leaves too many.
  @TC-SALES-API-08 @TC-SALES-API-08-2 @BUG-021 @knownBug
  Scenario: Deleting a client's purchase returns its quantity to stock
    Given a plant priced 12.50 with 10 in stock
    And the Client buys 2 of the plant
    When the Admin deletes the sale
    Then the plant has 10 left in stock

  Scenario Outline: A <role> cannot list the sales
    When the <role> lists the sales
    Then the request is refused with status <status> and message "<message>"

    @TC-SALES-API-13 @TC-SALES-API-13-1
    Examples:
      | role   | status | message                                            |
      | Guest  | 401    | Authentication required                            |

    @TC-SALES-API-13 @TC-SALES-API-13-2
    Examples:
      | role   | status | message                                            |
      | Client | 403    | You do not have permission to access this resource |

  @TC-SALES-API-13 @TC-SALES-API-13-3
  Scenario: An invalid token cannot list the sales
    When someone with an invalid token lists the sales
    Then the request is refused with status 401 and message "Invalid or expired token"

  @TC-SALES-API-13 @TC-SALES-API-13-4
  Scenario: A Client cannot sell a plant as the Admin
    Given a plant priced 10.00 with 10 in stock
    When the Client sells 1 of the plant
    Then the request is refused with status 403 and message "You do not have permission to access this resource"
    And the plant has 10 left in stock
    And no sale is recorded for the plant

  @TC-SALES-API-13 @TC-SALES-API-13-5
  Scenario: A Client cannot delete a sale
    Given a plant priced 10.00 with 10 in stock
    And the Admin sells 1 of the plant
    When the Client deletes the sale
    Then the request is refused with status 403 and message "You do not have permission to access this resource"
    And the sale is still recorded
