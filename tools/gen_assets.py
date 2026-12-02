#!/usr/bin/env python3
"""VibeCraft asset generator.

Generates every non-code asset the mod needs so the repository stays
reproducible:

  * 32x32 block / item textures (procedural, palette driven, seamless)
  * 64x64 entity textures
  * block + item models
  * dimension / dimension_type / biome / noise_settings / material_rule /
    placed_feature JSON for all ten dimensions
  * en_us translation keys

Run from the repository root:  python3 tools/gen_assets.py
"""

from __future__ import annotations

import json
import math
import os
import random
import shutil
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src" / "main" / "resources"
TEX = RES / "assets" / "vibecraft" / "textures"
MODELS = RES / "assets" / "vibecraft" / "models"
DATA = RES / "data" / "vibecraft"
LANG = RES / "assets" / "vibecraft" / "lang"

BLOCK_TEX = TEX / "block"
ITEM_TEX = TEX / "item"
ENTITY_TEX = TEX / "entity"

SIZE = 32


# --------------------------------------------------------------------------
# palette helpers
# --------------------------------------------------------------------------
def clamp(v: float, lo: int = 0, hi: int = 255) -> int:
	return max(lo, min(hi, int(round(v))))


def mix(a, b, t: float):
	return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(3))


def shade(c, f: float):
	return tuple(clamp(v * f) for v in c)


def jitter(c, rnd: random.Random, amount: float):
	return tuple(clamp(v + rnd.uniform(-amount, amount)) for v in c)


def hexrgb(s: str):
	s = s.lstrip("#")
	return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


# --------------------------------------------------------------------------
# texture primitives
# --------------------------------------------------------------------------
def noise_fill(size, base, rnd, amount=14.0, scale=1.0):
	img = Image.new("RGBA", (size, size))
	px = img.load()
	for y in range(size):
		for x in range(size):
			n = math.sin((x * 0.7 + y * 1.3) * scale) * 0.5 + math.sin((x * 2.1 - y * 0.9) * scale) * 0.5
			c = jitter(base, rnd, amount)
			c = tuple(clamp(c[i] + n * amount * 0.5) for i in range(3))
			px[x, y] = (*c, 255)
	return img


def speckle(img, rnd, colors, density=0.10, size=1):
	px = img.load()
	w, h = img.size
	for _ in range(int(w * h * density)):
		x, y = rnd.randrange(w), rnd.randrange(h)
		c = rnd.choice(colors)
		for dy in range(size):
			for dx in range(size):
				px[(x + dx) % w, (y + dy) % h] = (*c, 255)
	return img


def border(img, color, width=1, alpha=255):
	px = img.load()
	w, h = img.size
	for i in range(width):
		for x in range(w):
			px[x, i] = (*color, alpha)
			px[x, h - 1 - i] = (*color, alpha)
		for y in range(h):
			px[i, y] = (*color, alpha)
			px[w - 1 - i, y] = (*color, alpha)
	return img


def bevel(img, light=1.35, dark=0.62):
	px = img.load()
	w, h = img.size
	for x in range(w):
		for y in range(h):
			r, g, b, a = px[x, y]
			f = 1.0
			if y == 0 or x == 0:
				f = light
			elif y == h - 1 or x == w - 1:
				f = dark
			px[x, y] = (clamp(r * f), clamp(g * f), clamp(b * f), a)
	return img


def cracks(img, rnd, color, count=5, alpha=110):
	px = img.load()
	w, h = img.size
	for _ in range(count):
		x, y = rnd.randrange(w), rnd.randrange(h)
		steps = rnd.randint(4, 10)
		for _ in range(steps):
			dx = rnd.choice((-1, 0, 1))
			dy = rnd.choice((-1, 0, 1))
			x = (x + dx) % w
			y = (y + dy) % h
			r, g, b, a = px[x, y]
			px[x, y] = (clamp(r * 0.6 + color[0] * 0.4), clamp(g * 0.6 + color[1] * 0.4),
			            clamp(b * 0.6 + color[2] * 0.4), alpha)
	return img


def gem(img, rnd, color, highlight, facets=7):
	"""Draw a faceted crystal blob in the middle of the texture."""
	px = img.load()
	w, h = img.size
	cx, cy = w / 2, h / 2
	r = w * 0.34
	for y in range(h):
		for x in range(w):
			dx, dy = x - cx, y - cy
			d = math.hypot(dx, dy)
			if d > r:
				continue
			ang = math.atan2(dy, dx)
			f = 0.72 + 0.42 * math.cos(ang * facets + d * 0.22)
			f *= 1.0 - 0.35 * (d / r)
			c = shade(color, f)
			if d < r * 0.32:
				c = mix(c, highlight, 0.55)
			px[x, y] = (*c, 255)
	return img


def glow(img, color, radius=6, strength=0.55):
	w, h = img.size
	base = img.copy()
	halo = Image.new("RGBA", (w, h), (0, 0, 0, 0))
	hp = halo.load()
	for y in range(h):
		for x in range(w):
			d = min(math.hypot(x - w / 2, y - h / 2), w)
			f = max(0.0, 1.0 - d / (radius * 2.2)) ** 2 * strength
			hp[x, y] = (*color, clamp(f * 255))
	halo = halo.filter(ImageFilter.GaussianBlur(radius * 0.35))
	out = Image.alpha_composite(base, halo)
	return out


def overlay_noise(img, rnd, amount=10):
	px = img.load()
	w, h = img.size
	for y in range(h):
		for x in range(w):
			r, g, b, a = px[x, y]
			n = rnd.uniform(-amount, amount)
			px[x, y] = (clamp(r + n), clamp(g + n), clamp(b + n), a)
	return img


def save(img, path: Path):
	path.parent.mkdir(parents=True, exist_ok=True)
	img.save(path)


# --------------------------------------------------------------------------
# block texture recipes
# --------------------------------------------------------------------------
def tex_stone(name, base, dark, light, rnd, cracks_n=4):
	img = noise_fill(SIZE, base, rnd, 16)
	img = speckle(img, rnd, [dark, light], 0.16)
	img = cracks(img, rnd, dark, cracks_n)
	img = bevel(img, 1.18, 0.8)
	return img


def tex_ore(name, base, gemcolor, highlight, rnd):
	img = tex_stone(name, base, shade(base, 0.6), shade(base, 1.25), rnd, 3)
	img = gem(img, rnd, gemcolor, highlight, 6)
	img = speckle(img, rnd, [gemcolor, highlight], 0.05)
	return img


def tex_metal(name, base, dark, light, rnd):
	img = noise_fill(SIZE, base, rnd, 8)
	px = img.load()
	for y in range(SIZE):
		f = 1.0 + 0.10 * math.sin(y * 0.9)
		for x in range(SIZE):
			r, g, b, a = px[x, y]
			px[x, y] = (clamp(r * f), clamp(g * f), clamp(b * f), a)
	img = speckle(img, rnd, [dark, light], 0.10)
	img = border(img, dark, 1)
	img = bevel(img, 1.22, 0.72)
	return img


def tex_wood(name, base, dark, light, rnd):
	img = noise_fill(SIZE, base, rnd, 10)
	px = img.load()
	for x in range(SIZE):
		f = 1.0 + 0.16 * math.sin(x * 1.7) + 0.07 * math.sin(x * 4.3)
		for y in range(SIZE):
			r, g, b, a = px[x, y]
			px[x, y] = (clamp(r * f), clamp(g * f), clamp(b * f), a)
	img = speckle(img, rnd, [dark], 0.07)
	img = border(img, dark, 1)
	return img


def tex_planks(name, base, dark, light, rnd):
	img = noise_fill(SIZE, base, rnd, 8)
	px = img.load()
	for y in range(SIZE):
		if y % 8 == 0:
			for x in range(SIZE):
				px[x, y] = (*dark, 255)
		f = 1.0 + 0.09 * math.sin(y * 2.1)
		for x in range(SIZE):
			r, g, b, a = px[x, y]
			if y % 8 != 0:
				px[x, y] = (clamp(r * f), clamp(g * f), clamp(b * f), a)
	img = speckle(img, rnd, [light], 0.05)
	return img


def tex_leaves(name, base, dark, light, rnd):
	img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
	px = img.load()
	for y in range(SIZE):
		for x in range(SIZE):
			if rnd.random() < 0.86:
				c = jitter(base, rnd, 22)
				if rnd.random() < 0.18:
					c = dark
				elif rnd.random() < 0.14:
					c = light
				px[x, y] = (*c, 255)
	img = img.filter(ImageFilter.GaussianBlur(0.4))
	return img


def tex_grass_top(name, base, dark, light, rnd):
	img = noise_fill(SIZE, base, rnd, 20, 1.6)
	img = speckle(img, rnd, [dark, light, shade(base, 1.2)], 0.22)
	return img


def tex_sand(name, base, dark, light, rnd):
	img = noise_fill(SIZE, base, rnd, 12)
	img = speckle(img, rnd, [dark, light], 0.20)
	return img


