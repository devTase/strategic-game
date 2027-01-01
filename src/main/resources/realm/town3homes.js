"use strict";
/* The homes of the town in 3D: the great hall, the houses and the farm, as people built them more than a thousand years ago. */
{
  const { V } = Town3, SIDES = [-1, 1];
  const DAUB = [.6, .52, .4], LIME = [.86, .82, .73], OAK = [.55, .46, .37], DARK_OAK = [.4, .33, .27], STRAW = [1.16, .94, .6], OLD_STRAW = [.86, .74, .54];
  /** Light stone at edges, lead on high roofs, and dark openings. */
  const PALE = [.95, .93, .88], LEAD = [.8, .84, .92], DARK = [.035, .033, .03];
  /** What people build with. It changes with the five steps of the ten ages. */
  const STYLES = [
    { wall: "PLANKS", paint: [.74, .7, .62], base: "RUBBLE", baseHigh: .3, roof: "THATCH", straw: STRAW },
    { wall: "PLASTER", paint: DAUB, base: "RUBBLE", baseHigh: .6, roof: "THATCH", straw: OLD_STRAW },
    { wall: "PLASTER", paint: LIME, base: "STONE", baseHigh: 1.1, roof: "SHINGLES", straw: [.8, .72, .62] },
    { wall: "STONE", paint: [.95, .93, .88], base: "STONE", baseHigh: .4, roof: "SHINGLES", straw: [.62, .56, .5] },
    { wall: "RUBBLE", paint: [1.12, 1.08, 1], base: "STONE", baseHigh: .5, roof: "SLATE", straw: [.95, .98, 1.05] }
  ];
  /** Dark below the roof and dirty above the ground. */
  const worn = t => Math.min(1, .5 + t * 1.7) * (t > .7 ? 1 - (t - .7) * 1.5 : 1);

  /** Four walls and two gables. The ridge goes along Z, {@code x} and {@code z} are the half sizes. */
  function walls(m, { x, z, eave, ridge, style, low = 0 }) {
    const { wall, paint, base, baseHigh } = style, y = low + baseHigh, about = { colour: paint, dark: worn, rows: 7 }, isBoards = wall === "PLANKS";
    m.dye(.85); m.box(-x - .1, low - .5, -z - .1, x + .1, y, z + .1, base, { dark: [.45, .95], rows: 3, colour: [.85, .83, .78] });
    for (const s of SIDES) {
      m.quad(V(s * x, y, s * z), V(s * x, y, -s * z), V(s * x, eave, -s * z), V(s * x, eave, s * z), wall, about).quad(V(-s * x, y, s * z), V(s * x, y, s * z), V(s * x, eave, s * z), V(-s * x, eave, s * z), wall, { ...about, dark: t => Math.min(1, .5 + t * 1.7) });
      m.tri(V(-s * x, eave, s * z), V(s * x, eave, s * z), V(0, ridge, s * z), wall, { colour: paint, dark: [1, .6] });
    }
    if (isBoards || wall === "PLASTER") frame(m, { x, z, eave, ridge, y, isBoards });
  }
  /** Posts and beams that people see from outside. */
  function frame(m, { x, z, eave, ridge, y, isBoards }) {
    m.dye(...(isBoards ? DARK_OAK : OAK)); const post = .2, steps = Math.max(2, Math.round(z * 2 / 1.5)), across = Math.max(2, Math.round(x * 2 / 1.5));
    for (const s of SIDES) {
      for (let i = 0; i <= steps; i++) { const at = -z + i / steps * 2 * z; m.beam(V(s * x, y - .2, at), V(s * x, eave, at), post); if (!isBoards && i < steps && (i === 0 || i === steps - 1)) m.beam(V(s * (x + .01), y, at + (i ? 2 * z / steps : 0)), V(s * (x + .01), eave, at + (i ? 0 : 2 * z / steps)), .13); }
      for (let i = 1; i < across; i++) { const at = -x + i / across * 2 * x; m.beam(V(at, y - .2, s * z), V(at, ridge - Math.abs(at) / x * (ridge - eave) - .1, s * z), post); }
      for (const high of isBoards ? [eave - .12] : [y, (y + eave) / 2, eave - .12]) { m.beam(V(s * x, high, -z - .1), V(s * x, high, z + .1), .17); m.beam(V(-x - .1, high, s * z), V(x + .1, high, s * z), .17); }
      m.beam(V(-x * .4, (eave + ridge) / 2, s * z), V(x * .4, (eave + ridge) / 2, s * z), .15);
    }
  }
  /** Two slopes, the ridge and the boards at both ends. */
  function roof(m, { x, z, eave, ridge, style, over = .55, out = .5, isCrossed = false }) {
    const isStraw = style.roof === "THATCH", bow = isStraw ? .16 : .07, thick = isStraw ? .34 : .12, fall = (ridge - eave) / x, long = 2 * (z + out), low = eave - over * fall, colour = style.straw;
    for (const side of SIDES) m.slope(side, long, [0, ridge + thick + bow], [x + over, low + thick + bow], style.roof, { thick, colour, sag: bow, flare: isStraw ? .16 : .05, ragged: isStraw ? .09 : .015 });
    const top = ridge + thick + bow, lift = isStraw ? .02 : .05;
    if (isStraw) {
      m.dye(...colour.map(c => c * .74)); for (const side of SIDES) m.slope(side, long + .05, [-.02, top + .13], [.62, top + .1 - .62 * fall], "THATCH", { thick: .16, colour: colour.map(c => c * .72), sag: .16, flare: 0, ragged: .03, rows: 2 });
      m.dye(...OAK); for (let at = -z; at <= z; at += .8) for (const side of SIDES) m.beam(V(-side * .12, top + .2 - .16 * (1 - (at / z) ** 2), at), V(side * .66, top + .14 - .66 * fall - .1 * (1 - (at / z) ** 2), at + .25), .05);
    } else { m.dye(...DARK_OAK); m.beam(V(0, top + lift - .02, -z - out), V(0, top + lift - .02, z + out), .16, { wide: .26 }); }
    m.dye(...(isCrossed ? [.62, .5, .38] : OAK)); const more = isCrossed ? .9 : .05;
    for (const end of SIDES) for (const side of SIDES) m.beam(V(side * (x + over), low + thick * .55, end * (z + out + .03)), V(-side * more, top + more * fall - .04, end * (z + out + .03 + (side > 0 ? .05 : 0))), .09, { wide: .26 });
  }
  function door(m, x, y, z, { wide = .95, high = 1.85, turn = 0 } = {}) {
    m.turn(turn); m.dye(.5, .42, .34).box(x - wide / 2, y, z - .05, x + wide / 2, y + high, z + .09, "PLANKS", { dark: [.6, .9] }); m.dye(...OAK);
    for (const s of SIDES) m.beam(V(x + s * (wide / 2 + .07), y - .1, z + .06), V(x + s * (wide / 2 + .07), y + high + .1, z + .06), .17);
    m.beam(V(x - wide / 2 - .25, y + high + .12, z + .07), V(x + wide / 2 + .25, y + high + .12, z + .07), .2); m.dye(.12, .11, .1);
    for (const band of [.35, 1.4]) m.box(x - wide / 2, y + band, z + .085, x + wide * .28, y + band + .07, z + .11, "LOGS"); m.turn(0);
  }
  function shutter(m, x, y, z, turn = 0, size = .55) {
    m.turn(turn); m.dye(.06, .055, .05).box(x - size / 2, y, z - .03, x + size / 2, y + size, z + .04, "LOGS"); m.dye(.6, .48, .36);
    for (const s of SIDES) m.box(x + s * size * .78 - size * .24, y - .03, z + .02, x + s * size * .78 + size * .24, y + size + .03, z + .08, "PLANKS"); m.dye(...OAK); m.beam(V(x - size * .6, y - .05, z + .05), V(x + size * .6, y - .05, z + .05), .09); m.turn(0);
  }

  // --- Small things of everyday life

  const Things = {
    barrel(m, x, z, size = 1, y = 0) { m.dye(.62, .48, .36).lathe(x, z, [[.26, 0], [.33, .28], [.35, .42], [.33, .58], [.27, .84], [.24, .84], [.23, .78], [0, .78]].map(([r, h]) => [r * size, y + h * size]), 10, "PLANKS", { dark: h => h - y > .8 * size ? .8 : .55 + .5 * (h - y) }); m.dye(.1, .09, .085); for (const h of [.16, .66]) m.lathe(x, z, [[.325 * size, y + h * size - .03], [.345 * size, y + h * size], [.325 * size, y + h * size + .04]], 10, "LOGS"); },
    logs(m, x, z, long, rows, turn = 0, thick = .13) { m.turn(turn, x, 0, z); m.dye(.72, .6, .48); for (let j = 0; j < rows; j++) for (let i = 0; i < rows * 2 - j; i++) { const at = (i - (rows * 2 - j - 1) / 2) * thick * 2, y = thick + j * thick * 1.75; m.beam(V(at, y, -long / 2 - m.random() * .1), V(at, y, long / 2 + m.random() * .1), thick * 1.75, { rough: .2 }); } m.turn(0); },
    fence(m, x0, z0, x1, z1, high = .95) {
      const long = Math.hypot(x1 - x0, z1 - z0), n = Math.max(1, Math.round(long / 1.1)); m.dye(.68, .58, .47); const at = t => [x0 + (x1 - x0) * t, z0 + (z1 - z0) * t];
      for (let i = 0; i <= n; i++) { const [x, z] = at(i / n); m.log(x, z, .05, -.3, high * (.92 + m.random() * .2), { n: 5, point: .1 }); }
      for (let i = 0; i < n; i++) for (const h of [.3, .55, .8]) { const [a, b] = at(i / n), [c, d] = at((i + 1) / n), wave = () => (m.random() - .5) * .09; m.beam(V(a + wave(), h * high + wave(), b + wave()), V(c + wave(), h * high + wave(), d + wave()), .05, { wide: .04 }); }
    },
    /** A cart, sacks and baskets tell what people do here. */
    sack(m, x, z, size = .32) { m.dye(.78, .68, .5).lathe(x, z, [[size * .7, 0], [size, size * .5], [size * .85, size * 1.2], [size * .3, size * 1.6], [size * .36, size * 1.85], [0, size * 1.8]], 8, "PLASTER", { rough: .12, dark: y => .6 + y }); },
    basket(m, x, z, fill, size = .34) { m.dye(.85, .66, .42).lathe(x, z, [[size * .7, 0], [size, size], [size * .9, size], [size * .6, size * .8], [0, size * .85]], 9, "THATCH", { dark: y => .5 + y }); if (fill) { m.dye(...fill); for (let i = 0; i < 6; i++) m.rock(x + (m.random() - .5) * size, size * .95, z + (m.random() - .5) * size, size * .24, "PLASTER", 1); } },
    hay(m, x, z, size = 1) { m.dye(1.75, 1.4, .78).lathe(x, z, [[.95, 0], [1.1, .5], [.95, 1.1], [.5, 1.75], [0, 2]].map(([r, y]) => [r * size, y * size]), 12, "THATCH", { rough: .12, dark: y => .5 + .5 * Math.min(1, y) }); },
    banner(m, x, z, high, turn = 0) {
      const white = { dark: [.75, 1], colour: [1, 1, 1], rows: 3 };
      m.dye(.6, .5, .4).log(x, z, .07, 0, high, { n: 6, point: .2 }); m.turn(turn, x, 0, z); m.beam(V(0, high - .5, .05), V(.95, high - .5, .05), .05); m.cloth = 1;
      m.quad(V(.88, high - 2.25, .09), V(.08, high - 2.4, .05), V(.06, high - .52, .04), V(.9, high - .52, .04), "PLASTER", white);
      m.quad(V(.08, high - 2.4, .06), V(.88, high - 2.25, .1), V(.9, high - .52, .05), V(.06, high - .52, .05), "PLASTER", white); m.cloth = 0; m.turn(0);
    }
  };

  // --- The great hall, the houses and the farm

  /** The heart of the town: a long hall with a high roof. Posts outside hold the walls. */
  function centre(step, seed) {
    const m = new Town3.Mason(seed), style = { ...STYLES[step] }, x = 2.9, z = 4.1, eave = 2.9 + step * .5, ridge = eave + 3.9, body = { x, z, eave, ridge, style };
    m.dye(.8).box(-x - .7, -.5, -z - .6, x + .7, .22, z + .9, "STONE", { dark: [.5, .9], colour: [.75, .73, .68] });
    walls(m, { ...body, low: .2 }); roof(m, { ...body, over: .75, out: .75, isCrossed: step < 4 });
    m.dye(...DARK_OAK); if (step < 3) for (const s of SIDES) for (let i = 0; i <= 5; i++) { const at = -z + .2 + i / 5 * (2 * z - .4); m.beam(V(s * (x + 1.15), -.1, at), V(s * (x + .02), eave - .35, at), .2); }
    else for (const s of SIDES) for (let i = 0; i <= 3; i++) { const at = -z + .4 + i / 3 * (2 * z - .8); m.dye(.9).box(Math.min(s * x, s * (x + .55)), 0, at - .28, Math.max(s * x, s * (x + .55)), eave - .6, at + .28, "STONE", { dark: [.5, .95], rows: 3 }); }
    porch(m, style, z, eave); if (step > 1) Town3.walls.tower(m, step, { half: 1, high: ridge + 3.2, x: -2.9, z: -3.5, hasRoof: true }); lantern(m, ridge, style); for (const at of [-2.5, 0, 2.5]) for (const turn of [90, -90]) shutter(m, at, eave - 1.15, x + .02, turn, .5);
    door(m, 0, .3, z + .06, { turn: 180, wide: 1.1 }); yard(m, step); return m.geometry();
  }
  function porch(m, style, z, eave) {
    door(m, 0, .25, z + .02, { wide: 1.7, high: 2.15 }); m.dye(.68, .54, .42); const front = z + 1.5;
    for (const s of SIDES) { m.beam(V(s * 1.25, 0, front), V(s * 1.25, 2.55, front), .26); m.beam(V(s * 1.25, 2.5, z), V(s * 1.25, 2.5, front + .2), .2); m.beam(V(s * 1.25, 1.9, front), V(s * .6, 2.5, front), .13); }
    m.beam(V(-1.5, 2.55, front), V(1.5, 2.55, front), .24); m.turn(0, 0, 0, z + .75); roof(m, { x: 1.3, z: .72, eave: 2.6, ridge: 2.6 + Math.min(1.35, eave * .42), style, over: .35, out: .22, isCrossed: false }); m.turn(0);
    for (let i = 0; i < 3; i++) m.dye(.75).box(-1.3 - i * .2, -.3, front, 1.3 + i * .2, .22 - i * .09, front + .3 + i * .3, "STONE", { dark: [.6, .9] });
  }
  /** The smoke of the fire goes out here. */
  function lantern(m, ridge, style) { m.turn(0, 0, 0, -.6); const y = ridge + .15; m.dye(...DARK_OAK); for (const s of SIDES) for (const e of SIDES) m.beam(V(s * .42, y - .5, e * .6), V(s * .42, y + .62, e * .6), .12); roof(m, { x: .5, z: .7, eave: y + .55, ridge: y + 1.05, style, over: .22, out: .15 }); m.vent(0, y + 1, 0, 1.5); m.turn(0); }
  function yard(m, step) {
    Things.logs(m, -4.3, -2.6, 1.7, 3, 0); Things.barrel(m, 3.9, 3.3); Things.barrel(m, 4.25, 2.6, .92); Things.sack(m, 3.75, 2.2); Things.sack(m, 4.3, 1.85, .28); Things.basket(m, -3.9, 3.5, [.55, .16, .08]); Things.basket(m, -4.4, 3.1, [.5, .42, .16], .3);
    Things.banner(m, 2.2, 4.75, 4.6, 10); Things.banner(m, -2.2, 4.75, 4.6, 170); if (step < 3) Things.hay(m, -4.1, .6, .62);
  }

  /** A small house. {@code look} changes what stands beside it. */
  function house(step, seed) {
    const look = seed % 3, m = new Town3.Mason(seed + 5), style = { ...STYLES[step] }, isPlank = step === 1 && look === 1; if (isPlank) Object.assign(style, { wall: "PLANKS", paint: [.72, .69, .62] }); if (look === 2) style.straw = style.straw.map(c => c * .84);
    const x = 1.45 + (look === 1 ? .12 : 0), z = 1.9 + (look === 2 ? .15 : 0), eave = 1.75 + step * .16, ridge = eave + 1.95 - step * .06, body = { x, z, eave, ridge, style };
    walls(m, body); roof(m, { ...body, over: .5, out: .38, isCrossed: step < 2 && look === 0 });
    const turn = 90; door(m, -.35, style.baseHigh * .6, x + .03, { turn, high: Math.min(1.7, eave - style.baseHigh * .6 - .2), wide: .8 }); shutter(m, .95, eave - .95, x + .02, turn, .42); shutter(m, .0, eave - .75, z + .02, 0, .42); shutter(m, .4, eave - .95, x + .02, -90, .42);
    chimney(m, step, z, eave, ridge);
    [() => { Things.logs(m, -1.9, .4, 1.3, 3, 0, .09); Things.barrel(m, 1.9, 1.75, .8); }, () => { Things.fence(m, -2.3, 2.3, 2.3, 2.35, .7); Things.sack(m, 1.9, .9, .26); Things.basket(m, 2, 1.5, [.42, .5, .16], .26); }, () => { Things.hay(m, -1.55, 2.05, .42); Things.barrel(m, 1.95, -1.6, .8); Things.logs(m, 1.95, -.9, .9, 2, 0, .09); }][look](); return m.geometry();
  }

  /** First it is a pipe of sticks and clay on the roof, and later a stone one at the wall. */
  function chimney(m, step, z, eave, ridge) {
    if (step > 1) { m.dye(.9).box(-.35, eave, -z - .32, .35, ridge + .75, -z + .25, "STONE", { dark: [.9, .55], rows: 3 }).box(-.42, ridge + .72, -z - .39, .42, ridge + .84, -z + .32, "STONE"); m.vent(0, ridge + .9, -z - .03, 1); return; }
    const at = -z * .42; m.box(-.27, ridge - .5, at - .27, .27, ridge + .85, at + .27, "PLASTER", { colour: DAUB.map(c => c * .8), dark: [1, .5], rows: 3 }); m.dye(...DARK_OAK); for (const s of SIDES) for (const e of SIDES) m.beam(V(s * .27, ridge - .5, at + e * .27), V(s * .27, ridge + .9, at + e * .27), .07);
    m.box(-.2, ridge + .84, at - .2, .2, ridge + .86, at + .2, "LOGS", { colour: [.05, .05, .05] }); m.vent(0, ridge + .9, at, .85);
  }

  /** Earth in rows with corn on it. */
  function farm(season, seed) {
    const m = new Town3.Mason(seed), half = 3.55, rows = 13, looks = { SPRING: [.32, [.34, .52, .16]], SUMMER: [.8, [.78, .63, .33]], AUTUMN: [.42, [.72, .55, .32]], WINTER: [0, [1, 1, 1]] }, [high, colour] = looks[season]; soil(m, half, rows);
    if (high) for (let r = 0; r < rows; r++) for (let i = 0; i < 74; i++) {
      const x = -half + (r + .5) / rows * 2 * half + (m.random() - .5) * .16, z = -half + .2 + (i + m.random()) / 74 * (2 * half - .4), tall = high * (.8 + m.random() * .4), a = m.random() * 3.14, lean = (m.random() - .5) * .25;
      for (const t of [a, a + 1.57]) blade(m, x, z, tall, t, lean, colour);
    }
    for (const [a, b, c, d] of [[-3.7, -3.7, 3.7, -3.7], [-3.7, -3.7, -3.7, 3.7], [3.7, -3.7, 3.7, -.4]]) Things.fence(m, a, b, c, d, .75);
    Things.basket(m, 3.3, 3.2, [1, .8, .35], .3); Things.sack(m, 2.8, 3.45, .28); return m.geometry();
  }
  function soil(m, half, rows) {
    const columns = rows * 8, lines = 24, first = m.at.length / 3, high = x => .13 + .09 * Math.cos((x + half) / (2 * half) * rows * 6.283 + 3.14);
    for (let j = 0; j <= lines; j++) for (let i = 0; i <= columns; i++) {
      const x = -half + i / columns * 2 * half, z = -half + j / lines * 2 * half, isEdge = !i || !j || i === columns || j === lines, y = isEdge ? -.25 : high(x) + (m.random() - .5) * .05, n = V(-(high(x + .02) - high(x - .02)) / .04, 1, 0).normalize();
      m.point(V(x + (isEdge ? Math.sign(x) * .12 : 0), y, z), n, x / 2.4, z / 2.4, "SOIL", [1, 1, 1].map(c => c * (.7 + 1.9 * (y - .04))));
    }
    for (let j = 0; j < lines; j++) for (let i = 0; i < columns; i++) { const a = first + j * (columns + 1) + i, b = a + columns + 1; m.faces.push(a, b, a + 1, a + 1, b, b + 1); }
  }
  /** One thin triangle with ears at its top, seen from both sides. */
  function blade(m, x, z, tall, turn, lean, colour) {
    const light = .78 + m.random() * .42, c = Math.cos(turn) * .05, s = Math.sin(turn) * .05, tip = V(x + lean * tall, tall + .1, z + lean * tall * .6), low = colour.map(k => k * .32), top = colour.map(k => k * light), up = V(lean, 1, lean * .6).normalize();
    const ids = [m.point(V(x - c, .08, z - s), up, 0, 0, "THATCH", low), m.point(V(x + c, .08, z + s), up, .1, 0, "THATCH", low), m.point(tip.clone().add(V(c * .3, 0, s * .3)), up, .1, tall / 2, "THATCH", top), m.point(tip.clone().add(V(-c * .3, .04, -s * .3)), up, 0, tall / 2, "THATCH", top)];
    m.twoSided(ids);
  }
  Object.assign(Town3, { STYLES, homes: { centre, house, farm }, parts: { walls, roof, door, shutter, Things, SIDES, OAK, DARK_OAK, PALE, LEAD, DARK } });
}
