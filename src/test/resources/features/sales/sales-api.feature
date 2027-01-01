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

  Scenario Outline: A plant cannot be sold when <reason>
    Given a plant priced <price> with <stock> in stock
    When the Admin sells <quantity> of the plant
    Then the API answers with these errors:
      | status   | message   | quantity error |
      | <status> | <message> | <error>        |
    And the plant has <stock> left in stock
    And no sale is recorded for the plant

    @TC-SALES-API-02
    Examples:
      | reason                          | price | stock | quantity | status | message           | error                           |
      | the quantity is above the stock | 8.00  | 3     | 4        | 400    | Validation failed | Only 3 items available in stock |

    @TC-SALES-API-03
    Examples:
      | reason             | price | stock | quantity | status | message                    | error |
      | it is out of stock | 5.00  | 0     | 1        | 409    | This plant is out of stock |       |

  @TC-SALES-API-04
  Scenario: Selling the whole stock takes the plant off the in-stock list
    Given a plant priced 8.00 with 3 in stock
    When the Admin sells 3 of the plant
    Then the sale is accepted with a total price of 24.00
    And the plant has 0 left in stock
    And the plant is not on the in-stock list

  @TC-SALES-API-05
  Scenario: A sale with a zero quantity or without details is refused
    Given a plant priced 12.50 with 10 in stock
    When the Admin sells 0 of the plant
    And the Admin sells without giving a plant or a quantity
    Then the API answers with these errors:
      | status | message           | plantId error     | quantity error                  |
      | 400    | Validation failed |                   | Quantity must be greater than 0 |
      | 400    | Validation failed | Plant is required | Quantity is required            |
    And the plant has 10 left in stock
    And no sale is recorded for the plant

  @TC-SALES-API-06
  Scenario: A missing plant cannot be sold and a missing sale cannot be deleted
    Given a plant that does not exist
    And a sale that does not exist
    When the Admin sells 1 of the plant
    And the Admin deletes the sale
    Then the API answers with these errors:
      | status | message           | plantId error   |
      | 400    | Validation failed | Plant not found |
      | 404    | Sale not found    |                 |

  @TC-SALES-API-07 @smoke
  Scenario: Deleting a sale returns its quantity to stock
    Given a plant priced 12.50 with 10 in stock
    And the Admin sells 4 of the plant
    When the Admin deletes the sale
    Then the sale is deleted
    And the plant has 10 left in stock
    And no sale is recorded for the plant

  # Known defect: buying does not reduce the stock, so the delete leaves too many.
  @TC-SALES-API-08 @BUG-021 @knownBug
  Scenario: Deleting a client's purchase removes it and returns its quantity to stock
    Given a plant priced 12.50 with 10 in stock
    And the Client buys 2 of the plant
    When the Admin deletes the sale
    Then the sale is deleted
    And no sale is recorded for the plant
    And the purchase is no longer in the Client's purchases
    And the plant has 10 left in stock

  @TC-SALES-API-13
  Scenario: Only an Admin can list, create and delete sales
    Given a plant priced 10.00 with 11 in stock
    And the Admin sells 1 of the plant
    When the Guest lists the sales
    And someone with an invalid token lists the sales
    And the Client lists the sales
    And the Client sells 1 of the plant
    And the Client deletes the sale
    Then the API answers with these errors:
      | status | message                                            |
      | 401    | Authentication required                            |
      | 401    | Invalid or expired token                           |
      | 403    | You do not have permission to access this resource |
      | 403    | You do not have permission to access this resource |
      | 403    | You do not have permission to access this resource |
    And the plant has 10 left in stock
    And the Admin's sale is still the only sale of the plant
