"""Local servers that only answer the server list ping, for NOCTURNE_TEST_SERVERS=1 ./gradlew runUitest. Needs Pillow."""
import base64, io, json, socket, threading, time
from PIL import Image, ImageDraw

SERVERS = [  # colour, motd, online, max, version, protocol (None: the client's own), seconds before the pong
    ((90, 90, 255), "§9§lHYPERNOVA §8» §bLa galaxie du mini-jeu\n§7Nouvelle saison §e★ §fBedWars · SkyWars", 18452, 50000, "Velocity 1.8-1.21", None, 0.02),
    ((60, 190, 90), "§a§lVerdania §7- §fSurvie entre amis\n§2✿ §7Saison 4 ouverte", 23, 80, "Paper 1.21.11", None, 0.09),
    ((230, 50, 60), "§c§lCRIMSON §4PvP §8| §7Crystal, Anchor, Mace\n§e⚔ Tournoi ce soir 21h", 412, 1000, "Purpur 1.21.11", None, 0.18),
    ((255, 170, 40), "§6§lSkyline §e§lNetwork", 3204, 10000, "BungeeCord", None, 0.4),
    ((160, 160, 165), "§fДобро пожаловать!", 7, 40, "Fabric 1.21.11", None, 0.05),
    ((150, 90, 220), "§dUn serveur resté en 1.8", 2, 20, "Spigot 1.8.8", 47, 0.05),
]


def varint(n):
    out = b""
    while True:
        b, n = n & 127, n >> 7
        out += bytes([b | (128 if n else 0)])
        if not n:
            return out


def read_varint(f):
    v = s = 0
    while True:
        b = f.read(1)
        if not b:
            raise EOFError
        v |= (b[0] & 127) << s
        s += 7
        if b[0] < 128:
            return v


def icon(color):
    # No background, like many real server logos: a frame around the picture would show.
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.polygon([(32, 6), (58, 32), (32, 58), (6, 32)], fill=color + (255,))
    d.polygon([(32, 18), (46, 32), (32, 46), (18, 32)], fill=(255, 255, 255, 230))
    out = io.BytesIO()
    im.save(out, "PNG")
    return "data:image/png;base64," + base64.b64encode(out.getvalue()).decode()


def client(sock, spec):
    color, motd, online, limit, version, protocol, delay = spec
    try:
        f = sock.makefile("rb")
        mine = 0
        while True:
            packet = io.BytesIO(f.read(read_varint(f)))
            kind = read_varint(packet)
            if kind == 0 and not mine:
                mine = read_varint(packet)
                if packet.getvalue()[-1] == 2:  # a login: nothing to join here
                    return
            elif kind == 0:
                body = json.dumps({"version": {"name": version, "protocol": protocol or mine}, "description": {"text": motd},
                                   "players": {"online": online, "max": limit, "sample": [{"name": n, "id": "00000000-0000-0000-0000-00000000000%d" % i} for i, n in enumerate(("Lune", "Orion"), 1)]},
                                   "favicon": icon(color)}).encode()
                data = b"\0" + varint(len(body)) + body
                sock.sendall(varint(len(data)) + data)
            elif kind == 1:
                time.sleep(delay)
                data = b"\1" + packet.read(8)
                sock.sendall(varint(len(data)) + data)
    except (EOFError, OSError):
        pass
    finally:
        sock.close()


def serve(port, spec):
    with socket.create_server(("127.0.0.1", port)) as s:
        while True:
            threading.Thread(target=client, args=(s.accept()[0], spec), daemon=True).start()


for i, spec in enumerate(SERVERS):
    threading.Thread(target=serve, args=(25601 + i, spec), daemon=True).start()
print("ready", flush=True)
time.sleep(240)
