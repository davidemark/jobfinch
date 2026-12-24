# Run JobFinch as a service (rootless Podman, no Kafka)

For a small always-on computer, for example a home server. It runs the application without Kafka
(see [docs/adr/0023](../docs/adr/0023-kafka-is-optional.md)) and PostgreSQL, as services of one
normal user (not root), with systemd "quadlet" files.

## What you need
- Linux with Podman 5 or newer and systemd, and a user that is not root.
- `loginctl enable-linger <user>` (run once as root). Without it the services of the user stop at
  logout and do not start at boot.
- About 2 GB of RAM for the two containers (limits: application 1 GB, database 512 MB).

## Install
1. Clone the repository and run `sh deploy/install.sh`. It builds the image
   (`localhost/jobfinch:latest`; on a very small computer build it elsewhere, load it with
   `podman save localhost/jobfinch:latest | ssh user@host podman load` and run the script with
   `JOBFINCH_SKIP_BUILD=1`), copies the quadlet and timer files to `~/.config/` and does not
   start anything yet.
2. Create the files in `~/.config/jobfinch/` (the folder is private, mode 700). They are personal and
   never go in the repository:
   - `jobfinch.env`, mode 600. Start from `.env.example`. Needed name: `POSTGRES_PASSWORD`
     (the database name and user are `jobsearch`, set in the quadlet files); for real email `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`,
     `MAIL_PASSWORD`, `MAIL_AUTH`, `MAIL_STARTTLS`, `MAIL_FROM` (see the README, "Send real emails").
     Here the host is `MAIL_HOST`, not `MAIL_HOST_IN_CONTAINER`.
   - `sources.yml`: the feeds to read.
   - `profiles/<user>.yml`: one file per user (see `examples/example-user.yml`).
   `sources.yml` and the profiles must be readable by the application inside the container, which
   runs as another user id: `chmod 644 sources.yml profiles/*.yml` and `chmod 755 profiles`. The
   env file stays `600`; the folder `~/.config/jobfinch` stays `700` (private).
3. Run `sh deploy/install.sh` again: it starts the application and the daily backup.

The download times and the digest time are written in `quadlet/jobfinch-app.container`
(Europe/Rome: downloads at 01:00, 07:00, 13:00 and 19:00, digest at 08:00). Change them there.

## Daily use
- Logs: `journalctl --user -u jobfinch-app -f`
- Status: `systemctl --user status jobfinch-app jobfinch-postgres`
- Restart: `systemctl --user restart jobfinch-app`
- Update: `git pull`, then `sh deploy/install.sh`, then `systemctl --user restart jobfinch-app`.
- A crashed container is started again by systemd (`Restart=always`). After a reboot both services
  start by themselves (the database first; the application waits until it answers).

## Backup and restore
- A timer saves the database every day at 03:30 to `~/backups/jobfinch/` (14 copies are kept). Run it
  by hand with `jobfinch-backup`. The folder can be changed with `JOBFINCH_BACKUP_DIR`.
- A copy on the same disk does not protect from a dead disk: copy that folder to another place too.
- Restore (the application stopped): `systemctl --user stop jobfinch-app`, then
  `gunzip -c <file>.sql.gz | podman exec -i jobfinch-postgres sh -c 'psql -U "$POSTGRES_USER" "$POSTGRES_DB"'`
  into an empty database, then start the application again.