def tex_liquid(name, base, dark, light, rnd):
	img = noise_fill(SIZE, base, rnd, 10, 0.8)
	px = img.load()
	for y in range(SIZE):
		f = 1.0 + 0.13 * math.sin(y * 0.8 + 1.2)
		for x in range(SIZE):
			r, g, b, a = px[x, y]
			px[x, y] = (clamp(r * f), clamp(g * f), clamp(b * f), 255)
	img = speckle(img, rnd, [light], 0.06)
	return img


def tex_glow(name, base, light, rnd):
	img = noise_fill(SIZE, base, rnd, 12)
	img = speckle(img, rnd, [light, shade(base, 1.3)], 0.18)
	img = glow(img, light, 7, 0.6)
	img = bevel(img, 1.2, 0.85)
	return img


def tex_brick(name, base, mortar, dark, light, rnd, rows=4):
	img = Image.new("RGBA", (SIZE, SIZE), (*mortar, 255))
	d = ImageDraw.Draw(img)
	bh = SIZE // rows
	bw = SIZE // 2
	for r in range(rows):
		off = (bw // 2) if r % 2 else 0
		for c in range(-1, 3):
			x0 = c * bw + off
			y0 = r * bh
			col = jitter(base, rnd, 12)
			d.rectangle([x0 + 1, y0 + 1, x0 + bw - 2, y0 + bh - 2], fill=(*col, 255))
			d.line([x0 + 1, y0 + 1, x0 + bw - 2, y0 + 1], fill=(*light, 255))
			d.line([x0 + 1, y0 + bh - 2, x0 + bw - 2, y0 + bh - 2], fill=(*dark, 255))
	img = overlay_noise(img, rnd, 6)
	return img


def tex_tile(name, base, dark, light, rnd, n=4):
	img = noise_fill(SIZE, base, rnd, 8)
	d = ImageDraw.Draw(img)
	step = SIZE // n
	for i in range(n + 1):
		d.line([i * step, 0, i * step, SIZE], fill=(*dark, 255))
		d.line([0, i * step, SIZE, i * step], fill=(*dark, 255))
	for i in range(n):
		for j in range(n):
			if (i + j) % 2 == 0:
				d.rectangle([i * step + 1, j * step + 1, (i + 1) * step - 2, (j + 1) * step - 2],
				            fill=(*shade(base, 1.12), 255))
	img = speckle(img, rnd, [light], 0.05)
	return img


def tex_pillar(name, base, dark, light, rnd):
	img = noise_fill(SIZE, base, rnd, 8)
	px = img.load()
	for x in range(SIZE):
		f = 1.0 + 0.14 * math.cos((x - SIZE / 2) * 0.55)
		for y in range(SIZE):
			r, g, b, a = px[x, y]
			px[x, y] = (clamp(r * f), clamp(g * f), clamp(b * f), a)
	img = border(img, dark, 1)
	return img


def tex_plate(name, base, dark, light, rnd, bolts=True):
	img = noise_fill(SIZE, base, rnd, 7)
	img = border(img, dark, 2)
	img = bevel(img, 1.2, 0.7)
	if bolts:
		d = ImageDraw.Draw(img)
		for (bx, by) in ((4, 4), (SIZE - 5, 4), (4, SIZE - 5), (SIZE - 5, SIZE - 5)):
			d.ellipse([bx - 1, by - 1, bx + 1, by + 1], fill=(*light, 255))
	return img


def tex_vent(name, base, dark, light, rnd):
	img = noise_fill(SIZE, base, rnd, 6)
	d = ImageDraw.Draw(img)
	for i in range(3, SIZE - 2, 4):
		d.rectangle([3, i, SIZE - 4, i + 2], fill=(*dark, 255))
		d.line([3, i, SIZE - 4, i], fill=(*light, 255))
	img = border(img, dark, 1)
	return img


def tex_crop(name, base, dark, light, rnd, tall=False):
	img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
	d = ImageDraw.Draw(img)
	stalks = 5 if not tall else 4
	for i in range(stalks):
		x = 4 + i * (SIZE - 8) // max(1, stalks - 1)
		h = SIZE - 6 - (i % 2) * 3
		d.line([x, SIZE - 2, x, SIZE - h], fill=(*dark, 255), width=2)
		for k in range(3):
			yy = SIZE - 6 - k * 5
			if yy < 3:
				break
			d.line([x, yy, x - 3, yy - 3], fill=(*base, 255), width=2)
			d.line([x, yy, x + 3, yy - 4], fill=(*light, 255), width=2)
	return img


def tex_mushroom(name, cap, capdark, stem, rnd, spots):
	img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
	d = ImageDraw.Draw(img)
	d.rectangle([13, 16, 18, SIZE - 2], fill=(*stem, 255))
	d.ellipse([4, 4, SIZE - 5, 21], fill=(*cap, 255))
	d.ellipse([4, 4, SIZE - 5, 21], outline=(*capdark, 255))
	for (sx, sy, sr) in spots:
		d.ellipse([sx - sr, sy - sr, sx + sr, sy + sr], fill=(*shade(cap, 1.45), 255))
	img = img.filter(ImageFilter.GaussianBlur(0.35))
	return img


def tex_portal(name, inner, outer, rnd):
	img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
	px = img.load()
	for y in range(SIZE):
		for x in range(SIZE):
			d = math.hypot(x - SIZE / 2, y - SIZE / 2) / (SIZE / 2)
			if d <= 1.0:
				f = 0.55 + 0.6 * math.sin(d * 9.0 + x * 0.4 + y * 0.3)
				c = mix(inner, outer, min(1.0, d))
				c = shade(c, max(0.35, f))
				px[x, y] = (*c, 255)
	img = glow(img, outer, 8, 0.5)
	return img


def tex_crystal_cluster(name, base, light, rnd):
	img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
	d = ImageDraw.Draw(img)
	shards = [(8, 24, 5, 12), (14, 26, 6, 18), (21, 25, 5, 14), (11, 20, 4, 9), (18, 21, 4, 10)]
	for (x, y, w, h) in shards:
		d.polygon([(x, y), (x + w, y - 2), (x + w - 1, y - h), (x + 1, y - h + 2)], fill=(*base, 255))
		d.line([(x + 1, y - h + 2), (x + w - 1, y - h)], fill=(*light, 255))
	img = glow(img, light, 6, 0.35)
	return img


# --------------------------------------------------------------------------
# item textures
# --------------------------------------------------------------------------
def item_gem(name, color, highlight, rnd):
	img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
	img = gem(img, rnd, color, highlight, 6)
	img = img.filter(ImageFilter.GaussianBlur(0.3))
	return img


def item_ingot(name, color, highlight, rnd):
	img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
	d = ImageDraw.Draw(img)
	d.polygon([(6, 20), (10, 12), (24, 12), (27, 20)], fill=(*color, 255))
	d.polygon([(6, 20), (27, 20), (25, 24), (8, 24)], fill=(*shade(color, 0.72), 255))
	d.line([(10, 12), (24, 12)], fill=(*highlight, 255), width=2)
	img = img.filter(ImageFilter.GaussianBlur(0.3))
	return img


def item_dust(name, color, highlight, rnd):
	img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
	d = ImageDraw.Draw(img)
	for _ in range(90):
		x, y = rnd.gauss(16, 6), rnd.gauss(17, 6)
		r = rnd.uniform(1, 2.6)
		c = mix(color, highlight, rnd.random() * 0.7)
		d.ellipse([x - r, y - r, x + r, y + r], fill=(*c, 255))
	return img


def item_food(name, color, dark, rnd, kind="berry"):
	img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
	d = ImageDraw.Draw(img)
	if kind == "berry":
		for (cx, cy, r) in ((12, 18, 6), (20, 19, 5), (16, 11, 5)):
			d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=(*color, 255))
			d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=(*dark, 255))
		d.line([16, 8, 18, 3], fill=(*shade(color, 0.6), 255), width=2)
	elif kind == "meat":
		d.ellipse([5, 9, 27, 25], fill=(*color, 255))
		d.ellipse([9, 12, 20, 19], fill=(*shade(color, 1.25), 255))
		d.arc([5, 9, 27, 25], 200, 340, fill=(*dark, 255), width=2)
	else:
		d.ellipse([6, 8, 26, 26], fill=(*color, 255))
		d.ellipse([6, 8, 26, 26], outline=(*dark, 255))
	img = img.filter(ImageFilter.GaussianBlur(0.3))
	return img


def item_tool(name, head, handle, rnd, kind="pickaxe"):
	img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
	d = ImageDraw.Draw(img)
	d.line([8, 26, 22, 10], fill=(*handle, 255), width=3)
	d.line([9, 26, 23, 10], fill=(*shade(handle, 1.3), 255), width=1)
	if kind == "pickaxe":
		d.line([10, 10, 26, 14], fill=(*head, 255), width=4)
		d.line([10, 10, 12, 16], fill=(*shade(head, 0.7), 255), width=2)
	elif kind == "axe":
		d.polygon([(14, 6), (26, 8), (25, 18), (15, 16)], fill=(*head, 255))
	elif kind == "sword":
		d.line([10, 24, 24, 8], fill=(*head, 255), width=4)
		d.line([8, 20, 14, 26], fill=(*shade(head, 0.8), 255), width=3)
	else:  # shovel
		d.polygon([(18, 6), (26, 10), (20, 18), (14, 14)], fill=(*head, 255))
	img = img.filter(ImageFilter.GaussianBlur(0.3))
	return img


