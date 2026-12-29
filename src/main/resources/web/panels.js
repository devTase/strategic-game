"use strict";
/* The parts of the page as descriptions: h() describes an element, and patch() changes only what is different. */
const SVG = "http://www.w3.org/2000/svg", DRAWN = ["svg", "path", "text", "circle"];
const ICONS = {
  ENE: "M13 2 5 13h6l-1 9 8-12h-6z",
  DAT: "M4 6h16M4 12h10M4 18h16M18 12h2",
  CMP: "M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM12 2v4M12 18v4M2 12h4M18 12h4M5 5l3 3M16 16l3 3M19 5l-3 3M8 16l-3 3",
  CIR: "M7 7h10v10H7zM10 3v4M14 3v4M10 17v4M14 17v4M3 10h4M3 14h4M17 10h4M17 14h4",
  NAN: "M12 3l4 2.400v4.800L12 12.600 8 10.200V5.400zM7 12l4 2.400v4.800L7 21.500l-4-2.300v-4.800zM17 12l4 2.400v4.800l-4 2.300-4-2.300v-4.800z",
  QUA: "M12 10.500a1.500 1.500 0 1 0 0 3 1.500 1.500 0 0 0 0-3zM12 7c6 0 10 2.200 10 5s-4 5-10 5S2 14.800 2 12s4-5 10-5zM9.500 9.500c3-5.200 6.900-7.600 9.300-6.200s2.200 6-.8 11.200-7 7.600-9.400 6.200-2.100-6 .9-11.200z",
  CRY: "M12 2.500 20 7v10l-8 4.500L4 17V7zM9 9.500h4.500a1.800 1.800 0 0 1 0 3.600H9zM9 13.100h5a1.800 1.800 0 0 1 0 3.400H9z",
};

ICONS.sound = "M4 9v6h4l5 4V5L8 9zM16 9c1.500 1.500 1.500 4.500 0 6M18.500 6.500c3 3 3 8 0 11";
ICONS.silence = "M4 9v6h4l5 4V5L8 9zM16.500 9.500l5 5M21.500 9.500l-5 5";

const h = (tag, props, ...children) => ({ tag, props: props ?? {}, children: children.flat(9).filter(c => c != null && c !== false && c !== "") });

/** Keeps the elements that are there, so a click or a slider is safe while the match changes the page. */
function patch(parent, ...nodes) {
  nodes = nodes.flat(9).filter(c => c != null && c !== false && c !== "");
  nodes.forEach((node, i) => {
    let element = parent.childNodes[i];
    if (typeof node !== "object") {
      if (element?.nodeType === 3) { if (element.data !== String(node)) element.data = node; }
      else if (element) element.replaceWith(String(node)); else parent.append(String(node));
      return;
    }
    if (element?.localName !== node.tag || element.key !== node.props.key) {
      const fresh = DRAWN.includes(node.tag) ? document.createElementNS(SVG, node.tag) : document.createElement(node.tag);
      if (element) element.replaceWith(fresh); else parent.append(fresh);
      element = fresh;
    }
    assign(element, node.props);
    patch(element, node.children);
  });
  while (parent.childNodes.length > nodes.length) parent.lastChild.remove();
}

function assign(element, props) {
  const before = element.known ?? {};
  for (const name of Object.keys(before)) if (!(name in props)) set(element, name, null);
  for (const [name, value] of Object.entries(props)) if (before[name] !== value || name === "value") set(element, name, value);
  element.known = props;
}

function set(element, name, value) {
  if (name === "key" || name.startsWith("on")) element[name] = value;
  else if (name === "value") { if (element.value !== String(value)) element.value = value; }
  else if (name === "owner") value ? element.style.setProperty("--owner", value) : element.style.removeProperty("--owner");
  else if (name === "width") element.style.width = value;
  else if (name === "delay") element.style.animationDelay = value;
  else if (value == null || value === false) element.removeAttribute(name);
  else element.setAttribute(name, value === true ? "" : value);
}

// --- Small parts ---

