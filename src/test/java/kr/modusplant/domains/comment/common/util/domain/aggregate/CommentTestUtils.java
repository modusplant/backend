package kr.modusplant.domains.comment.common.util.domain.aggregate;

import kr.modusplant.domains.comment.common.util.domain.vo.CommentAuthorIdTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.CommentContentTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.CommentPathTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.CommentStatusTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.ParentPostIdTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.ReplyToCommentPathTestUtils;
import kr.modusplant.domains.comment.domain.aggregate.Comment;

public interface CommentTestUtils extends ParentPostIdTestUtils, CommentPathTestUtils, ReplyToCommentPathTestUtils,
        CommentAuthorIdTestUtils, CommentContentTestUtils, CommentStatusTestUtils {

    Comment testValidComment = Comment.create(testParentPostId, testCommentPath, testReplyToCommentPath, testCommentAuthorId, testCommentContent, testCommentStatusValid);
    Comment testInvalidComment = Comment.create(testParentPostId, testCommentPath, testReplyToCommentPath, testCommentAuthorId, testCommentContent, testCommentStatusDeleted);
}
