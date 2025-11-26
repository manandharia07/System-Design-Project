# FROM maven:3.9-eclipse-temurin-17 AS build
# WORKDIR /app

# # # Copy parent pom and common module
# # COPY pom.xml .
# # COPY common/pom.xml common/
# # COPY common/src common/src

# # # Copy account service
# # COPY account-service/pom.xml account-service/
# # COPY account-service/src account-service/src
# COPY . .
# # Build the project
# RUN mvn clean package -pl account-service -am -DskipTests spring-boot:repackage

# FROM eclipse-temurin:17-jre-alpine
# WORKDIR /app

# COPY --from=build /app/account-service/target/*.jar app.jar

# EXPOSE 8081

# ENTRYPOINT ["java", "-jar", "app.jar"]
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY pom.xml .
COPY common common
COPY account-service account-service
COPY orchestrator-service orchestrator-service
COPY transaction-service transaction-service
COPY api-gateway api-gateway

RUN mvn -pl account-service -am clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/account-service/target/*.jar app.jar

EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
