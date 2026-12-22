---
paths:
  - "src/main/resources/db/migration/**"
  - "src/main/java/db/migration/**"
  - "src/main/resources/application*.yml"
---

# DB Migration Conventions

## 1. Directory Structure & Version Sequencing

```
src/main/resources/db/migration/
├ schema/ # DDL only — table/column/constraint/index/function changes
└ data/seed/ # Small, static, handwritten statements that insert, correct, or replace seed data

src/main/java/db/migration/
└ data/reference/ # Programmatic or bulk data work that plain SQL can't express cleanly
  # (e.g. parsing an external file and batch-inserting derived rows)
```

`schema/`, `data/seed/`, and `data/reference/` (Java) all draw from **one unified version sequence** — Flyway orders
every migration across all three locations as a single timeline, not per-folder sequences.

A `data/seed` migration empties a table with `TRUNCATE` only when application code never writes the table, because
`TRUNCATE` also removes the rows that the application wrote, and only when no other table stores the table's
identifiers, because `RESTART IDENTITY` reassigns them.

---

## 2. Migration File Naming Convention

Pattern: `V<major>.<minor>.<patch>__Description_With_Underscores.sql`

- Version is a 3-part dotted, semver-style number — never timestamp-based.
- Double underscore (`__`) separates the version from the description.
- The description is `Capitalized_Snake_Case`, starting with a verb that names the migration's action (e.g. `Create`,
  `Alter`, `Insert`).
- Example: `V0.12.0__Create_site_member_withdraw_table.sql`

**Version number** — the part to increase is decided by the kind of change the migration makes:

| Part | Meaning | Changes |
|---|---|---|
| Major (breaking change) | A structural change that goes beyond the entity level and is incompatible with existing code | Dropping a table or column, altering a column, adding a `NOT NULL` column to an existing table, renaming |
| Minor (feature) | A structural change that is handled simply at the entity level and is otherwise compatible with existing code | Creating a table, adding a nullable column to an existing table, adding a missing constraint (e.g. `UNIQUE`) |
| Patch (maintenance) | A performance improvement, constraint change, or data correction without a structural change | Adding or dropping an index or view, changing a constraint, adding seed data |

**Baseline exception**: `B0.0.0__Create_initial_table.sql` uses Flyway's `B` (baseline) prefix instead of `V`.

---

## 3. Java Migration Conventions

- Each class extends `org.flywaydb.core.api.migration.BaseJavaMigration` and overrides `migrate(Context context)`.
- The filename uses underscores in place of dots (`V5_0_1__Insert_plant_table_default_data.java`).

---

## 4. Foreign Keys

A table declares no foreign key, because the flow that deletes a row deletes its related rows explicitly. The only
exception is `plant_info_photo.plant_info_id`, which references `plant_info` with `ON DELETE CASCADE`: when a
`plant_info` row is deleted, the database also deletes the `plant_info_photo` rows that reference it.

---

## 5. Build & Runtime Execution Surfaces

Flyway runs in two places with deliberately different scopes:

**Gradle plugin** (`build.gradle`, `flyway {}` block) — prepares a live schema for jOOQ codegen at build time:
- `locations = ['classpath:db/migration/data/seed', 'classpath:db/migration/schema']` — **SQL-only**, excludes the Java
  migration classes

**Spring Boot runtime** (`application.yml`, `spring.flyway`) — the actual source of truth, applied at application
startup in every environment:
- `locations: [classpath:db/migration]` — the **whole tree**, SQL and Java together; this is what actually executes Java
  migrations

Gradle task chain: `flywayMigrate` depends on `processResources`; `jooqCodegen` depends on `flywayMigrate`;
`compileJava` and `compileTestJava` depend on `jooqCodegen`.

---

## 6. Environment & Credentials Configuration

Gradle/Flyway/jOOQ build-time credentials are supplied via `JDBC_CONNECTION_URL`, `JDBC_USERNAME`, `JDBC_PASSWORD`
(environment variables) or `jdbcConnectionUrl`, `jdbcUsername`, `jdbcPassword` (Gradle properties).

These are distinct from Spring's runtime datasource variables — `DB_CONNECTION_URL`, `DB_USERNAME`, `DB_PASSWORD`
(`application.yml`'s `spring.datasource` block).