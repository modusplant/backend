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

An area is named after its directory under the path of its package in the table above (e.g. `comment`, `security`),
except these areas:

- Domains under `domains/account/`, which are all part of the larger `account` domain:
  - `identity` → `domains/account/identity/`
  - `email-identity` → `domains/account/email/`
  - `normal-identity` → `domains/account/normal/`
  - `social-identity` → `domains/account/social/`
- Infra `prohibited-word` → `infrastructure/prohibitedword/`

### Project Conventions
- **Regex constants**: Regular expressions in main and test code live in `shared/constant/Regex` — `REGEX_*` for
  annotations and the precompiled `PATTERN_*` for method bodies. Add new expressions there instead of writing them
  inline. Two exceptions keep their inline patterns: Flyway Java migrations under `db/migration`, and the delimiter
  passed to a string-splitting method such as `String.split`.
- **Secrets**: A file tracked by git refers to a sensitive value (e.g. DB credentials, keys) through a `${...}`
  placeholder and never contains the value itself. Local values live in `src/main/resources/application-secrets.yml`,
  which git does not track.
- **Term order**: Each list of terms in a term document or a `Glossary` section is in alphabetical order, compared word
  by word, with digits after letters.

## Reference & Specification Docs

- `.claude/documents/<type>/*.md` — on-demand reference docs, grouped by directory. Before reading one, decide whether
  it is needed from its document name (`<type>/<file-name>`, e.g. `policy/soft-and-hard-data-deletion-policy.md`):
  - `guide/` — guides addressed to AI for carrying out specific purposes
  - `policy/` — policies currently applied to this project, without the code details that implement them
  - `tech-stack/` — how this project implements specific technologies, following their official specifications and
    telling the implemented specifications from the unimplemented ones that the project may need later. Only this type
    of document under `.claude/documents/` may also describe configuration outside the project (e.g. a monitoring
    stack). It describes no code-level details.
  - `term/` — glossaries of terms that several documents use, named `<prefix>-<target>-term.md`, or `<target>-term.md`
    without a prefix. Its prefixes are `communication-content` and `data`. The root document of a prefix, if any,
    `<prefix>-term.md`, holds the terms that all of its targets use.
- `.claude/rules/<type>/<group>/<target>-<group>-<type>.md`, or `.claude/rules/<type>/<target>-<type>.md` for a document
  that fits no group — rules:
  - `convention` — constraints that govern everything in the project they apply to, code and documents alike. Its
    groups are `code`, `data`, and `document`.
  - `details` — implementation details specific to one area, stating no convention, not even an exception to one. Its
    only group is `code`.
  - A group holds the documents of one type on related targets, and its name is both their directory and the part of
    their file names after the target. The root document of a group, if any, `<group>-<type>.md`, holds what is common
    to all of those targets.
- `.claude/specifications/<goal>/*.md` — spec documents, one directory per implementation goal.

## Claude Document Hierarchy

A Claude document hierarchy is a parent document and the child documents that depend on it, among `CLAUDE.md`,
`CLAUDE.local.md`, and the documents under `.claude/` outside `.claude/temp/` and `.claude/specifications/`.

| Level | Document |
|---|---|
| 1 | `CLAUDE.md`, `CLAUDE.local.md` |
| 2 | Term documents (용어 문서) (`.claude/documents/term/*.md`) |
| 3 | Convention documents (컨벤션 문서) (`.claude/rules/convention/**/*.md`) |
| 4 | Policy documents (정책 문서) (`.claude/documents/policy/*.md`), tech-stack documents (기술 스택 문서) (`.claude/documents/tech-stack/*.md`) |
| 5 | Details documents (세부 사항 문서) (`.claude/rules/details/**/*.md`) |

- **Dependency boundary**: The level 1 documents form one boundary, the term documents without a prefix form one, the
  term documents that share a prefix form one, and the rule documents that share a type and a group form one. Every
  other document is a boundary of its own.
- **Direction**: A document may depend on any document of a higher level (a smaller number), but on a document of its
  own level only within the same dependency boundary, except that a term document may depend on any other term
  document, within its dependency boundary or across one. A document outside the table has only the level 1 documents
  as its parents.
- **No cycle**: Dependencies between documents form no cycle, within one dependency boundary or across boundaries.
- **No duplication**: A child does not repeat its parent's content beyond the minimum it needs to be readable. A parent
  does not rely on its children, so a fact that it needs lives in the parent, and the children drop it.
- **Automatic parent**: A document that loads automatically is regarded as a parent in these two cases, so it is
  neither looked up nor named in the `Parent Document` section:
  - A level 1 document is a parent of every other document.
  - A convention document that loads along with a details document when a file is read is a parent of that details
    document.
- **Declaration**: A document other than an automatic parent is a parent only when the child names it in its
  `Parent Document` section, one `` - `<path>` `` item per parent, with the path from the repository root (e.g.
  `.claude/documents/policy/prohibited-word-policy.md`). The section comes first, right after the title and any
  introduction, unnumbered and at the level of the other sections, and is left out when there is no parent to name.
