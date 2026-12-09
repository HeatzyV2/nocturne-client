"""Writes pre-scaled copies of the Nocturne logo (same artwork, resampled) so the interface never minifies the
512 px original by more than 1.5x on the GPU, where bilinear filtering without mipmaps would alias.

Usage: python tools/logo_sizes.py
"""
import json
import pathlib

import numpy as np
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/nocturne/textures/gui"
SIZES = [16, 24, 32, 48, 64, 96, 128, 192, 256]

src = Image.open(ROOT / "logo.png").convert("RGBA")
a = np.asarray(src).astype(np.float64) / 255.0
# Resample in premultiplied alpha so transparent pixels never bleed a dark fringe into the edges.
premul = a.copy()
premul[..., :3] *= premul[..., 3:4]
channels = [Image.fromarray(premul[..., i].astype(np.float32), mode="F") for i in range(4)]
for size in SIZES:
    out = np.stack([np.asarray(c.resize((size, size), Image.Resampling.LANCZOS)) for c in channels], axis=-1)
    out = np.clip(out, 0.0, 1.0)
    alpha = out[..., 3:4]
    rgb = np.where(alpha > 1e-6, out[..., :3] / np.maximum(alpha, 1e-6), 0.0)
    img = np.concatenate([np.clip(rgb, 0, 1), alpha], axis=-1)
    Image.fromarray((img * 255.0 + 0.5).astype(np.uint8), mode="RGBA").save(ROOT / f"logo_{size}.png", optimize=True)
    (ROOT / f"logo_{size}.png.mcmeta").write_text(json.dumps({"texture": {"blur": True, "clamp": True}}))
print("written", SIZES)
