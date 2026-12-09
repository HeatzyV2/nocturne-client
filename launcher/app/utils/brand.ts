/**
 * Nocturne Client brand constants. Every place that shows the product name reads
 * it from here.
 *
 * The logo lives in two places, kept in sync by hand:
 *  - `components/brand/Mark.vue` — the inline crescent-moon symbol used in the UI
 *  - `src-tauri/icons/source/*.svg` — the sources for the app icon, favicon and
 *    `public/brand/` (regenerate with `pnpm tauri icon src-tauri/icons/source/app-icon.svg`)
 */
export const BRAND = {
  name: 'Nocturne Client',
  shortName: 'Nocturne',
  tagline: 'Minecraft, after dark.',
} as const
