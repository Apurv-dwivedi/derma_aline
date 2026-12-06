# Stage 1: Build the application
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .

# Fix permission denied error for Maven Wrapper
RUN chmod +x mvnw

RUN ./mvnw dependency:go-offline -B

COPY src src
RUN ./mvnw package -DskipTests

# Stage 2: Run the application as a non-root user
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
RUN chown appuser:appgroup app.jar
USER appuser

EXPOSE 8081
HEALTHCHECK --interval=30s --timeout=5s --start-period=30s CMD wget -qO- "http://localhost:${PORT:-8081}/api/health" || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]