def item_orb(name, color, highlight, rnd):
	img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
	img = gem(img, rnd, color, highlight, 8)
	img = glow(img, highlight, 8, 0.55)
	return img


# --------------------------------------------------------------------------
# entity textures (64x64 humanoid layout)
# --------------------------------------------------------------------------
def entity_texture(name, body, dark, light, eye, rnd, pattern="plain"):
	img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
	d = ImageDraw.Draw(img)
	# head 8x8 at (0,0), body 8x12 at (16,16), arms, legs (0,16)/(16,48) etc.
	d.rectangle([0, 0, 7, 7], fill=(*body, 255))
	d.rectangle([8, 0, 15, 7], fill=(*shade(body, 0.9), 255))
	d.rectangle([16, 16, 23, 27], fill=(*body, 255))
	d.rectangle([24, 16, 31, 27], fill=(*shade(body, 0.92), 255))
	d.rectangle([40, 16, 47, 27], fill=(*body, 255))
	d.rectangle([32, 16, 39, 27], fill=(*shade(body, 0.88), 255))
	d.rectangle([0, 16, 7, 27], fill=(*shade(body, 0.95), 255))
	d.rectangle([8, 16, 15, 27], fill=(*shade(body, 0.85), 255))
	d.rectangle([16, 48, 23, 59], fill=(*dark, 255))
	d.rectangle([24, 48, 31, 59], fill=(*shade(dark, 0.9), 255))
	d.rectangle([0, 32, 7, 43], fill=(*shade(body, 0.9), 255))
	d.rectangle([8, 32, 15, 43], fill=(*shade(body, 0.8), 255))
	# eyes on the front face of the head (8..15, 0..7)
	d.rectangle([9, 3, 11, 4], fill=(*eye, 255))
	d.rectangle([13, 3, 15, 4], fill=(*eye, 255))
	if pattern == "spots":
		for _ in range(26):
			x, y = rnd.randrange(64), rnd.randrange(64)
			d.ellipse([x, y, x + 2, y + 2], fill=(*dark, 255))
	elif pattern == "stripes":
		for y in range(0, 64, 4):
			d.line([0, y, 63, y], fill=(*dark, 90))
	elif pattern == "glow":
		for _ in range(18):
			x, y = rnd.randrange(64), rnd.randrange(64)
			d.ellipse([x, y, x + 3, y + 3], fill=(*light, 255))
	img = img.filter(ImageFilter.GaussianBlur(0.3))
	return img


# --------------------------------------------------------------------------
# palettes: all ten dimensions
# --------------------------------------------------------------------------
DIMENSIONS = [
	dict(
		id="verdant_hollow", name="Verdant Hollow", sky=0x2E5B3A, fog=0x24462C,
		grass=0x4E8C3A, foliage=0x2F6B2A, water=0x2E7D6B,
		base="moss", sub="rooted_dirt", accent="emerald",
		crystal=0x3BE07A, crystal_hi=0xB6FFD2, liquid=0x2E7D6B,
		biome="verdant_hollow", monster="mossling", passive="sproutling", boss="hollow_warden",
		light=0x9BE86B, dark=0x1B3A22, fog2=0x2E5B3A,
	),
	dict(
		id="emberfall", name="Emberfall", sky=0x2A0B06, fog=0x3A0D05,
		grass=0x6B2A12, foliage=0x4A1A0A, water=0xFF5A1E,
		base="basalt", sub="magma", accent="copper",
		crystal=0xFF7A1E, crystal_hi=0xFFE08A, liquid=0xFF4A10,
		biome="emberfall", monster="cinder_hound", passive="ash_ram", boss="ember_tyrant",
		light=0xFFB347, dark=0x1A0703, fog2=0x521204,
	),
	dict(
		id="frostmire", name="Frostmire", sky=0x9FD4E8, fog=0xBEE6F2,
		grass=0xD8F1F7, foliage=0x8FC7D8, water=0x3E7FA8,
		base="packed_ice", sub="snow", accent="lapis",
		crystal=0x7FE3FF, crystal_hi=0xE8FBFF, liquid=0x2E6E9E,
		biome="frostmire", monster="frost_warg", passive="snow_hare", boss="rime_colossus",
		light=0xE8FBFF, dark=0x2C4E63, fog2=0x7FB6CC,
	),
	dict(
		id="crystal_spires", name="Crystal Spires", sky=0x1B1038, fog=0x2A1A55,
		grass=0x6A4BB5, foliage=0x4A2F8F, water=0x8F5BFF,
		base="amethyst", sub="calcite", accent="amethyst",
		crystal=0xB57BFF, crystal_hi=0xF0E0FF, liquid=0x7A3FE0,
		biome="crystal_spires", monster="shardling", passive="prism_moth", boss="prism_matriarch",
		light=0xD9B8FF, dark=0x150B2E, fog2=0x3A2470,
	),
	dict(
		id="mushroom_depths", name="Mushroom Depths", sky=0x120A1C, fog=0x1E1030,
		grass=0x7A4B8F, foliage=0x5A2F6B, water=0x4B2E6B,
		base="mycelium", sub="mud", accent="redstone",
		crystal=0xFF4B8F, crystal_hi=0xFFD0E0, liquid=0x6B2E8F,
		biome="mushroom_depths", monster="sporeling", passive="cap_hopper", boss="myconid_king",
		light=0xFF8FC0, dark=0x0E0716, fog2=0x2A1740,
	),
	dict(
		id="skybound_isles", name="Skybound Isles", sky=0x8FC7F0, fog=0xD8ECFF,
		grass=0x7FD46B, foliage=0x4BAF5B, water=0x6BC7E8,
		base="calcite", sub="snow", accent="diamond",
		crystal=0x8FE8FF, crystal_hi=0xFFFFFF, liquid=0x4B9FD8,
		biome="skybound_isles", monster="gale_hawk", passive="cloud_puff", boss="tempest_roc",
		light=0xFFFFFF, dark=0x2E5A7A, fog2=0xA8D4F0,
	),
	dict(
		id="sunken_abyss", name="Sunken Abyss", sky=0x02141F, fog=0x032A3A,
		grass=0x1E5A4B, foliage=0x14453A, water=0x0E6E8F,
		base="prismarine", sub="clay", accent="gold",
		crystal=0x2EE8C8, crystal_hi=0xC8FFF4, liquid=0x0A5A7A,
		biome="sunken_abyss", monster="drowned_reaver", passive="reef_glider", boss="abyssal_leviathan",
		light=0x6BE8D8, dark=0x01101A, fog2=0x043444,
	),
	dict(
		id="clockwork_foundry", name="Clockwork Foundry", sky=0x2B2118, fog=0x3A2E20,
		grass=0x8F6B3A, foliage=0x6B4B2A, water=0xD88F1E,
		base="copper", sub="iron", accent="copper",
		crystal=0xFFB84B, crystal_hi=0xFFE8B0, liquid=0xE8A020,
		biome="clockwork_foundry", monster="gearling", passive="bolt_beetle", boss="foreman_prime",
		light=0xFFD88F, dark=0x140E08, fog2=0x4A3A28,
	),
	dict(
		id="voidscar", name="Voidscar", sky=0x05010A, fog=0x0A0212,
		grass=0x2A1A3A, foliage=0x1A0E2A, water=0x6B2E8F,
		base="obsidian", sub="blackstone", accent="amethyst",
		crystal=0x9B4BFF, crystal_hi=0xE0C8FF, liquid=0x3A0E5A,
		biome="voidscar", monster="void_reaper", passive="null_wisp", boss="the_unmade",
		light=0xB57BFF, dark=0x030006, fog2=0x120424,
	),
	dict(
		id="candy_chaos", name="Candy Chaos", sky=0xFFB8D8, fog=0xFFD8EC,
		grass=0xFF8FC8, foliage=0xFF5BA8, water=0x8FE8FF,
		base="pink_wool", sub="white_wool", accent="gold",
		crystal=0xFF4BA8, crystal_hi=0xFFE8F4, liquid=0xFF7BC8,
		biome="candy_chaos", monster="gingerbread_raider", passive="gummy_bear", boss="sugar_overlord",
		light=0xFFE8F4, dark=0x7A2E52, fog2=0xFFC8E0,
	),
]

# block families generated per dimension
FAMILIES = [
	("base", "base"),
	("sub", "sub"),
	("brick", "brick"),
	("tile", "tile"),
	("pillar", "pillar"),
	("plate", "plate"),
	("vent", "vent"),
	("glow", "glow"),
	("ore", "ore"),
	("crystal", "crystal_block"),
	("cluster", "crystal_cluster"),
	("portal", "portal"),
	("grass_top", "grass_top"),
	("path", "path"),
]


