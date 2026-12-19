# Text Normalization Terms

Terms of text normalization, which rewrites a text into forms that reveal obfuscated spellings, and of the areas that
use it.

---

## 1. Glossary

- **Lightly normalized range** (경량 정규화 구간) and **original range** (원문 구간): of a code unit of a view's text, the range
  `[start, end)` of code-unit indexes it derives from in the lightly normalized text and in the original text.
- **Original text** (원문): the text that the views are built from.
- **Token** (토큰): a sequence of consecutive code points of the lightly normalized text that holds no whitespace (the
  Unicode property `White_Space`) and is bounded on each side by whitespace or the start or end of the text.
- **View** (뷰): one normalized form of the original text, together with the ranges its code units derive from:
  - **Lightly normalized view** (경량 정규화 뷰): the original text with default-ignorable code points and combining marks
    removed, conjoining jamo turned into Hangul Compatibility Jamo, and compatibility equivalents (`ﬁ` and `fi`), letter
    case, and characters confusable with Latin letters unified
  - **Aggressively normalized view** (강화 정규화 뷰): the lightly normalized view reduced to letters, with split and
    elongated Hangul joined
  - **Syllable normalized view** (음절 정규화 뷰): the aggressively normalized view reduced further by composing leftover
    Hangul Compatibility Jamo and removing the rest along with ASCII lowercase letters
  - **Keystroke normalized view** (키 입력 정규화 뷰): the aggressively normalized view with Latin letters read as Dubeolsik
    keystrokes
  - **Line-initial normalized view** (행 머리 정규화 뷰): the lightly normalized view reduced to the first letter of each line
    that holds a letter, or to an empty text when fewer than 2 lines hold one
- **View's text** (뷰의 텍스트): the normalized text a view holds; the lightly normalized text is the lightly normalized
  view's text, and likewise for the other views.
