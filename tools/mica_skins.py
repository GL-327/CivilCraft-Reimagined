"""Generates 64x64 slim-arm (Alex) Minecraft skins for M.I.C.A's 3D world companion.

Each skin matches one of her 14 named hair swatches in Look.HAIR and one of four outfit styles
(modest_sweater, modest_jacket, classic_blouse, tube_skirt), written into
src/main/resources/assets/civilcraft/textures/entity/mica/skin_<hair>_<style>.png.
"""
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'civilcraft', 'textures', 'entity', 'mica')

HAIR = {
    'lilac':   (0xB9, 0x8C, 0xE0),
    'orchid':  (0xE7, 0x9A, 0xD6),
    'rose':    (0xE0, 0x8A, 0xA6),
    'blossom': (0xF6, 0xB3, 0xCF),
    'plum':    (0x8A, 0x5A, 0xA8),
    'silver':  (0xD8, 0xDC, 0xEC),
    'snow':    (0xF4, 0xF4, 0xFA),
    'honey':   (0xE8, 0xC8, 0x73),
    'copper':  (0xD0, 0x7A, 0x4A),
    'chestnut':(0x8A, 0x5A, 0x44),
    'raven':   (0x4A, 0x44, 0x58),
    'mint':    (0x9F, 0xE0, 0xC4),
    'sky':     (0x8F, 0xC6, 0xF2),
    'scarlet': (0xD8, 0x45, 0x4F),
}

# Coordinated default iris tint per hair swatch so eyes pop cleanly on the 3D avatar
EYE_FOR = {
    'lilac':   (0xFF, 0x5F, 0xB0),
    'orchid':  (0xFF, 0x5F, 0xB0),
    'rose':    (0xF0, 0x40, 0x6E),
    'blossom': (0xFF, 0x5F, 0xB0),
    'plum':    (0xB0, 0x6A, 0xFF),
    'silver':  (0x5A, 0xA8, 0xFF),
    'snow':    (0x5A, 0xA8, 0xFF),
    'honey':   (0x3F, 0xC8, 0xC0),
    'copper':  (0x5F, 0xD3, 0x8A),
    'chestnut':(0xFF, 0xB3, 0x47),
    'raven':   (0xF0, 0x40, 0x6E),
    'mint':    (0xB0, 0x6A, 0xFF),
    'sky':     (0x5A, 0xA8, 0xFF),
    'scarlet': (0xFF, 0xD2, 0x4A),
}

SKIN = (255, 228, 211, 255)
SKIN_SH = (238, 200, 182, 255)
BLUSH = (249, 178, 178, 255)
WHITE = (252, 252, 255, 255)
DARK_SHOE = (36, 32, 42, 255)
BOOT = (68, 46, 38, 255)
BOOT_HI = (92, 64, 52, 255)


def shade(rgb, factor):
    return tuple(max(0, min(255, int(round(c * factor)))) for c in rgb) + (255,)


def fill(img, x0, y0, x1, y1, col):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            img.putpixel((x, y), col)


