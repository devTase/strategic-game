"use strict";
/* A building of the town in 3D for all structures without an own file: each one is put together from the same halls, sheds, towers and yards. */
{
  const { V, STYLES, parts: { walls, roof, door, shutter, Things, SIDES, OAK }, walls: { tower, TALL }, TILE, placed } = Town3;

  // --- Halls, sheds and yards

  /** A hall with its door. {@code turn} 90 puts the ridge across. */
  function hall(m, step, { x = 1.8, z = 2.6, eave = 2.2, rise = 1.9, at = [0, 0], turn = 0, style = {}, hasSmoke = false, isCrossed = step < 3 } = {}) {
    const top = eave + step * .15, body = { x, z, eave: top, ridge: top + rise, style: { ...STYLES[step], ...style } };
    m.turn(0).inside(placed(turn, at[0], 0, at[1]), () => {
      walls(m, body); roof(m, { ...body, isCrossed }); door(m, 0, body.style.baseHigh * .5, z + .02, { wide: 1.25, high: 1.9 });
      for (const s of SIDES) for (const wall of [90, -90]) shutter(m, s * z * .5, eave - .9, x + .02, wall, .45);
      if (eave > 2.6) shutter(m, 0, top + .2, z + .02, 0, .5);
      if (hasSmoke) m.box(-.4, eave, -z - .4, .4, body.ridge + .9, -z + .3, "STONE", { dark: [.9, .6], rows: 3 }).vent(0, body.ridge + 1, -z, 1.25);
    });
  }
  /** A roof on posts. People work below it. */
  function shed(m, step, { x = 1.4, z = 1.9, eave = 1.9, rise = 1.1, at = [0, 0], turn = 0 } = {}) {
    m.dye(...OAK).turn(0).inside(placed(turn, at[0], 0, at[1]), () => {
      for (const s of SIDES) { for (const e of [-1, 0, 1]) m.beam(V(s * x, -.3, e * z), V(s * x, eave, e * z), .2); m.beam(V(s * x, eave, -z - .2), V(s * x, eave, z + .2), .18); }
      for (const e of SIDES) m.beam(V(-x, eave, e * z), V(x, eave, e * z), .16).beam(V(0, eave, e * z), V(0, eave + rise, e * z), .14);
      roof(m, { x, z, eave: eave + .05, ridge: eave + rise, style: STYLES[step], over: .4, out: .35 });
    });
  }
  /** A table with goods below a cloth in the colour {@code tone}. */
  function stall(m, x, z, tone, turn) {
    m.turn(turn, x, 0, z); m.dye(...OAK); for (const s of SIDES) m.beam(V(s * .9, 0, -.5), V(s * .9, 2.1, -.5), .09).beam(V(s * .9, 0, .6), V(s * .9, 1.75, .6), .09);
    m.box(-.9, .65, -.1, .9, .74, .6, "PLANKS", { colour: [.8, .68, .55] });
    m.quad(V(-1.1, 1.7, .85), V(1.1, 1.7, .85), V(1.1, 2.15, -.65), V(-1.1, 2.15, -.65), "PLASTER", { colour: tone, rows: 2, dark: [1, .8] });
    m.quad(V(1.1, 1.69, .85), V(-1.1, 1.69, .85), V(-1.1, 2.14, -.65), V(1.1, 2.14, -.65), "PLASTER", { colour: tone.map(c => c * .5) });
    for (const at of [-.5, .1, .6]) m.rock(at, .85, .25, .16, "PLASTER", 1); m.turn(0);
  }
  /** A round target of straw that leans on two poles. */
  function target(m, x, z) {
    m.dye(...OAK); for (const s of SIDES) m.beam(V(x + s * .4, 0, z - .2), V(x, 1.5, z), .07);
    m.dye(1.6, 1.3, .8).turn(0, x, 0, z).lathe(0, 0, [[0, 0], [.5, 0], [.5, .12], [0, .12]], 14, "THATCH");
    m.inside(new THREE.Matrix4().makeRotationX(1.35).setPosition(0, 1.05, .04), () => {
      m.lathe(0, 0, [[.5, 0], [.5, .14], [0, .141]], 14, "THATCH").dye(.55, .16, .12).lathe(0, 0, [[.2, .145], [0, .15]], 12, "PLASTER");
    });
    m.turn(0);
  }
  function pit(m, x, z, skin, colour) { m.dye(...colour); for (let i = 0; i < 9; i++) m.rock(x + (m.random() - .5) * 1.3, .15 + (i > 5 ? .35 : 0), z + (m.random() - .5) * 1.1, .3 + m.random() * .15, skin); }
  /** A crane for the ships, with a load on its rope. */
  function crane(m, x, z) {
    m.dye(...OAK).beam(V(x, .5, z), V(x, 4.6, z), .26).beam(V(x, 4.4, z), V(x + .2, 5.6, z + 2.9), .2).beam(V(x, 2.6, z), V(x + .1, 4.9, z + 1.4), .14).beam(V(x - .5, .5, z), V(x, 2, z), .14).beam(V(x + .5, .5, z), V(x, 2, z), .14);
    m.dye(.5, .44, .34).beam(V(x + .2, 5.55, z + 2.8), V(x + .2, 2.4, z + 2.8), .035); m.box(x - .15, 1.8, z + 2.45, x + .55, 2.4, z + 3.15, "PLANKS", { colour: [.75, .62, .48] });
  }
  /** The four sails of a mill. Each one has a light front and a dark back. */
  function wheel(m, x, y, z, r) {
    m.dye(...OAK);
    for (let i = 0; i < 4; i++) {
      const a = i * 1.571 + .4, c = Math.cos(a), s = Math.sin(a), tip = V(x + c * r, y + s * r, z + .1); m.beam(V(x, y, z), tip, .13);
      m.quad(V(x + c * .6 - s * .5, y + s * .6 + c * .5, z + .1), V(x + c * .6, y + s * .6, z + .12), tip, V(x + c * r - s * .5, y + s * r + c * .5, z + .1), "PLASTER", { colour: [.85, .8, .7] });
      m.quad(V(x + c * .6, y + s * .6, z + .11), V(x + c * .6 - s * .5, y + s * .6 + c * .5, z + .09), V(x + c * r - s * .5, y + s * r + c * .5, z + .09), tip, "PLASTER", { colour: [.6, .56, .5] });
    }
  }

  /** What stands on the land of each structure. All others get a hall that fits. */
  const PLANS = {
    MILL(m, step) { hall(m, step, { x: 1.35, z: 1.45, eave: 3.3, rise: 1.5, isCrossed: false }); wheel(m, 0, 3.7, 1.95, 2.3); Things.sack(m, 1.9, 1.4); Things.sack(m, 1.75, .9, .28); Things.hay(m, -1.8, .2, .5); },
    LUMBER_CAMP(m, step) { shed(m, step, { at: [-.5, -.5], x: 1.3, z: 1.5 }); Things.logs(m, -.5, -.5, 2.4, 3); Things.logs(m, 1.7, .3, 3, 3, 0, .15); m.dye(.7, .58, .45).log(.3, 1.9, .3, -.1, .5, { n: 9 }); },
    MINING_CAMP(m, step) { shed(m, step, { at: [-.6, -.4], x: 1.3, z: 1.5 }); pit(m, 1.5, .9, "SOIL", [.85, 1.2, 1.75]); pit(m, -.5, -.3, "SOIL", [1.25, 1.3, .75]); Things.basket(m, .9, 1.9, [.7, .55, .2]); },
    /** A high house, and a tower beside it that looks over the yard. */
    BARRACKS(m, step) {
      hall(m, step, { x: 1.7, z: 3.1, at: [-1.4, 0], eave: 3.4, rise: 2.3, hasSmoke: true }); tower(m, step, { half: .95, high: TALL[step] * .78, x: 2.5, z: -2.4 });
      for (let i = 0; i < 6; i++) m.dye(.7, .6, .48).beam(V(.55 + i * .2, 0, -1.2), V(.5 + i * .2, 2.4, -1.5), .05); m.dye(...OAK).beam(V(.4, 1.5, -1.36), V(1.7, 1.5, -1.36), .09);
      Things.fence(m, 1.2, 3.4, 3.5, 3.4, 1); Things.fence(m, 3.5, 3.4, 3.5, -1.2, 1);
      m.dye(.8, .66, .5); for (const z of [0, 1.6]) m.log(2.2, z, .11, -.2, 1.75, { point: .1 }).beam(V(1.75, 1.3, z), V(2.65, 1.3, z), .09);
      Things.banner(m, .8, 3, 5, 0);
    },
    ARCHERY_RANGE(m, step) { shed(m, step, { at: [-2, .2], x: 1.1, z: 2.7, eave: 2 }); for (const z of [-2, 0, 2]) target(m, 2.3, z); Things.fence(m, -3.5, -3.4, 3.5, -3.4, 1); Things.fence(m, 3.5, -3.4, 3.5, 3.4, 1); Things.banner(m, -.5, 3.2, 3.8, 0); },
    STABLE(m, step) { hall(m, step, { x: 1.5, z: 3, at: [-1.7, 0], eave: 2.2 }); for (const [a, b, c, d] of [[0, 3.4, 3.5, 3.4], [3.5, 3.4, 3.5, -3.4], [3.5, -3.4, 0, -3.4]]) Things.fence(m, a, b, c, d, 1.2); Things.hay(m, 2.5, -2.3, .62); Things.hay(m, .9, -2.6, .5); m.dye(...OAK).box(1.2, .25, 1.6, 2.9, .6, 2.1, "PLANKS"); },
    MARKET(m, step) { hall(m, step, { x: 1.4, z: 2.1, at: [-1.8, -1.2], eave: 2.1 }); stall(m, 1.5, -2, [.52, .18, .13], 0); stall(m, 2.1, 1, [.7, .62, .42], -60); stall(m, -.8, 2.5, [.22, .34, .28], 15); Things.barrel(m, .4, -.3); Things.sack(m, .8, .3); Things.basket(m, .2, .7, [.55, .15, .08]); },
    BLACKSMITH(m, step) { hall(m, step, { x: 1.3, z: 1.5, at: [-.9, -.5], eave: 1.9, hasSmoke: true, style: { base: "STONE", baseHigh: 1 } }); shed(m, step, { at: [1.4, .1], x: .95, z: 1.4, eave: 1.9, rise: .8 }); m.dye(.16).box(1.1, 0, .6, 1.5, .62, .9, "LOGS").box(.95, .62, .58, 1.75, .8, .92, "LOGS"); m.dye(.7).box(.9, 0, -1, 1.9, .9, -.3, "STONE"); Things.barrel(m, 1.9, 1.9, .8); },
    WATCH_TOWER(m, step) { tower(m, step); },
    BEACON(m, step) { const high = TALL[step]; tower(m, step, { hasRoof: false }); m.dye(.5, .4, .3).log(0, 0, .5, high, high + 1, { n: 8 }); m.vent(0, high + 1, 0, 1.1, 1); m.vent(0, high + 1.6, 0, 1.6); },
    WELL(m, step) { m.dye(.85).lathe(0, 0, [[.75, -.2], [.72, .75], [.5, .75], [.48, .1], [0, .1]], 12, "STONE", { dark: y => .5 + .6 * y }); m.dye(...OAK); for (const s of SIDES) m.beam(V(s * .66, 0, 0), V(s * .66, 1.95, 0), .13); m.beam(V(-.7, 1.45, 0), V(.7, 1.45, 0), .12); roof(m, { x: .55, z: .75, eave: 1.9, ridge: 2.45, style: STYLES[step], over: .25, out: .12 }); },
    DOCK(m, step) { m.dye(.75, .64, .52); for (const x of [-2.6, 0, 2.6]) for (const z of [-2.8, 0, 2.8]) m.log(x, z, .17, -3, .9, { n: 7 }); for (let i = 0; i < 24; i++) m.box(-3, .5, -3.1 + i * .262, 3, .6, -2.86 + i * .262, "PLANKS", { colour: m.vary(.15) }); shed(m, step, { at: [-1.4, -1.2], x: 1.3, z: 1.8, eave: 3.1, rise: 1.5 }); crane(m, 2, 1.3); Things.barrel(m, 1.5, -2, 1, .6); Things.barrel(m, 2, -1.4, .9, .6); },
  };
  /** What a structure without a plan looks like. */
  function plain(m, step, size, seed) {
    const half = size * TILE / 2;
    hall(m, step, { x: half * .56, z: half * .78, at: [-half * .22, 0], eave: 1.8 + size * .25, rise: 1 + size * .4, hasSmoke: seed % 2 > 0 });
    Things.fence(m, half * .55, half * .9, half * .9, half * .9, .9); Things.fence(m, half * .9, half * .9, half * .9, -half * .9, .9);
    Things.barrel(m, half * .62, half * .3); Things.logs(m, half * .6, -half * .4, 1.2, 2, 0, .1); Things.banner(m, half * .5, half * .7, 3.6, 0);
  }
  function work(structure, step, size, seed, season) {
    const m = new Town3.Mason(seed), plan = PLANS[structure]; if (plan) plan(m, step, season); else plain(m, step, size, seed);
    return m.geometry();
  }
  /** Poles and boards around a building that people still build. */
  function scaffold(size, high, seed) {
    const m = new Town3.Mason(seed), half = size * TILE / 2 - .25, n = Math.max(1, Math.round(size * .9)), top = Math.max(1.6, high * .8); m.dye(.95, .8, .62);
    for (let i = 0; i <= n; i++) for (const s of SIDES) { const at = -half + i / n * 2 * half; m.log(at, s * half, .055, -.2, top + m.random() * .6, { n: 5 }); if (i && i < n) m.log(s * half, at, .055, -.2, top + m.random() * .6, { n: 5 }); }
    for (let y = 1.5; y < top; y += 1.7) for (const s of SIDES) { m.beam(V(-half - .2, y, s * half), V(half + .2, y, s * half), .07).beam(V(s * half, y + .06, -half - .2), V(s * half, y + .06, half + .2), .07); m.box(-half, y + .06, s * half - .3 * (s > 0) , half, y + .11, s * half + .3 * (s < 0), "PLANKS", { colour: [.85, .72, .58] }); }
    Things.logs(m, half * .4, half * .45, size * .6, 2, 20, .1); return m.geometry();
  }
  Object.assign(Town3, { works: { work, scaffold, PLANS, hall, shed, stall, target, pit } });
}
