# Backend & Base de Datos — ControlAccesoIoT (AWS EC2)

Servidor configurado para operar con:
- **IP Elástica:** `100.25.78.180` (IP privada: `172.31.21.21`)
- **MySQL Server** (`control_acceso_iot`)
- **phpMyAdmin** en `http://100.25.78.180/phpmyadmin` (Apache2 + PHP)
- **API REST Node.js + Express + PM2** en `http://100.25.78.180:3000/api`

---

## 1. Puertos en el Security Group de AWS EC2
Asegúrate de tener abiertas solo estas reglas de entrada (**Inbound rules**):
- **SSH (`22`):** Tu IP o `0.0.0.0/0`
- **HTTP (`80`):** `0.0.0.0/0` (para **phpMyAdmin**)
- **Custom TCP (`3000`):** `0.0.0.0/0` (para **App Android** y **NodeMCU V3**)
- **NO abrir el puerto `3306`** al exterior (`0.0.0.0/0`).

---

## 2. Subir e instalar en el servidor Ubuntu (`100.25.78.180`)

Desde PowerShell en tu PC (ubicado en `d:\Android\Proyectos\ControlAccesoIoT`):

```powershell
# 1. Subir la carpeta backend al servidor
scp -i "RUTA\A\TU_LLAVE.pem" -r .\backend ubuntu@100.25.78.180:~/backend

# 2. Conectarte por SSH
ssh -i "RUTA\A\TU_LLAVE.pem" ubuntu@100.25.78.180
```

Una vez dentro de la terminal de Ubuntu:

```bash
cd ~/backend
chmod +x setup-aws-ubuntu.sh
./setup-aws-ubuntu.sh
```

> Si ya subiste todo al repo `https://github.com/Rombo21/proyecto_iot`, también puedes hacer `git clone` dentro del servidor y ejecutar `./backend/setup-aws-ubuntu.sh`.

---

## 3. Verificación rápida después de instalar
1. **API + MySQL:** abre en tu navegador `http://100.25.78.180:3000/api/health` → debe responder `{"ok":true,"service":"control-acceso-iot-api","db":"connected"}`.
2. **phpMyAdmin:** abre `http://100.25.78.180/phpmyadmin` → usuario `iot_admin` (o el configurado en `DB_USER` / `DB_PASS`).
3. **Ver logs en tiempo real:** `pm2 logs control-acceso-api`

---

## 4. Usuarios iniciales creados automáticamente (`ensureSeedData`)
Al arrancar la API por primera vez (si `USUARIOS` está vacía), crea automáticamente:
- **Administrador:** `admin@condominio.cl` / `Admin123*` (rol `ADMIN`)
- **Operador:** `operador@condominio.cl` / `Operador123*` (rol `OPERADOR`)
- **Sensores de prueba:** `A1B2C3D4` (`TARJETA`) y `E5F60708` (`LLAVERO`)
