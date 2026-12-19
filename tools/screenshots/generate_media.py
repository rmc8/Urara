"""Generate deterministic mock media for the Urara screenshot demo server.

All imagery is original procedural art; no third-party photos or logos are used
except Urara's own store icon for the demo account's avatar. Output lives in
tools/screenshots/media and is served by mock_server.py over the emulator
loopback (10.0.2.2).
"""

from __future__ import annotations

import math
import random
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parents[2]
MEDIA_DIR = Path(__file__).resolve().parent / "media"
ASSETS_DIR = ROOT / "store-assets"

LATIN_BOLD = "/System/Library/Fonts/Supplemental/Arial Rounded Bold.ttf"
if not Path(LATIN_BOLD).exists():
    LATIN_BOLD = "/System/Library/Fonts/SFNS.ttf"


def _hex(value: str) -> tuple[int, int, int]:
    value = value.lstrip("#")
    return tuple(int(value[i : i + 2], 16) for i in (0, 2, 4))


def _lerp(a: tuple[int, int, int], b: tuple[int, int, int], t: float) -> tuple[int, int, int]:
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def vertical_gradient(size: tuple[int, int], stops: list[tuple[float, str]]) -> Image.Image:
    w, h = size
    colors = [(pos, _hex(color)) for pos, color in stops]
    image = Image.new("RGB", size)
    pixels = image.load()
    for y in range(h):
        t = y / max(1, h - 1)
        c = colors[0][1]
        for idx in range(len(colors) - 1):
            p0, c0 = colors[idx]
            p1, c1 = colors[idx + 1]
            if t <= p1 or idx == len(colors) - 2:
                local = (t - p0) / max(1e-6, p1 - p0)
                local = max(0.0, min(1.0, local))
                c = _lerp(c0, c1, local)
                break
        for x in range(w):
            pixels[x, y] = c
    return image


def add_glow(image: Image.Image, center: tuple[int, int], radius: int, color: str, alpha: int) -> None:
    layer = Image.new("RGBA", image.size, (0, 0, 0, 0))
    draw = ImageDraw.Draw(layer)
    cx, cy = center
    rgb = _hex(color)
    draw.ellipse((cx - radius, cy - radius, cx + radius, cy + radius), fill=(*rgb, alpha))
    layer = layer.filter(ImageFilter.GaussianBlur(radius / 2.2))
    image.paste(layer, (0, 0), layer)


