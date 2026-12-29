package kr.modusplant.domains.comment.usecase.port.repository;

import kr.modusplant.domains.comment.domain.aggregate.Comment;
import kr.modusplant.domains.comment.domain.vo.CommentContent;
import kr.modusplant.domains.comment.domain.vo.CommentPath;
import kr.modusplant.domains.comment.domain.vo.ParentPostId;

public interface CommentCommandRepository {

    void save(Comment comment);

    void updateContent(ParentPostId parentPostId, CommentPath path, CommentContent content);

    void deleteCommentByAbuseReport(ParentPostId parentPostId, CommentPath path);

    void deleteCommentByAuthor(ParentPostId parentPostId, CommentPath path);

    void deleteCommentsByPost(ParentPostId parentPostId);

    void restoreComment(ParentPostId parentPostId, CommentPath path);
}
