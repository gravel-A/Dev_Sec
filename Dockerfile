# Stage 1: Build the JAR with Maven
FROM maven:3.9.9-eclipse-temurin-17-alpine AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B clean package -DskipTests

# Stage 2: Minimal, non-root runtime image
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Patch OS packages and install wget for the Compose healthcheck
RUN apk update && apk upgrade --no-cache && apk add --no-cache wget

# Create a non-root user & group for container security
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=build /app/target/democyber-0.0.1-SNAPSHOT.jar app.jar
RUN chown appuser:appgroup app.jar

USER appuser
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
