# Multi-stage Dockerfile for the Gradle (Kotlin/Collektive) runtime

# Stage 1: Build stage
FROM eclipse-temurin:21-jdk AS builder

WORKDIR /app

# Build files first: the dependency layer is reused when only src/ changes
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle/ gradle/
RUN ./gradlew dependencies --no-daemon > /dev/null

COPY src/ src/
# installDist (from the application plugin) creates bin/ + lib/, no tests or QA
RUN ./gradlew installDist --no-daemon

# Stage 2: Runtime stage
FROM eclipse-temurin:21-jre

WORKDIR /app
COPY --from=builder /app/build/install/collektive-runtime/ ./

# Run the application (main class set in build.gradle.kts)
CMD ["/app/bin/collektive-runtime"]
