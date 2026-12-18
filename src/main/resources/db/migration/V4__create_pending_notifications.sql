-- Postings waiting to be sent to a user in the next digest (notification module, docs/adr/0013
-- and 0014). The data comes from the PostingScored event, so the digest does not depend on
-- other modules when it is built. No email address is stored here.
CREATE TABLE pending_notifications (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     TEXT        NOT NULL,
    posting_id  BIGINT      NOT NULL,
    title       TEXT        NOT NULL,
    url         TEXT        NOT NULL,
    score       INT         NOT NULL,
    explanation TEXT        NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- NULL until the digest that contains it has been accepted by the mail server.
    sent_at     TIMESTAMPTZ,
    -- A redelivered event must not create a second entry.
    CONSTRAINT pending_notifications_user_posting_key UNIQUE (user_id, posting_id)
);

CREATE INDEX pending_notifications_unsent_idx ON pending_notifications (user_id) WHERE sent_at IS NULL;
