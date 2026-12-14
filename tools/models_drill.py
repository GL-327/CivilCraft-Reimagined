"""The Laser Drill: a floor machine a little over a block long that the defunct research company used to dig elements out of the void.

It stands on four feet. A heavy frame carries a cradle on its front, the cradle holds a long emitter (lens ring, glowing lens)
and a hopper with a chute sits on top at the back. It faces north, so the front is -Z.

The body is 14 wide and 14 tall, which makes the fixed display one block at scale 1 and centres it on the display anchor.
"""

from models import *  # noqa: F401,F403


@model('laser_drill', kind='block', gui=(28, 215, 0), hand=0.34)
def laser_drill(m):
    # Feet and base plate.
    for x0 in (1, 12.6):
        for z0 in (4.4, 13.6):
            m.box(x0, 0, z0, x0 + 2.4, 1.3, z0 + 2.4, 'dark_iron')
    m.box(1, 1.3, 4, 15, 3, 16, 'riveted_iron')

    # Heavy frame: four posts, rails along the top, panels set between them.
    for x0 in (1, 12.6):
        for z0 in (4, 13.6):
            m.box(x0, 3, z0, x0 + 2.4, 10.4, z0 + 2.4, 'dark_iron')
    for x0 in (1.2, 13.2):
        m.box(x0, 9.6, 6.4, x0 + 1.6, 10.8, 13.6, 'steel')
    m.box(1.2, 9.6, 4, 14.8, 10.8, 6.4, 'steel').box(1.2, 9.6, 13.6, 14.8, 10.8, 16, 'steel')
    for x0 in (1.2, 14.2):
        m.box(x0, 4.2, 6.6, x0 + 0.6, 9.4, 13.4, 'tech_panel')
    # Right side: vents. Left side: heat sink fins.
    for i in range(4):
        m.box(14.6, 5.2 + i * 1.0, 8.2, 15, 5.7 + i * 1.0, 12, 'coal')
    for i in range(3):
        m.box(1, 4.6 + i * 1.5, 7, 1.4, 5.4 + i * 1.5, 12.4, 'dark_iron')
    # Rear: circuit board, grille and a power pipe with two lit cells.
    m.box(3.4, 3.6, 15.4, 12.6, 9.4, 15.8, 'circuit')
    m.box(3.8, 4, 15.8, 8, 6.6, 16.2, 'dark_iron')
    for i in range(3):
        m.box(4.1, 4.3 + i * 0.8, 16.2, 7.7, 4.7 + i * 0.8, 16.5, 'coal')
    m.box(9.2, 4.2, 15.8, 12, 8.8, 17.4, 'riveted_brass')
    m.box(9.6, 4.8, 17.4, 11.6, 5.8, 17.9, 'energy_amber', glow=True)
    m.box(9.6, 7.2, 17.4, 11.6, 8.2, 17.9, 'energy_amber', glow=True)

    # Front bulkhead the cradle is bolted to.
    m.box(3.4, 3, 3, 12.6, 10.4, 4, 'tech_panel')

    # Cradle: two cheek plates with foot rails, a saddle and a strap. The emitter itself is not in it yet, only its seat.
    for x0 in (3.6, 10.6):
        m.box(x0, 4.6, -0.6, x0 + 1.8, 11.2, 3, 'blued_steel')
        m.box(x0 - 0.2, 4.4, -1.0, x0 + 2.0, 5.4, 3, 'steel')
    m.box(5.4, 4.6, -0.6, 10.6, 5.6, 3, 'dark_iron')
    m.box(5.2, 10.6, 0.4, 10.8, 11.6, 2.2, 'steel')

    # The emitter: an octagonal barrel with a brass collar, a silver lens ring and a glowing lens.
    m.rbox(8, 8, 2.8, 5, 5, 10.4, 'steel').rbox(8, 8, 2.8, 5, 5, 10.4, 'steel', axis='z', angle=45)
    m.rbox(8, 8, -1.8, 6.2, 6.2, 1.2, 'brass').rbox(8, 8, -1.8, 6.2, 6.2, 1.2, 'brass', axis='z', angle=45)
    m.ring(8, 8, 2.3, 0.8, 0.9, 'silver', segs=8, zc=-2.7)
    m.rbox(8, 8, -2.7, 2.6, 2.6, 0.7, 'energy_blue', axis='z', angle=45, glow=True)
    m.box(7.3, 10.5, 0.6, 8.7, 10.8, 5, 'energy_blue', glow=True)

    # Hopper on top at the back: a funnel on the frame, a lip and a heap of ore in it.
    m.cone(8, 10.8, 13, 2.6, 4.6, 'steel', zc=12, steps=4, facets=4)
    m.box(3.4, 13, 8, 12.6, 14, 8.8, 'blued_steel').box(3.4, 13, 15.2, 12.6, 14, 16, 'blued_steel')
    m.box(3.4, 13, 8.8, 4.2, 14, 15.2, 'blued_steel').box(11.8, 13, 8.8, 12.6, 14, 15.2, 'blued_steel')
    m.box(4.2, 12.7, 8.8, 11.8, 13.5, 15.2, 'gravel')
    m.box(5.2, 13.3, 10, 8.8, 13.9, 13.6, 'void_matter')

    # Chute on the right, from the hopper's foot to a spout over the side.
    m.beam((11.2, 11.2, 12), (13.6, 6.4, 12), 2.2, 3.2, 'riveted_brass', 'xy', over=0.4)
    m.box(12.6, 4.4, 10.4, 15, 6, 13.6, 'brass')

    # Status lamp on a stalk at the front left, a row of indicators below it and cable runs.
    m.box(2, 10.8, 4.4, 3, 12.6, 5.4, 'dark_iron')
    m.box(1.6, 12.6, 4, 3.4, 14, 5.8, 'energy_green', glow=True)
    for i, tex in enumerate(('energy_green', 'energy_amber', 'energy_red')):
        m.box(1.2, 8.4 - i * 1.0, 4.2, 1.7, 9 - i * 1.0, 4.8, tex, glow=True)
    m.box(9.4, 11.6, 0.6, 10.4, 12.2, 3, 'wrap_black').box(9.4, 10.8, 3, 10.4, 12.2, 7.4, 'wrap_black')
    m.box(5.6, 11.6, 0.6, 6.4, 12.2, 3, 'wrap_black').box(5.6, 10.8, 3, 6.4, 11.4, 7.6, 'wrap_black')
    m.box(12.2, 7.8, 5, 12.8, 8.3, 9.6, 'energy_blue', glow=True)
