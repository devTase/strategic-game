"use strict";
/* The ornaments of the town in 3D: where they stand, the one in the hand of the player, and the ways and gardens. town3statues.js and town3far.js have the other forms. */
{
  const { V, guests, many } = Town3, { Things, SIDES } = Town3.parts, { METRE } = War3;
  /** Half of a tile, in metres. {@code EDGE} is a little more, so two pieces of a way have no gap. */
  const HALF = 1.25, EDGE = 1.27, WIDE = .92, TAU = Math.PI * 2;
  /** The side that the camera sees when the 3D view starts. */
  const FRONT = Math.PI / 4;
  const TINTS = { free: "rgb(120 200 90 / .42)", taken: "rgb(214 60 40 / .5)", way: "rgb(255 196 90 / .6)", air: "rgb(244 234 208 / .2)" };
  const FORMS = new Map(), ring = (n, act) => { for (let i = 0; i < n; i++) act(i / n * TAU, i); };
  /**
   * Adds forms. Each one gets the mason and its look: the style of the age, the season and the neighbours.
   * {@code isGreen} changes with the season, {@code isStyled} with the age, {@code lamp} is the height and the size of its light
   * in the red night, and {@code spark} the height, the colour and how many lights go up in one second.
   */
  const add = (forms, rules = {}) => { for (const [id, form] of Object.entries(forms)) FORMS.set(id, { form, turn: FRONT, ...rules[id] }); };

  // --- On the map

  const lookOf = (rule, x, y, more) => ({ step: Art.styleOf(Realm.state.age), season: Ground.season, mask: Ornaments.mask(rule, x, y, more) });
  function keyOf(id, { isGreen, isStyled }, { step, season, mask }) { return `charm ${id} ${isStyled ? step : ""} ${isGreen ? season : ""} ${mask}`; }
  guests.still.push(show => {
    const isDark = Realm.state.siege.isNight;
    for (const p of Ornaments.all()) {
      const one = FORMS.get(p.charm), look = lookOf(p.rule, p.x, p.y), x = p.x + p.size / 2, y = p.y + p.size / 2; show.stand(keyOf(p.charm, one, look), m => one.form(m, look), x, y, { thing: p, owner: 0, turn: one.turn });
      if (isDark && one.lamp) show.vent(x, y, one.lamp[0], one.lamp[1] * METRE, 4, p.seed / 97);
    }
  });
  guests.moving.push((show, now, seconds) => {
    for (const p of Ornaments.all()) { const { spark, live } = FORMS.get(p.charm), x = p.x + p.size / 2, y = p.y + p.size / 2; live?.(show, x, y, now, p); if (spark) for (let n = many(seconds, spark[2]); n > 0; n--) show.spark(x + (Math.random() - .5) * p.size * .7, y + (Math.random() - .5) * p.size * .7, spark[0], spark[1], .35, [Math.random() - .5, 2, Math.random() - .5]); }
    const hand = Ornaments.inHand(); if (!hand) return;
    for (const [x, y] of hand.forms) { const one = FORMS.get(hand.rule.id), look = lookOf(hand.rule, x, y, hand.more), { size } = hand.rule; show.move(keyOf(hand.rule.id, one, look), m => one.form(m, look), x + size / 2, y + size / 2, { owner: 0, turn: one.turn, up: .04 }); }
  });
  /** The ring around the chosen one, and the tiles below the hand. */
  guests.marks.push(marks => {
    const chosen = Ornaments.chosen(), hand = Ornaments.inHand(); if (chosen) { marks.square(chosen.x, chosen.y, chosen.size); marks.line("#f0cf62", 1.8); } if (!hand) return;
    for (const [x, y, kind] of hand.tiles) { marks.square(x, y, 1); marks.g.fillStyle = TINTS[kind]; marks.g.fill(); }
    if (!hand.tag?.text) return; const { text, isPoor } = hand.tag, { g } = marks, [x, y] = marks.lens.spot(...hand.tag.at, 2.4 * METRE); g.font = "600 14px Georgia, serif"; g.textAlign = "center"; g.textBaseline = "middle"; const wide = g.measureText(text).width + 18;
    g.fillStyle = "rgb(20 21 24 / .9)"; g.beginPath(); g.roundRect(x - wide / 2, y - 12, wide, 24, 4); g.fill(); g.fillStyle = isPoor ? "#ff8a6c" : "#f4ead0"; g.fillText(text, x, y + .5);
  });

  /** A small round thing with few corners, because a town has thousands of them: a stone of a road or a flower. */
  function pebble(m, x, y, z, r, high, skin = "STONE") { m.lathe(x, z, [[r, y - high], [r * .82, y + high * .6], [0, y + high]], 6, skin, { rough: .12 }); }

  // --- Ways

  const has = (mask, u, v) => Boolean(mask & 1 << Art.SIDES.findIndex(([a, b]) => a === u && b === v)), STRAIGHT = [[1, 0], [-1, 0], [0, 1], [0, -1]];
  /** The flat pieces of a way: its middle, an arm to each neighbour, and the corners between them, as [x0, z0, x1, z1]. */
  function pieces(mask, half = WIDE) {
    const list = [[-half, -half, half, half]], arm = c => c ? [Math.min(c * half, c * EDGE), Math.max(c * half, c * EDGE)] : [-half, half];
    for (const [u, v] of Art.SIDES) if (has(mask, u, v) && (!u || !v || has(mask, u, 0) && has(mask, 0, v))) { const [x0, x1] = arm(u), [z0, z1] = arm(v); list.push([x0, z0, x1, z1]); } return list;
  }
  /** The corners where a way goes on without a neighbour beside it. */
  const slants = mask => Art.SIDES.filter(([u, v]) => u && v && has(mask, u, v) && !has(mask, u, 0) && !has(mask, 0, v));
  const isOn = (list, x, z) => list.some(([a, b, c, d]) => x > a && x < c && z > b && z < d);
  function bed(m, mask, skin, colour, high, half = WIDE) { for (const [a, b, c, d] of pieces(mask, half)) m.box(a, -.6, b, c, high, d, skin, { colour, dark: [.6, 1] }); for (const [u, v] of slants(mask)) m.beam(V(u * .3, high - .16, v * .3), V(u * 1.5, high - .16, v * 1.5), .3, { skin, wide: half * 1.3, colour, rough: 0 }); }
  const spread = (m, mask, count, act) => { const list = pieces(mask); for (let i = 0; i < count; i++) { const x = (m.random() - .5) * 2.5, z = (m.random() - .5) * 2.5; if (isOn(list, x, z)) act(x, z); } };

  const WAYS = {
    GRAVEL_PATH(m, { mask }) { bed(m, mask, "SOIL", [1.25, 1.14, .96], .05); spread(m, mask, 20, (x, z) => pebble(m.dye(.9 + m.random() * .5), x, .05, z, .05 + m.random() * .06, .04)); },
    PLANK_PATH(m, { mask }) {
      const isAcross = has(mask, 0, 1) || has(mask, 0, -1) || !mask, list = pieces(mask); for (const [u, v] of slants(mask)) m.dye(.8, .68, .52).beam(V(u * .5, .05, v * .5), V(u * 1.5, .05, v * 1.5), .12, { skin: "PLANKS", wide: 1.1 });
      for (const [a, b, c, d] of list) for (let t = (isAcross ? b : a) + .01; t < (isAcross ? d : c) - .08; t += .3) { const e = Math.min(t + .27, isAcross ? d : c), tone = .7 + m.random() * .22, about = { colour: [tone, tone * .86, tone * .68] }; if (isAcross) m.box(a, -.3, t, c, .1 + m.random() * .03, e, "PLANKS", about); else m.box(t, -.3, b, e, .1 + m.random() * .03, d, "PLANKS", about); }
    },
    COBBLED_ROAD(m, { mask }) { bed(m, mask, "STONE", [.78, .76, .72], .06, 1.08); spread(m, mask, 34, (x, z) => pebble(m.dye(.95 + m.random() * .3), x, .06, z, .13 + m.random() * .08, .05)); }
  };

  // --- Gardens

  const LEAF = { SPRING: [.27, .37, .13], SUMMER: [.18, .28, .09], AUTUMN: [.42, .3, .1], WINTER: null }, BARK = [.66, .56, .46];
  /** Leaves around a place. In the winter there are only some twigs. */
  function bush(m, x, y, z, wide, tall, tone, count = 90, s = .12) { if (!tone) { ring(6, a => m.dye(...BARK).beam(V(x, y, z), V(x + Math.sin(a) * wide * .8, y + tall * (.6 + m.random() * .5), z + Math.cos(a) * wide * .8), .05, { end: .4 })); return; } m.turn(0, x, y, z); Town3.leaves(m, count, wide, tall, tone, s); m.turn(0); }
  const blossoms = (m, x, y, z, wide, count, tones) => { for (let i = 0; i < count; i++) pebble(m.dye(...tones[i % tones.length]), x + (m.random() - .5) * wide * 2, y + m.random() * .12, z + (m.random() - .5) * wide * 2, .06 + m.random() * .03, .03, "SMOOTH"); };
  const FLOWERS = { SPRING: [[1.5, 1.2, .3], [1.5, 1.45, 1.35], [.8, .45, 1.1]], SUMMER: [[1.2, .16, .12], [1.5, 1.2, .35], [.5, .4, 1.1]], AUTUMN: [[1.2, .5, .12], [.8, .2, .14]] };
  const curb = (m, half, step = .34) => { m.dye(.95, .92, .86); for (let t = -half; t <= half; t += step) for (const s of SIDES) { pebble(m, t, .06, s * half, .18, .12); pebble(m, s * half, .06, t, .18, .12); }; };

  const GARDENS = {
    FLOWER_BED(m, { season }) { curb(m, 1.02); m.box(-1, -.4, -1, 1, .14, 1, "SOIL", { colour: [.62, .52, .42] }); for (const [x, z] of [[-.5, -.5], [.5, -.5], [-.5, .5], [.5, .5], [0, 0]]) bush(m, x, .1, z, .42, .3, LEAF[season], 50, .09); if (FLOWERS[season]) blossoms(m, 0, .36, 0, .85, 46, FLOWERS[season]); },
    CLIPPED_HEDGE(m, { season, mask }) {
      const tone = season === "WINTER" ? [.16, .22, .11] : season === "AUTUMN" ? [.24, .27, .09] : [.13, .23, .08], arms = STRAIGHT.filter(([u, v]) => has(mask, u, v)), list = [[-.42, -.42, .42, .42], ...arms.map(([u, v]) => [u > 0 ? .3 : u < 0 ? -EDGE : -.42, v > 0 ? .3 : v < 0 ? -EDGE : -.42, u < 0 ? -.3 : u > 0 ? EDGE : .42, v < 0 ? -.3 : v > 0 ? EDGE : .42])];
      for (const [a, b, c, d] of list) { m.box(a, -.3, b, c, 1.15, d, "THATCH", { colour: tone, dark: [.45, .8], rows: 2 }); const n = 46 * (c - a) * (d - b) / .7 | 0; for (let i = 0; i < n * 3; i++) leafOn(m, a, b, c, d, tone); }
    },
    HERB_GARDEN(m, { season }) {
      const green = season !== "WINTER"; for (const s of SIDES) { Things.fence(m, -2.3, s * 2.3, 2.3, s * 2.3, .7); } Things.fence(m, -2.3, -2.3, -2.3, 2.3, .7);
      const tones = [[.24, .36, .14], [.3, .32, .34], [.42, .44, .16], [.18, .3, .1], [.34, .28, .36], [.28, .38, .2]]; for (let i = 0; i < 6; i++) { const x = -1.1 + i % 2 * 2.1, z = -1.5 + (i / 2 | 0) * 1.5; m.box(x - .85, -.3, z - .55, x + .85, .32, z + .55, "PLANKS", { colour: [.62, .5, .38] }); m.box(x - .75, .2, z - .45, x + .75, .36, z + .45, "SOIL", { colour: [.55, .46, .38] }); if (green) for (const d of [-.45, 0, .45]) bush(m, x + d, .3, z, .32, .3, tones[i], 36, .08); }
      if (green) blossoms(m, 1, .72, 0, .5, 10, [[.7, .5, 1.1]]);
    },
    BLOSSOM_TREE(m, { season }) {
      const tone = { SPRING: [.95, .62, .68], SUMMER: LEAF.SUMMER, AUTUMN: [.72, .42, .1] }[season]; m.dye(...BARK).lathe(0, 0, [[.34, -.3], [.2, .4], [.15, 1.6], [.12, 2.3]], 8, "BEAM", { rough: .12 });
      for (let i = 0; i < 7; i++) { const a = i * 2.4, tip = V(Math.sin(a) * 1.2, 2.9 + i * .17, Math.cos(a) * 1.2); m.dye(...BARK).beam(V(0, 1.7 + i * .1, 0), tip, .12, { end: .4 }); bush(m, tip.x, tip.y - .35, tip.z, .8, .65, tone, 100, .11); } if (tone) { bush(m, 0, 3.3, 0, 1.1, 1, tone, 150, .11); blossoms(m, 0, .03, 0, 1.1, season === "SUMMER" ? 0 : 24, [tone.map(c => c * 1.3)]); }
    },
    GLOWCAP_RING(m) { m.dye(.5, .55, .4); ring(11, (a, i) => cap(m, Math.sin(a) * 1.8, Math.cos(a) * 1.8, .5 + i * 7 % 5 * .17)); m.rock(0, .1, 0, .6, "STONE"); ring(5, a => cap(m, Math.sin(a) * .7, Math.cos(a) * .7, .3)); }
  };
  /** One leaf on the outer side of a clipped hedge. */
  function leafOn(m, a, b, c, d, tone) {
    const side = m.random() * 5 | 0, u = m.random(), t = m.random(), n = [V(0, 1, 0), V(1, 0, 0), V(-1, 0, 0), V(0, 0, 1), V(0, 0, -1)][side], x = a + (c - a) * u, z = b + (d - b) * t, y = side ? t * 1.15 : 1.15; const p = [V(x, y, z), V(c, y, b + (d - b) * u), V(a, y, b + (d - b) * u), V(x, y, d), V(x, y, b)][side];
    const way = V(m.random() - .5, m.random() - .5, m.random() - .5).cross(n).normalize().multiplyScalar(.08), other = n.clone().cross(way).add(n.clone().multiplyScalar(.05)), k = (.6 + m.random() * .7) * (.6 + y * .4);
    m.twoSided([[-1, -1], [1, -1], [1, 1], [-1, 1]].map(([i, j]) => m.point(p.clone().addScaledVector(way, i).addScaledVector(other, j), n, i * .1, j * .1, "THATCH", tone.map(q => q * k))));
  }
  /** A mushroom that has its own light. */
  function cap(m, x, z, k) { m.dye(1.3, 1.25, 1.05).lathe(x, z, [[.13 * k, -.1], [.1 * k, .5 * k], [.12 * k, .8 * k]], 7, "SMOOTH"); m.dye(.5, 1.9, 1.7).lathe(x, z, [[.42 * k, .72 * k], [.44 * k, .82 * k], [.3 * k, 1.05 * k], [0, 1.16 * k]], 10, "SMOOTH", { dark: y => .45 + .6 * (y / k - .7) }); }

  const flat = { turn: 0 };
  add(WAYS, { GRAVEL_PATH: flat, PLANK_PATH: flat, COBBLED_ROAD: flat });
  add(GARDENS, { FLOWER_BED: { turn: 0, isGreen: true }, CLIPPED_HEDGE: { turn: 0, isGreen: true }, HERB_GARDEN: { turn: 0, isGreen: true }, BLOSSOM_TREE: { isGreen: true }, GLOWCAP_RING: { lamp: [.8, 4], spark: [.6, [.2, 1, .85], 4] } });
  Object.assign(Town3, { Charms: { add, FORMS, ring, bush, cap, blossoms, LEAF, BARK, HALF } });
}
