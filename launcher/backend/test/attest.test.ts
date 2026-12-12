import assert from 'node:assert/strict'
import { createPublicKey, verify } from 'node:crypto'
import { test } from 'node:test'
import { call, db, staff } from './helpers.js'
import { signToken } from '../src/auth.js'
import { attestMessage } from '../src/routes/attest.js'

test('attest: signs the nonce for a Mojang-verified account, refuses the rest', async () => {
  const u = await staff([], 'correct-horse-battery-attest')
  const uuid = '44444444444444444444444444444444'
  db.prepare('UPDATE users SET mc_uuid = ?, mc_username = ?, mc_verified = 0 WHERE id = ?').run(uuid, 'Delta', u.id)
  const token = await signToken({ id: u.id, username: u.username, mc_uuid: uuid, mc_username: 'Delta' })
  const nonce = 'ab'.repeat(16)

  assert.equal((await call('POST', '/api/attest', { body: { nonce } })).status, 401)
  assert.equal((await call('POST', '/api/attest', { token, body: { nonce } })).status, 403, 'unverified link')
  db.prepare('UPDATE users SET mc_verified = 1 WHERE id = ?').run(u.id)
  assert.equal((await call('POST', '/api/attest', { token, body: { nonce: 'XYZ' } })).status, 400)

  const res = await call('POST', '/api/attest', { token, body: { nonce } })
  assert.equal(res.status, 200)
  assert.equal(res.body.uuid, uuid)
  const key = createPublicKey({ key: Buffer.from((await call('GET', '/api/attest/key')).body.key, 'base64'), format: 'der', type: 'spki' })
  const sig = Buffer.from(res.body.sig, 'base64')
  assert.ok(verify(null, attestMessage(uuid, nonce, res.body.exp), key, sig))
  assert.ok(!verify(null, attestMessage(uuid, 'cd'.repeat(16), res.body.exp), key, sig), 'other nonce')
})
