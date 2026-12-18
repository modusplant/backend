# CLAUDE.md

## Commands

### Build & Run
```bash
# Run the application (local profile active by default)
./gradlew bootRun --no-daemon

# Build
./gradlew build --no-daemon

# Run tests
./gradlew test --no-daemon

# Run tests with coverage task
./gradlew testCoverage --no-daemon
```

### Database & Code Generation

Compilation requires a live DB.

```bash
# Regenerate jOOQ classes from the current schema
./gradlew jooqCodegen --no-daemon
```

### Single Test
```bash
./gradlew test --tests "kr.modusplant.shared.constant.RegexTest" --no-daemon
```

## Abbreviations

- **domain**: domain area, one unit of business logic under `domains/`
- **infra**: infrastructure area, one unit of technical concern under `infrastructure/`

## Architecture

Each path in the table is relative to `src/main/java/kr/modusplant/`:

| Package | Path | Role |
|---|---|---|
| `domains` | `domains/<domain>/` | Business logic of each domain |
| `infrastructure` | `infrastructure/<infra>/` | Technical concerns that cut across the domains |
| `shared` | `shared/<area>/` | Code common to the domains and infras |
| `shared.library` | `shared/library/<library>/` | Wiring of external libraries |

Every domain follows **DDD + Clean Architecture**, with the layers `domain/`, `usecase/`, `adapter/`, and `framework/`,
from the innermost to the outermost.

### Predefined Area Names

- Domains: `email-identity`, `identity`, `normal-identity`, `social-identity` (all part of the larger `account` domain),
  `comment`, `member`, `notification`, `post`, `record`, `search`, `term`.
- Path mapping for the `account` domain, where the domain name differs from its directory name:
  - `identity` → `domains/account/identity/`
  - `email-identity` → `domains/account/email/`
  - `normal-identity` → `domains/account/normal/`
  - `social-identity` → `domains/account/social/`
- Infras: `advice`, `aop`, `async`, `config`, `http`, `jwt`, `monitor`, `normalization`, `security`, `semaphore`,
  `trace`, `web`, `prohibited-word`.
- Path mapping for the infra whose name differs from its directory name:
  - `prohibited-word` → `infrastructure/prohibitedword/`
- Shared: `api`, `constant`, `enums`, `exception`, `generator`, `kernel`, `persistence`, `util`.
- Libraries: `aws`, `ffmpeg`, `jackson`, `jooq`, `jpa`, `redis`.

### Project Conventions
- **Regex constants**: Regular expressions in main and test code live in `shared/constant/Regex` — `REGEX_*` for
  annotations and the precompiled `PATTERN_*` for method bodies. Add new expressions there instead of writing them
  inline. Two exceptions keep their inline patterns: Flyway Java migrations under `db/migration`, and the delimiter
  passed to a string-splitting method such as `String.split`.
- **Secrets**: A file tracked by git refers to a sensitive value (e.g. DB credentials, keys) through a `${...}`
  placeholder and never contains the value itself. Local values live in `src/main/resources/application-secrets.yml`,
  which git does not track.

## Reference & Specification Docs

- `.claude/documents/<type>/*.md` — on-demand reference docs, grouped by directory. Before reading one, decide whether
  it is needed from its document name (`<type>/<file-name>`, e.g. `policy/soft-and-hard-data-deletion-policy.md`):
  - `architecture/` — explanations of specific concerns that span the backend architecture
  - `guide/` — guides addressed to AI for carrying out specific purposes
  - `policy/` — policies currently applied to this project
  - `tech-stack/` — how this project implements specific technologies
  - `term/` — glossaries of terms that several documents use
- `.claude/rules/<prefix>-<target>.md` — rules, where the prefix states what the rule holds:
  - `convention` — constraints on code and documents. Each convention document keeps the conventions of its own target
    independently of every other convention document and of every details document.
  - `details` — implementation details specific to one area, written independently of the convention documents. A
    details document states no convention, not even an exception to one.
- `.claude/specifications/<goal>/*.md` — spec documents, one directory per implementation goal.

## Claude Document Hierarchy

A Claude document hierarchy is a parent document and the child documents under it, among `CLAUDE.md` and the
documents under `.claude/` outside `.claude/temp/` and `.claude/specifications/`. A child may depend on its parent; a
parent does not depend on its children, so it states every fact it needs itself, even one taken from a child, which
then drops that fact. Each level is the parent of each document of a lower level that falls under it:

1. `CLAUDE.md`, `CLAUDE.local.md` — every other document.
2. A term document under `.claude/documents/term/` — each document that uses its terms.
3. A policy document under `.claude/documents/policy/` whose `Applies to` area contains the areas of other policy
   documents — those policy documents.
4. A policy document under `.claude/documents/policy/` or a tech-stack document under `.claude/documents/tech-stack/` —
   each details document (`.claude/rules/details-*.md`) on the area its `Applies to` statement names.

A convention document (`.claude/rules/convention-*.md`) is a child of only the level 1 documents and the term documents
whose terms it uses, and a parent of no document, even when its path globs cover those of another rule.

A child whose content depends on a parent names that parent in a `Parent Document` section, one `` - `<path>` `` item
per parent, where `<path>` is the parent's path from the repository root
(e.g. `.claude/documents/policy/prohibited-word-filtering-policy.md`). The section is the document's first section,
right after its title and any introduction, unnumbered and at the level of its other sections. The level 1 documents
are not named, because they always load with the child. A document with no parent left to name has no such section.
