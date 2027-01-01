"use strict";
/* The great buildings of the town in 3D: towers, halls and houses of stone that stand for one thing that the town can do. Each one looks like what it is. */
{
  const { V, STYLES, parts: { roof, door, Things, SIDES, OAK, DARK_OAK }, walls: { tower, turret, pyramid, STONES, HIGH, TALL }, works } = Town3, { hall } = works;
  const DARK = [.035, .033, .03], PALE = [.95, .93, .88], GOLD = [1.05, .74, .26], LEAD = [.8, .84, .92], stoneOf = step => STONES[Math.max(2, step)];
  const slit = (m, x, y, z, half, high) => m.box(x - half, y, z - .05, x + half, y + high, z + .02, "LOGS", { colour: DARK }).box(x - half - .1, y - .14, z - .03, x + half + .1, y, z + .1, "STONE", { colour: PALE });
  const ring = (n, act) => { for (let i = 0; i < n; i++) act(i / n * 2 * Math.PI, i); };
  const cone = (m, x, z, wide, y, high) => m.lathe(x, z, [[wide - .1, y - .1], [wide, y], [wide * .55, y + high * .42], [.03, y + high]], 16, "SLATE", { colour: LEAD, dark: t => .7 + .3 * (t - y) / high });
  /** A square block of stone with teeth, as a low tower. */
  function block(m, step, half, high, deep = half) {
    const [skin, colour] = stoneOf(step); m.box(-half - .25, -.6, -deep - .25, half + .25, .9, deep + .25, skin, { colour, dark: [.5, .9] }).box(-half, .9, -deep, half, high, deep, skin, { colour, rows: 5, dark: [.75, 1] });
    for (const s of SIDES) { m.box(-half - .2, high - .2, s * deep - .2, half + .2, high + .6, s * deep + .2, skin, { colour }).box(s * half - .2, high - .2, -deep - .2, s * half + .2, high + .6, deep + .2, skin, { colour }); }
    for (const s of SIDES) for (let x = -half + .2; x <= half; x += 1.2) m.box(x - .3, high + .59, s * deep - .2, x + .3, high + 1.35, s * deep + .2, skin, { colour });
    for (const s of SIDES) for (let z = -deep + .2; z <= deep; z += 1.2) m.box(s * half - .2, high + .59, z - .3, s * half + .2, high + 1.35, z + .3, skin, { colour });
  }

  // --- Halls of the heroes

  /** A long and high hall with shields on its walls and carved ends of the roof. */
  function heroes(m, step, { straw, isGilt }) {
    const x = 1.95, z = 3.2, eave = 3.1, ridge = eave + step * .15 + 3.6, style = straw ? { roof: "THATCH", straw } : {}; hall(m, step, { x, z, eave, rise: 3.6, style, isCrossed: false, hasSmoke: true });
    for (const e of SIDES) { m.dye(...DARK_OAK); for (const s of SIDES) m.beam(V(0, ridge - .1, e * (z + .55)), V(s * .9, ridge + 1.5, e * (z + 1)), .2, { end: .3 }); }
    for (const s of SIDES) for (let i = 0; i < 5; i++) { const at = -2.5 + i * 1.25; m.turn(s * 90); const frame = m.frame.clone(); m.frame.multiply(new THREE.Matrix4().makeRotationX(Math.PI / 2).setPosition(-s * at, 2.3, x + .12)); m.cloth = i % 2 ? 1 : 0; m.dye(...(i % 2 ? [1, 1, 1] : [.75, .6, .45])).lathe(0, 0, [[.42, 0], [.4, .08], [.1, .13], [0, .14]], 14, "PLANKS"); m.cloth = 0; m.frame = frame; m.turn(0); }
    for (const s of SIDES) { m.dye(.9).box(s * 2.9 - .28, -.2, 3, s * 2.9 + .28, .5, 3.5, "STONE"); m.dye(...(isGilt ? GOLD : [.8, .78, .74])).lathe(s * 2.9, 3.25, [[.2, .5], [.24, 1.1], [.3, 1.7], [.1, 1.95], [.17, 2.15], [0, 2.4]], 10, isGilt ? "PLASTER" : "STONE"); Things.banner(m, s * 1.5, 3.6, 5.2, 0); }
  }

  const PLANS = {
    HERO_HALL(m, step) { heroes(m, step, { isGilt: true }); },
    MEAD_HALL(m, step) { heroes(m, step, { straw: [.95, .8, .55] }); for (const z of [-1.6, -.6, .4]) Things.barrel(m, 3.1, z); Things.logs(m, -3, -1, 1.8, 3); },

    /** Two wings, a high hall and a tower with a bell. */
    UNIVERSITY(m, step) {
      const s = Math.max(2, step), [skin, colour] = stoneOf(step), style = { ...STYLES[s], wall: skin, paint: colour };
      hall(m, s, { x: 1.35, z: 3.2, at: [0, -1.9], turn: 90, eave: 4.6, rise: 2.3, style, isCrossed: false });
      for (const a of SIDES) { hall(m, s, { x: 1, z: 2.1, at: [a * 2.6, 1.3], eave: 3.1, rise: 1.6, style, isCrossed: false }); for (const z of [.2, 1.3, 2.4]) { m.turn(-a * 90); slit(m, a * z, 1.2, -1.6, .2, 1.3); m.turn(0); } }
      for (const x of [-2.4, -1.4, 1.4, 2.4]) slit(m, x, 2.2, -.52, .22, 1.9); tower(m, s, { half: .95, high: 12.5, z: -1.4 }); m.turn(0, 0, 0, -1.4); pyramid(m, 1.1, 12.7, 4.2, STYLES[s]); for (const turn of [0, 90, 180, 270]) { m.turn(turn, 0, 0, -1.4); for (const x of [-.35, .35]) slit(m, x, 9.6, .95, .2, 1.7); } m.turn(0);
      m.box(-1.5, -.1, -.4, 1.5, .06, 3.5, "STONE", { colour: [.75, .72, .66] }); m.dye(.9).lathe(0, 1.6, [[.7, 0], [.7, .6], [.55, .6], [.5, .35], [0, .35]], 12, "STONE").lathe(0, 1.6, [[.16, .3], [.12, 1.2], [.3, 1.4], [0, 1.5]], 8, "STONE");
    },
    /** A house with columns, as the old people of the south built. */
    MUSEUM(m, step) {
      const [, colour] = stoneOf(step), x = 2.5, high = 5.2, front = 3.1;
      for (let i = 0; i < 4; i++) m.box(-3.3 + i * .18, -.5, -3.4 + i * .1, 3.3 - i * .18, .22 + i * .22, 3.65 - i * .22, "STONE", { colour: [.9, .88, .82], dark: [.6, 1] });
      m.box(-x, .8, -3, x, high, 1.7, "STONE", { colour: [1, .97, .9], rows: 5, dark: [.6, 1] }); door(m, 0, .86, 1.72, { wide: 1.5, high: 2.8 });
      m.dye(1.05, 1.02, .95); for (let i = 0; i < 6; i++) m.lathe(-x + .05 + i * (2 * x - .1) / 5, front - .35, [[.34, .86], [.34, 1], [.25, 1.08], [.23, 3], [.2, high - .3], [.33, high - .08], [.33, high]], 12, "STONE", { dark: y => .7 + .06 * y });
      m.box(-x - .35, high, -3.25, x + .35, high + .6, front + .1, "STONE", { colour: [1, .97, .9] }); roof(m, { x: x + .1, z: 3, eave: high + .6, ridge: high + 2, style: { ...STYLES[Math.max(2, step)], roof: "SLATE", straw: LEAD }, over: .35, out: .25 });
      for (const e of [front - .02, -3.22]) { const s = Math.sign(e), at = [V(-x - .2, high + .6, e), V(x + .2, high + .6, e), V(0, high + 1.95, e)]; m.tri(...(s > 0 ? at : [at[1], at[0], at[2]]), "STONE", { colour: colour.map(c => c * .95) }); }
      m.dye(...GOLD).lathe(0, front + .12, [[.3, high + .8], [.3, high + 1.3], [0, high + 1.35]], 12, "PLASTER");
    },
    /** A strong house with small windows and a door of iron. */
    TREASURY(m, step) {
      const s = Math.max(2, step); block(m, step, 2.7, 7.2, 2.5); for (const a of SIDES) for (const b of SIDES) turret(m, s, a * 2.7, b * 2.5, .62, 9);
      for (const turn of [0, 90, 180, 270]) { m.turn(turn); for (const x of [-1.2, 1.2]) slit(m, x, 4.4, turn % 180 ? 2.72 : 2.52, .1, .9); } m.turn(0);
      m.box(-.95, 0, 2.5, .95, 2.7, 2.78, "STONE", { colour: PALE }).box(-.7, 0, 2.7, .7, 2.4, 2.86, "LOGS", { colour: [.16, .155, .15] }); m.dye(.35, .33, .3); for (const y of [.4, 1.2, 2]) m.box(-.72, y, 2.84, .72, y + .12, 2.92, "LOGS"); m.dye(...GOLD).lathe(0, 0, [[1.2, 7.3], [1.15, 8.2], [.8, 9], [.1, 9.6], [0, 10.3]], 16, "PLASTER", { dark: y => .5 + .05 * y });
      for (const x of [-1.6, 1.6]) { m.dye(.8, .62, .44).box(x - .35, 0, 3.05, x + .35, .5, 3.5, "PLANKS"); m.dye(...GOLD); for (let i = 0; i < 7; i++) m.rock(x + (m.random() - .5) * .5, .53, 3.27 + (m.random() - .5) * .3, .1, "PLASTER", .6); }
    },
    /** A high round tower with a fire on top, for the ships. */
    LIGHTHOUSE(m, step) {
      const [skin, colour] = stoneOf(step), top = 17; m.box(-2.1, -.8, -2.1, 2.1, .8, 2.1, skin, { colour, dark: [.5, .9] });
      m.lathe(0, 0, [[1.75, .7], [1.6, 3], [1.35, 9], [1.2, top - .8], [1.65, top - .2], [1.65, top + .7], [1.5, top + .7], [1.5, top], [0, top]], 20, skin, { colour, dark: y => .55 + .03 * y }); door(m, 0, .8, 1.72, { wide: .9, high: 1.9 });
      for (const [y, a] of [[5, 0], [8, 90], [11, 180], [13.5, 300]]) { m.turn(a); slit(m, 0, y, 1.62 - y * .028, .12, .9); } m.turn(0);
      m.dye(...DARK_OAK); ring(6, a => m.beam(V(Math.sin(a) * 1.05, top, Math.cos(a) * 1.05), V(Math.sin(a) * 1.05, top + 2.1, Math.cos(a) * 1.05), .14)); cone(m, 0, 0, 1.5, top + 2.1, 1.9); m.dye(.16).lathe(0, 0, [[.3, top], [.55, top + .7], [.5, top + .72], [0, top + .6]], 10, "LOGS"); m.vent(0, top + .7, 0, .8, 1);
    },
    /** A column of stone on many steps. The town remembers its great days here. */
    MONUMENT(m, step) {
      const s = Math.max(2, step); for (let i = 0; i < 5; i++) m.box(-4.4 + i * .5, -.5, -4.4 + i * .5, 4.4 - i * .5, .4 + i * .42, 4.4 - i * .5, "STONE", { dark: [.6, 1], colour: [.98, .95, .88] });
      m.box(-1.6, 2, -1.6, 1.6, 5.4, 1.6, "STONE", { dark: [.7, 1], rows: 4, colour: [1, .97, .9] }).box(-1.85, 5.2, -1.85, 1.85, 5.7, 1.85, "STONE", { colour: PALE });
      m.dye(1.05, 1.02, .95).lathe(0, 0, [[1.25, 5.7], [1.25, 6.1], [1, 6.4], [.92, 12], [.82, 18], [1.25, 18.6], [1.25, 19.1], [0, 19.1]], 18, "STONE", { dark: y => .7 + .016 * y });
      m.dye(...GOLD).lathe(0, 0, [[.55, 19.1], [.6, 19.6], [.34, 20.3], [.5, 21.2], [.28, 21.9], [.18, 22.1], [.26, 22.45], [0, 22.9]], 12, "PLASTER").beam(V(.35, 21.2, .1), V(.95, 23.2, .25), .09);
      for (const a of SIDES) for (const b of SIDES) { turret(m, s, a * 3.3, b * 3.3, .42, 3.6); m.vent(a * 3.3, 4, b * 3.3, .5, 1); }
    },
    /** A furnace in a hill of stone. The fire never goes out. */
    DEEP_FORGE(m, step) {
      for (let i = 0; i < 26; i++) { const a = m.random() * 6.28, r = .6 + m.random() * 1.9; m.dye(.8, 1.1, 1.55).rock(Math.cos(a) * r, 2.6 - r * .9 + m.random() * .4, -1 + Math.sin(a) * r, .8 + m.random() * .4, "SOIL", .9); }
      m.lathe(0, -1.2, [[1.3, 0], [1.1, 4], [.8, 8], [.95, 8.3], [.7, 8.3], [.6, 7.6], [0, 7.6]], 12, "STONE", { colour: [.7, .67, .64], dark: y => 1 - .06 * y }); m.vent(0, 8.4, -1.2, 2.1);
      m.dye(...PALE).box(-1.1, 0, .9, -.65, 2.4, 1.7, "STONE").box(.65, 0, .9, 1.1, 2.4, 1.7, "STONE").box(-1.2, 2.2, .85, 1.2, 2.8, 1.75, "STONE"); m.box(-.7, 0, .9, .7, 2.3, 1.1, "LOGS", { colour: [.9, .3, .05] }); m.vent(0, .3, 1.3, .55, 1);
      works.shed(m, step, { at: [2.6, 1.7], x: .9, z: 1.4, eave: 2, rise: .8 }); m.dye(.16).box(2.2, 0, 1.4, 2.9, .65, 1.8, "LOGS"); works.pit(m, -2.5, 2, "SOIL", [1.25, 1.3, .75]); works.pit(m, -2.7, .4, "SOIL", [.2, .28, .4]); Things.barrel(m, 1.5, 3);
    },

    // --- Towers that fight

    OIL_CAULDRON(m, step) {
      const high = HIGH[step] + .8; tower(m, step, { high, hasRoof: false }); m.dye(...DARK_OAK); for (const s of SIDES) m.beam(V(s * .75, high, 0), V(s * .75, high + 1.7, 0), .14); m.beam(V(-.85, high + 1.55, 0), V(.85, high + 1.55, 0), .12);
      m.dye(.13, .125, .12).lathe(0, 0, [[.15, high + .45], [.5, high + .7], [.55, high + 1], [.48, high + 1.25], [.42, high + 1.2], [0, high + 1.15]], 12, "LOGS"); m.vent(0, high + .2, 0, .4, 1); m.vent(0, high + 1.3, 0, .6);
    },
    BALLISTA(m, step) {
      const high = TALL[step] - 2; tower(m, step, { half: 1.75, high, hasRoof: false }); m.dye(...OAK); m.beam(V(0, high + 1.5, -1.3), V(0, high + 1.9, 1.7), .26); for (const s of SIDES) { m.beam(V(s * .7, high, -.6), V(0, high + 1.6, .2), .2).beam(V(s * .7, high, .9), V(0, high + 1.6, .2), .2).beam(V(s * .15, high + 1.9, 1.3), V(s * 1.7, high + 1.95, .75), .15); m.dye(.5, .44, .34).beam(V(s * 1.7, high + 1.95, .75), V(0, high + 1.75, -.9), .035); m.dye(...OAK); }
      m.dye(.7, .6, .48).beam(V(0, high + 1.75, -.9), V(0, high + 2.15, 2.3), .08);
    }
  };
  Object.assign(works.PLANS, PLANS);
}
