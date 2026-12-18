# Account Credential Modification Policy

Policy that defines which accounts can change their email or password while logged in, and what is checked before the
change.

Applies to the email and password modification flows of `NormalIdentityController`
(`domains/account/normal/adapter/controller/NormalIdentityController`).

---

## 1. Modifiable Accounts

Only an account whose auth provider is `BASIC` can change its email or password. An account registered through a social
provider (`GOOGLE`, `KAKAO`) or linked to one (`BASIC_GOOGLE`, `BASIC_KAKAO`) cannot.

---

## 2. Checks

Checks run in this order, and a failed one rejects the change:
1. The account exists.
2. Its auth provider is `BASIC`.
3. The submitted current email or password matches the stored one. The password is compared with the stored hash.