const inMinutes = ticks => Math.floor(ticks / 60) + ":" + String(ticks % 60).padStart(2, "0");
/** A length of time. In a match one tick is one second, and in the living city it is some seconds. */
const clock = ticks => state.living ? span(ticks * state.living.tickSeconds) : inMinutes(ticks);
/** The time until something happens. It also counts between two ticks. */
const left = ticks => state.living ? span(Math.max(0, ticks * state.living.tickSeconds - Math.floor(state.living.second))) : inMinutes(ticks);
/** The time of something in the news. */
const when = tick => {
  if (!state.living) return inMinutes(tick);
  const then = new Date(Date.now() - (state.tick - tick) * state.living.tickSeconds * 1000), today = Date.now() - then < 86400000;
  return then.toLocaleString("en-GB", today ? { hour: "2-digit", minute: "2-digit" } : { weekday: "short" });
};
function span(seconds) {
  const days = Math.floor(seconds / 86400), hours = Math.floor(seconds / 3600) % 24, minutes = Math.floor(seconds / 60) % 60;
  return days ? `${days}d ${hours}h` : hours ? `${hours}h ${String(minutes).padStart(2, "0")}m` : `${minutes}:${String(Math.floor(seconds % 60)).padStart(2, "0")}`;
}
/** Income. The server gives it for 60 ticks. */
const rate = perMinute => state.living ? [short(Math.round(perMinute * 60 / state.living.tickSeconds)), "/h"] : [short(perMinute), "/min"];
const short = n => Math.abs(n) < 10000 ? String(n) : Math.abs(n) < 1e6 ? Math.floor(n / 1000) + "k" : (Math.floor(n / 1e5) / 10).toFixed(1) + "M";
const signed = n => (n < 0 ? "−" : "+") + short(Math.abs(n));
const plural = (n, one, many = one + "s") => `${n} ${n === 1 ? one : many}`;
const icon = (code, name) => h("svg", { viewBox: "0 0 24 24", role: "img", "aria-label": name }, h("path", { d: ICONS[code] }));
const bar = work => h("div", { class: "bar" }, h("i", { width: 100 * work.progress + "%" }), h("time", {}, left(work.ticks)));
const nameOfResource = code => state.resources.find(r => r.code === code).name;
const amountOf = code => state.resources.find(r => r.code === code).amount;

/** The texts of the game have short codes for the console. */
const plain = text => text.replace(/\b[A-Z]{3}\b/g, code => ICONS[code] ? nameOfResource(code).toLowerCase() : code).replace(/(\d+)( more)? ticks/g, (_, n) => clock(Number(n)));

/** A price for some pieces. What is missing has the colour of a warning. */
const price = (cost, count = 1) => cost.map(c => h("span", { class: amountOf(c.code) >= c.amount * count ? "price" : "price missing", title: nameOfResource(c.code) },
  icon(c.code, nameOfResource(c.code)), state.living ? short(c.amount * count) : c.amount * count));
const canPay = (cost, count = 1) => cost.every(c => amountOf(c.code) >= c.amount * count);
const choices = (label, options, chosen, choose) => h("div", { class: "choices", role: "group", "aria-label": label },
  options.map(o => h("button", { type: "button", "aria-pressed": String(o.id === chosen), disabled: o.disabled, title: o.title, onclick: () => choose(o.id) }, o.name)));

// --- Base ---

const TABS = [["build", "Build"], ["army", "Army"], ["research", "Research"], ["crew", "Crew"], ["market", "Market"], ["jobs", "Jobs"],
  ["powers", "Powers"], ["cell", "Cell"], ["news", "News"]];
const tabs = () => state.living ? LIVING_TABS : TABS;
let open = "", batch = 1;

function toggle(tab) {
  open = open === tab ? "" : tab;
  $("#panel").scrollTop = 0;
  show();
}

function dock() {
  if (state.living) return livingDock();
  const idle = state.base.crew.filter(o => !o.work).length, { jobs } = state.life;
  const hints = { crew: idle > 0 && idle + " idle", jobs: jobs.drop ? "Free drop" : !jobs.active && jobs.offers.length > 0 && plural(jobs.offers.length, "offer") };
  return TABS.map(([id, name], i) => h("button", { "aria-expanded": String(open === id), title: String(i + 1), onclick: () => toggle(id) },
    name, hints[id] && h("small", {}, hints[id])));
}

