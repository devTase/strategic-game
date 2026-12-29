"use strict";
/* The panels for the city: market, jobs, powers, cell and news. Also the first steps, the help and the end. */

/** What the player gets, so nothing is missing here. */
const gift = parts => parts.map(p => h("span", { class: "price", title: nameOfResource(p.code) }, icon(p.code, nameOfResource(p.code)), "+" + short(p.amount)));

// --- Market ---

let sale = "ENERGY", share = 25;

function trendLine(values) {
  const low = Math.min(...values), high = Math.max(...values), span = Math.max(high - low, high * .02);
  const points = values.map((v, i) => `${(60 * i / Math.max(1, values.length - 1)).toFixed(1)},${(17 - 14 * (v - low) / span).toFixed(1)}`);
  return h("svg", { class: "trend", viewBox: "0 0 60 20", "aria-hidden": "true" }, h("path", { d: "M" + (points.length > 1 ? points.join("L") : "0,10L60,10") }));
}

PANELS.market = () => {
  const { open: isOpen, phase, fee, cap, prices } = state.life.market;
  const from = prices.find(p => p.id === sale), amount = Math.floor(amountOf(from.code) * share / 100);
  const known = prices.filter(p => !p.locked);
  return [h("h2", {}, "Black market"),
    isOpen ? [h("p", { class: "note" }, `Fee ${Math.round(100 * fee)}%. Each trade moves the price for all players.`),
      h("div", { class: "field" }, h("h3", {}, "Sell"), choices("Sell", known.map(p => ({ id: p.id, name: icon(p.code, p.name), title: p.name })), sale, id => { sale = id; show(); }),
        choices("Amount", [10, 25, 50, 100].map(n => ({ id: n, name: n + "%" })), share, n => { share = n; show(); }),
        h("p", {}, `${short(amount)} ${from.name.toLowerCase()}`))]
      : h("p", { class: "note" }, state.me.phase < phase ? `Build a Trade Hub to trade. It unlocks in phase ${phase}.` : "Build a Trade Hub to trade."),
    prices.map(p => {
      const received = Math.floor(amount * from.price * (1 - fee) / p.price), fits = amountOf(p.code) + received <= cap;
      return h("article", { key: p.id, class: p.locked ? "locked" : "" }, h("h3", {}, p.name, h("em", {}, p.price.toFixed(1), h("span", { class: p.trend < 0 ? "fall" : "" }, ` ${signed(p.trend)}%`))),
        h("footer", {}, trendLine(p.history), p.locked ? h("span", {}, "Phase " + p.unlockPhase)
          : isOpen && p.id !== sale && h("button", { class: "do", disabled: !received || !fits, title: fits ? null : "Your storage has no room for it", onclick: () => act("trade", sale, amount, p.id) }, "Buy " + short(received))));
    })];
};

// --- Jobs ---

PANELS.jobs = () => {
  const { active, offers, newOffers, limit, done, drop, streak, achievements } = state.life.jobs;
  const reached = achievements.filter(a => a.done).length;
  return [drop && [h("h2", {}, "Daily drop"), h("article", {}, h("footer", {}, h("span", {}, streak ? `${plural(streak, "day")} in a row` : "Free resources, one time each day"),
      h("button", { class: "do", onclick: () => act("drop") }, "Claim")))],
    h("h2", {}, "Contracts"),
    active ? h("article", { key: "active" }, h("h3", {}, active.goal, h("em", {}, `${active.done} of ${active.amount}`)),
      bar({ progress: active.done / active.amount, ticks: active.ticks }), h("footer", {}, gift(active.reward)))
      : h("p", { class: "note" }, `Finish one in ${clock(limit)} to get the reward.`),
    offers.map((o, i) => h("article", { key: o.goal }, h("h3", {}, o.goal), h("footer", {}, gift(o.reward), h("button", { class: "do", disabled: Boolean(active), onclick: () => act("contract", i) }, "Take")))),
    h("p", { class: "note" }, `New offers in ${clock(newOffers)}. ${done ? `You finished ${done}.` : ""}`),
    h("h2", {}, `Achievements ${reached} of ${achievements.length}`),
    achievements.filter(a => !a.done).map(a => h("article", { key: a.name }, h("h3", {}, a.name), h("footer", {}, h("span", {}, a.goal), h("span", { class: "right" }, gift(a.reward))))),
    reached > 0 && h("ul", { class: "later done" }, achievements.filter(a => a.done).map(a => h("li", { title: a.goal }, h("span", {}, a.name), h("span", {}, "Done"))))];
};

// --- Programs and megaprojects ---

