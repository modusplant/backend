---
name: reflect-flyway-change-into-external-source-apply
description: Applies the drafted Confluence `테이블 정의서` edits of a `reflect-flyway-change-into-external-source` run, then moves and registers their Korean labels, updates the Table Index, and logs the result.
user-invocable: false
allowed-tools: Edit(/.claude/skills/reflect-flyway-change-into-external-source/confluence-result/**) Edit(/.claude/skills/reflect-flyway-change-into-external-source/confluence-structure.md) Bash(python3 .claude/skills/reflect-flyway-change-into-external-source/scripts/move_glossary_label.py*) Bash(python3 .claude/skills/reflect-flyway-change-into-external-source/scripts/add_glossary_label.py*) Bash(rm -f .claude/temp/reflect-flyway-change-into-external-source__*) Edit(/.claude/temp/reflect-flyway-change-into-external-source-apply-prompt-to-*.md) Bash(rm .claude/temp/reflect-flyway-change-into-external-source-apply-prompt-to-*.md)
disallowed-tools: Edit(/.claude/skills/reflect-flyway-change-into-external-source-apply/SKILL.md) Edit(/.claude/skills/reflect-flyway-change-into-external-source-apply/prompt-template.md) Edit(/src/**) Read(/.claude/skills/reflect-flyway-change-into-external-source/glossary/**) Edit(/.claude/skills/reflect-flyway-change-into-external-source/glossary/**)
background: false
context: fork
---

# Preconditions

- Run only on the run files of a `reflect-flyway-change-into-external-source-draft` run that returned `DRAFT READY`.
- This skill only reads the run files, and only writes under
  `.claude/skills/reflect-flyway-change-into-external-source/confluence-result/`, to its `glossary/` (through
  `scripts/move_glossary_label.py` and `scripts/add_glossary_label.py`) and `confluence-structure.md`, to its own prompt
  files under `.claude/temp/`, and to
  the Confluence pages the handoff file lists through the `atlassian-mcp-connector` subagent only; never call an
  Atlassian MCP tool directly.
- @.claude/skills/reflect-flyway-change-into-external-source/run-file-format.md defines the run files: the page files
  and the handoff file.
- @.claude/skills/reflect-flyway-change-into-external-source/confluence-structure.md is the canonical page locator and
  holds the Table Index.
- @.claude/skills/reflect-flyway-change-into-external-source/naming-convention.md is the usage reference of
  `scripts/move_glossary_label.py` and `scripts/add_glossary_label.py`, the only write paths to the Korean-label
  glossary under `glossary/`.

# Workflow

1. Read the handoff file.
2. Apply every page's edit by calling `atlassian-mcp-connector` once with the prompt in
   @.claude/skills/reflect-flyway-change-into-external-source-apply/prompt-template.md. The prompt checks each page
   after its edit, so fill in the page's lists from its handoff section as follows:
   - tables: the page's `Tables`, leaving out its `Removed Tables` and giving each of its `Renamed Tables` by its new
     name.
   - removed tables: the page's `Removed Tables`.

   Wait for the result in the same turn, then handle it:
   - `SUCCEEDED`: continue.
   - `FAILED`: run steps 3–4 for the pages reported as changed, then terminate with `APPLY FAILED`, stating the returned
     cause and the Confluence changes already made.
3. Move the labels of every handoff `Renamed Tables` pair with `scripts/move_glossary_label.py`, then register every
   handoff `# Labels` row with `scripts/add_glossary_label.py`. Then, in each page's row of
   `confluence-structure.md`'s Table Index, insert every table of the page's handoff `Placed Tables` at the position its
   section takes on the page, remove every table of its `Removed Tables`, and replace the old name of every table of its
   `Renamed Tables` with the new name in place.
4. Append the result lines (see Result Log Format).
5. Delete every run file and the prompt file written in step 2, each by its exact path. Every termination runs this step
   first.

# Result

End with one of these as the first line of the final message, followed by its details:

- `APPLY SUCCEEDED`: the summary the connector returned, the result lines appended, and every `ADDED` and `EXISTS`
  line the glossary scripts printed.
- `APPLY FAILED`: the cause and the Confluence changes already made.

# Result Log Format

Path: `.claude/skills/reflect-flyway-change-into-external-source/confluence-result/confluence-result-<YY>-<MM>.txt`, an
append-only log, where `<YY>` and `<MM>` are the two-digit year and month of the run start time. Create the file if it
is missing.

One line per (Target Source, page) pair whose edit was applied successfully, with three tab-separated fields:

```
<run-start-time><TAB><source-file-name><TAB><page-slug>
```

- `<run-start-time>`: the handoff file's run start time, identical on every line of a run.
- `<source-file-name>`: a source of the page's handoff `Target Sources` (e.g. `V5.2.0__Create_plant_variety_table.sql`,
  `V5_2_1__Insert_plant_variety_table_default_data.java`, `PostEntity.java`, `AuthProvider.java`); it tells a Flyway
  migration, a JPA entity, and an enum apart.
- `<page-slug>`: the page's slug from `confluence-structure.md`.
- Only append; never rewrite or remove an existing line.

# Hard Constraints

- Never create, modify, or delete anything in Confluence except through the edits in the edits files.