def make_avatar(name: str, top: str, bottom: str, initial: str) -> None:
    size = 256
    image = vertical_gradient((size, size), [(0.0, top), (1.0, bottom)])
    image = image.convert("RGBA")
    add_glow(image, (size // 2, int(size * 0.35)), int(size * 0.6), "#ffffff", 70)
    draw = ImageDraw.Draw(image)
    font = ImageFont.truetype(LATIN_BOLD, 132)
    bbox = draw.textbbox((0, 0), initial, font=font)
    tw, th = bbox[2] - bbox[0], bbox[3] - bbox[1]
    draw.text(
        ((size - tw) / 2 - bbox[0], (size - th) / 2 - bbox[1] - 4),
        initial,
        font=font,
        fill=(255, 255, 255, 242),
    )
    image.convert("RGB").save(MEDIA_DIR / name, quality=92)


def make_urara_avatar() -> None:
    icon_path = ASSETS_DIR / "play-icon-512.png"
    if not icon_path.exists():
        make_avatar("avatar-urara.png", "#1d9bf0", "#0b6bcb", "U")
        return
    image = Image.open(icon_path).convert("RGB").resize((256, 256), Image.LANCZOS)
    image.save(MEDIA_DIR / "avatar-urara.png")


def make_banner() -> None:
    w, h = 1500, 500
    image = vertical_gradient((w, h), [(0.0, "#5eb8f5"), (0.55, "#7c9cf5"), (1.0, "#b39af2")])
    image = image.convert("RGBA")
    rnd = random.Random(7)
    for _ in range(14):
        x = rnd.randint(0, w)
        y = rnd.randint(-80, h)
        r = rnd.randint(70, 260)
        add_glow(image, (x, y), r, "#ffffff", rnd.randint(18, 50))
    layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    draw = ImageDraw.Draw(layer)
    draw.ellipse((-260, 280, 680, 1080), fill=(255, 255, 255, 38))
    draw.ellipse((780, 240, 1900, 1200), fill=(255, 255, 255, 26))
    layer = layer.filter(ImageFilter.GaussianBlur(28))
    image.paste(layer, (0, 0), layer)
    image.convert("RGB").save(MEDIA_DIR / "banner-urara.jpg", quality=90)


def _finish(image: Image.Image, name: str, size: tuple[int, int] | None = None) -> None:
    if size is not None:
        image = image.resize(size, Image.LANCZOS)
    image.convert("RGB").save(MEDIA_DIR / name, quality=88)


def make_scene_sky(name: str = "photo-sky.jpg") -> None:
    s = 1100
    image = vertical_gradient((s, s), [(0.0, "#6db8f2"), (0.55, "#b9e2ff"), (1.0, "#f7fbff")])
    image = image.convert("RGBA")
    add_glow(image, (int(s * 0.78), int(s * 0.28)), 150, "#fff8d8", 170)
    clouds = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(clouds)
    for cx, cy, rw, rh in [
        (240, 470, 250, 78),
        (390, 430, 190, 64),
        (720, 560, 300, 86),
        (880, 520, 200, 70),
        (120, 660, 220, 68),
    ]:
        d.ellipse((cx - rw, cy - rh, cx + rw, cy + rh), fill=(255, 255, 255, 170))
    clouds = clouds.filter(ImageFilter.GaussianBlur(22))
    image.paste(clouds, (0, 0), clouds)
    # soft hills at the bottom
    d = ImageDraw.Draw(image)
    d.ellipse((-300, 790, 880, 1500), fill=(*_hex("#6aa4b8"),))
    d.ellipse((420, 850, 1750, 1600), fill=(*_hex("#4f8fa8"),))
    _finish(image, name)


def make_scene_hills(name: str = "photo-hills.jpg") -> None:
    s = 1100
    image = vertical_gradient((s, s), [(0.0, "#c7e4ff"), (0.42, "#ffe7f1"), (1.0, "#fff6e9")])
    image = image.convert("RGBA")
    add_glow(image, (int(s * 0.22), int(s * 0.24)), 135, "#fff2b8", 190)
    d = ImageDraw.Draw(image)
    d.ellipse((-260, 650, 900, 1400), fill=(*_hex("#ab83d8"),))
    d.ellipse((300, 720, 1500, 1450), fill=(*_hex("#7a6fd0"),))
    d.ellipse((650, 800, 1900, 1500), fill=(*_hex("#5867ba"),))
    _finish(image, name)


def make_scene_sea(name: str = "photo-sea.jpg") -> None:
    s = 1100
    horizon = int(s * 0.55)
    image = vertical_gradient((s, s), [(0.0, "#ffd4b8"), (0.5, "#ffe9d2"), (0.5, "#6fb8dc"), (1.0, "#2a7fb4")])
    image = image.convert("RGBA")
    add_glow(image, (int(s * 0.5), int(horizon * 0.78)), 130, "#fff1c2", 190)
    d = ImageDraw.Draw(image)
    # sun reflection strokes
    for i, width in enumerate([30, 80, 140, 210, 290]):
        y = horizon + 26 + i * 44
        d.rounded_rectangle(
            (s / 2 - width, y, s / 2 + width, y + 10),
            radius=5,
            fill=(255, 244, 210, 180 - i * 24),
        )
    _finish(image, name)


def make_scene_garden(name: str = "photo-garden.jpg") -> None:
    s = 1100
    image = vertical_gradient((s, s), [(0.0, "#e9f9ee"), (1.0, "#bfe8cd")])
    image = image.convert("RGBA")
    rnd = random.Random(42)
    layer = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    greens = ["#4aa774", "#63bd82", "#2f8f63", "#7fcf95"]
    for _ in range(46):
        cx = rnd.randint(-80, s + 80)
        cy = rnd.randint(160, s + 80)
        r = rnd.randint(80, 220)
        color = _hex(rnd.choice(greens))
        d.ellipse((cx - r, cy - r * 0.72, cx + r, cy + r * 0.72), fill=(*color, 150))
    layer = layer.filter(ImageFilter.GaussianBlur(16))
    image.paste(layer, (0, 0), layer)
    d = ImageDraw.Draw(image)
    for _ in range(26):
        cx = rnd.randint(50, s - 50)
        cy = rnd.randint(200, s - 60)
        r = rnd.randint(8, 20)
        d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(*_hex(rnd.choice(["#ffb3c9", "#fff2b5", "#ffffff"])), 230))
    _finish(image, name)


def make_scene_dawn(name: str = "photo-dawn.jpg") -> None:
    s = 1100
    image = vertical_gradient((s, s), [(0.0, "#8e7cc3"), (0.42, "#f7a6a0"), (0.72, "#ffd7a8"), (1.0, "#fff0d9")])
    image = image.convert("RGBA")
    add_glow(image, (int(s * 0.5), int(s * 0.62)), 155, "#fff3c4", 200)
    d = ImageDraw.Draw(image)
    d.ellipse((-350, 720, 800, 1550), fill=(*_hex("#7b5ea7"),))
    d.ellipse((420, 790, 1650, 1520), fill=(*_hex("#5e4b8e"),))
    _finish(image, name)


def make_scene_night(name: str = "photo-night.jpg") -> None:
    s = 1100
    image = vertical_gradient((s, s), [(0.0, "#0b1c3a"), (0.6, "#1e3d6b"), (1.0, "#4f6f9e")])
    image = image.convert("RGBA")
    rnd = random.Random(9)
    d = ImageDraw.Draw(image)
    for _ in range(120):
        cx = rnd.randint(0, s)
        cy = rnd.randint(0, int(s * 0.62))
        r = rnd.choice([1, 1, 2, 2, 3])
        shade = rnd.randint(190, 255)
        d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(shade, shade, 255, rnd.randint(140, 240)))
    add_glow(image, (820, 210), 95, "#fff5d6", 220)
    d.ellipse((795, 185, 845, 235), fill=(255, 248, 220, 240))
    d.ellipse((-280, 760, 780, 1500), fill=(*_hex("#122a4a"),))
    d.ellipse((460, 810, 1700, 1550), fill=(*_hex("#0d203a"),))
    _finish(image, name)


