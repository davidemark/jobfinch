# Builds the application image. Works with Podman and Docker (docs/adr, container image).
#
# Stage 1 builds the jar. The pom is copied first, so the downloaded dependencies stay in the
# cache until the pom changes.
FROM docker.io/library/maven:3-eclipse-temurin-25 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src src
RUN mvn -B -ntp package -DskipTests

# Stage 2 has only a Java runtime and the jar: no Maven, no source code, no build cache.
FROM docker.io/library/eclipse-temurin:25-jre
# A normal user, so a bug in the application does not run as root in the container.
RUN useradd --uid 10001 --no-create-home --shell /usr/sbin/nologin jobsearch
WORKDIR /app
COPY --from=build /build/target/project-jobsearch-*.jar app.jar
USER 10001
# Profiles and the list of sources are not in the image: they are personal and are mounted
# at run time (see compose.yaml).
ENV PROFILES_DIR=/config/profiles SOURCES_FILE=/config/sources.yml
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
