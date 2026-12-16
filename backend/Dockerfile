# Stage 1: build the jar with the full JDK and Maven.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# Copy pom.xml first so Docker can cache dependencies until it changes.
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
# Tests need a running database, so they run separately, not in the image build.
RUN mvn -B package -DskipTests

# Stage 2: run the jar on the smaller JRE, without build tools or source code.
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# Do not run as root.
USER 1000
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
