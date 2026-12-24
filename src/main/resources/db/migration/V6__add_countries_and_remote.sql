-- Where a posting is (the countries of its locations) and whether the feed says it is fully remote
-- (docs/adr/0025). Postings stored before this keep an empty list: "country unknown".
ALTER TABLE postings
    ADD COLUMN countries TEXT[]  NOT NULL DEFAULT '{}',
    ADD COLUMN remote    BOOLEAN NOT NULL DEFAULT FALSE;
