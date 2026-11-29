#!/usr/bin/env bash
# Restauracion de PostgreSQL. Requiere confirmacion explicita.
# Uso: CONFIRMAR_RESTAURACION=SI ARCHIVO=backups/congreso_smart_city_*.sql ./scripts/restaurar-postgresql.sh
set -euo pipefail

if [ "${CONFIRMAR_RESTAURACION:-NO}" != "SI" ]; then
  echo "ABORTADO: defina CONFIRMAR_RESTAURACION=SI" >&2
  exit 1
fi
ARCHIVO="${ARCHIVO:-}"
if [ -z "$ARCHIVO" ] || [ ! -f "$ARCHIVO" ]; then
  echo "ABORTADO: ARCHIVO no valido" >&2
  exit 1
fi

DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-5433}"
DB_NAME="${DB_NAME:-congreso_smart_city}"
DB_USERNAME="${DB_USERNAME:-postgres}"
export PGPASSWORD="${DB_PASSWORD:?Definir DB_PASSWORD antes de ejecutar}"

if ! command -v psql >/dev/null 2>&1; then
  echo "ERROR: psql no esta en PATH" >&2
  exit 1
fi

psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USERNAME" -d postgres \
  -v ON_ERROR_STOP=1 -c "DROP DATABASE IF EXISTS ${DB_NAME};"
psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USERNAME" -d postgres \
  -v ON_ERROR_STOP=1 -c "CREATE DATABASE ${DB_NAME};"
psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USERNAME" -d "$DB_NAME" \
  -v ON_ERROR_STOP=1 -f "$ARCHIVO"

if [ -d uploads_respaldo ]; then
  mkdir -p uploads
  cp -a uploads_respaldo/. uploads/
fi

unset PGPASSWORD
echo "Restauracion terminada. Inicie la aplicacion y valide los datos."
