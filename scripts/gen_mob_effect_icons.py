"""Regenerates the VanillaPlus status effect icons.

The HUD looks an effect icon up as <effect id>.withPrefix("mob_effect/"), so a
registered effect without a texture renders as the missing-model tile in the
buff corner and the inventory. 18x18 is the box the HUD blits into.

Each glyph is built as a black-on-white mask, outlined by one pixel and then
tinted, so it reads on the dark translucent HUD background and on a bright
inventory slot alike. Keep at least three empty pixels between strokes: the
outline eats one on each side.
"""

import pathlib

from PIL import Image, ImageDraw, ImageFilter

SIZE = 18
OUT = (pathlib.Path(__file__).resolve().parent.parent
       / "src/main/resources/assets/vanillaplus/textures/mob_effect")


def chevron(d, top, bottom):
    d.line([(4, bottom), (9, top), (14, bottom)], fill=255, width=2)


GLYPHS = {
    "frenzy": (lambda d: (chevron(d, 2, 7), chevron(d, 10, 15)),
               (217, 59, 59), (74, 12, 12)),
    "lava_blood": (lambda d: (d.polygon([(9, 1), (13, 10), (5, 10)], fill=255),
                              d.ellipse([(5, 7), (13, 15)], fill=255)),
                   (232, 102, 60), (79, 22, 8)),
    "void_cloak": (lambda d: (d.rectangle([(3, 3), (15, 15)], outline=255, width=2),
                              *[d.rectangle([(x, y), (x + 3, y + 3)], fill=0)
                                for x, y in ((2, 2), (13, 2), (2, 13), (13, 13))]),
                   (140, 100, 235), (35, 19, 68)),
    "gravity_shift": (lambda d: (d.line([(9, 2), (9, 9)], fill=255, width=2),
                                 d.line([(5, 7), (9, 11), (13, 7)], fill=255, width=2),
                                 d.line([(3, 15), (15, 15)], fill=255, width=2)),
                      (155, 220, 240), (26, 68, 84)),
    "deep_frost": (lambda d: (d.line([(9, 2), (9, 16)], fill=255, width=2),
                              d.line([(2, 9), (16, 9)], fill=255, width=2),
                              d.line([(6, 4), (12, 4)], fill=255, width=2),
                              d.line([(6, 14), (12, 14)], fill=255, width=2),
                              d.line([(4, 6), (4, 12)], fill=255, width=2),
                              d.line([(14, 6), (14, 12)], fill=255, width=2)),
                   (120, 225, 245), (22, 80, 101)),
    "thorns_aura": (lambda d: (d.polygon([(4, 2), (1, 14), (7, 14)], fill=255),
                               d.polygon([(14, 6), (11, 14), (17, 14)], fill=255)),
                    (110, 180, 80), (26, 55, 19)),
    # 抗性降低: a shield split by a crack — the turtle's protection broken open.
    "vulnerability": (lambda d: (d.polygon([(3, 3), (15, 3), (15, 9), (9, 16), (3, 9)], outline=255, width=2),
                                 d.line([(9, 4), (7, 8), (10, 10), (8, 14)], fill=255, width=2)),
                      (186, 120, 255), (52, 22, 92)),
}


def render(draw_glyph, fill, outline):
    glyph = Image.new("L", (SIZE, SIZE), 0)
    draw_glyph(ImageDraw.Draw(glyph))
    outlined = glyph.filter(ImageFilter.MaxFilter(3))

    image = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    image.paste((*outline, 255), (0, 0), outlined)
    image.paste((*fill, 255), (0, 0), glyph)
    return image


def preview(image):
    rows = []
    for y in range(SIZE):
        row = ""
        for x in range(SIZE):
            r, g, b, a = image.getpixel((x, y))
            if a == 0:
                row += " "
            else:
                shade = (r + g + b) / 3
                row += "@" if shade > 170 else "#" if shade > 110 else "+" if shade > 55 else "."
        rows.append(row)
    return "\n".join(rows)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for name, (draw_glyph, fill, outline) in GLYPHS.items():
        image = render(draw_glyph, fill, outline)
        image.save(OUT / f"{name}.png")
        print(f"--- {name}\n{preview(image)}")
    print(f"\nwrote {len(GLYPHS)} icons to {OUT}")


main()
