# project-jobsearch

A job radar: it will watch public job feeds, score each posting against a user's skills
and send a short digest of the ones worth reading.

The name is provisional.

## Status

Early setup. **There is no application code yet**, so there is nothing to build or run.
Everything below describes what is planned, not what exists.

## Planned behaviour

1. Fetch postings from public feeds and official job-board APIs.
2. Normalize them into one format and drop the ones already seen.
3. Score each posting against the skills of each user.
4. Send each user a digest.

The service is meant to be multi-user from the start: every user has their own profile,
skills and notification channel, and nothing is shared between users by default.

## Planned stack

| Part | Role |
|------|------|
| Java, Spring Boot | Application and REST API |
| PostgreSQL | Postings, users, scores |
| Kafka | Events between the pipeline steps, so a new consumer can be added without changing the others |
| Redis | Deduplication of seen postings, per-source rate limiting, cache of fetched pages |
| Spring AI with a local Ollama model | Optional module, off by default: explains why a posting fits or not |
| Testcontainers | Integration tests against real services |
| Podman | Containers (`Containerfile`, `podman compose`) |
| GitHub Actions | Tests only, no deployment |

## Rules for the sources

- Only public feeds and official APIs: nothing behind a login.
- Respect each site's terms of use and robots rules, and leave out a source that forbids
  automated reading.
- Rate-limit every source and identify the client honestly.

## Configuration

Secrets are never committed. Local values go in `.env`, which git ignores;
`.env.example` lists the variable names without values.

## License

All rights reserved, see [LICENSE](LICENSE). No permission is granted to use, copy,
modify or redistribute this code.
