# Group 1: Settings. Strings are from strings.xml; sample values (PC names, addresses) are realistic, not live.
FP = ["3F9A", "C07B", "91DE", "4A12", "B6F0", "7D3C", "E58A", "0B94", "A2C7", "6E1F", "D84B", "35A9", "F170", "8C26", "59BD", "1E4F"]
PAL = '<span class="mono">'


def cat(title, summary, icon):
    return rw(title, summary, icon, CHEV, "cat")


def settings_list():
    return screen(
        top("") + hero("Settings") + sc(
            blk(cat("Connection &amp; PCs", "Connected · Wi-Fi", "devices"), cat("Notifications", "Some off", "notifications"), cls="p8"),
            blk(cat("Appearance", "Same as the phone", "palette"), cat("Language", "English", "language"), cls="p8"),
            blk(cat("Stocks", "Broker fees · broker app · screener", "show_chart"), cls="p8"),
            blk(cat("Security", "App lock on · 5 minutes", "verified_user"), cat("About", "Aristotle 2.5.0", "info"), cls="p8"),
        ))


def long_section(title, *rows):
    return blk(f'<div class="bt" style="padding:0 12px 6px">{title}</div>', *rows, cls="p8")


def settings_long():
    pcs = long_section(
        "Connection &amp; PCs",
        rw("little-boy", "connected · via Wi-Fi", "", tag("Active"), cls="cat"),
        rw("cachyos-asus-1", "last used 2 days ago", "", ms("expand_more"), cls="cat"),
        rw("Add a PC", "Up to 8 PCs", "add"),
        rw("Saved addresses", "192.168.1.5 · 100.101.102.103", "", CHEV),
        rw("Connection history", "Connections, switches and searches on this phone, for 7 days", "", CHEV),
        rw("Keep connected in background", "While Aristotle is closed, a silent notification keeps the link to your PC.", "", sw(True)),
    )
    notif = long_section(
        "Notifications",
        rw("Turn finished", "On · change in Android settings"),
        rw("Hermes needs you", "On · change in Android settings"),
        rw("Show the battery guide again", "Settings that keep Android from stopping Aristotle in the background.", "", CHEV),
    )
    look = long_section(
        "Appearance",
        rw("Theme", "Same as the phone", "", CHEV),
        rw("Text size", "Default", "", CHEV),
        rw("App language", "English", "", CHEV),
    )
    stocks = long_section("Stocks", rw("Broker fees", "Buy 0,15 · Sell 0,25", "", CHEV), rw("Broker app", "Installed on this phone.", "", CHEV),
                          rw("Alerts on your PC", "Stop and target levels, setups and news.", "", sw(True)))
    sec = long_section("Security", rw("App lock", "Aristotle asks for your fingerprint or screen lock when you open it.", "", sw(True)),
                       rw("Lock after", "5 minutes", "", CHEV), rw("Show Terminal on this phone", "Off hides the Terminal entry here.", "", sw(True)))
    about = long_section("About", rw("Version", "Aristotle 2.5.0 (20500)"), rw("What's new", "Changes in this version and earlier", "", CHEV),
                         rw("Open-source licences", "Libraries and fonts inside Aristotle, with their licences", "", CHEV),
                         rw("Source", "A personal project by Justcallmesu."))
    return pcs, notif, look, stocks, sec, about


def long_page(top_px):
    pcs, notif, look, stocks, sec, about = settings_long()
    return screen(top("Settings") + sc(pcs, notif, look, stocks, sec, about, top_px=top_px))


def pc_block():
    exp = (rw("little-boy", "connected · via Wi-Fi", "", tag("Active") + ms("expand_less"), cls="cat")
           + '<div class="brow" style="padding:0 4px 8px 12px">' + btn("Rename", "text") + btn("Pair again", "text") + btn("Unpair", "err") + '</div>')
    return blk(f'<div class="bt" style="padding:4px 12px 6px">PCs</div>', exp,
               rw("cachyos-asus-1", "last used 2 days ago", "", ms("expand_more"), cls="cat"),
               rw("Add a PC", "Up to 8 PCs", "add"), cls="p8")


