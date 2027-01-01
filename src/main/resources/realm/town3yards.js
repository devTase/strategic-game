"use strict";
/* The places of the town in 3D where people meet, train and keep things: yards, gardens, sheds and the inn. */
{
  const { V, STYLES, parts: { roof, shutter, Things, SIDES, OAK, DARK_OAK }, works } = Town3, { hall, shed, stall, target } = works;
  const table = (m, x, z, turn = 0) => { m.turn(turn, x, 0, z); m.dye(...OAK).box(-.8, .7, -.32, .8, .78, .32, "PLANKS"); for (const s of SIDES) { m.beam(V(s * .6, 0, -.2), V(s * .6, .72, .2), .09).beam(V(s * .6, 0, .2), V(s * .6, .72, -.2), .09); m.box(-.8, .4, s * .62 - .12, .8, .46, s * .62 + .12, "PLANKS").log(-.6, s * .62, .05, 0, .42, { n: 5 }).log(.6, s * .62, .05, 0, .42, { n: 5 }); } m.turn(0); };
  /** A round tent with a pointed roof. */
  const tent = (m, x, z, wide, high, tone) => { m.cloth = tone ? 0 : 1; m.dye(...(tone ?? [1, 1, 1])).lathe(x, z, [[wide * .92, 0], [wide, high * .55], [wide * .5, high * .8], [.03, high]], 12, "PLASTER", { dark: y => .6 + .4 * y / high }); m.cloth = 0; m.dye(...OAK).log(x, z, .05, high - .1, high + .7, { n: 5, point: .1 }); };
  const fences = (m, list, high) => { for (const [a, b, c, d] of list) Things.fence(m, a, b, c, d, high); };
  const ROUND = [[-3.5, -3.5, 3.5, -3.5], [3.5, -3.5, 3.5, 3.5], [-3.5, -3.5, -3.5, 3.5], [-3.5, 3.5, -.9, 3.5], [.9, 3.5, 3.5, 3.5]];

  /** A tree that is older than the town. It follows the seasons as all trees do. */
  function oak(m, x, z, high, season) {
    const tones = { SPRING: [.24, .33, .12], SUMMER: [.17, .25, .09], AUTUMN: [.5, .27, .09] }, tone = tones[season], wide = high * .1;
    m.dye(.72, .62, .5).lathe(x, z, [[wide * 1.9, -.3], [wide * 1.25, .5], [wide, 1.6], [wide * .85, high * .38], [wide * .3, high * .62]], 11, "BEAM", { rough: .14, dark: y => .6 + .06 * y });
    for (let i = 0; i < 11; i++) {
      const a = i * 2.4, up = high * (.34 + i * .035), far = high * (.42 - i * .014), end = V(x + Math.cos(a) * far, up + high * .2, z + Math.sin(a) * far), mid = V(x + Math.cos(a) * far * .5, up + high * .07, z + Math.sin(a) * far * .5);
      m.dye(.66, .56, .45).beam(V(x, up - .4, z), mid, wide * .75, { end: .7 }).beam(mid, end, wide * .5, { end: .4 }); if (!tone) { for (let k = 0; k < 4; k++) m.beam(end, end.clone().add(V((m.random() - .5) * 2.4, m.random() * 1.8, (m.random() - .5) * 2.4)), .07, { end: .3 }); continue; }
      for (const p of [mid, end]) { m.turn(0, p.x, p.y - high * .03, p.z); Town3.leaves(m, 70 + high * 20 | 0, high * .2, high * .17, tone, .16); } m.turn(0);
    }
    if (tone) { m.turn(0, x, high * .68, z); Town3.leaves(m, 120 + high * 60 | 0, high * .34, high * .26, tone, .16); m.turn(0); }
  }

  const PLANS = {
    GREAT_OAK(m, step, season) { oak(m, 0, 0, 13, season); m.dye(.85); for (let i = 0; i < 9; i++) { const a = i / 9 * 6.28; if (i !== 2) m.rock(Math.cos(a) * 3.1, .2, Math.sin(a) * 3.1, .42, "STONE"); } target(m, 2.4, -2.6); Things.banner(m, -2.6, 2.8, 4.2, 0); table(m, 1.2, 3); },
    VILLAGE_GREEN(m, step, season) {
      oak(m, -1.9, -1.7, 7, season); m.dye(.8, .66, .5).log(1.3, .4, .1, 0, 6.5, { n: 7 }); for (let i = 0; i < 8; i++) { const a = i / 8 * 6.28, tip = V(1.3, 6.3, .4), low = V(1.3 + Math.cos(a) * 1.7, .5, .4 + Math.sin(a) * 1.7); m.cloth = i % 2 + 1; m.dye(1).beam(tip, low, .05, { wide: .12 }); m.cloth = 0; }
      table(m, -1.6, 2.4, 20); table(m, 1.9, 2.9, -10); Things.barrel(m, -3, 2.1); Things.hay(m, 3, -2.6, .5); fences(m, ROUND.slice(0, 3), .8);
    },
    /** The riders meet at the long fence, and the people look from below the cloth. */
    TOURNEY_GROUND(m) {
      for (const x of [-3, -1.5, 0, 1.5, 3]) m.dye(...OAK).log(x, .7, .07, -.2, 1.3, { n: 5 }); m.cloth = 1; m.dye(1).box(-3.1, .5, .66, 3.1, 1.2, .74, "PLASTER", { rows: 2 }); m.cloth = 0;
      for (let i = 0; i < 3; i++) m.box(-2.6, 0, -3.3 + i * .55, 2.6, 1.35 - i * .4, -2.75 + i * .55, "PLANKS", { colour: [.75, .63, .5] }); m.dye(...DARK_OAK); for (const x of [-2.7, 0, 2.7]) m.beam(V(x, 0, -3.5), V(x, 4.1, -3.5), .14).beam(V(x, 0, -1.6), V(x, 3.2, -1.6), .12);
      for (let i = 0; i < 6; i++) { const x = -2.7 + i * .9; m.cloth = i % 2 + 1; const at = [V(x, 3.2, -1.4), V(x + .9, 3.2, -1.4), V(x + .9, 4.1, -3.6), V(x, 4.1, -3.6)]; m.dye(1).quad(...at, "PLASTER", { rows: 3 }).quad(at[1], at[0], at[3], at[2], "PLASTER", { dark: [.5, .5] }).box(x, 2.8, -1.44, x + .9, 3.2, -1.4, "PLASTER"); } m.cloth = 0;
      tent(m, -2.6, 2.7, .85, 2.9); tent(m, 2.6, 2.7, .85, 2.9, [1.3, 1.2, 1.02]); for (const s of SIDES) Things.banner(m, s * 3.4, .7, 4.6, 0);
    },
    /** Four low houses around a yard, for people with long ways. */
    CARAVANSERAI(m, step) {
      const colour = [1.25, 1.08, .82], skin = "PLASTER", wall = { colour, rows: 4, dark: [.55, 1] }; for (const s of SIDES) m.box(s * 2.75 - .8, -.4, -3.55, s * 2.75 + .8, 3.1, 3.55, skin, wall); m.box(-2, -.4, -3.55, 2, 3.1, -2, skin, wall);
      for (const s of SIDES) m.box(Math.min(s * .8, s * 2), -.4, 2.5, Math.max(s * .8, s * 2), 4.6, 3.6, skin, wall); m.box(-.8, 2.9, 2.5, .8, 4.6, 3.6, skin, wall); for (const s of SIDES) for (let z = -3.2; z <= 3.3; z += .8) m.box(s * 3.42 - .13, 3.1, z - .22, s * 3.42 + .13, 3.6, z + .22, skin, { colour });
      for (const s of SIDES) for (const z of [-1.2, .1, 1.4]) m.box(s * 1.94 - .04, 0, z - .42, s * 1.94 + .04, 2, z + .42, "LOGS", { colour: [.05, .045, .04] }); for (const x of [-1.2, 0, 1.2]) m.box(x - .4, 4.59, 3.35, x + .4, 5.1, 3.6, skin, { colour });
      m.dye(...OAK); for (const x of [-.9, .9]) m.beam(V(x, 0, -.6), V(x, 2.1, -.6), .09); stall(m, 0, -1.3, [.6, .22, .12], 0); Things.sack(m, -1.2, 1.2); Things.sack(m, -1.5, .7, .28); Things.basket(m, 1.3, 1.1, [.6, .4, .1]); Things.barrel(m, 1.4, .3);
    },
    /** A machine grows below the high roof, and its arm stands in front. */
    SIEGE_WORKSHOP(m, step) {
      shed(m, step, { at: [-1.4, -.4], x: 1.7, z: 2.9, eave: 3.3, rise: 1.7 }); Things.logs(m, -1.6, -1.6, 2.4, 3, 0, .17); m.dye(...OAK); const x = 2; for (const s of SIDES) m.beam(V(x + s * .7, .2, -2.2), V(x + s * .7, .2, 2.2), .26).beam(V(x + s * .7, .3, -1.3), V(x + s * .5, 3.6, 0), .2).beam(V(x + s * .7, .3, 1.3), V(x + s * .5, 3.6, 0), .2);
      for (const z of [-2, 0, 2]) m.beam(V(x - .8, .2, z), V(x + .8, .2, z), .2); m.beam(V(x - .7, 3.55, 0), V(x + .7, 3.55, 0), .18).beam(V(x, 1.9, 1.7), V(x, 6.7, -2.5), .22, { end: .5 }); m.box(x - .45, .9, 1.3, x + .45, 2, 2.2, "PLANKS", { colour: [.7, .58, .46] });
      m.dye(.7).rock(-.2, .3, 3.1, .3).rock(.4, .3, 3.2, .32).rock(.1, .7, 3.1, .28); Things.barrel(m, -3.2, 3);
    },
    /** The upper floor stands out over the lower one, and there is always a place at a table. */
    TAVERN(m, step) {
      const x = 1.75, z = 2.3, s = Math.min(2, Math.max(1, step)), at = [-1, -.6]; hall(m, step, { x: x - .2, z: z - .2, at, eave: 2.5, rise: .1, isCrossed: false }); const y = 2.55 + step * .15; m.turn(0, at[0], 0, at[1]);
      const body = { x, z, eave: y + 2.3, ridge: y + 4.5, style: { ...STYLES[s], baseHigh: 0 } }, old = m.turn, frame = m.frame.clone(); m.turn = function (degrees) { m.frame = frame.clone().multiply(new THREE.Matrix4().makeRotationY(degrees * Math.PI / 180)); return m; };
      m.box(-x, y - .15, -z, x, y + .1, z, "PLANKS", { colour: [.5, .42, .34] }); Town3.parts.walls(m, { ...body, low: y }); roof(m, { ...body, style: STYLES[Math.max(2, step)] }); for (const a of [-1.3, 0, 1.3]) shutter(m, a, y + .9, x + .02, 90, .6); for (const a of [-.8, .8]) shutter(m, a, y + .9, z + .02, 0, .6);
      m.turn = old; m.turn(0); m.box(at[0] - .35, y, at[1] - z - .5, at[0] + .35, y + 5.3, at[1] - z + .1, "STONE", { rows: 4, dark: [.9, .6] }).vent(at[0], y + 5.4, at[1] - z - .2, 1.2);
      m.dye(...DARK_OAK).beam(V(.7, 3.1, 1.75), V(1.9, 3.1, 1.75), .09); m.dye(.62, .42, .18).box(1.1, 2.2, 1.72, 1.8, 2.95, 1.78, "PLANKS"); table(m, 2.2, .2, 85); table(m, 1.9, 2.9, 5); table(m, -1.2, 3, -8); for (const a of [-2.6, -1.9]) Things.barrel(m, 2.9, a); Things.barrel(m, 2.55, -2.25, .9, .82);
    },
    /** On feet of stone, so no mouse comes in. */
    GRANARY(m, step) {
      for (const x of [-1.2, 0, 1.2]) for (const z of [-1.2, 0, 1.2]) m.dye(.9).lathe(x, z, [[.24, -.2], [.16, .55], [.42, .6], [.36, .78], [0, .8]], 9, "STONE"); m.box(-1.75, .78, -1.75, 1.75, .98, 1.75, "PLANKS", { colour: [.6, .5, .4] }); m.box(-1.55, .95, -1.55, 1.55, 4, 1.55, "PLANKS", { colour: [.8, .68, .55], rows: 4, dark: [.7, 1] });
      m.dye(...OAK); for (const a of SIDES) for (const b of SIDES) m.beam(V(a * 1.58, .9, b * 1.58), V(a * 1.58, 4, b * 1.58), .2); for (const y of [2, 3]) for (const s of SIDES) m.beam(V(-1.6, y, s * 1.58), V(1.6, y, s * 1.58), .12).beam(V(s * 1.58, y, -1.6), V(s * 1.58, y, 1.6), .12);
      roof(m, { x: 1.6, z: 1.6, eave: 4, ridge: 6.3, style: { ...STYLES[step], roof: "THATCH", straw: [1.05, .87, .58] }, over: .6, out: .45 }); m.dye(.5, .42, .34).box(-.5, 1, 1.54, .5, 2.7, 1.62, "PLANKS"); for (let i = 0; i < 4; i++) m.box(-.5, .2 * i, 2.5 - i * .25, .5, .2 * i + .1, 2.75 - i * .25, "PLANKS"); for (const [x, z] of [[1.1, 2.1], [1.6, 2], [1.35, 1.75]]) Things.sack(m, x, z);
    },
    /** White walls and a garden of herbs. */
    INFIRMARY(m, step, season) {
      const style = { wall: "PLASTER", paint: [1, .97, .9], base: "STONE", baseHigh: .8 }; hall(m, step, { x: 1.5, z: 3.1, at: [-1.9, 0], eave: 3.2, rise: 2.1, style, hasSmoke: true, isCrossed: false }); hall(m, step, { x: 1, z: 1.3, at: [.4, -2.1], turn: 90, eave: 2.5, rise: 1.3, style, isCrossed: false });
      const isGreen = season !== "WINTER"; for (let i = 0; i < 3; i++) for (let j = 0; j < 2; j++) { const x = .9 + j * 1.6, z = -.3 + i * 1.35; m.box(x - .6, -.1, z - .45, x + .6, .25, z + .45, "SOIL", { colour: [.8, .7, .6] }); if (isGreen) { m.turn(0, x, .18, z); Town3.leaves(m, 60, .5, .2, [[.24, .36, .14], [.3, .3, .34], [.4, .42, .14]][(i + j) % 3], .1); m.turn(0); } }
      fences(m, [[.1, 3.5, 3.5, 3.5], [3.5, 3.5, 3.5, -3]], .8); Things.barrel(m, 0, 2.9);
    },
    TRAINING_YARD(m, step) {
      hall(m, step, { x: 1.3, z: 2, at: [-1.4, -2.2], turn: 90, eave: 2.7, rise: 1.6 }); fences(m, ROUND, 1.2); m.lathe(0, .9, [[2.2, -.2], [2.2, .06], [0, .07]], 20, "SOIL", { colour: [1, .9, .74] });
      for (const [x, z] of [[-1, .8], [.9, 1.5], [.5, -.1]]) { m.dye(.7, .58, .45).log(x, z, .1, 0, 1.3, { n: 7 }).beam(V(x - .6, 1.35, z), V(x + .6, 1.35, z), .1); m.dye(1.6, 1.3, .8).lathe(x, z, [[.2, .75], [.3, 1.1], [.26, 1.5], [.1, 1.6], [.17, 1.75], [.15, 1.95], [0, 2.05]], 9, "THATCH"); }
      target(m, 2.8, -1.6); m.dye(...OAK).beam(V(2, .9, 3), V(3.2, .9, 3), .08); for (let i = 0; i < 5; i++) m.dye(.7, .6, .48).beam(V(2.1 + i * .25, 0, 3.2), V(2.1 + i * .25, 2.3, 2.9), .05); Things.banner(m, -3.2, 3.2, 4.8, 0); Things.banner(m, 3.2, -3.2, 4.8, 0);
    },
    /** Pens with a house for the animals and a small lake. */
    MENAGERIE(m, step, season) {
      fences(m, [...ROUND, [0, -3.5, 0, .4], [0, .4, 3.5, .4]], 1.5); shed(m, step, { at: [-1.9, -2.3], x: 1, z: 1, eave: 1.9, rise: 1 }); shed(m, step, { at: [1.9, -2.5], x: 1.1, z: .8, eave: 2.1, rise: .9 }); Things.hay(m, -2.9, -.3, .5); Things.hay(m, 3, -1, .42);
      for (let i = 0; i < 13; i++) { const a = i / 13 * 6.28; m.dye(.8).rock(1.7 + Math.cos(a) * 1.15, .08, 2 + Math.sin(a) * .95, .26, "STONE"); } m.lathe(1.7, 2, [[1.15, .1], [0, .11]], 14, "SLATE", { colour: [.25, .34, .38] }); oak(m, -2, 1.9, 4.6, season); Things.basket(m, -.6, 2.9, [.5, .42, .16]);
    }
  };
  Object.assign(works.PLANS, PLANS);
}
