package kr.modusplant.domains.comment.common.util.usecase.model;

import kr.modusplant.domains.comment.usecase.model.CommentOfPostReadModel;

import static kr.modusplant.domains.comment.common.constant.CommentConstant.*;
import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_ADMIN_NICKNAME;
import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_NICKNAME;
import static kr.modusplant.domains.member.common.constant.MemberProfileConstant.MEMBER_PROFILE_BASIC_USER_IMAGE_PATH;

public interface CommentOfPostReadModelTestUtils {

    CommentOfPostReadModel testCommentOfPostReadModel = new CommentOfPostReadModel(
            MEMBER_PROFILE_BASIC_USER_IMAGE_PATH, MEMBER_BASIC_USER_NICKNAME, false, TEST_COMMENT_PATH,
            TEST_COMMENT_CONTENT, TEST_COMMENT_LIKE_COUNT, false,
            TEST_COMMENT_CREATED_AT, TEST_COMMENT_EDITED_AT, TEST_COMMENT_IS_DELETED_FALSE, null,
            TEST_COMMENT_IS_CHOSEN_FALSE,
            TEST_COMMENT_REPLY_TO_PATH, true, MEMBER_BASIC_ADMIN_NICKNAME, TEST_COMMENT_IS_DELETED_FALSE, null, false
    );
}
