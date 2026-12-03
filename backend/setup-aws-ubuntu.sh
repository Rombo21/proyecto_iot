#!/usr/bin/env bash
set -euo pipefail

# Script de aprovisionamiento para Ubuntu 22.04 / 24.04 en AWS EC2
# Instala únicamente lo necesario:
# - MySQL Server
# - Apache2 + PHP + phpMyAdmin (http://<IP>/phpmyadmin)
# - Node.js 20 LTS + PM2 (API REST en puerto 3000)

DB_NAME="control_acceso_iot"
DB_USER="iot_admin"
DB_PASS="${DB_PASS:-IoT_Control_2026!}"
JWT_SECRET="${JWT_SECRET:-$(openssl rand -hex 32)}"
APP_DIR="/opt/control-acceso-api"

echo "=== 1. Actualizando paquetes del sistema ==="
sudo apt-get update -y
sudo DEBIAN_FRONTEND=noninteractive apt-get upgrade -y

echo "=== 2. Instalando utilidades básicas, MySQL Server y Apache/PHP ==="
sudo DEBIAN_FRONTEND=noninteractive apt-get install -y \
  curl git unzip openssl \
  mysql-server \
  apache2 php libapache2-mod-php php-mysql php-mbstring php-zip php-gd php-curl

sudo systemctl enable mysql
sudo systemctl start mysql
sudo systemctl enable apache2
sudo systemctl start apache2

echo "=== 3. Creando base de datos y usuario MySQL ==="
sudo mysql <<MYSQL_SCRIPT
CREATE DATABASE IF NOT EXISTS ${DB_NAME} CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS '${DB_USER}'@'localhost' IDENTIFIED BY '${DB_PASS}';
GRANT ALL PRIVILEGES ON ${DB_NAME}.* TO '${DB_USER}'@'localhost';
FLUSH PRIVILEGES;
MYSQL_SCRIPT

echo "=== 4. Instalando phpMyAdmin de forma no interactiva ==="
echo "phpmyadmin phpmyadmin/dbconfig-install boolean false" | sudo debconf-set-selections
echo "phpmyadmin phpmyadmin/reconfigure-webserver multiselect apache2" | sudo debconf-set-selections

sudo DEBIAN_FRONTEND=noninteractive apt-get install -y phpmyadmin
sudo phpenmod mbstring || true
sudo a2enconf phpmyadmin || true
sudo systemctl restart apache2

echo "=== 5. Instalando Node.js 20 LTS y PM2 ==="
if ! command -v node >/dev/null 2>&1; then
  curl -fsSL https://deb.nodesource.com/setup_20.x | sudo -E bash -
  sudo apt-get install -y nodejs
fi
sudo npm install -g pm2

echo "=== 6. Preparando directorio de la API en ${APP_DIR} ==="
sudo mkdir -p "${APP_DIR}"
sudo chown -R "$USER":"$USER" "${APP_DIR}"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
if [ -f "${SCRIPT_DIR}/package.json" ]; then
  cp -r "${SCRIPT_DIR}/." "${APP_DIR}/"
  cd "${APP_DIR}"
  npm install --omit=dev

  if [ -f "${APP_DIR}/database/schema.sql" ]; then
    sudo mysql "${DB_NAME}" < "${APP_DIR}/database/schema.sql"
  fi

  cat > "${APP_DIR}/.env" <<EOF
PORT=3000
DB_HOST=127.0.0.1
DB_PORT=3306
DB_USER=${DB_USER}
DB_PASSWORD=${DB_PASS}
DB_NAME=${DB_NAME}
JWT_SECRET=${JWT_SECRET}
DEFAULT_DEPT_ID=1
EOF

  pm2 delete control-acceso-api >/dev/null 2>&1 || true
  pm2 start src/server.js --name control-acceso-api
  pm2 save
  sudo env PATH=$PATH:/usr/bin pm2 startup systemd -u "$USER" --hp "$HOME" || true
fi

echo ""
echo "=========================================================="
echo "Instalación completada."
echo " - API REST:    http://100.25.78.180:3000/api/health"
echo " - phpMyAdmin:  http://100.25.78.180/phpmyadmin"
echo " - Usuario DB:  ${DB_USER}"
echo " - Password DB: ${DB_PASS}"
echo "Recuerda abrir puertos 22, 80 y 3000 en el Security Group de AWS."
echo "=========================================================="
