"""The Understudy: its inventory icons for the skin it wears and the faceplate it leaves behind."""

from models import *  # noqa: F401,F403

icons('understudy', pieces=('chestplate', 'leggings', 'boots'),
      names={'chestplate': 'understudy_carapace', 'leggings': 'understudy_greaves', 'boots': 'understudy_treads'}, main='enamel_black', trim='riveted_brass', dark='dark_iron',
      accent='enamel_white', arms='pads', front='buttons', legs='full', boots='boots')


@model('understudy_faceplate', kind='helmet')
def understudy_faceplate(m):
    # The skull is graphite lacquer with a brass seam over the crown and a pin at each joint. Front faces north.
    m.box(0.8, 1, 0.8, 15.2, 14.6, 15.2, 'enamel_black')
    m.box(2.2, 14.6, 2.2, 13.8, 15.5, 13.8, 'enamel_black')
    m.box(7.5, 1, 14.9, 8.5, 15.6, 15.4, 'riveted_brass').box(7.4, 15.4, 2.2, 8.6, 15.9, 13.8, 'riveted_brass')
    for y in (4.5, 11):
        m.box(0.5, y, 7.2, 1.1, y + 1.6, 8.8, 'riveted_brass').box(14.9, y, 7.2, 15.5, y + 1.6, 8.8, 'riveted_brass')
    m.box(0.3, 5.4, 4.6, 0.9, 9.6, 11.4, 'dark_iron').box(15.1, 5.4, 4.6, 15.7, 9.6, 11.4, 'dark_iron')
    # A blank oval plate of off-white lacquer, cut in steps, and nothing on it but one vertical slit of light.
    for y0, y1, x0, x1 in ((2.4, 3.6, 5.4, 10.6), (3.6, 5.2, 4.2, 11.8), (5.2, 10.4, 3.4, 12.6), (10.4, 12.2, 4.2, 11.8), (12.2, 13.4, 5.4, 10.6)):
        m.box(x0, y0, 0.2, x1, y1, 0.9, 'enamel_white')
    m.box(3.1, 5.2, 0.3, 3.4, 10.4, 0.9, 'riveted_brass').box(12.6, 5.2, 0.3, 12.9, 10.4, 0.9, 'riveted_brass')
    m.box(7.55, 4.2, 0.0, 8.45, 11.6, 0.4, 'energy_amber', glow=True)


@model('understudy_pin', kind='block')
def understudy_pin(m):
    # A joint pin: a brass shaft, a flat head and a collar, lying on a scrap of lacquer.
    m.box(7, 2.5, 7, 9, 12.5, 9, 'riveted_brass')
    m.box(5.6, 12.5, 5.6, 10.4, 14.2, 10.4, 'riveted_brass').box(6.4, 14.2, 6.4, 9.6, 14.8, 9.6, 'brass')
    m.box(6.2, 5.5, 6.2, 9.8, 6.6, 9.8, 'steel').box(6.2, 8.5, 6.2, 9.8, 9.2, 9.8, 'steel')
    m.box(6.4, 1.2, 6.4, 9.6, 2.5, 9.6, 'enamel_black')
