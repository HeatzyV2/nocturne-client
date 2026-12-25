"""Source of Nocturne's translations. Run to regenerate src/main/resources/assets/nocturne/lang/{en_us,fr_fr}.json.

Every entry is key: (English, French), so the two files can never drift apart.
"""
import json
import os
import sys

T = {}


def add(key, en, fr):
    if key in T:
        raise SystemExit("duplicate key " + key)
    T[key] = (en, fr)


def module(mid, name_en, name_fr, desc_en, desc_fr):
    add(f"nocturne.module.{mid}", name_en, name_fr)
    add(f"nocturne.module.{mid}.desc", desc_en, desc_fr)


def setting(key, en, fr, desc_en=None, desc_fr=None):
    add(key, en, fr)
    if desc_en:
        add(key + ".desc", desc_en, desc_fr)


def enum(name, values):
    for const, (en, fr) in values.items():
        add(f"nocturne.enum.{name}.{const}", en, fr)


# --------------------------------------------------------------------------- navigation & shell
for k, en, fr in [
    ("overview", "Overview", "Accueil"), ("combat", "Combat", "Combat"), ("visual", "Visual", "Visuel"),
    ("utility", "Utility", "Utilitaires"), ("hud", "HUD", "HUD"), ("appearance", "Appearance", "Apparence"),
    ("keybinds", "Keybinds", "Raccourcis"), ("profiles", "Profiles", "Profils"), ("settings", "Settings", "Paramètres"),
]:
    add(f"nocturne.nav.{k}", en, fr)
add("nocturne.sky.hint", "Click a module to switch it on or off", "Clique sur un module pour l'activer ou le désactiver")
add("nocturne.sky.count", "on out of %s", "actifs sur %s")
add("nocturne.nav.resource_packs.short", "Packs", "Packs")
add("nocturne.nav.resource_packs", "Resource packs", "Packs de ressources")
add("nocturne.page.packs.eyebrow", "Modrinth", "Modrinth")
add("nocturne.packs.search", "Search resource packs…", "Rechercher des packs…")
add("nocturne.packs.sort.downloads", "Popular", "Populaires")
add("nocturne.packs.sort.newest", "Newest", "Nouveaux")
add("nocturne.packs.sort.updated", "Updated", "Mis à jour")
add("nocturne.packs.only_version", "Only %s", "Seulement %s")
add("nocturne.packs.loading", "Loading…", "Chargement…")
add("nocturne.packs.error", "Modrinth could not be reached. Check your connection.", "Impossible de joindre Modrinth. Vérifiez votre connexion.")
add("nocturne.packs.empty", "No resource pack found.", "Aucun pack trouvé.")
add("nocturne.packs.open_folder", "Open folder", "Ouvrir le dossier")
add("nocturne.packs.credit", "Packs from Modrinth", "Packs fournis par Modrinth")
add("nocturne.packs.credit_count", "%s packs on Modrinth", "%s packs sur Modrinth")
add("nocturne.packs.by", "by %s", "par %s")
add("nocturne.packs.downloads", "%s downloads", "%s téléchargements")
add("nocturne.packs.download", "Download", "Télécharger")
add("nocturne.packs.downloading", "Downloading…", "Téléchargement…")
add("nocturne.packs.retry", "Retry", "Réessayer")
add("nocturne.packs.enable", "Enable", "Activer")
add("nocturne.packs.disable", "Disable", "Désactiver")
add("nocturne.packs.downloaded", "%s downloaded. Click Enable to use it.", "%s téléchargé. Cliquez sur Activer pour l'utiliser.")
add("nocturne.packs.failed", "%s could not be downloaded.", "%s n'a pas pu être téléchargé.")
add("nocturne.packs.enabled", "%s enabled.", "%s activé.")
add("nocturne.packs.disabled", "%s disabled.", "%s désactivé.")
add("nocturne.packs.enable_failed", "%s could not be enabled.", "%s n'a pas pu être activé.")
for k, en, fr in [("combat", "Combat", "Combat"), ("visual", "Visual", "Visuel"), ("utility", "Utility", "Utilitaires")]:
    add(f"nocturne.category.{k}", en, fr)

add("nocturne.search.placeholder", "Search modules…", "Rechercher un module…")
add("nocturne.search.empty", "No module found", "Aucun module trouvé")
add("nocturne.search.empty.hint", "Try another word, or clear the search with Esc.", "Essayez un autre mot, ou effacez la recherche avec Échap.")
add("nocturne.action.close", "Close", "Fermer")
add("nocturne.action.done", "Done", "Terminé")
add("nocturne.action.reset", "Reset to defaults", "Rétablir les valeurs par défaut")
add("nocturne.action.favorite", "Pin to Overview", "Épingler à l'accueil")
add("nocturne.action.unfavorite", "Unpin", "Désépingler")
add("nocturne.state.on", "On", "Activé")
add("nocturne.state.off", "Off", "Désactivé")
add("nocturne.state.enabled", "Enabled", "Activé")
add("nocturne.state.disabled", "Disabled", "Désactivé")

add("nocturne.page.modules.eyebrow", "Modules", "Modules")
add("nocturne.page.hud.eyebrow", "Heads-up display", "Affichage tête haute")
add("nocturne.page.search.eyebrow", "Search", "Recherche")
add("nocturne.page.search.title", "Results for “%s”", "Résultats pour « %s »")
add("nocturne.page.appearance.eyebrow", "Personalisation", "Personnalisation")
add("nocturne.page.keybinds.eyebrow", "Controls", "Contrôles")
add("nocturne.page.profiles.eyebrow", "Configurations", "Configurations")
add("nocturne.page.settings.eyebrow", "Client", "Client")

add("nocturne.section.keybind", "Keybind", "Raccourci")
add("nocturne.section.settings", "Settings", "Réglages")
add("nocturne.section.layout", "Layout", "Disposition")
add("nocturne.section.style", "Style", "Style")
add("nocturne.section.preview", "Preview", "Aperçu")

# --------------------------------------------------------------------------- overview
# Main menu
add("nocturne.menu.singleplayer", "Singleplayer", "Solo")
add("nocturne.menu.multiplayer", "Multiplayer", "Multijoueur")
add("nocturne.menu.realms", "Realms", "Realms")
add("nocturne.menu.nocturne", "Nocturne", "Nocturne")
add("nocturne.menu.mods", "Mods", "Mods")
add("nocturne.menu.options", "Options", "Options")
add("nocturne.menu.quit", "Quit", "Quitter")
add("nocturne.menu.resume.world", "Resume world", "Reprendre le monde")
add("nocturne.menu.resume.server", "Rejoin server", "Rejoindre le serveur")
add("nocturne.menu.greeting.morning", "Good morning, %s", "Bonjour, %s")
add("nocturne.menu.greeting.afternoon", "Good afternoon, %s", "Bon après-midi, %s")
add("nocturne.menu.greeting.evening", "Good evening, %s", "Bonsoir, %s")
add("nocturne.menu.greeting.night", "Good night, %s", "Bonne nuit, %s")
add("nocturne.menu.vanilla", "Vanilla menu", "Menu vanilla")
add("nocturne.menu.back_to_nocturne", "Nocturne menu", "Menu Nocturne")
setting("nocturne.preferences.custom_main_menu", "Nocturne main menu", "Menu principal Nocturne", "Replace Minecraft's title screen with Nocturne's.", "Remplace l'écran titre de Minecraft par celui de Nocturne.")

add("nocturne.overview.eyebrow", "Overview", "Accueil")
add("nocturne.overview.welcome", "Welcome to", "Bienvenue sur")
add("nocturne.overview.brand", "Nocturne.", "Nocturne.")
add("nocturne.overview.subtitle", "A quiet, precise client. Everything you need for the game, nothing that gets in its way.",
    "Un client sobre et précis. Tout ce qu'il faut pour jouer, rien qui ne vous gêne.")
add("nocturne.overview.stat.modules", "Modules active", "Modules actifs")
add("nocturne.overview.stat.hud", "HUD elements", "Éléments du HUD")
add("nocturne.overview.stat.conflicts", "Keybind conflicts", "Conflits de raccourcis")
add("nocturne.overview.stat.config", "Configuration", "Configuration")
add("nocturne.overview.state.saved", "Saved", "Enregistrée")
add("nocturne.overview.state.pending", "Saving…", "En cours…")
add("nocturne.overview.profile", "Active profile", "Profil actif")
add("nocturne.overview.recent", "Recently used", "Utilisés récemment")
add("nocturne.overview.recent.empty", "Modules you toggle appear here.", "Les modules que vous activez apparaîtront ici.")
add("nocturne.overview.quick", "Quick modules", "Modules rapides")
add("nocturne.overview.quick.hint", "Pin modules with the star to keep them here.", "Épinglez des modules avec l'étoile pour les retrouver ici.")
add("nocturne.overview.hud", "HUD editor", "Éditeur de HUD")
add("nocturne.overview.hud.empty", "Your layout appears here once the HUD has been shown.", "Votre disposition apparaîtra ici une fois le HUD affiché.")
add("nocturne.overview.hud.count", "%s elements on screen", "%s éléments à l'écran")

# --------------------------------------------------------------------------- HUD & editor
add("nocturne.hud.open_editor", "Open HUD editor", "Ouvrir l'éditeur de HUD")
add("nocturne.hud.editor", "HUD Editor", "Éditeur de HUD")
add("nocturne.hud.editor.grid", "Grid (G)", "Grille (G)")
add("nocturne.hud.editor.snap", "Snapping", "Magnétisme")
add("nocturne.hud.editor.panel", "Inspector (H)", "Inspecteur (H)")
add("nocturne.hud.editor.reset", "Reset position", "Réinitialiser la position")
add("nocturne.hud.editor.elements", "Elements", "Éléments")
add("nocturne.hud.editor.hint", "Drag to move  ·  Scroll to resize  ·  Arrows to nudge  ·  Shift disables snapping  ·  Right-click resets",
    "Glisser pour déplacer  ·  Molette pour redimensionner  ·  Flèches pour ajuster  ·  Maj désactive le magnétisme  ·  Clic droit réinitialise")
for k, en, fr in [("combo", "Combo", "Combo"), ("cps", "CPS", "CPS"), ("toggle_sprint", "Sprint", "Sprint"),
                  ("clock", "Time", "Heure"), ("fps", "FPS", "FPS"), ("ping", "Ping", "Ping"), ("time_display", "Day", "Jour")]:
    add(f"nocturne.hud.label.{k}", en, fr)
add("nocturne.hud.sprint.vanilla", "Sprint (vanilla toggle)", "Sprint (bascule vanilla)")
add("nocturne.hud.sprint.toggled", "Toggled", "Activé")
add("nocturne.hud.sprint.held", "Sprinting", "En sprint")
add("nocturne.hud.day", "Day %s", "Jour %s")
add("nocturne.hud.facing", "Facing", "Direction")
add("nocturne.hud.biome", "Biome", "Biome")
add("nocturne.hud.overworld", "Overworld", "Surface")
add("nocturne.hud.nether", "Nether", "Nether")
for k, en, fr in [("north", "North", "Nord"), ("south", "South", "Sud"), ("east", "East", "Est"), ("west", "West", "Ouest"),
                  ("up", "Up", "Haut"), ("down", "Down", "Bas")]:
    add(f"nocturne.direction.{k}", en, fr)

# HUD element style (shared by every HUD module)
setting("nocturne.hud.anchor", "Anchor", "Ancrage", "Screen region the position is measured from.", "Zone de l'écran à partir de laquelle la position est mesurée.")
setting("nocturne.hud.x", "Horizontal offset", "Décalage horizontal")
setting("nocturne.hud.y", "Vertical offset", "Décalage vertical")
setting("nocturne.hud.scale", "Scale", "Échelle")
setting("nocturne.hud.opacity", "Opacity", "Opacité")
setting("nocturne.hud.background", "Background", "Arrière-plan")
setting("nocturne.hud.padding", "Padding", "Marge intérieure")
setting("nocturne.hud.align", "Alignment", "Alignement")
setting("nocturne.hud.font", "Font", "Police")
setting("nocturne.hud.shadow", "Text shadow", "Ombre du texte")
setting("nocturne.hud.visibility", "Visibility", "Visibilité")
setting("nocturne.hud.custom_colors", "Custom colours", "Couleurs personnalisées", "Override the global HUD colours for this element.", "Remplace les couleurs globales du HUD pour cet élément.")
setting("nocturne.hud.text_color", "Text colour", "Couleur du texte")
setting("nocturne.hud.accent_color", "Accent colour", "Couleur d'accent")
setting("nocturne.hud.background_color", "Background colour", "Couleur d'arrière-plan")

# --------------------------------------------------------------------------- keybinds
add("nocturne.keybind.toggle", "Toggle key", "Touche d'activation")
add("nocturne.keybind.clickgui", "Open Nocturne", "Ouvrir Nocturne")
add("nocturne.keybind.hud_editor", "Open HUD editor", "Ouvrir l'éditeur de HUD")
# Minecraft's Controls screen (Options → Controls → Key Binds)
add("key.category.nocturne.nocturne", "Nocturne", "Nocturne")
add("key.nocturne.open", "Open Nocturne", "Ouvrir Nocturne")
add("key.nocturne.hud_editor", "Open HUD editor", "Ouvrir l'éditeur de HUD")
add("nocturne.keybind.listening", "Press a key…", "Appuyez sur une touche…")
add("nocturne.keybind.none", "None", "Aucune")
add("nocturne.keybind.clear", "Clear", "Effacer")
add("nocturne.keybind.conflict", "Also used by %s", "Déjà utilisée par %s")
add("nocturne.keybinds.group.client", "Client", "Client")
add("nocturne.keybinds.filter.all", "All", "Tous")
add("nocturne.keybinds.filter.bound", "Assigned", "Assignés")
add("nocturne.keybinds.filter.conflicts", "Conflicts", "Conflits")
add("nocturne.keybinds.no_conflicts", "No conflicts", "Aucun conflit")
add("nocturne.keybinds.conflicts", "%s conflicts", "%s conflits")
add("nocturne.keybinds.conflict_one", "1 conflict", "1 conflit")
add("nocturne.keybinds.empty", "Nothing to show with this filter.", "Rien à afficher avec ce filtre.")
add("nocturne.keybinds.reset_all", "Reset all", "Tout réinitialiser")
add("nocturne.keybinds.reset_all.confirm", "Click again to confirm", "Cliquez à nouveau pour confirmer")
add("nocturne.keybinds.reset_all.done", "All keybinds restored to their defaults", "Tous les raccourcis ont été rétablis")

# --------------------------------------------------------------------------- profiles
add("nocturne.profile.title", "Profiles", "Profils")
add("nocturne.profile.error.title", "Profile error", "Erreur de profil")
add("nocturne.profile.default_name", "Profile", "Profil")
add("nocturne.profile.load", "Load", "Charger")
add("nocturne.profile.new", "New", "Nouveau")
add("nocturne.profile.import", "Import", "Importer")
add("nocturne.profile.export", "Export", "Exporter")
add("nocturne.profile.rename", "Rename", "Renommer")
add("nocturne.profile.duplicate", "Duplicate", "Dupliquer")
add("nocturne.profile.delete", "Delete", "Supprimer")
add("nocturne.profile.delete.confirm", "Confirm", "Confirmer")
add("nocturne.profile.delete.hint", "Click Confirm within 3 seconds to delete this profile.", "Cliquez sur Confirmer dans les 3 secondes pour supprimer ce profil.")
add("nocturne.profile.open_folder", "Open folder", "Ouvrir le dossier")
add("nocturne.profile.active", "Active", "Actif")
add("nocturne.profile.inactive", "Saved profile", "Profil enregistré")
add("nocturne.profile.meta.modified", "Last modified", "Dernière modification")
add("nocturne.profile.meta.size", "Size", "Taille")
add("nocturne.profile.meta.format", "Format", "Format")
add("nocturne.profile.drop_hint", "Drop .json files on the window to import them.", "Déposez des fichiers .json sur la fenêtre pour les importer.")
add("nocturne.profile.export.title", "Export Nocturne profile", "Exporter un profil Nocturne")
add("nocturne.profile.import.title", "Import Nocturne profiles", "Importer des profils Nocturne")
add("nocturne.profile.file_type", "Nocturne profile (*.json)", "Profil Nocturne (*.json)")
add("nocturne.profile.saved", "Profile “%s” saved", "Profil « %s » enregistré")
add("nocturne.profile.loaded", "Profile “%s” loaded", "Profil « %s » chargé")
add("nocturne.profile.created", "Profile “%s” created", "Profil « %s » créé")
add("nocturne.profile.renamed", "Renamed to “%s”", "Renommé en « %s »")
add("nocturne.profile.deleted", "Profile “%s” deleted", "Profil « %s » supprimé")
add("nocturne.profile.duplicated", "Copy “%s” created", "Copie « %s » créée")
add("nocturne.profile.exported", "Exported to %s", "Exporté vers %s")
add("nocturne.profile.imported", "Profile “%s” imported", "Profil « %s » importé")
add("nocturne.profile.error.save", "Could not save “%s”", "Impossible d'enregistrer « %s »")
add("nocturne.profile.error.missing", "Profile “%s” no longer exists", "Le profil « %s » n'existe plus")
add("nocturne.profile.error.corrupt", "“%s” is damaged; it was set aside and defaults are used", "« %s » est endommagé ; il a été mis de côté et les valeurs par défaut sont utilisées")
add("nocturne.profile.error.invalid", "“%s” is not a valid Nocturne profile", "« %s » n'est pas un profil Nocturne valide")
add("nocturne.profile.error.name", "“%s” is not a valid name", "« %s » n'est pas un nom valide")
add("nocturne.profile.error.exists", "A profile named “%s” already exists", "Un profil nommé « %s » existe déjà")
add("nocturne.profile.error.last", "The last profile cannot be deleted", "Le dernier profil ne peut pas être supprimé")
add("nocturne.profile.error.export", "Could not export “%s”", "Impossible d'exporter « %s »")
add("nocturne.profile.error.import", "“%s” was rejected: not a valid Nocturne profile", "« %s » a été refusé : ce n'est pas un profil Nocturne valide")

