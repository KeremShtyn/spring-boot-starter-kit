# Stage 1: Build
FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /app

# Copy parent POM and module POMs first for dependency caching
COPY pom.xml .
COPY common/pom.xml common/
COPY security-lib/pom.xml security-lib/
COPY auth-service/pom.xml auth-service/
COPY example-service/pom.xml example-service/

# Download dependencies (cached layer)
RUN mvn dependency:go-offline -pl example-service -am -B

# Copy source code
COPY common/src common/src
COPY security-lib/src security-lib/src
COPY example-service/src example-service/src

# Build
RUN mvn clean package -pl example-service -am -DskipTests -B

# Stage 2: Runtime
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=build /app/example-service/target/*.jar app.jar

RUN chown appuser:appgroup app.jar
USER appuser

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "app.jar"]
