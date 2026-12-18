-- The score of a posting for a user (matching module, docs/adr/0011).
-- posting_id has no foreign key on purpose: the posting belongs to another module
-- (docs/adr/0002), and matching only knows its id from the event.
CREATE TABLE scores (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    posting_id        BIGINT      NOT NULL,
    user_id           TEXT        NOT NULL,
    score             INT         NOT NULL,
    meets_threshold   BOOLEAN     NOT NULL,
    explanation       TEXT        NOT NULL,
    scored_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- An event can be delivered twice (docs/adr/0012): the same posting is scored
    -- once for each user.
    CONSTRAINT scores_posting_user_key UNIQUE (posting_id, user_id)
);

CREATE INDEX scores_by_user_idx ON scores (user_id, meets_threshold);
