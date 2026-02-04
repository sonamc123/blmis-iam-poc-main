FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# Copy parent POM
COPY pom.xml .
# Create module directories and copy POMs
RUN mkdir -p common api-gateway auth-service iam-service
COPY common/pom.xml ./common/
COPY api-gateway/pom.xml ./api-gateway/
COPY auth-service/pom.xml ./auth-service/
COPY iam-service/pom.xml ./iam-service/
# Install parent POM (non-recursive)
RUN mvn install -N -B
# Copy source code for common and api-gateway (needed for build)
COPY common ./common
COPY api-gateway ./api-gateway
# Build the service (common will be built as dependency)
RUN mvn clean package -DskipTests -pl api-gateway -am

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/api-gateway/target/api-gateway-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]

