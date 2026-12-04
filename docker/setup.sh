#!/usr/bin/env bash
# Crea la CA y los certificados de es01–es03, y fija la contraseña de kibana_system.
# No imprime contraseñas. El archivo config/certs/.ready marca que los permisos ya quedaron.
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
case "${ELASTIC_PASSWORD}${KIBANA_PASSWORD}" in
  *\"*|*'\\'*|*':'*)
    echo "Las contraseñas no pueden incluir comillas, dos puntos ni barras invertidas." >&2
    exit 1
    ;;
esac

mkdir -p config/certs

if [ ! -f config/certs/ca.zip ]; then
  echo "Creando la CA."
  bin/elasticsearch-certutil ca --silent --pem -out config/certs/ca.zip
  unzip -q config/certs/ca.zip -d config/certs
fi

if [ ! -f config/certs/certs.zip ]; then
  echo "Creando los certificados de los nodos."
  cat > config/certs/instances.yml <<'EOF'
instances:
  - name: es01
    dns:
      - es01
      - localhost
    ip:
      - 127.0.0.1
  - name: es02
    dns:
      - es02
      - localhost
    ip:
      - 127.0.0.1
  - name: es03
    dns:
      - es03
      - localhost
    ip:
      - 127.0.0.1
EOF
  bin/elasticsearch-certutil cert --silent --pem \
    -out config/certs/certs.zip \
    --in config/certs/instances.yml \
    --ca-cert config/certs/ca/ca.crt \
    --ca-key config/certs/ca/ca.key
  unzip -q config/certs/certs.zip -d config/certs
fi

echo "Ajustando permisos de los certificados."
chown -R 1000:0 config/certs
find config/certs -type d -exec chmod 755 {} \;
find config/certs -type f -exec chmod 640 {} \;
chmod 644 config/certs/ca/ca.crt
touch config/certs/.ready
# El healthcheck mira .ready cada segundo. Si el clúster ya responde, el resto
# de este script acaba enseguida y Compose no llega a ver el contenedor sano.
echo "Certificados listos. Espero a que el healthcheck los vea."
sleep 8

echo "Esperando a Elasticsearch."
until curl -s -o /dev/null -w '%{http_code}' --connect-timeout 5 --max-time 10 \
  --cacert config/certs/ca/ca.crt https://es01:9200 | grep -q '^401$'; do
  sleep 10
done

echo "Asignando la contraseña de kibana_system."
until
  code=$(curl -s -o /tmp/kibana-password.json -w '%{http_code}' --connect-timeout 5 --max-time 20 \
    -X POST --cacert config/certs/ca/ca.crt \
    -u "elastic:${ELASTIC_PASSWORD}" \
    -H "Content-Type: application/json" \
    https://es01:9200/_security/user/kibana_system/_password \
    -d "{\"password\":\"${KIBANA_PASSWORD}\"}")
  [ "$code" = "200" ] && grep -q '^{}$' /tmp/kibana-password.json
do
  sleep 10
done
rm -f /tmp/kibana-password.json

echo "Certificados listos y kibana_system configurado."
