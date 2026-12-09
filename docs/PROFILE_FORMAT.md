# Nocturne profile format

**Format id:** `nocturne-profile`
**Current schema:** `1`

A profile is a plain JSON file. Nocturne treats it as data only: it never runs code from a profile. Only known
settings are read, every value is validated and clamped, and anything unknown is ignored.

## Location

```
.minecraft/config/nocturne/
├── state.json              which profile is active
└── profiles/
    ├── Default.json
    └── <name>.json
```

Profile names are 1 to 32 characters long. They may contain letters, digits, spaces and `_ - . ( ) '`. A name
cannot start or end with a dot, and names are compared without regard to case.

## Document

```jsonc
{
  "format": "nocturne-profile",     // required; must be exactly this value
  "schema": 1,                      // required; older schemas are migrated, newer ones are refused
  "name": "PvP",                    // informational; the file name is authoritative
  "client_version": "1.0.0",        // informational
  "modules": {
    "<module id>": {
      "enabled": true,              // toggleable modules only; when missing, the module's own default is used
      "favorite": false,            // pinned to the Overview page
      "toggle_key": "key:82",       // "key:<GLFW key>", "mouse:<button 2-7>" or "none"
      "settings": { "<setting id>": <value> },
      "hud": {                      // HUD modules only
        "anchor": "TOP_LEFT", "x": 4.0, "y": 4.0, "scale": 1.0, "opacity": 1.0,
        "background": true, "padding": 4.0, "align": "LEFT", "font": "INHERIT",
        "shadow": false, "visibility": "ALWAYS", "custom_colors": false,
        "text_color": "#FFF0EFF7", "accent_color": "#FF8587FF", "background_color": "#8C09090F"
      }
    }
  },
  "appearance": { "accent": "#FF8587FF", "ui_scale": 1.0, "...": "..." },
  "preferences": { "language": "ENGLISH", "clickgui_key": "key:344", "...": "..." }
}
```

### Value types

| Setting type | JSON | Rules |
|---|---|---|
| Boolean | `true` / `false` | Any other type is ignored. |
| Number | number | Clamped to the setting's range and snapped to its step. |
| Choice | string (constant name) | Unknown names are ignored. |
| Colour | `"#AARRGGBB"` or `"#RRGGBB"` | Colours without alpha are forced opaque. |
| Key | `"key:<code>"`, `"mouse:<n>"`, `"none"` | Invalid codes become `none`. |

If a value is missing or invalid, the setting falls back to its default. Loading a profile therefore always gives
the same result, whatever state the game was in before.

## Validation and safety

- Files larger than 512 KB are refused.
- A document must parse as a JSON object, carry the `format` marker and have a supported `schema`. The
  `modules`, `appearance` and `preferences` sections, when present, must be objects.
- Imported names are sanitised, and a suffix (`" 2"`, `" 3"`, …) is added when the name is already taken.
- Every write goes to a temporary file first, which then replaces the target. A crash never leaves half a file.
- At startup, a profile that cannot be read is renamed `<name>.corrupt-<timestamp>.bak`. Nocturne then starts
  from defaults, so a damaged file never prevents the game from starting.

## Migrations

`ConfigMigration` upgrades documents step by step, from schema *n* to *n + 1*.

| From | To | Change |
|---|---|---|
| 0 | 1 | `enabled_modules` (array) and `module_settings` (object) were merged into `modules.<id>.enabled` and `modules.<id>.settings`. |

When the format changes:

1. Increase `CURRENT_SCHEMA`.
2. Add a step to `ConfigMigration.STEPS`.
3. Add a test case to `ProfileTest`.
