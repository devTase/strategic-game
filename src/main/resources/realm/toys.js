"use strict";
/* The toys of the events on the map: data, clicks and the answer to each click. A click shows its effect at once, and the engine decides the game. Their pictures are in toyart.js. */
const Toys = {};
{
  /** What a click can hit around the place of a toy: half of its width, and how far up and down. */
  const AREA = { TABLE: [44, 82, 18], MILESTONE: [44, 92, 16], HAMMER: [52, 134, 20], HORNS: [44, 62, 24], LANTERNS: [58, 106, 18], LANCE: [44, 104, 16] };
  const SOUND = { TABLE: "tug", MILESTONE: "creak", HAMMER: "snip", HORNS: "shimmer", LANTERNS: "flourish", LANCE: "straw" };
  /** A game that the page ended and the engine did not comes back after this time. */
  const DOUBT = 1500, RUN = 900, INKS = ["#ff9d86", "#d9a566", "#ffd873", "#dcdad0"], QUIET = new Set(["HAMMER", "LANCE", "HORNS"]);
  /** The toys with what the page knows more: {@code l} is what the player did, and the ends of the games. */
  let toys = new Map(), ends = new Map(), runs = [], lastPlayed = 0, tick = 0, tickAt = 0, glide = null, isOver = false;
  const rules = () => Realm.rules.fair.toy, mod = (a, n) => (a % n + n) % n;

  // --- The clock of the engine

  /** The tick of the engine now. The answers come ten times each second, and the swing must not jump. */
  function timeOf() {
    const s = Realm.state, now = performance.now(), gone = (now - tickAt) / 100 * s.speed; tickAt = now; tick += gone;
    const real = s.tick + Math.min(6, (now - Toys.heardAt) / 100) * s.speed, gap = real - tick;
    tick = Math.abs(gap) > 8 ? real : tick + gap * Math.min(1, gone * .08); return tick;
  }
  const swing = t => Math.sin(2 * Math.PI * (timeOf() - t.at) / rules().swing);
  /** The click needs up to two ticks to the engine. With this the engine never stops a hit that the page shows, and sometimes it gives one more. */
  const WAY = 2;
  /** The last and the next place of the shield, how far it is on its way, and if it stops a hit. */
  function shieldOf(t) {
    const gone = Math.max(0, timeOf() - t.at), i = Math.floor(gone / rules().hold), list = t.moves, now = list[i % list.length];
    return [i ? list[(i - 1) % list.length] : now, now, Math.min(1, gone % rules().hold / 1.5), gone % rules().hold >= rules().late - WAY];
  }
  /** The quarter that points to the town, as in the engine. */
  function homeOf(t) {
    const site = Realm.towns.find(s => s.owner === 0); if (!site) return 0;
    const half = Realm.rules.structures.TOWN_CENTER.size / 2, dx = site.x + half - t.x - .5, dy = site.y + half - t.y - .5;
    return Math.abs(dx) >= Math.abs(dy) ? dx > 0 ? 0 : 2 : dy > 0 ? 1 : 3;
  }
  function ringOf([first, ...moves]) { return moves.reduce((ring, m) => { const [a, b] = [[0, 1], [1, 2], [0, 2]][m]; return ring === a ? b : ring === b ? a : ring; }, first); }

  // --- Data

  function receive(s, isStart) {
    const now = performance.now(), before = isStart ? new Map() : toys; Toys.heardAt = now;
    if (isStart) { Realm.rules.fair = s.fairRules; ends = new Map(); runs = []; lastPlayed = 0; tick = s.tick; tickAt = now; }
    toys = new Map(s.fair.toys.map(t => [t.id, { ...t, l: localOf(t, before.get(t.id), now) }]));
    for (const [number, ...result] of s.fair.played) {
      if (number <= lastPlayed) continue;
      lastPlayed = number; if (!isStart) settle(result, before);
    }
    forget(now);
  }
  /** The result of the engine, for an end that the page shows already or for a game that ended without a click. */
  function settle([id, event, x, y, isFine, spot, points, loot], before) {
    const end = ends.get(id) ?? finish({ id, event, x, y, isLucky: isFine, l: before.get(id)?.l ?? {} }, { isLeft: true, isFine, spot });
    Object.assign(end, { isFine, spot, points, loot });
  }
  function forget(now) {
    for (const [id, e] of ends) {
      const age = now - e.at;
      if (age > ToyArt.LONG) ends.delete(id);
      else if (age > DOUBT && e.points == null && toys.has(id)) { ends.delete(id); toys.get(id).l.isDone = false; }
    }
  }
  /** What the page remembers about a toy. The engine is right if they do not agree for a longer time. */
  function localOf(t, old, now) {
    if (!old) return { at: -1e6, came: now, born: now, step: t.step, turns: t.turn };
    const { l } = old, isSure = now - l.at > DOUBT / 2;
    if (t.event === "HORNS" && t.step > old.step) track(t, old, now);
    if (t.event === "LANTERNS" && t.step > old.step) { l.came = now; l.step = 1; l.heard = -1; }
    if (t.step > l.step || isSure) l.step = t.step;
    if (isSure && mod(l.turns, 4) !== t.turn) l.turns = t.turn;
    return l;
  }
  /** After the last tracks the stag itself is there. */
  const isStag = t => t.event === "HORNS" && t.step === 3;
  /** A light runs from the old tracks to the new ones, and they come when it is there. */
  function track(t, old, now) {
    runs.push({ from: [old.x, old.y], to: [t.x, t.y], at: now });
    old.l.came = now + (isStag(t) ? 300 : RUN); old.l.step = t.step;
    if (isStag(t)) MapView.noise("stag", t.x, t.y);
    follow(t);
  }
  /** The next tracks can be outside of the picture, so the camera goes there. */
  function follow(t) {
    const [x, y] = MapView.toScreen(t.x + .5, t.y + .5), w = MapView.canvas.clientWidth, tall = MapView.canvas.clientHeight;
    if (x > w * .2 && x < w * .78 && y > tall * .2 && y < tall * .66) return;
    glide = { x: x - w / 2, y: y - tall * .44, left: 1, at: performance.now() };
  }
  function slide(now) {
    if (!glide) return; const q = Math.min(1, (now - glide.at) / 900), left = 1 - q * q * (3 - 2 * q);
    MapView.pan(glide.x * (glide.left - left), glide.y * (glide.left - left)); glide.left = left; if (q === 1) glide = null;
  }
  function stretch(dx, dy) { for (const x of [...toys.values(), ...ends.values()]) { x.x += dx; x.y += dy; } for (const r of runs) { r.from = [r.from[0] + dx, r.from[1] + dy]; r.to = [r.to[0] + dx, r.to[1] + dy]; } }

  // --- One click

  const placeOf = t => toPlane(t.x + .5, t.y + .5);
  /** The toy below the mouse, and where the mouse is on it. The one in front comes first. */
  function under(sx, sy) {
    const [px, py] = toPlane(...MapView.toMap(sx, sy));
    return [...toys.values()].filter(t => !t.l.isDone).sort((a, b) => b.x + b.y - a.x - a.y).map(t => { const [x, y] = placeOf(t); return Town3.stage ? [t, ...Town3.beside(sx, sy, t.x + .5, t.y + .5)] : [t, px - x, py - y]; })
      .find(([t, x, y]) => { const [wide, up, down] = AREA[t.event]; return Math.abs(x) < wide && y > -up && y < down; });
  }
  /** True if the click was for a toy. */
  function press(sx, sy) {
    const found = under(sx, sy); if (!found) return false;
    const [t, x, y] = found, now = performance.now();
    if (!Realm.state.speed && QUIET.has(t.event)) { Main.refuse("The game has a pause."); return true; }
    const part = TOUCH[t.event](t, t.l, now, x, y);
    if (part != null) Main.order("fair", "touch", t.id, part);
    return true;
  }
  const hear = (t, name) => MapView.noise(name ?? SOUND[t.event], t.x, t.y) ?? (Realm.state.speed ? null : Sound.play(name ?? SOUND[t.event]));
  /** The last touch. The engine sends its result some moments later. */
  function finish(t, more) {
    const now = performance.now(), end = { id: t.id, event: t.event, x: t.x, y: t.y, isLucky: t.isLucky, turns: t.l.turns ?? homeOf(t), spot: 0, at: now, ...more }; t.l.isDone = true; ends.set(t.id, end);
    // The engine can correct the result while the stone falls, so the choice of a sound waits for its moment.
    for (const [late, choose] of NOISE[t.event]) setTimeout(() => { const name = choose(end); if (name) MapView.noise(name, end.x, end.y); }, late);
    return end;
  }
  const TOUCH = {
    TABLE(t, l, now) { l.at = now; l.step++; if (l.step >= 3) finish(t, { isFine: t.isLucky }); else hear(t); return 0; },
    MILESTONE(t, l, now) { l.at = now; l.turns++; hear(t); if (mod(l.turns, 4) === homeOf(t)) finish(t, { isFine: t.isLucky }); return 0; },
    HAMMER(t, l, now) { const place = swing(t); l.at = now; hear(t); finish(t, { spot: place * 100, isFine: Math.abs(place) <= rules().middle }); return 0; },
    HORNS(t, l, now) {
      // The next tracks come with the answer of the engine.
      if (now - l.came < (isStag(t) ? 0 : 250) || now - l.at < 400) return null;
      l.at = now; if (isStag(t)) finish(t, { isFine: true }); else hear(t); return 0;
    },
    LANTERNS(t, l, now, x) {
      if (!t.step) { if (now - l.at > 600) { l.at = now; hear(t); return 0; } return null; }
      if (!ToyArt.trick(t.moves, now - l.came).isReady) return null;
      const part = Math.max(0, Math.min(2, Math.round(x / ToyArt.CUP) + 1)), ring = ringOf(t.moves); l.at = now; finish(t, { part, spot: ring, isFine: part === ring }); return part;
    },
    LANCE(t, l, now, x, y) {
      const side = y < -58 && Math.abs(x) < 19 ? 2 : x < 0 ? 0 : 1, [, place, , isThere] = shieldOf(t); l.at = now; l.side = side; l.isStop = place === side && isThere;
      if (l.isStop) { l.wasStopped = true; hear(t, "blocked"); return side; }
      l.step++; hear(t); if (l.step >= 3) finish(t, { isFine: !l.wasStopped, spot: side }); return side;
    },
  };
  /** What the player hears at the end of each game: the time in milliseconds, and the sound or nothing. */
  const NOISE = {
    TABLE: [[0, () => "plop"], [300, e => e.isLucky && "golden"], [620, () => "bounce"], [1750, () => "scamper"]],
    MILESTONE: [[300, () => "upright"], [500, e => e.isLucky && "golden"], [1500, () => "chirp"]],
    HAMMER: [[270, e => e.isFine ? "tock" : "crunch"], [500, e => e.isFine ? "golden" : "sigh"]],
    HORNS: [[0, e => e.isFine && "greet"], [300, e => !e.isFine && "gallop"], [1100, e => e.isFine && "gallop"]],
    LANTERNS: [[0, () => "cup"], [260, e => e.isFine ? "ringfound" : "haha"], [1000, e => !e.isFine && "cup"]],
    LANCE: [[0, () => "straw"], [260, e => e.isFine && "golden"], [300, () => "cheep"], [880, () => "bucket"], [1300, () => "cheep"]],
  };

  // --- On the map

  const all = () => [...[...toys.values()].filter(t => !ends.has(t.id)), ...ends.values()];
  /** A toy stays bright: if nobody sees its land or the land behind it now, it comes above the fog. */
  const isLit = t => [0, 3].every(up => Realm.visible[(t.y - up) * Realm.rules.size + t.x - up] > 0);
  /** What the map draws together with the buildings and trees. */
  function things(isNear) { return all().filter(t => isLit(t) && isNear(...placeOf(t), 150)).map(t => [t.x + t.y + 1, 3, t]); }
  function stand(g, t) {
    if (t.isFlag) { Jubilee.flags(g, t); return; }
    const now = performance.now(), [x, y] = placeOf(t), hop = Jubilee.hop(t.id, now); g.save(); g.translate(x, y - hop);
    if (!t.l) { ToyArt.end(g, t, now); g.restore(); return; }
    const grow = Math.min(1, (now - t.l.born) / 400); if (grow < 1) { g.scale(grow, grow * (1 + Math.sin(grow * 3.14) * .25)); }
    if (t.event === "LANTERNS" && t.step) hearTrick(t, now);
    ToyArt.play(g, t, t.l, now); g.restore();
  }
  function hearTrick(t, now) { const { turn, isReady } = ToyArt.trick(t.moves, now - t.l.came); if (turn > (t.l.heard ?? -1) && turn >= 0 && !isReady) { t.l.heard = turn; MapView.noise("shuffle", t.x, t.y); } }

  /** The light on the way to the next tracks, and the points of each game. */
  function draw(g, isNear, zoom, now) {
    slide(now); Jubilee.draw(g, isNear, now); for (const t of all()) if (!isLit(t) && isNear(...placeOf(t), 150)) stand(g, t);
    const k = 1 / Math.max(.75, zoom);
    runs = runs.filter(r => now - r.at < RUN + 700);
    for (const r of runs) {
      const [ax, ay] = toPlane(r.from[0] + .5, r.from[1] + .5), [bx, by] = toPlane(r.to[0] + .5, r.to[1] + .5), n = Math.ceil(Math.hypot(bx - ax, by - ay) / 26);
      for (let i = 1; i < n; i++) { const t = (now - r.at - i / n * RUN) / 700; if (t > 0 && t < 1) ToyArt.glint(g, ax + (bx - ax) * i / n + (i % 2 ? 6 : -6), ay + (by - ay) * i / n - t * 8, 8 * Math.sin(t * 3.14), t * 2); }
    }
    for (const t of toys.values()) if (!t.l.isDone && zoom < 1.1 && isNear(...placeOf(t), 60)) ToyArt.glint(g, placeOf(t)[0], placeOf(t)[1] - AREA[t.event][1] - 12 - Math.abs(Math.sin(now / 420 + t.id)) * 8, 11 * k, now / 1400);
    for (const e of ends.values()) if (e.points != null) gain(g, e, now - e.at - ToyArt.REVEAL[e.event], k);
  }
  function gain(g, e, time, k) {
    if (time < 0 || time > 2400) return;
    const [x, y] = placeOf(e), up = y - AREA[e.event][1] - 6 - 26 * (1 - (1 - Math.min(1, time / 500)) ** 3), size = (time < 220 ? .6 + time / 220 * .6 : Math.max(1, 1.2 - (time - 220) / 600)) * k, stuff = Realm.rules.fair.events[e.event].stuff;
    g.save(); g.globalAlpha = Math.min(1, (2400 - time) / 500); g.translate(x, up); g.scale(size, size); g.textAlign = "left"; g.textBaseline = "middle"; g.lineWidth = 4; g.lineJoin = "round"; g.strokeStyle = "rgb(16 10 6 / .85)";
    const line = (sign, text, ink, px, top) => { g.font = `700 ${px}px Georgia, serif`; const wide = g.measureText(text).width, left = -(wide + px + 5) / 2; g.drawImage(MapView.signOf(sign), left, top - px * .58, px * 1.1, px * 1.1); g.fillStyle = ink; g.strokeText(text, left + px + 7, top); g.fillText(text, left + px + 7, top); };
    line("sign:jubilee", `+${e.points}`, e.isFine ? "#ffe27a" : "#fff3d2", e.isFine ? 27 : 23, 0); line(`stuff:${stuff}`, `+${e.loot}`, INKS[stuff], 16, 23); g.restore();
  }

  /** A toy on the small map. */
  function dot(g, x, y, r) { ToyArt.glint(g, x, y, r * 1.4, 0, "#ffd873"); }

  /** Shows the toy that is nearest to the middle of the picture, and then the next ones. */
  let shown = 0;
  function visit() {
    const list = [...toys.values()].filter(t => !t.l.isDone).sort((a, b) => a.id - b.id), next = list.find(t => t.id > shown) ?? list[0]; if (!next) return;
    shown = next.id; MapView.look(next.x + .5, next.y + .5);
  }

  // The toys hear the mouse before the map, so a click on one of them selects nothing behind it.
  MapView.canvas.addEventListener("pointerdown", e => {
    if (e.button !== 0 || e.ctrlKey || !Realm.state || Realm.ghost || Realm.isAiming || !press(e.clientX, e.clientY)) return;
    e.stopImmediatePropagation(); MapView.canvas.focus({ preventScroll: true });
  });
  MapView.canvas.addEventListener("pointermove", e => {
    if (!Realm.state || !toys.size && !isOver) return;
    const was = isOver; isOver = !e.buttons && !Realm.ghost && !Realm.isAiming && Boolean(under(e.clientX, e.clientY)); if (was !== isOver) MapView.canvas.classList.toggle("toy", isOver);
  });

  ToyArt.swing = swing; ToyArt.shieldOf = shieldOf;
  Object.assign(Toys, { AREA, slide, gain, hear: hearTrick, scene: () => ({ toys: all(), runs }), receive, stretch, things, stand, draw, dot, visit, press, all: () => [...toys.values()].filter(t => !t.l.isDone), heardAt: 0 });
}
