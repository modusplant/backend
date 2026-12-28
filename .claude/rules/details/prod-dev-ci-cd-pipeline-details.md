---
paths:
  - ".github/workflows/modusplant-backend-ci-cd.yml"
---

# Prod / Dev CI/CD Pipeline Details

## 1. Concurrency

- Branch runs and tag runs form two groups that run independently.
- In each group, GitHub keeps only the newest waiting run and cancels the older waiting ones, although
  `cancel-in-progress` is `false`.

---

## 2. Image Build

The image build applies the Flyway migrations to the dev DB and generates the jOOQ classes from it, even when the
workflow run deploys to prod.
