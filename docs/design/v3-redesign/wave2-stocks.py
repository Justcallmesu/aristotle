# Group 3: Stocks. Tickers and prices are sample values (IDX codes are real; prices are not live).
W = {
    "BBCA": ("Bank Central Asia Tbk.", "9.850", "+1,2%", "up", [9, 8, 9, 10, 9, 11, 12, 12, 13]),
    "BBRI": ("Bank Rakyat Indonesia (Persero) Tbk.", "4.120", "−0,5%", "dn", [12, 12, 11, 12, 10, 10, 9, 9, 9]),
    "TLKM": ("Telkom Indonesia (Persero) Tbk.", "3.340", "−1,8%", "dn", [14, 13, 13, 11, 10, 9, 8, 8, 7]),
    "ASII": ("Astra International Tbk.", "5.025", "+0,3%", "up", [8, 9, 8, 9, 9, 10, 9, 10, 10]),
    "GOTO": ("GoTo Gojek Tokopedia Tbk.", "62", "0,0%", "fl", [10, 10, 10, 11, 10, 10, 10, 10, 10]),
}


def wl_block(n=5):
    rows = [wrow(c, *W[c][:1], W[c][1], W[c][2], W[c][3], W[c][4]) for c in list(W)[:n]]
    return blk(f'<div class="bt" style="padding:4px 12px 2px">Watchlist · {n}</div>', *rows, cls="p8")


def market_line():
    return '<div class="cap" style="padding:0 20px 8px">Session 1 · closes 12:00 · Prices ~10 min delayed · as of 10:32</div>'


def hold_block(big=False):
    v = ('<div class="lab">BBRI · BMRI · 2 holdings · value</div>' if False else "")
    return blk('<div class="bt">Holdings</div><div class="cap">2 holdings · prices as of 10:32</div>', sp(14),
               '<div class="val">Rp 18.940.000</div>' + sp(6),
               f'<div class="rt"><div class="g"><div class="cap">P/L after fees</div>{chg("−Rp 214.300 (−1,1%)", "dn")}</div>'
               f'<div style="text-align:right"><div class="cap">Today</div>{chg("+Rp 96.000", "up")}</div></div>')


def screener_row():
    return blk(rw("Screener", "Scanned 09:30 · 3 setups on 82 stocks", "", CHEV), cls="p8")


def news_strip():
    def card(s, t):
        return f'<div class="w-blk" style="width:272px;flex:none;padding:16px"><div class="lab">{s}</div><div style="font:400 16px/24px var(--f-ui);margin-top:4px">{t}</div></div>'
    return ('<div style="display:flex;gap:6px;overflow:hidden;margin:0 -8px;padding:0 8px;flex:none">'
            + card("CNBC Indonesia · 1 h", "BI holds its rate; banks lead the index higher")
            + card("Kontan · 3 h", "Telkom weighs a tower sale to cut debt") + '</div>')


def home_a(extra=""):
    return screen(top("", back=True)
                  + hero("Stocks") + sc(market_line(), wl_block(), screener_row(), hold_block(), '<div class="lab" style="padding:8px 12px 0">News</div>', news_strip(), fb=True, top_px=extra), fbar=fbar_stocks())


def home_b():
    return screen(top("", back=True) + hero("Stocks") + sc(market_line(), hold_block(), wl_block(), screener_row(), '<div class="lab" style="padding:8px 12px 0">News</div>', news_strip(), fb=True), fbar=fbar_stocks())


def home_empty():
    return screen(top("", back=True) + hero("Stocks") + sc(market_line(), blk('<div class="empty" style="padding:8px"><h4>Your watchlist is empty</h4><p>Add a stock by its code and Aristotle follows its price.</p>' + btn("Add a stock", "filled", "add", big=True) + '</div>'),
                                                            blk(rw("Holdings", "No holdings yet", "", CHEV), cls="p8"), fb=True), fbar=fbar_stocks())


