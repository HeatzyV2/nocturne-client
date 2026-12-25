# Prompt pour l'IA du backend Nocturne

Copie tout ce fichier dans l'IA qui s'occupe du backend (Node/TypeScript, Hono, better-sqlite3, dossier `launcher/backend/`).

---

Tu travailles sur le backend de Nocturne Client (`https://api.nocturneclient.fr`). Le mod a quatre nouveautés qui ont besoin du serveur : cosmétiques vus par les autres joueurs, emotes à deux, blocage de joueurs, et Cosmos (3.1.0). Le code est déjà écrit et testé : le patch complet est à la fin de ce message (chemins relatifs au dossier du backend).

## Ce que tu dois faire

1. Regarde si le patch est déjà appliqué (`src/look.ts` et `src/blocks.ts` existent). Sinon applique-le avec `git apply`. Si la version en ligne a changé depuis, reporte les changements à la main sans rien casser d'autre.
   **S'il est déjà appliqué**, il ne manque que Cosmos, une seule ligne dans `src/look.ts` : ajoute `'cosmos_weapon', 'cosmos_armor', 'stars'` à la fin de la liste `IDS`, et reporte les deux lignes du test `looks` de `test/nocturne.test.ts` données dans le patch. Aucune migration : tout est dans le JSON de `users.look`.
2. Lance `npm install`, `npm run typecheck` puis `npm test`. Tout doit passer. N'affaiblis aucun test pour le faire passer.
3. Avant de déployer, sauvegarde la base SQLite (fichier `.db` avec ses `-wal` et `-shm`, serveur arrêté). La migration est automatique au démarrage et ne fait qu'ajouter : colonne `users.look`, table `user_blocks`.
4. Montre-moi le résultat et demande-moi avant de déployer. N'envoie pas `node_modules/` depuis Windows : sur le serveur, `npm install` recompile les modules natifs et `dist/`.
5. Après le déploiement, vérifie `/health` et `/version`, puis que `GET /api/social/blocks` sans jeton répond 401 et non 404.

Ne change ni les routes existantes ni leurs réponses : d'anciennes versions du mod et du launcher les utilisent encore.

## Contrat attendu par le mod

Toutes les routes demandent le même jeton que les autres routes `/api/*` du mod.

### Cosmétiques
- `POST /api/cosmetics/look` `{ "look": { ... } | null }` → `{ "ok": true }`. 400 si `look` est absent. `null` ou vide efface.
- `POST /api/cosmetics/looks` `{ "uuids": ["..."] }` → `{ "<uuid>": { ... } }`. Un joueur sans rien est absent de la réponse.
- Champs gardés, tout le reste est ignoré :
  - identifiants `^[a-z0-9_]{1,24}$` : `wings, hat, blade, pet, aura, aura_color, jump, rank, cosmos_weapon, cosmos_armor, stars`
  - couleurs `#rrggbb` : `wings_color, gem, halo_color, jump_color`
  - booléens : `crown, halo, companion`
  - nombres : `wings_scale` de 0.5 à 1.5, `companion_scale` de 0.1 à 0.5
