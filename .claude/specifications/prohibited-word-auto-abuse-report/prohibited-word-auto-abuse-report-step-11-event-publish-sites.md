# Step 11: Inspected Events and Publish Sites

Expands `prohibited-word-auto-abuse-report-implementation.md`.

## 1. Purpose

Adds the inspected events, publishes them from the post and comment write paths, and masks post titles and
bodies on the post write path. Because a post title is limited to 60 characters, it also sizes each mask so that masking
never lengthens a text. Because a post's title and body reach one detection here first, it also makes the score
and the matched-word count tell the texts of one write apart. It is separate from the listener because it adds no
detection call. An event without a listener is a no-op, so this step can merge before step 12.

---

## 2. Scope

- **Inspection targets**: `PostController.createPost` and `updatePost` publish a post event only when `isPublished`
  (§4.2), and `CommentController.register` and `updateContent` publish a comment event (§4.3); a write with matches
  and an update without matches both publish an inspected event, and a create or register without matches publishes
  nothing (§4.1).
- **Masking**: `PostController.createPost` and `updatePost` mask `title` and `contentText` of every `PostRequest`,
  published or draft, with `inspectProhibitedWord` before building the post (§4.2).
- **Masking**, the mask length: `ProhibitedWordHolder` replaces each run of matches with one to three `*` by the
  length of its keywords, in every text it masks (§4.5).
- **Report decision**, the texts of one write scored together: `detectProhibitedWord` and
  `ProhibitedWordDetectionResult` take the matches of each text as their own list and count an occurrence per text,
  and `AutoAbuseReportJpaStore` counts matched words per text (§4.4).

---

## 3. Structure Design

### 3.1 Component Flow

```
PostController.createPost/updatePost (method-level @Transactional)
 ├→ ProhibitedWordHolder.inspectProhibitedWord(title), inspectProhibitedWord(contentText)
 │ → build the post from the masked texts; keep the matches of each text as its own list
 ├→ postRepository.save(post) → PostId # PostRepositoryJpaAdapter
 └→ publish decision by isPublished and the matches of both texts
  ├[isPublished, with matches or by updatePost]→ PostProhibitedWordMatchInspectedEvent.create(postUlid, matches)
  │ → ApplicationEventPublisher # matches: [title's, body's]
  └[draft, or createPost without matches]→ stop
CommentController.register/updateContent (class-level @Transactional)
 ├→ ProhibitedWordHolder.inspectProhibitedWord(content) → save the masked content
 └→ publish decision by the matches
  ├[matches, or updateContent]→ CommentProhibitedWordMatchInspectedEvent.create(postUlid, path, matches)
  │ → ApplicationEventPublisher
  └[register without matches]→ stop
 ↓ after commit
AFTER_COMMIT listeners (none until step 12)
ProhibitedWordHolder.detectProhibitedWord(matches per text)
 └[enabled = true]→ ProhibitedWordDetectionResult.of(matches per text, properties) # grouped by text, keyword, span
AutoAbuseReportJpaStore → matched words counted by text and span
```

### 3.2 Package Structure

- `infrastructure/prohibitedword/`
  - `ProhibitedWordHolder` — existing; `maskProhibitedWord` and `inspectProhibitedWord` size each mask by the keywords
    it covers (§4.5); `detectProhibitedWord` takes the matches of each text as its own list (§4.4)
  - `ProhibitedWordDetectionResult` — existing; `of` groups the matches by text as well as by keyword and span (§4.4)
- `infrastructure/prohibitedword/persistence/jpa/repository/`
  - `AutoAbuseReportJpaStore` — existing; counts a keyword's occurrences by text and span (§4.4)
- `domains/post/adapter/controller/`
  - `PostController` — existing; masks `title` and `contentText` with `inspectProhibitedWord`, and publishes
    `PostProhibitedWordMatchInspectedEvent` after the save (§4.2)

### 3.3 Step-Specific Changes

#### 3.3.1 Claude Document Changes

