#!/usr/bin/env python3
"""
Generate crisp 16-bit SNES pixel-art terrain prop sprites (prop_trees, prop_quarry, prop_cliff)
with dark outlines and warm sunlit shading on transparent RGBA canvases.
"""
import os
from PIL import Image, ImageDraw

OUT_DIR = "/Users/guy/dev/android/games/stone-and-siege/app/src/main/assets/sprites"
os.makedirs(OUT_DIR, exist_ok=True)


def add_outline(img: Image.Image, outline=(18, 22, 24, 255)) -> Image.Image:
    w, h = img.size
    src = img.load()
    out = img.copy()
    dst = out.load()
    for y in range(h):
        for x in range(w):
            if src[x, y][3] == 0:
                for dy, dx in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < w and 0 <= ny < h and src[nx, ny][3] > 200:
                        dst[x, y] = outline
                        break
    return out


def make_trees() -> Image.Image:
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)

    # Back-left pine tree
    d.rectangle([7, 21, 10, 27], fill=(92, 58, 34, 255))
    d.rectangle([8, 21, 9, 27], fill=(122, 82, 50, 255))
    d.polygon([(9, 4), (2, 15), (16, 15)], fill=(26, 74, 38, 255))
    d.polygon([(9, 8), (2, 19), (16, 19)], fill=(32, 92, 46, 255))
    d.polygon([(9, 12), (2, 23), (16, 23)], fill=(24, 70, 36, 255))
    # Sunlit highlights on left-top facets
    d.polygon([(9, 5), (5, 13), (9, 13)], fill=(54, 132, 62, 255))
    d.polygon([(9, 9), (5, 17), (9, 17)], fill=(64, 150, 72, 255))

    # Front-right broad oak/pine cluster
    d.rectangle([19, 22, 23, 29], fill=(84, 52, 30, 255))
    d.rectangle([20, 22, 21, 29], fill=(118, 78, 46, 255))
    d.ellipse([12, 11, 29, 25], fill=(28, 84, 42, 255))
    d.ellipse([14, 9, 28, 22], fill=(42, 112, 54, 255))
    d.ellipse([15, 10, 24, 18], fill=(72, 158, 76, 255))
    d.rectangle([17, 12, 20, 14], fill=(104, 188, 96, 255))

    im = add_outline(im)
    return im.resize((96, 96), Image.Resampling.NEAREST)


def make_quarry() -> Image.Image:
    im = Image.new("RGBA", (32, 28), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)

    # Dark quarry pit base
    d.ellipse([2, 14, 29, 25], fill=(64, 72, 84, 255))
    # Main jagged limestone outcrop
    d.polygon([(5, 22), (8, 8), (16, 5), (25, 10), (27, 22)], fill=(110, 122, 138, 255))
    d.polygon([(8, 8), (16, 5), (18, 14), (7, 17)], fill=(154, 168, 184, 255))
    d.polygon([(16, 5), (25, 10), (22, 18), (17, 14)], fill=(86, 96, 112, 255))
    # Cut stone blocks stacked in foreground
    d.rectangle([6, 18, 14, 24], fill=(142, 156, 172, 255))
    d.rectangle([6, 18, 14, 20], fill=(184, 198, 214, 255))
    d.rectangle([15, 19, 24, 24], fill=(128, 142, 158, 255))
    d.rectangle([15, 19, 24, 21], fill=(172, 186, 202, 255))
    # Leaning wooden pickaxe
    d.line([(20, 10), (27, 21)], fill=(146, 96, 52, 255), width=2)
    d.line([(17, 12), (23, 8)], fill=(208, 218, 228, 255), width=2)

    im = add_outline(im)
    return im.resize((96, 84), Image.Resampling.NEAREST)


def make_cliff() -> Image.Image:
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)

    # Tall rugged highland crag
    d.polygon([(3, 28), (6, 10), (14, 4), (23, 7), (29, 17), (28, 28)], fill=(72, 80, 94, 255))
    # Sunlit left-upper facets
    d.polygon([(6, 10), (14, 4), (16, 16), (6, 20)], fill=(116, 128, 144, 255))
    d.polygon([(14, 4), (23, 7), (20, 15), (16, 15)], fill=(96, 108, 124, 255))
    # Deep shadow fissures
    d.polygon([(16, 16), (29, 17), (28, 28), (15, 28)], fill=(52, 60, 72, 255))
    # Moss tufts on top ridge
    d.rectangle([10, 6, 17, 8], fill=(66, 128, 62, 255))
    d.rectangle([7, 11, 11, 13], fill=(56, 114, 54, 255))
    d.rectangle([19, 8, 23, 10], fill=(78, 144, 70, 255))

    im = add_outline(im)
    return im.resize((96, 96), Image.Resampling.NEAREST)


def main() -> None:
    make_trees().save(os.path.join(OUT_DIR, "prop_trees.png"), optimize=True)
    make_quarry().save(os.path.join(OUT_DIR, "prop_quarry.png"), optimize=True)
    make_cliff().save(os.path.join(OUT_DIR, "prop_cliff.png"), optimize=True)
    print("Generated prop_trees.png, prop_quarry.png, prop_cliff.png")


if __name__ == "__main__":
    main()
