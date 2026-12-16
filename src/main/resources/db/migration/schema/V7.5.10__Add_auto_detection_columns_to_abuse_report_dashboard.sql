ALTER TABLE public.comm_post_abuse_report_dashboard ADD COLUMN is_auto_detected BOOLEAN;
ALTER TABLE public.comm_post_abuse_report_dashboard ADD COLUMN auto_detected_at timestamp without time zone;

UPDATE public.comm_post_abuse_report_dashboard SET is_auto_detected = false;

ALTER TABLE public.comm_post_abuse_report_dashboard ALTER COLUMN is_auto_detected SET NOT NULL;
ALTER TABLE public.comm_post_abuse_report_dashboard ALTER COLUMN first_reported_at DROP NOT NULL;
ALTER TABLE public.comm_post_abuse_report_dashboard ALTER COLUMN last_reported_at DROP NOT NULL;

ALTER TABLE public.comm_comment_abuse_report_dashboard ADD COLUMN is_auto_detected BOOLEAN;
ALTER TABLE public.comm_comment_abuse_report_dashboard ADD COLUMN auto_detected_at timestamp without time zone;

UPDATE public.comm_comment_abuse_report_dashboard SET is_auto_detected = false;

ALTER TABLE public.comm_comment_abuse_report_dashboard ALTER COLUMN is_auto_detected SET NOT NULL;
ALTER TABLE public.comm_comment_abuse_report_dashboard ALTER COLUMN first_reported_at DROP NOT NULL;
ALTER TABLE public.comm_comment_abuse_report_dashboard ALTER COLUMN last_reported_at DROP NOT NULL;
