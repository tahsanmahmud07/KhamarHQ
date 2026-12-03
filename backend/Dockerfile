# ---- Build stage ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# ---- Run stage ----
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /build/target/khamar-backend.jar /app/khamar-backend.jar
# Configuration keys can be overridden with environment variables, e.g.
#   AI_PROVIDER=free  OPENROUTER_API_KEY=...  SERVER_ALLOWEDORIGIN=https://example.org
ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/khamar-backend.jar"]
