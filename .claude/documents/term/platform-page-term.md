# Platform Page Terms

Terms of the pages that the frontend shows to users. The path in the second parentheses is the URL path of the page,
where braces mark a part that varies.

---

## Parent Document

- `.claude/documents/term/communication-content-term.md`
- `.claude/documents/term/communication-content-post-term.md`

---

## 1. Glossary

- **Account settings page** (계정 설정 페이지) (`/mypage/account`): the page where a member manages the email, the password,
  and the linking to a social provider, and withdraws.
- **Bookmarked posts page** (북마크 페이지) (`/mypage/bookmarks`): the page that lists the posts a member bookmarked.
- **Email change page** (이메일 변경 페이지) (`/reset-email`): the page where a member changes the email of the account.
- **Home page** (홈 페이지) (`/`): the page that a user sees first, which lists posts.
- **Liked posts page** (좋아요 페이지) (`/mypage/likes`): the page that lists the posts a member liked.
- **Login page** (로그인 페이지) (`/login`): the page where a user logs in with an email and a password or starts a social
  login.
- **My comments page** (내 댓글 페이지) (`/mypage/comments`): the page that lists the comments a member wrote.
- **My page menu** (마이페이지 메뉴) (`/mypage/menu`): the page that lists the links to the pages under `/mypage` on a narrow
  screen; a wide screen shows the profile settings page instead.
- **My posts page** (내 게시글 페이지) (`/mypage/posts`): the page that lists the posts a member wrote.
- **New password input page** (새 비밀번호 입력 페이지) (`/reset-password?uuid={UUID}`): the page that the link in a password
  reset email opens, where a user enters a new password.
- **Notification page** (알림 페이지) (`/notifications`): the page that lists the notifications a member received.
- **OAuth callback page** (OAuth 콜백 페이지) (`/oauth/{provider}/callback`): the page to which a social provider redirects
  the browser after the user responds to its authorization request.
- **Password reset email sent page** (비밀번호 재설정 이메일 발송 완료 페이지) (`/reset-password/sent`): the page that tells a user that
  the password reset email was sent.
- **Password reset email request page** (비밀번호 재설정 이메일 요청 페이지) (`/reset-password`): the page where a user enters an email
  to receive a password reset email.
- **Post detail page** (게시글 상세 페이지) (`/community/{post ID}`): the page that shows one post and its comments.
- **Post editing page** (게시글 수정 페이지) (`/community/write/edit/{post ID}`): the page where the author of a post edits it.
- **Post writing page** (게시글 작성 페이지) (`/community/write`): the page where a member writes a post, saves it as a draft,
  or loads a draft.
- **Profile settings page** (프로필 설정 페이지) (`/mypage/profile`): the page where a member edits the profile.
- **Proposal or bug report page** (건의/버그 제보 페이지) (`/mypage/report`): the page where a member submits a proposal or a bug
  report about the platform.
- **Recently viewed posts page** (최근에 본 글 페이지) (`/mypage/recent`): the page that lists the posts a member viewed
  recently.
- **Search results page** (검색 결과 페이지) (`/search`): the page that lists the posts that match a search.
- **Sign-up page** (회원가입 페이지) (`/signup`): the page where a user signs up with an email and a password.
- **Social sign-up page** (소셜 회원가입 페이지) (`/signup/social`): the page where a user without an account completes the
  sign-up after authenticating with a social provider.
