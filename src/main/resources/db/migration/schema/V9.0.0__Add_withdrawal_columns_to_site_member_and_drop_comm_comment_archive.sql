-- 1. 디폴트 값 없이 nullable 컬럼으로 추가
ALTER TABLE public.site_member ADD COLUMN is_withdrawn boolean;
ALTER TABLE public.site_member ADD COLUMN withdrawn_at timestamp without time zone;

-- 2. 기존 회원은 모두 탈퇴하지 않은 회원이므로 false로 설정
UPDATE public.site_member SET is_withdrawn = false;

-- 3. NOT NULL 제약 조건 추가
ALTER TABLE public.site_member ALTER COLUMN is_withdrawn SET NOT NULL;

-- 4. 탈퇴한 회원만 닉네임이 null일 수 있도록 설정
ALTER TABLE public.site_member ALTER COLUMN nickname DROP NOT NULL;
ALTER TABLE public.site_member ADD CONSTRAINT "CHK_SITE_MEMBER_NICKNAME" CHECK (nickname IS NOT NULL OR is_withdrawn);

-- 5. 댓글 아카이브 테이블 삭제
DROP TABLE public.comm_comment_archive;
