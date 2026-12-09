<template>
  <div class="h-full overflow-y-auto">
    <div class="sw-page">
      <UiPageHeader icon="i-lucide-server" :title="$t('servers.title')" :subtitle="$t('servers.subtitle')" />

      <div v-if="servers.length" class="grid gap-x-6 gap-y-7 sm:grid-cols-2 xl:grid-cols-3">
        <section v-for="(entry, i) in servers" :key="entry.id" class="sw-server sw-rise-in" :style="{ animationDelay: `${i * 50}ms` }">
          <!-- Banner: the server's artwork, or its icon blown up and blurred behind its name -->
          <button type="button" class="sw-banner" :title="t('servers.joinHint', { name: entry.name })" :disabled="entry.status === 'offline'" @click="join(entry)">
            <img v-if="entry.banner" :src="entry.banner" alt="" class="sw-banner-img">
            <template v-else>
              <img v-if="iconOf(entry)" :src="iconOf(entry)!" alt="" class="sw-banner-blur">
              <span class="sw-banner-name font-headline">{{ entry.name }}</span>
            </template>
          </button>

          <!-- Row: icon, name, players online, view and play -->
          <div class="mt-3.5 flex items-center gap-3.5 px-1">
            <img v-if="iconOf(entry)" :src="iconOf(entry)!" alt="" class="size-14 shrink-0 rounded-[10px] object-cover [image-rendering:pixelated]">
            <div v-else class="flex size-14 shrink-0 items-center justify-center rounded-[10px] bg-[var(--sw-surface-3)]">
              <UIcon name="i-lucide-server" class="size-6 text-dimmed" />
            </div>
            <div class="min-w-0 flex-1">
              <p class="truncate text-[19px] font-extrabold leading-tight text-highlighted">{{ entry.name }}</p>
              <p class="mt-1 flex items-center gap-2 text-[13px]" :class="entry.status === 'online' ? 'text-muted' : statusClass(entry.status)">
                <span class="size-2 shrink-0 rounded-full" :class="entry.status === 'online' ? 'bg-[var(--sw-success)]' : 'bg-current'" />
                <template v-if="entry.ping">{{ t('servers.players', { count: entry.ping.online.toLocaleString() }, entry.ping.online) }}</template>
                <template v-else>{{ t(`home.server.${entry.status}`) }}</template>
              </p>
            </div>
            <UTooltip :text="entry.website ? entry.website.replace(/^https?:\/\//, '') : entry.address">
              <button type="button" class="sw-icon-btn" :aria-label="t('servers.view')" @click="view(entry)">
                <UIcon name="i-lucide-eye" class="size-[22px]" />
              </button>
            </UTooltip>
            <button type="button" class="sw-icon-btn" :aria-label="t('servers.join')" :disabled="entry.status === 'offline'" @click="join(entry)">
              <UIcon name="i-lucide-play" class="size-[22px] fill-current" />
            </button>
          </div>
        </section>
      </div>

      <UiEmptyState v-else icon="i-lucide-server" :title="t('servers.empty')" :description="t('servers.emptyDesc')" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { invoke } from '@tauri-apps/api/core'
import { PARTNER_SERVERS } from '~/content/servers'
import type { PingResult } from '~/types/launcher'

const { t } = useI18n()
const toast = useToast()

interface ServerCard {
  id: string
  name: string
  address: string
  banner: string | null
  icon: string | null
  website: string | null
  status: 'checking' | 'online' | 'offline'
  ping: PingResult | null
}

const platform = useSwiftPlatform()
const instances = useInstancesStore()
const launchFlow = useLaunchFlow()

/** Starts the player's Nocturne Client instance and connects to the server straight away. */
async function join(entry: ServerCard) {
  await instances.ensureLoaded()
  const swift = instances.instances.find(i => i.swift)
  if (!swift) {
    toast.add({ title: t('servers.joinNoInstance'), color: 'warning', icon: 'i-lucide-zap' })
    return
  }
  const { host, port } = parseServerAddress(entry.address)
  await launchFlow.play(swift.id, { kind: 'Multiplayer', host, port })
}

