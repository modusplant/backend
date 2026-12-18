---
paths:
  - "src/test/java/kr/modusplant/domains/account/identity/**"
---

# Identity Domain Test Conventions

## 1. Exception Assertions

Exception assertions check `getErrorCode()` against `AccountErrorCode`, or against `SecurityErrorCode` when the
caller is not the requested member.

---

## 2. Pure Unit Test Path Exceptions

- `framework/outbound/jpa/repository`: uses `@RepositoryOnlyContext` to verify DB interaction.

---

## 3. Repository Test Policy

- **jOOQ repository** (`framework/outbound/jooq/repository`): `unit-test (jOOQ MockConnection/MockDataProvider)`.
  Evidence: `framework/outbound/jooq/repository/IdentityRepositoryJooqAdapterTest.java`

---

## 4. TestUtils

- **Shared constant paths:** `domains/account/identity/common/constant`, `domains/member/common/constant`
- **Group A (fields):** `usecase/response`
- **Group B (methods):** `framework/outbound/jpa/entity`
