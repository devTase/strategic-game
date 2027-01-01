"use strict";
/* The deals for the trade carts: small camps with goods on the map, the work of each cart, and what it brought. */
const Deals = {};
{
  /** The colour of each good, for its number on the map and its sign on the small map. */
  const INKS = ["#ff9d86", "#d9a566", "#ffd873", "#dcdad0"], GEM = "#8fe0ee", GOODS = ["food", "wood", "gold", "stone"];
  /** The size of a picture on the map, the place of the middle of its tile in it, and the width of the drawing. */
  const WIDE = 156, TALL = 122, LEFT = 78, UP = 83, SCALE = 3.6, INK = 128;
  let deals = new Map(), ventures = new Map(), g;

  // --- Data

  /** A deal has a name and not a number, because its number can be the one of a unit. */
  const keyOf = number => `deal${number}`;

  function receive(s, isStart) {
    const before = isStart ? new Map() : ventures;
    deals = new Map(s.deals.map(d => [keyOf(d.number), { ...d, id: keyOf(d.number) }]));
    ventures = new Map(s.ventures.map(v => [v.unit, v]));
    for (const id of Realm.selection) if (String(id).startsWith("deal") && !deals.has(id)) Realm.selection.delete(id);
    if (!isStart) for (const v of ventures.values()) if (v.last && v.trips > (before.get(v.unit)?.trips ?? 0)) unload(v);
  }
  /** A cart is at home, so its load goes up as a number. */
  function unload({ unit, last: [stuff, amount, gems] }) {
    const { toX: x, toY: y } = Realm.units.get(unit) ?? {}, at = performance.now(); if (x == null) return;
    Realm.gains.push({ x, y, gold: amount, ink: INKS[stuff], at }); if (gems) Realm.gains.push({ x, y, gold: gems, ink: GEM, at: at + 350 });
    MapView.noise("coin", x, y);
  }
  const has = id => deals.has(id), chosen = () => deals.get([...Realm.selection][0]);
  const isCart = u => u.owner === 0 && u.kind === "CART", ruleOf = deal => Realm.rules.stalls[deal.stall];

  // --- Pictures

  const oval = (x, y, a, b, colour) => { g.fillStyle = colour; g.beginPath(); g.ellipse(x, y, a, b, 0, 0, 7); g.fill(); };
  const area = (points, colour) => { g.fillStyle = colour; g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); g.fill(); };
  const line = (points, colour, w) => { g.strokeStyle = colour; g.lineWidth = w; g.lineCap = g.lineJoin = "round"; g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.stroke(); };

  /** A roof of cloth on four posts, with its middle at (x, y). In the winter there is snow on it. */
  function awning(x, y, stripe, isSnowy) {
    for (const [dx, dy] of [[-20, -8], [20, -8], [-20, 4], [20, 4]]) line([[x + dx, y + dy], [x + dx, y + dy - 26]], "#5e4228", 2);
    area([[x - 24, y - 24], [x - 13, y - 42], [x + 13, y - 42], [x + 24, y - 24]], "#e9dcbc");
    for (let i = 0; i < 3; i++) area([[x - 16 + i * 16, y - 24], [x - 9 + i * 9, y - 42], [x - 4.6 + i * 9, y - 42], [x - 8 + i * 16, y - 24]], stripe);
    area([[x - 24, y - 24], [x + 24, y - 24], [x + 24, y - 20], [x - 24, y - 20]], "#c9b88f");
    if (isSnowy) { area([[x - 20, y - 31], [x - 13, y - 44], [x + 13, y - 44], [x + 20, y - 31], [x + 8, y - 34], [x - 6, y - 30]], "#f2f6fb"); }
  }
  function table(x, y, wide) {
    area([[x - wide, y - 9], [x + wide, y - 9], [x + wide, y + 2], [x - wide, y + 2]], "#6d4a2a"); area([[x - wide - 2, y - 13], [x + wide + 2, y - 13], [x + wide, y - 8], [x - wide, y - 8]], "#b98048");
  }
  function sack(x, y, top) { oval(x, y - 5, 5.6, 6.4, "#c9b58a"); oval(x - 1.6, y - 6, 3, 4.6, "#e0d0a8"); oval(x, y - 10.6, 3.6, 2, top); }
  function log(x, y, long) { line([[x, y], [x + long, y - long * .4]], "#7a5230", 7); line([[x, y - 2], [x + long, y - long * .4 - 2]], "#9a6c40", 2); oval(x, y, 3.4, 3.6, "#e0bd84"); oval(x, y, 1.6, 1.8, "#b98a50"); }
  function block(x, y, r) { area([[x - r, y - r], [x, y - r * 1.5], [x + r, y - r], [x, y - r * .5]], "#d6d4ca"); area([[x - r, y - r], [x, y - r * .5], [x, y + r * .5], [x - r, y]], "#a7a69e"); area([[x + r, y - r], [x, y - r * .5], [x, y + r * .5], [x + r, y]], "#85847d"); }
  function person(x, y, colour, tool) { g.save(); g.translate(x, y); g.scale(1.1, 1.1); Figures.draw(g, { kind: "VILLAGER", colour, heading: .6, step: null, act: null, tool, load: null }); g.restore(); }

  const STALLS = {
    FARMERS(isSnowy) {
      awning(-14, 0, "#b5734f", isSnowy); person(-22, 0, "#8a7a5c"); table(-12, 6, 19);
      for (const [x, c] of [[-25, "#c23a2c"], [-12, "#7da03c"], [1, "#d98d3a"]]) { oval(x, -4, 6, 3, "#8a6238"); for (let i = 0; i < 5; i++) oval(x - 4 + i * 2, -6 - i % 2 * 1.6, 2, 2, c); }
      sack(24, 8, "#e8cf82"); sack(35, 5, "#e8cf82"); sack(30, 14, "#e8cf82");
    },
    WOODCUTTERS(isSnowy) {
      for (const [x, y] of [[-42, 6], [-32, 10], [-22, 14], [-37, -1], [-27, 3], [-32, -8]]) log(x, y, 34);
      if (isSnowy) line([[-32, -13], [2, -26.6]], "#f2f6fb", 4);
      person(22, 2, "#8a7a5c", "axe"); oval(36, 12, 8, 4.6, "#6d4a2a"); area([[28, 12], [28, 4], [44, 4], [44, 12]], "#7a5230"); oval(36, 4, 8, 4, "#e0bd84"); line([[37, 3], [46, -12]], "#8a6238", 2.2); area([[33, 4], [35, -4], [41, -2], [38, 5]], "#c3cad0");
    },
    STONECUTTERS(isSnowy) {
      for (const [x, y, r] of [[-34, 2, 11], [-15, 6, 11], [-24, 14, 9], [-25, -9, 10]]) block(x, y, r);
      if (isSnowy) area([[-35, -19], [-25, -24], [-15, -19], [-25, -15]], "#f2f6fb");
      for (const foot of [[12, 8], [44, 8], [30, -8]]) line([foot, [28, -44]], "#6d4a2a", 2.8); line([[28, -42], [28, -14]], "#c9b58a", 1.4); block(28, -2, 8); person(5, 12, "#8a7a5c", "pick");
    },
    GOLD_WASHERS(isSnowy) {
      awning(-18, -2, "#9c8a5e", isSnowy); sack(-30, 6, "#ffd34a"); sack(-19, 9, "#ffd34a");
      area([[2, 0], [38, -14], [46, -10], [10, 6]], "#8a6238"); area([[6, 0], [38, -12], [42, -10], [10, 3]], "#6fb0c4"); line([[14, 4], [14, 13]], "#5e4228", 2.4); line([[40, -8], [40, 6]], "#5e4228", 2.4);
      for (const [x, y] of [[12, 0], [20, -3], [27, -6], [34, -8]]) oval(x, y, 1.7, 1.1, "#ffe08a"); person(28, 14, "#8a7a5c"); oval(38, 13, 6, 3, "#5a5f66"); oval(38, 12.4, 4, 1.8, "#ffd34a");
    },
    PEDDLER(isSnowy) {
      for (const x of [-32, 8]) { oval(x, 6, 8.6, 8.6, "#3c2917"); oval(x, 6, 6.2, 6.2, "#b98048"); oval(x, 6, 2, 2, "#3c2917"); }
      area([[-42, -4], [18, -4], [14, 4], [-38, 4]], "#5a3a20"); area([[-42, -28], [18, -28], [18, -3], [-42, -3]], "#7c4a33"); for (let x = -36; x < 18; x += 9) line([[x, -27], [x, -4]], "rgb(40 20 10 / .4)", 1);
      area([[-46, -27], [-36, -42], [12, -42], [22, -27]], isSnowy ? "#f2f6fb" : "#d9c79a"); line([[-46, -27], [22, -27]], "#e0b24a", 2.6); area([[-28, -23], [2, -23], [2, -10], [-28, -10]], "#2c1a10");
      for (const [x, c] of [[-23, GEM], [-13, "#ff9db0"], [-3, "#b9f0a0"]]) { area([[x - 4, -17], [x, -21], [x + 4, -17], [x, -12]], c); area([[x - 4, -17], [x, -21], [x, -17]], "#ffffff"); }
      line([[18, -30], [27, -30], [27, -25]], "#5a3a20", 1.8); oval(27, -20, 7, 7, "rgb(255 200 90 / .35)"); oval(27, -20, 3, 4, "#ffd66e"); person(30, 10, "#8a7a5c");
    },
  };

  /** What a cart brings home. */
  const LOADS = [
    () => { for (const [x, c] of [[-17, "#c23a2c"], [-10.4, "#7da03c"], [-4, "#d98d3a"]]) { area([[x - 3.6, -17], [x - 3, -21], [x + 3, -21], [x + 3.6, -17]], "#8a6a40"); for (let i = 0; i < 4; i++) oval(x - 2.4 + i * 1.6, -21.6 - i % 2 * 1.4, 1.5, 1.5, c); } },
    () => { for (const [x, y] of [[-20, -18], [-15, -18], [-10, -18], [-17.5, -22], [-12.5, -22], [-15, -26]]) { line([[x, y], [x + 13, y - 1.6]], "#7a5230", 4.4); oval(x, y, 2.2, 2.3, "#e0bd84"); } },
    () => { area([[-20, -17], [-19, -24], [-8, -24], [-7, -17]], "#6d4522"); area([[-20, -17], [-19, -24], [-17.6, -24], [-18, -17]], "#e0b24a"); area([[-9.6, -17], [-9.8, -24], [-8, -24], [-7, -17]], "#e0b24a"); for (let i = 0; i < 6; i++) oval(-17.4 + i * 1.8, -24.6 - i % 2, 1.5, 1.2, "#ffe08a"); oval(-3.6, -19, 3.4, 3.2, "#c9b58a"); },
    () => { for (const [x, y, r] of [[-17, -18.6, 4.6], [-8.6, -18.6, 5], [-2.6, -18.4, 3.4], [-13, -24, 4.4]]) { area([[x - r, y + 2], [x - r * .8, y - r * .7], [x, y - r], [x + r, y - r * .4], [x + r, y + 2]], "#8b8a84"); area([[x - r * .8, y - r * .7], [x, y - r], [x + r, y - r * .4], [x + r * .1, y]], "#d6d4ca"); } },
  ];
  /** The load on the cart that {@code figures.js} draws. */
  function load(context, stuff) { g = context; (LOADS[stuff] ?? LOADS[2])(); }

  const made = new Map();
  function artOf(stall, isSnowy) {
    const key = `${stall} ${isSnowy}`, ready = made.get(key); if (ready) return ready;
    const canvas = document.createElement("canvas"); canvas.width = Math.ceil(WIDE * SCALE); canvas.height = Math.ceil(TALL * SCALE); g = canvas.getContext("2d"); g.scale(SCALE * WIDE / INK, SCALE * WIDE / INK); g.translate(LEFT * INK / WIDE, UP * INK / WIDE);
    oval(0, 6, 56, 23, isSnowy ? "rgb(214 222 232 / .8)" : "rgb(132 104 66 / .42)"); oval(3, 9, 46, 15, "rgb(30 20 10 / .22)");
    STALLS[stall](isSnowy);
    const art = { canvas, x: -LEFT, y: -UP, width: WIDE, height: TALL }; made.set(key, art); return art;
  }
  /** Snow is there in the winter, and always in the north. */
  const artAt = deal => artOf(deal.stall, Ground.season === "WINTER" || Ground.codeAt(deal.x, deal.y) === "n");
  /** The picture for a panel. */
  function paint(context, stall, size) { const k = size / WIDE; context.drawImage(artOf(stall, false).canvas, 0, (size - TALL * k) / 2, size, TALL * k); }

  // --- On the map

  const placeOf = deal => toPlane(deal.x + .5, deal.y + .5);
  /** What the map draws together with the buildings and trees. */
  function things(isNear) { return [...deals.values()].filter(d => isNear(...placeOf(d), 90)).map(d => [d.x + d.y + 1, 3, d]); }
  function stand(context, deal) {
    const art = artAt(deal), [x, y] = placeOf(deal);
    if (Realm.selection.has(deal.id)) { context.strokeStyle = "#f0cf62"; context.lineWidth = 1.6; context.beginPath(); context.ellipse(x, y + 7, 71, 31, 0, 0, 7); context.stroke(); }
    context.drawImage(art.canvas, x + art.x, y + art.y, art.width, art.height);
  }
  /** What a click can find near this point of the picture. */
  function near(px, py, accepts) {
    return [...deals.values()].filter(accepts).map(d => { const [x, y] = placeOf(d); return { thing: d, depth: d.x + d.y + 1, x, y, art: artAt(d), isOn: Math.abs(px - x) < 60 && py < y + 32 && py > y - 100 }; }).filter(t => Math.abs(px - t.x) < WIDE && Math.abs(py - t.y) < TALL);
  }

  /** The good and the amount above each deal, and the ways of the carts that the player selected. */
  function draw(context, isNear, zoom, now) {
    g = context; const k = 1 / Math.max(.75, zoom);
    for (const id of Realm.selection) if (ventures.has(id)) way(Realm.units.get(id), now);
    for (const deal of deals.values()) {
      const [x, y] = placeOf(deal); if (isNear(x, y, 90)) price(deal, x, y - 74 - 8 * k, k);
    }
  }
  function price(deal, x, y, k) {
    g.font = `700 ${13 * k}px system-ui, sans-serif`; g.textAlign = "left"; g.textBaseline = "middle";
    const text = g.measureText(deal.amount).width, wide = text + (deal.gems ? 46 : 30) * k, left = x - wide / 2;
    g.fillStyle = "rgb(24 15 9 / .88)"; g.strokeStyle = deal.isDangerous ? "#e0503a" : "#d8b25c"; g.lineWidth = 1.5 * k; g.beginPath(); g.roundRect(left, y - 11 * k, wide, 22 * k, 11 * k); g.fill(); g.stroke();
    g.drawImage(MapView.signOf(`stuff:${ruleOf(deal).stuff}`), left + 5 * k, y - 8 * k, 16 * k, 16 * k); g.fillStyle = "#fff3d2"; g.fillText(deal.amount, left + 23 * k, y + .6 * k);
    if (deal.gems) g.drawImage(MapView.signOf("sign:gem"), left + wide - 20 * k, y - 7 * k, 14 * k, 14 * k);
  }
  /** Where a cart goes now, or null if it waits. */
  function goalOf(unit) {
    if (!ventures.has(unit.id)) return null;
    const deal = deals.get(keyOf(ventures.get(unit.id)?.deal)); if (deal) return [deal.x + .5, deal.y + .5];
    const site = Realm.sites.get(unit.target), size = site && Realm.rules.structures[site.structure].size / 2;
    return site && unit.isWalking ? [site.x + size, site.y + size] : null;
  }
  function way(unit, now) {
    const goal = unit && goalOf(unit); if (!goal) return;
    g.setLineDash([6, 6]); g.lineDashOffset = -now / 60; g.strokeStyle = "rgb(244 234 208 / .7)"; g.lineWidth = 1.6;
    g.beginPath(); g.moveTo(...toPlane(unit.x, unit.y)); g.lineTo(...toPlane(...goal)); g.stroke(); g.setLineDash([]);
  }

  // --- In the panel

  /** The nearest cart that can go to this deal: one without a load, and first of all one without work. */
  function cartFor(deal) {
    const rank = u => (u.task === "IDLE" ? 0 : u.task === "ROVE" && u.amount === 0 ? 200 : 1e4) + Math.hypot(u.x - deal.x, u.y - deal.y);
    return [...Realm.units.values()].filter(isCart).sort((a, b) => rank(a) - rank(b))[0];
  }
  function orders(units, put) {
    const carts = units.filter(isCart), deal = chosen(), list = carts.map(u => u.id).join(",");
    if (carts.length && carts.length === units.length) put(0, { picture: "sign:route", label: "Look for deals", text: "Goes to camps on the map and brings their goods home, again and again", isOn: carts.every(u => u.task === "ROVE"), act: () => send(0, list) });
    if (deal && !deal.cart) put(0, { picture: "unit:CART", label: "Send a cart", act: () => { const cart = cartFor(deal); if (cart) send(deal.number, cart.id); else Main.refuse("You have no trade cart."); } });
  }
  async function send(number, list) { if (await Main.order("seek", number, list)) Sound.play("order"); }

  const good = (stuff, amount) => amount > 0 && h("li", { key: stuff, title: GOODS[stuff] ?? "gems" }, Panel.picture(GOODS[stuff] ? `stuff:${stuff}` : "sign:gem"), amount);
  /** What a cart does now, in one line. */
  function news(unit, v) {
    const deal = deals.get(keyOf(v.deal));
    if (unit.task !== "ROVE") return null;
    if (v.isStuck) return "Finds no way";
    if (v.isTrading) return `Loads at the ${ruleOf(deal).label}`;
    if (deal) return `Goes to the ${ruleOf(deal).label}`;
    return unit.amount > 0 ? "Brings its load home" : "Looks for the next deal";
  }
  function facts(unit) {
    const v = ventures.get(unit.id); if (!v) return null;
    return h("div", { class: "facts wide", key: "venture" }, h("p", {}, news(unit, v)), v.gems > 0 && h("ul", { class: "stats" }, good(4, v.gems)),
      v.trips > 0 && [h("p", {}, `Brought home in ${v.trips} ${v.trips === 1 ? "trip" : "trips"}`), h("ul", { class: "stats" }, v.earned.map((amount, i) => good(i, amount)))]);
  }
  function panel(deal) {
    return [Panel.picture(`deal:${deal.stall}`, { class: "face" }), h("div", { class: "facts" }, h("h2", {}, ruleOf(deal).label), h("ul", { class: "stats" }, good(ruleOf(deal).stuff, deal.amount), good(4, deal.gems)),
      h("p", {}, deal.cart ? "Your cart is on its way" : `Leaves in ${clock(deal.left)}`), deal.isDangerous && h("p", { class: "warn" }, "Enemies are near, so it gives more"))];
  }

  const inkOf = deal => deal.gems ? GEM : INKS[ruleOf(deal).stuff];
  Object.assign(Deals, { receive, has, chosen, all: () => deals.values(), inkOf, paint, load, things, stand, near, draw, orders, send, facts, panel, cartFor, goalOf });
}
