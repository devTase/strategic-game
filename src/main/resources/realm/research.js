"use strict";
/* The window of the university: the tree of each branch, and the research that goes on. */
let Research;
{
  const box = document.getElementById("research"), pic = (name, props) => Panel.picture(name, props);
  let isOpen = false, branch = null, chosen = null, painted = "";

  /** The place of each research in its tree, as a column and a row, and its picture. On a phone that stands up the tree grows down. */
  const TREE = {
    WAR: { DRILL_BOOKS: [0, 1.5, "sign:sDrill"], FOOTWORK: [1, 0, "unit:SWORDSMAN"], LONG_RANGES: [1, 1, "unit:ARCHER"], GUNNERY: [1, 2, "site:WATCH_TOWER"], MEDICINE: [1, 3, "unit:MONK"], SADDLES: [2, 0, "unit:KNIGHT"], WAR_CHEST: [2, 1, "sign:chest"], SIEGE_CRAFT: [2, 2, "unit:RAM"], REPAIR_CREWS: [2, 3, "sign:sRepair"],
      CHAIN_OF_COMMAND: [3, 0, "sign:squad"], MONSTER_LORE: [3, 1, "unit:TROLL"], NAVAL_GUNS: [3, 2.5, "unit:GALLEON"], PLATE: [4, .5, "sign:coat"], ART_OF_WAR: [5, 1.5, "sign:sLaurel"] },
    FARMING: { CROP_ROTATION: [0, 1.5, "site:FARM"], FORESTRY: [1, 0, "growth:TREE"], HUNTING_LORE: [1, 1, "unit:DEER"], NURSERIES: [1, 2, "unit:VILLAGER"], WIDE_NETS: [1, 3, "unit:FISHING_BOAT"], STRONG_BACKS: [2, 0, "sign:sStrong"], PITCHFORKS: [2, 1, "sign:sFork"], VILLAGE_PLANS: [2, 2, "sign:sRoom"], IRRIGATION: [2, 3, "sign:SUMMER"],
      FOOTPATHS: [3, .5, "sign:boots"], GREENHOUSES: [3, 2.5, "sign:WINTER"], ORCHARDS: [4, 1.5, "sign:sOrchard"], LAND_OF_PLENTY: [5, 1.5, "sign:sPlenty"] },
    ECONOMY: { DEEP_SHAFTS: [0, 1.5, "stuff:2"], QUARRY_WEDGES: [1, 0, "stuff:3"], CRANES: [1, 1, "sign:sCrane"], LEDGERS: [1, 2, "sign:sLedger"], LIBRARIES: [1, 3, "sign:sBooks"], HOT_FORGES: [2, 0, "site:BLACKSMITH"], MASTER_MASONS: [2, 1, "sign:level"], TRADE_ROUTES: [2, 2, "unit:CART"], COURT_SCHOLARS: [2, 3, "sign:age"],
      SHIPYARDS: [3, .5, "site:DOCK"], HAGGLING: [3, 2, "sign:merchant"], PATRONS: [3, 3, "sign:museum"], TREASURY: [4, .5, "sign:sTreasury"], NIGHT_CLERKS: [4, 2.5, "sign:sClerk"], GILDED_AGE: [5, 1.5, "sign:sGilded"] },
    DISCOVERY: { HERO_TALES: [0, 1.5, "sign:sTale"], SPARRING: [1, 0, "sign:arena"], ROAD_MAPS: [1, 1, "sign:piece"], SPYGLASS: [1, 2, "sign:sSpyglass"], TORCHES: [1, 3, "sign:sTorch"], HOT_BATHS: [2, 0, "sign:sBath"], SQUAD_TACTICS: [2, 1, "sign:board"], NEW_SAILS: [2, 2, "sign:sSail"], LOCKPICKS: [2, 3, "sign:sPick"],
      PACK_MULES: [3, 1, "sign:sMule"], MARCHING_SONGS: [3, 2, "sign:sSong"], TREASURE_LORE: [3, 3, "sign:sLore"], FOCUS: [4, .5, "sign:sFocus"], WARM_NESTS: [4, 2.5, "sign:sNest"], AGE_OF_LEGENDS: [5, 1.5, "sign:sLegend"] }
  };
  const COLUMNS = 6, ROWS = 4;
  const faceOf = id => TREE[ruleOf(id).branch][id][2], placeOf = id => { const [column, row] = TREE[ruleOf(id).branch][id], place = [(column + .5) / COLUMNS, (row + .5) / ROWS]; return isUpright() ? place.reverse() : place; };

  // --- What the town knows
  const rules = () => Realm.rules.study.researches, ruleOf = id => rules()[id], study = () => Realm.state.study;
  let places = null;
  const stepsOf = id => { places ??= Object.keys(rules()); return study().steps[places.indexOf(id)]; };
  const isDone = id => stepsOf(id) >= ruleOf(id).steps, isNow = id => study().now?.[0] === id;
  /** The number that a research gives now. */
  const gain = id => stepsOf(id) * ruleOf(id).part;
  /** A time that a research makes shorter. */
  const sooner = (id, ticks) => ticks / (1 + gain(id) / 100);
  const effect = (id, steps) => ruleOf(id).text.replace("#", ruleOf(id).part * steps);

  /** Null if the next step can start, or the reason why not. The price is not a part of this. */
  function lock(id) {
    const rule = ruleOf(id), missing = rule.needs.map(([before, steps]) => [before, steps - stepsOf(before)]).filter(([, gap]) => gap > 0);
    if (missing.length) return `Needs ${missing.map(([before, gap]) => `${gap} more ${gap === 1 ? "step" : "steps"} of ${ruleOf(before).label}`).join(" and ")}`;
    return rule.age > Realm.state.age ? `Needs the ${Realm.rules.ages[rule.age].label}` : null;
  }
  const canPay = id => ruleOf(id).prices[stepsOf(id)].every((p, i) => p <= Realm.state.stock[i]);
  const priceOf = id => ruleOf(id).prices[stepsOf(id)].reduce((sum, p) => sum + p, 0);
  /** What the rules permit now, the cheapest first. */
  const choices = () => Object.keys(rules()).filter(id => !isDone(id) && !lock(id)).sort((a, b) => priceOf(a) - priceOf(b));
  const canStart = id => !isDone(id) && !lock(id) && canPay(id);

  // --- The window
  function open() {
    const now = study().now?.[0];
    if (now) select(now); else if (!branch) choose(Realm.rules.study.branches[0].id);
    Books.close(); isOpen = true; box.hidden = false; draw(); box.querySelector(".close")?.focus();
  }
  function close() { isOpen = false; box.hidden = true; }
  function select(id) { branch = ruleOf(id).branch; chosen = id; }
  function choose(id) { const all = Object.keys(TREE[id]); branch = id; chosen = all.find(isNow) ?? all.find(canStart) ?? all.find(x => !isDone(x) && !lock(x)) ?? all[0]; }

  /** The tile in the dock. It calls when nobody works in the university and something can start. */
  function dockTile() {
    const { now, isOpen: hasHome, steps } = study();
    if (!hasHome && !now && !steps.some(Boolean)) return null;
    const isIdle = hasHome && !now && Object.keys(rules()).some(canStart);
    return { face: now ? faceOf(now[0]) : "sign:study", act: open, calls: isIdle, note: isIdle ? "Research, nobody works in the university" : "Research" };
  }

  /** The order in the panel of the building. */
  const order = () => ({ picture: "sign:study", label: "Research", text: "War, farming, economy and discovery", act: open });

  function draw() {
    if (!isOpen || !Realm.state) return;
    patch(box, h("div", { class: "book academy" },
      h("header", {}, h("h1", {}, "Research"), h("ul", { class: "price" }, Realm.state.stock.map((amount, i) => h("li", {}, pic(`stuff:${i}`), amount))), h("button", { class: "plain close", onclick: close }, "Close")),
      h("div", { class: "branches", role: "group", "aria-label": "Branches" }, Realm.rules.study.branches.map(tab)),
      h("div", { class: "tree", key: branch }, h("canvas", { class: "links", "aria-hidden": "true" }), h("ul", {}, Object.keys(TREE[branch]).map(node))), details(chosen)));
    paint(box.querySelector(".links"));
  }

  function tab({ id, label }) {
    const all = Object.keys(TREE[id]), done = all.reduce((sum, x) => sum + stepsOf(x), 0), most = all.reduce((sum, x) => sum + ruleOf(x).steps, 0);
    return h("button", { "aria-pressed": String(id === branch), onclick: () => { choose(id); draw(); } }, label, h("small", { title: "Steps" }, `${done}/${most}`));
  }

  function node(id) {
    const rule = ruleOf(id), steps = stepsOf(id), state = isNow(id) ? "now" : isDone(id) ? "done" : lock(id) ? "locked" : "open", [x, y] = placeOf(id);
    return h("li", { key: id, place: `${x * 100} ${y * 100}`, class: `${state} ${rule.steps === 1 ? "large" : ""}` }, h("button", { "aria-pressed": String(id === chosen), "aria-label": `${rule.label}, ${steps} of ${rule.steps} steps`, onclick: () => { chosen = id; draw(); } },
      pic(faceOf(id)), h("span", {}, rule.label), h("span", { class: "steps" }, Array.from({ length: rule.steps }, (_, i) => h("i", { class: i < steps ? "on" : i === steps && isNow(id) ? "now" : null, fill: i === steps && isNow(id) ? `${study().now[2] * 100}%` : "0%" })))));
  }

  /** Lines from each research to the ones that need it. A line shines when its part of the way is open. */
  function paint(canvas) {
    const wide = canvas.clientWidth, tall = canvas.clientHeight, all = Object.keys(TREE[branch]), sign = [branch, wide, tall, ...all.map(stepsOf)].join(" ");
    if (sign === painted && canvas.width > 300) return;
    painted = sign; canvas.width = wide * 2; canvas.height = tall * 2;
    const g = canvas.getContext("2d"); g.scale(2, 2); g.lineWidth = 3; g.lineJoin = "round";
    const links = all.flatMap(id => ruleOf(id).needs.map(([before, steps]) => ({ from: placeOf(before), to: placeOf(id), isOn: stepsOf(before) >= steps })));
    for (const { from, to, isOn } of links.sort((a, b) => a.isOn - b.isOn)) {
      g.strokeStyle = isOn ? "#d8b25c" : "#474b51"; g.beginPath(); corners(from, to).forEach(([x, y]) => g.lineTo(x * wide, y * tall)); g.stroke();
    }
  }

  /** A line turns between two columns, or between two rows when the tree grows down. */
  function corners(from, to) {
    if (isUpright()) { const middle = to[1] - .5 / COLUMNS; return [from, [from[0], middle], [to[0], middle], to]; }
    const middle = to[0] - .5 / COLUMNS; return [from, [middle, from[1]], [middle, to[1]], to];
  }

  /** What the chosen research gives, and what it costs. */
  function details(id) {
    const rule = ruleOf(id), steps = stepsOf(id), isFull = isDone(id);
    return h("section", { class: "detail", key: id }, pic(faceOf(id)),
      h("div", {}, h("h2", {}, rule.label, h("small", {}, rule.steps > 1 ? `Step ${Math.min(steps + 1, rule.steps)} of ${rule.steps}` : "The end of this branch")),
        steps > 0 && h("p", { class: "good" }, effect(id, steps)), !isFull && h("p", {}, steps > 0 && h("b", {}, "Next "), effect(id, steps + 1)), !isFull && !isNow(id) && reason(id)),
      isNow(id) ? work() : isFull ? h("div", { class: "go" }, h("b", { class: "good" }, "Complete")) : offer(id, steps));
  }
  /** Why this research cannot start now, or nothing. */
  function reason(id) {
    const { now, isOpen: hasHome } = study(), text = lock(id) ?? (hasHome ? now && `After ${ruleOf(now[0]).label}` : "Needs a university");
    return text && h("p", { class: "warn" }, text);
  }

  function work() {
    const { now, isOpen: hasHome } = study();
    return h("div", { class: "go" }, hasHome ? h("span", {}, clock(now[1])) : h("span", { class: "warn" }, "Waits for a university"), Panel.meter(now[2], true),
      h("button", { title: "You get the full price back", onclick: async () => { if (await Main.order("unstudy")) Sound.play("coin"); } }, "Stop"));
  }

  function offer(id, steps) {
    const rule = ruleOf(id), { speed } = study();
    return h("div", { class: "go" }, h("ul", { class: "price" }, rule.prices[steps].map((p, i) => p > 0 && h("li", { class: p > Realm.state.stock[i] ? "short" : null }, pic(`stuff:${i}`), p)), h("li", { title: "Time" }, clock(rule.ticks[steps] / speed))),
      h("button", { class: "main", disabled: Boolean(reason(id)) || !canPay(id), onclick: async () => { if (await Main.order("study", id)) Sound.play("order"); } }, "Start"));
  }

  // --- A research that is ready

  /** Shows the prize in this place if it is a research, and tells if it did. A click opens its tree. */
  function show(prize, place, clear) {
    const id = prize.title && Object.keys(rules()).find(x => ruleOf(x).label === prize.title);
    if (!id) return false;
    const steps = Math.max(1, stepsOf(id)), rule = ruleOf(id);
    place.hidden = false;
    patch(place, h("button", { key: prize.number, class: "find EPIC", onclick: () => { clear(); place.hidden = true; select(id); open(); } }, h("span", { class: "rays" }), pic(faceOf(id)),
      h("span", { class: "words" }, h("small", {}, rule.steps > 1 ? `Step ${steps} of ${rule.steps}` : "Research"), h("b", {}, rule.label), h("span", {}, effect(id, steps)))));
    Sound.play("triumph");
    return true;
  }

  Research = { open, close, draw, dockTile, order, show, gain, sooner, choices, canPay, stepsOf, faceOf, effect, get isOpen() { return isOpen; } };
}
