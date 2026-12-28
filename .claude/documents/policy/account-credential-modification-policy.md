# Account Credential Modification Policy

Policy that defines which accounts can change their email or password while logged in, and how the account and its
current email or password are checked before the change.

Applies to the change of an email or a password that a logged-in member requests.

---

## 1. Modifiable Accounts

| Account | Change of its email or password |
|---|---|
| Registered with an email and a password, and linked to no social provider | Allowed |
| Registered with an email and a password, while linked to a social provider | Not allowed |
| Registered through a social provider (Google, Kakao) | Not allowed |

---

## 2. Checks

- **Existing account**: A change is rejected when the account does not exist.
- **Current email**: An email change is rejected when the submitted current email differs from the stored one.
- **Current password**: A password change is rejected when the submitted current password does not match the stored
  hash.
