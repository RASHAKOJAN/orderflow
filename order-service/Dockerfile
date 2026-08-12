# syntax=docker/dockerfile:1

# ---------- stage 1: build ----------
# Maven and a full JDK live only in this stage. None of it reaches the final image.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# Copy the dependency list on its own first. As long as pom.xml is unchanged,
# Docker reuses the cached download layer instead of fetching everything again.
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Source changes far more often than dependencies, so it is copied afterwards.
COPY src ./src
RUN mvn -B clean package -DskipTests

# ---------- stage 2: runtime ----------
# Only a JRE, no compiler and no build tools: a smaller image with less to attack.
FROM eclipse-temurin:21-jre-alpine AS runtime

# The base image lags behind Alpine's package fixes, so patch it at build
# time rather than shipping known-vulnerable system libraries.
RUN apk upgrade --no-cache

# Containers run as root unless told otherwise. A process that escapes the
# container should not land on the host with root privileges.
RUN addgroup -S app && adduser -S -G app app

WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
USER app

EXPOSE 8080

# Without this the JVM sizes its heap from the host's total memory and ignores
# the container limit, which is how containers get killed for using too much.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
