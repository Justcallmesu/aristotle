# Group 2: sheets and dialogs. Backdrop is a stand-in (dimmed blocks), not a real page.
def backdrop(title="Home"):
    return ('<div class="fake"><div class="t">' + title + '</div><div class="b"></div><div class="b s"></div><div class="b"></div></div>')


def sheet(kind, title, body, foot="", sub="", cap=""):
    grab = '<div class="grab"></div>' if kind == "fw" else ""
    sh = f'<div class="sh"><div class="bt">{title}</div>' + (f'<div class="su14" style="margin-top:2px">{sub}</div>' if sub else "") + '</div>' if title else ""
    f = f'<div class="foot">{foot}</div>' if foot else ""
    kc = {"fl": "flt", "fw": "fwd"}[kind]
    return f'<div class="scrim"></div><div class="sheet {kc}" role="dialog">{grab}{sh}<div class="sc2">{body}</div>{f}</div>'


def sh_screen(kind, title, body, foot="", sub="", back="Home"):
    return screen(backdrop(back) + sheet(kind, title, body, foot, sub))


def choice(kind):
    rows = "".join(rw(t, "", "", rad(i == 0), cls="sel" if i == 0 else "") for i, t in enumerate(["Same as the phone", "Light", "Dark"]))
    return sh_screen(kind, "Theme", rows, back="Appearance")


def switch_pc(kind):
    rows = (rw("little-boy", "connected · via Wi-Fi", "computer", tag("Active"), cls="sel")
            + rw("cachyos-asus-1", "last used 2 days ago", "computer") + rw("Add a PC", "Up to 8 PCs", "add"))
    return sh_screen(kind, "Switch PC", rows)


def model_sheet(kind):
    def grp(t, n):
        return f'<div class="lab" style="padding:12px 12px 2px">{t} · {n}</div>'
    rows = (f'<div class="fld" style="margin:4px 0 4px">{fld("Search 42 models", "", ph=True, trail=ms("search")).replace("fld row", "x")}</div>'
            if False else "")
    rows = (fld("", "Search 42 models", ph=True, trail=ms("search")) + grp("Anthropic", 4)
            + rw("claude-opus-4-7", "Now", "", rad(True), cls="sel", mono=True)
            + rw("claude-sonnet-4-6", "", "", rad(False), mono=True) + rw("claude-haiku-4-5", "", "", rad(False), mono=True)
            + grp("OpenAI Codex", 3) + rw("gpt-5.2-codex", "Needs a paid plan", "", rad(False), cls="dim", mono=True))
    foot = ('<div class="lab" style="padding:0 4px">Reasoning effort</div><div class="seg3"><div class="o">Low</div><div class="o on">Medium</div><div class="o">High</div></div>'
            '<div class="cap" style="padding:0 4px">Hermes is working: a change applies from your next message.</div>')
    return screen(backdrop("Chat") + sheet(kind, "Model", rows, foot, sub="Now: claude-opus-4-7"))


def view_sheet(kind):
    grp = '<div class="lab" style="padding:4px 4px 6px">Group by</div><div class="seg3"><div class="o on">Date</div><div class="o">Project</div><div class="o">Status</div></div>'
    srt = ('<div class="lab" style="padding:14px 4px 6px">Sort by</div><div class="chips">'
           '<span class="chip on">Updated</span><span class="chip">Created</span><span class="chip">Status</span><span class="chip">Tokens</span><span class="chip">Cost</span></div>')
    note = '<div class="cap" style="padding:12px 4px 0">Kept on this phone for this profile.</div>'
    return screen(backdrop("Chats") + sheet(kind, "Group and sort", grp + srt + note))


def profile_sheet(kind):
    rows = (rw("pm", "Hermes profile", "", rad(True), cls="sel") + rw("default", "", "", rad(False)) + rw("aristotle-stocks", "", "", rad(False)))
    return sh_screen(kind, "Hermes profile", rows, sub="Each profile has its own sessions, memory and skills.", back="Chats")


def actions_sheet(kind):
    rows = (rw("Pin on this phone", "Only this phone shows the pin. The Desktop keeps its own.", "keep") + rw("Rename", "", "edit"))
    return sh_screen(kind, "Session actions", rows, sub="Add stock to the watchlist from Telegram digest", back="Chats")


def search_sheet(kind):
    rows = (fld("", "Code or name", ph=True, trail=ms("search"), focus=True)
            + rw("BBNI", "Bank Negara Indonesia (Persero) Tbk.", "", btn("Add BBNI", "tonal"))
            + rw("BBTN", "Bank Tabungan Negara (Persero) Tbk.", "", btn("Add BBTN", "tonal"))
            + rw("BBCA", "Bank Central Asia Tbk.", "", tag("On watchlist")) + rw("BBRI", "Bank Rakyat Indonesia (Persero) Tbk.", "", tag("Held")))
    return sh_screen(kind, "Add a stock", rows, sub="Search by code or name. Your PC searches its list of IDX codes first, then Yahoo.", back="Stocks")


def watch_sheet(kind):
    rows = rw("Move up", "", "arrow_upward") + rw("Move down", "", "arrow_downward") + rw("Remove from watchlist", "", "delete")
    return sh_screen(kind, "BBRI", rows, sub="Bank Rakyat Indonesia (Persero) Tbk.", back="Stocks")


