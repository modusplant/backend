# Run File Format — `reflect-flyway-change-into-external-source`

The run files one run of the `reflect-flyway-change-into-external-source` skills passes between its sub-skills, all
under `.claude/temp/`. Each holds only the current run's content and is deleted only with
`rm -f .claude/temp/reflect-flyway-change-into-external-source__<rest>`, each by its exact path.

## Page Files

`reflect-flyway-change-into-external-source__<page-slug>.<extension>`, one set per target page:

- `.html`: the section file, whose first line is `snapshotToken<TAB><token>` and each following line one target table's
  section HTML, as extracted by `scripts/extract_confluence_table_section.py`.
- `.edits.json`: the edits file, the page's `updateConfluenceContent` `edits` array.
- `.raw.json`: the raw file, a fetched response the subagent saves when it is not saved to a file automatically.

## Handoff File

`reflect-flyway-change-into-external-source__handoff.md`, written by the `-draft` skill, changed only by the `-revise`
skill, and read by the orchestrating skill and the `-apply` skill:

````markdown
# Run

- Run start time: `<run-start-time>`

# Pages

## <page-slug>

- Tables: `<table>,...`
- Target Sources: `<source-file-name>`, ...
- Placed Tables: `<table>`, ...
- Removed Tables: `<table>`, ...
- Renamed Tables: `<old-table>` → `<new-table>`, ...

# Labels

| page-slug | table | column | label | origin |
|---|---|---|---|---|

# Document Errors

- <change left out>: <how the page departs from the Flyway history>

# Review

## <page-slug>

<the page's edit>
````

- Run start time: the `date -Iseconds` output recorded at the start of the run (e.g. `2026-10-07T11:23:17+09:00`).
- Tables: the tables fetched into the page's section file plus the page's new tables.
- Target Sources: the simple file name, with its extension, of each Target Source with a change in the page's edit.
- Placed Tables: every table whose section the page's edit adds, in page order; `none` when there is no such table.
- Removed Tables: every table whose section the page's edit removes; `none` when there is no such table.
- Renamed Tables: every table whose section heading the page's edit renames, as its old and new names; `none` when
  there is no such table.
- Labels: one row per Korean label in the edit that the glossary does not hold; `column` is empty for a table label;
  `origin` is `drafted` for a label completed from a `draft_glossary_label.py` candidate and `user` for a label the user
  gave.
- Document Errors: `none` when there is no document error.
- Review: the full edit of each page for user approval: every added, changed, or removed row and section, with each
  `drafted` label marked `(초안)`.
