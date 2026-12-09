/* ============================ shared pieces ============================ */
const barOn = () => document.body.dataset.homebar === "on";
const avatarBtn = () => `<button class="avbtn" aria-label="${T("profile")}: ${PROFILE}"><span class="avatar" aria-hidden="true">P</span><span class="pl" aria-hidden="true">${PROFILE}</span></button>`;
const words = () => `<div class="words" role="tablist"><span class="on" role="tab" aria-selected="true">${T("chats")}</span><span class="off" role="tab" aria-selected="false">${T("stocks")}</span></div>`;
const meters = () => `<div class="meters">
  <div><div class="m-l">${T("battery")}</div><div class="m-v">${PC.battery}%</div>${bar(PC.battery)}</div>
  <div><div class="m-l">${T("cpu")}</div><div class="m-v">${PC.cpu}%</div>${bar(PC.cpu)}</div>
  <div><div class="m-l">${T("ram")}</div><div class="m-v">${PC.ramUsed} / ${PC.ramTotal}<span class="u"> GB</span></div>${bar(61)}</div></div>`;
const limitBars = () => LIMITS.map(([k, p]) => `<div><div class="m-l">${T(k)}</div>${bar(p)}</div>`).join("");
const sessTime = k => SESS[k].time || SESS[k].date;
const waitingLead = () => `<span class="err" style="display:inline-flex;align-items:center;gap:4px">${I("front_hand", "s16")}<span>${T("needs_approval")}</span></span>`;

/* steps: the "N steps" line and its opened rows (Q68 v2 behaviour, every option keeps it) */
const stepRow = (icon, nm, ar, dur, cls = "") => `<div class="step ${cls}">${I(icon)}<span class="nm">${nm}</span>${ar ? `<span class="ar ell">${esc(ar)}</span>` : ""}${dur}</div>`;
const d = s => `<span class="dur">${s}</span>`;
const failedDur = () => `<span class="dur err">${T("failed_word")}</span>`;
const OUT = `<div class="out">mOwnerUid=10208
package=io.github.justcallmesu.aristotle
exit_code: 1</div>`;
function stepsDone(open) {
  return `<div class="stepwrap${open ? " open" : ""}"${open ? " data-anchor" : ""}><button class="steps" data-toggle aria-expanded="${open}">${I("expand_more", "chev")}<span class="lbl">${T("steps", 5)}</span><span class="last ell">· execute_code</span><span class="fl">· ${T("failed", 1)}</span></button>
  <div class="steplist">
    ${stepRow("psychology", T("thought", 2), "", "", "think")}
    ${stepRow("terminal", "terminal", "bash $S tap 300 376 61-live 14", d("0.9 s"))}
    ${stepRow("description", "patch", "ChatItems.kt · ~/…/chat", d("0.2 s"))}
    ${stepRow("terminal", "terminal", "$A shell dumpsys window | grep -m1 -o 'i…", failedDur())}${OUT}
    ${stepRow("code", "execute_code", "r='~/…/Aristotle/docs/v1-tickets/runs/TU4b'", d("1.4 s"))}
  </div></div>`;
}
function stepsFolded() {   // an earlier turn's 5 steps, closed
  return `<div class="stepwrap"><button class="steps" data-toggle aria-expanded="false">${I("expand_more", "chev")}<span class="lbl">${T("steps", 5)}</span><span class="last ell">· execute_code</span></button>
  <div class="steplist">
    ${stepRow("psychology", T("thought", 2), "", "", "think")}
    ${stepRow("terminal", "terminal", "bash $S tap 300 376 61-live 14", d("0.9 s"))}
    ${stepRow("description", "patch", "ChatText.kt · ~/…/chat", d("0.2 s"))}
    ${stepRow("search", "search_files", "foldSteps · android/app", d("0.3 s"))}
    ${stepRow("code", "execute_code", "r='~/…/Aristotle/docs/v1-tickets/runs/TU4b'", d("1.4 s"))}
  </div></div>`;
}
function stepsLiveApproval() {
  return `<div class="stepwrap"><button class="steps" data-toggle aria-expanded="false"><span class="spin"></span><span class="lbl live">${T("steps_running", 3)}</span><span class="last ell">· terminal</span>${I("expand_more", "chev")}</button>
  <div class="steplist">
    ${stepRow("psychology", T("thought", 1), "", "", "think")}
    ${stepRow("terminal", "terminal", "adb install -r app-debug.apk", d("6.1 s"))}
    ${stepRow("terminal", "terminal", "rm -rf android/app/build", `<span class="err">${I("front_hand", "s18")}</span>`)}
  </div></div>`;
}
function stepsLiveSteer(open) {
  return `<div class="stepwrap${open ? " open" : ""}"><button class="steps" data-toggle aria-expanded="${open}"><span class="spin"></span><span class="lbl live">${T("steps_running", 4)}</span><span class="last ell">· vision_analyze</span><span class="fl">· ${T("failed", 1)}</span>${I("expand_more", "chev")}</button>
  <div class="steplist">
    ${stepRow("psychology", T("thought", 1), "", "", "think")}
    ${stepRow("terminal", "terminal", "adb install -r app-debug.apk", d("6.1 s"))}
    ${stepRow("terminal", "terminal", "$A shell dumpsys window | grep -m1 -o 'i…", failedDur())}${OUT}
    ${stepRow("image", "vision_analyze", "~/…/scratch/ui/61-live.png", `<span class="spin"></span>`)}
  </div></div>`;
}

