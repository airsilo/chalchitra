"""
Generates Inno Setup wizard BMPs for Chalchitra v2.0.0.
Run once: python installer/make_wizard_images.py
"""
import math
import os
from PIL import Image, ImageDraw, ImageFont

BG_DARK     = (16, 17, 21)
BG_GRAD_TOP = (26, 28, 34)
BG_GRAD_BOT = (16, 17, 21)
LIME        = (0, 217, 232)
VIOLET      = (117, 101, 255)
PINK        = (64, 158, 244)
CYAN        = (0, 217, 232)
WHITE       = (244, 245, 248)
TEXT_DIM    = (176, 181, 196)
CARD_BORDER = (58, 55, 86)

HERE = os.path.dirname(os.path.abspath(__file__))
OUT_LARGE = os.path.join(HERE, "wizard-large.bmp")
OUT_SMALL = os.path.join(HERE, "wizard-small.bmp")


def find_system_font():
    for name in ("segoeuib.ttf", "SegoeUI-Bold.ttf", "arialbd.ttf", "Arial Bold.ttf"):
        for path in (r"C:\Windows\Fonts", r"C:\Windows\System32\Fonts"):
            full = os.path.join(path, name)
            if os.path.exists(full):
                return full
    return None


def lerp(a, b, t):
    return int(round(a + (b - a) * t))


def lerp_rgb(c1, c2, t):
    return (lerp(c1[0], c2[0], t), lerp(c1[1], c2[1], t), lerp(c1[2], c2[2], t))


def grad_color(t):
    t = max(0.0, min(1.0, t))
    if t < 0.5:
        return lerp_rgb(VIOLET, PINK, t * 2.0)
    return lerp_rgb(PINK, CYAN, (t - 0.5) * 2.0)


def make_gradient(width, height, c1, c2):
    img = Image.new("RGB", (width, height), c1)
    px = img.load()
    for y in range(height):
        t = y / max(1, height - 1)
        col = lerp_rgb(c1, c2, t)
        for x in range(width):
            px[x, y] = col
    return img


def draw_logo(canvas: Image.Image, cx: int, cy: int, size: int):
    # Supersample at 4x for crisp anti-aliased edges and gradient play triangle
    scale = 4
    S = size * scale
    tile = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    tdraw = ImageDraw.Draw(tile)
    rad = int(S * 0.27)
    border_w = max(2, int(S * 0.035))
    tdraw.rounded_rectangle(
        [0, 0, S - 1, S - 1],
        radius=rad,
        fill=(*BG_DARK, 255),
        outline=(*CARD_BORDER, 255),
        width=border_w,
    )

    # Mask for gradient play triangle with rounded vertices
    mask = Image.new("L", (S, S), 0)
    mdraw = ImageDraw.Draw(mask)
    pts = [
        (S * 0.31, S * 0.22),
        (S * 0.31, S * 0.78),
        (S * 0.77, S * 0.50),
    ]
    mdraw.polygon(pts, fill=255)
    # Round corners softly via thick stroke
    corner_w = max(4, int(S * 0.08))
    mdraw.line([pts[0], pts[1], pts[2], pts[0]], fill=255, width=corner_w, joint="curve")

    grad = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    gpx = grad.load()
    for y in range(S):
        for x in range(S):
            a = mask.getpixel((x, y))
            if a:
                t = ((x / S) * 0.55 + (y / S) * 0.45)
                r, g, b = grad_color(t)
                gpx[x, y] = (r, g, b, a)

    tile = Image.alpha_composite(tile, grad)
    tile = tile.resize((size, size), Image.Resampling.LANCZOS)
    canvas.paste(tile, (cx - size // 2, cy - size // 2), tile)


def build_large(path):
    W, H = 164, 314
    img = make_gradient(W, H, BG_GRAD_TOP, BG_GRAD_BOT).convert("RGBA")
    draw = ImageDraw.Draw(img)

    # Subtle lime top glow dots
    for gx in range(14, W, 18):
        for gy in range(14, 160, 18):
            dist = math.hypot(gx - W / 2, gy - 108)
            if dist < 76:
                draw.ellipse([gx, gy, gx + 1, gy + 1], fill=(117, 101, 255, 40))

    draw_logo(img, W // 2, 108, 92)
    draw = ImageDraw.Draw(img)

    font_path = find_system_font()
    try:
        font_title = ImageFont.truetype(font_path, 18) if font_path else ImageFont.load_default()
        font_sub   = ImageFont.truetype(font_path, 10) if font_path else ImageFont.load_default()
    except Exception:
        font_title, font_sub = ImageFont.load_default(), ImageFont.load_default()

    tw = draw.textbbox((0, 0), "Chalchitra", font=font_title)[2]
    sw = draw.textbbox((0, 0), "v2.1.0 · by AirSilo", font=font_sub)[2]
    draw.text(((W - tw) // 2, 182), "Chalchitra", fill=WHITE, font=font_title)
    draw.text(((W - sw) // 2, 208), "v2.1.0 · by AirSilo", fill=TEXT_DIM, font=font_sub)
    draw.rounded_rectangle([54, 232, 110, 235], radius=2, fill=LIME)

    img.convert("RGB").save(path, "BMP")
    print(f"Wrote {path}")


def build_small(path):
    W, H = 55, 55
    img = Image.new("RGBA", (W, H), (*BG_DARK, 255))
    draw_logo(img, W // 2, H // 2, 46)
    img.convert("RGB").save(path, "BMP")
    print(f"Wrote {path}")


if __name__ == "__main__":
    build_large(OUT_LARGE)
    build_small(OUT_SMALL)
    print("Done. Wizard images ready.")
