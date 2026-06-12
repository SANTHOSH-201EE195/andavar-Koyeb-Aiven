# Stage 1: Build the application
FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /app

# Copy the pom.xml and download dependencies
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy the source code and build the application
COPY src ./src
RUN mvn clean package -DskipTests

# Stage 2: Run the application
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Copy the built jar from the build stage
COPY --from=build /app/target/oil-masalas-0.0.1-SNAPSHOT.jar app.jar

# Expose the dynamic port (Koyeb injects $PORT)
EXPOSE ${PORT:-8080}

# Run the jar
ENTRYPOINT ["java", "-jar", "app.jar"]
