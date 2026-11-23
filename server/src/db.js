import pg from 'pg';

const { Pool } = pg;

// Konfigurasi dari DATABASE_URL (mis. postgres://user:pass@db:5432/mitra).
export const pool = new Pool({
  connectionString: process.env.DATABASE_URL,
  max: 10,
  ssl: process.env.PGSSL === 'true' ? { rejectUnauthorized: false } : undefined,
});

export const query = (text, params) => pool.query(text, params);
