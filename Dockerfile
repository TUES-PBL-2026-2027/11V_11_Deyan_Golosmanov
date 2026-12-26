FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
# Without source code this only downloads the libraries. Docker reuses them until pom.xml changes.
RUN mvn -B test-compile
COPY src ./src
RUN mvn -B package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
# A number instead of a name lets Kubernetes check that the user is not root.
RUN addgroup -S -g 1001 sceneit && adduser -S -u 1001 -G sceneit sceneit
COPY --from=build --chown=1001:1001 /workspace/target/sceneit.jar app.jar
USER 1001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
