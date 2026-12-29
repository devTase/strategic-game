"use strict";
/* Pictures for the buttons, and everything around the map: resources, orders, selection, messages and menu. */
const Pictures = (() => {
  let g;
  const poly = (points, colour) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); g.fillStyle = colour; g.fill(); };
  const oval = (x, y, rx, ry, colour) => { g.beginPath(); g.ellipse(x, y, rx, ry, 0, 0, 7); g.fillStyle = colour; g.fill(); };
  const stroke = (points, colour, width) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.strokeStyle = colour; g.lineWidth = width; g.lineCap = "round"; g.lineJoin = "round"; g.stroke(); };
  /** All of these fill an area of 32 x 32. */
  const SIGNS = {
    food() { oval(16, 18, 11, 10, "#a9282f"); oval(12, 14, 4, 3.4, "#e0656a"); stroke([[16, 9], [17, 4]], "#5a3a20", 2.2); poly([[17, 6], [25, 2], [23, 8]], "#6d9a3c"); },
    wood() { for (const [x, y] of [[5, 22], [13, 22], [9, 15]]) { stroke([[x, y], [x + 12, y - 5]], "#7a5230", 7); stroke([[x, y - 2], [x + 12, y - 7]], "#a5774a", 1.6); oval(x + 13, y - 5, 3.2, 3.6, "#dcb680"); oval(x + 13, y - 5, 1.4, 1.6, "#a5774a"); } },
    gold() { for (const [x, y] of [[4, 23], [15, 23], [9.5, 15]]) { poly([[x, y + 5], [x + 2, y], [x + 11, y], [x + 13, y + 5]], "#c8952c"); poly([[x + 2, y], [x + 4, y - 3], [x + 11, y - 3], [x + 11, y]], "#ffe08a"); } },
    stone() { poly([[3, 24], [7, 12], [16, 8], [21, 15], [19, 27], [8, 28]], "#a7a69e"); poly([[7, 12], [16, 8], [21, 15], [12, 17]], "#d6d4ca"); poly([[18, 27], [20, 18], [27, 17], [30, 24], [26, 28]], "#8b8a84"); poly([[20, 18], [27, 17], [26, 21]], "#c0beb4"); },
    people() { oval(12, 10, 4.4, 4.8, "#d9a877"); poly([[4, 28], [6, 17], [18, 17], [20, 28]], "#2f6fd0"); oval(22, 12, 3.8, 4.2, "#c08f60"); poly([[19, 28], [18, 18], [27, 18], [29, 28]], "#b99a68"); },
    attack() { stroke([[8, 25], [24, 6]], "#e3e6ea", 3.4); stroke([[7, 19], [14, 25]], "#b48a3a", 2.6); stroke([[9, 23], [5, 28]], "#5a3a20", 3); },
    armour() { poly([[6, 6], [26, 6], [25, 18], [16, 28], [7, 18]], "#8f979f"); poly([[8.5, 8.5], [16, 8.5], [16, 24.6], [9.4, 17]], "#c3cad0"); },
    reach() { g.beginPath(); g.arc(9, 16, 12, -1.1, 1.1); g.strokeStyle = "#8a5a30"; g.lineWidth = 2.6; g.stroke(); stroke([[14, 5], [14, 27]], "#e6dcc2", 1); stroke([[4, 16], [28, 16]], "#d9c9a0", 1.8); poly([[27, 13], [31, 16], [27, 19]], "#c3cad0"); },
    march() { stroke([[5, 27], [22, 8]], "#e3e6ea", 3.2); stroke([[5, 19], [13, 27]], "#b48a3a", 2.6); poly([[17, 18], [30, 21], [21, 30]], "#d8b25c"); },
    stop() { poly([[11, 5], [21, 5], [27, 11], [27, 21], [21, 27], [11, 27], [5, 21], [5, 11]], "#a5382a"); stroke([[11, 16], [21, 16]], "#f0e4c8", 3.4); },
    remove() { stroke([[9, 9], [23, 23]], "#d0553c", 4); stroke([[23, 9], [9, 23]], "#d0553c", 4); },
    age() { poly([[5, 27], [5, 11], [9, 11], [9, 14], [13, 14], [13, 11], [19, 11], [19, 14], [23, 14], [23, 11], [27, 11], [27, 27]], "#c9bfa4"); poly([[13, 27], [13, 21], [16, 18], [19, 21], [19, 27]], "#3a2819"); stroke([[16, 11], [16, 2]], "#5a3a20", 1.6); poly([[16, 2], [24, 4.6], [16, 7]], "#d8b25c"); },
  };
  const STUFF = ["food", "wood", "gold", "stone"];

  function paint(canvas, picture) {
    const [type, name, more] = picture.split(":"), size = 128;
    canvas.width = canvas.height = size;
    g = canvas.getContext("2d");
    if (type === "sign") { g.scale(size / 32, size / 32); SIGNS[name](); return; }
    if (type === "stuff") { g.scale(size / 32, size / 32); SIGNS[STUFF[name]](); return; }
    if (type === "unit") {
      const isBeast = ["DEER", "WOLF", "SCOUT"].includes(name), scale = name === "SCOUT" ? 2.8 : isBeast ? 3.8 : 4;
      g.translate(size / 2, size * (name === "SCOUT" ? .95 : isBeast ? .82 : .94)); g.scale(scale, scale);
      Figures.draw(g, { kind: name, colour: colourOf(["DEER", "WOLF", "BANDIT", "BANDIT_ARCHER"].includes(name) ? -1 : more ?? 0), heading: .6, step: null, act: null, tool: name === "VILLAGER" ? "axe" : undefined, load: null });
      return;
    }
    const p = type === "site" ? Art.building(name, Math.min(1, more ?? 0), 1, Realm.rules.structures[name].size) : Art.growth(name, 1);
    const wide = type === "site" ? Realm.rules.structures[name].size * 64 : 56, tall = type === "site" ? p.extra.height + Realm.rules.structures[name].size * 32 : name === "TREE" ? 76 : 40;
    const scale = size * .94 / Math.max(wide, tall), low = type === "site" ? Realm.rules.structures[name].size * 32 : name === "TREE" ? 10 : 16;
    g.translate(size / 2, size / 2 + (tall / 2 - low) * scale); g.scale(scale, scale); g.drawImage(p.canvas, p.x, p.y, p.width, p.height);
  }
  return { paint };
})();

