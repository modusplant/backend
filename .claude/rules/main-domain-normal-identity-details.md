---
paths:
  - "src/main/java/kr/modusplant/domains/account/normal/**"
---

# Normal Identity Domain Conventions

## Parent Document

- `.claude/documents/policy/prohibited-word-filtering-policy.md` — the nickname checks of sign-up and their order (§3.3)

---

## 1. Package Structure

- `NormalIdentityCreateRepository`, `NormalIdentityReadRepository`, `NormalIdentityUpdateRepository` — repository ports
  split into create, read, and update, implemented with jOOQ for reads and JPA for writes

---

## 2. domain/ Patterns

**Value Object**:
- A VO with its own format rules rejects null/blank input and a mismatch with a `Regex` constant as separate failures
- Equality covers the identifying fields only

---

## 3. adapter/ Patterns

**Controller**:
- Email/password modification verifies, in order, that the account exists, (for email) that its provider is `BASIC`, and
  that the submitted current value matches the stored one (the password through `PasswordEncoder.matches`), before
  calling the update port

---

## 4. framework/ Patterns

**jOOQ Repository**:
- A lookup returns `null` when the row is absent

**JPA Repository Adapter**:
- Sign-up saves the member entity first, then the member-auth, member-term, and member-profile entities built from it
  through the JPA mappers; the raw password is encoded here and passed to the member-auth mapper
- Updates load the member and its member-auth entity, failing when either is absent, apply the entity's intent-named
  `update*` methods (encoding a new password first), then save
