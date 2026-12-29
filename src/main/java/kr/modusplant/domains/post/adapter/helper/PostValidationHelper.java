package kr.modusplant.domains.post.adapter.helper;

import kr.modusplant.domains.post.domain.exception.enums.PostErrorCode;
import kr.modusplant.domains.post.domain.vo.PostId;
import kr.modusplant.domains.post.usecase.port.repository.PostRepository;
import kr.modusplant.shared.exception.NotAccessibleException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PostValidationHelper {
    private final PostRepository postRepository;

    public void validateIfPostIsNotDeletedSoftly(PostId postId) {
        if (postRepository.isDeletedSoftly(postId)) {
            throw new NotAccessibleException(PostErrorCode.SOFTLY_DELETED_POST, "post", postId.getValue());
        }
    }
}
