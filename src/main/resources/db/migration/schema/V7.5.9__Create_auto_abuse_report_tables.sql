CREATE TABLE public.comm_post_auto_abu_rep (
    post_ulid     VARCHAR(26)                 NOT NULL,
    score         INTEGER                     NOT NULL,
    matched_words jsonb                       NOT NULL,
    detected_at   timestamp without time zone NOT NULL,
    CONSTRAINT "PK_COMM_POST_AUTO_ABU_REP" PRIMARY KEY (post_ulid)
);

CREATE TABLE public.comm_comment_auto_abu_rep (
    post_ulid     VARCHAR(26)                 NOT NULL,
    path          text                        NOT NULL,
    score         INTEGER                     NOT NULL,
    matched_words jsonb                       NOT NULL,
    detected_at   timestamp without time zone NOT NULL,
    CONSTRAINT "PK_COMM_COMMENT_AUTO_ABU_REP" PRIMARY KEY (post_ulid, path)
);