def base_color(dim, key):
	return {
		"verdant_hollow": dict(base=0x3E6B2A, sub=0x5A3E22, brick=0x4E7A3A, tile=0x2E5B3A,
		                        pillar=0x6B8F4A, plate=0x8FAF6B, vent=0x2A4A22, glow=0x9BE86B,
		                        ore=0x4E7A3A, crystal=0x3BE07A, grass=0x4E8C3A, path=0x8F7A4A),
		"emberfall": dict(base=0x2A2A2E, sub=0x8F2A0E, brick=0x3A2A22, tile=0x4A1A0A,
		                   pillar=0x5A3A2A, plate=0x6B4B3A, vent=0x1A1A1E, glow=0xFF7A1E,
		                   ore=0x3A2A22, crystal=0xFF7A1E, grass=0x6B2A12, path=0x4A3A2A),
		"frostmire": dict(base=0xBEE6F2, sub=0xE8FBFF, brick=0x9FC7D8, tile=0x7FB6CC,
		                   pillar=0xD8F1F7, plate=0x8FB6C7, vent=0x6B9EB3, glow=0x7FE3FF,
		                   ore=0xA8D4E8, crystal=0x7FE3FF, grass=0xD8F1F7, path=0xC8DCE8),
		"crystal_spires": dict(base=0x3A2470, sub=0x6A4BB5, brick=0x4A2F8F, tile=0x2A1A55,
		                        pillar=0x8F6BD8, plate=0x6A4BB5, vent=0x1B1038, glow=0xB57BFF,
		                        ore=0x4A2F8F, crystal=0xB57BFF, grass=0x6A4BB5, path=0x5A3F9F),
		"mushroom_depths": dict(base=0x2A1740, sub=0x4B2E6B, brick=0x3A2050, tile=0x1E1030,
		                         pillar=0x6B4B8F, plate=0x5A3F7A, vent=0x120A1C, glow=0xFF4B8F,
		                         ore=0x3A2050, crystal=0xFF4B8F, grass=0x7A4B8F, path=0x4B3A5A),
		"skybound_isles": dict(base=0xE8F4FF, sub=0xFFFFFF, brick=0xD8ECFF, tile=0xC8E0F7,
		                        pillar=0xF4FAFF, plate=0xD8E8F4, vent=0xA8C7D8, glow=0x8FE8FF,
		                        ore=0xD8ECFF, crystal=0x8FE8FF, grass=0x7FD46B, path=0xE0D8C8),
		"sunken_abyss": dict(base=0x0E4A5A, sub=0x1E5A4B, brick=0x14453A, tile=0x0A3444,
		                      pillar=0x2E7D8F, plate=0x1E5A6B, vent=0x02141F, glow=0x2EE8C8,
		                      ore=0x14453A, crystal=0x2EE8C8, grass=0x1E5A4B, path=0x2E5A5A),
		"clockwork_foundry": dict(base=0x8F5A1E, sub=0x5A4A3A, brick=0x7A4B1E, tile=0x4A3A28,
		                           pillar=0xB57A2E, plate=0x8F6B3A, vent=0x2B2118, glow=0xFFB84B,
		                           ore=0x7A4B1E, crystal=0xFFB84B, grass=0x8F6B3A, path=0x6B5A4A),
		"voidscar": dict(base=0x0A0212, sub=0x1A0E2A, brick=0x150826, tile=0x05010A,
		                  pillar=0x2A1A3A, plate=0x1F1230, vent=0x030006, glow=0x9B4BFF,
		                  ore=0x150826, crystal=0x9B4BFF, grass=0x2A1A3A, path=0x241436),
		"candy_chaos": dict(base=0xFF8FC8, sub=0xFFD8EC, brick=0xFF5BA8, tile=0xFFB8D8,
		                     pillar=0xFFE8F4, plate=0xFFC8E0, vent=0xE86BA8, glow=0xFF4BA8,
		                     ore=0xFFB8D8, crystal=0xFF4BA8, grass=0xFF8FC8, path=0xFFE8C8),
	}[dim["id"]]