- `rank` est choisi par le joueur : ne le présente jamais comme vérifié.
- `cosmos_weapon` et `cosmos_armor` : planète choisie (`galaxy, lava, crystal, obsidian, hologram`, d'autres viendront). `stars` : étoiles allumées de la constellation, en hexadécimal. Elles sont comptées par le jeu du joueur : ne les présente jamais comme vérifiées et ne donne aucune récompense dessus.

### Emotes à deux
- `POST /api/emotes/duo` `{ "room", "emote", "to", "action": "invite" | "accept" }`
- `invite` : seul le joueur visé reçoit `{ u: inviteur, n, e, b: false, k: "invite", t: cible }`. Réponse `{ "ok": true, "delivered": 0 | 1 }`.
- `accept` (`to` = l'inviteur) : il faut une invitation correspondante de moins de 30 s, sinon 404. Toute la room reçoit `{ u: inviteur, n, e, b: false, k: "start", t: accepteur, r: 0..8 }` ; `r` est tiré par le serveur (pierre-feuille-ciseaux).
- Limite de 400 ms partagée avec `/api/emotes/play`, sinon 429.

### Blocage
- `GET /api/social/blocks` → `[{ uuid, name, created_at }]`
- `POST /api/social/blocks` `{ uuid, name }` (500 au maximum)
- `POST /api/social/blocks/:uuid/remove`
- Bloquer supprime l'amitié dans les deux sens et prévient les deux joueurs. Entre deux joueurs bloqués : demandes d'ami et messages en 403, conversations masquées, aucun événement d'emote dans un sens ni dans l'autre.

## Patch

````diff
diff --git a/README.md b/README.md
index ad0d00c..7107394 100644
--- a/README.md
+++ b/README.md
@@ -211,11 +211,17 @@ they launch Nocturne Client (no sign-up needed in game).
 - Game (Bearer game token): `POST /api/users/heartbeat`, `POST /api/users/grades`, `POST /api/cosmetics/{equipped,animated,pets}`
   (`{ uuids }` → `{ uuid: value }`), `GET /api/cosmetics/owned/:uuid`, `POST /api/cosmetics/{buy,equip,equip-pet,cape-animated,mojang-cape}`,
   `GET /api/cosmetics/{texture,pet-model}/:id`
+- Looks (Bearer game token): `POST /api/cosmetics/look` `{ look: object | null }` replaces what the player wears in the mod,
+  `POST /api/cosmetics/looks` `{ uuids }` → `{ uuid: look }`. Fields and limits: `src/look.ts`
+- Emotes (Bearer game token): `POST /api/emotes/play` `{ room, emote, flag }`, `GET /api/emotes/stream?room=` (SSE),
+  `POST /api/emotes/duo` `{ room, emote, to, action: "invite" | "accept" }` (two-player emotes: invite valid 30 s, then the
+  room gets `{ u, n, e, k: "start", t, r }`)
 - Public: `GET /api/cosmetics/catalog`, `GET /api/shop/balance/:uuid`, `GET /api/subscription/status/:uuid`,
   `GET /api/partners/ingame`, `GET /api/servers`, `GET /api/relay`, `GET /api/news`, `GET /api/news/media/:file`
 - `GET|POST /api/curseforge/*` — proxy (501 without key)
 - `POST /api/share/upload-url` → PUT zip → `POST /api/share/:code/complete`
 - Social under `/api/social/*`
+- Blocked players: `GET|POST /api/social/blocks` (`{ uuid, name }`), `POST /api/social/blocks/:uuid/remove`
 
 ## HTTPS: `api.nocturneclient.fr`
 
diff --git a/src/blocks.ts b/src/blocks.ts
new file mode 100644
index 0000000..a867248
--- /dev/null
+++ b/src/blocks.ts
@@ -0,0 +1,19 @@
+// Blocked players. A block is stored by Minecraft UUID, so it also covers players without a Nocturne account.
+import { db } from './db.js'
+import { normUuid } from './minecraft.js'
+
+export const MAX_BLOCKS = 500
+
+/** Accounts that blocked this Minecraft player: they get no emote, invite or message from them. */
+export function blockersOf(mcUuid: string): Set<string> {
+  const rows = db.prepare('SELECT user_id FROM user_blocks WHERE mc_uuid = ?').all(normUuid(mcUuid)) as { user_id: string }[]
+  return new Set(rows.map(r => r.user_id))
+}
+
+/** Whether one of the two accounts blocked the other. */
+export function blockedBetween(a: string, b: string): boolean {
+  return !!db.prepare(`
+    SELECT 1 FROM user_blocks JOIN users ON lower(replace(users.mc_uuid, '-', '')) = user_blocks.mc_uuid
+    WHERE (user_blocks.user_id = ? AND users.id = ?) OR (user_blocks.user_id = ? AND users.id = ?) LIMIT 1
+  `).get(a, b, b, a)
+}
diff --git a/src/db.ts b/src/db.ts
index 63e505d..47acfd9 100644
--- a/src/db.ts
+++ b/src/db.ts
@@ -98,6 +98,8 @@ addColumn('users', 'equipped_cape', 'TEXT')
 addColumn('users', 'equipped_pet', 'TEXT')
 addColumn('users', 'cape_animated', 'INTEGER NOT NULL DEFAULT 1')
 addColumn('users', 'mojang_cape_url', 'TEXT')
+// JSON of the cosmetics the player wears in the mod (see src/look.ts), shown to other Nocturne players.
+addColumn('users', 'look', 'TEXT')
 // 1 once Mojang confirmed the account owns mc_uuid (game sign-in, or a launcher link with proof).
 addColumn('users', 'mc_verified', 'INTEGER NOT NULL DEFAULT 0')
 
@@ -127,6 +129,17 @@ CREATE TABLE IF NOT EXISTS user_cosmetics (
 );
 
 CREATE INDEX IF NOT EXISTS idx_users_mc_uuid ON users(mc_uuid);
+
+-- Players blocked by a user, by Minecraft UUID (undashed, lower case): they need no Nocturne account.
+CREATE TABLE IF NOT EXISTS user_blocks (
+  user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
+  mc_uuid TEXT NOT NULL,
+  name TEXT NOT NULL,
+  created_at TEXT NOT NULL,
+  PRIMARY KEY (user_id, mc_uuid)
+);
+
+CREATE INDEX IF NOT EXISTS idx_user_blocks_uuid ON user_blocks(mc_uuid);
 `)
 
 export type UserRow = {
@@ -145,6 +158,7 @@ export type UserRow = {
   equipped_pet?: string | null
   cape_animated?: number
   mojang_cape_url?: string | null
+  look?: string | null
   mc_verified?: number
   disabled_at?: string | null
 }
diff --git a/src/look.ts b/src/look.ts
new file mode 100644
index 0000000..135f99f
--- /dev/null
+++ b/src/look.ts
@@ -0,0 +1,31 @@
+// The "look" of a player: the free cosmetics of the Nocturne mod they wear, so other Nocturne players see them.
+// Ids are only checked for shape, not against a list: the mod ignores ids it does not know, and new
+// cosmetics need no backend update.
+
+const ID_RE = /^[a-z0-9_]{1,24}$/
+const COLOR_RE = /^#[0-9a-f]{6}$/
+
+const IDS = ['wings', 'hat', 'blade', 'pet', 'aura', 'aura_color', 'jump', 'rank', 'cosmos_weapon', 'cosmos_armor', 'stars']
+const COLORS = ['wings_color', 'gem', 'halo_color', 'jump_color']
+const FLAGS = ['crown', 'halo', 'companion']
+const NUMBERS: Record<string, [min: number, max: number]> = { wings_scale: [0.5, 1.5], companion_scale: [0.1, 0.5] }
+
+export type Look = Record<string, string | number | boolean>
+
+/** Keeps the known, well-formed fields only. Null when nothing is left (the player wears nothing). */
+export function cleanLook(raw: unknown): Look | null {
+  if (!raw || typeof raw !== 'object' || Array.isArray(raw)) return null
+  const src = raw as Record<string, unknown>
+  const out: Look = {}
+  for (const k of IDS) if (typeof src[k] === 'string' && ID_RE.test(src[k])) out[k] = src[k]
+  for (const k of COLORS) {
+    const color = typeof src[k] === 'string' ? src[k].toLowerCase() : ''
+    if (COLOR_RE.test(color)) out[k] = color
+  }
+  for (const k of FLAGS) if (src[k] === true) out[k] = true
+  for (const [k, [min, max]] of Object.entries(NUMBERS)) {
+    const n = src[k]
+    if (typeof n === 'number' && Number.isFinite(n)) out[k] = Math.min(max, Math.max(min, n))
+  }
+  return Object.keys(out).length > 0 ? out : null
+}
diff --git a/src/minecraft.ts b/src/minecraft.ts
index fa7d18d..5ee1900 100644
--- a/src/minecraft.ts
+++ b/src/minecraft.ts
@@ -91,10 +91,13 @@ export function absorbShadowAccounts(userId: string, uuid: string) {
         swift_plus_until = COALESCE(swift_plus_until, ?),
         equipped_cape = COALESCE(equipped_cape, ?),
         equipped_pet = COALESCE(equipped_pet, ?),
-        mojang_cape_url = COALESCE(mojang_cape_url, ?)
+        mojang_cape_url = COALESCE(mojang_cape_url, ?),
+        look = COALESCE(look, ?)
       WHERE id = ?
     `).run(shadow.coins ?? 0, shadow.grade ?? null, shadow.swift_plus_until ?? null, shadow.equipped_cape ?? null,
-      shadow.equipped_pet ?? null, shadow.mojang_cape_url ?? null, userId)
+      shadow.equipped_pet ?? null, shadow.mojang_cape_url ?? null, shadow.look ?? null, userId)
+    db.prepare('INSERT OR IGNORE INTO user_blocks (user_id, mc_uuid, name, created_at) SELECT ?, mc_uuid, name, created_at FROM user_blocks WHERE user_id = ?')
+      .run(userId, shadow.id)
     db.prepare('UPDATE friends SET user_id = ? WHERE user_id = ? AND (peer_id IS NULL OR peer_id <> ?)').run(userId, shadow.id, userId)
     db.prepare('UPDATE friends SET peer_id = ? WHERE peer_id = ? AND user_id <> ?').run(userId, shadow.id, userId)
     mergeConversations(userId, shadow.id)
