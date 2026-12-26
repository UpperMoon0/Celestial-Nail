"""Compile the ImageGen swatches into the Minecraft entity atlas."""
from pathlib import Path
from random import Random
from PIL import Image

root = Path(__file__).resolve().parents[1]
# Keep all four quadrants at native resolution, including the edge pixels.
sheet = Image.open(root / "tools/nail-materials.png").convert("RGBA")
size = 627
assert sheet.size == (2 * size, 2 * size)
image = Image.new("RGBA", (8 * size, size))
for tile in range(4):
    x, y = tile % 2 * size, tile // 2 * size
    patch = sheet.crop((x, y, x+size, y+size))
    if tile == 3:
        # Retain the soft ice clusters while shifting the pale sky blue to azure.
        patch = patch.point([max(0, min(255, v + bias)) for bias in (-108, -55, 4, 0)
                             for v in range(256)])
    image.paste(patch, (tile * size, 0))
# Derive a second glass value for highlighted facets.
image.paste(patch.point([min(255, v+bias) for bias in (14, 43, 10, 0)
                         for v in range(256)]), (4 * size, 0))

# Preserve the three legacy effect tiles at their original visual resolution.
rng = Random(614)
for _ in range(5 * 256):
    rng.randrange(7)
for tile, base in enumerate([(4, 9, 23), (163, 231, 255), (249, 255, 255)], 5):
    effect = Image.new("RGB", (16, 16))
    for y in range(16):
        for x in range(16):
            delta = rng.choice([-2, -1, 0, 0, 0, 1, 2])
            if tile >= 6:
                delta += (y // 4) * 5 + (5 if x < 6 else -4)
            effect.putpixel((x, y), tuple(min(255, c + delta) for c in base))
    image.paste(effect.resize((size, size), Image.Resampling.NEAREST), (tile * size, 0))

target = root / "common/src/main/resources/assets/celestial_nail/textures/entity/celestial_nail.png"
target.parent.mkdir(parents=True, exist_ok=True)
image.save(target)
target.with_suffix(".png.mcmeta").write_text('{"texture":{"blur":false,"clamp":true}}\n')
print(target)
