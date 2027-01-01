"use strict";
/* The small map: the land around the camera, and never the complete map. It also knows how the page learns the explored land. */
const SmallMap = {};
{
  /** So many tiles on each side. The camera is in the middle. */
  const SPAN = 150, DOT = 2;
  const canvas = document.getElementById("small"), g = canvas.getContext("2d");
  let span = SPAN, corner = null, base, ratio = 1, k = 1, chests = [], dens = [], densAt = -1e9, baseAt = -1e9;

  const LAND = { g: [98, 118, 50], d: [146, 124, 76], s: [190, 168, 118], f: [112, 146, 140], w: [52, 96, 126], o: [30, 78, 112], n: [222, 228, 236] };
  /** What the season changes. */
  const YEAR = { SPRING: { g: [92, 130, 56] }, SUMMER: {}, AUTUMN: { g: [150, 104, 44] }, WINTER: { g: [206, 214, 224], d: [178, 170, 152] } };
  const TINT = { TREE: [44, 70, 30], GOLD: [240, 200, 70], STONE: [190, 190, 186], BERRIES: [186, 60, 80], MEAT: [170, 80, 60], CHEST: [255, 226, 120], FISH: [150, 196, 210] };
  const DARK = [14, 11, 8], OUTSIDE = [0, 0, 0];

  function resize(now) { ratio = now; canvas.width = canvas.clientWidth * ratio; canvas.height = canvas.clientHeight * ratio; }
  function measure() {
    span = Math.min(SPAN, Math.round(Realm.rules.size * .6)); corner = null;
    base = document.createElement("canvas"); base.width = base.height = span;
  }
  const renew = () => { baseAt = -1e9; };

  /** A part of the map of 32 x 32 tiles. Each character has four tiles. */
  function learn(number, tiles) {
    const n = Realm.rules.size, side = Math.ceil(n / 32), left = number % side * 32, top = Math.floor(number / side) * 32;
    for (let i = 0; i < tiles.length; i++) {
      const four = parseInt(tiles[i], 16); if (!four) continue;
      const x = left + i % 8 * 4, y = top + (i >> 3);
      for (let bit = 0; bit < 4; bit++) if (four >> bit & 1) Realm.explored[y * n + x + bit] = 1;
    }
  }

  // --- Places

  /** The first tile. */
  function cornerOf() {
    const { x, y } = MapView.camera, [tx, ty] = toTile(x, y);
    return [Math.round(tx - span / 2), Math.round(ty - span / 2)];
  }
  const isOn = ({ x, y }) => x > corner[0] && y > corner[1] && x < corner[0] + span && y < corner[1] + span;
  const spot = (x, y) => [canvas.width / 2 + (x - corner[0] - y + corner[1]) * k, (x - corner[0] + y - corner[1]) * k / 2];
  /** The same for something that the player must find. Outside of the small map it stands at the edge. */
  function pin(x, y) {
    const half = span / 2, u = x - corner[0] - half, v = y - corner[1] - half, far = Math.max(Math.abs(u), Math.abs(v)) / (half - 6), f = far > 1 ? 1 / far : 1;
    return [...spot(corner[0] + half + u * f, corner[1] + half + v * f), far <= 1];
  }
  /** The tile below the mouse. */
  function tileOf(e) {
    const box = canvas.getBoundingClientRect(), [left, top] = cornerOf(), scale = canvas.clientWidth / 2 / span;
    const a = (e.clientX - box.left - canvas.clientWidth / 2) / scale, b = (e.clientY - box.top) / scale * 2;
    return [left + (a + b) / 2, top + (b - a) / 2];
  }

  // --- The land

  function paintBase() {
    const look = { ...LAND, ...YEAR[Ground.season], ...Realm.state.season.isFrozen && { w: [166, 200, 220] } };
    const image = base.getContext("2d").createImageData(span, span);
    chests = [];
    for (let i = 0; i < span * span; i++) paintTile(image.data, i, look);
    base.getContext("2d").putImageData(image, 0, 0);
  }
  function paintTile(data, i, look) {
    const n = Realm.rules.size, x = i % span + corner[0], y = Math.floor(i / span) + corner[1], tile = y * n + x;
    const isInside = x >= 0 && y >= 0 && x < n && y < n, isKnown = isInside && Realm.explored[tile];
    const node = isKnown && Realm.tiles[tile] ? Realm.nodes.get(Realm.tiles[tile]) : null, tint = node && TINT[node.growth];
    if (node?.growth === "CHEST") chests.push(node);
    const colour = tint ?? (isKnown ? look[Realm.rules.land[tile]] : isInside ? DARK : OUTSIDE), light = tint || !isKnown ? 1 : Realm.visible[tile] ? 1.1 : .72;
    data[i * 4] = colour[0] * light; data[i * 4 + 1] = colour[1] * light; data[i * 4 + 2] = colour[2] * light; data[i * 4 + 3] = 255;
  }

  // --- What stands on it

  function draw(now) {
    if (now - densAt > 1500) { dens = [...Realm.nodes.values()].filter(Realm.denOf); densAt = now; }
    const next = cornerOf(), w = canvas.width;
    if (!corner || next[0] !== corner[0] || next[1] !== corner[1] || now - baseAt > 400) { corner = next; paintBase(); baseAt = now; }
    k = w / 2 / span;
    g.setTransform(1, 0, 0, 1, 0, 0); g.clearRect(0, 0, w, canvas.height); g.save();
    g.setTransform(k, k / 2, -k, k / 2, w / 2, 0); g.beginPath(); g.rect(0, 0, span, span); g.clip();
    g.imageSmoothingEnabled = true; g.drawImage(base, 0, 0); g.translate(-corner[0], -corner[1]);
    drawSites(); drawUnits(); drawCircles();
    g.restore();
    drawSigns(); drawPings(now); drawView();
  }
  function drawSites() {
    for (const site of Realm.sites.values()) {
      if (!isOn(site)) continue;
      const { size, isBarrier } = Realm.rules.structures[site.structure], edge = isBarrier ? DOT * .1 : Math.max(.3, (DOT * 1.3 - size) / 2);
      g.fillStyle = lightOf(site.owner); g.fillRect(site.x - edge, site.y - edge, size + edge * 2, size + edge * 2);
    }
  }
  function drawUnits() {
    const units = [...Realm.units.values()].filter(isOn);
    for (const unit of units) if (unit.kind !== "DEER") { g.fillStyle = unit.owner === 0 ? "#fff" : lightOf(unit.owner); g.fillRect(unit.x - DOT / 2, unit.y - DOT / 2, DOT, DOT); }
    for (const c of chests) { g.fillStyle = "#ffe27a"; circle(c.x + .5, c.y + .5, DOT * .7); g.fill(); }
    for (const unit of units) if (unit.hero) { g.fillStyle = lightOf(unit.owner); g.strokeStyle = "#fff"; g.lineWidth = DOT * .35; circle(unit.x, unit.y, DOT * 1.1); g.fill(); g.stroke(); }
  }
  function drawCircles() {
    const ward = Realm.state.ward.circle, hunt = Realm.state.hunt;
    if (ward) { g.strokeStyle = "#d8f6ff"; g.lineWidth = 1.6 * ratio / k; circle(...ward); g.stroke(); }
    if (hunt && !hunt.spot) { g.strokeStyle = "#ffd84a"; g.lineWidth = 2 * ratio / k; circle(hunt.circle[0], hunt.circle[1], Math.max(3, hunt.circle[2])); g.stroke(); }
  }
  function drawSigns() {
    for (const site of Realm.towns) if (!site.owner || isOn(site)) { const [x, y, isHere] = pin(site.x + 2, site.y + 2); house(x, y, (isHere ? 5 : 6) * ratio, lightOf(site.owner)); }
    for (const d of dens) if (isOn(d)) den(...spot(d.x + .5, d.y + .5), 4.4 * ratio);
    for (const d of Deals.all()) if (isOn(d)) bale(...spot(d.x + .5, d.y + .5), 4 * ratio, Deals.inkOf(d));
    for (const t of Toys.all()) if (isOn(t)) Toys.dot(g, ...spot(t.x + .5, t.y + .5), 4 * ratio);
    const hunt = Realm.state.hunt, tale = Tale.spot(), { throne } = Realm.state;
    if (throne) event(...pin(...throne.place).slice(0, 2), 10 * ratio, throne.holder < 0 ? "throne" : "CROWN", Gloom.inkOf(throne));
    if (hunt) { const [x, y, isHere] = pin(...hunt.spot ?? hunt.circle); if (hunt.spot || !isHere) cross(x, y, 4 * ratio); }
    const flame = Story.place(); if (flame) event(...pin(...flame).slice(0, 2), 9 * ratio, "story", "#ffb040");
    if (tale) event(...pin(tale[1], tale[2]).slice(0, 2), 9 * ratio, tale[0]);
    Lurker.sign(g, pin, ratio);
    for (const [, kind, x, y] of Realm.state.bosses) if (kind !== "GNASH") skull(...pin(x, y).slice(0, 2), 5 * ratio);
  }
  function drawPings(now) {
    for (const p of Realm.pings) {
      const t = (now - p.at) / 2500; if (t > 1) continue;
      const [x, y] = pin(p.x, p.y), r = (2 + (t * 3 % 1) * 9) * ratio;
      g.strokeStyle = `rgb(255 90 60 / ${1 - t})`; g.lineWidth = 2 * ratio; g.beginPath(); g.ellipse(x, y, r * 1.41, r * .71, 0, 0, 7); g.stroke();
    }
  }
  /** The part of the map that is on the screen. */
  function drawView() {
    const { clientWidth: w, clientHeight: tall } = MapView.canvas;
    shape([[0, 0], [w, 0], [w, tall], [0, tall]].map(([x, y]) => spot(...MapView.toMap(x, y))));
    g.strokeStyle = "#f4ead0"; g.lineWidth = ratio; g.stroke();
  }

  // --- Signs

  function circle(x, y, r) { g.beginPath(); g.arc(x, y, r, 0, 7); }
  function shape(points) { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); }
  function house(x, y, r, colour) {
    shape([[x - r, y], [x, y - r], [x + r, y], [x + r * .7, y], [x + r * .7, y + r * .8], [x - r * .7, y + r * .8], [x - r * .7, y]]);
    g.fillStyle = colour; g.strokeStyle = "#1d1008"; g.lineWidth = r * .32; g.lineJoin = "round"; g.stroke(); g.fill();
  }
  function den(x, y, r) {
    g.beginPath(); g.moveTo(x - r, y + r * .7); g.lineTo(x - r, y - r * .2); g.quadraticCurveTo(x, y - r * 1.8, x + r, y - r * .2); g.lineTo(x + r, y + r * .7); g.closePath();
    g.fillStyle = "#140c07"; g.strokeStyle = "#ffb04a"; g.lineWidth = 1.4 * ratio; g.fill(); g.stroke();
  }
  function bale(x, y, r, colour) {
    shape([[x, y - r], [x + r, y], [x, y + r], [x - r, y]]);
    g.fillStyle = colour; g.strokeStyle = "#1d1008"; g.lineWidth = 1.4 * ratio; g.stroke(); g.fill();
  }
  function cross(x, y, r) {
    g.beginPath(); g.moveTo(x - r, y - r); g.lineTo(x + r, y + r); g.moveTo(x + r, y - r); g.lineTo(x - r, y + r);
    g.strokeStyle = "#ffd84a"; g.lineWidth = 2 * ratio; g.stroke();
  }
  function event(x, y, r, name, colour = "#ffd35a") {
    g.fillStyle = "#1d1008"; g.strokeStyle = colour; g.lineWidth = 1.4 * ratio; circle(x, y, r); g.fill(); g.stroke();
    g.drawImage(MapView.signOf(`sign:${name}`), x - r * .8, y - r * .8, r * 1.6, r * 1.6);
  }
  function skull(x, y, r) {
    g.fillStyle = "#1d1008"; circle(x, y, r * 1.25); g.fill();
    g.fillStyle = "#ffe9cf"; circle(x, y - r * .15, r * .85); g.fill(); g.fillRect(x - r * .45, y + r * .3, r * .9, r * .6);
    g.fillStyle = "#b3261a"; for (const e of [-.36, .36]) { circle(x + e * r, y - r * .1, r * .24); g.fill(); }
  }

  // --- The mouse

  /** @param go sends the selection to a tile. It returns false if nobody can go */
  function listen(go) {
    let held = null;
    canvas.addEventListener("pointerdown", e => {
      if (!Realm.state) return;
      const [x, y] = tileOf(e);
      if (e.button === 2 || e.ctrlKey) { if (go(x, y)) MapView.mark(x, y, "move"); return; }
      canvas.setPointerCapture(e.pointerId); MapView.look(x, y); held = tileOf(e);
    });
    // The small map moves with the camera, so a drag counts from the last place of the mouse.
    canvas.addEventListener("pointermove", e => { if (!held) return; const [x, y] = tileOf(e); MapView.slide(x - held[0], y - held[1]); held = tileOf(e); });
    for (const name of ["pointerup", "pointercancel"]) canvas.addEventListener(name, () => { held = null; });
  }

  // The large map asks this file too, so nobody can call it before both of them are here.
  // A phone that turns tells it before the page has its new size, so the window event comes too early.
  new ResizeObserver(() => MapView.resize()).observe(MapView.canvas);
  Object.assign(SmallMap, { resize, measure, renew, learn, draw, listen, dens: () => dens });
}