def home_error():
    return screen(top("", back=True) + hero("Stocks") + sc(
        blk('<div class="bt" style="font-size:20px">Prices are not coming in</div><div class="su14" style="margin-top:4px">Yahoo is blocking your PC right now, or its answer changed. Your list and holdings are safe. Try again in a few minutes.</div>' + sp(14) + btn("Retry", "tonal")),
        wl_block(3).replace("Watchlist · 3", "Watchlist · 3"), fb=True), fbar=fbar_stocks())


def price_head(inblock=False):
    return ('<div class="rt"><div class="g"><div class="lab">BBRI · Bank Rakyat Indonesia</div>'
            f'<div class="bigv">4.120</div>{chg("−21 (−0,5%)", "dn")}</div>{sq("more_vert", True, "More for BBRI")}</div>')


def ranges(on="1D"):
    return '<div class="rng">' + "".join(f'<div class="o{" on" if r == on else ""}">{r}</div>' for r in ["1D", "5D", "1M", "6M", "1Y"]) + '</div>'


def type_toggle():
    return '<div class="chips" style="margin-top:8px"><span class="chip on">Candles</span><span class="chip">Line</span></div>'


def keynums():
    kv = [("Open", "4.140"), ("Prev close", "4.141"), ("High", "4.150"), ("Low", "4.090"), ("Volume", "182,4 jt"), ("52-week range", "3.610 – 5.025"), ("Tick", "5"), ("ARA / ARB", "5.175 / 3.105")]
    return blk('<div class="kv">' + "".join(f'<div><div class="k">{k}</div><div class="v">{v}</div></div>' for k, v in kv) + '</div>')


def holding_card():
    return blk('<div class="bt">Your holding</div><div class="cap">15 lots · avg 4.300</div>', sp(14),
               '<div class="kv"><div><div class="k">Value</div><div class="v">Rp 6.180.000</div></div><div><div class="k">Today</div><div class="v dn">−Rp 31.500</div></div>'
               '<div><div class="k">Stop</div><div class="v">3.900</div></div><div><div class="k">Target</div><div class="v">4.800</div></div></div>' + sp(14)
               + f'<div class="rt"><div class="g"><div class="cap">P/L after fees</div>{chg("−Rp 285.375 (−4,4%)", "dn")}</div>{btn("Edit", "tonal")}</div>')


def analysis_card():
    return blk('<div class="rt"><div class="bt g">AI analysis</div></div><div class="cap">Data as of 10:32 · claude-sonnet-4-6 · 41 s</div>', sp(14),
               '<div class="rt"><span class="verd buy">Buy today</span><span class="cap" style="flex:1">Medium confidence</span></div>' + sp(14),
               '<div class="kv"><div><div class="k">Entry zone</div><div class="v">4.090 – 4.130</div></div><div><div class="k">Target</div><div class="v">4.350 <span class="up">+5,6%</span></div></div>'
               '<div><div class="k">Stop-loss</div><div class="v">3.980 <span class="dn">−3,4%</span></div></div><div><div class="k">Percentages from</div><div class="v">4.120</div></div></div>' + sp(14)
               + '<div class="k lab">Why</div><div style="font:400 15px/22px var(--f-ui)">Foreign flow turned positive three sessions in a row and price held above the 20-day average on lower volume.</div>' + sp(10)
               + '<div class="cap">Sources: Yahoo Finance, IDX · Analysis only, not financial advice.</div>' + sp(14) + btn("Analyze again", "tonal", "refresh"))


def news_rel():
    return blk('<div class="bt" style="padding:4px 12px 2px">News</div>', nws("CNBC Indonesia · 1 h", "BRI raises its lending target for small businesses"), nws("Bisnis · 5 h", "BBRI dividend payout stays at 85 percent"), cls="p8")


