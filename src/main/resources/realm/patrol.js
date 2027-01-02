"use strict";
/* Some of the soldiers who live in the castle: they walk on the walls and in the town. Only the picture has them: they are no units, and there are never more than some of them, also with thousands in the castle. town3patrol.js shows them in 3D. */
const Patrol = {};
{
  /** At most so many at one time, and fewer on a phone. */
  const MOST = 24, MOST_ON_PHONE = 12;
  /** Tiles in one second, tiles from the middle of the town, seconds of a rest, and how many steps until one. */
  const PACE = .55, AROUND = 13, REST = [2, 7], STEPS = 9, LOOK = 1500;
  let walkers = [], walls = new Map(), last = 0, next = 0, shift = "", serial = 0;
  const random = (from, to) => from + Math.random() * (to - from), tileOf = (x, y) => y * Realm.rules.size + x;
  const isSmall = matchMedia("(max-width: 700px), (max-height: 500px)");

  /** So many of them walk: all of a few, and a small part of thousands. */
  function wanted(total) { return Math.min(total, isSmall.matches ? MOST_ON_PHONE : MOST, Math.ceil(2.4 * Math.sqrt(total))); }
  const livesOnFoot = kind => Realm.rules.kinds[kind].canGuard;

  /** The kinds in the castle, in their true parts. */
  function kinds() {
    const list = Object.entries(Realm.state.muster.castle.counts).filter(([kind]) => livesOnFoot(kind)), total = list.reduce((n, [, count]) => n + count, 0), many = wanted(total);
    return list.flatMap(([kind, count]) => Array(Math.round(count / total * many)).fill(kind)).slice(0, many);
  }
  function findWalls() {
    walls = new Map(); if (Art.styleOf(Realm.state.age) < 2) return;
    for (const site of Realm.walls.values()) if (site.owner === 0 && site.built === 1 && (site.structure === "WALL" || site.structure === "GATE")) walls.set(tileOf(site.x, site.y), site);
  }
  const canStand = (walker, x, y) => walker.isHigh ? walls.has(tileOf(x, y)) : Realm.isFree(x, y);
  /** Walls do not meet at a corner if a piece beside it joins them, and nobody goes between two houses that touch at a corner. */
  function canStep(walker, x, y, dx, dy) {
    if (!canStand(walker, x + dx, y + dy)) return false; if (!dx || !dy) return true;
    return walker.isHigh ? !canStand(walker, x + dx, y) && !canStand(walker, x, y + dy) : canStand(walker, x + dx, y) && canStand(walker, x, y + dy);
  }

  function heart() { const own = [...Realm.sites.values()].filter(s => s.owner === 0); return own.find(s => s.structure === "TOWN_CENTER") ?? own.find(s => s.structure === "CASTLE"); }
  /** Every second one has a place on the walls. */
  function place(walker) {
    const pieces = [...walls.values()]; walker.isHigh = pieces.length > 3 && serial % 2 === 0;
    if (walker.isHigh) { const site = pieces[Math.floor(Math.random() * pieces.length)]; return [site.x, site.y]; }
    const centre = heart(); if (!centre) return null;
    for (let i = 0; i < 12; i++) { const x = Math.round(centre.x + random(-AROUND, AROUND)), y = Math.round(centre.y + random(-AROUND, AROUND)); if (Realm.isFree(x, y)) return [x, y]; }
    return null;
  }
  function call(kind) {
    const walker = { patrol: true, id: ++serial, kind, heading: 0, angle: 0, isWalking: false, part: 0, wait: random(0, 3), steps: 0, way: [1, 0] }, at = place(walker); if (!at) return;
    walker.from = walker.to = at; walker.home = at; [walker.x, walker.y] = [at[0] + .5, at[1] + .5]; walkers.push(walker);
  }

  /** Who walks now: the castle can have more or fewer soldiers than before, and a wall can be gone. */
  function look() {
    const moved = Realm.shift.join(); if (moved !== shift) { shift = moved; walkers = []; } findWalls();
    const wish = kinds(), left = [...wish]; walkers = walkers.filter(w => { const i = left.indexOf(w.kind); if (i < 0 || !canStand(w, ...w.to)) return false; left.splice(i, 1); return true; });
    for (const kind of left) call(kind);
  }
  /** The next tile: ahead if that is possible, and not too far from home. */
  function choose(w) {
    const [x, y] = w.to, far = (dx, dy) => Math.hypot(x + dx - w.home[0], y + dy - w.home[1]), ahead = ([dx, dy]) => (dx * w.way[0] + dy * w.way[1]) / Math.hypot(dx, dy);
    const ways = Art.SIDES.filter(([dx, dy]) => canStep(w, x, y, dx, dy)).sort((a, b) => ahead(b) - ahead(a) + (w.isHigh ? 0 : random(-.5, .5)) + (far(...a) > AROUND ? 3 : 0) - (far(...b) > AROUND ? 3 : 0));
    if (!ways.length) { w.wait = 5; return; }
    const isEnd = ahead(ways[0]) < -.2; if (isEnd && w.steps > 0 || w.steps > STEPS) { w.wait = random(...REST); w.steps = 0; w.way = Math.random() < .4 ? w.way.map(v => -v) : w.way; return; }
    w.way = ways[0]; w.from = w.to; w.to = [x + w.way[0], y + w.way[1]]; w.part = 0; w.steps++; w.isWalking = true;
    w.angle = Math.atan2(w.way[1], w.way[0]); w.heading = Math.atan2((w.way[0] + w.way[1]) * .8, w.way[0] - w.way[1]);
  }
  function step(w, seconds) {
    if (!w.isWalking) { w.wait -= seconds; if (w.wait <= 0) choose(w); return; }
    w.part += seconds * PACE / Math.hypot(...w.way); const t = Math.min(1, w.part); w.x = w.from[0] + .5 + (w.to[0] - w.from[0]) * t; w.y = w.from[1] + .5 + (w.to[1] - w.from[1]) * t;
    if (t === 1) { w.isWalking = false; w.wait = 0; choose(w); }
  }

  /** Both views call this for each picture. */
  function advance(now) {
    const seconds = Realm.state.speed ? Math.min(.1, Math.max(0, (now - last) / 1000)) : 0; last = now;
    if (now > next || next > now + LOOK) { next = now + LOOK; look(); }
    for (const walker of walkers) step(walker, seconds);
    return walkers;
  }
  /** The piece of the wall below somebody, or undefined on the ground. */
  const wallOf = w => w.isHigh ? walls.get(tileOf(Math.floor(w.x), Math.floor(w.y))) : undefined;

  /** For the 2D map: who is in the picture, with the place in the line from the back to the front. */
  function things(isNear, toPlane, now) { return advance(now).filter(w => isNear(...toPlane(w.x, w.y), 60)).map(w => [w.x + w.y + (w.isHigh ? 1.1 : 0), 3, w]); }
  function stand(g, w, toPlane, now) {
    const [x, y] = toPlane(w.x, w.y), site = wallOf(w); g.save(); g.translate(x, y - (site ? Garrison.HIGH[site.structure] : 0)); if (site) g.scale(.72, .72);
    Figures.draw(g, { kind: w.kind, colour: colourOf(0), heading: w.heading, step: w.isWalking ? (now + w.id * 97) / 760 % 1 : null, act: null, tool: null, load: null }); g.restore();
  }
  Object.assign(Patrol, { advance, wallOf, things, stand });
}
