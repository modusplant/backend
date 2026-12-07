package kr.modusplant.domains.comment.common.util.domain.vo;

import kr.modusplant.domains.comment.domain.vo.CommentViewerId;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;

public interface CommentViewerIdTestUtils {
    CommentViewerId testCommentViewerId = CommentViewerId.create(MEMBER_BASIC_USER_UUID);
}
