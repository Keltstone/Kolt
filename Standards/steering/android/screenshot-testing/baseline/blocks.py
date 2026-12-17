"""Ink blocks (text lines / cards) of a reference image + per-block diff scores.
Library: ink_blocks(im), block_scores(mask, ref) -> [(y0, y1, pct)].
CLI diagnostic: blocks.py <run dir> <profile/theme/fontX> <screen> [max rows]
  lists app vs golden blocks with y offset; offsets that grow = the element above is the wrong height."""
import json, sys
from PIL import Image

def ink_blocks(im, gap=12, min_h=6, dev=40):
    g = im.convert('L'); w = g.width; g = g.crop((int(w * .04), 0, int(w * .96), g.height)); bg = g.getpixel((2, 2))
    rows = g.point(lambda v: 255 if abs(v - bg) > dev else 0).resize((1, g.height), Image.BOX).load()
    out = []; s = None
    for y in range(g.height + 1):
        ink = y < g.height and rows[0, y] > 0
        if ink and s is None: s = y
        if not ink and s is not None:
            if out and s - out[-1][1] < gap: out[-1] = (out[-1][0], y)
            elif y - s >= min_h: out.append((s, y))
            s = None
    return out

def block_scores(mask, ref):
    """% of differing pixels inside each reference block (mask: L image, 255 = differs)."""
    res = []
    for y0, y1 in ink_blocks(ref):
        n = max(1, mask.width * (y1 - y0)); res.append((y0, y1, round(100 * mask.crop((0, y0, mask.width, y1)).histogram()[255] / n, 2)))
    return res

if __name__ == '__main__':
    d, k, screen = sys.argv[1], sys.argv[2], sys.argv[3]; n = int(sys.argv[4]) if len(sys.argv) > 4 else 40
    gold = json.load(open(f'{d}/run.json'))['golden_dir']
    a = ink_blocks(Image.open(f'{d}/appcrop/{k}/{screen}.png')); p = ink_blocks(Image.open(f'{gold}/{k}/{screen}.png')); print(len(a), len(p)); prev = 0
    for i in range(min(len(a), len(p), n)):
        off = a[i][0] - p[i][0]; dh = (a[i][1] - a[i][0]) - (p[i][1] - p[i][0])
        print(i, a[i], p[i], 'off', off, 'step', off - prev, 'dh', dh); prev = off