def detail_a(top_px=0):
    chart = blk(price_head(), sp(10), '<div class="chartbox">' + chart_svg("candles") + '</div>', sp(6), ranges(), type_toggle())
    return screen(top("BBRI", sub="Bank Rakyat Indonesia") + sc(chart, holding_card(), analysis_card(), keynums(), news_rel(), top_px=top_px, cls="")), 


def detail_a_fn(top_px=0):
    chart = blk(price_head(), sp(10), '<div class="chartbox">' + chart_svg("candles") + '</div>', sp(6), ranges(), type_toggle())
    return screen(top("") + sc(chart, holding_card(), analysis_card(), keynums(), news_rel(), top_px=top_px), )


def detail_b(top_px=0):
    free = ('<div style="padding:0 20px">' + price_head() + '</div><div style="padding:6px 12px 0"><div class="chartbox">' + chart_svg("candles", w=336) + '</div>'
            + sp(6) + ranges() + type_toggle() + '</div>' + sp(14))
    return screen(top("") + sc(free, holding_card(), analysis_card(), keynums(), news_rel(), top_px=top_px))


def detail_line():
    chart = blk(price_head(), sp(10), '<div class="chartbox">' + chart_svg("line", seed=3) + '</div>', sp(6), ranges("1M"),
                '<div class="chips" style="margin-top:8px"><span class="chip">Candles</span><span class="chip on">Line</span></div>',
                '<div class="cap" style="margin-top:10px">Older bars from your PC\'s cache: Yahoo isn\'t answering right now.</div>')
    return screen(top("") + sc(chart, blk(rw("Open in Stockbit", "", "open_in_new"), cls="p8"), keynums()))


def detail_unheld():
    chart = blk(price_head(), sp(10), '<div class="chartbox">' + chart_svg("candles", seed=11) + '</div>', sp(6), ranges())
    nh = blk(rw("You don't hold BBRI", "", "", btn("Add holding", "tonal")), cls="p8")
    return screen(top("") + sc(chart, nh, blk('<div class="bt">AI analysis</div><div class="cap">AI verdict for today · uses your Claude limits · ~1 min</div>' + sp(14) + btn("Analyze", "filled", "auto_awesome", big=True, w=True)), keynums()))


def analysis_error():
    return screen(top("") + sc(blk('<div class="bt">AI analysis</div>' + sp(10) + '<div class="rt"><div class="g">' + f'<b>Analysis failed</b><div class="su14">The model didn\'t answer within 2 minutes.</div></div></div>' + sp(14) + btn("Analyze again", "tonal", "refresh")),
                                 blk('<div class="bt">AI analysis</div><div class="cap">Analyzing · 0:32</div>' + sp(10) + '<div class="su14">This takes about a minute. You can leave this page: the analysis runs on your PC.</div>')))


def alerts():
    def row(code, t, b, meta, new=False):
        return (f'<div class="job" style="padding:12px"><div class="rt"><div class="tk" style="font:600 16px/22px var(--f-ui)">{code}</div>'
                + (tag("New") if new else "") + f'<div class="g"></div><div class="cap">{meta}</div></div><div style="font:400 15px/22px var(--f-ui)">{t}</div><div class="su14">{b}</div></div>')
    return screen(top("Alerts", sub="Kept on your PC for 7 days") + sc(
        blk(row("BBRI", "Stop level reached", "Price 3.975 touched your stop at 3.980.", "10:14", True),
            row("BBCA", "Setup: breakout above 9.800", "Volume 1,8× its 20-day average.", "09:42", True),
            row("TLKM", "News: tower sale talks", "Kontan · data 09:10. Not notified (quiet hours or the day's limit).", "Yesterday"), cls="p8")))


def alerts_empty():
    return screen(top("Alerts", sub="Kept on your PC for 7 days") + sc(blk('<div class="empty" style="padding:8px"><h4>No alerts yet.</h4><p>Stop and target levels, setups and news on your watchlist and holdings show here.</p></div>')))


