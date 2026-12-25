// Blocked players. A block is stored by Minecraft UUID, so it also covers players without a Nocturne account.
import { db } from './db.js'
import { normUuid } from './minecraft.js'

export const MAX_BLOCKS = 500

/** Accounts that blocked this Minecraft player: they get no emote, invite or message from them. */
export function blockersOf(mcUuid: string): Set<string> {
  const rows = db.prepare('SELECT user_id FROM user_blocks WHERE mc_uuid = ?').all(normUuid(mcUuid)) as { user_id: string }[]
  return new Set(rows.map(r => r.user_id))
}

/** Whether one of the two accounts blocked the other. */
export function blockedBetween(a: string, b: string): boolean {
  return !!db.prepare(`
    SELECT 1 FROM user_blocks JOIN users ON lower(replace(users.mc_uuid, '-', '')) = user_blocks.mc_uuid
    WHERE (user_blocks.user_id = ? AND users.id = ?) OR (user_blocks.user_id = ? AND users.id = ?) LIMIT 1
  `).get(a, b, b, a)
}
