"""The eight song part icons (look request L3, docs/consults/thaumic-bases-ukulele-casting.md), original drawings.

    python -I mods/thaumic-bases/tools/gen_song_icons.py            (writes textures/foci/song_<variant>.png, 32x32)

Not run by gen_all: the PNGs are committed art; re-run this after changing a glyph. gen_u1.py only writes a placeholder
when a song_<variant>.png is missing, so these files win.

Style (measured on the host's part icons, textures/foci/*.png, nothing copied): a 32x32 pure white silhouette with
soft anti-aliased edges and no shading, 200-540 visible pixels, drawn bold (strokes about 2-3 px). The game blits the
glyph white over the effect backplate tinted with the part's "color" (host SpellPartIcons.draw), so the colour is
never in the PNG.

What each one is (one idea per song; the quaver at the top right is the family mark that says "song"):
  knowledge   an open book, the note rising from it          ("Classical music with a bit of knowledge"; gives experience)
  calming     a drop over a still ripple                     ("Heard the best near the bath"; washes warp off)
  electric    a lightning bolt                               ("...And his music was electric!"; arcs at the target)
  resistance  a star with a heart held in it                 ("Nothing can harm me!"; health pinned in place)
  buffing     two chevrons pointing up                       ("A cool party addition"; six buffs)
  confusion   a spiral                                       ("Something you might not want to hear"; minds turned)
  growth      a sprout with two leaves                       ("Plants love music too!"; plants tick faster)
  love        two hearts                                     ("Animals are all getting 'in the mood'")

SONGS also carries the PROVISIONAL(L3-colours) backplate colours, for the review sheet (song_icon_sheet.py) and for the
lane to copy into gen_u1.py's SONG_PARTS; reasons in docs/agents/retro/bases-u1-song-icons-notes.md.
"""
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..', '..'))
sys.path.insert(0, os.path.join(ROOT, 'tools', 'art-style'))
from pngio import write_png  # noqa: E402

OUT_DIR = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'thaumicbases', 'textures', 'foci')
SS = 6          # samples per pixel edge (coverage -> alpha)


# ---- shapes: each is a function (x, y) -> bool in the 32x32 pixel space ----------------------------------------------
def circle(cx, cy, r):
    return lambda x, y: (x - cx) ** 2 + (y - cy) ** 2 <= r * r


def ellipse(cx, cy, rx, ry, deg=0.0):
    c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg))
    def f(x, y):
        dx, dy = x - cx, y - cy
        u, v = dx * c + dy * s, -dx * s + dy * c
        return (u / rx) ** 2 + (v / ry) ** 2 <= 1.0
    return f


def capsule(x1, y1, x2, y2, w):
    r2 = (w / 2.0) ** 2; dx, dy = x2 - x1, y2 - y1; ll = dx * dx + dy * dy or 1e-9
    def f(x, y):
        t = max(0.0, min(1.0, ((x - x1) * dx + (y - y1) * dy) / ll))
        return (x - x1 - t * dx) ** 2 + (y - y1 - t * dy) ** 2 <= r2
    return f


def poly(*pts):
    n = len(pts)
    def f(x, y):
        inside = False
        for i in range(n):
            xa, ya = pts[i]; xb, yb = pts[(i + 1) % n]
            if (ya > y) != (yb > y) and x < (xb - xa) * (y - ya) / (yb - ya) + xa:
                inside = not inside
        return inside
    return f


def path(pts, w):
    segs = [capsule(pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1], w) for i in range(len(pts) - 1)]
    return lambda x, y: any(s(x, y) for s in segs)


def heart(cx, cy, s):
    def f(x, y):
        u, v = (x - cx) / s, -(y - cy) / s + 0.15
        a = u * u + v * v - 1.0
        return a * a * a - u * u * v * v * v <= 0.0
    return f


def leaf(x1, y1, x2, y2, fat=0.42):
    """A pointed lens between two points (two circles through both)."""
    mx, my = (x1 + x2) / 2.0, (y1 + y2) / 2.0
    dx, dy = x2 - x1, y2 - y1; d = math.hypot(dx, dy); nx, ny = -dy / d, dx / d
    h = fat * d                                  # half width of the lens
    r = (d * d / 4.0 + h * h) / (2.0 * h)
    a = circle(mx + nx * (r - h), my + ny * (r - h), r); b = circle(mx - nx * (r - h), my - ny * (r - h), r)
    return lambda x, y: a(x, y) and b(x, y)


def ring(shape_outer, shape_inner):
    return lambda x, y: shape_outer(x, y) and not shape_inner(x, y)


def union(*s):
    return lambda x, y: any(f(x, y) for f in s)


def minus(a, *cut):
    return lambda x, y: a(x, y) and not any(c(x, y) for c in cut)