PANELS.powers = () => {
  const { programs, projects } = state.life;
  const effect = p => state.living ? p.effect.replace("1:00", "1 hour") : p.effect;
  return [h("h2", {}, "Programs"), programs.map(p => h("article", { key: p.id, class: p.locked ? "locked" : "" }, h("h3", {}, p.name), h("p", {}, effect(p)),
      h("footer", {}, p.locked ? h("span", {}, "Phase " + p.unlockPhase) : [price(p.cost),
        h("button", { class: "do", disabled: p.wait > 0 || !canPay(p.cost), onclick: () => act("program", p.id) }, p.wait ? "Ready in " + left(p.wait) : "Run")]))),
    h("h2", {}, "Megaprojects"), h("p", { class: "note" }, "Only one player can own each of them."),
    projects.map(p => h("article", { key: p.id, class: p.locked || p.owner && !p.mine ? "locked" : "" }, h("h3", {}, p.name, p.owner && h("em", {}, p.mine ? "Yours" : p.owner)), h("p", {}, p.effect),
      p.work ? [bar(p.work), state.living && hurry("BUILD", state.base.crew.find(o => o.task === "Builds " + p.name)?.id, p.work.ticks)] : !p.owner && h("footer", {}, p.locked ? h("span", {}, "Phase " + p.unlockPhase) : [price(p.cost), h("time", {}, clock(p.ticks)),
        h("button", { class: "do", disabled: !canPay(p.cost), onclick: () => act("project", p.id) }, "Build")])))];
};

// --- Cell ---

let cellName = "", isLeaving = false;

PANELS.cell = () => {
  const { cell, cellPhase, cellBonus } = state.life;
  if (!cell) return [h("h2", {}, "Cell"), h("p", { class: "note" }, `Members of a cell do not attack each other until one of them controls the city, and each one adds 10% to the defence of the others. Gifts to the vault raise its level: +${cellBonus}% income for each member per level.`),
    state.me.phase < cellPhase ? h("p", { class: "note" }, `You can start a cell from phase ${cellPhase}.`)
      : h("form", { class: "line", onsubmit: e => { e.preventDefault(); act("found", cellName || " "); } },
        h("input", { value: cellName, maxlength: 14, placeholder: "Name of your cell", "aria-label": "Name of your cell", autocomplete: "off", oninput: e => { cellName = e.target.value; } }), h("button", { class: "do" }, "Start"))];
  const open = state.players.filter(p => p.id !== state.me.id && !p.cell && p.phase >= cellPhase);
  return [h("h2", {}, cell.name), h("article", {}, h("h3", {}, "Level " + cell.level, h("em", {}, `+${cell.bonus}% income`)),
      cell.needed ? [h("div", { class: "bar wide" }, h("i", { width: 100 * cell.vault / cell.needed + "%" })), h("p", {}, `${short(cell.vault)} of ${short(cell.needed)} for level ${cell.level + 1}`)] : h("p", {}, "Maximum level")),
    h("h2", {}, `Members ${cell.members.length} of ${cell.room}`),
    h("ul", { class: "later" }, cell.members.map(m => h("li", {}, h("span", { class: "who", owner: ownerColour(m.id) }, m.name), h("span", {}, `${m.rank}, gave ${short(m.given)}`)))),
    cell.leader && cell.members.length < cell.room && open.map(p => h("article", { key: "i" + p.id }, h("footer", {}, h("span", { class: "who", owner: ownerColour(p.id) }, p.name), h("button", { class: "do", onclick: () => act("invite", p.id) }, "Invite")))),
    cell.needed > 0 && [h("h2", {}, "Give a quarter of"), h("div", { class: "gifts" }, state.life.market.prices.filter(p => !p.locked).map(p => {
      const amount = Math.floor(amountOf(p.code) / 4);
      return h("button", { class: "do plain", disabled: !amount, title: p.name, onclick: () => act("give", p.id, amount) }, icon(p.code, p.name), amount);
    }))],
    h("article", { key: "leave" }, h("footer", {}, isLeaving ? [h("span", {}, "The others can attack you then."), h("button", { class: "do", onclick: () => { isLeaving = false; act("leave-cell"); } }, "Leave now")]
      : h("button", { class: "do plain", onclick: () => { isLeaving = true; show(); } }, "Leave the cell")))];
};

// --- News ---

let message = "";

