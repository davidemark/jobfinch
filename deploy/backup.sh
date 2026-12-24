#!/bin/sh
# Saves a copy of the JobFinch database, one file a day, and keeps the last 14.
# The database name and user are read inside the container, so no secret is in this file.
# Restore: see deploy/README.md.
set -eu
dir="${JOBFINCH_BACKUP_DIR:-$HOME/backups/jobfinch}"
mkdir -p "$dir"
file="$dir/jobfinch-$(date +%F).sql.gz"
podman exec jobfinch-postgres sh -c 'pg_dump -U "$POSTGRES_USER" "$POSTGRES_DB"' | gzip > "$file.part"
mv "$file.part" "$file"
# Delete the copies older than 14 days.
find "$dir" -name 'jobfinch-*.sql.gz' -mtime +14 -delete
echo "backup written: $file"
