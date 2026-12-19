# 0019. Package the application as a container image

Date: 2026-12-19
Status: accepted

## Context
Until now the application is started by hand with `java -jar`, on a computer that has the
right Java version. The development services (PostgreSQL, Mailpit) already run as
containers (0007, 0013). The planned stack names Podman and a `Containerfile`.

## Decision
1. A `Containerfile` builds an image in two stages: Maven builds the jar, and a small image
   with only a Java runtime runs it.
   Why: the final image has no Maven, no source code and no build cache, so it is smaller
   and has less in it that can be attacked.
2. The `pom.xml` is copied and its dependencies are downloaded before the source code.
   Why: the dependencies change rarely, so later builds reuse that layer and are fast.
3. The application runs as a normal user (uid 10001), not as root.
   Why: if a bug lets someone run code in the application, that code does not run as root.
4. Profiles and the list of sources are not in the image. They are mounted read-only at run
   time, and `.containerignore` keeps them, `.env` and `.git` out of the build.
   Why: they are personal data (0010, 0017). An image can be copied or pushed to a registry,
   so it must never contain them.
5. `compose.yaml` gets an `app` service in a compose profile, started only with
   `--profile app`.
   Why: the normal development flow (run the jar by hand against the services) does not
   change, and the container is there when it is needed.

## Alternatives
- Spring Boot buildpacks (`spring-boot:build-image`): no Containerfile to write, but it needs
  a Docker-compatible API and hides what goes into the image. A short `Containerfile` is easy
  to read and works the same with Podman and Docker.
- Jib: builds without a container engine, but adds a Maven plugin and a second way to build.
- Keep running the jar by hand: simplest, but it depends on the Java version of each computer.

## Consequences
- The image is about 400 MB. A smaller base image is possible later.
- The base images are pulled by tag (`maven:3-eclipse-temurin-25`, `eclipse-temurin:25-jre`),
  so a rebuild can bring a newer patch version. Pinning by digest is a later step.
- The container writes logs in UTC. The schedules use their own time zone setting (0013, 0017),
  so they are not affected.
- Tested: the image builds, starts as uid 10001, applies the migrations and the application
  starts in a few seconds.
- It does not start the application as a service on a computer: that is a separate step.
