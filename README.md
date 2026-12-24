# JobFinch

<img src="assets/jobfinch-logo.png" alt="JobFinch logo: a pixel-art canary" width="132">

A job radar. It reads public job feeds, scores each posting against the skills of each
user, and sends a short digest by email with the postings worth reading.

A finch is a small bird that finds things.

## Status

The first version (an MVP) works from the feed to the email, and it is tested. It is run by
hand: there is no service yet, and no web interface.

What exists:

| Step | What it does |
|------|--------------|
| Download | Reads the Teamtailor feeds of a private list of companies, four times a day |
| Clean and store | Turns the HTML description into plain text and stores each posting once |
| Score | Compares each posting with the skills of each user and keeps the reasons for the score |
| Digest | Sends each user one email a day (HTML with the logo, and plain text) with the postings above their threshold |

Between the first two steps the posting travels through Kafka (see
[docs/adr/0020](docs/adr/0020-send-stored-postings-through-kafka.md)).

Planned, not built, in no fixed order: a real mail server, a service that
starts the application with the computer, and an optional module with a local language model.
Redis is a possible later step, as a learning goal and only for a real use, such as a limit of
requests per site: see [docs/adr/0021](docs/adr/0021-scale-limits-and-what-would-change.md) for
why the application does not need it today.

## How it works

One application, split into three modules that only talk through events (see
[docs/adr/0002](docs/adr/0002-modular-monolith.md) and
[0012](docs/adr/0012-events-between-modules.md)):

```
ingestion  --PostingStored-->  matching  --PostingScored-->  notification
 download, clean,   (Kafka)     profiles, scores,  (in-process)  pending list,
 store postings                 reasons                          daily digest
```

Spring Modulith checks in the build that a module does not use the inside of another one.
Every choice, with the alternatives and the reasons, is written down in
[docs/adr](docs/adr).

## Stack

| Part | Used for |
|------|----------|
| Java 25, Spring Boot | The application |
| Spring Modulith | Module boundaries and events between modules |
| PostgreSQL, Flyway, Spring Data JPA | Data, schema migrations, data access |
| Kafka (KRaft, one node) | The "posting stored" event between ingestion and matching |
| Mailpit | A fake mail server for development: no email leaves the computer |
| Testcontainers | Tests against real PostgreSQL, Kafka and Mailpit |
| Podman or Docker | Containers for development and tests |
| GitHub Actions | Runs the tests on every push; no deployment |

## Run it

You need Git and a container engine with Compose: Podman with `podman-compose`, or Docker with
Docker Compose. You do not need Java or Maven: the application is built inside a container
(see [docs/adr/0019](docs/adr/0019-package-the-application-as-a-container-image.md)).

1. Get the code:
   ```
   git clone https://github.com/davidemark/jobfinch.git
   cd jobfinch
   ```
2. Create `.env` with the database password. Use letters and numbers only:
   ```
   POSTGRES_PASSWORD=choose-a-password
   ```
   Every other setting has a default. `.env.example` lists the names. A variable that is
   written but left empty is empty, it does not mean "use the default".
3. Create one profile per user, in `profiles/<id>.yml`, from `examples/example-user.yml`.
4. Create `sources.yml` with the feeds to read, from `examples/example-sources.yml`.
   Read the terms of a site before adding it.
5. Build and start everything (the database, Kafka, the mail server and the application):
   ```
   podman-compose --profile app up -d --build
   ```
   The first build takes a few minutes. Kafka needs about 30 seconds to be ready.
6. Look at the application and at the email:
   ```
   podman-compose logs -f app
   ```
   The digest can be read in Mailpit at `http://localhost:8025`. Nothing leaves the computer.
7. Stop everything with `podman-compose --profile app down`. The data stays. Add `-v` to delete
   the database too.

After a change in the code: `git pull`, then step 5 again.

Downloads run at 01:00, 07:00, 13:00 and 19:00 and the digest at 08:00 (Europe/Rome by
default, see `application.yaml`). To try it at once, add `FETCH_CRON`, `FETCH_ZONE`,
`DIGEST_CRON` and `DIGEST_ZONE` to `.env` (a Spring cron expression, in quotes, for example
`FETCH_CRON="0 20 22 * * *"` for 22:20 in the zone you set) and run step 5 again. Remove the
lines afterwards. Every download is a request to another company's site: try it once, not often.

### Send real emails

By default the digest goes to Mailpit, a fake mail server that shows the emails in a web page.
To send real emails, put the settings of a mail service in `.env` (never in the repository). The
service gives you the host, the port, a user name and a password. Keep only the lines you need:

