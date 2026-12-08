package kr.modusplant.domains.member.domain.event;

import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID_ARRAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MemberWithdrawEventTest {
    @Nested
    @DisplayName("create 테스트")
    class CreateTest {
        @Test
        @DisplayName("빈 게시글 배열과 빈 채택 댓글 맵으로 MemberWithdrawEvent 반환")
        void testCreate_givenEmptyCollections_willReturnMemberWithdrawEvent() {
            // given
            String[] publishedPostUlidArray = new String[]{};
            Map<String, String> chosenPostUlidCommentPathMap = Map.of();

            // when
            MemberWithdrawEvent event =
                    MemberWithdrawEvent.create(MEMBER_BASIC_USER_UUID, publishedPostUlidArray, chosenPostUlidCommentPathMap);

            // then
            assertThat(event.getMemberId()).isEqualTo(MEMBER_BASIC_USER_UUID);
            assertThat(event.getPublishedPostUlids()).isEmpty();
            assertThat(event.getChosenCommentPathsByPostUlid()).isEmpty();
        }

        @Test
        @DisplayName("memberId가 null일 때 예외 반환")
        void testCreate_givenNullMemberId_willThrowException() {
            // given & when
            EmptyValueException exception = assertThrows(EmptyValueException.class, () ->
                    MemberWithdrawEvent.create(null, TEST_POST_ULID_ARRAY, Map.of()));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(GeneralErrorCode.EMPTY_VALUE);
        }

        @Test
        @DisplayName("publishedPostUlids가 null일 때 예외 반환")
        void testCreate_givenNullPublishedPostUlids_willThrowException() {
            // given & when
            EmptyValueException exception = assertThrows(EmptyValueException.class, () ->
                    MemberWithdrawEvent.create(MEMBER_BASIC_USER_UUID, null, Map.of()));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(GeneralErrorCode.EMPTY_VALUE);
        }

        @Test
        @DisplayName("chosenCommentPathsByPostUlid가 null일 때 예외 반환")
        void testCreate_givenNullChosenCommentPathsByPostUlid_willThrowException() {
            // given & when
            EmptyValueException exception = assertThrows(EmptyValueException.class, () ->
                    MemberWithdrawEvent.create(MEMBER_BASIC_USER_UUID, TEST_POST_ULID_ARRAY, null));

            // then
            assertThat(exception.getErrorCode()).isEqualTo(GeneralErrorCode.EMPTY_VALUE);
        }
    }
}
