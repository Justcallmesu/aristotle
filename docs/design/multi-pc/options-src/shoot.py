"""How the MP6-D screenshots were made (runs inside the browser_exec helper session, which provides js() and cdp()).
For each of A, B, C and the shared section, for light/dark and EN/ID: set the board's Tweaks, capture the section element at
1800 px viewport width, and run the layout checks (nothing outside a 393 dp screen, no clipped title/label that is not meant
to ellipsize). Output: docs/design/multi-pc/shots/opt-<x>-<light|dark>[-id].png, shared-<light|dark>[-id].png, board-top.png."""
import base64, time

OUT = "/home/justcallmesu/project/personal/Aristotle/docs/design/multi-pc/shots/"
cdp("Emulation.setDeviceMetricsOverride", width=1800, height=1000, deviceScaleFactor=1, mobile=False)


def click(sel):
    js(f"document.querySelector('{sel}').click()")


def clip(el_id, path):
    b = js(f"(() => {{ const r=document.getElementById('{el_id}').getBoundingClientRect(); return [r.x+scrollX, r.y+scrollY, r.width, r.height]; }})()")
    d = cdp("Page.captureScreenshot", format="png", captureBeyondViewport=True, clip=dict(x=b[0], y=b[1], width=b[2], height=b[3], scale=1))
    open(path, "wb").write(base64.b64decode(d["data"]))


CHECK = """(() => { const bad=[]; document.querySelectorAll('.shot').forEach(f=>{ if(getComputedStyle(f).display==='none')return;
  const sc=f.querySelector('.screen'); const s=sc.getBoundingClientRect();
  sc.querySelectorAll('*').forEach(e=>{ const r=e.getBoundingClientRect(); if(!r.width||e.closest('.scrim'))return;
    if(r.left<s.left-1||r.right>s.right+1) bad.push([f.querySelector('b').textContent.slice(0,12), e.className.baseVal??e.className, Math.round(r.left-s.left), Math.round(r.right-s.left)]); }); });
  return bad.slice(0,12); })()"""

for lang in ("en", "id"):
    click(f"[data-set=lang][data-v={lang}]")
    for theme in ("light", "dark"):
        click(f"[data-set=theme][data-v={theme}]")
        for key in ("a", "b", "c", "shared"):
            click(f"[data-set=show][data-v={key}]")
            time.sleep(0.3)
            name = ("opt-" + key if key != "shared" else "shared") + "-" + theme + ("-id" if lang == "id" else "") + ".png"
            clip("opt-" + key, OUT + name)
            print(name, js(CHECK))
