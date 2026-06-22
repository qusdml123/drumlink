FROM eclipse-temurin:21-jdk-alpine AS build

WORKDIR /workspace
COPY . .
RUN ./gradlew :drumlink-api:bootJar -x test --no-daemon

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app
COPY --from=build /workspace/drumlink-api/build/libs/*.jar /app/drumlink-api.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/drumlink-api.jar"]
