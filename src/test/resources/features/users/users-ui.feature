@224007G @users @ui
Feature: User management and client registration pages

  Background:
    Given the user service is up

  @M5_UI_01
  Scenario: M5_UI_01 Admin sees only client accounts, newest first
    Given at least 11 client accounts exist
    And I browse as an Admin
    When the admin opens the Users page
    Then the users table has the columns:
      | Username |
      | Full Name |
      | Email |
      | Registered Date |
      | Status |
      | Action |
    And the first users page has 10 rows and a matching summary
    And the users table is sorted by newest registration
    And every client is listed once and "admin" is not listed

  @M5_UI_02
  Scenario: M5_UI_02 Admin searches by part of a username or email in any letter case
    Given a new client "nimal" with password "Nimal@123" exists
    And I browse as an Admin
    When the admin opens the Users page
    Then the user search hint is "Username or email"
    When the admin searches the users for "MAL_{id}"
    Then only "nimal_{id}" is listed in the users table
    When the admin searches the users for "QATRAINING" with Enter
    Then "user" is listed in the users table but "admin" is not

  @M5_UI_03
  Scenario: M5_UI_03 Admin filters users by status
    Given a new client "filter" with password "Filter@123" exists
    And that client has been deactivated
    And a new client "active" with password "Active@123" exists
    And I browse as an Admin
    When the admin opens the Users page
    Then the user status filter shows "All"
    And the users table shows both Active and Inactive users
    When the admin filters the users by "Inactive"
    Then the users table shows only "Inactive" users
    When the admin filters the users by "Active"
    Then the users table shows only "Active" users
    When the admin filters the users by "All"
    Then the users table shows both Active and Inactive users

  @M5_UI_04 @smoke
  Scenario: M5_UI_04 Admin deactivates a client after confirming
    Given a new client "deact" with password "Deact@123" exists
    And I browse as an Admin
    When the admin opens the Users page
    And the admin searches the users for that client
    And the admin clicks Deactivate for the listed client
    Then the deactivation dialog asks about that client
    When the admin confirms the deactivation
    Then the Users page shows the message "User deactivated successfully."
    And the listed client is "Inactive" in grey with the action "Activate"

  @M5_UI_05
  Scenario: M5_UI_05 Admin activates a client without a confirmation
    Given a new client "act" with password "Activ@123" exists
    And that client has been deactivated
    And I browse as an Admin
    When the admin opens the Users page
    And the admin filters the users by "Inactive"
    And the admin searches the users for that client
    And the admin clicks Activate for the listed client
    Then the Users page shows the message "User activated successfully."
    And no confirmation dialog is shown
    When the admin filters the users by "All"
    Then the listed client is "Active" in green with the action "Deactivate"

  @M5_UI_06 @smoke
  Scenario: M5_UI_06 Guest cannot open the Users page
    When a visitor opens the address "/admin/users"
    Then the browser goes to "/admin/login"
    And no users table is shown

  @M5_UI_07
  Scenario: M5_UI_07 Deactivation ends the client session
    Given a new client "sess" with password "Sess@1234" has registered on the Registration page
    When that client logs in to the Client App page
    Then the Client App header shows that client
    When a second browser tab is opened for the admin
    And I browse as an Admin
    And the admin opens the Users page
    And the admin searches the users for that client
    And the admin clicks Deactivate for the listed client
    And the admin confirms the deactivation
    Then the Users page shows the message "User deactivated successfully."
    When the client goes back to the first tab and opens My Purchases
    Then the Client login page shows "Your account is inactive. Please contact support."
    When a visitor opens the address "/client/plants"
    Then the browser goes to "/client/plants"
    And the Client App header shows Login and Register links

  @M5_UI_08
  Scenario: M5_UI_08 Inactive client cannot log in
    Given a new client "inact" with password "Inact@123" has registered on the Registration page
    And that client has been deactivated
    When that client logs in to the Client App page
    Then the Client login page shows "Your account is inactive. Please contact support."
    When that client logs in to the Client App page with password "Wrong@123"
    Then the Client login page shows "Invalid username or password."

  @M5_UI_09
  Scenario: M5_UI_09 Reactivated client logs in and sees earlier purchases
    Given a new client "react" with password "React@123" has registered on the Registration page
    And that client has bought a plant
    And that client has been deactivated
    And I browse as an Admin
    When the admin opens the Users page
    And the admin filters the users by "Inactive"
    And the admin searches the users for that client
    And the admin clicks Activate for the listed client
    Then the Users page shows the message "User activated successfully."
    When that client logs in to the Client App page
    Then the Client App header shows that client
    And the browser goes to "/client/plants"
    When the client opens My Purchases
    Then the earlier purchase is listed for the client

  @M5_UI_10 @smoke
  Scenario: M5_UI_10 Guest registers and appears in the Users page
    Given a guest is on the Registration page
    Then the Registration page has its title, masked passwords and login link
    When the guest submits the registration form with the data of "M5_UI_10"
    Then the Client login page shows "Registration successful. Please log in."
    And the Client App header shows Login and Register links
    When a second browser tab is opened for the admin
    And I browse as an Admin
    And the admin opens the Users page
    And the admin searches the users for "nimal_{id}"
    Then only "nimal_{id}" is listed in the users table
    And the listed user matches the data of "M5_UI_10" and registered today

  @M5_UI_11
  Scenario: M5_UI_11 Required messages for an empty registration form
    Given a guest is on the Registration page
    And the number of client accounts is noted
    Then all five registration fields are marked as mandatory
    When the guest submits the registration form with the data of "M5_UI_11"
    Then the registration form shows only these errors in red:
      | fullName | Full name is required |
      | email | Email is required |
      | username | Username is required |
      | password | Password is required |
      | confirmPassword | Please confirm your password |
    And the number of client accounts is unchanged

  @M5_UI_12
  Scenario: M5_UI_12 Length messages below the minimum
    Given a guest is on the Registration page
    And the number of client accounts is noted
    When the guest submits the registration form with the data of "M5_UI_12"
    Then the registration form shows only these errors in red:
      | fullName | Full name must be between 2 and 50 characters |
      | username | Username must be between 4 and 20 characters |
      | password | Password must be between 8 and 20 characters |
    And the number of client accounts is unchanged

  @M5_UI_13
  Scenario: M5_UI_13 Format messages for email, username and password
    Given a guest is on the Registration page
    And the number of client accounts is noted
    When the guest submits the registration form with the data of "M5_UI_13"
    Then the registration form shows only these errors in red:
      | email | Please enter a valid email address |
      | username | Username can only contain letters, numbers and underscores |
      | password | Password must contain at least one uppercase letter, one lowercase letter and one number |
    And the number of client accounts is unchanged

  @M5_UI_14
  Scenario: M5_UI_14 Message when the passwords do not match
    Given a guest is on the Registration page
    And the number of client accounts is noted
    When the guest submits the registration form with the data of "M5_UI_14"
    Then the registration form shows only these errors in red:
      | confirmPassword | Passwords do not match |
    And the number of client accounts is unchanged

  @M5_UI_15
  Scenario: M5_UI_15 Existing usernames and emails are rejected in any letter case
    Given a new client "dup" with password "Dup@1234" exists
    And a guest is on the Registration page
    And the number of client accounts is noted
    When the guest submits the registration form with the data of "M5_UI_15"
    Then the registration form shows only these errors in red:
      | username | Username is already taken |
      | email | Email is already registered |
    When the guest submits the registration form with the data of "M5_UI_15_ADMIN"
    Then the registration form shows only these errors in red:
      | username | Username is already taken |
      | email | Email is already registered |
    And the number of client accounts is unchanged

  @M5_UI_16
  Scenario: M5_UI_16 Logged-in client cannot open the Registration page
    Given I browse as a Client
    Then the browser goes to "/client/plants"
    And the Client App header shows the default client
    When a visitor opens the address "/client/register"
    Then the browser goes to "/client/plants"
    And the registration form is not shown