# --------------------------------------------------------------------------- screenshots
add("nocturne.screenshots.open_folder", "Open folder", "Ouvrir le dossier")
add("nocturne.screenshots.refresh", "Refresh", "Actualiser")
add("nocturne.screenshots.empty", "No screenshots yet. Press F2 in game to take one.", "Aucune capture pour l'instant. Appuyez sur F2 en jeu pour en prendre une.")
add("nocturne.screenshots.count", "%s screenshots · click one to open it", "%s captures · cliquez pour l'ouvrir")

# --------------------------------------------------------------------------- appearance
add("nocturne.appearance.title", "Appearance", "Apparence")
add("nocturne.appearance.reset", "Reset to default", "Rétablir par défaut")
add("nocturne.appearance.reset.done", "Appearance restored to the Nocturne defaults", "Apparence rétablie aux valeurs Nocturne")
add("nocturne.appearance.section.accent", "Accent", "Accent")
add("nocturne.appearance.section.interface", "Interface", "Interface")
add("nocturne.appearance.section.modules", "Modules", "Modules")
add("nocturne.appearance.section.hud", "HUD", "HUD")
add("nocturne.appearance.section.palette", "Palette", "Palette")
add("nocturne.appearance.section.ambient", "Ambient light", "Lumière ambiante")
add("nocturne.appearance.preview", "Live preview", "Aperçu en direct")
add("nocturne.appearance.preview.title", "Night falls.", "La nuit tombe.")
add("nocturne.appearance.preview.body", "Every setting on the left is applied here as you change it.", "Chaque réglage à gauche s'applique ici dès que vous le modifiez.")
setting("nocturne.appearance.theme", "Theme", "Thème")
setting("nocturne.appearance.accent", "Main colour", "Couleur principale", "Adjusted automatically if it would be hard to read.", "Ajustée automatiquement si elle devient difficile à lire.")
setting("nocturne.appearance.accent2", "Second colour", "Couleur secondaire", "Used for ambient light and gradients.", "Utilisée pour la lumière d'ambiance et les dégradés.")
setting("nocturne.appearance.ambient", "Ambient light", "Lumière d'ambiance", "Soft moving light in the theme's colours behind the interface.", "Une lumière douce et mouvante aux couleurs du thème derrière l'interface.")
setting("nocturne.appearance.ambient_intensity", "Ambient intensity", "Intensité de l'ambiance")
setting("nocturne.appearance.glass_opacity", "Panel opacity", "Opacité des panneaux", "Lower values let more of the background show through.", "Plus la valeur est basse, plus l'arrière-plan transparaît.")
enum("themepreset", {"nocturne": ("Nocturne", "Nocturne"), "aurora": ("Aurora", "Aurore"), "glacier": ("Glacier", "Glacier"), "ember": ("Ember", "Braise"),
                     "sakura": ("Sakura", "Sakura"), "crimson": ("Crimson", "Écarlate"), "graphite": ("Graphite", "Graphite"), "custom": ("Custom", "Personnalisé")})
setting("nocturne.appearance.ui_scale", "Interface scale", "Échelle de l'interface")
setting("nocturne.appearance.animation_speed", "Animation speed", "Vitesse des animations", "0 turns animations off.", "0 désactive les animations.")
setting("nocturne.appearance.density", "Density", "Densité")
setting("nocturne.appearance.ui_font", "Interface font", "Police de l'interface")
setting("nocturne.appearance.background_blur", "Background blur", "Flou d'arrière-plan")
setting("nocturne.appearance.show_descriptions", "Module descriptions", "Descriptions des modules")
setting("nocturne.appearance.icon_style", "Icon style", "Style des icônes")
setting("nocturne.appearance.hud_font", "HUD font", "Police du HUD")
setting("nocturne.appearance.hud_text", "HUD text", "Texte du HUD")
setting("nocturne.appearance.hud_background", "HUD background", "Arrière-plan du HUD")
setting("nocturne.appearance.hud_radius", "HUD corner radius", "Arrondi du HUD")
setting("nocturne.appearance.hud_shadow", "HUD text shadow", "Ombre du texte du HUD")

# --------------------------------------------------------------------------- settings page & preferences
add("nocturne.settings.section.general", "General", "Général")
add("nocturne.settings.section.storage", "Storage", "Stockage")
add("nocturne.settings.section.about", "About", "À propos")
add("nocturne.settings.open_folder", "Open config folder", "Ouvrir le dossier de configuration")
add("nocturne.settings.save_now", "Save now", "Enregistrer maintenant")
add("nocturne.settings.about.version", "Version %s · Minecraft 1.21.11 · Fabric", "Version %s · Minecraft 1.21.11 · Fabric")
add("nocturne.settings.about.text", "Nocturne is a client-side Fabric mod. It never sends extra packets, automates combat or alters what servers see: every module only changes what you see and how you interact with your own game.",
    "Nocturne est un mod Fabric côté client. Il n'envoie aucun paquet supplémentaire, n'automatise pas le combat et ne modifie pas ce que voient les serveurs : chaque module change uniquement ce que vous voyez et votre manière d'interagir avec votre propre jeu.")
add("nocturne.settings.about.licences", "Full licence texts are included in the mod file under /licenses.", "Les textes complets des licences sont inclus dans le fichier du mod, dossier /licenses.")
setting("nocturne.preferences.language", "Language", "Langue")
setting("nocturne.preferences.clickgui_key", "Open Nocturne", "Ouvrir Nocturne")
setting("nocturne.preferences.hud_editor_key", "Open HUD editor", "Ouvrir l'éditeur de HUD")
setting("nocturne.preferences.notifications", "Notifications", "Notifications", "Small confirmations when a module is toggled by key or a profile changes.", "Courtes confirmations quand un module est activé par touche ou qu'un profil change.")
setting("nocturne.preferences.auto_save", "Auto-save", "Enregistrement automatique", "Changes are written shortly after you make them.", "Les modifications sont écrites peu après avoir été faites.")
setting("nocturne.preferences.pause_singleplayer", "Pause in singleplayer", "Pause en solo", "Pause the game while Nocturne is open.", "Met le jeu en pause quand Nocturne est ouvert.")

# --------------------------------------------------------------------------- enums
enum("language", {"english": ("English", "English"), "french": ("Français", "Français"), "game": ("Game language", "Langue du jeu")})
enum("fontfamily", {"geist": ("Geist", "Geist"), "inter": ("Inter", "Inter")})
enum("hudfont", {"geist": ("Geist", "Geist"), "geist_mono": ("Geist Mono", "Geist Mono"), "inter": ("Inter", "Inter"), "minecraft": ("Minecraft", "Minecraft")})
enum("fontchoice", {"inherit": ("Global", "Global"), "geist": ("Geist", "Geist"), "geist_mono": ("Geist Mono", "Geist Mono"), "inter": ("Inter", "Inter"), "minecraft": ("Minecraft", "Minecraft")})
enum("density", {"comfortable": ("Comfortable", "Confortable"), "compact": ("Compact", "Compacte")})
enum("iconstyle", {"tinted": ("Tinted", "Teintées"), "monochrome": ("Monochrome", "Monochromes")})
enum("hudanchor", {"top_left": ("Top left", "En haut à gauche"), "top_center": ("Top centre", "En haut au centre"), "top_right": ("Top right", "En haut à droite"),
                   "middle_left": ("Middle left", "Au milieu à gauche"), "center": ("Centre", "Centre"), "middle_right": ("Middle right", "Au milieu à droite"),
                   "bottom_left": ("Bottom left", "En bas à gauche"), "bottom_center": ("Bottom centre", "En bas au centre"), "bottom_right": ("Bottom right", "En bas à droite")})
enum("hudalign", {"left": ("Left", "Gauche"), "center": ("Centre", "Centre"), "right": ("Right", "Droite")})
enum("hudvisibility", {"always": ("Always", "Toujours"), "no_screen": ("Hide in menus", "Masquer dans les menus"),
                       "no_debug": ("Hide with F3", "Masquer avec F3"), "multiplayer": ("Multiplayer only", "Multijoueur uniquement")})
enum("labelmode", {"label_first": ("Label first", "Libellé d'abord"), "value_first": ("Value first", "Valeur d'abord"), "value_only": ("Value only", "Valeur seule")})
enum("display", {"left": ("Left", "Gauche"), "left_right": ("Left | Right", "Gauche | Droite"), "combined": ("Combined", "Combiné")})
enum("style", {"cross": ("Cross", "Croix"), "dot": ("Dot", "Point"), "cross_dot": ("Cross + dot", "Croix + point"), "circle": ("Circle", "Cercle"),
               "t_shape": ("T shape", "Forme en T"), "bar": ("Bar", "Barre"), "ring": ("Ring", "Anneau"), "percent": ("Percent", "Pourcentage")})
enum("layout", {"vertical": ("Vertical", "Vertical"), "horizontal": ("Horizontal", "Horizontal"), "single_line": ("Single line", "Une ligne"), "multi_line": ("Multi-line", "Plusieurs lignes")})
enum("durability", {"percent": ("Percent", "Pourcentage"), "value": ("Value", "Valeur"), "none": ("Hidden", "Masquée")})
enum("sort", {"duration": ("Duration", "Durée"), "name": ("Name", "Nom")})
enum("source", {"world": ("World time", "Heure du monde"), "local": ("Local time", "Heure locale")})
enum("mode", {"toggle": ("Toggle", "Bascule"), "hold": ("Hold", "Maintien")})

# --------------------------------------------------------------------------- shared setting names
for k, en, fr in [
    ("label_mode", "Label", "Libellé"), ("color", "Colour", "Couleur"), ("style", "Style", "Style"), ("layout", "Layout", "Disposition"),
    ("scale", "Scale", "Échelle"), ("opacity", "Opacity", "Opacité"), ("radius", "Corner radius", "Arrondi"), ("gap", "Gap", "Espacement"),
    ("width", "Width", "Largeur"), ("offset", "Offset", "Décalage"), ("background_opacity", "Background opacity", "Opacité de l'arrière-plan"),
]:
    add(f"nocturne.setting.{k}", en, fr)

# --------------------------------------------------------------------------- modules
module("cps", "CPS", "CPS", "Clicks per second, counted from your own inputs.", "Clics par seconde, comptés à partir de vos propres entrées.")
setting("nocturne.module.cps.display", "Display", "Affichage")

module("keystrokes", "Keystrokes", "Touches", "Shows movement keys, mouse buttons and jump as you press them.", "Affiche les touches de déplacement, les clics et le saut quand vous les pressez.")
setting("nocturne.module.keystrokes.show_mouse", "Mouse buttons", "Boutons de la souris")
setting("nocturne.module.keystrokes.show_space", "Jump bar", "Barre de saut")
setting("nocturne.module.keystrokes.show_cps", "CPS under mouse keys", "CPS sous les clics")
setting("nocturne.module.keystrokes.key_size", "Key size", "Taille des touches")
setting("nocturne.module.keystrokes.key_color", "Key colour", "Couleur des touches")
setting("nocturne.module.keystrokes.pressed_color", "Pressed colour", "Couleur pressée")
setting("nocturne.module.keystrokes.pressed_text", "Pressed text", "Texte pressé")

module("crosshair", "Crosshair", "Viseur", "Replaces the crosshair with a crisp, configurable one.", "Remplace le viseur par un viseur net et configurable.")
setting("nocturne.module.crosshair.size", "Length", "Longueur")
setting("nocturne.module.crosshair.thickness", "Thickness", "Épaisseur")
setting("nocturne.module.crosshair.dot_size", "Dot size", "Taille du point")
setting("nocturne.module.crosshair.outline", "Outline", "Contour")
setting("nocturne.module.crosshair.outline_color", "Outline colour", "Couleur du contour")
setting("nocturne.module.crosshair.target_highlight", "Highlight on target", "Surligner sur une cible", "Changes colour while you aim at an entity.", "Change de couleur quand vous visez une entité.")
setting("nocturne.module.crosshair.target_color", "Target colour", "Couleur sur cible")

module("hit_color", "Hit Color", "Couleur d'impact", "Changes the red tint of entities that take damage.", "Change la teinte rouge des entités qui subissent des dégâts.")
setting("nocturne.module.hit_color.intensity", "Intensity", "Intensité")
setting("nocturne.module.hit_color.duration", "Duration", "Durée")
setting("nocturne.module.hit_color.on_death", "Keep on death", "Conserver à la mort")

module("toggle_sprint", "Toggle Sprint", "Sprint automatique", "Press sprint once to keep sprinting, like the vanilla toggle option.", "Appuyez une fois sur sprint pour continuer à sprinter, comme l'option vanilla.")

module("armor_status", "Armor Status", "État de l'armure", "Your armour and held item with their durability.", "Votre armure et l'objet tenu avec leur durabilité.")
setting("nocturne.module.armor_status.durability", "Durability", "Durabilité")
setting("nocturne.module.armor_status.show_held", "Held item", "Objet tenu")
setting("nocturne.module.armor_status.colorize", "Colour by wear", "Couleur selon l'usure")

module("combo", "Combo Counter", "Compteur de combo", "Counts consecutive hits you land without being hit back.", "Compte les coups consécutifs portés sans être touché.")
setting("nocturne.module.combo.timeout", "Reset after", "Réinitialiser après")
setting("nocturne.module.combo.show_zero", "Show when zero", "Afficher à zéro")

module("attack_indicator", "Attack Indicator", "Indicateur d'attaque", "Shows the attack cooldown under the crosshair.", "Affiche la recharge d'attaque sous le viseur.")
setting("nocturne.module.attack_indicator.track_color", "Track colour", "Couleur de fond")
setting("nocturne.module.attack_indicator.hide_when_ready", "Hide when ready", "Masquer quand prêt")

module("fullbright", "Fullbright", "Pleine lumière", "Lights up dark areas, like a permanent night vision.", "Éclaire les zones sombres, comme une vision nocturne permanente.")
setting("nocturne.module.fullbright.strength", "Strength", "Intensité")

module("zoom", "Zoom", "Zoom", "Hold a key to zoom in, with smooth transitions.", "Maintenez une touche pour zoomer, avec des transitions fluides.")
setting("nocturne.module.zoom.zoom_key", "Zoom key", "Touche de zoom")
setting("nocturne.module.zoom.factor", "Zoom factor", "Facteur de zoom")
setting("nocturne.module.zoom.smooth", "Smooth", "Fluide")
setting("nocturne.module.zoom.scroll_adjust", "Scroll to adjust", "Ajuster à la molette")
setting("nocturne.module.zoom.reduce_sensitivity", "Reduce sensitivity", "Réduire la sensibilité")
setting("nocturne.module.zoom.cinematic", "Cinematic camera", "Caméra cinématique")

module("nametags", "Custom Nametags", "Noms personnalisés", "Size, background and range of name tags above players and entities.", "Taille, fond et portée des noms au-dessus des joueurs et entités.")
setting("nocturne.module.nametags.custom_background", "Custom background", "Fond personnalisé")
setting("nocturne.module.nametags.distance", "Render distance", "Distance d'affichage")
setting("nocturne.module.nametags.show_own", "Show own name", "Afficher son propre nom", "Visible in third person.", "Visible à la troisième personne.")

module("potion_hud", "Potion HUD", "Effets actifs", "Active effects with their remaining time.", "Effets actifs avec leur durée restante.")
setting("nocturne.module.potion_hud.show_icons", "Icons", "Icônes")
setting("nocturne.module.potion_hud.show_names", "Names", "Noms")
setting("nocturne.module.potion_hud.blink", "Blink when ending", "Clignoter à la fin")
setting("nocturne.module.potion_hud.sort", "Sort by", "Trier par")
setting("nocturne.module.potion_hud.hide_vanilla", "Hide vanilla effects", "Masquer les effets vanilla")

module("direction_hud", "Direction HUD", "Boussole", "A compass strip showing where you are facing.", "Une boussole qui indique votre direction.")
setting("nocturne.module.direction_hud.show_degrees", "Degrees", "Degrés")

module("scoreboard", "Scoreboard", "Tableau des scores", "Restyles the sidebar scoreboard. It only changes how it looks.", "Modifie le style du tableau des scores. Seule l'apparence change.")
setting("nocturne.module.scoreboard.hide_numbers", "Hide red numbers", "Masquer les nombres rouges")
setting("nocturne.module.scoreboard.title_background", "Title background", "Fond du titre")
setting("nocturne.module.scoreboard.text_shadow", "Text shadow", "Ombre du texte")
setting("nocturne.module.scoreboard.offset_y", "Vertical offset", "Décalage vertical")

module("particles", "Particles", "Particules", "Reduce or hide particle types to clear up the view.", "Réduit ou masque certaines particules pour dégager la vue.")
setting("nocturne.module.particles.density", "Density", "Densité")
setting("nocturne.module.particles.hide_crits", "Hide critical hits", "Masquer les coups critiques")
setting("nocturne.module.particles.hide_explosions", "Hide explosions", "Masquer les explosions")
setting("nocturne.module.particles.hide_potions", "Hide potion swirls", "Masquer les effets de potion")
setting("nocturne.module.particles.hide_smoke", "Hide smoke", "Masquer la fumée")
setting("nocturne.module.particles.hide_weather", "Hide rain splashes", "Masquer les éclaboussures de pluie")

module("time_display", "Time Display", "Heure du jeu", "In-game time of day, or your local time.", "L'heure du jeu, ou votre heure locale.")
setting("nocturne.module.time_display.source", "Source", "Source")
setting("nocturne.module.time_display.show_day", "Day number", "Numéro du jour")

module("coordinates", "Coordinates", "Coordonnées", "Your position, facing and optionally biome.", "Votre position, direction et éventuellement le biome.")
setting("nocturne.module.coordinates.decimals", "Decimals", "Décimales")
setting("nocturne.module.coordinates.facing", "Facing", "Direction")
setting("nocturne.module.coordinates.biome", "Biome", "Biome")
setting("nocturne.module.coordinates.nether_coords", "Nether/Overworld conversion", "Conversion Nether/Surface")

