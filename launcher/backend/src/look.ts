// The "look" of a player: the free cosmetics of the Nocturne mod they wear, so other Nocturne players see them.
// Ids are only checked for shape, not against a list: the mod ignores ids it does not know, and new
// cosmetics need no backend update.

const ID_RE = /^[a-z0-9_]{1,24}$/
const COLOR_RE = /^#[0-9a-f]{6}$/

const IDS = ['wings', 'hat', 'blade', 'pet', 'aura', 'aura_color', 'jump', 'rank', 'cosmos_weapon', 'cosmos_armor', 'stars']
const COLORS = ['wings_color', 'gem', 'halo_color', 'jump_color']
const FLAGS = ['crown', 'halo', 'companion']
const NUMBERS: Record<string, [min: number, max: number]> = { wings_scale: [0.5, 1.5], companion_scale: [0.1, 0.5] }

export type Look = Record<string, string | number | boolean>

/** Keeps the known, well-formed fields only. Null when nothing is left (the player wears nothing). */
export function cleanLook(raw: unknown): Look | null {
  if (!raw || typeof raw !== 'object' || Array.isArray(raw)) return null
  const src = raw as Record<string, unknown>
  const out: Look = {}
  for (const k of IDS) if (typeof src[k] === 'string' && ID_RE.test(src[k])) out[k] = src[k]
  for (const k of COLORS) {
    const color = typeof src[k] === 'string' ? src[k].toLowerCase() : ''
    if (COLOR_RE.test(color)) out[k] = color
  }
  for (const k of FLAGS) if (src[k] === true) out[k] = true
  for (const [k, [min, max]] of Object.entries(NUMBERS)) {
    const n = src[k]
    if (typeof n === 'number' && Number.isFinite(n)) out[k] = Math.min(max, Math.max(min, n))
  }
  return Object.keys(out).length > 0 ? out : null
}
