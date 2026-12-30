-- 1. 디폴트 값 없이 nullable 컬럼으로 추가
ALTER TABLE public.comm_comment ADD COLUMN ver integer;

-- 2. 기존 레코드의 버전을 0으로 설정
UPDATE public.comm_comment SET ver = 0;

-- 3. NOT NULL 제약 조건 추가
ALTER TABLE public.comm_comment ALTER COLUMN ver SET NOT NULL;