/* assistant / user content (real chat of this project; never translated, Q28) */
const MSG_FINDINGS = `<div class="msg"><p><b>I was wrong earlier: tool-call folding does work on stored chats.</b> One of my own screenshots shows “4 tool calls · last: execute_code” in the older session.</p>
  <ul><li><b>History:</b> across 113 sessions, 5,649 of 6,098 tool calls fold.</li>
  <li><b>Live chat is still unexplained.</b> The folded card was likely scrolled off the top.</li></ul>
  <p><b>Your phone is locked, so I've stopped there.</b> Unlock it and leave it on the session list.</p></div>`;
const MSG_STREAM = `<div class="msg">Installed the latest build. Checking the folded card in this live chat now<span class="cursor" aria-hidden="true"></span></div>`;
const CODE = `val gap = when {
    prev.isWork &amp;&amp; item.isWork -&gt; Spacing.chatWorkGap
    item is UserMessage -&gt; Spacing.chatTurnGap
    else -&gt; Spacing.chatMessageGap
}`;
const MSG_DONE = `<div class="msg"><p><b>The steps line fits on one row now.</b> At 393 dp the label, the last tool's name and the chevron share 345 dp; the tool name ellipsizes first.</p>
  <p>The gap above each item comes from one rule in <code>ChatItems.kt</code>:</p>
  <div class="code"><button class="cp" aria-label="Copy code">${I("content_copy")}</button>${CODE}</div>
  <p>Re-shot 19-live-chat with the keyboard down; it matches the board.</p></div>`;
const U_UNLOCK = "unlocked it", U_DONE = "look at the 61-live screenshot and tell me if the steps line fits";
const NOTIF = () => `<div class="qline">${I("task_alt")}<span class="ell">Subagent Task Completed: Fix ticket TU4b: find with real data why tool-call folding…</span></div>`;
const TYPED = "check the folded card header stays on screen";
const QUEUED_TEXT = "then re-shoot 19-live-chat with the keyboard down";

