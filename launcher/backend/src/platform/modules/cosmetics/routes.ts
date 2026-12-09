// Cosmetics catalogue: the cape creator of the admin panel. Capes are PNG textures in the Minecraft cape
// layout (2:1). A taller image is an animated cape: frames of the same size stacked top to bottom.
import { existsSync, mkdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { resolve } from 'node:path'
import type { Hono } from 'hono'
import { z } from 'zod'
import { findUserByUsername } from '../../../auth.js'
import { db } from '../../../db.js'
import { env } from '../../../env.js'
import { findUserByMinecraftName } from '../../../minecraft.js'
import { audit } from '../../core/audit.js'
import { AppError, badRequest, conflict, notFound } from '../../core/errors.js'
import { created, defineRoute, ok, type PEnv } from '../../core/http.js'

type CosmeticRow = {
  id: string
  type: string
  name: string
  price: number
  frames: number
  fps: number
  frame_w: number
  frame_h: number
  texture_path: string | null
  created_at: string
}

const MAX_BYTES = 4 * 1024 * 1024
const WIDTHS = [64, 128, 256, 512, 1024]
const MAX_FRAMES = 64

function describe(r: CosmeticRow) {
  const owners = (db.prepare('SELECT COUNT(*) AS n FROM user_cosmetics WHERE cosmetic_id = ?').get(r.id) as { n: number }).n
  const wearing = (db.prepare('SELECT COUNT(*) AS n FROM users WHERE equipped_cape = ?').get(r.id) as { n: number }).n
  return {
    id: r.id,
    type: r.type,
    name: r.name,
    price: r.price,
    frames: r.frames,
    fps: r.fps,
    frameW: r.frame_w,
    frameH: r.frame_h,
    textureUrl: `/api/v1/cosmetics/${encodeURIComponent(r.id)}/texture`,
    owners,
    wearing,
    createdAt: r.created_at,
  }
}

/** Width and height of a PNG, read from its IHDR chunk; null when the bytes are not a PNG. */
export function pngSize(buf: Buffer): { width: number, height: number } | null {
  const sig = [0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]
  if (buf.length < 24 || sig.some((b, i) => buf[i] !== b) || buf.toString('ascii', 12, 16) !== 'IHDR') return null
  return { width: buf.readUInt32BE(16), height: buf.readUInt32BE(20) }
}

/** Frame layout of a cape texture: 2:1 frames as wide as the image, stacked vertically. */
export function capeLayout(width: number, height: number): { frames: number, frameW: number, frameH: number } {
  if (!WIDTHS.includes(width)) throw badRequest(`Cape width must be ${WIDTHS.join(', ')} pixels (got ${width})`)
  const frameH = width / 2
  if (height % frameH !== 0) throw badRequest(`Cape height must be a multiple of ${frameH} pixels (got ${height}): one ${width}×${frameH} frame, or several stacked`)
  const frames = height / frameH
  if (frames > MAX_FRAMES) throw badRequest(`At most ${MAX_FRAMES} frames (got ${frames})`)
  return { frames, frameW: width, frameH }
}

/** A free id from the name: lower case, a-z 0-9 _ -, numbered when taken. */
function idFrom(name: string): string {
  const base = name.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[^a-z0-9]+/g, '_').replace(/^_+|_+$/g, '').slice(0, 40) || 'cape'
  let id = base.length >= 2 ? base : `cape_${base}`
  for (let i = 2; db.prepare('SELECT 1 FROM cosmetics WHERE id = ?').get(id); i++) id = `${base}_${i}`
  return id
}

const intField = (v: unknown, def: number, min: number, max: number) => {
  const n = typeof v === 'string' && v.trim() !== '' ? Number(v) : def
  if (!Number.isInteger(n) || n < min || n > max) throw badRequest(`Value must be a whole number between ${min} and ${max}`)
  return n
}

