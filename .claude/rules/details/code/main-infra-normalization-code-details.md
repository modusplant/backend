---
paths:
  - "src/main/java/kr/modusplant/infrastructure/normalization/**"
---

# Main Infra Normalization Details

## Parent Document

- `.claude/documents/term/text-normalization-term.md`

---

## 1. Conjoining Jamo Mapping

- `CONJOINING_COMPATIBILITY_JAMO_MAP` maps a conjoining jamo to the Hangul Compatibility Jamo whose NFKD decomposition
  has the same Unicode character name once the position prefix (e.g. `HANGUL JONGSEONG `) is removed, so a leading and a
  trailing consonant map to the same one (`ᄀ` and `ᆨ` → `ㄱ`).
- A conjoining jamo without such a Hangul Compatibility Jamo, such as an archaic one, has no entry and stays in the
  views. `HANGUL FILLER` is left out, because the light normalization removes it as a default-ignorable code point.

---

## 2. Aggressively Normalized View

- Only repeated Hangul Compatibility Jamo collapse (`ㅋㅋㅋ` → `ㅋ`); every other repeated letter stays (`시발발발`, `fuuuck`).
- A run (§5) composes only when it divides entirely into Hangul syllables (`ㅅㅂㅠ` stays, instead of becoming `ㅅ뷰`).
- A consonant jamo followed by a vowel jamo starts the next Hangul syllable (`ㅂㅕㅇ신` → `병신`), unless it is a compound
  trailing consonant (`ㄱㅏㄳㅣ` reads as `갃` and `ㅣ`).
- Two adjacent Hangul Compatibility Jamo are not joined into a compound vowel or compound trailing consonant (`ㅂㅏㄹㄱ`
  stays, while `ㅂㅏㄺ` → `밝`).
- An elongated vowel or elongated consonant merges into the preceding Hangul syllable (`바알` → `발`, `존ㄴ맛` → `존맛`,
  `시ㅂ발` → `시발`).

---

## 3. Syllable Normalized View

- A run composes into as many Hangul syllables as possible, and the rest is removed (`ㅅㅂㅠ` → `뷰`). Unlike §2, two
  adjacent Hangul Compatibility Jamo are joined (`ㄷㅜㅔ져` → `뒈져`).
- A consonant jamo after a Hangul syllable without a trailing consonant becomes its trailing consonant (`시바ㄹ놈` →
  `시발놈`), unless it starts the next Hangul syllable as in §2 (`시바ㄹㅏ` → `시바라`).
- Nothing composes across a token boundary (`시바 ㄹ놈` does not become `시발놈`).

---

## 4. Keystroke Normalized View

- The converted jamo of adjacent ASCII lowercase letters compose first, joining as in §3 (`tlqkf` → `시발`, `dnjs` →
  `원`), without the typed jamo and Hangul syllables around them (`바f` → `바ㄹ`).
- The composition of §2 then applies again, and joins a converted jamo with a typed jamo (`ㅅl발` → `시발`).
- A converted consonant jamo followed by a typed vowel jamo is not taken as a trailing consonant, so that it can start
  the next Hangul syllable (`tlqㅏㄹ` → `시발`).

---

## 5. Glossary

- **Compound trailing consonant**: a consonant jamo of two different consonants that only a trailing consonant takes
  (e.g. `ㄳ`, `ㅄ`).
- **Compound vowel**: a vowel jamo typed on Dubeolsik as two vowel keys (e.g. `ㅘ`, `ㅢ`).
- **Converted jamo**: a Hangul Compatibility Jamo that the keystroke normalization converts from an ASCII lowercase
  letter.
- **Elongated consonant**: a consonant jamo written between two Hangul syllables that repeats the trailing consonant
  of the preceding one or the leading consonant of the following one (`존ㄴ맛`, `시ㅂ발`).
- **Elongated vowel**: a vowel written after a Hangul syllable to drag out its sound, as a vowel jamo identical to its
  vowel or as a Hangul syllable with the leading consonant `ㅇ` and the same vowel (`시ㅣ발`, `바알`).
- **Run**: a maximal sequence of consecutive Hangul Compatibility Jamo.
- **Typed jamo**: a Hangul Compatibility Jamo that the aggressively normalized view already holds, as opposed to a
  converted jamo.
