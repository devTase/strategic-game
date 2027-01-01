"use strict";
/* The ornaments from far away in 3D: the ones of the events, and the treasures of the peoples in the unknown sea. */
{
  const { V, Charms: { add, ring, bush, LEAF, BARK, plinth, tones: { STONE, PALE, IRON, GOLD } } } = Town3, { Things, SIDES, OAK, DARK_OAK } = Town3.parts;
  const WARM = [[1.5, .62, .2], [1.5, 1, .3], [1.4, .42, .2]], circle = (x, y, r, a) => V(x + Math.cos(a) * r, y + Math.sin(a) * r, 0), arc = (m, from, to, n, place, thick, colour, skin = "SMOOTH") => { for (let i = 0; i < n; i++) m.beam(place(from + (to - from) * i / n), place(from + (to - from) * (i + 1.04) / n), thick, { skin, colour, rough: 0 }); };

  const EVENTS = {
    FEAST_TABLE(m) {
      m.box(-2, .78, -.55, 2, .88, .55, "PLANKS", { colour: [.9, .74, .54] }); for (const s of SIDES) { m.dye(...DARK_OAK).beam(V(s * 1.6, -.1, -.45), V(s * 1.6, .8, .3), .13).beam(V(s * 1.6, -.1, .45), V(s * 1.6, .8, -.3), .13); m.box(-1.9, .42, s * 1.1 - .18, 1.9, .5, s * 1.1 + .18, "PLANKS", { colour: [.8, .66, .48] }); for (const x of [-1.5, 1.5]) m.dye(...DARK_OAK).beam(V(x, -.1, s * 1.1), V(x, .44, s * 1.1), .13); }
      m.cloth = 2; m.dye(1).box(-2.02, .88, -.24, 2.02, .9, .24, "SMOOTH"); m.cloth = 0; for (const [x, z, tone] of [[-1.3, 0, [1, .6, .26]], [1.2, .02, [.9, .2, .12]], [.55, -.3, [.5, .6, .2]], [-.6, .3, [1.2, .8, .3]]]) { m.dye(.7, .46, .24).lathe(x, z, [[.1, .9], [.3, .98], [.31, 1], [0, .96]], 12, "SMOOTH"); for (let i = 0; i < 5; i++) m.dye(...tone).rock(x + (m.random() - .5) * .3, 1.04, z + (m.random() - .5) * .3, .09, "SMOOTH"); }
      m.dye(1.3, 1, 1.1).lathe(0, 0, [[.05, .92], [.3, 1.06], [.36, 1.24], [.26, 1.42], [0, 1.48]], 12, "SMOOTH", { dark: y => 1.3 - (y - .9) * .7 }); for (let i = 0; i < 6; i++) m.dye(.3, .46, .16).beam(V(0, 1.44, 0), V((m.random() - .5) * .7, 1.95, (m.random() - .5) * .7), .09, { skin: "THATCH", end: .5 });
      for (const [x, z] of [[-.9, -.34], [.2, .38], [1.65, -.3], [-1.75, .28]]) m.dye(.66, .44, .26).lathe(x, z, [[.07, .9], [.08, 1.08], [0, 1.07]], 8, "PLANKS"); Things.barrel(m, 2, -1.9, .85);
    },
    /** Rings of brass around a small world. */
    STAR_GLOBE(m, { step }) {
      plinth(m, step, 1.05, .9); m.dye(...GOLD).lathe(0, 0, [[.42, .9], [.3, 1.05], [.1, 1.2], [.08, 1.6]], 10, "SMOOTH"); const y = 3.05, r = 1.5; m.dye(.2, .42, .56).lathe(0, 0, Array.from({ length: 11 }, (_, i) => [Math.sin(i / 10 * Math.PI) * .8, y - Math.cos(i / 10 * Math.PI) * .8]), 18, "SMOOTH"); for (let i = 0; i < 9; i++) { const a = i * 2.4, b = (i % 5 - 2) * .42; m.dye(1.6, 1.3, .6).rock(Math.sin(a) * Math.cos(b) * .8, y + Math.sin(b) * .8, Math.cos(a) * Math.cos(b) * .8, .06, "SMOOTH"); }
      arc(m, 0, 6.2832, 26, a => circle(0, y, r, a), .13, GOLD); m.turn(90); arc(m, 0, 6.2832, 26, a => circle(0, y, r, a), .11, GOLD.map(c => c * .8)); m.turn(0); arc(m, 0, 6.2832, 28, a => V(Math.cos(a) * r * 1.16, y + Math.cos(a) * .5, Math.sin(a) * r * 1.16), .17, GOLD); m.dye(1.2, .35, .18).rock(r * 1.14, y + .5, .2, .2, "SMOOTH", 1); m.dye(...GOLD).beam(V(0, y - r, 0), V(0, y + r + .3, 0), .07, { skin: "SMOOTH" });
    },
    /** A wheel in which a man walks, and a long arm that lifts a stone. */
    MASONS_CRANE(m) {
      m.box(-1.9, -.3, -1, 1.5, .24, 1, "PLANKS", { colour: [.66, .54, .42] }); m.dye(...OAK); for (const s of SIDES) m.beam(V(-1, .2, s * .7), V(-.1, 5, s * .1), .22); m.beam(V(1, .2, 0), V(-.1, 4.9, 0), .2).beam(V(-1.7, 2.9, 0), V(2.1, 6, 0), .26, { end: .7 });
      const x = -.9, y = 1.6, r = 1.2; for (const z of [.95, 1.5]) { const at = a => V(x + Math.cos(a) * r, y + Math.sin(a) * r, z); m.dye(...DARK_OAK); ring(16, a => m.beam(at(a), at(a + .41), .12, { rough: .02 })); ring(4, a => m.beam(at(a / 2), at(a / 2 + Math.PI), .07)); } ring(16, a => m.dye(...OAK).beam(V(x + Math.cos(a) * r * .94, y + Math.sin(a) * r * .94, .95), V(x + Math.cos(a) * r * .94, y + Math.sin(a) * r * .94, 1.5), .05, { wide: .22, skin: "PLANKS" })); m.beam(V(x, y, .2), V(x, y, 1.6), .14);
      m.dye(1, .84, .58).beam(V(2.05, 5.95, 0), V(2.05, 3.1, 0), .05).beam(V(-.9, 1.7, .9), V(-.1, 4.9, 0), .04).beam(V(-.1, 4.95, 0), V(2.05, 6, 0), .04); m.box(1.65, 2.2, -.35, 2.45, 2.85, .35, "STONE", { colour: PALE }); for (const s of SIDES) m.dye(1, .84, .58).beam(V(2.05 + s * .4, 2.85, 0), V(2.05, 3.2, 0), .04); m.box(.7, .24, .2, 1.2, .8, .7, "STONE", { colour: STONE }).box(.1, .24, .5, .5, .7, .9, "STONE", { colour: STONE });
    },
    WHITE_STAG: (m, { step }) => plinth(m, step, 1.2, 1.1),
    LANTERN_ARCH(m) {
      const x = 2.1, top = p => V(-Math.cos(p * Math.PI) * x, 4.1 + Math.sin(p * Math.PI) * 1.3, 0); for (const s of SIDES) { m.box(s * x - .35, -.4, -.35, s * x + .35, .5, .35, "STONE", { colour: STONE }); m.dye(.7, .2, .13).log(s * x, 0, .15, .4, 4.2, { n: 8, skin: "PLANKS" }); m.dye(...GOLD).lathe(s * x, 0, [[.25, 4.1], [.27, 4.25], [0, 4.35]], 8, "SMOOTH"); }
      arc(m, 0, 1, 14, top, .3, [.66, .2, .13], "PLANKS"); for (let i = 0; i < 5; i++) { const p = top(.1 + i * .2), low = p.y - .55 - (i === 2 ? .4 : i % 2 * .15), k = i === 2 ? 1.35 : 1; m.dye(.8, .66, .42).beam(p, V(p.x, low, 0), .03); m.dye(...WARM[i % 3].map(c => c * 1.5)).lathe(p.x, 0, [[.14 * k, low - .62 * k], [.27 * k, low - .45 * k], [.27 * k, low - .18 * k], [.13 * k, low]], 10, "SMOOTH"); m.dye(...IRON).lathe(p.x, 0, [[.15 * k, low - .02], [.1, low + .05], [0, low + .06]], 8, "SMOOTH"); }
    },
    TROPHY_OF_LANCES(m, { step }) {
      plinth(m, step, 1, .9); [[0, 0, [1.2, .85, .3]], [-.5, -1.5, [.6, .16, .1]], [.5, 1.5, [.24, .44, .3]]].forEach(([x, lean, tone], i) => { const low = V(x, .9, -.1 * i), high = V(x + lean, 6.1, -.1 * i), on = t => low.clone().lerp(high, t); m.dye(.95, .74, .46).beam(low, high, .13, { end: .6 }); for (let k = 0; k < 4; k++) m.beam(on(.18 + k * .17), on(.24 + k * .17), .17, { skin: "SMOOTH", colour: tone }); m.dye(1.2, 1.2, 1.25).beam(high, on(1.07), .12, { skin: "SMOOTH", end: .1 }); m.twoSided([[.97, .05], [.97, 1.1], [.9, .8], [.84, .05]].map(([t, out]) => m.point(on(t).add(V((lean < 0 ? -1 : 1) * out, 0, 0)), V(0, 0, 1), t, out, "SMOOTH", tone))); });
      for (const [x, y, k, a, b] of [[-1, 1.75, .8, [.24, .44, .3], [1.3, 1.2, .95]], [1, 1.75, .8, [1.2, .85, .3], [.5, .14, .1]], [0, 2.1, 1.1, [.62, .17, .11], [1.35, .9, .32]]]) shield(m, x, y, .32 + k * .1, k, a, b);
    }
  };
  /** A shield with a stripe on it, seen from the front. */
  function shield(m, x, y, z, k, one, two) { const line = [[-.62, .7], [.62, .7], [.62, 0], [.34, -.5], [0, -.84], [-.34, -.5], [-.62, 0]], p = (i, far, out = 1) => V(x + line[i % 7][0] * k * out, y + line[i % 7][1] * k * out, z + far); for (let i = 0; i < 7; i++) { m.tri(V(x, y, z + .14), p(i + 1, .04), p(i, .04), "SMOOTH", { colour: one }); m.quad(p(i, 0), p(i + 1, 0), p(i + 1, .04), p(i, .04), "SMOOTH", { colour: IRON }).beam(p(i, .05), p(i + 1, .05), .07 * k, { skin: "SMOOTH", colour: IRON }); } m.beam(V(x, y + .66 * k, z + .13), V(x, y - .7 * k, z + .13), .06, { skin: "SMOOTH", wide: .2 * k, colour: two }).dye(1.1, 1.1, 1.15).rock(x, y + .05 * k, z + .15, .15 * k, "SMOOTH"); }

  const CLOTHS = [[1.15, 1.08, .9], [1, .68, .3], [.55, .6, .32], [.78, .38, .24], [.7, .68, .64]], RUNE = [1.5, 1.2, 2.6];
  const SEA = {
    PATCHWORK_MAST(m) {
      m.dye(.9); ring(10, a => m.rock(Math.sin(a) * .9, .1, Math.cos(a) * .9, .32, "STONE")); m.dye(...OAK).log(0, 0, .2, -.3, 7.2, { n: 9 }); m.beam(V(-2.2, 6, .2), V(2.2, 6.3, .2), .2); const on = (s, t) => V(-2.05 + s * 4.1, 5.95 + s * .3 - t * (3.5 + Math.sin(s * 3.14) * .2), .28 + Math.sin(t * 3.14) * .7 * (.5 + Math.sin(s * 3.14) * .5));
      for (let i = 0; i < 5; i++) for (let j = 0; j < 4; j++) { const tone = CLOTHS[(i * 3 + j * 2 + i * j % 2) % 5], c = [on(i / 5, (j + 1) / 4), on((i + 1) / 5, (j + 1) / 4), on((i + 1) / 5, j / 4), on(i / 5, j / 4)]; m.quad(...c, "SMOOTH", { colour: tone }).quad(c[1], c[0], c[3], c[2], "SMOOTH", { colour: tone.map(t => t * .6) }); } m.dye(1, .84, .58); for (const s of SIDES) m.beam(V(0, 7, 0), V(s * 2.15, 6.15 + s * .15, .2), .035).beam(on(s > 0 ? 1 : 0, 1), V(s * 1.7, 0, .8), .035);
    },
    /** The wind sings in the hole of this stone. */
    HUMMING_STONE(m) { const tone = [.86, .82, .95]; for (const s of SIDES) m.turn(0).dye(...tone).beam(V(s * .44, -.4, 0), V(s * .5, 2, 0), .7, { skin: "STONE", wide: .46, rough: .1 }); m.beam(V(0, -.4, 0), V(0, 1.45, 0), .66, { skin: "STONE", wide: .7, colour: tone }); arc(m, 0, Math.PI, 5, a => circle(0, 2, .5, a), .5, tone, "STONE"); m.dye(...RUNE); const line = [[-.5, .7], [-.28, 1], [0, .66], [.28, 1], [.5, .7]]; for (let i = 0; i < 4; i++) m.beam(V(...line[i], .38), V(...line[i + 1], .38), .06, { skin: "SMOOTH", colour: RUNE }); for (const x of [-.3, 0, .3]) m.rock(x, .4, .37, .05, "SMOOTH"); },
    SNAIL_SHELL(m) {
      const warm = [1, .58, .34], pale = [1.3, 1.08, .76], turns = 30, place = i => { const k = .88 ** (i / 2.2), a = -1.75 - i * .42; return V(-.35 + Math.cos(a) * 1.15 * k, 1.85 + Math.sin(a) * 1.15 * k, .5 - k * .5); }; for (let i = 0; i < turns; i++) { const k = .88 ** (i / 2.2), p = place(i); m.dye(...(i % 3 ? warm : pale)); const size = .92 * k, n = 9; const at = (j, q) => { const b = j / n * 6.2832, next = place(i + q), out = V(next.x + .35, next.y - 1.85, 0).normalize(); return next.clone().addScaledVector(out, Math.cos(b) * size * (1 - q * .05)).add(V(0, 0, Math.sin(b) * size * (1 - q * .05))); }; for (let j = 0; j < n; j++) m.quad(at(j + 1, 0), at(j, 0), at(j, 1), at(j + 1, 1), "SMOOTH").quad(at(j, 0), at(j + 1, 0), at(j + 1, 1), at(j, 1), "SMOOTH", { dark: [.5, .5] }); }
      m.dye(...pale.map(c => c * .85)).beam(V(-.3, .55, .1), V(1.1, .6, .4), 1.5, { skin: "SMOOTH", wide: 1.6, rough: .05 }).beam(V(1.1, .6, .4), V(2.1, .5, .6), 1.5, { skin: "SMOOTH", wide: 1.6, rough: .05, end: .75 }); m.box(1, 0, 1.15, 1.6, 1.25, 1.32, "PLANKS", { colour: [.55, .38, .24] }); m.dye(...GOLD).rock(1.5, .65, 1.35, .05, "SMOOTH"); m.pane(.2, .75, .98, .55, 1.1, 1.14); for (const [x, z] of [[1.3, 1.9], [1.8, 2.1], [2.2, 1.7]]) m.dye(.9).rock(x, .02, z, .2, "STONE", .4); m.vent(-.3, 3.9, 0, .7);
    },
    LETTER_TREE(m, { season }) {
      m.dye(...BARK).lathe(0, 0, [[.7, -.3], [.44, .4], [.34, 1.8], [.3, 2.6]], 9, "BEAM", { rough: .14 }); const tips = [[-2, 3.5, .3], [-1.2, 4.4, -.8], [-.1, 4.9, .3], [1, 4.5, .9], [2, 3.6, -.3], [1.3, 3.2, 1.3], [-1.2, 3.1, 1.3]]; for (const [x, y, z] of tips) { m.dye(...BARK).beam(V(0, 2.2, 0), V(x * .5, y * .8, z * .5), .26, { end: .7 }).beam(V(x * .5, y * .8, z * .5), V(x, y, z), .18, { end: .4 }); bush(m, x, y - .3, z, 1.05, .8, LEAF[season], 120, .13); }
      tips.forEach(([x, y, z], i) => { const low = y - .9 - i % 3 * .2, lx = x * 1.02, lz = z + .9; m.dye(1, .85, .6).beam(V(lx, y - .2, lz), V(lx, low, lz), .02); m.box(lx - .22, low - .3, lz - .015, lx + .22, low, lz + .015, "SMOOTH", { colour: [1.4, 1.28, 1] }).box(lx - .05, low - .2, lz, lx + .05, low - .1, lz + .03, "SMOOTH", { colour: [.8, .16, .1] }); });
      m.dye(...OAK).log(1.7, 1.9, .07, -.2, 1, { n: 6 }); m.box(1.4, .95, 1.7, 2, 1.4, 2.1, "PLANKS", { colour: [.8, .44, .26] }); for (const s of SIDES) m.beam(V(1.7 + s * .02, 1.62, 1.9), V(1.7 + s * .38, 1.38, 1.9), .05, { skin: "PLANKS", wide: .5 });
    }
  };
  const hover = (show, x, y, now, p) => show.person(`stag ${p.id}`, "WHITE_STAG", x, y, { turn: .4, clip: "STAND", up: 1.1 });
  add(EVENTS, { STAR_GLOBE: { isStyled: true }, WHITE_STAG: { isStyled: true, live: hover, spark: [2, [.8, .9, 1], 2] }, LANTERN_ARCH: { lamp: [3.8, 8] }, TROPHY_OF_LANCES: { isStyled: true } });
  add(SEA, { HUMMING_STONE: { spark: [1.9, [.7, .55, 1], 2] }, LETTER_TREE: { isGreen: true } });
}
