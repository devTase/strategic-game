"use strict";
/* Reads the state of the game, fills the page and sends the orders of the player. The server decides everything. */
const PLAYER_COLOURS = [[255, 92, 154], [54, 214, 240], [255, 206, 74], [92, 230, 140], [255, 142, 66], [166, 138, 255]];
const MAPS = { tactical: Tactical, skyline: Skyline };
const SPEEDS = [0, 1, 3, 10, 30];
const SIDE = 252;
const TOAST_MILLIS = 5000;
const $ = selector => document.querySelector(selector);

let City = Tactical, state, slots = new Map(), longest = new Map(), lastSpeed = 1, toastTimer;
/** A district or the base of a player: { district: id } or { base: id }. */
let selected = {};
let sentRequests = 0, shownRequest = 0;

const colourOf = id => PLAYER_COLOURS[slots.get(id)];
const ownerColour = id => id < 0 ? null : `rgb(${colourOf(id).join(" ")})`;
const nameOf = id => state.players.find(p => p.id === id)?.name;

/** This player is always the first one, so its colour and its platform never change. */
function seat() {
  const ids = state.players.map(p => p.id).sort((a, b) => a - b).filter(id => id !== state.me.id);
  slots = new Map([state.me.id, ...ids].map((id, i) => [id, i]));
  document.documentElement.style.setProperty("--mine", ownerColour(state.me.id));
}

function choose(next) {
  if (!state.base) return;
  isTrading = false;
  if (next.base === state.me.id) { selected = {}; if (!open) return toggle("build"); }
  else selected = next.district === selected.district && next.base === selected.base ? {} : next;
  show();
}

function useMap(name) {
  if (City === MAPS[name]) return;
  City.stop();
  City = MAPS[name];
  City.start($("#city"));
  show();
}

// --- Parts of the page ---

function showHeader() {
  patch($("#me"), h("strong", {}, state.me.name, state.living?.stars > 0 && h("em", {}, "★".repeat(Math.min(5, state.living.stars)) + (state.living.stars > 5 ? "+" : ""))), h("span", {}, `Phase ${state.me.phase}, ${state.me.phaseName}`));
  patch($("#resources"), state.resources.map(r => h("li", { title: r.name, class: r.unlockPhase ? "locked" : "" }, icon(r.code, r.name),
    h("b", {}, r.unlockPhase ? "–" : short(r.amount)),
    h("span", { class: r.perMinute < 0 ? "falling" : "" }, r.unlockPhase ? "Phase " + r.unlockPhase : (r.perMinute < 0 ? "−" : "+") + rate(Math.abs(r.perMinute)).join("")),
    h("i", { width: 100 * Math.min(1, r.amount / r.cap) + "%" }))));
  patch($("#time"), state.living ? purse() : [h("output", { title: state.endTick ? "The match ends at " + clock(state.endTick) : null }, clock(state.tick)),
    h("div", { class: "choices", role: "group", "aria-label": "Speed" }, SPEEDS.map(speed => h("button", {
      "aria-pressed": String(speed === state.speed), title: speed ? null : "P", onclick: () => act("speed", speed),
    }, speed ? speed + "×" : "Pause")))],
    h("button", { class: "do plain sound", title: Sound.isOn ? "Turn the sound off" : "Turn the sound on", onclick: () => { Sound.toggle(); show(); } }, icon(Sound.isOn ? "sound" : "silence", Sound.isOn ? "Sound on" : "Sound off")),
    h("button", { class: "do plain", title: state.living ? "Your city continues without you" : "The match is saved", onclick: () => act("leave") }, "Leave"));
}

function showLabels() {
  patch($("#labels"), state.districts.map((d, i) => h("button", { key: "d" + d.id, owner: ownerColour(d.owner), "aria-pressed": String(selected.district === d.id), onclick: () => choose({ district: d.id }) }, d.name)),
    state.players.map(p => h("button", { key: "p" + p.id, class: "base", owner: ownerColour(p.id), "aria-pressed": String(selected.base === p.id), onclick: () => choose({ base: p.id }) }, p.name)));
  const labels = $("#labels").children;
  state.districts.forEach((_, i) => place(labels[i], City.labelOf(i)));
  state.players.forEach((p, i) => place(labels[state.districts.length + i], City.labelOfBase(slots.get(p.id))));
}

function place(element, [x, y]) {
  element.style.left = x + "px";
  element.style.top = y + "px";
}

