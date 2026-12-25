// Emote sync for the Nocturne mod: a player plays an emote, everyone on the same Minecraft server sees it.
//
// A "room" is a hash of the server address computed by the mod (never the address itself). Rooms live in
// memory only: an emote is a moment, not something to store. The player's identity comes from their game
// token (POST /api/auth/minecraft), so nobody can play an emote under someone else's name.
//
// Two-player emotes: the first player invites, the second one accepts, then the room gets one "start" event
// naming both. A player is never animated without having accepted.
import { randomInt } from 'node:crypto'
import { Hono } from 'hono'
import { streamSSE } from 'hono/streaming'
import { requireAuth, type AuthVariables } from '../auth.js'
import { blockersOf } from '../blocks.js'
import { normUuid } from '../minecraft.js'

/** `k`, `t` and `r` only exist for two-player emotes: event kind, other player, and a shared random number (0-8). */
export type EmoteEvent = { u: string, n: string, e: string, b: boolean, k?: 'invite' | 'start', t?: string, r?: number }
type Listener = { userId: string, uuid: string, send: (event: EmoteEvent) => void }

const ROOM_RE = /^[0-9a-f]{8,64}$/
const EMOTE_RE = /^[a-z0-9_]{1,32}$/
/** One emote per player at most this often: enough for real play, useless for spam. */
const MIN_INTERVAL_MS = 400
/** Comment line sent on idle streams so proxies do not close them. */
const KEEPALIVE_MS = 20_000
/** Listeners per room and rooms overall, so a misbehaving client cannot exhaust memory. */
const MAX_LISTENERS_PER_ROOM = 500
const MAX_ROOMS = 5_000

const rooms = new Map<string, Set<Listener>>()
const lastPlay = new Map<string, number>()

const INVITE_MS = 30_000
const MAX_INVITES = 20_000
/** Last invite of each player (key: inviter uuid): a new one replaces it. */
const invites = new Map<string, { room: string, emote: string, to: string, name: string, at: number }>()

function subscribe(room: string, listener: Listener): (() => void) | null {
  let set = rooms.get(room)
  if (!set) {
    if (rooms.size >= MAX_ROOMS) return null
    set = new Set()
    rooms.set(room, set)
  }
  if (set.size >= MAX_LISTENERS_PER_ROOM) return null
  set.add(listener)
  return () => {
    set!.delete(listener)
    if (set!.size === 0) rooms.delete(room)
  }
}

/**
 * Sends an event to the room, or only to the player `only`. Players who blocked the sender (or the partner)
 * never get it. Returns how many listeners got it (tests, stats).
 */
export function publishEmote(room: string, event: EmoteEvent, only?: string): number {
  const set = rooms.get(room)
  if (!set) return 0
  const deaf = blockersOf(event.u)
  if (event.k === 'start' && event.t) for (const id of blockersOf(event.t)) deaf.add(id)
  let sent = 0
  for (const l of set) {
    if (deaf.has(l.userId) || (only && l.uuid !== only)) continue
    sent++
    try { l.send(event) } catch { /* a dead stream is cleaned up by its own abort handler */ }
  }
  return sent
}

/** True when this player acted less than MIN_INTERVAL_MS ago; else remembers this action. */
function tooFast(userId: string): boolean {
  const now = Date.now()
  if (now - (lastPlay.get(userId) ?? 0) < MIN_INTERVAL_MS) return true
  if (lastPlay.size > 50_000) lastPlay.clear()
  lastPlay.set(userId, now)
  return false
}

export function emoteRoomCount(): number {
  return rooms.size
}

export const emoteRoutes = new Hono<{ Variables: AuthVariables }>()

emoteRoutes.use('*', requireAuth)

