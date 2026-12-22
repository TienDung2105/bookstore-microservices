#!/usr/bin/env bash
set -eu
: "${PORT:=10000}" "${ADMIN_EMAIL:?}" "${ADMIN_PASSWORD:?}" "${JWT_SECRET:?}" "${INTERNAL_SECRET:?}"
[[ "$PORT" =~ ^[0-9]+$ && "$PORT" != 8081 && "$PORT" != 8082 ]] || exit 1
[[ "${#ADMIN_PASSWORD}" -ge 12 ]] || { echo 'Use an admin password of at least 12 characters.' >&2; exit 1; }
[[ "${IDENTITY_DB_HOST:?}" != "${COMMERCE_DB_HOST:?}" ]] || { echo 'Expected two separate database hosts.' >&2; exit 1; }
export CORS_ALLOWED_ORIGINS="${RENDER_EXTERNAL_URL:-http://localhost:$PORT}"
export SERVER_ADDRESS=127.0.0.1 SERVER_TOMCAT_THREADS_MAX=10 SERVER_TOMCAT_THREADS_MIN_SPARE=1
export SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE=4 SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE=0
export SPRING_DATASOURCE_HIKARI_IDLE_TIMEOUT=60000 SPRING_FLYWAY_CONNECT_RETRIES=3
export OTP_DEMO_LOG=false
export SPRING_MVC_SERVLET_LOAD_ON_STARTUP=1
export MALLOC_ARENA_MAX=2
jvm=(-Xms24m -Xmx80m -Xss512k -XX:+UseSerialGC -XX:ActiveProcessorCount=1
     -XX:TieredStopAtLevel=1 -XX:ReservedCodeCacheSize=32m -XX:+ExitOnOutOfMemoryError)

start_service() {
    local service="$1" host="$2" db="$3" user="$4" password="$5"
    local options='sslmode=verify-full&sslrootcert=/etc/ssl/certs/ca-certificates.crt'
    if [[ "$host" == *.neon.tech && "$host" =~ ^[a-z0-9.-]+$ ]]; then
        [[ "$db" =~ ^[a-zA-Z0-9_]+$ ]] || exit 1
    elif [[ "$host" == "$service-db" && -z "${RENDER:-}" ]]; then
        # Offline integration test on an isolated Docker network.
        options='sslmode=disable'
    else
        echo "Expected the Neon hostname only for $service" >&2
        exit 1
    fi
    export DATABASE_URL="jdbc:postgresql://$host:5432/$db?$options"
    export DATABASE_USERNAME="$user" DATABASE_PASSWORD="$password"
    unset IDENTITY_DB_PASSWORD COMMERCE_DB_PASSWORD
    if [[ "$service" == identity ]]; then
        export SERVER_PORT=8081 COMMERCE_URL=http://127.0.0.1:8082
    else
        unset ADMIN_EMAIL ADMIN_PASSWORD JWT_SECRET
        export SERVER_PORT=8082 IDENTITY_URL=http://127.0.0.1:8081 SPRING_PROFILES_ACTIVE="${COMMERCE_PROFILE:-demo}"
    fi
    exec java "${jvm[@]}" -jar "/app/$service.jar"
}

sed "s/__PORT__/$PORT/" /app/nginx.conf >/tmp/bookstore.conf
nginx -t -c /tmp/bookstore.conf
pids=()
stop() {
    trap - EXIT INT TERM
    kill "${pids[@]}" 2>/dev/null || true
    wait || true
}
trap stop EXIT
trap 'exit 0' INT TERM
start_service identity "$IDENTITY_DB_HOST" "${IDENTITY_DB_NAME:-identity}" "${IDENTITY_DB_USER:?}" "${IDENTITY_DB_PASSWORD:?}" &
pids+=("$!")
start_service commerce "$COMMERCE_DB_HOST" "${COMMERCE_DB_NAME:-commerce}" "${COMMERCE_DB_USER:?}" "${COMMERCE_DB_PASSWORD:?}" &
pids+=("$!")
env -i PATH="$PATH" nginx -c /tmp/bookstore.conf -g 'daemon off;' &
pids+=("$!")
wait -n || true
echo 'A service stopped. Shutting down the container.' >&2
exit 1