module("fps", "FPS", "FPS", "Frames per second.", "Images par seconde.")
module("ping", "Ping", "Ping", "Latency to the server, as reported by the server.", "Latence vers le serveur, telle que le serveur l'indique.")
module("clock", "Clock", "Horloge", "Your computer's local time.", "L'heure locale de votre ordinateur.")
setting("nocturne.module.clock.24h", "24-hour clock", "Format 24 heures")
setting("nocturne.module.time_display.24h", "24-hour clock", "Format 24 heures")
setting("nocturne.module.clock.seconds", "Seconds", "Secondes")
setting("nocturne.module.clock.date", "Date", "Date")
module("screenshots", "Screenshot Manager", "Captures d'écran", "Browse and open your screenshots without leaving the game.", "Parcourez et ouvrez vos captures sans quitter le jeu.")

# --------------------------------------------------------------------------- 1.0.2 visuals
module("cs_knives", "CS Knives", "Couteaux CS", "Swords in your hand become CS knives, with their original draw, inspect, slash and stab animations, held by your own arm. Only you see them.", "Les épées en main deviennent des couteaux CS, avec leurs animations d'origine (sortie, inspection, coups, estoc), tenus par votre propre bras. Vous seul les voyez.")
setting("nocturne.module.cs_knives.knife", "Knife", "Couteau")
setting("nocturne.module.cs_knives.skin", "Colour", "Couleur")
setting("nocturne.module.cs_knives.inspect_key", "Inspect key", "Touche d'inspection", "Hold it with the Butterfly to keep flipping.", "Maintenez-la avec le Butterfly pour enchaîner les flips.")
setting("nocturne.module.cs_knives.size", "Size", "Taille")
setting("nocturne.module.cs_knives.speed", "Animation speed", "Vitesse des animations")
setting("nocturne.module.cs_knives.sounds", "CS sounds", "Sons CS")
setting("nocturne.module.cs_knives.volume", "Volume", "Volume")
setting("nocturne.module.cs_knives.trail", "Blade trail", "Traînée de lame")
setting("nocturne.module.cs_knives.trail_color", "Trail colour", "Couleur de la traînée")
setting("nocturne.module.cs_knives.trail_life", "Trail length", "Longueur de la traînée")
enum("csknife", {"karambit": ("Karambit", "Karambit"), "butterfly": ("Butterfly", "Butterfly"), "bayonet": ("Bayonet", "Baïonnette"),
                 "bowie": ("Bowie", "Bowie"), "classic": ("Classic", "Classique"), "m9_bayonet": ("M9 Bayonet", "Baïonnette M9"),
                 "flip": ("Flip", "Flip"), "gut": ("Gut", "Gut"), "huntsman": ("Huntsman", "Huntsman"), "falchion": ("Falchion", "Falchion"),
                 "shadow_daggers": ("Shadow Daggers", "Shadow Daggers"), "navaja": ("Navaja", "Navaja"), "stiletto": ("Stiletto", "Stiletto"),
                 "ursus": ("Ursus", "Ursus"), "talon": ("Talon", "Talon"), "skeleton": ("Skeleton", "Skeleton"), "nomad": ("Nomad", "Nomad"),
                 "paracord": ("Paracord", "Paracord"), "survival": ("Survival", "Survie"), "kukri": ("Kukri", "Kukri"),
                 "default_ct": ("CT knife", "Couteau CT"), "default_t": ("T knife", "Couteau T")})
enum("knifeskin", {"factory": ("Factory", "D'usine"), "amethyst_marble": ("Amethyst Marble", "Marbre améthyste"), "blackout": ("Blackout", "Blackout"),
                   "solar_fade": ("Solar Fade", "Fade solaire"), "damascus": ("Damascus", "Damas"), "carbon_weave": ("Carbon Weave", "Fibre de carbone"),
                   "crimson_web": ("Crimson Web", "Toile cramoisie"), "aurora": ("Aurora", "Aurore"), "porcelain": ("Porcelain", "Porcelaine"),
                   "circuit": ("Circuit", "Circuit"), "obsidian_gold": ("Obsidian Gold", "Obsidienne dorée"), "ice_fracture": ("Ice Fracture", "Glace fracturée"),
                   "bronze_patina": ("Bronze Patina", "Patine bronze"), "ember": ("Ember", "Braise")})

module("reflections", "Reflections", "Reflets", "Flat ground reflects the world like wet stone, with light ripples, stronger in the rain.", "Le sol plat reflète le monde comme de la pierre mouillée, avec de légères ondulations, plus fortes sous la pluie.")
setting("nocturne.module.reflections.strength", "Strength", "Intensité")
setting("nocturne.module.reflections.ripples", "Ripples", "Ondulations")
setting("nocturne.module.reflections.distance", "Distance", "Distance")

module("jump_circles", "Jump Effects", "Effets de saut", "A ring of light, petals, butterflies, a galaxy... when you jump. Other Nocturne players see yours.", "Un anneau de lumière, des pétales, des papillons, une galaxie... quand vous sautez. Les autres joueurs Nocturne voient le vôtre.")
setting("nocturne.module.jump_circles.color_source", "Colour", "Couleur")
setting("nocturne.module.jump_circles.color", "Custom colour", "Couleur personnalisée")
setting("nocturne.module.jump_circles.size", "Size", "Taille")
setting("nocturne.module.jump_circles.duration", "Duration", "Durée")
setting("nocturne.module.jump_circles.on_landing", "On landing", "À l'atterrissage")
module("trails", "Trails", "Traînée", "A ribbon of light follows you and fades behind you.", "Un ruban de lumière te suit et s'efface derrière toi.")
setting("nocturne.module.trails.color_source", "Colour", "Couleur")
setting("nocturne.module.trails.color", "Custom colour", "Couleur personnalisée")
setting("nocturne.module.trails.length", "Length (seconds)", "Longueur (secondes)")
setting("nocturne.module.trails.height", "Height", "Hauteur")
enum("colorsource", {"theme": ("Theme", "Thème"), "custom": ("Custom", "Personnalisée")})

module("fireflies", "Fireflies", "Lucioles", "Small lights drift around you at night. Pure decoration, only you see them.", "De petites lumières flottent autour de vous la nuit. Pure décoration, vous seul les voyez.")
setting("nocturne.module.fireflies.when", "When", "Quand")
setting("nocturne.module.fireflies.palette", "Colour", "Couleur")
setting("nocturne.module.fireflies.color", "Custom colour", "Couleur personnalisée")
setting("nocturne.module.fireflies.count", "Count", "Nombre")
setting("nocturne.module.fireflies.radius", "Radius", "Rayon")
enum("when", {"night": ("At night", "La nuit"), "always": ("Always", "Toujours")})
enum("palette", {"firefly": ("Firefly", "Luciole"), "theme": ("Theme", "Thème"), "custom": ("Custom", "Personnalisée")})

module("now_playing", "Spotify HUD", "HUD Spotify", "Cover, title, artist and progress of the song playing in Spotify (Windows). Read-only.", "Pochette, titre, artiste et progression du morceau en cours sur Spotify (Windows). Lecture seule.")
setting("nocturne.module.now_playing.source", "Source", "Source")
setting("nocturne.module.now_playing.show_art", "Cover", "Pochette")
setting("nocturne.module.now_playing.show_progress", "Progress", "Progression")
setting("nocturne.module.now_playing.hide_when_paused", "Hide when paused", "Masquer en pause")
enum("source", {"spotify": ("Spotify", "Spotify"), "any_player": ("Any player", "Tout lecteur")})

# --------------------------------------------------------------------------- translations that were missing
module("block_outline", "Block Outline", "Contour de bloc", 'An animated 3D selector on the block you look at: sculpted corners, orbit rings and a reticle on the face.', 'Un sélecteur 3D animé sur le bloc visé : coins sculptés, anneaux orbitaux et réticule sur la face.')
setting("nocturne.module.block_outline.style", 'Style', 'Style')
setting("nocturne.module.block_outline.rainbow", 'Rainbow', 'Arc-en-ciel')
setting("nocturne.module.block_outline.color", 'Colour', 'Couleur')
setting("nocturne.module.block_outline.accent_color", 'Accent colour', "Couleur d'accent")
setting("nocturne.module.block_outline.glow", 'Glow', 'Lueur')
setting("nocturne.module.block_outline.scale", 'Detail scale', 'Taille des détails')
setting("nocturne.module.block_outline.spacing", 'Spacing', 'Espacement')
setting("nocturne.module.block_outline.selector_opacity", 'Opacity', 'Opacité')
setting("nocturne.module.block_outline.animation", 'Animation', 'Animation')
setting("nocturne.module.block_outline.animation_speed", 'Animation speed', "Vitesse d'animation")
setting("nocturne.module.block_outline.transitions", 'Transitions', 'Transitions')
setting("nocturne.module.block_outline.face_marker", 'Face marker', 'Marqueur de face')
setting("nocturne.module.block_outline.orbit_rings", 'Orbit rings', 'Anneaux orbitaux')
setting("nocturne.module.block_outline.sparkles", 'Sparkles', 'Étincelles')
setting("nocturne.module.block_outline.thickness", "Thickness", "Épaisseur")
add("nocturne.menu.accounts", "Accounts", "Comptes")
add("nocturne.menu.accounts.desc", "Switch between Microsoft and offline accounts.", "Changer de compte Microsoft ou crack.")
add("nocturne.accounts.title", "Accounts", "Comptes")
add("nocturne.accounts.current", "Playing as %s", "Connecté : %s")
add("nocturne.accounts.type.microsoft", "Microsoft", "Microsoft")
add("nocturne.accounts.type.offline", "Offline", "Crack")
add("nocturne.accounts.reload", "Reload session", "Recharger la session")
add("nocturne.accounts.use", "Use", "Utiliser")
add("nocturne.accounts.active", "Active", "Actif")
add("nocturne.accounts.remove", "Remove", "Supprimer")
add("nocturne.accounts.empty", "No saved account yet.", "Aucun compte enregistré.")
add("nocturne.accounts.add_microsoft", "Add a Microsoft account", "Ajouter un compte Microsoft")
add("nocturne.accounts.offline_placeholder", "Offline username", "Pseudo crack")
add("nocturne.accounts.add_offline", "Add", "Ajouter")
add("nocturne.accounts.code", "Go to %s and enter this code:", "Va sur %s et entre ce code :")
add("nocturne.accounts.copy", "Copy code", "Copier le code")
add("nocturne.accounts.open", "Open page", "Ouvrir la page")
add("nocturne.accounts.waiting", "Signing in…", "Connexion en cours…")
add("nocturne.accounts.done", "Now playing as %s", "Connecté en tant que %s")
add("nocturne.accounts.hint", "Reload session fixes \"Invalid session\" without restarting the game.", "Recharger la session règle « Session invalide » sans relancer le jeu.")
add("nocturne.accounts.back", "Back", "Retour")
add("nocturne.accounts.error.name", "Offline usernames are 3 to 16 letters, digits or _.", "Un pseudo crack fait 3 à 16 lettres, chiffres ou _.")
add("nocturne.accounts.error.microsoft", "Microsoft refused the sign-in. Try again.", "Microsoft a refusé la connexion. Réessaie.")
add("nocturne.accounts.error.expired", "Sign-in expired: add the account again.", "Connexion expirée : ajoute le compte à nouveau.")
add("nocturne.accounts.error.xbox", "Xbox Live refused the sign-in. Try again later.", "Xbox Live a refusé la connexion. Réessaie plus tard.")
add("nocturne.accounts.error.no_xbox", "This Microsoft account has no Xbox profile: create one on xbox.com first.", "Ce compte Microsoft n'a pas de profil Xbox : crée-le d'abord sur xbox.com.")
add("nocturne.accounts.error.child", "Child account: an adult must allow it in Microsoft Family.", "Compte enfant : un adulte doit l'autoriser dans Microsoft Family.")
add("nocturne.accounts.error.minecraft", "Minecraft services refused the sign-in. Try again later.", "Les serveurs Minecraft ont refusé la connexion. Réessaie plus tard.")
add("nocturne.accounts.error.no_minecraft", "This account does not own Minecraft Java.", "Ce compte ne possède pas Minecraft Java.")
add("nocturne.accounts.error.network", "Network error: check your connection.", "Erreur réseau : vérifie ta connexion.")
setting("nocturne.module.easy_villager", "Easy Villager", "Easy Villager")
setting("nocturne.module.easy_villager.desc", "A details panel, highlights, search and Quick Trade on the villager trading screen. Uses only what the trading screen shows.", "Panneau de détails, surbrillance, recherche et échange rapide dans l'écran de commerce des villageois. Utilise seulement ce qu'affiche l'écran de commerce.")
setting("nocturne.module.easy_villager.trade_helper", "Trade Helper", "Assistant d'échange")
setting("nocturne.module.easy_villager.extra_info", "Extra info", "Infos supplémentaires")
setting("nocturne.module.easy_villager.panel_side", "Panel side", "Côté du panneau")
setting("nocturne.module.easy_villager.highlights", "Visual indicators", "Indicateurs visuels")
setting("nocturne.module.easy_villager.smart_trade", "Smart Trade", "Analyse des échanges")
setting("nocturne.module.easy_villager.search", "Trade Search", "Recherche d'échanges")
setting("nocturne.module.easy_villager.quick_trade", "Quick Trade", "Échange rapide")
setting("nocturne.module.easy_villager.quick_trade_key", "Quick Trade key", "Touche d'échange rapide")
setting("nocturne.module.easy_villager.quick_trade_repeat", "Repeat while held", "Répéter en maintenant")
setting("nocturne.module.easy_villager.repeat_delay", "Repeat delay (ticks)", "Délai de répétition (ticks)")
setting("nocturne.enum.panelside.right", "Right", "Droite")
setting("nocturne.enum.panelside.left", "Left", "Gauche")
setting("nocturne.easy_villager.search", "Search trades", "Rechercher un échange")
setting("nocturne.easy_villager.search_hint", "Search…", "Rechercher…")
setting("nocturne.easy_villager.results", "%s found", "%s trouvé(s)")
setting("nocturne.easy_villager.no_results", "No match", "Aucun résultat")
setting("nocturne.easy_villager.pick_trade", "Click a trade or hover one to see its details.", "Clique sur un échange ou survole-le pour voir ses détails.")
setting("nocturne.easy_villager.available", "Available", "Disponible")
setting("nocturne.easy_villager.sold_out", "Sold out", "Épuisé")
setting("nocturne.easy_villager.price", "Price: %s", "Prix : %s")
setting("nocturne.easy_villager.discount", "Discount: -%s", "Réduction : -%s")
setting("nocturne.easy_villager.markup", "Price raised: +%s", "Prix augmenté : +%s")
setting("nocturne.easy_villager.stock", "Stock: %s / %s trades", "Stock : %s / %s échanges")
setting("nocturne.easy_villager.unit_price", "Unit price: %s %s", "Prix unitaire : %s %s")
setting("nocturne.easy_villager.possible", "Possible now: up to %s", "Possible : jusqu'à %s")
setting("nocturne.easy_villager.total_cost", "Total cost: %s", "Coût total : %s")
setting("nocturne.easy_villager.total_result", "You get: %s", "Résultat : %s")
setting("nocturne.easy_villager.estimate", "Estimate from your inventory: a full inventory or a restock can change it.", "Estimation d'après ton inventaire : un inventaire plein ou un réapprovisionnement peut la changer.")
module("auto_update", "Auto Update", "Mise à jour auto", "Downloads new Nocturne versions from GitHub and installs them when you close the game. Not used with the Nocturne launcher, which updates the mod itself.", "Télécharge les nouvelles versions de Nocturne depuis GitHub et les installe quand tu fermes le jeu. Inutile avec le launcher Nocturne, qui met déjà le mod à jour.")
setting("nocturne.auto_update.ready", "Version %s downloaded. Restart the game to install it.", "Version %s téléchargée. Relance le jeu pour l'installer.")
module('map_preview', 'Map Preview', 'Aperçu des cartes', 'Filled maps show their picture in the tooltip.', "Les cartes remplies affichent leur image dans l'infobulle.")
setting("nocturne.module.map_preview.size", 'Size', 'Taille')
module('durability', 'Durability', 'Durabilité', 'Durability as numbers in tooltips and a warning when the item in hand is about to break.', "Durabilité en chiffres dans les infobulles et alerte quand l'objet en main va casser.")
setting("nocturne.module.durability.tooltip", 'Tooltip', 'Infobulle')
setting("nocturne.module.durability.warning", 'Low durability warning', 'Alerte durabilité faible')
setting("nocturne.module.durability.threshold", 'Warn below', 'Alerter sous')
setting("nocturne.module.durability.sound", 'Sound', 'Son')
module('tps', 'TPS', 'TPS', 'Estimated server ticks per second, from the time the server sends.', "Ticks par seconde estimés du serveur, d'après l'heure qu'il envoie.")
setting('nocturne.durability.low', '%s is about to break (%s left)!', '%s va casser (%s restants) !')
setting('nocturne.hud.label.tps', 'TPS', 'TPS')
module('waypoints', 'Waypoints', 'Points de passage', 'Named points shown in the world with their distance, plus a point where you last died. /waypoint add, remove, list, clear.', 'Points nommés affichés dans le monde avec leur distance, et un point là où tu es mort. /waypoint add, remove, list, clear.')
setting("nocturne.module.waypoints.add_key", 'Add waypoint key', 'Touche ajouter un point')
setting("nocturne.module.waypoints.death_point", 'Death point', 'Point de mort')
setting("nocturne.module.waypoints.show_distance", 'Show distance', 'Afficher la distance')
setting("nocturne.module.waypoints.max_distance", 'Max distance', 'Distance max')
setting("nocturne.module.waypoints.label_scale", 'Label size', 'Taille des étiquettes')
module('better_chat', 'Better Chat', 'Chat amélioré', 'Timestamps (click one to copy the message), repeated messages stacked and a longer history.', 'Heure des messages (clic pour copier), messages répétés regroupés et historique plus long.')
setting("nocturne.module.better_chat.timestamps", 'Timestamps', 'Heure des messages')
setting("nocturne.module.better_chat.stack", 'Stack repeats', 'Regrouper les répétitions')
setting("nocturne.module.better_chat.history", 'History size', "Taille de l'historique")
setting('nocturne.waypoints.added', 'Waypoint "%s" added at %s %s %s.', 'Point « %s » ajouté en %s %s %s.')
setting('nocturne.waypoints.removed', 'Waypoint "%s" removed.', 'Point « %s » supprimé.')
setting('nocturne.waypoints.unknown', 'No waypoint named "%s".', 'Aucun point nommé « %s ».')
setting('nocturne.waypoints.none', 'No waypoints here.', 'Aucun point ici.')
setting('nocturne.waypoints.list', '%s waypoint(s):', '%s point(s) :')
setting('nocturne.waypoints.cleared', 'Waypoints cleared.', 'Points supprimés.')
setting('nocturne.waypoints.disabled', 'Turn on the Waypoints module first.', "Active d'abord le module Points de passage.")
module('no_pumpkin', 'No Pumpkin Overlay', 'Sans voile de citrouille', 'Hides the view mask of a worn carved pumpkin.', 'Masque le voile de la citrouille sculptée portée.')
module('low_shield', 'Low Shield', 'Bouclier bas', 'Draws your shield lower so it covers less of the screen.', "Affiche le bouclier plus bas pour dégager l'écran.")
setting('nocturne.module.low_shield.lower', 'Lower by', 'Abaissement')
module('short_swords', 'Short Swords', 'Épées courtes', 'Shorter swords in your hand. Reach stays the same.', 'Épées plus courtes en main. La portée ne change pas.')
setting('nocturne.module.short_swords.length', 'Length', 'Longueur')
module('no_fog', 'No Fog', 'Sans brouillard', 'Removes or thins the air fog. Lava, powder snow and blindness are unchanged.', "Retire ou réduit le brouillard de l'air. Lave, neige poudreuse et cécité inchangées.")
setting('nocturne.module.no_fog.amount', 'Fog left', 'Brouillard restant')
module('clear_water', 'Clear Water', 'Eau claire', 'See farther under water.', "Voir plus loin sous l'eau.")
setting('nocturne.module.clear_water.visibility', 'Visibility', 'Visibilité')
setting('nocturne.module.clear_water.hide_overlay', 'Hide water overlay', "Masquer le voile d'eau")
module('custom_time', 'Custom Time', 'Heure personnalisée', 'Shows the sky at a chosen hour. Only you see it.', "Affiche le ciel à l'heure choisie. Vous seul le voyez.")
setting('nocturne.module.custom_time.hour', 'Hour', 'Heure')
module('custom_weather', 'Custom Weather', 'Météo personnalisée', "Your own weather. The server's weather is untouched.", 'Votre propre météo. Celle du serveur ne change pas.')
setting('nocturne.module.custom_weather.weather', 'Weather', 'Météo')
module('transparent_gui', 'Transparent GUI', 'Interface transparente', 'See through inventories and containers.', 'Voir à travers les inventaires et les coffres.')
setting('nocturne.module.transparent_gui.opacity', 'Opacity', 'Opacité')
module('dark_inventory', 'Dark Inventory', 'Inventaire sombre', 'Dark inventories and containers.', 'Inventaires et coffres sombres.')
setting('nocturne.module.dark_inventory.brightness', 'Brightness', 'Luminosité')
module('clean_containers', 'Clean Containers', 'Coffres épurés', 'Removes titles and the dimmed backdrop from containers.', 'Retire les titres et le fond assombri des coffres.')
setting('nocturne.module.clean_containers.hide_titles', 'Hide titles', 'Masquer les titres')
setting('nocturne.module.clean_containers.hide_dim', 'No dimmed backdrop', 'Sans fond assombri')
module('armor_bar', 'Armor Bar', "Barre d'armure", 'Recolours or hides the armour bar above your hearts.', "Recolore ou masque la barre d'armure au-dessus des cœurs.")
setting('nocturne.module.armor_bar.color', 'Colour', 'Couleur')
setting('nocturne.module.armor_bar.opacity', 'Opacity', 'Opacité')
setting('nocturne.module.armor_bar.hide', 'Hide the bar', 'Masquer la barre')
module('clear_glass', 'Clear Glass', 'Vitres claires', 'Glass with a thin frame and a faint tint. Reloads resources when switched.', 'Verre à cadre fin et teinte légère. Recharge les ressources au changement.')
module('totem_style', 'Totem Texture', 'Texture du totem', 'Gives the Totem of Undying a Nocturne look. Reloads resources when switched.', "Donne au totem d'immortalité un style Nocturne. Recharge les ressources au changement.")
setting('nocturne.module.totem_style.style', 'Style', 'Style')
enum("style", {"moon": ("Moon", "Lune"), "gem": ("Gem", "Gemme")})
setting('nocturne.module.low_fire.hide_fire', 'Hide fire completely', 'Masquer entièrement le feu')
setting('nocturne.module.better_chat.background', 'Background opacity', 'Opacité du fond')
setting('nocturne.better_chat.copy', 'Click to copy', 'Clic pour copier')
module('hit_particles', 'Hit Particles', 'Particules de coup', 'Themed particle bursts and a shockwave when you hit an entity.', 'Gerbes de particules à thème et onde de choc quand tu frappes une entité.')
setting("nocturne.module.hit_particles.style", 'Style', 'Style')
setting("nocturne.module.hit_particles.amount", 'Amount', 'Quantité')
setting("nocturne.module.hit_particles.size", 'Size', 'Taille')
setting("nocturne.module.hit_particles.lifetime", 'Lifetime', 'Durée')
setting("nocturne.module.hit_particles.spread", 'Spread', 'Dispersion')
setting("nocturne.module.hit_particles.rainbow", 'Rainbow', 'Arc-en-ciel')
setting("nocturne.module.hit_particles.color", 'Colour', 'Couleur')
setting("nocturne.module.hit_particles.glow", 'Glow', 'Lueur')
setting("nocturne.module.hit_particles.shockwave", 'Shockwave', 'Onde de choc')
module('crystal_pulse', 'Crystal Pulse', 'Pulsation de cristal', 'Soft halos on nearby end crystals and a light ripple when one explodes.', "Halos doux sur les cristaux de l'End proches et onde lumineuse quand l'un explose.")
setting("nocturne.module.crystal_pulse.tone", 'Tone', 'Teinte')
setting("nocturne.module.crystal_pulse.style", 'Style', 'Style')
setting("nocturne.module.crystal_pulse.intensity", 'Intensity', 'Intensité')
setting("nocturne.module.crystal_pulse.size", 'Size', 'Taille')
setting("nocturne.module.crystal_pulse.halos", 'Crystal halos', 'Halos des cristaux')
setting("nocturne.module.crystal_pulse.focus", 'Crosshair focus', 'Focus du viseur')
setting("nocturne.module.crystal_pulse.impacts", 'Impact waves', "Ondes d'impact")
setting("nocturne.module.crystal_pulse.clean_explosions", 'Clean explosions', 'Explosions épurées')
setting("nocturne.module.crystal_pulse.lifetime", 'Fade time', 'Durée du fondu')
setting("nocturne.module.crystal_pulse.spread", 'Wave size', "Taille de l'onde")
setting("nocturne.module.crystal_pulse.shards", 'Crystal shards', 'Éclats de cristal')
setting("nocturne.module.crystal_pulse.range", 'Render distance', "Distance d'affichage")
module('animations', 'Animations', 'Animations', 'Shape and timing of the first-person swing.', 'Forme et rythme du coup en première personne.')
setting("nocturne.module.animations.swing_motion", 'Swing motion', 'Mouvement du coup')
setting("nocturne.module.animations.swing_style", 'Swing curve', 'Courbe du coup')
setting("nocturne.module.animations.swing_force", 'Swing force', 'Force du coup')
setting("nocturne.module.animations.swing_arc", 'Swing arc', 'Arc du coup')
setting("nocturne.module.animations.pitch_movement", 'Pitch movement', 'Inclinaison')
setting("nocturne.module.animations.no_reequip", 'No re-equip', 'Pas de rééquipement')
enum('hitstyle', {'sparks': ('Sparks', 'Étincelles'), 'hearts': ('Hearts', 'Cœurs'), 'lightning': ('Lightning', 'Éclairs'), 'sixty_seven': ('67', '67')})
enum('crystaltone', {'opal': ('Opal', 'Opale'), 'amethyst': ('Amethyst', 'Améthyste'), 'glacier': ('Glacier', 'Glacier'), 'rose': ('Rose', 'Rose'), 'ember': ('Ember', 'Braise')})
enum('crystalstyle', {'halo': ('Halo', 'Halo'), 'orbit': ('Orbit', 'Orbite'), 'minimal': ('Minimal', 'Minimal')})
enum('swingstyle', {'vanilla': ('Linear', 'Linéaire'), 'smooth': ('Smooth', 'Douce'), 'snappy': ('Snappy', 'Vive'), 'heavy': ('Heavy', 'Lourde')})
enum('swingmotion', {'vanilla': ('Vanilla', 'Vanilla'), 'compact': ('Compact', 'Compact'), 'rotate': ('Rotate', 'Rotation'), 'static': ('Static', 'Statique')})
enum('selectorstyle', {'prism': ('Prism', 'Prisme'), 'orbit': ('Orbit', 'Orbite'), 'focus': ('Focus', 'Focus')})
enum('selectoranimation', {'orbit': ('Orbit', 'Orbite'), 'pulse': ('Pulse', 'Pulsation'), 'gradient_flow': ('Gradient flow', 'Dégradé fluide'), 'static': ('Static', 'Statique')})
module("low_fire", "Low Fire", "Feu bas", "Lowers and fades the fire overlay, and softens the hurt camera shake.", "Abaisse et atténue le feu à l'écran, et adoucit la secousse de dégâts.")
setting("nocturne.module.low_fire.fire_height", "Fire height", "Hauteur du feu")
setting("nocturne.module.low_fire.fire_opacity", "Fire opacity", "Opacité du feu")
setting("nocturne.module.low_fire.hurt_cam", "Hurt camera shake", "Secousse de dégâts")
module("item_counter", "Item Counter", "Compteur d'objets", "How many arrows, pearls, golden apples, potions, totems and blocks you carry.", "Nombre de flèches, perles, pommes dorées, potions, totems et blocs que vous portez.")
setting("nocturne.module.item_counter.hide_empty", "Hide empty", "Masquer les vides")
for kind, en, fr in [("arrows", "Arrows", "Flèches"), ("pearls", "Ender pearls", "Perles de l'Ender"), ("gapples", "Golden apples", "Pommes dorées"),
                     ("potions", "Potions", "Potions"), ("totems", "Totems", "Totems"), ("blocks", "Blocks", "Blocs")]:
    setting(f"nocturne.module.item_counter.show_{kind}", en, fr)
