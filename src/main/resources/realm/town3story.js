"use strict";
/* The places and the people of the story in 3D: the wax cart, beacons, the toll house, candles, the First Hearth, and Oona on her way. */
{
  const { V, guests, many, Names, works: { hall } } = Town3, { Things, SIDES, OAK, DARK_OAK } = Town3.parts;
  const WAX = [1.75, 1.5, .98], OLD = [1.25, 1.04, .66], STONE = [.82, .79, .74], IRON = [.16, .15, .15], FLAME = [1, .55, .15];

  const ring = (n, act) => { for (let i = 0; i < n; i++) act(i / n * Math.PI * 2, i); };
  const wheel = (m, x, z, r) => { const at = a => V(x, r + Math.sin(a) * r, z + Math.cos(a) * r); m.dye(...DARK_OAK); ring(12, a => m.beam(at(a), at(a + .5236), .1, { rough: .02 })); ring(4, a => m.beam(at(a / 2), at(a / 2 + Math.PI), .06)); };
  /** A candle as thick as an arm. The wax runs down its side. */
  function candle(m, x, z, high, wide = .2) { m.dye(...WAX).lathe(x, z, [[wide * 2.1, 0], [wide * 1.5, .07], [wide, .2], [wide * .96, high], [wide * .6, high - .04], [0, high - .06]], 9, "SMOOTH", { rough: .1, dark: y => .6 + .4 * y / high }); m.dye(...OLD); for (let i = 0; i < 3; i++) m.rock(x + Math.sin(i * 2.1) * wide * .9, high * (.5 + m.random() * .4), z + Math.cos(i * 2.1) * wide * .9, wide * .3, "SMOOTH", 2); m.vent(x, high, z, .24 + wide * .5, 1); }
  const puddle = (m, x, z, wide) => m.dye(...OLD).lathe(x, z, [[wide, -.1], [wide * .97, .06], [wide * .8, .1], [0, .1]], 18, "SMOOTH", { rough: .12, isFlat: true });

  // --- Things

  function cart(m, isOpen) {
    for (const z of [-1, 1]) for (const s of SIDES) wheel(m, s * 1.05, z * 1.1, .6); m.box(-1, .72, -1.9, 1, .86, 1.9, "PLANKS", { colour: [.66, .54, .42] }); m.dye(...OAK).beam(V(0, .7, 1.8), V(0, .3, 3.4), .11); if (isOpen) { puddle(m, .3, .2, .8); m.dye(...WAX).beam(V(-.9, .86, -1.6), V(-1.3, 1.9, -1.9), .16, { skin: "SMOOTH", end: .5 }); return; }
    const bar = (x, z) => m.dye(...WAX).beam(V(x, .8, z), V(x * .97, 2.8, z * .97), .15, { skin: "SMOOTH", rough: .2 }); for (let i = 0; i < 6; i++) for (const s of SIDES) { bar(s * .95, -1.8 + i * .72); if (i && i < 5) bar(-.95 + i * .38, s * 1.8); }
    m.dye(...OLD).box(-1.12, 2.75, -1.98, 1.12, 2.98, 1.98, "SMOOTH", { rows: 2 }); for (let i = 0; i < 12; i++) m.dye(...WAX).beam(V(-1.1 + i % 4 * .73, 2.8, i < 6 ? 1.98 : -1.98), V(-1.1 + i % 4 * .73, 2.3 - m.random() * .3, i < 6 ? 1.98 : -1.98), .12, { skin: "SMOOTH", end: .3 });
  }
  function beacon(m, isLit) {
    m.dye(...STONE).lathe(0, 0, [[1.7, -.5], [1.55, .6], [1.3, .9], [0, .92]], 11, "RUBBLE", { rough: .07, dark: y => .7 + .3 * y }); m.dye(...IRON); ring(4, a => m.beam(V(Math.sin(a) * 1.05, .8, Math.cos(a) * 1.05), V(Math.sin(a) * .5, 2.5, Math.cos(a) * .5), .11, { skin: "SMOOTH" }).beam(V(Math.sin(a) * .5, 2.4, Math.cos(a) * .5), V(Math.sin(a) * .95, 3.3, Math.cos(a) * .95), .1, { skin: "SMOOTH" }));
    for (const [r, y] of [[.55, 2.5], [.92, 3.2]]) ring(10, a => m.beam(V(Math.sin(a) * r, y, Math.cos(a) * r), V(Math.sin(a + .628) * r, y, Math.cos(a + .628) * r), .09, { skin: "SMOOTH", rough: 0 })); m.dye(...(isLit ? [.2, .15, .12] : [.75, .6, .45])); for (let i = 0; i < 9; i++) { const a = i * 1.3; m.beam(V(Math.sin(a) * .75, 2.7 + i * .1, Math.cos(a) * .75), V(-Math.sin(a) * .75, 2.85 + i * .1, -Math.cos(a) * .75), .2, { skin: "LOGS" }); }
    if (isLit) m.vent(0, 3.4, 0, 1.9, 1).vent(0, 4, 0, 2);
  }
  function toll(m, isUp) {
    hall(m, 2, { x: 1.9, z: 2.6, at: [-1.6, -1.2], turn: 90, eave: 2.5, rise: 2, hasSmoke: true }); m.dye(...STONE).box(1.9, -.4, .9, 2.5, 1.9, 1.5, "STONE"); const end = isUp ? V(3.6, 6.2, 1.2) : V(6.2, 1.5, 1.2), from = V(1.3, 1.5, 1.2); for (let i = 0; i < 8; i++) m.beam(from.clone().lerp(end, i / 8), from.clone().lerp(end, (i + 1) / 8), .17, { skin: "SMOOTH", colour: i % 2 ? [1.4, 1.3, 1.1] : [.5, .1, .07] });
    Things.fence(m, 6.4, 1.2, 8.2, 1.2, 1.2); m.dye(...OAK).log(-3.4, 2.9, .09, -.2, 2.4, { n: 6 }); m.box(-4.2, 1.5, 2.96, -2.6, 2.3, 3.03, "PLANKS", { colour: [.95, .78, .55] }); Things.barrel(m, -.2, 2.1); Things.banner(m, 2.2, 3, 4.6, 0);
  }
  function drop(m, isOut) { puddle(m, 0, 0, .8); puddle(m, .75, .45, .3); puddle(m, -.7, .4, .22); if (!isOut) candle(m, 0, 0, .55, .17); }
  function waxTown(m) { puddle(m, 0, 0, 9.5); ring(13, (a, i) => candle(m, Math.sin(a) * (9 + i % 3), Math.cos(a) * (9 + i % 3), .9 + i * 7 % 20 * .07, .34)); m.dye(...WAX).log(0, 0, .2, 0, 4.4, { skin: "SMOOTH" }); Things.banner(m, .25, 0, 4.2, 0); }
  /** Older than each town: a hearth of large stones with a high chimney. */
  function hearth(m, isLit) {
    ring(14, (a, i) => m.dye(...STONE).rock(Math.sin(a) * 4.4, .1, Math.cos(a) * 4.4, .45 + i % 3 * .12, "RUBBLE")); const about = { colour: STONE, rows: 4, dark: [.6, 1] };
    m.box(-2.7, -.5, -1.6, 2.7, .7, 1.5, "STONE", about); for (const s of SIDES) m.box(Math.min(s * 1.25, s * 2.5), .7, -1.4, Math.max(s * 1.25, s * 2.5), 3.3, 1, "RUBBLE", about); m.box(-1.3, .7, -1.4, 1.3, 3.3, -.9, "STONE", { ...about, colour: [.12, .1, .09] });
    m.box(-3, 3.2, -1.7, 3, 3.9, 1.4, "STONE", about).box(-1.7, 3.9, -1.3, 1.7, 5.4, .7, "RUBBLE", about).box(-1.15, 5.3, -1.1, 1.15, 8.6, .5, "RUBBLE", about).box(-1.4, 8.5, -1.3, 1.4, 9, .7, "STONE", about);
    for (const s of SIDES) m.dye(...STONE).box(s * 2.55 - .35, 3.85, .2, s * 2.55 + .35, 5.3, .9, "STONE"); for (let i = 0; i < 5; i++) m.dye(.4, .3, .22).beam(V(-.9 + i * .2, .85 + i * .1, .2), V(.8 - i * .12, .95 + i * .1, -.5 + i * .1), .24, { skin: "LOGS" }); if (isLit) m.vent(0, 1.1, 0, 1.7, 1).vent(0, 9, -.3, 2.2);
  }
  const lair = m => ring(12, (a, i) => candle(m, Math.sin(a) * 4.3, Math.cos(a) * 4.3, .35 + i * 5 % 9 * .09, .2));
  function meeting(m) { m.dye(.7); ring(8, a => m.rock(Math.sin(a) * .7, .05, Math.cos(a) * .7, .2, "STONE")); m.dye(...OAK); ring(3, a => m.beam(V(Math.sin(a), -.1, Math.cos(a)), V(0, 2, 0), .08)); m.dye(...IRON).beam(V(0, 1.9, 0), V(0, 1.1, 0), .03, { skin: "SMOOTH" }).lathe(0, 0, [[.1, .55], [.36, .7], [.4, .95], [.33, 1.12], [0, 1.05]], 10, "SMOOTH"); m.vent(0, .2, 0, .5, 1); for (const s of SIDES) m.dye(...OAK).beam(V(s * 1.7, .2, -.7), V(s * 1.7, .2, .7), .32, { skin: "LOGS" }); }

  /** Each thing with its form, and another form when it is done. {@code high} is where its sign is. */
  const PROPS = { WAX_CART: [cart, 4], BEACON: [beacon, 5.5], TOLL_HOUSE: [toll, 7.5], WAX_DROP: [drop, 1.6], WAX_TOWN: [waxTown, 5], HEARTH: [hearth, 10], LAIR: [lair, 1.6], MEETING: [meeting, 3], CAT: [null, 1.4] };
  const isDone = spot => spot.prop === "HEARTH" ? Realm.state.story.chapter >= Realm.rules.story.chapters.length : Boolean(spot.isDone);
  guests.still.push(show => { for (const spot of Realm.state.story.spots) { const form = PROPS[spot.prop]?.[0]; if (form) show.stand(`${spot.prop} ${isDone(spot)}`, m => form(m, isDone(spot)), ...spot.place, { owner: 2 }); } });

  // --- People

  const angle = ([x, y], [u, v]) => Math.atan2(y - v, x - u);
  /** Who stands at a place. Each one gets the show, the place on the map and the spot. */
  const CAST = {
    WAX_CART: (show, x, y, spot) => show.person("snip", "VILLAGER", ...(spot.isDone ? [x + 1, y + .5] : [x, y]), { clip: spot.isDone ? "TALK" : "STAND", turn: .8, up: spot.isDone ? null : .86 }),
    TOLL_HOUSE: (show, x, y, spot) => { if (!spot.isDone) show.person("hesper", "ROYAL_GUARD", x + 1, y + 1, { clip: spot.work < 6 ? "HIT" : "STAND", turn: 1, owner: 0 }); },
    CAT: (show, x, y, spot) => show.person("the cat", "HEARTH_CAT", x, y, { clip: spot.age < 22 ? "RUN" : "STAND", turn: spot.age < 22 ? angle(spot.place, spot.from) : .6 }),
    RUSK: (show, x, y, spot) => { if (spot.age < 60) show.person("rusk", "RUSK", x + spot.age * .11, y - spot.age * .02, { clip: "RUN", turn: -.2 }); },
    /** He becomes smoke. */
    TALLOW: (show, x, y, spot, seconds) => { if (spot.age < 18) show.person("tallow", "TALLOW", x, y, { clip: "STAND", turn: .8 }); if (spot.age < 55) for (let i = many(seconds, 40); i > 0; i--) { show.onDust(x + Math.random() - .5, y + Math.random() - .5, 3.4); show.spark(x, y, 1, [.3, .18, .45], .8, [Math.random() * 4 - 2, 8, Math.random() * 4 - 2]); } },
    BROTHER: (show, x, y) => { show.person("brother", "TALLOW", x - 1.1, y + .9, { clip: "LEAN", turn: -.4 }); show.person("sister a", "VILLAGER", x + 1.1, y + .9, { clip: "TALK", turn: 2.8 }); }
  };
  guests.moving.push((show, now, seconds) => {
    const { spots, step } = Realm.state.story, walker = StoryLand.walker();
    spots.forEach((spot, i) => {
      const [x, y] = StoryLand.placeOf(spot); CAST[spot.prop]?.(show, x, y, spot, seconds); if (spot.isDone) return; if (spot.prop === "BEACON" && spot.work > 0) for (let n = many(seconds, 8); n > 0; n--) show.onDust(x, y, 1.6);
      if (spot.isNext && step?.unit === "seconds") show.aura(`hold ${i}`, { x, y, r: Realm.rules.story.held, kind: "DASHES", tone: FLAME, part: .85 }, now); else if (spot.isNext) show.aura(`next ${i}`, { x, y, r: spot.prop === "CAT" || spot.prop === "WAX_DROP" ? 1 : 2.6, tone: FLAME, part: .55 + Math.sin(now / 420) * .15 }, now);
    });
    if (walker) show.person("oona", "VILLAGER", walker.x, walker.y, { clip: walker.isWalking ? "WALK" : "STAND", turn: Town3.wayOf(walker.heading), extra: 2 ** 13 });
  });

  // --- Signs

  guests.marks.push((marks, now) => {
    const { g } = marks, walker = StoryLand.walker(), hop = Math.sin(now / 420) * 3;
    for (const spot of Realm.state.story.spots) {
      const at = !spot.isDone && Names.spotOf(marks, ...StoryLand.placeOf(spot), PROPS[spot.prop]?.[1] ?? 3); if (!at) continue; if (spot.prop === "BEACON" && spot.work > 0) marks.bar(at[0], at[1] + 6, 54, spot.work);
      if (spot.isNext && !(spot.prop === "LAIR" && StoryLand.isSeen(spot)) && !(spot.prop === "MEETING" && walker)) Names.badge(g, "sign:story", at[0], at[1] - 18 + hop, 16, "#ffb040");
    }
    const at = walker && Names.spotOf(marks, walker.x, walker.y, 2.3); if (!at) return; Names.badge(g, "sign:story", at[0], at[1] - 18 + hop, 13, "#ffb040"); if (walker.health < 1) marks.bar(at[0], at[1], 34, walker.health);
  });
}
