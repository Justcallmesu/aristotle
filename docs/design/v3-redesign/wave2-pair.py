# Group 4: Pair, error and state pages. Group 5: Cron.
def strip(phone="ok", hermes="ok", chat="na"):
    def s(k, v, cls=""):
        return f'<div class="s {cls}"><div class="k">{k}</div><div class="v">{v}</div></div>'
    return '<div class="strip">' + s("Phone", "OK") + s("Hermes", "Not running" if hermes == "bad" else "OK", "bad" if hermes == "bad" else "") + s("Chat", "—", "na") + '</div>'


def pair_form(step=0, err=False):
    pc = (fld("Address", "192.168.1.5", mono=True, focus=(step == 0 and not err), bad=err) + (help_("Can't reach 192.168.1.5. Check the address and that the PC is on the same network.", True) if err else help_("Wi-Fi or Tailscale address. Port 8760 if you leave it out.")))
    return screen(top("Pair with your PC", back=False) + sc(
        '<div class="su14" style="padding:0 20px 6px">On the laptop, run <span class="mono">aristotle-server pair</span>. It shows a QR code, the address and a one-time code.</div>',
        blk(btn("Scan QR code", "filled", "qr_code_scanner", big=True, w=True), sp(14), '<div class="cap" style="text-align:center">or type it in</div>'),
        blk(pc, sp(6), fld("Pairing code", "K7M2-9QXA", mono=True), help_("8 characters, valid for 5 minutes"), sp(6),
            fld("Device name", "Pixel 8"), help_("Shown in the laptop's device list"), sp(14), btn("Continue", "tonal", w=True))))


def pair_scan():
    return screen(top("Pair with your PC", back=False) + sc(
        '<div class="su14" style="padding:0 20px 6px">On the laptop, run <span class="mono">aristotle-server pair</span>. It shows a QR code, the address and a one-time code.</div>',
        blk(btn("Scan QR code", "filled", "qr_code_scanner", big=True, w=True), sp(14), '<div class="cap" style="text-align:center">or type it in</div>'),
        blk(fld("Address", "Wi-Fi or Tailscale address", ph=True), help_("Wi-Fi or Tailscale address. Port 8760 if you leave it out."), sp(6),
            fld("Pairing code", "8 characters", ph=True), help_("8 characters, valid for 5 minutes"), sp(6), fld("Device name", "Pixel 8"), help_("Shown in the laptop's device list"), sp(14), btn("Continue", "tonal", w=True)),
        '<div class="cap" style="padding:6px 20px">The scan reads the address, the code and the fingerprint at once.</div>'))


def pair_fp():
    return screen(top("Compare the certificate fingerprint") + sc(
        '<div class="su14" style="padding:0 20px 6px">The laptop at 192.168.1.5 answered with this certificate. All 16 groups must match what <span class="mono">pair</span> shows on the laptop.</div>',
        blk('<div class="fp">' + "".join(f"<span>{g}</span>" for g in FP) + '</div>'),
        blk(btn("They match, pair", "filled", "check", big=True, w=True), sp(8), btn("They don't match", "text", w=True))))


def pair_banner():
    return screen(top("Pair with your PC", back=False) + sc(
        blk('<div class="bt" style="font-size:20px">cachyos-asus-1 removed this phone</div><div class="su14" style="margin-top:4px">Pair it again to use it. You\'re now on little-boy.</div>' + sp(14) + btn("Dismiss", "tonal"), cls="inset"),
        blk(btn("Scan QR code", "filled", "qr_code_scanner", big=True, w=True)), blk(fld("Address", "Wi-Fi or Tailscale address", ph=True), sp(6), fld("Pairing code", "8 characters", ph=True))))


def pair_fail():
    return screen(top("Pair with your PC", back=False) + sc(
        blk('<div class="bt" style="font-size:20px">The code was rejected</div><div class="su14" style="margin-top:4px">The pairing code is wrong or expired. Run <span class="mono">aristotle-server pair</span> again for a new one.</div>' + sp(14) + btn("Try again", "tonal"), cls="inset"),
        blk(fld("Address", "192.168.1.5", mono=True), sp(6), fld("Pairing code", "K7M2-9QXA", mono=True, bad=True), help_("8 characters, valid for 5 minutes", True))))


def state_page(title, body, buttons, strip_html="", extra=""):
    return screen('<div style="flex:1;padding:28px 20px 0;display:flex;flex-direction:column">' + strip_html + f'<div class="eh">{title}</div><div class="eb">{body}</div>{extra}<div style="margin-top:24px;display:flex;flex-direction:column;gap:8px;align-items:stretch">{buttons}</div></div>')


def offline():
    return state_page("Offline", "The laptop at 192.168.1.5 doesn't answer on Wi-Fi or Tailscale. Check that it's awake and that aristotle-server is running.",
                      btn("Retry now", "filled", big=True, w=True), strip('ok', 'bad'), '<div class="ei">Reconnecting… try 3, next in 8 s</div><div class="ei">This list is from 10:12.</div>')


