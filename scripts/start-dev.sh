#!/usr/bin/env bash
set -euo pipefail

export JAVA_HOME="${JAVA_HOME:-/opt/java}"
export PATH="/opt/java/bin:/opt/maven/bin:$PATH"

# Ensure local PostgreSQL cluster is running if binaries exist in container
if [ -x /usr/lib/postgresql/15/bin/pg_ctl ] && [ -d /opt/pgdata ]; then
  if ! /usr/lib/postgresql/15/bin/pg_isready -h 127.0.0.1 -p 5432 >/dev/null 2>&1; then
    mkdir -p /opt/pgrun
    chown -R appuser:appuser /opt/pgdata /opt/pgrun 2>/dev/null || true
    su -s /bin/sh appuser -c "/usr/lib/postgresql/15/bin/pg_ctl -D /opt/pgdata -l /opt/pgrun/pg.log -o '-k /opt/pgrun -p 5432' start"
  fi
  /usr/lib/postgresql/15/bin/psql -h 127.0.0.1 -U postgres -tc "SELECT 1 FROM pg_database WHERE datname = 'dbu_supervision'" | grep -q 1 || \
    /usr/lib/postgresql/15/bin/psql -h 127.0.0.1 -U postgres -c "CREATE DATABASE dbu_supervision;"
fi

export DB_HOST="${DB_HOST:-127.0.0.1}"
export DB_PORT="${DB_PORT:-5432}"
export DB_NAME="${DB_NAME:-dbu_supervision}"
export DB_USERNAME="${DB_USERNAME:-postgres}"
export DB_PASSWORD="${DB_PASSWORD:-postgres}"
export SERVER_PORT="${SERVER_PORT:-3000}"
export FILE_STORAGE_DIR="${FILE_STORAGE_DIR:-./storage/uploads}"
export APP_SEED_DEMO="${APP_SEED_DEMO:-true}"

JAR_FILE="target/supervision-1.0.0.jar"
if [ ! -f "$JAR_FILE" ]; then
  mvn -B package -DskipTests
fi

exec java -Xmx512m -jar "$JAR_FILE" --server.port="$SERVER_PORT"
