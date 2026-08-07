# Build stage — compiles the jar with Maven + JDK 21.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B -DskipTests package

# Runtime stage — just the JRE and the built jar, nothing else.
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/target/rcpl-platform-*.jar app.jar

# All connection/secret values come from env vars at `docker run` time — see application.yml
# defaults (DATABASE_URL, DB_USER, DB_PASSWORD, JWT_SECRET, SERVER_PORT, CORS_ORIGINS, etc.).
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
