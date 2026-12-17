-- A job posting read from a public source. Postings are public data and are not
-- owned by a user; scores per user come in a later migration.
CREATE TABLE postings (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    source       TEXT        NOT NULL,
    external_id  TEXT        NOT NULL,
    title        TEXT        NOT NULL,
    description  TEXT,
    url          TEXT        NOT NULL,
    published_at TIMESTAMPTZ,
    fetched_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    -- The same posting is stored once: this is how duplicates are rejected
    -- until a faster check is added (see docs/adr/0001 and 0007).
    CONSTRAINT postings_source_external_id_key UNIQUE (source, external_id)
);
