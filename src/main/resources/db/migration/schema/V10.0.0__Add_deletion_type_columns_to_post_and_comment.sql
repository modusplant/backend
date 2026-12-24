-- 1. 디폴트 값 없이 nullable 컬럼으로 추가
ALTER TABLE public.comm_post ADD COLUMN is_deleted_softly boolean;
ALTER TABLE public.comm_comment ADD COLUMN is_deleted_by_abuse_report boolean;

-- 2. 기존 게시글은 모두 삭제되지 않은 게시글이므로 false로 설정
UPDATE public.comm_post SET is_deleted_softly = false;

-- 3. 삭제된 댓글 중 저자가 삭제하지 않은 댓글은 신고 승인으로 삭제된 것이므로 true, 나머지는 false로 설정하고,
--    is_deleted에는 저자의 삭제 여부만 남김
UPDATE public.comm_comment
SET is_deleted_by_abuse_report = is_deleted AND NOT is_deleted_by_author,
    is_deleted = is_deleted_by_author;

-- 4. NOT NULL 제약 조건 추가
ALTER TABLE public.comm_post ALTER COLUMN is_deleted_softly SET NOT NULL;
ALTER TABLE public.comm_comment ALTER COLUMN is_deleted_by_abuse_report SET NOT NULL;

-- 5. 저자의 삭제 여부를 담은 is_deleted의 이름을 변경하고, 값이 중복되는 is_deleted_by_author 제거
ALTER TABLE public.comm_comment RENAME COLUMN is_deleted TO is_deleted_softly;
ALTER TABLE public.comm_comment DROP COLUMN is_deleted_by_author;
