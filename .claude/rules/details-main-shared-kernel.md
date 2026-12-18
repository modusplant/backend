---
paths:
  - "src/main/java/kr/modusplant/shared/kernel/**"
---

# Main Shared Kernel Details

## Parent Document

- `.claude/documents/policy/prohibited-word-filtering-policy.md`

---

## 1. Package Structure

- `Email`, `Nickname`, `Password` — kernel value objects shared across domains
- `ProhibitedWordInspector` — the prohibited word check that `NicknameValidator` runs
- `NicknameValidator` — rejects a nickname containing a prohibited word
