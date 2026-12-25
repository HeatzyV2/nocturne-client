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

/** Reads a server-sent event stream until some text shows up; returns everything read so far. */
async function openStream(path: string, token: string) {
  const res = await app.request(path, { headers: { authorization: `Bearer ${token}` } })
  assert.equal(res.status, 200)
  const reader = res.body!.getReader()
  const decoder = new TextDecoder()
  let text = ''
  const until = async (needle: string) => {
    while (!text.includes(needle)) {
      const { value, done } = await reader.read()
      if (done) break
      text += decoder.decode(value)
    }
    return text
  }
  await until('event: ready')
  return { until, close: () => reader.cancel() }
}

const pause = () => new Promise(r => setTimeout(r, 410))

test('looks: cleaned on the way in, given back by uuid, kept by the account merge', async () => {
  const a = await staff([], 'correct-horse-battery-la')
  const uuid = '99999999999999999999999999999991'
  const token = await gameToken(a.id, a.username, uuid, 'Looker')
  const look = {
    wings: 'angel', wings_color: '#FF00AA', wings_scale: 99, hat: '../../x', blade: 'kuro', pet: 'fox',
    crown: true, halo: 'yes', script: '<b>', rank: 'ht1', cosmos_weapon: 'lava', stars: '1f3',
  }
  assert.equal((await call('POST', '/api/cosmetics/look', { body: { look } })).status, 401)
  assert.equal((await call('POST', '/api/cosmetics/look', { token, body: {} })).status, 400)
  assert.equal((await call('POST', '/api/cosmetics/look', { token, body: { look } })).status, 200)
  const res = await call('POST', '/api/cosmetics/looks', { token, body: { uuids: [uuid, '99999999999999999999999999999992'] } })
  assert.deepEqual(res.body, {
    [uuid]: { wings: 'angel', blade: 'kuro', pet: 'fox', rank: 'ht1', cosmos_weapon: 'lava', stars: '1f3', wings_color: '#ff00aa', crown: true, wings_scale: 1.5 },
  })
  assert.equal((await call('POST', '/api/cosmetics/look', { token, body: { look: null } })).status, 200)
  assert.deepEqual((await call('POST', '/api/cosmetics/looks', { token, body: { uuids: [uuid] } })).body, {})

  const { findOrCreateMinecraftUser, absorbShadowAccounts } = await import('../src/minecraft.js')
  const shadowUuid = '99999999999999999999999999999993'
  const shadow = findOrCreateMinecraftUser(shadowUuid, 'LookShadow')
  const ts = await signToken({ id: shadow.id, username: shadow.username, mc_uuid: shadow.mc_uuid, mc_username: shadow.mc_username })
  await call('POST', '/api/cosmetics/look', { token: ts, body: { look: { hat: 'crown' } } })
  await call('POST', '/api/social/blocks', { token: ts, body: { uuid, name: 'Looker' } })
  const owner = await staff([], 'correct-horse-battery-lo')
  absorbShadowAccounts(owner.id, shadowUuid)
  assert.equal((db.prepare('SELECT look FROM users WHERE id = ?').get(owner.id) as { look: string }).look, '{"hat":"crown"}')
  const to = await signToken({ id: owner.id, username: owner.username, mc_uuid: null, mc_username: null })
  assert.deepEqual((await call('GET', '/api/social/blocks', { token: to })).body.map((b: { uuid: string }) => b.uuid), [uuid])
})

