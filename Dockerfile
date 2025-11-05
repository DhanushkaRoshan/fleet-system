# ---------- build ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

# Dependencies first: this layer is cached until pom.xml actually changes.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
# The Tailwind stylesheet is compiled and committed (see tools/build-css.sh), so the
# image needs no Node toolchain. Integration tests need Docker, so they are not run here.
RUN mvn -B -q clean package -DskipTests

# ---------- run ----------
# jre-jammy rather than jre-alpine: Temurin publishes no arm64 Alpine image.
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

RUN groupadd --system fleet && useradd --system --gid fleet --home /app fleet

COPY --from=build /build/target/fleet-management-*.jar app.jar
USER fleet

EXPOSE 8080
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -Duser.timezone=UTC"

HEALTHCHECK --interval=15s --timeout=3s --start-period=60s --retries=5 \
  CMD ["/bin/bash", "-c", "exec 3<>/dev/tcp/127.0.0.1/8080 && printf 'GET /actuator/health HTTP/1.0\\r\\n\\r\\n' >&3 && grep -q '\"status\":\"UP\"' <&3"]

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
