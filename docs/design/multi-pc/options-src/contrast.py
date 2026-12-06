"""WCAG contrast for the pairs used on the MP6-D board (design.md §1 hex values). Run: python3 contrast.py"""
L = dict(surface="F5EEDF", low="F0E7D5", c="EBE1CD", high="E5DAC4", highest="DFD3BB", on="2B2119", onv="5C4B3C", outline="8A7763",
         primary="3B2E23", sec="EADCC6", onsec="2B2119", err="B3261E", tert="2C6A5C", errc="F7D9D2", onerrc="5A110A", prim_c="E7D7BC", on_prim_c="2B2119")
D = dict(surface="17130F", low="1F1A15", c="231E19", high="2D2721", highest="38312A", on="EDE3D1", onv="CBBBA4", outline="96846F",
         primary="E8D6B8", sec="4A3C2E", onsec="F0E0C8", err="FFB4A9", tert="8BD0BC", errc="8C1D13", onerrc="FFDAD4", prim_c="4B3D30", on_prim_c="F3E4CA")


def lum(h):
    r, g, b = [int(h[i:i + 2], 16) / 255 for i in (0, 2, 4)]
    f = lambda c: c / 12.92 if c <= 0.03928 else ((c + 0.055) / 1.055) ** 2.4
    return 0.2126 * f(r) + 0.7152 * f(g) + 0.0722 * f(b)


def cr(a, b):
    x, y = sorted((lum(a), lum(b)), reverse=True)
    return (x + 0.05) / (y + 0.05)


PAIRS = [
    ("onSurface / surface (PC name, head, sheet title)", "on", "surface"),
    ("onSurfaceVariant / surface (status text, sheet lines)", "onv", "surface"),
    ("onSurfaceVariant / surfaceContainerLow (sheet, settings rows)", "onv", "low"),
    ("onSurface / surfaceContainerHighest (selected sheet row, command block)", "on", "highest"),
    ("onSurfaceVariant / surfaceContainerHighest (notice sub-line)", "onv", "highest"),
    ("primary / surfaceContainerHighest (banner 'Pair again', notice 'Retry now')", "primary", "highest"),
    ("primary / surfaceContainerLow (Rename, Pair again in settings row)", "primary", "low"),
    ("error / surfaceContainerLow (Unpair in settings row)", "err", "low"),
    ("error / surfaceContainerHigh (Unpair in the confirm dialog)", "err", "high"),
    ("onSurfaceVariant / surfaceContainerHigh (dialog body)", "onv", "high"),
    ("primary / surfaceContainerHigh (dialog Cancel)", "primary", "high"),
    ("onSecondaryContainer / secondaryContainer (Active tag)", "onsec", "sec"),
    ("onSurfaceVariant / surfaceContainer (bottom bar icons)", "onv", "c"),
    ("onSurface / surfaceContainer (option C button label)", "on", "c"),
    ("outline / surface (chip border, non-text)", "outline", "surface"),
    ("outline / surfaceContainer (option C button border, non-text)", "outline", "c"),
    ("secondaryContainer / surfaceContainer (option C as a TONAL button, rejected)", "sec", "c"),
    ("tertiary / surface (connecting spinner and bar, non-text)", "tert", "surface"),
    ("onErrorContainer / errorContainer (link strip tile)", "onerrc", "errc"),
]
print("| Pair | Light | Dark |\n|---|---|---|")
for name, a, b in PAIRS:
    print(f"| {name} | {cr(L[a], L[b]):.1f} | {cr(D[a], D[b]):.1f} |")