PANELS.news = () => [h("h2", {}, "News"),
  h("form", { class: "line", onsubmit: e => { e.preventDefault(); if (message.trim()) act("say", message); message = ""; show(); } },
    h("input", { value: message, maxlength: 70, placeholder: "Write to all players", "aria-label": "Write to all players", autocomplete: "off", oninput: e => { message = e.target.value; } }), h("button", { class: "do" }, "Send")),
  h("ol", { class: "log" }, state.life.log.map(n => h("li", { class: n.kind.toLowerCase() }, h("time", {}, when(n.tick)), h("span", {}, plain(n.text)))))];

// --- First steps ---

/** One thing to do next, until the player has a district. After that the player knows the game. */
function nextStep() {
  const { crew, buildings, units, raids } = state.base, level = id => buildings.find(b => b.id === id);
  const mine = state.districts.filter(d => d.mine).length;
  if (mine || state.me.phase >= 5) return null;
  const builds = crew.some(o => o.task.startsWith("Builds"));
  const army = units.reduce((sum, u) => sum + u.home + u.away, 0), weakest = state.districts.filter(d => d.owner < 0).sort((a, b) => a.defence - b.defence)[0];
  const power = units.reduce((sum, u) => sum + sent(u) * u.power, 0);
  if (!crew.some(o => o.order)) return { number: 1, text: "Your crew has nothing to do. Send all three to gather: two for energy, one for data.", go: "crew" };
  if (state.me.phase === 1) return builds && level("COMMAND_CENTER").level + level("OP_BASE").level === 0 ? { number: 2, text: "Good. Each building needs one operative while it grows. Build the other one too.", go: "build" }
    : { number: 2, text: "Build the Command Center and the Operations Base to reach phase 2.", go: "build" };
  if (crew.length < 5) return { number: 3, text: "Recruit more operatives. More hands bring more resources.", go: "crew" };
  if (!level("TRAINING_FACILITY").level) return { number: 4, text: "Build a Training Facility. It needs components, so send one operative to gather them.", go: "build" };
  if (!weakest) return null;
  if (raids.length) return { number: 6, text: `Your army is on its way. With ${weakest.name} you get income without work.` };
  if (army && power >= weakest.defence * 1.22) return { number: 6, text: `Your army is strong enough. Attack ${weakest.name}.`, district: weakest.id };
  return { number: 5, text: `Train Street Runners. You need an attack of ${Math.ceil(weakest.defence * 1.22)} to be sure of ${weakest.name}, and you have ${Math.floor(power)}.`, go: "army" };
}

let isGuided = localStorage.getItem("guide") !== "off";

function guide() {
  const step = isGuided && !state.end && nextStep();
  return step && [h("b", {}, `${step.number} of 6`), h("p", {}, step.text),
    (step.go && open !== step.go || step.district != null && selected.district !== step.district) && h("button", { class: "do", onclick: () => {
      if (step.go) toggle(step.go); else choose({ district: step.district });
    } }, step.go ? "Open " + TABS.find(([id]) => id === step.go)[1] : "Show it"),
    h("button", { class: "do plain", onclick: () => { isGuided = false; localStorage.setItem("guide", "off"); show(); } }, "Hide tips")];
}

// --- Help and career, on the start screen ---

const HELP = [
  ["The idea", "You lead a small crew in a city of 12 districts. Collect resources, make your base larger, train an army and take districts. The bots do the same, with the same rules."],
  ["How you win", "Reach phase 9 first. Or hold 7 districts for 4 minutes. Or have the best score when the time ends."],
  ["Crew", "An operative repeats its order until you change it. When you build or spy, one of them goes and then returns to its order."],
  ["Energy", "Crew and army use energy all the time. At zero, your income halves."],
  ["Phases", "The Build panel shows first what the next phase needs. A new phase gives new buildings, units and resources."],
  ["War", "Click on a district or a base, choose your units and look at the odds. Spy on a rival first to know its defence. After a lost raid, a base has protection for 2:30."],
  ["NovaCorp", "The corporation attacks one base at a time, mostly that of the leader. Sentinels and turrets at home keep yours safe."],
  ["Keys", "1 to 9 open the panels, P pauses, + and − change the speed, M changes the map, Esc closes."],
];
const LIVING_HELP = [
  ["No end and no hurry", "The city follows the clock of your computer. Come back when you like: your crew gathers, your plan builds and your rivals play while the game is closed."],
  ["Heroes", "Draw hero cards with tickets or diamonds. Levels cost gold. A hero that you draw again gives shards, and shards give stars. One hero leads your city and makes a part of it better."],
  ["Equipment", "Each hero wears a weapon, an armour, an implant and a gadget. Missions, caches and expeditions bring them, and gold makes them stronger."],
  ["Squads", "A squad has up to three heroes, and you can have four squads. Send them to a district, a rival or the boss. Your units go with them. On an expedition they bring loot instead."],
  ["Missions", "A squad with enough power always wins. Each mission makes your spoils larger, and the spoils grow for 12 hours."],
  ["Gold and diamonds", "Gold comes from missions, sales and goals. Diamonds come from goals, gifts and achievements. You cannot buy them with real money."],
  ["Time", "A work with less than 3 minutes left finishes free. Speed-ups and diamonds finish the others."],
  ["A new city", "In phase 9 you can begin again with a star that makes you stronger for ever. Your heroes come with you."],
  ["Keys", "1 to 8 open the panels, M changes the map, Esc closes."],
];

