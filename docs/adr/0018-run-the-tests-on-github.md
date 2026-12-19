# 0018. Run the tests on GitHub for every push

Date: 2026-12-19
Status: accepted

## Context
Until now the tests run by hand, on another computer. Nothing checks a commit by
itself, so a mistake can be found late. The repository is private now and may become
public.

## Decision
1. A workflow runs `mvn verify` on every push to master and on every pull request to
   master.
   Why: it is the same command used by hand, and it fails when a test fails. Pull requests
   are included because other people will send changes if the project becomes public.
2. It runs on a GitHub Ubuntu runner with Java 25 (Temurin) and a Maven cache.
   Why: the runner already has Docker, which Testcontainers needs for the PostgreSQL and
   Mailpit containers (0007); the cache makes later runs faster.
3. No deploy, no secrets, read-only access (`contents: read`).
   Why: the tests need no secrets, and a workflow that cannot write or read secrets cannot
   leak or change anything, even if one of its actions is compromised.
4. Each action is pinned to a full commit, with its version in a comment.
   Why: the owner of an action can move a tag to other code, but not a commit. Attacks
   through moved tags have happened.
5. A newer run for the same branch cancels the older one, and a run stops after 20 minutes.
   Why: it saves free minutes and ends a run that is stuck.

## Alternatives
- Keep running the tests by hand: it works, but it depends on a person and on a computer
  being on.
- Another CI system (a self-hosted Jenkins, GitLab CI): an extra system to keep running,
  and the repository is already on GitHub.
- Pin actions by tag (`@v7`): easier to update, but weaker against a moved tag.

## Consequences
- Each run uses a few minutes of the free monthly allowance of private repositories
  (check the current limit). Public repositories are not limited this way.
- Pinned actions must be updated by hand; Dependabot can do it later.
- The result is shown on GitHub, so only people with access to the repository see it.
- The runner uses Docker and our computers use Podman: a difference between them shows up
  here, which is a useful check.
- It does not replace the manual run with Podman.
