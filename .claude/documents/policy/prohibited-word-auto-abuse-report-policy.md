# Prohibited Word Auto Abuse Report Policy

Policy that defines how the matches of user input are scored and decided for auto abuse reporting, and which writes
publish them.

Applies to every flow that reaches the `detectProhibitedWord` method of `ProhibitedWordHolder`
(`infrastructure/prohibitedword/ProhibitedWordHolder`), and to the writes of `CommentController` and `PostController`
that publish an inspected event. No flow calls `detectProhibitedWord`, and no listener handles the inspected events.

---

## Parent Document

- `.claude/documents/term/text-normalization-term.md` — the original text term (§1)
- `.claude/documents/policy/prohibited-word-matching-policy.md` — the dictionary with its severities (§1), the matches
  that the score counts, the line-initial ones included (§2), and the prohibited word and keyword terms (§3)

---

## 1. Detection

### 1.1 Score

- The score adds, in match order, the largest severity among the matches that share one keyword and one span of the
  original text, and stops once the sum reaches the score limit. A detection is reportable when its score reaches the
  threshold.
- One occurrence counts once however many prohibited words share its keyword. Matches that share one keyword and one
  span count once only within one text, so the texts of one write never merge an occurrence.
- The score counts every match, those formed by the first characters of lines included.
- The matches of several texts of one write (a post's title and body) share one score and one score limit. Each text is
  matched on its own, so a prohibited word split across the end of one text and the start of the next is not matched.
- A score at or above the score limit tells only that the limit was reached, not the full sum.

| Property | Initial value | Meaning |
|---|---|---|
| `app.prohibited-word.auto-abuse-report.threshold` | `3` | Minimum score of a reportable detection |
| `app.prohibited-word.auto-abuse-report.score-limit` | `30` | Score at which summing stops, so a text with very many matches is not summed to the end |
| `app.prohibited-word.auto-abuse-report.enabled` | `true` | Kill switch of detection |

### 1.2 Kill Switch

- With `enabled = false`, a detection is disabled, neither reportable nor clean, while the engine keeps matching for
  every flow other than detection.
- A missing property, a threshold or score limit below 1, or a score limit below the threshold fails application
  startup, because each would turn detection off silently or make every detection reportable or none.

---

## 2. Inspected Event Publishing

### 2.1 Comment (`CommentController`)

After the save, a register with matches and every content update publish `CommentProhibitedWordMatchInspectedEvent`
with the matches of the content, possibly none. A register without matches publishes nothing.

### 2.2 Post (`PostController`)

After the save, a published create with matches and every published update publish
`PostProhibitedWordMatchInspectedEvent` with the matches of the title and the body, one list per text, possibly none. A
published create without matches and every write of a draft publish nothing.

---

## 3. Glossary

- **Detection**: The process that decides by the score of its matches whether one write gets an auto abuse report
- **Score limit**: The score at which summing a detection's severities stops
  (`app.prohibited-word.auto-abuse-report.score-limit`)
- **Reportable detection, clean detection**: A detection whose score reaches the threshold, or one that is neither
  reportable nor disabled
- **Disabled detection**: The detection of every write while the kill switch is off, which decides nothing
- **Inspected event**: `PostProhibitedWordMatchInspectedEvent` or `CommentProhibitedWordMatchInspectedEvent`, which
  carries the matches of a write, possibly none, to detection
- **Published post, draft**: A post visible to every member, or a post visible only to its author
  (`isPublished = false`)
