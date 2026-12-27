#!/usr/bin/env python3
"""
Process generated 16-bit pixel art sprites, title backdrop, launcher icons, and contact sheet QA
for Stone & Siege following games/common_ui/ASSET_PIPELINE.md.
"""
import glob
import math
import os
from collections import deque
import numpy as np
from PIL import Image, ImageDraw, ImageEnhance

ART_DIR = "/Users/guy/.gemini/antigravity-cli/brain/ec5984d1-7c6a-4c69-9ca4-3a3606a2196a"
REPO_DIR = "/Users/guy/dev/android/games/stone-and-siege"
OUT_DIR = os.path.join(REPO_DIR, "app/src/main/assets/sprites")
RES_DIR = os.path.join(REPO_DIR, "app/src/main/res")
CONTACT_PATH = os.path.join(ART_DIR, "scratch/sprite_contact_sheet.png")

os.makedirs(OUT_DIR, exist_ok=True)
os.makedirs(os.path.dirname(CONTACT_PATH), exist_ok=True)

BACKDROPS = ["bg_title_keep"]
SPRITES = {
    "struct_keep": 144,
    "struct_tower": 112,
    "struct_gatehouse": 108,
    "struct_wall_stone": 92,
    "struct_wall_timber": 92,
    "unit_mason": 76,
    "unit_archer": 76,
    "unit_guard": 80,
    "enemy_raider": 80,
    "enemy_sapper": 80,
    "enemy_ram": 92,
    "enemy_ogre": 108,
    "enemy_goblin": 72,
    "portrait_noble": 128,
    "portrait_abbot": 128,
    "portrait_peasant": 128,
    "portrait_wizard": 128,
}


def find_latest(name: str) -> str:
    matches = sorted(glob.glob(os.path.join(ART_DIR, f"{name}_*.jpg")))
    if not matches:
        raise FileNotFoundError(f"Missing generated image for {name} in {ART_DIR}")
    return matches[-1]


def process_backdrop(name: str) -> Image.Image:
    img = Image.open(find_latest(name)).convert("RGB")
    img = img.resize((1024, 576), Image.Resampling.LANCZOS)
    img = ImageEnhance.Brightness(img).enhance(0.76)
    arr = np.array(img, dtype=np.float32)
    h, w, _ = arr.shape
    yy, xx = np.mgrid[0:h, 0:w]
    nx = (xx / w - 0.5) * 2.0
    ny = (yy / h - 0.5) * 2.0
    vig = np.clip(1.0 - 0.34 * (nx * nx * 0.55 + ny * ny * 0.45), 0.52, 1.0)[..., None]
    out = Image.fromarray(np.clip(arr * vig, 0, 255).astype(np.uint8), mode="RGB")
    out.save(os.path.join(OUT_DIR, f"{name}.png"), optimize=True)
    return out


def is_magenta_bg(r: int, g: int, b: int, ref_r: float, ref_g: float, ref_b: float) -> bool:
    dist = math.sqrt((r - ref_r) ** 2 + (g - ref_g) ** 2 + (b - ref_b) ** 2)
    if dist <= 78.0:
        return True
    return r > 150 and b > 150 and g < min(r, b) * 0.65 and abs(r - b) < 90


def process_sprite(name: str, target_h: int) -> Image.Image:
    arr = np.array(Image.open(find_latest(name)).convert("RGBA"), dtype=np.uint8)
    h, w, _ = arr.shape

    corners = [arr[2, 2, :3], arr[2, w - 3, :3], arr[h - 3, 2, :3], arr[h - 3, w - 3, :3]]
    ref_r, ref_g, ref_b = [float(np.median([c[i] for c in corners])) for i in range(3)]

    bg_mask = np.zeros((h, w), dtype=bool)
    visited = np.zeros((h, w), dtype=bool)
    q = deque()

    for x in range(w):
        for y in (0, h - 1):
            r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
            if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                visited[y, x] = True
                q.append((y, x))
    for y in range(h):
        for x in (0, w - 1):
            if not visited[y, x]:
                r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
                if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                    visited[y, x] = True
                    q.append((y, x))

    while q:
        cy, cx = q.popleft()
        bg_mask[cy, cx] = True
        for dy, dx in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            ny, nx = cy + dy, cx + dx
            if 0 <= ny < h and 0 <= nx < w and not visited[ny, nx]:
                visited[ny, nx] = True
                r, g, b = int(arr[ny, nx, 0]), int(arr[ny, nx, 1]), int(arr[ny, nx, 2])
                if is_magenta_bg(r, g, b, ref_r, ref_g, ref_b):
                    q.append((ny, nx))

    r_ch = arr[:, :, 0].astype(np.int16)
    g_ch = arr[:, :, 1].astype(np.int16)
    b_ch = arr[:, :, 2].astype(np.int16)
    min_rb = np.minimum(r_ch, b_ch)
    bg_mask |= (r_ch > 180) & (b_ch > 180) & (g_ch < min_rb * 0.55) & (np.abs(r_ch - b_ch) < 85)

    nbr_bg = (
        np.roll(bg_mask, -1, axis=0) | np.roll(bg_mask, 1, axis=0)
        | np.roll(bg_mask, -1, axis=1) | np.roll(bg_mask, 1, axis=1)
    )
    bg_mask |= nbr_bg & (r_ch > 165) & (b_ch > 165) & (g_ch < min_rb * 0.68) & (np.abs(r_ch - b_ch) < 95)
    arr[bg_mask, 3] = 0

    dilated = bg_mask.copy()
    for _ in range(2):
        dilated = (
            dilated | np.roll(dilated, -1, axis=0) | np.roll(dilated, 1, axis=0)
            | np.roll(dilated, -1, axis=1) | np.roll(dilated, 1, axis=1)
        )
    ys, xs = np.where(dilated & (~bg_mask))
    for y, x in zip(ys, xs):
        r, g, b = int(arr[y, x, 0]), int(arr[y, x, 1]), int(arr[y, x, 2])
        if r > g + 28 and b > g + 28:
            lum = int(0.3 * r + 0.59 * g + 0.11 * b)
            arr[y, x, 0] = min(r, max(g, lum))
            arr[y, x, 2] = min(b, max(g, lum))
            if g < min(r, b) * 0.78 and (r + b) > 260:
                arr[y, x, 3] = 64

    out = Image.fromarray(arr, mode="RGBA")
    bbox = out.getbbox()
    if bbox:
        out = out.crop((max(0, bbox[0] - 2), max(0, bbox[1] - 2), min(w, bbox[2] + 2), min(h, bbox[3] + 2)))
    if out.height > 0:
        nw = max(1, int(round(out.width * (target_h / float(out.height)))))
        out = out.resize((nw, target_h), Image.Resampling.LANCZOS)
    out.save(os.path.join(OUT_DIR, f"{name}.png"), optimize=True)
    return out


