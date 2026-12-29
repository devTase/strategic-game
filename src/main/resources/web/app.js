"use strict";
/* Reads the state of the match and fills the page. The server decides everything. */
const PLAYER_COLOURS = [[255, 92, 154], [54, 214, 240], [255, 206, 74], [92, 230, 140], [255, 142, 66], [166, 138, 255]];
const ICONS = {
  ENE: "M13 2 5 13h6l-1 9 8-12h-6z",
  DAT: "M4 6h16M4 12h10M4 18h16M18 12h2",
  CMP: "M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM12 2v4M12 18v4M2 12h4M18 12h4M5 5l3 3M16 16l3 3M19 5l-3 3M8 16l-3 3",
  CIR: "M7 7h10v10H7zM10 3v4M14 3v4M10 17v4M14 17v4M3 10h4M3 14h4M17 10h4M17 14h4",
  NAN: "M12 3l4 2.4v4.8L12 12.6 8 10.2V5.400zM7 12l4 2.400v4.800L7 21.500l-4-2.300v-4.800zM17 12l4 2.400v4.800l-4 2.300-4-2.300v-4.800z",
  QUA: "M12 10.500a1.500 1.500 0 1 0 0 3 1.500 1.500 0 0 0 0-3zM12 7c6 0 10 2.200 10 5s-4 5-10 5S2 14.800 2 12s4-5 10-5zM9.500 9.500c3-5.200 6.900-7.600 9.300-6.200s2.200 6-.8 11.200-7 7.600-9.400 6.200-2.100-6 .9-11.200z",
  CRY: "M12 2.500 20 7v10l-8 4.500L4 17V7zM9 9.500h4.500a1.800 1.800 0 0 1 0 3.600H9zM9 13.100h5a1.800 1.800 0 0 1 0 3.400H9z",
};
const $ = selector => document.querySelector(selector);
const clock = ticks => Math.floor(ticks / 60) + ":" + String(ticks % 60).padStart(2, "0");
const short = n => n < 10000 ? String(n) : Math.floor(n / 1000) + "k";
const signed = n => (n < 0 ? "−" : "+") + short(Math.abs(n));

const MAPS = { tactical: Tactical, skyline: Skyline };
let City = Tactical, state, selected = -1, slots = new Map(), longest = new Map();

function make(tag, text, className) {
  const element = document.createElement(tag);
  if (text !== undefined) element.textContent = text;
  if (className) element.className = className;
  return element;
}

const colourOf = id => PLAYER_COLOURS[slots.get(id)];
const paintOwner = (element, id) => id < 0 ? element.style.removeProperty("--owner") : element.style.setProperty("--owner", `rgb(${colourOf(id).join(" ")})`);
const nameOf = id => state.players.find(p => p.id === id)?.name;

/** This player is always the first one, so its colour and its platform never change. */
function seat() {
  const ids = state.players.map(p => p.id).sort((a, b) => a - b).filter(id => id !== state.me.id);
  slots = new Map([state.me.id, ...ids].map((id, i) => [id, i]));
  document.documentElement.style.setProperty("--mine", `rgb(${PLAYER_COLOURS[0].join(" ")})`);
}

// --- Parts of the page ---

function buildResources() {
  $("#resources").replaceChildren(...state.resources.map(r => {
    const item = make("li");
    item.title = r.name;
    const icon = document.createElementNS("http://www.w3.org/2000/svg", "svg"), path = document.createElementNS(icon.namespaceURI, "path");
    icon.setAttribute("viewBox", "0 0 24 24"); icon.setAttribute("role", "img"); icon.setAttribute("aria-label", r.name);
    path.setAttribute("d", ICONS[r.code]); icon.append(path);
    item.append(icon, make("b"), make("span"), make("i"));
    return item;
  }));
}

function showResources() {
  state.resources.forEach((r, i) => {
    const item = $("#resources").children[i], [, amount, rate, fill] = item.children;
    item.classList.toggle("locked", r.unlockPhase > 0);
    amount.textContent = r.unlockPhase ? "–" : short(r.amount);
    rate.textContent = r.unlockPhase ? "Phase " + r.unlockPhase : signed(r.perMinute) + "/min";
    rate.classList.toggle("falling", r.perMinute < 0);
    fill.style.width = 100 * Math.min(1, r.amount / r.cap) + "%";
  });
}

function buildSpeeds() {
  $("#speeds").replaceChildren(...[0, 1, 3, 10, 30].map(speed => {
    const button = make("button", speed ? speed + "×" : "Pause");
    button.onclick = () => fetch("api/speed/" + speed, { method: "POST" }).then(read);
    button.dataset.speed = speed;
    return button;
  }));
}

function showStandings() {
  $("#standings ol").replaceChildren(...state.players.map(p => {
    const item = make("li", undefined, p.id === state.me.id ? "me" : "");
    paintOwner(item, p.id);
    item.append(make("b", p.name), make("em", p.score), make("small", `Phase ${p.phase}, ${p.districts} ${p.districts === 1 ? "district" : "districts"}`));
    return item;
  }));
}

