---
paths:
  - "src/main/java/kr/modusplant/infrastructure/normalization/**"
---

# Main Infra Normalization Details

## Parent Document

- `.claude/documents/term/text-normalization-term.md`

---

## 1. Package Structure

- `TextNormalizer` — builds the NFD/NFC forms and the normalized views
- `TextNormalizedView` — base class of one subclass per normalization method
- `TextNormalizationType` — the normalization method that produced a view; the method that builds a view is named after
  it (`normalizeLightly` for the lightly normalized view, `normalizeWithSyllable` for the syllable normalized view)
- `TextNormalizationCharacterMap` — immutable code-point maps
- `TextNormalizationUtils` — stateless code-point predicates

---

## 2. Class Responsibilities

**`TextNormalizer`**:
- Each step of a method takes and returns an instance of the base class `TextNormalizedView`; the method wraps the
  last step's view in the subclass it returns.

**`TextNormalizationCharacterMap`**:
- `CONJOINING_COMPATIBILITY_JAMO_MAP`: every conjoining jamo of the `Hangul_Syllable_Type` L, V, or T → the Hangul
  Compatibility Jamo whose NFKD decomposition is a conjoining jamo with the same Unicode character name once the
  `HANGUL CHOSEONG `, `HANGUL JUNGSEONG `, or `HANGUL JONGSEONG ` prefix is removed from both names (`ᆨ`
  `HANGUL JONGSEONG KIYEOK` → `ㄱ`, whose NFKD decomposition is `HANGUL CHOSEONG KIYEOK`); a conjoining jamo without
  such a Hangul Compatibility Jamo (an archaic jamo, a filler) is left out.
- `SYMBOL_CONFUSABLE_LATIN_MAP`: symbols without a compatibility decomposition that are confusable with Latin letters
  (the regional indicator symbols `🇦`–`🇿` and the negative circled and negative squared Latin capital letters)
  → ASCII lowercase letters.
- `CROSS_SCRIPT_CONFUSABLE_LATIN_MAP`: lowercase Cyrillic and Greek letters confusable with Latin letters (`ѕ`, `і`)
  → ASCII lowercase letters.
- `COMPATIBILITY_CONJOINING_LEADING_CONSONANT_MAP`, `COMPATIBILITY_CONJOINING_VOWEL_MAP`,
  `COMPATIBILITY_CONJOINING_TRAILING_CONSONANT_MAP`: Hangul Compatibility Jamo → the conjoining jamo of the leading
  consonant, the vowel, or the trailing consonant, respectively; only a Hangul Compatibility Jamo that can fill that
  position of a Hangul syllable is included.
- `ASCII_LOWER_CASE_COMPATIBILITY_JAMO_KEYSTROKE_MAP`: ASCII lowercase letters (`a`–`z`) → the Hangul Compatibility
  Jamo on the same Dubeolsik key.
- `COMPATIBILITY_JAMO_COMPOUND_COMPATIBILITY_JAMO_KEYSTROKE_MAP`: a `String` of the two Hangul Compatibility Jamo typed
  on Dubeolsik keys to form a compound vowel or compound trailing consonant (§9), in typing order → that compound vowel
  or compound trailing consonant.

**`TextNormalizationUtils`** — each predicate decides a Unicode property by the return value of an ICU4J property
query.

---

## 3. `normalizeLightly`

The original text is segmented into extended grapheme clusters with ICU4J `BreakIterator.getCharacterInstance()`. Each
extended grapheme cluster passes these steps in order:

| Order | Step |
|---|---|
| 1 | NFKD, remove code points that `isDefaultIgnorableCodePoint` or `isCombiningMark` accepts, NFKC |
| 2 | Map conjoining jamo through `CONJOINING_COMPATIBILITY_JAMO_MAP` |
| 3 | Map code points through `SYMBOL_CONFUSABLE_LATIN_MAP` |
| 4 | Lowercase per code point with `UCharacter.toLowerCase` |
| 5 | Map code points through `CROSS_SCRIPT_CONFUSABLE_LATIN_MAP` |

