# Stage 1: Build single executable JAR
FROM maven:3.9.9-eclipse-temurin-17 AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests -B

# Stage 2: Minimal Non-Root Java 17 Runtime
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S codebbs && adduser -S codebbs -G codebbs \
    && mkdir -p /app/uploads /app/logs \
    && chown -R codebbs:codebbs /app
COPY --from=builder --chown=codebbs:codebbs /app/target/codebbs-*.jar /app/app.jar
USER codebbs
EXPOSE 18181
ENV SERVER_PORT=18181 \
    SPRING_PROFILES_ACTIVE=prod \
    THYMELEAF_CACHE=true
HEALTHCHECK --interval=30s --timeout=5s --start-period=25s --retries=3 \
    CMD wget -qO- "http://127.0.0.1:${SERVER_PORT}/health" > /dev/null || exit 1
ENTRYPOINT ["sh", "-c", "exec java -XX:MaxRAMPercentage=75.0 -jar /app/app.jar"]