export function registerCosmetics(app: Hono<PEnv>) {
  defineRoute(app, { method: 'get', path: '/cosmetics', tag: 'Cosmetics', auth: 'cosmetics.read', summary: 'List the cosmetics (capes and pets)' }, () => {
    const rows = db.prepare('SELECT * FROM cosmetics ORDER BY type, created_at DESC').all() as CosmeticRow[]
    return ok(rows.map(describe))
  })

  // The game's texture route needs a player session; the panel reads textures here.
  defineRoute(app, { method: 'get', path: '/cosmetics/:id/texture', tag: 'Cosmetics', auth: 'cosmetics.read', summary: 'The PNG texture of a cosmetic' }, (_c, { params }) => {
    const r = db.prepare('SELECT * FROM cosmetics WHERE id = ?').get(params.id) as CosmeticRow | undefined
    if (!r?.texture_path || !existsSync(r.texture_path)) throw notFound('Texture')
    return new Response(readFileSync(r.texture_path), { headers: { 'Content-Type': 'image/png', 'Cache-Control': 'private, no-cache', 'X-Content-Type-Options': 'nosniff' } })
  })

  // Multipart: "file" (PNG), "name", optional "fps" (animated capes) and "price" (coins; 0, the default, makes the
  // cape free for every Nocturne player: the Wardrobe lists it and anyone can wear it).
  defineRoute(app, { method: 'post', path: '/cosmetics/capes', tag: 'Cosmetics', auth: 'cosmetics.write', rate: 'upload', summary: 'Create a cape from a PNG texture (multipart/form-data)' }, async (c) => {
    if (Number(c.req.header('content-length') ?? 0) > MAX_BYTES + 8192) throw new AppError(413, 'PAYLOAD_TOO_LARGE', `File too large (max ${MAX_BYTES} bytes)`)
    if (!(c.req.header('content-type') ?? '').toLowerCase().startsWith('multipart/form-data')) throw badRequest('Expected multipart/form-data')
    const form = await c.req.parseBody().catch(() => null)
    const file = form?.file
    if (!(file instanceof File)) throw badRequest('Missing "file" field')
    if (file.size > MAX_BYTES) throw new AppError(413, 'PAYLOAD_TOO_LARGE', `File too large (max ${MAX_BYTES} bytes)`)
    const name = (typeof form?.name === 'string' ? form.name : '').trim().slice(0, 48)
    if (!name) throw badRequest('Give the cape a name')
    const buf = Buffer.from(await file.arrayBuffer())
    const size = pngSize(buf)
    if (!size) throw badRequest('The file must be a PNG image')
    const layout = capeLayout(size.width, size.height)
    const price = intField(form?.price, 0, 0, 1_000_000)
    const fps = intField(form?.fps, 10, 1, 30)

    const id = idFrom(name)
    const dir = resolve(env.dataDir, 'cosmetics')
    mkdirSync(dir, { recursive: true })
    const path = resolve(dir, `${id}.png`)
    writeFileSync(path, buf)
    db.prepare(`
      INSERT INTO cosmetics (id, type, name, price, frames, fps, frame_w, frame_h, texture_path, created_at)
      VALUES (?, 'cape', ?, ?, ?, ?, ?, ?, ?, ?)
    `).run(id, name, price, layout.frames, fps, layout.frameW, layout.frameH, path, new Date().toISOString())
    const row = db.prepare('SELECT * FROM cosmetics WHERE id = ?').get(id) as CosmeticRow
    audit(c, 'cosmetic.created', 'cosmetic', id, { summary: name, after: { price, frames: layout.frames, size: `${size.width}x${size.height}` } })
    return created(describe(row))
  })

  defineRoute(app, {
    method: 'patch', path: '/cosmetics/:id', tag: 'Cosmetics', auth: 'cosmetics.write', summary: 'Rename a cosmetic, change its price or animation speed',
    body: z.object({ name: z.string().trim().min(1).max(48).optional(), price: z.number().int().min(0).max(1_000_000).optional(), fps: z.number().int().min(1).max(30).optional() }),
  }, (c, { params, body }) => {
    const r = db.prepare('SELECT * FROM cosmetics WHERE id = ?').get(params.id) as CosmeticRow | undefined
    if (!r) throw notFound('Cosmetic')
    const next = { name: body.name ?? r.name, price: body.price ?? r.price, fps: body.fps ?? r.fps }
    db.prepare('UPDATE cosmetics SET name = ?, price = ?, fps = ? WHERE id = ?').run(next.name, next.price, next.fps, r.id)
    audit(c, 'cosmetic.updated', 'cosmetic', r.id, { before: { name: r.name, price: r.price, fps: r.fps }, after: next })
    return ok(describe({ ...r, ...next }))
  })

  // Gives a cosmetic to a player: a Nocturne username or a Minecraft name.
  defineRoute(app, {
    method: 'post', path: '/cosmetics/:id/grant', tag: 'Cosmetics', auth: 'cosmetics.write', summary: 'Give a cosmetic to a player',
    body: z.object({ player: z.string().trim().min(1).max(64) }),
  }, (c, { params, body }) => {
    const r = db.prepare('SELECT * FROM cosmetics WHERE id = ?').get(params.id) as CosmeticRow | undefined
    if (!r) throw notFound('Cosmetic')
    const user = findUserByUsername(body.player) ?? findUserByMinecraftName(body.player)
    if (!user) throw notFound(`Nocturne player "${body.player}" (they must have launched Nocturne Client once)`)
    const had = db.prepare('SELECT 1 FROM user_cosmetics WHERE user_id = ? AND cosmetic_id = ?').get(user.id, r.id)
    if (had) throw conflict(`${user.mc_username ?? user.username} already owns ${r.name}`)
    db.prepare('INSERT INTO user_cosmetics (user_id, cosmetic_id, created_at) VALUES (?, ?, ?)').run(user.id, r.id, new Date().toISOString())
    audit(c, 'cosmetic.granted', 'cosmetic', r.id, { summary: `${r.name} → ${user.mc_username ?? user.username}` })
    return ok({ granted: true, player: user.mc_username ?? user.username })
  })

  defineRoute(app, { method: 'delete', path: '/cosmetics/:id', tag: 'Cosmetics', auth: 'cosmetics.write', summary: 'Delete a cosmetic: it is taken off and removed from every player' }, (c, { params }) => {
    const r = db.prepare('SELECT * FROM cosmetics WHERE id = ?').get(params.id) as CosmeticRow | undefined
    if (!r) throw notFound('Cosmetic')
    db.prepare('DELETE FROM user_cosmetics WHERE cosmetic_id = ?').run(r.id)
    db.prepare('UPDATE users SET equipped_cape = NULL WHERE equipped_cape = ?').run(r.id)
    db.prepare('UPDATE users SET equipped_pet = NULL WHERE equipped_pet = ?').run(r.id)
    db.prepare('DELETE FROM cosmetics WHERE id = ?').run(r.id)
    if (r.texture_path) rmSync(r.texture_path, { force: true })
    audit(c, 'cosmetic.deleted', 'cosmetic', r.id, { summary: r.name })
    return ok({ deleted: true })
  })
}
