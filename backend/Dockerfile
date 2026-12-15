FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml .
COPY service-common service-common
COPY identity-service identity-service
COPY catalog-service catalog-service
COPY cart-service cart-service
COPY order-service order-service
COPY inventory-service inventory-service
COPY promotion-service promotion-service
COPY review-service review-service
RUN mvn -B -ntp verify

FROM eclipse-temurin:17-jre
WORKDIR /app
ARG SERVICE
COPY --from=build /workspace/${SERVICE}/target/${SERVICE}-1.0.0-SNAPSHOT.jar app.jar
USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