function buildLabels() {
  $("#labels").replaceChildren(...state.districts.map(d => {
    const button = make("button", d.name);
    button.onclick = () => choose(d.id);
    return button;
  }), ...state.players.map(() => make("span")));
}

function choose(id) {
  selected = selected === id ? -1 : id;
  show();
}

function useMap(name) {
  if (City === MAPS[name]) return;
  City.stop();
  City = MAPS[name];
  City.start($("#city"));
  for (const button of $("#maps").children) button.setAttribute("aria-pressed", button.dataset.map === name);
  if (state) show();
}

function showLabels() {
  const labels = $("#labels").children;
  state.districts.forEach((d, i) => {
    place(labels[i], City.labelOf(i));
    paintOwner(labels[i], d.owner);
    labels[i].setAttribute("aria-pressed", selected === d.id);
  });
  state.players.forEach((p, i) => {
    const label = labels[state.districts.length + i];
    label.textContent = p.name;
    paintOwner(label, p.id);
    place(label, City.labelOfBase(slots.get(p.id)));
  });
}

function place(element, [x, y]) {
  element.style.left = x + "px";
  element.style.top = y + "px";
}

function showDistrict() {
  const panel = $("#district"), d = state.districts[selected];
  panel.hidden = !d;
  if (!d) return;
  paintOwner(panel, d.owner);
  const facts = make("dl");
  for (const [name, value] of [["Income", `${d.perMinute} ${state.resources.find(r => r.code === d.resource).name.toLowerCase()}/min`], ["Defence", d.defence], ["Walls", d.walls + " of 3"]]) {
    facts.append(make("dt", name), make("dd", value));
  }
  panel.replaceChildren(make("h2", d.name), make("p", d.owner < 0 ? "Held by the corporations" : nameOf(d.owner) + (d.peace ? ", at peace with you" : "")), facts);
}

function showNews() {
  $("#news ol").replaceChildren(...state.news.map(n => {
    const item = make("li");
    item.append(make("time", clock(n.tick)), make("span", n.text));
    return item;
  }));
}

function showAlert() {
  const threat = state.armies.find(a => a.attacker), alert = $("#alert");
  const danger = threat || state.dominator;
  alert.classList.toggle("danger", Boolean(danger) && !state.winner);
  alert.textContent = state.winner ? state.winner + "."
    : threat ? `${threat.attacker} attacks ${threat.district < 0 ? "your base" : state.districts[threat.district].name} in ${clock(threat.ticks)}`
    : state.dominator ? `${state.dominator} controls the city in ${clock(state.dominationTicks)}`
    : state.event ? `${state.event.name}: ${state.event.effect}` : "";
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

function show() {
  City.show({
    owners: state.districts.map(d => d.owner),
    bases: state.players.map(p => ({ id: p.id, slot: slots.get(p.id), phase: p.phase })).sort((a, b) => a.id - b.id),
    colours: Object.fromEntries(state.players.map(p => p.id).sort((a, b) => a - b).map(id => [id, colourOf(id)])),
    selected,
  });
  City.fly(armies());
  const place = state.players.findIndex(p => p.id === state.me.id) + 1;
  $("#me strong").textContent = state.me.name;
  $("#me span").textContent = `Phase ${state.me.phase}, ${state.me.phaseName}`;
  $("#me").title = `Place ${place} of ${state.players.length}`;
  $("#clock").textContent = clock(state.tick);
  for (const button of $("#speeds").children) button.setAttribute("aria-pressed", Number(button.dataset.speed) === state.speed);
  showResources(); showStandings(); showLabels(); showDistrict(); showNews(); showAlert();
}

// --- Connection ---

async function read(response) {
  const next = await response.json();
  const isNew = !state || next.tick < state.tick || next.me.name !== state.me.name;
  state = next;
  if (isNew) { seat(); selected = -1; buildResources(); buildLabels(); }
  show();
}

async function poll() {
  try {
    await read(await fetch("api/city"));
  } catch {
    const alert = $("#alert");
    alert.className = "danger";
    alert.textContent = "The game is closed. Start it again with ./play --web";
  }
  setTimeout(poll, 400);
}

City.start($("#city"));
$("#city").onclick = event => { if (state) choose(City.hit(event.offsetX, event.offsetY)); };
for (const button of $("#maps").children) button.onclick = () => useMap(button.dataset.map);
addEventListener("keydown", event => {
  if (event.key.toLowerCase() === "m" && !event.repeat && !event.metaKey && !event.ctrlKey && !event.altKey) useMap(City === Skyline ? "tactical" : "skyline");
});
buildSpeeds();
// The header also changes the size of the map, so this follows the map and not the window.
new ResizeObserver(() => { City.resize(); if (state) showLabels(); }).observe($("#city"));
poll();
