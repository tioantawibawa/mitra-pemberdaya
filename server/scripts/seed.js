// Akun demo yang cocok dengan 3 mitra seed di aplikasi Android (SeedDataInitializer).
// Kata sandi demo dibaca dari DEMO_PASSWORD; jangan dipakai di produksi sungguhan.
import bcrypt from 'bcryptjs';
import { pool } from '../src/db.js';

const password = process.env.DEMO_PASSWORD;
if (!password || password.length < 8) throw new Error('Set DEMO_PASSWORD (min. 8 karakter).');
const hash = await bcrypt.hash(password, 12);

const demo = [
  ['pak.harto@demo.mitra', 'Pak Harto — Alumni Kupedes 2019', '0812-0000-0001', 'ALUMNI_MENTOR'],
  ['bu.lastri@demo.mitra', 'Bu Lastri — Agen Pemberdaya', '0812-0000-0002', 'AGEN_PEMBERDAYA'],
  ['koperasi@demo.mitra', 'Koperasi Maju Bersama', '0812-0000-0003', 'LEMBAGA'],
];
for (const [email, name, phone, type] of demo) {
  await pool.query(
    `INSERT INTO users (email, password_hash, name, phone, region, partner_type)
     VALUES ($1, $2, $3, $4, 'Jakarta Timur', $5) ON CONFLICT DO NOTHING`,
    [email, hash, name, phone, type],
  );
}
console.log('Akun demo siap:', demo.map((d) => d[0]).join(', '));
await pool.end();
