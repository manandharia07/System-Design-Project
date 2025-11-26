# FROM maven:3.9-eclipse-temurin-17 AS build
# WORKDIR /app

# # # Copy parent pom and common module
# # COPY pom.xml .
# # COPY common/pom.xml common/
# # COPY common/src common/src

# # # Copy orchestrator service
# # COPY orchestrator-service/pom.xml orchestrator-service/
# # COPY orchestrator-service/src orchestrator-service/src
# COPY . .
# # Build the project
# RUN mvn clean package -pl orchestrator-service -am -DskipTests spring-boot:repackage

# FROM eclipse-temurin:17-jre-alpine
# WORKDIR /app

# COPY --from=build /app/orchestrator-service/target/*.jar app.jar

# EXPOSE 8080

# ENTRYPOINT ["java", "-jar", "app.jar"]
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY pom.xml .
COPY common common
COPY account-service account-service
COPY orchestrator-service orchestrator-service
COPY transaction-service transaction-service
COPY api-gateway api-gateway

WORKDIR /app/orchestrator-service
RUN mvn -pl orchestrator-service -am clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/orchestrator-service/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
