# Member Information Lookup Policy

Policy that defines how the information of a member is returned when it is looked up.

Applies to every feature whose response holds the identifier, nickname, or profile image of a member, including the
features for admins.

---

## Parent Document

- `.claude/documents/term/communication-content-term.md`
- `.claude/documents/term/communication-content-post-term.md`
- `.claude/documents/term/communication-content-comment-term.md`

---

## 1. Withdrawn Member

- **Identifier and nickname of a withdrawn member**: A response field that holds the identifier or nickname of a
  withdrawn member is null, and the response marks the member as withdrawn. A response for admins is no exception.
  Because a member withdrawal deletes the stored nickname, a response that returns the stored nickname as it is meets
  this policy.
- **Image path of a withdrawn member's proposal or bug report**: The image paths of a proposal or bug report are
  returned to admins as stored, even when they contain the identifier of a withdrawn member, because admins find the
  images by these paths.
- **Content of a withdrawn member**: A post or comment of a withdrawn member is returned with its content, without the
  profile image of its author.
