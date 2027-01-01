"use strict";
/* The toys of the events in 3D. toys.js has their games and clicks; here are only their forms and where each part is now. All of them look at the camera, so a click finds the same parts as on the 2D map. */
{
  const { V, TILE, guests, many, Names } = Town3, { SIDES, OAK, DARK_OAK } = Town3.parts, { METRE } = War3;
  /** So many pixels of the 2D map are one metre. */
  const PX = 45 / TILE, IRON = [.62, .66, .7], STRAW = [1.5, 1.15, .6], GOLD = [1.9, 1.35, .35], STONE = [1.1, 1.06, .96], RED = [.62, .17, .11], SPARK = [1, .85, .4], SILVER = [.75, .88, 1];
  const ring = (n, act) => { for (let i = 0; i < n; i++) act(i / n * Math.PI * 2, i); }, part = (time, from, long) => Math.max(0, Math.min(1, (time - from) / long)), soft = t => t * t * (3 - 2 * t), spring = (time, slow, rest) => time < 0 ? 0 : Math.exp(-time / rest) * Math.sin(time / slow);

  // --- Forms

  const straws = (m, x, y, z, far, count) => { for (let i = 0; i < count; i++) m.dye(...STRAW.map(c => c * (.7 + m.random() * .5))).beam(V(x, y, z), V(x + (m.random() - .5) * far * 2, y + (m.random() - .6) * far, z + (m.random() - .5) * far * 2), .05, { skin: "THATCH", end: .4 }); };
  function turnip(m, isLucky) { const low = isLucky ? [1.7, 1.25, .4] : [1.35, 1.25, 1.12], top = isLucky ? [1.5, .95, .2] : [.72, .3, .48]; m.dye(1).lathe(0, 0, [[.02, -.5], [.1, -.1], [.5, .3], [.84, .8], [.86, 1.25], [.5, 1.65], [0, 1.72]], 16, "SMOOTH", { rough: .04, colour: low }); m.lathe(0, 0, [[.875, 1.12], [.87, 1.28], [.52, 1.68], [0, 1.745]], 16, "SMOOTH", { rough: .03, colour: top }); for (let i = 0; i < 9; i++) { const a = i * 2.4, tip = V(Math.sin(a) * .95, 2.5 + i % 3 * .3, Math.cos(a) * .95); m.dye(.3, .46, .15).beam(V(0, 1.65, 0), V(tip.x * .5, 2.4, tip.z * .5), .09, { skin: "THATCH" }).beam(V(tip.x * .5, 2.4, tip.z * .5), tip, .08, { skin: "THATCH", wide: .5, end: .3 }); } }
  const soil = (m, isOpen) => { m.dye(.5, .4, .3).lathe(0, 0, isOpen ? [[1.7, -.1], [1.3, .28], [.95, .1], [0, .03]] : [[1.7, -.1], [1.3, .26], [.8, .3]], 16, "SOIL", { rough: .1 }); ring(11, a => m.rock(Math.sin(a) * 1.5, .1, Math.cos(a) * 1.5, .2, "SOIL")); };
  function post(m, isLucky) { m.dye(.95); ring(6, a => m.rock(Math.sin(a) * .5, .08, Math.cos(a) * .45, .3, "STONE")); m.dye(...OAK).log(0, 0, .17, -.3, 4, { n: 8 }); if (!isLucky) return; m.dye(.6, .48, .3).lathe(0, 0, [[.3, 4], [.55, 4.15], [.6, 4.35], [.4, 4.2], [0, 4.15]], 11, "THATCH", { rough: .12 }); for (const [x, z] of [[-.2, 0], [.15, .1], [0, -.2]]) m.dye(1, 1.35, 1.45).rock(x, 4.38, z, .15, "SMOOTH", 1.2); }
  function arrow(m, isRight) { const tone = isRight ? [1.3, .95, .45] : [.95, .74, .5]; m.box(-.9, -.32, -.06, 1.5, .32, .06, "PLANKS", { colour: tone }); for (const s of SIDES) { const c = [V(1.5, -.62, s * .06), V(2.3, 0, s * .06), V(1.5, .62, s * .06)]; m.tri(...(s > 0 ? c : c.reverse()), "PLANKS", { colour: tone }); m.box(-.1, -.1, s * .05 - .03, .3, .18, s * .05 + .03, "SMOOTH", { colour: [1.3, 1.2, 1] }); } m.beam(V(1.5, .62, 0), V(2.3, 0, 0), .12, { skin: "PLANKS" }).beam(V(1.5, -.62, 0), V(2.3, 0, 0), .12, { skin: "PLANKS" }); }
  function gallows(m) { m.dye(...OAK); for (const s of SIDES) { for (const z of [-.5, .5]) m.beam(V(s * 2.5, -.2, z), V(s * 2.02, 6.8, 0), .26); m.beam(V(s * 2.05, 5.6, 0), V(s * 1.1, 6.75, 0), .18).beam(V(s * 2.4, 1, -.45), V(s * 2.4, 1, .45), .14); } m.beam(V(-2.5, 6.8, 0), V(2.5, 6.8, 0), .34); m.dye(...DARK_OAK).lathe(0, 0, [[.3, 6.45], [.3, 6.6], [.1, 6.6]], 8, "PLANKS"); }
  /** The small tower. The light stone at its top shows where the other one must fall. */
  function base(m) { for (let row = 0; row < 3; row++) { const y = row * .58, k = .98 - row * .03; if (row % 2) { m.box(-k, y, -.55, 0, y + .56, .55, "STONE", { colour: STONE }).box(0, y, -.55, k, y + .56, .55, "STONE", { colour: STONE.map(c => c * .9) }); } else m.box(-k, y, -.58, k, y + .56, .58, "STONE", { colour: STONE.map(c => c * .95) }); } m.box(-.28, 1.72, -.5, .28, 1.77, .5, "SMOOTH", { colour: [1.5, 1.45, 1.2] }); }
  const block = m => { m.box(-.66, -.6, -.5, .66, .6, .5, "STONE", { colour: [1.3, 1.25, 1.12] }); m.dye(1, .84, .58).beam(V(-.68, 0, 0), V(0, .95, 0), .06).beam(V(.68, 0, 0), V(0, .95, 0), .06); m.beam(V(-.68, 0, .52), V(.68, 0, .52), .06); };
  const prints = m => { for (let i = 0; i < 6; i++) { const z = (i - 2.5) * .5, x = i % 2 ? .28 : -.28; m.dye(1.5, 1.9, 2.6); for (const s of SIDES) m.turn(s * 9, x + s * .09, .03, z).lathe(0, 0, [[.1, 0], [.09, .05], [0, .06]], 7, "SMOOTH").rock(0, .02, -.12, .07, "SMOOTH", .4); } m.turn(0); };
  function counter(m) { m.box(-2.7, .82, -.5, 2.7, .92, .7, "PLANKS", { colour: [.85, .66, .46] }); m.dye(...OAK); for (const s of SIDES) for (const z of [-.4, .55]) m.beam(V(s * 2.3, -.2, z), V(s * 2.3, .84, z), .16); for (let i = 0; i < 9; i++) { const x = -2.7 + i * .6, tone = i % 2 ? [1.25, 1.12, .88] : RED; m.quad(V(x, .2, .72), V(x + .6, .2, .72), V(x + .6, .92, .72), V(x, .92, .72), "SMOOTH", { colour: tone }).tri(V(x, .2, .72), V(x + .3, -.05, .72), V(x + .6, .2, .72), "SMOOTH", { colour: tone }); } for (const s of SIDES) m.dye(...OAK).log(s * 2.55, -.45, .08, 0, 3.4, { n: 6 }); for (let i = 0; i < 6; i++) { const x = -2.8 + i * .94, tone = i % 2 ? [1.2, 1.08, .85] : RED, c = [V(x, 2.95, .9), V(x + .93, 2.95, .9), V(x + .93, 3.5, -.8), V(x, 3.5, -.8)]; m.quad(...c, "SMOOTH", { colour: tone }).quad(c[1], c[0], c[3], c[2], "SMOOTH", { colour: tone.map(t => t * .5) }); } }
  const cup = m => m.dye(1.1, .6, .3).lathe(0, 0, [[.5, 0], [.52, .08], [.46, .1], [.34, .95], [0, .98]], 14, "SMOOTH", { dark: y => .75 + .4 * y });
  const jewel = m => { const at = a => V(Math.cos(a) * .24, .26 + Math.sin(a) * .24, 0); m.dye(...GOLD); ring(12, a => m.beam(at(a), at(a + .56), .1, { skin: "SMOOTH", rough: 0 })); m.dye(1.6, .2, .3).rock(0, .56, 0, .13, "SMOOTH"); };
  function dummy(m, step) { m.dye(...OAK).log(0, 0, .14, -.3, 3.4, { n: 7 }); m.beam(V(-1.5, 2.55, 0), V(1.5, 2.55, 0), .15); for (const s of SIDES) straws(m, s * 1.45, 2.55, 0, .35, 12); if (step > 2) return; const k = 1 - step * .15; m.dye(...STRAW).lathe(0, 0, [[.3 * k, 1.2], [.62 * k, 1.5], [.68 * k, 2.2], [.58 * k, 2.8], [.25, 3.1]], 13, "THATCH", { rough: .08, dark: y => .55 + .15 * y }); m.dye(.5, .34, .2); for (const y of [1.55, 2.6]) ring(10, a => m.beam(V(Math.sin(a) * .66 * k, y, Math.cos(a) * .66 * k), V(Math.sin(a + .65) * .66 * k, y, Math.cos(a + .65) * .66 * k), .07)); straws(m, 0, 2.1, 0, .9, 14 + step * 16); }
  const bucket = m => { m.dye(...IRON).lathe(0, 0, [[.56, -.5], [.58, -.42], [.44, .55], [0, .57]], 14, "SMOOTH", { dark: y => .7 + .4 * (y + .5) }); m.box(-.4, -.06, .36, .4, .08, .56, "SMOOTH", { colour: [.03, .03, .03] }); };
  const shield = m => { const face = (r, z, a, b) => { const n = 20; for (let i = 0; i < n; i++) { const p = k => V(Math.cos(k / n * 6.2832) * r, Math.sin(k / n * 6.2832) * r, z); m.tri(V(0, 0, z + .08), p(i), p(i + 1), "PLANKS", { colour: i < 5 || i > 14 ? a : b }); } }; face(.78, 0, [1.3, 1.15, .85], RED); const at = a => V(Math.cos(a) * .78, Math.sin(a) * .78, 0); m.dye(...IRON.map(c => c * .6)); ring(20, a => m.beam(at(a), at(a + .33), .1, { skin: "SMOOTH", rough: 0 })); m.dye(...IRON).rock(0, 0, .1, .19, "SMOOTH"); };
  const rope = m => m.dye(1, .84, .58).beam(V(0, 0, 0), V(0, -1, 0), .05);

  // --- A toy looks at the camera

  const facing = ({ lens }) => { const { turn } = lens.now; return Math.atan2(-Math.cos(turn), -Math.sin(turn)); };
  /** Puts parts beside the middle of a toy: {@code x} goes to the right of the picture and {@code z} to the eye, in metres. */
  class Place {
    constructor(show, t, up = 0) { Object.assign(this, { show, t, up, a: facing(show.stage) }); }
    tile(x, z) { const s = Math.sin(this.a), c = Math.cos(this.a); return [this.t.x + .5 + (x * c + z * s) / TILE, this.t.y + .5 + (z * c - x * s) / TILE]; }
    put(key, form, x = 0, y = 0, z = 0, { roll = 0, turn = this.a, size = 1 } = {}) { this.show.move(`toy ${key}`, form, ...this.tile(x, z), { up: y + this.up, roll, turn, size }); }
    /** {@code way} is where the person looks: 0 is to the right of the picture. */
    person(id, x, z, way, about = {}) { this.show.person(`toy ${this.t.id} ${id}`, about.kind ?? "VILLAGER", ...this.tile(x, z), { turn: -this.a + way, ...about }); }
    spark(x, y, z, tone, size = .5, go = [0, 3, 0]) { this.show.spark(...this.tile(x, z), y + this.up, tone, size, go); }
    dust(x, z, size) { this.show.onDust(...this.tile(x, z), size); }
  }
  /** Lights that fly away from a point at the good end of a game, and only one time. */
  function burst(at, t, key, time, x, y, tone, count = 26) { const done = t.shown ??= new Set(); if (time < 0 || done.has(key)) return; done.add(key); for (let i = 0; i < count; i++) { const a = i * 2.4; at.spark(x, y, .4, tone, .7, [Math.cos(a) * 9, 6 + i % 5 * 3, Math.sin(a) * 9]); } }

  // --- The games

  const PLAY = {
    TABLE(at, t, l, now) {
      const pull = now - l.at, tug = pull < 620 ? Math.sin(Math.min(1, pull / 480) * Math.PI) : 0; at.put("soil", m => soil(m, false), .4); at.put(`turnip ${t.isLucky}`, m => turnip(m, t.isLucky), .4 + spring(pull, 26, 200) * .15, -.95 + l.step * .36 + tug * .35, 0, { roll: spring(pull, 34, 260) * .13 });
      at.person("farmer", -1.6, .2, 0, { clip: tug ? "HIT" : "STAND" }); if (pull < 300) at.dust(.4, .5, 1.6);
    },
    MILESTONE(at, t, l, now) { const gone = now - l.at, turn = l.turns - (gone < 340 ? 1 - soft(gone / 340) : 0) + spring(gone - 340, 38, 170) * .09; sign(at, t, turn, .24 + spring(gone, 46, 320) * .09 + Math.sin(now / 1500) * .012, false); },
    HAMMER(at, t, l, now) { const x = ToyArt.swing(t) * 24 / PX; frame(at); swinging(at, x); at.person("mason", 3.4, .6, Math.PI, { clip: "STAND" }); },
    HORNS(at, t, l, now, seconds) {
      const old = t.trail ?? [], { show } = at; for (let i = 0; i < old.length; i += 2) show.move("toy prints", prints, old[i] + .5, old[i + 1] + .5, { turn: i * 1.2 }); for (let i = many(seconds, 9); i > 0; i--) at.spark(Math.random() * 2 - 1, .2, Math.random() * 2 - 1, SILVER, .4, [0, 3, 0]);
      if (t.step < 3) { show.aura(`prints ${t.id}`, { x: t.x + .5, y: t.y + .5, r: 1.1, tone: [.5, .75, 1], part: .55 + Math.sin(now / 420) * .2 }, now); at.put("prints", prints, 0, 0, 0, { turn: t.step * 1.3 }); } else at.person("stag", 0, 0, .6, { kind: "WHITE_STAG", clip: now % 7000 < 2500 ? "EAT" : "STAND" });
    },
    LANTERNS(at, t, l, now) {
      at.put("counter", counter); const top = .92; at.person("player", 0, -.95, Math.PI / 2, { clip: "TALK" }); if (!t.step) { const q = now / 900 % 1; for (const i of [-1, 0, 1]) at.put("cup", cup, i * ToyArt.CUP / PX, top, .2); at.put("ring", jewel, 0, top + 1 + Math.sin(q * Math.PI) * 1.6, .3, { size: 1.2 }); return; }
      const { places, lift } = ToyArt.trick(t.moves, now - l.came); if (lift) at.put("ring", jewel, (t.moves[0] - 1) * ToyArt.CUP / PX, top, .2); for (const p of places) at.put("cup", cup, p.x / PX, top + lift / PX, .2 + p.depth * .45);
    },
    LANCE(at, t, l, now) {
      const gone = now - l.at, tilt = spring(gone, 60, 380) * -.3 * (l.side === 0 ? 1 : l.side === 1 ? -1 : .6), [from, to, q] = ToyArt.shieldOf(t), k = soft(q), one = HOLD[from], two = HOLD[to], isStop = l.isStop && gone < 700;
      at.put(`dummy ${l.step}`, m => dummy(m, l.step), 0, 0, 0, { roll: tilt }); at.put("bucket", bucket, Math.sin(-tilt) * 3.8, 3.72 * Math.cos(tilt), 0, { roll: tilt }); at.put("shield", shield, one[0] + (two[0] - one[0]) * k + (isStop ? spring(gone, 30, 130) * .22 : 0), one[1] + (two[1] - one[1]) * k, .8, { size: isStop ? 1.12 : 1 }); if (gone < 250 && !isStop) at.spark((HOLD[l.side ?? 0][0]) * .5, 2.3, .6, [1, .75, .3], .5, [Math.random() * 12 - 6, 7, Math.random() * 12 - 6]);
    }
  };
  /** Where the shield is: at the left, at the right, and before the head. */
  const HOLD = [[-1.5, 2.33], [1.5, 2.33], [0, 4.1]];
  function sign(at, t, quarters, tilt, isRight) { at.put(`post ${Boolean(t.isLucky)}`, m => post(m, t.isLucky), 0, 0, 0, { roll: tilt }); at.put(`arrow ${isRight}`, m => arrow(m, isRight), -Math.sin(tilt) * 2.9, Math.cos(tilt) * 2.9, .24, { turn: -quarters * Math.PI / 2 }); }
  function frame(at, lean = 0) { at.put("gallows", gallows); at.put("base", base, 0, 0, 0, { roll: -lean * .03 }); }
  function swinging(at, x) { const long = Math.hypot(x, 1.2); at.put("rope", rope, 0, 6.55, 0, { size: long, roll: Math.atan2(x, 1.2) }); at.put("block", block, x, 4.45, 0, { roll: Math.atan2(x, 1.2) * .4 }); }

  // --- The end of each game

  const END = {
    TABLE(at, e, time) {
      const fly = part(time, 0, 620), run = part(time, 1750, 1700), x = .4 + 1.7 * fly + run * run * 10, up = Math.sin(fly * Math.PI) * 3.4 + Math.abs(spring(time - 620, 70, 260)) * .8; at.put("soil open", m => soil(m, true), .4); at.put(`turnip ${Boolean(e.isLucky)}`, m => turnip(m, e.isLucky), x, .45 + up, .5, { roll: fly < 1 ? -fly * 6.28 : Math.sin(time / 60) * .14 * run });
      at.person("farmer", -1.9, .2, 0, { clip: "DIE", phase: Math.min(.95, soft(part(time, 60, 500))) }); if (run && run < 1) at.dust(x, .5, 1.4); if (time < 250) at.dust(.4, .4, 2.6); burst(at, e, "up", time, .4, 1.6, SPARK);
    },
    MILESTONE(at, e, time) { const up = soft(part(time, 320, 260)); sign(at, e, e.turns - (1 - soft(part(time, 0, 300))), .24 * (1 - up) + spring(time - 580, 52, 300) * .07, time > 320); burst(at, e, "up", time - 330, 0, 3.4, SPARK); },
    HAMMER(at, e, time) {
      const fall = part(time, 0, 280), hit = time - 280, side = e.spot / 100, x = side * (1.33 - .55 * soft(part(hit, 0, 120))), rest = 2.37, lean = hit > 0 && !e.isFine ? side * 3.2 * soft(part(hit, 0, 200)) : 0; frame(at, lean); at.put("rope", rope, 0, 6.55, 0, { size: 1.3, roll: spring(time, 120, 700) * .7 });
      at.put("block", block, x + lean * .1, 4.45 + (rest - 4.45) * fall * fall + Math.abs(spring(hit, 44, 110)) * .3, 0, { roll: !e.isFine && hit > 0 ? -side * .3 + spring(hit, 50, 340) * .1 : 0 }); at.person("mason", 3.4, .6, Math.PI, { clip: hit > 200 ? (e.isFine ? "WANDER" : "TALK") : "STAND" }); if (hit > 0 && hit < 160) at.dust(x, .6, 2.4); if (e.isFine) burst(at, e, "hit", hit, 0, 2.5, SPARK);
    },
    HORNS(at, e, time, now, seconds) { const run = part(time, e.isFine ? 1100 : 300, 1900), x = run * run * 15; if (run < .98) at.person("stag", x, 0, 0, { kind: "WHITE_STAG", clip: run ? "RUN" : "STAND" }); if (e.isFine) burst(at, e, "bow", time, 0, 1.8, SILVER, 34); if (run) for (let i = many(seconds, 40); i > 0; i--) at.spark(x - Math.random() * 2, .8, 0, SILVER, .5, [0, 2, 0]); },
    LANTERNS(at, e, time) {
      const lift = 1.35 * soft(part(time, 0, 260)), late = 1.35 * soft(part(time, 1000, 300)), top = .92; at.put("counter", counter); at.person("player", 0, -.95, Math.PI / 2, { clip: time > 260 && e.isFine ? "WANDER" : "TALK" }); if (e.isFine || time > 1000) at.put("ring", jewel, (e.spot - 1) * 1.5, top + (e.isFine && time > 500 ? Math.abs(Math.sin(time / 170)) * .5 : 0), .2, { size: 1.15 });
      for (const i of [0, 1, 2]) at.put("cup", cup, (i - 1) * 1.5, top + (i === e.part ? lift : i === e.spot ? late : 0), .2); if (e.isFine) burst(at, e, "ring", time - 260, (e.spot - 1) * 1.5, 1.8, SPARK);
    },
    LANCE(at, e, time) {
      const fly = part(time, 0, 900), x = fly * 2.6, y = 3.72 + Math.sin(fly * 2.4) * 3 - fly * fly * 5.2; at.put("dummy 3", m => dummy(m, 3), 0, 0, 0, { roll: spring(time, 60, 420) * -.3 }); at.put("bucket", bucket, x, Math.max(.5, y) + (fly === 1 ? Math.abs(spring(time - 900, 60, 240)) * .8 : 0), .5, { roll: fly < 1 ? -time / 90 : -1.75 }); at.put("shield", shield, -1.9, .15, .8, { roll: .4, size: .9 });
      at.put("fallen straw", m => straws(m, 0, .15, 0, 1.5, 50), 0, .1, .3); if (time < 350) for (let i = 0; i < 2; i++) at.spark(Math.random() - .5, 2 + Math.random(), .3, [1, .75, .3], .6, [Math.random() * 16 - 8, 9, Math.random() * 16 - 8]); if (e.isFine) burst(at, e, "fall", time, 0, 3, SPARK);
    }
  };

  // --- On the map

  guests.moving.push((show, now, seconds) => {
    Toys.slide(now); const { toys, runs } = Toys.scene();
    for (const t of toys) { const at = new Place(show, t, Jubilee.hop(t.id, now) / PX); if (!show.things.isNear(show.things.place(t.x, t.y))) continue; if (t.l) { if (t.event === "LANTERNS" && t.step) Toys.hear(t, now); PLAY[t.event](at, t, t.l, now, seconds); } else if (now - t.at < ToyArt.LONG - 120) END[t.event](at, t, now - t.at, now, seconds); }
    // A light runs from the old tracks to the new ones.
    for (const r of runs) { const q = (now - r.at) / 900; if (q >= 0 && q < 1) for (let i = many(seconds, 60); i > 0; i--) show.spark(r.from[0] + .5 + (r.to[0] - r.from[0]) * q, r.from[1] + .5 + (r.to[1] - r.from[1]) * q, .5, SILVER, .8, [Math.random() * 2 - 1, 2, Math.random() * 2 - 1]); }
    cheer(show, now, seconds);
  });
  /** A light over each toy that waits, and the points at the end of a game. */
  guests.marks.push((marks, now) => {
    const { g } = marks, { toys } = Toys.scene();
    for (const t of toys) { const high = Toys.AREA[t.event][1] / PX, at = Names.spotOf(marks, t.x + .5, t.y + .5, high); if (!at) continue; if (t.l && !t.l.isDone) ToyArt.glint(g, at[0], at[1] - 10 - Math.abs(Math.sin(now / 420 + t.id)) * 8, 11, now / 1400); else if (t.points != null) { const [px, py] = toPlane(t.x + .5, t.y + .5); g.save(); g.translate(at[0] - px, at[1] + Toys.AREA[t.event][1] - py); Toys.gain(g, t, now - t.at - ToyArt.REVEAL[t.event], 1); g.restore(); } }
  });
  /** Where a pixel is beside a place of the map: to the right and down, in pixels of the 2D map. */
  Town3.beside = (sx, sy, x, y) => { const { lens } = Town3.stage, [px, py] = lens.spot(x, y), [, top] = lens.spot(x, y, METRE), wide = lens.scaleAt(...lens.land.toUnits(x, y)) * METRE; return [(sx - px) / wide * PX, (sy - py) / Math.max(1, py - top) * PX]; };

  // --- The flags at the town center, and the moment of a step

  const tone = colour => { const c = new THREE.Color(colour); return [c.r * 1.3, c.g * 1.3, c.b * 1.3]; }, long = (a, b) => Math.hypot(b[0] - a[0], b[1] - a[1]) * TILE;
  function bunting(m, wide, colours) {
    const on = t => V((t - .5) * wide, 3.1 - 2.4 * t * (1 - t), 0); m.dye(...OAK); for (const s of SIDES) m.log(s * wide / 2, 0, .09, -.3, 3.3, { n: 6 }); const n = 13; for (let i = 0; i < n; i++) { m.beam(on(i / n), on((i + 1) / n), .03, { colour: [.7, .6, .44] }); const a = on((i + .12) / n), b = on((i + .88) / n), c = V((a.x + b.x) / 2, Math.min(a.y, b.y) - .6, .08), colour = tone(colours[i % 3]); m.tri(c, b, a, "SMOOTH", { colour }).tri(c, a, b, "SMOOTH", { colour }); }
  }
  guests.still.push(show => { for (const { from, to } of Jubilee.things()) { const { event } = Jubilee.scene(), wide = long(from, to), isSide = from[0] === to[0]; show.stand(`bunting ${event} ${wide.toFixed(1)}`, m => bunting(m, wide, Jubilee.INKS[event]), (from[0] + to[0]) / 2, (from[1] + to[1]) / 2, { turn: isSide ? Math.PI / 2 : 0 }); } });
  function cheer(show, now, seconds) {
    const { event, place, age } = Jubilee.scene(); if (!place || !event || age < 0 || age > 2600) return; const { site: { x, y }, size } = place;
    for (let i = many(seconds, 70); i > 0; i--) show.spark(x + Math.random() * size, y + size * (.9 + Math.random() * .3), 1.6, tone(Jubilee.INKS[event][i % 3]), .9, [Math.random() * 10 - 5, 16 + Math.random() * 10, Math.random() * 10 - 5]);
    for (let i = 0; i < 7; i++) show.person(`cheer ${i}`, "VILLAGER", x + size * (i + .5) / 7, y + size + .7 + i % 2 * .3, { clip: "WANDER", turn: Math.PI / 2, owner: 0 });
  }
  Object.assign(Town3, { Toys: { PLAY, END } });
}