const PANELS = {
  build() {
    const { buildings, nextPhase } = state.base;
    const needed = buildings.filter(b => b.level < b.goal), others = buildings.filter(b => b.level >= b.goal && !b.locked), locked = buildings.filter(b => b.locked);
    return [needed.length > 0 && [h("h2", {}, `To reach phase ${state.me.phase + 1}, ${nextPhase}`), needed.map(building)],
      others.length > 0 && [h("h2", {}, "Other buildings"), others.map(building)],
      locked.length > 0 && [h("h2", {}, "Later"), h("ul", { class: "later" }, locked.map(b => h("li", { title: b.effect }, h("span", {}, b.name), h("span", {}, "Phase " + b.unlockPhase))))]];
  },

  army() {
    const { units, training, raids, room, roomUsed } = state.base;
    return [raids.length > 0 && [h("h2", {}, "On the move"), raids.map(r => h("article", {}, h("h3", {}, r.returning ? "Home from " + r.target : "To " + r.target, h("em", {}, plural(r.units, "unit"))), bar(r.work)))],
      h("h2", {}, `Army room ${roomUsed} of ${room}`),
      training && h("article", {}, h("h3", {}, `Training ${training.count}× ${units.find(u => u.id === training.unit).name}`), bar(training), state.living && hurry("TRAINING", 0, training.ticks)),
      choices("Number", [1, 5, 10, "max"].map(n => ({ id: n, name: n === "max" ? "Max" : n + "×" })), batch, n => { batch = n; show(); }),
      units.map(u => {
        const count = batch === "max" ? Math.max(1, u.most) : batch;
        return h("article", { key: u.id, class: u.needs ? "locked" : "" },
          h("h3", {}, u.name, h("em", {}, u.home + (u.away ? ` + ${u.away} away` : ""))),
          h("p", {}, `Attack ${u.attack}, defence ${u.defence}, room ${u.room}`),
          h("footer", {}, u.needs ? h("span", {}, "Needs " + u.needs) : [price(u.cost, count), h("time", {}, clock(u.ticks * count)),
            h("button", { class: "do", disabled: Boolean(training) || count > u.most, onclick: () => act("train", u.id, count) }, `Train ${count}`)]));
      })];
  },

  research() {
    const { skills } = state.base, isBusy = skills.some(s => s.work);
    return [h("h2", {}, "Skills"), skills.map(s => h("article", { key: s.id },
      h("h3", {}, s.name, h("em", {}, `Level ${s.level} of ${s.max}`)), h("p", {}, s.effect + " per level"),
      s.work ? [bar(s.work), state.living && hurry("RESEARCH", 0, s.work.ticks)] : h("footer", {}, s.blocked ? h("span", {}, s.level < s.max ? "Needs " + s.blocked : s.blocked) : [price(s.cost), h("time", {}, clock(s.ticks)),
        h("button", { class: "do", disabled: isBusy || !canPay(s.cost), onclick: () => act("learn", s.id) }, "Learn")])))];
  },

  crew() {
    const { crew, slots, recruitCost, gather } = state.base;
    return [h("h2", {}, `Crew ${crew.length} of ${slots}`),
      state.living && choices("Orders", [{ id: "on", name: "The crew decides" }, { id: "off", name: "I decide" }], state.living.autoCrew ? "on" : "off", id => act("auto-crew", id)),
      h("article", {}, h("footer", {}, crew.length >= slots ? h("span", {}, "The Operations Base gives more places") : [price(recruitCost),
        h("button", { class: "do", disabled: !canPay(recruitCost), onclick: () => act("recruit") }, "Recruit")])),
      crew.map(o => h("article", { key: o.id }, h("h3", {}, o.name, h("em", {}, o.task)), o.work && bar(o.work),
        !state.living?.autoCrew && h("div", { class: "orders", role: "group", "aria-label": "Order for " + o.name }, gather.map(g => h("button", {
          "aria-pressed": String(o.order === g.id), title: "Gather " + g.name, onclick: () => o.order === g.id ? act("recall", o.id) : act("gather", o.id, g.id),
        }, icon(g.code, "Gather " + g.name)))))),
      h("h2", {}, "One operative gathers"),
      h("ul", { class: "later" }, gather.map(g => h("li", {}, h("span", { class: "price" }, icon(g.code, ""), g.name), h("span", {}, rate(g.perMinute).join("") + (g.lossPercent && !state.living ? `, ${g.lossPercent}% danger` : "")))))];
  },
};

