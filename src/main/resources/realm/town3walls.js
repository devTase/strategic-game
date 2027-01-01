"use strict";
/* The walls and towers of the town in 3D. From the Age of Guilds they are the walls of a castle: high and thick, with a walk on top for the guards. */
{
  const { V, STYLES, parts: { SIDES, DARK_OAK } } = Town3, TILE = 2.5;
  /** The neighbours of a piece of a wall, in the order of the bits in its mask. */
  const AROUND = Art.SIDES;
  /** For each of the five looks: how high a wall and a tower are in metres, and the stone. The first two are wood. */
  const HIGH = [3.9, 4.8, 7.2, 8, 8.6], TALL = [6.4, 7.6, 11, 12, 12.8];
  const STONES = [null, null, ["STONE", [.95, .93, .88]], ["RUBBLE", [.84, .88, .93]], ["RUBBLE", [1.06, 1.16, 1.26]]];
  /** Half of the width of a stone wall, its wider foot, and how far the teeth stand out. */
  const HALF = .95, FOOT = .42, OUT = .3, FOOT_HIGH = 1.7, DEEP = -.6;
  const isStone = step => step > 1;

  /**
   * The pieces reach to the middle of the way to each neighbour, so they close the wall together.
   * @param out the way to the enemy, as [x, z]
   * @param beside the ways to the gates that touch this one
   * @param isBastion true for a piece with a round tower in it
   */
  function barrier(structure, step, mask, { isOpen, seed, out, isBastion, beside }) {
    const m = new Town3.Mason(seed), arms = AROUND.filter((_, i) => mask & 1 << i).map(([x, y]) => [x * TILE / 2, y * TILE / 2]);
    if (structure === "SPIKES") spikes(m);
    else if (structure === "GATE") (isStone(step) ? Town3.gates.gatehouse : Town3.gates.woodgate)(m, step, arms, isOpen, out, beside);
    else if (isStone(step)) curtain(m, step, arms, out, isBastion);
    else for (const arm of arms.length ? arms : [[.5, 0], [-.5, 0]]) palisade(m, step, arm);
    return m.geometry();
  }

  // --- Wood

  function palisade(m, step, [x, z]) {
    const long = Math.hypot(x, z), n = Math.round(long / .29), high = HIGH[step], out = [z / long * .19, -x / long * .19];
    m.dye(.95, .8, .64);
    for (let i = 0; i < n; i++) {
      const t = (i + .5) / n, off = (m.random() - .5) * .07;
      m.log(x * t + z / long * off, z * t - x / long * off, .15 + m.random() * .03, DEEP, high + (m.random() - .5) * .35, { point: step ? .15 : .42 });
    }
    m.dye(...DARK_OAK);
    for (const h of [.9, high * .45, high - .95]) for (const s of SIDES) m.beam(V(out[0] * s, h, out[1] * s), V(x + out[0] * s, h, z + out[1] * s), .12);
    if (step && (!x || !z)) m.box(Math.min(0, x) - .28, -.5, Math.min(0, z) - .28, Math.max(0, x) + .28, .75, Math.max(0, z) + .28, "RUBBLE", { dark: [.5, .95], rows: 2, colour: [.85, .83, .78] });
  }

  function spikes(m) {
    m.dye(.95, .78, .6); const near = () => (m.random() - .5) * .25;
    for (let i = 0; i < 9; i++) { const x = (i % 3 - 1) * .8 + near(), z = ((i / 3 | 0) - 1) * .8 + near(); m.beam(V(x, -.2, z), V(x + .35, .95, z + .35), .11, { end: .12 }); }
  }

  // --- Stone

  /** A thick wall with a walk. Its teeth stand to the enemy, and the other side has only a low edge. */
  function curtain(m, step, arms, out, isBastion) {
    const isStraight = arms.length === 2 && Math.abs(arms[0][0] + arms[1][0]) + Math.abs(arms[0][1] + arms[1][1]) < .01;
    for (const arm of arms) part(m, step, arm, out);
    if (isBastion && isStraight) drum(m, step, arms, 1.95, 40); else if (!isStraight) drum(m, step, arms, HALF + .02, 95);
  }
  /** The wall from the middle of a tile to its edge. The stones go on without a seam in the next tile. */
  function part(m, step, [x, z], out) {
    const a = Math.atan2(x, z), long = Math.hypot(x, z), high = HIGH[step], [skin, colour] = STONES[step], across = out ? out[0] * Math.cos(a) - out[1] * Math.sin(a) : 0;
    m.turn(a * 180 / Math.PI);
    for (const s of SIDES) {
      face(m, s, long, [HALF + FOOT, DEEP], [HALF, FOOT_HIGH], skin, { colour, rows: 3, dark: [.5, .95] });
      face(m, s, long, [HALF, FOOT_HIGH], [HALF, high], skin, { colour, rows: 6, dark: t => t > .85 ? .7 : .95 });
      if (s * across > -.25) teeth(m, s, long, high, skin, colour); else m.box(s * HALF - .12, high - .15, 0, s * HALF + .12, high + .38, long, skin, { colour });
    }
    m.quad(V(-HALF, high, long), V(HALF, high, long), V(HALF, high, 0), V(-HALF, high, 0), "STONE", { colour: [.8, .76, .7] }); m.turn(0);
  }
  /** One side of a part of a wall between two lines, each one [distance from the middle, height]. */
  function face(m, side, long, [x0, y0], [x1, y1], skin, about) {
    const size = long * 2, from = [side > 0 ? .5 : 0, (y0 - DEEP) / size], at = (x, y, z) => V(side * x, y, z), [near, far] = side > 0 ? [long, 0] : [0, long];
    m.quad(at(x0, y0, near), at(x0, y0, far), at(x1, y1, far), at(x1, y1, near), skin, { ...about, size, from });
  }
  /** The edge to the enemy: small stones carry it, and the archers shoot between its teeth. */
  function teeth(m, side, long, high, skin, colour) {
    const box = (x0, y0, z0, x1, y1, z1, tone = colour) => m.box(Math.min(side * x0, side * x1), y0, z0, Math.max(side * x0, side * x1), y1, z1, skin, { colour: tone }), inner = HALF - .05, outer = HALF + OUT;
    box(inner, high - .35, 0, outer, high + .8, long);
    const n = Math.round(long / .62); for (let i = 0; i < n; i++) { const z = (i + .5) * long / n; box(HALF - .02, high - .85, z - .13, outer - .08, high - .34, z + .13, colour.map(c => c * .8)); }
    const many = long > 1.5 ? 2 : 1, step = long / many;
    for (let i = 0; i < many; i++) { const z = (i + .5) * step, half = step * .31; box(inner, high + .79, z - half, outer, high + 1.75, z + half); box(outer - .01, high + .75, z - .05, outer + .015, high + 1.4, z + .05, [.04, .04, .04]); }
  }
  /** Round stones where a wall turns or ends, or a round tower in it. Teeth stand at {@code gap} degrees or more from each arm. */
  function drum(m, step, arms, wide, gap) {
    const high = HIGH[step], [skin, colour] = STONES[step], dark = y => .5 + .5 * Math.min(1, (y + .6) / 2.6), ways = arms.map(([x, z]) => Math.atan2(x, z)), rim = wide + OUT - .12;
    m.lathe(0, 0, [[wide + FOOT, DEEP], [wide, FOOT_HIGH], [wide, high - .85], [wide + OUT, high - .35], [wide + OUT, high + .005], [0, high + .01]], 20, skin, { colour, dark });
    const n = Math.max(12, Math.round(rim * 6.283 / .62 / 2) * 2), half = rim * 3.1416 / n + .03;
    for (let i = 0; i < n; i++) {
      const a = i / n * 2 * Math.PI, isFree = ways.every(w => Math.abs(Math.atan2(Math.sin(a - w), Math.cos(a - w))) * 180 / Math.PI >= gap); if (!isFree) continue;
      m.turn(a * 180 / Math.PI).box(-half, high - .05, rim - .16, half, high + (i % 2 ? .8 : 1.75), rim + .15, skin, { colour });
    }
    m.turn(0);
  }

  /** A thin round tower. */
  function turret(m, step, x, z, wide, high, [skin, colour] = STONES[step]) {
    const dark = y => .5 + .5 * Math.min(1, (y + .6) / 2.6), frame = m.frame.clone(), n = 12;
    m.lathe(x, z, [[wide + .3, DEEP], [wide, FOOT_HIGH], [wide, high - .7], [wide + .24, high - .3], [wide + .24, high + .3], [wide - .05, high + .3], [wide - .05, high], [0, high]], 16, skin, { colour, dark });
    for (let i = 0; i < n; i += 2) { const a = i / n * 2 * Math.PI, own = new THREE.Matrix4().makeRotationY(a).setPosition(x, 0, z); m.frame = frame.clone().multiply(own); m.box(-.24, high + .29, wide - .05, .24, high + 1.1, wide + .22, skin, { colour }); }
    m.frame = frame; for (const y of [high * .4, high * .68]) m.box(x - .06, y, z + wide - .1, x + .06, y + .8, z + wide + .02, "LOGS", { colour: [.04, .04, .04] });
  }

  // --- Towers

  /** A square tower. One of stone has teeth, and a roof only if it wants one. */
  function tower(m, step, { half = isStone(step) ? 1.27 : 1.05, high = TALL[step], x = 0, z = 0, hasRoof = !isStone(step) } = {}) {
    const wide = half + .28; m.turn(0, x, 0, z);
    if (isStone(step)) stoneBody(m, step, half, high, x, z); else woodBody(m, half, high, x, z);
    const [rail, colour] = STONES[step] ?? ["PLANKS", [.72, .6, .48]]; m.box(-wide, high, -wide, wide, high + .16, wide, rail, { colour });
    for (const s of SIDES) m.box(-wide, high + .1, s * wide - .1, wide, high + .9, s * wide + .1, rail, { colour }).box(s * wide - .1, high + .1, -wide, s * wide + .1, high + .9, wide, rail, { colour });
    if (isStone(step) && !hasRoof) for (const turn of [0, 90, 180, 270]) { m.turn(turn, x, 0, z); for (const at of [-1, 0, 1]) m.box(at * (wide - .28) - .28, high + .89, wide - .1, at * (wide - .28) + .28, high + 1.75, wide + .1, rail, { colour }); }
    m.turn(0, x, 0, z); if (hasRoof) { for (const s of SIDES) for (const e of SIDES) m.dye(...DARK_OAK).beam(V(s * wide, high, e * wide), V(s * wide, high + 2.3, e * wide), .14); pyramid(m, wide + .3, high + 2.25, 1.5, STYLES[step]); }
    m.turn(0);
  }
  function stoneBody(m, step, half, high, x, z) {
    const [skin, colour] = STONES[step];
    for (const turn of [0, 90, 180, 270]) {
      const foot = half + .38, wide = half + .28; m.turn(turn, x, 0, z);
      m.quad(V(-foot, DEEP, foot), V(foot, DEEP, foot), V(half, FOOT_HIGH, half), V(-half, FOOT_HIGH, half), skin, { colour, rows: 3, dark: [.5, .95] });
      m.quad(V(-half, FOOT_HIGH, half), V(half, FOOT_HIGH, half), V(half, high - .5, half), V(-half, high - .5, half), skin, { colour, rows: 6 });
      m.quad(V(-half, high - .5, half), V(half, high - .5, half), V(wide, high, wide), V(-wide, high, wide), skin, { colour, dark: [.6, .75] });
      for (const y of [high * .35, high * .62, high * .82]) m.box(-.06, y, half - .05, .06, y + .8, half + .02, "LOGS", { colour: [.04, .04, .04] });
    }
  }
  function woodBody(m, half, high, x, z) {
    m.dye(.85, .7, .55); for (const s of SIDES) for (const e of SIDES) m.beam(V(s * half * 1.12, -.5, e * half * 1.12), V(s * half * .92, high, e * half * .92), .24);
    for (const turn of [0, 90, 180, 270]) { m.turn(turn, x, 0, z); for (let y = .2; y < high - 1.4; y += 1.7) m.beam(V(-half, y, half), V(half, y + 1.6, half), .12).beam(V(-half, y + 1.65, half), V(half, y + 1.65, half), .14); }
  }
  function pyramid(m, half, y, high, style) {
    const top = V(0, y + high, 0), corners = [[1, 1], [1, -1], [-1, -1], [-1, 1]].map(([a, b]) => V(a * half, y, b * half));
    corners.forEach((p, i) => { const q = corners[(i + 1) % 4]; m.tri(p, q, top, style.roof, { colour: style.straw, dark: [.95, .8] }).tri(q, p, top.clone().setY(y + high - .25), "PLANKS", { colour: [.3, .25, .2] }); });
    m.dye(...DARK_OAK).log(0, 0, .06, y + high - .2, y + high + .5, { point: .15, n: 5 });
  }

  /** How high somebody on a wall or a tower stands, in metres. Null if nobody can stand there. */
  const floorOf = (structure, step) => structure === "WATCH_TOWER" ? TALL[step] + .16 : isStone(step) && (structure === "WALL" || structure === "GATE") ? HIGH[step] + .01 : null;
  /** The top of a high building in metres. Undefined for all other buildings. */
  const topOf = (structure, step) => ({ WALL: HIGH[step] + 2, GATE: HIGH[step] + (isStone(step) ? 9 : 4), WATCH_TOWER: TALL[step] + (isStone(step) ? 2.6 : 4.4), SPIKES: 1.3, CASTLE: 29, CHURCH: 22, LIGHTHOUSE: 22, MONUMENT: 24, UNIVERSITY: 18, GREAT_OAK: 14 })[structure];
  Object.assign(Town3, { TILE, walls: { barrier, tower, turret, pyramid, floorOf, topOf, STONES, HIGH, TALL } });
}
