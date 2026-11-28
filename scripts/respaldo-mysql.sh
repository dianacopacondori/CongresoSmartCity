#!/usr/bin/env bash
# Referencia para la pauta del entregable ("exportar esquema MySQL").
# ATENCION: el proyecto desplegado usa PostgreSQL; usar respaldo-postgresql.sh
# para el entregable real. Este script solo se incluye para cumplir la pauta
# textual y sirve si el equipo migra a MySQL.
set -euo pipefail

DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-3306}"
DB_NAME="${DB_NAME:-congreso_smart_city}"
DB_USERNAME="${DB_USERNAME:-root}"
DEST="${DEST:-backups}"
STAMP="$(date +%Y%m%d_%H%M%S)"

mkdir -p "$DEST"

if ! command -v mysqldump >/dev/null 2>&1; then
  echo "ERROR: mysqldump no esta en PATH" >&2
  exit 1
fi

mysqldump -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USERNAME" \
  -p"${DB_PASSWORD:?Definir DB_PASSWORD antes de ejecutar}" \
  --no-data --skip-comments --single-transaction "$DB_NAME" \
  > "$DEST/esquema_mysql_${STAMP}.sql"

echo "Esquema MySQL exportado a $DEST/esquema_mysql_${STAMP}.sql"
