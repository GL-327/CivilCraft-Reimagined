"""What a tunnel's waves leave behind (RiftSpoils.java): lint, the two parts of each wave mob, the things each kind of tunnel
carries, the eight belongings and the gear built from them.

There are too many of these to draw one at a time, so each is a stencil filled from a ramp. A stencil is drawn with a few strokes,
slabs and blobs on a 16 by 16 grid, lit from the upper left, and the auto outline closes it. The same stencil in another ramp, or
with another accent, is another item: a claw, a fang and a tine are one shape. Same bytes every run."""

from flat import hold, icon, ramp

ramp('rift_rime', 'FFFFFF', 'D6F2FF', '9CD4F0', '5E9CC8', '2A5682')
ramp('rift_sand', 'FFF6CC', 'F0D88A', 'D0AC58', '987A36', '4E3C18')
ramp('rift_tide', 'D8FFF6', '7EE8D6', '36B0A8', '1C7480', '0C3A46')
ramp('rift_ash', 'D8D2CC', 'A89E98', '766C68', '4A4240', '221E1E')
ramp('rift_moss', 'DCEE9A', '9CBC54', '6A8C36', '425C24', '1E2E12')
ramp('rift_cinder', 'FFE8A0', 'FFAA3C', 'E85E1C', '9C2A12', '4A100A')
ramp('rift_dusk', 'B8A8D8', '7C6AA8', '50407C', '2E2450', '140E26')
ramp('rift_cloth', 'F4E4D0', 'D4B894', 'AC8A66', '7A5C40', '3C2A1C')

MAIN = 'ABCD'
ACCENT = 'XYZ'


class Canvas:
    """A 16 by 16 grid of ramp letters. Everything stays one pixel in from the edge, where the outline goes."""

    def __init__(self):
        self.grid = [['.'] * 16 for _ in range(16)]

    def put(self, x, y, char):
        if 1 <= x <= 14 and 1 <= y <= 14:
            self.grid[y][x] = char
        return self

    @staticmethod
    def tone(tones, t):
        return tones[max(0, min(len(tones) - 1, int(t * len(tones))))]

    def blob(self, cx, cy, rx, ry, tones=MAIN):
        """An ellipse, light at the upper left and dark at the lower right."""
        for y in range(16):
            for x in range(16):
                dx, dy = (x - cx) / rx, (y - cy) / ry
                if dx * dx + dy * dy <= 1.0:
                    self.put(x, y, self.tone(tones, (dx + dy + 1.42) / 2.84))
        return self

    def slab(self, x0, y0, x1, y1, tones=MAIN):
        """A rectangle, both corners counted, lit the same way."""
        span = max(1, (x1 - x0) + (y1 - y0))
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.put(x, y, self.tone(tones, ((x - x0) + (y - y0)) / (span + 1)))
        return self

    def stroke(self, x0, y0, x1, y1, tones=MAIN, width=2):
        """A line this many pixels thick. The pixels of its thickness take the tones in turn, so it reads as round."""
        steps = max(abs(x1 - x0), abs(y1 - y0)) * 2 + 1
        for i in range(steps):
            t = i / (steps - 1) if steps > 1 else 0
            x, y = round(x0 + (x1 - x0) * t), round(y0 + (y1 - y0) * t)
            for oy in range(width):
                for ox in range(width):
                    self.put(x + ox, y + oy, tones[min(len(tones) - 1, ox + oy)])
        return self

    def rows(self):
        return [''.join(row) for row in self.grid]


# Stencils. Each returns its rows. The main ramp is A to D, the accent X to Z.

def orb(core=False):
    c = Canvas().blob(7.5, 8, 5, 5)
    c.put(5, 5, 'A').put(6, 5, 'A').put(5, 6, 'A')
    if core:
        c.blob(8, 8.5, 2, 2, ACCENT)
    return c.rows()


