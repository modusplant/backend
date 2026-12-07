---
paths:
  - ".claude/**"
  - "CLAUDE.md"
  - "CLAUDE.local.md"
---

# Claude Document Format Conventions

Applies to `CLAUDE.md`, `CLAUDE.local.md`, and the handwritten Markdown documents under `.claude/`. Generated output
and data files (e.g. `detected-change/`, `reflected-change/`, `cache/`, logs, URL lists) are exempt.

---

## 1. Purpose

Depth and structure are shown with minimal whitespace, because whitespace used only for layout costs tokens on every
read. A Package Structure lists only the classes whose role a reader cannot infer, because a class whose package
already shows its role costs tokens without telling the reader anything. A document leaves out a class detail that the
code shows, because a reader who works on the class reads its code anyway, and every copy has to change with the code.

---

## 2. Tables

- No cell padding: `| a | b |`.
- Separator rows are `|---|---|`, keeping any `:` alignment markers (`|:---|---:|`).

---

## 3. Package Structure and Directory Trees

**Package Structure** (a section describing the Java packages of an area, e.g. `## 1. Package Structure`):
- Lists classes instead of drawing a directory tree, one `` - `ClassName` — overview `` item per class; classes sharing
  one role may share one item.
- Leaves out a class or interface whose role a reader can infer from the package it sits in (e.g. a VO, DTO, port,
  mapper, or JPA entity).
- In a document that does not design additions or changes to classes, lists only the area's top-level interfaces and
  classes (e.g. an aggregate root, a base class that other classes extend) and the classes with an independent role.
- In a document that designs additions or changes to classes, lists each new interface and class, giving only the
  feature or role it adds, and an existing one only when the change alters its responsibility, giving only its new
  responsibility.

**Directory Trees** (any other directory structure, e.g. resource folders or a layer layout):
- Inside a code block, each depth level takes one glyph column: `│` under an ancestor with later siblings, a space under
  one without, then `├` or `└` and one space before the entry. No `─`.
- A `#` comment follows its entry after one space, with single spaces inside it.
- A comment continued onto the next line starts with that line's depth prefix, followed by `#`.
- Code blocks drawing flow diagrams (branching with `┬` or arrows) are exempt.

```
search/
├ domain/
│├ aggregate/
│└ enums/ # Search condition/target/sort enums
└ framework/
 └ outbound/ # Repository port implementations
  # (combine JPA + jOOQ)
```

---

## 4. Class Details

A document, other than a specification document under `.claude/specifications/`, does not state these facts about a
class, which its code shows verbatim or makes plain:
- Constructor style, access modifiers, `final`, immutability and how it is kept, Spring bean status, injected
  dependencies, constraints on an identifier (e.g. Bean Validation annotations), supertypes and implemented interfaces,
  and annotations
- Method signatures, return types, and the endpoint path each method maps
- Parameter, field, and record component names
- Enum constants
- The exception and error code a method throws, as opposed to the error response a request path ends in
- The package a class sits in
- The configuration property prefix a class binds to
- A role that restates the class name, or the Glossary definition of the term the class implements

A fact of the first item that one kind of class shares is a convention of the baseline rule covering that code
(`main-architecture-details.md` for `src/main/java/**`, `test-architecture-details.md` for `src/test/**`). A baseline
rule sets the minimal conventions common to all the code it covers, so a child rule states no fact of any item and
states only behavior of its own area that either keeps to its baseline rule or has no bearing on it; code that departs
from a baseline convention is a violation to resolve. A document keeps the behavior that the code does not make plain.

A statement of the error response a request path ends in names the class that throws the exception behind it, in the
statement itself or in the heading it falls under, because the class that writes the response does not show where the
exception came from; a response that a catch-all branch writes for any exception names no thrower.

---

## 5. Prose and Lists

- Wrap lines at 120 characters, breaking at a space outside inline code; a single longer token stays on one line.
- Continuation lines and nested lists indent to the parent marker's content column: 2 spaces under `-`, 3 under `1.`.
- Exempt: YAML frontmatter, headings, table rows, non-tree code blocks (their indentation is part of the code), and line
  breaks in Korean text.

---

## 6. Spacing

- One space between tokens, no trailing whitespace, and no runs of blank lines.
