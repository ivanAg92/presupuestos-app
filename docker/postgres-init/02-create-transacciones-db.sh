#!/bin/bash
# Ver 01-create-presupuestos-db.sh: mismo patron, crea la base de datos de
# transacciones-service en el MISMO servidor Postgres, de forma idempotente.
set -e

TRANSACCIONES_DB_NAME="${TRANSACCIONES_DB_NAME:-transacciones_db}"

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<-EOSQL
    SELECT 'CREATE DATABASE "$TRANSACCIONES_DB_NAME"'
    WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = '$TRANSACCIONES_DB_NAME')\gexec
EOSQL
