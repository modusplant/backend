---
paths:
  - "src/main/java/kr/modusplant/infrastructure/jwt/**"
---

# Main Infra JWT Details

## Parent Document

- `.claude/documents/term/data-member-term.md`

---

## 1. Token Pair Reissue

`TokenService` checks the member state before it looks up the stored refresh token and the member auth information. A
withdrawal deletes both, so an earlier lookup would report a missing token instead of the withdrawal.