/* ============================ TODAY (v2 as built) ============================ */
function homeT() {
  const card = (k, running) => `<div class="lcard" data-go="chat" role="button" tabindex="0">
      <div class="top">${running ? `<span class="spin"></span><span class="live">${T("running")}</span>` : ""}<span class="tm num">${running ? T("now") : "14:31"}</span></div>
      <div class="t">${esc(SESS[k].t)}</div><div class="foot">${T("msgs", SESS[k].n)}</div></div>`;
  const led = k => `<div class="ledger" data-go="chat" role="button" tabindex="0"><div class="tm">${sessTime(k)}</div><div class="t ell">${esc(SESS[k].t)}</div></div>`;
  return shell("t", `
  <header class="bighead"><div class="tt">${words()}
    <div class="pcrow"><button class="pcchip" aria-label="${T("pc_switch")}">${I("desktop_windows")}${PC.name}${I("arrow_drop_down")}</button><span class="muted" style="font-size:12px">${T("via_ts")}</span></div></div>
    ${avatarBtn()}</header>
  <div class="card"><div class="pchead">${meters()}<span class="ms chev" aria-hidden="true">expand_more</span></div></div>
  <div class="card"><div class="limits">${limitBars()}</div></div>
  <div class="scroll">
    <div class="sec">${T("live_now")}</div>
    <div class="cards">${card("aristotle", true)}${card("s10", false)}</div>
    <div class="sec">${I("push_pin", "s16")}${T("pinned")}</div>${led("bkm")}
    <div class="sec">${T("today_d")}</div>${TODAY.map(led).join("")}
    <div class="sec">${T("yday_d")}</div>${YDAY.map(led).join("")}
    <div class="sec">${T("earlier")}</div>${EARLIER.map(led).join("")}
  </div>
  <nav class="bab"><button class="icbtn" aria-label="${T("search")}">${I("search")}</button><button class="icbtn" aria-label="${T("scheduled")}">${I("schedule")}</button>
    <button class="icbtn" aria-label="${T("more")}">${I("more_vert")}</button><button class="fab" data-go="chat" aria-label="${T("new_chat")}">${I("add")}</button></nav>`);
}

function subline(lead) {
  const p = `<span class="pmark" aria-hidden="true">P</span><span>${PROFILE}</span>`;
  if (lead === "run") return `<div class="subline"><span class="spin"></span><b class="live">${T("running_step", 8)}</b><span>·</span>${p}</div>`;
  if (lead === "wait") return `<div class="subline">${waitingLead()}<span>·</span>${p}</div>`;
  return `<div class="subline">${p}</div>`;
}
function topT(lead) {
  return `<header class="topbar"><button class="icbtn" style="color:var(--on-surface)" data-go="home" aria-label="${T("back")}">${I("arrow_back")}</button>
    <div class="tt"><div class="ctitle ell">${esc(SESS.aristotle.t)}</div>${subline(lead)}</div></header>`;
}
function statusStackRows() {
  return `<div class="shead live">${I("expand_more", "chev")}<span class="lbl">${T("subagents", 2)}</span><span class="spin"></span><button class="see">${T("see_all")}</button></div>
    <div class="srow" role="button"><div class="tx"><div class="g ell">Fix ticket TU4b: find with real data why tool-call folding…</div><div class="st ell">[set 1 · 2/3] terminal adb shell input tap 300 376</div></div><span class="tm">2 m 41 s</span>${I("chevron_right", "s20 muted")}</div>
    <div class="srow" role="button"><div class="tx"><div class="g ell">TV1b: app version, the version-mismatch banner and the About screen</div><div class="st ell">[set 1 · 1/3] read_file AboutScreen.kt</div></div><span class="tm">1 m 05 s</span>${I("chevron_right", "s20 muted")}</div>
    <div class="shead">${I("expand_more", "chev")}<span class="lbl">${T("background", 1)}</span></div>
    <div class="srow">${I("terminal", "s18 muted")}<div class="tx"><div class="st ell" style="color:var(--on-surface)">./gradlew --no-daemon assembleDebug</div><div class="meta"><b>${T("sub_running")}</b> · 3 m 05 s</div></div><button class="stopi" aria-label="Stop process">${I("stop", "s18")}</button></div>`;
}
function composerT(o, { busy, text = "", waiting = false, queued = false }) {
  const chip = `<button class="mchip" aria-label="Model"><span class="ell">${MODEL} · ${EFFORT}</span>${I("expand_more")}</button>`;
  const add = `<button class="icbtn" aria-label="Attach">${I("add")}</button>`;
  const acts = busy && text ? `${add}<span class="sp"></span><button class="sqb stop" aria-label="${T("stop")}">${I("stop", "fill")}</button><button class="btn tonal">${T("queue")}</button><button class="btn filled">${T("steer")}</button>`
    : `${add}${chip}<span class="sp"></span>${busy ? `<button class="sqb stop" aria-label="${T("stop")}">${I("stop", "fill")}</button>` : `<button class="sqb send off" aria-label="${T("send")}">${I("arrow_upward")}</button>`}`;
  return `<div class="czone">${waiting || queued ? `<div class="above">${waiting ? `<button class="wait">${I("front_hand")}${T("waiting_chip")}</button>` : ""}
      ${queued ? `<div class="queued"><span class="k">${T("queued", 1)}</span><span class="ell" style="flex:1">${QUEUED_TEXT}</span><button class="x" aria-label="Remove">${I("close", "s20")}</button></div>` : ""}</div>` : ""}
    <div class="composer"><div class="ta${text ? " has" : ""}">${text ? esc(text) + '<span class="caret"></span>' : T("placeholder")}</div><div class="acts">${acts}</div></div>
    ${busy && text ? `<div class="hint">${T("steer_hint")}</div>` : ""}</div>`;
}
/* Today and A share the v2 transcript structure; A only changes shapes and drops the notice box */
function chatV2(o, state, open) {
  if (state === "approval") return shell(o, `${topT("wait")}<div class="scroll" data-end><div class="transcript">
      ${NOTIF()}<div class="g4">${stepsFolded()}</div><div class="g12">${MSG_FINDINGS}</div>
      <div class="bubble g20">${U_UNLOCK}</div><div class="g12">${stepsLiveApproval()}</div></div></div>
      ${composerT(o, { busy: true, waiting: true })}`);
  if (state === "steer") return shell(o, `${topT("run")}<div class="scroll" data-end><div class="transcript">
      <div class="g4">${MSG_FINDINGS}</div><div class="bubble g20">${U_UNLOCK}</div><div class="g12">${stepsLiveSteer(false)}</div><div class="g12">${MSG_STREAM}</div></div></div>
      <div class="stack">${statusStackRows()}</div>${composerT(o, { busy: true, text: TYPED, queued: true })}`);
  return shell(o, `${topT("idle")}<div class="scroll" data-end><div class="transcript">
      ${MSG_FINDINGS}<div class="bubble g20">${esc(U_DONE)}</div><div class="g12">${stepsDone(open)}</div><div class="g12">${MSG_DONE}</div></div></div>
      ${composerT(o, { busy: false })}`);
}

