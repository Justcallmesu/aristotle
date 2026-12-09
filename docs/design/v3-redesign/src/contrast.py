"""WCAG contrast for the v3 pairings that design.md §1 does not list. Run: python3 docs/design/v3-redesign/src/contrast.py"""

L = dict(surface="#F5EEDF", lowest="#FFFBF3", low="#F0E7D5", c="#EBE1CD", high="#E5DAC4", highest="#DFD3BB",
         on="#2B2119", onv="#5C4B3C", primary="#3B2E23", onp="#F8F0E1", pc="#E7D7BC", onpc="#2B2119",
         sc="#EADCC6", onsc="#2B2119", tertiary="#2C6A5C", error="#B3261E", ec="#F7D9D2", onec="#5A110A", outline="#8A7763")
D = dict(surface="#17130F", lowest="#110E0B", low="#1F1A15", c="#231E19", high="#2D2721", highest="#38312A",
         on="#EDE3D1", onv="#CBBBA4", primary="#E8D6B8", onp="#2F241A", pc="#4B3D30", onpc="#F3E4CA",
         sc="#4A3C2E", onsc="#F0E0C8", tertiary="#8BD0BC", error="#FFB4A9", ec="#8C1D13", onec="#FFDAD4", outline="#96846F")


def lum(h):
    h = h.lstrip("#")
    out = []
    for i in (0, 2, 4):
        c = int(h[i:i + 2], 16) / 255
        out.append(c / 12.92 if c <= 0.03928 else ((c + 0.055) / 1.055) ** 2.4)
    return 0.2126 * out[0] + 0.7152 * out[1] + 0.0722 * out[2]


def ratio(a, b):
    la, lb = sorted((lum(a), lum(b)), reverse=True)
    return (la + 0.05) / (lb + 0.05)


# (label, fg role, bg role light, bg role dark): "raised" block = lowest (light) / high (dark)
PAIRS = [
    ("onSurface / raised block", "on", "lowest", "high"),
    ("onSurfaceVariant / raised block", "onv", "lowest", "high"),
    ("tertiary / raised block", "tertiary", "lowest", "high"),
    ("error / raised block", "error", "lowest", "high"),
    ("primary (button) / raised block, non-text", "primary", "lowest", "high"),
    ("onPrimary / primary (button)", "onp", "primary", "primary"),
    ("onSurfaceVariant / surfaceContainer", "onv", "c", "c"),
    ("tertiary / surfaceContainer", "tertiary", "c", "c"),
    ("error / surfaceContainer", "error", "c", "c"),
    ("onSurfaceVariant / surfaceContainerHigh", "onv", "high", "high"),
    ("tertiary / surfaceContainerHigh", "tertiary", "high", "high"),
    ("error / surfaceContainerHigh", "error", "high", "high"),
    ("onSurfaceVariant / surfaceContainerHighest", "onv", "highest", "highest"),
    ("onSurface / surfaceContainerHighest", "on", "highest", "highest"),
    ("tertiary / primaryContainer", "tertiary", "pc", "pc"),
    ("onPrimaryContainer / primaryContainer", "onpc", "pc", "pc"),
    ("onSurfaceVariant / primaryContainer", "onv", "pc", "pc"),
    ("error / primaryContainer", "error", "pc", "pc"),
    ("onSecondaryContainer / secondaryContainer", "onsc", "sc", "sc"),
    ("onSurfaceVariant / surface", "onv", "surface", "surface"),
    ("tertiary / surface", "tertiary", "surface", "surface"),
    ("raised block / surface, non-text edge", "lowest", "surface", None),
    ("surfaceContainerHigh / surface, non-text edge", "high", "surface", "surface"),
    ("surfaceContainerHighest bar / surface, non-text edge", "highest", "surface", "surface"),
    ("primary active square / surfaceContainerHighest bar", "primary", "highest", "highest"),
    ("onSurfaceVariant icon / surfaceContainerHighest bar", "onv", "highest", "highest"),
    ("onErrorContainer / errorContainer", "onec", "ec", "ec"),
]

if __name__ == "__main__":
    for label, fg, bl, bd in PAIRS:
        light = ratio(L[fg], L[bl])
        dark = ratio(D[fg] if fg in D else D["high"], D[bd if bd else "high"]) if bd or fg in D else float("nan")
        if fg == "lowest" and bd is None:
            dark = ratio(D["high"], D["surface"])
        print(f"{label:58s} {light:5.1f}  {dark:5.1f}")