def holding_sheet(kind):
    body = (fld("Lots", "15", mono=False, focus=True) + help_("1 lot = 100 shares · 1.500 shares") + sp(6)
            + fld("Average price", "4.300") + help_("Price per share, before fees") + sp(6)
            + fld("Stop (optional)", "3.900") + help_("Alerts you when the price falls to it.") + sp(6)
            + '<div class="w-blk inset" style="padding:12px 16px;margin-top:6px"><div class="rt"><div class="g su14">Cost with 0,15 % buy fee</div><b>Rp 6.459.675</b></div>'
              '<div class="rt" style="margin-top:4px"><div class="g su14">Sold now at Rp 6.180.000, less 0,25 %</div><b class="dn">−Rp 285.375</b></div></div>')
    foot = '<div class="brow end">' + btn("Cancel", "text") + btn("Save", "filled", big=True, grow=True) + '</div>'
    return screen(backdrop("Stocks") + sheet(kind, "Edit holding", body, foot, sub="BBRI · Bank Rakyat Indonesia (Persero) Tbk."))


def sudo_sheet(kind):
    body = ('<div class="lab" style="padding:0 4px 4px">For this command</div><div class="codeb">sudo systemctl restart aristotle-server</div>' + sp(10)
            + fld("Sudo password", "••••••••", trail=ms("visibility")))
    foot = ('<div class="cap" style="padding:0 4px">Sent once to Hermes on the PC. Aristotle does not keep it.</div>'
            '<div class="brow end">' + btn("Cancel", "text") + btn("Send", "filled", big=True, grow=True) + '</div>')
    return screen(backdrop("Chat") + sheet(kind, "Hermes needs your sudo password", body, foot))


def score_sheet(kind):
    body = ''.join(f'<div style="padding:8px 8px 6px"><div class="mk">{t}</div><div class="su14">{b}</div></div>' for t, b in [
        ("The window", "One trading session. A verdict made after the close, on a weekend or on a holiday counts from the next session."),
        ("Target and stop at the same time", "The stop comes first."),
        ("Small samples", "A rate and an average show from 10 decided calls of one verdict type.")])
    foot = '<div class="cap" style="padding:0 4px">A past record is not a promise. Analysis only, not financial advice.</div>' + btn("Close", "tonal", w=True)
    return screen(backdrop("AI track record") + sheet(kind, "How scoring works", body, foot, sub="Each AI verdict is checked against what the price did on the one trading day it was made."))


def dlg_unpair():
    return screen(backdrop("Settings") + '<div class="scrim"></div><div class="dlg" role="alertdialog"><h4>Unpair little-boy?</h4>'
                  '<p>This phone forgets only little-boy: its access token, certificate fingerprint and addresses, your unsent drafts and its settings. Your other PCs stay paired.</p>'
                  '<p>little-boy still knows this phone until you remove it there; to do that, run this on the PC:</p><div class="codeb">aristotle-server devices revoke 7c1e9a42</div>'
                  '<p style="margin-top:10px">Aristotle then switches to cachyos-asus-1.</p><div class="brow end">' + btn("Cancel", "text") + btn("Unpair", "err") + '</div></div>')


def dlg_addr():
    return screen(backdrop("Settings") + '<div class="scrim"></div><div class="dlg" role="alertdialog"><h4>Delete this address?</h4>'
                  '<p>192.168.1.23 is removed from this phone and won\'t come back from the PC\'s list. Find PC on this Wi-Fi brings a Wi-Fi address back.</p>'
                  '<div class="brow end">' + btn("Cancel", "text") + btn("Delete", "err") + '</div></div>')


g = group("sheets", "2 · Sheets and dialogs",
          "Every bottom sheet in the app: the choice sheets (theme, text size, language, lock timeout), Switch PC, Model, Group and sort, Hermes profile, "
          "session actions, Add a stock, watchlist actions, Edit holding, Hermes asks (sudo / secret), How scoring works. The approval itself is the docked block from Chat B (Q174), "
          "so it is not a sheet. One real choice: floating sheet or full-width. Dialogs (Unpair, Delete address) follow the same block language.")
oa = opt(g, "a", "A — Floating sheet", [
    "The sheet is a 28 dp block inset 8 dp from the edges and the bottom, the same gutter as every block on the page. No drag handle; swipe down or tap the scrim closes it.",
    "Matches the floating bar and the docked approval: nothing in the app touches the screen edge. Costs 8 dp more height.",
    "Compose: <code>ModalBottomSheet</code> with <code>shape</code> + <code>Modifier.padding(8.dp)</code> inside the sheet content and a transparent container."], rec=True)
for cap, f, s in [("Theme (choice sheet)", choice, "choice"), ("Switch PC", switch_pc, "switch"), ("Model", model_sheet, "model"),
                  ("Group and sort", view_sheet, "view"), ("Hermes profile", profile_sheet, "profile"), ("Session actions", actions_sheet, "actions"),
                  ("Add a stock", search_sheet, "search"), ("Watchlist actions", watch_sheet, "watch"), ("Edit holding", holding_sheet, "holding"),
                  ("Hermes needs your sudo password", sudo_sheet, "sudo"), ("How scoring works", score_sheet, "score")]:
    fr(oa, cap, f("fl"), "sheet-a-" + s)
ob = opt(g, "b", "B — Full-width sheet", [
    "The sheet is flush with the edges, 28 dp top corners, a drag handle. The standard Material pattern; reads as one big slab at the bottom.",
    "Gives 8 dp more room to long lists (Model); it is the only surface in v3 that touches the screen edge."])
fr(ob, "Theme (choice sheet)", choice("fw"), "sheet-b-choice")
fr(ob, "Model", model_sheet("fw"), "sheet-b-model")
o2 = opt(g, "d", "Dialogs (same in A and B)", [
    "Floating block with 28 dp corners, no outline. Two actions: a text Cancel and the decision (error colour only for Unpair and Delete). Rename, Replace PC, Always-allow and Delete job use the same shape."], only=True)
fr(o2, "Unpair a PC", dlg_unpair(), "dialog-unpair")
fr(o2, "Delete address", dlg_addr(), "dialog-address")
