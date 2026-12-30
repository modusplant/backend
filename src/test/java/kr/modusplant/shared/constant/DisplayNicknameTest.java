package kr.modusplant.shared.constant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static kr.modusplant.shared.constant.DisplayNickname.DELETED_COMMENT_DISPLAY_NICKNAME;
import static kr.modusplant.shared.constant.DisplayNickname.WITHDRAWN_MEMBER_DISPLAY_NICKNAME;
import static org.assertj.core.api.Assertions.assertThat;

class DisplayNicknameTest {

    @Test
    @DisplayName("삭제된 댓글의 표시용 닉네임은 회원이 등록할 수 없는 닉네임")
    void testDeletedCommentDisplayNickname_givenNicknameRegex_willNotMatch() {
        assertThat(DELETED_COMMENT_DISPLAY_NICKNAME).doesNotMatch(Regex.REGEX_NICKNAME);
    }

    @Test
    @DisplayName("탈퇴한 회원의 표시용 닉네임은 회원이 등록할 수 없는 닉네임")
    void testWithdrawnMemberDisplayNickname_givenNicknameRegex_willNotMatch() {
        assertThat(WITHDRAWN_MEMBER_DISPLAY_NICKNAME).doesNotMatch(Regex.REGEX_NICKNAME);
    }
}
