---
paths:
  - "src/test/java/kr/modusplant/infrastructure/prohibitedword/**"
---

# Prohibited Word Infra Test Conventions

## Parent Document

- `.claude/documents/term/text-normalization-term.md` — the view term (§1)

---

## 1. Pure Unit Test Path Exceptions

- `persistence/jpa/repository`: uses `@RepositoryOnlyContext`, necessary to verify DB interaction. Evidence:
  `AutoAbuseReportJpaStoreTest`.
- `listener`: uses `ApplicationContextRunner`, necessary to verify that the kill switch decides the registration of the
  listener. Evidence: `ProhibitedWordAutoAbuseReportEventListenerTest`.

---

## 2. Mocking Exceptions

`ProhibitedWordEngine` is created with a real `TextNormalizer` built from the `Normalizer2` instances of
`new Icu4jConfig()`, not a mock, because its matches are computed from the normalized views. `ProhibitedWordConfigTest`
mocks `JdbcTemplate` with rows of both tables and builds the engine with the same real `TextNormalizer`.

---

## 3. TestUtils

- **Shared constant paths:** `domains/member/common/constant`, `domains/post/common/constant`,
  `domains/comment/common/constant`
- **Group A (fields):** `model` (`ProhibitedWord`, `ProhibitedWordMatch`), `event`
- **Group B (methods):** `model` (`ProhibitedWordDetectionResult`), because each test sets its own detection time
- `ProhibitedWordHolderTestUtils` gives a test that needs real matching or detection a working `ProhibitedWordHolder`
  without a DB.
