# Build stage
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app/backend
COPY backend/pom.xml .
RUN mvn -B -q dependency:go-offline
COPY backend/src ./src
# The build packages the SQL scripts into the jar
COPY database /app/database
RUN mvn -B -q package -DskipTests

# Runtime stage: smaller image, non-root user
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/backend/target/orderflow.jar app.jar
USER 1001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