- Only step 1 removes code points; whitespace, punctuation, and an archaic conjoining jamo that
  `CONJOINING_COMPATIBILITY_JAMO_MAP` leaves out are kept.

---

## 4. `normalizeAggressively`

The lightly normalized view passes these steps in order:

| Order | Step |
|---|---|
| 1 | Keep only code points that `isLetter` accepts |
| 2 | Collapse consecutive identical Hangul Compatibility Jamo into one (rules below) |
| 3 | Compose each run of Hangul Compatibility Jamo into Hangul syllables (rules below) |
| 4 | Merge an elongated vowel or elongated consonant (§9) into the preceding Hangul syllable (rules below) |

- Step 2 collapses only Hangul Compatibility Jamo (`ㅋㅋㅋ` → `ㅋ`). Every other code point, such as a Hangul syllable,
  a Latin letter, or an archaic conjoining jamo, is kept however often it repeats (`시발발발`, `fuuuck` stay).
- Step 3 reads a run (§9) as a leading consonant, a vowel, and an optional trailing consonant, and a consonant jamo
  followed by a vowel jamo starts the next Hangul syllable (`ㅂㅕㅇ신` → `병신`), unless it is a compound trailing
  consonant (`ㄱㅏㄳㅣ` reads as `갃` and `ㅣ`). A run that does not divide entirely into Hangul syllables is kept as it is
  (`ㅅㅂㅠ` stays, instead of becoming `ㅅ뷰`). A compound vowel or compound trailing consonant composes only when it is a
  single Hangul Compatibility Jamo (`ㅂㅏㄺ` → `밝`): two adjacent Hangul Compatibility Jamo are not joined into one
  (`ㅂㅏㄹㄱ` stays; step 1 of §5 joins them).
- Step 4, elongated vowel: a Hangul syllable without a trailing consonant absorbs a following elongated vowel, taking
  the trailing consonant of an elongated vowel written as a Hangul syllable (`바알` → `발`), and keeps absorbing while
  it has no trailing consonant.
- Step 4, elongated consonant: the preceding Hangul syllable absorbs it, also when it repeats the leading consonant of
  the following one (`존ㄴ맛` → `존맛`, `시ㅂ발` → `시발`).

---

## 5. `normalizeWithSyllable`

The aggressively normalized view passes these steps in order:

| Order | Step |
|---|---|
| 1 | Compose each run of Hangul Compatibility Jamo within one token into as many Hangul syllables as possible (rules below) |
| 2 | Remove every remaining Hangul Compatibility Jamo and ASCII lowercase letter |

- A code unit belongs to the token holding the start of its lightly normalized range. Step 1 ends a run at a
  token boundary and attaches no consonant jamo across one as a trailing consonant (`ㅂ ㅠㅅㅂ` keeps `ㅂㅠㅅㅂ`, 
  `시바 ㄹ놈` keeps `시바ㄹ놈`).
- Step 1 reads a run as step 3 of §4 does, but composes the part that forms Hangul syllables and keeps the rest as
  Hangul Compatibility Jamo (`ㅅㅂㅠ` → `ㅅ뷰`, `ㄱㅏㄳㅣ` → `갃ㅣ`).
  - Two adjacent Hangul Compatibility Jamo that `COMPATIBILITY_JAMO_COMPOUND_COMPATIBILITY_JAMO_KEYSTROKE_MAP` joins
    form a compound vowel or compound trailing consonant (`ㄷㅜㅔ져` → `뒈져`).
  - A consonant jamo directly after a Hangul syllable without a trailing consonant becomes the trailing consonant of
    that Hangul syllable (`시바ㄹ놈` → `시발놈`, `시ㅈ발` → `싲발`). Two such consonant jamo join when they form a
    compound trailing consonant, and a consonant jamo followed by a vowel jamo starts the next Hangul syllable instead,
    unless it is a compound trailing consonant (`바ㄹㄱ` → `밝`, `시바ㄹㅏ` → `시바라`, `가ㄳㅣ` → `갃ㅣ`).
