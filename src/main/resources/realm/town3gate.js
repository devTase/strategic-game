"use strict";
/* The gates of the town in 3D: two high doors below a pointed arch, between two round towers, as the old castles of Scotland have them. */
{
  const { V, STYLES, parts: { roof, SIDES, OAK, DARK_OAK }, walls: { turret, STONES, HIGH } } = Town3, TILE = 2.5;
  const PALE = [.95, .93, .88], IRON = [.17, .165, .16], DARK = [.035, .033, .03], LEAD = [.8, .84, .92], FLOOR = [.8, .76, .7];
  const fromSide = (m, s, x0, y0, z0, x1, y1, z1, skin, about) => m.box(Math.min(s * x0, s * x1), y0, z0, Math.max(s * x0, s * x1), y1, z1, skin, about);
  /** Moves what follows along the way through the gate, and gives the place from before back. */
  function at(m, x, y, z, act) { const frame = m.frame; m.frame = frame.clone().multiply(new THREE.Matrix4().makeTranslation(x, y, z)); act(); m.frame = frame; }

  // --- The doors

  /** One of the two doors: thick boards, bands of iron with nails, and a ring. An open one stands beside the way. */
  function leaf(m, side, half, high, isOpen) {
    const frame = m.frame, hinge = new THREE.Matrix4().makeTranslation(side * half, 0, 0); if (isOpen) hinge.multiply(new THREE.Matrix4().makeRotationY(side * 1.42)); m.frame = frame.clone().multiply(hinge);
    const box = (x0, y0, x1, y1, deep, skin, colour) => fromSide(m, -side, x0, y0, -deep, x1, y1, deep, skin, { colour }), boards = Math.round(half / .26), wide = (half - .02) / boards;
    for (let i = 0; i < boards; i++) box(i * wide + .008, .05, (i + 1) * wide - .008, high, .075, "PLANKS", [.5, .38, .28].map(c => c * (.82 + m.random() * .34)));
    for (const x of [.07, half - .1]) box(x - .07, .05, x + .07, high, .1, "BEAM", DARK_OAK);
    const bands = Math.round(high / 1.05); for (let i = 0; i < bands; i++) {
      const y = .42 + i * (high - 1) / (bands - 1); box(0, y, half - .08, y + .15, .115, "LOGS", IRON);
      for (let x = .14; x < half - .1; x += .24) box(x - .035, y + .04, x + .035, y + .11, .145, "LOGS", [.3, .29, .28]);
    }
    box(half - .3, 1.35, half - .22, 1.75, .16, "LOGS", IRON); box(half - .36, 1.3, half - .16, 1.4, .17, "LOGS", [.3, .29, .28]); m.frame = frame;
  }
  /** Iron bars with sharp ends hang below the arch. They fall when an enemy comes. */
  function bars(m, half, low, high, z) {
    m.dye(...IRON); const n = Math.round(half * 2 / .32);
    for (let i = 0; i <= n; i++) { const x = -half + .04 + i * (half * 2 - .08) / n; m.beam(V(x, high, z), V(x, low + .25, z), .08).beam(V(x, low + .25, z), V(x, low, z), .08, { end: .1 }); }
    for (let y = low + .45; y < high; y += .42) m.beam(V(-half, y, z), V(half, y, z), .065);
  }

  // --- The arch

  /** The line of a pointed arch from its top to one side: [x, y] of each point. */
  const archOf = (half, high) => [0, .2, .4, .6, .78, .91, 1].map(t => [half * t, high - half * 1.15 * (1 - Math.sqrt(Math.max(0, 1 - t ** 2.1)))]);
  /** A wall with a way through it. {@code wide} is half of the wall, {@code half} half of the way. */
  function portal(m, { half, high, wide, top, deep, skin, colour }) {
    const line = archOf(half, high), about = { colour, rows: 4, dark: [.8, 1] }, size = 2.3;
    for (const s of SIDES) {
      fromSide(m, s, half, -.6, -deep, wide, top, deep, skin, { colour, rows: 6, dark: [.55, 1] });
      for (let i = 0; i + 1 < line.length; i++) {
        const [x0, y0] = line[i], [x1, y1] = line[i + 1];
        for (const e of SIDES) { const a = [V(s * x0, y0, e * deep), V(s * x1, y1, e * deep), V(s * x1, top, e * deep), V(s * x0, top, e * deep)]; m.quad(...(s * e > 0 ? a : [a[1], a[0], a[3], a[2]]), skin, { ...about, rows: 1, size, from: [(s > 0 ? x0 : -x1) / size + 3, y0 / size] }); }
        const under = [V(s * x0, y0, -deep), V(s * x1, y1, -deep), V(s * x1, y1, deep), V(s * x0, y0, deep)]; m.quad(...(s > 0 ? under : [under[1], under[0], under[3], under[2]]), skin, { colour: colour.map(c => c * .5) });
        for (const e of SIDES) m.dye(...PALE).beam(V(s * x0 * 1.1, y0 + .12, e * (deep + .03)), V(s * x1 * 1.1, y1 + .12, e * (deep + .03)), .3, { skin: "STONE", wide: .22, rough: .03 });
      }
      for (const e of SIDES) for (let y = 0; y < line.at(-1)[1]; y += .5) fromSide(m, s, half - .02, y, e * deep - .1, half + (Math.round(y * 2) % 2 ? .3 : .46), y + .47, e * deep + .1, "STONE", { colour: PALE.map(c => c * (.85 + m.random() * .2)) });
    }
    m.box(-half, -.4, -deep, half, .04, deep, "STONE", { colour: [.6, .57, .52] });
  }

  // --- The house of the gate

  /** Half of the way, and of one that has a gate beside it, how high the doors are, half of the house, and how far it stands out of the wall. */
  const WAY = 1.6, NARROW = 1.1, DOORS = 6.6, WIDE = 3.4, DEEP = 1.6, TOWER = 1.4, AHEAD = .75;
  const isAlongX = arms => !arms.length || arms.some(a => a[0]);
  /** The turn of a gate in degrees: its front looks to the enemy. */
  const turnOf = (arms, out) => (isAlongX(arms) ? 0 : 90) + ((isAlongX(arms) ? out?.[1] : out?.[0]) < 0 ? 180 : 0);

  /** @param beside the ways to other gates that touch this one. Together they are one house with more doors. */
  function gatehouse(m, step, arms, isOpen, out, beside = []) {
    const turn = turnOf(arms, out), a = turn * Math.PI / 180, [skin, colour] = STONES[step], top = HIGH[step] + 2.5, ends = SIDES.filter(s => !beside.some(([x, z]) => Math.round(x * Math.cos(a) - z * Math.sin(a)) === s));
    const way = beside.length ? NARROW : WAY, edge = Math.max(TILE / 2 + .01, way + .2);
    m.turn(turn); portal(m, { half: way, high: DOORS, wide: edge, top, deep: DEEP, skin, colour }); for (const s of SIDES) at(m, 0, 0, .1, () => leaf(m, s, way, DOORS, isOpen)); bars(m, way, DOORS - 1.15, DOORS + .1, DEEP - .35);
    for (const s of ends) {
      fromSide(m, s, edge, -.6, -DEEP, WIDE, top, DEEP, skin, { colour, rows: 6, dark: [.55, 1] }); fromSide(m, s, WIDE - .05, HIGH[step], -.45, WIDE + .03, HIGH[step] + 1.9, .45, "LOGS", { colour: DARK });
      turret(m, step, s * (WAY + TOWER + .1), AHEAD, TOWER, top + 2.2); cone(m, s * (WAY + TOWER + .1), AHEAD, TOWER + .12, top + 2.35, 3.7); flag(m, s * (WAY + .5), DEEP + .06, top - .6); m.vent(s * (WAY + .32), 2.7, DEEP + .32, .3, 1); m.dye(...IRON).beam(V(s * (WAY + .32), 2.2, DEEP), V(s * (WAY + .32), 2.65, DEEP + .32), .09);
    }
    crown(m, skin, colour, ends, top); if (ends.length === 2) house(m, step, top); shield(m, top - 1.5); m.turn(0);
  }
  /** The floor on top, with teeth to both sides. */
  function crown(m, skin, colour, ends, top) {
    const x0 = ends.includes(-1) ? -WIDE : -TILE / 2, x1 = ends.includes(1) ? WIDE : TILE / 2, n = Math.round((x1 - x0) / .62), many = Math.round((x1 - x0) / 1.2), wide = (x1 - x0) / many;
    m.box(x0, top - .1, -DEEP, x1, top + .02, DEEP, "STONE", { colour: FLOOR });
    for (const e of SIDES) {
      const z = e * (DEEP + .12); for (let i = 0; i < n; i++) { const x = x0 + (i + .5) * (x1 - x0) / n; m.box(x - .13, top - .8, z - .18, x + .13, top - .28, z + .18, skin, { colour: colour.map(c => c * .8) }); }
      m.box(x0, top - .3, z - .2, x1, top + .8, z + .2, skin, { colour }); for (let i = 0; i < many; i++) { const x = x0 + (i + .5) * wide; m.box(x - wide * .3, top + .79, z - .2, x + wide * .3, top + 1.7, z + .2, skin, { colour }); }
    }
    for (const s of ends) m.box(s * (WIDE - .1) - .18, top - .1, -DEEP, s * (WIDE - .1) + .18, top + .8, DEEP, skin, { colour });
  }
  /** A small house on the gate. The ends of its roof are steps of stone. */
  function house(m, step, top) {
    const [skin, colour] = STONES[step], x = 1.35, z = .8, eave = top + 2.1, ridge = eave + 1.9, style = { ...STYLES[step], roof: "SLATE", straw: LEAD };
    at(m, 0, 0, -.72, () => {
      m.box(-x, top, -z, x, eave, z, skin, { colour, rows: 2 }); roof(m, { x, z: z - .12, eave, ridge, style, over: .12, out: 0 });
      for (const e of SIDES) { m.tri(...(e > 0 ? [V(-x, eave, z), V(x, eave, z), V(0, ridge, z)] : [V(x, eave, -z), V(-x, eave, -z), V(0, ridge, -z)]), skin, { colour }); for (let i = 0; i < 5; i++) for (const s of SIDES) fromSide(m, s, x - (i + 1) * x / 5 - .02, eave - .1, e * z - .15, x - i * x / 5 + .14, eave + (i + 1) * 1.9 / 5 + .18, e * z + .15, skin, { colour }); m.box(-.14, eave - .5, e * z - .17, .14, eave + .5, e * z + .17, "LOGS", { colour: DARK }); }
    });
  }
  function cone(m, x, z, wide, y, high) { m.lathe(x, z, [[wide - .12, y - .14], [wide, y], [wide * .54, y + high * .44], [.03, y + high]], 18, "SLATE", { colour: LEAD, dark: t => .7 + .3 * (t - y) / high }); m.dye(...IRON).beam(V(x, y + high - .1, z), V(x, y + high + .8, z), .06); }
  /** A long cloth in the colour of the town. */
  function flag(m, x, z, y) { m.dye(...OAK).beam(V(x - .42, y, z + .05), V(x + .42, y, z + .05), .08); m.cloth = 1; m.dye(1).box(x - .34, y - 2.5, z, x + .34, y, z + .05, "PLASTER", { rows: 3, dark: [.8, 1] }); m.cloth = 0; }
  /** The sign of the town in stone above the arch. */
  function shield(m, y) { const z = DEEP + .02; m.box(-.5, y - .65, z - .02, .5, y + .6, z + .08, "STONE", { colour: PALE }); m.cloth = 1; m.dye(1).box(-.3, y - .15, z + .07, .3, y + .42, z + .13, "PLASTER").tri(V(.3, y - .15, z + .13), V(-.3, y - .15, z + .13), V(0, y - .5, z + .13), "PLASTER", { dark: [-1, -1].map(() => 1) }); m.cloth = 0; }

  // --- The gate of the first ages

  /** Two high doors between posts as thick as a tree, and a walk with a roof above them. */
  function woodgate(m, step, arms, isOpen, out) {
    const half = 1.1, doors = HIGH[step] + .3, floor = doors + .35, wide = half + .55; m.turn(turnOf(arms, out));
    for (const s of SIDES) {
      m.dye(.85, .7, .55).log(s * (half + .2), 0, .27, -.6, floor + 2.1, { point: .1, n: 9 }); for (const z of SIDES) m.log(s * (half + .28), z * .85, .19, -.6, floor + 2, { n: 8 }).beam(V(s * (half + .28), 1, z * .85), V(s * (half + .28), 3.2, -z * .85), .14);
      leaf(m, s, half, doors, isOpen);
    }
    m.dye(...DARK_OAK).beam(V(-half - .7, doors + .16, 0), V(half + .7, doors + .16, 0), .34); m.box(-wide, floor, -1.05, wide, floor + .12, 1.05, "PLANKS", { colour: [.75, .62, .5] });
    for (const z of SIDES) { m.box(-wide, floor + .1, z * 1 - .05, wide, floor + .95, z * 1 + .05, "PLANKS", { colour: [.7, .58, .46] }); m.dye(...DARK_OAK).beam(V(-wide - .1, floor + .95, z), V(wide + .1, floor + .95, z), .13).beam(V(-wide - .1, floor, z), V(wide + .1, floor, z), .16); }
    const frame = m.frame; m.frame = frame.clone().multiply(new THREE.Matrix4().makeRotationY(Math.PI / 2)); roof(m, { x: .95, z: wide - .1, eave: floor + 2, ridge: floor + 3.2, style: STYLES[step], over: .35, out: .3, isCrossed: true }); m.frame = frame; m.turn(0);
  }

  /** How high somebody on top of the house of a gate stands, in metres. */
  const roofOf = step => HIGH[step] + 2.52;
  Object.assign(Town3, { gates: { gatehouse, woodgate, portal, leaf, bars, turnOf, roofOf, at } });
}
