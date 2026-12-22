---
name: reflect-code-change-into-document
description: Updates the Claude Code documentation to match unpushed changes to the files outside it, such as `.java` classes under `src/main/` and `src/test/` and configuration files.
disallowed-tools: Edit(/src/**) Edit(/.claude/rules/convention/**) Edit(/.claude/documents/policy/**) Read(/.claude/documents/policy/**)
background: false
context: fork
---

# Detailed Action Items

- Update the documentation corresponding to each Target File.

# Target Files

Resolved per @.claude/documents/guide/git-command-usage-guide.md:

- Primary: section 1, with pathspecs `'.' ':!.claude/**' ':!CLAUDE.md' ':!CLAUDE.local.md'` and `--name-only`, which
  leave out the Claude Code documentation itself. These are the Primary files, and the `.java` files among them are the
  Primary classes.
- Affected: section 2, seeded by the Primary classes under `src/main/` only, with pathspec `'src/main/java/*.java'`,
  counting behavior that a Claude Code document describes. Affected classes are Target Files too.
- A file that git ignores (e.g. `docker-compose.override.yml`) is never a Primary file, so its changes are not detected.

# Termination

If there is no Primary file, terminate the skill immediately.

# Document Mapping per Target File

Determine the documents of each Target File before checking anything. Every Target File maps to @CLAUDE.md, plus:

- `.java` class: each of these documents relevant to the class's area, whether a domain under `domains` (e.g. `member`,
  `search`) or other top-level architecture (e.g. `infrastructure`, `shared`):
  - details documents (`.claude/rules/details/**/*.md`)
  - tech-stack documents (`.claude/documents/tech-stack/*.md`)
  - files under @.claude/skills/
- Any other Target File:
  - each details document whose `paths` frontmatter matches the file or whose content refers to the file as `@<path>`
  - each tech-stack document whose `Applies to` statement covers what the file configures

Convention documents (`.claude/rules/convention/**/*.md`) and policy documents (`.claude/documents/policy/*.md`) hold
the constraints and policies that the code follows instead of describing the code, so do not look them up or read them.
A convention that applies to the documents being updated (e.g. `convention/document/document-convention.md`) still
governs their format.

# Update Strategy

- Necessary-only: add or change only the statements that the changed facts require, and add an example only to a
  statement that readers could otherwise understand in more than one way.
- Fact-driven: update a document only when the diff changes a fact that it describes, because a file may also hold
  settings that no document covers (e.g. `build.gradle`, `application*.yml`).