- Step 2 removes these code points wherever they are (`시ㅠ발`, `시l발`, `시 ㅋ 발`, `시 ok 발` → `시발`). Every other
  code point is kept.

---

## 6. `normalizeWithKeystroke`

The aggressively normalized view passes these steps in order:

| Order | Step |
|---|---|
| 1 | Convert ASCII lowercase letters to Dubeolsik Hangul (rules below) |
| 2–4 | Apply steps 2–4 of §4 again, with the same rules |

- Step 1: each ASCII lowercase letter becomes the Hangul Compatibility Jamo on its key through
  `ASCII_LOWER_CASE_COMPATIBILITY_JAMO_KEYSTROKE_MAP`, and the converted jamo (§9) of adjacent ASCII lowercase letters
  compose into Hangul syllables as step 3 of §4 reads a run; a converted jamo that joins no Hangul syllable stays a
  Hangul Compatibility Jamo (`tlqkf` → `시발`).
  - Two adjacent ASCII lowercase letters whose converted jamo
    `COMPATIBILITY_JAMO_COMPOUND_COMPATIBILITY_JAMO_KEYSTROKE_MAP` joins form a compound vowel or compound trailing
    consonant (`dnjs` → `원`).
  - A converted jamo never composes with a typed jamo (§9) or a Hangul syllable of the aggressively normalized view
    (`ㅅl발` → `ㅅㅣ발`, `바f` → `바ㄹ`).
  - A converted consonant jamo followed by a typed vowel jamo stays a Hangul Compatibility Jamo instead of becoming the
    trailing consonant of the preceding Hangul syllable (`tlqㅏㄹ` → `시ㅂㅏㄹ`).
- Step 3 also composes a converted jamo with a typed jamo (`ㅅl발` → `ㅅㅣ발` → `시발`).

---

## 7. `normalizeWithLineInitial`

- The first letter of a line is its first code point that `isLetter` accepts (`- 시원\n- 발코니` → `시발`).
- Lines are split at the code points that `isLineTerminator` accepts.

---

## 8. Source Ranges

**`normalizeLightly`** (§3):
- Every code unit an extended grapheme cluster produces gets, as its lightly normalized range, the range of all code
  units the extended grapheme cluster produces in the lightly normalized view's text (`ﬁ` → `fi`: both code units
  `[0, 2)`), and, as its original range, the whole extended grapheme cluster in the original text (`𝐬` → `s`:
  `[0, 2)`).

**Every other method** (§4–§7):
- In each step, a code unit built from several source code units (collapsed, composed, merged, or given a trailing
  consonant) takes the union of their lightly normalized ranges and the union of their original ranges (`ㅅㅣ` → `시`,
  `tl` → `시`: lightly normalized `[0, 2)`).
- Every other code unit keeps both its ranges (`시 발` → `시발`: lightly normalized `[0, 1)` and `[2, 3)`).

---

## 9. Glossary

- **Compound vowel**: a vowel jamo typed on Dubeolsik as two vowel keys (e.g. `ㅘ`, `ㅢ`).
- **Compound trailing consonant**: a consonant jamo of two different consonants that only a trailing consonant takes
  (e.g. `ㄳ`, `ㅄ`).
- **Converted jamo**: a Hangul Compatibility Jamo that step 1 of §6 converts from an ASCII lowercase letter.
- **Elongated consonant**: a consonant jamo written between two Hangul syllables that repeats the trailing consonant
  of the preceding one or the leading consonant of the following one (`존ㄴ맛`, `시ㅂ발`).
- **Elongated vowel**: a vowel written after a Hangul syllable to drag out its sound, as a vowel jamo identical to its
  vowel or as a Hangul syllable with the leading consonant `ㅇ` and the same vowel (`시ㅣ발`, `바알`).
- **Run**: a maximal sequence of consecutive Hangul Compatibility Jamo.
- **Typed jamo**: a Hangul Compatibility Jamo that the aggressively normalized view already holds, as opposed to a
  converted jamo.
