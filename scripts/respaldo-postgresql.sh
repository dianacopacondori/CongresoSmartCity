#!/usr/bin/env bash
# Respaldo de PostgreSQL del Congreso Smart City.
# Credenciales fuera del repositorio: DB_USERNAME / DB_PASSWORD (o DB_URL).
set -euo pipefail

DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-5433}"
DB_NAME="${DB_NAME:-congreso_smart_city}"
DB_USERNAME="${DB_USERNAME:-postgres}"
DEST="${DEST:-backups}"
RETENTION_DAYS="${RETENTION_DAYS:-7}"
STAMP="$(date +%Y%m%d_%H%M%S)"

mkdir -p "$DEST"

if ! command -v pg_dump >/dev/null 2>&1; then
  echo "ERROR: pg_dump no esta en PATH" >&2
  exit 1
fi

export PGPASSWORD="${DB_PASSWORD:?Definir DB_PASSWORD antes de ejecutar}"

echo "Generando respaldo completo..."
pg_dump -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USERNAME" -d "$DB_NAME" -Fp \
  -f "$DEST/congreso_smart_city_${STAMP}.sql"

echo "Generando respaldo solo de esquema..."
pg_dump -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USERNAME" -d "$DB_NAME" --schema-only -Fp \
  -f "$DEST/esquema_${STAMP}.sql"

if [ ! -s "$DEST/congreso_smart_city_${STAMP}.sql" ]; then
  echo "ERROR: el respaldo quedo vacio" >&2
  exit 1
fi

find "$DEST" -name '*.sql' -type f -mtime +"$RETENTION_DAYS" -delete
unset PGPASSWORD
echo "Respaldos creados en $DEST"
