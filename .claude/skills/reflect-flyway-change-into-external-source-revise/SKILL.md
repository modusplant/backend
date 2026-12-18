---
name: reflect-flyway-change-into-external-source-revise
description: Applies a user's revision request to the pending Confluence `테이블 정의서` edits of a `reflect-flyway-change-into-external-source` run, without deriving them again.
user-invocable: false
allowed-tools: Bash(python3 .claude/skills/reflect-flyway-change-into-external-source/scripts/lookup_glossary_label.py*) Bash(python3 .claude/skills/reflect-flyway-change-into-external-source/scripts/draft_glossary_label.py*) Edit(/.claude/temp/reflect-flyway-change-into-external-source__*.edits.json) Edit(/.claude/temp/reflect-flyway-change-into-external-source__handoff.md)
disallowed-tools: Edit(/.claude/skills/reflect-flyway-change-into-external-source-revise/SKILL.md) Edit(/src/**) Read(/.claude/skills/reflect-flyway-change-into-external-source/glossary/**) Edit(/.claude/skills/reflect-flyway-change-into-external-source/glossary/**)
background: false
context: fork
---

# Preconditions

- This skill only reads the run files, and only changes the handoff file and the edits files among them; it reads no
  source code and never accesses Confluence.
- @.claude/skills/reflect-flyway-change-into-external-source/run-file-format.md defines the run files: the page files
  and the handoff file.
- @.claude/skills/reflect-flyway-change-into-external-source/confluence-structure.md is the canonical section skeleton.
- @.claude/skills/reflect-flyway-change-into-external-source/naming-convention.md is the canonical rendering rule set
  and the usage reference of the `scripts/*_glossary_label.py` scripts, the only access path to the Korean-label
  glossary under `glossary/`.

# Revision Request

$ARGUMENTS

# Workflow

1. Read the handoff file, and the edits file and section file of each page it lists.
2. Map the Revision Request onto the operations of the edits files and the handoff file's `# Labels` rows and `# Review`
   lines it changes. If the request cannot be settled from the run files alone (e.g. it moves a table to another page,
   adds a row or section that no operation holds, or rests on a fact absent from the run files), terminate with
   `REVISION FAILED`, stating why, without changing any file.
3. Apply only the requested change, rendering per `naming-convention.md`'s Rendering Rules, and keep every other
   operation, row, and attribute as-is:
   - each affected operation's `value` in the edits files;
   - the affected `# Labels` rows, with origin `user` for a label the user gave and `drafted` for one completed from a
     `scripts/draft_glossary_label.py` candidate, dropping the row of a label the glossary holds per
     `scripts/lookup_glossary_label.py`;
   - the affected `# Review` lines.
4. Confirm each changed edits file still parses as a JSON array.

# Result

End with one of these as the first line of the final message, followed by its details:

- `REVISION READY`: the changes made.
- `REVISION FAILED`: why the request needs the edit to be derived again.

# Hard Constraints

- Never change anything the Revision Request does not ask for.
- Never fabricate a fact not present in the Revision Request or the run files.
