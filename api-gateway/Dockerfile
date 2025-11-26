# FROM maven:3.9-eclipse-temurin-17 AS build
# WORKDIR /app

# # # Copy parent pom
# # COPY pom.xml .
# COPY . .
# # # Copy api-gateway service
# # COPY api-gateway/pom.xml api-gateway/
# # COPY api-gateway/src api-gateway/src

# # Build the project
# RUN mvn clean package -pl api-gateway -am -DskipTests spring-boot:repackage

# FROM eclipse-temurin:17-jre-alpine
# WORKDIR /app

# COPY --from=build /app/api-gateway/target/*.jar app.jar

# EXPOSE 8085

# ENTRYPOINT ["java", "-jar", "app.jar"]
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY pom.xml .
COPY common common
COPY account-service account-service
COPY orchestrator-service orchestrator-service
COPY transaction-service transaction-service
COPY api-gateway api-gateway

WORKDIR /app/api-gateway
RUN mvn -pl api-gateway -am clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/api-gateway/target/*.jar app.jar

EXPOSE 8085
ENTRYPOINT ["java", "-jar", "app.jar"]