def hermes_down():
    return state_page("Hermes isn't running", "aristotle-server on little-boy answered, but Hermes isn't running there. Start Hermes on that PC. Aristotle reconnects by itself.",
                      btn("Retry now", "filled", big=True, w=True), strip('ok', 'bad'), '<div class="ei">Aristotle tries again every 10 s</div>')


def hermes_updated():
    return state_page("Hermes was updated", "Hermes on little-boy now uses a newer protocol than this aristotle-server knows, so the server stopped relaying. Update aristotle-server on that PC, then check again.",
                      btn("Check again", "filled", big=True, w=True), strip('ok', 'bad'))


def cert_changed():
    return state_page("The PC's certificate changed", "little-boy answered with a different certificate from the one you confirmed when pairing. If you deleted aristotle-server's key, pair again. If you didn't, don't continue on this network.",
                      btn("Pair again", "filled", big=True, w=True), strip('ok', 'bad'))


def list_failed():
    return state_page("Can't load your chats", "Hermes on little-boy answered, but the chat list didn't load. Retry. If it keeps failing, check Hermes on that PC.",
                      btn("Retry", "filled", big=True, w=True), strip('ok', 'bad'))


def creds():
    return state_page("Can't open the pairing", "Android's key store did not open this phone's pairing with the laptop. This is usually brief, right after the phone starts. Retry; if it keeps happening, pair again.",
                      btn("Retry now", "filled", big=True, w=True) + btn("Pair again", "text", w=True))


def perm():
    return screen('<div class="fake"><div class="t">Home</div><div class="b"></div></div><div class="scrim"></div><div class="dlg"><h4>Allow notifications?</h4>'
                  '<p>Aristotle tells you when a turn finishes or Hermes needs you, also while the app is closed. Android asks next.</p><div class="brow end">' + btn("Not now", "text") + btn("Continue", "filled", big=True) + '</div></div>')


def pc_banner_home():
    return screen(top("", back=False) + hero("Home") + sc(blk('<div class="bt" style="font-size:20px">cachyos-asus-1 removed this phone</div><div class="su14" style="margin-top:4px">You\'re now on little-boy.</div>' + sp(14) + btn("Dismiss", "tonal"), cls="inset"),
                                                           '<div class="fake" style="padding:0"><div class="b"></div></div>'))


g = group("pair", "4 · Pair, error and state pages",
          "Pair keeps its two steps (form, then fingerprint compare) and every error it has. State pages are the plain headline-and-reason pages for the link states. "
          "Rules kept: no icon above a headline; the link strip (Phone / Hermes / Chat) above an error headline is product info (AE3); one 48 dp filled button per page; red only where the state is an error. "
          "One design each, no A/B.")
o = opt(g, "p", "Pair (one design)", [
    "Scan is the one filled 48 dp button; Continue is tonal 40 dp. Title is headlineSmall in v2 (Pair is not a hero page), here Literata 28 like other wave 2 pages.",
    "Fingerprint: the 16 groups as a 4×4 grid of mono tiles at 17 sp, the same facts as <code>FingerprintGrid</code>."], only=True)
fr(o, "Pair · empty", pair_scan(), "pair-empty")
fr(o, "Pair · filled", pair_form(), "pair-filled")
fr(o, "Pair · address error", pair_form(err=True), "pair-address-error")
fr(o, "Pair · code rejected", pair_fail(), "pair-rejected")
fr(o, "Pair · removed by PC", pair_banner(), "pair-removed")
fr(o, "Fingerprint compare", pair_fp(), "pair-fingerprint")
o = opt(g, "s", "State pages (one design)", [
    "Headline Literata 28, reason 16 sp muted, the single filled action, links as text. Not a centred hero: left aligned from the top. The Chat strip shows “—” because chat has not started."], only=True)
for c, f, s in [("Offline", offline, "offline"), ("Hermes isn't running (4503)", hermes_down, "hermes-down"), ("Hermes was updated (4505)", hermes_updated, "hermes-updated"),
                ("Certificate changed", cert_changed, "cert-changed"), ("Chat list failed", list_failed, "list-failed"), ("Can't open the pairing", creds, "creds"),
                ("Allow notifications?", perm, "perm"), ("PC removed this phone (on Home)", pc_banner_home, "pc-removed-home")]:
    fr(o, c, f(), "state-" + s)


# ---------- Cron ----------
def job(name, sched, status, nxt, ok=True, paused=False):
    icon = ms("check") if ok else ms("error", "")
    st = f'<div class="st">{ms("pause") if paused else icon}<span>{status}</span><span>·</span><span>{nxt}</span></div>'
    return f'<div class="job"><div class="n">{name}</div><div class="sc3">{sched}</div>{st}</div>'