/* ============================ A — conservative: v2 Home C, de-boxed ============================ */
function homeA() {
  const on = barOn();
  const card = (k, kind) => {
    const top = kind === "run" ? `<span class="spin"></span><span class="live">${T("running")}</span>`
      : kind === "wait" ? `<span class="err" style="display:inline-flex;gap:4px;align-items:center">${I("front_hand", "s16")}${T("needs_approval")}</span>` : "";
    return `<div class="lcard" data-go="chat" role="button" tabindex="0"><div class="top">${top}<span class="tm num">${kind === "idle" ? "14:31" : T("now")}</span></div>
      <div class="t">${esc(SESS[k].t)}</div><div class="foot">${T("msgs", SESS[k].n)}</div></div>`;
  };
  const led = k => `<div class="ledger" data-go="chat" role="button" tabindex="0"><div class="tm">${sessTime(k)}</div><div class="t ell">${esc(SESS[k].t)}</div></div>`;
  const icons = on ? "" : `<button class="sq ghost" aria-label="${T("search")}">${I("search")}</button><button class="sq ghost" aria-label="${T("more")}">${I("more_vert")}</button>`;
  return shell("a", `
  <header class="bighead"><div class="tt">${words()}
    <div class="pcline"><button class="nm" aria-label="${T("pc_switch")}">${PC.name}${I("arrow_drop_down")}</button><span>· ${T("via_ts")}</span></div></div>
    ${icons}${avatarBtn()}</header>
  <div class="scroll">
    <div class="blk pcblk"><div style="display:flex;gap:8px;align-items:flex-start">${meters()}${I("expand_more", "muted")}</div><div class="limrow">${limitBars()}</div></div>
    <div class="sec">${T("live_now")}</div>
    <div class="cards">${card("aristotle", "run")}${card("s10", approvalOnHome() ? "wait" : "idle")}</div>
    <div class="sec">${I("push_pin", "s16")}${T("pinned")}</div>${led("bkm")}
    <div class="sec">${T("today_d")}</div>${TODAY.map(led).join("")}
    <div class="sec">${T("yday_d")}</div>${YDAY.map(led).join("")}
    <div class="sec">${T("earlier")}</div>${EARLIER.map(led).join("")}
    <div style="height:${on ? 88 : 80}px"></div>
  </div>
  ${on ? `<nav class="fbar" aria-label="Session list actions"><button class="it" aria-label="${T("search")}">${I("search")}</button><button class="it" aria-label="${T("scheduled")}">${I("schedule")}</button>
    <button class="it" aria-label="${T("more")}">${I("more_vert")}</button><button class="it new" data-go="chat" aria-label="${T("new_chat")}">${I("add")}</button></nav>`
    : `<button class="newfab" data-go="chat" aria-label="${T("new_chat")}">${I("add")}</button>`}`);
}