def record():
    def vrow(name, rate, n, cls):
        return (f'<div class="rw" style="min-height:64px"><div class="tx"><div class="ti">{name}</div><div class="su">{n} verdicts</div></div>'
                f'<div class="tr"><span class="mk {cls}">{rate}</span></div></div>')
    chips = '<div class="chips"><span class="chip on">All models</span><span class="chip">All triggers</span><span class="chip">All levels</span></div>'
    past = (rw("BBRI", "Buy today · 12 Dec · Target hit", "", tag("Right", "gain")) + rw("TLKM", "Wait · 11 Dec · Not triggered", "", tag("Not triggered"))
            + rw("BBCA", "Buy today · 10 Dec · Stop hit", "", tag("Wrong", "loss")))
    return screen(top("AI track record", sub="38 verdicts scored") + sc(
        blk(chips, sp(10), '<div class="cap">Scored after 17:00 on the trading day.</div>'),
        blk('<div class="bt" style="padding:4px 12px 2px">By verdict · 3</div>', vrow("Buy today", "▲ 61% right", 18, "up"), vrow("Wait", "▼ 40% right", 12, "dn"), vrow("Avoid", "— 3 decided", 3, "fl"), cls="p8"),
        blk('<div class="bt" style="padding:4px 12px 2px">Past calls · 38</div>', past, '<div class="brow" style="padding:4px 4px 0">' + btn("Show more", "text") + '</div>', cls="p8"),
        blk(rw("How scoring works", "", "help", CHEV), cls="p8")))


def screener():
    def hit(code, setup, price, c, pts):
        return wrow(code, setup, price, c[0], c[1], pts)
    return screen(top("Screener", sub="· scanned 09:30") + sc(
        blk('<div class="rt"><div class="g"><div class="bt">3 setups</div><div class="cap">LQ45 + IDX80 · 82 stocks</div></div></div>' + sp(10) + '<div class="chips"><span class="chip on">Breakout</span><span class="chip">Pullback</span><span class="chip">Volume spike</span></div>'),
        blk(hit("BBCA", "Breakout above 9.800", "9.850", ("+1,2%", "up"), [9, 9, 10, 10, 11, 12, 12, 13, 13]),
            hit("ASII", "Pullback to 20-day average", "5.025", ("+0,3%", "up"), [10, 9, 8, 9, 8, 9, 9, 10, 10]),
            hit("BMRI", "Volume spike", "5.150", ("−0,3%", "dn"), [10, 11, 10, 11, 10, 10, 11, 10, 9]), cls="p8"),
        blk(btn("Scan now", "tonal", "radar", w=True), sp(6), '<div class="cap" style="text-align:center">Only while the market is open. Next scan in 12 min.</div>')))


def screener_none():
    return screen(top("Screener", sub="· scanned 09:30") + sc(blk('<div class="empty" style="padding:8px"><h4>Nothing matched</h4><p>82 stocks scanned at 09:30. On: Breakout, Pullback.</p><p style="margin-top:-8px">Stocks under Rp 5 bn a day are skipped. A looser threshold finds more.</p>' + btn("Scan now", "tonal", "radar") + '</div>')))


def brief():
    return screen(top("08:30 brief") + sc(
        blk('<div class="cap">Written 08:31 · claude-sonnet-4-6</div>' + sp(6) + '<div class="bt">Focus</div>' + sp(6)
            + '<div style="font:400 16px/24px var(--f-ui)">Banks lead after the rate hold. BBCA and BBRI sit above their averages; TLKM stays weak.</div>'),
        blk('<div class="bt">By stock</div>' + sp(6) + rw("BBCA", "Watch to buy · Breakout setup above 9.800", "", "", cls="") + rw("TLKM", "Avoid · Tower sale talks, debt pressure", "") , cls="p8"),
        blk('<div class="bt">News</div>' + nws("CNBC Indonesia", "BI holds its rate at 5,75 percent")),
        blk('<div class="bt">Risks</div>' + sp(6) + '<div style="font:400 15px/22px var(--f-ui)">Rupiah weakness against the dollar can reverse foreign inflows.</div>'),
        blk('<div class="rt"><div class="g su14">Analysis only, not financial advice.</div>' + btn("Run again", "tonal") + '</div>')))


