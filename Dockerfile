FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S sceneit && adduser -S sceneit -G sceneit
COPY --from=build --chown=sceneit:sceneit /workspace/target/sceneit.jar app.jar
USER sceneit
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
