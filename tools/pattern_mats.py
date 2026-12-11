"""The materials of MaterialGear.java, the copies' pattern gear: id -> base colour. Shared by armor_pattern.py and flat_pattern.py."""

MATS = {
    'andesite': '8A8A8E', 'diorite': 'D8D8D2', 'granite': '9A6A55', 'tuff': '6D6E65', 'calcite': 'E6E4DE', 'terracotta': '985E43',
    'mud': '8C6A4E', 'basalt': '4D4D52', 'blackstone': '2E2A30', 'deepslate': '4A4A50', 'bone': 'E3DDC4', 'hay': 'C9A63A',
    'kelp': '3B4A2A', 'cactus': '5D8A3A', 'pumpkin': 'D8822A', 'snow': 'F0F6F8', 'cherry': 'E8A6B8', 'bamboo': '9AB53A',
    'mangrove': '6A2A2A', 'pale_oak': 'D8D0C8', 'crimson': '8A2A3A', 'warped': '2A8A7A', 'prismarine': '5FA59A', 'quartz': 'EDE6DD',
    'purpur': 'A67BA6', 'end_stone': 'DCDD9F', 'magma': '8E3A1E', 'glowstone': 'D6B25A', 'sea_lantern': 'B8D8D0',
    'nether_brick': '452326', 'red_nether_brick': '6A1A1D', 'copper': 'C06B45', 'amethyst': '9A6FCF', 'lapis': '2F4FA8',
    'redstone': 'A51C10', 'coal': '303030', 'packed_ice': '8DB4F0', 'slime': '7EBF5E', 'honeycomb': 'E19A2A', 'resin': 'D8702A',
    'sculk': '0F2A33', 'crying_obsidian': '3A1260', 'obsidian': '1E1430', 'gilded_blackstone': '5B4B22', 'emerald': '2FBF5A',
    'blue_ice': '74A8F0', 'shroomlight': 'F0A050', 'honey': 'E8A030', 'dark_prismarine': '335B4F', 'echo': '0D4A5A',
    'ancient_debris': '6A4A3C', 'dragon': '9A3AB0',
}


def tones(base, count=5):
    """count tones round base, lightest first: lights warm and pale, shadows cool and deep."""
    import colorsys
    r, g, b = (int(base[i:i + 2], 16) / 255 for i in (0, 2, 4))
    h, s, v = colorsys.rgb_to_hsv(r, g, b)
    out = []
    for i in range(count):
        k = i - 1
        if k < 0:
            ss, vv = s * 0.75, v + (1 - v) * 0.45
        else:
            ss, vv = min(1.0, s * (1 + 0.1 * k) + 0.03 * k), v * (1 - 0.22 * k)
        if base == '303030' or v < 0.25:
            vv = min(1.0, vv + 0.12)
        rr, gg, bb = colorsys.hsv_to_rgb(h, max(0.0, min(1.0, ss)), max(0.0, min(1.0, vv)))
        out.append('%02X%02X%02X' % (round(rr * 255), round(gg * 255), round(bb * 255)))
    return out
