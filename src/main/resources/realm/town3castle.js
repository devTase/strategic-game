"use strict";
/* The largest buildings of the town in 3D: the castle and the church. Each one stands high above the houses, so the player sees it from far away. */
{
  const { V, parts: { walls, roof, door, Things, SIDES, DARK_OAK }, walls: { pyramid, turret, STONES }, gates } = Town3;
  /** The castle has a lighter stone than the walls of the town. */
  const stoneOf = step => [STONES[step][0], STONES[step][1].map((c, i) => c * [1.2, 1.26, 1.32][i])];
  const DARK = [.035, .033, .03], LEAD = [.8, .84, .92];

  // --- The castle: a high wall with round towers, a gate between two of them, and the keep of the lord in the middle

  /** In metres: the wall, its towers, the gate and the keep. */
  const CURTAIN = 10.5, CORNER = 15.5, GATE = 13, KEEP = 21, RING = 4.25, THICK = .6, WAY = 1.2, DOORS = 5.2;

  function castle(step, seed) {
    const m = new Town3.Mason(seed), s = Math.max(2, step);
    for (const turn of [90, 180, 270]) side(m, s, turn);
    for (const a of SIDES) for (const b of SIDES) { turret(m, s, a * RING, b * RING, 1.3, b > 0 ? CORNER : CORNER + 1.5, stoneOf(s)); if (b < 0) cone(m, a * RING, b * RING, 1.5, CORNER + 1.5, 3.6); }
    front(m, s); keep(m, s);
    for (const a of SIDES) flag(m, a * RING, RING, CORNER, 4);
    return m.geometry();
  }
  /** One side of the wall, with teeth to the enemy. */
  function side(m, step, turn) {
    const [skin, colour] = stoneOf(step), half = RING - 1; m.turn(turn);
    m.quad(V(-half, -.6, RING + THICK + .5), V(half, -.6, RING + THICK + .5), V(half, 2.4, RING + THICK), V(-half, 2.4, RING + THICK), skin, { colour, rows: 3, dark: [.5, .95] });
    m.box(-half, 2.4, RING - THICK, half, CURTAIN, RING + THICK, skin, { colour, rows: 6, dark: [.95, .9] }); crown(m, skin, colour, half, RING + THICK, CURTAIN);
    for (const x of [-1.6, 0, 1.6]) slit(m, x, CURTAIN * .55, RING + THICK);
    m.turn(0);
  }
  /** Teeth on small stones along the edge of a wall that looks to +Z. */
  function crown(m, skin, colour, half, z, y) {
    const n = Math.round(half * 2 / .62), many = Math.max(2, Math.round(half * 2 / 1.25)), wide = half * 2 / many;
    for (let i = 0; i < n; i++) { const x = -half + (i + .5) * half * 2 / n; m.box(x - .13, y - .85, z - .05, x + .13, y - .3, z + .22, skin, { colour: colour.map(c => c * .8) }); }
    m.box(-half, y - .32, z - .05, half, y + .8, z + .3, skin, { colour });
    for (let i = 0; i < many; i++) { const x = -half + (i + .5) * wide; m.box(x - wide * .31, y + .79, z - .05, x + wide * .31, y + 1.75, z + .3, skin, { colour }); }
  }
  const slit = (m, x, y, z, high = 1.1) => m.box(x - .07, y, z - .05, x + .07, y + high, z + .02, "LOGS", { colour: DARK });
  function cone(m, x, z, wide, y, high) { m.dye(...LEAD).lathe(x, z, [[wide, y], [wide * .55, y + high * .42], [.03, y + high]], 16, "SLATE", { dark: t => .7 + .3 * (t - y) / high }); m.lathe(x, z, [[wide - .1, y - .12], [wide, y]], 16, "PLANKS", { colour: DARK_OAK }); }
  function flag(m, x, z, y, high) { const first = m.at.length; Things.banner(m, x, z, high, 0); for (let i = first + 1; i < m.at.length; i += 3) m.at[i] += y; }

  /** The gate looks to +Z: two round towers, and two high doors below iron bars. */
  function front(m, step) {
    const [skin, colour] = stoneOf(step), half = RING - 1, about = { colour, rows: 5, dark: [.55, .95] };
    for (const s of SIDES) { m.box(Math.min(s * 1.6, s * half), -.6, RING - THICK, Math.max(s * 1.6, s * half), CURTAIN, RING + THICK, skin, about); turret(m, step, s * 2.35, RING + .75, .98, GATE, stoneOf(step)); }
    gates.at(m, 0, 0, RING + .15, () => {
      gates.portal(m, { half: WAY, high: DOORS, wide: 1.7, top: CURTAIN, deep: THICK + .35, skin, colour }); for (const s of SIDES) gates.at(m, 0, 0, .25, () => gates.leaf(m, s, WAY, DOORS, false)); gates.bars(m, WAY, DOORS - 1, DOORS + .1, THICK + .05);
    });
    crown(m, skin, colour, 1.5, RING + THICK + .5, CURTAIN); m.box(-1.2, -.3, RING, 1.2, .06, RING + 2, "STONE", { colour: [.7, .67, .6] }); for (const s of SIDES) m.vent(s * 1.5, 2.8, RING + 1.45, .32, 1);
  }
  /** The great tower. The lord lives there. */
  function keep(m, step) {
    const [skin, colour] = stoneOf(step), half = 2.15, z = -.55;
    for (const turn of [0, 90, 180, 270]) {
      m.turn(turn, 0, 0, z); m.quad(V(-half, 0, half), V(half, 0, half), V(half, KEEP, half), V(-half, KEEP, half), skin, { colour, rows: 8, dark: [.6, 1] }); crown(m, skin, colour, half - .3, half, KEEP);
      for (const x of [-half + .22, 0, half - .22]) m.box(x - .24, 0, half - .05, x + .24, KEEP - 1, half + .16, skin, { colour, rows: 6, dark: [.6, 1] });
      for (const [x, y] of [[-1, 12.6], [1, 12.6], [-1, 16.4], [1, 16.4]]) window(m, x, y, half);
    }
    m.turn(0); m.box(-half, KEEP - .1, z - half, half, KEEP, z + half, "STONE", { colour: [.7, .67, .6] });
    for (const a of SIDES) for (const b of SIDES) turret(m, step, a * half, z + b * half, .62, KEEP + 2.6, stoneOf(step));
    m.turn(0, 0, 0, z); pyramid(m, half - .25, KEEP + .1, 2.9, { roof: "SLATE", straw: LEAD }); m.turn(0); flag(m, 0, z, KEEP + 2.6, 4.4); m.vent(-1.2, KEEP + 1.2, z - 1.2, 1.1);
  }
  /** Two dark openings below one stone. */
  function window(m, x, y, z) { for (const s of SIDES) m.box(x + s * .19 - .13, y, z - .05, x + s * .19 + .13, y + 1.25, z + .02, "LOGS", { colour: DARK }); m.box(x - .42, y + 1.25, z - .02, x + .42, y + 1.42, z + .1, "STONE", { colour: [.95, .93, .88] }).box(x - .42, y - .14, z - .02, x + .42, y, z + .1, "STONE", { colour: [.95, .93, .88] }); }

  // --- The church: a high nave, and a tower that everybody sees

  const NAVE = 6.2, TOWER = 13.5;
  function church(step, seed) {
    const m = new Town3.Mason(seed), s = Math.max(2, step), [skin, colour] = stoneOf(s), style = { ...Town3.STYLES[s], wall: skin, paint: colour, roof: step < 4 ? "SHINGLES" : "SLATE" }, x = 1.75, body = { x, z: 2.55, eave: NAVE, ridge: NAVE + 2.9, style };
    m.turn(0, 0, 0, -.9); nave(m, body, skin, colour); m.turn(0);
    const half = 1.15, z = 2.45;
    for (const turn of [0, 90, 180, 270]) {
      m.turn(turn, 0, 0, z); m.quad(V(-half, -.6, half), V(half, -.6, half), V(half, TOWER, half), V(-half, TOWER, half), skin, { colour, rows: 7, dark: [.5, 1] });
      for (const a of SIDES) m.box(a * half - .2, -.6, half - .1, a * half + .2, TOWER * .8, half + .22, skin, { colour, rows: 5, dark: [.5, 1] });
      for (const a of SIDES) tall(m, a * .38, TOWER - 3, half, .2, 1.9); m.box(-half - .12, TOWER - .2, half - .1, half + .12, TOWER + .12, half + .14, skin, { colour }); m.box(-half - .06, TOWER * .5, half - .1, half + .06, TOWER * .5 + .2, half + .1, skin, { colour });
    }
    m.turn(0); door(m, 0, 0, z + half + .03, { wide: 1.3, high: 2.5 }); window(m, 0, 5.2, z + half);
    m.turn(0, 0, 0, z); pyramid(m, half + .3, TOWER + .1, 6.2, { roof: style.roof, straw: style.straw }); m.turn(0);
    m.dye(.5, .42, .3).beam(V(0, TOWER + 6.2, z), V(0, TOWER + 7.9, z), .11).beam(V(-.45, TOWER + 7.3, z), V(.45, TOWER + 7.3, z), .11);
    for (const [a, b] of [[2.9, 2.9], [3, 1.7], [-2.9, 2.8], [-3.1, 1.5], [3.1, .4]]) m.dye(.9).box(a - .2, -.1, b - .06, a + .2, .7, b + .06, "STONE");
    return m.geometry();
  }
  function nave(m, body, skin, colour) {
    const frame = m.frame.clone(), { x, z } = body, at = (a, b, c, turn) => { m.frame = frame.clone().multiply(new THREE.Matrix4().makeRotationY(turn * Math.PI / 180).setPosition(a, b, c)); };
    walls(m, body); const old = m.turn; m.turn = () => m; roof(m, { ...body, over: .35, out: .2 }); m.turn = old;
    for (const s of SIDES) for (let i = 0; i < 4; i++) {
      const along = -z + .25 + i * (2 * z - .5) / 3; at(0, 0, 0, s * 90);
      m.box(along - .2, -.6, x - .1, along + .2, 2.6, x + .75, skin, { colour, rows: 3, dark: [.5, .95] }).box(along - .18, 2.6, x - .1, along + .18, NAVE - .7, x + .42, skin, { colour, rows: 2 });
      if (i < 3) tall(m, along + (2 * z - .5) / 6, 2.3, x, .3, 2.6);
    }
    m.frame = frame;
  }
  /** A high thin window with a round top. */
  function tall(m, x, y, z, half, high) { m.box(x - half, y, z - .05, x + half, y + high, z + .02, "LOGS", { colour: DARK }).box(x - half * .6, y + high, z - .05, x + half * .6, y + high + half * .7, z + .02, "LOGS", { colour: DARK }); m.box(x - half - .1, y - .15, z - .05, x + half + .1, y, z + .09, "STONE", { colour: [.95, .93, .88] }); }
  /** Where the guards of a castle stand: [x, height, z] in metres from its middle. */
  const POSTS = [[-RING, CORNER, RING], [RING, CORNER, RING], [0, CURTAIN, RING + .1], [RING, CURTAIN, 0], [-RING, CURTAIN, 0]];
  Object.assign(Town3, { castle: { castle, church, POSTS } });
}
