"""Small worlds in run/saves for NOCTURNE_TEST_WORLDS=1 ./gradlew runUitest, copied from "Nocturne Test"; --clean removes them. Needs Pillow."""
import gzip, os, shutil, struct, sys, time
from PIL import Image

RUN = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "run")
SAVES = os.path.join(RUN, "saves")
# folder, name, game mode, hardcore, commands, hours since played, colour of the picture
WORLDS = [
    ("nocturne-fake-1", "Île aux Lucioles", 0, 0, 0, 2, (90, 190, 110)),
    ("nocturne-fake-2", "Royaume Écarlate", 0, 1, 0, 26, (200, 60, 50)),
    ("nocturne-fake-3", "Chantier", 1, 0, 1, 75, (230, 170, 60)),
    ("nocturne-fake-4", "Мир Полуночи", 0, 0, 0, 300, (90, 110, 220)),
    ("nocturne-fake-5", "Le tout premier monde de la bande, version longue", 2, 0, 1, 4000, None),
    ("nocturne-fake-6", "Monde abîmé", 0, 0, 0, 5000, None),
]


def put(data, kind, name, payload, size):
    tag = bytes([kind]) + struct.pack(">H", len(name)) + name.encode()
    at = data.index(tag) + len(tag)
    return data[:at] + payload + data[at + size(data, at):]


def picture(path, tint, seed):
    """A pixel landscape in the colour of the world."""
    image = Image.new("RGB", (64, 64))
    for x in range(64):
        hill = 34 + ((x * 7 + seed * 13) % 23) // 5 + abs((x + seed * 9) % 40 - 20) // 2
        for y in range(64):
            k = 0.45 + y / 90 if y < hill else 0.9 - (y - hill) / 60 - ((x * 31 + y * 17) % 7) / 40
            image.putpixel((x, y), tuple(int(max(0, min(255, c * k + (60 if y < hill else 0)))) for c in tint))
    image.save(path)


if "--clean" in sys.argv:
    shutil.rmtree(os.path.join(SAVES, "nocturne-fake-create"), ignore_errors=True)  # made by NOCTURNE_TEST_CREATE

for number, (folder, name, mode, hardcore, commands, hours, tint) in enumerate(WORLDS):
    target = os.path.join(SAVES, folder)
    if os.path.isdir(target):
        shutil.rmtree(target)
    if "--clean" in sys.argv:
        continue
    os.makedirs(target)
    data = gzip.open(os.path.join(SAVES, "Nocturne Test", "level.dat")).read()
    text = name.encode()
    data = put(data, 8, "LevelName", struct.pack(">H", len(text)) + text, lambda d, at: 2 + struct.unpack(">H", d[at:at + 2])[0])
    data = put(data, 3, "GameType", struct.pack(">i", mode), lambda d, at: 4)
    data = put(data, 1, "hardcore", bytes([hardcore]), lambda d, at: 1)
    data = put(data, 1, "allowCommands", bytes([commands]), lambda d, at: 1)
    data = put(data, 4, "LastPlayed", struct.pack(">q", int((time.time() - hours * 3600) * 1000)), lambda d, at: 8)
    with gzip.open(os.path.join(target, "level.dat"), "wb") as out:
        out.write(data[:100] if folder.endswith("6") else data)
    os.utime(os.path.join(target, "level.dat"), (time.time() - hours * 3600,) * 2)  # dates the damaged one
    if tint:
        picture(os.path.join(target, "icon.png"), tint, number)
