---
paths:
  - "src/main/resources/db/migration/**/*prohibited_word*"
  - "src/main/resources/db/migration/**/*allowed_word*"
  - "src/main/java/kr/modusplant/infrastructure/prohibitedword/**"
---

# Prohibited Word Data Conventions

Applies to the prohibited words of the `prohibited_word` table, the allowed words of the `allowed_word` table, and every
Flyway migration that writes to them.

---

## Parent Document

- `.claude/documents/term/text-normalization-term.md`
- `.claude/documents/term/prohibited-word-abuse-report-term.md`

---

## 1. Prohibited Words

- A prohibited word is entered only when its false-positive likelihood is 1 or less, counting every match in normal
  text: as a substring of a normal word (`개년` in `5개년`), as a standalone string with a normal meaning (`18` in ages
  and dates), and as a match across tokens separated by whitespace (`십 알`). Allowed words for the few normal words it
  matches can bring its likelihood to 1 or less (`시발` with `시발점`).
- A lexical variant takes the `type` and `severity` of its base word, so it counts the same as the spelling it evades.
- `script` is `HANGUL` when the word's lightly normalized text holds a Hangul character (`씨x`), otherwise `LATIN` when
  it holds a Latin letter (`sibal`), and otherwise `OTHER` (`🖕`).

---

## 2. Spelling of Every Word

- A word is entered as its lightly normalized text.
- A candidate is not entered when, in some view built from its text, another word of the same table matches the whole
  text: `시 발`, `시이발`, and `시바알` are not entered, because `시발` matches the whole of their aggressively normalized
  text.
- Among candidates that match one another this way, only the one whose text the views of the others produce is entered:
  `시발`, which the aggressively normalized view of `시바알` produces, is entered instead of `시바알`. The reason is that a
  word whose aggressively normalized text differs from its lightly normalized text is searched only in the lightly
  normalized and line-initial normalized views, so a stored `시바알` misses `시 바 알`, while a stored `시발` is searched
  in every view and matches both.
- A spelling that no view matches to another word is entered even when it means the same, as a lexical variant is
  (`씨발` beside `시발`), because a general view rule deriving it matches normal words (folding the tense `ㅆ` into `ㅅ`
  turns `씨바` into `시바`, as in `시바견`).
- An existing word is not entered again.
- A word fits its column (`varchar(10)` for `prohibited_word`, `varchar(20)` for `allowed_word`).

---

## 3. Glossary

- **Engine**: `ProhibitedWordEngine`, which matches a text against the two tables.
- **False-positive likelihood**: How likely a prohibited word is to match normal text, rated 0 to 5:
  - 0: It matches no normal text
  - 1: It matches only normal expressions that plant posts rarely use
  - 2: It matches a few normal words that plant posts sometimes use
  - 3: It matches normal words that plant posts commonly use
  - 4: It matches many normal words or phrases
  - 5: It matches almost any normal text
- **Lexical variant**: A word-specific spelling of a prohibited word that no view derives (`쓰벌` for `씨벌`).