const helpScreen = () => [["Living city", LIVING_HELP], ["Quick match", HELP]].map(([name, texts]) => [h("h2", {}, name), texts.map(([title, text]) => h("article", {}, h("h3", {}, title), h("p", {}, text)))]);

function careerScreen() {
  const c = state.start.career;
  return [h("article", {}, h("h3", {}, `${c.name}, ${c.title}`, h("em", {}, "Level " + c.level)),
      h("div", { class: "bar wide" }, h("i", { width: 100 * (c.xp - c.from) / (c.to - c.from) + "%" })), h("p", {}, `${c.xp} of ${c.to} XP for level ${c.level + 1}`)),
    h("ul", { class: "later" }, c.facts.map(f => h("li", {}, h("span", {}, f.name), h("span", {}, f.value))), h("li", {}, h("span", {}, "Fastest win"), h("span", {}, c.fastestWin ? clock(c.fastestWin) : "–"))),
    h("h2", {}, `Achievements ${c.achievements.filter(a => a.done).length} of ${c.achievements.length}`),
    h("ul", { class: "later done" }, c.achievements.map(a => h("li", { class: a.done ? "reached" : "" }, h("span", {}, a.name), h("span", {}, a.done ? "Done" : a.goal))))];
}

// --- End ---

let lookAt = null;

/** The score of all players over the match. The names stand at the ends of the lines, and the list has the values. */
function scoreChart() {
  const { scores } = state.end, W = 560, H = 200, right = 104, length = Math.max(...scores.map(s => s.history.length));
  if (length < 2) return null;
  const top = Math.max(...scores.flatMap(s => s.history)), x = i => (W - right) * i / (length - 1), y = v => H - 8 - (H - 20) * v / top;
  const ends = scores.map(s => ({ ...s, at: y(s.history.at(-1)) })).sort((a, b) => a.at - b.at);
  ends.forEach((e, i) => { if (i) e.at = Math.max(e.at, ends[i - 1].at + 15); });
  const over = Math.max(0, ends.at(-1).at - H + 4);
  for (const e of ends) e.at -= over;
  const find = e => { const box = e.currentTarget.getBoundingClientRect(); lookAt = Math.max(0, Math.min(length - 1, Math.round((e.clientX - box.left) / box.width * W / (W - right) * (length - 1)))); show(); };
  return h("figure", {}, h("svg", { viewBox: `0 0 ${W} ${H}`, role: "img", "aria-label": "Score of each player during the match", onpointermove: find, onpointerleave: () => { lookAt = null; show(); } },
      h("path", { class: "axis", d: `M0 ${H - 8}H${W - right}` }),
      lookAt != null && h("path", { class: "axis strong", d: `M${x(lookAt)} 0V${H - 8}` }),
      scores.map(s => h("path", { class: "series", owner: ownerColour(s.id), d: "M" + s.history.map((v, i) => `${x(i).toFixed(1)} ${y(v).toFixed(1)}`).join("L") })),
      ends.map(e => [h("path", { class: "series", owner: ownerColour(e.id), d: `M${W - right + 6} ${e.at}h10` }), h("text", { x: W - right + 21, y: e.at + 4 }, e.name)])),
    h("figcaption", {}, lookAt == null ? "Score during the match" : `At ${clock(Math.round(state.tick * lookAt / (length - 1)))}`),
    h("ul", { class: "later" }, scores.map(s => h("li", { key: s.id }, h("span", { class: "who", owner: ownerColour(s.id) }, s.name), h("span", {}, lookAt == null ? s.score : s.history[lookAt])))));
}

const endScreen = () => [h("h1", {}, state.end.won ? "Victory" : "Defeat"), h("p", {}, `${state.winner}. ${state.end.career}`), scoreChart(),
  h("ul", { class: "later facts" }, state.end.facts.map(f => h("li", {}, h("span", {}, f.name), h("span", {}, f.value)))),
  h("button", { class: "do big", onclick: () => act("leave") }, "Main menu")];
