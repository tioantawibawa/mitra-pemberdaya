import { createApp } from './app.js';
import { pool } from './db.js';

const { JWT_SECRET, DATABASE_URL, PORT = '3000' } = process.env;
if (!DATABASE_URL) throw new Error('DATABASE_URL belum diatur.');
if (!JWT_SECRET || JWT_SECRET.length < 32) {
  throw new Error('JWT_SECRET wajib diatur (minimal 32 karakter). Buat dengan: openssl rand -hex 32');
}

const app = createApp({ db: pool, jwtSecret: JWT_SECRET });
const server = app.listen(Number(PORT), () => console.log(`API mendengarkan di :${PORT}`));

const shutdown = () => server.close(() => pool.end().then(() => process.exit(0)));
process.on('SIGTERM', shutdown);
process.on('SIGINT', shutdown);
