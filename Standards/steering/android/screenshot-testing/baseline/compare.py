"""Compare app captures against goldens (mode=compare) or write app-source goldens + manifests (mode=update).
All inputs via env (set by baseline.sh): MODE OUT APP_DIR GOLD JOBS PROFILES PASS_PCT BLOCK_PCT THRESH STRICT_BLUR
THRESHOLDS_FILE MASKS_FILE TOOL_VERSION. JOBS lines: profile|theme|font|screen|source (source = proto|app)."""
import glob, json, os, re, sys, datetime as dt
from PIL import Image, ImageChops, ImageFilter, ImageStat
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blocks import block_scores

def stitch(frames):
    """Stack scroll frames into one tall image. Shift between consecutive frames = rows the content moved up, found by
    minimising the difference on the overlap (edges of the overlap ignored: sticky bars). Returns (image, frames used, note)."""
    out = frames[0]; prev = frames[0]; used = 1; note = 'single viewport (not scrollable or end reached)' if len(frames) == 1 else 'ok'
    W, Hf = prev.size; K = 4
    sm = lambda im: im.convert('L').resize((W // K, Hf // K))
    for cur in frames[1:]:
        ps, cs = sm(prev), sm(cur); hs = Hf // K; E = 14   # ignore E rows at both ends of the overlap
        best = None
        for s in range(2, hs - 2 * E - 4):
            ov = hs - s                                    # prev rows [s:], cur rows [:ov]
            d = ImageStat.Stat(ImageChops.difference(ps.crop((0, s + E, ps.width, hs - E)), cs.crop((0, E, cs.width, ov - E)))).mean[0] if ov > 2 * E + 2 else 255
            if best is None or d < best[0]: best = (d, s)
        if best is None or best[0] > 6:
            note = 'STITCH UNRELIABLE (no overlap match, best diff %.1f)' % (best[0] if best else -1); break
        s = best[1] * K                                    # approx px; refine at full res around s
        ref = None
        for t in range(max(1, s - K), min(Hf - 8, s + K) + 1):
            d = ImageStat.Stat(ImageChops.difference(prev.crop((0, t + 56, W, Hf - 56)).convert('L'), cur.crop((0, 56, W, Hf - t - 56)).convert('L'))).mean[0] if Hf - t > 130 else 255
            if ref is None or d < ref[0]: ref = (d, t)
        t = ref[1]
        new = cur.crop((0, Hf - t, W, Hf))
        grown = Image.new('RGB', (W, out.height + t)); grown.paste(out, (0, 0)); grown.paste(new, (0, out.height)); out = grown
        prev = cur; used += 1
    return out, used, note
def place_tiles(bodies, step):
    """Tile i was captured scrolled to exactly i*step px (tile 0 at 0). Paste each at its offset; a clamped last tile sits
    earlier than requested, so its true offset is found by exact row match against the previous tile (never a free shift search)."""
    W, Hb = bodies[0].size; offs = [0]; sticks = [0]; note = 'ok (%d tiles)' % len(bodies)
    rowdiff = lambda x, y, r0x, r0y, n: ImageStat.Stat(ImageChops.difference(x.crop((0, r0x, W, r0x + n)).convert('L'), y.crop((0, r0y, W, r0y + n)).convert('L'))).mean[0]
    for i, cur in enumerate(bodies[1:], 1):
        prev, po = bodies[i - 1], offs[-1]; req = i * step; found = None
        sticky = 0                                       # leading rows identical in both tiles = sticky header (content differs below it)
        while sticky < Hb - 200 and rowdiff(prev, cur, sticky, sticky, 8) < 0.3: sticky += 8
        dq = req - po; nq = min(150, Hb - dq - sticky)                  # requested offset reached exactly (tile not clamped)?
        if 0 < dq and nq >= 60 and rowdiff(prev, cur, dq + sticky, sticky, nq) < 1.0: offs.append(req); sticks.append(sticky); continue
        # best exact match over every scroll amount d in [1, req-po] (not first-under-threshold: flat white regions match spuriously)
        K = 2; ps, cs = prev.convert('L').resize((W // 4, Hb // K)), cur.convert('L').resize((W // 4, Hb // K)); hs = Hb // K; ss = sticky // K
        best = None
        for d in range(1, min(req - po, Hb - sticky - 100) + 1, K):
            dd = d // K; n = min(250, hs - dd - ss)
            if n < 40: break
            e = ImageStat.Stat(ImageChops.difference(ps.crop((0, dd + ss, ps.width, dd + ss + n)), cs.crop((0, ss, cs.width, ss + n)))).mean[0]
            if best is None or e <= best[0]: best = (e, d)             # ties: the larger scroll
        if best and best[0] < 6.0:
            cand = [(rowdiff(prev, cur, d + sticky, sticky, min(500, Hb - d - sticky)), d) for d in range(max(1, best[1] - 3), best[1] + 4) if Hb - d - sticky >= 120]
            if cand: found = po + min(cand)[1] if min(cand)[0] < 1.5 else None
        if found is None: note = 'TILE OFFSET UNRELIABLE at tile %d' % i; found = req
        offs.append(found); sticks.append(sticky)
    out = Image.new('RGB', (W, offs[-1] + Hb))
    for b, o, sk in zip(bodies, offs, sticks): out.paste(b.crop((0, sk, W, Hb)), (0, o + sk))   # drop each later tile's sticky header
    return out, len(bodies), note

E = os.environ
OUT, GOLD, MODE = E['OUT'], E['GOLD'], E.get('MODE', 'compare'); APP = E.get('APP_DIR', OUT + '/app')
TH, PASS, BLOCK = int(E.get('THRESH', 40)), float(E.get('PASS_PCT', 3)), float(E.get('BLOCK_PCT', 20))
BLUR = float(E.get('STRICT_BLUR', 4))

def table(path, n):
    out = []
    if path and os.path.exists(path):
        for l in open(path):
            if l.strip() and not l.startswith('#'): out.append([x.strip() for x in l.rstrip('\n').split('|')])
    return [r for r in out if len(r) >= n]
profiles = {r[0]: dict(size=r[1], dens=int(r[2])) for r in table(E['PROFILES'], 3)}
thr = {r[0]: r for r in table(E.get('THRESHOLDS_FILE'), 2)}                      # screen|pass_pct|block_pct
masks = {}                                                                        # screen|profile or *|x0,y0,x1,y1 (dp, body-relative)
for r in table(E.get('MASKS_FILE'), 3): masks.setdefault(r[0], []).append((r[1], [float(v) for v in r[2].split(',')]))
run = json.load(open(OUT + '/run.json')) if os.path.exists(OUT + '/run.json') else {}

def load_app(j, kd):
    pre = f'{APP}/{kd}/{j["screen"]}'; bars = json.load(open(pre + '.json'))
    warn = open(pre + '.warn').read().strip() if os.path.exists(pre + '.warn') else ''
    fr = [pre + '.png'] + sorted(glob.glob(pre + '.f*.png'), key=lambda f: int(re.search(r'\.f(\d+)\.png$', f).group(1)))
    bodies = [(lambda im: im.crop((0, bars['top_px'], im.width, im.height - bars['nav_px'])))(Image.open(f).convert('RGB')) for f in fr]
    blank = False; c = Image.open(fr[0]).convert('RGB').getcolors(10 ** 7)
    if c: blank = max(x[0] for x in c) / (Image.open(fr[0]).width * Image.open(fr[0]).height) > 0.98
    if os.path.exists(pre + '.tiles'): a, n, note = place_tiles(bodies, json.load(open(pre + '.tiles'))['step'])
    else: a, n, note = stitch(bodies)
    return a, n, note, (warn + (',' if warn else '') + 'BLANK' if blank else warn)

def apply_masks(a, p, j):
    d = profiles[j['profile']]['dens'] / 160
    for prof, (x0, y0, x1, y1) in masks.get(j['screen'], []):
        if prof in ('*', j['profile']):
            box = [round(x0 * d), round(y0 * d), round(x1 * d), round(y1 * d)]
            for im in (a, p): im.paste((128, 128, 128), box)

jobs = [dict(zip(('profile', 'theme', 'font', 'screen', 'source'), r)) for r in table(E['JOBS'], 5)]
rows = []
for j in jobs:
    kd = f"{j['profile']}/{j['theme']}/font{j['font']}"; gp = f"{GOLD}/{kd}/{j['screen']}.png"; r = dict(j, dir=kd)
    if MODE == 'update' and j['source'] == 'proto':     # recorded by proto_capture.py; only verify it is there
        r['verdict'] = 'UPDATED' if os.path.exists(gp) else 'MISSING'; rows.append(r); continue
    try: a, nfr, note, warn = load_app(j, kd)
    except (FileNotFoundError, KeyError) as ex:
        r.update(verdict='MISSING', note=f'no capture ({ex.__class__.__name__}: {os.path.basename(str(ex))})'); rows.append(r); continue
    os.makedirs(f'{OUT}/appcrop/{kd}', exist_ok=True); a.save(f'{OUT}/appcrop/{kd}/{j["screen"]}.png')
    if MODE == 'update':
        os.makedirs(f'{GOLD}/{kd}', exist_ok=True); a.save(gp); r['verdict'] = 'UPDATED'
        rows.append(r); continue
    if not os.path.exists(gp): r.update(verdict='NOGOLDEN', note='run --update-goldens'); rows.append(r); continue
    p = Image.open(gp).convert('RGB'); p = p.resize((a.width, round(p.height * a.width / p.width)))
    la, lp = a.height, p.height; h = min(la, lp); a, p = a.crop((0, 0, a.width, h)), p.crop((0, 0, a.width, h)); apply_masks(a, p, j)
    def mask(rad, a=a, p=p):
        bl = lambda i: i.filter(ImageFilter.GaussianBlur(rad))
        rr, g, b = ImageChops.difference(bl(a), bl(p)).split()
        return ImageChops.lighter(ImageChops.lighter(rr, g), b).point(lambda v: 255 if v > TH else 0)
    pct = lambda m: 100 * m.histogram()[255] / max(1, m.width * m.height)
    m, ml = mask(BLUR), mask(8)
    sc = block_scores(m, p); worst = max(sc, key=lambda b: b[2]) if sc else (0, 0, 0.0)
    t = thr.get(j['screen']); lim, blim = (float(t[1]), float(t[2]) if len(t) > 2 and t[2] else BLOCK) if t else (PASS, BLOCK)
    bad = pct(m) > lim or worst[2] > blim
    r.update(diff_pct=round(pct(m), 2), layout_miss_pct=round(pct(ml), 2), worst_block=dict(y=[worst[0], worst[1]], pct=worst[2]),
             limits=dict(pct=lim, block=blim), length_delta_px=la - lp, length_mismatch=abs(la - lp) > .05 * max(la, lp), frames=nfr, stitch=note,
             verdict='WARN' if warn else ('FAIL' if bad else 'PASS'), warn=warn or None)
    if bad or warn:
        os.makedirs(f'{OUT}/diff/{kd}', exist_ok=True); r['diff_img'] = f'{OUT}/diff/{kd}/{j["screen"]}.png'
        Image.composite(Image.new('RGB', a.size, (255, 0, 0)), Image.blend(a, Image.new('RGB', a.size, 'white'), .6), m).save(r['diff_img'])
    rows.append(r)

if MODE == 'update':   # one manifest per profile/theme/font dir (merged with earlier screens)
    for kd in sorted({r['dir'] for r in rows if r['verdict'] == 'UPDATED'}):
        pr, th, ft = kd.split('/'); mp = f'{GOLD}/{kd}/manifest.json'; man = json.load(open(mp)) if os.path.exists(mp) else {}
        man.update(profile=pr, size=profiles[pr]['size'], dpi=profiles[pr]['dens'], font_scale=ft[4:], theme=th, date=dt.datetime.now().isoformat(timespec='seconds'),
                   tool_version=E.get('TOOL_VERSION'), device=run.get('device'), android=run.get('android'), app_version=run.get('app_version'))
        man.setdefault('screens', {}).update({r['screen']: r['source'] for r in rows if r['dir'] == kd and r['verdict'] == 'UPDATED'})
        json.dump(man, open(mp, 'w'), indent=1)

json.dump(dict(mode=MODE, run=run, rows=rows), open(f'{OUT}/report.json', 'w'), indent=1)
# ---- compact verdict: one row per screen, one cell per profile/theme[/font] ----
multi_font = len({r['font'] for r in rows}) > 1
cols = sorted({(r['profile'], r['theme'], r['font']) for r in rows}); cn = lambda c: f'{c[0]}/{c[1]}' + (f'/f{c[2]}' if multi_font else '')
cell = lambda r: (r['verdict'] + (f" {r['diff_pct']}" if 'diff_pct' in r else '')) if r else '-'
lines = []; screens = list(dict.fromkeys(r['screen'] for r in rows)); w0 = max([6] + [len(s) for s in screens])
widths = [max(len(cn(c)), 12) for c in cols]
lines.append('screen'.ljust(w0) + '  ' + '  '.join(cn(c).ljust(w) for c, w in zip(cols, widths)))
for s in screens:
    lines.append(s.ljust(w0) + '  ' + '  '.join(cell(next((r for r in rows if r['screen'] == s and (r['profile'], r['theme'], r['font']) == c), None)).ljust(w) for c, w in zip(cols, widths)))
bad = [r for r in rows if r['verdict'] not in ('PASS', 'UPDATED')]
for r in bad:
    lines.append(f"{r['verdict']} {r['screen']} {cn((r['profile'], r['theme'], r['font']))}: " + (
        f"diff {r['diff_pct']}% (limit {r['limits']['pct']}), worst block {r['worst_block']['pct']}% y={r['worst_block']['y'][0]}-{r['worst_block']['y'][1]} (limit {r['limits']['block']})"
        + (f", warn {r['warn']}" if r.get('warn') else '') + (', length mismatch (data?)' if r.get('length_mismatch') else '') + f" -> {r.get('diff_img')}" if 'diff_pct' in r else r.get('note', '')))
lines.append(f"{len(rows) - len(bad)}/{len(rows)} {'ok' if MODE == 'update' else 'PASS'}. Details: {OUT}/report.json")
open(f'{OUT}/verdict.txt', 'w').write('\n'.join(lines) + '\n'); print('\n'.join(lines)); sys.exit(1 if bad else 0)
