import test from 'node:test';
import assert from 'node:assert/strict';
import { validateLogin, validateRegister } from '../src/validate.js';

const ok = { name: 'Budi Santoso', email: ' Budi@Example.com ', password: 'rahasia123' };

test('register: email dinormalisasi ke huruf kecil', () => {
  assert.equal(validateRegister(ok).value.email, 'budi@example.com');
});

test('register: menolak input tidak valid', () => {
  assert.ok(validateRegister({ ...ok, email: 'bukan-email' }).error);
  assert.ok(validateRegister({ ...ok, password: 'pendek' }).error);
  assert.ok(validateRegister({ ...ok, name: 'Bu' }).error);
  assert.ok(validateRegister({ ...ok, partner_type: 'ADMIN' }).error);
});

test('login: wajib email valid dan sandi', () => {
  assert.ok(validateLogin({ email: 'a@b.co', password: '' }).error);
  assert.ok(validateLogin({ email: 'a@b.co', password: 'x' }).value);
});
