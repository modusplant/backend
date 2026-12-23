-- 1. 탈퇴한 회원의 닉네임을 null로 저장할 수 있도록 NOT NULL 제약 조건 제거
ALTER TABLE public.comm_notification ALTER COLUMN actor_nickname DROP NOT NULL;

-- 2. 이미 탈퇴한 회원이 행위자인 알림의 닉네임 삭제
UPDATE public.comm_notification
SET actor_nickname = NULL
FROM public.site_member
WHERE comm_notification.actor_id = site_member.uuid
  AND site_member.is_withdrawn;