def cron_list():
    return screen(top("Scheduled", sub="Profile pm") + sc(
        blk(job("Morning stock brief", "Weekdays at 08:30", "Last run succeeded", "Next Thu 08:30"),
            job("Backup notes to NAS", "Every 6 hours", "Last run failed", "Next 14:00", ok=False),
            job("Weekly changelog digest", "Every Monday at 09:00", "Paused", "—", paused=True), cls="p8"),
        '<div class="cap" style="padding:6px 20px">Edit, Run now and the run history are on the PC: Hermes offers them only over its web API.</div>', fb=True), fbar=fbar_cron())


def fbar_cron():
    return '<div class="fbar w" role="toolbar"><div class="it add lb" role="button" style="margin-left:0;flex:1;justify-content:center">' + ms("add") + 'New job</div></div>'


def cron_empty():
    return screen(top("Scheduled", sub="Profile pm") + sc(blk('<div class="empty" style="padding:8px"><h4>No scheduled jobs</h4><p>Hermes runs nothing on a schedule for this profile yet. New job adds one.</p>' + btn("New job", "filled", "add", big=True) + '</div>')))


def cron_offline():
    return screen(top("Scheduled", sub="Profile pm") + sc(
        blk('<div class="su14">Not connected to the PC. The list may be out of date, and changes wait for the connection.</div>', cls="inset"),
        blk(job("Morning stock brief", "Weekdays at 08:30", "Last run succeeded", "Next Thu 08:30"), cls="p8")))


def cron_job(top_px=0):
    def fact(k, v, m=False):
        return f'<div class="fact"><div class="k">{k}</div><div class="v{" m" if m else ""}">{v}</div></div>'
    return screen(top("Morning stock brief") + sc(
        blk('<div class="facts">' + fact("Schedule", "Weekdays at 08:30") + fact("As Hermes stores it", "30 8 * * 1-5", True) + fact("Next run", "Thu 17 Dec, 08:30") + fact("Last run", "Wed 16 Dec, 08:31") + fact("Last result", "Last run succeeded")
            + fact("Delivers to", "Telegram") + fact("Model", "claude-sonnet-4-6", True) + fact("Skills", "aristotle-stocks") + fact("Continuity", "Each run gets the previous run's output") + '</div>'),
        blk('<div class="k lab">Prompt</div>' + sp(6) + '<div class="codeb">Write the 08:30 brief for my watchlist: focus, news, risks. Analysis only…</div>'
            + '<div class="cap" style="margin-top:8px">Hermes sends only the first 100 characters here; the full prompt is on the PC.</div>'),
        blk(btn("Delete job", "err", "delete")), top_px=top_px))


def cron_form(top_px=0):
    when = ('<div class="lab" style="margin-bottom:6px">When</div><div class="chips"><span class="chip">Once</span><span class="chip">Hourly</span><span class="chip on">Daily</span><span class="chip">Weekdays</span><span class="chip">Weekly</span><span class="chip">Monthly</span><span class="chip">Every…</span><span class="chip">Advanced</span></div>'
            + sp(10) + fld("Time (PC clock)", "08:30"))
    return screen(top("New scheduled job") + sc(
        blk(fld("Name", "Morning stock brief"), sp(6), fld("Prompt", "Write the 08:30 brief for my watchlist: focus, news, risks.") , help_("What Hermes does on each run.")),
        blk(when), blk(fld("Stop after (runs)", "", ph=True), help_("Leave empty to keep running."), sp(10), rw("Give each run the previous run's output", "", "", sw(False)), cls=""),
        '<div class="cap" style="padding:2px 20px">Schedule times are in Hermes\' timezone (Asia/Jakarta); run times are this phone\'s.</div>',
        '<div class="cap" style="padding:2px 20px">Sends: Write the 08:30 brief for my watchlist…</div>',
        blk(btn("Create", "filled", big=True, w=True)), top_px=top_px))


def cron_delete():
    return screen('<div class="fake"><div class="t">Morning stock brief</div><div class="b"></div></div><div class="scrim"></div><div class="dlg"><h4>Delete this job?</h4>'
                  '<p>“Morning stock brief” is removed from Hermes and stops running. Its past runs stay on the PC.</p><div class="brow end">' + btn("Cancel", "text") + btn("Delete", "err") + '</div></div>')


g = group("cron", "5 · Cron (Scheduled jobs)",
          "List, job page, new-job form, offline and empty states, and the delete dialog. One design. The job page shows facts as label/value pairs in one block; the list is rows in one block. "
          "Edit, Run now and run history are not in the app (Hermes offers them only on the web API), so none is drawn. “New job” is the only filled action and is in the floating bar.")
o = opt(g, "c", "Cron (one design)", ["Job names in Literata 20; status line has an icon plus words (check / error / pause), never colour only."], only=True)
for c, f, s in [("List", cron_list, "list"), ("Empty", cron_empty, "empty"), ("Offline", cron_offline, "offline"), ("Job page", cron_job, "job"), ("New job", cron_form, "form"), ("Delete job", cron_delete, "delete")]:
    fr(o, c, f(), "cron-" + s)
