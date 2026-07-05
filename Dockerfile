# ─────────────────────────────────────────────────────────────
# Stage 1 — build
# Uses the project's own Maven wrapper so the Java/Maven versions
# are always consistent with whatever the project declares.
# ─────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /app

# Copy the Maven wrapper first so dependency downloads are cached
# independently of source changes.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

# Make the wrapper executable (Git may have dropped the bit on Windows hosts)
RUN chmod +x mvnw

# Download all dependencies into the layer cache before copying source.
# -B = batch (no progress bars), -q = quiet, -e = show errors.
RUN ./mvnw dependency:go-offline -B -q

# Now copy source and build the fat JAR, skipping tests
# (tests require a live DB and Redis — run them in CI separately).
COPY src ./src
RUN ./mvnw package -B -q -DskipTests

# ─────────────────────────────────────────────────────────────
# Stage 2 — runtime
# Minimal JRE image; no JDK, no Maven, no source.
# ─────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine AS runtime

WORKDIR /app

# Non-root user — principle of least privilege
RUN addgroup -S stockapi && adduser -S stockapi -G stockapi

# Copy only the fat JAR from the builder stage
COPY --from=builder /app/target/stockapi-0.0.1-SNAPSHOT.jar app.jar

# Transfer ownership before switching users
RUN chown stockapi:stockapi app.jar

USER stockapi

# Port the app listens on (matches server.port in application.properties)
EXPOSE 8080

# JVM flags:
#   UseContainerSupport  — respect cgroup CPU/memory limits (on by default in JDK 11+, explicit here for clarity)
#   MaxRAMPercentage     — use up to 75% of the container's memory for the heap
#   -Djava.security.egd  — faster SecureRandom startup (common Spring Boot recommendation)
ENTRYPOINT ["java", \
            "-XX:+UseContainerSupport", \
            "-XX:MaxRAMPercentage=75.0", \
            "-Djava.security.egd=file:/dev/./urandom", \
            "-jar", "app.jar"]