const Panel = (() => {
  const $ = id => document.getElementById(id);
  const KEYS = ["Q", "W", "E", "R", "T", "A", "S", "D", "F", "G", "Z", "X", "C", "V", "B"];
  const HOMES = ["HOUSE", "MILL", "LUMBER_CAMP", "MINING_CAMP", "FARM", "BARRACKS", "ARCHERY_RANGE", "STABLE", "WATCH_TOWER", "TOWN_CENTER"];
  const STUFF = ["food", "wood", "gold", "stone"];
  const picture = (name, props) => h("canvas", { picture: name, "aria-hidden": "true", ...props });
  let shown = [], tip = null;
  const wish = { rivals: 3, level: "NORMAL" };

  const canPay = price => price.every((p, i) => p <= Realm.state.stock[i]);

  function top() {
    const s = Realm.state, idle = s.workers[4];
    patch($("top"),
      s.stock.map((amount, i) => h("div", { class: "stuff", title: `${STUFF[i][0].toUpperCase()}${STUFF[i].slice(1)}. Villagers: ${s.workers[i]}` }, picture(`stuff:${i}`), h("b", {}, amount), h("small", {}, s.workers[i] || ""))),
      h("div", { class: `stuff ${s.people >= s.room ? "short" : ""}`, title: "People and room for people" }, picture("sign:people"), h("b", {}, `${s.people}/${s.room}`)),
      h("span", { class: "age" }, Realm.rules.ages[s.age].label),
      idle > 0 && h("button", { class: "idle", key: "idle", title: "Next villager without work (.)", onclick: () => Main.nextIdle() }, picture("unit:VILLAGER"), h("b", {}, idle)),
      h("div", { class: "speeds", key: "speeds", role: "group", "aria-label": "Speed" }, [[0, "Pause"], [1, "1×"], [2, "2×"], [4, "4×"]].map(([speed, label]) =>
        h("button", { "aria-pressed": String(s.speed === speed), onclick: () => Main.order("speed", speed) }, label))),
      h("button", { class: "plain", key: "menu", onclick: () => menu(true) }, "Menu"));
    const goal = $("goal"); goal.hidden = !s.goal;
    if (s.goal) patch(goal, s.goal.label, s.goal.amount > 1 && h("b", {}, `${s.goal.done}/${s.goal.amount}`));
  }

  /** Who is in this game, and how strong each town is. */
  function lords() {
    const s = Realm.state, box = $("lords"); box.hidden = s.lords.length < 2;
    if (box.hidden) return;
    patch(box, s.lords.map(([, score, isFallen], id) => ({ id, score, isFallen })).sort((a, b) => a.isFallen - b.isFallen || b.score - a.score || a.id - b.id).map(l =>
      h("li", { key: l.id, class: l.isFallen ? "gone" : null, title: l.isFallen ? "This town has fallen" : "Strength of the town" }, h("i", { ink: colourOf(l.id) }), h("span", {}, Realm.rules.names[l.id]), h("b", {}, l.isFallen ? "–" : l.score))));
  }

  /** The orders for the selection, each with its place in the grid. */
  function orders() {
    const units = Main.chosenUnits(), site = Main.chosenSite(), age = Realm.state.age, list = [];
    const put = (slot, order) => list.push({ slot, ...order });
    if (units.some(u => u.kind === "VILLAGER")) {
      HOMES.forEach((name, i) => {
        const rule = Realm.rules.structures[name];
        put(i, { picture: `site:${name}`, label: rule.label, price: rule.price, text: rule.effect, lock: rule.age > age ? Realm.rules.ages[rule.age].label : null, isOn: Realm.ghost?.structure === name, act: () => Main.place(name) });
      });
    }
    if (units.length) put(10, { picture: "sign:stop", label: "Stop", act: () => Main.command("stop") });
    if (units.some(Main.isSoldier)) put(11, { picture: "sign:march", label: "March", text: "Walk to a place and fight every enemy on the way", isOn: Realm.isAiming, act: () => Main.aim() });
    if (site && site.built === 1) {
      Object.entries(Realm.rules.kinds).filter(([, k]) => k.home === site.structure).forEach(([name, kind], i) =>
        put(i, { picture: `unit:${name}`, label: kind.label, price: kind.price, lock: kind.age > age ? Realm.rules.ages[kind.age].label : null, stats: kind, act: isMany => Main.train(site, name, isMany ? 5 : 1) }));
      const next = Realm.rules.ages[age + 1];
      if (site.structure === "TOWN_CENTER" && next) put(5, { picture: "sign:age", label: next.label, price: next.price, text: "New buildings and soldiers", act: () => Main.order("advance", site.id) });
    }
    if (units.length || site) put(14, { picture: "sign:remove", label: "Delete", act: () => Main.remove() });
    return list;
  }

  function drawOrders() {
    shown = orders();
    const slots = Array.from({ length: 15 }, (_, i) => shown.find(o => o.slot === i));
    patch($("orders"), slots.map((order, i) => order
      ? h("button", { key: order.picture, class: `order ${order.lock ? "locked" : order.price && !canPay(order.price) ? "poor" : ""}`, "aria-label": order.label, "aria-pressed": order.isOn == null ? null : String(order.isOn),
        onclick: e => run(order, e.shiftKey), onpointerenter: () => { tip = order.slot; drawTip(); }, onpointerleave: () => { tip = null; drawTip(); }, onfocus: null }, picture(order.picture + (order.picture.startsWith("site") ? `:${Realm.state.age}` : "")), h("kbd", {}, KEYS[i]))
      : h("span", { key: `empty${i}` })));
    drawTip();
  }

  function run(order, isMany) {
    if (order.lock) { Main.refuse(`You need the ${order.lock}.`); return; }
    order.act(isMany);
  }

  function drawTip() {
    const order = shown.find(o => o.slot === tip), box = $("tip");
    box.hidden = !order;
    if (!order) return;
    patch(box, h("h3", {}, order.label), order.price && h("ul", { class: "price" }, priceOf(order.price)), order.stats && facts(order.stats), order.text && h("p", {}, order.text), order.lock && h("p", { class: "warn" }, `Needs the ${order.lock}`));
  }
  const priceOf = price => price.map((p, i) => p > 0 && h("li", { class: p > Realm.state.stock[i] ? "short" : null }, picture(`stuff:${i}`), p));
  const facts = kind => h("ul", { class: "stats" }, kind.attack > 0 && h("li", { title: "Attack" }, picture("sign:attack"), kind.attack), h("li", { title: "Armour" }, picture("sign:armour"), kind.armour), kind.reach > 0 && h("li", { title: "Range" }, picture("sign:reach"), kind.reach));
  const meter = (part, isGold) => h("div", { class: `meter ${isGold ? "gold" : ""}` }, h("i", { fill: `${Math.max(0, Math.min(1, part)) * 100}%` }));

  /** The name of a rival. The things of the player and of nobody need none. */
  const owner = thing => thing.owner > 0 && h("p", { class: "owner" }, h("i", { ink: colourOf(thing.owner) }), Realm.rules.names[thing.owner]);

  function chosen() {
    const box = $("chosen"), ids = [...Realm.selection], units = ids.map(id => Realm.units.get(id)).filter(Boolean);
    if (units.length > 1) {
      patch(box, h("ul", { class: "crowd" }, units.slice(0, 60).map(u => h("li", { key: u.id }, h("button", { class: "mini", "aria-label": Realm.rules.kinds[u.kind].label, onclick: e => Main.choose(e.shiftKey ? ids.filter(id => id !== u.id) : [u.id]) }, picture(`unit:${u.kind}`), h("i", { fill: `${u.hp / Realm.rules.kinds[u.kind].hp * 100}%` }))))));
      return;
    }
    if (units.length === 1) {
      const [u] = units, kind = Realm.rules.kinds[u.kind];
      patch(box, picture(`unit:${u.kind}:${u.owner}`, { class: "face" }), h("div", { class: "facts" }, h("h2", {}, kind.label), owner(u), meter(u.hp / kind.hp), h("p", {}, `${u.hp}/${kind.hp}`), u.kind !== "DEER" && facts(kind),
        u.amount > 0 && h("ul", { class: "stats" }, h("li", {}, picture(`stuff:${u.load}`), u.amount))));
      return;
    }
    const site = Realm.sites.get(ids[0]), node = Realm.nodes.get(ids[0]);
    if (site) {
      const rule = Realm.rules.structures[site.structure];
      patch(box, picture(`site:${site.structure}:${MapView.ageOf(site.owner)}`, { class: "face" }), h("div", { class: "facts" }, h("h2", {}, rule.label), owner(site), meter(site.hp / rule.hp), h("p", {}, `${site.hp}/${rule.hp}`),
        site.built < 1 && [h("p", {}, "Under construction"), meter(site.built, true)]), site.queue && queue(site));
    } else if (node) {
      const rule = Realm.rules.growths[node.growth];
      patch(box, picture(`growth:${node.growth}`, { class: "face" }), h("div", { class: "facts" }, h("h2", {}, rule.label), h("ul", { class: "stats" }, h("li", {}, picture(`stuff:${rule.stuff}`), node.amount))));
    } else patch(box);
  }

  function queue(site) {
    const isAge = name => !Realm.rules.kinds[name], label = name => Realm.rules.kinds[name]?.label ?? Realm.rules.ages[Realm.state.age + 1].label;
    return h("div", { class: "queue" }, h("div", { class: "now" }, label(site.queue[0]), site.isWaiting ? h("span", { class: "warn" }, "No room: build a house") : meter(site.progress, true)),
      h("ol", {}, site.queue.map((name, i) => h("li", {}, h("button", { class: "mini", title: `Cancel ${label(name)}`, onclick: () => Main.order("cancel", site.id, i) }, picture(isAge(name) ? "sign:age" : `unit:${name}`))))));
  }

  function notices(list) {
    patch($("notices"), list.map(n => h("li", { key: n.key, class: n.tone }, n.x >= 0 ? h("button", { onclick: () => MapView.look(n.x, n.y) }, n.text) : n.text)));
  }

  function menu(isOpen) {
    const box = $("menu"); box.hidden = !isOpen;
    if (!isOpen) return;
    const HELP = [["Click", "Select. Drag for a group, two clicks for all of the same type"], ["Right click", "Order: walk, gather, build, attack. For a building: where new units go"], ["Drag with the right button", "Move the map. Also with the arrows or two fingers"], ["Wheel, pinch, + −", "Zoom"],
      ["March, then click", "Soldiers fight every enemy on the way"], ["Q to B", "The orders at the bottom left. With Shift: 5 units, or more than one building"], ["H", "Town center"], [".", "Next villager without work"], ["Control + 1 to 9", "Remember a group. Its number selects it again"], ["P", "Pause"]];
    patch(box, h("div", {}, h("h1", {}, "Hearth and Crown"), h("dl", {}, HELP.flatMap(([a, b]) => [h("dt", {}, a), h("dd", {}, b)])),
      h("div", { class: "row" }, h("button", { class: "main", onclick: () => menu(false) }, "Continue"), h("button", { onclick: () => { Sound.toggle(); menu(true); } }, Sound.isOn ? "Sound on" : "Sound off"),
        h("button", { onclick: ask }, "New game"))));
    box.querySelector(".main").focus();
  }
  function ask() {
    const choice = (name, list) => h("div", { class: "speeds", role: "group", "aria-label": name }, list.map(([value, label]) => h("button", { "aria-pressed": String(wish[name] === value), onclick: () => { wish[name] = value; ask(); } }, label)));
    const isOver = Realm.state.isWon || Realm.state.lords[0][2];
    patch($("menu"), h("div", {}, h("h1", {}, "New game"), h("dl", { class: "choices" }, h("dt", {}, "Rivals"), h("dd", {}, choice("rivals", [[0, "None"], [1, "1"], [2, "2"], [3, "3"]])),
      wish.rivals > 0 && [h("dt", {}, "Level"), h("dd", {}, choice("level", [["EASY", "Easy"], ["NORMAL", "Normal"], ["HARD", "Hard"]]))]),
      !isOver && h("p", { class: "warn" }, "The town that you have now is lost."),
      h("div", { class: "row" }, h("button", { class: "main", onclick: () => { menu(false); Main.order("new", wish.rivals, wish.level); } }, "Start"), h("button", { onclick: () => menu(true) }, "Back"))));
  }

  /** The end of the war. The player can stay and look at the valley. */
  function end(how) {
    const isWon = how === "won", seconds = Math.floor(Realm.state.tick / Realm.rules.ticksPerSecond), two = n => String(n).padStart(2, "0"); $("menu").hidden = false;
    patch($("menu"), h("div", { class: "end" }, picture(isWon ? "sign:age" : "sign:remove"), h("h1", {}, isWon ? "Victory" : "Your town has fallen"),
      h("p", {}, `${isWon ? "All your rivals have fallen. The valley is yours" : "Your last town center is gone"} after ${two(Math.floor(seconds / 3600))}:${two(Math.floor(seconds / 60) % 60)}:${two(seconds % 60)}.`),
      h("div", { class: "row" }, h("button", { class: "main", onclick: ask }, "New game"), h("button", { onclick: () => menu(false) }, isWon ? "Stay in this valley" : "Look at the map"))));
    $("menu").querySelector(".main").focus();
  }

  return {
    draw() { top(); lords(); drawOrders(); chosen(); }, notices, menu, end,
    get isMenuOpen() { return !$("menu").hidden; },
    /** True if the key belongs to an order. */
    key(letter, isMany) { const order = shown.find(o => KEYS[o.slot] === letter); if (order) run(order, isMany); return Boolean(order); },
  };
})();
