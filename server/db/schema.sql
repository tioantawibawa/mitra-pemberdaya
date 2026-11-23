-- Skema PostgreSQL untuk akun mitra. Idempoten: aman dijalankan berulang.
CREATE TABLE IF NOT EXISTS users (
    id            BIGSERIAL PRIMARY KEY,
    email         TEXT        NOT NULL,
    password_hash TEXT        NOT NULL,
    name          TEXT        NOT NULL,
    phone         TEXT        NOT NULL DEFAULT '',
    region        TEXT        NOT NULL DEFAULT '',
    partner_type  TEXT        NOT NULL DEFAULT 'ALUMNI_MENTOR'
                  CHECK (partner_type IN ('ALUMNI_MENTOR', 'AGEN_PEMBERDAYA', 'LEMBAGA')),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_login_at TIMESTAMPTZ
);

-- Email unik tanpa membedakan huruf besar/kecil.
CREATE UNIQUE INDEX IF NOT EXISTS users_email_lower_uq ON users (lower(email));
