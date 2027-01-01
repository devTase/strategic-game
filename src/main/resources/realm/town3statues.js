"use strict";
/* The ornaments with water, light and carved stone in 3D, and the ones where people sit and meet. */
{
  const { V, Charms: { add, ring, bush, LEAF } } = Town3, { Things, SIDES, OAK, DARK_OAK } = Town3.parts;
  const STONE = [1, .96, .9], PALE = [1.25, 1.2, 1.1], BRONZE = [.42, .5, .4], IRON = [.17, .16, .16], GOLD = [1.5, 1.02, .34], HOT = [6, 2.4, .5];
  const water = (m, x, z, r, y, isIce) => m.dye(...(isIce ? [1.1, 1.25, 1.35] : [.22, .36, .42])).lathe(x, z, [[r, y], [0, y + .02]], 22, "SLATE", { isFlat: true });
  const drum = (m, line, n = 14, tone = STONE) => m.dye(...tone).lathe(0, 0, line, n, "STONE", { rough: .01 });
  /** The water that falls from the edge of a bowl. */
  const falls = (m, r, high, low, n = 9) => { m.dye(1, 1.15, 1.2); ring(n, a => m.beam(V(Math.sin(a) * r, high, Math.cos(a) * r), V(Math.sin(a) * r * 1.22, low, Math.cos(a) * r * 1.22), .05, { skin: "SMOOTH", end: 1.7 })); };

  // --- Statues

  /** A person of stone or bronze on a base. {@code high} is the top of the base. */
  function figure(m, high, tone, k, hold) {
    const skin = "SMOOTH", at = (x, y, z) => V(x * k, high + y * k, z * k), part = (r, y) => [r * k, high + y * k]; m.dye(...tone);
    for (const s of SIDES) m.beam(at(s * .12, 0, s * .06), at(s * .1, .95, 0), .19 * k, { skin, rough: .05, colour: tone }); m.lathe(0, 0, [part(.34, .42), part(.27, .8), part(.19, 1.02), part(.25, 1.35), part(.22, 1.5), part(.08, 1.56)], 12, skin, { dark: y => .7 + .3 * (y - high) / k });
    m.lathe(0, 0, [part(.07, 1.5), part(.13, 1.62), part(.135, 1.74), part(.08, 1.85), part(0, 1.88)], 10, skin); m.quad(at(-.32, .15, -.3), at(.32, .15, -.3), at(.2, 1.48, -.12), at(-.2, 1.48, -.12), skin, { colour: tone.map(c => c * .8), rows: 3 }).quad(at(.32, .15, -.3), at(-.32, .15, -.3), at(-.2, 1.48, -.12), at(.2, 1.48, -.12), skin, { colour: tone.map(c => c * .7) }); hold(at);
  }
  const arm = (m, at, tone, k, from, elbow, hand) => m.beam(at(...from), at(...elbow), .13 * k, { skin: "SMOOTH", colour: tone, rough: .04 }).beam(at(...elbow), at(...hand), .11 * k, { skin: "SMOOTH", colour: tone, rough: .04 });
  function plinth(m, step, half, high) { const skin = step > 1 ? "STONE" : "RUBBLE"; m.box(-half * 1.25, -.5, -half * 1.25, half * 1.25, .28, half * 1.25, skin, { colour: STONE.map(c => c * .86), dark: [.6, 1] }).box(-half, .28, -half, half, high - .14, half, skin, { colour: STONE, dark: [.75, 1] }).box(-half * 1.12, high - .16, -half * 1.12, half * 1.12, high, half * 1.12, skin, { colour: PALE }); }

  const WATER = {
    VILLAGE_FOUNTAIN(m, { step, season }) {
      const ice = season === "WINTER"; m.dye(...STONE).lathe(0, 0, [[2.25, -.5], [2.2, .18], [1.95, .2], [1.95, .75], [2.02, .86], [1.68, .88], [1.66, .4], [0, .4]], step > 2 ? 8 : 20, step > 1 ? "STONE" : "RUBBLE", { rough: .012, dark: y => .65 + .4 * Math.min(1, y + .3) });
      water(m, 0, 0, 1.7, .66, ice); drum(m, [[.36, .3], [.26, .8], [.2, 1.7], [.34, 1.95], [.95, 2.15], [1, 2.3], [.84, 2.28], [0, 2.2]]); water(m, 0, 0, .86, 2.24, ice); drum(m, [[.14, 2.2], [.1, 2.7], [.24, 2.86], [.1, 3.06], [0, 3.1]], 10); if (!ice) { falls(m, .98, 2.24, .7); m.dye(1, 1.15, 1.2); ring(6, a => m.beam(V(0, 3.02, 0), V(Math.sin(a) * .4, 2.3, Math.cos(a) * .4), .04, { skin: "SMOOTH" })); }
    },
    FOUNDERS_STATUE(m, { step }) { plinth(m, step, .62, 1.5); const k = 1.15; figure(m, 1.5, BRONZE, k, at => { arm(m, at, BRONZE, k, [.22, 1.4, 0], [.42, 1.2, .1], [.44, 1.32, .4]); arm(m, at, BRONZE, k, [-.22, 1.4, 0], [-.42, 1.12, .05], [-.46, .95, .28]); m.beam(at(-.46, 0, .3), at(-.46, 2, .3), .06, { skin: "SMOOTH", colour: BRONZE }); }); m.dye(...GOLD).box(-.34, .7, .62, .34, 1, .66, "SMOOTH"); },
    SWAN_POND(m, { season }) {
      const ice = season === "WINTER"; m.dye(.92); ring(19, (a, i) => m.rock(Math.sin(a) * 2.15, .04, Math.cos(a) * 2.1, .27 + i * 5 % 4 * .05, "STONE")); m.dye(.5, .42, .34).lathe(0, 0, [[2.2, -.4], [2.1, .08], [0, .04]], 20, "SOIL"); water(m, 0, 0, 2, .1, ice);
      for (const [x, z] of [[-1.7, -1.3], [1.8, -1], [1.3, 1.7]]) for (let i = 0; i < 9; i++) m.dye(.45, .52, .2).beam(V(x + m.random() * .5, 0, z + m.random() * .5), V(x + m.random() * .6, .8 + m.random() * .7, z + m.random() * .6), .04, { end: .5 }); if (ice) return; swan(m, -.5, .3, .5); swan(m, .7, -.5, 2.4); for (const [x, z] of [[1.1, .7], [-1.2, -.6], [.2, 1.3]]) m.dye(.24, .4, .14).lathe(x, z, [[.26, .12], [0, .14]], 9, "SMOOTH", { isFlat: true });
    },
    KINGS_FOUNTAIN(m, { season }) {
      const ice = season === "WINTER"; drum(m, [[2.4, -.5], [2.35, .25], [2.05, .28], [2.05, .85], [2.16, 1], [1.8, 1.02], [1.78, .4], [0, .4]], 8, PALE); water(m, 0, 0, 1.84, .8, ice); drum(m, [[.6, .3], [.4, .8], [.34, 1.5], [1.35, 1.85], [1.4, 2.02], [1.2, 2], [0, 1.9]], 16, PALE); water(m, 0, 0, 1.24, 1.95, ice);
      drum(m, [[.24, 1.9], [.2, 2.6], [.7, 2.85], [.74, 3], [.6, 2.98], [0, 2.9]], 14, PALE); if (!ice) { falls(m, 1.36, 1.98, .84, 12); falls(m, .72, 2.96, 1.98, 8); } m.dye(...GOLD).lathe(0, 0, [[.12, 2.9], [.1, 3.3], [.3, 3.4], [.34, 3.6], [.27, 3.6], [.24, 3.44], [0, 3.42]], 12, "SMOOTH"); ring(6, a => m.beam(V(Math.sin(a) * .31, 3.58, Math.cos(a) * .31), V(Math.sin(a) * .36, 3.95, Math.cos(a) * .36), .1, { skin: "SMOOTH", end: .2 }));
    },
    CHAMPIONS_STATUE(m, { step }) { const k = 1.3, tone = [1.2, .86, .34]; plinth(m, step, .66, 1.7); figure(m, 1.7, tone, k, at => { arm(m, at, tone, k, [.22, 1.4, 0], [.46, 1.62, .05], [.5, 1.98, .1]); m.beam(at(.5, 1.9, .1), at(.56, 2.95, .14), .07 * k, { skin: "SMOOTH", wide: .13, colour: [1.4, 1.38, 1.3], end: .3 }).beam(at(.36, 2.02, .1), at(.66, 2.02, .1), .06, { skin: "SMOOTH", colour: tone }); arm(m, at, tone, k, [-.22, 1.4, 0], [-.42, 1.15, .1], [-.3, 1.05, .34]); m.turn(0).dye(...tone.map(c => c * .85)); const c = at(-.3, 1, .42); for (let i = 0; i < 2; i++) m.rock(c.x, c.y, c.z, .42 - i * .24, "SMOOTH", 1.15); }); },
    /** The foot of a titan went deep into the land, and the rain stays in it. */
    TITANS_FOOTPRINT(m, { season }) {
      const ice = season === "WINTER", pool = (x, z, rx, rz) => { m.dye(.5, .42, .33); ring(Math.ceil(rx * 5), a => m.rock(x + Math.sin(a) * rx, -.02, z + Math.cos(a) * rz, .42, "SOIL", .55)); m.dye(...(ice ? [1.1, 1.25, 1.35] : [.2, .32, .36])); const n = 16; for (let i = 0; i < n; i++) { const p = k => V(x + Math.sin(k / n * 6.2832) * rx, .1, z + Math.cos(k / n * 6.2832) * rz); m.tri(V(x, .1, z), p(i), p(i + 1), "SLATE"); } };
      pool(0, .9, 1.45, 2.1); for (const [x, z, r] of [[-1.5, -1.9, .48], [-.6, -2.5, .56], [.45, -2.6, .6], [1.5, -2.1, .72]]) pool(x, z, r, r * 1.1); for (const [x, z] of [[-2.6, 1.8], [2.5, 2.4], [2.8, -.6]]) bush(m, x, 0, z, .45, .4, LEAF[season], 50, .1);
    }
  };
  function swan(m, x, z, turn) { const c = Math.cos(turn), s = Math.sin(turn), at = (f, y, r = 0) => V(x + s * f + c * r, y, z + c * f - s * r); m.dye(1.7, 1.68, 1.6); const b = at(0, .22); m.rock(b.x, b.y, b.z, .36, "SMOOTH", .62); m.beam(at(-.2, .3), at(-.52, .46), .2, { skin: "SMOOTH", end: .2 }).beam(at(.26, .25), at(.44, .6), .11, { skin: "SMOOTH" }).beam(at(.44, .58), at(.36, .88), .09, { skin: "SMOOTH" }).beam(at(.34, .88), at(.52, .84), .11, { skin: "SMOOTH" }); m.dye(1.2, .5, .12).beam(at(.52, .84), at(.66, .8), .06, { skin: "SMOOTH", end: .4 }); }

  // --- Lights

  const LIGHTS = {
    STREET_LANTERN(m, { step }) {
      if (step > 1) { drum(m, [[.34, -.3], [.3, .3], [.16, .45]], 8); m.dye(...IRON).lathe(0, 0, [[.1, .4], [.07, 2.9]], 8, "SMOOTH"); } else m.dye(...OAK).log(0, 0, .1, -.3, 3.1, { n: 7 });
      m.dye(...IRON).beam(V(0, 2.9, 0), V(.62, 3.1, 0), .07, { skin: "SMOOTH" }).beam(V(.56, 3.08, 0), V(.56, 2.86, 0), .03, { skin: "SMOOTH" }); m.pane(.42, 2.4, -.14, .7, 2.78, .14); m.dye(...IRON).lathe(.56, 0, [[.24, 2.78], [.05, 2.96], [0, 2.97]], 4, "SMOOTH").lathe(.56, 0, [[.2, 2.36], [.2, 2.42], [0, 2.42]], 4, "SMOOTH");
      m.dye(1.6, 1.05, .4).rock(.56, 2.56, .02, .1, "SMOOTH");
    },
    TOWN_FLAG(m) { m.dye(.9); ring(6, a => m.rock(Math.sin(a) * .35, .05, Math.cos(a) * .35, .22, "STONE")); Things.banner(m, 0, 0, 5.2, 0); },
    RIBBON_POLE(m) { m.dye(.8, .66, .5).log(0, 0, .13, -.3, 7.2, { n: 8 }); ring(10, (a, i) => { m.cloth = i % 2 + 1; m.dye(1).beam(V(0, 7, 0), V(Math.sin(a) * 1.5, 3.8, Math.cos(a) * 1.5), .05, { wide: .15 }).beam(V(Math.sin(a) * 1.5, 3.8, Math.cos(a) * 1.5), V(Math.sin(a + .2) * 2.1, .6, Math.cos(a + .2) * 2.1), .05, { wide: .15 }); m.cloth = 0; }); m.dye(.3, .4, .14).lathe(0, 0, [[.5, 6.9], [.62, 7.02], [.5, 7.14], [.38, 7.02], [.5, 6.9]], 14, "THATCH", { rough: .1 }); },
    MOON_ARCH(m) {
      for (const s of SIDES) m.dye(...PALE).lathe(s * 1.75, 0, [[.5, -.4], [.46, .4], [.3, .55], [.27, 2.6], [.4, 2.75], [.4, 2.95]], 10, "STONE"); const n = 12, p = i => V(-Math.cos(i / n * Math.PI) * 1.75, 2.85 + Math.sin(i / n * Math.PI) * 1.75, 0); for (let i = 0; i < n; i++) m.beam(p(i), p(i + 1), .46, { skin: "STONE", colour: PALE, rough: .03 });
      const c = V(0, 3.55, 0); for (let i = 0; i < 9; i++) { const a = b => V(c.x + Math.cos(b) * .62, c.y + Math.sin(b) * .62, 0), b = 1.1 + i * .47; m.beam(a(b), a(b + .5), .09 + Math.sin((i + .5) / 9 * Math.PI) * .2, { skin: "SMOOTH", colour: [1.5, 2, 2.6], rough: 0 }); } m.dye(...IRON).beam(V(0, 4.5, 0), V(0, 4.1, 0), .05, { skin: "SMOOTH" });
    },
    EVERBURNING_BRAZIER(m) { drum(m, [[.8, -.4], [.74, .3], [.42, .45], [.32, 1.2], [.46, 1.35]], 8); m.dye(...IRON).lathe(0, 0, [[.3, 1.3], [.68, 1.65], [.8, 2], [.7, 2], [.5, 1.75], [0, 1.7]], 12, "SMOOTH"); ring(6, a => m.beam(V(Math.sin(a) * .76, 1.9, Math.cos(a) * .76), V(Math.sin(a) * .95, 2.3, Math.cos(a) * .95), .07, { skin: "SMOOTH", end: .2 })); m.dye(...HOT).rock(0, 1.9, 0, .4, "SMOOTH", .5); m.vent(0, 2, 0, 1.25, 1); }
  };

  // --- Places to sit and to meet

  const YARDS = {
    WOODEN_BENCH(m) { for (const s of SIDES) m.dye(...DARK_OAK).box(s * .8 - .08, -.2, -.25, s * .8 + .08, .48, .28, "PLANKS").beam(V(s * .8, .4, -.22), V(s * .8, 1.05, -.4), .09); for (let i = 0; i < 3; i++) m.box(-1.05, .48, -.25 + i * .18, 1.05, .54, -.09 + i * .18, "PLANKS", { colour: [.85, .7, .5] }); for (const y of [.72, .92]) m.beam(V(-1.05, y, -.32 - (y - .7) * .3), V(1.05, y, -.32 - (y - .7) * .3), .05, { skin: "PLANKS", wide: .15, colour: [.85, .7, .5] }); },
    BIRDHOUSE(m) { m.dye(...OAK).log(0, 0, .08, -.3, 2.5, { n: 6 }); m.box(-.32, 2.45, -.3, .32, 3, .3, "PLANKS", { colour: [.95, .78, .56] }); for (const s of SIDES) m.slope(s, .85, [0, 3.35], [.48, 2.92], "SHINGLES", { thick: .05, sag: 0, columns: 4, rows: 2, colour: [.7, .5, .4] }); m.tri(V(-.32, 3, .3), V(.32, 3, .3), V(0, 3.3, .3), "PLANKS"); m.box(-.09, 2.66, .28, .09, 2.84, .315, "SMOOTH", { colour: [.03, .03, .03] }); m.dye(...OAK).beam(V(0, 2.56, .28), V(0, 2.56, .52), .04); m.dye(.8, .3, .16).rock(0, 2.68, .46, .09, "SMOOTH"); },
    /** A trunk with faces of animals, one above the other. */
    STORY_POLE(m) {
      m.dye(.78, .6, .44).log(0, 0, .46, -.3, 5, { n: 10 }); const tones = [[.5, .26, .18], [.34, .38, .36], [.62, .5, .3]]; for (let i = 0; i < 3; i++) { const y = .7 + i * 1.5; m.dye(...tones[i]).lathe(0, 0, [[.48, y - .2], [.55, y + .2], [.55, y + .8], [.48, y + 1.1]], 10, "PLANKS"); for (const s of SIDES) { m.box(s * .2 - .11, y + .52, .46, s * .2 + .11, y + .64, .56, "PLANKS", { colour: [.1, .07, .05] }); m.dye(.5, .36, .24).beam(V(s * .05, y + .7, .55), V(s * .36, y + .8, .5), .13, { skin: "PLANKS" }); } m.dye(.6, .46, .32).beam(V(0, y + .48, .5), V(0, y + .26, .85), .2, { skin: "PLANKS", end: .4 }); m.box(-.28, y - .06, .46, .28, y + .08, .57, "SMOOTH", { colour: [.1, .05, .04] }); }
      for (const s of SIDES) m.dye(.6, .2, .12).beam(V(s * .4, 4.4, 0), V(s * 1.5, 4.9, -.1), .1, { skin: "PLANKS", wide: .6, end: .6 });
    },
    MUSIC_PAVILION(m, { step }) {
      m.dye(...STONE).lathe(0, 0, [[3.3, -.5], [3.25, .55], [3.05, .6], [0, .62]], 8, step > 1 ? "STONE" : "RUBBLE", { dark: y => .7 + .4 * Math.max(0, y) }); m.dye(.9, .74, .54).lathe(0, 0, [[2.95, .63], [0, .66]], 8, "PLANKS", { isFlat: true }); const skin = ["THATCH", "SHINGLES", "SHINGLES", "SLATE", "SLATE"][step], tone = skin === "THATCH" ? [1.05, .87, .58] : [.9, .8, .72];
      ring(8, a => { const x = Math.sin(a) * 2.65, z = Math.cos(a) * 2.65, x2 = Math.sin(a + .785) * 2.65, z2 = Math.cos(a + .785) * 2.65; m.dye(...OAK).log(x, z, .12, .6, 3.7, { n: 7 }); m.beam(V(x, 3.6, z), V(x2, 3.6, z2), .2); if (a > .1) m.beam(V(x, 1.4, z), V(x2, 1.4, z2), .08); }); m.dye(...tone).lathe(0, 0, [[3.3, 3.45], [3.34, 3.6], [1.7, 4.7], [.5, 5.9], [.06, 6.4]], 8, skin, { dark: y => .7 + .1 * (y - 3) }); m.dye(...GOLD).rock(0, 6.5, 0, .17, "SMOOTH", 1.2);
      m.dye(.5, .26, .12).lathe(-.6, -.5, [[.34, .7], [.38, 1], [.34, 1.3], [0, 1.32]], 10, "PLANKS"); m.dye(.6, .34, .16).beam(V(.7, .75, -.4), V(.55, 1.9, -.6), .34, { skin: "PLANKS", wide: .5, end: .4 }); for (const s of SIDES) m.box(s * 1.3 - .4, .66, .5, s * 1.3 + .4, 1.1, .9, "PLANKS", { colour: [.7, .56, .42] });
    },
    FINDERS_CAIRN(m) { m.dye(.95); for (let row = 0; row < 7; row++) { const r = .78 - row * .1, n = Math.max(1, 8 - row); for (let i = 0; i < n; i++) { const a = (i + row * .5) / n * 6.283; m.rock(row === 6 ? 0 : Math.sin(a) * r, .15 + row * .3, row === 6 ? 0 : Math.cos(a) * r, .3 - row * .014, "STONE", .7); } } m.dye(.5, 1.5, 1.7).lathe(0, 0, [[.03, 2.1], [.17, 2.35], [.13, 2.6], [0, 2.85]], 6, "SMOOTH"); }
  };
  add(WATER, { VILLAGE_FOUNTAIN: { isGreen: true, isStyled: true }, FOUNDERS_STATUE: { isStyled: true }, SWAN_POND: { isGreen: true }, KINGS_FOUNTAIN: { isGreen: true }, CHAMPIONS_STATUE: { isStyled: true }, TITANS_FOOTPRINT: { isGreen: true } });
  add(LIGHTS, { STREET_LANTERN: { isStyled: true, lamp: [2.6, 4.5] }, MOON_ARCH: { lamp: [3.5, 5], spark: [3.4, [.55, .75, 1], 3] }, EVERBURNING_BRAZIER: { lamp: [2.2, 7] } });
  add(YARDS, { MUSIC_PAVILION: { isStyled: true, lamp: [2.4, 7] }, FINDERS_CAIRN: { spark: [2.4, [.3, .9, 1], 1] } });
  Object.assign(Town3.Charms, { figure, plinth, tones: { STONE, PALE, BRONZE, IRON, GOLD } });
}
