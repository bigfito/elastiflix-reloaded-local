#!/usr/bin/env bash
# Prepara las carpetas de datos (es01–es03 y kibana), crea —solo si faltan— la CA y los certificados
# de es01–es03, ajusta sus permisos y termina.
# Los nodos esperan a que este servicio termine bien (service_completed_successfully).
# No necesita contraseñas: la de kibana_system la fija es-apikey.sh cuando el clúster ya responde.
set -euo pipefail

cd /usr/share/elasticsearch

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

for node in es01 es02 es03; do
  if [ ! -f "config/certs/${node}/${node}.crt" ] || [ ! -f "config/certs/${node}/${node}.key" ]; then
    echo "Falta el certificado de ${node}. Borra .cluster/certs para regenerarlos." >&2
    exit 1
  fi
done

echo "Ajustando permisos de los certificados."
chown -R 1000:0 config/certs
find config/certs -type d -exec chmod 755 {} \;
find config/certs -type f -exec chmod 640 {} \;
chmod 644 config/certs/ca/ca.crt
rm -f config/certs/.ready

echo "Preparando carpetas de datos."
DATA_DIR=/elasticsearch-data
mkdir -p "${DATA_DIR}/es01" "${DATA_DIR}/es02" "${DATA_DIR}/es03" "${DATA_DIR}/kibana"
chown 1000:0 "${DATA_DIR}" "${DATA_DIR}/es01" "${DATA_DIR}/es02" "${DATA_DIR}/es03" "${DATA_DIR}/kibana"
chmod 775 "${DATA_DIR}" "${DATA_DIR}/es01" "${DATA_DIR}/es02" "${DATA_DIR}/es03" "${DATA_DIR}/kibana"

echo "Certificados y carpetas de datos listos."