emoteRoutes.post('/play', async (c) => {
  const user = c.get('user')
  if (!user.mc_uuid) return c.json({ message: 'no Minecraft account on this session' }, 403)
  const body = await c.req.json().catch(() => null) as { room?: unknown, emote?: unknown, flag?: unknown } | null
  const room = typeof body?.room === 'string' ? body.room.toLowerCase() : ''
  const emote = typeof body?.emote === 'string' ? body.emote.toLowerCase() : ''
  if (!ROOM_RE.test(room) || !EMOTE_RE.test(emote)) return c.json({ message: 'invalid room or emote' }, 400)

  if (tooFast(user.id)) return c.json({ message: 'too fast' }, 429)

  const delivered = publishEmote(room, {
    u: user.mc_uuid,
    n: user.mc_username ?? '',
    e: emote,
    b: body?.flag === true,
  })
  return c.json({ ok: true, delivered })
})

emoteRoutes.post('/duo', async (c) => {
  const user = c.get('user')
  if (!user.mc_uuid) return c.json({ message: 'no Minecraft account on this session' }, 403)
  const body = await c.req.json().catch(() => null) as { room?: unknown, emote?: unknown, to?: unknown, action?: unknown } | null
  const room = typeof body?.room === 'string' ? body.room.toLowerCase() : ''
  const emote = typeof body?.emote === 'string' ? body.emote.toLowerCase() : ''
  const to = typeof body?.to === 'string' ? normUuid(body.to) : ''
  const me = normUuid(user.mc_uuid)
  if (!ROOM_RE.test(room) || !EMOTE_RE.test(emote) || !/^[0-9a-f]{32}$/.test(to) || to === me) {
    return c.json({ message: 'invalid room, emote or player' }, 400)
  }
  if (body?.action !== 'invite' && body?.action !== 'accept') return c.json({ message: 'action must be invite or accept' }, 400)
  if (tooFast(user.id)) return c.json({ message: 'too fast' }, 429)

  const now = Date.now()
  if (body.action === 'invite') {
    if (invites.size >= MAX_INVITES) {
      for (const [k, i] of invites) if (now - i.at > INVITE_MS) invites.delete(k)
      if (invites.size >= MAX_INVITES) return c.json({ message: 'busy' }, 503)
    }
    const name = user.mc_username ?? ''
    invites.set(me, { room, emote, to, name, at: now })
    const delivered = publishEmote(room, { u: user.mc_uuid, n: name, e: emote, b: false, k: 'invite', t: to }, to)
    return c.json({ ok: true, delivered: delivered > 0 ? 1 : 0 })
  }

  // Accept: `to` is the player who invited.
  const invite = invites.get(to)
  if (!invite || invite.to !== me || invite.room !== room || invite.emote !== emote || now - invite.at > INVITE_MS) {
    return c.json({ message: 'no such invite' }, 404)
  }
  invites.delete(to)
  const delivered = publishEmote(room, { u: to, n: invite.name, e: emote, b: false, k: 'start', t: me, r: randomInt(9) })
  return c.json({ ok: true, delivered })
})

emoteRoutes.get('/stream', (c) => {
  const user = c.get('user')
  const room = (c.req.query('room') ?? '').toLowerCase()
  if (!ROOM_RE.test(room)) return c.json({ message: 'invalid room' }, 400)

  // nginx buffers proxied responses by default: without this, emotes sit in its buffer and never arrive.
  c.header('X-Accel-Buffering', 'no')
  return streamSSE(c, async (stream) => {
    const queue: EmoteEvent[] = []
    let wake: (() => void) | null = null
    const unsubscribe = subscribe(room, {
      userId: user.id,
      uuid: user.mc_uuid ? normUuid(user.mc_uuid) : '',
      send: (event) => {
        queue.push(event)
        wake?.()
      },
    })
    if (!unsubscribe) {
      await stream.writeSSE({ event: 'error', data: 'room full' })
      return
    }
    let open = true
    stream.onAbort(() => {
      open = false
      wake?.()
    })
    try {
      await stream.writeSSE({ event: 'ready', data: room })
      while (open) {
        while (queue.length > 0) await stream.writeSSE({ data: JSON.stringify(queue.shift()) })
        await new Promise<void>((resolve) => {
          const timer = setTimeout(resolve, KEEPALIVE_MS)
          wake = () => { clearTimeout(timer); resolve() }
        })
        wake = null
        if (open && queue.length === 0) await stream.write(': keepalive\n\n')
      }
    } finally {
      unsubscribe()
    }
  })
})
