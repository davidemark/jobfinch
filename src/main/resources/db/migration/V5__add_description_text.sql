-- Plain text of the description, made from the HTML one (docs/adr/0016). The original stays in
-- "description" so the cleaning can be improved and applied again: a closed posting cannot be
-- downloaded again. Rows imported before this migration have no clean text (NULL); there is no
-- real data yet, so no backfill is written.
ALTER TABLE postings ADD COLUMN description_text TEXT;
