# Step 09: Scoring and Properties

Expands `prohibited-word-auto-report-implementation.md`.

## 1. Purpose

Makes masking return the engine's matches, turns matches into a score and an auto-report decision, binds the
threshold, score limit, and kill switch, and constrains every prohibited word's severity to the values the score uses.
It is a separate step because masking and nickname rejection use matches without a score, while only content
auto-reporting uses the score. No flow calls the new methods until steps 11 and 12, so the auto-report policy that this
step creates states the score and also that no flow calls the detection.

---

## 2. Scope

- **Report decision**, the score against a configurable threshold: `ProhibitedWordHolder.inspectProhibitedWord`
  returns the matches that masking finds (§4.3), each carrying the keyword that matched (§4.4),
  `ProhibitedWordDetectionResult` computes the score and the decision from them (§4.1),
  `ProhibitedWordAutoReportProperties` binds the threshold, the score limit, and the kill switch (§4.2), and a `CHECK`
  constraint keeps every prohibited word's severity at 1 or more (§3.3.1).

---

## 3. Structure Design

### 3.1 Component Flow

```
ProhibitedWordAutoReportProperties ← app.prohibited-word.auto-report (application.yml), validated at binding
ProhibitedWordHolder.maskProhibitedWord(text)
 └→ ProhibitedWordEngine.match(text) → masking of the matches → masked text
ProhibitedWordHolder.inspectProhibitedWord(text)
 └→ ProhibitedWordEngine.match(text) → masking of the matches → ProhibitedWordInspection (masked text, matches)
ProhibitedWordHolder.detectProhibitedWord(matches)
 ├[enabled = false]→ ProhibitedWordDetectionResult.DISABLED # isDisabled() true: neither reportable nor clean
 └[enabled = true]→ ProhibitedWordDetectionResult.of(matches, ProhibitedWordAutoReportProperties) → score, isReportable()
```

### 3.2 Package Structure

- `infrastructure/prohibitedword/`
  - `ProhibitedWordHolder` — existing; `inspectProhibitedWord(text)` returns the masked text and the matches of one
    engine scan, and `detectProhibitedWord(matches)` returns the result of one detection of the given
    matches (§4.3)
  - `ProhibitedWordInspection` — record of the masked text and the matches of one text (§4.3)
  - `ProhibitedWordMatch` — existing; `keyword` holds the keyword that the engine found for the match (§4.4)
  - `ProhibitedWordAutoReportProperties` — record bound to `app.prohibited-word.auto-report` and validated at binding
    (§4.2)
  - `ProhibitedWordDetectionResult` — `of(matches, properties)` scores the matches and decides `isReportable()`;
    `DISABLED` is the one result of every disabled detection, whose `isDisabled()` is true (§4.1, §4.3)

### 3.3 Step-Specific Changes

#### 3.3.1 Storage

`schema/V7.5.8__Add_severity_check_to_prohibited_word.sql` adds `CHK_PROHIBITED_WORD_SEVERITY CHECK (severity >= 1)`
to `prohibited_word`, taking the next free version after `V7.5.7`. The score assumes positive severities, and the
`severity` column has no other range constraint, so the constraint guarantees them and no code checks a severity at
runtime.

#### 3.3.2 Claude Document Changes

| Document | Section | Change |
|---|---|---|
| `documents/policy/prohibited-word-matching-policy.md` | §1 Dictionary | An entry rule that a prohibited word's `severity` is 1 or more, which `CHK_PROHIBITED_WORD_SEVERITY` enforces |
| `documents/policy/prohibited-word-matching-policy.md` | Parent Document | The original text and view's text terms join the terms taken from `.claude/documents/term/text-normalization-term.md` |
| `documents/policy/prohibited-word-matching-policy.md` | §3 Glossary | **Word's text in a view**, and **Keyword**, which covers the keywords of allowed words as well as those of prohibited words |
| `documents/policy/prohibited-word-auto-report-policy.md` | New document | Titled `Prohibited Word Auto-Report Policy`; the header says the policy defines how the matches of user input are scored and decided for auto-reporting, applies to every flow that reaches the `detectProhibitedWord` method of `ProhibitedWordHolder`, and states that no flow calls `detectProhibitedWord` |
| `documents/policy/prohibited-word-auto-report-policy.md` | Parent Document | `.claude/documents/term/text-normalization-term.md` — the original text term (§1); `.claude/documents/policy/prohibited-word-matching-policy.md` — the dictionary with its severities (§1), the matches that the score counts, the line-initial ones included (§2), and the prohibited word and keyword terms (§3) |
| `documents/policy/prohibited-word-auto-report-policy.md` | §1 Detection, §1.1 Score | The score of §4.1 and its three properties with their initial values, in the policy's own sentences: one occurrence counts once however many prohibited words share its keyword, the score counts every match, those formed by the first characters of lines included, the matches of several texts of one write share one score and one score limit, a prohibited word split across two texts is not matched, and a score at or above the score limit tells only that the limit was reached |
| `documents/policy/prohibited-word-auto-report-policy.md` | §1.2 Kill Switch | With `enabled = false`, a detection is disabled, neither reportable nor clean, while the engine keeps matching for every flow other than detection; a missing property, a threshold or score limit below 1, or a score limit below the threshold fails startup |
| `documents/policy/prohibited-word-auto-report-policy.md` | New §2 Known Issues, before Glossary, which becomes §3 | Matches of different texts of one write that share one keyword and the same span of their own original texts count as one occurrence, because the score groups matches by keyword and span without telling the texts apart; to be resolved later |
| `documents/policy/prohibited-word-auto-report-policy.md` | §3 Glossary | **Detection**, the process that decides whether to auto-report one write by the score of its matches, **Score limit**, **Reportable detection, clean detection**, and **Disabled detection** |