def shard(hooked=False):
    c = Canvas()
    for i in range(10):
        half = max(0, 2 - i // 4)
        x = 10 - i + (i // 3 if hooked else 0)
        for w in range(-half, half + 1):
            c.put(x + w, 3 + i, MAIN[min(3, max(0, w + 1))])
    c.put(10, 2, 'A')
    return c.rows()


def bar(tips=False, thin=False):
    c = Canvas().stroke(3, 11, 11, 3, MAIN, 2 if thin else 3)
    if tips:
        c.blob(3.5, 12, 1.8, 1.8, ACCENT).blob(12, 3.5, 1.8, 1.8, ACCENT)
    return c.rows()


def strand(knot=False):
    c = Canvas()
    for x, y in ((3, 3), (4, 3), (5, 4), (6, 5), (6, 6), (5, 7), (5, 8), (6, 9), (7, 10), (8, 10), (9, 9), (10, 8), (11, 8), (12, 9), (12, 10), (11, 12), (10, 12)):
        c.put(x, y, 'B').put(x, y + 1, 'C')
    if knot:
        c.blob(7.5, 7.5, 2.2, 2.2)
    return c.rows()


def sheet(stripe=False, torn=False):
    c = Canvas().slab(4, 2, 11, 13)
    if stripe:
        c.slab(4, 5, 11, 6, ACCENT).slab(5, 9, 9, 9, ACCENT)
    if torn:
        for x in (4, 6, 9, 11):
            c.put(x, 13, '.')
        c.put(11, 2, '.')
    return c.rows()


def hide():
    c = Canvas().slab(4, 4, 11, 11)
    c.slab(2, 5, 3, 6).slab(12, 5, 13, 6).slab(2, 10, 3, 11).slab(12, 10, 13, 11).slab(6, 2, 9, 3).slab(6, 12, 9, 13)
    return c.rows()


def bottle():
    c = Canvas().blob(7.5, 9.5, 4, 4)
    c.slab(6, 3, 9, 5).slab(6, 2, 9, 2, ACCENT)
    c.blob(7.5, 10.5, 2.4, 2.2, ACCENT)
    return c.rows()


def leaf():
    c = Canvas().blob(7.5, 7.5, 5.2, 3.4)
    c.stroke(3, 12, 12, 3, 'DC', 1)
    c.put(2, 13, 'D')
    return c.rows()


def pile():
    c = Canvas().blob(7.5, 12, 6, 4.4)
    for x in range(1, 15):
        for y in (13, 14):
            c.grid[y][x] = '.'
    c.put(5, 8, 'A').put(9, 9, 'A').put(11, 11, 'D').put(3, 11, 'B')
    return c.rows()


def ring():
    c = Canvas().blob(7.5, 7.5, 5.5, 5.5)
    for y in range(5, 11):
        for x in range(5, 11):
            if (x - 7.5) ** 2 + (y - 7.5) ** 2 <= 6.3:
                c.grid[y][x] = '.'
    return c.rows()


def shell():
    c = Canvas().blob(8, 8.5, 5.5, 4.6)
    c.blob(6.5, 8, 2.6, 2.4, ACCENT).put(6, 8, 'D')
    c.slab(11, 11, 13, 12)
    return c.rows()


def wing():
    c = Canvas()
    for i in range(11):
        for x in range(2, 3 + i):
            c.put(x, 3 + i, MAIN[min(3, (i + x) // 5)])
    for i in range(0, 11, 3):
        c.stroke(2, 3, 2 + i, 13, 'D', 1)
    return c.rows()


def feather():
    c = Canvas().blob(8.5, 6.5, 3.2, 5)
    c.stroke(4, 13, 11, 2, 'DC', 1)
    for y in (5, 8, 11):
        c.put(6, y, '.').put(11, y - 1, '.')
    return c.rows()


def mitten():
    c = Canvas().blob(7, 7, 3.6, 4.6).slab(4, 10, 10, 13)
    c.blob(11.5, 8, 1.6, 2.2).slab(4, 11, 10, 12, ACCENT)
    return c.rows()


def sock():
    c = Canvas().slab(5, 2, 9, 9).slab(5, 9, 12, 12)
    c.slab(5, 2, 9, 3, ACCENT).put(12, 9, '.').put(5, 12, '.').put(11, 12, 'Y')
    return c.rows()


def button():
    c = Canvas().blob(7.5, 7.5, 5, 5)
    for x, y in ((6, 6), (9, 6), (6, 9), (9, 9)):
        c.put(x, y, 'D')
    c.put(7, 7, 'X').put(8, 8, 'Y')
    return c.rows()


def key():
    c = Canvas().blob(5, 5, 3, 3)
    c.put(5, 5, '.').put(4, 5, '.').stroke(7, 7, 12, 12, 'BC', 2)
    c.put(12, 10, 'C').put(13, 11, 'C').put(10, 12, 'C').put(11, 13, 'C')
    return c.rows()


def hook():
    c = Canvas().stroke(8, 2, 8, 10, MAIN, 2)
    for x, y in ((8, 11), (8, 12), (7, 13), (6, 13), (5, 13), (4, 12), (4, 11)):
        c.put(x, y, 'B').put(x + 1, y, 'C')
    c.slab(8, 2, 9, 3, ACCENT)
    return c.rows()


def coins():
    c = Canvas().blob(5.5, 9.5, 3.4, 3.4).blob(10, 10.5, 3, 3, ACCENT).blob(8, 5, 3, 3)
    c.put(5, 9, 'D').put(8, 5, 'D').put(10, 10, 'Z')
    return c.rows()


def spoon():
    c = Canvas().blob(10.5, 4.5, 2.6, 3.2)
    c.stroke(9, 7, 3, 13, 'BC', 1).put(10, 4, 'A')
    return c.rows()


def knob():
    c = Canvas().blob(7.5, 6, 4.4, 4.4)
    c.slab(6, 10, 9, 11).slab(4, 12, 11, 13, ACCENT).put(6, 4, 'A')
    return c.rows()


def dial():
    c = Canvas().blob(7.5, 8, 5.6, 5.6)
    c.blob(7.5, 8, 3.8, 3.8, ACCENT)
    c.stroke(7, 8, 10, 5, 'D', 1).put(7, 8, 'D')
    return c.rows()


def lantern():
    c = Canvas().slab(5, 5, 10, 12)
    c.slab(6, 6, 9, 11, ACCENT).slab(6, 3, 9, 4).put(7, 2, 'C').put(8, 2, 'C').slab(4, 13, 11, 13)
    return c.rows()


def sign():
    c = Canvas().slab(7, 6, 8, 13)
    c.slab(3, 3, 11, 6, ACCENT).put(12, 4, 'X').put(12, 5, 'Y').put(13, 4, 'Y')
    return c.rows()


def matchbook():
    c = Canvas().slab(3, 5, 12, 12)
    c.slab(3, 5, 12, 6, ACCENT)
    for x in (5, 7, 9):
        c.put(x, 3, 'X').put(x, 4, 'D').put(x, 8, 'D').put(x, 9, 'D')
    return c.rows()


def blade(short=False):
    c = Canvas()
    start = 6 if short else 9
    for i in range(start):
        c.put(12 - i, 2 + i, 'A').put(13 - i, 2 + i, 'B').put(12 - i, 3 + i, 'C')
    x, y = 12 - start, 2 + start
    c.stroke(x - 2, y - 1, x + 2, y + 3, ACCENT, 1).stroke(x - 1, y + 1, x - 3, y + 3, 'XY', 2)
    return c.rows()


def spear():
    c = Canvas().stroke(2, 13, 10, 5, 'XY', 1)
    for i in range(4):
        for w in range(4 - i):
            c.put(10 + i, 2 + i + w, MAIN[min(3, w)])
    return c.rows()


def bow():
    c = Canvas()
    for x, y in ((11, 2), (9, 3), (7, 4), (6, 6), (5, 8), (5, 10), (6, 12)):
        c.put(x, y, 'B').put(x + 1, y, 'C').put(x, y + 1, 'C')
    c.stroke(12, 2, 7, 13, 'X', 1)
    return c.rows()


def haft(head):
    """A handle from the lower left with a head of the main ramp at the upper right: pick, axe, spade or hoe."""
    c = Canvas().stroke(2, 13, 9, 6, 'XY', 2)
    if head == 'pick':
        for x, y in ((5, 3), (6, 2), (7, 2), (8, 3), (9, 4), (10, 5), (11, 6), (12, 7), (13, 8), (13, 9)):
            c.put(x, y, 'B').put(x, y + 1, 'C')
        c.put(6, 2, 'A').put(7, 2, 'A')
    elif head == 'axe':
        c.blob(10, 5, 3.4, 3.6).put(8, 4, '.').put(8, 5, '.').put(12, 3, 'A')
    elif head == 'spade':
        c.blob(11, 4.5, 2.6, 3).put(12, 2, 'A')
    else:
        c.slab(9, 3, 13, 4).slab(12, 5, 13, 7)
    return c.rows()


def staff():
    c = Canvas().stroke(3, 13, 10, 5, 'XY', 2)
    c.blob(11, 4, 2.6, 2.6).put(10, 3, 'A')
    return c.rows()


def rod():
    c = Canvas().stroke(2, 13, 12, 2, 'XY', 1)
    c.stroke(12, 2, 12, 10, 'C', 1).put(12, 11, 'B').put(11, 12, 'B').put(10, 11, 'B')
    return c.rows()


def pipe():
    c = Canvas().stroke(2, 6, 9, 9, 'XY', 2)
    c.slab(9, 6, 13, 11).slab(10, 5, 12, 5).put(11, 3, 'A').put(12, 2, 'B').put(10, 2, 'A')
    return c.rows()


def crate():
    c = Canvas().slab(2, 6, 13, 13)
    c.slab(2, 4, 13, 6, ACCENT).slab(7, 8, 8, 9, ACCENT).put(2, 4, '.').put(13, 4, '.')
    return c.rows()


def bundle():
    c = Canvas().blob(7.5, 9, 5.4, 4.4)
    c.slab(6, 3, 9, 5).stroke(4, 6, 11, 6, ACCENT, 1).put(7, 2, 'B').put(8, 2, 'C')
    return c.rows()


def add(name, rows, main, accent=None):
    icon(name, MAIN + '=' + main + (' ' + ACCENT + '=' + accent if accent else ''), rows, outline=True)


# Lint, then the two parts of each wave mob.
add('tunnel_lint', strand(knot=True), 'rift_dusk')
add('backward_fletching', feather(), 'rift_rime')
add('frozen_bowstring', strand(), 'rift_rime')
add('rime_mail_link', ring(), 'steel')
add('kept_breath', bottle(), 'glass', 'glow_white')
add('wrong_way_pelt', hide(), 'string')
add('glass_claw', shard(hooked=True), 'rift_rime')
add('bound_leaf', leaf(), 'leaf')
add('inside_out_bark', bar(tips=True), 'oak_bark', 'oak_wood')
add('thorn_leg', bar(thin=True), 'dark_leaf')
add('sap_silk', strand(knot=True), 'gold')
add('spare_fang', shard(), 'bone')
add('swallowed_howl', orb(core=True), 'rift_dusk', 'glow_violet')
add('unwound_wrapping', sheet(torn=True), 'rift_cloth')
add('hourless_sand', pile(), 'rift_sand')
add('bleached_rib', bar(thin=True), 'bone')
add('mirage_arrowhead', shard(), 'rift_sand')
add('vex_grit', pile(), 'rift_ash')
add('paper_wing', wing(), 'paper')
add('tide_knot', strand(knot=True), 'rift_tide')
add('fourth_tine', shard(), 'steel')
add('soft_spine', shard(hooked=True), 'rift_tide')
add('other_eye', orb(core=True), 'rift_tide', 'ember')
add('wrack_shell', shell(), 'rift_cloth', 'rift_tide')
add('second_left_claw', shard(hooked=True), 'copper')
add('cold_rod', bar(), 'rift_rime')
add('knot_of_smoke', strand(knot=True), 'rift_ash')
add('magma_rind', hide(), 'rift_cinder')
add('square_ember', crate(), 'rift_cinder', 'glow_gold')
add('ash_tooth', shard(), 'rift_ash')
add('unburnt_patch', sheet(), 'leather')
add('mislabelled_phial', bottle(), 'glass', 'rift_moss')
add('brim_without_a_hat', ring(), 'rift_dusk')
add('mossed_rib', bar(tips=True, thin=True), 'bone', 'rift_moss')
add('stopped_spore', orb(), 'rift_moss')
add('mire_curd', pile(), 'slime')
add('fen_bubble', orb(core=True), 'glass', 'rift_moss')

# What each kind of tunnel carries, then the belongings any wave mob may have.
add('two_left_mittens', mitten(), 'rift_rime', 'wax')
add('trail_marker', sign(), 'oak_bark', 'oak_wood')
add('pocket_sundial', dial(), 'brass', 'rift_sand')
add('bottle_with_a_reply', bottle(), 'glass', 'paper')
add('warm_matchbook', matchbook(), 'rift_cloth', 'wax')
add('lantern_of_dusk', lantern(), 'gunmetal', 'rift_dusk')
add('doorknob', knob(), 'brass', 'gunmetal')
add('the_other_sock', sock(), 'string', 'wax')
add('spare_button', button(), 'bone', 'wax')
add('return_ticket', sheet(stripe=True), 'paper', 'wax')
add('key_to_here', key(), 'iron')
add('umbrella_handle', hook(), 'oak_wood', 'brass')
add('wrong_change', coins(), 'copper', 'gold')
add('left_handed_teaspoon', spoon(), 'iron')

# The gear built from them, tunnel by tunnel, then the lost property.
add('seamless_ring', ring(), 'rift_rime')
add('backfletch_bow', bow(), 'rift_rime', 'string')
add('glass_claw_pick', haft('pick'), 'rift_rime', 'oak_wood')
add('far_howl', pipe(), 'rift_dusk', 'bone')
add('thornleg_spear', spear(), 'dark_leaf', 'oak_wood')
add('ringbark_axe', haft('axe'), 'stone', 'oak_bark')
add('hourless_glass', bottle(), 'glass', 'rift_sand')
add('mirage_dirk', blade(short=True), 'rift_sand', 'leather')
add('gritwind_staff', staff(), 'rift_ash', 'oak_wood')
add('second_look', dial(), 'rift_tide', 'ember')
add('fourth_tine_rod', rod(), 'steel', 'spruce_wood')
add('two_lefts', haft('axe'), 'copper', 'spruce_wood')
add('pocket_hearth', orb(core=True), 'rift_cinder', 'glow_gold')
add('cold_brand', blade(), 'rift_rime', 'gunmetal')
add('ashtooth_spade', haft('spade'), 'rift_ash', 'spruce_wood')
add('dry_spot', ring(), 'leather')
add('mossrib_hoe', haft('hoe'), 'bone', 'rift_moss')
add('bubble_pipe', pipe(), 'rift_moss', 'cane')
add('mended_pocket', sheet(stripe=True), 'leather', 'bone')
add('matched_pair', sock(), 'rift_rime', 'string')
for gear in ('glass_claw_pick', 'thornleg_spear', 'ringbark_axe', 'mirage_dirk', 'gritwind_staff', 'two_lefts', 'cold_brand',
             'ashtooth_spade', 'mossrib_hoe', 'bubble_pipe'):
    hold(gear)
hold('fourth_tine_rod', 'minecraft:item/handheld_rod')
hold('backfletch_bow', 'minecraft:item/bow')
add('sun_and_shade', dial(), 'oak_wood', 'brass')
add('tea_for_none', bottle(), 'glass', 'oak_bark')
add('door_kit', key(), 'brass')
add('fare_home', sheet(stripe=True), 'paper', 'gold')
add('long_night_kit', lantern(), 'oak_bark', 'glow_gold')
add('lost_property_box', crate(), 'spruce_wood', 'brass')