enum("themepreset", {"azure": ("Azure", "Azur"), "forest": ("Forest", "Forêt"), "midnight_gold": ("Midnight Gold", "Or de minuit"),
                     "royal": ("Royal", "Royal"), "arctic": ("Arctic", "Arctique"), "obsidian": ("Obsidian", "Obsidienne")})
setting("nocturne.appearance.ambient_mode", "Ambient colours", "Couleurs ambiantes")
enum("ambientmode", {"theme": ("Theme", "Thème"), "custom": ("Custom", "Personnalisées"), "two_color": ("Two colours", "Deux couleurs")})
setting("nocturne.appearance.ambient_primary", "Primary light", "Lumière principale")
setting("nocturne.appearance.ambient_secondary", "Secondary light", "Lumière secondaire")
setting("nocturne.appearance.ambient_opacity", "Light opacity", "Opacité de la lumière")
setting("nocturne.appearance.ambient_radius", "Light size", "Taille de la lumière")
setting("nocturne.appearance.ambient_animation", "Animated light", "Lumière animée")
setting("nocturne.appearance.toggle_style", "Toggle style", "Style des interrupteurs")
enum("togglestyle", {"modern": ("Modern", "Moderne"), "classic": ("Classic", "Classique")})
setting("nocturne.appearance.see_through", "See-through menu", "Menu transparent")
setting("nocturne.preferences.hud_chat_editing", "Edit the HUD from the chat", "Modifier le HUD depuis le chat")


# Ported from Nocturne Client 1.1 (WalksyLib menu keybind)
add("key.nocturne.open_menu", "Open Nocturne Client Menu", "Ouvrir le menu Nocturne Client")
add("category.nocturne", "Nocturne Client", "Nocturne Client")


# HUD readouts of the modular HUD ported from Nocturne Client 1.1
add("nocturne.hud.armor_points", "armor", "armure")
add("nocturne.hud.no_combo", "No combo", "Pas de combo")
add("nocturne.hud.combo", "Combo %s", "Combo %s")
add("nocturne.hud.combo_one", "%s hit", "%s coup")
add("nocturne.hud.playtime", "Playtime %s", "Temps de jeu %s")
add("nocturne.hud.reach", "Reach %s", "Portée %s")
add("nocturne.hud.singleplayer", "Singleplayer", "Solo")
add("nocturne.hud.sprinting", "Sprinting", "Sprint")
add("nocturne.hud.sprinting_toggled", "Sprinting (toggled)", "Sprint (toggle)")
add("nocturne.hud.sneaking", "Sneaking", "Accroupi")
add("nocturne.hud.sneaking_toggled", "Sneaking (toggled)", "Accroupi (toggle)")
add("nocturne.perf.advice.low_fps", "Low FPS: lower video settings", "FPS bas : baisse les réglages vidéo")
add("nocturne.perf.advice.stutter", "Stutter: close apps, give more RAM", "Saccades : ferme les applis, donne plus de RAM")
add("nocturne.perf.advice.far_view", "Low FPS: lower render distance", "FPS bas : baisse la distance de rendu")


# --------------------------------------------------------------------------- ported from Nocturne Client 1.1
module("death_animations", "Death Animations", "Animations de mort", "Cinematic 3D death sequences when a player dies.", "Séquences de mort cinématiques en 3D quand un joueur meurt.")
setting("nocturne.module.death_animations.animation", "Animation", "Animation")
setting("nocturne.module.death_animations.random", "Random animation", "Animation aléatoire")
setting("nocturne.module.death_animations.speed", "Speed", "Vitesse")
module("aura", "Aura", "Aura", "An animated aura around you or other players.", "Une aura animée autour de vous ou des autres joueurs.")
setting("nocturne.module.aura.style", "Style", "Style")
setting("nocturne.module.aura.color", "Colour", "Couleur")
setting("nocturne.module.aura.target", "Players", "Joueurs")
setting("nocturne.module.aura.first_person", "Show in first person", "Visible en première personne")
module("emotes", "Emotes", "Emotes", "Hold the wheel key, point at an emote and release to play it. Sneak to stop. Also /emote.", "Maintenez la touche de la roue, visez une emote et relâchez pour la jouer. Accroupissez-vous pour l'arrêter. Aussi /emote.")
setting("nocturne.module.emotes.wheel_key", "Wheel key", "Touche de la roue")
setting("nocturne.module.emotes.hold_to_choose", "Release to play", "Relâcher pour jouer", "Off: the key opens the wheel and you click an emote.", "Désactivé : la touche ouvre la roue et vous cliquez sur une emote.")
add("nocturne.emote_wheel.title", "Emotes", "Emotes")
add("nocturne.emote_wheel.stop", "Stop", "Arrêter")
add("nocturne.emote_wheel.playing", "Playing", "En cours")
add("nocturne.emote_wheel.hint_hold", "Point at an emote and release  ·  Right click to cancel", "Visez une emote et relâchez  ·  Clic droit pour annuler")
add("nocturne.emote_wheel.page", "Page %s / %s  ·  Scroll to switch", "Page %s / %s  ·  Molette pour changer")
add("nocturne.emote_wheel.hint_click", "Click an emote  ·  Esc to close", "Cliquez sur une emote  ·  Échap pour fermer")
setting("nocturne.module.emotes.sneak_to_stop", "Sneak to stop", "S'accroupir pour arrêter")
setting("nocturne.module.emotes.wheelie", "Sprint wheelie", "Wheelie en sprint")
module("enchant_glint", "Enchant Glint", "Reflets d'enchantement", "Custom textures, tint and bloom for the enchantment glint.", "Textures, teinte et halo personnalisés pour le reflet d'enchantement.")
setting("nocturne.module.enchant_glint.target", "Applies to", "S'applique à")
setting("nocturne.module.enchant_glint.item_style", "Item glint", "Reflet des objets")
setting("nocturne.module.enchant_glint.armor_style", "Armour glint", "Reflet de l'armure")
setting("nocturne.module.enchant_glint.tint", "Colour tint", "Teinte")
setting("nocturne.module.enchant_glint.tint_color", "Tint colour", "Couleur de la teinte")
setting("nocturne.module.enchant_glint.intensity", "Intensity", "Intensité")
setting("nocturne.module.enchant_glint.bloom", "Bloom", "Halo")
module("freelook", "Freelook", "Vue libre", "Hold Left Alt to look around without turning.", "Maintenez Alt gauche pour regarder autour sans tourner.")
setting("nocturne.module.freelook.toggle_mode", "Toggle instead of hold", "Basculer au lieu de maintenir")
module("motion_blur", "Motion Blur", "Flou de mouvement", "Blurs the image when the camera moves.", "Floute l'image quand la caméra bouge.")
setting("nocturne.module.motion_blur.strength", "Strength", "Intensité")
module("viewmodel", "Viewmodel", "Position de la main", "Moves, rotates and scales the item in your hand.", "Déplace, tourne et redimensionne l'objet en main.")
for k, en, fr in [("x", "Left / right", "Gauche / droite"), ("y", "Height", "Hauteur"), ("z", "Depth", "Profondeur"), ("scale", "Scale", "Taille"),
                  ("pitch", "Pitch", "Tangage"), ("yaw", "Yaw", "Lacet"), ("roll", "Roll", "Roulis"), ("offhand", "Apply to off hand", "Appliquer à la main secondaire")]:
    setting(f"nocturne.module.viewmodel.{k}", en, fr)
