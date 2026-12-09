/* ============================ board: groups, phones, tweaks, the clickable path ============================ */
const OPTS = {
  home: [
    { o: "t", h: "Today — v2 Home C as built", rec: false, li: [
      "Q75 Home C + Q92 title words + Q161 PC chip + Q79 status card + Q83 limits row, drawn from the app's code (<code>SessionsScreen.kt</code>).",
      "Above the first history row sit six separate surfaces: words, outlined chip, PC card, limits card, live cards, and a full-width bottom app bar with a FAB.",
      "Live cards show what the relay lists: Running and the message count (no step number, no approval state)."] },
    { o: "a", h: "A — Conservative: Tidy v2", rec: false, li: [
      "Same order as today. PC card and limits merge into one block; the PC chip loses its outline; live cards sit 6 dp apart with Literata 400 titles.",
      "The bottom app bar becomes a floating opaque bar (no shadow); New chat is its filled square.",
      "Removes: the chip outline, one card, the full-width bar slab, the tonal FAB. Low build cost, smallest visual change."] },
    { o: "b", h: "B — Strong fit: a few large blocks", rec: true, li: [
      "Three blocks 6 dp apart on the near-black (dark) / parchment (light) base: PC (its name is the headline, meters, limits, New chat), Live now, History.",
      "One big Literata 400 title; quiet 12 sp secondary text; New chat is the one high-contrast filled button. Floating bar: Chats / Stocks / Scheduled / More, active item a filled square.",
      "Removes: PC chip, separate limits card, the live-cards row, FAB, section headers floating on the page, the bar slab."] },
    { o: "c", h: "C — Divergent: editorial, one hero", rec: false, li: [
      "No list containers. The PC is two lines of text under the title; one hero block holds the live work with the running chat's title at 26 sp Literata.",
      "History reads like a journal: Literata day headings, time above each title, no rows, no lines. New chat is a filled square beside the floating bar.",
      "Removes: every card but one (PC card, limits card, live cards, history surface). Risk: the PC meters become text only (TD3 option C, which you did not pick in v2)."] },
  ],
  chat: [
    { o: "t", h: "Today — v2 chat as built", rec: false, li: [
      "Top bar (back, title, status · profile), notice card, “N steps” lines, bubbles, status stack block, floating composer with the model chip (<code>ChatScreen.kt</code>, <code>Composer.kt</code>, <code>StatusStack.kt</code>).",
      "An approval shows as a red chip above the composer; the sheet (Q41) opens from it.",
      "Three states per option: waiting for approval · busy while typing (Stop / Queue / Steer) · done with steps opened and a code block."] },
    { o: "a", h: "A — Conservative: Tidy v2", rec: false, li: [
      "Same structure and controls as today; radii follow the Corners and Block tweaks.",
      "The subagent notice loses its box (one quiet line); status stack and composer take the block radius.",
      "Removes: one container per notice. Everything else stays where the user knows it."] },
    { o: "b", h: "B — Strong fit: blocks at the bottom", rec: true, li: [
      "Square back button; title + profile + model in the top bar (the model chip leaves the composer).",
      "The approval docks above the composer as a block: big question, command, Deny / Allow once in thumb reach; For this session / Always allow below. The live line and the status stack share one block.",
      "Removes: the waiting chip, the model chip, the notice box; the composer is one block. The transcript itself has no container except steps, code and your bubble."] },
    { o: "c", h: "C — Divergent: document + one dock", rec: false, li: [
      "Your prompts become Literata headlines (no bubbles), Hermes answers below in Atkinson: a chat that reads like a document.",
      "Every control lives in one dock block: live line, subagents and background, the approval, the field.",
      "Removes: bubbles, the waiting chip, the model chip, the separate status stack. Risk: long prompts as 20 sp serif headlines (cap at 6 lines + “Show more”)."] },
  ],
};
const CHAT_STATES = [["approval", "Waiting for approval"], ["steer", "Busy, typing: Stop · Queue · Steer"], ["done", "Done: steps opened, code block"]];