def gen_block_textures():
	BLOCK_TEX.mkdir(parents=True, exist_ok=True)
	for dim in DIMENSIONS:
		rnd = random.Random("vc-" + dim["id"])
		c = base_color(dim, None)
		dark = shade(hexrgb("%06X" % c["base"]), 0.55)
		light = shade(hexrgb("%06X" % c["base"]), 1.35)
		specs = {
			"base": lambda: tex_stone("base", hexrgb("%06X" % c["base"]), dark, light, rnd, 5),
			"sub": lambda: tex_stone("sub", hexrgb("%06X" % c["sub"]), shade(hexrgb("%06X" % c["sub"]), 0.6),
			                       shade(hexrgb("%06X" % c["sub"]), 1.3), rnd, 3),
			"brick": lambda: tex_brick("brick", hexrgb("%06X" % c["brick"]), shade(hexrgb("%06X" % c["tile"]), 0.7),
			                         dark, light, rnd, 4),
			"tile": lambda: tex_tile("tile", hexrgb("%06X" % c["tile"]), dark, light, rnd, 4),
			"pillar": lambda: tex_pillar("pillar", hexrgb("%06X" % c["pillar"]), dark, light, rnd),
			"plate": lambda: tex_plate("plate", hexrgb("%06X" % c["plate"]), dark, light, rnd),
			"vent": lambda: tex_vent("vent", hexrgb("%06X" % c["vent"]), dark, light, rnd),
			"glow": lambda: tex_glow("glow", hexrgb("%06X" % c["glow"]), light, rnd),
			"ore": lambda: tex_ore("ore", hexrgb("%06X" % c["ore"]), hexrgb("%06X" % dim["crystal"]),
			                       hexrgb("%06X" % dim["crystal_hi"]), rnd),
			"crystal_block": lambda: tex_stone("crystal_block", hexrgb("%06X" % c["crystal"]),
			                                   shade(hexrgb("%06X" % c["crystal"]), 0.55),
			                                   hexrgb("%06X" % dim["crystal_hi"]), rnd, 2),
			"crystal_cluster": lambda: tex_crystal_cluster("crystal_cluster", hexrgb("%06X" % c["crystal"]),
			                                              hexrgb("%06X" % dim["crystal_hi"]), rnd),
			"portal": lambda: tex_portal("portal", hexrgb("%06X" % dim["crystal"]),
			                             hexrgb("%06X" % dim["crystal_hi"]), rnd),
			"grass_top": lambda: tex_grass_top("grass_top", hexrgb("%06X" % c["grass"]),
			                                   shade(hexrgb("%06X" % c["grass"]), 0.6),
			                                   shade(hexrgb("%06X" % c["grass"]), 1.4), rnd),
			"path": lambda: tex_sand("path", hexrgb("%06X" % c["path"]),
			                         shade(hexrgb("%06X" % c["path"]), 0.7),
			                         shade(hexrgb("%06X" % c["path"]), 1.25), rnd),
		}
		for key, fn in specs.items():
			img = fn()
			if key in ("crystal_block", "crystal_cluster", "glow", "portal"):
				img = glow(img, hexrgb("%06X" % dim["crystal_hi"]), 6, 0.35)
			save(img, BLOCK_TEX / f"{dim['id']}_{key}.png")

	# generic blocks
	rnd = random.Random("vc-generic")
	generic = {
		"vibe_ore": lambda: tex_ore("vibe_ore", hexrgb("4A4A52"), hexrgb("3BE0C8"), hexrgb("C8FFF4"), rnd),
		"vibe_block": lambda: tex_metal("vibe_block", hexrgb("2E8F8F"), hexrgb("1A5A5A"), hexrgb("8FE8E8"), rnd),
		"rift_ore": lambda: tex_ore("rift_ore", hexrgb("3A2A4A"), hexrgb("B57BFF"), hexrgb("E8D8FF"), rnd),
		"rift_block": lambda: tex_stone("rift_block", hexrgb("4A2E6B"), hexrgb("2A1740"), hexrgb("9B6BD8"), rnd, 3),
		"blood_ore": lambda: tex_ore("blood_ore", hexrgb("4A2A2A"), hexrgb("E83A3A"), hexrgb("FFB0B0"), rnd),
		"blight_block": lambda: tex_stone("blight_block", hexrgb("2A3A1E"), hexrgb("16220E"), hexrgb("5A7A3A"), rnd, 6),
		"void_ore": lambda: tex_ore("void_ore", hexrgb("1A1226"), hexrgb("9B4BFF"), hexrgb("D8B8FF"), rnd),
		"candy_block": lambda: tex_stone("candy_block", hexrgb("FF8FC8"), hexrgb("C85A98"), hexrgb("FFD8EC"), rnd, 2),
		"chocolate_block": lambda: tex_stone("chocolate_block", hexrgb("5A3A22"), hexrgb("3A2412"), hexrgb("8F5A3A"), rnd, 2),
		"brittle_block": lambda: tex_stone("brittle_block", hexrgb("E8D8A8"), hexrgb("B8A878"), hexrgb("FFF4D8"), rnd, 7),
		"marsh_block": lambda: tex_stone("marsh_block", hexrgb("3A4A2A"), hexrgb("22300E"), hexrgb("6B8F4A"), rnd, 5),
		"ash_block": lambda: tex_stone("ash_block", hexrgb("5A5A5A"), hexrgb("3A3A3A"), hexrgb("8F8F8F"), rnd, 4),
		"ember_glass": lambda: tex_stone("ember_glass", hexrgb("8F2A0E"), hexrgb("5A1806"), hexrgb("FF7A3A"), rnd, 2),
		"frost_glass": lambda: tex_stone("frost_glass", hexrgb("BFE8F7"), hexrgb("8FC7D8"), hexrgb("FFFFFF"), rnd, 2),
		"prism_glass": lambda: tex_stone("prism_glass", hexrgb("8F5BFF"), hexrgb("5A2EB8"), hexrgb("D8C8FF"), rnd, 2),
		"clock_glass": lambda: tex_stone("clock_glass", hexrgb("D8A84B"), hexrgb("A87A2E"), hexrgb("FFE8A8"), rnd, 2),
		"spore_block": lambda: tex_stone("spore_block", hexrgb("6B4B8F"), hexrgb("4A2E6B"), hexrgb("B58FD8"), rnd, 5),
		"coral_block_vc": lambda: tex_stone("coral_block_vc", hexrgb("2E8F7A"), hexrgb("1A5A4B"), hexrgb("6BE8C8"), rnd, 4),
		"cloud_block": lambda: tex_stone("cloud_block", hexrgb("F4FAFF"), hexrgb("D8E8F4"), hexrgb("FFFFFF"), rnd, 1),
		"gear_block": lambda: tex_plate("gear_block", hexrgb("8F6B3A"), hexrgb("5A4222"), hexrgb("D8A85A"), rnd),
		"brick_vc": lambda: tex_brick("brick_vc", hexrgb("8F4B3A"), hexrgb("5A2E22"), hexrgb("3A1A12"), hexrgb("C87A5A"), rnd, 4),
		"planks_vc": lambda: tex_planks("planks_vc", hexrgb("8F6B3A"), hexrgb("5A4222"), hexrgb("C89A5A"), rnd),
		"log_vc": lambda: tex_wood("log_vc", hexrgb("6B4B2A"), hexrgb("4A3018"), hexrgb("9B7A4A"), rnd),
		"leaves_vc": lambda: tex_leaves("leaves_vc", hexrgb("4BAF5B"), hexrgb("2E7A3A"), hexrgb("8FE86B"), rnd),
		"glowcap": lambda: tex_mushroom("glowcap", hexrgb("FF4B8F"), hexrgb("B82E6B"), hexrgb("E8D8C8"), rnd,
		                                 [(12, 11, 3), (20, 13, 2), (16, 8, 2)]),
		"mycelium_vc": lambda: tex_stone("mycelium_vc", hexrgb("8F6B9B"), hexrgb("5A3F6B"), hexrgb("C8A8D8"), rnd, 5),
		"packed_snow_vc": lambda: tex_stone("packed_snow_vc", hexrgb("E8F4FF"), hexrgb("B8D0E0"), hexrgb("FFFFFF"), rnd, 2),
		"obsidian_vc": lambda: tex_stone("obsidian_vc", hexrgb("150826"), hexrgb("0A0212"), hexrgb("4A2E6B"), rnd, 4),
		"magma_vc": lambda: tex_glow("magma_vc", hexrgb("8F2A0E"), hexrgb("FFB347"), rnd),
		"soul_sand_vc": lambda: tex_stone("soul_sand_vc", hexrgb("6B5A4A"), hexrgb("4A3A2E"), hexrgb("9B8A6B"), rnd, 6),
		"purpur_vc": lambda: tex_tile("purpur_vc", hexrgb("A87AC8"), hexrgb("7A4B9B"), hexrgb("D8B8F0"), rnd, 3),
		"prismarine_vc": lambda: tex_tile("prismarine_vc", hexrgb("2E7D6B"), hexrgb("1A5A4B"), hexrgb("6BC7A8"), rnd, 5),
		"quartz_vc": lambda: tex_stone("quartz_vc", hexrgb("E8E0D8"), hexrgb("B8AFA8"), hexrgb("FFFFFF"), rnd, 1),
		"basalt_vc": lambda: tex_stone("basalt_vc", hexrgb("3A3A42"), hexrgb("22222A"), hexrgb("6B6B7A"), rnd, 5),
		"deepslate_vc": lambda: tex_stone("deepslate_vc", hexrgb("4A4A52"), hexrgb("2E2E36"), hexrgb("7A7A88"), rnd, 5),
		"tuff_vc": lambda: tex_stone("tuff_vc", hexrgb("6B6B62"), hexrgb("4A4A42"), hexrgb("9B9B8F"), rnd, 5),
		"dripstone_vc": lambda: tex_stone("dripstone_vc", hexrgb("8F6B5A"), hexrgb("5A4232"), hexrgb("C89A7A"), rnd, 4),
		"amethyst_vc": lambda: tex_stone("amethyst_vc", hexrgb("8F5BFF"), hexrgb("5A2EB8"), hexrgb("D8B8FF"), rnd, 2),
		"copper_vc": lambda: tex_metal("copper_vc", hexrgb("B56B3A"), hexrgb("8F4B22"), hexrgb("E8A86B"), rnd),
		"iron_vc": lambda: tex_metal("iron_vc", hexrgb("B8B8C0"), hexrgb("8F8F98"), hexrgb("E8E8F0"), rnd),
		"gold_vc": lambda: tex_metal("gold_vc", hexrgb("E8C84B"), hexrgb("B89B22"), hexrgb("FFF0A8"), rnd),
		"diamond_vc": lambda: tex_stone("diamond_vc", hexrgb("5BE8E0"), hexrgb("2EB8B0"), hexrgb("C8FFFA"), rnd, 2),
		"emerald_vc": lambda: tex_stone("emerald_vc", hexrgb("3BE07A"), hexrgb("22A854"), hexrgb("B6FFD2"), rnd, 2),
		"lapis_vc": lambda: tex_stone("lapis_vc", hexrgb("2E5BC8"), hexrgb("1A3A8F"), hexrgb("8FAFE8"), rnd, 2),
		"redstone_vc": lambda: tex_stone("redstone_vc", hexrgb("C82E2E"), hexrgb("8F1A1A"), hexrgb("FF8F8F"), rnd, 2),
	}
	for name, fn in generic.items():
		save(fn(), BLOCK_TEX / f"{name}.png")


def gen_item_textures():
	ITEM_TEX.mkdir(parents=True, exist_ok=True)
	rnd = random.Random("vc-items")
	items = {}
	for dim in DIMENSIONS:
		items[f"{dim['id']}_gem"] = lambda d=dim: item_gem(d["id"], hexrgb("%06X" % d["crystal"]),
		                                                   hexrgb("%06X" % d["crystal_hi"]), rnd)
		items[f"{dim['id']}_ingot"] = lambda d=dim: item_ingot(d["id"], hexrgb("%06X" % d["crystal"]),
		                                                    hexrgb("%06X" % d["crystal_hi"]), rnd)
		items[f"{dim['id']}_dust"] = lambda d=dim: item_dust(d["id"], hexrgb("%06X" % d["crystal"]),
		                                                   hexrgb("%06X" % d["crystal_hi"]), rnd)
		items[f"{dim['id']}_orb"] = lambda d=dim: item_orb(d["id"], hexrgb("%06X" % d["crystal"]),
		                                                 hexrgb("%06X" % d["crystal_hi"]), rnd)
		items[f"{dim['id']}_food"] = lambda d=dim: item_food(d["id"], hexrgb("%06X" % d["crystal"]),
		                                                   shade(hexrgb("%06X" % d["crystal"]), 0.55), rnd)
		items[f"{dim['id']}_meat"] = lambda d=dim: item_food(d["id"], hexrgb("C85A4A"),
		                                                   hexrgb("7A2E22"), rnd, "meat")
		items[f"{dim['id']}_sword"] = lambda d=dim: item_tool(d["id"], hexrgb("%06X" % d["crystal"]),
		                                                    hexrgb("6B4B2A"), rnd, "sword")
		items[f"{dim['id']}_pickaxe"] = lambda d=dim: item_tool(d["id"], hexrgb("%06X" % d["crystal"]),
		                                                     hexrgb("6B4B2A"), rnd, "pickaxe")
		items[f"{dim['id']}_axe"] = lambda d=dim: item_tool(d["id"], hexrgb("%06X" % d["crystal"]),
		                                                  hexrgb("6B4B2A"), rnd, "axe")
		items[f"{dim['id']}_shovel"] = lambda d=dim: item_tool(d["id"], hexrgb("%06X" % d["crystal"]),
		                                                     hexrgb("6B4B2A"), rnd, "shovel")
		items[f"{dim['id']}_portal_key"] = lambda d=dim: item_orb(d["id"], hexrgb("%06X" % d["crystal"]),
		                                                       hexrgb("%06X" % d["crystal_hi"]), rnd)
	items["vibe_ingot"] = lambda: item_ingot("vibe", hexrgb("2E8F8F"), hexrgb("8FE8E8"), rnd)
	items["vibe_dust"] = lambda: item_dust("vibe", hexrgb("3BE0C8"), hexrgb("C8FFF4"), rnd)
	items["rift_shard"] = lambda: item_gem("rift", hexrgb("B57BFF"), hexrgb("E8D8FF"), rnd)
	items["blood_vial"] = lambda: item_orb("blood", hexrgb("E83A3A"), hexrgb("FFB0B0"), rnd)
	items["blight_sample"] = lambda: item_dust("blight", hexrgb("5A7A3A"), hexrgb("B6D88F"), rnd)
	items["void_dust"] = lambda: item_dust("void", hexrgb("9B4BFF"), hexrgb("D8B8FF"), rnd)
	items["candy_shard"] = lambda: item_gem("candy", hexrgb("FF4BA8"), hexrgb("FFE8F4"), rnd)
	items["chocolate_bar"] = lambda: item_food("chocolate", hexrgb("5A3A22"), hexrgb("3A2412"), rnd, "bar")
	items["gear"] = lambda: item_ingot("gear", hexrgb("B58A4B"), hexrgb("E8C88F"), rnd)
	items["compass_vc"] = lambda: item_orb("compass", hexrgb("2E5BC8"), hexrgb("C8D8FF"), rnd)
	items["totem_vc"] = lambda: item_orb("totem", hexrgb("E8C84B"), hexrgb("FFF4C8"), rnd)
	items["heart_container"] = lambda: item_orb("heart", hexrgb("E83A5A"), hexrgb("FFB8C8"), rnd)
	for name, fn in items.items():
		save(fn(), ITEM_TEX / f"{name}.png")


