# Expects a pre-built JAR produced by the CI build stage.
# The JAR is built by Gradle (./gradlew bootJar) and passed as an artifact.
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN apk add --no-cache curl

COPY app.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
