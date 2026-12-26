"""Bake hand-pixelled nail materials into the existing eight-tile entity atlas."""
from pathlib import Path
from random import Random
from PIL import Image

root = Path(__file__).resolve().parents[1]
image = Image.new("RGBA", (128, 16))


def paint(tile, palette, rows):
    # Repeat at native texel density, including on long narrow faces.
    colors = [bytes.fromhex(color) for color in palette.split()]
    pixels = Image.new("RGBA", (len(rows[0]), len(rows)))
    for y, row in enumerate(rows):
        for x, color in enumerate(row):
            pixels.putpixel((x, y), (*colors[int(color)], 255))
    for y in range(0, 16, pixels.height):
        for x in range(0, 16, pixels.width):
            image.paste(pixels, (16 * tile + x, y))


# Tall quartz plates: four by eight repeating pattern.
paint(0, "b6bfc2 c9d1d0 daded9 e8e9df f8f6e9", [
    "3433",
    "3332",
    "2333",
    "2233",
    "3334",
    "3323",
    "3212",
    "3333",
])
paint(1, "885b38 b47c42 d3a353 edc773 ffe7a0", [
    "4332",
    "4322",
    "3221",
    "3321",
    "4432",
    "3322",
    "3221",
    "3221",
])
paint(2, "34425b 4c5d71 627589 81939d", [
    "3222",
    "2221",
    "2122",
    "1222",
    "2232",
    "2222",
    "2112",
    "2211",
])
facets = [
    "2223",
    "2233",
    "2322",
    "3221",
]
paint(3, "0a419b 146ddd 138eea 2aa5ff 78e6ff", facets)
paint(4, "1478c7 189fde 31c9fa 68edff c3ffff", facets)

# Preserve the three legacy effect tiles and their original random sequence.
rng = Random(614)
for _ in range(5 * 256):
    rng.randrange(7)
for tile, base in enumerate([(4, 9, 23), (163, 231, 255), (249, 255, 255)], 5):
    for y in range(16):
        for x in range(16):
            delta = rng.choice([-2, -1, 0, 0, 0, 1, 2])
            if tile >= 6:
                delta += (y // 4) * 5 + (5 if x < 6 else -4)
            image.putpixel((tile * 16 + x, y), tuple(min(255, c + delta) for c in base) + (255,))

target = root / "common/src/main/resources/assets/celestial_nail/textures/entity/celestial_nail.png"
target.parent.mkdir(parents=True, exist_ok=True)
image.save(target)
target.with_suffix(".png.mcmeta").write_text('{"texture":{"blur":false,"clamp":true}}\n')
print(target)
