---
name: reflect-api-change-into-notion
description: Detects API-relevant codebase changes in the member/comment/search domains and the security-related auth surface, then produces and applies Notion-ready edit instructions for the corresponding API-specification documents.
allowed-tools: Edit(/.claude/skills/reflect-api-change-into-notion/detected-change/**) Edit(/.claude/skills/reflect-api-change-into-notion/reflected-change/**) Bash(rm .claude/skills/reflect-api-change-into-notion/detected-change/detected_*.md) Bash(rm .claude/skills/reflect-api-change-into-notion/reflected-change/*__*__*.md) Edit(/.claude/temp/reflect-api-change-into-notion-prompt-to-*.md) Bash(rm .claude/temp/reflect-api-change-into-notion-prompt-to-*.md) Bash(python3 .claude/skills/reflect-api-change-into-notion/scripts/find_affected_classes.py *)
disallowed-tools: Edit(/.claude/skills/reflect-api-change-into-notion/SKILL.md) Edit(/.claude/skills/reflect-api-change-into-notion/document-format.md) Edit(/.claude/skills/reflect-api-change-into-notion/prompt-template.md)
background: false
context: fork
---

# Preconditions

- This skill only reads source under `src/main/java/` and only writes under its own `detected-change/` and
  `reflected-change/` subdirectories and its own prompt files under `.claude/temp/`, plus Notion pages through the
  `notion-mcp-connector` subagent only; never call a Notion MCP tool directly.
- Read no file under `detected-change/` or `reflected-change/` other than the ones this run writes.
- Read only the part of a class that a fact needs: for a Primary class, the hunks of its unpushed changes and the
  members they reference (an Added class whole); for an Affected class, the members that use the changed members of a
  Primary class, traced along each route of the class with searches for the member names; for any other class, the
  members a fact cites (e.g. the error code constants of a failure cause).
- Issue reads that do not depend on each other as parallel tool calls in one turn, and size each read so that its
  output comes back inline, because an output saved to a file costs a second read.
- `@.claude/skills/reflect-api-change-into-notion/document-format.md` is the finalized, canonical Notion page shape.
  Treat it as read-only — only reference it when composing `## Notion Content` blocks below.

# Target Classes

Resolved per @.claude/documents/guide/git-command-usage-guide.md:

- Primary: section 1, with pathspec `'src/main/java/*.java'` and `--name-only`.
- Termination: if the union of Primary classes is empty, terminate the skill immediately.
- Affected: an `AFFECTED` class of the command below that a changed member of a Primary class reaches along one of its
  routes, counting API-observable behavior. Affected classes are Target Classes too.

  ```bash
  python3 .claude/skills/reflect-api-change-into-notion/scripts/find_affected_classes.py <Primary class path>...
  ```

  - Pass every Primary class in one call, including those outside the mapping table. The docstring of the script
    describes its output. If it prints `ERROR`, report the message and terminate the skill.
  - The script looks up the users of each Primary class by its simple name. From a Primary class under
    `framework/outbound/` other than a JPA entity, it also looks up the interfaces that the class implements, because
    a controller names only the port, and it repeats the lookup from every such class it finds.

# Watched API Surface

A class is kept only if its path is a Cross-cutting file, or falls under a watched root of the "DB → Watched Roots"
table and matches a pattern of the "Layer → Notion Section" table, both below; every other class is dropped (e.g.
`domains/post/**`, `domains/notification/**`, `domains/account/social/**`, and persistence classes under a watched root
are all out of scope). The script applies this filter, reading the patterns from the tables and the Cross-cutting list
below: it prints a kept Primary class as `PRIMARY`, a dropped one as `DROPPED`, and only the kept Affected classes.

- Termination — Post-Filter: if no Target Class is left, terminate immediately. State which Primary classes were dropped
  and why. Do not create a `detected-change` file for an empty set.

# Codebase → Notion Mapping

Every path below is relative to `src/main/java/kr/modusplant/`.

### Layer → Notion Section

A pattern matches the end of a class's path.

| Pattern | Notion section |
|---|---|
| `framework/inbound/web/rest/*RestController.java` | `요청 헤더`/`요청 바디`/`요청 파라미터`(`쿼리 파라미터`/`경로 변수`); jointly with `SecurityConfig`, `## 인증` |
| `usecase/response/**` | `응답(성공)` |
| `adapter/controller/*Controller.java`, `domain/{aggregate,entity,vo}/**`, `exception/*Exception.java` | `응답(실패) 종류` causes |
| `exception/enums/*ErrorCode.java` | `응답(실패) 종류` `상태`/`코드`/`메시지` |

### DB → Watched Roots

A class routes to the row whose watched root holds it, and also to every other row with an endpoint that its change
reaches (e.g. `SecurityErrorCode` on a `일반 인증 인가 API` endpoint). The two `domains/member/**` rows split by
controller: a class routes to each row whose controller uses or returns it.

| Notion DB (literal Korean breadcrumb under `API 명세`) | db-slug | Watched roots | Controller |
|---|---|---|---|
| `회원 API` | `member-api` | `domains/member/**` | `MemberController` |
| `어드민 API` | `admin-api` | `domains/member/**` | `MemberAdminController` |
| `소통 댓글 API` | `comment-api` | `domains/comment/**` | |
| `검색 API` | `search-api` | `domains/search/**` | |
| `인증 인가 API(일반과 소셜에 국한되지 않음)` | `auth-common-api` | `domains/account/identity/**`, `infrastructure/security/exception/**`, `infrastructure/jwt/exception/**` | |
| `일반 인증 인가 API` | `auth-normal-api` | `domains/account/normal/**`, `domains/account/shared/exception/**` | |

### Cross-cutting

These files route to every row with an endpoint that their change reaches:

- `infrastructure/security/SecurityConfig.java` — ground truth for every endpoint's `## 인증` fact, in every
  database.
- `shared/exception/enums/GeneralErrorCode.java` — bean-validation-only failures (a bare `@NotBlank`/`@NotNull` with
  no domain VO behind it) map to `GeneralErrorCode.CONSTRAINT_VIOLATION`/`EMPTY_VALUE` in the `응답(실패) 종류` table,
  not to a domain `*ErrorCode`.

### `## 인증` derivation algorithm

An endpoint is public if its `(HTTP method, path)` matches an entry in `SecurityConfig`'s `PUBLIC_ENDPOINTS` or
`LOCAL_PUBLIC_ENDPOINTS` map. The second map counts because it lists endpoints that exist only under the `local`
profile, so their pages describe the behavior under that profile.

1. If the endpoint is public **and** the method still reads an `@AuthenticationPrincipal` for optional personalization
   (e.g. an anonymous-allowed GET that computes a per-viewer field when a token is present) → `## 인증` =
   `> **선택(Optional)**`.
2. If it is public with no such optional read → omit `## 인증` entirely.
3. Otherwise (the `anyRequest().authenticated()` default applies) → `## 인증` = `> **필수(Required)**`.
4. If the path additionally falls under `/api/admin/**` → note the extra `ADMIN` authority requirement in the `## 인증`
   prose.

# Detected-Change File Format

Path: `detected-change/detected_<RUN_ID>.md`, where `RUN_ID = YYYYMMDD_HHmmss` (from `date +%Y%m%d_%H%M%S` at the moment
the run starts). Files accumulate — never overwrite a prior run's file — except for the same-run pruning and discard
defined in the Workflow section's Coverage Check step. On a same-second collision, append `_2`, `_3`, ... to `RUN_ID`.

Content is **pure codebase fact** — no Notion database/page names, no target-format vocabulary, no "what to change in
Notion" language. One `##` block per changed class:

````markdown
# Detected Code Change — <RUN_ID>

Run ID: <RUN_ID>
Detected At: <ISO 8601 timestamp>
Target Classes: <comma-separated class simple names>

## <fully-qualified class name>

- Change Kind: <Added | Modified | Deleted | Affected (uses a changed class) | Pre-existing gap (not a code change)>
- Layer: <RestController | Response | Controller | Aggregate | Entity | VO | ErrorCode | SecurityConfig>
- Domain/Package: <e.g. domains.comment>
- Endpoints:
  - `<HTTP method> <full path>` (`<REST controller method name>`, `<@Operation summary>`)<mark>
- Facts:
  - <one bullet per literal fact: annotation, signature change, field add/remove, enum constant, etc.>
- Relevant Code Excerpt:
  ```java
  <short excerpt, only the lines the facts above refer to>
  ```
````

- `Endpoints` lists each endpoint that the facts reach. The full path joins the class-level and method-level mappings
  and keeps the path variable names of the code.
- `<mark>` is one of these, or nothing for every other endpoint:
  - `, Added`: the unpushed changes create the endpoint.
  - ``, Moved from `<HTTP method> <full path>` ``: the REST controller method remains, but the unpushed changes replace
    its HTTP method or full path. The mark names the previous endpoint, which does not count as deleted.
- `Endpoints` leaves out these endpoints, so no Notion page is created or edited for them:
  - An endpoint annotated with `@Hidden`, because it is not part of the published API.
  - An endpoint that the unpushed changes delete. Its existing Notion page stays as it is.

Necessary-only: omit any class/section with no actual change; never restate unchanged facts.

# Reflected-Change File Format

Path: `reflected-change/<RUN_ID>__<db-slug>__<page-slug>.md` — one file per Notion page, per run. `<RUN_ID>` **must
equal** the `detected-change` file's `RUN_ID` it was derived from — this is the only linkage between the two
directories. Never derive a reflected-change file from any `detected-change` file other than the one matching its own
`RUN_ID`. Every `## Provenance` entry must name its source class by fully-qualified name.

`<page-slug>` is the REST controller method name in kebab-case (e.g. `gatherByPost_v2` → `gather-by-post-v2`). On a
collision within the same run and `<db-slug>`, append `-2`, `-3`, ... to it.

The endpoint identifies the page, because a page title can differ from the `@Operation` summary. Never guess a title.

```markdown
# Reflected Notion Change — <RUN_ID>

Run ID: <RUN_ID>
Source Detected-Change File: detected-change/detected_<RUN_ID>.md
Target Notion Database: <literal Korean DB name>
Target Endpoint: <HTTP method> <full path>
Previous Endpoint: <HTTP method> <full path — only when the endpoint is marked `Moved from`>
Notion Page State: <New (create), if the endpoint is marked `Added` | Existing (fetch before editing), otherwise>
New Page Title: <`@Operation` summary — only when the state is New>
Change Summary: <one sentence>
Note: <optional, one line — only when this page's apply procedure deviates from the workflow in
  `prompt-template.md`, e.g. an already-present-but-empty heading, or existing content to leave
  untouched unless redundant>

## Notion Content

<the literal document-format.md-shaped fragment(s) to add/replace — real heading text, real table
columns in canonical order, `필수`/`선택` not `required`/`optional`; `None` if a `Moved from` endpoint
changes nothing else>

## Provenance

- <each fact above> ← `<fully-qualified class name>`: <the specific bullet it came from>
```

# Workflow

1. Resolve Target Classes → apply the Watched API Surface filter → run the Termination checks.
2. Write exactly one `detected-change/detected_<RUN_ID>.md` covering every remaining class.
3. For every endpoint listed under `Endpoints` whose Notion page those classes touch (per the mapping table), write one
   `reflected-change/<RUN_ID>__<db-slug>__<page-slug>.md`, derived only from the detected-change file just written in
   step 2.
4. Coverage Check — for every class section (`##` block) in the detected-change file, check whether any reflected-change
   file written in step 3 cites that class's fully-qualified name in its `## Provenance`:
   - A class section with zero citations produced no Notion-observable change this run: edit it out of the
     detected-change file and drop the class from the file's `Target Classes` line.
   - If this empties the detected-change file of every class section, delete the file via the scoped `rm` and terminate
     the run — do not proceed to step 5.
5. Call `notion-mcp-connector` once with @.claude/skills/reflect-api-change-into-notion/prompt-template.md, listing
   each affected page's latest reflected-change file by `RUN_ID`, wait for its result in the same turn, then handle it:
   - `SUCCEEDED`: report the returned summary of Notion changes. If it reports that no page was changed, delete this
     run's detected-change file and every reflected-change file of this run via the scoped `rm`.
   - `FAILED`: report the returned cause and the Notion changes already made, then terminate the run.
6. Delete the prompt file written in step 5. A termination in step 5 runs this step first.

# Hard Constraints

- Never fabricate a fact not present in the actual source code or the current Notion page content.
- Every reflected-change file is self-contained: it must be understandable and appliable without re-reading the
  detected-change file, beyond citing it for provenance.
