const jwt = require('jsonwebtoken');

const JWT_SECRET = process.env.JWT_SECRET || 'dev_secret_control_acceso_iot';

function requireAuth(req, res, next) {
  const header = req.headers.authorization || '';
  if (!header.startsWith('Bearer ')) {
    return res.status(401).json({ error: 'Token no proporcionado' });
  }

  const token = header.slice(7).trim();
  try {
    req.user = jwt.verify(token, JWT_SECRET);
    return next();
  } catch (err) {
    return res.status(401).json({ error: 'Token inválido o expirado' });
  }
}

function requireAdmin(req, res, next) {
  if (!req.user || (req.user.rol !== 'ADMIN' && req.user.rol !== 'SUPER_ADMIN')) {
    return res.status(403).json({ error: 'Acción permitida solo para administradores' });
  }
  return next();
}

function requireSuperAdmin(req, res, next) {
  if (!req.user || req.user.rol !== 'SUPER_ADMIN') {
    return res.status(403).json({ error: 'Acción permitida solo para el Super Administrador' });
  }
  return next();
}

function requireSameDepartamento(req, res, next) {
  if (!req.user) {
    return res.status(401).json({ error: 'No autenticado' });
  }
  if (req.user.rol === 'SUPER_ADMIN') {
    return next();
  }
  const paramDept = Number(req.params.idDepartamento);
  if (Number(req.user.id_departamento) !== paramDept) {
    return res.status(403).json({ error: 'No tienes permisos para acceder a otro departamento' });
  }
  return next();
}

module.exports = {
  JWT_SECRET,
  requireAuth,
  requireAdmin,
  requireSuperAdmin,
  requireSameDepartamento
};
