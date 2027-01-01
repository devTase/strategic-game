"use strict";
/* The black tower in the middle of a world, in 3D: the tower, the burnt village around it, and the signs of who holds it. */
{
  const { V, guests, many, Names } = Town3, { METRE } = War3, { SIDES } = Town3.parts;
  const BLACK = [.3, .28, .3], PALE = [.42, .39, .41], IRON = [.13, .12, .13], HOT = [7, 2.2, .35], BURNT = [.24, .19, .16], ASH = [.62, .58, .55], HALF = 3;
  const round = (r, a, y) => V(Math.sin(a) * r, y, Math.cos(a) * r), each = (n, act) => { for (let i = 0; i < n; i++) act(i / n * Math.PI * 2, i); };

  // --- The tower

  const drum = (m, line, n = 12) => m.dye(...BLACK).lathe(0, 0, line, n, "STONE", { rough: .018, dark: y => .55 + .45 * Math.min(1, Math.max(0, y) / 9) });
  /** A floor that stands out, with teeth of iron on it. */
  function crown(m, r, y, teeth, long) {
    m.dye(...PALE).lathe(0, 0, [[r - .9, y - 1.6], [r, y - .3], [r, y + .5], [r - .7, y + .5], [0, y + .52]], 12, "STONE"); m.dye(...IRON);
    each(teeth, a => m.beam(round(r - .25, a, y + .3), round(r + long * .5, a, y + long), .34, { skin: "SMOOTH", end: .06 }));
  }
  /** A narrow window with a fire behind it. */
  function slit(m, a, r, y, high = 1.7) { m.turn(a * 180 / Math.PI); m.box(-.34, y - .1, r - .25, .34, y + high + .3, r + .05, "STONE", { colour: IRON }).box(-.17, y + .1, r - .2, .17, y + high, r + .09, "SMOOTH", { colour: HOT }); m.turn(0); }
  function turret(m, a, far, r, high) {
    const x = Math.sin(a) * far, z = Math.cos(a) * far; m.dye(...BLACK).lathe(x, z, [[r * 1.25, -1], [r * 1.1, 1.5], [r, high * .7], [r * 1.3, high - .6], [r * 1.3, high + .4]], 9, "STONE", { rough: .02, dark: y => .55 + .45 * Math.min(1, Math.max(0, y) / 9) });
    m.dye(.3, .24, .25).lathe(x, z, [[r * 1.55, high + .2], [r * .7, high + 3.4], [.05, high + 8]], 9, "SLATE"); m.dye(...IRON).beam(V(x, high + 7.6, z), V(x, high + 10, z), .1, { skin: "SMOOTH", end: .2 });
    m.turn(0, x, 0, z); for (const b of [a - .4, a + .5]) { m.box(Math.sin(b) * r - .14, high * .6, Math.cos(b) * r - .14, Math.sin(b) * r + .14, high * .6 + 1.3, Math.cos(b) * r + .14, "SMOOTH", { colour: HOT }); } m.turn(0);
  }
  /** Each claw holds the fire at the top. */
  function claws(m) { m.dye(...BLACK); each(7, a => { m.beam(round(2.3, a, 38.5), round(4.5, a, 42.5), .95, { skin: "STONE", end: .85 }).beam(round(4.5, a, 42.2), round(4, a, 46.4), .8, { skin: "STONE", end: .7 }).beam(round(4, a, 46.2), round(1.9, a, 50), .56, { skin: "STONE", end: .1 }); }); }
  function door(m) {
    m.box(-2.5, -1, 5.4, 2.5, 7.4, 7.5, "STONE", { colour: PALE, rows: 4, dark: [.6, 1] }); m.tri(V(-2.9, 7.3, 7.55), V(2.9, 7.3, 7.55), V(0, 10.6, 7.3), "STONE", { colour: PALE }); m.box(-1.55, 0, 7.3, 1.55, 5.2, 7.56, "SMOOTH", { colour: HOT.map(c => c * .35), dark: [1.6, .3], rows: 4 });
    m.dye(...IRON); for (let x = -1.4; x <= 1.5; x += .4) m.beam(V(x, 1.9 + Math.abs(x) * .35, 7.66), V(x, 5.3, 7.66), .13, { skin: "SMOOTH" }); for (const y of [3, 4.2]) m.beam(V(-1.6, y, 7.66), V(1.6, y, 7.66), .12, { skin: "SMOOTH" }); for (let x = -1.4; x <= 1.5; x += .4) m.beam(V(x, 1.95 + Math.abs(x) * .35, 7.66), V(x, 1.2 + Math.abs(x) * .35, 7.66), .16, { skin: "SMOOTH", end: .05 });
    for (const s of SIDES) { m.dye(...BLACK).beam(V(s * 2.4, 7, 7.3), V(s * 3.1, 10.6, 7.6), .6, { skin: "STONE", end: .1 }); m.beam(V(s * 1.5, 12.2, 6.1), V(s * .55, 11.5, 6.35), .55, { skin: "SMOOTH", colour: HOT, end: .4 }); brazier(m, s * 3.6, 9.6); }
    for (let i = 0; i < 5; i++) m.dye(...PALE).box(-2.1 - i * .28, -1.2, 7.4 + i * .5, 2.1 + i * .28, .1 - i * .16, 8 + i * .5, "STONE", { dark: [.6, .95] });
  }
  function brazier(m, x, z) { m.dye(...PALE).lathe(x, z, [[.62, -.6], [.5, .3], [.34, .6], [.34, 1.7], [.8, 2.2], [.8, 2.5], [.55, 2.4], [0, 2.3]], 8, "STONE").vent(x, 2.5, z, 1.3, 1); }
  function tower(m) {
    drum(m, [[7.7, -2], [7.5, 1.1], [6.7, 1.7], [6.25, 2.2], [5.1, 17.2]], 14); crown(m, 5.9, 18.6, 16, 2.1); drum(m, [[4.3, 18.8], [4, 20], [3.3, 31]]); crown(m, 4.2, 32.3, 12, 1.7); drum(m, [[2.7, 32.4], [2.3, 39]]); crown(m, 3, 40, 9, 1); claws(m);
    each(8, (a, i) => { if (i) m.dye(...BLACK).beam(round(8, a, -1), round(5.6, a, 15.5), 1.25, { skin: "STONE", wide: 1, rough: .03, end: .7 }).beam(round(7.5, a, 2.8), round(8.3, a, 6.6), .5, { skin: "STONE", end: .05 }); });
    [[.8, 7.2, 1.55, 17], [2.3, 7.4, 1.35, 13], [3.9, 7.1, 1.7, 21], [5.45, 7.3, 1.4, 15]].forEach(t => turret(m, ...t)); door(m);
    for (const [a, r, y] of [[.42, 5.85, 8], [1.55, 5.7, 10], [2.7, 5.9, 7], [3.14, 5.55, 12], [4.7, 5.7, 10], [5.85, 5.85, 8], [.3, 3.95, 22], [1.6, 3.8, 25], [2.8, 3.95, 22.5], [4.2, 3.75, 25.5], [5.6, 3.9, 23], [.1, 2.5, 34.5], [2.2, 2.5, 34.5], [4.3, 2.5, 34.5]]) slit(m, a, r, y);
    m.vent(0, 42.4, 0, 4.6, 1).vent(0, 41.4, 0, 3, 1);
  }
  /** Long cloths in the colours of who holds the tower. */
  function cloths(m) { m.cloth = 1; for (const [a, r, top] of [[0, 4.35, 31], [2.1, 4.35, 31], [4.2, 4.35, 31], [1.05, 6.1, 17], [5.24, 6.1, 17]]) { m.turn(a * 180 / Math.PI); for (const [z, x] of [[r, 1], [r - .05, -1]]) m.dye(1.25).quad(V(-.85 * x, top - 9, z + .25), V(.85 * x, top - 9, z + .25), V(.85 * x, top, z), V(-.85 * x, top, z), "SMOOTH", { rows: 5, dark: [.7, 1] }); } m.turn(0); m.cloth = 0; }
  function bat(m) { m.dye(.08, .07, .08); for (const s of SIDES) m.tri(V(0, 0, .22), V(s * .9, .28, -.1), V(0, 0, -.25), "SMOOTH").tri(V(0, 0, -.25), V(s * .9, .28, -.1), V(0, 0, .22), "SMOOTH"); }

  // --- The burnt village

  /** A wall that fell: each piece of it has a different height. */
  function broken(m, from, to, high, colour, skin = "RUBBLE") { const n = 7; for (let i = 0; i < n; i++) { const a = from.clone().lerp(to, i / n), b = from.clone().lerp(to, (i + 1) / n), top = high * (.35 + m.random() * .65), way = b.clone().sub(a).normalize(), side = V(way.z, 0, -way.x).multiplyScalar(.22), lift = y => p => V(p.x, y, p.z); const c = [a.clone().sub(side), b.clone().sub(side), b.clone().add(side), a.clone().add(side)], low = c.map(lift(-.5)), up = c.map(lift(top)); for (let k = 0; k < 4; k++) { const j = (k + 1) % 4; m.quad(low[j], low[k], up[k], up[j], skin, { colour, dark: [.5, .9], rows: 2 }); } m.quad(up[3], up[2], up[1], up[0], skin, { colour: colour.map(x => x * .75) }); } }
  const rubble = (m, count) => { for (let i = 0; i < count; i++) m.dye(...(i % 3 ? ASH : BURNT)).rock((m.random() - .5) * 4.4, .05, (m.random() - .5) * 4.4, .14 + m.random() * .28, "RUBBLE"); };
  const bones = (m, x, z, high) => { m.dye(...BURNT).log(x, z, .07, -.2, high, { n: 5, point: .1 }); m.dye(1.3, 1.22, 1).rock(x, high, z, .2, "SMOOTH", 1.15); };
  const beam = (m, a, b, thick = .2) => m.beam(a, b, thick, { colour: BURNT });
  const RUINS = [
    m => { broken(m, V(-2, 0, -2), V(2, 0, -2), 3.4, ASH); broken(m, V(-2, 0, 2), V(-2, 0, -2), 3, ASH); broken(m, V(2, 0, -2), V(2, 0, 1), 1.8, ASH); broken(m, V(.6, 0, 2), V(-2, 0, 2), 1.3, ASH); rubble(m, 16); beam(m, V(-1.6, 0, 1), V(.6, 3.3, -1.9)); beam(m, V(1.4, 0, .4), V(-1.9, 2.5, -1)); beam(m, V(.2, 0, 1.8), V(1.8, 1.7, -1.7), .16); m.vent(.2, .5, 0, .8); },
    m => { for (const [x, z, k] of [[-1.3, -1, 1.1], [1.2, .5, 1.4], [-.9, 1.6, .8]]) deadTree(m, x, z, k); rubble(m, 6); },
    m => { m.dye(...ASH).box(-1, -.4, -.9, .6, 2, .7, "RUBBLE", { dark: [.5, .8], rows: 2 }).box(-.75, 2, -.65, .35, 6.3, .45, "RUBBLE", { rows: 5, dark: [.9, .5] }); m.box(-.55, .1, .6, .2, 1.2, .76, "LOGS", { colour: [.03, .03, .03] }); broken(m, V(-2.1, 0, -2), V(2, 0, -2.1), 1.6, ASH); broken(m, V(2, 0, -2), V(2.1, 0, 1.6), 1, ASH); rubble(m, 14); beam(m, V(.5, 1.9, .5), V(1.8, 0, 1.9)); m.vent(-.2, 6.3, -.1, .8); },
    m => { broken(m, V(-.8, 0, -2.2), V(-.8, 0, 2), 4, ASH, "STONE"); broken(m, V(-.8, 0, -2.1), V(2, 0, -2), 2.9, ASH, "STONE"); rubble(m, 18); bones(m, .9, .6, 2); bones(m, 1.7, 1.2, 1.6); bones(m, .2, 1.8, 1.8); },
    m => { m.dye(...ASH).lathe(0, 0, [[1.25, -.5], [1.2, .9], [.95, .9], [.9, -.3]], 12, "RUBBLE", { rough: .08, dark: y => .6 + .3 * y }); m.dye(.02).lathe(0, 0, [[.95, .1], [0, .1]], 12, "SMOOTH"); beam(m, V(-1.2, -.2, 0), V(-1.1, 2.5, 0)); beam(m, V(1.2, -.2, 0), V(.7, 1.9, .2)); beam(m, V(-1.3, 2.4, 0), V(.9, 1.8, .2), .16); rubble(m, 9); }
  ];
  function deadTree(m, x, z, k) {
    const grow = (from, a, tilt, long, thick, left) => { const to = from.clone().add(V(Math.cos(a) * Math.sin(tilt) * long, Math.cos(tilt) * long, Math.sin(a) * Math.sin(tilt) * long)); m.beam(from, to, thick, { colour: BURNT, end: .6 }); if (left) for (let i = 0; i < 3; i++) grow(to.clone(), a + i * 2.1 + m.random(), .35 + m.random() * .6, long * .68, thick * .58, left - 1); };
    grow(V(x, -.3, z), m.random() * 6, .1, 2.1 * k, .36 * k, 3);
  }

  // --- On the map

  const toneOf = colour => { const c = new THREE.Color(colour); return [c.r, c.g, c.b]; }, state = () => Realm.state.throne;
  guests.still.push(show => {
    for (const site of Realm.sites.values()) {
      if (site.structure === "RUIN") { const look = Town3.lookOf(site) % RUINS.length; show.stand(`RUIN ${look}`, RUINS[look], site.x + 1, site.y + 1, { thing: site, turn: (Town3.lookOf(site) >> 4) % 4 * Math.PI / 2 }); }
      if (site.structure !== "BLACK_TOWER") continue; const { holder = -1 } = state() ?? {}; show.stand("BLACK_TOWER", tower, site.x + HALF, site.y + HALF, { thing: site }); if (holder >= 0) show.stand("TOWER_CLOTHS", cloths, site.x + HALF, site.y + HALF, { owner: holder });
    }
  });
  function bats(show, x, y, now) { for (let i = 0; i < 9; i++) { const a = now / (2600 + i * 260) + i * 1.7, r = 2.6 + i * .5, isUp = Math.sin(now / 90 + i * 2); show.move("BAT", bat, x + Math.cos(a) * r, y + Math.sin(a) * r, { up: 36 + i * 1.6 + Math.sin(now / 500 + i), turn: -a, roll: isUp * .5, size: 1.1 + isUp * .15 }); } }
  guests.moving.push((show, now, seconds) => {
    const throne = state(); if (!throne) return; const [x, y] = throne.place, { village, range } = Realm.rules.throne, tone = toneOf(Gloom.inkOf(throne)), isHeld = throne.holder >= 0;
    if (!show.things.isNear(show.things.place(x, y))) return;
    show.aura("village", { x, y, r: village + 2, kind: "SCORCH", tone: [.1, .02, .004] }, now); bats(show, x, y, now); for (let i = many(seconds, 9); i > 0; i--) show.spark(x + Math.random() - .5, y + Math.random() - .5, 43, tone, 1.1, [Math.random() * 6 - 3, 16, Math.random() * 6 - 3]);
    if (isHeld) show.pillar("throne", { x, y, r: .8, high: 60 * METRE, up: 43 * METRE, tone, part: .6 + Math.sin(now / 700) * .1 }, now);
    if (throne.taker < 0 && !Realm.selection.has(throne.site)) return;
    show.aura("taking", { x, y, r: range, kind: "DASHES", tone: throne.isContested ? [1, .12, .05] : throne.taker < 0 ? [.8, .7, .5] : toneOf(colourOf(throne.taker)) }, now);
  });
  /** Fire that falls from the sky on an enemy of the holder. */
  Town3.blasts.BLACK_TOWER = (show, s, t) => { const far = 1 - Math.min(1, t), at = show.things.place(s.toX - far * 3, s.toY - far * 3); for (let i = 0; i < 4; i++) show.air.blow([at.x, at.y + far * 24 * METRE, at.z], [-2, 5, -2], 1.7); };
  /** The name of who holds the tower, and how far somebody is who takes it. */
  guests.marks.push(marks => {
    const throne = state(), at = throne && Names.spotOf(marks, ...throne.place, 53, 190); if (!at) return; const { g } = marks, [x, y] = at, sign = MapView.signOf(throne.holder < 0 ? "sign:throne" : "sign:CROWN");
    Names.plate(g, x, y, Words.say(throne.holder < 0 ? "The Black Tower" : Realm.rules.names[throne.holder]), Gloom.inkOf(throne), left => g.drawImage(sign, left + 2, y - 11, 22, 22)); if (throne.taker < 0) return;
    g.fillStyle = "rgb(18 11 6 / .9)"; g.fillRect(x - 61, y + 19, 122, 10); g.fillStyle = throne.isContested ? "#e0604a" : throne.taker === 0 ? "#ffd873" : colourOf(throne.taker); g.fillRect(x - 60, y + 20, 120 * Math.min(1, throne.seconds / Realm.rules.throne.seconds), 8);
  });
}
