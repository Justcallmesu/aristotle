"""Screenshot every phone on the board into docs/design/v3-redesign/shots/ (393 x 873 dp at device scale 2).
Runs inside the Hermes browser tool (browser_exec), which provides js() and cdp(); serve the folder first:
  python3 -m http.server 8731 --bind 127.0.0.1 --directory docs/design/v3-redesign
then exec this file's text with SHOTS_DIR set. Every tweak stays at its default (the recommendation) unless QUERY says otherwise."""
# pyright: reportUndefinedVariable=false
import base64, json, os, time

SHOTS_DIR = globals().get("SHOTS_DIR", "docs/design/v3-redesign/shots")
QUERY = globals().get("QUERY", "")
SUFFIX = globals().get("SUFFIX", "")
ONLY = globals().get("ONLY", None)  # list of data-shot ids, or None for all

cdp("Page.navigate", url="http://127.0.0.1:8731/mockups.html?bar=hidden" + QUERY)
time.sleep(4)
# Spinners are frozen for the shots: a page full of running animations makes captures time out.
js('document.head.insertAdjacentHTML("beforeend","<style>*{animation-play-state:paused!important}</style>")')
cdp("Emulation.setDeviceMetricsOverride", width=1800, height=1100, deviceScaleFactor=2, mobile=False)
time.sleep(1)
ids = json.loads(js('JSON.stringify([...document.querySelectorAll("figure.shot")].map(f=>f.dataset.shot))'))
os.makedirs(SHOTS_DIR, exist_ok=True)
saved = []
for sid in ids:
    if ONLY and sid not in ONLY:
        continue
    rect = json.loads(js(f'(() => {{ const s=document.querySelector(\'figure[data-shot="{sid}"] .screen\'); '
                         f's.scrollIntoView({{block:"center"}}); const r=s.getBoundingClientRect(); '
                         f'return JSON.stringify({{x:r.left+scrollX,y:r.top+scrollY,w:r.width,h:r.height}}); }})()'))
    time.sleep(0.4)
    shot = None
    for attempt in range(4):   # the daemon answers within 5 s; a large page sometimes needs a second try
        try:
            shot = cdp("Page.captureScreenshot", format="png",
                       clip=dict(x=rect["x"], y=rect["y"], width=rect["w"], height=rect["h"], scale=1))
            break
        except Exception:
            time.sleep(1.5)
    if shot is None:
        print("failed", sid)
        continue
    path = os.path.join(SHOTS_DIR, f"{sid}{SUFFIX}.png")
    with open(path, "wb") as fh:
        fh.write(base64.b64decode(shot["data"]))
    saved.append(path)
cdp("Emulation.clearDeviceMetricsOverride")
print(len(saved), "shots")
