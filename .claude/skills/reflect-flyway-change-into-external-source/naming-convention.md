# Naming Convention — `테이블 정의서`

The ubiquitous language of the Confluence `테이블 정의서` pages, used to draft Korean labels and to render derived facts. A
label found in the glossary is used as-is; one that is missing is decided per Label Decision.

## Glossary

The glossary is machine-readable: UTF-8 TSV files under `glossary/`, each with one header line and one entry per line.

| File | Fields | Meaning |
|---|---|---|
| `table.tsv` | `table`, `label` | Korean label of a table |
| `column.tsv` | `column`, `table`, `label` | Korean label of a column; an empty `table` applies to every table, a non-empty one only to that table and takes precedence |
| `token.tsv` | `token`, `scope`, `korean` | Korean equivalent of a name fragment; `scope` is `table`, `column`, or empty for both |
| `pattern.tsv` | `pattern`, `korean` | Column-name pattern and its Korean pattern, with `<x>` as the stem |

Access the glossary through the scripts below, each run from the project root as
`python3 .claude/skills/reflect-flyway-change-into-external-source/scripts/<script> <arguments>`.

| Command | Output per input |
|---|---|
| `lookup_glossary_label.py table <table>...` | `FOUND<TAB><table><TAB><label>` or `MISSING<TAB><table>` |
| `lookup_glossary_label.py column <table> <column>...` | `FOUND<TAB><table><TAB><column><TAB><label>` or `MISSING<TAB><table><TAB><column>` |
| `draft_glossary_label.py table <table>...` | `FOUND` as above, or `DRAFT<TAB><table><TAB><candidate><TAB>unresolved=<fragments>` |
| `draft_glossary_label.py column <table> <column>...` | `FOUND` as above, or `DRAFT<TAB><table><TAB><column><TAB><candidate><TAB>pattern=<pattern><TAB>unresolved=<fragments>` |
| `add_glossary_label.py table <table> <label>` | `ADDED<TAB>...`, or `EXISTS<TAB>...` with the current label (never overwrites) |
| `add_glossary_label.py column <column> <table or -> <label>` | Same as `add_glossary_label.py table`; `-` registers a label for every table |
| `move_glossary_label.py <old-table> <new-table>` | Moves the table label and the table-specific column labels of `<old-table>` to `<new-table>`: `MOVED<TAB><old-table><TAB><new-table><TAB>[<column><TAB>]<label>` per moved label, `EXISTS<TAB>...` with the current label of `<new-table>` (never overwrites; the old label stays), or `NONE<TAB><old-table>` when nothing is keyed by `<old-table>` |

- A draft candidate marks each fragment without a token as `?<fragment>`; replace it before proposing the label.
- Exit code `0` on success (including `MISSING`, `EXISTS`, and `NONE`); exit code `1` with an `ERROR<TAB><message>`
  line on invalid arguments, an invalid identifier or label, or a malformed file.

## Label Decision

- Start from the draft candidate, and settle any ambiguity in it (e.g. an unresolved fragment, several Korean
  equivalents, or a pattern that does not fit the meaning) by your own judgment, based on the glossary's labels, the
  term documents under `.claude/documents/term/`, and what the code stores in the column.
- Ask the user only when candidates with different meanings remain and none of these sources decides between them.

## Rendering Rules

- 타입:
  - The type as written in the migration, without `without time zone` (e.g. `timestamp`, `serial`, `int4`,
    `decimal(5, 2)`).
  - Letter case follows the existing rows of the same section; for a new section, the section immediately before it.
- null 허용: `NOT NULL` or `NULL`; a primary-key column is `NOT NULL`.
- 제약 조건: `PK` (on every column of a composite key), `UNIQUE`, `UNIQUE (<column>, <column>)` (on every column of a
  composite `UNIQUE` constraint), or `FK (<table>.<column>)`; empty when none. If a column carries more than one, ask
  the user how to render it.
- 도메인: always empty.
- 디폴트 값:
  - `NOW()`, `CURRENT_TIMESTAMP`, `@CreatedDate`, `@LastModifiedDate` → `현재 시각`.
  - Booleans → `true` / `false`.
  - String literals → without quotes (e.g. `'v1.0.0'` → `v1.0.0`).
  - Numbers and enum constants → as written (e.g. `0`, `0L`, `USER`, `UNCHECKED`).
  - A generated UUID or ULID (e.g. `uuid_generate_v4()`) → no Defaults Section row, because being randomly generated is
    already part of what a UUID or ULID means.

## Detail Description Rules

- A description states what the value of the column means, its allowed values, and its unit, whichever apply, and stays
  true while the code that uses the column is refactored. It leaves out processing steps, code identifiers other than
  allowed values, and what the main table or the Defaults Section already shows.
- Each sentence is one `- ` list item in Korean, as in the existing rows.
- Allowed values are listed as stored, in the form `<VALUE>, <VALUE>로 제한.` (`으로` where the last value needs it), in
  the declared order of the enum or the `sort_order` of the `common_code` rows.
