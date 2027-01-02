"use strict";
/* The tales in 3D: the dragon that burns houses, the tournament, and who is sick. */
{
  const { V, UNIT, guests, many, Names } = Town3, { METRE } = War3, { Things, SIDES, OAK } = Town3.parts;
  /** How long burnt land shows, and how long it burns, in milliseconds. */
  /** The dragon stretches its neck in the air, so its mouth is {@code NECK} tiles nearer to the front than on the ground. */
  const BLACK = 60000, FLAMES = 9000, LYING = 2600, GREEN = [.3, .75, .1], NECK = 1.5, HALF = 4.3, SIDE = .5;
  /** The knights of the lists, from the easy one to the last one. */
  const KNIGHTS = ["KNIGHT", "LANCER", "ROYAL_KNIGHT"];

  // --- The dragon

  function scars(show, { scars: list }, now, seconds) {
    list.forEach((s, i) => {
      const age = now - s.at; if (age > BLACK) return; show.aura(`scar ${i}`, { x: s.x, y: s.y, r: 2, kind: "SCORCH", tone: age < FLAMES ? [.9, .25, .04] : [0, 0, 0], part: Math.min(1, age / 500) * Math.min(1, (BLACK - age) / 8000) }, now); if (age > FLAMES) return;
      const at = show.things.place(s.x, s.y); for (let n = many(seconds, 26 * (1 - age / FLAMES)); n > 0; n--) show.air.blow([at.x + (Math.random() - .5) * UNIT * 2, at.y + .2, at.z + (Math.random() - .5) * UNIT * 2], [0, 4, 0], 2);
    });
  }
  function dragon(show, { dragon: at, flight }, now) {
    if (!at) return; const [x, y] = at, turn = Town3.wayOf(flight.heading), one = show.person("dragon", "DRAGON", x, y, { turn, clip: "WALK", rise: 1 });
    if (one.fire) one.fire.until = 0; if (!flight.isFire) return; const way = far => [x + Math.cos(turn) * far, y + Math.sin(turn) * far], [fromX, fromY] = way(NECK), [toX, toY] = way(NECK + 4.5);
    one.fire = show.stage.breathe({ by: "DRAGON", fromX, fromY, toX, toY }, now, 7 * METRE);
  }

  // --- The tournament

  function field(m) {
    const cloth = (x, tone) => { m.cloth = tone; m.dye(1).box(x - .62, .35, -.05, x + .62, 1.25, .05, "PLASTER", { rows: 2 }); m.cloth = 0; };
    for (let i = 0; i <= 16; i++) m.dye(...OAK).log(-10 + i * 1.25, 0, .08, -.3, 1.4, { n: 5 }); m.beam(V(-10.2, 1.3, 0), V(10.2, 1.3, 0), .1); for (let i = 0; i < 16; i++) cloth(-9.4 + i * 1.25, i % 2 + 1);
    for (let row = 0; row < 3; row++) m.box(-8, 0, -6.4 - row * .8, 8, .45 + row * .5, -5.6 - row * .8, "PLANKS", { colour: [.75, .63, .5] });
    for (const x of [-12.4, -6.2, 0, 6.2, 12.4]) Things.banner(m, x, 5.4, 4.8, 0); for (const s of SIDES) tent(m, s * 11.4, -7.6, s > 0);
    for (const s of SIDES) { Things.barrel(m, s * 8.9, -6); Things.hay(m, s * 9.4, -7.4, .5); } Things.fence(m, -12, 4.6, 12, 4.6, 1);
  }
  function tent(m, x, z, isPlain) { m.cloth = isPlain ? 2 : 1; m.dye(1).lathe(x, z, [[1.9, 0], [2, 1.8], [1, 3], [.05, 4]], 12, "PLASTER", { dark: y => .55 + .11 * y }); m.cloth = 0; m.dye(...OAK).log(x, z, .06, 3.8, 4.8, { n: 5, point: .1 }); }
  function crowd(show, x, y, isWild) { for (let i = 0; i < 15; i++) show.person(`guest ${i}`, "VILLAGER", x - 3 + i * .43, y - 2.4 - i % 3 * .32, { clip: isWild ? "WANDER" : i % 4 ? "STAND" : "TALK", turn: Math.PI / 2, up: .45 + i % 3 * .5 }); }
  /** The two ride at each other, and one of them falls in the middle. */
  function lists(show, { tale, chosen, part, ride, fallen }, now) {
    const { lists: l } = tale; if (!l) return; const [x, y] = l.place, isFresh = fallen && now - fallen.at < LYING, own = l.hero ?? chosen; crowd(show, x, y, ride?.isHit != null || isFresh);
    for (const k of [-1, 1]) {
      const isFoe = k < 0; if (!isFoe && !own) continue; const isDown = ride?.isHit != null && (isFoe ? ride.isHit : !ride.isHit) && part > .5, way = part === null ? -HALF : -HALF + Math.min(1, part * 1.04) * 2 * HALF;
      show.person(`knight ${k}`, isFoe ? KNIGHTS[Math.min(2, l.wins)] : "LANCER", x + way * k, y + k * SIDE, { owner: isFoe ? -1 : 0, turn: isFoe ? Math.PI : 0, clip: part === null ? "STAND" : part > .4 && part < .56 ? "HIT" : "RUN" });
      if (part !== null) show.onDust(x + way * k, y + k * SIDE, 1.4); if (isDown) lie(show, k, x, y, Math.min(.999, (part - .5) * 4));
    }
    if (isFresh && !ride) lie(show, fallen.isHit ? -1 : 1, x, y, .999);
  }
  const lie = (show, k, x, y, phase) => show.person(`fallen ${k}`, "SWORDSMAN", x + k * .5, y + k * 1.2, { owner: k < 0 ? -1 : 0, turn: k < 0 ? Math.PI : 0, clip: "DIE", phase });

  // --- On the map

  guests.still.push(show => { const { tale } = Tale.scene(); if (tale?.lists) show.stand("LISTS", field, ...tale.lists.place, { owner: 0 }); });
  guests.moving.push((show, now, seconds) => {
    const scene = Tale.scene(); scars(show, scene, now, seconds); dragon(show, scene, now); if (scene.tale) lists(show, scene, now);
    for (const id of scene.sick) { const unit = Realm.units.get(id); if (unit) for (let i = many(seconds, 3); i > 0; i--) show.spark(unit.x, unit.y, 1.7, GREEN, .45, [Math.random() - .5, 3, Math.random() - .5]); }
  });
  /** The health of the dragon while the town fights it. */
  guests.marks.push(marks => { const { tale, dragon: at, flight } = Tale.scene(); if (!at || tale?.choice !== "DEFEND" || flight.isLeaving) return; const spot = Names.spotOf(marks, ...at, 17); if (spot) marks.bar(...spot, 120, flight.hp / flight.most); });
}
