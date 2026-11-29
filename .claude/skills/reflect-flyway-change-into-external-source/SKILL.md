---
name: reflect-flyway-change-into-external-source
description: Detects unpushed Flyway migration and JPA entity changes, then reflects their table-column and default-value facts into the Confluence `테이블 정의서` pages.
allowed-tools: Edit(/.claude/skills/reflect-flyway-change-into-external-source/confluence-result/**) Edit(/.claude/skills/reflect-flyway-change-into-external-source/confluence-structure.md) Bash(python3 .claude/skills/reflect-flyway-change-into-external-source/scripts/lookup_glossary_label.py*) Bash(python3 .claude/skills/reflect-flyway-change-into-external-source/scripts/draft_glossary_label.py*) Bash(python3 .claude/skills/reflect-flyway-change-into-external-source/scripts/add_glossary_label.py*) Bash(rm -f .claude/temp/reflect-flyway-change-into-external-source__*) Edit(/.claude/temp/reflect-flyway-change-into-external-source__*.edits.json) Edit(/.claude/temp/reflect-flyway-change-into-external-source-prompt-to-*.md) Bash(rm .claude/temp/reflect-flyway-change-into-external-source-prompt-to-*.md)
disallowed-tools: Edit(/.claude/skills/reflect-flyway-change-into-external-source/SKILL.md) Edit(/.claude/skills/reflect-flyway-change-into-external-source/prompt-template.md) Edit(/src/**) Read(/.claude/skills/reflect-flyway-change-into-external-source/glossary/**) Edit(/.claude/skills/reflect-flyway-change-into-external-source/glossary/**)
---

# Preconditions

- This skill only reads Flyway migrations, JPA entity classes, their referenced constant classes, and git metadata, plus
  the code that uses a table's entity (controllers and repositories) only to choose the page for a table absent from the
  Table Index, and the code that initializes a table's record values only to judge a removed default. It only writes
  under its own `confluence-result/`, to its own `glossary/` (through `scripts/add_glossary_label.py`) and
  `confluence-structure.md`, to its own prompt files under `.claude/temp/`, and to the Confluence pages listed in
  `confluence-structure.md` through the `atlassian-mcp-connector` subagent only; never call an Atlassian MCP tool
  directly.
- The temp files `.claude/temp/reflect-flyway-change-into-external-source__<page-slug>.<extension>` hold only the
  current run's files of a page and are deleted only with the scoped `rm -f`, each by its exact path:
  - `.html`: the section file, whose first line is `snapshotToken<TAB><token>` and each following line one target
    table's section HTML, as extracted by `scripts/extract_confluence_table_section.py`.
  - `.edits.json`: the edits file, the page's `updateConfluenceContent` `edits` array.
  - `.raw.json`: the raw file, a fetched response the subagent saves when it is not saved to a file automatically.
- @.claude/skills/reflect-flyway-change-into-external-source/confluence-structure.md is the canonical page locator,
  section skeleton, and placement rule set.
- @.claude/skills/reflect-flyway-change-into-external-source/naming-convention.md is the canonical rendering rule set
  and the usage reference of the `scripts/*_glossary_label.py` scripts, the only access path to the Korean-label
  glossary under `glossary/`.

# Target Sources

- Primary: every file below not yet pushed to the remote, with its git status, resolved per
  @.claude/documents/guide/git-command-usage-guide.md section 1 with the `<pathspecs>` below and `--name-status`.
- `<pathspecs>`:
  - Flyway migrations: `'src/main/resources/db/migration/*.sql'` and `'src/main/java/db/migration/*.java'`
  - JPA entity classes: `'src/main/java/*/jpa/entity/*Entity.java'`
- There is no Affected cascade.
- Termination: if the union is empty, terminate the skill immediately.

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
  `UPDATE`, `DELETE`, `SELECT`) requires no change.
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
    its kind and columns from the statement that created it, in the same file or found by `git grep -lw '<name>'` over
    the migration pathspecs; an unnamed constraint has PostgreSQL's default name (`<table>_pkey`,
    `<table>_<column>_key`, `<table>_<column>_fkey`). A dropped `CHECK` constraint or non-unique index requires no
    change.
  - Any other statement (e.g. `CHECK` constraints, non-unique `CREATE INDEX`, `COMMENT ON`) requires no change.

## Entity Changes

- The table is the one in `@Table(name = ...)`, resolving constants through
  `src/main/java/kr/modusplant/shared/persistence/constant/TableName.java`.
- An entity default is a field's `@CreatedDate` / `@LastModifiedDate`, its assignment in the `@PrePersist` method
  (literal as written, e.g. `0L`, `USER`), its initializer, or its `@Builder.Default` value. Its column is the one in
  `@Column(name = ...)`, resolving constants through
  `src/main/java/kr/modusplant/shared/persistence/constant/TableColumnName.java`, or the snake_case field name.
- The required change is every entity default added, changed, or removed in the file's diff against the base used in
  Target Sources (every entity default for an added file), applied to the Defaults Section. An entity default wins over
  a DB default for the same column.

## Effect Scope

- Never derive `## 세부 사항`, the `도메인` column, or any other section.
- Termination: if every derived change is skipped as already reflected, terminate without appending a result line. State
  which sources were dropped and why.

# Workflow

1. Record the run start time with `date -Iseconds`, then resolve Target Sources and run the Target Sources Termination
   check.
2. Run Change Derivation for each Target Source.
3. Locate each table's page through `confluence-structure.md`'s Table Index. For a table absent from the index, use its
   Prefix Map; if no prefix matches, propose a page per the Prefix Map's page kinds and ask the user which page to use.
4. List each target page's tables: every table on the page with a derived change, and for each new table the table its
   section goes after per `confluence-structure.md`'s Placement Rules, or the page's last table in its Table Index row
   when the section is appended at the end. Fetch them into the section files by calling `atlassian-mcp-connector` once
   with the `# Fetch Prompt` in @.claude/skills/reflect-flyway-change-into-external-source/prompt-template.md, then
   handle its result:
   - `SUCCEEDED`: report the returned summary.
   - `FAILED`: report the returned cause and the Confluence changes already made, then terminate.

   Then read the section files, skip every derived change already reflected in a page's current content, and run the
   Effect Scope Termination check.
5. Plan each page's edit per `confluence-structure.md`'s Section Skeleton and Placement Rules, keeping every row outside
   the derived changes as-is. For a change that cannot be applied to the current content (e.g. a missing or mismatched
   row or section), analyze the Flyway history of its table (`git grep -lw '<table>'` over the migration pathspecs, in
   Flyway version order):
   - document error (the page departs from the history) → leave the change out of the edit and report it in a separate
     section of the final report;
   - migration defect (the migration contradicts the history) → apply nothing, append no result line, report the defect,
     and terminate.

   Then run `scripts/lookup_glossary_label.py` for every table and column in the edit, then
   `scripts/draft_glossary_label.py` for each `MISSING` one, and complete each draft candidate's unresolved fragments.

   Then write the edit to the page's edits file as a JSON array of `updateConfluenceContent` `edits` operations, each
   `{"name": "<operation>", "arguments": {"localId": "<target>", "value": "<HTML>"}}` with a `value` of one root node
   and a target `data-local-id` taken from the section file:
   - added row → `insertNodeAfter` on the preceding row's `tr`; changed row → `replaceNode` on its `tr`, keeping its
     `data-local-id`; removed row or section node → `deleteNode` on it.
   - new section → one `insertNodeAfter` per node on the last node of the section it goes after, in node order, because
     consecutive `insertNodeAfter` operations on the same node place each node after the one before it; when appended
     at the end, one `appendNodeToEnd` without `localId` per node, in node order.
   - every new node copies its attributes (e.g. `data-colwidth`, `data-background`, cell text color) from the matching
     node of an existing section in the section file, without `data-local-id`.
6. Show the user the full edit per page — every added, changed, or removed row and section, and every drafted Korean
   label marked as drafted — and get explicit approval via AskUserQuestion. Apply nothing that was not approved; on
   rejection, adjust per the user's answer and ask again.
7. Apply every approved page edit by calling `atlassian-mcp-connector` once with the `# Apply Prompt` in
   `prompt-template.md`, listing each page's step 4 tables plus its new tables, then handle its result as in step 4,
   except that on `FAILED` steps 8–9 run first for the pages reported as changed.
8. Register every approved new Korean label with `scripts/add_glossary_label.py`, and add every newly placed or
   removed table to `confluence-structure.md`'s Table Index.
9. Append the result lines (see Result Log Format).
10. Delete every existing temp file of this run's pages and the prompt files written in steps 4 and 7, each by its exact
    path. Every termination from step 4 on runs this step first.

# Result Log Format

Path: `confluence-result/confluence-result-<YY>-<MM>.txt`, an append-only log, where `<YY>` and `<MM>` are the two-digit
year and month of the run start time. Create the file if it is missing.

One line per (Target Source, page) pair whose edit was applied successfully, with three tab-separated fields:

```
<run-start-time><TAB><source-file-name><TAB><page-slug>
```

- `<run-start-time>`: the time recorded in Workflow step 1 (e.g. `2026-10-07T11:23:17+09:00`), identical on every line
  of a run.
- `<source-file-name>`: the Target Source's simple file name with its extension (e.g.
  `V5.2.0__Create_plant_variety_table.sql`, `V5_2_1__Insert_plant_variety_table_default_data.java`, `PostEntity.java`);
  it distinguishes a Flyway migration from a JPA entity.
- `<page-slug>`: the page's slug from `confluence-structure.md`.
- Only append; never rewrite or remove an existing line.

# Hard Constraints

- Never create, modify, or delete anything in Confluence except what a Target Source implies through Change Derivation.
- Preserve each page's existing format: heading style, table shape, column order, row order, section order, and
  separators.
- Never fabricate a fact not present in the actual source files or the current Confluence content.
