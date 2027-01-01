"use strict";
/* What happens on the field of a great battle: the blocks and their soldiers, who falls, arrows, stones, dust and flags.
   The server sends only blocks. The page makes the soldiers, their steps and their arrows from them. */
const WarPlay = {};
{
  const STAND = 0, MARCH = 1, FIGHT = 2, SHOOT = 3, FLEE = 4, GONE = 5, POLL = 125;
  /** Milliseconds for one walk or one blow of all pictures. */
  const BEAT = { FOOT: 700, SPEARS: 720, ARCHERS: 700, RIDERS: 430, MACHINES: 1100 }, BLOW = { FOOT: 760, SPEARS: 900, ARCHERS: 1300, RIDERS: 700, MACHINES: 3900 };
  /** So many of the fallen are sharp also from near. The others are only on the ground. */
  const MOST_SHARP = 6000, MOST_FALLING = 260, MOST_ARROWS = 1600, MOST_DUST = 260;
  const blocks = new Map(), corps = new Map();
  let number = 0, size = 1, owner = -1, time = 0, pace = 1, falling = [], fallen = [], arrows = [], dust = [], blasts = [], view = WarLens.view, isFlat = false;
  // The rows of one frame, sorted by the line of the picture that they stand on.
  const items = [], heads = new Int32Array(4096), nexts = [];

  function start(war) {
    blocks.clear(); corps.clear(); falling = []; fallen = []; arrows = []; dust = []; blasts = [];
    number = war.number; size = war.size; owner = war.owner;
  }

  const countOf = (block, men) => Math.min(block.most, Math.ceil(block.most * men / block.start));

  function receive(war) {
    const now = performance.now(), isNew = war.number !== number; if (isNew) start(war);
    pace = war.winner >= 0 ? 1 : war.isBegun ? war.pace : 1;
    for (const c of war.corps) corps.set(c.id, Object.assign(corps.get(c.id) ?? { look: WarPaint.lookOf(c, owner), feats: c.featNumber }, c));
    for (const [id, corpsId, x, y, degrees, men, state, foe, heart, from] of war.blocks) {
      const c = corps.get(corpsId), [inRow, rows] = c.look.ranks;
      let b = blocks.get(id);
      if (!b) { b = { id, corps: c, x, y, degrees, start: from, most: Math.min(from, inRow * rows), isLeft: c.side === 1, next: 0 }; b.count = countOf(b, men); blocks.set(id, b); }
      const isJump = !war.isBegun || Math.hypot(x - b.x, y - b.y) > 80;
      Object.assign(b, { fx: isJump ? x : b.x, fy: isJump ? y : b.y, tx: x, ty: y, from: now, men, foe, heart, degrees });
      const cos = Math.cos(degrees * Math.PI / 180); if (Math.abs(cos) > .2) b.isLeft = cos < 0;
      if (state !== b.state) { if (state === FIGHT) blasts.push({ kind: "meet", x, y, at: time }); b.state = state; }
      lose(b, countOf(b, men), isNew);
    }
    for (const c of corps.values()) { gather(c); if (c.featNumber > c.feats) { c.feats = c.featNumber; blasts.push({ kind: c.feat, x: c.at[0], y: c.at[1], at: time }); noise("feat", ...c.at, 1); } }
  }

  /** The middle and the heart of a battalion. */
  function gather(c) {
    let x = 0, y = 0, heart = 0, n = 0;
    for (const b of blocks.values()) if (b.corps === c && b.state < FLEE) { x += b.x; y += b.y; heart += b.heart; n++; }
    if (n) c.at = [x / n, y / n]; else c.at ??= c.place;
    c.heart = n ? heart / n / 100 : 0;
  }

  function lose(b, count, isOld) {
    for (let i = b.count; i > count; i--) {
      const side = b.isLeft ? -1 : 1, one = { look: b.corps.look, isLeft: b.isLeft, x: b.x + (side * Math.random() * .6 + Math.random() - .5) * 11 * size, y: b.y + (Math.random() - .5) * 19 * size, at: time + Math.random() * 260 };
      if (isOld || falling.length >= MOST_FALLING) lie(one); else falling.push(one);
    }
    b.count = count;
  }
  /** Who fell stays on the ground. */
  function lie(one) {
    if (isFlat) stamp(one);
    fallen.push(one); if (fallen.length > MOST_SHARP) fallen.splice(0, 300);
  }
  function stamp(one) {
    const [a, b] = WarLand.toPicture(one.x, one.y); one.a = a; one.b = b;
    WarLand.stamp((g, k) => {
      g.fillStyle = "rgb(60 22 12 / .22)"; g.beginPath(); g.ellipse(a * k, b * k, 2.6 * k, 1.1 * k, 0, 0, 7); g.fill();
      g.globalAlpha = .82; WarPaint.fall(g, one.look, one.isLeft, 1, a * k, b * k, k); g.globalAlpha = 1;
    });
  }
  /** The 2D picture begins or ends. Who fell before lies on its land too. */
  function paint(wish) { isFlat = wish; if (isFlat) fallen.forEach(stamp); }

  /** A sound at a place of the field. */
  function noise(name, x, y, loud = 1) {
    const [near, side] = lens().hear(x, y); Sound.hit(name, near * loud, side);
  }
  const lens = () => War3.stage?.lens ?? WarLens, toScreen = (x, y, up) => lens().toScreen(x, y, up), toField = (x, y) => lens().toField(x, y);

  // --- What moves

  function live(b, seconds) {
    const { arm } = b.corps, isMoving = b.state === MARCH || b.state === FLEE;
    if (isMoving && dust.length < MOST_DUST && Math.random() < seconds * (arm === "RIDERS" ? 5 : 1.1) * pace) dust.push({ x: b.x + (Math.random() - .5) * 18, y: b.y + (Math.random() - .5) * 18, at: time, life: arm === "RIDERS" ? 1500 : 1000, wide: arm === "RIDERS" ? 9 : 5 });
    if (b.state === FIGHT) {
      if (Math.random() < seconds * .9 * pace) noise(Math.random() < .6 ? "clash" : arm === "RIDERS" ? "thump" : "block", b.x, b.y, .8);
      if (dust.length < MOST_DUST && Math.random() < seconds * .35) dust.push({ x: b.x, y: b.y, at: time, life: 1300, wide: 5 });
    }
    if (b.state !== SHOOT || time < b.next) return;
    const foe = blocks.get(b.foe); if (!foe) return;
    const isMachine = arm === "MACHINES", count = isMachine ? 2 : Math.min(9, Math.ceil(b.count / 9)); b.next = time + (isMachine ? 3900 : 1000 + Math.random() * 500);
    noise(isMachine ? "fling" : "flight", b.x, b.y, .8);
    for (let i = 0; i < count && arrows.length < MOST_ARROWS; i++) {
      const far = Math.hypot(foe.x - b.x, foe.y - b.y);
      arrows.push({ isStone: isMachine, x: b.x + (Math.random() - .5) * 14, y: b.y + (Math.random() - .5) * 18, tx: foe.x + (Math.random() - .5) * 20, ty: foe.y + (Math.random() - .5) * 20, at: time + Math.random() * (isMachine ? 300 : 420), life: far * (isMachine ? 5.4 : 4.6) + 200, high: far * (isMachine ? .3 : .2) + 8 });
    }
  }

  function advance(seconds) {
    const now = performance.now(); time += seconds * 1000 * pace;
    for (const b of blocks.values()) {
      if (b.state === GONE) continue;
      const t = Math.min(1, (now - b.from) / POLL); b.x = b.fx + (b.tx - b.fx) * t; b.y = b.fy + (b.ty - b.fy) * t;
      if (pace) live(b, seconds);
    }
    for (const c of corps.values()) gather(c);
    falling = falling.filter(one => { if (time - one.at < 420) return true; lie(one); return false; });
    dust = dust.filter(d => time - d.at < d.life); blasts = blasts.filter(b => time - b.at < 1200);
    arrows = arrows.filter(a => { if (time - a.at < a.life) return true; land(a); return false; });
  }
  function land(a) {
    if (a.isStone) { noise("boulder", a.tx, a.ty); for (let i = 0; i < 4; i++) dust.push({ x: a.tx + (Math.random() - .5) * 9, y: a.ty + (Math.random() - .5) * 9, at: time, life: 1300, wide: 8 }); }
    else if (isFlat && Math.random() < .12) { const [x, y] = WarLand.toPicture(a.tx, a.ty); WarLand.stamp((g, k) => { g.strokeStyle = "rgb(60 42 24 / .7)"; g.lineWidth = .8; g.beginPath(); g.moveTo(x * k, y * k); g.lineTo(x * k + (a.tx < a.x ? 2.4 : -2.4), y * k - 5); g.stroke(); }); }
  }

  // --- The picture

  function put(line, item) {
    const row = Math.max(0, Math.min(heads.length - 1, Math.round(line))), i = items.length;
    items.push(item); nexts[i] = heads[row]; heads[row] = i;
  }

  function putBlock(b) {
    const { look, arm } = b.corps, [inRow, rows] = look.ranks, [x, y] = toScreen(b.x, b.y), room = 22 * size * view.scale;
    if (x < -room || y < -room || x > view.width + room || y > view.height + room * 2) return;
    const sheet = WarPaint.find(look, b.isLeft, view.scale, size); if (!sheet) return;
    const used = Math.min(rows, Math.ceil(b.most / inRow)), least = Math.floor(b.count / used), more = b.count % used, { STEPS } = WarPaint;
    const walk = 1 + Math.floor((time / BEAT[arm] + b.id * .137) % 1 * STEPS), blow = 1 + STEPS + Math.floor((time / BLOW[arm] + b.id * .137) % 1 * STEPS);
    for (let r = 0; r < used; r++) {
      const count = least + ((r * 7 + b.id * 3) % used < more ? 1 : 0); if (!count) continue;
      const isBusy = b.state === SHOOT || b.state === FIGHT && (r + b.id) % 3 > 0, picture = b.state === MARCH || b.state === FLEE ? walk : isBusy ? blow : 0;
      const line = y + ((r + .5) / used - .5) * 19 * size * WarLand.SQUASH * view.scale;
      put(line, { sheet, picture, count, isLeft: b.isLeft, x: x + Math.sin(b.id * 5 + r * 2.4) * view.scale * 1.5, y: line });
    }
  }

  function draw(g, chosen, hovered) {
    WarPaint.start(); heads.fill(-1); items.length = 0;
    const { canvas, SHARP } = WarLand, { scale, width, height } = view;
    g.imageSmoothingEnabled = true;
    g.drawImage(canvas, (view.a - width / 2 / scale) * SHARP, (view.b - height / 2 / scale) * SHARP, width / scale * SHARP, height / scale * SHARP, 0, 0, width, height);
    if (scale > 4) WarLand.grass(g, view);
    for (const id of chosen) ring(g, corps.get(id), "rgb(255 240 170 / .5)"); if (hovered != null && !chosen.has(hovered)) ring(g, corps.get(hovered), "rgb(255 255 255 / .28)");
    if (scale > 4) for (const one of fallen) { const x = (one.a - view.a) * scale + width / 2, y = (one.b - view.b) * scale + height / 2; if (x > -40 && y > -40 && x < width + 40 && y < height + 40) WarPaint.fall(g, one.look, one.isLeft, 1, x, y, scale); }
    for (const b of blocks.values()) if (b.state !== GONE && b.count) putBlock(b);
    for (const one of falling) { const [x, y] = toScreen(one.x, one.y); put(y, { one, x, y }); }
    trees();
    for (const head of heads) for (let i = head; i >= 0; i = nexts[i]) item(g, items[i]);
    clouds(g); shots(g); for (const b of blasts) blast(g, b);
  }

  function item(g, it) {
    if (it.sheet) WarPaint.row(g, it.sheet, it.picture, it.count, it.isLeft, it.x, it.y, view.scale);
    else if (it.one) WarPaint.fall(g, it.one.look, it.one.isLeft, Math.max(0, Math.min(1, (time - it.one.at) / 420)), it.x, it.y, view.scale);
    else { const { art, size: k } = it.tree, s = k * view.scale; g.globalAlpha = it.alpha; g.drawImage(art.canvas, it.x + art.x * s, it.y + art.y * s, art.width * s, art.height * s); g.globalAlpha = 1; }
  }

  /** Trees above soldiers let the player see them. */
  function trees() {
    const busy = new Set();
    for (const b of blocks.values()) if (b.state !== GONE && WarLand.isWood(b.x, b.y)) for (let i = -1; i < 2; i++) for (let j = -1; j < 3; j++) busy.add(`${Math.round(b.x / 22) + i} ${Math.round(b.y / 22) + j}`);
    for (const tree of WarLand.trees) {
      const x = (tree.a - view.a) * view.scale + view.width / 2, y = (tree.b - view.b) * view.scale + view.height / 2, room = 30 * view.scale;
      if (x > -room && x < view.width + room && y > -5 && y < view.height + room) put(y, { tree, x, y, alpha: busy.has(`${Math.round(tree.x / 22)} ${Math.round(tree.y / 22)}`) ? .38 : 1 });
    }
  }

  function ring(g, c, colour) {
    if (!c) return;
    g.fillStyle = colour;
    for (const b of blocks.values()) if (b.corps === c && b.state < FLEE) { const [x, y] = toScreen(b.x, b.y); g.beginPath(); g.ellipse(x, y, 13.5 * size * view.scale, 9.4 * size * view.scale, 0, 0, 7); g.fill(); }
  }

  let puff = null, stone = null;
  function boulder() {
    if (stone) return stone;
    const [canvas, p] = WarPaint.canvasOf(32, 32); stone = canvas;
    for (const [x, y, r, colour] of [[16, 16, 15, "#4e4a43"], [14.5, 14, 12, "#77736a"], [12, 11, 6, "#9b978c"]]) { p.fillStyle = colour; p.beginPath(); p.arc(x, y, r, 0, 7); p.fill(); }
    return stone;
  }
  function clouds(g) {
    if (!puff) { const [canvas, p] = WarPaint.canvasOf(64, 64), light = p.createRadialGradient(32, 32, 2, 32, 32, 32); light.addColorStop(0, "rgb(206 186 146 / .55)"); light.addColorStop(1, "rgb(206 186 146 / 0)"); p.fillStyle = light; p.fillRect(0, 0, 64, 64); puff = canvas; }
    for (const d of dust) { const t = (time - d.at) / d.life, [x, y] = toScreen(d.x, d.y), r = d.wide * (.6 + t) * view.scale; g.globalAlpha = Math.sin(Math.min(1, t) * Math.PI) * .7; g.drawImage(puff, x - r, y - r * .8 - t * 5 * view.scale, r * 2, r * 1.5); }
    g.globalAlpha = 1;
  }

  /** All arrows are one line for the canvas, so a rain of them costs little. */
  function shots(g) {
    const k = view.scale, at = (a, t) => { const [x, y] = toScreen(a.x + (a.tx - a.x) * t, a.y + (a.ty - a.y) * t); return [x, y - Math.sin(t * Math.PI) * a.high * k - 3 * k * (1 - t)]; };
    g.strokeStyle = "rgb(44 30 18 / .85)"; g.lineWidth = Math.max(1, k * .22); g.beginPath();
    for (const a of arrows) {
      const t = (time - a.at) / a.life; if (t < 0) continue;
      const [x, y] = at(a, t);
      if (a.isStone) { const [sx, sy] = toScreen(a.x + (a.tx - a.x) * t, a.y + (a.ty - a.y) * t); g.globalAlpha = .35; g.drawImage(boulder(), sx - k, sy, 2 * k, .9 * k); g.globalAlpha = 1; g.drawImage(boulder(), x - 1.1 * k, y - 1.1 * k, 2.2 * k, 2.2 * k); continue; }
      const [bx, by] = at(a, Math.max(0, t - .03)), gap = Math.hypot(x - bx, y - by) || 1, long = 2.6 * k; g.moveTo(x, y); g.lineTo(x - (x - bx) / gap * long, y - (y - by) / gap * long);
    }
    g.stroke();
  }

  const LIGHTS = { meet: "255 246 214", RALLY: "255 214 110", HASTE: "170 230 200", BIND: "150 200 240", WARD: "130 180 255", STRIKE: "255 130 70", FURY: "255 90 70" };
  function blast(g, b) {
    const t = (time - b.at) / 1200, [x, y] = toScreen(b.x, b.y), r = (b.kind === "meet" ? 12 : b.kind === "STRIKE" ? 110 : 200) * (.3 + t * .7) * view.scale;
    g.strokeStyle = `rgb(${LIGHTS[b.kind]} / ${(1 - t) * (b.kind === "meet" ? .5 : .9)})`; g.lineWidth = (b.kind === "meet" ? 1 : 5 * (1 - t) + 1) * Math.max(1, view.scale * .6); g.beginPath(); g.ellipse(x, y, r, r * WarLand.SQUASH, 0, 0, 7); g.stroke();
  }

  // --- What is below the mouse

  /** The battalion at this place of the picture, or null. */
  function pick(sx, sy) {
    let best = null, least = 1;
    for (const b of blocks.values()) { if (b.state >= FLEE) continue; const k = lens().scaleAt(b.x, b.y), [x, y] = toScreen(b.x, b.y, 2), gap = Math.hypot(sx - x, (sy - y + (isFlat ? 2 * k : 0)) * 1.4) / Math.max(15 * size * k, 14); if (gap < least) { least = gap; best = b.corps.id; } }
    return best;
  }

  Object.defineProperties(WarPlay, Object.getOwnPropertyDescriptors({ receive, advance, draw, paint, pick, toScreen, toField, noise, corps, blocks, get lens() { return lens(); }, get fallen() { return fallen; }, get dust() { return dust; }, get arrows() { return arrows; }, get blasts() { return blasts; }, get time() { return time; }, get pace() { return pace; }, get size() { return size; }, get fighting() { let n = 0; for (const b of blocks.values()) if (b.state === FIGHT) n++; return n; }, reset() { number = 0; } }));
}
