import html
import os

HERE = os.path.dirname(os.path.abspath(__file__))
NS = {}
for f in ["wave2-lib.py", "wave2-settings.py", "wave2-sheets.py", "wave2-stocks.py", "wave2-pair.py"]:
    exec(compile(open(os.path.join(HERE, f), encoding="utf-8").read(), f, "exec"), NS)

css = open(os.path.join(HERE, "src/board.css"), encoding="utf-8").read() + "\n" + open(os.path.join(HERE, "wave2-style.css"), encoding="utf-8").read()

parts = []
toc = []
nframes = 0
for g in NS["GROUPS"]:
    toc.append(f'<a href="#{g["id"]}">{g["title"]}</a>')
    parts.append(f'<section class="group" id="{g["id"]}"><h2>{g["title"]}</h2><p>{g["intro"]}</p>')
    for o in g["opts"]:
        rec = '<span class="rec">Recommended</span>' if o["rec"] else ""
        only = '<span class="only">One design</span>' if o["only"] else ""
        lis = "".join(f"<li>{x}</li>" for x in o["li"])
        parts.append(f'<div class="opt" id="{o["id"]}"><h3>{o["head"]}{rec}{only}</h3><ul>{lis}</ul><div class="row">')
        for cap, scr, slug in o["frames"]:
            for mode in ("light", "dark"):
                nframes += 1
                parts.append(f'<figure class="shot" data-mode="{mode}" id="{slug}-{mode}"><figcaption><b>{cap}</b> · {mode}</figcaption>'
                             f'<div class="phone" data-mode="{mode}">{scr}</div></figure>')
        parts.append("</div></div>")
    parts.append("</section>")

page = f'''<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>Aristotle — redesign v3, wave 2 board (W2D)</title>
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link href="https://fonts.googleapis.com/css2?family=Atkinson+Hyperlegible+Mono:wght@400;500;600&family=Atkinson+Hyperlegible+Next:wght@400;500;600&family=Literata:opsz,wght@7..72,400;7..72,500;7..72,600&display=swap" rel="stylesheet">
<link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:opsz,wght,FILL,GRAD@24,400,0..1,0&display=block" rel="stylesheet">
<style>
{css}
</style>
</head>
<body data-corners="soft" data-radius="28" data-theme="both">
<div class="tweaks" role="toolbar" aria-label="Tweaks">
  <b>Tweaks</b>
  <div class="seg"><span>Theme</span><div class="opts" data-tweak="theme">
    <button data-v="both">Light + dark</button><button data-v="light">Light</button><button data-v="dark">Dark</button></div></div>
  <button class="hidebtn" id="hideBar">Hide tweaks</button>
</div>
<section class="intro">
  <h1>Aristotle v3 — wave 2 board</h1>
  <p>Wave 2 (Q169): Settings and its sub pages, sheets and dialogs, Stocks, Pair, error pages and Cron, in the approved v3 language: palette A and the three fonts unchanged,
  28 dp blocks, 6 dp gaps, no dividers, a floating bar, one filled 48 dp button per page. It is a look change; content and functions are the app's. Strings come from <code>strings.xml</code> (EN);
  names, addresses and prices are sample values. Stock values use the <code>StockColors</code> palette and always carry an arrow and a sign.</p>
  <p>Frame size: every phone is 360 × 800 dp as the W2D brief says. The approved Home/Chat board used 393 × 873 dp; widths differ, so compare layouts, not pixel positions.
  Real choices are shown as A/B, recommended first; everything else is one design. Notes, the screen-to-source table and the open questions: <code>docs/design/v3-redesign/wave2-notes.md</code>.</p>
  <div class="toc">{"".join(toc)}</div>
</section>
<main id="board">
{"".join(parts)}
</main>
<script>
const body=document.body;
function setTheme(v){{body.dataset.theme=v;document.querySelectorAll('[data-tweak=theme] button').forEach(b=>b.setAttribute('aria-pressed',b.dataset.v===v));}}
document.querySelectorAll('[data-tweak=theme] button').forEach(b=>b.addEventListener('click',()=>setTheme(b.dataset.v)));
const q=new URLSearchParams(location.search).get('theme');setTheme(q||'both');
const only=new URLSearchParams(location.search).get('only');
if(only)document.querySelectorAll('.opt').forEach(o=>{{if(!o.id.startsWith(only))o.remove();}});
document.getElementById('hideBar').addEventListener('click',()=>body.dataset.bar='hidden');
function settle(){{document.querySelectorAll('.w-sc[data-top]').forEach(e=>{{const t=+e.dataset.top;if(t)e.scrollTop=t;}});}}
document.fonts.ready.then(settle);window.addEventListener('load',settle);
</script>
</body>
</html>
'''
out = os.path.join(HERE, "wave2-mockups.html")
open(out, "w", encoding="utf-8").write(page)
print("frames", nframes, "bytes", len(page))
