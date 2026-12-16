# Shared helpers for the wave 2 board. exec()'d by wave2-build.py into one namespace.
import random

GROUPS = []


def ms(name, cls=""):
    return f'<span class="ms {cls}">{name}</span>'


STATUS = ('<div class="statusbar"><span>10:42</span><span class="si">'
          + ms("signal_wifi_4_bar", "s16") + ms("battery_5_bar", "s16") + '</span></div>')


def screen(body, cls="", fbar=""):
    return f'<div class="screen v3 {cls}">{STATUS}<div class="app">{body}{fbar}</div><div class="navbar"><i></i></div></div>'


def sq(icon, ghost=False, label=""):
    return f'<div class="sq{" ghost" if ghost else ""}" role="img" aria-label="{label or icon}">{ms(icon)}</div>'


def top(title, back=True, trail="", sub=""):
    t = f'{title}<small>{sub}</small>' if sub else title
    return f'<div class="w-top">{sq("arrow_back", label="Back") if back else ""}<div class="t{" two" if len(title) > 14 else ""}">{t}</div>{trail}</div>'


def hero(title, sub=""):
    return f'<div class="w-hero">{title}{f"<span class=su>{sub}</span>" if sub else ""}</div>'


def sc(*parts, fb=False, top_px=0, cls=""):
    return f'<div class="w-sc{" fb" if fb else ""} {cls}" data-top="{top_px}">{"".join(parts)}</div>'


def blk(*parts, cls=""):
    return f'<div class="w-blk {cls}">{"".join(parts)}</div>'


def rw(title, sub="", icon="", trail="", cls="", mono=False):
    i = f'<span class="ic">{ms(icon)}</span>' if icon else ""
    s = f'<div class="su">{sub}</div>' if sub else ""
    t = f'<div class="tr">{trail}</div>' if trail else ""
    return f'<div class="rw {cls}">{i}<div class="tx"><div class="ti{" m" if mono else ""}">{title}</div>{s}</div>{t}</div>'


CHEV = ms("chevron_right")


def sw(on):
    return f'<span class="swt{" on" if on else ""}" role="switch" aria-checked="{"true" if on else "false"}"></span>'


def rad(on):
    return f'<span class="rad{" on" if on else ""}"></span>'


def fld(label, value, ph=False, mono=False, focus=False, bad=False, trail=""):
    v = f'<div class="v{" m" if mono else ""}{" ph" if ph else ""}">{value}</div>'
    inner = f'<div class="g"><div class="l">{label}</div>{v}</div>{trail}'
    return f'<div class="fld row{" focus" if focus else ""}{" bad" if bad else ""}">{inner}</div>'


def help_(t, bad=False):
    return f'<div class="help{" bad" if bad else ""}">{t}</div>'


def btn(label, kind="filled", icon="", big=False, w=False, grow=False):
    c = {"filled": "filled", "tonal": "tonalw", "text": "text", "err": "text err", "line": "line"}[kind]
    ic = ms(icon) if icon else ""
    return f'<div class="btn {c}{" big" if big else ""}{" w" if w else ""}{" grow" if grow else ""}" role="button">{ic}{label}</div>'


def bt(t, cap=""):
    return f'<div class="bt">{t}</div>' + (f'<div class="cap">{cap}</div>' if cap else "")


def sp(n):
    return f'<div class="sp{n}"></div>'


def tag(t, k=""):
    return f'<span class="tag {k}">{t}</span>'


def fbar_stocks():
    it = lambda i, on=False: f'<div class="it">{ms(i)}</div>'
    return ('<div class="fbar w" role="toolbar">' + it("newspaper") + it("account_balance_wallet") + it("more_horiz")
            + f'<div class="it add" role="button">{ms("add")}</div></div>')


def fbar_chats():
    it = lambda i: f'<div class="it">{ms(i)}</div>'
    return ('<div class="fbar w" role="toolbar">' + it("schedule") + it("more_horiz")
            + f'<div class="it add" role="button">{ms("add")}</div></div>')


