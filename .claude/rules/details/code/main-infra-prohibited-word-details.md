---
paths:
  - "src/main/java/kr/modusplant/infrastructure/prohibitedword/**"
---

# Main Infra Prohibited Word Details

## Parent Document

- `.claude/documents/term/text-normalization-term.md`
- `.claude/documents/term/prohibited-word-abuse-report-term.md`
- `.claude/rules/convention/data/data-prohibited-word-convention.md`
- `.claude/documents/policy/abuse-report-policy.md`
- `.claude/documents/policy/prohibited-word-policy.md`
- `.claude/documents/tech-stack/bulkhead-pattern-implementation.md`

---

## 1. Package Structure

- `ProhibitedWordEngine` — per-view tries over the keywords of prohibited words and allowed words; returns the
  keyword matches that §4 and §5 keep
- `ProhibitedWordAnalyzer` — performs the analysis of one write
- `ProhibitedWordHolder` — entry point of the engine and the analyzer for inspection, masking, and analysis
- `ProhibitedWordAutoAbuseReportEventListener` — analyzes the matches of an inspected event and reflects the analysis
  through `AutoAbuseReportJpaStore`
- `AutoAbuseReportJpaStore` — reflects one analysis, and whether the saved text holds a mask character, in the auto
  abuse report and the dashboard row of its target

---

## 2. Keywords and Tries

The keyword of a word for a view is not always the word's text in that view:

| View | Keyword |
|---|---|
| Lightly normalized view | The lightly normalized text, for every word |
| Aggressively normalized view | The lightly normalized text, only for a word whose aggressively normalized text equals its lightly normalized text |
| Syllable normalized view | The lightly normalized text, only for a word that has an aggressively normalized view keyword and whose syllable normalized text equals its lightly normalized text |
| Keystroke normalized view | The keystroke normalized text, only for an allowed word or a `HANGUL` prohibited word that has an aggressively normalized view keyword |
| Line-initial normalized view | The lightly normalized text, for every word |

- Each view has a prohibited-word trie and an allowed-word trie: ICU4J `CharsTrie`s whose keys are the view's keywords
  of the prohibited words and of the allowed words, respectively.
- A keyword match of the prohibited-word trie is a match of every prohibited word with that keyword.
- A word whose lightly normalized text is empty has no keyword; such a prohibited word also skips the script check of
  `create` (§3).

---

## 3. Class Responsibilities

**`ProhibitedWordEngine`** — built once at application startup from the `prohibited_word` and `allowed_word` tables:
- `create` normalizes every word into its keywords for each view and builds the tries of each view from them once (§2).
  It fails listing every prohibited word whose `script` differs from the one that the data convention derives from its
  lightly normalized text, which `ProhibitedWordScript.of` implements.
- `match` builds the five views of the original text, searches each view's text with that view's tries, and returns a
  match for each keyword match of a prohibited word that §4 and §5 keep.
- A search walks a trie from every code-unit index of the view's text, with no case folding. Each keyword the
  walk reaches yields a keyword match, and overlapping keyword matches are all kept. Each search creates its own
  `CharsTrie` from the serialized trie that `create` builds, because a `CharsTrie` holds its walk state.

**`ProhibitedWordHolder`**:
- `maskProhibitedWord` forms the runs of matches from their original spans, measures every length in code points, and
  takes one distinct (keyword, original span) pair as one keyword at one place.
- `inspectAndMaskProhibitedWord` inspects the text with one `match` call, masks it as `maskProhibitedWord` does, and
  keeps the matches; a `null` or blank text gives itself and no matches.

**`ProhibitedWordAnalyzer`**:
- `analyze` groups the matches by text, keyword, and original span to find the shared occurrences, and sums their
  severities in match order until the sum reaches the score limit. The analysis time is the time at which it creates
  the result.

---

## 4. Validity Rules

`match` keeps a keyword match of a prohibited word only when every rule for its view holds:

| Rule | Applies to | Keeps the keyword match when |
|---|---|---|
| Allowed word | Every view | Its range lies within the range of no keyword match of an allowed word in the same view (`시발점`) |
| Token alignment | Aggressively normalized, syllable normalized, and keystroke normalized views | Its lightly normalized span contains no whitespace, or starts at the start of a token and ends at the end of a token (`시발` matches in `시 발 놈`, not in `검사 시 발생`) |
| ASCII lowercase run | Keystroke normalized view | Its lightly normalized span covers each ASCII lowercase run of the lightly normalized text that it overlaps (no `시발` match in `atlqkfb`) |
| Line-initial | Line-initial normalized view | The prohibited word's lightly normalized text has 2 or more code points |

---

## 5. Deduplication

Among the keyword matches that pass §4, those of the same `ProhibitedWord` whose original spans overlap count once. The
kept one comes from the first view in the order: lightly normalized, aggressively normalized, syllable normalized,
keystroke normalized, line-initial normalized; within one view, it is the one with the smallest start index in the
view's text. Two different prohibited words whose original spans overlap both stay.

---

## 6. Auto Abuse Report Reflection

**Configuration**:
- `threshold` and `score-limit` hold the threshold and the score limit of an analysis, and `enabled` is its kill switch.
- A missing property, a `threshold` or `score-limit` below 1, or a `score-limit` below the `threshold` fails application
  startup.
- With `enabled = false`, `ProhibitedWordAutoAbuseReportEventListener` is not registered, while the writes keep
  publishing inspected events. The change takes effect after a restart.

**Timing**:
- An inspected event is handled asynchronously after the write commits, inside the admin bulkhead.

**Storage**:
- Auto abuse reports are stored in `comm_post_auto_abu_rep` and `comm_comment_auto_abu_rep`, apart from abuse reports.
- An auto-only row is inserted with an explicit `report_count = 0`. A row whose `report_count` is 0 is an auto-only
  row.

**Accepted gaps**:
- A mask character that the author typed for another purpose (`3*4`) also keeps a stored auto abuse report. It never
  creates one.
- A reportable analysis is reflected even when its analysis time is earlier than that of a clean analysis that has
  already deleted the stored auto abuse report, because no stored auto abuse report is left to compare with.
- When the analyses of two writes of one target finish in the reverse order of the writes, the analysis of the earlier
  write has the later analysis time. Its result then replaces that of the later write, and the auto abuse report of the
  target holds the result of the earlier write until the next write of the target is analyzed.

---

## 7. Glossary

- **Inspected event**: `PostProhibitedWordMatchInspectedEvent` or `CommentProhibitedWordMatchInspectedEvent`, which a
  write of a post or a comment publishes for the analysis. It holds the matches that the inspection of the written text
  found, possibly none, and whether the saved text of the write holds a mask character.
- **Keyword match**: a keyword that a search finds in a view's text, with the range `[start, end)` of code-unit indexes
  it occupies there.
- **Lightly normalized span** and **original span**: the range of the lightly normalized text and of the original text
  that a keyword match derives from, from the start of the range of its first code unit to the end of the range of its
  last code unit, so it includes characters a view removed between them (`시.발` → `[0, 3)`).
- **Word**: a prohibited word or an allowed word.
- **Word's text in a view**: the view's text of the view built with a word as the original text.
