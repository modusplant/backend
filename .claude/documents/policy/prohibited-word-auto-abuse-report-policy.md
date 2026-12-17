# Prohibited Word Auto Abuse Report Policy

Policy that defines how the matches of user input are analyzed for auto abuse reporting, which writes
publish them, how the decision is reflected in auto abuse reports, and how the abuse-report dashboards display it.

Applies to every flow that reaches the `analyzeProhibitedWord` method of `ProhibitedWordHolder`
(`infrastructure/prohibitedword/ProhibitedWordHolder`), which the inspected event handlers of
`ProhibitedWordAutoAbuseReportEventListener` call, to the writes of `CommentController` and `PostController` that
publish an inspected event, and to the post and comment abuse-report dashboard responses of `MemberAdminRestController`.

---

## Parent Document

- `.claude/documents/term/text-normalization-term.md` — the original text term (§1)
- `.claude/documents/term/prohibited-word-abuse-report-term.md` — the abuse report, analysis time, auto abuse report,
  auto marking, auto unmarking, auto-only row, and dashboard row terms (§1)
- `.claude/documents/policy/prohibited-word-matching-policy.md` — the dictionary with its severities (§1), the matches
  that the score counts, the line-initial ones included (§2), and the prohibited word and keyword terms (§3)
- `.claude/documents/policy/abuse-report-policy.md` — the separation of auto abuse reports from abuse reports (§1), and
  the admin decision that the reflection keeps except on an auto-only row it deletes (§2)

---

## 1. Analysis

### 1.1 Score

- The score adds, in match order, the largest severity among the matches that share one keyword and one span of the
  original text, and stops once the sum reaches the score limit. An analysis is reportable when its score reaches the
  threshold.
- One occurrence counts once however many prohibited words share its keyword. Matches that share one keyword and one
  span count once only within one text, so the texts of one write never merge an occurrence.
- The score counts every match, those formed by the first characters of lines included.
- The matches of several texts of one write (a post's title and body) share one score and one score limit. Each text is
  matched on its own, so a prohibited word split across the end of one text and the start of the next is not matched.
- A score at or above the score limit tells only that the limit was reached, not the full sum.

| Property | Initial value | Meaning |
|---|---|---|
| `app.prohibited-word.auto-abuse-report.threshold` | `3` | Minimum score of a reportable analysis |
| `app.prohibited-word.auto-abuse-report.score-limit` | `30` | Score at which summing stops, so a text with very many matches is not summed to the end |
| `app.prohibited-word.auto-abuse-report.enabled` | `true` | Kill switch of analysis |

### 1.2 Kill Switch

- With `enabled = false`, `ProhibitedWordAutoAbuseReportEventListener` is not registered, so an inspected event has no
  handler: no analysis runs, and no auto abuse report or dashboard row is written or deleted. The engine keeps
  matching for every flow other than analysis, and the writes keep publishing inspected events.
- The property is read at application startup, so a change takes effect after a restart.
- A missing property, a threshold or score limit below 1, or a score limit below the threshold fails application
  startup, because each would turn analysis off silently or make every analysis reportable or none.

---

## 2. Inspected Event Publishing

### 2.1 Comment (`CommentController`)

After the save, a register with matches and every content update publish `CommentProhibitedWordMatchInspectedEvent`
with the matches of the content, possibly none, and whether the saved content holds a mask character. A register without
matches publishes nothing.

### 2.2 Post (`PostController`)

After the save, a create with matches and every update publish `PostProhibitedWordMatchInspectedEvent` with the matches
of the title and the body, one list per text, possibly none, and whether the saved title or body holds a mask character.
A create without matches publishes nothing.

A draft publishes as a published post does, because masking a draft replaces its prohibited words, so publishing it
later finds no match of them.

---

## 3. Auto Abuse Report Reflection

### 3.1 Targets and Decision

The title and body of a published post or a draft, on create and update, and the content of a comment, on register and
update, get an auto abuse report when the analysis of the write is reportable. Nothing is blocked or given Hidden
processing.

An analysis is reflected by its analysis time, its outcome, and whether the saved text holds a mask character:

| Analysis | Reflection |
|---|---|
| With an earlier analysis time than the stored auto abuse report | Dropped |
| Reportable | Writes or overwrites the auto abuse report and gives the dashboard row auto marking, inserting an auto-only row when the target has no dashboard row |
| Clean, with a mask character in the saved text | Changes nothing, so a stored auto abuse report keeps its score and analysis time, and its dashboard row stays as it is |
| Clean, without a mask character in the saved text | Deletes the stored auto abuse report, if any, and with it the auto-only row, or gives a dashboard row with abuse reports auto unmarking |

The saved text, not the submitted one, decides, because masking also leaves a mask character for a prohibited word that
the write adds. A mask character keeps the auto abuse report, because saving a masked text again finds no match, so only
a text without one shows that the author removed the masked words.

Three gaps of these rules are accepted:
- A mask character that the author typed for another purpose (`3*4`) also keeps a stored auto abuse report. It never
  creates one.
- An earlier reportable analysis written after a clean one is reflected, because the clean one left no auto abuse
  report to compare with.
- An older write analyzed after a newer one overwrites the newer one's result until the next write of the target,
  because the analysis time follows the order of analysis, not of the writes.

### 3.2 Timing (`ProhibitedWordAutoAbuseReportEventListener`)

- An inspected event is handled asynchronously after the write commits, so an analysis neither delays nor rolls back the
  write.
- The handling runs inside the `adminSemaphore` bulkhead, which the dashboard reflection of abuse reports shares. An
  analysis that times out or is interrupted while waiting for the bulkhead is dropped with an error log and not
  retried.
- A target that no longer exists gets no auto abuse report.

### 3.3 Dashboard Display

- The post abuse-report dashboard response carries `isPublished`, read from the post itself, because a dashboard row can
  belong to a draft.
- The post and comment abuse-report dashboard responses carry `isAutoDetected` and `autoDetectedAt`. `autoDetectedAt` is
  the analysis time of the latest reportable analysis, and null on a row without auto marking.
- `firstReportedAt`, `lastReportedAt`, and `displayTimestamp` are null on an auto-only row.

---

## 4. Glossary

- **Analysis**: The process that decides by the score of its matches whether one write gets an auto abuse report
- **Score limit**: The score at which summing an analysis's severities stops
  (`app.prohibited-word.auto-abuse-report.score-limit`)
- **Reportable analysis, clean analysis**: An analysis whose score reaches the threshold, or one whose score stays
  below it
- **Inspected event**: `PostProhibitedWordMatchInspectedEvent` or `CommentProhibitedWordMatchInspectedEvent`, which
  carries the matches of a write, possibly none, and whether its saved text holds a mask character to analysis
- **Mask character**: `*`, which masking saves in place of a matched prohibited word
- **Published post, draft**: A post visible to every member, or a post visible only to its author
  (`isPublished = false`)
- **Bulkhead**: A semaphore that caps how many tasks of one kind run at once, so they cannot exhaust the shared
  connection pool
- **Hidden processing**: Making a whole post or comment invisible to other members, as distinct from masking, which
  covers only the matched characters
