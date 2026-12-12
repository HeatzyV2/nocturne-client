import { createPrivateKey, createPublicKey, generateKeyPairSync, sign, type KeyObject } from 'node:crypto'
import { existsSync, readFileSync, writeFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { Hono } from 'hono'
import { findUserById, requireAuth, type AuthVariables } from '../auth.js'
import { env } from '../env.js'
import { normUuid } from '../minecraft.js'

/**
 * Proof for Minecraft servers that a player runs the real Nocturne mod with a Mojang-verified account.
 * The server plugin sends a random nonce to the game; the game asks us to sign it; the plugin checks the
 * Ed25519 signature with our public key. A fake "nocturne" brand cannot produce it, and a replay fails because
 * the nonce is fresh per join and the proof expires in a minute.
 */
export const attestRoutes = new Hono<{ Variables: AuthVariables }>()

const TTL_MS = 60_000

let key: KeyObject | null = null
function privateKey(): KeyObject {
  if (key) return key
  const fromEnv = process.env.ATTEST_PRIVATE_KEY?.trim()
  if (fromEnv) return (key = createPrivateKey(fromEnv.replace(/\\n/g, '\n')))
  const file = resolve(env.dataDir, 'attest-ed25519.pem')
  if (!existsSync(file)) {
    const pem = generateKeyPairSync('ed25519').privateKey.export({ type: 'pkcs8', format: 'pem' }) as string
    writeFileSync(file, pem, { mode: 0o600 })
  }
  return (key = createPrivateKey(readFileSync(file, 'utf8')))
}

/** Base64 X.509 SubjectPublicKeyInfo: what the plugin puts in its config. */
export function attestPublicKey(): string {
  return (createPublicKey(privateKey()).export({ type: 'spki', format: 'der' }) as Buffer).toString('base64')
}

/** The exact bytes signed; the plugin rebuilds them byte for byte. */
export function attestMessage(uuid: string, nonce: string, exp: number): Buffer {
  return Buffer.from(`nocturne-attest:v1\n${uuid}\n${nonce}\n${exp}`, 'utf8')
}

attestRoutes.get('/key', (c) => c.json({ alg: 'Ed25519', key: attestPublicKey() }))

attestRoutes.post('/', requireAuth, async (c) => {
  const body = await c.req.json().catch(() => null) as { nonce?: string } | null
  const nonce = body?.nonce?.trim() ?? ''
  if (!/^[0-9a-f]{32,128}$/.test(nonce)) return c.json({ message: 'nonce must be 32-128 lowercase hex chars' }, 400)
  // Only a UUID Mojang confirmed counts: a launcher account can link any UUID without proof.
  const row = findUserById(c.get('user').id)
  if (!row?.mc_uuid || row.mc_verified !== 1 || row.disabled_at) return c.json({ message: 'no verified Minecraft account' }, 403)
  const uuid = normUuid(row.mc_uuid)
  const exp = Date.now() + TTL_MS
  const sig = sign(null, attestMessage(uuid, nonce, exp), privateKey()).toString('base64')
  return c.json({ uuid, exp, sig })
})