module("custom_fov", "Custom FOV", "FOV personnalisé", "Field of view beyond the vanilla slider.", "Champ de vision au-delà du curseur vanilla.")
setting("nocturne.module.custom_fov.fov", "FOV", "FOV")
setting("nocturne.module.custom_fov.no_dynamic", "Disable dynamic FOV", "Désactiver le FOV dynamique")
module("saturation", "Saturation", "Saturation", "Makes the world's colours more or less vivid.", "Rend les couleurs du monde plus ou moins vives.")
setting("nocturne.module.saturation.level", "Level", "Niveau")
module("swing_speed", "Swing Speed", "Vitesse de frappe", "Speed of the arm swing animation.", "Vitesse de l'animation du bras.")
setting("nocturne.module.swing_speed.multiplier", "Speed", "Vitesse")
module("noir_tags", "Noir Tags", "Noir Tags", "Nocturne ranks next to member names, and their capes.", "Grades Nocturne à côté du nom des membres, et leurs capes.")
setting("nocturne.module.noir_tags.tags", "Rank tags", "Grades")
setting("nocturne.module.noir_tags.capes", "Capes", "Capes")
module("spotify_hud", "Spotify HUD", "Spotify HUD", "The playing song with synced lyrics, on a card and floating in 3D around you.", "Le morceau en cours avec paroles synchronisées, sur une carte et flottant en 3D autour de vous.")
for k, en, fr in [("card", "Show the card", "Afficher la carte"), ("position", "Card position", "Position de la carte"), ("scale", "Card size", "Taille de la carte"),
                  ("progress", "Progress bar", "Barre de progression"), ("card_lyrics", "Lyrics on the card", "Paroles sur la carte"),
                  ("world_lyrics", "3D lyrics", "Paroles en 3D"), ("lyrics_color", "Lyrics colour", "Couleur des paroles"),
                  ("lyrics_animation", "Lyrics animation", "Animation des paroles"), ("lyrics_font", "Lyrics font", "Police des paroles"),
                  ("lyrics_scale", "Lyrics size", "Taille des paroles"), ("glow", "Glow", "Lueur"), ("uppercase", "Uppercase", "Majuscules"),
                  ("follow_player", "Follow the player", "Suivre le joueur")]:
    setting(f"nocturne.module.spotify_hud.{k}", en, fr)
module("modular_hud", "Modular HUD", "HUD modulable", "Extra HUD readouts. Open the chat and drag them to move them.", "Informations HUD supplémentaires. Ouvrez le chat et faites-les glisser pour les déplacer.")
for k, en, fr in [("minimap", "Minimap", "Minicarte"), ("speed", "Speed", "Vitesse"), ("pvpinfo", "PvP info", "Infos PvP"),
                  ("cooldowns", "Cooldowns", "Recharges"), ("itemtracker", "Item pickups", "Objets ramassés"), ("biome", "Biome", "Biome"),
                  ("playtime", "Playtime", "Temps de jeu"), ("server", "Server address", "Adresse du serveur"), ("memory", "Memory", "Mémoire"),
                  ("perf", "Performance", "Performances"), ("packs", "Resource packs", "Packs de ressources"), ("togglestatus", "Sneak / sprint state", "État accroupi / sprint"),
                  ("bossbar", "Boss bar", "Barre de boss")]:
    setting(f"nocturne.module.modular_hud.{k}", en, fr)
module("discord_presence", "Discord Presence", "Statut Discord", "Shows that you play Nocturne on your Discord profile.", "Affiche que vous jouez à Nocturne sur votre profil Discord.")
setting("nocturne.module.discord_presence.show_status", "Show server / status", "Afficher le serveur / statut")
setting("nocturne.module.discord_presence.show_elapsed", "Show elapsed time", "Afficher le temps écoulé")
setting("nocturne.module.crosshair.icon", "Icon crosshair", "Viseur icône")
setting("nocturne.module.crosshair.icon_style", "Icon", "Icône")
setting("nocturne.module.crosshair.icon_color", "Icon colour", "Couleur de l'icône")
setting("nocturne.module.crosshair.icon_scale", "Icon size", "Taille de l'icône")
enum('deathanimationtype', {'classic': ('Classic', 'Classique'), 'gunshot': ('Gunshot Death', 'Mort par balle'), 'crucifixion': ('Crucifixion', 'Crucifixion'), 'collapse': ('Collapse', 'Effondrement'), 'netherite_sword': ('Netherite Sword', 'Épée en netherite'), 'ruby_tree': ('Ruby Tree', 'Arbre de rubis'), 'black_hole': ('Black Hole', 'Trou noir'), 'thunderstorm': ('Thunderstorm', 'Orage'), 'reaper': ('Grim Reaper', 'Faucheuse'), 'evoker': ('Evoker Spell', "Sort d'évocateur"), 'last_cigar': ('The Last Cigar', 'Le dernier cigare'), 'noir_execution': ('Noir Execution', 'Exécution noire'), 'graveyard': ('The Graveyard', 'Le cimetière')})
enum('emotetype', {'none': ('None', 'Aucun'), 'motorcycle': ('80s Chopper Bike', 'Chopper des années 80'), 'wheelchair': ('Wheelchair', 'Fauteuil roulant'), 'electric_scooter': ('Electric Scooter', 'Trottinette électrique'), 'cash_throne': ('The Cash Throne', 'Le trône de billets'), 'russian_roulette': ('Russian Roulette', 'Roulette russe'), 'take_the_l': ('Take the L', 'Take the L'), 'hoppin_dih': ('Hoppin dih', 'Hoppin dih'), 'wizox_ban': ('Wizox ban this guy', 'Wizox ban this guy'), 'farex_pull_my_pearl': ('Farex pull my pearl', 'Farex pull my pearl'), 'twerking': ('Twerking', 'Twerking'), 'jerking_off': ('Jerking off', 'Jerking off'), 'orange_justice': ('Orange justice', 'Orange justice'), 'passinho_do_jamal': ('Passinho do jamal', 'Passinho do jamal'), 'lush_life': ('Lush life', 'Lush life'), 'wholesome_shuffle': ('Drdonutt wholesome moment', 'Drdonutt wholesome moment'),
    'high_five': ('High five', 'High five'), 'fist_bump': ('Fist bump', 'Check'), 'duo_dance': ('Waltz for two', 'Danse à deux'), 'duo_hug': ('Hug', 'Câlin à deux'),
    'piggyback': ('Piggyback', 'Porter sur le dos'), 'rock_paper_scissors': ('Rock paper scissors', 'Pierre-feuille-ciseaux')})
enum('aurastyle', {'glowing_orbs': ('Glowing Orbs', 'Orbes lumineux'), 'galaxy_vortex': ('Galaxy Vortex', 'Vortex galactique'), 'holo_wings': ('Holographic Wings', 'Ailes holographiques'), 'luminous_halo': ('Luminous Halo', 'Halo lumineux'), 'celestial_ribbon': ('Celestial Ribbon', 'Ruban céleste'), 'sakura_slash': ('Sakura & Slash', 'Sakura et lame')})
enum('auracolor', {'crimson': ('Crimson', 'Cramoisi'), 'neon_cyan': ('Neon Cyan', 'Cyan néon'), 'amethyst': ('Amethyst', 'Améthyste'), 'emerald': ('Emerald', 'Émeraude'), 'noir_gold': ('Noir Gold', 'Or noir'), 'rose_pink': ('Rose Pink', 'Rose'), 'ice_blue': ('Ice Blue', 'Bleu glacier'), 'pure_white': ('Pure White', 'Blanc pur'), 'rainbow': ('Rainbow (Chroma)', 'Arc-en-ciel (chroma)'), 'custom': ('Custom (RGB)', 'Personnalisé (RVB)')})
enum('auratargetmode', {'self': ('Self Only', 'Moi uniquement'), 'others': ('Other Players', 'Autres joueurs'), 'all': ('Self & Others', 'Moi et les autres')})
enum('customglintstyle', {'none': ('None', 'Aucun'), 'nocturne_crimson': ('Crimson', 'Cramoisi'), 'cosmic_violet': ('Cosmic Violet', 'Violet cosmique'), 'noir_gold': ('Noir Gold', 'Or noir'), 'crimson_grid': ('Crimson Grid', 'Grille cramoisie'), 'scarlet_blades': ('Scarlet Blades', 'Lames écarlates'), 'molten_flux': ('Molten Flux', 'Flux en fusion'), 'arcane_wisps': ('Arcane Wisps', 'Feux arcaniques'), 'cyber_matrix': ('Cyber Matrix', 'Matrice cyber'), 'azure_surge': ('Azure Surge', 'Vague azur'), 'glitch_core': ('Glitch Core', 'Glitch'), 'seigaiha_wave': ('Seigaiha Wave', 'Vague seigaiha'), 'crimson_haze': ('Crimson Haze', 'Brume cramoisie'), 'prism_spectrum': ('Prism Spectrum', 'Spectre prismatique'), 'disco_pulse': ('Disco Pulse', 'Pulsation disco'), 'heartbreak': ('Heartbreak', 'Cœur brisé'), 'static_signal': ('Static Signal', 'Signal statique'), 'pastel_blossom': ('Pastel Blossom', 'Fleur pastel'), 'violet_dust': ('Violet Dust', 'Poussière violette'), 'frost_weave': ('Frost Weave', 'Trame de givre')})
enum('customglintcolor', {'crimson': ('Crimson', 'Cramoisi'), 'ruby': ('Blood Ruby', 'Rubis sanglant'), 'violet': ('Amethyst', 'Améthyste'), 'cyan': ('Neon Cyan', 'Cyan néon'), 'emerald': ('Emerald', 'Émeraude'), 'gold': ('Noir Gold', 'Or noir'), 'rose': ('Rose Pink', 'Rose'), 'white': ('Pure White', 'Blanc pur')})
enum('glinttargetmode', {'both': ('Items & Armor', 'Objets et armure'), 'items': ('Items Only', 'Objets uniquement'), 'armor': ('Armor Only', 'Armure uniquement')})
enum('lyricscolorpreset', {'pure_white': ('Pure White', 'Blanc pur'), 'nocturne_crimson': ('Crimson', 'Cramoisi'), 'neon_cyan': ('Neon Cyan', 'Cyan néon'), 'spotify_green': ('Spotify Green', 'Vert Spotify'), 'amethyst': ('Amethyst', 'Améthyste'), 'solar_gold': ('Solar Gold', 'Or solaire'), 'rose_pink': ('Rose Pink', 'Rose'), 'rainbow_wave': ('Rainbow Wave (Anim)', 'Vague arc-en-ciel (anim)'), 'crimson_pulse': ('Crimson Pulse (Anim)', 'Pulsation cramoisie (anim)'), 'cyber_neon': ('Cyber Neon (Anim)', 'Néon cyber (anim)'), 'sunset_flow': ('Sunset Flow (Anim)', 'Coucher de soleil (anim)'), 'aurora_glow': ('Aurora Glow (Anim)', "Lueur d'aurore (anim)")})
enum('lyricsanimationstyle', {'slide_up': ('Slide Up', 'Glissement'), 'bounce_pop': ('Bounce Pop', 'Rebond'), 'wave_drift': ('Wave Drift', 'Dérive en vague'), 'zoom_glow': ('Zoom Glow', 'Zoom lumineux'), 'typewriter': ('Typewriter', 'Machine à écrire'), 'impact': ('Impact', 'Impact'), 'rainbow': ('Rainbow', 'Arc-en-ciel'), 'distortion': ('Jelly Bubble', 'Bulle de gelée'), 'word_per_word': ('Word per Word', 'Mot par mot'), 'wavy': ('Wavy', 'Ondulé'), 'word_scatter': ('Word Scatter', 'Mots éparpillés'), 'wave_cascade': ('Wave Cascade', 'Cascade'), 'sway_float': ('Sway & Float', 'Balancement'), 'pulse_beat': ('Pulse Beat', 'Battement')})
enum('lyricsfontstyle', {'montserrat': ('Montserrat', 'Montserrat'), 'exo2': ('Exo 2', 'Exo 2'), 'aquire': ('Aquire', 'Aquire'), 'minecraft': ('Minecraft', 'Minecraft'), 'uniform': ('Uniform', 'Uniform')})
enum('spotifyhudposition', {'top_left': ('Top Left', 'En haut à gauche'), 'top_right': ('Top Right', 'En haut à droite'), 'bottom_left': ('Bottom Left', 'En bas à gauche'), 'bottom_right': ('Bottom Right', 'En bas à droite')})
enum('blockoutlinestyle', {'corners_particles': ('Corners', 'Coins'), 'luminous_spark': ('Luminous Spark', 'Étincelle lumineuse'), 'full': ('Full', 'Plein'), 'corner_glow': ('Corner Glow', 'Coins lumineux'), 'void': ('Void', 'Néant'), 'lock_on': ('Lock On', 'Verrouillage'), 'saturn': ('Saturn', 'Saturne'), 'holographic_scan': ('Holographic Scan', 'Scan holographique'), 'echo': ('Echo', 'Écho'), 'bloodline': ('Bloodline', 'Lignée de sang'), 'constellation': ('Constellation', 'Constellation'), 'black_hole': ('Black Hole', 'Trou noir'), 'runic': ('Runic', 'Runique'), 'inferno': ('Inferno', 'Enfer'), 'sakura': ('Sakura', 'Sakura'), 'heartbeat': ('Heartbeat', 'Battement de cœur'), 'divine': ('Divine', 'Divin')})
enum('blockoutlinecolor', {'nocturne_crimson': ('Crimson', 'Cramoisi'), 'pure_white': ('Pure White', 'Blanc pur'), 'neon_cyan': ('Neon Cyan', 'Cyan néon'), 'amethyst': ('Amethyst', 'Améthyste'), 'solar_gold': ('Solar Gold', 'Or solaire'), 'emerald': ('Emerald', 'Émeraude'), 'rose_pink': ('Rose Pink', 'Rose'), 'rainbow': ('RGB Rainbow (Anim)', 'Arc-en-ciel RGB (anim)')})
enum('crosshairstyle', {'nocturne': ('Nocturne Logo', 'Logo Nocturne'), 'crown': ('Crown', 'Couronne'), 'sword': ('Sword', 'Épée'), 'pistol': ('Pistol', 'Pistolet'), 'dollar': ('Dollar ($)', 'Dollar ($)'), 'euro': ('Euro (€)', 'Euro (€)'), 'dot_brackets': ('Dot & Cross', 'Point et croix')})
enum('crosshaircolor', {'pure_white': ('Pure White', 'Blanc pur'), 'nocturne_crimson': ('Crimson', 'Cramoisi'), 'neon_cyan': ('Neon Cyan', 'Cyan néon'), 'emerald_green': ('Emerald Green', 'Vert émeraude'), 'solar_gold': ('Solar Gold', 'Or solaire'), 'amethyst': ('Amethyst', 'Améthyste'), 'rose_pink': ('Rose Pink', 'Rose'), 'rainbow': ('Rainbow (Anim)', 'Arc-en-ciel (anim)')})
enum('knifetype', {'nocturne_crimson_fang': ('Crimson Fang', 'Croc cramoisi'), 'nocturne_noir_stiletto': ('Noir Stiletto', 'Stylet noir'), 'nocturne_void_balisong': ('Void Balisong', 'Balisong du néant'), 'karambit_emerald': ('Karambit Emerald', 'Karambit Émeraude'), 'karambit_ruby': ('Karambit Ruby', 'Karambit Rubis'), 'karambit_sapphire': ('Karambit Sapphire', 'Karambit Saphir'), 'butterfly_emerald': ('Butterfly Emerald', 'Butterfly Émeraude'), 'butterfly_ruby': ('Butterfly Ruby', 'Butterfly Rubis'), 'butterfly_sapphire': ('Butterfly Sapphire', 'Butterfly Saphir'), 'butterfly_marble_fade': ('Butterfly Marble Fade', 'Butterfly Marble Fade'), 'm9_emerald': ('M9 Emerald', 'M9 Émeraude'), 'm9_ruby': ('M9 Ruby', 'M9 Rubis'), 'm9_sapphire': ('M9 Sapphire', 'M9 Saphir'), 'bayonet': ('Bayonet', 'Baïonnette'), 'talon': ('Talon Knife', 'Couteau Talon'), 'skeleton': ('Skeleton Knife', 'Couteau squelette'), 'stiletto': ('Stiletto Knife', 'Stylet'), 'falchion': ('Falchion Knife', 'Couteau Falchion'), 'bowie': ('Bowie Knife', 'Couteau Bowie'), 'classic': ('Classic Knife', 'Couteau classique'), 'ursus': ('Ursus Knife', 'Couteau Ursus'), 'gut': ('Gut Knife', 'Couteau Gut'), 'survival': ('Survival Knife', 'Couteau de survie'), 'paracord': ('Paracord Knife', 'Couteau Paracord'), 'nomad': ('Nomad Knife', 'Couteau Nomad'), 'navaja': ('Navaja Knife', 'Navaja'), 'default_ct': ('CT Knife', 'Couteau CT'), 'default_t': ('T Knife', 'Couteau T')})


