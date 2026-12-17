---
paths:
  - "src/main/java/kr/modusplant/infrastructure/prohibitedword/**"
---

# Prohibited Word Infra Conventions

The original text is the text that `ProhibitedWordEngine.match` checks.

---

## Parent Document

- `.claude/documents/term/text-normalization-term.md` — the original text, view, and token terms (§1)
- `.claude/documents/term/prohibited-word-abuse-report-term.md` — the auto abuse report and dashboard row terms (§1)
- `.claude/documents/policy/prohibited-word-matching-policy.md` — the dictionary (§1) and the matching (§2) that
  `ProhibitedWordEngine` implements, and the word's text in a view and keyword terms (§3)
- `.claude/documents/policy/prohibited-word-filtering-policy.md` — the masking behavior (§2.1) that
  `maskProhibitedWord` implements
- `.claude/documents/policy/prohibited-word-auto-abuse-report-policy.md` — the score (§1.1) that
  `ProhibitedWordAnalyzer` implements, and the kill switch (§1.2), reflection (§3), and inspected event and mask
  character terms (§4) of `ProhibitedWordAutoAbuseReportEventListener`

---

## 1. Package Structure

- `ProhibitedWordEngine` — per-view tries over the keywords of prohibited words and allowed words; returns the
  keyword matches that §4 and §5 keep
- `ProhibitedWordAnalyzer` — scores the matches of one write and decides whether the analysis is reportable
- `ProhibitedWordHolder` — entry point of the engine and the analyzer for masking, inspection, analysis, and the
  nickname prohibited word check
- `ProhibitedWordAutoAbuseReportEventListener` — analyzes the matches of an inspected event and reflects the analysis
  through `AutoAbuseReportJpaStore`
- `AutoAbuseReportJpaStore` — reflects one analysis, and whether the saved text holds a mask character, in the auto abuse
  report and the dashboard row of its target

---

## 2. Keywords and Tries

The keyword of a word for a view is not always the word's text in that view:

| View | Keyword |
|---|---|
| Lightly normalized view | The lightly normalized text, for every word |
| Aggressively normalized view | The lightly normalized text, only for a word whose aggressively normalized text equals its lightly normalized text |
| Syllable normalized view | The lightly normalized text, only for a word that has an aggressively normalized view keyword and whose syllable normalized text equals its lightly normalized text |
| Keystroke normalized view | The keystroke normalized text, only for an allowed word or a `HANGUL` prohibited word that has an aggressively normalized view keyword, because the keystroke normalized view covers only Korean typed on the Dubeolsik layout |
| Line-initial normalized view | The lightly normalized text, for every word |

- Each view has a prohibited-word trie and an allowed-word trie: ICU4J `CharsTrie`s whose keys are the view's keywords
  of the prohibited words and of the allowed words, respectively. A keyword match takes its keyword from its range in
  the view's text, which equals the keyword, so the trie values are unused.
- A keyword match of the prohibited-word trie is a match of every prohibited word with that keyword, so prohibited words
  that share a keyword all match the same original span.
- The aggressively normalized and syllable normalized view rows require the word's text in that view to equal its
  lightly normalized text, because a shortened form matches more text than the prohibited word: `normalizeAggressively`
  shortens `씨8` to `씨`, down to an empty text that no aggressively normalized text contains (`🖕`, general category
  `So`), and `normalizeWithSyllable` removes Hangul Compatibility Jamo and ASCII lowercase letters (`ㅅㅂ`, `fuck`).
- A word whose lightly normalized text is empty, because the word is made up only of default-ignorable code points and
  combining marks, has no keyword and never matches; such a prohibited word also skips the script check of `create`
  (§3).

---

## 3. Class Responsibilities

**`ProhibitedWordEngine`** — built once at application startup from the `prohibited_word` and `allowed_word` tables:
- `create` normalizes every word into its keywords for each view and builds the tries of each view from them once (§2).
  It fails listing every prohibited word whose `script` is not what `ProhibitedWordScript.of` returns for its lightly
  normalized text, so one application startup reports all mismatches at once.
- `match` builds the five views of the original text, searches each view's text with that view's tries, and returns a
  match for each keyword match of a prohibited word that §4 and §5 keep.
- A search walks a trie from every code-unit index of the view's text, with no case folding, because every view's text
  is already lowercase. Each keyword the walk reaches yields a keyword match, and overlapping keyword matches are all
  kept. Each search creates its own `CharsTrie` from the serialized trie that `create` builds, because a `CharsTrie`
  holds its walk state.

**`ProhibitedWordScript`** — `of` derives the script from the prohibited word's lightly normalized text: any Hangul code
point (ICU4J `UScript.HANGUL`) gives `HANGUL`; otherwise any Latin code point gives `LATIN`; otherwise `OTHER` (`十八`,
`🖕`).

**`ProhibitedWordHolder`**:
- `maskProhibitedWord` merges the overlapping or adjacent original spans of the matches not from `LINE_INITIAL` and
  replaces each merged span with as many `*` as the smallest of 3, the sum of the keyword lengths in code points over
  its distinct (keyword, original span) pairs, and its own length in code points.
- `inspectProhibitedWord` masks the text as `maskProhibitedWord` does and keeps the matches, both from one `match` call;
  a `null` or blank text gives itself and no matches.

**`ProhibitedWordAnalyzer`**:
- `analyze` groups the matches by text, keyword, and original span, keeping each group's largest severity, then sums
  those severities in match order until the sum reaches the score limit and caps the score at the score limit. It dates
  the result by the time at which it creates the result.

---

## 4. Validity Rules

`match` keeps a keyword match of a prohibited word only when every rule for its view holds:

| Rule | Applies to | Keeps the keyword match when |
|---|---|---|
| Allowed word | Every view | Its range lies within the range of no keyword match of an allowed word in the same view (`시발점`) |
| Token alignment | Aggressively normalized, syllable normalized, and keystroke normalized views | Its lightly normalized span contains no whitespace, or starts at the start of a token and ends at the end of a token (`시발` matches in `시 발 놈`, not in `검사 시 발생`) |
| ASCII lowercase run | Keystroke normalized view | Its lightly normalized span covers each ASCII lowercase run of the lightly normalized text that it overlaps, because the keystroke normalized view converts every ASCII lowercase letter to Hangul, so part of a longer run, such as an English word, can convert to a keyword and give a false match (no `시발` match in `atlqkfb`) |
| Line-initial | Line-initial normalized view | The prohibited word's lightly normalized text has 2 or more code points |

---

## 5. Deduplication

Among the keyword matches that pass §4, those of the same `ProhibitedWord` whose original spans overlap count once. The
kept one comes from the first view in the order: lightly normalized, aggressively normalized, syllable normalized,
keystroke normalized, line-initial normalized; within one view, it is the one with the smallest start index in the
view's text. Two different prohibited words whose original spans overlap both stay.

---

## 6. Glossary

- **Keyword match**: a keyword that a search finds in a view's text, with the range `[start, end)` of code-unit indexes
  it occupies there.
- **Lightly normalized span** and **original span**: the range of the lightly normalized text and of the original text
  that a keyword match derives from, from the `getLightlyNormalizedStart` or `getOriginalStart` of its first code unit
  to the `getLightlyNormalizedEnd` or `getOriginalEnd` of its last code unit, so it includes characters a view removed
  between them (`시.발` → `[0, 3)`).
- **Allowed word**: a word passed to `create` in `allowedWords`.
- **Word**: a prohibited word (`ProhibitedWord`) or an allowed word.
