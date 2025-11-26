# FROM maven:3.9-eclipse-temurin-17 AS build
# WORKDIR /app

# # Copy parent pom and common module
# # COPY pom.xml .
# # COPY common/pom.xml common/
# # COPY common/src common/src

# # # Copy transaction service
# # COPY transaction-service/pom.xml transaction-service/
# # COPY transaction-service/src transaction-service/src
# COPY . .
# # Build the project
# RUN mvn clean package -pl transaction-service -am -DskipTests spring-boot:repackage

# FROM eclipse-temurin:17-jre-alpine
# WORKDIR /app

# COPY --from=build /app/transaction-service/target/*.jar app.jar

# EXPOSE 8082

# ENTRYPOINT ["java", "-jar", "app.jar"]

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY pom.xml .
COPY common common
COPY account-service account-service
COPY orchestrator-service orchestrator-service
COPY transaction-service transaction-service
COPY api-gateway api-gateway

RUN mvn -pl transaction-service -am clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

COPY --from=build /app/transaction-service/target/*.jar app.jar

EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]