function showSide() {
  patch($("#maps"), Object.keys(MAPS).map(name => h("button", { "aria-pressed": String(City === MAPS[name]), title: "M", onclick: () => useMap(name) }, name[0].toUpperCase() + name.slice(1))));
  patch($("#standings"), h("ol", {}, state.players.map(p => h("li", { key: p.id, class: p.id === state.me.id ? "me" : "", owner: ownerColour(p.id) },
    h("button", { onclick: () => choose({ base: p.id }) }, h("b", { class: state.living && p.online && p.id !== state.me.id ? "online" : "" }, p.name), h("em", {}, p.score), h("small", {}, (p.stars ? "★" + p.stars + " " : "") + `Phase ${p.phase}, ${plural(p.districts, "district")}`))))));
  patch($("#news"), h("ol", {}, state.news.map(n => h("li", {}, h("time", {}, when(n.tick)), h("span", {}, plain(n.text))))));
  const district = state.districts[selected.district], rival = state.players.find(p => p.id === selected.base);
  const target = $("#target");
  target.hidden = !district && !rival;
  if (target.hidden) return;
  assign(target, { owner: ownerColour(rival ? rival.id : district.owner) });
  patch(target, h("div", { key: rival ? "p" + rival.id : "d" + district.id }, rival ? rivalPanel(rival) : districtPanel(district)));
}

function showAlert() {
  const threat = state.armies.find(a => a.attacker), alert = $("#alert");
  const danger = threat || !state.living && state.dominator && state.dominator !== state.me.name || state.base.hungry;
  alert.classList.toggle("danger", Boolean(danger));
  alert.textContent = state.end ? "" : threat ? `${threat.attacker} attacks ${threat.district < 0 ? "your base" : state.districts[threat.district].name} in ${left(threat.ticks)}`
      + (threat.power > 0 ? `, strength ${threat.power} against your ${state.me.defence}` : "")
    : state.living && state.dominator ? `${state.dominator === state.me.name ? "You control" : state.dominator + " controls"} the city`
    : state.dominator ? `${state.dominator === state.me.name ? "You win" : state.dominator + " wins"} by domination in ${clock(state.dominationTicks)}`
    : state.base.hungry ? "No energy. Send more of your crew to gather it."
    : state.living && state.me.shield && state.event ? `${state.event.name}: ${state.event.effect}, ${left(state.event.ticks)}`
    : state.event ? `${state.event.name}: ${state.event.effect}, ${left(state.event.ticks)}`
    : state.me.shield ? `Your base is protected for ${left(state.me.shield)}`
    : state.peaceTicks ? `The city is at peace for ${left(state.peaceTicks)}` : "";
}

function toast(text, ok) {
  clearTimeout(toastTimer);
  $("#toast").textContent = plain(text);
  $("#toast").classList.toggle("danger", !ok);
  if (text) toastTimer = setTimeout(() => toast("", true), TOAST_MILLIS);
}

function showQuestion() {
  const q = state.base.question ?? swapQuestion(), bar = $("#question");
  bar.hidden = !q || Boolean(state.end);
  if (q) patch(bar, h("p", {}, q.text), q.goods, price(q.cost), q.ticks > 0 && h("time", {}, left(q.ticks)),
    h("button", { key: q.id + "yes", class: "do", disabled: !canPay(q.cost), onclick: () => act("answer", q.id, "yes") }, "Yes"),
    h("button", { key: q.id + "no", class: "do plain", onclick: () => act("answer", q.id, "no") }, "No"));
}

function showGuide() {
  const parts = state.living ? storyCard() : guide(), card = $("#guide");
  card.hidden = !parts;
  if (parts) patch(card, parts);
}

/** Rings on the map and sounds for what changed since the last state. They stand on top of both maps. */
function showChanges(before) {
  if (!before?.base || !state.base || before.number !== state.number) return;
  state.districts.forEach((d, i) => { if (d.owner !== before.districts[i].owner && d.owner >= 0) ring(City.labelOf(i), d.owner); });
  for (const p of state.players) {
    const old = before.players.find(o => o.id === p.id);
    if (p.phase > old.phase || p.shield > old.shield + 5) ring(City.labelOfBase(slots.get(p.id)), p.id);
  }
  const isThreat = s => s.armies.some(a => a.attacker);
  const last = before.life.log[0], fresh = [];
  for (const n of state.life.log) { if (last && n.tick === last.tick && n.text === last.text) break; fresh.push(n.kind); }
  if (state.end && !before.end) Sound.play(state.end.won ? "won" : "lost");
  else if (isThreat(state) && !isThreat(before)) Sound.play("alarm");
  else if (state.me.phase > before.me.phase) Sound.play("phase");
  else if (fresh.includes("BAD")) Sound.play("bad");
  else if (fresh.includes("GOOD")) Sound.play("good");
}

function ring([x, y], owner) {
  const element = document.createElement("i");
  element.style.left = x + "px";
  element.style.top = y - 14 + "px";
  element.style.setProperty("--owner", ownerColour(owner));
  element.onanimationend = () => element.remove();
  $("#rings").append(element);
}

/** The size of the trip of an enemy is unknown, so the longest time that this page saw is its length. */
function armies() {
  const seen = new Map();
  const all = state.armies.map(a => {
    const key = [a.from, a.player, a.district, a.returning].join();
    seen.set(key, Math.max(a.ticks, longest.get(key) ?? 0));
    return { ...a, key, progress: a.progress ?? 1 - a.ticks / Math.max(1, seen.get(key)) };
  });
  longest = seen;
  return all;
}

