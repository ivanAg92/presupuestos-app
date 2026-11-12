#!/usr/bin/env bash
# Regenera docs/openapi/<servicio>.json para todos los microservicios del repo:
#   1. Levanta Postgres (docker compose up -d postgres)
#   2. Espera a que este listo
#   3. Para cada servicio: corre "mvn clean verify" (arranca la app, genera el OpenAPI y la apaga)
#   4. Confirma que cada archivo quedo actualizado
#
# Los servicios corren de a uno (no en paralelo): cada uno arranca temporalmente en el puerto
# 8080 del host durante su propio build, asi que no pueden solaparse.
#
# Uso: ./scripts/regenerar-openapi.sh

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
POSTGRES_CONTAINER="presupuestos-postgres"
DB_USER="${DB_USER:-postgres}"
MVN="${MVN:-mvn}"
MAX_INTENTOS=20

# Nombre de carpeta de cada servicio = nombre del jar/artifactId = nombre del .json generado.
SERVICIOS=(usuarios-service presupuestos-service)

echo "==> 1/3 Levantando Postgres (docker compose up -d postgres)..."
(cd "$ROOT_DIR" && docker compose up -d postgres)

echo "==> 2/3 Esperando a que Postgres este listo..."
intento=0
until docker exec "$POSTGRES_CONTAINER" pg_isready -U "$DB_USER" >/dev/null 2>&1; do
  intento=$((intento + 1))
  if [ "$intento" -ge "$MAX_INTENTOS" ]; then
    echo "ERROR: Postgres no respondio despues de ${MAX_INTENTOS} segundos." >&2
    exit 1
  fi
  sleep 1
done
echo "    Postgres listo."

echo "==> 3/3 Regenerando el OpenAPI de cada servicio (uno a la vez)..."
ARCHIVOS_GENERADOS=()
for servicio in "${SERVICIOS[@]}"; do
  SERVICE_DIR="$ROOT_DIR/$servicio"
  OPENAPI_FILE="$SERVICE_DIR/docs/openapi/${servicio}.json"

  echo ""
  echo "    --- $servicio: 'mvn clean verify' ---"
  echo "    (esto arranca la app, genera el OpenAPI en la fase integration-test, y la apaga)"
  (cd "$SERVICE_DIR" && "$MVN" clean verify)

  if [ -f "$OPENAPI_FILE" ]; then
    ARCHIVOS_GENERADOS+=("$OPENAPI_FILE")
  else
    echo "ERROR: 'mvn clean verify' de $servicio termino OK pero no se encontro $OPENAPI_FILE" >&2
    exit 1
  fi
done

echo ""
echo "✅ Se actualizaron correctamente:"
for archivo in "${ARCHIVOS_GENERADOS[@]}"; do
  echo "   $archivo  (ultima modificacion: $(date -r "$archivo" '+%Y-%m-%d %H:%M:%S'))"
done
