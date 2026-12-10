"""Writes the VFX sprite layer: textures, models and item definitions under assets/civilcraft.

    python tools/fx.py            writes everything
    python tools/fx.py --sheet F  also writes a contact sheet PNG to F (not part of the pack)

Textures are white or grey with alpha so the stack colour tints them. Every pixel is either fully clear, fully opaque
or partly see-through: the client puts a sprite with any partly see-through pixel on its blended sheet and the rest on
its cutout sheet, so glows are real alpha and hard shapes stay crisp. Same seeds, same bytes.
"""
import json
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / 'src/main/resources/assets/civilcraft'
TEX = ROOT / 'textures/item/fx'
MOD = ROOT / 'models/item/fx'
ITM = ROOT / 'items/fx'
TAU = 2 * math.pi

SPRITES = {}   # name -> (function, size, frames)


def sprite(name, size=128, frames=1):
    def reg(fn):
        SPRITES[name] = (fn, size, frames)
        return fn
    return reg


class Cv:
    """A square canvas in pixel units from the centre (y runs down); th is the angle from straight up, clockwise."""

    def __init__(self, n):
        self.n = n
        c = np.arange(n) + 0.5 - n / 2
        self.x, self.y = np.meshgrid(c, c)
        self.r = np.hypot(self.x, self.y)
        self.th = np.arctan2(self.x, -self.y)
        self.v = np.zeros((n, n))
        self.a = np.zeros((n, n))

    def put(self, alpha, value=1.0):
        alpha = np.clip(alpha, 0, 1)
        na = 1 - (1 - self.a) * (1 - alpha)
        w = np.where(na > 1e-6, alpha / np.maximum(na, 1e-6), 0)
        self.v = self.v * (1 - w) + value * w
        self.a = na

    def cut(self, alpha):
        self.a = self.a * (1 - np.clip(alpha, 0, 1))

    def rgba(self):
        g = np.clip(self.v * 255 + 0.5, 0, 255).astype(np.uint8)
        a = np.clip(self.a * 255 + 0.5, 0, 255).astype(np.uint8)
        return np.dstack([g, g, g, a])


def cov(sd):
    return np.clip(0.5 - sd, 0, 1)


def soft(sd, k, s=1.0):
    return s * np.exp(-np.maximum(sd, 0) / k)


def ssmooth(e0, e1, x):
    t = np.clip((x - e0) / (e1 - e0), 0, 1)
    return t * t * (3 - 2 * t)