def connection(top_px):
    fp = blk(bt("Certificate fingerprint", "The PC's key as you confirmed it when pairing. Every address must show this one."), sp(14),
             '<div class="fp">' + "".join(f"<span>{g}</span>" for g in FP) + '</div>')
    scope = '<div class="cap" style="padding:2px 20px 6px">Fingerprint, saved addresses and history below belong to little-boy.</div>'
    addr = blk(f'<div class="bt" style="padding:4px 12px 4px">Saved addresses</div>',
               rw("192.168.1.5", "Wi-Fi (LAN) · from pairing · worked just now · worked last · in use now", "", ms("delete"), mono=True),
               rw("192.168.1.23", "Wi-Fi (LAN) · typed · worked 3 days ago", "", ms("delete"), mono=True),
               rw("100.101.102.103", "Tailscale · from the PC's list · worked 2 days ago · worked last", "", ms("delete"), mono=True), cls="p8")
    find = blk(btn("Find PC on this Wi-Fi", "tonal", "wifi_find", w=True), sp(10),
               '<div class="su14" style="padding:0 4px">Look for this PC on the Wi-Fi you are on now. Only the PC with the fingerprint above is accepted.</div>')
    last = blk(rw("Connection history", "Connections, switches and searches on this phone, for 7 days", "", CHEV),
               rw("Keep connected in background", "While Aristotle is closed, a silent notification keeps the link to your PC so you hear when a turn finishes or Hermes needs you. Stop it from that notification.", "", sw(True)), cls="p8")
    return screen(top("Connection &amp; PCs") + sc(pc_block(), scope, fp, addr, find, last, top_px=top_px))


def notifications():
    banner = blk(f'<div class="rt"><div class="g"><div class="bt" style="font-size:20px">Notifications are off</div>'
                 '<div class="su14" style="margin-top:4px">Aristotle can\'t tell you when a turn finishes or Hermes needs you.</div></div></div>', sp(14),
                 btn("Open settings", "tonal"), cls="inset")
    chans = blk(rw("Connection to your PC", "On · change in Android settings"), rw("Turn finished", "On · change in Android settings"),
                rw("Hermes needs you", "On · change in Android settings"), rw("Stock alerts", "Off · change in Android settings", cls="dim"),
                rw("App updates", "On · change in Android settings"), cls="p8")
    guide = blk(rw("Show the battery guide again", "Settings that keep Android from stopping Aristotle in the background.", "battery_alert", CHEV), cls="p8")
    return screen(top("Notifications") + sc(chans, guide))


def appearance():
    return screen(top("Appearance") + sc(
        blk(rw("Theme", "Same as the phone", "palette", CHEV), rw("Text size", "Default", "format_size", CHEV), cls="p8"),
        '<div class="cap" style="padding:2px 20px">Text size: Aristotle\'s text only. The phone\'s own font size still applies on top.</div>'))


def language():
    return screen(top("Language") + sc(
        blk(rw("App language", "English", "language", CHEV), cls="p8"),
        '<div class="cap" style="padding:2px 20px">Aristotle\'s own words only. Hermes\' replies and your messages are never translated.</div>'))


def security():
    return screen(top("Security") + sc(
        blk(rw("App lock", "Aristotle asks for your fingerprint or screen lock when you open it, and before the terminal, Always allow and sudo or secret answers.", "", sw(True)), cls="p8"),
        blk(rw("Lock after", "How long Aristotle can be in the background before it asks again.", "", '<span style="color:var(--on-surface)">5 minutes</span>' + ms("expand_more")), cls="p8"),
        blk(rw("Show Terminal on this phone", "Off hides the Terminal entry here. Whether a terminal can open at all is set on the PC.", "", sw(True)), cls="p8")))