# ---------- stock helpers ----------
def spark(pts, cls="up", w=56, h=24):
    lo, hi = min(pts), max(pts)
    span = (hi - lo) or 1
    xs = [i * (w - 2) / (len(pts) - 1) + 1 for i in range(len(pts))]
    ys = [h - 2 - (p - lo) / span * (h - 4) for p in pts]
    d = " ".join(f"{x:.1f},{y:.1f}" for x, y in zip(xs, ys))
    col = {"up": "var(--gain)", "dn": "var(--loss)", "fl": "var(--flat)"}[cls]
    return f'<svg class="sp" viewBox="0 0 {w} {h}" aria-hidden="true"><polyline points="{d}" fill="none" stroke="{col}" stroke-width="1.6" stroke-linejoin="round" stroke-linecap="round"/></svg>'


def chg(text, cls):
    ic = {"up": "arrow_drop_up", "dn": "arrow_drop_down", "fl": "remove"}[cls]
    return f'<span class="chg {cls}">{ms(ic)}{text}</span>'


def wrow(code, name, price, change, cls, pts, label=""):
    lb = f'<div class="lb ell">{label}</div>' if label else ""
    return (f'<div class="wr"><div class="c"><div class="tk">{code}</div><div class="nm ell">{name}</div>{lb}</div>'
            f'{spark(pts, cls)}<div class="pr"><b>{price}</b>{chg(change, cls)}</div></div>')


def chart_svg(kind="candles", seed=7, w=328, h=190, n=44):
    rnd = random.Random(seed)
    price = 9800.0
    bars = []
    for _ in range(n):
        o = price
        c = o + rnd.uniform(-45, 48)
        hi = max(o, c) + rnd.uniform(5, 28)
        lo = min(o, c) - rnd.uniform(5, 28)
        v = rnd.uniform(.3, 1.0)
        bars.append((o, hi, lo, c, v))
        price = c
    lows = min(b[2] for b in bars)
    highs = max(b[1] for b in bars)
    ph = h - 40
    sy = lambda p: 6 + (highs - p) / (highs - lows) * (ph - 12)
    bw = w / n
    out = [f'<svg viewBox="0 0 {w} {h}" role="img" aria-label="chart">']
    prev = bars[0][0]
    out.append(f'<line x1="0" x2="{w}" y1="{sy(prev):.1f}" y2="{sy(prev):.1f}" stroke="var(--outline)" stroke-width="1" stroke-dasharray="3 4"/>')
    if kind == "candles":
        for i, (o, hi, lo, c, v) in enumerate(bars):
            x = i * bw + bw / 2
            col = "var(--gain)" if c >= o else "var(--loss)"
            out.append(f'<line x1="{x:.1f}" x2="{x:.1f}" y1="{sy(hi):.1f}" y2="{sy(lo):.1f}" stroke="{col}" stroke-width="1.2"/>')
            y1, y2 = sorted([sy(o), sy(c)])
            out.append(f'<rect x="{x - bw * .32:.1f}" y="{y1:.1f}" width="{bw * .64:.1f}" height="{max(y2 - y1, 1.5):.1f}" fill="{col}"/>')
    else:
        pts = " ".join(f"{i * bw + bw / 2:.1f},{sy(b[3]):.1f}" for i, b in enumerate(bars))
        out.append(f'<polyline points="{pts}" fill="none" stroke="var(--gain)" stroke-width="2" stroke-linejoin="round"/>')
    for i, (o, hi, lo, c, v) in enumerate(bars):
        x = i * bw + bw / 2
        out.append(f'<rect x="{x - bw * .32:.1f}" y="{h - v * 30:.1f}" width="{bw * .64:.1f}" height="{v * 30:.1f}" fill="var(--outline-variant)"/>')
    out.append('</svg>')
    return "".join(out)


def nws(src, title):
    return f'<div class="nws"><div class="s">{src}</div><div class="t">{title}</div></div>'


# ---------- registration ----------
def group(gid, title, intro):
    g = {"id": gid, "title": title, "intro": intro, "opts": []}
    GROUPS.append(g)
    return g


def opt(g, oid, head, bullets, rec=False, only=False, frames=None):
    o = {"id": f'{g["id"]}-{oid}', "head": head, "li": bullets, "rec": rec, "only": only, "frames": frames or []}
    g["opts"].append(o)
    return o


def fr(o, cap, html, slug):
    o["frames"].append((cap, html, slug))
