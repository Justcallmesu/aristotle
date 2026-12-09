/* ---------------- visible UI copy: EN / ID from android/app/src/main/res/values(-in)/strings.xml ----------------
   Keys marked NEW are copy this board proposes (not in strings.xml yet); design-notes §7 lists them. */
const STR = {
  en: {
    chats:"Chats", stocks:"Stocks", live_now:"Live now", running:"Running", now:"now", pinned:"Pinned on this phone", pinned_short:"Pinned",
    today:"Today", yesterday:"Yesterday", earlier:"Earlier", today_d:"Today · Tue 8 Dec", yday_d:"Yesterday · Mon 7 Dec",
    tue8:"Tue 8 Dec", mon7:"Mon 7 Dec",
    new_chat:"New chat", via_ts:"via Tailscale", battery:"Battery", cpu:"CPU", ram:"RAM", msgs:n=>`${n} messages`,
    search:"Search sessions", scheduled:"Scheduled jobs", more:"More actions", see_all:"See all",
    needs_approval:"Needs your approval", running_step:n=>`Running · step ${n}`, steps:n=>`${n} steps`, steps_running:n=>`Running · ${n} steps`,
    failed:n=>`${n} failed`, thought:n=>`Thought for ${n} s`, placeholder:"Message Hermes", send:"Send", stop:"Stop", queue:"Queue", steer:"Steer",
    steer_hint:"Steer joins the running turn. Queue sends after it.", queued:n=>`Queued · ${n}`, subagents:n=>`${n} Subagents`, background:n=>`${n} Background`,
    waiting_chip:"Waiting for your approval", run_this:"Run this command?", deny:"Deny", allow_once:"Allow once", for_session:"For this session",
    always:"Always allow", reason:"Reason Hermes gave", waits:t=>`Waits ${t} more`, limits:"Claude limits", l_session:"Session", l_week:"Week",
    l_opus:"Opus", l_sonnet:"Sonnet", sub_running:"Running", back:"Back", model_fb:"Model", you:"You",
    pc_switch:"Switch PC", profile:"Hermes profile", failed_word:"Failed",
  },
  id: {
    chats:"Chat", stocks:"Saham", live_now:"Aktif sekarang", running:"Berjalan", now:"baru saja", pinned:"Disematkan di ponsel ini", pinned_short:"Disematkan",
    today:"Hari ini", yesterday:"Kemarin", earlier:"Sebelumnya", today_d:"Hari ini · Sel 8 Des", yday_d:"Kemarin · Sen 7 Des",
    tue8:"Sel 8 Des", mon7:"Sen 7 Des",
    new_chat:"Chat baru", via_ts:"lewat Tailscale", battery:"Baterai", cpu:"CPU", ram:"RAM", msgs:n=>`${n} pesan`,
    search:"Cari sesi", scheduled:"Tugas terjadwal", more:"Tindakan lainnya", see_all:"Lihat semua",
    needs_approval:"Perlu persetujuan Anda", running_step:n=>`Berjalan · langkah ${n}`, steps:n=>`${n} langkah`, steps_running:n=>`Berjalan · ${n} langkah`,
    failed:n=>`${n} gagal`, thought:n=>`Berpikir ${n} dtk`, placeholder:"Kirim pesan ke Hermes", send:"Kirim", stop:"Hentikan", queue:"Antrekan", steer:"Arahkan",
    steer_hint:"Arahkan: masuk ke giliran yang sedang berjalan. Antrekan: dikirim setelahnya.", queued:n=>`Antrean · ${n}`, subagents:n=>`${n} Subagen`, background:n=>`${n} Latar belakang`,
    waiting_chip:"Menunggu persetujuan Anda", run_this:"Jalankan perintah ini?", deny:"Tolak", allow_once:"Izinkan sekali", for_session:"Untuk sesi ini",
    always:"Selalu izinkan", reason:"Alasan dari Hermes", waits:t=>`Menunggu ${t} lagi`, limits:"Batas Claude", l_session:"Sesi", l_week:"Minggu",
    l_opus:"Opus", l_sonnet:"Sonnet", sub_running:"Berjalan", back:"Kembali", model_fb:"Model", you:"Anda" /* NEW */,
    pc_switch:"Ganti PC", profile:"Profil Hermes", failed_word:"Gagal",
  },
};
const T = (k, ...a) => { const v = (STR[document.body.dataset.lang] || STR.en)[k]; return typeof v === "function" ? v(...a) : v; };

/* ---------------- data: real titles from the pm profile, this project's chats, the PC card values (design-notes v2 §5.7) ----------------
   Sample values (not live readings): the Claude limits percentages. */
const SESS = {
  aristotle:{t:"Aristotles Android app for Hermes sessions",n:443},
  s10:{t:"Dry-run delegation plan for S10",n:6},
  bkm:{t:"Resume BKM FIFO costing ticket orchestration",date:"14 Oct"},
  hrd:{t:"Employee blacklist feature for HRD",time:"08:59"},
  fuelx:{t:"Fuel filling for contract vehicles exam",time:"08:50"},
  fuel3:{t:"Fuel filling for contract vehicles #3",time:"18:27"},
  fuel2:{t:"Fuel filling for contract vehicles #2",time:"18:19"},
  diesel:{t:"Move diesel between fuel tanks feature",time:"18:19"},
  fuel1:{t:"Fuel filling for contract vehicles",time:"18:12"},
  recv:{t:"Receive purchased diesel into fuel tanks",time:"18:05"},
  s09:{t:"Dry-run delegation plan for S09",time:"17:57"},
  commit:{t:"Commit R1, t4A and dispatch ticket 5",date:"12 Oct"},
};
const TODAY = ["hrd","fuelx"], YDAY = ["fuel3","fuel2","diesel","fuel1","recv","s09"], EARLIER = ["commit"];
const PC = {name:"little-boy", battery:58, cpu:27, ramUsed:"7.0", ramTotal:"11.5"};
const LIMITS = [["l_session",34],["l_week",61],["l_opus",12],["l_sonnet",8]];
const MODEL = "claude-opus-5-5", EFFORT = "Medium", PROFILE = "pm";

const I = (n, c = "") => `<span class="ms ${c}" aria-hidden="true">${n}</span>`;
const esc = s => String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;");
const bar = p => `<span class="lin" aria-hidden="true"><i style="flex-grow:${p}"></i><b style="flex-grow:${100 - p}"></b></span>`;
const statusbar = () => `<div class="statusbar"><span>14:44</span><span class="si">${I("signal_cellular_alt")}${I("wifi")}${I("battery_5_bar")}</span></div>`;
const shell = (opt, inner) => `<div class="screen ${opt === "t" ? "" : "v3 "}o-${opt}">${statusbar()}<div class="app">${inner}</div><div class="navbar"><i></i></div></div>`;
const approvalOnHome = () => document.body.dataset.waiting === "on";
