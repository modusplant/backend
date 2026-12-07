---
paths:
  - "src/main/java/kr/modusplant/domains/search/**"
---

# Search Domain Conventions

## 1. Package Structure

- `SearchPost` — aggregate root; a post as a search result
- `SearchPostTranslator` — builds a post's content-preview JSON with its thumbnail path
- `SearchPlantCache` — in-memory cache of the transliterated plant names that plant-name search uses

---

## 2. domain/ Patterns

**Value Object**:
- The null objects of the score VOs (`SearchKeywordSimilarity`, `SearchPostImportance`) return a fixed value outside
  the valid range from `getValue()` instead of `null`, because `getValue()` returns a primitive, and `isEmpty()` tells
  them apart:
  - `EmptySearchKeywordSimilarity`: `-1`, meaning the similarity is empty, unlike `0`, meaning not similar at all
  - `EmptySearchPostImportance`: `0`, outside the importance range 1–4
