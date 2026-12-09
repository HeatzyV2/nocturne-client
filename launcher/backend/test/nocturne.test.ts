import assert from 'node:assert/strict'
import { test } from 'node:test'
import { app, call, db, staff } from './helpers.js'
import { signToken } from '../src/auth.js'

/** A game token like the one /api/auth/minecraft hands out, for an existing account. */
async function gameToken(id: string, username: string, mcUuid: string, mcName: string) {
  db.prepare('UPDATE users SET mc_uuid = ?, mc_username = ?, mc_verified = 1 WHERE id = ?').run(mcUuid, mcName, id)
  return signToken({ id, username, mc_uuid: mcUuid, mc_username: mcName })
}

test('online badge lookup: only players with a recent heartbeat', async () => {
  const a = await staff([], 'correct-horse-battery-a')
  const b = await staff([], 'correct-horse-battery-b')
  const ua = '11111111111111111111111111111111'
  const ub = '22222222222222222222222222222222'
  const token = await gameToken(a.id, a.username, ua, 'Alpha')
  await gameToken(b.id, b.username, ub, 'Beta')

  assert.equal((await call('POST', '/api/users/heartbeat', { token, body: { server: 'play.example.net' } })).status, 200)
  db.prepare('UPDATE users SET last_seen = ? WHERE id = ?').run(new Date(Date.now() - 5 * 60_000).toISOString(), b.id)

  const res = await call('POST', '/api/users/online', { token, body: { uuids: [ua, ub, '33333333333333333333333333333333'] } })
  assert.equal(res.status, 200)
  assert.deepEqual(res.body, { [ua]: true })

  assert.equal((await call('POST', '/api/users/online', { body: { uuids: [ua] } })).status, 401)
})

test('emotes: validated, rate limited, delivered to the room with the sender identity from the token', async () => {
  const p = await staff([], 'correct-horse-battery-e')
  const uuid = '44444444444444444444444444444444'
  const token = await gameToken(p.id, p.username, uuid, 'Emoter')
  const room = 'abcdef0123456789'

  assert.equal((await call('POST', '/api/emotes/play', { body: { room, emote: 'wave' } })).status, 401)
  assert.equal((await call('POST', '/api/emotes/play', { token, body: { room: 'not a room', emote: 'wave' } })).status, 400)
  assert.equal((await call('POST', '/api/emotes/play', { token, body: { room, emote: '../x' } })).status, 400)

  // Listen on the room, then play.
  const res = await app.request(`/api/emotes/stream?room=${room}`, { headers: { authorization: `Bearer ${token}` } })
  assert.equal(res.status, 200)
  const reader = res.body!.getReader()
  const decoder = new TextDecoder()
  let text = ''
  const readUntil = async (needle: string) => {
    while (!text.includes(needle)) {
      const { value, done } = await reader.read()
      if (done) break
      text += decoder.decode(value)
    }
  }
  await readUntil('event: ready')

  const played = await call('POST', '/api/emotes/play', { token, body: { room, emote: 'Wave', flag: true, u: 'spoofed' } })
  assert.equal(played.status, 200)
  assert.equal(played.body.delivered, 1)
  await readUntil('"e":"wave"')
  assert.match(text, /"u":"44444444444444444444444444444444","n":"Emoter","e":"wave","b":true/)

  assert.equal((await call('POST', '/api/emotes/play', { token, body: { room, emote: 'wave' } })).status, 429)
  await reader.cancel()
})
