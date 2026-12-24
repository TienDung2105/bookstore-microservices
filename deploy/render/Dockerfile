FROM maven:3.9.9-eclipse-temurin-17 AS backend
WORKDIR /build
COPY backend/pom.xml .
COPY backend/service-common service-common
COPY backend/identity-service identity-service
COPY backend/commerce-service commerce-service
RUN mvn -B -ntp verify

FROM node:24-alpine AS ui
WORKDIR /ui
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/index.html frontend/vite.config.mjs ./
COPY frontend/src src
RUN npm run build

FROM eclipse-temurin:17-jre-jammy
RUN apt-get update && apt-get install -y --no-install-recommends nginx-light ca-certificates \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=backend /build/identity-service/target/identity-service-*.jar identity.jar
COPY --from=backend /build/commerce-service/target/commerce-service-*.jar commerce.jar
COPY --from=ui /ui/dist/ public/
COPY deploy/render/start.sh deploy/render/nginx.conf ./
RUN sed -i 's/\r$//' start.sh
USER 10001:10001
EXPOSE 10000
ENTRYPOINT ["/bin/bash", "/app/start.sh"]
