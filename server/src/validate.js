const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
const PARTNER_TYPES = ['ALUMNI_MENTOR', 'AGEN_PEMBERDAYA', 'LEMBAGA'];

export const normalizeEmail = (v) => String(v ?? '').trim().toLowerCase();

/** Kembalikan { value } atau { error } (pesan Bahasa Indonesia untuk UI). */
export function validateRegister(body) {
  const email = normalizeEmail(body?.email);
  const password = String(body?.password ?? '');
  const name = String(body?.name ?? '').trim();
  const phone = String(body?.phone ?? '').trim();
  const region = String(body?.region ?? '').trim();
  const partnerType = String(body?.partner_type ?? 'ALUMNI_MENTOR');

  if (name.length < 3 || name.length > 100) return { error: 'Nama harus 3–100 karakter.' };
  if (!EMAIL_RE.test(email) || email.length > 254) return { error: 'Format email tidak valid.' };
  if (password.length < 8 || password.length > 72) {
    return { error: 'Kata sandi harus 8–72 karakter.' };
  }
  if (phone.length > 20) return { error: 'Nomor telepon terlalu panjang.' };
  if (region.length > 100) return { error: 'Wilayah terlalu panjang.' };
  if (!PARTNER_TYPES.includes(partnerType)) return { error: 'Tipe mitra tidak dikenal.' };
  return { value: { email, password, name, phone, region, partnerType } };
}

export function validateLogin(body) {
  const email = normalizeEmail(body?.email);
  const password = String(body?.password ?? '');
  if (!EMAIL_RE.test(email) || !password) return { error: 'Email dan kata sandi wajib diisi.' };
  return { value: { email, password } };
}