def gen_entity_textures():
	ENTITY_TEX.mkdir(parents=True, exist_ok=True)
	for dim in DIMENSIONS:
		rnd = random.Random("vc-ent-" + dim["id"])
		base = hexrgb("%06X" % dim["crystal"])
		dark = shade(base, 0.55)
		light = hexrgb("%06X" % dim["crystal_hi"])
		eye = hexrgb("%06X" % dim["light"])
		for suffix, pattern in (("", "plain"), ("_alt", "spots")):
			img = entity_texture(dim["id"], base, dark, light, eye, rnd, pattern)
			save(img, ENTITY_TEX / f"{dim['monster']}{suffix}.png")
			save(entity_texture("p", shade(base, 1.15), dark, light, eye, rnd, "stripes"),
			     ENTITY_TEX / f"{dim['passive']}.png")
			save(entity_texture("b", shade(base, 0.8), dark, light, eye, rnd, "glow"),
			     ENTITY_TEX / f"{dim['boss']}.png")
	rnd = random.Random("vc-ent-extra")
	save(entity_texture("wisp", hexrgb("8FE8FF"), hexrgb("4B9FD8"), hexrgb("FFFFFF"),
	                     hexrgb("FFFFFF"), rnd, "glow"), ENTITY_TEX / "null_wisp.png")


# --------------------------------------------------------------------------
# models
# --------------------------------------------------------------------------
def gen_models():
	block_models = MODELS / "block"
	item_models = MODELS / "item"
	block_models.mkdir(parents=True, exist_ok=True)
	item_models.mkdir(parents=True, exist_ok=True)

	solid = [d["id"] + "_" + k for d in DIMENSIONS for k in
	         ("base", "sub", "brick", "tile", "pillar", "plate", "vent", "glow", "ore",
	          "crystal_block", "path", "grass_top")]
	solid += ["vibe_ore", "vibe_block", "rift_ore", "rift_block", "blood_ore", "blight_block",
	          "void_ore", "candy_block", "chocolate_block", "brittle_block", "marsh_block",
	          "ash_block", "ember_glass", "frost_glass", "prism_glass", "clock_glass",
	          "spore_block", "coral_block_vc", "cloud_block", "gear_block", "brick_vc",
	          "planks_vc", "log_vc", "mycelium_vc", "packed_snow_vc", "obsidian_vc",
	          "magma_vc", "soul_sand_vc", "purpur_vc", "prismarine_vc", "quartz_vc",
	          "basalt_vc", "deepslate_vc", "tuff_vc", "dripstone_vc", "amethyst_vc",
	          "copper_vc", "iron_vc", "gold_vc", "diamond_vc", "emerald_vc", "lapis_vc",
	          "redstone_vc"]
	for name in solid:
		(block_models / f"{name}.json").write_text(json.dumps({
			"parent": "minecraft:block/cube_all",
			"textures": {"all": f"vibecraft:block/{name}"},
		}, indent=2))

	# grass-like top block uses the top texture on top, path texture on the sides
	for d in DIMENSIONS:
		name = d["id"] + "_grass_top"
		(block_models / f"{name}.json").write_text(json.dumps({
			"parent": "minecraft:block/cube",
			"textures": {
				"particle": f"vibecraft:block/{d['id']}_base",
				"down": f"vibecraft:block/{d['id']}_base",
				"up": f"vibecraft:block/{d['id']}_grass_top",
				"north": f"vibecraft:block/{d['id']}_path",
				"south": f"vibecraft:block/{d['id']}_path",
				"west": f"vibecraft:block/{d['id']}_path",
				"east": f"vibecraft:block/{d['id']}_path",
			},
		}, indent=2))

	# cross-shaped plants
	plants = [d["id"] + "_crystal_cluster" for d in DIMENSIONS] + ["glowcap"]
	for name in plants:
		(block_models / f"{name}.json").write_text(json.dumps({
			"parent": "minecraft:block/cross",
			"textures": {"cross": f"vibecraft:block/{name}"},
		}, indent=2))

	# portals
	for d in DIMENSIONS:
		name = d["id"] + "_portal"
		(block_models / f"{name}.json").write_text(json.dumps({
			"parent": "minecraft:block/cube_all",
			"textures": {"all": f"vibecraft:block/{name}"},
		}, indent=2))

	item_models = MODELS / "item"
	gen_items = [f"{d['id']}_{k}" for d in DIMENSIONS
	             for k in ("gem", "ingot", "dust", "orb", "food", "meat", "sword",
	                       "pickaxe", "axe", "shovel", "portal_key")]
	gen_items += ["vibe_ingot", "vibe_dust", "rift_shard", "blood_vial", "blight_sample",
	              "void_dust", "candy_shard", "chocolate_bar", "gear", "compass_vc",
	              "totem_vc", "heart_container"]
	for name in gen_items:
		(item_models / f"{name}.json").write_text(json.dumps({
			"parent": "minecraft:item/generated",
			"textures": {"layer0": f"vibecraft:item/{name}"},
		}, indent=2))

	# block items reuse the block model
	block_items = [n for n in solid]
	block_items += [d["id"] + "_" + k for d in DIMENSIONS for k in ("crystal_cluster", "portal")]
	block_items += ["glowcap"]
	for name in block_items:
		(item_models / f"{name}.json").write_text(json.dumps({
			"parent": f"vibecraft:block/{name}",
		}, indent=2))


# --------------------------------------------------------------------------
# worldgen JSON
# --------------------------------------------------------------------------
def wj(path: Path, data):
	path.parent.mkdir(parents=True, exist_ok=True)
	path.write_text(json.dumps(data, indent=2))


