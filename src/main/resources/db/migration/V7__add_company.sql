-- The name of the company that published a posting, read from the title of the feed (docs/adr/0027).
-- NULL when the feed has none, and for the rows stored before this change.
ALTER TABLE postings ADD COLUMN company TEXT;
ALTER TABLE pending_notifications ADD COLUMN company TEXT;
