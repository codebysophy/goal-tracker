# Stage 1: build the jar, with the full JDK
FROM eclipse-temurin:27-jdk AS build
WORKDIR /app
COPY . .
RUN ./mvnw -q -DskipTests package

# Stage 2: run it, with only the Java runtime
FROM eclipse-temurin:27-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
