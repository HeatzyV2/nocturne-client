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
  assert.equal(res.headers.get('x-accel-buffering'), 'no')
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

test('chat: live stream delivers messages to both sides, with limits', async () => {
  const a = await staff([], 'correct-horse-battery-ca')
  const b = await staff([], 'correct-horse-battery-cb')
  const ta = await gameToken(a.id, a.username, '55555555555555555555555555555555', 'ChatA')
  const tb = await gameToken(b.id, b.username, '66666666666666666666666666666666', 'ChatB')

  const added = await call('POST', '/api/social/friends/request', { token: ta, body: { username: b.username } })
  assert.equal(added.status, 200)
  const conv = await call('POST', '/api/social/conversations', { token: ta, body: { friend_id: added.body.id } })
  assert.equal(conv.status, 200)

  const res = await app.request('/api/social/stream', { headers: { authorization: `Bearer ${tb}` } })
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

  const sent = await call('POST', `/api/social/conversations/${conv.body.id}/messages`, { token: ta, body: { text: 'salut' } })
  assert.equal(sent.status, 200)
  assert.equal(sent.body.from, 'me')
  await readUntil('salut')
  const event = JSON.parse(text.split('\n').find(l => l.startsWith('data: {'))!.slice(6))
  assert.equal(event.type, 'message')
  assert.equal(event.conversation_id, conv.body.id)
  assert.equal(event.message.from, a.id)
  await reader.cancel()

  assert.equal((await call('POST', `/api/social/conversations/${conv.body.id}/messages`, { token: ta, body: { text: 'x' } })).status, 429)
  await new Promise(r => setTimeout(r, 260))
  assert.equal((await call('POST', `/api/social/conversations/${conv.body.id}/messages`, { token: ta, body: { text: 'x'.repeat(2001) } })).status, 400)
  assert.equal((await call('GET', '/api/social/stream')).status, 401)
})

test('chat: messages sent in game survive the merge into the launcher account', async () => {
  const { findOrCreateMinecraftUser, absorbShadowAccounts } = await import('../src/minecraft.js')
  const friend = await staff([], 'correct-horse-battery-mf')
  const tf = await gameToken(friend.id, friend.username, '77777777777777777777777777777777', 'MergeFriend')
  const uuid = '88888888888888888888888888888888'
  const shadow = findOrCreateMinecraftUser(uuid, 'Merged')
  const ts = await signToken({ id: shadow.id, username: shadow.username, mc_uuid: shadow.mc_uuid, mc_username: shadow.mc_username })

  const added = await call('POST', '/api/social/friends/request', { token: ts, body: { username: friend.username } })
  const conv = await call('POST', '/api/social/conversations', { token: ts, body: { friend_id: added.body.id } })
  assert.equal((await call('POST', `/api/social/conversations/${conv.body.id}/messages`, { token: ts, body: { text: 'from the game' } })).status, 200)

  const owner = await staff([], 'correct-horse-battery-mo')
  assert.equal(absorbShadowAccounts(owner.id, uuid), 1)

  const list = await call('GET', '/api/social/conversations', { token: tf })
  const merged = list.body.find((c: { id: string }) => c.id === conv.body.id)
  assert.ok(merged, 'conversation kept')
  assert.equal(merged.last_message.text, 'from the game')
  assert.equal(merged.last_message.from, owner.id)
  const row = db.prepare('SELECT user_a, user_b FROM conversations WHERE id = ?').get(conv.body.id) as { user_a: string, user_b: string }
  assert.deepEqual([row.user_a, row.user_b].sort(), [owner.id, friend.id].sort())
})
