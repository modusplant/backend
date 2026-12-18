---
paths:
  - "src/main/resources/csv/**"
  - "src/main/java/db/migration/data/reference/V5_0_1__Insert_plant_table_default_data.java"
  - "src/main/java/db/migration/data/reference/V5_2_1__Insert_plant_variety_table_default_data.java"
  - "src/main/resources/db/migration/schema/V0.17.0__Create_plant_table.sql"
  - "src/main/resources/db/migration/schema/V4.0.0__Alter_kor_name_to_korean_name.sql"
  - "src/main/resources/db/migration/schema/V5.0.0__Recreate_plant_table.sql"
  - "src/main/resources/db/migration/schema/V5.0.2__Create_index_on_plant_korean_name.sql"
  - "src/main/resources/db/migration/schema/V5.0.3__Alter_add_created_at_and_updated_at_to_plant.sql"
  - "src/main/resources/db/migration/schema/V5.2.0__Create_plant_variety_table.sql"
  - "src/main/resources/db/migration/schema/V5.2.2__Alter_add_created_at_and_updated_at_to_plant_variety.sql"
  - "src/main/resources/db/migration/schema/V7.1.0__Create_plant_variety_category_tables.sql"
  - "src/main/resources/db/migration/schema/V7.2.0__Create_plant_variety_addition_table.sql"
  - "src/main/resources/db/migration/data/seed/V7.1.1__Refine_plant_name.sql"
  - "src/main/resources/db/migration/data/seed/V7.1.2__Correct_mismatched_plant_name.sql"
  - "src/main/resources/db/migration/data/seed/V7.1.3__Unify_plant_name_spelling.sql"
  - "src/main/resources/db/migration/data/seed/V7.1.4__Delete_duplicate_plant.sql"
  - "src/main/resources/db/migration/data/seed/V7.2.1__Insert_plant_variety_addition.sql"
  - "src/main/resources/db/migration/data/seed/V7.3.1__Correct_plant_variety_addition_code.sql"
  - "src/main/java/kr/modusplant/infrastructure/config/CacheConfig.java"
---

# Plant Dictionary Data Conventions

Applies to the plant-name dictionary: the `plant`, `plant_variety`, `plant_variety_addition`,
`plant_variety_middle_category`, and `plant_variety_major_category` tables, and every Flyway migration that writes to
them.

---

## 1. Plant Names

A plant name is a value of `plant.korean_name`, `plant_variety.variety_name`, or `plant_variety_addition.variety_name`.

- None of these is a plant name:
  - a catch-all (e.g. `기타…`, `…혼합…`) or a trade name covering several genera (e.g. `라왕류`);
  - a non-plant (e.g. feed, `캔들…`, `…부작…`) or processed goods (e.g. dried goods, sap, seeds, timber trade names);
  - a misspelling, a fragment of a name, or a name that cannot be matched to a plant;
  - a value with no Hangul, or a single syllable that is not itself the name of a plant.
- A name contains no quotes, `®`, `?`, HTML entities, surrounding whitespace, or source markers (e.g. `(중)`, `(북)`).
- Parentheses appear in `plant.korean_name` only to tell same-named plants apart (e.g. `밤(미국계)`), and never in a
  variety name.
- One row holds one name; several names of one plant take one row each.
- A `plant.korean_name` matches the scientific name of its row. Move a mismatched name to its matching scientific name,
  or delete the row when no single matching scientific name exists.
- Transliterated names in `plant` and `plant_variety` use one spelling, chosen in this order:
  1. the 표준국어대사전 headword;
  2. the spelling in the genus Korean name;
  3. the spelling used most across the records.
- When unification replaces the most-used spelling, add a `plant` row with that spelling so it stays searchable.
- No two `plant` rows are identical in every column except `id` and the timestamps; keep the smallest `id`.

---

## 2. Codes and Categories

| Code | Shape |
|---|---|
| major category | two digits |
| middle category | four characters, within the code band of its major category (e.g. `10xx`) |
| variety | middle category code + two alphanumeric characters (e.g. `060401`, `0604D9`) |
| manually added major category | `A` + two digits (e.g. `A00`) |
| manually added middle category | `A` + four characters shaped as a middle category code (e.g. `A0000`) |
| manually added variety | under an original middle category: `A` + middle category code + two-digit serial; under a manually added one: its code (already prefixed with `A`) + two-digit serial |

- `plant_variety` and `plant_variety_addition` keep the same schema. They reference categories by code without
  foreign-key constraints, so a migration must itself ensure that the codes it writes exist.
- One middle category code stands for one middle category name, and the reverse. The catch-all `기타` is named
  `기타(<major category name>)`.
- Add a middle category only when no existing name matches exactly:
  - Name: the genus Korean name in 국가표준식물목록 (https://www.nature.go.kr/kpni) without `속`.
  - Code: `A` + the next number its major category's band does not yet use, among both original and added codes.
- A new variety's serial follows the largest serial already used in its middle category.
- A new category's `order` follows the current maximum in its table.

---

## 3. Adding and Correcting Data

- Write every change as a new migration under `src/main/resources/db/migration/data/seed/`; never edit an applied
  migration or the CSVs under `src/main/resources/csv/` to change data.
- Add a new plant name to `plant_variety_addition`, only when it duplicates no plant name in the three tables; filter
  duplicates in the `INSERT` itself. Only splitting a row or keeping a replaced spelling (§1) adds rows to `plant`,
  whose `id` follows the current maximum.
- Resolve a variety's middle and major categories by name, and check that every name matches: one matching no category
  drops the row without an error.
- Correct an existing row in a migration that:
  - targets rows by name, adding the scientific name for `plant`;
  - sets `updated_at`;
  - states each correction's reason in a Korean comment.
- Seed SQL must also succeed when the plant tables are empty, because the Gradle Flyway run executes it without the
  Java migrations that load the CSVs.
- Add the exact path of every new migration or source file that touches these tables to this document's `paths`
  frontmatter, which lists files individually because other data shares their directories.

---

## 4. Plant Name Cache

- New names reach search only after the application restarts and reloads the cache built by `CacheConfig`.
- The whole distinct name list is one cache entry weighted by its size, so raise the cache's `maximumWeight` whenever
  the distinct name count grows toward it.
