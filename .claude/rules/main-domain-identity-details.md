---
paths:
  - "src/main/java/kr/modusplant/domains/account/identity/**"
---

# Identity Domain Conventions

## 1. Package Structure

- `IdentityRepository` — repository port reading an account's authentication information
- `MemberAuthEntity` — JPA entity of the member-auth table, which the normal-identity and social-identity domains and
  the security infrastructure also use

---

## 2. usecase/ Patterns

**Repository Ports**:
- A read port returns `null` for an absent row, and the adapter Controller throws for it

---

## 3. framework/ Patterns

**JPA Entity**:
- The member-auth entity exposes conditional-GET helpers: an ETag source built from the UUID and the `@Version` number,
  and a last-modified timestamp truncated to seconds
