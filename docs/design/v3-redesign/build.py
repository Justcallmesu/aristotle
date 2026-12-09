"""Build docs/design/v3-redesign/mockups.html from src/: inlines board.css and data.js + screens.js + board.js into
index.html, so the board is one file (only Google Fonts and Material Symbols load from the network, as v2 did).
Run: python3 docs/design/v3-redesign/build.py"""
import pathlib

here = pathlib.Path(__file__).parent
src = here / "src"
html = (src / "index.html").read_text()
for marker in ("/*@CSS@*/", "/*@JS@*/"):
    assert marker in html, marker
html = html.replace("/*@CSS@*/", (src / "board.css").read_text())
js = "\n".join((src / name).read_text() for name in ("data.js", "screens.js", "board.js"))
html = html.replace("/*@JS@*/", js)
out = here / "mockups.html"
out.write_text(html)
print(len(html) // 1024, "KB ->", out)