def note(ox=0.0, oy=0.0):
    """The family mark: a quaver in the top right corner (about 9 x 12 px)."""
    head = ellipse(23.6 + ox, 11.6 + oy, 2.9, 2.1, -22)
    stem = capsule(25.8 + ox, 11.0 + oy, 25.8 + ox, 3.0 + oy, 1.5)
    flag = poly((25.6 + ox, 2.2 + oy), (27.2 + ox, 2.6 + oy), (30.2 + ox, 6.6 + oy), (29.6 + ox, 10.0 + oy),
                (28.3 + ox, 7.4 + oy), (25.6 + ox, 5.6 + oy))
    return union(head, stem, flag)


# ---- the eight glyphs ------------------------------------------------------------------------------------------------
def g_knowledge():
    left = poly((2, 15), (12.2, 18.2), (12.2, 29.5), (2, 26.3))
    right = poly((13.8, 18.2), (24, 15), (24, 26.3), (13.8, 29.5))
    lines = union(capsule(4.4, 19.4, 9.8, 21.1, 1.3), capsule(4.4, 23.0, 9.8, 24.7, 1.3),
                  capsule(16.2, 21.1, 21.6, 19.4, 1.3), capsule(16.2, 24.7, 21.6, 23.0, 1.3))
    return union(minus(union(left, right), lines), note(-6.5, 1.0))


def g_calming():
    drop = union(circle(12, 15.5, 6.2), poly((12, 3.2), (6.6, 12.6), (17.4, 12.6)))
    shine = minus(ring(circle(12, 15.5, 4.4), circle(12, 15.5, 3.1)), lambda x, y: x > 11.2 or y < 15.2)
    ripple = ring(ellipse(12, 26.4, 11.0, 4.6), ellipse(12, 26.4, 8.4, 2.3))
    return union(minus(drop, shine), ripple, note())


def g_electric():
    bolt = poly((13.5, 4.5), (3.5, 19.2), (10.2, 19.2), (6.4, 30.2), (19.5, 14.2), (12.6, 14.2), (17.8, 4.5))
    return union(bolt, note(0.0, 1.5))


def g_resistance():
    cx, cy = 12.6, 19.4
    pts = []
    for i in range(10):
        a = math.radians(-90 + 36 * i); r = 12.4 if i % 2 == 0 else 6.3
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return union(minus(poly(*pts), heart(cx, cy + 0.2, 3.5)), note(0.6, -0.4))


def g_buffing():
    w = 3.6
    up = union(path([(3.6, 18.6), (12.5, 9.4), (21.4, 18.6)], w), path([(3.6, 28.2), (12.5, 19.0), (21.4, 28.2)], w))
    return union(up, note())


def g_confusion():
    cx, cy = 12.6, 19.0
    pts = []
    for i in range(0, 121):
        t = i / 120.0
        a = math.radians(200 + 810 * t); r = 1.2 + 8.6 * t
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return union(path(pts, 2.5), note())


def g_growth():
    stem = path([(12.5, 30.0), (12.5, 24.0), (12.9, 19.0)], 2.3)
    return union(stem, leaf(12.8, 21.5, 1.8, 12.5, 0.36), leaf(12.8, 19.5, 21.5, 14.6, 0.36), note(0.4, -0.4))


def g_love():
    big, small = heart(10.0, 18.2, 7.0), heart(19.6, 24.6, 4.3)
    return union(minus(big, heart(19.6, 24.6, 5.7)), small, note())


# (variant, PROVISIONAL(L3-colours) backplate colour, glyph)
SONGS = [
    ('knowledge', 0xB08D62, g_knowledge),
    ('calming', 0x3E9E97, g_calming),
    ('electric', 0x35B8FF, g_electric),
    ('resistance', 0xFFC629, g_resistance),
    ('buffing', 0xC084F5, g_buffing),
    ('confusion', 0x7E8420, g_confusion),
    ('growth', 0xA8E04F, g_growth),
    ('love', 0xEE6F96, g_love),
]


def render(shape):
    px = []
    n = SS * SS
    for y in range(32):
        for x in range(32):
            hit = 0
            for sy in range(SS):
                for sx in range(SS):
                    if shape(x + (sx + 0.5) / SS, y + (sy + 0.5) / SS):
                        hit += 1
            a = int(255.0 * hit / n + 0.5)
            px.append((255, 255, 255, a) if a >= 8 else (0, 0, 0, 0))
    return px


def main():
    for name, _, glyph in SONGS:
        px = render(glyph())
        out = os.path.abspath(os.path.join(OUT_DIR, 'song_%s.png' % name))
        write_png(out, 32, 32, px)
        vis = [i for i, p in enumerate(px) if p[3]]
        xs = [i % 32 for i in vis]; ys = [i // 32 for i in vis]
        print('%-10s %3d px visible, box x %d..%d y %d..%d  %s' % (name, len(vis), min(xs), max(xs), min(ys), max(ys), out))


if __name__ == '__main__':
    main()
