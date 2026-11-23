import express from 'express';
import rateLimit from 'express-rate-limit';
import bcrypt from 'bcryptjs';
import jwt from 'jsonwebtoken';
import { validateLogin, validateRegister } from './validate.js';

const BCRYPT_COST = 12;
// Hash dummy agar waktu respons login tidak membocorkan apakah email terdaftar.
const DUMMY_HASH = bcrypt.hashSync('dummy-password', 10);

const toPartner = (u) => ({
  id: Number(u.id),
  email: u.email,
  name: u.name,
  phone: u.phone,
  region: u.region,
  partner_type: u.partner_type,
});

const apiError = (res, status, code, message) => res.status(status).json({ code, message });

/** Bangun aplikasi Express. `db` = { query(text, params) } agar mudah diuji. */
export function createApp({ db, jwtSecret, jwtTtl = '30d' }) {
  const app = express();
  app.disable('x-powered-by');
  app.set('trust proxy', 1); // di belakang reverse proxy (Caddy/Nginx)
  app.use(express.json({ limit: '16kb' }));

  const sign = (user) => jwt.sign({ sub: String(user.id) }, jwtSecret, { expiresIn: jwtTtl });

  const authLimiter = rateLimit({
    windowMs: 15 * 60 * 1000,
    limit: 30,
    standardHeaders: true,
    legacyHeaders: false,
    handler: (_req, res) =>
      apiError(res, 429, 'too_many_requests', 'Terlalu banyak percobaan. Coba lagi beberapa menit lagi.'),
  });

  const v1 = express.Router();

  v1.get('/health', async (_req, res) => {
    try {
      await db.query('SELECT 1');
      res.json({ status: 'ok' });
    } catch {
      apiError(res, 503, 'db_unavailable', 'Database tidak dapat dijangkau.');
    }
  });

  v1.post('/auth/register', authLimiter, async (req, res, next) => {
    try {
      const { value, error } = validateRegister(req.body);
      if (error) return apiError(res, 400, 'invalid_input', error);

      const hash = await bcrypt.hash(value.password, BCRYPT_COST);
      const { rows } = await db.query(
        `INSERT INTO users (email, password_hash, name, phone, region, partner_type, last_login_at)
         VALUES ($1, $2, $3, $4, $5, $6, now())
         ON CONFLICT DO NOTHING
         RETURNING id, email, name, phone, region, partner_type`,
        [value.email, hash, value.name, value.phone, value.region, value.partnerType],
      );
      if (rows.length === 0) {
        return apiError(res, 409, 'email_taken', 'Email sudah terdaftar. Silakan masuk.');
      }
      res.status(201).json({ token: sign(rows[0]), partner: toPartner(rows[0]) });
    } catch (e) {
      next(e);
    }
  });

  v1.post('/auth/login', authLimiter, async (req, res, next) => {
    try {
      const { value, error } = validateLogin(req.body);
      if (error) return apiError(res, 400, 'invalid_input', error);

      const { rows } = await db.query(
        `SELECT id, email, password_hash, name, phone, region, partner_type
           FROM users WHERE lower(email) = $1`,
        [value.email],
      );
      const user = rows[0];
      const ok = await bcrypt.compare(value.password, user?.password_hash ?? DUMMY_HASH);
      if (!user || !ok) {
        return apiError(res, 401, 'invalid_credentials', 'Email atau kata sandi salah.');
      }
      await db.query('UPDATE users SET last_login_at = now() WHERE id = $1', [user.id]);
      res.json({ token: sign(user), partner: toPartner(user) });
    } catch (e) {
      next(e);
    }
  });

  const requireAuth = (req, res, next) => {
    const header = req.get('authorization') ?? '';
    const token = header.startsWith('Bearer ') ? header.slice(7) : '';
    try {
      req.userId = jwt.verify(token, jwtSecret).sub;
      next();
    } catch {
      apiError(res, 401, 'unauthorized', 'Sesi tidak valid. Silakan masuk kembali.');
    }
  };

  v1.get('/partners/me', requireAuth, async (req, res, next) => {
    try {
      const { rows } = await db.query(
        'SELECT id, email, name, phone, region, partner_type FROM users WHERE id = $1',
        [req.userId],
      );
      if (!rows[0]) return apiError(res, 401, 'unauthorized', 'Akun tidak ditemukan.');
      res.json(toPartner(rows[0]));
    } catch (e) {
      next(e);
    }
  });

  app.use('/v1', v1);

  app.use((_req, res) => apiError(res, 404, 'not_found', 'Endpoint tidak ditemukan.'));
  // eslint-disable-next-line no-unused-vars
  app.use((err, _req, res, _next) => {
    if (err?.type === 'entity.parse.failed') {
      return apiError(res, 400, 'invalid_input', 'Format JSON tidak valid.');
    }
    console.error('Kesalahan server:', err?.code ?? err?.name); // jangan log PII
    apiError(res, 500, 'server_error', 'Terjadi kesalahan pada server.');
  });

  return app;
}
