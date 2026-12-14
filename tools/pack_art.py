"""Draws the textures of the built-in packs (original pixel art). Run from the repository root."""
import pathlib
import struct
import zlib

PACKS = pathlib.Path("src/main/resources/resourcepacks")
CLEAR = (0, 0, 0, 0)

# Dye name: colour used for the tinted glass.
DYES = {
    "white": (240, 242, 245), "orange": (235, 130, 40), "magenta": (190, 80, 185), "light_blue": (100, 175, 230),
    "yellow": (240, 210, 70), "lime": (130, 200, 50), "pink": (240, 150, 175), "gray": (80, 85, 90),
    "light_gray": (160, 162, 160), "cyan": (40, 145, 155), "purple": (130, 60, 180), "blue": (55, 70, 170),
    "brown": (130, 85, 50), "green": (90, 120, 40), "red": (175, 50, 45), "black": (25, 25, 30),
}

TOTEMS = {
    # A crescent moon guardian.
    "totem_moon": ([
        "................",
        ".....oooooo.....",
        "....obbbbbbo....",
        "...obbmmbbbbo...",
        "...obmmbbbbbo...",
        "...obmmbbbbbo...",
        "...obbmmbbbbo...",
        "....obbbbbbo....",
        "..oooobbbboooo..",
        ".obbbbbbbbbbbbo.",
        "..oooobbbboooo..",
        ".....obbbbo.....",
        ".....obmmbo.....",
        ".....obbbbo.....",
        "......obbo......",
        ".......oo.......",
    ], {"o": (20, 18, 40, 255), "b": (74, 78, 130, 255), "m": (236, 232, 190, 255)}),
    # A cut gem.
    "totem_gem": ([
        "................",
        "................",
        ".....oooooo.....",
        "....olllllbo....",
        "...olllbbbbbo...",
        "..olllbbbbbbbo..",
        "..oooooooooooo..",
        "..olbbbbbbbddo..",
        "...olbbbbbddo...",
        "....olbbbddo....",
        ".....olbddo.....",
        "......oddo......",
        ".......oo.......",
        "................",
        "................",
        "................",
    ], {"o": (10, 40, 48, 255), "l": (170, 248, 232, 255), "b": (52, 196, 178, 255), "d": (24, 120, 122, 255)}),
}


def png(path, pixels):
    raw = b"".join(b"\0" + bytes(c for px in row for c in px) for row in pixels)

    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))

    path.parent.mkdir(parents=True, exist_ok=True)
    head = struct.pack(">IIBBBBB", len(pixels[0]), len(pixels), 8, 6, 0, 0, 0)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", head) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def frame(edge, fill):
    return [[edge if x in (0, 15) or y in (0, 15) else fill for x in range(16)] for y in range(16)]


def meta(name, description):
    path = PACKS / name / "pack.mcmeta"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text('{"pack":{"description":"%s","min_format":75,"max_format":75}}\n' % description, encoding="utf-8")


def main():
    block = PACKS / "clear_glass/assets/minecraft/textures/block"
    meta("clear_glass", "Nocturne clear glass")
    # Plain glass is drawn without blending: its pixels are either opaque or absent.
    plain = (222, 236, 244, 255)
    png(block / "glass.png", frame(plain, CLEAR))
    png(block / "glass_pane_top.png", frame(plain, plain))
    for dye, rgb in DYES.items():
        png(block / f"{dye}_stained_glass.png", frame(rgb + (170,), rgb + (38,)))
        png(block / f"{dye}_stained_glass_pane_top.png", frame(rgb + (200,), rgb + (200,)))

    for name, (art, palette) in TOTEMS.items():
        assert len(art) == 16 and all(len(row) == 16 for row in art), name
        meta(name, "Nocturne totem")
        png(PACKS / name / "assets/minecraft/textures/item/totem_of_undying.png",
            [[palette.get(c, CLEAR) for c in row] for row in art])


if __name__ == "__main__":
    main()
