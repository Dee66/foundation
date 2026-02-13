# ===========================================================================
# Multi-Stage Dockerfile — Acmebank Customer Onboarding Backend
# ===========================================================================
# Stage 1 (build):   Maven build using JDK 21
# Stage 2 (jre):     Custom minimal JRE via jlink (~80MB vs ~190MB)
# Stage 3 (runtime): Alpine with custom JRE — minimal attack surface
#
# Build:  docker build -t customer-onboarding .
# Run:    docker run -p 8080:8080 --env-file .env customer-onboarding
# ===========================================================================

# ---------------------------------------------------------------------------
# Stage 1: Build
# ---------------------------------------------------------------------------
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /build

# Copy POM first (dependency layer caching)
COPY pom.xml ./

# Download dependencies (cached unless pom.xml changes)
RUN mvn dependency:go-offline -B

# Copy source code (changes more often than dependencies)
COPY src/ src/

# Build JAR, skip tests (run in CI instead)
RUN mvn package -DskipTests -B && \
    mv target/*.jar target/app.jar

# ---------------------------------------------------------------------------
# Stage 2: Custom JRE via jlink (~80MB instead of ~190MB full JRE)
# ---------------------------------------------------------------------------
FROM eclipse-temurin:21-jdk-alpine AS jre-build

# Build a minimal JRE with only the modules Spring Boot + JPA require.
# This dramatically reduces the runtime image size and attack surface.
RUN jlink \
    --add-modules java.base,java.compiler,java.desktop,java.instrument,\
java.logging,java.management,java.naming,java.net.http,java.prefs,\
java.rmi,java.scripting,java.security.jgss,java.security.sasl,java.sql,\
java.sql.rowset,java.transaction.xa,java.xml,java.xml.crypto,\
jdk.crypto.ec,jdk.jfr,jdk.management,jdk.unsupported,jdk.zipfs \
    --strip-debug \
    --no-man-pages \
    --no-header-files \
    --compress=zip-6 \
    --output /custom-jre

# ---------------------------------------------------------------------------
# Stage 3: Runtime — minimal Alpine base with custom JRE
# ---------------------------------------------------------------------------
FROM alpine:3.21 AS runtime

# Security: create non-root user
RUN addgroup --system appgroup && \
    adduser --system --ingroup appgroup appuser

# Install wget for health check, then remove apk cache
RUN apk add --no-cache wget

# Create tmp directory for JVM (Spring Boot needs writable /tmp)
RUN mkdir -p /tmp && chown appuser:appgroup /tmp

WORKDIR /app

# Copy custom JRE from jlink stage
COPY --from=jre-build --chown=appuser:appgroup /custom-jre /opt/java

# Copy only the built JAR from build stage
COPY --from=build --chown=appuser:appgroup /build/target/app.jar app.jar

# Put custom JRE on PATH
ENV PATH="/opt/java/bin:$PATH"

# JVM options for containerised environments
ENV JAVA_OPTS="-XX:+UseContainerSupport \
  -XX:MaxRAMPercentage=75.0 \
  -XX:+UseZGC \
  -Djava.security.egd=file:/dev/./urandom"

# Expose application port
EXPOSE 8080

# Health check using Spring Boot Actuator
HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health/liveness || exit 1

# Run as non-root user
USER appuser

# Entrypoint with shell form so JAVA_OPTS is expanded
ENTRYPOINT exec java $JAVA_OPTS -jar app.jar