def stocks_settings():
    fees = blk(bt("Broker fees", "P/L after fees uses these. Kept on your PC."), sp(14),
               fld("Buy fee", "0,15 %", trail=''), help_("0 to 1"), sp(6),
               fld("Sell fee (incl. tax)", "0,25 %"), help_("0 to 1"), sp(10),
               '<div class="brow">' + btn("Use 0,15 / 0,25", "text") + '<div style="flex:1"></div>' + btn("Save", "filled", big=True) + '</div>')
    app = blk(rw("Broker app: Stockbit", "Installed on this phone.", "", btn("Open", "tonal")), cls="p8")
    alerts = blk(rw("Alerts on your PC", "Stop and target levels, setups and news on your watchlist and holdings, and up to 3 automatic analyses a day.", "", sw(True)),
                 '<div class="su14" style="padding:0 12px 10px">Automatic analyses today: 1 of 3</div>'
                 '<div class="cap" style="padding:0 12px 8px">With Keep connected off, alerts arrive only while the app is open.</div>', cls="p8")
    scr = blk(rw("Screener", "Setups, liquidity floor, scan interval and the stock list", "", CHEV), cls="p8")
    return screen(top("Stocks") + sc(fees, app, alerts, scr))


def about():
    upd = blk(rw("Up to date · 2.5.0", "Your PC is asked on connect and every 6 hours", "system_update", btn("Check now", "text")), cls="p8")
    top_b = blk(f'<div class="bt">Aristotle</div><div class="su14" style="margin-top:2px">Your Hermes Agent sessions on your PC, from this phone.</div>')
    ver = blk(rw("Version", "Aristotle 2.5.0 (20500)"), rw("PC server", "PC server 2.5.0 · protocol 2"), cls="p8")
    links = blk(rw("What's new", "Changes in this version and earlier", "", CHEV),
                rw("Send debug log", "Shares this phone's app log as a file. It holds app events, connection states and error types; never messages, prompts, replies, tokens, passwords or pairing codes. Nothing is uploaded on its own.", "", CHEV),
                rw("Open-source licences", "Libraries and fonts inside Aristotle, with their licences", "", CHEV),
                rw("Source", "A personal project by Justcallmesu. github.com/Justcallmesu/aristotle (private)"), cls="p8")
    return screen(top("About") + sc(top_b, upd, ver, links))


def battery():
    steps = []
    for n, t, b, a in [(1, "Battery optimisation: off", "Aristotle checks this one itself.", btn("Open settings", "tonal")),
                       (2, "Battery saver: No restrictions", "A HyperOS setting. Aristotle can't read it, so tick it when done.", btn("Open settings", "tonal") + btn("I've done this", "text")),
                       (3, "Autostart: on", "Also a HyperOS setting.", btn("Open settings", "tonal") + btn("I've done this", "text"))]:
        steps.append(f'<div class="w-blk inset" style="padding:16px"><div class="lab">Step {n}</div><div class="rt"><div class="g" style="font:400 16px/24px var(--f-ui);margin-top:2px;font-weight:600">{t}</div></div>'
                     f'<div class="su14" style="margin-top:2px">{b}</div>{sp(10)}<div class="brow">{a}</div></div>')
    return screen(top("Keep Aristotle running") + sc(
        '<div class="su14" style="padding:0 20px 8px">HyperOS stops apps in the background. Without these three settings you can miss approvals and “turn finished” alerts.</div>',
        blk(*steps_join(steps), cls="p8"), '<div style="padding:8px 4px 0">' + btn("Done", "filled", big=True, w=True) + '</div>'))


def steps_join(steps):
    out = []
    for s in steps:
        out += [s, sp(6)]
    return out[:-1]


def history():
    def row(tm, text):
        return f'<div class="rw" style="min-height:48px;gap:12px"><div class="cap num" style="width:44px;flex:none;font-size:13px;line-height:20px">{tm}</div><div class="tx"><div class="ti" style="font-size:15px;line-height:22px">{text}</div></div></div>'
    day = lambda d: f'<div class="lab" style="padding:12px 12px 4px">{d}</div>'
    return screen(top("Connection history", trail=btn("Clear history", "text")) + sc(
        blk(day("Today · 16 Dec"), row("10:31", "Switched from 100.101.102.103 to 192.168.1.5"), row("10:30", "Found on Wi-Fi at 192.168.1.5"),
            row("10:12", "Offline: Tailscale may be off"), row("09:58", "Find PC: not found on this Wi-Fi"),
            day("Yesterday · 15 Dec"), row("21:07", "Address saved: 192.168.1.23 (Wi-Fi (LAN))"), row("18:44", "Offline: connection lost"),
            row("18:40", "100.101.102.103 keeps dropping: tried after Tailscale for now"), cls="p8")))