| Document | Section | Change |
|---|---|---|
| `documents/policy/prohibited-word-filtering-policy.md` | §1 | Post title and body (create and update, whether `isPublished` is true or false) join the table as masked by `PostController`, and are removed from the closing sentence's inputs stored as submitted |
| `documents/policy/prohibited-word-filtering-policy.md` | Header | `inspectProhibitedWord`, which masks as `maskProhibitedWord` does and also returns the matches, joins `maskProhibitedWord` and `NicknameValidator` as an entry point |
| `documents/policy/prohibited-word-filtering-policy.md` | §2.1 | A mask is `*`, `**`, or `***` by the sum of the keyword lengths in its run, and never longer than the run |
| `documents/policy/prohibited-word-filtering-policy.md` | §3.1 | Register and content update mask the content with `inspectProhibitedWord` |
| `documents/policy/prohibited-word-filtering-policy.md` | New §3.5 Post (`PostController`), before Stored Nicknames, which becomes §3.6 | Create and update mask the title and body with `inspectProhibitedWord` before the save |
| `documents/policy/prohibited-word-auto-abuse-report-policy.md` | Header | The inspected event publish sites of `CommentController` and `PostController` join the flows it applies to, and the header states that no listener handles the inspected events, beside the statement that no flow calls `detectProhibitedWord` |
| `documents/policy/prohibited-word-auto-abuse-report-policy.md` | §1.1 Score | Matches that share one keyword and one span count once only within one text, so the texts of one write never merge an occurrence |
| `documents/policy/prohibited-word-auto-abuse-report-policy.md` | §2 Known Issues | Removed, since its only entry, the merge of matches across texts, is resolved |
| `documents/policy/prohibited-word-auto-abuse-report-policy.md` | New §2 Inspected Event Publishing, §2.1 Comment (`CommentController`), in place of Known Issues | After the save, a register or content update with matches and a content update without matches publish `CommentProhibitedWordMatchInspectedEvent` with the matches, possibly none, and a register without matches publishes nothing |
| `documents/policy/prohibited-word-auto-abuse-report-policy.md` | New §2.2 Post (`PostController`) | After the save, a published create with matches and every published update publish `PostProhibitedWordMatchInspectedEvent` with the matches of the title and the body, one list per text, possibly none, while a published create without matches and drafts publish nothing |
| `documents/policy/prohibited-word-auto-abuse-report-policy.md` | §3 Glossary | **Inspected event**, **Published post, draft** |

---

## 4. Technical Details

### 4.1 Events

| Event | Fields | Published by |
|---|---|---|
| `PostProhibitedWordMatchInspectedEvent` | `postUlid`, `matches` | A published create whose title and body have one or more matches, and every published update |
| `CommentProhibitedWordMatchInspectedEvent` | `postUlid`, `path`, `matches` | A register whose content has one or more matches, and every content update |

- The events sit in `infrastructure/prohibitedword/event/` rather than in a domain's `domain/event/`, because they
  carry `ProhibitedWordMatch`, and the domain layer depends on no infrastructure class.
- `matches` is a `List<List<ProhibitedWordMatch>>` holding, per text, the matches that `inspectProhibitedWord` returns:
  the title's and the body's for a post, the content's for a comment. `create(...)` accepts lists that are all empty,
  which an update without matches carries, and validates the identifiers.

### 4.2 Post Publish Sites

| Site | Change |
|---|---|
| `PostController.createPost` | Mask `title` and `contentText` of `PostRequest` with `inspectProhibitedWord` before building the post, and, when `isPublished` and either text has matches, publish `PostProhibitedWordMatchInspectedEvent` after `postRepository.save` |
| `PostController.updatePost` | Same, except that the event is published whenever `isPublished`, even when neither text has matches |

- Drafts are masked but not inspected, because they are visible only to their author. A published post cannot return
  to draft, so an inspected post never leaves the inspected scope.
- `Post.createPublished` leaves `postId` null, and `PostEntity.ulid` is generated by `@UlidGenerator` on persist, while
  `PostRepository.save` returns `void`. `save` therefore returns the saved `PostId`, because `createPost` has no other
  way to name the post it publishes, and the universally unique lexicographically sortable identifier (ULID) is
  known only after the persist.
- `PostController` injects neither `ApplicationEventPublisher` nor `ProhibitedWordHolder` yet, so it gains both.

### 4.3 Comment Publish Sites

- `CommentController` already injects `ApplicationEventPublisher`, and its two `maskProhibitedWord` calls become
  `inspectProhibitedWord` calls. Register publishes `CommentProhibitedWordMatchInspectedEvent` next to
  `CommentRegisterEvent` only with matches, and `updateContent` publishes it after saving the masked content, with
  matches or without.
- The idempotent early return of register publishes nothing.

### 4.4 Per-Text Scoring

- `detectProhibitedWord` and `ProhibitedWordDetectionResult.of` take a `List<List<ProhibitedWordMatch>>`, one list per
  text, and the result holds the matches in that form. `of` groups by the text's index as well as by keyword and
  original span, because each text's original spans start at 0 and the same keyword at the same span of a title and a
  body would otherwise count once.
- `AutoAbuseReportJpaStore` counts a keyword's occurrences as its distinct (text index, original span) pairs,
  so the count agrees with the score.

### 4.5 Mask Length

- `mask` gives each run of overlapping or adjacent original spans one mask whose length is the smallest of 3, the sum
  of the keyword lengths in code points, and the length of the run in code points. The sum counts matches that share one
  keyword and one original span once, and leaves out the `LINE_INITIAL` matches, which are not masked.
- The run length bounds the mask, because overlapping keywords add their shared characters twice, and one character of
  the original text can normalize to several. Without the bound, a title within the 60-character limit of `PostContent`
  could exceed it after masking and be rejected.

---

## 5. Other Implementation Requirements

- When the step is done, post titles and bodies are stored masked, masking never lengthens a text, the two events are
  published from their sites, no listener handles them yet, and the same keyword at the same span of a title and a
  body counts twice.