def gen_dimension_types():
	out = DATA / "dimension_type"
	skylit = ("verdant_hollow", "frostmire", "skybound_isles", "candy_chaos")
	for d in DIMENSIONS:
		sky = d["id"] in skylit
		attrs = {
			"minecraft:visual/fog_color": "#%06x" % d["fog"],
			"minecraft:visual/sky_color": "#%06x" % d["sky"],
			"minecraft:visual/water_fog_color": "#%06x" % d["water"],
			"minecraft:visual/cloud_color": "#ff%06x" % d["sky"],
			"minecraft:visual/cloud_height": 160.0,
			"minecraft:visual/ambient_light_color": "#%06x" % d["light"],
			"minecraft:visual/star_brightness": 0.6 if d["id"] in ("voidscar", "crystal_spires") else 0.25,
			"minecraft:gameplay/bed_rule": {"can_set_spawn": "always", "can_sleep": "when_dark",
				"error_message": {"translate": "block.minecraft.bed.no_sleep"}},
			"minecraft:gameplay/straw_bed_rule": {"can_set_spawn": "never", "can_sleep": "when_dark",
				"destroy_on_leave": True, "error_message": {"translate": "block.minecraft.bed.no_sleep"}},
			"minecraft:gameplay/nether_portal_spawns_piglin": False,
			"minecraft:gameplay/respawn_anchor_works": d["id"] == "emberfall",
			"minecraft:audio/ambient_sounds": {"mood": {"sound": "minecraft:ambient.cave",
				"tick_delay": 6000, "block_search_extent": 8, "offset": 2.0}},
		}
		wj(out / f"{d['id']}.json", {
			"ultrawarm": d["id"] == "emberfall",
			"natural": sky,
			"coordinate_scale": 1.0,
			"has_skylight": sky,
			"has_ceiling": d["id"] in ("mushroom_depths", "sunken_abyss", "voidscar"),
			"ambient_light": 0.1 if d["id"] in ("voidscar", "mushroom_depths") else 0.0,
			"monster_spawn_light_level": {"type": "minecraft:uniform", "min_inclusive": 0,
				"max_inclusive": 11 if d["id"] == "candy_chaos" else 7},
			"monster_spawn_block_light_limit": 0,
			"piglin_safe": False,
			"bed_works": d["id"] not in ("voidscar", "emberfall"),
			"respawn_anchor_works": d["id"] == "emberfall",
			"has_raids": d["id"] in ("verdant_hollow", "candy_chaos"),
			"has_ender_dragon_fight": False,
			"logical_height": 384,
			"height": 384,
			"min_y": -64,
			"infiniburn": "#minecraft:infiniburn_overworld",
			"default_clock": "minecraft:overworld" if sky else "minecraft:the_end",
			"timelines": "#minecraft:in_overworld" if sky else "#minecraft:in_end",
			"attributes": attrs,
		})


def gen_density_functions():
	out = DATA / "worldgen" / "density_function"
	for d in DIMENSIONS:
		sea = {"verdant_hollow": 40, "emberfall": 12, "frostmire": 48, "crystal_spires": 20,
		       "mushroom_depths": 8, "skybound_isles": 60, "sunken_abyss": 96,
		       "clockwork_foundry": 24, "voidscar": 0, "candy_chaos": 56}[d["id"]]
		if d["id"] == "skybound_isles":
			body = {
				"type": "minecraft:add",
				"left": {"type": "minecraft:mul", "left": 0.9,
				         "right": {"type": "minecraft:noise", "noise": "minecraft:continentalness",
				                   "xz_scale": 0.06, "y_scale": 0.0}},
				"right": {"type": "minecraft:gradient", "axis": "y", "from_coordinate": 40,
				          "from_value": 0.6, "to_coordinate": 130, "to_value": -0.9},
			}
		else:
			body = {
				"type": "minecraft:add",
				"left": {"type": "minecraft:mul", "left": 0.9,
				         "right": {"type": "minecraft:gradient", "axis": "y",
				                   "from_coordinate": -64, "from_value": 1.6,
				                   "to_coordinate": 320, "to_value": -1.2}},
				"right": {"type": "minecraft:mul", "left": 0.25,
				          "right": {"type": "minecraft:noise", "noise": "minecraft:ridge",
				                    "xz_scale": 1.0, "y_scale": 0.0}},
			}
		wj(out / d["id"] / "final_density.json", body)
		wj(out / d["id"] / "continents.json",
		   {"type": "minecraft:noise", "noise": "minecraft:continentalness", "xz_scale": 0.25, "y_scale": 0.0})
		wj(out / d["id"] / "erosion.json",
		   {"type": "minecraft:noise", "noise": "minecraft:erosion", "xz_scale": 1.0, "y_scale": 0.0})
		wj(out / d["id"] / "depth.json",
		   {"type": "minecraft:gradient", "axis": "y", "from_coordinate": -64, "from_value": 1.4,
		    "to_coordinate": 320, "to_value": 0.0})
		wj(out / d["id"] / "ridges.json",
		   {"type": "minecraft:noise", "noise": "minecraft:ridge", "xz_scale": 1.0, "y_scale": 0.0})
		wj(out / d["id"] / "temperature.json",
		   {"type": "minecraft:noise", "noise": "minecraft:temperature", "xz_scale": 0.25, "y_scale": 0.0})
		wj(out / d["id"] / "vegetation.json",
		   {"type": "minecraft:noise", "noise": "minecraft:vegetation", "xz_scale": 0.25, "y_scale": 0.0})
		wj(out / d["id"] / "chunk_surface_level.json",
		   {"type": "minecraft:constant", "value": float(sea)})


def gen_material_rules():
	out = DATA / "worldgen" / "material_rule"
	for d in DIMENSIONS:
		base = "vibecraft:" + d["id"] + "_base"
		top = "vibecraft:" + d["id"] + "_grass_top"
		sub = "vibecraft:" + d["id"] + "_sub"
		wj(out / f"{d['id']}.json", {
			"type": "minecraft:sequence",
			"sequence": [
				"minecraft:bedrock_floor",
				{"type": "minecraft:condition",
				 "if_true": {"type": "minecraft:above_preliminary_surface"},
				 "then_run": {"type": "minecraft:sequence", "sequence": [
					 {"type": "minecraft:condition",
					  "if_true": {"type": "minecraft:stone_depth", "offset": 0, "surface_type": "floor",
					              "add_surface_depth": False, "secondary_depth_range": 0},
					  "then_run": {"type": "minecraft:block", "result_state": top}},
					 {"type": "minecraft:condition",
					  "if_true": {"type": "minecraft:stone_depth", "offset": 1, "surface_type": "floor",
					              "add_surface_depth": False, "secondary_depth_range": 0},
					  "then_run": {"type": "minecraft:block", "result_state": sub}},
				 ]}},
				{"type": "minecraft:block", "result_state": base},
			],
		})


def gen_noise_settings():
	out = DATA / "worldgen" / "noise_settings"
	for d in DIMENSIONS:
		sea = {"verdant_hollow": 40, "emberfall": 12, "frostmire": 48, "crystal_spires": 20,
		       "mushroom_depths": 8, "skybound_isles": 60, "sunken_abyss": 96,
		       "clockwork_foundry": 24, "voidscar": 0, "candy_chaos": 56}[d["id"]]
		fluid = "minecraft:lava" if d["id"] == "emberfall" else "minecraft:water"
		if d["id"] == "voidscar":
			fluid = "minecraft:air"
		wj(out / f"{d['id']}.json", {
			"sea_level": sea,
			"disable_mob_generation": False,
			"legacy_random_source": False,
			"default_block": "vibecraft:" + d["id"] + "_base",
			"default_fluid": fluid,
			"noise": {"min_y": -64, "height": 384},
			"noise_router": {
				"chunk_surface_level": f"vibecraft:{d['id']}/chunk_surface_level",
				"continents": f"vibecraft:{d['id']}/continents",
				"depth": f"vibecraft:{d['id']}/depth",
				"erosion": f"vibecraft:{d['id']}/erosion",
				"final_density": f"vibecraft:{d['id']}/final_density",
				"ridges": f"vibecraft:{d['id']}/ridges",
				"temperature": f"vibecraft:{d['id']}/temperature",
				"vegetation": f"vibecraft:{d['id']}/vegetation",
			},
			"spawn_target": [],
			"material_rule": f"vibecraft:{d['id']}",
		})


def gen_biomes():
	out = DATA / "worldgen" / "biome"
	for d in DIMENSIONS:
		spawns = {
			"spawn_costs": {},
			"spawns_by_category": {
				"monster": [{"type": "vibecraft:" + d["monster"], "weight": 24, "count": 3}],
				"creature": [{"type": "vibecraft:" + d["passive"], "weight": 12, "count": 4}],
			},
		}
		features = [[] for _ in range(11)]
		wj(out / f"{d['id']}.json", {
			"has_precipitation": d["id"] in ("frostmire", "skybound_isles", "verdant_hollow"),
			"temperature": 0.6 if d["id"] in ("verdant_hollow", "skybound_isles") else (-0.4 if d["id"] == "frostmire" else 1.4),
			"downfall": 0.6 if d["id"] in ("verdant_hollow", "skybound_isles") else 0.1,
			"effects": {"water_color": "#%06x" % d["water"]},
			"attributes": {
				"minecraft:visual/sky_color": "#%06x" % d["sky"],
				"minecraft:gameplay/natural_mob_spawns": {"argument": spawns, "modifier": "overlay"},
			},
			"carvers": [],
			"features": features,
		})


def gen_features():
	out = DATA / "worldgen" / "placed_feature"
	if True:
		return
	for d in DIMENSIONS:
		wj(out / f"{d['id']}_ore.json", {
			"feature": "vibecraft:ore_cluster",
			"placement": [
				{"type": "minecraft:count", "count": 9},
				{"type": "minecraft:in_square"},
				{"type": "minecraft:height_range", "height": {"type": "minecraft:trapezoid",
					"min_inclusive": {"above_bottom": -48}, "max_inclusive": {"above_bottom": 96}}},
				{"type": "minecraft:biome"},
			],
		})
		wj(out / f"{d['id']}_crystals.json", {
			"feature": "vibecraft:crystal_cluster",
			"placement": [
				{"type": "minecraft:count", "count": 5},
				{"type": "minecraft:in_square"},
				{"type": "minecraft:height_range", "height": {"type": "minecraft:uniform",
					"min_inclusive": {"above_bottom": 8}, "max_inclusive": {"above_bottom": 110}}},
				{"type": "minecraft:biome"},
			],
		})