def build_launcher_foregrounds(keep_sprite: Image.Image) -> None:
    densities = {
        "mipmap-mdpi": 108,
        "mipmap-hdpi": 162,
        "mipmap-xhdpi": 216,
        "mipmap-xxhdpi": 324,
        "mipmap-xxxhdpi": 432,
    }
    for folder, size in densities.items():
        canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        safe = int(size * 0.62)
        ratio = min(safe / keep_sprite.width, safe / keep_sprite.height)
        rw = max(1, int(round(keep_sprite.width * ratio)))
        rh = max(1, int(round(keep_sprite.height * ratio)))
        resized = keep_sprite.resize((rw, rh), Image.Resampling.LANCZOS)
        canvas.alpha_composite(resized, ((size - rw) // 2, (size - rh) // 2))
        out_path = os.path.join(RES_DIR, folder, "ic_launcher_foreground.webp")
        os.makedirs(os.path.dirname(out_path), exist_ok=True)
        canvas.save(out_path, format="WEBP", quality=92, method=6)


def build_contact_sheet(backdrops: dict, sprites: dict) -> None:
    cols = 6
    cell_w, cell_h = 180, 175
    rows = math.ceil(len(sprites) / cols)
    sheet_w = cols * cell_w
    sheet_h = 220 + rows * cell_h
    sheet = Image.new("RGBA", (sheet_w, sheet_h), (24, 20, 22, 255))
    draw = ImageDraw.Draw(sheet)

    # Checkerboard across sprite area
    sq = 16
    for y in range(220, sheet_h, sq):
        for x in range(0, sheet_w, sq):
            c = (28, 22, 24, 255) if ((x // sq + y // sq) % 2 == 0) else (44, 34, 38, 255)
            draw.rectangle([x, y, x + sq - 1, y + sq - 1], fill=c)

    # Backdrop preview
    for idx, (bname, bimg) in enumerate(backdrops.items()):
        thumb = bimg.resize((360, 202), Image.Resampling.LANCZOS)
        sheet.paste(thumb, (16 + idx * 380, 10))
        draw.text((20 + idx * 380, 14), bname, fill=(255, 240, 180, 255))

    for idx, (sname, simg) in enumerate(sprites.items()):
        r = idx // cols
        c = idx % cols
        ox = c * cell_w
        oy = 220 + r * cell_h
        px = ox + (cell_w - simg.width) // 2
        py = oy + 24 + (cell_h - 32 - simg.height) // 2
        sheet.alpha_composite(simg, (px, py))
        draw.text((ox + 8, oy + 6), f"{sname} ({simg.width}x{simg.height})", fill=(240, 248, 255, 255))

    sheet.save(CONTACT_PATH)
    print(f"Contact sheet saved to {CONTACT_PATH}")


def main() -> None:
    b_imgs = {name: process_backdrop(name) for name in BACKDROPS}
    s_imgs = {name: process_sprite(name, th) for name, th in SPRITES.items()}
    build_launcher_foregrounds(s_imgs["struct_keep"])
    build_contact_sheet(b_imgs, s_imgs)
    print(f"Processed {len(b_imgs)} backdrops and {len(s_imgs)} sprites into {OUT_DIR}")


if __name__ == "__main__":
    main()