/** What the admin published; the list that ships with the launcher is only the fallback. */
const source = computed(() => {
  const live = platform.servers.value.filter(s => s.edition !== 'bedrock')
  if (live.length) {
    return live.map(s => ({
      id: s.id,
      name: s.name,
      address: s.port && s.port !== 25565 ? `${s.address}:${s.port}` : s.address,
      banner: s.bannerUrl,
      icon: s.iconUrl,
      website: s.website,
    }))
  }
  return PARTNER_SERVERS.map(s => ({ id: s.id, name: s.name, address: s.address, banner: null, icon: null, website: null }))
})

const servers = ref<ServerCard[]>([])
watch(source, (list) => {
  servers.value = list.map(s => ({ ...s, status: 'checking' as const, ping: null }))
  servers.value.forEach(check)
}, { immediate: true })

const INTERVAL_MS = 20_000

async function check(entry: ServerCard) {
  if (document.hidden) return
  const { host, port } = parseServerAddress(entry.address)
  try {
    const result = await invoke<PingResult>('ping_server', { host, port: port ?? null })
    entry.ping = result
    entry.status = 'online'
  } catch {
    entry.ping = null
    entry.status = 'offline'
  }
}

let timer: ReturnType<typeof setInterval> | null = null
onMounted(() => {
  servers.value.forEach(check)
  timer = setInterval(() => servers.value.forEach(check), INTERVAL_MS)
})
onBeforeUnmount(() => { if (timer) clearInterval(timer) })

/** The published icon, else the favicon the server itself sends. */
function iconOf(entry: ServerCard) {
  return entry.icon ?? entry.ping?.favicon ?? null
}

function statusClass(status: ServerCard['status']) {
  return { checking: 'text-dimmed', online: 'text-[var(--sw-success)]', offline: 'text-[var(--sw-danger)]' }[status]
}

/** The server's website when it has one, else its address goes to the clipboard. */
async function view(entry: ServerCard) {
  if (entry.website) {
    openExternal(entry.website)
    return
  }
  try {
    await navigator.clipboard.writeText(entry.address)
    toast.add({ title: t('servers.copied'), description: entry.address, color: 'success' })
  } catch (e) {
    toast.add({ title: errorText(e), color: 'error' })
  }
}
</script>

<style scoped>
.sw-banner {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  aspect-ratio: 23 / 10;
  overflow: hidden;
  border-radius: 18px;
  background:
    radial-gradient(90% 90% at 50% 0%, color-mix(in srgb, var(--sw-accent) 28%, transparent), transparent 70%),
    var(--sw-surface-2);
  cursor: pointer;
  transition: box-shadow 200ms var(--ease-swift), transform 200ms var(--ease-swift);
}
.sw-banner:disabled { cursor: default; }
.sw-banner-img,
.sw-banner-blur {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 400ms var(--ease-swift), filter 200ms var(--ease-swift);
}
.sw-banner-blur {
  filter: blur(18px) saturate(1.3) brightness(0.65);
  transform: scale(1.4);
  image-rendering: pixelated;
}
.sw-banner-name {
  position: relative;
  padding: 0 16px;
  font-size: 34px;
  font-weight: 800;
  line-height: 1;
  text-align: center;
  text-transform: uppercase;
  color: #fff;
  text-shadow: 0 3px 0 rgb(0 0 0 / 0.35), 0 8px 24px rgb(0 0 0 / 0.5);
}
.sw-server:hover .sw-banner { box-shadow: var(--shadow-md), 0 0 0 1px color-mix(in srgb, var(--sw-accent) 40%, transparent); }
.sw-server:hover .sw-banner-img { transform: scale(1.04); }
.sw-server:hover .sw-banner-blur { transform: scale(1.48); }

.sw-icon-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  flex-shrink: 0;
  border-radius: 10px;
  color: var(--ui-text-muted);
  transition: color 150ms, background 150ms;
}
.sw-icon-btn:hover:not(:disabled) {
  color: var(--ui-text-highlighted);
  background: var(--sw-surface-2);
}
.sw-icon-btn:disabled { opacity: 0.35; cursor: default; }
</style>
