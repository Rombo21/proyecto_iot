require('dotenv').config();
const express = require('express');
const cors = require('cors');
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');

const pool = require('./db');
const {
  JWT_SECRET,
  requireAuth,
  requireAdmin,
  requireSuperAdmin,
  requireSameDepartamento
} = require('./authMiddleware');

const app = express();
const PORT = Number(process.env.PORT || 3000);
const DEFAULT_DEPT_ID = Number(process.env.DEFAULT_DEPT_ID || 1);

app.use(cors());
app.use(express.json());

const VALID_USER_STATES = new Set(['ACTIVO', 'INACTIVO', 'BLOQUEADO']);
const VALID_SENSOR_STATES = new Set(['ACTIVO', 'INACTIVO', 'PERDIDO', 'BLOQUEADO']);
const VALID_SENSOR_TYPES = new Set(['LLAVERO', 'TARJETA']);

async function ensureSeedData() {
  // Migración idempotente para soportar SUPER_ADMIN global en bases ya existentes
  await pool.query('ALTER TABLE USUARIOS MODIFY COLUMN id_departamento INT NULL');
  await pool.query(
    "ALTER TABLE USUARIOS MODIFY COLUMN rol ENUM('SUPER_ADMIN', 'ADMIN', 'OPERADOR') NOT NULL DEFAULT 'OPERADOR'"
  );

  const [depts] = await pool.query('SELECT id_departamento FROM DEPARTAMENTOS LIMIT 1');
  if (depts.length === 0) {
    await pool.query(
      'INSERT INTO DEPARTAMENTOS (id_departamento, numero, torre, otros_datos) VALUES (?, ?, ?, ?)',
      [1, '402', 'Torre A', 'Condominio Demo IoT']
    );
  }

  const [barrera] = await pool.query('SELECT id_departamento FROM ESTADO_BARRERA WHERE id_departamento = 1');
  if (barrera.length === 0) {
    await pool.query(
      "INSERT INTO ESTADO_BARRERA (id_departamento, estado_actual, comando_pendiente) VALUES (1, 'CERRADA', 'NINGUNO')"
    );
  }

  const [users] = await pool.query('SELECT id_usuario FROM USUARIOS LIMIT 1');
  if (users.length === 0) {
    const superHash = await bcrypt.hash('SuperAdmin123*', 10);
    const adminHash = await bcrypt.hash('Admin123*', 10);
    const operadorHash = await bcrypt.hash('Operador123*', 10);

    await pool.query(
      `INSERT INTO USUARIOS (id_departamento, nombre, email, password_hash, rol, estado, otros_datos)
       VALUES (NULL, 'Super Administrador', 'superadmin@condominio.cl', ?, 'SUPER_ADMIN', 'ACTIVO', 'Administración General')`,
      [superHash]
    );
    const [adminRes] = await pool.query(
      `INSERT INTO USUARIOS (id_departamento, nombre, email, password_hash, rol, estado, otros_datos)
       VALUES (1, 'Administrador Depto 402', 'admin@condominio.cl', ?, 'ADMIN', 'ACTIVO', 'Depto 402')`,
      [adminHash]
    );
    const [opRes] = await pool.query(
      `INSERT INTO USUARIOS (id_departamento, nombre, email, password_hash, rol, estado, otros_datos)
       VALUES (1, 'Residente Operador', 'operador@condominio.cl', ?, 'OPERADOR', 'ACTIVO', 'Residente')`,
      [operadorHash]
    );

    const [sensors] = await pool.query('SELECT id_sensor FROM SENSORES LIMIT 1');
    if (sensors.length === 0) {
      await pool.query(
        `INSERT INTO SENSORES (codigo_sensor, estado, id_departamento, id_usuario, tipo)
         VALUES ('A1B2C3D4', 'ACTIVO', 1, ?, 'TARJETA'), ('E5F60708', 'ACTIVO', 1, ?, 'LLAVERO')`,
        [adminRes.insertId, opRes.insertId]
      );
    }
  } else {
    const [superAdmins] = await pool.query("SELECT id_usuario FROM USUARIOS WHERE rol = 'SUPER_ADMIN' LIMIT 1");
    if (superAdmins.length === 0) {
      const superHash = await bcrypt.hash('SuperAdmin123*', 10);
      await pool.query(
        `INSERT INTO USUARIOS (id_departamento, nombre, email, password_hash, rol, estado, otros_datos)
         VALUES (NULL, 'Super Administrador', 'superadmin@condominio.cl', ?, 'SUPER_ADMIN', 'ACTIVO', 'Administración General')`,
        [superHash]
      );
    }
  }
}