def make_link_thumb(name: str = "link-thumb.jpg") -> None:
    w, h = 900, 600
    image = vertical_gradient((w, h), [(0.0, "#e8f1ff"), (1.0, "#dfe8ff")])
    image = image.convert("RGBA")
    add_glow(image, (140, 120), 200, "#9ec9ff", 150)
    add_glow(image, (760, 500), 220, "#e0b8ff", 140)
    d = ImageDraw.Draw(image)
    d.rounded_rectangle((250, 110, 650, 490), radius=28, fill=(255, 255, 255, 235))
    d.rounded_rectangle((300, 170, 520, 194), radius=12, fill=(*_hex("#1d9bf0"), 235))
    d.rounded_rectangle((300, 230, 600, 246), radius=8, fill=(*_hex("#9fb3c8"),))
    d.rounded_rectangle((300, 268, 570, 284), radius=8, fill=(*_hex("#b6c6d8"),))
    d.rounded_rectangle((300, 306, 610, 322), radius=8, fill=(*_hex("#b6c6d8"),))
    d.rounded_rectangle((300, 380, 600, 440), radius=16, fill=(*_hex("#dbeafe"),))
    _finish(image, name)


def main() -> None:
    MEDIA_DIR.mkdir(parents=True, exist_ok=True)
    make_urara_avatar()
    make_avatar("avatar-aoi.png", "#58c4dd", "#2a8fb3", "A")
    make_avatar("avatar-ren.png", "#ffa07a", "#e0604a", "R")
    make_avatar("avatar-mina.png", "#d6a4ff", "#8e5fd6", "M")
    make_avatar("avatar-kai.png", "#6fd6a8", "#2e9e77", "K")
    make_avatar("avatar-sora.png", "#8fa8ff", "#5768d6", "S")
    make_banner()
    make_scene_sky()
    make_scene_hills()
    make_scene_sea()
    make_scene_garden()
    make_scene_dawn()
    make_scene_night()
    make_link_thumb()
    print(f"Generated mock media in {MEDIA_DIR}")


if __name__ == "__main__":
    main()