# --------------------------------------------------------------------------- combat additions (1.0.2)
module("target_hud", "Target HUD", "Cible", "The player you are fighting: face, health, distance and armour.", "Le joueur que vous combattez : visage, vie, distance et armure.")
setting("nocturne.module.target_hud.duration", "Shown for", "Affiché pendant")
setting("nocturne.module.target_hud.show_distance", "Distance", "Distance")
setting("nocturne.module.target_hud.show_armor", "Armour", "Armure")
setting("nocturne.module.target_hud.compare", "Colour by who is winning", "Couleur selon qui gagne", "Green when the target has less health than you, red when it has more.", "Vert quand la cible a moins de vie que vous, rouge quand elle en a plus.")
module("reach_display", "Reach Display", "Affichage de portée", "Distance of your last hit that landed.", "Distance de votre dernier coup porté.")
setting("nocturne.module.reach_display.decimals", "Decimals", "Décimales")
setting("nocturne.module.reach_display.timeout", "Hide after", "Masquer après")
add("nocturne.hud.label.reach_display", "Reach", "Portée")
module("totem_pops", "Totem Pop Counter", "Compteur de totems", "Counts the totems each player pops, and shows your target's count.", "Compte les totems utilisés par chaque joueur et affiche ceux de votre cible.")
setting("nocturne.module.totem_pops.notify", "Notify every pop", "Notifier chaque totem")
setting("nocturne.module.totem_pops.notify_self", "Include your own", "Inclure les vôtres")
add("nocturne.hud.label.totem_pops", "Pops", "Totems")
add("nocturne.totem_pops.popped", "%s popped totem #%s", "%s a utilisé son totem n°%s")
module("hit_sounds", "Hit Sounds", "Sons de coup", "A sound only you hear when your hit lands, and one when your target dies.", "Un son que vous seul entendez quand votre coup touche, et un autre quand la cible meurt.")
setting("nocturne.module.hit_sounds.sound", "Sound", "Son")
setting("nocturne.module.hit_sounds.volume", "Volume", "Volume")
setting("nocturne.module.hit_sounds.pitch", "Pitch", "Hauteur")
setting("nocturne.module.hit_sounds.kill_sound", "Kill sound", "Son de kill")
enum("sound", {"ping": ("Ping", "Ping"), "bell": ("Bell", "Cloche"), "hat": ("Click", "Clic"), "chime": ("Chime", "Carillon"), "orb": ("XP orb", "Orbe d'XP"), "crit": ("Critical", "Critique")})
module("hitboxes", "Hitboxes", "Hitboxes", "Shows entity hitboxes, like F3 + B.", "Affiche les hitboxes des entités, comme F3 + B.")
module("low_health", "Low Health Warning", "Alerte vie basse", "A pulsing red edge and a heartbeat when your health is low.", "Un contour rouge pulsé et un battement de cœur quand votre vie est basse.")
setting("nocturne.module.low_health.threshold", "Below", "En dessous de")
setting("nocturne.module.low_health.intensity", "Intensity", "Intensité")
setting("nocturne.module.low_health.color", "Colour", "Couleur")
setting("nocturne.module.low_health.heartbeat", "Heartbeat", "Battement de cœur")
module("armor_warning", "Armour Warning", "Alerte armure", "Warns you when a piece of armour is about to break.", "Vous prévient quand une pièce d'armure va casser.")
setting("nocturne.module.armor_warning.threshold", "Below", "En dessous de")
setting("nocturne.module.armor_warning.held_item", "Held item too", "Objet en main aussi")
setting("nocturne.module.armor_warning.sound", "Sound", "Son")
add("nocturne.armor_warning.low", "%s: %s%% durability left", "%s : plus que %s%% de durabilité")
module("combat_timer", "Combat Timer", "Timer de combat", "Counts down from your last hit dealt or taken.", "Décompte depuis votre dernier coup donné ou reçu.")
setting("nocturne.module.combat_timer.duration", "Duration", "Durée")
add("nocturne.hud.label.combat_timer", "Combat", "Combat")


# --------------------------------------------------------------------------- custom skies (ported from Nocturne 1.1)
module("custom_sky", "Custom Sky", "Ciels personnalisés", "Animated 360° skies and sky effects. Only you see them.", "Ciels animés à 360° et effets célestes. Vous seul les voyez.")
setting("nocturne.module.custom_sky.theme", "Sky", "Ciel")
setting("nocturne.module.custom_sky.effects", "Sky effects", "Effets célestes")
setting("nocturne.module.custom_sky.fluid", "Fluid atmosphere", "Atmosphère fluide")
setting("nocturne.module.custom_sky.speed", "Animation speed", "Vitesse d'animation")
enum("customskytheme", {'galaxy': ('Astral Veil', 'Voile astral'), 'crimson': ('Scarlet Horizon', 'Horizon écarlate'), 'paradise': ('Azure Lagoon', 'Lagon azur'), 'desert': ('Sahara Dusk', 'Crépuscule du Sahara'), 'aurora': ('Northern Lights', 'Aurores boréales'), 'sakura_dusk': ('Blossom Twilight', 'Crépuscule fleuri'), 'void_eclipse': ('Obsidian Eclipse', "Éclipse d'obsidienne"), 'noir_storm': ('Shadow Tempest', "Tempête d'ombre"), 'astrum_day': ('Clear Zenith', 'Zénith dégagé'), 'lf_synthwave': ('Retro Outrun', 'Rétro Outrun'), 'lf_black_hole': ('Event Horizon', 'Horizon des événements'), 'lf_neon_city': ('Midnight Rain', 'Pluie de minuit'), 'lf_golden_hour': ('Amber Sunset', 'Coucher ambré'), 'lf_cotton_candy': ('Pastel Dream', 'Rêve pastel'), 'lf_frost': ('Winter Frost', "Givre d'hiver"), 'lf_ice': ('Glacier Mist', 'Brume glaciaire'), 'lf_storm': ('Dark Squall', 'Bourrasque sombre'), 'lf_blizzard': ('Arctic Gale', 'Tempête arctique'), 'lf_deep_sea': ('Abyssal Tide', 'Marée abyssale'), 'lf_inferno': ('Ember Forge', 'Forge de braises'), 'lf_matrix': ('Digital Pulse', 'Pulsation numérique'), 'lf_supernova': ('Starburst Nova', 'Nova étincelante'), 'lf_polar': ('Boreal Glow', 'Lueur boréale'), 'lf_cherry': ('Kyoto Petals', 'Pétales de Kyoto'), 'lf_ocean': ('Pacific Breeze', 'Brise du Pacifique'), 'lf_thunder': ('Lightning Veil', "Voile d'éclairs"), 'lf_rift': ('Aether Rift', 'Faille éthérée'), 'vf_blood_eclipse': ('Crimson Moon', 'Lune cramoisie'), 'vf_cyber_tokyo': ('Neon Shibuya', 'Shibuya néon'), 'vf_emerald_nebula': ('Jade Cosmos', 'Cosmos de jade'), 'vf_solar_mirage': ('Radiant Dunes', 'Dunes radieuses'), 'vf_vortex': ('Quantum Spiral', 'Spirale quantique'), 'vf_nocturne': ('Nocturne Vortex', 'Vortex Nocturne')})
enum("skyeffectmode", {"none": ("None", "Aucun"), "shooting_stars": ("Shooting stars", "Étoiles filantes"), "twinkling_stars": ("Twinkling stars", "Étoiles scintillantes"), "aurora_ribbons": ("Aurora ribbons", "Rubans d'aurore"), "all": ("All effects", "Tous les effets")})
enum("customweathermode", {"server": ("Server", "Serveur"), "clear": ("Clear", "Dégagé"), "rain": ("Rain", "Pluie"), "thunder": ("Thunderstorm", "Orage"), "snow": ("Snow", "Neige"), "blizzard": ("Blizzard", "Blizzard"), "embers": ("Embers", "Braises"), "petals": ("Cherry petals", "Pétales de cerisier"), "fireflies": ("Fireflies", "Lucioles")})


# --------------------------------------------------------------------------- Nocturne Online & chat
module("online", "Nocturne Online", "Nocturne en ligne",
       "Chat with your friends, capes, the Nocturne badge and emote sync with other Nocturne players. Needs a Microsoft account.",
       "Discute avec tes amis, capes, badge Nocturne et emotes partagées avec les autres joueurs Nocturne. Nécessite un compte Microsoft.")
setting("nocturne.module.online.capes", "Capes", "Capes")
setting("nocturne.module.online.badges", "Nocturne badge", "Badge Nocturne")
setting("nocturne.module.online.emote_sync", "Emote sync", "Synchro des emotes")
setting("nocturne.module.online.chat", "Chat", "Messages", "Private messages with your friends, shared with the Nocturne launcher.", "Messages privés avec tes amis, partagés avec le launcher Nocturne.")
setting("nocturne.module.online.chat_popups", "Message pop-ups", "Pop-ups de messages", "Shows new messages in game with a soft chime.", "Affiche les nouveaux messages en jeu avec un petit son.")
add("nocturne.nav.chat", "Messages", "Messages")
add("nocturne.page.chat.eyebrow", "Nocturne Online", "Nocturne en ligne")
for k, en, fr in [
    ("add_placeholder", "Add a friend…", "Ajouter un ami…"),
    ("added", "%s added to your friends", "%s ajouté à tes amis"),
    ("error.already", "Already in your friends", "Déjà dans tes amis"),
    ("error.self", "That's you!", "C'est toi !"),
    ("error.name", "Enter a Minecraft name", "Entre un pseudo Minecraft"),
    ("error.unreachable", "Nocturne didn't answer, try again", "Nocturne n'a pas répondu, réessaie"),
    ("section.conversations", "Conversations", "Conversations"),
    ("section.friends", "Friends", "Amis"),
    ("no_friends", "Add a friend by their Minecraft name to start chatting.", "Ajoute un ami avec son pseudo Minecraft pour commencer à discuter."),
    ("online", "Online", "En ligne"),
    ("offline", "Offline", "Hors ligne"),
    ("playing", "Playing on %s", "Joue sur %s"),
    ("you", "You: ", "Toi : "),
    ("image", "Image", "Image"),
    ("open_image", "Open the image", "Ouvrir l'image"),
    ("today", "Today", "Aujourd'hui"),
    ("yesterday", "Yesterday", "Hier"),
    ("compose", "Message %s…", "Écrire à %s…"),
    ("failed", "Not sent, click to retry", "Non envoyé, clique pour réessayer"),
    ("remove", "Remove from friends", "Retirer des amis"),
    ("remove_confirm", "Click again to remove", "Clique encore pour retirer"),
    ("empty.title", "Say hi to %s", "Dis bonjour à %s"),
    ("empty.body", "Your messages are in the Nocturne launcher too.", "Vos messages sont aussi dans le launcher Nocturne."),
    ("welcome.title", "Your Nocturne messages", "Tes messages Nocturne"),
    ("welcome.body", "Pick a friend on the left. Your chats from the launcher are here too, and new messages pop up in game.",
     "Choisis un ami à gauche. Tes conversations du launcher sont aussi ici, et les nouveaux messages s'affichent en jeu."),
    ("not_member.title", "%s isn't on Nocturne yet", "%s n'est pas encore sur Nocturne"),
    ("not_member.body", "As soon as they play with Nocturne or open the launcher, you can chat here.",
     "Dès qu'il joue avec Nocturne ou ouvre le launcher, vous pourrez discuter ici."),
    ("not_member.short", "Not on Nocturne yet", "Pas encore sur Nocturne"),
    ("status.live", "Live", "En direct"),
    ("status.connecting", "Connecting…", "Connexion…"),
    ("status.reconnecting", "Reconnecting…", "Reconnexion…"),
    ("state.enable", "Turn on", "Activer"),
    ("state.off.title", "Nocturne Online is off", "Nocturne en ligne est désactivé"),
    ("state.off.body", "Turn on the Nocturne Online module to chat with your friends.", "Active le module Nocturne en ligne pour discuter avec tes amis."),
    ("state.chat_off.title", "Messages are off", "Les messages sont désactivés"),
    ("state.chat_off.body", "Messages are switched off in the Nocturne Online module.", "Les messages sont coupés dans le module Nocturne en ligne."),
    ("state.no_account.title", "Microsoft account needed", "Compte Microsoft requis"),
    ("state.no_account.body", "Messages need a Minecraft account signed in with Microsoft: offline accounts can't prove who they are.",
     "Les messages demandent un compte Minecraft connecté avec Microsoft : un compte hors ligne ne peut pas prouver son identité."),
    ("state.connecting.title", "Connecting to Nocturne", "Connexion à Nocturne"),
    ("state.connecting.body", "Signing you in with your Minecraft account…", "Connexion avec ton compte Minecraft…"),
    ("state.unreachable.title", "Nocturne is unreachable", "Nocturne est injoignable"),
    ("state.unreachable.body", "Check your connection. Nocturne keeps retrying on its own.", "Vérifie ta connexion. Nocturne réessaie tout seul."),
]:
    add(f"nocturne.chat.{k}", en, fr)

module("food_info", "Food Info", "Infos nourriture", "Hunger and saturation in tooltips, a saturation glow on the hunger bar, and a preview of what held food restores.", "Faim et saturation dans les infobulles, saturation visible sur la barre de faim, et aperçu de ce que rend la nourriture en main.")
setting("nocturne.module.food_info.tooltip", "Tooltip values", "Valeurs dans l'infobulle")
setting("nocturne.module.food_info.saturation", "Show saturation", "Afficher la saturation")
setting("nocturne.module.food_info.hunger_preview", "Hunger preview", "Aperçu de la faim")
setting("nocturne.module.food_info.health_preview", "Health preview", "Aperçu de la vie")
module("block_info", "Block Info", "Infos du bloc", "The block you look at: its name, its mod, and whether your tool can harvest it.", "Le bloc visé : son nom, son mod, et si ton outil peut le récolter.")
setting("nocturne.module.block_info.show_mod", "Mod name", "Nom du mod")
setting("nocturne.module.block_info.show_tool", "Required tool", "Outil requis")
module("shulker_preview", "Shulker Preview", "Aperçu des shulkers", "Shows the contents of shulker boxes as a grid in their tooltip.", "Affiche le contenu des shulkers sous forme de grille dans leur infobulle.")
add("nocturne.food_info.tooltip", "%s hunger · %s saturation", "%s faim · %s saturation")


# Keys that had been added to the JSON files by hand.
for _k, _en, _fr in [
    ('nocturne.module.aurora', 'Aurora', 'Aurora'),
    ('nocturne.module.aurora.accent', 'Accent colour', 'Couleur secondaire'),
    ('nocturne.module.aurora.color', 'Ribbon colour', 'Couleur des rubans'),
    ('nocturne.module.aurora.desc', 'Animated ribbons of light, stardust and a burst of light on jumps.', 'Rubans lumineux animés, poussière d’étoiles et éclat à chaque saut.'),
    ('nocturne.module.aurora.first_person', 'Visible in first person', 'Visible à la première personne'),
    ('nocturne.module.aurora.intensity', 'Brightness', 'Luminosité'),
    ('nocturne.module.aurora.jump_bloom', 'Jump bloom', 'Éclat au saut'),
    ('nocturne.module.aurora.radius', 'Orbit radius', 'Rayon des rubans'),
    ('nocturne.module.aurora.stardust', 'Stardust', 'Poussière d’étoiles'),
    ('nocturne.module.cosmetics', 'Cosmetics', 'Cosmétiques'),
    ('nocturne.module.cosmetics.companion', 'Mini companion', 'Mini-compagnon'),
    ('nocturne.module.cosmetics.companion_scale', 'Companion size', 'Taille du compagnon'),
    ('nocturne.module.cosmetics.crown', 'Crown', 'Couronne'),
    ('nocturne.module.cosmetics.halo', 'Halo', 'Auréole'),
    ('nocturne.module.cosmetics.desc', 'Animated feather wings, a gemstone crown, a glowing halo and a flying miniature of your skin.', 'Ailes à plumes animées, couronne sertie, auréole lumineuse et miniature volante de ton skin.'),
    ('nocturne.module.cosmetics.feather_color', 'Feather colour', 'Couleur des plumes'),
    ('nocturne.module.cosmetics.gem', 'Gem colour', 'Couleur des gemmes'),
    ('nocturne.module.cosmetics.wing_scale', 'Wing size', 'Taille des ailes'),
    ('nocturne.module.cosmetics.wings', 'Wings', 'Ailes'),
    ('nocturne.module.custom_fov.desc', 'Adjust the first-person hand and world field of view independently.', 'Règle séparément le champ de vision du monde et celui de la main.'),
    ('nocturne.module.custom_fov.fov', 'World FOV', 'FOV du monde'),
    ('nocturne.module.custom_fov.hand_fov', 'Hand FOV', 'FOV de la main'),
    ('nocturne.module.custom_fov.hand_fov.desc', 'Higher values show more of your hand and held item. 70° is the vanilla value.', 'Augmente la valeur pour voir davantage la main et l’objet tenu. Minecraft utilise 70° par défaut.'),
    ('nocturne.module.custom_fov.world', 'Override world FOV', 'Personnaliser le FOV du monde'),
]:
    T[_k] = (_en, _fr)
# --------------------------------------------------------------------------- Crystal PvP and Anchor PvP
add('nocturne.category.crystal_pvp', 'Crystal PvP', 'Crystal PvP')
add('nocturne.nav.crystal_pvp', 'Crystal PvP', 'Crystal PvP')
add('nocturne.category.anchor_pvp', 'Anchor PvP', 'Anchor PvP')
add('nocturne.nav.anchor_pvp', 'Anchor PvP', 'Anchor PvP')
module('crystal_optimizer', 'Crystal Optimizer', 'Optimiseur de cristaux', 'Hides a crystal as soon as you hit it and lets your next click go through. Saves about one ping.', "Masque un cristal dès que vous le frappez et laisse le clic suivant le traverser. Gagne environ un ping.")
setting('nocturne.module.crystal_optimizer.click_through', 'Click through broken crystals', 'Cliquer à travers le cristal cassé')
add('nocturne.crystal_optimizer.opted_out', 'Disabled by this server', 'Désactivé par ce serveur')
setting('nocturne.module.crystal_optimizer.restore_after', 'Show again after', 'Réafficher après')
module('crystal_hud', 'Crystal HUD', 'HUD cristaux', 'Crystals you can see nearby and the closest distance.', 'Cristaux visibles à proximité et distance du plus proche.')
setting('nocturne.module.crystal_hud.range', 'Range', 'Portée')
module('crystal_counter', 'Crystal Counter', 'Compteur de cristaux', 'End Crystals you carry.', "Cristaux de l'End dans l'inventaire.")
module('crystal_range', 'Crystal Range Display', 'Distance des cristaux', 'Distance above each crystal you can see. Never through walls.', 'Distance au-dessus de chaque cristal visible. Jamais à travers les murs.')
setting('nocturne.module.crystal_range.range', 'Range', 'Portée')
setting('nocturne.module.crystal_range.label_scale', 'Label size', 'Taille du texte')
setting('nocturne.module.crystal_range.color', 'Colour', 'Couleur')
module('obsidian_finder', 'Obsidian Finder', "Repérage d'obsidienne", 'Frames the obsidian you can see around you. Never through walls.', "Encadre l'obsidienne visible autour de vous. Jamais à travers les murs.")
setting('nocturne.module.obsidian_finder.radius', 'Radius', 'Rayon')
setting('nocturne.module.obsidian_finder.color', 'Colour', 'Couleur')
setting('nocturne.module.obsidian_finder.opacity', 'Opacity', 'Opacité')
setting('nocturne.module.obsidian_finder.width', 'Line width', 'Épaisseur')
module('anchor_optimizer', 'Anchor Optimizer', "Optimiseur d'ancres", 'Instant sound and visual feedback on your anchor clicks. The server still decides.', "Son et retour visuel immédiats sur vos clics d'ancre. Le serveur décide toujours.")
setting('nocturne.module.anchor_optimizer.charge_sound', 'Instant charge sound', 'Son de charge immédiat')
setting('nocturne.module.anchor_optimizer.hide_on_use', 'Hide when set off', 'Masquer au déclenchement')
setting('nocturne.module.anchor_optimizer.restore_after', 'Show again after', 'Réafficher après')
module('anchor_hud', 'Anchor HUD', 'HUD ancres', 'Anchors you can see: count, distance and charges.', 'Ancres visibles : nombre, distance et charges.')
setting('nocturne.module.anchor_hud.range', 'Range', 'Portée')
module('anchor_counter', 'Anchor Counter', "Compteur d'ancres", 'Respawn Anchors you carry.', "Ancres de réapparition dans l'inventaire.")
module('glowstone_warning', 'Glowstone Warning', 'Alerte pierre lumineuse', 'Your glowstone count, with a notice when it runs low.', 'Votre stock de pierre lumineuse, avec un avis quand il baisse.')
setting('nocturne.module.glowstone_warning.threshold', 'Warn at', 'Alerter à')
setting('nocturne.module.glowstone_warning.only_when_low', 'Show only when low', 'Afficher seulement si bas')
add('nocturne.glowstone_warning.low', 'Only %s glowstone left', 'Plus que %s pierres lumineuses')
module('anchor_visuals', 'Anchor Visuals', "Visuels d'ancres", 'Frames visible anchors by charge. Never through walls.', 'Encadre les ancres visibles selon leur charge. Jamais à travers les murs.')
setting('nocturne.module.anchor_visuals.charged_color', 'Charged colour', 'Couleur chargée')
setting('nocturne.module.anchor_visuals.empty_color', 'Empty colour', 'Couleur vide')
setting('nocturne.module.anchor_visuals.opacity', 'Opacity', 'Opacité')
setting('nocturne.module.anchor_visuals.width', 'Line width', 'Épaisseur')
setting('nocturne.module.anchor_visuals.show_charges', 'Show charges', 'Afficher les charges')
add('nocturne.hud.label.crystal_counter', 'Crystals', 'Cristaux')
add('nocturne.hud.label.crystal_hud', 'Visible', 'Visibles')
add('nocturne.hud.label.anchor_counter', 'Anchors', 'Ancres')
add('nocturne.hud.label.anchor_hud', 'Anchors', 'Ancres')
add('nocturne.hud.label.glowstone_warning', 'Glowstone', 'Pierre lum.')

