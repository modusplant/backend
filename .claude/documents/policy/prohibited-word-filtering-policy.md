# Prohibited Word Filtering Policy

Policy that defines which user input is checked against the prohibited word dictionary, how a match is handled, and at
which point of each flow the check runs.

Applies to every flow that reaches prohibited word handling through one of these entry points:
- The `maskProhibitedWord` method of `ProhibitedWordHolder` (`infrastructure/prohibitedword/ProhibitedWordHolder`)
- The `inspectProhibitedWord` method of `ProhibitedWordHolder`
- `NicknameValidator` (`shared/kernel/validator/NicknameValidator`)

---

## Parent Document

- `.claude/documents/policy/prohibited-word-matching-policy.md` — the dictionary (§1) and the matches (§2) that masking
  and nickname rejection act on, and the prohibited word term (§3)

---

## 1. Filtering Targets

| Target | Handling | Applied by |
|---|---|---|
| post title and body (create and update, whether `isPublished` is true or false) | masked | `PostController` |
| comment content (register, content update) | masked | `CommentController` |
| member profile introduction (profile override, V3 and V4) | masked | `MemberController` |
| member profile introduction (social sign-up completion) | masked | `SocialIdentityController` |
| nickname | rejected with `PROHIBITED_WORD_CONTAINED_NICKNAME` (HTTP 400) | `NicknameValidator`, called by `NormalIdentityController` (sign-up), `SocialIdentityController` (sign-up completion), and `MemberController` (nickname check, profile override V3 and V4) |

Every other user input is stored as submitted.

---

## 2. Filtering Algorithm

### 2.1 Masking (`maskProhibitedWord`, `inspectProhibitedWord`)

- Null or blank text is returned unchanged.
- Each run of overlapping or adjacent matches, whitespace inside it included, becomes one mask: `*`, `**`, or `***` when
  the lengths of the keywords matched in the run add up to 1, 2, or 3 or more characters (`🖕` → `*`, `시.발` → `**`,
  `시 발` → `**`, `시발바보` → `***`). A character is one code point, and matches that share one keyword and one span
  add its length once.
- A mask is never longer than the run it replaces, so masking never pushes a text over a length limit that the
  submitted text meets. The sum of the keyword lengths alone does not ensure this, because overlapping keywords count
  their shared characters twice, and one character of the original text can normalize to several (`ﬀ` → `ff`).
- A match formed by the first characters of lines is not masked and adds no length to a mask.
- Masking never rejects the request.

### 2.2 Rejection (Nickname Write Paths)

Checks run in this order, each throwing on failure:
1. Null or blank, in `Nickname.create`.
2. Mismatch with `PATTERN_NICKNAME`, in `Nickname.create`.
3. Any engine match through `ProhibitedWordInspector.containsProhibitedWord`, regardless of the prohibited word's
   severity, in `NicknameValidator.validate`, which the write path's controller calls right after `Nickname.create`.

---

## 3. Per-Domain Timing and Order

### 3.1 Comment (`CommentController`)

**Register**:
1. The request values are converted to VOs.
2. The author's write permission within the post, the parent comment's existence (for a nested path), and the reply
   target (when given) are validated.
3. The content is masked with `inspectProhibitedWord`.
4. The comment path is reserved in Redis; a duplicate request ends here.
5. The comment is saved with the masked content.
6. `CommentRegisterEvent` is published carrying the masked content.

**Content update**: the request values are converted to VOs, the caller is verified as the comment's author, the
content is masked with `inspectProhibitedWord`, then the stored content is updated.

### 3.2 Member (`MemberController`)

**Profile override** (V3 and V4):
1. `Nickname.create` and `NicknameValidator.validate` run on the submitted nickname, so a nickname containing a
   prohibited word is rejected before any other check.
2. The pre-override validation (`validateBeforeOverrideProfile`) runs.
3. The stored profile is loaded and its current image is deleted.
4. The introduction is masked.
5. The profile is rebuilt with the masked introduction and saved.

**Nickname check**: `Nickname.create` and `NicknameValidator.validate` run before the existence lookup, so a nickname
containing a prohibited word is rejected instead of receiving an existence result.

### 3.3 Normal Identity (`NormalIdentityController`)

**Sign-up**:
1. An existing email is rejected with a conflict error code chosen by its auth provider.
2. `Nickname.create` and `NicknameValidator.validate` run on the submitted nickname, then a duplicate nickname is
   rejected.
3. The sign-up data is built (building `Nickname` again) and saved.

### 3.4 Social Identity (`SocialIdentityController`)

**Sign-up completion**:
1. An already signed-up email is rejected with `ALREADY_SIGNED_UP`.
2. `Nickname.create` and `NicknameValidator.validate` run on the submitted nickname, then the social member profile is
   built with it.
3. The agreed terms are built from the submitted term versions.
4. The introduction is masked.
5. The member, its auth record, its profile carrying the masked introduction, and its agreed terms are saved.

### 3.5 Post (`PostController`)

**Create**: the title and the body are masked with `inspectProhibitedWord`, the post is built from the masked texts,
which validates their lengths, and then saved.

**Update**: the caller is verified as the post's author, the title and the body are masked with
`inspectProhibitedWord`, the post is rebuilt from the masked texts, which validates their lengths, and then saved.

### 3.6 Stored Nicknames

The JPA mappers that rebuild a member's `Nickname` from a stored value (`MemberJpaMapperImpl`,
`MemberProfileJpaMapperImpl`, `MemberProfileRepositoryJpaAdapter`, and `SocialIdentityJpaMapperImpl`) call only
`Nickname.create`, which runs no prohibited word check, so a stored nickname never fails to load because of the
dictionary.