def brief_missed():
    return screen(top("08:30 brief") + sc(blk('<div class="empty" style="padding:8px"><h4>Missed: your PC was off from 08:00 until after 09:00.</h4><p>The next brief comes at 08:30 on a trading day.</p>' + btn("Run again", "tonal") + '</div>')))


g = group("stocks", "3 · Stocks",
          "Stocks Home, stock detail with the AI analysis, Alerts, AI track record, Screener and the 08:30 brief. Stock values (price, change, P/L, sparklines, candles) use the separate <code>StockColors</code> palette (Q91); "
          "every change carries an arrow and a +/− sign. Watchlist rows are rows inside one block, not one card each. The News / Holdings / More / Add actions stay in the floating bar (P15). "
          "Two real choices: the Stocks Home order, and the chart block on the detail page.")
oa = opt(g, "ha", "Home A — Watchlist first (as today)", [
    "Order as the code has it: market status, watchlist block, Screener row, holdings block, news strip. The watchlist is the thing you open the screen for.",
    "Holdings value is 28 sp, not a dashboard stat: one value with its P/L, as the holdings card already shows."], rec=True)
fr(oa, "Home", home_a(), "stocks-home-a")
fr(oa, "Home · scrolled", home_a(560), "stocks-home-a-scrolled")
fr(oa, "Home · empty watchlist", home_empty(), "stocks-home-empty")
fr(oa, "Home · prices not coming in", home_error(), "stocks-home-error")
ob = opt(g, "hb", "Home B — Holdings first", [
    "Holdings block moves above the watchlist. Good if you hold stocks and open the app for P/L; with no holdings the block is the empty row and pushes the watchlist down.",
    "Cost: reorders <code>StocksHomeBody</code>; no new data."])
fr(ob, "Home", home_b(), "stocks-home-b")
oc = opt(g, "da", "Detail A — Chart in a block", [
    "Price header and chart sit in one raised block with the range chips under it; the rest are blocks (your holding, AI analysis, key numbers, news).",
    "Consistent with every other page. The chart is 8 dp narrower than a full-bleed one."], rec=True)
fr(oc, "Detail · top", detail_a_fn(), "stocks-detail-a-top")
fr(oc, "Detail · scrolled", detail_a_fn(620), "stocks-detail-a-scrolled")
fr(oc, "Detail · line, stale cache", detail_line(), "stocks-detail-line")
fr(oc, "Detail · not held, analysis idle", detail_unheld(), "stocks-detail-unheld")
fr(oc, "AI analysis · failed and running", analysis_error(), "stocks-analysis-states")
od = opt(g, "db", "Detail B — Chart on the page", [
    "Chart and price header sit directly on the page surface with no block; more chart width and height, and the price reads as the title.",
    "It breaks the block rhythm: the first thing on the page is not a block. Candles lose the raised-block contrast, so the grid is off."])
fr(od, "Detail · top", detail_b(), "stocks-detail-b-top")
oe = opt(g, "o", "Other stock pages (one design)", [
    "Alerts and the track record use rows inside one block; the right/wrong tags carry a word and the StockColors container, never colour only.",
    "Screener results are watchlist-style rows. Brief is one block per section (Focus, By stock, News, Risks)."], only=True)
for c, f, s in [("Alerts", alerts, "alerts"), ("Alerts · empty", alerts_empty, "alerts-empty"), ("AI track record", record, "record"), ("Screener", screener, "screener"),
                ("Screener · nothing matched", screener_none, "screener-none"), ("08:30 brief", brief, "brief"), ("Brief · missed", brief_missed, "brief-missed")]:
    fr(oe, c, f(), "stocks-" + s)
