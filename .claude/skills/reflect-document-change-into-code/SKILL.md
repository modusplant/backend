---
name: reflect-document-change-into-code
description: Updates the code under `src/main/` and `src/test/`, plus the Docker, CI/CD, and observability files, to match unpushed changes to the Claude Code documentation.
disable-model-invocation: true
disallowed-tools: Edit(/CLAUDE.md) Edit(/.claude/documents/**) Edit(/.claude/rules/**)
---

# Detailed Action Items

- Update the code corresponding to each Target Document.

# Target Documents

Resolved per @.claude/documents/guide/git-command-usage-guide.md:

- Primary: section 1, with pathspecs `'CLAUDE.md' '.claude/documents/*.md' '.claude/rules/*.md'` and `--name-only`.
- Affected: the Affected documents of each Primary document. Those naming it in their `Parent Document` section are
  found by section 2's `git grep -lw`, with the Primary document's path from the repository root as `<identifier>`
  and the Primary pathspecs; those covered by a Primary rule, by comparing the `paths` globs of the rules under
  @.claude/rules/. Affected documents are Target Documents too.
- Termination: if the union of Primary documents is empty, terminate the skill immediately.

# Code Mapping per Document

Determine which section each document belongs to before checking anything.

- @CLAUDE.md: the code of every area that the changed statements concern.
- A file under @.claude/documents/ or @.claude/rules/ relevant to a domain submodule under `domains` (e.g. `member`,
  `search`): that domain's code.
- A file under @.claude/documents/ or @.claude/rules/ relevant to other top-level architecture (e.g. `infrastructure`,
  `shared`): that area's code.
- Not associated with any domain:
  - @.claude/rules/local-docker-environment-details.md: Local Docker-related files (e.g. @docker-compose.yml) only.
  - @.claude/rules/prod-dev-ci-cd-pipeline-details.md: CI/CD-related files (e.g.
    @.github/workflows/modusplant-backend-ci-cd.yml) only.
  - @.claude/documents/architecture/observability-tagging-architecture.md: Grafana-related files (e.g.
    @src/main/resources/logback-spring.xml) only.

# Update Strategy

- Necessary-only: update strictly what's needed; leave no bloat in the code (no speculative code).

# Glossary

- **Primary document**: a document found by section 1.
- **Affected document**: a child of a Primary document in the Claude document hierarchy that `CLAUDE.md` defines: a
  document whose `Parent Document` section names the Primary document, or a rule whose every path glob a Primary rule
  covers.