---

## 4. Technical Details

### 4.1 Scoring

`ProhibitedWordDetectionResult.of` groups the matches by keyword and original span, and adds the largest severity of
each group in match order, stopping once the sum reaches the score limit:

```
score = Σ over (keyword, originalStart, originalEnd) groups, until score ≥ scoreLimit ( max severity in the group )
isReportable = score ≥ threshold
```

- Prohibited words that share a keyword all match the span of one keyword match, and the engine deduplicates only the
  matches of one prohibited word, so without the grouping one occurrence would count once per such word.
- The grouping does not tell the texts of one write apart, so matches of different texts that share one keyword and
  the same span count once. Step 11 resolves this, where a post's title and body are first scored together.

| Property | Initial value | Meaning |
|---|---|---|
| `app.prohibited-word.auto-report.threshold` | `3` | Minimum score to auto-report |
| `app.prohibited-word.auto-report.score-limit` | `30` | Score at which summing stops, so a text with very many matches is not summed to the end |
| `app.prohibited-word.auto-report.enabled` | `true` | Kill switch for detection (masking stays on) |

- A score at or above `scoreLimit` therefore tells only that the sum reached the limit, not the full sum.
- `ProhibitedWordDetectionResult` is a `final` class with a private constructor rather than a record, because a record's
  canonical constructor cannot be private, and only `of` and `DISABLED` create instances; it holds the matches,
  `score`, `isReportable`, and `isDisabled`.

### 4.2 Properties and Validation

- `ProhibitedWordAutoReportProperties` binds the properties above with `@ConfigurationProperties` and `@Validated`:
  `enabled`, `threshold`, and `scoreLimit` are `@NotNull` boxed types, and `threshold` and `scoreLimit` are
  `@Positive`, so a missing key or a value below 1 fails startup. A primitive would bind a missing key to `false` or
  `0` without failing, which turns detection off silently.
- An `@AssertTrue` method fails startup when `scoreLimit` is below `threshold`, because summing would then stop before
  the threshold and no text would be reportable; it returns true when either value is null, leaving that failure to
  `@NotNull`.
- The values are validated at binding because they come from outside the compiled code (`application*.yml`,
  environment variables, and the AWS Systems Manager (SSM) Parameter Store in `dev` and `prod`) and can differ per
  deployment, so no invariant of the code guarantees them: a threshold of 0 would make every inspected event
  reportable, an update without matches included.
- `application.yml` gets the initial values in an `app.prohibited-word.auto-report` block next to the existing
  `app.semaphore` block.

### 4.3 `ProhibitedWordHolder.inspectProhibitedWord` and `detectProhibitedWord`

- `maskProhibitedWord` and `inspectProhibitedWord` each call `ProhibitedWordEngine.match` once and share a private
  method that masks a text by given matches, so `maskProhibitedWord` builds no `ProhibitedWordInspection`. A null or
  blank text is returned unchanged, and `inspectProhibitedWord` returns no matches for it.
- The masking leaves the original spans of `LINE_INITIAL` matches unmasked, as `maskProhibitedWord` does, while the
  matches that `inspectProhibitedWord` returns include them, so the score also counts the prohibited words that the
  masking leaves visible.
- `detectProhibitedWord` scores the matches it gets once, so the pooled matches of several texts (a post's title and
  body) share one score and one score limit, with the gap of §4.1. Each text is still scanned by its own
  `inspectProhibitedWord` call, so a prohibited word split across the end of one text and the start of the next is not
  matched.
- With `enabled = false` it returns `ProhibitedWordDetectionResult.DISABLED`, a `static final` instance shared by every
  call, whose `isDisabled()` is true, so the step 12 listener writes and deletes nothing instead of treating the text
  as clean; masking and nickname checks keep using the engine.

### 4.4 Matched Keywords

- `ProhibitedWordEngine.match` passes the keyword of each keyword match, `keywordMatch.keyword()`, to the new `keyword`
  component of `ProhibitedWordMatch`, so no keyword is computed again.
- The deduplication of one prohibited word's overlapping matches stays as it is, so a kept match carries the keyword of
  the view it was kept from.

---

## 5. Other Implementation Requirements

- When the step is done, the application starts with the new properties, the migration rejects a prohibited word whose
  severity is below 1, `maskProhibitedWord` masks as before, and nothing calls `inspectProhibitedWord` or
  `detectProhibitedWord` yet.
