"""One-off: copy the absolute-coordinate vector drawables the board needs from android/app/src/main/res/drawable into
icons-abs.json (read only on the app side). Run: python3 docs/design/multi-pc/options-src/extract_icons.py"""
import json, pathlib, re

here = pathlib.Path(__file__).parent
res = here.parents[3] / "android/app/src/main/res/drawable"
names = ["devices", "error", "swap_horiz", "vpn_lock", "qr_code_scanner", "notifications", "content_copy", "terminal", "check_circle"]
out = {}
for n in names:
    xml = (res / f"ic_{n}.xml").read_text()
    m = re.search(r'pathData="([^"]+)"', xml)
    out[n] = m.group(1)
(here / "icons-abs.json").write_text(json.dumps(out, separators=(",", ":")))
print(len(out), "icons ->", here / "icons-abs.json")