test('two-player emotes: start only after the invited player accepts, nothing from blocked players', async () => {
  const a = await staff([], 'correct-horse-battery-da')
  const b = await staff([], 'correct-horse-battery-db')
  const w = await staff([], 'correct-horse-battery-dw')
  const ua = 'a0000000000000000000000000000001'
  const ub = 'a0000000000000000000000000000002'
  const ta = await gameToken(a.id, a.username, ua, 'DuoA')
  const tb = await gameToken(b.id, b.username, ub, 'DuoB')
  const tw = await gameToken(w.id, w.username, 'a0000000000000000000000000000003', 'Watcher')
  const room = 'd0d0d0d0d0d0d0d0'
  const duo = (token: string, action: string, to: string, emote = 'high_five') =>
    call('POST', '/api/emotes/duo', { token, body: { room, emote, to, action } })

  const sb = await openStream(`/api/emotes/stream?room=${room}`, tb)
  const sw = await openStream(`/api/emotes/stream?room=${room}`, tw)

  assert.equal((await duo(tb, 'accept', ua)).status, 404, 'nothing to accept yet')
  assert.equal((await duo(ta, 'invite', ua)).status, 400, 'not with oneself')
  const invited = await duo(ta, 'invite', ub.replace(/^(.{8})(.{4})(.{4})(.{4})/, '$1-$2-$3-$4-'))
  assert.deepEqual([invited.status, invited.body.delivered], [200, 1], 'only the invited player is told')
  await sb.until('"k":"invite"')
  assert.equal((await duo(tw, 'accept', ua)).status, 404, 'someone else cannot accept')
  await pause()
  assert.equal((await duo(tb, 'accept', ua, 'hug')).status, 404, 'nor another emote')
  await pause()
  assert.equal((await duo(tb, 'accept', ua)).status, 200)
  const seen = await sw.until('"k":"start"')
  assert.doesNotMatch(seen, /invite/)
  const start = JSON.parse(seen.split('\n').find(l => l.startsWith('data: {'))!.slice(6))
  assert.deepEqual([start.u, start.t, start.e, start.n], [ua, ub, 'high_five', 'DuoA'])
  assert.ok(Number.isInteger(start.r) && start.r >= 0 && start.r <= 8)
  await pause()
  assert.equal((await duo(tb, 'accept', ua)).status, 404, 'an invite works once')

  await call('POST', '/api/social/blocks', { token: tb, body: { uuid: ua, name: 'DuoA' } })
  assert.equal((await duo(ta, 'invite', ub)).body.delivered, 0)
  await pause()
  const played = await call('POST', '/api/emotes/play', { token: ta, body: { room, emote: 'wave' } })
  assert.equal(played.body.delivered, 1, 'the watcher only')
  await sb.close()
  await sw.close()
})

test('blocks: end the friendship and stop requests and messages, until removed', async () => {
  const a = await staff([], 'correct-horse-battery-ba')
  const b = await staff([], 'correct-horse-battery-bb')
  const ub = 'b0000000000000000000000000000002'
  const ta = await gameToken(a.id, a.username, 'b0000000000000000000000000000001', 'BlockA')
  const tb = await gameToken(b.id, b.username, ub, 'BlockB')
  const added = await call('POST', '/api/social/friends/request', { token: ta, body: { username: b.username } })
  const conv = await call('POST', '/api/social/conversations', { token: ta, body: { friend_id: added.body.id } })

  assert.equal((await call('POST', '/api/social/blocks', { token: ta, body: { uuid: 'nope' } })).status, 400)
  assert.equal((await call('POST', '/api/social/blocks', { token: ta, body: { uuid: ub, name: 'BlockB' } })).status, 200)
  assert.deepEqual((await call('GET', '/api/social/friends', { token: ta })).body, [])
  assert.deepEqual((await call('GET', '/api/social/friends', { token: tb })).body, [])
  assert.deepEqual((await call('GET', '/api/social/conversations', { token: tb })).body, [])
  assert.equal((await call('POST', '/api/social/friends/request', { token: tb, body: { username: a.username } })).status, 403)
  const message = () => call('POST', `/api/social/conversations/${conv.body.id}/messages`, { token: tb, body: { text: 'hey' } })
  assert.equal((await message()).status, 403)

  assert.equal((await call('POST', `/api/social/blocks/${ub}/remove`, { token: ta })).status, 200)
  assert.deepEqual((await call('GET', '/api/social/blocks', { token: ta })).body, [])
  await pause()
  assert.equal((await message()).status, 200)
})