/* ============================ B — strong fit: a few large blocks ============================ */
const tabsBar = () => `<nav class="fbar" aria-label="Home"><button class="it on" aria-label="${T("chats")}" aria-current="page">${I("forum")}</button>
  <button class="it" aria-label="${T("stocks")}">${I("candlestick_chart")}</button><button class="it" aria-label="${T("scheduled")}">${I("schedule")}</button>
  <button class="it" aria-label="${T("more")}">${I("more_horiz")}</button></nav>`;
function headBC() {
  const on = barOn();
  return `<header class="head"><div class="tt">${on ? `<div class="hdtitle">${T("chats")}</div>` : words()}</div>
    <button class="sq" aria-label="${T("search")}">${I("search")}</button>${on ? "" : `<button class="sq" aria-label="${T("more")}">${I("more_horiz")}</button>`}${avatarBtn()}</header>`;
}
function liveRowB(k, kind) {
  const s = kind === "run" ? `<span class="spin"></span><span class="live">${T("running")}</span><span class="n">· ${T("msgs", SESS[k].n)}</span>`
    : kind === "wait" ? `${I("front_hand", "s16 err")}<span class="err">${T("needs_approval")}</span><span class="n">· ${T("msgs", SESS[k].n)}</span>`
    : `<span class="n">${T("msgs", SESS[k].n)}</span>`;
  return `<div class="lrow" data-go="chat" role="button" tabindex="0"><div class="tx"><div class="s">${s}</div><div class="t ell">${esc(SESS[k].t)}</div></div><span class="tm">${kind === "idle" ? "14:31" : T("now")}</span></div>`;
}
function homeB() {
  const hr = k => `<div class="hr" data-go="chat" role="button" tabindex="0"><span class="tm">${sessTime(k)}</span><span class="t ell">${esc(SESS[k].t)}</span></div>`;
  const dl = (t, pin) => `<div class="dl lbl-m">${pin ? I("push_pin", "s14") : ""}${t}</div>`;
  return shell("b", `${headBC()}
  <div class="scroll"><div class="stack6">
    <section class="blk pc" aria-label="PC">
      <div class="r1"><div class="tt"><button class="name" aria-label="${T("pc_switch")}">${PC.name}${I("arrow_drop_down")}</button><div class="via">${T("via_ts")}</div></div>
        <button class="sq ghost" style="margin:0 -8px 0 0" aria-label="PC details">${I("expand_more")}</button></div>
      ${meters()}
      <div class="lim"><span class="lbl-m">${T("limits")}</span><div class="lv">${LIMITS.map(([k, p]) => `<span>${T(k)} <b>${p}%</b></span>`).join("")}</div></div>
      <button class="btn filled big w" data-go="chat">${I("edit_square")}${T("new_chat")}</button>
    </section>
    <section class="blk"><div class="bh"><span class="lbl-m">${T("live_now")}</span><button class="linkbtn">${T("see_all")}</button></div>
      ${liveRowB("aristotle", "run")}${liveRowB("s10", approvalOnHome() ? "wait" : "idle")}</section>
    <section class="blk hist">
      ${dl(T("pinned"), true)}${hr("bkm")}
      ${dl(T("today_d"))}${TODAY.map(hr).join("")}
      ${dl(T("yday_d"))}${YDAY.map(hr).join("")}
      ${dl(T("earlier"))}${EARLIER.map(hr).join("")}
    </section>
    <div class="endpad" style="height:${barOn() ? 84 : 12}px"></div>
  </div></div>
  ${barOn() ? tabsBar() : ""}`);
}

