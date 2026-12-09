<template>
  <svg viewBox="0 0 64 64" fill="none" role="img" :aria-label="BRAND.name">
    <defs>
      <mask :id="maskId">
        <rect width="64" height="64" fill="#fff" />
        <circle cx="37.6" cy="25.4" r="14" fill="#000" />
      </mask>
    </defs>
    <!-- Nocturne: a crescent moon in its orbit ring, with two sparkles -->
    <circle cx="32" cy="32" r="28" stroke="currentColor" stroke-opacity="0.55" stroke-width="3" />
    <circle cx="28" cy="33.5" r="17" fill="currentColor" :mask="`url(#${maskId})`" />
    <path d="M44 15Q44 20 49 20Q44 20 44 25Q44 20 39 20Q44 20 44 15ZM49 30Q49 33 52 33Q49 33 49 36Q49 33 46 33Q49 33 49 30Z" fill="currentColor" />
  </svg>
</template>

<script setup lang="ts">
import { BRAND } from '~/utils/brand'

// Several marks can be on screen at once: each needs its own mask id.
const maskId = `nc-mark-${useId()}`
</script>