```
MAIL_HOST_IN_CONTAINER=<smtp host of the service>
MAIL_PORT_IN_CONTAINER=587
MAIL_USERNAME=<user name>
MAIL_PASSWORD=<password>
MAIL_AUTH=true
MAIL_STARTTLS=true
MAIL_FROM=<an address the service allows to send from>
```

`MAIL_HOST_IN_CONTAINER` and `MAIL_PORT_IN_CONTAINER` are for the application in a container. For
the jar run by hand use `MAIL_HOST` and `MAIL_PORT` instead. Use port 587 (or the one the service
gives for STARTTLS). Most services only send from an address of a domain you have verified with
them. The address that receives the digest is in the profile of each user. A test service that
only catches emails (a "sandbox") does not send them to real inboxes.

## Run without Kafka (small computers)

Kafka uses about half of the memory of the whole stack (see
[docs/adr/0023](docs/adr/0023-make-kafka-optional-for-small-computers.md)). On a small computer,
start the application with the profile `no-kafka`. Then the event "posting stored" is handled
inside the application and no broker is needed:

```
podman-compose --profile app-no-kafka up -d --build postgres mailpit app-no-kafka
```

Name the services as shown, so Kafka does not start. The same switch works for the jar:
`SPRING_PROFILES_ACTIVE=no-kafka`. Kafka stays the normal way and is what the tests use, apart
from one test that runs the whole path with the profile.

## Run the jar by hand (for development)

Use this when you work on the code: a change is faster to try than with a new image. You need
Java 25 and Maven too. The database, Kafka and the mail server still run in containers; only
the application runs on your computer.

1. Start the services, without the application:
   ```
   podman-compose up -d
   ```
2. Build the jar:
   ```
   mvn -B package -DskipTests
   ```
3. Give the settings of `.env` to the application (it does not read the file by itself):
   ```
   set -a; . ./.env; set +a
   ```
4. Run it, with the folder of profiles and the list of sources:
   ```
   PROFILES_DIR=profiles SOURCES_FILE=sources.yml java -jar target/jobfinch-0.0.1-SNAPSHOT.jar
   ```

The log is in the terminal, and `Ctrl+C` stops the application. Do not run this and the
container at the same time: both would read the same Kafka topic and download the same feeds.

## Tests

`mvn verify` runs all the tests. They need a container engine: with Docker nothing else is
needed; with Podman point Testcontainers to its socket, for example
`DOCKER_HOST=unix:///run/user/$(id -u)/podman/podman.sock mvn verify`.

## When something goes wrong

Events that did not finish (for example because Kafka was down) are sent again every 5
minutes. If one is still stuck after 30 minutes, the log has an ERROR that says so, and every
message in the dead-letter topic is also an ERROR. Look for `ERROR` in the log of the
application. See [docs/adr/0024](docs/adr/0024-retry-and-report-events-that-did-not-finish.md).

## Limits

- **Run one copy only.** The download and the digest are scheduled inside the application, so
  two copies would download every feed twice and send every digest twice.
- Company: the digest shows "Title · Company". The company is the title of the feed (see [docs/adr/0027](docs/adr/0027-show-the-company-in-the-digest.md)).
- Places: a posting is scored if it is in one of the `countries` of your profile, or the feed says it
  is fully remote, or the feed gives no country (see
  [docs/adr/0025](docs/adr/0025-filter-postings-by-country.md)). Without the list every country is
  accepted. Only the Teamtailor feed gives places for now.
- Profiles are files and the application has no web interface. It is built for one person or a
  few.
- [docs/adr/0021](docs/adr/0021-scale-limits-and-what-would-change.md) says what would break
  first with many users and what would change.

## Rules for the sources

- Only public feeds and official APIs: nothing behind a login.
- Respect each site's terms of use and robots rules, and leave out a source that forbids
  automated reading.
- Rate-limit every source and identify the client honestly: the client name is
  `jobfinch/<version>`, with no personal data.
- The text of a posting comes from other people. When a language model is added, that text
  is treated as untrusted, with protections against prompt injection designed in that step.

## Personal data and secrets

Nothing personal is committed. Profiles, the list of sources and `.env` stay outside version
control (they are in `.gitignore`); the `examples` folder has invented values only.
`.env.example` lists the variable names without values.

## License

Copyright (c) 2026 Davide Mark Sardella. All rights reserved, see [LICENSE](LICENSE). The code is
published to be read and evaluated. No permission is granted to use, copy, modify or
redistribute it. Outside contributions are not accepted, see
[docs/adr/0022](docs/adr/0022-keep-all-rights-reserved.md).