function screenFor(p) {
  if (p.kind === "home") return HOMES[p.o]();
  return chat(p.o, p.state, p.open === "1");
}
function phoneHtml(p, mode) {
  return `<div class="phone" data-mode="${mode}" data-o="${p.o}" data-kind="${p.kind}" data-state="${p.state || ""}" data-open="${p.open || ""}" data-board-o="${p.o}">${screenFor(p)}</div>`;
}
function figure(p, mode, cap) {
  return `<figure class="shot" data-mode="${mode}" data-shot="${p.kind}-${p.o}${p.state ? "-" + p.state : ""}-${mode}">${phoneHtml(p, mode)}<figcaption><b>${mode === "light" ? "Light" : "Dark"}</b> · ${cap}</figcaption></figure>`;
}
function optHead(x) {
  return `<h3>${x.h}${x.rec ? '<span class="rec">RECOMMENDED</span>' : ""}</h3><ul>${x.li.map(l => `<li>${l}</li>`).join("")}</ul>`;
}
function renderBoard() {
  const modes = ["light", "dark"];
  const home = OPTS.home.map(x => `<div class="opt" id="home-${x.o}">${optHead(x)}<div class="row">
      ${modes.map(m => figure({ kind: "home", o: x.o }, m, "Home")).join("")}</div></div>`).join("");
  const chats = OPTS.chat.map(x => `<div class="opt" id="chat-${x.o}">${optHead(x)}<div class="row">
      ${modes.map(m => CHAT_STATES.map(([s, cap]) => figure({ kind: "chat", o: x.o, state: s, open: s === "done" ? "1" : "" }, m, cap)).join("")).join("")}</div></div>`).join("");
  document.getElementById("board").innerHTML =
    `<section class="group"><h2>1 · Home</h2><p>Same content in every column: the Chats / Stocks title words (Q92), the PC chip and status (Q161),
      the profile avatar (Q76), live sessions, history by day, New chat, the PC status card (Q78/Q79) and the Claude limits (Q83).
      Options differ in composition, not colour. Tap a session or New chat to open a chat; Back returns.</p>${home}</section>
     <section class="group"><h2>2 · Chat</h2><p>Real states: your message, Hermes' Markdown with a code block, the “N steps” line and its opened rows,
      a running turn (verdigris), an approval, the composer idle and busy (Stop / Queue / Steer), the status stack (N Subagents / N Background),
      top bar with title and model. Tap a steps line to open or close it; Back returns to that column's Home.</p>${chats}</section>`;
}
function protoMode() { return document.body.dataset.theme === "dark" ? "dark" : "light"; }
function renderProto(kind = "home") {
  const b = document.body.dataset;
  const p = kind === "home" ? { kind: "home", o: b.home } : { kind: "chat", o: b.chat, state: "done", open: "" };
  document.getElementById("protoPhone").innerHTML = phoneHtml(p, protoMode());
  document.querySelector("#protoPhone .phone").dataset.proto = "1";
  settle(document.getElementById("protoPhone"));
}
function settle(root) {
  // A transcript opens at its end, as the app does; a board phone that shows opened steps scrolls them into view instead.
  root.querySelectorAll("[data-end]").forEach(s => {
    s.scrollTop = s.scrollHeight;
    const a = s.querySelector("[data-anchor]");
    if (a) s.scrollTop += a.getBoundingClientRect().top - s.getBoundingClientRect().top - 8;
  });
}
function render() {
  renderBoard();
  renderProto();
  settle(document);
  syncTweaks();
}

/* phone-level navigation: Home → chat (done, steps closed) → expand steps → back */
document.addEventListener("click", e => {
  const tog = e.target.closest("[data-toggle]");
  if (tog) {
    const w = tog.closest(".stepwrap");
    w.classList.toggle("open");
    tog.setAttribute("aria-expanded", w.classList.contains("open"));
    return;
  }
  const go = e.target.closest("[data-go]");
  if (!go) return;
  const phone = go.closest(".phone");
  if (!phone) return;
  const b = document.body.dataset;
  const proto = phone.dataset.proto === "1";
  let p;
  if (go.dataset.go === "chat") p = { kind: "chat", o: proto ? b.chat : phone.dataset.boardO, state: "done", open: "" };
  else p = { kind: "home", o: proto ? b.home : phone.dataset.boardO };
  phone.dataset.kind = p.kind; phone.dataset.o = p.o; phone.dataset.state = p.state || ""; phone.dataset.open = "";
  phone.innerHTML = screenFor(p);
  settle(phone);
});
document.addEventListener("keydown", e => {
  if ((e.key === "Enter" || e.key === " ") && e.target.matches("[role=button][data-go]")) { e.preventDefault(); e.target.click(); }
});

/* tweaks */
const DEFAULTS = { view: "board", theme: "both", home: "b", chat: "b", lang: "en", corners: "soft", radius: "28", homebar: "on", waiting: "on", bar: "shown" };
function syncTweaks() {
  document.querySelectorAll("[data-tweak]").forEach(g => g.querySelectorAll("button").forEach(btn =>
    btn.setAttribute("aria-pressed", document.body.dataset[g.dataset.tweak] === btn.dataset.v)));
}
function setTweak(k, v) {
  document.body.dataset[k] = v;
  try { localStorage.setItem("aristotle-v3-" + k, v); } catch (_) {}
  if (k === "bar") { syncTweaks(); return; }
  document.documentElement.lang = document.body.dataset.lang;
  render();
}
document.querySelectorAll("[data-tweak]").forEach(g => g.addEventListener("click", e => {
  const btn = e.target.closest("button[data-v]");
  if (btn) setTweak(g.dataset.tweak, btn.dataset.v);
}));
document.getElementById("hideBar").addEventListener("click", () => setTweak("bar", "hidden"));
document.getElementById("showBar").addEventListener("click", () => setTweak("bar", "shown"));
document.getElementById("toHome").addEventListener("click", () => renderProto("home"));

const params = new URLSearchParams(location.search);
Object.entries(DEFAULTS).forEach(([k, v]) => {
  let saved = null;
  try { saved = localStorage.getItem("aristotle-v3-" + k); } catch (_) {}
  document.body.dataset[k] = params.get(k) || saved || v;
});
document.documentElement.lang = document.body.dataset.lang;
render();
if (document.fonts) document.fonts.ready.then(() => settle(document));
