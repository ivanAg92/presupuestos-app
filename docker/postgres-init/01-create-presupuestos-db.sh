#!/bin/bash
# Se ejecuta automaticamente por la imagen oficial de postgres SOLO la primera vez que se
# inicializa un volumen de datos vacio (docker-entrypoint-initdb.d). POSTGRES_DB (usuarios_db
# por defecto) ya se crea sola antes de que esto corra; aca creamos la base de datos adicional
# de presupuestos-service en el MISMO servidor Postgres.
#
# Usa "WHERE NOT EXISTS" en vez de "CREATE DATABASE IF NOT EXISTS" (Postgres no soporta esa
# sintaxis) para poder correr este mismo script a mano de forma segura contra un servidor que
# ya tiene datos, sin duplicar ni fallar si la base ya existe.
set -e

PRESUPUESTOS_DB_NAME="${PRESUPUESTOS_DB_NAME:-presupuestos_db}"

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<-EOSQL
    SELECT 'CREATE DATABASE "$PRESUPUESTOS_DB_NAME"'
    WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = '$PRESUPUESTOS_DB_NAME')\gexec
EOSQL
