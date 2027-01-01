"use strict";
/* The ornaments of the town on the map and in the menu: what stands where, the one in the hand of the player, the store, and the beauty of the town. */
const Ornaments = {};
{
  /** A page of the menu has this many places. */
  const PLACES = 10;
  const GOODS = ["food", "wood", "gold", "stone"], GROUP_SIGNS = { WAYS: "COBBLED_ROAD", GARDENS: "FLOWER_BED", WATER: "VILLAGE_FOUNTAIN", LIGHTS: "STREET_LANTERN", YARDS: "WOODEN_BENCH" };
  let decor = null, pieces = new Map(), flat = [], tall = [], tiles = new Map(), painted = "", group = null, turned = 0, stroke = null, g;

  // --- Data

  const plane = (x, y) => [(x - y) * 32, (x + y) * 16], keyOf = (x, y) => y * 4096 + x, ruleOf = id => Realm.rules.decor.ornaments.find(o => o.id === id);
  const stored = id => decor?.store[id] ?? 0, canPay = (rule, count = 1) => rule.price.every((p, i) => p * count <= Realm.state.stock[i]) && rule.gems * count <= Realm.state.gems;
  const has = id => pieces.has(id), chosen = () => pieces.get([...Realm.selection][0]);

  function receive(s, isStart) {
    if (isStart) { decor = null; pieces = new Map(); group = null; stroke = null; }
    if (s.decor) { decor = s.decor; build(); Tailoring.receive(decor); Joys.receive(decor.joys, isStart); }
    for (const id of Realm.selection) if (String(id).startsWith("orn") && !pieces.has(id)) Realm.selection.delete(id);
  }

  function build() {
    const { ornaments } = Realm.rules.decor; pieces = new Map(); tiles = new Map(); painted = "";
    for (const [number, index, x, y] of decor.pieces) {
      const rule = ornaments[index], id = `orn${number}`, piece = { id, number, charm: rule.id, rule, x, y, size: rule.size, place: plane(x, y), seed: Math.abs(number) % 97 };
      pieces.set(id, piece);
      for (let v = 0; v < rule.size; v++) for (let u = 0; u < rule.size; u++) tiles.set(keyOf(x + u, y + v), piece);
    }
    // Ways are below the other flat things, and what is nearer comes later.
    const order = (a, b) => b.rule.isWay - a.rule.isWay || a.x + a.y + a.size - b.x - b.y - b.size, all = [...pieces.values()];
    flat = all.filter(p => Charms.DRAWN[p.charm].isFlat).sort(order); tall = all.filter(p => !Charms.DRAWN[p.charm].isFlat);
  }
  const at = (x, y) => tiles.get(keyOf(x, y));
  /** A way goes on into each other way, and a hedge only into a hedge. {@code more} has the tiles of a line that is not there yet. */
  function maskOf(rule, x, y, more) {
    return rule.isLine ? Charms.maskOf((du, dv) => { const other = at(x + du, y + dv)?.rule; return Boolean(more?.has(keyOf(x + du, y + dv))) || Boolean(other) && (rule.isWay ? other.isWay : other.id === rule.id); }) : 0;
  }
  const isWhite = (x, y) => Ground.codeAt(x, y) === "n", artAt = (rule, x, y, more) => Charms.art(rule.id, { age: Realm.state.age, season: Ground.season, isWhite: isWhite(x, y), mask: maskOf(rule, x, y, more) });
  /** The pictures change only with the season, the age and the neighbours. */
  function dress() {
    const look = `${Ground.season} ${Realm.state.age}`; if (look === painted) return; painted = look; const style = Art.styleOf(Realm.state.age);
    for (const p of pieces.values()) {
      p.art = artAt(p.rule, p.x, p.y);
      p.look = { style, season: isWhite(p.x, p.y) ? "WINTER" : Ground.season, isCold: Ground.season === "WINTER" || isWhite(p.x, p.y), seed: p.seed, isDim: false };
    }
  }

  // --- On the map

  const isShown = (p, isNear) => isNear(p.place[0], p.place[1] + p.size * 16, p.size * 32 + 24);
  const isDim = () => Realm.state.siege.isNight || Realm.state.season.weather === "STORM" || Realm.state.season.id === "WINTER";
  /** Roads and all that lies on the ground, below everybody. */
  function ground(context, isNear, now) {
    if (!decor) return; g = context; dress(); const near = flat.filter(p => isShown(p, isNear));
    for (const p of near) paint(p); for (const p of near) { ring(p); live(p, now); }
  }
  function paint({ art, place: [x, y] }) { g.drawImage(art.canvas, x + art.x, y + art.y, art.width, art.height); }
  function live(p, now) { if (!Charms.LIFE[p.charm]) return; p.look.isDim = isDim(); Charms.live(g, p.charm, ...p.place, now, p.look); }
  function ring(p) { if (Realm.selection.has(p.id)) { g.strokeStyle = "#f0cf62"; g.lineWidth = 1.6; outline(p.x, p.y, p.size); g.stroke(); } }
  function outline(x, y, size) {
    g.beginPath(); [[0, 0], [size, 0], [size, size], [0, size]].forEach(([a, b], i) => i ? g.lineTo(...plane(x + a, y + b)) : g.moveTo(...plane(x + a, y + b))); g.closePath();
  }
  /** What the map sorts together with the buildings. */
  function things(isNear) { return tall.filter(p => isShown(p, (x, y, m) => isNear(x, y, m + 60))).map(p => [p.x + p.y + p.size, 3, p]); }
  function stand(context, p) { g = context; ring(p); if (!Charms.DRAWN[p.charm].isMoving) paint(p); live(p, performance.now()); }
  /** The light of the ornaments in the red night, for the sky. */
  function lamps(isNear, zoom) {
    const lit = [...pieces.values()].filter(p => Charms.LAMPS[p.charm] && isShown(p, isNear));
    return lit.map(p => {
      const [dy, r] = Charms.LAMPS[p.charm], [x, y] = MapView.toScreen(p.x + p.size / 2, p.y + p.size / 2);
      return [x, y + (dy - 16) * zoom, r * zoom];
    });
  }
  /** What a click can find near this point of the picture. */
  function near(px, py, accepts) {
    dress();
    const isClose = ({ size, place: [x, y] }) => Math.abs(px - x) < size * 32 + 24 && py > y - 110 && py < y + size * 32 + 16;
    return [...pieces.values()].filter(p => isClose(p) && accepts(p)).map(p => {
      const [x, y] = p.place, v = (py - y) / 32 - (px - x) / 64, u = (py - y) / 32 + (px - x) / 64;
      return { thing: p, depth: Charms.DRAWN[p.charm].isFlat ? -2 : p.x + p.y + p.size, x, y, art: p.art, isOn: u >= 0 && v >= 0 && u < p.size && v < p.size };
    });
  }

  // --- The hand: one ornament that the player places or moves, a line of it, or the broom

  const hand = () => Realm.ghost?.charm ? Realm.ghost : null;
  function take(charm, moved = null) {
    const isSame = !moved && hand()?.charm === charm; Realm.isAiming = false; stroke = null;
    Realm.ghost = isSame ? null : { charm, moved, rule: charm === "BROOM" ? { size: 1, isLine: true } : ruleOf(charm) };
    if (hand() && mouse) follow(...mouse); Panel.draw();
  }
  let mouse = null;
  function follow(sx, sy) { const { rule } = hand(), [x, y] = MapView.toMap(sx, sy); Realm.ghost.x = Math.round(x - rule.size / 2); Realm.ghost.y = Math.round(y - rule.size / 2); }
  const isNearTown = (x, y) => Realm.towns.some(t => t.owner === 0 && t.built === 1 && Math.hypot(t.x + Realm.rules.structures.TOWN_CENTER.size / 2 - x, t.y + Realm.rules.structures.TOWN_CENTER.size / 2 - y) <= Realm.rules.decor.reach);
  /** True if the ornament can have this tile. The server examines it again. */
  function isFree(rule, x, y, moved) {
    const other = at(x, y); if (!Realm.isFree(x, y, "HOUSE") || [...Deals.all()].some(d => d.x === x && d.y === y)) return false;
    return !other || other === moved || Boolean(rule.isWay && other.rule.isWay && other.rule !== rule);
  }
  const fits = ({ rule, x, y, moved }) => isNearTown(x + rule.size / 2, y + rule.size / 2) && tilesOf(x, y, rule.size).every(([u, v]) => isFree(rule, u, v, moved));
  const tilesOf = (x, y, size) => Array.from({ length: size * size }, (_, i) => [x + i % size, y + Math.floor(i / size)]);

  async function put(isMore) {
    const ghost = hand(), { charm, x, y, moved } = ghost; if (!isMore || moved) { Realm.ghost = null; Panel.draw(); }
    if (await (moved ? Main.order("shift", moved.number, x, y) : Main.order("plant", charm, x, y))) { MapView.noise("plant", x, y); return; }
    // The place was not good, so the ornament is in the hand again.
    if (!Realm.ghost) { Realm.ghost = ghost; Panel.draw(); }
  }
  async function draw({ charm, from, x, y }) {
    if (await (charm === "BROOM" ? Main.order("sweep", "-", ...from, x, y) : Main.order("pave", charm, ...from, x, y))) MapView.noise(charm === "BROOM" ? "sweep" : "pave", x, y);
  }
  async function putAway(p = chosen()) { if (p && await Main.order("putaway", p.number)) Sound.play("sweep"); }

  /** The mouse or a finger comes down with the hand. True if a line starts there. */
  function press(x, y) {
    follow(x, y); const isLine = Boolean(hand().rule.isLine && !hand().moved);
    if (isLine) Realm.ghost.from = [Realm.ghost.x, Realm.ghost.y];
    return isLine;
  }
  /** The end of a line, or the place of one ornament. */
  function release() { const ghost = hand(); if (!ghost) return; if (ghost.from) { draw(ghost); Realm.ghost.from = null; } else put(false); }

  const canvas = MapView.canvas, stop = e => { e.preventDefault(); e.stopImmediatePropagation(); };
  // This file comes before main.js, so these see a click first. All other clicks go on.
  canvas.addEventListener("pointerdown", e => {
    if (!hand() || e.button !== 0 || e.ctrlKey) return; stop(e); canvas.focus({ preventScroll: true });
    if (press(e.clientX, e.clientY)) { stroke = e.pointerId; canvas.setPointerCapture(e.pointerId); } else put(e.shiftKey);
  });
  canvas.addEventListener("pointermove", e => { mouse = [e.clientX, e.clientY]; if (hand()) follow(...mouse); });
  canvas.addEventListener("pointerup", e => { if (stroke !== e.pointerId) return; stroke = null; const ghost = hand(); if (!ghost?.from) return; stop(e); release(); });
  canvas.addEventListener("pointercancel", () => { stroke = null; if (hand()) Realm.ghost.from = null; });

  /** What the hand holds, below the mouse. */
  function drawHand(context) {
    const ghost = hand(); if (!ghost || ghost.x == null || !decor) return; g = context; dress();
    if (ghost.rule.isLine && !ghost.moved) { drawLine(ghost); return; }
    const isNearby = isNearTown(ghost.x + ghost.rule.size / 2, ghost.y + ghost.rule.size / 2);
    for (const [x, y] of tilesOf(ghost.x, ghost.y, ghost.rule.size)) tint(x, y, isNearby && isFree(ghost.rule, x, y, ghost.moved));
    preview(ghost.rule, ghost.x, ghost.y, null, fits(ghost) ? .95 : .6);
  }
  function preview(rule, x, y, more, strength) {
    const art = artAt(rule, x, y, more), place = plane(x, y); g.globalAlpha = strength; g.drawImage(art.canvas, place[0] + art.x, place[1] + art.y, art.width, art.height); g.globalAlpha = 1;
    if (!rule.isLine && strength > .9) Charms.live(g, rule.id, ...place, performance.now(), { style: Art.styleOf(Realm.state.age), season: Ground.season, isCold: Ground.season === "WINTER" || isWhite(x, y), seed: 0 });
  }
  function tint(x, y, isGood) { outline(x, y, 1); g.fillStyle = isGood ? "rgb(120 200 90 / .38)" : "rgb(214 60 40 / .5)"; g.fill(); }
  /** The tiles below the broom. The ones with a way shine. */
  function drawBroom(line) {
    for (const [x, y] of line) {
      const hit = at(x, y)?.rule.isLine; outline(x, y, 1); g.fillStyle = hit ? "rgb(255 196 90 / .6)" : "rgb(244 234 208 / .2)"; g.fill();
      if (hit) { g.strokeStyle = "#ffd873"; g.lineWidth = 1.4; g.stroke(); }
    }
  }
  function drawLine(ghost) {
    const { rule } = ghost, line = Realm.lineOf(ghost); if (ghost.charm === "BROOM") { drawBroom(line); return; }
    const isGood = ([x, y]) => isNearTown(x + .5, y + .5) && isFree(rule, x, y), free = line.filter(isGood), more = new Set(free.map(([x, y]) => keyOf(x, y)));
    for (const [x, y] of line) if (at(x, y)?.rule !== rule) tint(x, y, more.has(keyOf(x, y)));
    for (const [x, y] of free.sort((a, b) => a[0] + a[1] - b[0] - b[1])) preview(rule, x, y, more, .9);
    if (ghost.from) label(rule, free.length, line.length > Realm.rules.decor.longest, ...plane(ghost.x + .5, ghost.y + .5));
  }
  /** The price of a line. The store comes first. */
  function tagOf(rule, count, isLong) {
    const own = Math.min(count, stored(rule.id)), bought = count - own, price = rule.price.map((p, i) => p * bought && `${p * bought} ${GOODS[i]}`);
    return { text: Words.say(isLong ? "Too long" : [own && `${own} from the store`, ...price].filter(Boolean).join(", ")), isPoor: isLong || !canPay(rule, bought) };
  }
  /** What the 3D view shows of the hand: its tiles, where its forms stand, and the price of a line. */
  function inHand() {
    const ghost = hand(); if (!ghost || ghost.x == null || !decor) return null; const { rule, x, y, moved } = ghost;
    if (!rule.isLine || moved) { const isNearby = isNearTown(x + rule.size / 2, y + rule.size / 2); return { rule, forms: [[x, y]], tiles: tilesOf(x, y, rule.size).map(([u, v]) => [u, v, isNearby && isFree(rule, u, v, moved) ? "free" : "taken"]) }; }
    const line = Realm.lineOf(ghost); if (ghost.charm === "BROOM") return { rule, forms: [], tiles: line.map(([u, v]) => [u, v, at(u, v)?.rule.isLine ? "way" : "air"]) };
    const forms = line.filter(([u, v]) => isNearTown(u + .5, v + .5) && isFree(rule, u, v)), more = new Set(forms.map(([u, v]) => keyOf(u, v))), tiles = line.filter(([u, v]) => at(u, v)?.rule !== rule).map(([u, v]) => [u, v, more.has(keyOf(u, v)) ? "free" : "taken"]);
    return { rule, forms, more, tiles, tag: ghost.from && { at: [x + .5, y + .5], ...tagOf(rule, forms.length, line.length > Realm.rules.decor.longest) } };
  }
  /** The price of a line at its end. */
  function label(rule, count, isLong, px, py) {
    const { text, isPoor } = tagOf(rule, count, isLong), k = 1 / MapView.camera.zoom; if (!text) return;
    g.font = `600 ${14 * k}px Georgia, serif`; g.textAlign = "center"; g.textBaseline = "middle"; const wide = g.measureText(text).width + 18 * k, y = py - 30 - 16 * k;
    g.fillStyle = "rgb(24 15 9 / .9)"; g.beginPath(); g.roundRect(px - wide / 2, y - 12 * k, wide, 24 * k, 4 * k); g.fill();
    g.fillStyle = isPoor ? "#ff8a6c" : "#f4ead0"; g.fillText(text, px, y + .5 * k);
  }

  // --- In the menu and in the panel

  const inGroup = id => Realm.rules.decor.ornaments.filter(o => o.group === id);
  /** The last page of the menu to build: the groups, and the ornaments of the one that is open. */
  function orders(put) {
    if (!decor) return;
    put(13, { picture: "sign:broom", label: "Take ways away", text: "Draw a line over roads and hedges. They wait in the store", isOn: hand()?.charm === "BROOM", act: () => take("BROOM") });
    if (!group) {
      Realm.rules.decor.groups.filter(x => inGroup(x.id).length).forEach((x, i) => put(i, { picture: `ornament:${GROUP_SIGNS[x.id] ?? inGroup(x.id)[0].id}`, label: x.label, act: () => open(x.id) }));
      return;
    }
    const all = inGroup(group), isLong = all.length > PLACES - 1, step = isLong ? PLACES - 2 : PLACES - 1, first = turned * step;
    all.slice(first, first + step).forEach((rule, i) => put(i, order(rule)));
    if (isLong) put(PLACES - 2, { picture: "sign:route", label: "More", mark: "›", act: () => { turned = (turned + 1) % Math.ceil(all.length / step); Panel.draw(); } });
    put(PLACES - 1, { picture: "sign:return", label: "All ornaments", mark: "‹", act: () => open(null) });
  }
  function open(id) { group = id; turned = 0; if (hand()) Realm.ghost = null; Panel.draw(); }
  function order(rule) {
    const own = stored(rule.id), origin = decor.origins[rule.id], isPlaced = rule.isRare && !origin && !own, needs = own ? null : isPlaced ? "Stands in your town" : origin ?? null;
    const act = isPlaced ? () => show(rule) : needs ? () => Main.refuse(`${origin}.`) : () => take(rule.id);
    return { picture: `ornament:${rule.id}`, label: rule.label, price: own || rule.gems || rule.isRare ? null : rule.price, gems: own ? null : rule.gems || null, mark: own > 0 ? own : null, text: worth(rule), needs, isOn: hand()?.charm === rule.id && !hand().moved, act };
  }
  /** What one more of this ornament gives. Only the first ones of a kind count. */
  function worth(rule) {
    if (rule.isRare) return `Beauty ${rule.beauty}`;
    const count = [...pieces.values()].filter(p => p.rule === rule).length;
    return count < rule.counted ? `Beauty ${rule.beauty} for each of the first ${rule.counted}. You have ${count}` : `No more beauty after ${rule.counted}`;
  }
  /** Shows where the only one of its kind stands. */
  function show(rule) { const piece = [...pieces.values()].find(p => p.rule === rule); if (piece) MapView.look(piece.x + rule.size / 2, piece.y + rule.size / 2); }

  /** The orders for an ornament that the player selected. */
  function choices(put) {
    const piece = chosen(); if (!piece) return; const more = order(piece.rule);
    put(0, { picture: "sign:shift", label: "Move", isOn: Boolean(hand()?.moved), act: () => take(piece.charm, piece) });
    if (!more.needs) put(1, { ...more, label: `One more ${piece.rule.label}` });
    put(14, { picture: "sign:remove", label: "Take away", text: "It waits in the store", act: () => putAway(piece) });
  }
  /** The middle of the panel: the ornament that the player selected, or the beauty of the town while the menu shows the ornaments. */
  function card(isMenu) {
    const box = document.getElementById("chosen"), piece = chosen();
    if (piece) patch(box, panel(piece)); else if (isMenu && isOpen()) patch(box, beauty()); else return false;
    return true;
  }
  const panel = piece => [Panel.picture(`ornament:${piece.charm}`, { class: "face" }), h("div", { class: "facts" }, h("h2", {}, piece.rule.label), h("p", {}, `Beauty ${piece.rule.beauty}`)), beauty()];
  /** The beauty of the town, its level, and the prize of the next one. */
  function beauty() {
    const { beauty: levels, most } = Realm.rules.decor, next = levels[decor.level], last = levels[decor.level - 1], from = last?.least ?? 0;
    return h("div", { class: "facts wide beauty", key: "beauty" }, h("h3", {}, last?.label ?? "Your town", h("span", { title: "Beauty of the town" }, Panel.picture("sign:beauty"), decor.beauty)),
      next ? [Panel.meter((decor.beauty - from) / (next.least - from), true), h("p", {}, next.label, h("span", {}, Panel.picture("sign:beauty"), next.least, Panel.picture("sign:gem"), `+${next.gems}`))] : h("p", {}, "The most beautiful town of all"), pieces.size > most * .8 && h("p", { class: "warn" }, `${pieces.size} of ${most} ornaments`));
  }
  /** True while the menu of the villagers shows the ornaments. */
  const isOpen = () => decor && Main.chosenUnits().some(u => u.kind === "VILLAGER");

  /** The picture for the menu and the panel. A way shows a piece of a road. */
  function icon(context, id, size) {
    const rule = ruleOf(id), { tall, isFlat } = Charms.DRAWN[id], age = Realm.state.age, road = 1 << 2 | 1 << 5, art = Charms.art(id, { age, season: Ground.season, mask: rule.isLine ? road : 0 });
    const wide = rule.size * 64 + 8, high = isFlat ? rule.size * 32 + 16 : rule.size * 32 + tall * .86, k = size * .94 / Math.max(wide, high);
    context.translate(size / 2, size / 2 + (isFlat ? 0 : tall * .43 * k) - rule.size * 16 * k); context.scale(k, k); context.drawImage(art.canvas, art.x, art.y, art.width, art.height);
    if (!rule.isLine) Charms.live(context, id, 0, 0, 2600, { style: Art.styleOf(age), season: Ground.season, isCold: Ground.season === "WINTER", seed: 3 });
  }

  Object.assign(Ornaments, { inHand, mask: maskOf, all: () => pieces.values(), receive, icon, has, chosen, ground, things, stand, lamps, near, drawHand, orders, choices, card, putAway, take, at, open, press, follow, release, isInHand: () => Boolean(hand()) });
}
