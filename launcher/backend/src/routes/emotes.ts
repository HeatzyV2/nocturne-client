// Emote sync for the Nocturne mod: a player plays an emote, everyone on the same Minecraft server sees it.
//
// A "room" is a hash of the server address computed by the mod (never the address itself). Rooms live in
// memory only: an emote is a moment, not something to store. The player's identity comes from their game
// token (POST /api/auth/minecraft), so nobody can play an emote under someone else's name.
import { Hono } from 'hono'
import { streamSSE } from 'hono/streaming'
import { requireAuth, type AuthVariables } from '../auth.js'

export type EmoteEvent = { u: string, n: string, e: string, b: boolean }
type Listener = (event: EmoteEvent) => void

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

/** Sends an event to everyone in the room. Returns how many listeners got it (tests, stats). */
export function publishEmote(room: string, event: EmoteEvent): number {
  const set = rooms.get(room)
  if (!set) return 0
  for (const l of set) {
    try { l(event) } catch { /* a dead stream is cleaned up by its own abort handler */ }
  }
  return set.size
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

  const now = Date.now()
  if (now - (lastPlay.get(user.id) ?? 0) < MIN_INTERVAL_MS) return c.json({ message: 'too fast' }, 429)
  lastPlay.set(user.id, now)
  if (lastPlay.size > 50_000) lastPlay.clear()

  const delivered = publishEmote(room, {
    u: user.mc_uuid,
    n: user.mc_username ?? '',
    e: emote,
    b: body?.flag === true,
  })
  return c.json({ ok: true, delivered })
})

emoteRoutes.get('/stream', (c) => {
  const room = (c.req.query('room') ?? '').toLowerCase()
  if (!ROOM_RE.test(room)) return c.json({ message: 'invalid room' }, 400)

  // nginx buffers proxied responses by default: without this, emotes sit in its buffer and never arrive.
  c.header('X-Accel-Buffering', 'no')
  return streamSSE(c, async (stream) => {
    const queue: EmoteEvent[] = []
    let wake: (() => void) | null = null
    const unsubscribe = subscribe(room, (event) => {
      queue.push(event)
      wake?.()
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
