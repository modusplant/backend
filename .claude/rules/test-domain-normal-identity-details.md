---
paths:
  - "src/test/java/kr/modusplant/domains/account/normal/**"
---

# Normal Identity Domain Test Conventions

## 1. Exception Assertions

Exception assertions check `getErrorCode()` against `NormalIdentityErrorCode`, or against the enum of the failed check
when it belongs to another area: `KernelErrorCode` (email, nickname, password), `GeneralErrorCode` (auth provider,
current email), or `SecurityErrorCode` (current password, caller other than the requested member).

---

## 2. Repository Test Policy

- **jOOQ repository** (`framework/outbound/jooq/repository`): `unit-test (jOOQ MockConnection/MockDataProvider)`.
  Evidence: `framework/outbound/jooq/repository/NormalIdentityReadRepositoryJooqAdapterTest.java`

---

## 3. TestUtils

- **Shared constant paths:** `domains/account/identity/common/constant`, `domains/member/common/constant`,
  `domains/term/common/constant`
- **Group A (fields):** `domain/vo`, `usecase/request`
