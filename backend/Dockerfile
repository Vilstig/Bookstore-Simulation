# syntax=docker/dockerfile:1.7

# --- build stage ---
FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /app
# Dependency layer: stays cached unless pom.xml changes.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -ntp dependency:go-offline
COPY src/ src/
RUN ./mvnw -B -ntp package -DskipTests \
    && mv target/*.jar target/app.jar

# --- runtime stage ---
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
USER app
COPY --from=build /app/target/app.jar app.jar
# RAM/CPU-friendly defaults; can be overridden by docker run -e JAVA_TOOL_OPTIONS=...
#  - MaxRAMPercentage=75: respect cgroup limit, use most of it (default is 25%)
#  - UseSerialGC: lowest-overhead collector for 1-2 vCPU containers
#  - Xss256k: 256 KB thread stacks (vs 1 MB default) - saves tens of MB across Tomcat threads
#  - TieredStopAtLevel=1: faster startup, slightly lower peak throughput
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0 -XX:+UseSerialGC -Xss256k -XX:TieredStopAtLevel=1"
ENV SERVER_PORT=8080
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=3s --start-period=30s --retries=3 \
  CMD wget -qO- http://127.0.0.1:${SERVER_PORT}/actuator/health | grep -q '"UP"' || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
