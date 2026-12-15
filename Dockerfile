# Stage 1: Build single executable JAR
FROM maven:3.9.9-eclipse-temurin-17 AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests -B

# Stage 2: Minimal Java 17 Runtime
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=builder /app/target/codebbs-*.jar app.jar
RUN mkdir -p /app/uploads /app/logs
EXPOSE 18181
ENV SERVER_PORT=18181
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
