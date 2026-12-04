# Step 09: Scoring and Properties

Expands `prohibited-word-auto-report-implementation.md`.

## 1. Purpose

Makes masking return the engine's matches, turns matches into a score and an auto-report decision, and binds the
threshold, cap, and kill switch. It is a separate step because masking and nickname rejection use matches without a
score, while only content auto-reporting uses the score. No flow calls the new methods until steps 11 and 12.

---

## 2. Scope

- **Report decision**, the score against a configurable threshold: `ProhibitedWordHolder.inspectProhibitedWord`
  returns the matches that masking finds (§4.3), `ProhibitedWordDetection` computes the score and the decision from
  them (§4.1), `ProhibitedWordAutoReportProperties` binds the threshold, the per-word cap, and the kill switch (§4.2),
  and `ProhibitedWordAutoReportPropertyValidator` rejects the severities the score cannot use (§4.2).

---

## 3. Structure Design

### 3.1 Component Flow

```
ProhibitedWordAutoReportProperties ← app.prohibited-word.auto-report (application.yml), validated at binding
ProhibitedWordAutoReportPropertyValidator.afterSingletonsInstantiated()
 └→ JdbcTemplate: prohibited words whose severity is below 1
  ├[any]→ ConfigurationException(INCORRECT_PROHIBITED_WORD_SEVERITY) → stop # startup fails
  └[none]→ startup goes on
ProhibitedWordHolder.maskProhibitedWord(text)
 └→ ProhibitedWordEngine.match(text) → masking of the matches → masked text
ProhibitedWordHolder.inspectProhibitedWord(text)
 └→ ProhibitedWordEngine.match(text) → masking of the matches → ProhibitedWordInspection (masked text, matches)
ProhibitedWordHolder.detectProhibitedWord(matches)
 ├[enabled = false]→ ProhibitedWordDetection.DISABLED # isDisabled() true: neither reportable nor clean
 └[enabled = true]→ ProhibitedWordDetection.of(matches, ProhibitedWordAutoReportProperties) → score, isReportable()
```

### 3.2 Package Structure

- `infrastructure/prohibitedword/`
  - `ProhibitedWordHolder` — existing; `inspectProhibitedWord(text)` returns the masked text and the matches of one
    engine scan, and `detectProhibitedWord(matches)` returns one detection for the given matches (§4.3)
  - `ProhibitedWordInspection` — record of the masked text and the matches of one text (§4.3)
  - `ProhibitedWordAutoReportProperties` — record bound to `app.prohibited-word.auto-report` and validated at binding
    (§4.2)
  - `ProhibitedWordDetection` — `of(matches, properties)` scores the matches and decides `isReportable()`; `DISABLED`
    is the one detection of a disabled kill switch, whose `isDisabled()` is true (§4.1, §4.3)
- `infrastructure/config/prohibitedword/`
  - `ProhibitedWordAutoReportPropertyValidator` — fails startup when a prohibited word's severity is below 1 (§4.2)

---

## 4. Technical Details

### 4.1 Scoring

`ProhibitedWordDetection.of` computes:

```
score = Σ over distinct matched words ( severity × min(occurrences, maxOccurrencesPerWord) )
isReportable = score ≥ threshold
```

| Property | Initial value | Meaning |
|---|---|---|
| `app.prohibited-word.auto-report.threshold` | `3` | Minimum score to auto-report |
| `app.prohibited-word.auto-report.max-occurrences-per-word` | `3` | Repetitions of one prohibited word counted at most this many times |
| `app.prohibited-word.auto-report.enabled` | `true` | Kill switch for detection (masking stays on) |

- With the initial values, one occurrence of a word of severity 3 or more, two of a severity-2 word, or three of a
  severity-1 word reports; one occurrence of a severity-2 word or two of a severity-1 word only masks. The initial
  values are provisional and are tuned with operational data.
- The occurrences of a word are its matches among those that `ProhibitedWordEngine.match` returns.
- `ProhibitedWordDetection` is a `final` class with a private constructor rather than a record, so that its boolean
  fields `isReportable` and `isDisabled` have the getters `isReportable()` and `isDisabled()`; it also holds the
  matches and `score`.

### 4.2 Properties and Validation

- `ProhibitedWordAutoReportProperties` binds the properties above with `@ConfigurationProperties` and `@Validated`:
  `enabled`, `threshold`, and `maxOccurrencesPerWord` are `@NotNull` boxed types, and `threshold` and
  `maxOccurrencesPerWord` are `@Positive`, so a missing key or a value below 1 fails startup. A primitive would bind a
  missing key to `false` or `0` without failing, which turns detection off silently.
- The values are validated at binding because they come from outside the compiled code (`application*.yml`,
  environment variables, and the AWS Systems Manager (SSM) Parameter Store in `dev` and `prod`) and can differ per
  deployment, so no invariant of the code guarantees them: a threshold of 0 would make every inspected event
  reportable, an update without matches included.
- A `@ConfigurationProperties` record becomes a bean only through `@ConfigurationPropertiesScan` or
  `@EnableConfigurationProperties`, never through component scanning, and the application declares no
  `@ConfigurationPropertiesScan`; `ProhibitedWordConfig` therefore registers the record with
  `@EnableConfigurationProperties`, as `FFmpegConfig` registers `ThumbnailProperties` and `TranscodeProperties`.
- `application.yml` gets the initial values in an `app.prohibited-word.auto-report` block next to the existing
  `app.semaphore` block.
- `ProhibitedWordAutoReportPropertyValidator` follows `ConnectionSizePropertyValidator`: a `@Component` implementing
  `SmartInitializingSingleton` that queries `prohibited_word` through `JdbcTemplate` in `afterSingletonsInstantiated`.
  It throws `ConfigurationException` with the new `ConfigurationErrorCode.INCORRECT_PROHIBITED_WORD_SEVERITY`
  (`금지된 말의 심각도가 올바르지 않습니다`), listing every prohibited word whose severity is below 1, because the score
  assumes positive severities and the `severity` column has no range constraint.

### 4.3 `ProhibitedWordHolder.inspectProhibitedWord` and `detectProhibitedWord`

- `maskProhibitedWord` and `inspectProhibitedWord` each call `ProhibitedWordEngine.match` once and share a private
  method that masks a text by given matches, so `maskProhibitedWord` builds no `ProhibitedWordInspection`. A null or
  blank text is returned unchanged, and `inspectProhibitedWord` returns no matches for it.
- The masking leaves the original spans of `LINE_INITIAL` matches unmasked, as `maskProhibitedWord` does, while the
  matches that `inspectProhibitedWord` returns include them, so the score also counts the prohibited words that the
  masking leaves visible.
- `detectProhibitedWord` scores the matches it gets once, so a caller that pools the matches of several texts (a post's
  title and body) makes them share the per-word cap. Each text is still scanned by its own `inspectProhibitedWord`
  call, so a prohibited word split across the end of one text and the start of the next is not matched.
- With `enabled = false` it returns `ProhibitedWordDetection.DISABLED`, a `static final` instance shared by every call,
  whose `isDisabled()` is true, so the step 12 listener writes and deletes nothing instead of treating the text as
  clean; masking and nickname checks keep using the engine.

---

## 5. Other Implementation Requirements

- When the step is done, the application starts with the new properties, fails to start when a prohibited word's
  severity is below 1, `maskProhibitedWord` masks as before, and nothing calls `inspectProhibitedWord` or
  `detectProhibitedWord` yet.
