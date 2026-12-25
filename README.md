# Nocturne Client

A client-side Fabric mod for **Minecraft Java Edition 1.21.11** (Java 21) with a custom interface, configurable
PvP and quality-of-life modules, a live HUD editor and a profile system.

Nocturne runs entirely on the client. It automates no action and shows nothing that vanilla does not already know.
One optional module, Crystal Optimizer (off by default), goes beyond display: your next click can pass through a
crystal you just broke, before the server confirms it. Servers can switch it off, and some may not allow it.

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) **0.20.1 or newer** for Minecraft **1.21.11**.
2. Download [Fabric API](https://modrinth.com/mod/fabric-api) for 1.21.11.
3. Put `nocturne-client-1.1.1.jar` and the Fabric API jar into `.minecraft/mods/`.
4. Start the game with the Fabric profile, then press **Right Shift** (in game or on the title screen) to open
   Nocturne.

## Features

### Main menu

Nocturne replaces Minecraft's title screen with its own:

- **Destinations:** an editorial list (Singleplayer, Multiplayer, Realms, Nocturne, Mods when Mod Menu is
  installed, Options, Quit), with mouse or keyboard control: arrow keys, Enter, or 1 to 9.
- **Resume:** a card that reopens the last world or rejoins the last server in one click (or press R).
- **Character:** your skin in 3D; its head follows the pointer.
- **Background:** the world panorama under a night tint and a quiet star field.
- **Switching back:** "Vanilla menu" (bottom right), or Settings → *Nocturne main menu*, brings back the vanilla
  screen. That screen then gets a "Nocturne menu" button to return.

### Interface

- **ClickGUI** with pages: Overview, Cosmos, Combat, Visual, Utility, HUD, Appearance, Keybinds, Profiles and Settings.
- **Global search:** Ctrl+F, or just start typing.
- **Keyboard support throughout:**
  - Tab and Shift+Tab move focus, Enter or Space activates.
  - Arrow keys move through lists; Ctrl+1 to Ctrl+9 jump to a page.
  - Esc closes overlays, then the search, then the screen.
- **Controls:** toggles, sliders with inline numeric entry, numeric steppers, dropdowns, segmented controls, colour
  pickers (HSV, hex, alpha) and key capture (keyboard or mouse buttons 3 to 8).
- **Overview page:**
  - Live status: active modules, HUD elements, keybind conflicts and save state.
  - Quick profile switching.
  - Recently used modules and pinned (★) modules with inline toggles.
  - A miniature of your HUD layout that opens the HUD editor.
- **Fonts and icons:** bundled TrueType fonts (Geist, Inter, Geist Mono) and Lucide icons, rendered at the
  screen's pixel density. Menus never use the pixel font.

### Modules

| Combat | Visual | Utility |
|---|---|---|
| CPS | Fullbright | Coordinates (biome, Nether ↔ Overworld) |
| Keystrokes | Zoom (hold, smooth, scroll to adjust) | FPS |
| Crosshair (5 styles, live preview) | Custom Nametags | Ping |
| Hit Color | Potion HUD | Clock |
| Toggle Sprint | Direction HUD | Screenshot Manager (in-game gallery) |
| Armor Status | Scoreboard styling | |
| Combo Counter (from your own hits only) | Particles (density, per-type filters) | |
| Attack Indicator | Time Display | |

Every module has a description, settings, an optional toggle key and a favourite star. When a module is
disabled, all of its event listeners are removed.

### New in 1.0.2: visuals

All of these are purely visual and client-side: nobody else sees them, and nothing changes in the game's rules.

- **CS Knives**: a sword held in first person is drawn as a knife (Karambit, Butterfly, M9 Bayonet, Flip,
  Huntsman, Kukri) with 11 finishes (Fade, Doppler, Sapphire, Ruby, Emerald, Marble Fade, Tiger Tooth, Case
  Hardened, Night, Steel, theme colour). It has a draw animation and an inspection on a key (G by default): the
  butterfly flips open and shut, the karambit spins on its ring. The knives are modelled procedurally and shaded
  per vertex; reach and damage are unchanged and other players still see the sword.
- **Reflections**: flat ground reflects the world like wet stone, with light ripples that grow in the rain
  (screen-space pass; only what is on screen can be reflected).
- **Jump Circles**: a ring of light spreads on the ground when you jump and land.
- **Fireflies**: small lights drift around you at night (or always).
- **Spotify HUD**: cover, title, artist and progress of the song playing in Spotify, or any player, on Windows. A
  read-only helper script (`assets/nocturne/media/now_playing.ps1`) reads the Windows media session in a hidden
  PowerShell process. It never controls playback, sends nothing anywhere and exits with the game. Other systems
  are not supported.

### HUD editor

- **Moving elements:** drag them, with snapping to the screen centre, the screen edges and other elements (hold
  Shift to disable snapping).
- **Resizing:** scroll over an element.
- **Precise placement:** nudge with the arrow keys (Shift for 10 px steps).
- **Resetting:** right-click an element or press Delete.
- **Inspector:**
  - Enable or disable each element.
  - Style the selected element: scale, opacity, background, padding, alignment, font, shadow and colours.
  - Set when it is visible: always, hidden in menus, hidden with F3, or multiplayer only.
- **Grid and guides:** an optional grid (G) and alignment guides.
- **Preview data:** shown when there is nothing real to display, so every element can be placed.

### Appearance

Accent colour (presets or custom; the colour is adjusted automatically if it would be hard to read), interface
scale, animation speed, density, interface font, background blur, module descriptions, icon style, and global HUD
font, colours, corner radius and shadow. **Reset to default** restores everything. A live preview shows each
change.

### Keybinds

- All bindings in one table, with filters (All, Assigned, Conflicts) and one-click clearing.
- Conflicts are shown inline, both between Nocturne bindings and with vanilla controls. Nocturne never rebinds or
  blocks vanilla keys.
- In-game bindings never fire while a screen is open, and left or right click cannot be bound.
- **Open Nocturne** and **Open HUD editor** also appear in Minecraft's own *Options → Controls → Key Binds*, in a
  "Nocturne" category. Changing them there or in Nocturne updates both places.

### Profiles

- **Operations:** create, rename (inline, or F2), duplicate, delete (with confirmation), and load.
- **Export:** a native save dialog.
- **Import:** a native open dialog, or drag .json files onto the window.
- **Safety:**
  - Profiles are validated JSON data and are never executed.
  - Files over 512 KB are refused.
  - Writes are atomic.
  - A damaged file is set aside and replaced by defaults, so it never blocks startup.
- **Format:** documented in [docs/PROFILE_FORMAT.md](docs/PROFILE_FORMAT.md), versioned, with migrations.
- **Auto-save:** changes are saved about 1.5 s after the last edit, and again when the game closes. Nothing is
  written to disk every frame.

### Cosmos

Choose a planet on the Cosmos page of the menu (Galaxy, Lava, Crystal, Obsidian or Hologram) and the game takes its
style. Everything is drawn on your screen only; each part has its own switch.

- **Giant sky:** the planet in the real sky, on any server, with its moons and a second planet that rises at night.
  The picture is painted a few rows per frame, so its cost stays low; a light version draws one still planet.
- **Cosmic weapons:** the planet's material on swords, axes, spears, the mace, the trident, CS Knives, katanas and, if
  you want, armour, with a trail behind each swing. Shape and size never change. Lava heats up as you hit.
- **Cosmic executions:** Black hole, Supernova, Constellation or Meteor. They start once the opponent is dead, last
  about a second, and are shorter with several players around.
- **Your constellation:** 16 feats (kills, combos, streaks, totems, hours) each light a star of a sky drawn from your
  player id. It is saved in `config/nocturne/constellation.json` and appears in the south-west at night.
- **Voyage:** joining a server or a world flies you to its planet, leaving it brings you back. It is only drawn behind
  Minecraft's own waiting screens and never holds them up (Settings → *Voyage* turns it off).

With Nocturne Online, other Nocturne players see your cosmic weapons and armour, and your friends your constellation.

### Nocturne Online

The game connects to the Nocturne online service at `https://api.nocturneclient.fr` (another address can be set
with `-Dnocturne.api=<url>`). The **Nocturne Online** module (Utility) then turns on:

- **Presence:** a heartbeat every 30 s while you are in a world.
- **Capes:** capes equipped on your Nocturne account, animated ones included, drawn on every Nocturne player.
- **Nocturne badge:** a moon before the name of other Nocturne players, above their head and in the tab list.
- **Emote sync:** your emotes are shown to the Nocturne players on the same server, signed by your account.

Signing in never sends your Minecraft token to Nocturne: the game proves its session to Mojang, and the
backend asks Mojang to confirm it. Turning the module off, or starting the game with `-Dnocturne.api=off`, sends
nothing; emotes then fall back to the public MQTT / ntfy relays. Offline (cracked) accounts never sign in.

### Languages

English (default) and French, plus an option to follow the game's language. All text is in
`assets/nocturne/lang`.

## Building from source

Requirements: JDK 21 or newer.

```powershell
./gradlew build
```

The mod is written to `build/libs/nocturne-client-<version>.jar`. `build` also runs the unit tests.

| Command | Purpose |
|---|---|
| `./gradlew test` | Unit tests (settings, event bus, modules, keybind conflicts, profiles, migrations, combo logic, colours, translation completeness) |
| `./gradlew runClient` | Starts a development client with the mod |
| `./gradlew runUitest` | Starts a client that opens every ClickGUI page and the HUD editor, saves a screenshot of each to `run/screenshots/nocturne-uitest-*.png`, then quits |
| `./gradlew runWorldtest` | Opens the throwaway world `run/saves/Nocturne Test`, switches the world visuals on one by one (knives, finishes, inspections, reflections, jump circles, fireflies, Spotify HUD) and saves `run/screenshots/nocturne-worldtest-*.png`, then quits |
| `python tools/lang_source.py` | Regenerates `en_us.json` and `fr_fr.json` from one source, so both languages always have the same keys |
| `python tools/fonts.py` | Regenerates the font definitions (one per text role, typeface and pixel density) |
| `python tools/logo_sizes.py` | Regenerates the pre-scaled copies of the logo used at small sizes |

### Rendering notes

- Straight edges are snapped to physical pixels, so borders are always exactly one pixel wide.
- Circles and rounded corners are drawn by a small shader (`assets/nocturne/shaders/core/sdf_shape.*`) that
  anti-aliases every curve over exactly one pixel.
- The interface unit is a multiple of half a pixel, and each font exists at the matching density, so each glyph
  pixel maps to one screen pixel.
- On windows too small for the chosen interface scale, the next smaller step is used.

## Project layout

```
dev.nocturne.client
├── core        composition root, lifecycle, event bus, preferences, vanilla HUD integration
├── module      module abstraction, settings, and the combat / visual / utility modules
├── hud         HUD elements, layout, rendering and the HUD editor
├── config      profile codec, storage, validation and migrations
├── profile     profile manager
├── keybind     bindings, conflict detection, dispatch
├── i18n        translations
├── ui          theme, typography, 2D rendering, animation, components, screens and pages
├── online      Nocturne online service: sign-in, presence, capes, badge
└── mixin       the few hooks Fabric API does not provide (zoom FOV, fullbright, hit colour, nametags, particles)
```

## Launcher and backend

`launcher/` holds the Nocturne launcher (Tauri 2 + Nuxt) and `launcher/backend/` its online service (Node,
Hono, SQLite). The launcher installs the mod in Nocturne instances and keeps it up to date from the
[releases of this repository](https://github.com/HeatzyV2/nocturne-client/releases): publish
`nocturne-client-<version>.jar` (or `nocturne-client-<version>+1.21.11.jar`) as a release asset.

```powershell
cd launcher; pnpm install; pnpm tauri dev
```

```powershell
cd launcher/backend; npm install; npm test; npm run dev
```

## Licence

Nocturne Client is proprietary; see [LICENSE](LICENSE). Bundled fonts and icons keep their own licences; see
[THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).
