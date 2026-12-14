"""Looks of the End mobs: the marked ones and the Voidwright. Each is a shell of rigid add-ons riding on the vanilla body."""

from mob_looks import *  # noqa: F401,F403


@shell('gapwalker', 'biped', lift=16)
def gapwalker(k):
    """An enderman that steps through gaps: a broken ring of violet shards hanging about its shoulders and a lit seam at the chest."""
    for i, (x, y, z) in enumerate([(-9, 31, 0), (9, 30, 1), (-7, 36, -3), (7, 37, 2), (0, 40, 4)]):
        k.at(x, y, z, 2.6, 5 + i % 2 * 2, 2.6, 'B070F0', rot=('z', 20 * (i - 2)))
        k.at(x, y, z, 1.2, 3, 1.2, 'FF60C8', glow=True, rot=('z', 20 * (i - 2)))
    k.at(0, 24, -2.4, 0.8, 8, 0.6, 'FF60C8', glow=True)


@shell('lampbearer', 'slime', lift=8)
def lampbearer(k):
    """A shulker with an anchor lamp on its lid: a brass cage of four posts round a white light and a bolt through the top."""
    for sx in (-3, 3):
        for sz in (-3, 3):
            k.at(sx, 27, sz, 1.2, 6, 1.2, '2A2A36')
    k.at(0, 24.4, 0, 8, 1.2, 8, 'C89A3C')
    k.at(0, 30.4, 0, 8, 1.2, 8, 'C89A3C')
    k.at(0, 27.4, 0, 3.4, 3.4, 3.4, 'FFFFFF', glow=True)
    k.at(0, 33, 0, 1.4, 4, 1.4, '5A5A6A')


@shell('threadmite', 'spider')
def threadmite(k):
    """An endermite with a spool of violet thread on its back and a loose end trailing behind it."""
    k.at(0, 4.6, 0, 3, 2.4, 3, '5A3A7A')
    k.at(0, 4.6, 0, 3.8, 0.7, 3.8, 'C89A3C')
    k.at(0, 6.2, 0, 2, 1, 2, 'B070F0')
    k.at(0, 2.6, 3.8, 0.5, 0.5, 4, 'FF60C8', glow=True)


@shell('voidwright', 'biped', lift=20)
def voidwright(k):
    """The Voidwright: a crown of long nails pointing up, a nail in each fist and a slab of end stone it stands on, hanging a block below."""
    for i in range(7):
        x = (i - 3) * 2.4
        k.at(x, 41 + (3 - abs(i - 3)) * 1.2, 0, 1.0, 7 + (3 - abs(i - 3)) * 1.5, 1.0, '2A2A36')
        k.at(x, 46 + (3 - abs(i - 3)) * 1.8, 0, 1.4, 1.2, 1.4, 'FF60C8', glow=True)
    k.at(0, 40.2, 0, 9, 1.2, 9, 'C89A3C')
    k.at(0, 6, 0, 14, 2, 14, 'E8E4B0')
    k.at(0, 4.5, 0, 10, 1, 10, 'B8B488')
    k.at(0, 26, -2.4, 1, 10, 0.8, 'FF60C8', glow=True)