def licences():
    def row(n, v, l):
        return rw(n, f'{v} · Licence: {l}', "", "", mono=False)
    return screen(top("Open-source licences") + sc(
        blk(row("Atkinson Hyperlegible Next (font)", "2.001", "SIL Open Font License 1.1"),
            row("Atkinson Hyperlegible Mono (font)", "2.001", "SIL Open Font License 1.1"),
            row("androidx.activity:activity-compose", "1.13.0", "Apache License 2.0"),
            row("com.github.termux.termux-app:terminal-view", "v0.118.3", "Apache License 2.0"),
            row("com.google.android.gms:play-services-code-scanner", "16.1.0", "ML Kit Terms of Service"), cls="p8")))


def whats_new():
    return screen(top("What's new") + sc(blk('<div class="md"><h5>2.5.0 · 14 Dec 2026</h5><ul>'
                                            '<li>A new look for Home and Chat: fewer boxes and lines, larger titles, and a few large blocks instead of many small cards. Colours and fonts stay the same.</li>'
                                            '<li>Home shows your PC first, then the chats running now, then your history.</li>'
                                            '<li>A command waiting for your approval now appears as a block above the message field instead of a sheet.</li></ul>'
                                            '<h5>2.4.0 · 7 Dec 2026</h5><ul><li>You can pair several PCs with one phone.</li></ul></div>')))


g = group("settings", "1 · Settings and sub pages",
          "Settings has 7 categories (Connection &amp; PCs, Notifications, Appearance, Language, Security, Stocks, About) and 4 deeper pages "
          "(Battery guide, Connection history, Open-source licences, What's new). Rows lose their dividers and icons-in-circles; each group is one block "
          "with 6 dp between blocks; page titles are Literata 400. One real layout choice: the list as today (A), or one long page (B).")
oa = opt(g, "a", "A — Grouped list + sub pages", [
    "Same structure as v2 (<code>SettingsList</code>, <code>settingsBlocks</code>): 4 blocks of category rows, each opens its sub page. Back returns to the list.",
    "Each block is one 28 dp raised block, rows 64 dp, no dividers; the list title is the 36 sp display title.",
    "Cost: lowest; the sub pages below are the same under B."], rec=True)
fr(oa, "Settings list", settings_list(), "settings-list")
ob = opt(g, "b", "B — One long page", [
    "All categories as one scrolling page, each with a Literata 22 sp block title. Sub pages (Battery guide, History, Licences, What's new) still open as pages.",
    "Fewer taps to reach a switch; but the Connection section (PCs, fingerprint, addresses) is long and pushes the rest far down; no summaries.",
    "Cost: rewrites <code>SettingsScreen</code> navigation and the one-line summaries (Q72) go away."])
fr(ob, "Long page · top", long_page(0), "settings-long-top")
fr(ob, "Long page · scrolled", long_page(900), "settings-long-scrolled")
o1 = opt(g, "sub", "Sub pages (same in A and B)", [
    "Page title in Literata 28 (the <code>pcName</code> slot) next to the square back button. Switches and values sit in the row; nothing else is added.",
    "Connection &amp; PCs: PCs block (the active PC expanded with Rename, Pair again, Unpair), fingerprint, saved addresses, Find PC, history, keep connected."], only=True)
fr(o1, "Connection &amp; PCs · top", connection(0), "conn-top")
fr(o1, "Connection &amp; PCs · lower", connection(1000), "conn-lower")
fr(o1, "Notifications", notifications(), "notifications")
fr(o1, "Appearance", appearance(), "appearance")
fr(o1, "Language", language(), "language")
fr(o1, "Security", security(), "security")
fr(o1, "Stocks", stocks_settings(), "stocks-settings")
fr(o1, "About", about(), "about")
fr(o1, "Battery guide", battery(), "battery")
fr(o1, "Connection history", history(), "history")
fr(o1, "Open-source licences", licences(), "licences")
fr(o1, "What's new", whats_new(), "whatsnew")