diff --git a/src/routes/emotes.ts b/src/routes/emotes.ts
index aa19dd9..b70b0ec 100644
--- a/src/routes/emotes.ts
+++ b/src/routes/emotes.ts
@@ -3,12 +3,19 @@
 // A "room" is a hash of the server address computed by the mod (never the address itself). Rooms live in
 // memory only: an emote is a moment, not something to store. The player's identity comes from their game
 // token (POST /api/auth/minecraft), so nobody can play an emote under someone else's name.
+//
+// Two-player emotes: the first player invites, the second one accepts, then the room gets one "start" event
+// naming both. A player is never animated without having accepted.
+import { randomInt } from 'node:crypto'
 import { Hono } from 'hono'
 import { streamSSE } from 'hono/streaming'
 import { requireAuth, type AuthVariables } from '../auth.js'
+import { blockersOf } from '../blocks.js'
+import { normUuid } from '../minecraft.js'
 
-export type EmoteEvent = { u: string, n: string, e: string, b: boolean }
-type Listener = (event: EmoteEvent) => void
+/** `k`, `t` and `r` only exist for two-player emotes: event kind, other player, and a shared random number (0-8). */
+export type EmoteEvent = { u: string, n: string, e: string, b: boolean, k?: 'invite' | 'start', t?: string, r?: number }
+type Listener = { userId: string, uuid: string, send: (event: EmoteEvent) => void }
 
 const ROOM_RE = /^[0-9a-f]{8,64}$/
 const EMOTE_RE = /^[a-z0-9_]{1,32}$/