function showCity() {
  const side = String(state.base && $("#board").clientWidth > 760 ? SIDE : 0), canvas = $("#city");
  if (canvas.dataset.side !== side) { canvas.dataset.side = side; City.resize(); }
  City.show({
    owners: state.districts.map(d => d.owner),
    bases: state.players.map(p => ({ id: p.id, slot: slots.get(p.id), phase: p.phase, selected: selected.base === p.id })).sort((a, b) => a.id - b.id),
    colours: Object.fromEntries(state.players.map(p => p.id).sort((a, b) => a - b).map(id => [id, colourOf(id)])),
    selected: selected.district ?? -1,
  });
  City.fly(armies());
  const boss = $("#boss"), isBoss = Boolean(state.living?.boss.here);
  boss.hidden = !isBoss;
  if (isBoss) { place(boss, City.placeOfBoss()); patch(boss, bossMark()); }
}

function show() {
  const inMatch = Boolean(state.base);
  document.body.classList.toggle("in-match", inMatch);
  document.body.classList.toggle("living", Boolean(state.living));
  if (!state.living) document.title = "Neon Rebellion";
  $("#start").hidden = inMatch;
  $("#end").hidden = !state.end;
  $("#panel").hidden = !inMatch || !open;
  if (inMatch) {
    showHeader(); showSide(); showAlert(); showQuestion(); showGuide();
    patch($("#dock"), dock());
    if (open) patch($("#panel"), h("div", { key: open + (state.living ? sub[open] ?? "" : "") }, state.living ? livingPanel() : PANELS[open]()));
    if (state.end) patch($("#end"), endScreen());
  } else {
    patch($("#start"), startScreen());
  }
  showCity(); showLabels(); Show.update();
}

// --- Connection ---

/** Answers can arrive in the wrong order. An old one must not hide the newest state. */
async function request(path, method) {
  const number = ++sentRequests, response = await fetch(path, { method });
  if (!response.ok) throw new Error("The game refused " + path);
  const next = await response.json();
  if (number < shownRequest) return;
  shownRequest = number;
  const isNew = state?.number !== next.number, before = state;
  state = next;
  if (isNew) {
    seat();
    selected = {}; wanted = {}; longest = new Map();
    Show.reset();
    open = next.living ? "today" : next.base ? "build" : ""; screen = next.start?.saved && !next.start.city ? "match" : "play"; lookAt = null;
    draft = next.start && { ...next.start.choice };
    toast("", true);
  }
  if (next.answer?.text) { toast(next.answer.text, next.answer.ok); Sound.play(next.answer.ok ? "order" : "refused"); }
  if (next.problem) toast(next.problem, false);
  if (next.speed) lastSpeed = next.speed;
  show();
  showChanges(before);
  if (next.living) Show.news(before);
}

const act = (...parts) => request("api/" + parts.map(encodeURIComponent).join("/"), "POST").catch(error => toast(error.message, false));

async function poll() {
  try {
    await request("api/city", "GET");
    document.body.classList.remove("offline");
  } catch (error) {
    console.error(error);
    document.body.classList.add("offline");
    $("#alert").className = "danger";
    $("#alert").textContent = "The game is closed. Start it again with ./play --web";
  }
  setTimeout(poll, 400);
}

City.start($("#city"));
$("#city").onclick = event => {
  if (!state) return;
  const slot = City.hitBase(event.offsetX, event.offsetY), player = state.players.find(p => slots.get(p.id) === slot);
  if (player) return choose({ base: player.id });
  const district = City.hit(event.offsetX, event.offsetY);
  choose(district < 0 ? {} : { district });
};
addEventListener("keydown", event => {
  if (!state?.base || event.repeat || event.metaKey || event.ctrlKey || event.altKey || event.target.matches("input:not([type=range])")) return;
  const key = event.key.toLowerCase(), tab = tabs()[Number(key) - 1];
  if (Show.isOpen()) { if (key === "escape" || key === "enter" || key === " ") { event.preventDefault(); Show.close(); } return; }
  if (tab) toggle(tab[0]);
  else if (key === "m") useMap(City === Skyline ? "tactical" : "skyline");
  else if (state.living) { if (key === "escape") { if (selected.district != null || selected.base != null) choose({}); else if (open) toggle(open); } }
  else if (key === "p") act("speed", state.speed ? 0 : lastSpeed);
  else if (key === "+" || key === "-") {
    const i = SPEEDS.indexOf(state.speed || lastSpeed) + (key === "+" ? 1 : -1);
    if (i >= 1 && i < SPEEDS.length) act("speed", SPEEDS[i]);
  } else if (key === "escape") { if (selected.district != null || selected.base != null) choose({}); else if (open) toggle(open); }
});
// The panels also change the size of the map, so this follows the map and not the window.
new ResizeObserver(() => { City.resize(); if (state) show(); }).observe($("#city"));
poll();
