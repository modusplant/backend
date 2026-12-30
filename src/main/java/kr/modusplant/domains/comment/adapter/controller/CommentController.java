package kr.modusplant.domains.comment.adapter.controller;

import kr.modusplant.domains.comment.adapter.helper.CommentValidationHelper;
import kr.modusplant.domains.comment.domain.aggregate.Comment;
import kr.modusplant.domains.comment.domain.event.CommentRegisterEvent;
import kr.modusplant.domains.comment.domain.event.CommentRegisterRollbackEvent;
import kr.modusplant.domains.comment.domain.exception.enums.CommentErrorCode;
import kr.modusplant.domains.comment.domain.vo.*;
import kr.modusplant.domains.comment.domain.vo.nullobject.EmptyReplyToCommentPath;
import kr.modusplant.domains.comment.usecase.model.CommentOfAuthorReadModel;
import kr.modusplant.domains.comment.usecase.port.mapper.CommentMapper;
import kr.modusplant.domains.comment.usecase.port.repository.CommentCacheRepository;
import kr.modusplant.domains.comment.usecase.port.repository.CommentCommandRepository;
import kr.modusplant.domains.comment.usecase.port.repository.CommentQueryRepository;
import kr.modusplant.domains.comment.usecase.request.CommentRegisterRequest;
import kr.modusplant.domains.comment.usecase.request.CommentUpdateRequest;
import kr.modusplant.domains.comment.usecase.response.CommentCursorPageResponse;
import kr.modusplant.domains.comment.usecase.response.CommentOfPostResponse;
import kr.modusplant.domains.comment.usecase.response.CommentOffsetPageResponse;
import kr.modusplant.infrastructure.prohibitedword.ProhibitedWordHolder;
import kr.modusplant.infrastructure.prohibitedword.event.CommentProhibitedWordMatchInspectedEvent;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordInspectionAndMaskingResult;
import kr.modusplant.shared.exception.InvalidValueException;
import kr.modusplant.shared.exception.NotFoundValueException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
@Service
@Transactional
@Slf4j
public class CommentController {
    private final CommentMapper mapper;
    private final CommentQueryRepository queryRepository;
    private final CommentCommandRepository commandRepository;
    private final CommentCacheRepository cacheRepository;
    private final CommentValidationHelper commentValidationHelper;
    private final ProhibitedWordHolder prohibitedWordHolder;
    private final ApplicationEventPublisher applicationEventPublisher;