# Skins: in-game skin changer and skin editor.
add('nocturne.nav.skins', 'Skins', 'Skins')
add('nocturne.page.skins.eyebrow', 'Your look', 'Ton apparence')
add('nocturne.menu.skin_editor', 'Skin editor', 'Créateur de skin')
add('nocturne.menu.skin_editor.desc', 'Paint your own skin', 'Dessine ton propre skin')
add('nocturne.skins.editor', 'Skin editor', 'Créateur de skin')
add('nocturne.skins.player_placeholder', 'Player name', 'Pseudo du joueur')
add('nocturne.skins.name_placeholder', 'Skin name', 'Nom du skin')
add('nocturne.skins.import', 'Import', 'Importer')
add('nocturne.skins.save_current', 'Save my skin', 'Sauver mon skin')
add('nocturne.skins.create', 'Create a skin', 'Créer un skin')
add('nocturne.skins.apply', 'Wear', 'Porter')
add('nocturne.skins.edit', 'Edit', 'Modifier')
add('nocturne.skins.delete', 'Delete', 'Supprimer')
add('nocturne.skins.save', 'Save', 'Enregistrer')
add('nocturne.skins.classic', 'Classic', 'Classique')
add('nocturne.skins.slim', 'Slim', 'Fin')
add('nocturne.skins.overlay', 'Show outer layer', 'Afficher la 2e couche')
add('nocturne.skins.layer.base', 'base layer', 'couche de base')
add('nocturne.skins.layer.outer', 'outer layer', '2e couche')
add('nocturne.skins.load_mine', 'My skin', 'Mon skin')
add('nocturne.skins.load_new', 'New', 'Nouveau')
add('nocturne.skins.drag_to_turn', 'Drag to turn', 'Glisse pour tourner')
add('nocturne.skins.undo', 'Undo (Ctrl+Z)', 'Annuler (Ctrl+Z)')
add('nocturne.skins.redo', 'Redo (Ctrl+Y)', 'Rétablir (Ctrl+Y)')
add('nocturne.skins.tool.pencil', 'Pencil (B)', 'Crayon (B)')
add('nocturne.skins.tool.eraser', 'Eraser (E)', 'Gomme (E)')
add('nocturne.skins.tool.fill', 'Fill (G)', 'Remplissage (G)')
add('nocturne.skins.tool.pick', 'Eyedropper (I, right click)', 'Pipette (I, clic droit)')
add('nocturne.skins.shortcuts', 'Right click picks a colour. Ctrl+Z undoes, Ctrl+Y redoes. Dark areas are never shown in game.',
    'Le clic droit prend une couleur. Ctrl+Z annule, Ctrl+Y rétablit. Les zones sombres ne s\'affichent jamais en jeu.')
add('nocturne.skins.note', 'Wearing a skin changes it on your Microsoft account. Other players see it after you rejoin.',
    'Porter un skin le change sur ton compte Microsoft. Les autres joueurs le voient après une reconnexion.')
add('nocturne.skins.offline', 'Sign in with a Microsoft account to wear a skin.', 'Connecte-toi avec un compte Microsoft pour porter un skin.')
add('nocturne.skins.empty', 'No skins yet: import one or create your own.', 'Aucun skin : importe-en un ou crée le tien.')
add('nocturne.skins.applied', 'You now wear %s', 'Tu portes maintenant %s')
add('nocturne.skins.imported', 'Skin of %s saved', 'Skin de %s enregistré')
add('nocturne.skins.saved', '%s saved', '%s enregistré')
add('nocturne.skins.error.offline', 'Only Microsoft accounts can change their skin.', 'Seuls les comptes Microsoft peuvent changer de skin.')
add('nocturne.skins.error.expired', 'Session expired: reload it from the account menu.', 'Session expirée : recharge-la depuis le menu des comptes.')
add('nocturne.skins.error.rate', 'Too many changes: wait a minute.', 'Trop de changements : attends une minute.')
add('nocturne.skins.error.rejected', 'Minecraft refused this skin.', 'Minecraft a refusé ce skin.')
add('nocturne.skins.error.network', 'Could not reach Minecraft services.', 'Impossible de joindre les services Minecraft.')
add('nocturne.skins.error.name', 'Invalid player name.', 'Pseudo invalide.')
add('nocturne.skins.error.not_found', 'No player with this name.', 'Aucun joueur avec ce pseudo.')
add('nocturne.skins.error.format', 'A skin must be a 64×64 PNG.', 'Un skin doit être un PNG de 64×64.')
add('nocturne.skins.error.file', 'Could not read or write the skin file.', 'Impossible de lire ou d\'écrire le fichier du skin.')


add('nocturne.preferences.performance_mode', 'Performance mode', 'Mode performance')
add('nocturne.preferences.performance_mode.desc', 'Lowers video settings and pauses decorative effects. Off: everything comes back.', 'Baisse les réglages vidéo et coupe les effets décoratifs. Désactivé : tout revient.')

# --------------------------------------------------------------------------- social, cosmetics, pvp, extras
module("training_dummy", "Training Dummy", "Mannequin d'entraînement", "A dummy only you can see: hit it to see your damage, criticals and damage per second. Turn the module off and on to move it.", "Un mannequin que vous seul voyez : frappez-le pour voir vos dégâts, vos critiques et vos dégâts par seconde. Coupez puis relancez le module pour le déplacer.")
setting("nocturne.module.training_dummy.armor", "Armour", "Armure")
setting("nocturne.module.training_dummy.popups", "Damage numbers", "Chiffres de dégâts")
setting("nocturne.module.training_dummy.best", "Best combo", "Meilleur combo")
enum("dummyarmor", {"none": ("None", "Aucune"), "leather": ("Leather", "Cuir"), "iron": ("Iron", "Fer"), "diamond": ("Diamond", "Diamant"), "netherite": ("Netherite", "Netherite")})
add("nocturne.dummy.too_early", "Too early!", "Trop tôt !")
add("nocturne.dummy.critical", "Critical!", "Critique !")
add("nocturne.dummy.hits", "Hits", "Coups")
add("nocturne.dummy.crits", "Criticals", "Critiques")
add("nocturne.dummy.dps", "DPS", "DPS")
add("nocturne.dummy.best", "Best: %s", "Record : %s")
module("kill_title", "Kill Title", "Titre de kill", "An animated title when the player you are fighting dies.", "Un titre animé quand le joueur que vous combattez meurt.")
setting("nocturne.module.kill_title.color", "Colour", "Couleur")
setting("nocturne.module.kill_title.players_only", "Players only", "Joueurs uniquement")
add("nocturne.kill_title.text", "You killed", "Vous avez kill")
module("shield_break", "Broken Shield", "Bouclier cassé", "Clear effect when an axe disables your opponent's shield.", "Effet bien visible quand une hache casse le bouclier de votre adversaire.")
setting("nocturne.module.shield_break.color", "Colour", "Couleur")
setting("nocturne.module.shield_break.message", "Message", "Message")
setting("nocturne.module.shield_break.tint", "Red shield", "Bouclier rouge")
add("nocturne.shield_break.text", "Shield broken!", "Bouclier cassé !")
module("transparent_players", "Transparent Players", "Joueurs transparents", "Other players are drawn see-through. Invisible players stay invisible.", "Les autres joueurs sont dessinés en transparence. Les joueurs invisibles le restent.")
setting("nocturne.module.transparent_players.opacity", "Opacity", "Opacité")
module("pvp_rank", "PvP Rank", "Rang PvP", "Shows the tier you choose before your name, and that of other Nocturne players. Chosen by each player, not verified.", "Affiche devant votre pseudo le tier que vous choisissez, et celui des autres joueurs Nocturne. Choisi par chacun, non vérifié.")
setting("nocturne.module.pvp_rank.rank", "Your rank", "Votre rang")
enum("rank", dict([("none", ("None", "Aucun"))] + [(f"{t}{n}", (f"{t}{n}".upper(),) * 2) for n in range(1, 6) for t in ("ht", "lt")]))
setting("nocturne.module.hitboxes.color", "Colour", "Couleur")
setting("nocturne.module.hitboxes.hurt", "Change when hit", "Changer quand touché")
setting("nocturne.module.hitboxes.hurt_color", "Colour when hit", "Couleur quand touché")
setting("nocturne.module.jump_circles.effect", "Effect", "Effet")
enum("jumpeffect", {"circle": ("Ring of light", "Anneau de lumière"), "sparkles": ("Sparkles", "Étincelles"), "shockwave": ("Shockwave", "Onde de choc"), "blocks": ("Hopping blocks", "Blocs qui sautent"),
    "hearts": ("Hearts", "Cœurs"), "petals": ("Petals", "Pétales"), "flames": ("Flames", "Flammes"), "notes": ("Notes", "Notes"), "stars": ("Stars", "Étoiles"), "snow": ("Snow", "Neige"),
    "rainbow": ("Rainbow", "Arc-en-ciel"), "butterflies": ("Butterflies", "Papillons"), "leaves": ("Leaves", "Feuilles"), "bills": ("Bills", "Billets"), "spiral": ("Spiral", "Spirale"),
    "fireflies": ("Fireflies", "Lucioles"), "galaxy": ("Galaxy", "Galaxie"), "bolt": ("Lightning", "Éclair"), "bubbles": ("Bubbles", "Bulles"), "fairy": ("Fairy dust", "Poussière de fée"), "halo": ("Halo", "Auréole")})
setting("nocturne.module.cosmetics.wing_style", "Wing style", "Style d'ailes")
setting("nocturne.module.cosmetics.hat", "Hat", "Chapeau")
setting("nocturne.module.cosmetics.blade", "Katana on the back", "Katana dans le dos")
setting("nocturne.module.cosmetics.pet", "Pet", "Animal")
enum("wingstyle", {"feather": ("Feathers", "Plumes"), "angel": ("Angel", "Ange"), "demon": ("Demon", "Démon"), "dragon": ("Dragon", "Dragon"), "butterfly": ("Butterfly", "Papillon")})
enum("hatstyle", {"none": ("None", "Aucun"), "crown": ("Royal crown", "Couronne royale"), "straw_hat": ("Straw hat", "Chapeau de paille"), "santa_hat": ("Santa hat", "Bonnet de Noël"),
    "headset": ("Headset", "Casque audio"), "witch_hat": ("Witch hat", "Chapeau de sorcière"), "mace_head": ("Floating mace", "Masse flottante"), "elytra_head": ("Floating elytra", "Élytres flottants"),
    "crystal_head": ("Floating crystal", "Cristal flottant"), "sword_head": ("Floating sword", "Épée flottante")})
enum("bladestyle", {"none": ("None", "Aucun"), "kuro": ("Kuro", "Kuro"), "shiro": ("Shiro", "Shiro"), "chi": ("Chi", "Chi"), "kin": ("Kin", "Kin"), "odachi": ("Ōdachi", "Ōdachi"),
    "kori": ("Kōri", "Kōri"), "hono": ("Honō", "Honō"), "neon": ("Neon", "Néon"), "jade": ("Jade", "Jade"), "sakura": ("Sakura", "Sakura")})
enum("petkind", {"none": ("None", "Aucun"), "mini": ("Mini me", "Mini moi"), "wolf": ("Wolf", "Loup"), "cat": ("Cat", "Chat"), "fox": ("Fox", "Renard"), "rabbit": ("Rabbit", "Lapin"),
    "bee": ("Bee", "Abeille"), "allay": ("Allay", "Allay"), "axolotl": ("Axolotl", "Axolotl"), "frog": ("Frog", "Grenouille"), "parrot": ("Parrot", "Perroquet"), "slime": ("Slime", "Slime"),
    "chick": ("Chick", "Poussin"), "lutin": ("Elf", "Lutin")})
setting("nocturne.module.online.cosmetics", "Cosmetics", "Cosmétiques", "Others see your cosmetics, aura, jump effect and rank, and you see theirs.", "Les autres voient vos cosmétiques, votre aura, votre effet de saut et votre rang, et vous voyez les leurs.")
setting("nocturne.module.emotes.duo_key", "Accept key (two players)", "Touche accepter (à deux)")
setting("nocturne.module.emotes.duo_requests", "Two-player invitations", "Invitations à deux")
add("nocturne.duo.invited", "%s invites you. Press %s to accept.", "%s vous invite. Appuyez sur %s pour accepter.")
add("nocturne.duo.sent", "Invitation sent to %s", "Invitation envoyée à %s")
add("nocturne.duo.no_nocturne", "%s cannot receive it: no Nocturne, or emotes not connected.", "%s ne peut pas la recevoir : pas de Nocturne, ou emotes non connectées.")
add("nocturne.duo.nobody", "Move closer to a player (5 blocks).", "Rapprochez-vous d'un joueur (5 blocs).")
add("nocturne.duo.wait", "Wait 5 seconds between two invitations.", "Attendez 5 secondes entre deux invitations.")
add("nocturne.duo.too_far", "The other player is too far away.", "L'autre joueur est trop loin.")
add("nocturne.duo.expired", "This invitation has expired.", "Cette invitation a expiré.")
add("nocturne.duo.failed", "Could not reach the other player.", "Impossible de joindre l'autre joueur.")
add("nocturne.duo.unavailable", "Two-player emotes need the Nocturne online service.", "Les emotes à deux ont besoin du service en ligne Nocturne.")
add("nocturne.duo.rock", "Rock!", "Pierre !")
add("nocturne.duo.paper", "Paper!", "Feuille !")
add("nocturne.duo.scissors", "Scissors!", "Ciseaux !")
add("nocturne.duo.won", "I won!", "Gagné !")
add("nocturne.duo.lost", "I lost...", "Perdu…")
add("nocturne.duo.draw", "Draw!", "Égalité !")
module("chat_bubbles", "Chat Bubbles", "Bulles de chat", "What Nocturne players say in the chat also appears above their head.", "Ce que les joueurs Nocturne disent dans le chat s'affiche aussi au-dessus de leur tête.")
setting("nocturne.module.chat_bubbles.own", "Your own messages", "Vos propres messages")
setting("nocturne.module.chat_bubbles.scale", "Size", "Taille")
add("nocturne.chat.block", "Block", "Bloquer")
add("nocturne.chat.block_confirm", "Click again to block", "Cliquer encore pour bloquer")
add("nocturne.chat.section.blocked", "Blocked", "Bloqués")
add("nocturne.block.done", "%s is blocked", "%s est bloqué")
add("nocturne.block.undone", "%s is no longer blocked", "%s n'est plus bloqué")
add("nocturne.block.failed", "Could not change the block for %s", "Impossible de modifier le blocage de %s")
add("nocturne.block.unknown", "No player named %s here", "Aucun joueur nommé %s ici")
module("payments", "Payments", "Paiements", "A card when someone pays you on the server, and a button in the chat to pay back double.", "Une carte quand quelqu'un vous paie sur le serveur, et un bouton dans le chat pour renvoyer le double.")
setting("nocturne.module.payments.style", "Card style", "Style de carte")
setting("nocturne.module.payments.card", "Card", "Carte")
setting("nocturne.module.payments.double_button", "x2 button", "Bouton x2", "Pays only when you click it, once per payment.", "Ne paie que si vous cliquez, une seule fois par paiement.")
enum("paystyle", {"card": ("Card", "Carte"), "neon": ("Neon", "Néon"), "donut": ("Donut", "Donut"), "text": ("Text only", "Texte seul"), "cream": ("Cream", "Crème"), "glass": ("Glass", "Verre"),
    "luxury": ("Luxury", "Luxe"), "pixel": ("Minecraft", "Minecraft"), "pill": ("Pill", "Pilule"), "ticket": ("Ticket", "Ticket")})