def make_skin(hair_rgb, eye_rgb, style):
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    h_base = hair_rgb + (255,)
    h_hi = shade(hair_rgb, 1.15)
    h_sh = shade(hair_rgb, 0.78)
    h_dk = shade(hair_rgb, 0.62)
    e_hi = shade(eye_rgb, 1.12)
    e_dk = shade(eye_rgb, 0.70)

    # ---------------- HEAD BASE (0..31, 0..15) ----------------
    fill(img, 8, 0, 15, 7, h_base)    # top
    fill(img, 9, 2, 14, 5, h_hi)      # crown shine
    fill(img, 16, 0, 23, 7, SKIN_SH)  # bottom/chin
    fill(img, 0, 8, 7, 15, h_base)    # right side
    fill(img, 16, 8, 23, 15, h_base)  # left side
    fill(img, 24, 8, 31, 15, h_base)  # back
    fill(img, 24, 13, 31, 15, h_sh)
    fill(img, 8, 8, 15, 15, SKIN)     # face front
    # Bangs on base face top
    fill(img, 8, 8, 15, 9, h_base)
    img.putpixel((8, 10), h_base); img.putpixel((15, 10), h_base)
    img.putpixel((11, 10), h_sh); img.putpixel((12, 10), h_base)
    # Anime eyes (rows 11-12, cols 9-10 and 13-14)
    for ex, inner in ((9, 10), (14, 13)):
        img.putpixel((ex, 11), WHITE)
        img.putpixel((inner, 11), e_dk)
        img.putpixel((ex, 12), e_hi)
        img.putpixel((inner, 12), e_hi)
    # Soft blush & cute mouth
    img.putpixel((9, 13), BLUSH); img.putpixel((14, 13), BLUSH)
    img.putpixel((11, 14), SKIN_SH); img.putpixel((12, 14), SKIN_SH)

    # ---------------- HEAD OVERLAY / HAT (32..63, 0..15) ----------------
    fill(img, 40, 0, 47, 7, h_hi)     # crown volume
    fill(img, 32, 8, 39, 15, h_base)  # side hair
    fill(img, 48, 8, 55, 15, h_base)
    fill(img, 56, 8, 63, 15, h_base)  # back hair volume
    fill(img, 56, 14, 63, 15, h_sh)
    # Layered bangs & cheek framing strands on front overlay (40..47, 8..15)
    fill(img, 40, 8, 47, 9, h_base)
    for x in (40, 41, 43, 44, 46, 47):
        img.putpixel((x, 10), h_hi if x in (41, 46) else h_base)
    for y in range(11, 16):
        img.putpixel((40, y), h_sh if y >= 14 else h_base)
        img.putpixel((47, y), h_sh if y >= 14 else h_base)

    # ---------------- OUTFIT PALETTES ----------------
    if style == 'modest_sweater':
        top_c, top_sh, top_hi = (236, 228, 240, 255), (195, 184, 210, 255), (248, 244, 252, 255)
        bot_c, bot_sh = (58, 60, 74, 255), (38, 40, 52, 255)
        sleeve = True
        full_pants = True
        bare_midriff = False
        lace = False
        boots = False
    elif style == 'modest_jacket':
        top_c, top_sh, top_hi = (56, 70, 94, 255), (36, 46, 66, 255), (84, 102, 130, 255)
        bot_c, bot_sh = (66, 95, 142, 255), (42, 64, 102, 255)
        sleeve = True
        full_pants = True
        bare_midriff = False
        lace = False
        boots = True
    elif style == 'classic_blouse':
        top_c, top_sh, top_hi = (88, 86, 98, 255), (58, 56, 66, 255), (112, 110, 124, 255)
        bot_c, bot_sh = (34, 34, 42, 255), (22, 22, 28, 255)
        sleeve = False
        full_pants = False
        bare_midriff = True
        lace = True
        boots = False
    else:  # tube_skirt
        top_c, top_sh, top_hi = (36, 36, 44, 255), (22, 22, 28, 255), (56, 56, 68, 255)
        bot_c, bot_sh = (32, 32, 40, 255), (20, 20, 26, 255)
        sleeve = False
        full_pants = False
        bare_midriff = True
        lace = True
        boots = False

    # ---------------- TORSO BASE (16..39, 16..31) ----------------
    fill(img, 20, 16, 27, 19, SKIN if not sleeve else top_c)
    fill(img, 28, 16, 35, 19, bot_c)
    fill(img, 16, 20, 39, 31, top_c)
    # Shading sides & under-bust
    fill(img, 16, 20, 19, 31, top_sh)
    fill(img, 28, 20, 31, 31, top_sh)
    fill(img, 20, 20, 27, 21, SKIN if style == 'tube_skirt' else top_hi)
    if style == 'tube_skirt':
        fill(img, 20, 20, 27, 22, SKIN)
        fill(img, 20, 23, 27, 27, top_c)
    elif style == 'classic_blouse':
        # Collar V-neck + cute dark bow
        img.putpixel((23, 20), SKIN); img.putpixel((24, 20), SKIN)
        img.putpixel((23, 21), SKIN); img.putpixel((24, 21), SKIN)
        fill(img, 22, 22, 25, 23, bot_c)
    elif style == 'modest_jacket':
        # White undershirt panel + zipper
        fill(img, 23, 20, 24, 23, WHITE)
        fill(img, 23, 24, 24, 30, (190, 178, 138, 255))
    elif style == 'modest_sweater':
        fill(img, 20, 29, 27, 30, top_sh)
        fill(img, 22, 20, 25, 20, top_sh)
    if bare_midriff:
        fill(img, 20, 28, 27, 29, SKIN)
        fill(img, 16, 28, 19, 29, SKIN_SH)
        fill(img, 28, 28, 31, 29, SKIN_SH)
        fill(img, 32, 28, 39, 29, SKIN_SH)
    # Waistband / skirt top on rows 30-31
    fill(img, 16, 30, 39, 31, bot_c)
    fill(img, 20, 31, 27, 31, bot_sh)

    # ---------------- TORSO OVERLAY (16..39, 36..47): LONG BACK HAIR + FRONT LOCKS! ----------------
    # Long flowing hair cascading down her back (32..39, 36..46)
    fill(img, 32, 36, 39, 44, h_base)
    fill(img, 33, 36, 38, 41, h_hi)
    fill(img, 32, 43, 39, 45, h_sh)
    for x in (32, 34, 37, 39):
        img.putpixel((x, 46), h_dk)
    # Front shoulder hair strands on front overlay (20..27, 36..41)
    for y in range(36, 41):
        img.putpixel((20, y), h_base if y < 39 else h_sh)
        img.putpixel((27, y), h_base if y < 39 else h_sh)

    # ---------------- SLIM ARMS (3px wide!) ----------------
    def paint_arm(x0, y0, ox0, oy0):
        # Base arm: 14px wide (4+3+4+3) at (x0, y0+4)..(x0+13, y0+15), top at (x0+4..x0+6, y0..y0+3)
        arm_col = top_c if sleeve else SKIN
        arm_sh = top_sh if sleeve else SKIN_SH
        fill(img, x0 + 4, y0, x0 + 9, y0 + 3, arm_col)
        fill(img, x0, y0 + 4, x0 + 13, y0 + 15, arm_col)
        fill(img, x0, y0 + 4, x0 + 3, y0 + 15, arm_sh)
        if sleeve:
            # Bare hands at wrists (bottom 3 rows)
            fill(img, x0, y0 + 13, x0 + 13, y0 + 15, SKIN)
            fill(img, x0, y0 + 12, x0 + 13, y0 + 12, top_sh)  # cuff
            # Slight sleeve overlay volume
            fill(img, ox0, oy0 + 4, ox0 + 13, oy0 + 12, top_c)
            fill(img, ox0, oy0 + 12, ox0 + 13, oy0 + 12, top_sh)

    paint_arm(40, 16, 40, 32)  # Right slim arm
    paint_arm(32, 48, 48, 48)  # Left slim arm

    # ---------------- LEGS ----------------
    def paint_leg(x0, y0, ox0, oy0):
        # 16px wide (4+4+4+4) at (x0, y0+4)..(x0+15, y0+15)
        fill(img, x0 + 4, y0, x0 + 11, y0 + 3, bot_c)
        if full_pants:
            fill(img, x0, y0 + 4, x0 + 15, y0 + 13, bot_c)
            fill(img, x0, y0 + 4, x0 + 3, y0 + 13, bot_sh)
            if boots:
                fill(img, x0, y0 + 11, x0 + 15, y0 + 15, BOOT)
                fill(img, ox0, oy0 + 11, ox0 + 15, oy0 + 12, BOOT_HI)
            else:
                fill(img, x0, y0 + 14, x0 + 15, y0 + 15, DARK_SHOE)
        else:
            # Skirt top on upper 3 rows + skin/thigh-highs below + shoes!
            fill(img, x0, y0 + 4, x0 + 15, y0 + 6, bot_c)
            fill(img, x0, y0 + 7, x0 + 15, y0 + 13, SKIN)
            fill(img, x0, y0 + 7, x0 + 3, y0 + 13, SKIN_SH)
            if style == 'classic_blouse':
                # Thigh-high dark stockings from row 9 down!
                fill(img, x0, y0 + 9, x0 + 15, y0 + 13, (46, 42, 52, 255))
            fill(img, x0, y0 + 14, x0 + 15, y0 + 15, DARK_SHOE)
            # Skirt flare on leg overlay (rows 4..7) with crisp white lace hem!
            fill(img, ox0, oy0 + 4, ox0 + 15, oy0 + 6, bot_c)
            if lace:
                fill(img, ox0, oy0 + 7, ox0 + 15, oy0 + 7, WHITE)

    paint_leg(0, 16, 0, 32)   # Right leg
    paint_leg(16, 48, 0, 48)  # Left leg
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    count = 0
    for hair_name, hair_rgb in HAIR.items():
        eye_rgb = EYE_FOR[hair_name]
        for style in ('modest_sweater', 'modest_jacket', 'classic_blouse', 'tube_skirt'):
            im = make_skin(hair_rgb, eye_rgb, style)
            im.save(os.path.join(OUT, f'skin_{hair_name}_{style}.png'), optimize=True)
            count += 1
    print(f'Wrote {count} M.I.C.A 64x64 slim skins to {OUT}')


if __name__ == '__main__':
    main()
