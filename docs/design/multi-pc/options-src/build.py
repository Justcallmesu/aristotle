"""Build docs/design/multi-pc/options.html from src.html: inlines base.css, icons.json (+ icons-abs.json) and fonts.css
(fonts and icons copied from docs/design/chat-errors/options-src, so the board is self-contained, no network).
Run: python3 docs/design/multi-pc/options-src/build.py"""
import json, pathlib

here = pathlib.Path(__file__).parent
out = here.parent / "options.html"
html = (here / "src.html").read_text()
for marker in ("/*@BASECSS@*/", "/*@ICONS@*/{}", "/*@ICONSABS@*/{}", "/*@FONTS@*/"):
    assert marker in html, marker
html = html.replace("/*@BASECSS@*/", (here / "base.css").read_text())
icons = json.loads((here / "icons.json").read_text())
abs_icons = json.loads((here / "icons-abs.json").read_text())
html = html.replace("/*@ICONS@*/{}", json.dumps(icons, separators=(",", ":")))
html = html.replace("/*@ICONSABS@*/{}", json.dumps(abs_icons, separators=(",", ":")))
html = html.replace("/*@FONTS@*/", "\n" + (here / "fonts.css").read_text() + "\n")
out.write_text(html)
print(len(icons) + len(abs_icons), "icons;", len(html) // 1024, "KB ->", out)
