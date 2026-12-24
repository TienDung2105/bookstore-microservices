FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml .
COPY service-common service-common
COPY identity-service identity-service
COPY commerce-service commerce-service
ARG SERVICE
RUN mvn -B -ntp -pl "${SERVICE}" -am package -DskipTests && cp "${SERVICE}/target/${SERVICE}-1.0.0-SNAPSHOT.jar" /app.jar

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app.jar app.jar
USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