def seg(x, y, ax, ay, bx, by):
    dx, dy = bx - ax, by - ay
    t = np.clip(((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy + 1e-9), 0, 1)
    return np.hypot(x - ax - t * dx, y - ay - t * dy), t


def poly(x, y, pts):
    cx = sum(p[0] for p in pts) / len(pts)
    cy = sum(p[1] for p in pts) / len(pts)
    sd = None
    for i in range(len(pts)):
        (ax, ay), (bx, by) = pts[i], pts[(i + 1) % len(pts)]
        nx, ny = by - ay, ax - bx
        ln = math.hypot(nx, ny)
        nx, ny = nx / ln, ny / ln
        if nx * (cx - ax) + ny * (cy - ay) > 0:
            nx, ny = -nx, -ny
        d = (x - ax) * nx + (y - ay) * ny
        sd = d if sd is None else np.maximum(sd, d)
    return sd


def stadium(x, y, cx, cy, half, rad, vertical=False):
    if vertical:
        d, _ = seg(x, y, cx, cy - half, cx, cy + half)
    else:
        d, _ = seg(x, y, cx - half, cy, cx + half, cy)
    return d - rad


def rot(x, y, ang):
    c, s = math.cos(ang), math.sin(ang)
    return x * c - y * s, x * s + y * c


def noise(n, seed, cells):
    g = np.random.default_rng(seed).random((cells, cells))
    im = Image.fromarray((g * 255).astype(np.uint8)).resize((n, n), Image.BICUBIC)
    return np.asarray(im) / 255.0


def fbm(n, seed, base=4, octs=3):
    out, amp, tot = 0, 1.0, 0
    for i in range(octs):
        out = out + amp * noise(n, seed + i * 7, base * 2 ** i)
        tot += amp
        amp /= 2
    return out / tot


def ring1d(seed, cells):
    return np.random.default_rng(seed).random(cells + 1)


def at_angle(th, vals):
    """Periodic 1D noise sampled at an angle array."""
    cells = len(vals) - 1
    u = (th % TAU) / TAU * cells
    i = np.floor(u).astype(int)
    f = u - i
    f = f * f * (3 - 2 * f)
    v0 = vals[i % cells]
    v1 = vals[(i + 1) % cells]
    return v0 * (1 - f) + v1 * f


# ---------------------------------------------------------------- slashes

def crescent(c, R=52, cy=36, span=1.15, w=14, p=0.9, jag=0.0, seed=0, glow=0.35):
    dy = cy - c.y
    phi = np.arctan2(c.x, dy)
    rho = np.hypot(c.x, dy)
    k = np.clip(np.abs(phi) / span, 0, 1)
    hw = w / 2 * (1 - k * k) ** p
    off = 0
    if jag:
        teeth = np.abs(((phi * 9 + seed) % 2) - 1) * 2 - 1
        off = jag * teeth * (1 - k)
        hw = hw * (1 + 0.4 * jag / 6 * (at_angle(phi + 3, ring1d(seed, 9)) - 0.5))
    sd = np.abs(rho - R - off) - hw
    sd = np.where(np.abs(phi) > span, 99, sd)
    lead = np.clip(0.78 + 0.22 * (rho - R) / np.maximum(hw, 1), 0.5, 1)
    ok = (np.abs(phi) <= span + 0.12) * (1 - k ** 3)
    c.put(soft(sd, 6.0, 0.30) * ok, 0.8)
    c.put(cov(sd), lead)


@sprite('slash_thin')
def _(c):
    crescent(c, R=54, cy=38, span=1.2, w=7, p=0.8)


@sprite('slash_heavy')
def _(c):
    crescent(c, R=50, cy=36, span=1.12, w=26, p=0.7)


@sprite('slash_jagged')
def _(c):
    crescent(c, R=52, cy=38, span=1.15, w=18, p=0.8, jag=4.5, seed=3)


@sprite('slash_cross')
def _(c):
    for (ax, ay, bx, by) in ((-54, -54, 54, 54), (54, -54, -54, 54)):
        d, t = seg(c.x, c.y, ax, ay, bx, by)
        sd = d - 6.5 * np.sin(math.pi * t) ** 0.8
        c.put(soft(sd, 5, 0.3), 0.8)
        c.put(cov(sd), 1)


# ---------------------------------------------------------------- shockwave rings

@sprite('ring_clean')
def _(c):
    R = 58
    sd = np.abs(c.r - R) - 3
    inner = np.where(c.r < R, 0.5 * np.exp(-(R - c.r) / 9), 0)
    c.put(inner, 0.8)
    c.put(cov(sd), 1)
    c.put(soft(sd, 2.5, 0.35) * (c.r > R), 0.9)


@sprite('ring_cracked')
def _(c):
    R = 56
    gap = at_angle(c.th, ring1d(11, 24))
    keep = ssmooth(0.25, 0.4, gap)
    sd = np.abs(c.r - R) - 3.2 * (0.6 + 0.4 * keep)
    c.put(cov(sd) * (keep > 0.05), 1)
    rng = np.random.default_rng(5)
    for i in range(16):
        a = i / 16 * TAU + rng.uniform(-0.1, 0.1)
        ln = rng.uniform(6, 20)
        inward = rng.random() < 0.7
        a0, a1 = (R - 2, R - 2 - ln) if inward else (R + 1, R + 1 + ln * 0.4)
        ax, ay = a0 * math.sin(a), -a0 * math.cos(a)
        bx, by = a1 * math.sin(a + rng.uniform(-0.12, 0.12)), -a1 * math.cos(a + rng.uniform(-0.12, 0.12))
        d, t = seg(c.x, c.y, ax, ay, bx, by)
        c.put(cov(d - 1.4 * (1 - t) - 0.3), 1)
    c.put(np.where(c.r < R, 0.25 * np.exp(-(R - c.r) / 7), 0), 0.8)


@sprite('ring_dotted')
def _(c):
    R, N = 56, 30
    step = TAU / N
    idx = np.floor((c.th % TAU) / step)
    a = (c.th % step) - step / 2
    dx = c.r * np.cos(a) - R
    dy = c.r * np.sin(a)
    rad = 2.6 + 2.2 * (idx % 2)
    c.put(0.28 * cov(np.abs(c.r - R) - 0.8), 1)
    c.put(cov(np.hypot(dx, dy) - rad), 1)
    c.put(soft(np.hypot(dx, dy) - rad, 3, 0.3), 0.9)


@sprite('ring_double')
def _(c):
    for R, hw, s in ((59, 2, 1), (48, 4, 1)):
        sd = np.abs(c.r - R) - hw
        c.put(cov(sd) * s, 1)
    c.put(np.where((c.r < 59) & (c.r > 40), 0.3 * ssmooth(40, 56, c.r), 0), 0.8)


# ---------------------------------------------------------------- ground circles

def dashed_ring(c, R, hw, n, duty, phase=0.0):
    u = ((c.th / TAU * n) + phase) % 1.0
    along = (np.abs(u - duty / 2) - duty / 2) * (TAU * np.maximum(c.r, 1) / n)
    return np.maximum(np.abs(c.r - R) - hw, along)


@sprite('circle_registration')
def _(c):
    R = 58
    gaps = np.zeros_like(c.r)
    for k in range(4):
        gaps = np.maximum(gaps, ssmooth(0.2, 0.1, np.abs(((c.th - k * math.pi / 2 + math.pi) % TAU) - math.pi)))
    c.put(cov(np.abs(c.r - R) - 1.2) * (1 - gaps))
    for k in range(4):
        x, y = rot(c.x, c.y, -k * math.pi / 2)
        d1, _ = seg(x, y, 0, -R - 7, 0, -R + 9)
        d2, _ = seg(x, y, -9, -R, 9, -R)
        ring = np.abs(np.hypot(x, y + R) - 5) - 1
        c.put(cov(np.minimum(np.minimum(d1, d2) - 1.1, ring)))
        diag, _ = seg(x, y, 0, -R + 16, 0, -R + 20)
        c.put(cov(diag - 1))
    c.put(cov(dashed_ring(c, 36, 1.0, 24, 0.55)))
    for k in range(4):
        a = (k + 0.5) * math.pi / 2
        px, py = 46 * math.sin(a), -46 * math.cos(a)
        d1, _ = seg(c.x, c.y, px - 4, py, px + 4, py)
        d2, _ = seg(c.x, c.y, px, py - 4, px, py + 4)
        c.put(cov(np.minimum(d1, d2) - 0.8))
    d1, _ = seg(c.x, c.y, -12, 0, 12, 0)
    d2, _ = seg(c.x, c.y, 0, -12, 0, 12)
    c.put(cov(np.minimum(np.minimum(d1, d2) - 0.9, np.abs(c.r - 4) - 0.9)))
    c.put(np.where(c.r < 34, 0.12, 0), 0.9)


@sprite('circle_ruler')
def _(c):
    R = 58
    c.put(cov(np.abs(c.r - R) - 1.0))
    for step_deg, length, hw in ((6, 3.5, 0.55), (30, 7, 0.8), (90, 11, 1.1)):
        step = math.radians(step_deg)
        a = (c.th % step) - step / 2
        along = np.abs(c.r * np.sin(a))
        radial = np.maximum(R - length - c.r, c.r - R)
        c.put(cov(np.maximum(along - hw, radial)))
    c.put(cov(np.abs(c.r - 40) - 0.8))
    step = math.radians(15)
    a = (c.th % step) - step / 2
    c.put(cov(np.maximum(np.abs(c.r * np.sin(a)) - 0.6, np.maximum(40 - c.r, c.r - 45))))
    tri = poly(c.x, c.y, [(0, -R - 5), (-4, -R - 11), (4, -R - 11)])
    c.put(cov(tri))
    c.put(np.where((c.r < 40) & (c.r > 30), 0.12, 0), 0.9)


@sprite('circle_dashes')
def _(c):
    c.put(cov(dashed_ring(c, 59, 1.4, 36, 0.62)))
    c.put(cov(dashed_ring(c, 51, 2.0, 24, 0.45, 0.2)))
    c.put(cov(dashed_ring(c, 42, 1.2, 48, 0.5, 0.5)))
    c.put(cov(np.abs(c.r - 31) - 0.9))
    c.put(cov(dashed_ring(c, 22, 2.4, 12, 0.7)))
    c.put(np.where(c.r < 20, 0.15, 0), 0.9)


@sprite('circle_sectors')
def _(c):
    N = 6
    step = TAU / N
    idx = np.floor((c.th % TAU) / step)
    edge = np.abs(((c.th % step) - step / 2)) - step / 2
    hw = np.where(idx % 2 == 0, 4.0, 1.6)
    c.put(cov(np.abs(c.r - 58) - hw))
    c.put(np.where((c.r < 56) & (c.r > 26) & (idx % 2 == 0), 0.26, 0), 0.85)
    sep = np.maximum(np.abs(edge * c.r) - 0.9, np.maximum(24 - c.r, c.r - 56))
    c.put(cov(sep))
    c.put(cov(np.abs(c.r - 24) - 1.2))
    c.put(cov(np.abs(c.r - 14) - 0.8) * (idx % 2 == 1))


# ---------------------------------------------------------------- lightning

def bolt(c, seed, pts=9, amp=14, branches=0, w=1.0):
    rng = np.random.default_rng(seed)
    ys = np.linspace(-62, 62, pts)
    xs = rng.uniform(-amp, amp, pts)
    xs[0] = xs[-1] = 0
    sd = np.full(c.r.shape, 99.0)
    for i in range(pts - 1):
        d, _ = seg(c.x, c.y, xs[i], ys[i], xs[i + 1], ys[i + 1])
        sd = np.minimum(sd, d)
    for b in range(branches):
        i = int(rng.integers(2, pts - 2))
        dx = rng.choice([-1, 1]) * rng.uniform(14, 26)
        d, t = seg(c.x, c.y, xs[i], ys[i], xs[i] + dx, ys[i] + rng.uniform(14, 28))
        sd = np.minimum(sd, d + 1.2 * t)
    c.put(soft(sd, 4.5, 0.45), 0.75)
    c.put(cov(sd - 2.2 * w), 0.9)
    c.put(cov(sd - 0.9 * w), 1)


@sprite('bolt_a')
def _(c):
    bolt(c, 21, 9, 14)


@sprite('bolt_b')
def _(c):
    bolt(c, 34, 14, 10, 2, 0.8)


@sprite('bolt_fork')
def _(c):
    bolt(c, 8, 8, 12, 4, 1.1)


def stroke(c, hw, wobble):
    """A straight stroke edge to edge for the 3D bolt: the pieces are joined end to end, so it must start and end on the centre line."""
    sd = np.abs(c.x - wobble * np.sin(c.y * math.pi / 32))
    c.put(soft(sd - hw, 14, 0.5), 0.75)
    c.put(cov(sd - hw), 0.9)
    c.put(cov(sd - hw * 0.45), 1)


@sprite('bolt_seg_a')
def _(c):
    stroke(c, 8, 5)


@sprite('bolt_seg_b')
def _(c):
    stroke(c, 6, -7)


# ---------------------------------------------------------------- orbs and small marks

@sprite('orb_soft')
def _(c):
    c.put(np.exp(-(c.r / 24) ** 2) * ssmooth(63, 40, c.r))


@sprite('orb_core')
def _(c):
    R = 50
    body = 0.5 + 0.45 * (1 - (c.r / R) ** 2)
    c.put(cov(c.r - R), body)
    c.put(cov(np.hypot(c.x + 15, c.y + 16) - 11) * 0.8, 1)
    c.put(cov(np.abs(c.r - (R - 3)) - 1.2) * 0.6, 0.35)


@sprite('star4', 64)
def _(c):
    f = (np.abs(c.x) / 29) ** 0.5 + (np.abs(c.y) / 29) ** 0.5
    sd = (f - 1) * 6
    c.put(soft(sd, 5, 0.4) * ssmooth(31, 20, c.r), 0.85)
    c.put(cov(sd), 1)
    c.put(cov(c.r - 4.5), 1)


@sprite('spark', 64)
def _(c):
    for k in range(8):
        a = k * math.pi / 4
        ln = 30 if k % 2 == 0 else 17
        d, t = seg(c.x, c.y, 0, 0, ln * math.sin(a), -ln * math.cos(a))
        c.put(cov(d - 2.2 * (1 - t) - 0.2), 1)
    c.put(soft(c.r - 3, 4, 0.5) * ssmooth(31, 18, c.r), 0.9)
    c.put(cov(c.r - 4.5), 1)


@sprite('shard', 64)
def _(c):
    top = [(0, -30), (9, -3), (0, 4)]
    lo = [(0, 4), (9, -3), (0, 30)]
    left = [(0, -30), (-9, -3), (0, 4)]
    left2 = [(0, 4), (-9, -3), (0, 30)]
    c.put(cov(poly(c.x, c.y, left)), 1.0)
    c.put(cov(poly(c.x, c.y, left2)), 0.75)
    c.put(cov(poly(c.x, c.y, top)), 0.6)
    c.put(cov(poly(c.x, c.y, lo)), 0.4)
    c.put(cov(seg(c.x, c.y, 0, -28, 0, 26)[0] - 0.6) * 0.9, 1)


@sprite('ray_burst')
def _(c):
    for k in range(12):
        a = k * TAU / 12
        ln = 60 if k % 2 == 0 else 38
        d, t = seg(c.x, c.y, 8 * math.sin(a), -8 * math.cos(a), ln * math.sin(a), -ln * math.cos(a))
        c.put(cov(d - 4.5 * (1 - t) ** 0.8 - 0.3), 1 - 0.3 * t)
    c.put(np.exp(-(c.r / 14) ** 2), 1)


@sprite('wisp', 64)
def _(c):
    pts = [(-22 + i * 44 / 15, 20 * math.sin(i / 15 * TAU * 0.9) * (1 - 0.2 * i / 15) * -1) for i in range(16)]
    sd = np.full(c.r.shape, 99.0)
    for i in range(15):
        d, t = seg(c.x, c.y, *pts[i], *pts[i + 1])
        sd = np.minimum(sd, d - 4.2 * math.sin(math.pi * (i + 0.5) / 15) ** 0.7 + 0.3)
    c.put(soft(sd, 3, 0.35), 0.8)
    c.put(cov(sd), 1)


@sprite('ember', 64, 4)
def _(c, f=0):
    r = 6 + (f % 2) * 1.2 + (f // 2) * 0.6
    c.put(np.exp(-(c.r / (14 + 2 * f)) ** 2) * 0.8, 0.8)
    c.put(cov(c.r - r), 1)
    rng = np.random.default_rng(40 + f)
    for _ in range(3):
        a = rng.uniform(0, TAU)
        d = rng.uniform(14, 26)
        c.put(cov(np.hypot(c.x - d * math.sin(a), c.y + d * math.cos(a)) - 1.4), 1)


@sprite('halo')
def _(c):
    R = 52
    c.put(np.exp(-((c.r - R) / 7) ** 2) * 0.55, 0.85)
    c.put(cov(np.abs(c.r - R) - 2), 1)
    c.put(cov(np.abs(c.r - R + 9) - 0.7) * 0.7, 0.9)


@sprite('comet_head', 64)
def _(c):
    c.put(np.exp(-(c.r / 15) ** 2), 0.9)
    for k in range(6):
        a = k * TAU / 6 + 0.3
        d, t = seg(c.x, c.y, 0, 0, 29 * math.sin(a), -29 * math.cos(a))
        c.put(cov(d - 2.5 * (1 - t)) * 0.8, 1)
    c.put(cov(c.r - 9), 1)
    c.put(cov(c.r - 5), 1)


@sprite('comet_tail')
def _(c):
    t = np.clip((52 - c.y) / 112, 0, 1)
    w = 15 * (1 - t) ** 1.1 + 0.8
    streak = 0.75 + 0.25 * np.sin(c.x * 0.9 + noise(c.n, 4, 6) * 5)
    a = np.exp(-(c.x / w) ** 2 * 1.6) * (1 - t) ** 1.4 * (c.y < 56)
    c.put(a, streak)
    c.put(np.exp(-(c.x / (w * 0.35)) ** 2) * (1 - t) ** 0.9 * (c.y < 56), 1)


@sprite('snowflake', 64)
def _(c):
    step = math.pi / 3
    a = np.abs(((c.th + step / 2) % step) - step / 2)
    u, v = c.r * np.cos(a), c.r * np.sin(a)
    sd = np.abs(v) - 1.1
    sd = np.maximum(sd, np.maximum(-u, u - 29))
    for u0, ln, hw in ((11, 11, 0.9), (19, 8, 0.9), (26, 5, 0.8)):
        d, _ = seg(u, v, u0, 0, u0 + ln * 0.5, ln * 0.87)
        sd = np.minimum(sd, d - hw)
    c.put(cov(sd), 1)
    c.put(cov(np.abs(np.maximum(u * 0.87 + v * 0.5, v) - 5) - 0.8) * 0.9, 1)
    c.put(soft(sd, 3, 0.2) * ssmooth(31, 24, c.r), 0.8)


@sprite('hex_cell')
def _(c):
    def hexa(ap):
        rr = ap / math.cos(math.pi / 6)
        return [(rr * math.sin(k * math.pi / 3), -rr * math.cos(k * math.pi / 3)) for k in range(6)]
    outer = poly(c.x, c.y, hexa(56))
    c.put(np.where(outer < 0, 0.2 + 0.1 * np.exp(-(c.r / 30) ** 2), 0), 0.9)
    c.put(cov(np.abs(outer + 3) - 3), 1)
    c.put(cov(np.abs(poly(c.x, c.y, hexa(38))) - 0.8) * 0.65, 0.9)
    for (px, py) in hexa(56):
        c.put(cov(np.hypot(c.x - px * 0.93, c.y - py * 0.93) - 3.2), 1)


@sprite('eye')
def _(c):
    half = np.clip(1 - (c.x / 58) ** 2, 0, 1)
    h = 26 * half ** 0.9
    sd = (np.abs(c.y) - h) * 0.8
    sd = np.where(np.abs(c.x) > 58, 99, sd)
    c.put(np.where(sd < 0, 0.25, 0), 0.9)
    c.put(cov(np.abs(sd) - 2.2), 1)
    c.put(cov(np.abs(c.r - 17) - 2.2) * (sd < -2), 1)
    c.put(cov(c.r - 7) * (sd < -2), 1)
    c.put(cov(np.hypot(c.x + 5, c.y + 5) - 3) * 0.0 + cov(np.hypot(c.x + 6, c.y + 6) - 2.6), 0.6)
    for k in range(5):
        x0 = -30 + k * 15
        d, _ = seg(c.x, c.y, x0, -26 * (1 - (x0 / 58) ** 2) - 3, x0 * 1.1, -26 * (1 - (x0 / 58) ** 2) - 12)
        c.put(cov(d - 1.1))


@sprite('wing')
def _(c):
    bx, by = -46, 30
    for i in range(7):
        a = math.radians(-14 - i * 12.5)
        L = 98 - i * 9
        ux, uy = rot(c.x - bx, c.y - by, -a)
        t = np.clip(ux / L, 0, 1)
        hw = 8.5 * np.sin(math.pi * np.clip(t, 0, 1) ** 0.75) + 0.4
        sd = np.maximum(np.abs(uy - 1.5 * t) - hw, np.maximum(-ux, ux - L))
        shade = 0.55 + 0.45 * (i % 2) * 0.5 + 0.3 * t
        c.put(cov(sd), shade)
        c.put(cov(np.abs(uy) - 0.7) * (ux > 0) * (ux < L), 1)
    d, t = seg(c.x, c.y, bx, by, 28, -42)
    c.put(cov(d - 3.2 * (1 - 0.5 * t)), 1)
    c.put(cov(np.hypot(c.x - bx, c.y - by) - 6), 1)


@sprite('feather', 64)
def _(c):
    u, v = rot(c.x, c.y, math.radians(-45))
    t = np.clip((v + 30) / 60, 0, 1)
    hw = 11 * np.sin(math.pi * t ** 0.8) + 0.3
    sd = np.maximum(np.abs(u - 2 * t) - hw, np.maximum(-30 - v, v - 30))
    barb = 0.7 + 0.3 * np.sin(v * 1.3 + np.abs(u) * 1.6)
    c.put(cov(sd), barb)
    c.put(cov(np.maximum(np.abs(u - 2 * t) - 0.9, np.maximum(-34 - v, v - 30))), 1)


@sprite('chain_link', 64)
def _(c):
    A = stadium(c.x, c.y, -9, 0, 14, 8.5)
    B = stadium(c.x, c.y, 8, 0, 9, 5.5, vertical=True)
    ringA = np.abs(A + 3) - 3
    ringB = np.abs(B + 2.2) - 2.2
    c.put(cov(ringA), 0.85)
    c.cut(cov(B - 1.8) * (ringA < 1))
    c.put(cov(ringB), 1)
    c.put(cov(np.abs(A + 4.2) - 0.5) * 0.4, 1)


@sprite('claw_marks')
def _(c):
    for k in range(3):
        ox = (k - 1) * 30
        pts = [(ox - 22 + 44 * t + 8 * math.sin(t * 3), -58 + 116 * t) for t in np.linspace(0, 1, 20)]
        pts = [(x * 0.55 + ox * 0.45 - 6, y) for x, y in pts]
        sd = np.full(c.r.shape, 99.0)
        for i in range(19):
            d, t = seg(c.x, c.y, *pts[i], *pts[i + 1])
            frac = (i + 0.5) / 19
            sd = np.minimum(sd, d - (8 * (1 - frac) ** 0.9 + 0.5))
        sd = sd + 0.8 * (noise(c.n, 60 + k, 14) - 0.5) * 2
        c.put(soft(sd, 3, 0.25), 0.8)
        c.put(cov(sd), 1)


@sprite('footprint', 64)
def _(c):
    sole = np.hypot(c.x / 11.5, (c.y + 9) / 18) - 1
    heel = np.hypot(c.x / 8.5, (c.y - 20) / 9) - 1
    sd = np.minimum(sole * 12, heel * 8.5)
    tread = np.zeros_like(c.r)
    for y0 in (-22, -16, -10, -4, 2):
        tread = np.maximum(tread, cov(np.abs(c.y - y0) - 0.9))
    c.put(cov(sd), 1)
    c.cut(tread * 0.85)
    c.put(cov(sd + 4) * 0.0 + cov(np.abs(sd + 1) - 0.5) * 0.4, 1)


@sprite('bite_arc')
def _(c):
    rx, ry = 56, 42
    ang = np.arctan2(c.y / ry, c.x / rx)
    e = np.hypot(c.x / rx, c.y / ry)
    sd = np.abs(e - 1) * 40 - 3
    gap = np.abs(np.sin(ang)) < 0.12
    c.put(cov(sd) * ~gap, 1)
    for k, sign in enumerate((-1, 1)):
        n = 8 + k
        for i in range(n):
            phi = (i + 0.5) / n * (math.pi * 0.84) + math.pi * 0.08
            px, py = rx * math.cos(phi), sign * ry * math.sin(phi)
            nx, ny = -px / rx ** 2, -py / ry ** 2
            ln = math.hypot(nx, ny)
            nx, ny = nx / ln, ny / ln
            tx, ty = -ny, nx
            w = 6.5 if i % 2 == 0 else 5
            tri = [(px - tx * w, py - ty * w), (px + tx * w, py + ty * w), (px + nx * (14 + 5 * math.sin(phi)), py + ny * (14 + 5 * math.sin(phi)))]
            c.put(cov(poly(c.x, c.y, tri)), 1)


# ---------------------------------------------------------------- scenery and screens

@sprite('crack_decal')
def _(c):
    rng = np.random.default_rng(17)
    sd = np.full(c.r.shape, 99.0)

    def branch(x, y, a, length, width, depth):
        nonlocal sd
        steps = 6
        for s in range(steps):
            a2 = a + rng.uniform(-0.55, 0.55)
            x2, y2 = x + length / steps * math.cos(a2), y + length / steps * math.sin(a2)
            d, t = seg(c.x, c.y, x, y, x2, y2)
            sd = np.minimum(sd, d - width * (1 - s / (steps + 1)))
            if depth > 0 and rng.random() < 0.4:
                branch(x2, y2, a2 + rng.choice([-1, 1]) * rng.uniform(0.5, 1.0), length * 0.5, width * 0.6, depth - 1)
            x, y, a = x2, y2, a2

    for k in range(7):
        branch(0, 0, k / 7 * TAU + rng.uniform(-0.3, 0.3), 56 * rng.uniform(0.7, 1.0), 2.8, 1)
    sd = np.minimum(sd, c.r - 5)
    c.put(soft(sd, 3, 0.25), 0.7)
    c.put(cov(sd), 1)


@sprite('scanline_grid')
def _(c):
    fade = ssmooth(63, 50, np.maximum(np.abs(c.x), np.abs(c.y)) + 0.0)
    lines = np.zeros_like(c.r)
    for p in range(-56, 57, 16):
        lines = np.maximum(lines, cov(np.abs(c.x - p) - 0.8))
        lines = np.maximum(lines, cov(np.abs(c.y - p) - 0.8))
    c.put(lines * fade)
    scan = (np.floor(c.y + 64) % 4 == 0) * 0.3
    c.put(scan * fade, 0.8)
    c.put(cov(np.abs(c.y + 20) - 2.5) * 0.45 * fade, 1)


@sprite('glitch_blocks', 128, 6)
def _(c, f=0):
    rng = np.random.default_rng(90 + f)
    for _ in range(9):
        w, h = rng.integers(10, 56), rng.integers(3, 16)
        x0, y0 = rng.integers(-60, 40), rng.integers(-60, 55)
        inside = (c.x >= x0) & (c.x < x0 + w) & (c.y >= y0) & (c.y < y0 + h)
        c.put(inside * 1.0, rng.choice([0.4, 0.7, 1.0]))
    for _ in range(4):
        y0 = rng.integers(-62, 60)
        c.put(((c.y >= y0) & (c.y < y0 + 1)) * 0.8, 1)


@sprite('aurora', 64, 8)
def _(c, f=0):
    u = (c.x + 32) / 64
    v = (c.y + 32) / 64
    ph = f / 8
    rays = 0.5 + 0.5 * np.sin(TAU * (6 * u - ph) + 1.6 * np.sin(TAU * (2 * u + ph)))
    wave = 0.5 + 0.5 * np.sin(TAU * (3 * u + ph))
    prof = np.clip(v, 0, 1) ** 1.6 * (0.55 + 0.45 * wave)
    c.put(np.clip(prof * (0.5 + 0.5 * rays), 0, 1), 0.55 + 0.45 * rays)
    c.put(cov(np.abs(c.y - 29) - 1.5 * (0.5 + wave)) * 0.8, 1)


@sprite('beam_core', 64, 8)
def _(c, f=0):
    band = 0.5 + 0.5 * np.sin(TAU * (3 * (c.y + 32) / 64 - f / 8))
    prof = np.exp(-(c.x / 9) ** 2)
    c.put(np.clip(prof * (0.7 + 0.3 * band) + 0.25 * np.exp(-(c.x / 20) ** 2), 0, 1) * ssmooth(31, 22, np.abs(c.x)), 0.7 + 0.3 * band)
    c.put(np.exp(-(c.x / 3.2) ** 2), 1)


@sprite('portal_swirl', 128, 8)
def _(c, f=0):
    phi = TAU * f / 8
    pat = np.sin(3 * c.th + c.r * 0.14 + phi)
    fade = ssmooth(2, 14, c.r) * ssmooth(63, 48, c.r)
    c.put(np.clip(0.5 + 0.5 * pat, 0, 1) ** 1.3 * fade, 0.6 + 0.4 * pat)
    c.put(cov(np.abs(c.r - 58) - 1.6) * 0.9, 1)
    c.put(cov(np.abs(c.r - 8) - 1.2) * 0.8, 1)


@sprite('smoke_puff', 64, 6)
def _(c, f=0):
    k = f / 5
    R = 14 + 17 * k
    n = fbm(c.n, 70, 4, 3)
    a = np.clip((n + (1 - c.r / R) * 1.2 - 0.62) * 2.4, 0, 1) * (1 - 0.65 * k)
    c.put(a * (c.r < R * 1.15), 0.45 + 0.55 * n)


@sprite('flame', 64, 6)
def _(c, f=0):
    ph = TAU * f / 6
    t = np.clip((29 - c.y) / 58, 0, 1)
    off = 3.2 * np.sin(t * 6 + ph) * t
    hw = 13 * np.sin(math.pi * t ** 0.65) * (1 - t * 0.6)
    sd = np.abs(c.x - off) - hw
    sd = np.where(c.y > 30, 99, sd)
    c.put(soft(sd, 3, 0.3), 0.7)
    c.put(cov(sd), 0.6 + 0.4 * np.clip(1 - np.abs(c.x - off) / np.maximum(hw, 1), 0, 1))
    t2 = np.clip((27 - c.y) / 36, 0, 1)
    hw2 = 7 * np.sin(math.pi * t2 ** 0.65) * (1 - t2 * 0.5)
    sd2 = np.abs(c.x - off * 0.8 - 0.8 * np.sin(ph * 2)) - hw2
    c.put(cov(np.where(c.y > 28, 99, sd2)), 1)


# ---------------------------------------------------------------- catalogue two: the second shelf of non-conforming objects

@sprite('crest_curl')
def _(c):
    # a wave caught at the top of its curl: a thick ribbon that winds in on itself, foam at the lip and a swell under it
    cx, cy = 4, -6
    prev = None
    sd = np.full(c.r.shape, 99.0)
    for i in range(41):
        s_ = i / 40
        a = math.radians(200) + s_ * math.radians(285)
        rad = 50 * (1 - 0.72 * s_ ** 0.8)
        pt = (cx + rad * math.cos(a), cy + rad * math.sin(a))
        if prev:
            d, _t = seg(c.x, c.y, *prev, *pt)
            sd = np.minimum(sd, d - (9.5 * (1 - s_) + 1.8))
        prev = pt
    c.put(soft(sd, 4, 0.35), 0.7)
    c.put(cov(sd), 0.62)
    c.put(cov(sd + 4.2) * cov(sd) * 0.9, 0.85)
    surf = 30 + 4 * np.sin(c.x / 9.0)
    under = np.maximum(surf - c.y, np.abs(c.x) - 58)
    c.put(cov(under) * (c.y < 56), 0.5)
    c.put(cov(np.abs(c.y - surf) - 1.4) * (np.abs(c.x) < 58), 0.9)
    rng = np.random.default_rng(311)
    for _ in range(14):
        a = rng.uniform(math.radians(300), math.radians(470))
        rr = rng.uniform(30, 54)
        c.put(cov(np.hypot(c.x - cx - rr * math.cos(a), c.y - cy - rr * math.sin(a)) - rng.uniform(1.2, 2.6)), 1)


@sprite('rain_streak', 64, 6)
def _(c, f=0):
    # four fine streaks that climb, each a bright head over a fading tail
    for k, (x, ln, ph) in enumerate(((-18, 34, 0.0), (-6, 26, 0.5), (7, 38, 0.25), (19, 30, 0.75))):
        y_head = ((ph - f / 6) % 1.0) * 96 - 48
        d, t = seg(c.x, c.y, x, y_head, x, y_head + ln)
        c.put(cov(d - 1.5 * (0.35 + 0.65 * t)) * (1 - 0.8 * t), 1 - 0.5 * t)
        c.put(soft(d, 2.5, 0.28), 0.6)


@sprite('lens_fan', 128, 8)
def _(c, f=0):
    # a lamp room beam: a wedge from the bottom centre that opens upward, with bands that run along it
    ox, oy = 0, 58
    dx, dy = c.x - ox, c.y - oy
    ang = np.arctan2(dx, -dy)
    dist = np.hypot(dx, dy)
    edge = ssmooth(math.radians(30), math.radians(14), np.abs(ang))
    fade = ssmooth(120, 40, dist) * ssmooth(2, 14, dist)
    band = 0.55 + 0.45 * np.sin(ang * 14 - f * TAU / 8 + dist * 0.05)
    c.put(edge * fade * (0.45 + 0.55 * band), 0.55 + 0.45 * band)
    core = ssmooth(math.radians(7), 0, np.abs(ang)) * fade
    c.put(core, 1)
    c.put(cov(np.abs(np.abs(ang) - math.radians(29)) * dist * 0.18 - 0.5) * fade * 0.7, 1)


@sprite('sheaf', 64)
def _(c):
    # one ear of wheat, bent over: kernels in pairs up the head and a few long awns
    d, t = seg(c.x, c.y, -2, 30, 4, -8)
    c.put(cov(d - 1.3), 0.75)
    for i in range(7):
        y = -6 - i * 3.6
        for sx in (-1, 1):
            kx, ky = 5 + sx * 4.2 - i * 0.2, y + 2.0
            ux, uy = rot(c.x - kx, c.y - ky, sx * 0.55)
            sd = np.hypot(ux / 4.2, uy / 2.4) * 2.4 - 2.4
            c.put(cov(sd), 0.85 + 0.15 * (i % 2))
        d2, t2 = seg(c.x, c.y, 5, y, 5 + 2.5 * i, y - 22 - i)
        c.put(cov(d2 - 0.55) * 0.8, 0.95)
    c.put(cov(np.hypot(c.x - 5, c.y - 31) - 2.5) * 0, 1)


@sprite('prism_rays', 128)
def _(c):
    # seven rays fanned out of one point, each with its own weight, the way a prism spreads light
    ox, oy = 0, 56
    for i in range(7):
        a = math.radians(-54 + i * 18)
        ex, ey = ox + 118 * math.sin(a), oy - 118 * math.cos(a)
        d, t = seg(c.x, c.y, ox, oy, ex, ey)
        w = 1.6 + 3.2 * t
        c.put(soft(d - w, 3.5, 0.4 * (1 - 0.6 * t)), 0.7)
        c.put(cov(d - w) * (1 - 0.35 * t), 0.7 + 0.3 * (i % 2))
        c.put(cov(d - 0.7) * (1 - 0.2 * t), 1)
    c.put(np.exp(-(np.hypot(c.x - ox, c.y - oy) / 10) ** 2), 1)


@sprite('stitch_knot', 64)
def _(c):
    # a cross stitch pulled tight over a knot, with the loose end of the thread trailing off
    for sx in (-1, 1):
        for k in range(5):
            t0, t1 = k / 5 + 0.03, (k + 1) / 5 - 0.03
            d, _t = seg(c.x, c.y, sx * (-24 + 48 * t0), -24 + 48 * t0, sx * (-24 + 48 * t1), -24 + 48 * t1)
            c.put(cov(d - 2.0), 0.85)
    c.put(cov(np.hypot(c.x, c.y) - 7.5), 0.6)
    c.put(cov(np.abs(np.hypot(c.x, c.y) - 7.5) - 1.1), 1)
    for i in range(14):
        a0, a1 = i / 14, (i + 1) / 14
        d, _t = seg(c.x, c.y, 8 + 22 * a0, 8 + 22 * a0 + 2.5 * math.sin(a0 * 5), 8 + 22 * a1, 8 + 22 * a1 + 2.5 * math.sin(a1 * 5))
        c.put(cov(d - 1.1 * (1 - 0.5 * a0)), 0.9)


# ---------------------------------------------------------------- the 3D shapes

QUAD_PARENT = 'shape_quad'

# Item name -> (shape, sprite). Shapes lean on a handful of sprites that read well on them.
MESHES = {}
for _shape, _sprites in {
    'cross': ('beam_core', 'flame', 'aurora', 'bolt_a', 'bolt_b', 'orb_soft', 'wisp', 'comet_tail', 'shard', 'figure'),
    'tube8': ('beam_core', 'aurora', 'scanline_grid', 'bolt_a', 'flame', 'glitch_blocks'),
    'tube16': ('beam_core', 'aurora', 'flame'),
    'cone': ('flame', 'beam_core', 'aurora', 'scanline_grid'),
    'dome': ('hex_cell', 'scanline_grid', 'aurora', 'glitch_blocks'),
}.items():
    for _s in _sprites:
        MESHES[f'{_shape}_{_s}'] = (_shape, _s)
# A bolt drawn whole on a sprite is a hairline once it is cut into pieces, so the 3D bolt uses plain strokes.
MESHES['cross_bolt_a'] = ('cross', 'bolt_seg_a')
MESHES['cross_bolt_b'] = ('cross', 'bolt_seg_b')


@sprite('figure', 64)
def _(c):
    body = np.minimum(np.hypot(c.x, c.y + 25) - 6.5, np.minimum(
        poly(c.x, c.y, [(-8.5, -16), (8.5, -16), (7, 8), (-7, 8)]),
        np.minimum(seg(c.x, c.y, -10, -14, -17, 6)[0] - 2.8, np.minimum(seg(c.x, c.y, 10, -14, 17, 6)[0] - 2.8,
                   np.minimum(seg(c.x, c.y, -4, 6, -5, 29)[0] - 3.2, seg(c.x, c.y, 4, 6, 5, 29)[0] - 3.2)))))
    c.put(cov(body) * 0.6, 0.85)
    c.put(cov(np.abs(body + 1.2) - 1.2) * 0.9, 1)


# ---------------------------------------------------------------- care packages: ribbon, heart, note, lace and a curling ribbon

def ellipse_sd(x, y, cx, cy, rx, ry, ang=0.0):
    u, v = rot(x - cx, y - cy, -ang)
    return (np.hypot(u / rx, v / ry) - 1) * min(rx, ry)


@sprite('care_bow')
def _(c):
    for side in (-1, 1):
        ang = side * 0.42
        loop = ellipse_sd(c.x, c.y, side * 27, -8, 25, 16, ang)
        c.put(np.where(loop < 0, 0.35 + 0.15 * np.exp(-(c.r / 40) ** 2), 0), 0.9)
        c.put(cov(np.abs(loop) - 3.6), 0.85)
        c.put(cov(np.abs(loop + 8) - 1.3) * (loop < -2), 1)
        tail = poly(c.x, c.y, [(side * 4, 4), (side * 14, 4), (side * 34, 50), (side * 22, 44), (side * 14, 54), (side * 6, 36)])
        c.put(cov(tail), 0.7)
        c.put(cov(np.abs(tail + 2.5) - 0.9) * (tail < -1), 1)
    knot = np.maximum(np.abs(c.x) - 8, np.abs(c.y + 8) - 9) - 3
    c.put(cov(knot), 0.95)
    c.put(cov(np.abs(c.y + 12) - 0.9) * (np.abs(c.x) < 7), 1)
    c.put(soft(knot, 3, 0.25), 0.8)


@sprite('care_heart', 64)
def _(c):
    u, v = c.x / 25.0, -(c.y + 3) / 25.0
    f = (u * u + v * v - 1) ** 3 - u * u * v ** 3
    gy, gx = np.gradient(f)
    sd = f / (np.hypot(gx, gy) + 1e-6)
    c.put(cov(sd), 0.82)
    c.put(cov(np.abs(sd + 3.2) - 1.0) * (sd < -1.5) * (c.y > 2), 1)
    c.put(cov(np.hypot(c.x + 11, c.y + 8) - 3.4) * (sd < -2), 1)
    c.put(cov(np.hypot(c.x + 6, c.y + 12) - 1.6) * (sd < -2), 1)
    c.put(soft(sd, 3, 0.2) * ssmooth(31, 24, c.r), 0.8)


@sprite('care_note', 64)
def _(c):
    head = ellipse_sd(c.x, c.y, -8, 19, 10, 7, -0.45)
    stem, _ = seg(c.x, c.y, 1.5, 17, 1.5, -24)
    sd = np.minimum(head, stem - 2.2)
    flag = None
    for i in range(14):
        t = i / 13
        px = 2 + 17 * math.sin(t * 1.9)
        py = -24 + 8 + 30 * t * 0.55 + 6 * math.sin(t * 3.0)
        d = np.hypot(c.x - px, c.y - py) - (4.0 - 2.6 * t)
        flag = d if flag is None else np.minimum(flag, d)
    sd = np.minimum(sd, flag)
    c.put(soft(sd, 3, 0.25) * ssmooth(31, 22, c.r), 0.8)
    c.put(cov(sd), 0.9)
    c.put(cov(np.hypot(c.x + 11, c.y - 16) - 2.2) * (head < -1), 1)


@sprite('care_lace')
def _(c):
    R = 57
    scallop = R - 2.2 * np.abs(np.sin(c.th * 12))
    edge = np.abs(c.r - scallop) - 2.1
    c.put(cov(edge), 1)
    for k in range(24):
        a = k * TAU / 24
        dot = np.hypot(c.x - 47 * math.sin(a), c.y + 47 * math.cos(a)) - 3.2
        c.put(cov(dot), 1)
    c.put(cov(np.abs(c.r - 38) - 1.3) * 0.9, 1)
    for k in range(12):
        a = (k + 0.5) * TAU / 12
        petal = ellipse_sd(c.x, c.y, 27 * math.sin(a), -27 * math.cos(a), 9, 4.2, -a + math.pi / 2)
        c.put(cov(np.abs(petal) - 1.1), 0.95)
        c.put(cov(petal + 3) * 0.28, 0.8)
    c.put(cov(np.abs(c.r - 15) - 1.5), 1)
    c.put(cov(c.r - 6), 1)
    c.put(np.where(c.r < 36, 0.1, 0), 0.8)


@sprite('care_curl', 128, 8)
def _(c, f=0):
    pts = []
    for i in range(90):
        t = i / 89
        a = t * TAU * 2.1 - 1.2
        r = 6 + 52 * t
        pts.append((r * math.cos(a), r * math.sin(a) * 0.82))
    sd = None
    shine = np.zeros_like(c.r)
    for i in range(len(pts) - 1):
        t = i / (len(pts) - 1)
        d, _ = seg(c.x, c.y, pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1])
        w = 5.2 * (0.35 + 0.65 * math.sin(math.pi * min(1, t * 1.15)) ** 0.6)
        part = d - w
        sd = part if sd is None else np.minimum(sd, part)
        lit = 0.5 + 0.5 * math.sin(TAU * (t * 2.0 - f / 8.0))
        shine = np.maximum(shine, cov(d - w * 0.4) * lit)
    c.put(soft(sd, 3, 0.25) * ssmooth(63, 50, c.r), 0.7)
    c.put(cov(sd), 0.6)
    c.put(shine * (sd < -1), 1)


def rect(name, fr, to, faces, tint=True):
    f = {}
    for face in faces:
        f[face] = {'uv': [0, 0, 16, 16], 'texture': '#0'}
        if tint:
            f[face]['tintindex'] = 0
    return {'from': fr, 'to': to, 'shade': False, 'faces': f}


def plane_z(x0, x1, y0, y1, z, rotation=None):
    e = rect('p', [x0, y0, z], [x1, y1, z], ('north', 'south'))
    if rotation:
        e['rotation'] = {'angle': rotation, 'axis': 'y', 'origin': [8, 8, 8]}
    return e


def plane_x(z0, z1, y0, y1, x, rotation=None):
    e = rect('p', [x, y0, z0], [x, y1, z1], ('east', 'west'))
    if rotation:
        e['rotation'] = {'angle': rotation, 'axis': 'y', 'origin': [8, 8, 8]}
    return e


def uv_slice(e, v0, v1):
    for f in e['faces'].values():
        f['uv'] = [0, v0, 16, v1]
    return e


def polygon_band(sides, apothem, y0, y1, v0=0, v1=16):
    """One ring of flat facets; 8 and 16 sides only, because element rotation only allows 22.5 degree steps."""
    w = apothem * math.tan(math.pi / sides)
    angles = (0, 45) if sides == 8 else (-22.5, 0, 22.5, 45)
    out = []
    for base in range(4):
        for ang in angles:
            rot = ang if ang else None
            if base % 2 == 0:
                z = 8 + apothem if base == 0 else 8 - apothem
                out.append(uv_slice(plane_z(8 - w, 8 + w, y0, y1, z, rot), v0, v1))
            else:
                x = 8 + apothem if base == 1 else 8 - apothem
                out.append(uv_slice(plane_x(8 - w, 8 + w, y0, y1, x, rot), v0, v1))
    return out


def tube_elements(sides):
    return polygon_band(sides, 8, 0, 16)


def cone_elements():
    out = []
    rings = 6
    for i in range(rings):
        h0, h1 = i / rings, (i + 1) / rings
        ap = 8 * (1 - (h0 + h1) / 2) + 0.4
        out += polygon_band(8, ap, 16 * h0, 16 * h1, 16 * (1 - h1), 16 * (1 - h0))
    return out


def dome_elements():
    out = []
    rings = 6
    for i in range(rings):
        h0, h1 = i / rings, (i + 1) / rings
        mid = (h0 + h1) / 2
        ap = 8 * math.sqrt(max(0.0, 1 - mid * mid)) + 0.3
        out += polygon_band(8, ap, 16 * h0, 16 * h1, 16 * (1 - h1), 16 * (1 - h0))
    a = 8 * math.sqrt(1 - (5.5 / 6) ** 2) * 0.9
    cap = rect('cap', [8 - a, 15.9, 8 - a], [8 + a, 15.9, 8 + a], ('up', 'down'))
    out.append(cap)
    return out


DISPLAY = {k: {'rotation': [0, 180, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]} for k in ('fixed', 'none', 'ground', 'head')}


def model(elements, sprite_name):
    return {
        'textures': {'0': f'civilcraft:item/fx/{sprite_name}', 'particle': f'civilcraft:item/fx/{sprite_name}'},
        'elements': elements,
        'display': DISPLAY,
    }


SHAPES = {
    'quad': lambda: [plane_z(0, 16, 0, 16, 8)],
    'cross': lambda: [plane_z(0, 16, 0, 16, 8), plane_x(0, 16, 0, 16, 8)],
    'tube8': lambda: tube_elements(8),
    'tube16': lambda: tube_elements(16),
    'cone': cone_elements,
    'dome': dome_elements,
}


# ---------------------------------------------------------------- tunnel wreckage: the machine that held the tunnel open

@sprite('iris_aperture', 128, 8)
def _(c, f=0):
    # eight leaves of an iris around a lit hole that opens and shuts, inside a bolted rim
    open_ = 0.5 + 0.5 * math.cos(f / 8 * TAU)
    hole = 9 + 22 * open_
    rim = np.abs(c.r - 58) - 4.2
    inside = c.r < 55
    for i in range(8):
        a = i * TAU / 8
        lx, ly = rot(c.x, c.y, -a)
        sd = np.maximum.reduce([hole - lx, lx - hole - 15, -ly, ly - 66])
        shade = 0.42 + 0.12 * (i % 2)
        c.put(cov(sd) * inside, shade)
        c.put(cov(np.abs(sd + 0.6) - 0.9) * inside * (ly > 1), 0.9)
    c.put(cov(rim), 0.62)
    c.put(cov(np.abs(rim + 3.8) - 0.8), 0.95)
    for i in range(16):
        a = i * TAU / 16
        c.put(cov(np.hypot(c.x - 58 * math.sin(a), c.y + 58 * math.cos(a)) - 1.9), 1.0)
    c.put(soft(np.abs(c.r - hole) - 1, 4, 0.9) * (c.r < hole + 14), 1.0)
    c.cut(cov(hole - c.r - 1.5) * 0.0)


@sprite('hazard_chevron', 128)
def _(c):
    # three chevrons stacked and pointing up, each a heavy band with a dark centre line, the way a floor marks a way through
    for k, (y0, v) in enumerate(((16, 1.0), (-6, 0.82), (-28, 0.64))):
        pts = [(-46, y0 + 34), (0, y0), (46, y0 + 34)]
        sd = np.full(c.r.shape, 99.0)
        for (ax, ay), (bx, by) in zip(pts[:-1], pts[1:]):
            d, _t = seg(c.x, c.y, ax, ay, bx, by)
            sd = np.minimum(sd, d - 8.5)
        c.put(cov(sd), v)
        c.put(cov(np.abs(sd + 4.2) - 0.9) * 1.0, 0.25 * v)
    c.put(cov(np.abs(c.x) - 1.2) * cov(np.abs(c.y + 6) - 52) * 0, 1)


@sprite('ring_segment', 128)
def _(c):
    # a segment of the great ring: a thick curved flange with bolt rows, a rib every few degrees and one torn end
    cx, cy = 0, 40
    R0, R1 = 44, 74
    mid = (R0 + R1) / 2
    ang = np.arctan2(c.x - cx, -(c.y - cy))
    r = np.hypot(c.x - cx, c.y - cy)
    inside = (np.abs(ang) < math.radians(52)) & (r > R0) & (r < R1)
    torn = np.where(ang > 0, 1.0, 0.0) * (3 * np.sin(r * 0.7) + 2 * np.sin(r * 1.9))
    band = np.maximum(np.abs(r - mid) - (R1 - R0) / 2, 0)
    c.put(cov(band) * (np.abs(ang) < math.radians(52) + torn * 0.012), 0.55)
    c.put(cov(np.abs(r - R0 - 3) - 1.2) * inside, 0.9)
    c.put(cov(np.abs(r - R1 + 3) - 1.2) * inside, 0.9)
    for k in range(-4, 5):
        a = math.radians(k * 12)
        px, py = cx + mid * math.sin(a), cy - mid * math.cos(a)
        c.put(cov(np.hypot(c.x - px, c.y - py) - 2.4) * inside, 1.0)
        c.put(cov(np.abs(ang - a) * r * 0.5 - 0.5) * inside * (np.abs(r - mid) < 6), 0.3)
    c.put(cov(np.abs(r - mid) - 0.8) * inside, 0.25)


@sprite('rime_lattice', 128)
def _(c):
    # a lane of frost: crystal spikes growing in from both edges over a cracked sheet of ice
    sheet = np.abs(c.x) - 22
    c.put(cov(sheet) * 0.5, 0.45)
    c.put(cov(np.abs(sheet + 2.5) - 0.9), 0.85)
    rng = np.random.default_rng(907)
    for side in (-1, 1):
        for i in range(11):
            y = -56 + i * 11 + rng.uniform(-3, 3)
            ln = rng.uniform(16, 34)
            tipx = side * (22 + ln)
            tipy = y + rng.uniform(-6, 6)
            d, t = seg(c.x, c.y, side * 22, y, tipx, tipy)
            c.put(cov(d - 3.6 * (1 - t) - 0.5), 0.95 - 0.35 * t)
            for b in (0.4, 0.65):
                bx, by = side * (22 + ln * b), y + (tipy - y) * b
                d2, t2 = seg(c.x, c.y, bx, by, bx + side * 8, by + rng.choice((-1, 1)) * 9)
                c.put(cov(d2 - 1.2 * (1 - t2) - 0.3), 0.85)
    for _k in range(7):
        x0, y0 = rng.uniform(-18, 18), rng.uniform(-50, 50)
        d, _t = seg(c.x, c.y, x0, y0, x0 + rng.uniform(-10, 10), y0 + rng.uniform(10, 24))
        c.put(cov(d - 0.6) * cov(np.abs(c.x) - 22), 0.15)
    c.put(soft(np.abs(c.x) - 22, 5, 0.25), 0.9)


@sprite('weld_flash', 64, 6)
def _(c, f=0):
    # a cutting torch striking: streaks thrown out of a white core that shrinks as the frames go
    k = 1 - f / 6
    rng = np.random.default_rng(321 + f)
    for i in range(11):
        a = rng.uniform(0, TAU)
        ln = rng.uniform(14, 30) * (0.5 + 0.5 * k)
        d, t = seg(c.x, c.y, 4 * math.sin(a), -4 * math.cos(a), ln * math.sin(a), -ln * math.cos(a))
        c.put(cov(d - 1.3 * (1 - t) - 0.3) * (1 - 0.4 * t), 1.0 - 0.4 * t)
    c.put(np.exp(-(c.r / (6 + 7 * k)) ** 2), 1.0)
    c.put(soft(c.r - 6, 6, 0.4 * k), 0.8)


# ---------------------------------------------------------------- deep gathering: survey and extraction kit

@sprite('seismic_wave')
def _(c):
    # a ring drawn the way a seismograph draws: a steady line that jumps into spikes at a few places around the circle
    pts = []
    for i in range(241):
        a = i / 240 * TAU
        env = np.clip((at_angle(np.array([a]), ring1d(1207, 22))[0] - 0.5) * 2.4, 0, 1)
        rad = 47 + 12 * env * math.sin(a * 46) + 1.2 * math.sin(a * 9)
        pts.append((rad * math.sin(a), -rad * math.cos(a)))
    sd = np.full(c.r.shape, 99.0)
    for p, q in zip(pts[:-1], pts[1:]):
        d, _t = seg(c.x, c.y, p[0], p[1], q[0], q[1])
        sd = np.minimum(sd, d - 1.3)
    c.put(soft(sd, 3, 0.28) * ssmooth(63, 52, c.r), 0.6)
    c.put(cov(sd), 1)
    c.put(cov(np.abs(c.r - 33) - 0.8) * 0.55, 0.75)
    for k in range(36):
        a = k * TAU / 36
        big = k % 3 == 0
        d, _t = seg(c.x, c.y, (56 if big else 58) * math.sin(a), -(56 if big else 58) * math.cos(a), 62 * math.sin(a), -62 * math.cos(a))
        c.put(cov(d - 0.8), 0.9 if big else 0.55)


@sprite('sonar_sweep', 128, 8)
def _(c, f=0):
    # a sonar scope: three range rings, a cross and a sweep that turns once over the eight frames, lighting three contacts as it passes
    sweep = f / 8 * TAU
    behind = (sweep - c.th) % TAU
    inside = c.r < 59
    c.put(cov(np.abs(c.r - 58.5) - 1.5), 0.9)
    for rr, v in ((19.5, 0.5), (39, 0.55)):
        c.put(cov(np.abs(c.r - rr) - 0.8) * inside, v)
    c.put(cov(np.abs(c.x) - 0.7) * inside * 0.4, 0.55)
    c.put(cov(np.abs(c.y) - 0.7) * inside * 0.4, 0.55)
    c.put(np.exp(-behind / 1.3) * inside * 0.75, 0.4 + 0.6 * np.exp(-behind / 0.45))
    d, _t = seg(c.x, c.y, 0, 0, 58 * math.sin(sweep), -58 * math.cos(sweep))
    c.put(cov(d - 1.1), 1)
    for a, rad in ((0.8, 33), (2.6, 49), (4.3, 22), (5.6, 41)):
        life = math.exp(-((sweep - a) % TAU) / 1.5)
        bx, by = rad * math.sin(a), -rad * math.cos(a)
        c.put(cov(np.hypot(c.x - bx, c.y - by) - (2.0 + 2.2 * life)) * (0.3 + 0.7 * life), 1)
        c.put(soft(np.hypot(c.x - bx, c.y - by) - 2, 3, 0.5 * life), 0.9)


@sprite('growth_sprig', 64)
def _(c):
    # a seedling with its first two leaves open, a pale vein in each, rising from a low mound of soil
    d, _t = seg(c.x, c.y, 0, 26, 0, -4)
    c.put(cov(d - 2.1), 0.8)
    for sx in (-1, 1):
        ux, uy = rot(c.x - sx * 14.5, c.y + 8.5, sx * 0.62)
        sd = (np.hypot(ux / 17.0, uy / 8.0) - 1) * 8.0
        c.put(soft(sd, 3, 0.2), 0.8)
        c.put(cov(sd), 0.95)
        c.put(cov(np.abs(uy) - 0.55) * (sd < -0.8) * (np.abs(ux) < 14), 0.5)
    c.put(cov(np.hypot(c.x, c.y + 5) - 3.2), 1)
    mound = np.hypot(c.x / 27.0, (c.y - 30) / 9.0) * 9.0 - 9.0
    c.put(cov(mound), 0.55)
    c.put(cov(np.abs(mound + 1.6) - 0.7) * (c.y < 32), 0.9)


@sprite('lamp_bloom', 128, 6)
def _(c, f=0):
    # a grow lamp seen from beneath: eight petals of light that breathe in and out around a hot white eye
    pulse = 1 + 0.16 * math.sin(f / 6 * TAU)
    for i in range(8):
        a = i * TAU / 8 + (math.pi / 8 if i % 2 else 0) * 0
        ln = (46 if i % 2 == 0 else 34) * pulse
        ux, uy = rot(c.x, c.y, -a)
        sd = (np.hypot((uy + ln * 0.5 + 6) / (ln * 0.5), ux / 11.0) - 1) * 11
        c.put(soft(sd, 5, 0.3), 0.75)
        c.put(cov(sd) * 0.8, 0.55 + 0.25 * (i % 2))
        c.put(cov(np.abs(ux) - 0.8) * cov(np.abs(uy + ln * 0.45) - ln * 0.35), 0.95)
    c.put(cov(np.abs(c.r - 52 * pulse) - 1.1) * 0.7, 0.9)
    for k in range(16):
        a = k * TAU / 16 + f / 6 * TAU / 16
        c.put(cov(np.hypot(c.x - 57 * pulse * math.sin(a), c.y + 57 * pulse * math.cos(a)) - 1.7), 1)
    c.put(np.exp(-(c.r / 11) ** 2), 1)
    c.put(cov(c.r - 6.5), 1)


@sprite('resin_drop', 64)
def _(c):
    # a bead of resin with a swollen belly and a thinning neck, a bright window on one side and a thread of it above
    belly = np.hypot(c.x, c.y - 10) - 17
    neck = poly(c.x, c.y, [(-13.5, 3), (13.5, 3), (1.2, -27), (-1.2, -27)])
    sd = np.minimum(belly, neck)
    c.put(soft(sd, 3, 0.3) * ssmooth(32, 22, c.r), 0.8)
    c.put(cov(sd), 0.62)
    c.put(cov(np.abs(sd + 3.0) - 0.9) * (sd < -1.5), 0.95)
    win = (np.hypot((c.x + 7), (c.y - 7) * 0.6) * 1.0 - 4.2)
    c.put(cov(win) * (sd < -2), 1)
    c.put(cov(np.hypot(c.x - 6, c.y - 18) - 2.0) * (sd < -2), 0.9)
    d, _t = seg(c.x, c.y, 0, -31, 0, -22)
    c.put(cov(d - 0.9) * 0.8, 0.8)


# ---------------------------------------------------------------- strange game: marks for traits of miscopied animals

@sprite('frame_corners')
def _(c):
    # a viewfinder: four brackets, tick marks on each side and a dot at the middle
    for sx in (-1, 1):
        for sy in (-1, 1):
            cx, cy = 50 * sx, 50 * sy
            d1, _ = seg(c.x, c.y, cx, cy, cx - sx * 32, cy)
            d2, _ = seg(c.x, c.y, cx, cy, cx, cy - sy * 32)
            c.put(cov(np.minimum(d1, d2) - 3.4), 1)
            c.put(soft(np.minimum(d1, d2) - 3.4, 3.0, 0.3), 0.7)
    for k in range(-2, 3):
        for s in (-1, 1):
            c.put(cov(np.maximum(np.abs(c.x - k * 14) - 1.3, np.abs(c.y - s * 58) - 4)), 0.85)
            c.put(cov(np.maximum(np.abs(c.y - k * 14) - 1.3, np.abs(c.x - s * 58) - 4)), 0.85)
    c.put(cov(c.r - 4), 1)
    c.put(cov(np.abs(c.r - 9) - 1.2) * (np.sin(c.th * 8) > 0.3), 0.8)


@sprite('step_stair', 64)
def _(c):
    # three rising steps with a ghost of each one behind it, the way something skips
    pts = [(-26, 18), (-26, 6), (-12, 6), (-12, -6), (2, -6), (2, -18), (16, -18)]
    for ghost, (ox, oy, a) in enumerate(((-9, 7, 0.28), (-4.5, 3.5, 0.55), (0, 0, 1.0))):
        for i in range(len(pts) - 1):
            d, _ = seg(c.x, c.y, pts[i][0] + ox, pts[i][1] + oy, pts[i + 1][0] + ox, pts[i + 1][1] + oy)
            c.put(cov(d - 2.6), a)
    d, _ = seg(c.x, c.y, 16, -18, 27, -18)
    c.put(cov(d - 2.6), 1)
    c.put(cov(np.hypot(c.x - 27, c.y + 18) - 4.4), 1)


@sprite('size_arrows')
def _(c):
    # arrows pushing out on the diagonals and in on the axes: wrong in both directions at once
    for k in range(4):
        a = math.radians(45 + 90 * k)
        ux, uy = math.cos(a), math.sin(a)
        tip = (ux * 58, uy * 58)
        base = (ux * 34, uy * 34)
        d, _ = seg(c.x, c.y, base[0], base[1], tip[0], tip[1])
        c.put(cov(d - 3.0), 1)
        px, py = -uy, ux
        head = [tip, (tip[0] - ux * 16 + px * 10, tip[1] - uy * 16 + py * 10), (tip[0] - ux * 16 - px * 10, tip[1] - uy * 16 - py * 10)]
        c.put(cov(poly(c.x, c.y, head)), 1)
    for k in range(4):
        a = math.radians(90 * k)
        ux, uy = math.cos(a), math.sin(a)
        tip = (ux * 18, uy * 18)
        base = (ux * 40, uy * 40)
        d, _ = seg(c.x, c.y, base[0], base[1], tip[0], tip[1])
        c.put(cov(d - 2.4), 0.7)
        px, py = -uy, ux
        head = [tip, (tip[0] + ux * 12 + px * 8, tip[1] + uy * 12 + py * 8), (tip[0] + ux * 12 - px * 8, tip[1] + uy * 12 - py * 8)]
        c.put(cov(poly(c.x, c.y, head)), 0.7)
    c.put(cov(np.abs(c.r - 8) - 1.3), 0.9)


@sprite('net_knot')
def _(c):
    # a round net: diamond mesh with a knot at every crossing and a heavy rim
    rim = np.abs(c.r - 56) - 3.4
    c.put(cov(rim), 1)
    step = 22
    inside = c.r < 55
    for k in range(-5, 6):
        for sgn in (-1, 1):
            d = np.abs((c.x * sgn + c.y) - k * step * 1.0) / math.sqrt(2)
            c.put(cov(d - 1.5) * inside, 0.8)
    for i in range(-3, 4):
        for j in range(-3, 4):
            x, y = i * step * 0.5 * 2 / 2 * 1.0, j * step * 0.5 * 2 / 2 * 1.0
            if (i + j) % 2 == 0 and math.hypot(x, y) < 52:
                c.put(cov(np.hypot(c.x - x, c.y - y) - 4.2), 1)
    c.put(soft(c.r - 58, 4, 0.2), 0.6)


@sprite('echo_ring', 128)
def _(c):
    # the same ring three times, each smaller and thinner than the one before it
    for r, w, gap in ((54, 6.5, 0.0), (36, 4.5, 0.6), (20, 3.0, 1.2)):
        arc = np.sin(c.th * 5 + gap * 5) > -0.6
        c.put(cov(np.abs(c.r - r) - w * 0.5) * arc, 1.0 - gap * 0.25)
        c.put(soft(np.abs(c.r - r) - w * 0.5, 3, 0.18), 0.8)
    c.put(cov(c.r - 4), 1)


def item_def(name):
    return {'model': {'type': 'minecraft:model', 'model': f'civilcraft:item/fx/{name}',
                      'tints': [{'type': 'minecraft:custom_model_data', 'index': 0, 'default': 0xFFFFFF}]}}


def dump(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=1) + '\n', encoding='utf-8')


