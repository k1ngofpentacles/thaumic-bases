"""Review sheet for the song part icons (look request L3): each glyph over the host's effect backplate, tinted with its
colour as SpellPartIcons.draw does (plate x colour, then the white glyph at 14/22 of the plate), 8 screen pixels per
GUI pixel, beside host effect parts; the bottom strip is the same twelve at GUI scale 3, the size on screen.

    python -I mods/thaumic-bases/tools/song_icon_sheet.py [out.png] [--zoom 8] [--host heal,frost,harvest,ward]

The sheet shows Thaumaturge art (the plate and the host icons, read from reference/unpacked): it stays local, under
tools/render-harness/run/kept/ (gitignored), never committed.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..', '..'))
sys.path.insert(0, os.path.join(ROOT, 'tools', 'art-style'))
sys.path.insert(0, HERE)
from pngio import read_png, write_png  # noqa: E402
from gen_song_icons import SONGS, OUT_DIR  # noqa: E402

HOST_FOCI = os.path.join(ROOT, 'reference', 'unpacked', 'thaumaturge', 'assets', 'thaumaturge', 'textures', 'foci')
PLATE, GLYPH = 22, 14      # GUI pixels: host NodeInspector draws back 22, glyph 14 (palette 20/13, canvas 29/16)
BG = (38, 34, 44)          # about the focal manipulator's dark panel
# host effect parts and the colour the game gives them (their aspect's colour; Spells.color)
HOST_COLOURS = {'heal': 0xDE0005, 'frost': 0xE1FFFF, 'harvest': 0x01AC00, 'ward': 0xD5D4EC, 'fire': 0xFF5A01, 'air': 0xFFFF7E,
                'earth': 0x56C000, 'curse': 0x6A0005, 'flux': 0x800080, 'exchange': 0x578357, 'sieve': 0xC0FFC0,
                'hellbat': 0x9F6409, 'break': 0x404040, 'rift': 0x805080, 'primal': 0xCF00FF}


def load(path):
    w, h, px = read_png(open(path, 'rb').read())
    assert (w, h) == (32, 32), path
    return px


def compose(glyph, colour, plate, z):
    """One cell: the plate x colour, the white glyph in its centre, z screen pixels per GUI pixel, nearest sampling."""
    cr, cg, cb = (colour >> 16) & 255, (colour >> 8) & 255, colour & 255
    n = PLATE * z; gn = GLYPH * z; off = (n - gn) // 2
    out = []
    for y in range(n):
        for x in range(n):
            r, g, b = BG
            pr, pg, pb, pa = plate[(y * 32 // n) * 32 + x * 32 // n]
            a = pa / 255.0
            r = r * (1 - a) + pr * cr / 255.0 * a; g = g * (1 - a) + pg * cg / 255.0 * a; b = b * (1 - a) + pb * cb / 255.0 * a
            gx, gy = x - off, y - off
            if 0 <= gx < gn and 0 <= gy < gn:
                gr, gg, gb, ga = glyph[(gy * 32 // gn) * 32 + gx * 32 // gn]
                a = ga / 255.0
                r = r * (1 - a) + gr * a; g = g * (1 - a) + gg * a; b = b * (1 - a) + gb * a
            out.append((int(r + 0.5), int(g + 0.5), int(b + 0.5), 255))
    return n, out


def main():
    argv = sys.argv[1:]
    zoom = 8
    host = ['heal', 'frost', 'harvest', 'ward']
    if '--zoom' in argv:
        i = argv.index('--zoom'); zoom = int(argv[i + 1]); del argv[i:i + 2]
    if '--host' in argv:
        i = argv.index('--host'); host = argv[i + 1].split(','); del argv[i:i + 2]
    out = argv[0] if argv else os.path.join(ROOT, 'tools', 'render-harness', 'run', 'kept', 'bases_u1_song_icons', 'sheet_x8.png')
    plate = load(os.path.join(HOST_FOCI, '_effect.png'))
    items = [(load(os.path.join(OUT_DIR, 'song_%s.png' % n)), c) for n, c, _ in SONGS]
    items += [(load(os.path.join(HOST_FOCI, n + '.png')), HOST_COLOURS[n]) for n in host]
    cols = 4
    rows = (len(items) + cols - 1) // cols
    pad = 2 * zoom
    cw = PLATE * zoom + pad
    small = 3                                     # the strip at the bottom: everything at GUI scale 3, as on screen
    wid = max(cols * cw + pad, len(items) * (PLATE * small + 4) + 2 * pad)
    hei = rows * cw + pad + PLATE * small + pad
    px = [BG + (255,)] * (wid * hei)

    def put(n, cell, ox, oy):
        for y in range(n):
            px[(oy + y) * wid + ox:(oy + y) * wid + ox + n] = cell[y * n:(y + 1) * n]
    for k, (glyph, colour) in enumerate(items):
        n, cell = compose(glyph, colour, plate, zoom)
        put(n, cell, pad + (k % cols) * cw, pad + (k // cols) * cw)
        n, cell = compose(glyph, colour, plate, small)
        put(n, cell, pad + k * (n + 4), rows * cw + pad)
    write_png(out, wid, hei, px)
    print(out, '%dx%d' % (wid, hei), 'rows:', ', '.join(n for n, _, _ in SONGS), '| host:', ', '.join(host))


if __name__ == '__main__':
    main()
