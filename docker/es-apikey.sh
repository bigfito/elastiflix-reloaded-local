#!/usr/bin/env bash
# Fija la contraseña de kibana_system y crea la API key de la aplicación en /cluster/elasticsearch.env.
# Si el archivo ya existe y la key autentica, no crea otra; solo reescribe la URL si cambió ES_PORT.
# No imprime contraseñas ni la key.
# Kibana y la app esperan a que este servicio termine bien (service_completed_successfully).
set -euo pipefail

cd /usr/share/elasticsearch

if [ -z "${ELASTIC_PASSWORD:-}" ]; then
  echo "Falta ELASTIC_PASSWORD." >&2
  exit 1
fi
if [ -z "${KIBANA_PASSWORD:-}" ]; then
  echo "Falta KIBANA_PASSWORD." >&2
  exit 1
fi
if [ -z "${ES_PORT:-}" ]; then
  echo "Falta ES_PORT." >&2
  exit 1
fi
case "${ELASTIC_PASSWORD}${KIBANA_PASSWORD}" in
  *\"*|*'\\'*|*':'*)
    echo "Las contraseñas no pueden incluir comillas, dos puntos ni barras invertidas." >&2
    exit 1
    ;;
esac

CA=config/certs/ca/ca.crt
BASE=https://es01:9200
ENV_FILE=/cluster/elasticsearch.env

if [ ! -r "$CA" ]; then
  echo "No se puede leer la CA. El clúster no se formó o setup no terminó." >&2
  exit 1
fi

echo "Esperando a Elasticsearch."
until curl -s -o /dev/null -w '%{http_code}' --connect-timeout 5 --max-time 10 \
  --cacert "$CA" "$BASE" | grep -q '^401$'; do
  sleep 5
done

echo "Asignando la contraseña de kibana_system."
attempt=0
until
  code=$(curl -s -o /tmp/kibana-password.json -w '%{http_code}' --connect-timeout 5 --max-time 20 \
    -X POST --cacert "$CA" \
    -u "elastic:${ELASTIC_PASSWORD}" \
    -H "Content-Type: application/json" \
    "${BASE}/_security/user/kibana_system/_password" \
    -d "{\"password\":\"${KIBANA_PASSWORD}\"}")
  [ "$code" = "200" ]
do
  attempt=$((attempt + 1))
  if [ "$code" = "401" ]; then
    echo "elastic no autentica: ELASTIC_PASSWORD no es la del primer arranque de este clúster." >&2
    exit 1
  fi
  if [ "$attempt" -ge 30 ]; then
    echo "No se pudo asignar la contraseña de kibana_system (último HTTP ${code})." >&2
    exit 1
  fi
  sleep 10
done
rm -f /tmp/kibana-password.json

# Escribe /cluster/elasticsearch.env de forma atómica con la key que recibe.
write_env_file() {
  local key="$1"
  local tmp
  mkdir -p /cluster
  tmp=$(mktemp /cluster/.elasticsearch.env.XXXXXX)
  {
    echo "ELASTICSEARCH_URL=https://localhost:${ES_PORT}"
    echo "ELASTICSEARCH_API_KEY=${key}"
    echo "ELASTICSEARCH_CA_CERT=.cluster/certs/ca/ca.crt"
  } > "$tmp"
  chmod 755 /cluster
  chmod 644 "$tmp"
  mv "$tmp" "$ENV_FILE"
  chmod 644 "$ENV_FILE"
}

key_authenticates() {
  local key="$1"
  local code
  code=$(curl -s -o /dev/null -w '%{http_code}' --connect-timeout 5 --max-time 20 \
    --cacert "$CA" -H "Authorization: ApiKey ${key}" "${BASE}/_security/_authenticate")
  [ "$code" = "200" ]
}

if [ -f "$ENV_FILE" ]; then
  existing=$(sed -n 's/^ELASTICSEARCH_API_KEY=//p' "$ENV_FILE" | head -n 1)
  existing=${existing%$'\r'}
  if [ -n "$existing" ] && key_authenticates "$existing"; then
    if ! grep -qx "ELASTICSEARCH_URL=https://localhost:${ES_PORT}" "$ENV_FILE"; then
      write_env_file "$existing"
      echo "La API key existente autentica. Actualizo la URL al puerto ${ES_PORT}."
    else
      echo "La API key existente autentica. No se crea otra."
    fi
    unset existing
    exit 0
  fi
fi

echo "Creando la API key de la aplicación."
cat > /tmp/es-apikey.json <<'EOF'
{
  "name": "elastiflix-reloaded-app",
  "role_descriptors": {
    "elastiflix-reloaded-app": {
      "cluster": ["monitor", "cancel_task"],
      "indices": [
        {
          "names": ["elastiflix-*"],
          "privileges": [
            "create_index",
            "delete_index",
            "read",
            "write",
            "view_index_metadata",
            "manage"
          ]
        }
      ]
    }
  }
}
EOF

encoded=""
attempt=0
while [ "$attempt" -lt 12 ]; do
  attempt=$((attempt + 1))
  response=$(curl -s --connect-timeout 5 --max-time 30 --cacert "$CA" \
    -u "elastic:${ELASTIC_PASSWORD}" \
    -H "Content-Type: application/json" \
    -X POST "${BASE}/_security/api_key" \
    -d @/tmp/es-apikey.json || true)
  encoded=$(printf '%s' "$response" | sed -n 's/.*"encoded"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p')
  if [ -n "$encoded" ]; then
    break
  fi
  echo "Elasticsearch aún no acepta la API key. Reintento ${attempt}."
  sleep 10
done
rm -f /tmp/es-apikey.json

if [ -z "$encoded" ]; then
  echo "No se pudo crear la API key." >&2
  exit 1
fi

write_env_file "$encoded"
unset encoded response existing
echo "API key creada."
