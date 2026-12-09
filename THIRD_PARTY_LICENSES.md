# Third-party licences

Nocturne Client bundles the following third-party assets. The full licence texts are in `licenses/`, both in
the source tree and inside the mod JAR.

| Asset | Files | Licence | Source |
|---|---|---|---|
| Geist and Geist Mono (Vercel) | `assets/nocturne/font/geist_*.ttf`, `geistmono_medium.ttf` | SIL Open Font License 1.1 (`licenses/Geist-OFL.txt`) | https://github.com/vercel/geist-font |
| Inter (Rasmus Andersson) | `assets/nocturne/font/inter_*.ttf` | SIL Open Font License 1.1 (`licenses/Inter-OFL.txt`) | https://github.com/rsms/inter |
| WalksyLib (Vendetta) | `META-INF/jars/WalksyLib-*.jar` (`libs/` in the source tree) | MIT (`LICENSE_WalksyLib` inside its jar) | bundled jar-in-jar |
| Lucide icons | `assets/nocturne/font/lucide.ttf` | ISC License (`licenses/Lucide-ISC.txt`) | https://github.com/lucide-icons/lucide |

The fonts are included unmodified. They are used only to render text and icons in the mod. They are not sold on
their own, and their reserved font names are kept.

## Runtime dependencies (not bundled)

| Dependency | Licence |
|---|---|
| Fabric Loader | Apache License 2.0 |
| Fabric API | Apache License 2.0 |
| Minecraft | Mojang EULA. Nocturne contains no Minecraft code or assets. |

## Nocturne brand

The Nocturne logo (`assets/nocturne/icon.png`, `assets/nocturne/textures/gui/logo.png`) belongs to the Nocturne
project and is not covered by the licences above.
