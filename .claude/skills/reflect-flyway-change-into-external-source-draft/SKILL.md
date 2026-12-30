---
name: reflect-flyway-change-into-external-source-draft
description: Derives the Confluence `테이블 정의서` edits that unpushed Flyway migration, JPA entity, and enum changes require, for the `reflect-flyway-change-into-external-source` skill to apply.
user-invocable: false
allowed-tools: Bash(python3 .claude/skills/reflect-flyway-change-into-external-source/scripts/list_target_sources.py) Bash(python3 .claude/skills/reflect-flyway-change-into-external-source/scripts/lookup_glossary_label.py*) Bash(python3 .claude/skills/reflect-flyway-change-into-external-source/scripts/draft_glossary_label.py*) Bash(rm -f .claude/temp/reflect-flyway-change-into-external-source__*) Edit(/.claude/temp/reflect-flyway-change-into-external-source__*.edits.json) Edit(/.claude/temp/reflect-flyway-change-into-external-source__handoff.md) Edit(/.claude/temp/reflect-flyway-change-into-external-source-draft-prompt-to-*.md) Bash(rm .claude/temp/reflect-flyway-change-into-external-source-draft-prompt-to-*.md)
disallowed-tools: Edit(/.claude/skills/reflect-flyway-change-into-external-source-draft/SKILL.md) Edit(/.claude/skills/reflect-flyway-change-into-external-source-draft/prompt-template.md) Edit(/src/**) Read(/.claude/skills/reflect-flyway-change-into-external-source/glossary/**) Edit(/.claude/skills/reflect-flyway-change-into-external-source/glossary/**)
background: false
context: fork
---

# Preconditions

- This skill only reads Flyway migrations, JPA entity classes, their referenced constant classes, enum classes, and git
  metadata, plus:
  - the code that uses a table's entity (controllers and repositories), only to choose the page for a table absent from
    the Table Index;
  - the code that initializes a table's record values, only to judge a removed default;
  - the code that reads or writes a column, the policy documents under `.claude/documents/policy/`, and the term
    documents under `.claude/documents/term/`, only to find the columns that store an enum's constants, to describe a
    column, or to decide a Korean label.

  It only writes the run files and its own prompt files under `.claude/temp/`, and reads the Confluence pages listed in
  `confluence-structure.md` through the `atlassian-mcp-connector` subagent only; never call an Atlassian MCP tool
  directly, and never change Confluence.
- @.claude/skills/reflect-flyway-change-into-external-source/run-file-format.md defines the run files: the page files
  and the handoff file.
- @.claude/skills/reflect-flyway-change-into-external-source/confluence-structure.md is the canonical page locator,
  section skeleton, and placement rule set.
- @.claude/skills/reflect-flyway-change-into-external-source/naming-convention.md is the canonical rendering rule set
  and the usage reference of the `scripts/*_glossary_label.py` scripts, the only access path to the Korean-label
  glossary under `glossary/`.

# User Decisions

The user's answers to an earlier run's `DECISION NEEDED` questions, each applied in the step it concerns; empty when
there are none:

$ARGUMENTS

# Target Sources

- Every Flyway migration, JPA entity class, and enum class not yet pushed to the remote, as printed by
  `python3 .claude/skills/reflect-flyway-change-into-external-source/scripts/list_target_sources.py`,
  whose docstring defines the output. If it prints `ERROR`, terminate with `DRAFT FAILED`, stating the cause.
- There is no Affected cascade.
- `<migration-directories>`, for the lookups below: `src/main/resources/db/migration/` and
  `src/main/java/db/migration/`.

# Change Derivation

Derive only the changes each Target Source itself requires, and reflect them as they are. The Defaults Section documents
the value a column receives on insert, not where it is set, so:

- A current value with the same meaning as the derived one counts as already reflected (e.g. `0` for `0L`).
- A removed default (`DROP DEFAULT` or a removed entity default) keeps its row while the code that initializes the
  table's record values still assigns that value (e.g. `LocalDateTime.now()` for `현재 시각`).

Read other migrations only to resolve a dropped constraint or index (below) and in Workflow step 5's diagnosis, never to
reconstruct a table's state. Render every value per `naming-convention.md`'s Rendering Rules.

## Migration Changes

- Read the migration's DDL as it currently is (for a `.java` migration, from its SQL string literals). DML (`INSERT`,
  `UPDATE`, `DELETE`, `SELECT`) requires no change, except that a changed row of `common_code` changes the allowed
  values of the column that stores the codes of its group (see Detail Changes).
- Collapse the file's statements into their net result per table (e.g. a column added and then renamed in the same file
  is one added row under its final name).
- Process multiple migrations in Flyway version order (`V<major>.<minor>.<patch>` and `V<major>_<minor>_<patch>`
  compared numerically per segment), each against the result of the earlier ones.
- Statements map to changes of the Main Column Table (`한글명 | 영문명 | 타입 | null 허용 | 제약 조건 | 도메인`) and the Defaults Section
  (`## 디폴트 처리되는 컬럼`, `컬럼명 | 디폴트 값`):
  - `CREATE TABLE` → a new section with a row per column in declared order (type, nullability); its inline or
    table-level `PRIMARY KEY` / `UNIQUE` / `REFERENCES` clauses as each named column's `제약 조건`, and its `DEFAULT`
    clauses as Defaults Section rows.
  - `DROP TABLE` → remove the whole section; `RENAME TO` → rename the table in its heading.
  - `ADD COLUMN` → append a row, in statement order, with its constraint clause as `제약 조건` and its `DEFAULT` as a
    Defaults Section row; `DROP COLUMN` → remove its rows; `RENAME COLUMN` → rename it in place.
  - `ALTER COLUMN ... TYPE` / `SET NOT NULL` / `DROP NOT NULL` → update that cell.
  - `SET DEFAULT` / `DROP DEFAULT` → add, update, or remove its Defaults Section row.
  - `ADD [CONSTRAINT ...] PRIMARY KEY` / `UNIQUE` / `FOREIGN KEY ... REFERENCES`, and `CREATE UNIQUE INDEX` on a single
    column → set `제약 조건` of the named columns.
  - `DROP CONSTRAINT` / `DROP INDEX` → clear the dropped `PK`, `UNIQUE`, or `FK` from `제약 조건` of its columns. Resolve
    its kind and columns from the statement that created it, in the same file or found by
    `git grep -lw '<name>' -- <migration-directories>`; an unnamed constraint has PostgreSQL's default
    name (`<table>_pkey`, `<table>_<column>_key`, `<table>_<column>_fkey`). A dropped `CHECK` constraint or non-unique
    index requires no change.
  - Any other statement (e.g. `CHECK` constraints, non-unique `CREATE INDEX`, `COMMENT ON`) requires no change.

## Entity Changes

- The table is the one in `@Table(name = ...)`, resolving constants through
  `src/main/java/kr/modusplant/shared/constant/TableName.java`.
- An entity default is a field's `@CreatedDate` / `@LastModifiedDate`, its assignment in the `@PrePersist` method
  (literal as written, e.g. `0L`, `USER`), its initializer, or its `@Builder.Default` value. Its column is the one in
  `@Column(name = ...)`, resolving constants through
  `src/main/java/kr/modusplant/shared/constant/TableColumnName.java`, or the snake_case field name.
- The required change is every entity default added, changed, or removed in the file's diff against the `BASE` commit of
  Target Sources (every entity default for an added file), applied to the Defaults Section. An entity default wins over
  a DB default for the same column.

## Detail Changes

Derive changes of the Detail Section (`## 세부 사항`, `한글명 | 영문명 | 설명`), and write each description per
`naming-convention.md`'s Detail Description Rules:

- Dropped column → remove its row; renamed column → rename it in place, in the row and in every description of the
  table that names it.
- Added column, including those of a new table → add a row only when its Korean label and Main Column Table row do not
  make its meaning clear.
- Changed meaning, allowed values, or unit of a column → update its description only when the change makes the
  description wrong. Never reword a description that is still correct.
- Changed constants of an enum → update the allowed values in the row of every column that stores the constants, whether
  the entity field has the enum type or holds the constant as a string. An enum that no column stores requires no
  change.

## Effect Scope

- Never derive the `도메인` column or any other section.
- Termination: if no Target Source requires a change that is not already reflected, terminate with `ALREADY REFLECTED`,
  stating which sources were dropped and why.

# Workflow

1. Record the run start time with `date -Iseconds`, delete every run file left in `.claude/temp/`, then resolve Target
   Sources.
2. Run Change Derivation for each Target Source.
3. Locate each table's page through `confluence-structure.md`'s Table Index, which holds a renamed table under its old
   name, or under its new name when an earlier run already reflected the rename. For a table absent from the index, use
   its Prefix Map; if no prefix matches, use the page the User Decisions give for it. If any table is still left without
   a page, terminate with `DECISION NEEDED`, listing each such table with the pages proposed per the Prefix Map's page
   kinds.
4. Fetch each target page's tables into its section file by calling `atlassian-mcp-connector` once with the prompt in
   @.claude/skills/reflect-flyway-change-into-external-source-draft/prompt-template.md. Fill in each page's lists as
   follows:
   - tables: every table on the page with a derived change, and for each new table, the table its section goes after per
     `confluence-structure.md`'s Placement Rules, or the page's last table in its Table Index row when the section is
     appended at the end. Give a renamed table by its old name.
   - dropped tables: those of the page's tables whose whole section a derived change removes.
   - renamed tables: those of the page's tables that a derived change renames, each as its old and new names.

   Wait for the result in the same turn, then handle it:
   - `SUCCEEDED`: treat as already reflected the removal of every table that the summary names as already removed from
     the page, and the rename of every table that it names as already renamed on the page, then continue.
   - `FAILED`: terminate with `DRAFT FAILED`, stating the returned cause.

   Then read the section files, skip every derived change already reflected in a page's current content, and run the
   Effect Scope Termination check.
5. Plan each page's edit per `confluence-structure.md`'s Section Skeleton and Placement Rules, keeping every row outside
   the derived changes as-is. For a change that cannot be applied to the current content (e.g. a missing or mismatched
   row or section), analyze the Flyway history of its table (`git grep -lw '<table>' -- <migration-directories>`, in
   Flyway version order):
   - document error (the page departs from the history) → leave the change out of the edit and record it under the
     handoff file's `# Document Errors`;
   - migration defect (the migration contradicts the history) → terminate with `DRAFT FAILED`, reporting the defect.

   For a column that carries more than one constraint, render its `제약 조건` as the User Decisions give it; with no such
   decision, terminate with `DECISION NEEDED`, listing each such column with its constraints.

   Then run `scripts/lookup_glossary_label.py` for every table and column in the edit, looking up a table that the
   edit renames and its columns under the table's old name, because its labels move to the new name only when the edit
   is applied; then `scripts/draft_glossary_label.py` for each `MISSING` one, and decide its label per
   `naming-convention.md`'s Label Decision. If it leaves any label to the user, terminate with `DECISION NEEDED`,
   listing each such table or column with its candidates and what each one means.

   Then write the edit to the page's edits file as a JSON array of `updateConfluenceContent` `edits` operations, each
   `{"name": "<operation>", "arguments": {"localId": "<target>", "value": "<HTML>"}}` with a `value` of one root node
   and a target `data-local-id` taken from the section file:
   - added row → `insertNodeAfter` on the preceding row's `tr`; changed row → `replaceNode` on its `tr`, keeping its
     `data-local-id`; removed row or section node → `deleteNode` on it.
   - new section → one `insertNodeAfter` per node on the last node of the section it goes after, in node order, because
     consecutive `insertNodeAfter` operations on the same node place each node after the one before it; when appended
     at the end, one `appendNodeToEnd` without `localId` per node, in node order.
   - every new node copies its attributes (e.g. `data-colwidth`, `data-background`, cell text color) from the matching
     node of an existing section in the section file, without `data-local-id`. A node of a Detail Section with no
     matching node there copies them from the matching node of a Defaults Section or, without one, of a main table.
6. Write the handoff file per `run-file-format.md`, with the run start time recorded in step 1.
7. Delete the prompt file written in step 4 by its exact path. Every termination from step 4 on runs this step first,
   and also deletes this run's run files.

# Result

End with one of these as the first line of the final message, followed by its details:

- `ALREADY REFLECTED`: the dropped sources and why.
- `DECISION NEEDED`: each open question with its candidates.
- `DRAFT FAILED`: the cause.
- `DRAFT READY`: the handoff file's absolute path.

# Hard Constraints

- Never plan a Confluence change except what a Target Source implies through Change Derivation.
- Preserve each page's existing format: heading style, table shape, column order, row order, section order, and
  separators.
- Never fabricate a fact not present in the actual source files or the current Confluence content.