/* ============================ C — divergent: editorial, one hero block ============================ */
function homeC() {
  const on = barOn();
  const er = k => `<div class="er" data-go="chat" role="button" tabindex="0"><div class="tm">${sessTime(k)}</div><div class="t ell">${esc(SESS[k].t)}</div></div>`;
  const day = (t, dt, pin) => `<div class="day">${pin ? I("push_pin") : ""}<span class="d">${t}</span>${dt ? `<span class="dt">${dt}</span>` : ""}</div>`;
  const wait = approvalOnHome();
  return shell("c", `${headBC()}
  <div class="pcl"><div class="pcline"><button class="nm" aria-label="${T("pc_switch")}">${PC.name}${I("arrow_drop_down")}</button><span>· ${T("via_ts")}</span></div>
    <button class="pcm" style="width:100%" aria-label="PC status"><span>${T("battery")} <b>${PC.battery}%</b></span><span>${T("cpu")} <b>${PC.cpu}%</b></span><span>${T("ram")} <b>${PC.ramUsed} / ${PC.ramTotal}</b> GB</span>${I("expand_more")}</button>
    <button class="pcm lim" style="width:100%" aria-label="${T("limits")}">${LIMITS.map(([k, p]) => `<span>${T(k)} <b>${p}%</b></span>`).join("")}${I("expand_more")}</button></div>
  <div class="scroll">
    <section class="blk hero" data-go="chat" role="button" tabindex="0">
      <div class="hh"><span class="lbl-m">${T("live_now")} · 2</span><button class="linkbtn">${T("see_all")}</button></div>
      <div class="st"><span class="spin"></span><span class="live">${T("running")}</span></div>
      <div class="big">${esc(SESS.aristotle.t)}</div>
      <div class="meta">${T("msgs", SESS.aristotle.n)} · ${T("now")}</div>
      <div class="second"><div class="tx"><div class="s">${wait ? `${I("front_hand", "s16 err")}<span class="err">${T("needs_approval")}</span>` : `<span class="muted" style="font-weight:400">${T("msgs", SESS.s10.n)}</span>`}</div>
        <div class="t ell">${esc(SESS.s10.t)}</div></div><span class="tm">${wait ? T("now") : "14:31"}</span></div>
    </section>
    ${day(T("pinned_short"), "", true)}${er("bkm")}
    ${day(T("today"), T("tue8"))}${TODAY.map(er).join("")}
    ${day(T("yesterday"), T("mon7"))}${YDAY.map(er).join("")}
    ${day(T("earlier"))}${EARLIER.map(er).join("")}
    <div class="endpad" style="height:${on ? 84 : 12}px"></div>
  </div>
  ${on ? `<div class="fbar-wrap">${tabsBar()}<button class="newsq" data-go="chat" aria-label="${T("new_chat")}">${I("edit_square")}</button></div>`
    : `<div class="bigzone"><button class="btn filled big w" data-go="chat">${I("edit_square")}${T("new_chat")}</button></div>`}`);
}

