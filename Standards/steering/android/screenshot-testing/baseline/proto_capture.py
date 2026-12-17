"""Record prototype goldens (jobs with source=proto) via Playwright. Read-only on the prototype.
Env: JOBS REG PROFILES GOLD PROTO_URL PROTO_ADAPTER FIXED_TODAY PROTO_WIDTH_DP CHROMIUM(optional)
Adapter JS (app-specific, defines window.__bl): apply(patch, dark, setupJs) sets screen state; body() = screen body element; phone() = whole phone frame;
expandCss = css making the body its full scroll height; hideCss (optional) = css hiding volatile bits."""
import glob, json, os, sys
from playwright.sync_api import sync_playwright
E = os.environ
def rows(path, n):
    return [[x.strip() for x in l.rstrip('\n').split('|')] for l in open(path) if l.strip() and not l.startswith('#') and l.count('|') >= n - 1]
reg = {r[0]: r for r in rows(E['REG'], 5)}
prof = {r[0]: int(r[2]) for r in rows(E['PROFILES'], 3)}
jobs = [r for r in rows(E['JOBS'], 5) if r[4] == 'proto']
if not jobs: sys.exit(0)
exe = E.get('CHROMIUM') or (glob.glob(os.path.expanduser('~/Library/Caches/ms-playwright/chromium-*/chrome-mac*/*/Contents/MacOS/*')) or glob.glob(os.path.expanduser('~/.cache/ms-playwright/chromium-*/chrome-linux/chrome')) or [None])[0]
T = E['FIXED_TODAY']
freeze = "(()=>{const T=new Date('%sT12:00:00').getTime();const D=Date;class F extends D{constructor(...a){a.length?super(...a):super(T)}static now(){return T}}window.Date=F})()" % T
rc = 0
with sync_playwright() as p:
    b = p.chromium.launch(executable_path=exe, headless=True)
    for pf, theme, font, name, _ in jobs:
        r = reg[name]; patch = json.loads(r[1]); cap = r[4] or 'body'; js = r[7] if len(r) > 7 else ''
        ctx = b.new_context(viewport={'width': 600, 'height': 900}, device_scale_factor=prof[pf] / 160); ctx.add_init_script(freeze); pg = ctx.new_page()
        pg.goto(E['PROTO_URL']); pg.wait_for_timeout(600)
        pg.add_script_tag(path=E['PROTO_ADAPTER'])
        pg.add_style_tag(content='*{transition:none!important;animation:none!important;caret-color:transparent!important}' + pg.evaluate("window.__bl.hideCss||''"))
        pg.evaluate("([p,d,js])=>window.__bl.apply(p,d,js)", [patch, theme == 'dark', js]); pg.wait_for_timeout(400)
        if cap == 'body': pg.add_style_tag(content=pg.evaluate("window.__bl.expandCss"))
        pg.wait_for_timeout(300)
        el = pg.evaluate_handle("window.__bl.phone()" if cap == 'phone' else "window.__bl.body()").as_element()
        if el is None: print(f'ERROR {name}: prototype has no element for {r[1]}'); rc = 1; ctx.close(); continue
        d = f"{E['GOLD']}/{pf}/{theme}/font{font}"; os.makedirs(d, exist_ok=True); el.screenshot(path=f'{d}/{name}.png'); ctx.close()
    b.close()
sys.exit(rc)