// Salud del servicio y BD
app.get('/api/health', async (_req, res) => {
  try {
    await pool.query('SELECT 1');
    res.json({ ok: true, service: 'control-acceso-iot-api', db: 'connected' });
  } catch (err) {
    res.status(500).json({ ok: false, error: err.message });
  }
});

// ==================== AUTENTICACIÓN ====================
app.post('/api/auth/login', async (req, res) => {
  try {
    const { email, password } = req.body || {};
    if (!email || !password) {
      return res.status(400).json({ error: 'Debe ingresar email y contraseña' });
    }

    const [rows] = await pool.query(
      `SELECT u.*, d.numero AS depto_numero, d.torre AS depto_torre, d.otros_datos AS depto_otros
       FROM USUARIOS u
       LEFT JOIN DEPARTAMENTOS d ON d.id_departamento = u.id_departamento
       WHERE u.email = ? LIMIT 1`,
      [String(email).trim().toLowerCase()]
    );

    if (rows.length === 0) {
      return res.status(401).json({ error: 'Credenciales inválidas' });
    }

    const user = rows[0];
    const match = await bcrypt.compare(String(password), user.password_hash);
    if (!match) {
      return res.status(401).json({ error: 'Credenciales inválidas' });
    }

    if (user.estado !== 'ACTIVO') {
      return res.status(403).json({ error: `Usuario en estado ${user.estado}. Contacte al administrador.` });
    }

    const token = jwt.sign(
      {
        id_usuario: user.id_usuario,
        id_departamento: user.id_departamento,
        rol: user.rol,
        nombre: user.nombre
      },
      JWT_SECRET,
      { expiresIn: '12h' }
    );

    return res.json({
      token,
      usuario: {
        id_usuario: user.id_usuario,
        id_departamento: user.id_departamento,
        nombre: user.nombre,
        email: user.email,
        rol: user.rol,
        estado: user.estado,
        otros_datos: user.otros_datos,
        depto_numero: user.depto_numero,
        depto_torre: user.depto_torre,
        departamento: user.id_departamento
          ? {
              id_departamento: user.id_departamento,
              numero: user.depto_numero,
              torre: user.depto_torre,
              otros_datos: user.depto_otros
            }
          : null
      }
    });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

// ==================== DEPARTAMENTOS ====================
app.get('/api/departamentos', requireAuth, async (req, res) => {
  try {
    const isSuper = req.user.rol === 'SUPER_ADMIN';
    let sql = `
      SELECT d.id_departamento, d.numero, d.torre, d.otros_datos,
             (SELECT u.nombre FROM USUARIOS u WHERE u.id_departamento = d.id_departamento AND u.rol = 'ADMIN' LIMIT 1) AS admin_nombre,
             (SELECT COUNT(*) FROM USUARIOS u WHERE u.id_departamento = d.id_departamento) AS total_usuarios
      FROM DEPARTAMENTOS d`;
    const params = [];

    if (!isSuper) {
      sql += ' WHERE d.id_departamento = ?';
      params.push(req.user.id_departamento);
    }

    sql += ' ORDER BY d.torre ASC, d.numero ASC';
    const [rows] = await pool.query(sql, params);
    return res.json(rows);
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

app.post('/api/departamentos', requireAuth, requireSuperAdmin, async (req, res) => {
  try {
    const { torre, numero, otros_datos = null } = req.body || {};
    const torreNorm = String(torre || '').trim();
    const numeroNorm = String(numero || '').trim();

    if (!torreNorm || !numeroNorm) {
      return res.status(400).json({ error: 'Torre y número de departamento son obligatorios' });
    }

    const [dup] = await pool.query(
      'SELECT id_departamento FROM DEPARTAMENTOS WHERE LOWER(torre) = LOWER(?) AND LOWER(numero) = LOWER(?) LIMIT 1',
      [torreNorm, numeroNorm]
    );
    if (dup.length > 0) {
      return res.status(409).json({ error: `Ya existe ${torreNorm} - Depto ${numeroNorm}` });
    }

    const [result] = await pool.query(
      'INSERT INTO DEPARTAMENTOS (numero, torre, otros_datos) VALUES (?, ?, ?)',
      [numeroNorm, torreNorm, otros_datos ? String(otros_datos).trim() : null]
    );

    await pool.query(
      "INSERT INTO ESTADO_BARRERA (id_departamento, estado_actual, comando_pendiente) VALUES (?, 'CERRADA', 'NINGUNO')",
      [result.insertId]
    );

    const [created] = await pool.query(
      `SELECT d.id_departamento, d.numero, d.torre, d.otros_datos,
              NULL AS admin_nombre, 0 AS total_usuarios
       FROM DEPARTAMENTOS d WHERE d.id_departamento = ?`,
      [result.insertId]
    );
    return res.status(201).json(created[0]);
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

app.put('/api/departamentos/:idDepartamento', requireAuth, requireSuperAdmin, async (req, res) => {
  try {
    const idDepartamento = Number(req.params.idDepartamento);
    const { torre, numero, otros_datos = null } = req.body || {};
    const torreNorm = String(torre || '').trim();
    const numeroNorm = String(numero || '').trim();

    if (!torreNorm || !numeroNorm) {
      return res.status(400).json({ error: 'Torre y número de departamento son obligatorios' });
    }

    const [existing] = await pool.query(
      'SELECT id_departamento FROM DEPARTAMENTOS WHERE id_departamento = ? LIMIT 1',
      [idDepartamento]
    );
    if (existing.length === 0) {
      return res.status(404).json({ error: 'Departamento no encontrado' });
    }

    const [dup] = await pool.query(
      'SELECT id_departamento FROM DEPARTAMENTOS WHERE LOWER(torre) = LOWER(?) AND LOWER(numero) = LOWER(?) AND id_departamento <> ? LIMIT 1',
      [torreNorm, numeroNorm, idDepartamento]
    );
    if (dup.length > 0) {
      return res.status(409).json({ error: `Ya existe ${torreNorm} - Depto ${numeroNorm}` });
    }

    await pool.query(
      'UPDATE DEPARTAMENTOS SET torre = ?, numero = ?, otros_datos = ? WHERE id_departamento = ?',
      [torreNorm, numeroNorm, otros_datos ? String(otros_datos).trim() : null, idDepartamento]
    );

    const [updated] = await pool.query(
      `SELECT d.id_departamento, d.numero, d.torre, d.otros_datos,
              (SELECT u.nombre FROM USUARIOS u WHERE u.id_departamento = d.id_departamento AND u.rol = 'ADMIN' LIMIT 1) AS admin_nombre,
              (SELECT COUNT(*) FROM USUARIOS u WHERE u.id_departamento = d.id_departamento) AS total_usuarios
       FROM DEPARTAMENTOS d WHERE d.id_departamento = ?`,
      [idDepartamento]
    );
    return res.json(updated[0]);
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

// ==================== BARRERA Y TIEMPO REAL ====================
app.get('/api/departamentos/:idDepartamento/barrera/estado', requireAuth, requireSameDepartamento, async (req, res) => {
  try {
    const idDepartamento = Number(req.params.idDepartamento);
    const [rows] = await pool.query(
      'SELECT id_departamento, estado_actual, comando_pendiente, actualizado_en FROM ESTADO_BARRERA WHERE id_departamento = ? LIMIT 1',
      [idDepartamento]
    );
    if (rows.length === 0) {
      return res.status(404).json({ error: 'Estado de barrera no encontrado para el departamento' });
    }
    return res.json(rows[0]);
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

app.post('/api/departamentos/:idDepartamento/barrera/accion', requireAuth, requireSameDepartamento, async (req, res) => {
  try {
    const idDepartamento = Number(req.params.idDepartamento);
    const accion = String((req.body && req.body.accion) || '').toUpperCase();
    const idUsuario = req.user.id_usuario;

    if (!['ABRIR', 'CERRAR', 'PERMITIR', 'DENEGAR'].includes(accion)) {
      return res.status(400).json({ error: 'Acción inválida. Use ABRIR, CERRAR, PERMITIR o DENEGAR' });
    }

    const nuevoEstado = (accion === 'ABRIR' || accion === 'PERMITIR') ? 'ABIERTA' : 'CERRADA';
    const tipoEvento = accion === 'CERRAR'
      ? 'CIERRE_MANUAL (APP)'
      : accion === 'DENEGAR'
        ? 'ACCESO_RECHAZADO'
        : 'APERTURA_MANUAL (APP)';
    const resultado = accion === 'DENEGAR' ? 'DENEGADO' : 'PERMITIDO';
    const detalle = `Acción manual desde App (${accion})`;

    await pool.query(
      `INSERT INTO ESTADO_BARRERA (id_departamento, estado_actual, comando_pendiente)
       VALUES (?, ?, ?)
       ON DUPLICATE KEY UPDATE estado_actual = VALUES(estado_actual), comando_pendiente = VALUES(comando_pendiente)`,
      [idDepartamento, nuevoEstado, accion]
    );

    const [eventoRes] = await pool.query(
      `INSERT INTO EVENTOS_ACCESO (id_departamento, id_sensor, id_usuario, tipo_evento, resultado, detalle)
       VALUES (?, NULL, ?, ?, ?, ?)`,
      [idDepartamento, idUsuario, tipoEvento, resultado, detalle]
    );

    return res.json({
      ok: true,
      id_evento: eventoRes.insertId,
      estado_actual: nuevoEstado,
      comando_enviado: accion,
      resultado
    });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

app.get('/api/departamentos/:idDepartamento/eventos', requireAuth, requireSameDepartamento, async (req, res) => {
  try {
    const idDepartamento = Number(req.params.idDepartamento);
    const limit = Math.min(Math.max(Number(req.query.limit || 50), 1), 200);
    const resultado = req.query.resultado ? String(req.query.resultado).toUpperCase() : null;

    let sql = `
      SELECT e.id_evento, e.id_departamento, e.id_sensor, e.id_usuario,
             e.tipo_evento, e.fecha_hora, e.resultado, e.detalle,
             u.nombre AS usuario_nombre,
             s.codigo_sensor, s.tipo AS sensor_tipo
      FROM EVENTOS_ACCESO e
      LEFT JOIN USUARIOS u ON u.id_usuario = e.id_usuario
      LEFT JOIN SENSORES s ON s.id_sensor = e.id_sensor
      WHERE e.id_departamento = ?`;
    const params = [idDepartamento];

    if (resultado === 'PERMITIDO' || resultado === 'DENEGADO') {
      sql += ' AND e.resultado = ?';
      params.push(resultado);
    }

    sql += ' ORDER BY e.fecha_hora DESC, e.id_evento DESC LIMIT ?';
    params.push(limit);

    const [rows] = await pool.query(sql, params);
    return res.json(rows);
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

// ==================== SENSORES (ADMIN Y SUPER_ADMIN) ====================
app.get('/api/sensores', requireAuth, requireAdmin, async (req, res) => {
  try {
    const isSuper = req.user.rol === 'SUPER_ADMIN';
    const filterDept = isSuper && req.query.id_departamento ? Number(req.query.id_departamento) : null;

    let sql = `
      SELECT s.*, u.nombre AS usuario_nombre, d.numero AS depto_numero, d.torre AS depto_torre
      FROM SENSORES s
      LEFT JOIN USUARIOS u ON u.id_usuario = s.id_usuario
      LEFT JOIN DEPARTAMENTOS d ON d.id_departamento = s.id_departamento`;
    const params = [];

    if (!isSuper) {
      sql += ' WHERE s.id_departamento = ?';
      params.push(req.user.id_departamento);
    } else if (filterDept) {
      sql += ' WHERE s.id_departamento = ?';
      params.push(filterDept);
    }

    sql += ' ORDER BY s.id_sensor DESC';
    const [rows] = await pool.query(sql, params);
    return res.json(rows);
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

app.get('/api/departamentos/:idDepartamento/sensores', requireAuth, requireSameDepartamento, requireAdmin, async (req, res) => {
  try {
    const idDepartamento = Number(req.params.idDepartamento);
    const [rows] = await pool.query(
      `SELECT s.*, u.nombre AS usuario_nombre, d.numero AS depto_numero, d.torre AS depto_torre
       FROM SENSORES s
       LEFT JOIN USUARIOS u ON u.id_usuario = s.id_usuario
       LEFT JOIN DEPARTAMENTOS d ON d.id_departamento = s.id_departamento
       WHERE s.id_departamento = ?
       ORDER BY s.id_sensor DESC`,
      [idDepartamento]
    );
    return res.json(rows);
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

app.post('/api/sensores', requireAuth, requireAdmin, async (req, res) => {
  try {
    const isSuper = req.user.rol === 'SUPER_ADMIN';
    const {
      codigo_sensor,
      tipo = 'TARJETA',
      estado = 'ACTIVO',
      id_usuario = null,
      id_departamento = null
    } = req.body || {};

    const targetDeptId = isSuper ? Number(id_departamento || 0) : Number(req.user.id_departamento);
    if (!targetDeptId) {
      return res.status(400).json({ error: 'Debe seleccionar un departamento para el sensor' });
    }

    const codigoNorm = String(codigo_sensor || '').trim().toUpperCase();
    const tipoNorm = String(tipo).toUpperCase();
    const estadoNorm = String(estado).toUpperCase();

    if (!codigoNorm) {
      return res.status(400).json({ error: 'El código del sensor (UID/MAC) es obligatorio' });
    }
    if (!VALID_SENSOR_TYPES.has(tipoNorm)) {
      return res.status(400).json({ error: 'Tipo de sensor inválido (use LLAVERO o TARJETA)' });
    }
    if (!VALID_SENSOR_STATES.has(estadoNorm)) {
      return res.status(400).json({ error: 'Estado de sensor inválido' });
    }

    const fechaBaja = estadoNorm === 'ACTIVO' ? null : new Date();
    const [result] = await pool.query(
      `INSERT INTO SENSORES (codigo_sensor, estado, id_departamento, id_usuario, tipo, fecha_baja)
       VALUES (?, ?, ?, ?, ?, ?)`,
      [codigoNorm, estadoNorm, targetDeptId, id_usuario || null, tipoNorm, fechaBaja]
    );

    const [created] = await pool.query(
      `SELECT s.*, u.nombre AS usuario_nombre, d.numero AS depto_numero, d.torre AS depto_torre
       FROM SENSORES s
       LEFT JOIN USUARIOS u ON u.id_usuario = s.id_usuario
       LEFT JOIN DEPARTAMENTOS d ON d.id_departamento = s.id_departamento
       WHERE s.id_sensor = ?`,
      [result.insertId]
    );
    return res.status(201).json(created[0]);
  } catch (err) {
    if (err.code === 'ER_DUP_ENTRY') {
      return res.status(409).json({ error: 'Ya existe un sensor registrado con ese código UID/MAC' });
    }
    return res.status(500).json({ error: err.message });
  }
});

app.patch('/api/sensores/:idSensor/estado', requireAuth, requireAdmin, async (req, res) => {
  try {
    const isSuper = req.user.rol === 'SUPER_ADMIN';
    const idSensor = Number(req.params.idSensor);
    const estadoNorm = String((req.body && req.body.estado) || '').toUpperCase();
    if (!VALID_SENSOR_STATES.has(estadoNorm)) {
      return res.status(400).json({ error: 'Estado inválido (ACTIVO, INACTIVO, PERDIDO, BLOQUEADO)' });
    }

    const fechaBaja = estadoNorm === 'ACTIVO' ? null : new Date();
    const sql = isSuper
      ? 'UPDATE SENSORES SET estado = ?, fecha_baja = ? WHERE id_sensor = ?'
      : 'UPDATE SENSORES SET estado = ?, fecha_baja = ? WHERE id_sensor = ? AND id_departamento = ?';
    const params = isSuper
      ? [estadoNorm, fechaBaja, idSensor]
      : [estadoNorm, fechaBaja, idSensor, req.user.id_departamento];

    const [result] = await pool.query(sql, params);
    if (result.affectedRows === 0) {
      return res.status(404).json({ error: 'Sensor no encontrado' });
    }

    const [updated] = await pool.query(
      `SELECT s.*, u.nombre AS usuario_nombre, d.numero AS depto_numero, d.torre AS depto_torre
       FROM SENSORES s
       LEFT JOIN USUARIOS u ON u.id_usuario = s.id_usuario
       LEFT JOIN DEPARTAMENTOS d ON d.id_departamento = s.id_departamento
       WHERE s.id_sensor = ?`,
      [idSensor]
    );
    return res.json(updated[0]);
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

// ==================== USUARIOS (ADMIN Y SUPER_ADMIN) ====================
app.get('/api/usuarios', requireAuth, requireAdmin, async (req, res) => {
  try {
    const isSuper = req.user.rol === 'SUPER_ADMIN';
    const filterDept = isSuper && req.query.id_departamento ? Number(req.query.id_departamento) : null;

    let sql = `
      SELECT u.id_usuario, u.id_departamento, u.nombre, u.email, u.rol, u.estado, u.otros_datos, u.creado_en,
             d.numero AS depto_numero, d.torre AS depto_torre
      FROM USUARIOS u
      LEFT JOIN DEPARTAMENTOS d ON d.id_departamento = u.id_departamento`;
    const params = [];

    if (!isSuper) {
      sql += ' WHERE u.id_departamento = ?';
      params.push(req.user.id_departamento);
    } else if (filterDept) {
      sql += ' WHERE u.id_departamento = ?';
      params.push(filterDept);
    }

    sql += ' ORDER BY u.id_departamento ASC, u.rol ASC, u.id_usuario ASC';
    const [rows] = await pool.query(sql, params);
    return res.json(rows);
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

app.get('/api/departamentos/:idDepartamento/usuarios', requireAuth, requireSameDepartamento, requireAdmin, async (req, res) => {
  try {
    const idDepartamento = Number(req.params.idDepartamento);
    const [rows] = await pool.query(
      `SELECT u.id_usuario, u.id_departamento, u.nombre, u.email, u.rol, u.estado, u.otros_datos, u.creado_en,
              d.numero AS depto_numero, d.torre AS depto_torre
       FROM USUARIOS u
       LEFT JOIN DEPARTAMENTOS d ON d.id_departamento = u.id_departamento
       WHERE u.id_departamento = ?
       ORDER BY u.rol ASC, u.id_usuario ASC`,
      [idDepartamento]
    );
    return res.json(rows);
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

app.post('/api/usuarios', requireAuth, requireAdmin, async (req, res) => {
  try {
    const isSuper = req.user.rol === 'SUPER_ADMIN';
    const {
      nombre,
      email,
      password,
      rol = 'OPERADOR',
      estado = 'ACTIVO',
      otros_datos = null,
      id_departamento = null,
      torre = null,
      numero = null
    } = req.body || {};

    const rolNorm = isSuper ? String(rol || 'OPERADOR').toUpperCase() : 'OPERADOR';
    const estadoNorm = String(estado || 'ACTIVO').toUpperCase();

    if (!nombre || !email || !password) {
      return res.status(400).json({ error: 'Nombre, email y contraseña son obligatorios' });
    }
    if (!['ADMIN', 'OPERADOR'].includes(rolNorm)) {
      return res.status(400).json({ error: 'Rol inválido (ADMIN u OPERADOR)' });
    }
    if (!VALID_USER_STATES.has(estadoNorm)) {
      return res.status(400).json({ error: 'Estado de usuario inválido' });
    }

    let targetDeptId = isSuper ? (id_departamento ? Number(id_departamento) : null) : Number(req.user.id_departamento);

    // Si SUPER_ADMIN envía torre y número directamente, busca o crea el departamento
    if (isSuper && !targetDeptId && torre && numero) {
      const torreNorm = String(torre).trim();
      const numeroNorm = String(numero).trim();
      const [found] = await pool.query(
        'SELECT id_departamento FROM DEPARTAMENTOS WHERE LOWER(torre) = LOWER(?) AND LOWER(numero) = LOWER(?) LIMIT 1',
        [torreNorm, numeroNorm]
      );
      if (found.length > 0) {
        targetDeptId = found[0].id_departamento;
      } else {
        const [deptRes] = await pool.query(
          'INSERT INTO DEPARTAMENTOS (numero, torre) VALUES (?, ?)',
          [numeroNorm, torreNorm]
        );
        targetDeptId = deptRes.insertId;
        await pool.query(
          "INSERT INTO ESTADO_BARRERA (id_departamento, estado_actual, comando_pendiente) VALUES (?, 'CERRADA', 'NINGUNO')",
          [targetDeptId]
        );
      }
    }

    if (!targetDeptId) {
      return res.status(400).json({ error: 'Debe asignar una Torre y Departamento al usuario' });
    }

    const [deptCheck] = await pool.query(
      'SELECT id_departamento FROM DEPARTAMENTOS WHERE id_departamento = ? LIMIT 1',
      [targetDeptId]
    );
    if (deptCheck.length === 0) {
      return res.status(404).json({ error: 'El departamento seleccionado no existe' });
    }

    if (rolNorm === 'ADMIN') {
      const [admins] = await pool.query(
        "SELECT id_usuario FROM USUARIOS WHERE id_departamento = ? AND rol = 'ADMIN'",
        [targetDeptId]
      );
      if (admins.length > 0) {
        return res.status(400).json({ error: 'Este departamento ya tiene un usuario ADMIN asignado' });
      }
    }

    const passwordHash = await bcrypt.hash(String(password), 10);
    const [result] = await pool.query(
      `INSERT INTO USUARIOS (id_departamento, nombre, email, password_hash, rol, estado, otros_datos)
       VALUES (?, ?, ?, ?, ?, ?, ?)`,
      [targetDeptId, String(nombre).trim(), String(email).trim().toLowerCase(), passwordHash, rolNorm, estadoNorm, otros_datos]
    );

    const [created] = await pool.query(
      `SELECT u.id_usuario, u.id_departamento, u.nombre, u.email, u.rol, u.estado, u.otros_datos, u.creado_en,
              d.numero AS depto_numero, d.torre AS depto_torre
       FROM USUARIOS u
       LEFT JOIN DEPARTAMENTOS d ON d.id_departamento = u.id_departamento
       WHERE u.id_usuario = ?`,
      [result.insertId]
    );
    return res.status(201).json(created[0]);
  } catch (err) {
    if (err.code === 'ER_DUP_ENTRY') {
      return res.status(409).json({ error: 'El email ya está registrado' });
    }
    return res.status(500).json({ error: err.message });
  }
});

app.put('/api/usuarios/:idUsuario', requireAuth, requireAdmin, async (req, res) => {
  try {
    const isSuper = req.user.rol === 'SUPER_ADMIN';
    const idUsuario = Number(req.params.idUsuario);
    const { nombre, email, password, estado, otros_datos, rol, id_departamento } = req.body || {};

    const sqlFetch = isSuper
      ? 'SELECT * FROM USUARIOS WHERE id_usuario = ?'
      : 'SELECT * FROM USUARIOS WHERE id_usuario = ? AND id_departamento = ?';
    const paramsFetch = isSuper ? [idUsuario] : [idUsuario, req.user.id_departamento];

    const [existingRows] = await pool.query(sqlFetch, paramsFetch);
    if (existingRows.length === 0) {
      return res.status(404).json({ error: 'Usuario no encontrado' });
    }
    const existing = existingRows[0];

    if (!isSuper && existing.rol === 'SUPER_ADMIN') {
      return res.status(403).json({ error: 'No puedes modificar a un Super Administrador' });
    }

    const estadoNorm = estado ? String(estado).toUpperCase() : existing.estado;
    if (!VALID_USER_STATES.has(estadoNorm)) {
      return res.status(400).json({ error: 'Estado inválido' });
    }

    let nextRol = existing.rol;
    let nextDept = existing.id_departamento;

    if (isSuper && existing.rol !== 'SUPER_ADMIN') {
      if (rol) {
        const requestedRol = String(rol).toUpperCase();
        if (!['ADMIN', 'OPERADOR'].includes(requestedRol)) {
          return res.status(400).json({ error: 'Rol inválido (ADMIN u OPERADOR)' });
        }
        nextRol = requestedRol;
      }
      if (id_departamento !== undefined && id_departamento !== null) {
        nextDept = Number(id_departamento);
      }
      if (nextRol === 'ADMIN') {
        const [admins] = await pool.query(
          "SELECT id_usuario FROM USUARIOS WHERE id_departamento = ? AND rol = 'ADMIN' AND id_usuario <> ?",
          [nextDept, idUsuario]
        );
        if (admins.length > 0) {
          return res.status(400).json({ error: 'El departamento destino ya tiene un ADMIN asignado' });
        }
      }
    }

    const newHash = password ? await bcrypt.hash(String(password), 10) : existing.password_hash;

    await pool.query(
      `UPDATE USUARIOS
       SET id_departamento = ?, nombre = ?, email = ?, password_hash = ?, rol = ?, estado = ?, otros_datos = ?
       WHERE id_usuario = ?`,
      [
        nextDept,
        nombre ? String(nombre).trim() : existing.nombre,
        email ? String(email).trim().toLowerCase() : existing.email,
        newHash,
        nextRol,
        estadoNorm,
        otros_datos !== undefined ? otros_datos : existing.otros_datos,
        idUsuario
      ]
    );

    const [updated] = await pool.query(
      `SELECT u.id_usuario, u.id_departamento, u.nombre, u.email, u.rol, u.estado, u.otros_datos, u.creado_en,
              d.numero AS depto_numero, d.torre AS depto_torre
       FROM USUARIOS u
       LEFT JOIN DEPARTAMENTOS d ON d.id_departamento = u.id_departamento
       WHERE u.id_usuario = ?`,
      [idUsuario]
    );
    return res.json(updated[0]);
  } catch (err) {
    if (err.code === 'ER_DUP_ENTRY') {
      return res.status(409).json({ error: 'El email ya está en uso por otro usuario' });
    }
    return res.status(500).json({ error: err.message });
  }
});

app.delete('/api/usuarios/:idUsuario', requireAuth, requireAdmin, async (req, res) => {
  try {
    const isSuper = req.user.rol === 'SUPER_ADMIN';
    const idUsuario = Number(req.params.idUsuario);
    if (idUsuario === req.user.id_usuario) {
      return res.status(400).json({ error: 'No puedes eliminar tu propio usuario' });
    }

    const sqlFetch = isSuper
      ? 'SELECT rol FROM USUARIOS WHERE id_usuario = ?'
      : 'SELECT rol FROM USUARIOS WHERE id_usuario = ? AND id_departamento = ?';
    const paramsFetch = isSuper ? [idUsuario] : [idUsuario, req.user.id_departamento];

    const [rows] = await pool.query(sqlFetch, paramsFetch);
    if (rows.length === 0) {
      return res.status(404).json({ error: 'Usuario no encontrado' });
    }
    if (rows[0].rol === 'SUPER_ADMIN') {
      return res.status(403).json({ error: 'No se puede eliminar al Super Administrador' });
    }
    if (!isSuper && rows[0].rol === 'ADMIN') {
      return res.status(403).json({ error: 'Solo el Super Administrador puede eliminar al administrador del departamento' });
    }

    await pool.query('DELETE FROM USUARIOS WHERE id_usuario = ?', [idUsuario]);
    return res.json({ ok: true, id_usuario: idUsuario });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

// ==================== ENDPOINTS IOT (NODEMCU V3) ====================
app.post('/api/iot/validar-rfid', async (req, res) => {
  try {
    const codigoSensor = String((req.body && req.body.codigo_sensor) || '').trim().toUpperCase();
    const idDeptoFallback = Number((req.body && req.body.id_departamento) || DEFAULT_DEPT_ID);

    if (!codigoSensor) {
      return res.status(400).json({ error: 'codigo_sensor es requerido' });
    }

    const [rows] = await pool.query(
      `SELECT s.*, u.nombre AS usuario_nombre, u.estado AS usuario_estado
       FROM SENSORES s
       LEFT JOIN USUARIOS u ON u.id_usuario = s.id_usuario
       WHERE s.codigo_sensor = ? LIMIT 1`,
      [codigoSensor]
    );

    if (rows.length === 0) {
      await pool.query(
        `INSERT INTO EVENTOS_ACCESO (id_departamento, id_sensor, id_usuario, tipo_evento, resultado, detalle)
         VALUES (?, NULL, NULL, 'ACCESO_RECHAZADO', 'DENEGADO', ?)`,
        [idDeptoFallback, `RFID desconocido: ${codigoSensor}`]
      );
      return res.json({
        permitido: false,
        estado_led: 'ROJO',
        duracion_apertura_seg: 0,
        codigo_sensor: codigoSensor,
        usuario_nombre: 'Desconocido',
        motivo: 'SENSOR_NO_REGISTRADO'
      });
    }

    const sensor = rows[0];
    const sensorActivo = sensor.estado === 'ACTIVO';
    const usuarioActivo = !sensor.id_usuario || sensor.usuario_estado === 'ACTIVO';
    const permitido = sensorActivo && usuarioActivo;

    const tipoEvento = permitido ? 'ACCESO_VALIDO' : 'ACCESO_RECHAZADO';
    const resultado = permitido ? 'PERMITIDO' : 'DENEGADO';
    const motivo = permitido
      ? 'OK'
      : (!sensorActivo ? `SENSOR_${sensor.estado}` : `USUARIO_${sensor.usuario_estado}`);

    await pool.query(
      `INSERT INTO EVENTOS_ACCESO (id_departamento, id_sensor, id_usuario, tipo_evento, resultado, detalle)
       VALUES (?, ?, ?, ?, ?, ?)`,
      [
        sensor.id_departamento,
        sensor.id_sensor,
        sensor.id_usuario,
        tipoEvento,
        resultado,
        `Lectura RFID (${codigoSensor}) - ${motivo}`
      ]
    );

    if (permitido) {
      await pool.query(
        `INSERT INTO ESTADO_BARRERA (id_departamento, estado_actual, comando_pendiente)
         VALUES (?, 'ABIERTA', 'NINGUNO')
         ON DUPLICATE KEY UPDATE estado_actual = 'ABIERTA'`,
        [sensor.id_departamento]
      );
    }

    return res.json({
      permitido,
      estado_led: permitido ? 'VERDE' : 'ROJO',
      duracion_apertura_seg: permitido ? 10 : 0,
      codigo_sensor: sensor.codigo_sensor,
      usuario_nombre: sensor.usuario_nombre || 'Sin asignar',
      motivo
    });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

app.get('/api/iot/comando-barrera', async (req, res) => {
  try {
    const idDepartamento = Number(req.query.id_departamento || DEFAULT_DEPT_ID);
    const [rows] = await pool.query(
      'SELECT estado_actual, comando_pendiente FROM ESTADO_BARRERA WHERE id_departamento = ? LIMIT 1',
      [idDepartamento]
    );

    if (rows.length === 0) {
      return res.json({ comando: 'NINGUNO', estado_actual: 'CERRADA', duracion_apertura_seg: 10 });
    }

    const comando = rows[0].comando_pendiente;
    if (comando !== 'NINGUNO') {
      await pool.query(
        "UPDATE ESTADO_BARRERA SET comando_pendiente = 'NINGUNO' WHERE id_departamento = ?",
        [idDepartamento]
      );
    }

    return res.json({
      comando,
      estado_actual: rows[0].estado_actual,
      duracion_apertura_seg: 10
    });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

app.post('/api/iot/estado-barrera', async (req, res) => {
  try {
    const idDepartamento = Number((req.body && req.body.id_departamento) || DEFAULT_DEPT_ID);
    const estadoActual = String((req.body && req.body.estado_actual) || '').toUpperCase();

    if (estadoActual !== 'ABIERTA' && estadoActual !== 'CERRADA') {
      return res.status(400).json({ error: 'estado_actual debe ser ABIERTA o CERRADA' });
    }

    await pool.query(
      `INSERT INTO ESTADO_BARRERA (id_departamento, estado_actual, comando_pendiente)
       VALUES (?, ?, 'NINGUNO')
       ON DUPLICATE KEY UPDATE estado_actual = VALUES(estado_actual)`,
      [idDepartamento, estadoActual]
    );

    return res.json({ ok: true, id_departamento: idDepartamento, estado_actual: estadoActual });
  } catch (err) {
    return res.status(500).json({ error: err.message });
  }
});

ensureSeedData()
  .then(() => {
    app.listen(PORT, '0.0.0.0', () => {
      console.log(`API ControlAccesoIoT escuchando en http://0.0.0.0:${PORT}`);
    });
  })
  .catch((err) => {
    console.error('Error al inicializar la base de datos:', err);
    process.exit(1);
  });
