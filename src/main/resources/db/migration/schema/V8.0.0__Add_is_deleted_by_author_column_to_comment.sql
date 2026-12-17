-- 1. 디폴트 값 없이 nullable 컬럼으로 추가
ALTER TABLE public.comm_comment
ADD COLUMN is_deleted_by_author boolean;

-- 2. 기존 레코드 중 삭제된 댓글은 모두 작성자가 삭제한 것이므로 true, 나머지는 false로 설정
UPDATE public.comm_comment
SET is_deleted_by_author = is_deleted;

-- 3. NOT NULL 제약 조건 추가
ALTER TABLE public.comm_comment
ALTER COLUMN is_deleted_by_author SET NOT NULL;