@@ -23,6 +30,11 @@ const MAX_ROOMS = 5_000
 const rooms = new Map<string, Set<Listener>>()
 const lastPlay = new Map<string, number>()
 
+const INVITE_MS = 30_000
+const MAX_INVITES = 20_000
+/** Last invite of each player (key: inviter uuid): a new one replaces it. */
+const invites = new Map<string, { room: string, emote: string, to: string, name: string, at: number }>()
+
 function subscribe(room: string, listener: Listener): (() => void) | null {
   let set = rooms.get(room)
   if (!set) {
@@ -38,14 +50,31 @@ function subscribe(room: string, listener: Listener): (() => void) | null {
   }
 }
 
-/** Sends an event to everyone in the room. Returns how many listeners got it (tests, stats). */
-export function publishEmote(room: string, event: EmoteEvent): number {
+/**
+ * Sends an event to the room, or only to the player `only`. Players who blocked the sender (or the partner)
+ * never get it. Returns how many listeners got it (tests, stats).
+ */
+export function publishEmote(room: string, event: EmoteEvent, only?: string): number {
   const set = rooms.get(room)
   if (!set) return 0
+  const deaf = blockersOf(event.u)
+  if (event.k === 'start' && event.t) for (const id of blockersOf(event.t)) deaf.add(id)
+  let sent = 0
   for (const l of set) {
-    try { l(event) } catch { /* a dead stream is cleaned up by its own abort handler */ }
+    if (deaf.has(l.userId) || (only && l.uuid !== only)) continue
+    sent++
+    try { l.send(event) } catch { /* a dead stream is cleaned up by its own abort handler */ }
   }
-  return set.size
+  return sent
+}
+
+/** True when this player acted less than MIN_INTERVAL_MS ago; else remembers this action. */
+function tooFast(userId: string): boolean {
+  const now = Date.now()
+  if (now - (lastPlay.get(userId) ?? 0) < MIN_INTERVAL_MS) return true
+  if (lastPlay.size > 50_000) lastPlay.clear()
+  lastPlay.set(userId, now)
+  return false
 }
 
 export function emoteRoomCount(): number {
@@ -64,10 +93,7 @@ emoteRoutes.post('/play', async (c) => {
   const emote = typeof body?.emote === 'string' ? body.emote.toLowerCase() : ''
   if (!ROOM_RE.test(room) || !EMOTE_RE.test(emote)) return c.json({ message: 'invalid room or emote' }, 400)
 
-  const now = Date.now()
-  if (now - (lastPlay.get(user.id) ?? 0) < MIN_INTERVAL_MS) return c.json({ message: 'too fast' }, 429)
-  lastPlay.set(user.id, now)
-  if (lastPlay.size > 50_000) lastPlay.clear()
+  if (tooFast(user.id)) return c.json({ message: 'too fast' }, 429)
 
   const delivered = publishEmote(room, {
     u: user.mc_uuid,
@@ -78,7 +104,44 @@ emoteRoutes.post('/play', async (c) => {
   return c.json({ ok: true, delivered })
 })
 
+emoteRoutes.post('/duo', async (c) => {
+  const user = c.get('user')
+  if (!user.mc_uuid) return c.json({ message: 'no Minecraft account on this session' }, 403)
+  const body = await c.req.json().catch(() => null) as { room?: unknown, emote?: unknown, to?: unknown, action?: unknown } | null
+  const room = typeof body?.room === 'string' ? body.room.toLowerCase() : ''
+  const emote = typeof body?.emote === 'string' ? body.emote.toLowerCase() : ''
+  const to = typeof body?.to === 'string' ? normUuid(body.to) : ''
+  const me = normUuid(user.mc_uuid)
+  if (!ROOM_RE.test(room) || !EMOTE_RE.test(emote) || !/^[0-9a-f]{32}$/.test(to) || to === me) {
+    return c.json({ message: 'invalid room, emote or player' }, 400)
+  }
+  if (body?.action !== 'invite' && body?.action !== 'accept') return c.json({ message: 'action must be invite or accept' }, 400)
+  if (tooFast(user.id)) return c.json({ message: 'too fast' }, 429)
+
+  const now = Date.now()
+  if (body.action === 'invite') {
+    if (invites.size >= MAX_INVITES) {
+      for (const [k, i] of invites) if (now - i.at > INVITE_MS) invites.delete(k)
+      if (invites.size >= MAX_INVITES) return c.json({ message: 'busy' }, 503)
+    }
+    const name = user.mc_username ?? ''
+    invites.set(me, { room, emote, to, name, at: now })
+    const delivered = publishEmote(room, { u: user.mc_uuid, n: name, e: emote, b: false, k: 'invite', t: to }, to)
+    return c.json({ ok: true, delivered: delivered > 0 ? 1 : 0 })
+  }
+
+  // Accept: `to` is the player who invited.
+  const invite = invites.get(to)
+  if (!invite || invite.to !== me || invite.room !== room || invite.emote !== emote || now - invite.at > INVITE_MS) {
+    return c.json({ message: 'no such invite' }, 404)
+  }
+  invites.delete(to)
+  const delivered = publishEmote(room, { u: to, n: invite.name, e: emote, b: false, k: 'start', t: me, r: randomInt(9) })
+  return c.json({ ok: true, delivered })
+})
+
 emoteRoutes.get('/stream', (c) => {
+  const user = c.get('user')
   const room = (c.req.query('room') ?? '').toLowerCase()
   if (!ROOM_RE.test(room)) return c.json({ message: 'invalid room' }, 400)
 
@@ -87,9 +150,13 @@ emoteRoutes.get('/stream', (c) => {
   return streamSSE(c, async (stream) => {
     const queue: EmoteEvent[] = []
     let wake: (() => void) | null = null
-    const unsubscribe = subscribe(room, (event) => {
-      queue.push(event)
-      wake?.()
+    const unsubscribe = subscribe(room, {
+      userId: user.id,
+      uuid: user.mc_uuid ? normUuid(user.mc_uuid) : '',
+      send: (event) => {
+        queue.push(event)
+        wake?.()
+      },
     })
     if (!unsubscribe) {
       await stream.writeSSE({ event: 'error', data: 'room full' })
diff --git a/src/routes/game.ts b/src/routes/game.ts
index 30cdd72..9679bac 100644
--- a/src/routes/game.ts
+++ b/src/routes/game.ts
@@ -6,6 +6,7 @@ import { Hono } from 'hono'
 import { requireAuth, findUserById, type AuthVariables } from '../auth.js'
 import { db, type UserRow } from '../db.js'
 import { env } from '../env.js'
+import { cleanLook } from '../look.js'
 import { findUserByMinecraft, normUuid } from '../minecraft.js'
 import { relayInfo } from '../relay.js'
 
@@ -183,6 +184,24 @@ gameRoutes.post('/cosmetics/pets', async (c) => {
   return c.json(out)
 })
 
+/** What the player wears (wings, hat, blade, pet, aura, rank...): the body replaces the whole look. */
+gameRoutes.post('/cosmetics/look', async (c) => {
+  const body = await c.req.json().catch(() => null) as { look?: unknown } | null
+  if (!body || body.look === undefined) return c.json({ message: 'look required' }, 400)
+  const look = cleanLook(body.look)
+  db.prepare('UPDATE users SET look = ? WHERE id = ?').run(look ? JSON.stringify(look) : null, c.get('user').id)
+  return c.json({ ok: true })
+})
+
+/** Looks of these players; those who wear nothing are absent. */
+gameRoutes.post('/cosmetics/looks', async (c) => {
+  const out: Record<string, unknown> = {}
+  for (const [uuid, row] of usersFor(await uuidsFrom(c.req))) {
+    if (row.look) out[uuid] = JSON.parse(row.look)
+  }
+  return c.json(out)
+})
+
 gameRoutes.get('/cosmetics/owned/:uuid', (c) => {
   const row = me(c)
   if (!row) return c.json({ message: 'user not found' }, 401)
diff --git a/src/routes/social.ts b/src/routes/social.ts
index dd2852a..527e404 100644
--- a/src/routes/social.ts
+++ b/src/routes/social.ts
@@ -8,7 +8,8 @@ import { customAlphabet, nanoid } from 'nanoid'
 import { requireAuth, findUserByUsername, findUserById, type AuthVariables } from '../auth.js'
 import { db } from '../db.js'
 import { env } from '../env.js'
-import { findUserByMinecraftName } from '../minecraft.js'
+import { MAX_BLOCKS, blockedBetween } from '../blocks.js'
+import { findUserByMinecraft, findUserByMinecraftName, normUuid } from '../minecraft.js'
 import { ONLINE_WINDOW_MS } from './game.js'
 
 const tokenId = customAlphabet('abcdefghijklmnopqrstuvwxyz0123456789', 24)
@@ -234,6 +235,7 @@ socialRoutes.post('/friends/request', async (c) => {
   if (peer && peer.id === user.id) {
     return c.json({ message: 'cannot add yourself' }, 400)
   }
+  if (peer && blockedBetween(user.id, peer.id)) return c.json({ message: 'this player is blocked' }, 403)
 
   const existing = db.prepare(
     'SELECT * FROM friends WHERE user_id = ? AND (username = ? COLLATE NOCASE OR (peer_id IS NOT NULL AND peer_id = ?))',
@@ -296,6 +298,41 @@ socialRoutes.post('/friends/:id/remove', (c) => {
   return c.json({ ok: true })
 })
 
+// Blocked players: no friendship, message, emote or invite between the two. Keyed by Minecraft UUID.
+
+socialRoutes.get('/blocks', (c) => {
+  const rows = db.prepare('SELECT mc_uuid, name, created_at FROM user_blocks WHERE user_id = ? ORDER BY name COLLATE NOCASE')
+    .all(c.get('user').id) as { mc_uuid: string, name: string, created_at: string }[]
+  return c.json(rows.map(r => ({ uuid: r.mc_uuid, name: r.name, created_at: r.created_at })))
+})
+
+socialRoutes.post('/blocks', async (c) => {
+  const user = c.get('user')
+  const body = await c.req.json().catch(() => null) as { uuid?: unknown, name?: unknown } | null
+  const uuid = typeof body?.uuid === 'string' ? normUuid(body.uuid) : ''
+  const name = typeof body?.name === 'string' ? body.name.trim().slice(0, 32) : ''
+  if (!/^[0-9a-f]{32}$/.test(uuid)) return c.json({ message: 'invalid uuid' }, 400)
+  if (user.mc_uuid && normUuid(user.mc_uuid) === uuid) return c.json({ message: 'cannot block yourself' }, 400)
+  const { n } = db.prepare('SELECT COUNT(*) AS n FROM user_blocks WHERE user_id = ?').get(user.id) as { n: number }
+  if (n >= MAX_BLOCKS) return c.json({ message: 'too many blocked players' }, 400)
+
+  const peer = findUserByMinecraft(uuid)
+  db.transaction(() => {
+    db.prepare('INSERT OR REPLACE INTO user_blocks (user_id, mc_uuid, name, created_at) VALUES (?, ?, ?, ?)')
+      .run(user.id, uuid, name || uuid, new Date().toISOString())
+    db.prepare("DELETE FROM friends WHERE user_id = ? AND (peer_id = ? OR lower(replace(uuid, '-', '')) = ?)").run(user.id, peer?.id ?? '', uuid)
+    if (peer) db.prepare('DELETE FROM friends WHERE user_id = ? AND peer_id = ?').run(peer.id, user.id)
+  })()
+  publishSocial(user.id, { type: 'friends' })
+  if (peer) publishSocial(peer.id, { type: 'friends' })
+  return c.json({ ok: true })
+})
+
+socialRoutes.post('/blocks/:uuid/remove', (c) => {
+  db.prepare('DELETE FROM user_blocks WHERE user_id = ? AND mc_uuid = ?').run(c.get('user').id, normUuid(c.req.param('uuid')))
+  return c.json({ ok: true })
+})
+
 function ensureConversation(a: string, b: string): ConvRow {
   const [user_a, user_b] = orderedPair(a, b)
   const existing = db.prepare('SELECT * FROM conversations WHERE user_a = ? AND user_b = ?').get(user_a, user_b) as ConvRow | undefined
@@ -379,7 +416,7 @@ socialRoutes.get('/conversations', (c) => {
     WHERE user_a = ? OR user_b = ?
     ORDER BY updated_at DESC
   `).all(user.id, user.id) as ConvRow[]
-  return c.json(rows.map(r => conversationView(r, user.id)))
+  return c.json(rows.filter(r => !blockedBetween(user.id, otherUser(r, user.id))).map(r => conversationView(r, user.id)))
 })
 
 socialRoutes.post('/conversations', async (c) => {
@@ -460,6 +497,7 @@ socialRoutes.post('/conversations/:id/messages', async (c) => {
   if (!conv || (conv.user_a !== user.id && conv.user_b !== user.id)) {
     return c.json({ message: 'conversation not found' }, 404)
   }
+  if (blockedBetween(user.id, otherUser(conv, user.id))) return c.json({ message: 'this player is blocked' }, 403)
   if (media_id) {
     const media = db.prepare('SELECT * FROM media WHERE id = ? AND owner_id = ?').get(media_id, user.id) as { status: string } | undefined
     if (!media || media.status !== 'ready') {
diff --git a/test/nocturne.test.ts b/test/nocturne.test.ts
index 2094264..d37a0a0 100644
--- a/test/nocturne.test.ts
+++ b/test/nocturne.test.ts
@@ -127,3 +127,122 @@ test('chat: messages sent in game survive the merge into the launcher account',
   const row = db.prepare('SELECT user_a, user_b FROM conversations WHERE id = ?').get(conv.body.id) as { user_a: string, user_b: string }
   assert.deepEqual([row.user_a, row.user_b].sort(), [owner.id, friend.id].sort())
 })
+
+/** Reads a server-sent event stream until some text shows up; returns everything read so far. */
+async function openStream(path: string, token: string) {
+  const res = await app.request(path, { headers: { authorization: `Bearer ${token}` } })
+  assert.equal(res.status, 200)
+  const reader = res.body!.getReader()
+  const decoder = new TextDecoder()
+  let text = ''
+  const until = async (needle: string) => {
+    while (!text.includes(needle)) {
+      const { value, done } = await reader.read()
+      if (done) break
+      text += decoder.decode(value)
+    }
+    return text
+  }
+  await until('event: ready')
+  return { until, close: () => reader.cancel() }
+}
+
+const pause = () => new Promise(r => setTimeout(r, 410))
+
+test('looks: cleaned on the way in, given back by uuid, kept by the account merge', async () => {
+  const a = await staff([], 'correct-horse-battery-la')
+  const uuid = '99999999999999999999999999999991'
+  const token = await gameToken(a.id, a.username, uuid, 'Looker')
+  const look = {
+    wings: 'angel', wings_color: '#FF00AA', wings_scale: 99, hat: '../../x', blade: 'kuro', pet: 'fox',
+    crown: true, halo: 'yes', script: '<b>', rank: 'ht1', cosmos_weapon: 'lava', stars: '1f3',
+  }
+  assert.equal((await call('POST', '/api/cosmetics/look', { body: { look } })).status, 401)
+  assert.equal((await call('POST', '/api/cosmetics/look', { token, body: {} })).status, 400)
+  assert.equal((await call('POST', '/api/cosmetics/look', { token, body: { look } })).status, 200)
+  const res = await call('POST', '/api/cosmetics/looks', { token, body: { uuids: [uuid, '99999999999999999999999999999992'] } })
+  assert.deepEqual(res.body, {
+    [uuid]: { wings: 'angel', blade: 'kuro', pet: 'fox', rank: 'ht1', cosmos_weapon: 'lava', stars: '1f3', wings_color: '#ff00aa', crown: true, wings_scale: 1.5 },
+  })
+  assert.equal((await call('POST', '/api/cosmetics/look', { token, body: { look: null } })).status, 200)
+  assert.deepEqual((await call('POST', '/api/cosmetics/looks', { token, body: { uuids: [uuid] } })).body, {})
+
+  const { findOrCreateMinecraftUser, absorbShadowAccounts } = await import('../src/minecraft.js')
+  const shadowUuid = '99999999999999999999999999999993'
+  const shadow = findOrCreateMinecraftUser(shadowUuid, 'LookShadow')
+  const ts = await signToken({ id: shadow.id, username: shadow.username, mc_uuid: shadow.mc_uuid, mc_username: shadow.mc_username })
+  await call('POST', '/api/cosmetics/look', { token: ts, body: { look: { hat: 'crown' } } })
+  await call('POST', '/api/social/blocks', { token: ts, body: { uuid, name: 'Looker' } })
+  const owner = await staff([], 'correct-horse-battery-lo')
+  absorbShadowAccounts(owner.id, shadowUuid)
+  assert.equal((db.prepare('SELECT look FROM users WHERE id = ?').get(owner.id) as { look: string }).look, '{"hat":"crown"}')
+  const to = await signToken({ id: owner.id, username: owner.username, mc_uuid: null, mc_username: null })
+  assert.deepEqual((await call('GET', '/api/social/blocks', { token: to })).body.map((b: { uuid: string }) => b.uuid), [uuid])
+})
+
+test('two-player emotes: start only after the invited player accepts, nothing from blocked players', async () => {
+  const a = await staff([], 'correct-horse-battery-da')
+  const b = await staff([], 'correct-horse-battery-db')
+  const w = await staff([], 'correct-horse-battery-dw')
+  const ua = 'a0000000000000000000000000000001'
+  const ub = 'a0000000000000000000000000000002'
+  const ta = await gameToken(a.id, a.username, ua, 'DuoA')
+  const tb = await gameToken(b.id, b.username, ub, 'DuoB')
+  const tw = await gameToken(w.id, w.username, 'a0000000000000000000000000000003', 'Watcher')
+  const room = 'd0d0d0d0d0d0d0d0'
+  const duo = (token: string, action: string, to: string, emote = 'high_five') =>
+    call('POST', '/api/emotes/duo', { token, body: { room, emote, to, action } })
+
+  const sb = await openStream(`/api/emotes/stream?room=${room}`, tb)
+  const sw = await openStream(`/api/emotes/stream?room=${room}`, tw)
+
+  assert.equal((await duo(tb, 'accept', ua)).status, 404, 'nothing to accept yet')
+  assert.equal((await duo(ta, 'invite', ua)).status, 400, 'not with oneself')
+  const invited = await duo(ta, 'invite', ub.replace(/^(.{8})(.{4})(.{4})(.{4})/, '$1-$2-$3-$4-'))
+  assert.deepEqual([invited.status, invited.body.delivered], [200, 1], 'only the invited player is told')
+  await sb.until('"k":"invite"')
+  assert.equal((await duo(tw, 'accept', ua)).status, 404, 'someone else cannot accept')
+  await pause()
+  assert.equal((await duo(tb, 'accept', ua, 'hug')).status, 404, 'nor another emote')
+  await pause()
+  assert.equal((await duo(tb, 'accept', ua)).status, 200)
+  const seen = await sw.until('"k":"start"')
+  assert.doesNotMatch(seen, /invite/)
+  const start = JSON.parse(seen.split('\n').find(l => l.startsWith('data: {'))!.slice(6))
+  assert.deepEqual([start.u, start.t, start.e, start.n], [ua, ub, 'high_five', 'DuoA'])
+  assert.ok(Number.isInteger(start.r) && start.r >= 0 && start.r <= 8)
+  await pause()
+  assert.equal((await duo(tb, 'accept', ua)).status, 404, 'an invite works once')
+
+  await call('POST', '/api/social/blocks', { token: tb, body: { uuid: ua, name: 'DuoA' } })
+  assert.equal((await duo(ta, 'invite', ub)).body.delivered, 0)
+  await pause()
+  const played = await call('POST', '/api/emotes/play', { token: ta, body: { room, emote: 'wave' } })
+  assert.equal(played.body.delivered, 1, 'the watcher only')
+  await sb.close()
+  await sw.close()
+})
+
+test('blocks: end the friendship and stop requests and messages, until removed', async () => {
+  const a = await staff([], 'correct-horse-battery-ba')
+  const b = await staff([], 'correct-horse-battery-bb')
+  const ub = 'b0000000000000000000000000000002'
+  const ta = await gameToken(a.id, a.username, 'b0000000000000000000000000000001', 'BlockA')
+  const tb = await gameToken(b.id, b.username, ub, 'BlockB')
+  const added = await call('POST', '/api/social/friends/request', { token: ta, body: { username: b.username } })
+  const conv = await call('POST', '/api/social/conversations', { token: ta, body: { friend_id: added.body.id } })
+
+  assert.equal((await call('POST', '/api/social/blocks', { token: ta, body: { uuid: 'nope' } })).status, 400)
+  assert.equal((await call('POST', '/api/social/blocks', { token: ta, body: { uuid: ub, name: 'BlockB' } })).status, 200)
+  assert.deepEqual((await call('GET', '/api/social/friends', { token: ta })).body, [])
+  assert.deepEqual((await call('GET', '/api/social/friends', { token: tb })).body, [])
+  assert.deepEqual((await call('GET', '/api/social/conversations', { token: tb })).body, [])
+  assert.equal((await call('POST', '/api/social/friends/request', { token: tb, body: { username: a.username } })).status, 403)
+  const message = () => call('POST', `/api/social/conversations/${conv.body.id}/messages`, { token: tb, body: { text: 'hey' } })
+  assert.equal((await message()).status, 403)
+
+  assert.equal((await call('POST', `/api/social/blocks/${ub}/remove`, { token: ta })).status, 200)
+  assert.deepEqual((await call('GET', '/api/social/blocks', { token: ta })).body, [])
+  await pause()
+  assert.equal((await message()).status, 200)
+})
````