def draw(name):
    fn, size, frames = SPRITES[name]
    out = []
    for f in range(frames):
        cv = Cv(size)
        if frames > 1:
            fn(cv, f)
        else:
            fn(cv)
        out.append(cv.rgba())
    return np.concatenate(out, axis=0), size, frames


def main():
    sheet = sys.argv[sys.argv.index('--sheet') + 1] if '--sheet' in sys.argv else None
    TEX.mkdir(parents=True, exist_ok=True)
    thumbs = []
    for name in SPRITES:
        arr, size, frames = draw(name)
        Image.fromarray(arr, 'RGBA').save(TEX / f'{name}.png', optimize=True)
        meta = TEX / f'{name}.png.mcmeta'
        if frames > 1:
            dump(meta, {'animation': {'frametime': 2}})
        elif meta.exists():
            meta.unlink()
        thumbs.append((name, Image.fromarray(arr[:size], 'RGBA')))
        # a quad model and item per sprite
        dump(MOD / f'{name}.json', model(SHAPES['quad'](), name))
        dump(ITM / f'{name}.json', item_def(name))
    for shape in SHAPES:
        dump(MOD / f'shape_{shape}.json', model(SHAPES[shape](), 'orb_soft'))
    for name, (shape, spr) in MESHES.items():
        dump(MOD / f'{name}.json', model(SHAPES[shape](), spr))
        dump(ITM / f'{name}.json', item_def(name))
    if sheet:
        cols = 8
        rows = (len(thumbs) + cols - 1) // cols
        im = Image.new('RGBA', (cols * 132, rows * 132), (40, 44, 60, 255))
        for i, (name, t) in enumerate(thumbs):
            im.alpha_composite(t.resize((128, 128)), ((i % cols) * 132 + 2, (i // cols) * 132 + 2))
        im.save(sheet)
    print(f'{len(SPRITES)} sprites, {len(MESHES)} mesh items')


if __name__ == '__main__':
    main()