function building(b) {
  return h("article", { key: b.id },
    h("h3", {}, b.name, h("em", {}, b.level < b.goal ? `Level ${b.level}, needs ${b.goal}` : b.level ? "Level " + b.level : "")),
    h("p", {}, b.effect),
    b.work ? [bar(b.work), state.living && hurry("BUILD", state.base.crew.find(o => o.task === "Builds " + b.name)?.id, b.work.ticks)] : h("footer", {}, b.blocked ? h("span", {}, b.offline ? "Offline for " + left(b.offline) : b.blocked.startsWith("Phase") ? "Next level in p" + b.blocked.slice(1) : b.blocked)
      : [price(b.cost), h("time", {}, clock(b.ticks)), state.living ? buildOrPlan(b) : h("button", { class: "do", disabled: !canPay(b.cost), onclick: () => act("build", b.id) }, b.level ? "Upgrade" : "Build")]));
}

// --- Attack ---

const GUARDS = ["SENTINEL", "TURRET"];
let wanted = {};

/** All units go, but the guards stay, until the player chooses something else. */
const sent = u => Math.min(u.home, wanted[u.id] ?? (GUARDS.includes(u.id) ? 0 : u.home));

function attack(verb, id, defence) {
  if (state.living) return march(verb === "raid" ? "RIVAL" : "DISTRICT", id, defence);
  const { units, odds, tripTicks } = state.base, home = units.filter(u => u.home > 0);
  if (!home.length) return [h("p", {}, "You have no units at home."), h("button", { class: "do", onclick: () => { if (open !== "army") toggle("army"); } }, "Train units")];
  const power = Math.floor(home.reduce((sum, u) => sum + sent(u) * u.power, 0) + 1e-6);
  const chance = odds.find(o => power / Math.max(1, defence) >= o.from);
  return [h("div", { class: "force" }, home.map(u => h("label", { key: u.id }, h("span", {}, u.name),
      h("input", { type: "range", min: 0, max: u.home, value: sent(u), oninput: e => { wanted[u.id] = Number(e.target.value); show(); } }), h("output", {}, `${sent(u)}/${u.home}`)))),
    h("dl", {}, h("dt", {}, "Your attack"), h("dd", {}, power), h("dt", {}, "Their defence"), h("dd", {}, defence < 0 ? "Unknown" : defence),
      defence >= 0 && [h("dt", {}, "Odds"), h("dd", { class: chance.from < 1 ? "warn" : "" }, chance.label)]),
    h("button", { class: "do", disabled: !home.some(u => sent(u)), onclick: () => {
      act(verb, id, home.filter(u => sent(u)).map(u => `${u.id}-${sent(u)}`).join(","));
      wanted = {};
    } }, `Attack, ${clock(tripTicks)} away`)];
}

const facts = pairs => h("dl", {}, pairs.map(([name, value]) => [h("dt", {}, name), h("dd", {}, value)]));

function districtPanel(d) {
  const [amount, per] = rate(d.perMinute), income = `${amount} ${nameOfResource(d.resource).toLowerCase()}${per}`;
  const enemy = !d.mine && !d.peace, isWaiting = d.owner >= 0 && state.peaceTicks > 0;
  return [h("h2", {}, d.name), h("p", { class: "owner" }, d.owner < 0 ? "Held by the corporations" : nameOf(d.owner) + (d.peace ? ", at peace with you" : "")),
    facts([["Income", income], !enemy || isWaiting ? ["Defence", d.defence] : null, ["Walls", d.walls + " of 3"]].filter(Boolean)),
    d.wallCost && h("footer", {}, price(d.wallCost), h("button", { class: "do", disabled: !canPay(d.wallCost), onclick: () => act("fortify", d.id) }, "Build a wall")),
    enemy && (isWaiting ? h("p", {}, "The city is at peace for " + left(state.peaceTicks)) : attack("seize", d.id, d.defence))];
}

function rivalPanel(p) {
  const { crew } = state.base, hasPeace = p.ally || p.truce > 0;
  const spies = crew.some(o => o.task === "Spies on " + p.name);
  return [h("h2", {}, p.name), h("p", { class: "owner" }, p.style),
    state.living && h("p", {}, presence(p)),
    state.living && isTrading ? [swapForm(p), h("button", { class: "do plain", onclick: () => { isTrading = false; show(); } }, "Back")] : rivalDetails(p, spies, hasPeace)];
}

