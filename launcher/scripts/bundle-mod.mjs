// Copies the Nocturne Client mod jar into src-tauri/resources/ so the installer ships it
// (the launcher installs it into Nocturne instances). Runs before every build.
//
// Looked up, in order: $NOCTURNE_MOD_JAR, then the Gradle output of the mod. The launcher lives in
// the mod repository (./launcher), so that is ../build/libs; a `nocturne-client` checkout next to or
// inside this folder works too (CI).
// Fails the build if no jar is found and none is bundled yet: a launcher without the mod
// would create Nocturne instances that start without the client.
import { copyFileSync, existsSync, mkdirSync, readdirSync, statSync } from 'node:fs'
import { dirname, join, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const target = join(root, 'src-tauri', 'resources', 'nocturne-client.jar')

function newestJar(dir) {
  if (!existsSync(dir)) return null
  const jars = readdirSync(dir)
    .filter(f => /^nocturne-client-\d[\w.+-]*\.jar$/.test(f) && !f.includes('sources') && !f.includes('-dev'))
    .map(f => join(dir, f))
    .sort((a, b) => statSync(b).mtimeMs - statSync(a).mtimeMs)
  return jars[0] ?? null
}

const libDirs = [
  join(root, '..', 'build', 'libs'),
  join(root, 'nocturne-client', 'build', 'libs'),
  join(root, '..', 'nocturne-client', 'build', 'libs'),
]

const source = process.env.NOCTURNE_MOD_JAR && existsSync(process.env.NOCTURNE_MOD_JAR)
  ? process.env.NOCTURNE_MOD_JAR
  : libDirs.map(newestJar).find(Boolean) ?? null

mkdirSync(dirname(target), { recursive: true })
if (source) {
  copyFileSync(source, target)
  console.log(`[bundle-mod] ${source} -> src-tauri/resources/nocturne-client.jar`)
} else if (existsSync(target)) {
  console.log('[bundle-mod] no new mod build found, keeping the bundled jar')
} else {
  console.error('[bundle-mod] Nocturne Client mod jar not found. Build it (in the mod repository: ./gradlew build) or set NOCTURNE_MOD_JAR.')
  process.exit(1)
}