def gen_dimensions():
	out = DATA / "dimension"
	for d in DIMENSIONS:
		wj(out / f"{d['id']}.json", {
			"type": "vibecraft:" + d["id"],
			"generator": {
				"type": "minecraft:noise",
				"settings": "vibecraft:" + d["id"],
				"biome_source": {"type": "minecraft:fixed", "biome": "vibecraft:" + d["biome"]},
			},
		})


# --------------------------------------------------------------------------
# lang
# --------------------------------------------------------------------------
def gen_lang():
	LANG.mkdir(parents=True, exist_ok=True)
	en = {
		"itemGroup.vibecraft.main": "VibeCraft",
		"itemGroup.vibecraft.blocks": "VibeCraft Blocks",
		"itemGroup.vibecraft.items": "VibeCraft Items",
		"commands.vibecraft.bleed.start": "A dimensional rift tears open near the players!",
		"commands.vibecraft.bleed.stop": "The rifts close.",
		"commands.vibecraft.bleed.status": "Rifts: %s, next in %s ticks",
		"commands.vibecraft.goto": "Warped to %s",
		"commands.vibecraft.goto.fail": "Dimension %s is not available",
		"vibecraft.bleed.started": "The barrier between worlds is thinning... %s bleeds through!",
		"vibecraft.bleed.ended": "The rift collapses, leaving strange blocks behind.",
		"vibecraft.heart.gained": "You feel tougher. Max health increased!",
		"vibecraft.portal.locked": "The portal is inert. Something is missing.",
		"vibecraft.portal.unlocked": "The portal hums with power!",
		"subtitles.vibecraft.rift": "Rift tears open",
		"key.categories.vibecraft": "VibeCraft",
		"key.vibecraft.rift_sense": "Sense Rifts",
	}
	for d in DIMENSIONS:
		en["dimension.vibecraft." + d["id"]] = d["name"]
		en["biome.vibecraft." + d["id"]] = d["name"]
		en["item.vibecraft." + d["id"] + "_portal_key"] = d["name"] + " Key"
		en["item.vibecraft." + d["id"] + "_gem"] = d["name"] + " Gem"
		en["item.vibecraft." + d["id"] + "_ingot"] = d["name"] + " Ingot"
		en["item.vibecraft." + d["id"] + "_dust"] = d["name"] + " Dust"
		en["item.vibecraft." + d["id"] + "_orb"] = d["name"] + " Orb"
		en["item.vibecraft." + d["id"] + "_food"] = d["name"] + " Fruit"
		en["item.vibecraft." + d["id"] + "_meat"] = "Raw " + d["monster"].replace("_", " ").title()
		en["item.vibecraft." + d["id"] + "_sword"] = d["name"] + " Sword"
		en["item.vibecraft." + d["id"] + "_pickaxe"] = d["name"] + " Pickaxe"
		en["item.vibecraft." + d["id"] + "_axe"] = d["name"] + " Axe"
		en["item.vibecraft." + d["id"] + "_shovel"] = d["name"] + " Shovel"
		en["entity.vibecraft." + d["monster"]] = d["monster"].replace("_", " ").title()
		en["entity.vibecraft." + d["passive"]] = d["passive"].replace("_", " ").title()
		en["entity.vibecraft." + d["boss"]] = d["boss"].replace("_", " ").title()
		en["item.vibecraft." + d["monster"] + "_spawn_egg"] = d["monster"].replace("_", " ").title() + " Spawn Egg"
		en["item.vibecraft." + d["passive"] + "_spawn_egg"] = d["passive"].replace("_", " ").title() + " Spawn Egg"
		en["item.vibecraft." + d["boss"] + "_spawn_egg"] = d["boss"].replace("_", " ").title() + " Spawn Egg"

	block_names = {
		"vibe_ore": "Vibe Ore", "vibe_block": "Vibe Block", "rift_ore": "Rift Ore",
		"rift_block": "Rift Block", "blood_ore": "Blood Ore", "blight_block": "Blight Block",
		"void_ore": "Void Ore", "candy_block": "Candy Block", "chocolate_block": "Chocolate Block",
		"brittle_block": "Brittle Block", "marsh_block": "Marsh Block", "ash_block": "Ash Block",
		"ember_glass": "Ember Glass", "frost_glass": "Frost Glass", "prism_glass": "Prism Glass",
		"clock_glass": "Clock Glass", "spore_block": "Spore Block", "coral_block_vc": "Reef Block",
		"cloud_block": "Cloud Block", "gear_block": "Gear Block", "brick_vc": "Vibe Bricks",
		"planks_vc": "Vibe Planks", "log_vc": "Vibe Log", "leaves_vc": "Vibe Leaves",
		"glowcap": "Glowcap", "mycelium_vc": "Glow Mycelium", "packed_snow_vc": "Packed Snow",
		"obsidian_vc": "Void Obsidian", "magma_vc": "Magma Rock", "soul_sand_vc": "Soul Sand",
		"purpur_vc": "Vibe Purpur", "prismarine_vc": "Reef Prismarine", "quartz_vc": "Vibe Quartz",
		"basalt_vc": "Vibe Basalt", "deepslate_vc": "Vibe Deepslate", "tuff_vc": "Vibe Tuff",
		"dripstone_vc": "Vibe Dripstone", "amethyst_vc": "Vibe Amethyst", "copper_vc": "Vibe Copper",
		"iron_vc": "Vibe Iron", "gold_vc": "Vibe Gold", "diamond_vc": "Vibe Diamond",
		"emerald_vc": "Vibe Emerald", "lapis_vc": "Vibe Lapis", "redstone_vc": "Vibe Redstone",
	}
	for k, v in block_names.items():
		en["block.vibecraft." + k] = v

	for d in DIMENSIONS:
		suffixes = {
			"base": "Bedrock", "sub": "Substone", "brick": "Bricks", "tile": "Tiles",
			"pillar": "Pillar", "plate": "Plating", "vent": "Vent", "glow": "Glowstone",
			"ore": "Ore", "crystal_block": "Crystal Block", "crystal_cluster": "Crystal Cluster",
			"portal": "Portal Frame", "grass_top": "Turf", "path": "Path",
		}
		for k, v in suffixes.items():
			name = d["id"] + "_" + k
			en["block.vibecraft." + name] = d["name"] + " " + v

	extra_items = {
		"vibe_ingot": "Vibe Ingot", "vibe_dust": "Vibe Dust", "rift_shard": "Rift Shard",
		"blood_vial": "Blood Vial", "blight_sample": "Blight Sample", "void_dust": "Void Dust",
		"candy_shard": "Candy Shard", "chocolate_bar": "Chocolate Bar", "gear": "Gear",
		"compass_vc": "Rift Compass", "totem_vc": "Totem of Vibes", "heart_container": "Heart Container",
	}
	for k, v in extra_items.items():
		en["item.vibecraft." + k] = v

	(LANG / "en_us.json").write_text(json.dumps(en, indent=2, ensure_ascii=False))


# --------------------------------------------------------------------------
def main():
	for d in (BLOCK_TEX, ITEM_TEX, ENTITY_TEX, MODELS / "block", MODELS / "item"):
		if d.exists():
			shutil.rmtree(d)
		d.mkdir(parents=True, exist_ok=True)
	for sub in ("dimension", "dimension_type", "worldgen/noise_settings", "worldgen/biome",
	            "worldgen/placed_feature", "worldgen/feature", "worldgen/material_rule",
	            "worldgen/density_function"):
		p = DATA / sub
		if p.exists():
			shutil.rmtree(p)
		p.mkdir(parents=True, exist_ok=True)

	gen_block_textures()
	gen_item_textures()
	gen_entity_textures()
	gen_models()
	gen_dimension_types()
	gen_density_functions()
	gen_material_rules()
	gen_noise_settings()
	gen_biomes()
	gen_features()
	gen_dimensions()
	gen_lang()

	# icon
	icon = Image.new("RGBA", (128, 128), (20, 12, 34, 255))
	d = ImageDraw.Draw(icon)
	for i in range(10):
		ang = i * math.pi / 5
		x = 64 + math.cos(ang) * 40
		y = 64 + math.sin(ang) * 40
		col = hexrgb("%06X" % DIMENSIONS[i]["crystal"])
		d.ellipse([x - 12, y - 12, x + 12, y + 12], fill=(*col, 255))
	d.ellipse([44, 44, 84, 84], fill=(*hexrgb("3BE0C8"), 255))
	d.ellipse([56, 56, 72, 72], fill=(*hexrgb("C8FFF4"), 255))
	save(icon, RES / "assets" / "vibecraft" / "icon.png")

	print("assets generated")


if __name__ == "__main__":
	main()