    @Transactional(readOnly = true)
    public List<CommentOfPostResponse> gatherByPost_v1(String postUlid, UUID authorId) {
        ParentPostId parentPostId = ParentPostId.create(postUlid);
        commentValidationHelper.validateIfParentPostExists(parentPostId);
        commentValidationHelper.validateIfParentPostIsNotDeleted(parentPostId);

        return queryRepository.findByPost(parentPostId, CommentViewerId.create(authorId))
                .stream().map(mapper::toCommentOfPostResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CommentCursorPageResponse gatherByPost_v2(String postUlid, String lastPath, Integer size, UUID authorId) {
        ParentPostId parentPostId = ParentPostId.create(postUlid);
        CommentPageSize pageSize = CommentPageSize.create(size);
        CommentViewerId commentViewerId = CommentViewerId.create(authorId);
        commentValidationHelper.validateIfParentPostExists(parentPostId);
        commentValidationHelper.validateIfParentPostIsNotDeleted(parentPostId);

        List<CommentOfPostResponse> responses;
        if (lastPath != null) { // 특정 lastPath 이후부터 조회
            CommentPath commentPath = CommentPath.create(lastPath);
            commentValidationHelper.validateIfCommentExists(parentPostId, commentPath);
            responses = queryRepository.findByPost(parentPostId, commentPath, pageSize, commentViewerId)
                    .stream().map(mapper::toCommentOfPostResponse)
                    .toList();
        } else { // 첫 댓글 데이터부터 조회
            responses = queryRepository.findByPost(parentPostId, null, pageSize, commentViewerId)
                    .stream().map(mapper::toCommentOfPostResponse)
                    .toList();
        }

        if (responses.size() > pageSize.getValue()) { // hasNext == true
            List<CommentOfPostResponse> returnedResponses = responses.subList(0, pageSize.getValue());
            return CommentCursorPageResponse.of(
                    returnedResponses, returnedResponses.getLast().path(), true);
        } else { // hasNext == false
            if (!responses.isEmpty()) {
                return CommentCursorPageResponse.of(
                        responses, responses.getLast().path(), false);
            } else {
                return CommentCursorPageResponse.of(
                        responses, null, false);
            }
        }
    }

    @Transactional(readOnly = true)
    public CommentOffsetPageResponse<CommentOfAuthorReadModel> gatherByAuthor(UUID authorId, Pageable pageable) {
        commentValidationHelper.validateIfAuthorExists(CommentAuthorId.fromUuid(authorId));

        Page<CommentOfAuthorReadModel> result = queryRepository.findByAuthor(CommentAuthorId.fromUuid(authorId), pageable);
        return mapper.toCommentPageResponseWithOnePlusPage(result);
    }

    public void register(CommentRegisterRequest request, UUID authorId) {
        ParentPostId parentPostId = ParentPostId.create(request.postId());
        CommentPath path = CommentPath.create(request.path());
        ReplyToCommentPath replyToPath = ReplyToCommentPath.create(request.replyToPath());
        CommentAuthorId commentAuthorId = CommentAuthorId.fromUuid(authorId);
        commentValidationHelper.validateIfAuthorCanWriteWithinPost(parentPostId, commentAuthorId);
        validateIfParentCommentExists(parentPostId, path);
        if (!(replyToPath instanceof EmptyReplyToCommentPath)) {
            validateIfReplyToCommentPathIsValid(parentPostId, path, replyToPath);
        }
        ProhibitedWordInspectionAndMaskingResult contentInspectionAndMaskingResult =
                prohibitedWordHolder.inspectAndMaskProhibitedWord(request.content());
        String maskedContent = contentInspectionAndMaskingResult.maskedText();

        applicationEventPublisher.publishEvent(
                CommentRegisterRollbackEvent.create(authorId, request.postId(), request.path()));
        Optional<CommentPath> optionalReservedPath =
                cacheRepository.reservePathWithIdempotencyMarker(parentPostId, path, commentAuthorId,
                        () -> queryRepository.findMaximumSiblingPathOrder(parentPostId, path));
        if (optionalReservedPath.isEmpty()) {
            return;
        }
        CommentPath reservedPath = optionalReservedPath.get();

        Comment comment = Comment.create(
                parentPostId, reservedPath, replyToPath, commentAuthorId, CommentContent.create(maskedContent));
        commandRepository.save(comment);

        applicationEventPublisher.publishEvent(
                CommentRegisterEvent.create(authorId, request.postId(), reservedPath.getValue(), maskedContent)
        );
        if (!contentInspectionAndMaskingResult.matches().isEmpty()) {
            applicationEventPublisher.publishEvent(CommentProhibitedWordMatchInspectedEvent.create(
                    request.postId(), reservedPath.getValue(), List.of(contentInspectionAndMaskingResult.matches()),
                    contentInspectionAndMaskingResult.isMaskCharacterPresent()));
        }
    }

    public void updateContent(CommentUpdateRequest request, UUID authorId) {
        ParentPostId parentPostId = ParentPostId.create(request.postId());
        CommentPath path = CommentPath.create(request.path());
        CommentAuthorId commentAuthorId = CommentAuthorId.fromUuid(authorId);
        commentValidationHelper.validateIfAuthorCanWriteCommentWithinPost(parentPostId, path, commentAuthorId);
        commentValidationHelper.validateIfReplyToCommentAuthorIsNotWithdrawn(parentPostId, path);
        ProhibitedWordInspectionAndMaskingResult contentInspectionAndMaskingResult =
                prohibitedWordHolder.inspectAndMaskProhibitedWord(request.content());

        commandRepository.updateContent(parentPostId, path,
                CommentContent.create(contentInspectionAndMaskingResult.maskedText()));

        applicationEventPublisher.publishEvent(CommentProhibitedWordMatchInspectedEvent.create(
                request.postId(), request.path(), List.of(contentInspectionAndMaskingResult.matches()),
                contentInspectionAndMaskingResult.isMaskCharacterPresent()));
    }

    public void delete(String postUlid, String commentPath, UUID authorId) {
        ParentPostId parentPostIdVo = ParentPostId.create(postUlid);
        CommentPath commentPathVO = CommentPath.create(commentPath);
        CommentAuthorId commentAuthorId = CommentAuthorId.fromUuid(authorId);
        commentValidationHelper.validateIfAuthorCanWriteCommentWithinPost(parentPostIdVo, commentPathVO, commentAuthorId);

        commandRepository.deleteCommentByAuthor(ParentPostId.create(postUlid), CommentPath.create(commentPath));
    }

    private void validateIfParentCommentExists(ParentPostId parentPostId, CommentPath path) {
        String pathValue = path.getValue();
        if (!pathValue.contains(".")) {
            return;
        }
        String parentCommentPath = pathValue.substring(0, pathValue.lastIndexOf("."));
        if (!queryRepository.isCommentExists(parentPostId, CommentPath.create(parentCommentPath))) {
            throw new NotFoundValueException(CommentErrorCode.NOT_FOUND_PARENT_COMMENT, "commentPath");
        }
    }

    private void validateIfReplyToCommentPathIsValid(ParentPostId parentPostId, CommentPath path, ReplyToCommentPath replyToPath) {
        String[] pathSegments = path.getValue().split("\\.");
        String[] replyToPathSegments = replyToPath.getValue().split("\\.");
        if (replyToPathSegments.length != 2
                || pathSegments.length != 2
                || !replyToPathSegments[0].equals(pathSegments[0])) {
            throw new InvalidValueException(CommentErrorCode.INVALID_REPLY_TO_COMMENT_PATH, "replyToPath");
        }
        CommentPath replyToCommentVO = CommentPath.create(replyToPath.getValue());
        commentValidationHelper.validateIfCommentExists(parentPostId, replyToCommentVO);
        commentValidationHelper.validateIfCommentIsNotDeleted(parentPostId, replyToCommentVO);
        commentValidationHelper.validateIfCommentAuthorIsNotWithdrawn(parentPostId, replyToCommentVO);
    }
}
