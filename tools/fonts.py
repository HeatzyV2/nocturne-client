"""Generates Nocturne's font definitions: one per role, family and oversample variant.

Minecraft samples glyph atlases with nearest filtering, so text is only sharp when a glyph texel maps to exactly
one screen pixel. The interface unit is quantised to half pixels (0.5 to 4 physical pixels per unit) and each role
exists at the matching oversample, so variant v (1..8) rasterises glyphs at v / 2 pixels per unit.

Sizes are in interface units and must match FontRole.java. Usage: python tools/fonts.py
"""
import json
import pathlib

OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/nocturne/font"
VARIANTS = 8

# role file name -> (weight, size); "{f}" is the family prefix
FAMILY_ROLES = {
    "small": ("medium", 7),
    "body": ("regular", 8),
    "medium": ("medium", 8),
    "semibold": ("semibold", 8),
    "title": ("semibold", 14),
    "display": ("semibold", 24),
    "hero": ("semibold", 42),
    "hud": ("medium", 9),
}
FIXED_ROLES = {
    "mono": ("geistmono_medium", 8),
    "mono_hud": ("geistmono_medium", 9),
    "mono_small": ("geistmono_medium", 7),
    "icons_small": ("lucide", 8),
    "icons": ("lucide", 10),
    "icons_large": ("lucide", 15),
    "icons_hero": ("lucide", 30),
}
FAMILIES = ["geist", "inter"]


def definition(ttf, size, oversample):
    return {"providers": [{"type": "ttf", "file": f"nocturne:{ttf}.ttf", "size": size,
                           "oversample": oversample, "shift": [0, 0], "skip": ""}]}


for old in OUT.glob("*_[1-8].json"):
    old.unlink()
count = 0
for v in range(1, VARIANTS + 1):
    oversample = v / 2
    for family in FAMILIES:
        for role, (weight, size) in FAMILY_ROLES.items():
            (OUT / f"{family}_{role}_{v}.json").write_text(json.dumps(definition(f"{family}_{weight}", size, oversample)))
            count += 1
    for role, (ttf, size) in FIXED_ROLES.items():
        (OUT / f"{role}_{v}.json").write_text(json.dumps(definition(ttf, size, oversample)))
        count += 1
print(f"{count} font definitions written")
