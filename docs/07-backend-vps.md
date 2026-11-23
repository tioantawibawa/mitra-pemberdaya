# Backend Auth di VPS (PostgreSQL)

Folder `server/` = API kecil (Node 20+, Express, `pg`) untuk **register & login via email**.
Akun disimpan di PostgreSQL; kata sandi di-hash **bcrypt (cost 12)**, sesi = JWT 30 hari.
Aplikasi Android menyalin akun yang berhasil masuk ke Room (tabel `partner`, kolom `email`)
sehingga data & sesi tetap ada saat offline. Login butuh internet; sesi tersimpan tidak.

## Endpoint (`/v1`)
| Method | Path | Body | Respons |
|---|---|---|---|
| POST | /auth/register | `{name, email, password, phone?, region?, partner_type?}` | 201 `{token, partner}` / 409 `email_taken` |
| POST | /auth/login | `{email, password}` | 200 `{token, partner}` / 401 `invalid_credentials` |
| GET | /partners/me | header `Authorization: Bearer <token>` | profil mitra |
| GET | /health | — | `{status:"ok"}` bila DB terjangkau |

Error: `{ "code": string, "message": string }` (sesuai `04-api-spec.md`). Rate limit 30 percobaan/15 menit/IP.

## Deploy di VPS (Docker)
```bash
# di VPS (Ubuntu/Debian): pasang Docker + plugin compose, lalu
git clone <repo> && cd mitra-pemberdaya/server
cp .env.example .env
#   isi POSTGRES_PASSWORD, JWT_SECRET (openssl rand -hex 32), API_DOMAIN, DEMO_PASSWORD
docker compose up -d --build                  # Postgres + API (127.0.0.1:3000)
docker compose exec api npm run seed          # opsional: 3 akun demo (pak.harto@demo.mitra, dst.)
docker compose --profile https up -d          # HTTPS otomatis via Caddy (butuh DNS A record -> VPS)
curl https://$API_DOMAIN/v1/health
```
Skema dibuat otomatis saat volume Postgres pertama kali dibuat (`db/schema.sql`); untuk DB yang
sudah ada: `docker compose exec api npm run migrate` (idempoten). Backup:
`docker compose exec db pg_dump -U mitra mitra > backup.sql`.

Tanpa Docker: pasang PostgreSQL, buat DB, set `DATABASE_URL`, `JWT_SECRET`, lalu
`npm ci && npm run migrate && npm start` (pakai systemd/pm2).

Firewall: buka hanya 22, 80, 443. Port 5432 **tidak** dipublikasikan.

## Build aplikasi menunjuk ke VPS
```bash
./gradlew assembleDebug -PapiBaseUrl=https://api.domainku.com/v1/
```
Default `http://10.0.2.2:3000/v1/` (emulator → localhost). Build debug mengizinkan HTTP
(`app/src/debug/AndroidManifest.xml`); rilis wajib HTTPS.

## Catatan keamanan / TODO production
- Token disimpan di DataStore polos → pindah ke Keystore/EncryptedSharedPreferences.
- Belum ada verifikasi email, reset sandi, refresh/revoke token.
- Room belum terenkripsi (lihat README).