add("nocturne.payments.received", "Payment received", "Paiement reçu")
add("nocturne.payments.from", "from %s", "de %s")
add("nocturne.payments.to", "to %s", "à %s")
add("nocturne.payments.hover", "Click to pay %s to %s (once)", "Cliquez pour payer %s à %s (une seule fois)")
add("nocturne.payments.used", "This x2 payment was already sent.", "Ce paiement x2 a déjà été envoyé.")
# --------------------------------------------------------------------------- Cosmos
add("nocturne.nav.cosmos", "Cosmos", "Cosmos")
module("cosmos", "Cosmos", "Cosmos", "Choose a planet: the sky, your weapons and your kills take its style.", "Choisis une planète : le ciel, tes armes et tes kills prennent son style.")
setting("nocturne.module.cosmos.world", "Planet", "Planète")
setting("nocturne.module.cosmos.sky", "Giant sky", "Ciel géant", "The planet in the real sky, on any server.", "La planète dans le vrai ciel, sur tous les serveurs.")
setting("nocturne.module.cosmos.sky_size", "Planet size", "Taille de la planète")
setting("nocturne.module.cosmos.light_sky", "Light sky", "Ciel léger", "One still planet, no moons: for small computers.", "Une planète fixe, sans lunes : pour les petits PC.")
setting("nocturne.module.cosmos.kills", "Cosmic executions", "Exécutions cosmiques", "The body leaves in a show. Shorter with several players around.", "Le corps part en spectacle. Plus court quand il y a du monde.")
setting("nocturne.module.cosmos.kill_effect", "Execution", "Exécution")
setting("nocturne.module.cosmos.weapons", "Cosmic weapons", "Armes cosmiques", "The planet's material on your weapons. Their shape never changes.", "La matière de la planète sur tes armes. Leur forme ne change jamais.")
setting("nocturne.module.cosmos.trail", "Swing trail", "Traînée des coups")
setting("nocturne.module.cosmos.armor", "Cosmic armour", "Armure cosmique", "The same material on your armour.", "La même matière sur ton armure.")
setting("nocturne.module.cosmos.stars", "Your constellation", "Ta constellation", "In the night sky, to the south-west.", "Dans le ciel de nuit, au sud-ouest.")
setting("nocturne.preferences.voyage", "Voyage", "Voyage", "Fly to the planet of a server or a world while it loads.", "Vole vers la planète d'un serveur ou d'un monde pendant qu'il charge.")
enum("cosmosworld", {"galaxy": ("Galaxy", "Galaxie"), "lava": ("Lava", "Lave"), "crystal": ("Crystal", "Cristal"), "obsidian": ("Obsidian", "Obsidienne"), "hologram": ("Hologram", "Hologramme")})
enum("killeffect", {"planet": ("The planet's own", "Celle de la planète"), "black_hole": ("Black hole", "Trou noir"), "supernova": ("Supernova", "Supernova"), "constellation": ("Constellation", "Constellation"), "meteor": ("Meteor", "Météore")})
for k, en, fr in [
    ("eyebrow", "Choose your planet", "Choisis ta planète"),
    ("chosen", "Chosen", "Choisie"), ("try", "Try the execution", "Essayer l'exécution"),
    ("line.galaxy", "Rings, nebula, black hole", "Anneaux, nébuleuse, trou noir"), ("line.lava", "Embers, heat, meteor", "Braises, chaleur, météore"),
    ("line.crystal", "Facets, glints, supernova", "Facettes, reflets, supernova"), ("line.obsidian", "Purple veins, black hole", "Veines violettes, trou noir"),
    ("line.hologram", "Grid, sparks, constellation", "Grille, étincelles, constellation"),
    ("yours", "Your constellation", "Ta constellation"), ("of", "%s's constellation", "Constellation de %s"),
    ("next", "Next star: %s", "Prochaine étoile : %s"), ("lit", "Lit", "Allumée"), ("complete", "Every star is lit.", "Toutes les étoiles sont allumées."),
    ("star_lit", "A star lights up", "Une étoile s'allume"),
]:
    add(f"nocturne.cosmos.{k}", en, fr)
for k, en, fr in [
    ("first_kill", "Kill a player", "Tue un joueur"), ("kills_10", "Kill 10 players", "Tue 10 joueurs"), ("kills_50", "Kill 50 players", "Tue 50 joueurs"),
    ("kills_200", "Kill 200 players", "Tue 200 joueurs"), ("kills_1000", "Kill 1000 players", "Tue 1000 joueurs"),
    ("combo_5", "5 hits in a row without taking one", "5 coups d'affilée sans en prendre"), ("combo_10", "10 hits in a row without taking one", "10 coups d'affilée sans en prendre"),
    ("combo_20", "20 hits in a row without taking one", "20 coups d'affilée sans en prendre"),
    ("streak_3", "3 kills without dying", "3 kills sans mourir"), ("streak_7", "7 kills without dying", "7 kills sans mourir"), ("streak_15", "15 kills without dying", "15 kills sans mourir"),
    ("close_1", "A kill with 2 hearts or less", "Un kill avec 2 cœurs ou moins"), ("close_10", "10 kills with 2 hearts or less", "10 kills avec 2 cœurs ou moins"),
    ("totems_25", "Pop 25 totems", "Fais sauter 25 totems adverses"),
    ("hours_10", "10 hours of play", "10 heures de jeu"), ("hours_100", "100 hours of play", "100 heures de jeu"),
]:
    add(f"nocturne.feat.{k}", en, fr)

module("menu_music", "Menu Music", "Musique du menu", "Soft music while the Nocturne menu is open.", "Une musique douce tant que le menu Nocturne est ouvert.")
setting("nocturne.module.menu_music.track", "Track", "Morceau")
setting("nocturne.module.menu_music.volume", "Volume", "Volume")
enum("menutrack", {"indigo": ("Indigo Night", "Nuit indigo"), "velours": ("Velvet", "Velours"), "cristal": ("Crystal", "Cristal"), "neon": ("Neon", "Néon"), "cosmos": ("Cosmos", "Cosmos")})


# --------------------------------------------------------------------------- main menu: the sky
for k, en, fr in [
    ("resume", "Resume", "Reprendre"), ("character", "Character", "Personnage"), ("packs", "Content", "Contenu"),
    ("singleplayer.desc", "Your worlds are waiting where you left them.", "Tes mondes t'attendent là où tu les as laissés."),
    ("multiplayer.desc", "Join your friends and your favourite servers.", "Retrouve tes amis et tes serveurs préférés."),
    ("nocturne.desc", "Shape your client: modules, HUD, colours and friends.", "Façonne ton client : modules, HUD, couleurs et amis."),
    ("character.desc", "Your skins, your accounts, your look.", "Tes skins, tes comptes, ton style."),
    ("mods.desc", "Everything installed, and its settings.", "Tout ce qui est installé, et ses réglages."),
    ("packs.desc", "Resource packs and Nocturne profiles.", "Packs de ressources et profils Nocturne."),
    ("options.desc", "Picture, sound, controls and language.", "Image, son, commandes et langue."),
    ("kicker.singleplayer", "Your worlds", "Tes mondes"), ("kicker.multiplayer", "Together", "Ensemble"),
    ("kicker.nocturne", "Your client", "Ton client"), ("kicker.character", "Your identity", "Ton identité"),
    ("kicker.mods", "Your collection", "Ta collection"), ("kicker.packs", "Your collection", "Ta collection"),
    ("kicker.options", "Settings", "Réglages"),
    ("go.resume", "Play now", "Jouer maintenant"), ("go.singleplayer", "See my worlds", "Voir mes mondes"),
    ("go.multiplayer", "See my servers", "Voir mes serveurs"), ("go.nocturne", "Open Nocturne", "Ouvrir Nocturne"),
    ("go.character", "Change skin", "Changer de skin"), ("go.mods", "Manage mods", "Gérer les mods"),
    ("go.packs", "Find packs", "Trouver des packs"), ("go.options", "All options", "Toutes les options"),
    ("card.new_world", "New world", "Nouveau monde"), ("card.new_world.desc", "Start from scratch", "Partir de zéro"),
    ("card.realms.desc", "Hosted worlds", "Mondes hébergés"), ("card.accounts.desc", "Switch player", "Changer de joueur"),
    ("card.cosmos.desc", "Choose your planet", "Choisis ta planète"), ("card.combat.desc", "PvP modules", "Modules PvP"), ("card.hud.desc", "On screen", "À l'écran"),
    ("card.appearance.desc", "Theme and colours", "Thème et couleurs"), ("card.chat.desc", "Friends", "Amis"),
    ("card.resource_packs.desc", "From Modrinth", "Depuis Modrinth"), ("card.profiles.desc", "Your setups", "Tes configurations"),
    ("card.video", "Video", "Vidéo"), ("card.video.desc", "Picture and FPS", "Image et FPS"),
    ("card.sound", "Sound", "Son"), ("card.sound.desc", "Music and volume", "Musique et volume"),
    ("card.controls", "Controls", "Commandes"), ("card.controls.desc", "Mouse and keys", "Souris et touches"),
    ("card.language", "Language", "Langue"), ("card.language.desc", "Minecraft", "Minecraft"),
    ("ago.now", "Just now", "À l'instant"), ("ago.minutes", "%s min ago", "Il y a %s min"), ("ago.hours", "%s h ago", "Il y a %s h"),
    ("ago.yesterday", "Yesterday", "Hier"), ("ago.days", "%s days ago", "Il y a %s jours"),
    ("hint", "← →  Turn the sky   ·   ↓  Shortcuts   ·   Enter  Open", "← →  Tourner le ciel   ·   ↓  Raccourcis   ·   Entrée  Ouvrir"),
    ("hint.simple", "← →  Turn the sky   ·   Enter  Open", "← →  Tourner le ciel   ·   Entrée  Ouvrir"),
    ("hint.resume", "← →  Turn the sky   ·   ↓  Shortcuts   ·   Enter  Open   ·   R  Resume", "← →  Tourner le ciel   ·   ↓  Raccourcis   ·   Entrée  Ouvrir   ·   R  Reprendre"),
]:
    add(f"nocturne.menu.{k}", en, fr)


# --------------------------------------------------------------------------- server list
for k, en, fr in [
    ("title", "Multiplayer", "Multijoueur"), ("count", "%s servers  ·  %s online", "%s serveurs  ·  %s en ligne"),
    ("direct", "Quick connect", "Connexion rapide"), ("add", "Add a server", "Ajouter un serveur"),
    ("add.desc", "Give it a name and an address: it joins your list.", "Un nom, une adresse, et il rejoint ta liste."),
    ("join", "Join", "Rejoindre"), ("edit", "Edit", "Modifier"), ("delete", "Remove", "Supprimer"),
    ("state.online", "Online", "En ligne"), ("state.offline", "Offline", "Hors ligne"), ("state.pinging", "Reaching…", "Connexion…"),
    ("state.incompatible", "Other version", "Autre version"), ("state.lan", "Local network", "Réseau local"),
    ("players", "Players", "Joueurs"), ("ping", "Ping", "Ping"), ("version", "Version", "Version"),
    ("offline.desc", "This server does not answer right now.", "Ce serveur ne répond pas pour le moment."),
    ("form.add", "New server", "Nouveau serveur"), ("form.edit", "Edit server", "Modifier le serveur"),
    ("form.direct", "Quick connect", "Connexion rapide"), ("form.delete", "Remove this server?", "Supprimer ce serveur ?"),
    ("form.delete.desc", "%s will leave your list. You can add it again at any time.", "%s quittera ta liste. Tu pourras toujours le rajouter."),
    ("form.name", "Name", "Nom"), ("form.address", "Address", "Adresse"), ("form.save", "Save", "Enregistrer"),
    ("form.connect", "Connect", "Se connecter"), ("form.cancel", "Cancel", "Annuler"), ("form.packs", "Server resource packs", "Packs du serveur"),
    ("form.packs.prompt", "Ask", "Demander"), ("form.packs.enabled", "Accept", "Accepter"), ("form.packs.disabled", "Refuse", "Refuser"),
    ("form.invalid", "This address is not valid.", "Cette adresse n'est pas valide."),
    ("default_name", "Minecraft server", "Serveur Minecraft"), ("vanilla", "Vanilla screen", "Écran vanilla"),
    ("hint", "↑ ↓  Choose   ·   Enter  Join   ·   Shift + ↑ ↓  Move   ·   F5  Refresh   ·   Esc  Back", "↑ ↓  Choisir   ·   Entrée  Rejoindre   ·   Maj + ↑ ↓  Déplacer   ·   F5  Actualiser   ·   Échap  Retour"),
]:
    add(f"nocturne.servers.{k}", en, fr)


# --------------------------------------------------------------------------- world list
for k, en, fr in [
    ("title", "Singleplayer", "Solo"), ("count", "%s worlds", "%s mondes"), ("count.one", "1 world", "1 monde"),
    ("search", "Search a world", "Chercher un monde"), ("new", "New world", "Nouveau monde"),
    ("new.kicker", "A blank page", "Page blanche"), ("new.desc", "Start from scratch, with your own rules.", "Pars de zéro, avec tes propres règles."),
    ("none", "No world has that name.", "Aucun monde ne porte ce nom."), ("create", "Create", "Créer"),
    ("play", "Play", "Jouer"), ("repair", "Repair", "Réparer"), ("details", "Find out more", "En savoir plus"),
    ("edit", "Edit", "Modifier"), ("recreate", "Re-create", "Recréer"), ("delete", "Delete", "Supprimer"),
    ("mode.survival", "Survival", "Survie"), ("mode.creative", "Creative", "Créatif"), ("mode.adventure", "Adventure", "Aventure"),
    ("mode.spectator", "Spectator", "Spectateur"), ("mode.hardcore", "Hardcore", "Hardcore"),
    ("commands", "Commands on", "Commandes activées"), ("experimental", "Experimental", "Expérimental"),
    ("problem", "Attention", "Attention"), ("corrupted", "This world is damaged. Minecraft can try to repair it.", "Ce monde est abîmé. Minecraft peut essayer de le réparer."),
    ("symlink", "This world contains links to other folders.", "Ce monde contient des liens vers d'autres dossiers."),
    ("locked", "This world is already open in another game.", "Ce monde est déjà ouvert dans un autre jeu."),
    ("conversion", "This world is too old: open it once in Minecraft 1.6.4 first.", "Ce monde est trop ancien : ouvre-le d'abord dans Minecraft 1.6.4."),
    ("incompatible", "This world cannot be opened in this version (%s).", "Ce monde ne s'ouvre pas dans cette version (%s)."),
    ("newer", "Last played in a newer version (%s): it may be damaged here.", "Joué dans une version plus récente (%s) : il risque d'être abîmé ici."),
    ("form.edit", "Edit world", "Modifier le monde"), ("form.name", "Name", "Nom"), ("form.save", "Save", "Enregistrer"),
    ("form.backup", "Back up", "Sauvegarde"), ("form.folder", "Folder", "Dossier"), ("form.more", "Advanced", "Avancé"),
    ("form.delete", "Delete this world?", "Supprimer ce monde ?"),
    ("form.delete.desc", "%s will be deleted for good, with everything you built in it.", "%s sera supprimé pour toujours, avec tout ce que tu y as construit."),
    ("form.keep", "Keep it", "Le garder"),
    ("hint", "← →  Choose   ·   Enter  Play   ·   Type to search   ·   Del  Delete   ·   Esc  Back", "← →  Choisir   ·   Entrée  Jouer   ·   Écris pour chercher   ·   Suppr  Supprimer   ·   Échap  Retour"),
]:
    add(f"nocturne.worlds.{k}", en, fr)


# --------------------------------------------------------------------------- world creation
for k, en, fr in [
    ("title", "New world", "Nouveau monde"), ("line", "The planet is your world: it changes with every choice.", "La planète, c'est ton monde : elle change à chaque choix."),
    ("name", "World name", "Nom du monde"), ("go", "Create the world", "Créer le monde"),
    ("survival.desc", "Gather, build, survive.", "Récolte, construis, survis."), ("creative.desc", "Endless blocks, and you fly.", "Blocs infinis, et tu voles."),
    ("hardcore.desc", "One life. No second chance.", "Une seule vie. Pas de retour."),
    ("difficulty", "Difficulty", "Difficulté"), ("difficulty.locked", "Always Hard in Hardcore", "Toujours Difficile en Hardcore"),
    ("type", "World type", "Type de monde"), ("seed", "Seed", "Graine"), ("seed.random", "Random", "Au hasard"), ("seed.roll", "Roll another world", "Tirer un autre monde"),
    ("commands", "Commands", "Commandes"), ("commands.desc", "Allow /gamemode, /give and other cheats", "Autorise /gamemode, /give et les autres triches"),
    ("structures", "Structures", "Structures"), ("structures.desc", "Villages, strongholds, shipwrecks…", "Villages, forteresses, épaves…"),
    ("chest", "Bonus chest", "Coffre bonus"), ("chest.desc", "A few items next to where you start", "Quelques objets à côté de ton point de départ"),
    ("rules", "Game rules", "Règles du jeu"), ("packs", "Data packs", "Packs de données"), ("experiments", "Experiments", "Expériences"),
    ("hint", "Enter  Create   ·   Tab  Next   ·   Esc  Back", "Entrée  Créer   ·   Tab  Suivant   ·   Échap  Retour"),
]:
    add(f"nocturne.create.{k}", en, fr)


def main():
    args = [a for a in sys.argv[1:] if a != "--prune"]
    root = args[0] if args else os.path.join(os.path.dirname(__file__), "..")
    out = os.path.join(root, "src", "main", "resources", "assets", "nocturne", "lang")
    os.makedirs(out, exist_ok=True)
    for index, code in enumerate(("en_us", "fr_fr")):
        data = {k: v[index] for k, v in sorted(T.items())}
        path = os.path.join(out, code + ".json")
        if os.path.exists(path) and "--prune" not in sys.argv:
            with open(path, encoding="utf-8") as f:
                lost = sorted(set(json.load(f)) - set(data))
            if lost:
                raise SystemExit(f"{code}.json has keys missing from this file (add them here, or pass --prune): {lost}")
        with open(os.path.join(out, code + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write("\n")
    print(len(T), "keys written")


if __name__ == "__main__":
    main()