/* ============================ Chat B / C (v3) ============================ */
function topV3() {
  return `<header class="ctop"><button class="sq" data-go="home" aria-label="${T("back")}">${I("arrow_back")}</button>
    <div class="tt"><div class="ctitle ell">${esc(SESS.aristotle.t)}</div>
      <button class="model" aria-label="Model and reasoning: ${MODEL} · ${EFFORT}"><span class="pmark" aria-hidden="true">P</span><span>${PROFILE} ·</span><span class="mono ell">${MODEL} · ${EFFORT}</span>${I("expand_more")}</button></div></header>`;
}
function v3Field({ busy, text = "" }) {
  const add = `<button class="ghost" aria-label="Attach">${I("add")}</button>`;
  const trail = busy && text ? `<button class="sqb stop" aria-label="${T("stop")}">${I("stop", "fill")}</button><button class="btn tonal">${T("queue")}</button><button class="btn filled">${T("steer")}</button>`
    : busy ? `<button class="sqb stop" aria-label="${T("stop")}">${I("stop", "fill")}</button>` : `<button class="sqb send off" aria-label="${T("send")}">${I("arrow_upward")}</button>`;
  return `<div class="ta${text ? " has" : ""}">${text ? esc(text) + '<span class="caret"></span>' : T("placeholder")}</div><div class="acts">${add}<span class="sp"></span>${trail}</div>`;
}
const queuedRow = () => `<div class="queued"><span class="k">${T("queued", 1)}</span><span class="ell" style="flex:1">${QUEUED_TEXT}</span><button class="x" aria-label="Remove">${I("close", "s20")}</button></div>`;
function approvalBody(withHead) {
  return `${withHead ? `<div class="apr-h err">${I("front_hand")}<span>${T("needs_approval")}</span><span class="w">${T("waits", "4:32")}</span></div>` : ""}
    <div class="apr-t">${T("run_this")}</div><div class="cmd">rm -rf android/app/build</div>
    <div class="apr-r">${T("reason")}: recursive delete</div>
    <div class="apr-b"><button class="btn outl-err big grow">${T("deny")}</button><button class="btn filled big grow">${T("allow_once")}</button></div>
    <div class="apr-m"><button class="btn text">${T("for_session")}</button><button class="btn text">${T("always")}</button></div>`;
}
function transcriptV3(o, state, open) {
  const user = t => o === "c" ? `<div class="prompt g28"><span class="who">${T("you")}</span>${esc(t)}</div>` : `<div class="bubble g20">${esc(t)}</div>`;
  if (state === "approval") return `${NOTIF()}<div class="g4">${stepsFolded()}</div><div class="g12">${MSG_FINDINGS}</div>${user(U_UNLOCK)}<div class="g12">${stepsLiveApproval()}</div>`;
  if (state === "steer") return `<div class="g4">${MSG_FINDINGS}</div>${user(U_UNLOCK)}<div class="g12">${stepsLiveSteer(false)}</div><div class="g12">${MSG_STREAM}</div>`;
  return `${MSG_FINDINGS}${user(U_DONE)}<div class="g12">${stepsDone(open)}</div><div class="g12">${MSG_DONE}</div>`;
}
function chatB(state, open) {
  let dock;
  if (state === "approval") dock = `<section class="blk appr">${approvalBody(true)}</section><div class="blk comp">${v3Field({ busy: true })}</div>`;
  else if (state === "steer") dock = `<section class="blk stk"><div class="shead live">${I("expand_more", "chev")}<span class="lbl">${T("running_step", 8)}</span><span class="spin"></span><button class="see">${T("see_all")}</button></div>
      ${statusStackRows().replace(/<div class="shead live">.*?<\/div>/s, `<div class="shead">${I("expand_more", "chev")}<span class="lbl">${T("subagents", 2)}</span></div>`)}</section>
    <div class="blk comp">${queuedRow()}${v3Field({ busy: true, text: TYPED })}<div class="hint" style="padding:6px 12px 8px">${T("steer_hint")}</div></div>`;
  else dock = `<div class="blk comp">${v3Field({ busy: false })}</div>`;
  return shell("b", `${topV3()}<div class="scroll" data-end><div class="transcript">${transcriptV3("b", state, open)}</div></div><div class="dock">${dock}</div>`);
}
function chatC(state, open) {
  let inner;
  if (state === "approval") inner = `<div class="dh err">${I("front_hand", "s18")}<span>${T("needs_approval")}</span><span class="r num" style="font-weight:400">${T("waits", "4:32")}</span></div>
      <div class="appr">${approvalBody(false)}</div><div class="field">${v3Field({ busy: true })}</div>`;
  else if (state === "steer") inner = `<div class="dh"><span class="spin"></span><span class="live">${T("running_step", 8)}</span><button class="r">${T("subagents", 2)} · ${T("background", 1)}${I("expand_less")}</button></div>
      ${statusStackRows().replace(/<div class="shead live">.*?<\/div>/s, "").replace(/<div class="shead">.*?<\/div>/s, "")}
      ${queuedRow()}<div class="field">${v3Field({ busy: true, text: TYPED })}</div><div class="hint" style="padding:6px 12px 6px">${T("steer_hint")}</div>`;
  else inner = `<div class="field" style="background:transparent;margin:0">${v3Field({ busy: false })}</div>`;
  return shell("c", `${topV3()}<div class="scroll" data-end><div class="transcript">${transcriptV3("c", state, open)}</div></div><div class="dock">${inner}</div>`);
}

/* ============================ registry ============================ */
const HOMES = { t: homeT, a: homeA, b: homeB, c: homeC };
function chat(o, state, open) {
  if (o === "b") return chatB(state, open);
  if (o === "c") return chatC(state, open);
  return chatV2(o, state, open);
}
