"use strict";
/* The animals and monsters of the town in 3D: which model each one has, how large it is, and how high it flies. Their models are in `war3/beasts.bin`. */
{
  const { UNIT } = Town3, { METRE } = War3, FILE = "war3/beasts.bin";
  /** The parts that only some have, one bit for each: a collar in the colour of the town, and a crown. The numbers are the same in `tools/war3`. */
  const COLLAR = 2, CROWN = 4;
  const TAME = { parts: COLLAR };
  /** The size is for the model. {@code air} is the height in metres of who always flies, and {@code leap} of who flies only from place to place. {@code mouth} is the height and the way to the front of a head that breathes fire. */
  const beast = (model, size = 1, { parts = 0, air = 0, leap = 0, mouth = null } = {}) => ({ model, size, parts, air, leap, mouth });
  const BEASTS = new Map(Object.entries({
    BEAR: beast("BEAR"), GREAT_BEAR: beast("BEAR", 1.9), TAME_BEAR: beast("BEAR", .95, TAME), BOAR: beast("BOAR"), TAME_BOAR: beast("BOAR", 1.05, TAME), DRIPSNOUT: beast("DRIPSNOUT", 3.1),
    HEARTH_CAT: beast("HEARTH_CAT", 1.15), TAME_LYNX: beast("TAME_LYNX", 1.1), TAME_BADGER: beast("TAME_BADGER", 1.25), THREE_TAILS: beast("THREE_TAILS", 1.15), TAME_RAM: beast("TAME_RAM", 1.05), TAME_UNICORN: beast("TAME_UNICORN"),
    TOAD: beast("TOAD", 1.15), GULPMAW: beast("TOAD", 3.1), WART_TOAD: beast("TOAD", .85, TAME), TORTOISE: beast("TORTOISE", 1.15), LAND_SERPENT: beast("LAND_SERPENT", 1.15), SPIDER: beast("SPIDER"), SPIDER_QUEEN: beast("SPIDER", 2.7),
    TROLL: beast("TROLL", 1.7), OGRE: beast("OGRE", 1.8), OGRE_KING: beast("OGRE", 2.4, { parts: CROWN }), GRABB: beast("OGRE", 2.9), GRUMBLER: beast("GRUMBLER", 1.35), CYCLOPS: beast("CYCLOPS", 2.9),
    STONE_GIANT: beast("STONE_GIANT", 2.8), COLOSSUS: beast("COLOSSUS", 4), MOSS_GOLEM: beast("MOSS_GOLEM", 1.1), TREANT: beast("TREANT", 2.9), SLUDGE: beast("SLUDGE", 4.2), GOREHORN: beast("GOREHORN", 2.4), GNASH: beast("GNASH", 4), IMP: beast("IMP"),
    EMBERWING: beast("EMBERWING", 2), DRAGON: beast("DRAGON", 3.7, { leap: 7, mouth: [1.86, 1.78] }), DRAKE: beast("DRAKE", .85), GRIFFIN: beast("GRIFFIN", .95), HYDRA: beast("HYDRA", 3.1), LONG_THREAD: beast("LONG_THREAD", 2.9), WAX_HOUSE: beast("WAX_HOUSE", 1.1),
    FALCON: beast("FALCON", 1.35, { air: 3.1 }), TAME_RAVEN: beast("TAME_RAVEN", 1.3, { air: 2.9 }), TAME_OWL: beast("TAME_OWL", 1.35, { air: 2.9 }), PHOENIX: beast("PHOENIX", 1, { air: 3.6 }), LAMPBLACK: beast("LAMPBLACK", 2.6, { air: 4 }), GAZER: beast("GAZER", 3.1, { air: 3.9 })
  }));
  /** How large a tame animal is in each stage of its life, as on the 2D map. */
  const GROWN = [.68, .88, 1.12], isGrowing = kind => kind.startsWith("TAME_") || Realm.rules.kinds[kind]?.isTame;
  /** What breathes fire, looks with a ray, or makes the land shake instead of shooting an arrow. */
  const FIRE = new Set(["DRAGON", "HYDRA", "DRAKE", "EMBERWING", "TALLOW", "TALLOW_LAST"]), RAY = new Set(["GAZER", "ASH_PRIEST", "REGENT"]), QUAKE = new Set(["STONE_GIANT", "TREANT", "COLOSSUS", "OGRE_KING", "SLUDGE", "GNASH", "GRABB", "LONG_THREAD", "GRUMBLER", "LAMPBLACK"]);

  const sizeOf = unit => { const { size } = BEASTS.get(unit.kind); return size * (unit.stage != null && isGrowing(unit.kind) ? GROWN[unit.stage] : 1); };
  /** What one animal looks like. It never changes, except for its size when it grows up. */
  function dress(unit, team) { const { model, parts, air, leap } = BEASTS.get(unit.kind), size = sizeOf(unit); return { model, parts: parts + unit.id * .37 % .98, size, tall: METRE * size, air: air * METRE, leap: leap * METRE, team }; }
  const heights = new Map();
  /** The height of a model in metres, from its simplest form. */
  function highOf(model) {
    if (heights.has(model)) return heights.get(model);
    const [, points] = War3.kinds.get(model).levels.at(-1).points.find(([name]) => name === "position"); let high = 0;
    for (let i = 1; i < points.array.length; i += 3) high = Math.max(high, points.array[i]);
    heights.set(model, high); return high;
  }
  /** The highest point above the land, in metres. */
  const topOf = unit => { const { model, air } = BEASTS.get(unit.kind); return highOf(model) * sizeOf(unit) + air; };

  /** Where the head is: how high in metres, how many tiles in front of the middle, and how large it is. */
  function mouthOf(kind) {
    const one = BEASTS.get(kind); if (!one) return { high: 1.6, ahead: .2, size: .8 }; const { size, mouth } = one;
    return mouth ? { high: mouth[0] * size, ahead: mouth[1] * size * METRE / UNIT, size } : { high: topOf({ kind }) * .68, ahead: size * .42, size };
  }

  /** A ray on the way from a monster to its enemy. Fire and dust are in the air of the town. Answers false for a shot that is an arrow or a stone. */
  function shot(g, s, t, place) { if (RAY.has(s.by)) ray(g, t, place); return RAY.has(s.by) || FIRE.has(s.by) || QUAKE.has(s.by); }
  function ray(g, t, place) {
    const [ax, ay] = place(0), [bx, by, size] = place(1), light = Math.sin(t * Math.PI); g.save(); g.globalCompositeOperation = "lighter"; g.lineCap = "round";
    for (const [wide, colour] of [[.34, `rgb(96 74 40 / ${.3 * light})`], [.13, `rgb(150 120 66 / ${.35 * light})`], [.04, `rgb(235 222 180 / ${.7 * light})`]]) { g.strokeStyle = colour; g.lineWidth = Math.max(1, size * wide); g.beginPath(); g.moveTo(ax, ay); g.lineTo(bx, by); g.stroke(); } g.restore();
  }

  Object.assign(Town3, { Beasts: { has: kind => BEASTS.has(kind), load: () => War3.loadCrowd(FILE), isQuake: kind => QUAKE.has(kind), isFire: kind => FIRE.has(kind), dress, topOf, mouthOf, shot } });
}