function rivalDetails(p, spies, hasPeace) {
  const { spyPhase, sabotagePhase, bountyPrice } = state.base, { cell, cellPhase } = state.life;
  return [
    p.cell && facts([["Cell", p.cell]]),
    p.bounty > 0 && facts([["Bounty", short(p.bounty) + " energy cells"]]),
    p.weak > 0 && facts([["Defences down for", left(p.weak)]]),
    p.report && [h("h3", {}, `Army at home ${clock(p.report.age)} ago`), p.report.units.length ? facts(p.report.units.map(u => [u.name, u.count])) : h("p", {}, "No units"),
      h("footer", {}, p.report.stock.map(r => h("span", { class: "price", title: nameOfResource(r.code) }, icon(r.code, nameOfResource(r.code)), short(r.amount))))],
    h("div", { class: "deals" },
      h("button", { class: "do plain", disabled: spies || state.me.phase < spyPhase, title: state.me.phase < spyPhase ? "Phase " + spyPhase : "Shows the army and the stock", onclick: () => act("spy", p.id) }, spies ? "Spy on the way" : "Spy"),
      !hasPeace && h("button", { class: "do plain", disabled: state.me.phase < sabotagePhase, title: state.me.phase < sabotagePhase ? "Phase " + sabotagePhase : `Takes a building and the defences down for ${state.living ? "2 hours" : "1:30"}`, onclick: () => act("sabotage", p.id) }, "Sabotage"),
      !hasPeace && h("button", { class: "do plain", title: `No attacks between you for ${state.living ? "a day" : "5:00"}`, onclick: () => act("truce", p.id) }, "Offer truce"),
      !p.ally && h("button", { class: "do plain", disabled: !canPay(bountyPrice), title: "Pays the next player who wins a raid here", onclick: () => act("bounty", p.id) }, `Bounty ${short(bountyPrice[0].amount)}`),
      cell?.leader && !p.cell && p.phase >= cellPhase && h("button", { class: "do plain", onclick: () => act("invite", p.id) }, "Invite to cell"),
      state.living && h("button", { class: "do plain", onclick: () => { isTrading = true; show(); } }, "Offer goods")),
    hasPeace ? h("p", {}, p.ally ? "A member of your cell" : "Truce for " + left(p.truce))
      : p.shield > 0 ? h("p", {}, "Protected for " + left(p.shield)) : attack("raid", p.id, p.defence)];
}

// --- Start and end ---

let draft, screen = "play";

function startScreen() {
  const s = state.start;
  const pick = (label, field, options) => {
    const effect = options.find(o => o.id === draft[field])?.effect;
    return h("div", { class: "field" }, h("h3", {}, label), choices(label, options, draft[field], id => { draft[field] = id; show(); }), effect && h("p", {}, effect));
  };
  const title = [h("h1", {}, "Neon Rebellion"), choices("Menu", [["play", "Living city"], ["match", "Quick match"], ["help", "How to play"], ["career", "Career"]].map(([id, name]) => ({ id, name })), screen, id => { screen = id; $("#start").scrollTop = 0; show(); })];
  if (screen === "play") return [title, h("div", { key: "city", class: "page" }, cityStart(s))];
  if (screen !== "match") return [title, h("div", { key: screen, class: "page" }, screen === "help" ? helpScreen() : careerScreen())];
  return [title,
    s.saved && h("button", { class: "do big", onclick: () => act("resume") }, "Continue", h("small", {}, `${s.saved.name}, phase ${s.saved.phase}, ${clock(s.saved.tick)}, against ${plural(s.saved.bots, "bot")}`)),
    s.broken && h("p", { class: "warn" }, "Your saved match is from an older version and does not open."),
    h("form", { onsubmit: event => { event.preventDefault(); act("start", draft.name || " ", draft.origin, draft.bots, draft.difficulty, draft.length, draft.mode); } },
      h("h2", {}, "New match"),
      h("label", { class: "field" }, h("h3", {}, "Your name"), h("input", { maxlength: s.nameLength, value: draft.name, autocomplete: "off", spellcheck: "false", oninput: e => { draft.name = e.target.value; } })),
      pick("Origin", "origin", s.origins),
      pick("Rivals", "bots", Array.from({ length: s.maxBots }, (_, i) => ({ id: i + 1, name: String(i + 1) }))),
      pick("Difficulty", "difficulty", s.difficulties), pick("Length", "length", s.lengths), pick("Mode", "mode", s.modes),
      h("button", { class: s.saved ? "do big plain" : "do big" }, "Start", s.saved && h("small", {}, "This replaces your saved match")))];
}
