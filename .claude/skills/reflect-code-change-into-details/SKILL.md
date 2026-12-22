---
name: reflect-code-change-into-details
description: Updates the details documents and skills to match unpushed changes to the files outside the Claude Code documentation, such as `.java` classes under `src/main/` and `src/test/` and configuration files, then deletes the code comments in those changes that restate those documents.
disallowed-tools: Edit(/src/main/resources/db/migration/**) Edit(/CLAUDE.md) Edit(/CLAUDE.local.md) Edit(/.claude/rules/convention/**) Edit(/.claude/documents/**) Read(/.claude/documents/policy/**)
background: false
context: fork
---

# Workflow

1. Update the documents mapped to each Target File, per `Document Mapping per Target File` and `Update Strategy`.
2. After every document update is finished, or when no document needed one, delete the code comments that restate the
   mapped documents, per `Comment Deletion`.

# Target Files

Resolved per @.claude/documents/guide/git-command-usage-guide.md:

- Primary: section 1, with pathspecs `'.' ':!.claude/**' ':!CLAUDE.md' ':!CLAUDE.local.md'` and `--name-only`, which
  leave out the Claude Code documentation itself. These are the Primary files, and the `.java` files among them are the
  Primary classes.
- Affected: section 2, seeded by the Primary classes under `src/main/` only, with pathspec `'src/main/java/*.java'`,
  counting behavior that a details document or a skill describes. Affected classes are Target Files too.
- A file that git ignores (e.g. `docker-compose.override.yml`) is never a Primary file, so its changes are not detected.

# Termination

If there is no Primary file, terminate the skill immediately and return exactly `SKIP: no target file` as the whole
final report, instead of a verdict of `Result`.

# Document Mapping per Target File

Determine the documents of each Target File before checking anything. Only details documents
(`.claude/rules/details/**/*.md`) and files under @.claude/skills/ are mapped and updated:

- `.java` class: each details document and each file under @.claude/skills/ relevant to the class's area, whether a
  domain under `domains` (e.g. `member`, `search`) or other top-level architecture (e.g. `infrastructure`, `shared`).
- Any other Target File: each details document whose `paths` frontmatter matches the file or whose content refers to the
  file as `@<path>`.

Do not update any other document, even when the diff changes a fact that it describes.

Convention documents (`.claude/rules/convention/**/*.md`) and policy documents (`.claude/documents/policy/*.md`) hold
the constraints and policies that the code follows instead of describing the code, so do not look them up or read them.
A convention that applies to the documents being updated (e.g. `convention/document/document-convention.md`) still
governs their format.

# Update Strategy

- Necessary-only: add or change only the statements that the changed facts require, and add an example only to a
  statement that readers could otherwise understand in more than one way.
- Fact-driven: update a document only when the diff changes a fact that it describes, because a file may also hold
  settings that no document covers (e.g. `build.gradle`, `application*.yml`).

# Comment Deletion

- Candidates: the comments that the unpushed changes add or modify in the Primary files, including every comment of an
  untracked file. A comment that the unpushed changes leave as it was is not a candidate, even in a Primary file.
- Condition: delete a candidate only when a document mapped to its file states the same content, whether or not step 1
  updated that document. When the document states only part of the comment, delete only that part and keep the rest
  readable on its own.
- Comments only: change nothing but the comment and the blank space its deletion leaves behind. Code, annotation text
  (e.g. Swagger descriptions, `@DisplayName`), and string literals stay as they are.
- Exceptions, which are never deleted:
  - a comment in a Flyway SQL migration, because Flyway includes comments in the checksum, so validation would fail on
    a database that already ran the migration
  - the Javadoc of an empty dummy method that declares an endpoint served by a Spring Security filter

# Result

Return exactly one of these as the whole final report:

- `SUCCESS` — both steps of `Workflow` are finished, even if they changed nothing. The report is this single word.
- `FAIL: <reason>` — a step could not be finished. `<reason>` is one short sentence.
