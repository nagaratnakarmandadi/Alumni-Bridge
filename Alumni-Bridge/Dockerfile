# ==========================================
# STAGE 1: BUILD SPRING BOOT APPLICATION
# ==========================================

FROM maven:3.9.9-eclipse-temurin-21 AS build

WORKDIR /app

# Copy Maven configuration
COPY pom.xml .

# Copy Java source code and resources
COPY src ./src

# Build executable Spring Boot JAR
RUN mvn -B clean package -DskipTests


# ==========================================
# STAGE 2: RUN SPRING BOOT APPLICATION
# ==========================================

FROM eclipse-temurin:21-jre

WORKDIR /app

# Copy the executable JAR from the build stage
COPY --from=build /app/target/Alumni-Bridge-0.0.1-SNAPSHOT.jar app.jar

# Create upload directories
RUN mkdir -p /app/uploads/images /app/uploads/resumes

# Application port
EXPOSE 8127

# Start Spring Boot
ENTRYPOINT ["java", "-jar", "app.jar"]
