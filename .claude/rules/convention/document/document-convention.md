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
- A table is not indented and has one blank line above and one below it, even when it details a list item.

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

A fact of the first item that one kind of class shares is a convention, so it belongs in the convention document of that
code, and code that departs from it is a violation to resolve, not a detail to document. A document keeps the behavior
that the code does not make plain.

A statement of the error response a request path ends in names the class that throws the exception behind it, in the
statement itself or in the heading it falls under, because the class that writes the response does not show where the
exception came from; a response that a catch-all branch writes for any exception names no thrower.

---

## 5. Prose and Lists

- Keep each line within 120 characters; a line may break earlier. Break only at a space outside inline code, so a
  single word or inline code span longer than the limit stays on one line.
- Continuation lines and nested lists indent to the parent marker's content column: 2 spaces under `-`, 3 under `1.`.
- A table, list, or code block that details a single list item goes directly after that item instead of after the whole
  list, and one that details several items goes outside the list. A list or code block that details a single list item
  is indented to the item's content column.
- Exempt from the 120-character limit: YAML frontmatter, headings, table rows, the inside of non-tree code blocks, and
  Korean text.
- Exempt from the indentation of continuation lines and nested lists: YAML frontmatter and the inside of non-tree code
  blocks, whose indentation is part of their syntax.

---

## 6. Spacing

- One space between tokens, no trailing whitespace, and no runs of blank lines.

---

## 7. Policy, Tech-Stack, and Term Documents

**All three** (`.claude/documents/policy/`, `.claude/documents/tech-stack/`, `.claude/documents/term/`):
- Name no code identifier: no class, method, table, column, configuration key, Redis key, error code, stored status
  value, or source path. A name that an official specification or an external provider defines (e.g. `redirect_uri`)
  is an official term, not a code identifier.
- The `Applies to` statement names the covered features in the same terms, not the classes that implement them.

**Policy and tech-stack documents**:
- State only what code can implement, whether backend or frontend, and the reason for it; a tech-stack document may also
  state configuration outside the project (e.g. a monitoring stack). The order, timing, and mechanism by which the code
  implements it belong to the details document of the area.
- Every section falls under the subject that the file name states.

**Policy document**:
- Sections group the policies by context.
- A policy keeps its meaning when read alone, or with the header of its table when it is a table row, so it names its
  own subject and condition instead of pointing to another policy, section, or policy document.
- A policy states its own values (e.g. limits, thresholds) and the examples that illustrate it, instead of leaving them
  to a separate list, table, or section.

**Tech-stack document**:
- Sections follow the order of the official specification and name the specification section they cover.
- Each section lists its specifications under `**Implemented**` and `**Not implemented**`, leaving out a list that
  would be empty. A partially implemented specification is split between the two.
- `**Not implemented**` lists only specifications or elements that the project may need later, meaning that adding them
  to the current implementation would have an effect. It leaves out an alternative that the current implementation makes
  pointless and one that is excluded on purpose.

**Term document**:
- Each term is one `- **<Term>** (<Korean name>): <definition>` item. When one item defines several terms, each term has
  its own Korean name.
- Korean names separated by commas in one pair of parentheses mean the same.
- Further parentheses that the introduction of the document explains may follow the Korean name.
