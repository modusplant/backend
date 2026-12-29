package kr.modusplant.domains.comment.framework.outbound.jooq.repository;

import jakarta.annotation.Nullable;
import kr.modusplant.domains.comment.domain.enums.CommentDeletionType;
import kr.modusplant.domains.comment.usecase.model.CommentOfAuthorReadModel;
import kr.modusplant.domains.comment.usecase.model.CommentOfPostReadModel;
import kr.modusplant.jooq.tables.*;
import lombok.RequiredArgsConstructor;
import org.jooq.*;
import org.jooq.Record;
import org.jooq.impl.DSL;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class CommentQueryJooqRepository {

    private final DSLContext dsl;
    private final CommPost commPost = CommPost.COMM_POST;
    private final CommComment commComment = CommComment.COMM_COMMENT;
    private final CommComment replyToComment = CommComment.COMM_COMMENT.as("reply_to_comment");
    private final SiteMember siteMember = SiteMember.SITE_MEMBER;
    private final SiteMember replyToMember = SiteMember.SITE_MEMBER.as("reply_to_member");
    private final CommCommentLike commentLike = CommCommentLike.COMM_COMMENT_LIKE;
    private final SiteMemberProf memberProf = SiteMemberProf.SITE_MEMBER_PROF;

    private final Field<Boolean> isLiked =
            DSL.when(commentLike.MEMB_UUID.isNotNull(), true).otherwise(false);
    private final Condition isNotDeleted =
            commComment.IS_DELETED_SOFTLY.isFalse().and(commComment.IS_DELETED_BY_ABUSE_REPORT.isFalse());

    public List<CommentOfPostReadModel> findByPost(String postUlid, @Nullable UUID viewerId) {
        return dsl.select(getCommentOfPostFields())
                .from(getCommentOfPostTable(viewerId))
                .where(commComment.POST_ULID.eq(postUlid))
                .orderBy(getCommentOfPostOrder())
                .fetch(this::toCommentOfPostReadModel);
    }

    public List<CommentOfPostReadModel> findByPost(
            String postUlid, @Nullable String lastPath, int pageSize, @Nullable UUID viewerId) {
        SelectSeekStepN<Record> orderedComments = dsl.select(getCommentOfPostFields())
                .from(getCommentOfPostTable(viewerId))
                .where(commComment.POST_ULID.eq(postUlid))
                .orderBy(getCommentOfPostOrder());

        if (lastPath == null) { // 첫 댓글부터 조회
            return orderedComments
                    .limit(pageSize + 1)
                    .fetch(this::toCommentOfPostReadModel);
        }

        // 특정 lastPath 댓글의 정렬 키 이후부터 조회
        Record lastCommentSortKey = dsl.select(commComment.PATH_1_DEPTH_VALUE, commComment.PATH_2_DEPTH_VALUE)
                .from(commComment)
                .where(commComment.POST_ULID.eq(postUlid))
                .and(commComment.PATH.eq(lastPath))
                .fetchOne();
        if (lastCommentSortKey == null) {
            return List.of();
        }
        return orderedComments
                .seek(lastCommentSortKey.intoArray())
                .limit(pageSize + 1)
                .fetch(this::toCommentOfPostReadModel);
    }

    private List<SelectField<?>> getCommentOfPostFields() {
        return List.of(
                memberProf.IMAGE_PATH,
                siteMember.NICKNAME,
                siteMember.IS_WITHDRAWN,
                commComment.PATH,
                commComment.CONTENT,
                commComment.LIKE_COUNT,
                isLiked,
                commComment.CREATED_AT,
                commComment.IS_DELETED_SOFTLY,
                commComment.IS_DELETED_BY_ABUSE_REPORT,
                commComment.IS_CHOSEN,
                commComment.EDITED_AT,
                commComment.REPLY_TO_PATH,
                replyToComment.PATH,
                replyToMember.NICKNAME,
                replyToComment.IS_DELETED_SOFTLY,
                replyToComment.IS_DELETED_BY_ABUSE_REPORT,
                replyToMember.IS_WITHDRAWN);
    }

    private Table<?> getCommentOfPostTable(@Nullable UUID viewerId) {
        Condition likeJoinCondition = viewerId == null
                ? DSL.falseCondition()
                : commComment.POST_ULID.eq(commentLike.POST_ULID)
                .and(commComment.PATH.eq(commentLike.PATH))
                .and(commentLike.MEMB_UUID.eq(viewerId));

        return commComment
                .join(siteMember).on(commComment.AUTH_MEMB_UUID.eq(siteMember.UUID))
                .leftJoin(memberProf).on(commComment.AUTH_MEMB_UUID.eq(memberProf.UUID))
                .leftJoin(commentLike).on(likeJoinCondition)
                .leftJoin(replyToComment).on(
                        replyToComment.POST_ULID.eq(commComment.POST_ULID)
                                .and(replyToComment.PATH.eq(commComment.REPLY_TO_PATH)))
                .leftJoin(replyToMember).on(replyToComment.AUTH_MEMB_UUID.eq(replyToMember.UUID));
    }

    private List<SortField<?>> getCommentOfPostOrder() {
        return List.of(
                commComment.PATH_1_DEPTH_VALUE.asc(),
                commComment.PATH_2_DEPTH_VALUE.asc().nullsFirst()); // 루트 행 → 답글 행
    }

    private CommentOfPostReadModel toCommentOfPostReadModel(Record record) {
        CommentDeletionType deletionType = CommentDeletionType.from(
                record.getValue(commComment.IS_DELETED_SOFTLY), record.getValue(commComment.IS_DELETED_BY_ABUSE_REPORT));
        CommentDeletionType replyToDeletionType = CommentDeletionType.from(
                record.getValue(replyToComment.IS_DELETED_SOFTLY), record.getValue(replyToComment.IS_DELETED_BY_ABUSE_REPORT));

        return new CommentOfPostReadModel(
                record.getValue(memberProf.IMAGE_PATH),
                record.getValue(siteMember.NICKNAME),
                record.getValue(siteMember.IS_WITHDRAWN),
                record.getValue(commComment.PATH),
                record.getValue(commComment.CONTENT),
                record.getValue(commComment.LIKE_COUNT),
                record.getValue(isLiked),
                record.getValue(commComment.CREATED_AT).withNano(0),
                record.getValue(commComment.EDITED_AT) == null ? null : record.getValue(commComment.EDITED_AT).withNano(0),
                deletionType != null,
                deletionType,
                record.getValue(commComment.IS_CHOSEN),
                record.getValue(commComment.REPLY_TO_PATH),
                record.getValue(replyToComment.PATH) != null, // 답글 대상 행이 없으면 NULL → false
                record.getValue(replyToMember.NICKNAME),
                replyToDeletionType != null, // 답글 대상 행이 없으면 NULL → false
                replyToDeletionType,
                Boolean.TRUE.equals(record.getValue(replyToMember.IS_WITHDRAWN)) // 답글 대상 행이 없으면 NULL → false
        );
    }

    public PageImpl<CommentOfAuthorReadModel> findByAuthor(UUID authorId, Pageable pageable) {

        Optional<Record1<Integer>> totalComments = dsl.selectCount()
                .from(commComment)
                .join(siteMember).on(commComment.AUTH_MEMB_UUID.eq(siteMember.UUID))
                .join(commPost).on(commComment.POST_ULID.eq(commPost.ULID))
                .where(commComment.AUTH_MEMB_UUID.eq(authorId))
                .and(isNotDeleted)
                .and(commPost.IS_DELETED_SOFTLY.isFalse())
                .fetchOptional();

        if(totalComments.isPresent()) {
            int totalComment = totalComments.get().component1();

            Field<Boolean> isLiked = DSL.when(commentLike.MEMB_UUID.isNotNull(), true).otherwise(false);

            Field<Integer> totalCommentsOfPost = dsl.selectCount()
                    .from(commComment)
                    .where(commComment.POST_ULID.eq(commPost.ULID))
                    .asField();

            List<CommentOfAuthorReadModel> commentList = dsl.select(commComment.CONTENT,
                            commComment.CREATED_AT, commPost.TITLE, commPost.ULID,
                            isLiked, totalCommentsOfPost)
                    .from(commComment)
                    .join(siteMember).on(commComment.AUTH_MEMB_UUID.eq(siteMember.UUID))
                    .join(commPost).on(commComment.POST_ULID.eq(commPost.ULID))
                    .leftJoin(commentLike).on(commComment.POST_ULID.eq(commentLike.POST_ULID)
                            .and(commComment.PATH.eq(commentLike.PATH)))
                    .where(commComment.AUTH_MEMB_UUID.eq(authorId))
                    .and(isNotDeleted)
                    .and(commPost.IS_DELETED_SOFTLY.isFalse())
                    .groupBy(commComment.CONTENT, commComment.CREATED_AT,
                            commPost.TITLE, commPost.ULID, commentLike.MEMB_UUID)
                    .orderBy(commComment.CREATED_AT.desc())
                    .limit(pageable.getPageSize())
                    .offset(pageable.getOffset())
                    .fetch(record -> new CommentOfAuthorReadModel(
                            record.getValue(commComment.CONTENT), record.getValue(commComment.CREATED_AT).withNano(0),
                            record.getValue(commPost.TITLE), record.getValue(commPost.ULID),
                            record.getValue(isLiked), record.getValue(totalCommentsOfPost)
                    ));

            return new PageImpl<>(commentList, pageable, totalComment);
        } else {
            return new PageImpl<>(new ArrayList<>(), pageable, 0);
        }
    }

    public Optional<LocalDateTime> findLatestUpdatedAtByPost(String postUlid) {
        return Optional.ofNullable(
                dsl.select(DSL.max(commComment.UPDATED_AT))
                        .from(commComment)
                        .where(commComment.POST_ULID.eq(postUlid))
                        .fetchOne(DSL.max(commComment.UPDATED_AT))
        );
    }

    public Optional<LocalDateTime> findLatestUpdatedAtByAuthor(UUID authorId) {
        return Optional.ofNullable(
                dsl.select(DSL.max(commComment.UPDATED_AT))
                        .from(commComment)
                        .where(commComment.AUTH_MEMB_UUID.eq(authorId))
                        .fetchOne(DSL.max(commComment.UPDATED_AT))
        );
    }

    public Optional<LocalDateTime> findLatestAuthorWithdrawnAtByPost(String postUlid) {
        return Optional.ofNullable(
                dsl.select(DSL.max(siteMember.WITHDRAWN_AT))
                        .from(commComment)
                        .join(siteMember).on(commComment.AUTH_MEMB_UUID.eq(siteMember.UUID))
                        .where(commComment.POST_ULID.eq(postUlid))
                        .fetchOne(DSL.max(siteMember.WITHDRAWN_AT))
        );
    }

    public int findMaximumSiblingPathOrder(String postUlid, String path) {
        int dotIndex = path.indexOf('.');

        // 루트 댓글이면 루트 행들의 1-Depth 값, 대댓글이면 같은 루트 댓글 아래 행들의 2-Depth 값 중 최댓값
        Field<Integer> maximumSiblingOrder;
        Condition siblingCondition;
        if (dotIndex < 0) {
            maximumSiblingOrder = DSL.max(commComment.PATH_1_DEPTH_VALUE);
            siblingCondition = commComment.PATH_2_DEPTH_VALUE.isNull();
        } else {
            maximumSiblingOrder = DSL.max(commComment.PATH_2_DEPTH_VALUE);
            siblingCondition = commComment.PATH_1_DEPTH_VALUE.eq(Integer.parseInt(path.substring(0, dotIndex)));
        }

        Integer maximumOrder = dsl.select(maximumSiblingOrder)
                .from(commComment)
                .where(commComment.POST_ULID.eq(postUlid))
                .and(siblingCondition)
                .fetchOne(maximumSiblingOrder);
        return maximumOrder == null ? 0 : maximumOrder;
    }

    public boolean isCommentExists(String postUlid, String path) {
        return dsl.fetchExists(
                dsl.selectOne()
                        .from(commComment)
                        .where(commComment.POST_ULID.eq(postUlid))
                        .and(commComment.PATH.eq(path))
        );
    }

    public boolean isCommentDeleted(String postUlid, String path) {
        return dsl.fetchExists(
                dsl.selectOne()
                        .from(commComment)
                        .where(commComment.POST_ULID.eq(postUlid))
                        .and(commComment.PATH.eq(path))
                        .and(isNotDeleted.not())
        );
    }

    public boolean isCommentAuthorWithdrawn(String postUlid, String path) {
        return dsl.fetchExists(
                dsl.selectOne()
                        .from(commComment)
                        .join(siteMember).on(commComment.AUTH_MEMB_UUID.eq(siteMember.UUID))
                        .where(commComment.POST_ULID.eq(postUlid))
                        .and(commComment.PATH.eq(path))
                        .and(siteMember.IS_WITHDRAWN.isTrue())
        );
    }

    public boolean isCommentWrittenByAuthor(String postUlid, String path, UUID authorId) {
        return dsl.fetchExists(
                dsl.selectOne()
                        .from(commComment)
                        .where(commComment.POST_ULID.eq(postUlid))
                        .and(commComment.PATH.eq(path))
                        .and(commComment.AUTH_MEMB_UUID.eq(authorId))
        );
    }
}
