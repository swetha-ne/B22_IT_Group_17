@224007G @users @api @allure.label.owner:224007G
Feature: User management and client registration API

  Background:
    Given the user service is up

  @M5_API_01 @smoke
  Scenario: M5_API_01 Admin lists client users with default parameters
    Given a new client "list" with password "List@1234" exists
    When the admin lists users with default parameters
    Then the user service responds 200 with message "Users retrieved successfully"
    And the user list shows page 1 of size 10
    And every listed user has role "CLIENT"
    And the listed users are newest first with UTC dates

  @M5_API_02
  Scenario: M5_API_02 Admin lists only inactive clients
    Given a new client "inact" with password "Inact@123" exists
    And that client has been deactivated
    When the admin lists users with status "INACTIVE" and size 100
    Then the user service responds 200 with message "Users retrieved successfully"
    And every listed user has status "INACTIVE"
    And the list includes that client

  @M5_API_03 @smoke
  Scenario: M5_API_03 Guest cannot list users
    When a guest requests the user list
    Then the user service responds 401 with message "Authentication required"
    And the user response has no data

  @M5_API_04
  Scenario: M5_API_04 Client cannot list users
    When the default client requests the user list
    Then the user service responds 403 with message "You do not have permission to access this resource"
    And the user response has no data

  @M5_API_05
  Scenario: M5_API_05 Admin deactivates an active client
    Given a new client "deact" with password "Deact@123" exists
    When the admin sends deactivate for that client
    Then the user service responds 200 with message "User deactivated successfully."
    And the returned user status is "INACTIVE"
    And only one account matches "deact" and it is "INACTIVE"

  @M5_API_06
  Scenario: M5_API_06 Admin cannot deactivate an inactive client
    Given a new client "twice" with password "Twice@123" exists
    And that client has been deactivated
    When the admin sends deactivate for that client
    Then the user service responds 409 with message "User is already inactive"
    And that client is still listed as "INACTIVE"

  @M5_API_07
  Scenario: M5_API_07 Admin account cannot be deactivated
    When the admin sends deactivate for the admin account
    Then the user service responds 404 with message "User not found"
    And the admin can still list users

  @M5_API_08
  Scenario: M5_API_08 Admin activates an inactive client
    Given a new client "react" with password "React@123" exists
    And that client has been deactivated
    When the admin sends activate for that client
    Then the user service responds 200 with message "User activated successfully."
    And the returned user status is "ACTIVE"
    And only one account matches "react" and it is "ACTIVE"

  @M5_API_09
  Scenario: M5_API_09 Admin cannot activate an active client
    Given a new client "active" with password "Active@123" exists
    When the admin sends activate for that client
    Then the user service responds 409 with message "User is already active"

  @M5_API_10 @smoke @knownBug @KNOWN-API-REGISTRATION-LOGIN
  Scenario: M5_API_10 Guest registers with valid details
    When a guest registers with the data of "M5_API_10"
    Then the user service responds 201 with message "Registration successful. Please log in."
    And the new account is an active client
    And the registration response has no password or token
    When the new account logs in to the Client App
    Then the user service responds 200 with message "Login successful"

  @M5_API_11
  Scenario: M5_API_11 Registration with all fields empty
    Given the number of client accounts is noted
    When a guest registers with the data of "M5_API_11"
    Then the user service responds 400 with message "Validation failed"
    And the field errors are:
      | fullName | Full name is required |
      | email | Email is required |
      | username | Username is required |
      | password | Password is required |
      | confirmPassword | Please confirm your password |
    And the number of client accounts is unchanged

  @M5_API_12
  Scenario: M5_API_12 Registration above the maximum lengths
    Given the number of client accounts is noted
    When a guest registers with the data of "M5_API_12"
    Then the user service responds 400 with message "Validation failed"
    And the field errors are:
      | fullName | Full name must be between 2 and 50 characters |
      | username | Username must be between 4 and 20 characters |
      | password | Password must be between 8 and 20 characters |
    And the number of client accounts is unchanged

  @M5_API_13
  Scenario: M5_API_13 Registration with invalid formats
    Given the number of client accounts is noted
    When a guest registers with the data of "M5_API_13"
    Then the user service responds 400 with message "Validation failed"
    And the field errors are:
      | email | Please enter a valid email address |
      | username | Username can only contain letters, numbers and underscores |
      | password | Password must contain at least one uppercase letter, one lowercase letter and one number |
    And the number of client accounts is unchanged

  @M5_API_14
  Scenario: M5_API_14 Username and email are unique ignoring case
    Given a new client "dup" with password "Dup@1234" exists
    When a guest registers with the data of "M5_API_14"
    Then the user service responds 409 with message "Validation failed"
    And the field errors are:
      | username | Username is already taken |
      | email | Email is already registered |
    And only one account matches "dup" and it is "ACTIVE"

  @M5_API_15 @knownBug @KNOWN-API-REGISTRATION-LOGIN
  Scenario: M5_API_15 Extra role and status fields are ignored
    When a guest registers with the data of "M5_API_15"
    Then the user service responds 201 with message "Registration successful. Please log in."
    And the new account is an active client
    When the new account logs in to the Admin App
    Then the user service responds 403 with message "You are not authorized to access the Admin App."

  @M5_API_16
  Scenario: M5_API_16 Deactivated client details stay reserved
    Given a new client "resv" with password "Resv@1234" exists
    And that client has been deactivated
    When a guest registers with the data of "M5_API_16"
    Then the user service responds 409 with message "Validation failed"
    And the field errors are:
      | username | Username is already taken |
      | email | Email is already registered |
    And only one account matches "resv" and it is "INACTIVE"
