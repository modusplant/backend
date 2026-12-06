ALTER TABLE public.prohibited_word
    ADD CONSTRAINT "CHK_PROHIBITED_WORD_SEVERITY"
    CHECK (severity >= 1);
