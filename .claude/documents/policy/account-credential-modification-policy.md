# Account Credential Modification Policy

Policy that defines which accounts can change their email or password while logged in, and what is checked before the
change.

Applies to the change of an email or a password that a logged-in member requests.

---

## 1. Modifiable Accounts

- **Normal account**: Only an account registered with an email and a password, and linked to no social provider, can
  change its email or password.
- **Social account**: An account registered through a social provider (Google, Kakao) cannot change its email or
  password.
- **Linked account**: An account registered with an email and a password cannot change either while it is linked to a
  social provider.

---

## 2. Checks

- **Existing account**: A change is rejected when the account does not exist.
- **Current email**: An email change is rejected when the submitted current email differs from the stored one.
- **New email**: An email change is rejected when another account already holds the new email.
- **Current password**: A password change is rejected when the submitted current password does not match the stored
  hash.
