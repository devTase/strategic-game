"use strict";
/* The powers of the heroes and the ring of light in the town in 3D. */
{
  const { V, UNIT, many, guests } = Town3, { METRE } = War3, { chance } = Spells.parts;
  /** These powers go with the hero who uses them. */
  const WITH_HERO = new Set(["HARVEST", "WIND", "WALL", "BANNER", "EMBERS"]), KINDS = { QUAKE: "CRACKS", HOURGLASS: "CLOCK", ROOTS: "ROOTS", METEOR: "SCORCH" };
  const ICE = [1.3, 1.75, 2.1], FALL = 10;
  const toneOf = s => Spells.LIGHT[s.power].split(" ").map(c => (c / 255) ** 2);
  const strengthOf = (s, age) => Math.max(0, Math.min(1, age / 3, (s.most - age) / 6)), hitsOf = s => Array.from({ length: s.hits.length / 2 }, (_, i) => [s.hits[i * 2], s.hits[i * 2 + 1]]);
  /** A place in a circle, more or less the same distance from all others. */
  const within = (i, all, r) => [Math.cos(i * 2.4) * r * Math.sqrt((i + .5) / all), Math.sin(i * 2.4) * r * Math.sqrt((i + .5) / all)];
  const anywhere = r => { const a = Math.random() * 6.283, d = r * Math.sqrt(Math.random()); return [Math.cos(a) * d, Math.sin(a) * d]; };

  // --- Forms

  function crystal(m) { for (let i = 0; i < 7; i++) { const a = i * 2.4, d = i ? .22 + i * .05 : 0, high = i ? .5 + m.random() * .7 : 1.7; m.dye(...ICE).beam(V(Math.cos(a) * d * .5, -.2, Math.sin(a) * d * .5), V(Math.cos(a) * d * 1.7, high, Math.sin(a) * d * 1.7), .26, { skin: "PLASTER", end: .12 }); } }
  function block(m) { m.dye(...ICE); for (let i = 0; i < 6; i++) { const a = i * 1.05; m.beam(V(Math.cos(a) * .3, -.1, Math.sin(a) * .3), V(Math.cos(a) * .36, .75 + m.random() * .4, Math.sin(a) * .36), .46, { skin: "PLASTER", end: .55 }); } }
  function thorns(m) { m.dye(.5, .36, .24); for (let i = 0; i < 9; i++) { const a = i * .698; m.beam(V(Math.cos(a) * .62, -.1, Math.sin(a) * .62), V(Math.cos(a) * .3, .62 + m.random() * .3, Math.sin(a) * .3), .1, { end: .15 }); } }
  function roots(m) { m.dye(.42, .33, .22); for (let i = 0; i < 6; i++) { const a = i * 1.05, at = (d, y, turn) => V(Math.cos(a + turn) * d, y, Math.sin(a + turn) * d); m.beam(at(.95, -.1, 0), at(.6, .45, .25), .17, { end: .8 }).beam(at(.6, .45, .25), at(.3, 1.05, .6), .13, { end: .7 }).beam(at(.3, 1.05, .6), at(.26, 1.4, 1.3), .09, { end: .2 }); } }
  /** A long shield that stands in the ground. */
  function shield(m) {
    m.cloth = 1; m.dye(1.1); const rim = [[0, .05], [.3, .55], [.42, 1.1], [.36, 1.45], [0, 1.6]]; for (let i = 0; i < 4; i++) { const [a, y] = rim[i], [b, z] = rim[i + 1]; m.quad(V(-a, y, .05), V(a, y, .05), V(b, z, .03), V(-b, z, .03), "PLASTER").quad(V(a, y, -.02), V(-a, y, -.02), V(-b, z, -.03), V(b, z, -.03), "PLASTER", { colour: [.5, .5, .5] }); }
    m.cloth = 0; m.dye(.8, .8, .85).rock(0, 1, .06, .13, "PLASTER", 1);
  }
  function shaft(m) { m.dye(.7, .55, .4).beam(V(0, -.1, 0), V(.14, .8, 0), .035); for (const a of [0, 1.57]) m.turn(a * 57).dye(1.4, 1.35, 1.2).box(-.06, .62, -.005, .2, .84, .005, "PLASTER"); m.turn(0); }
  const pole = m => Town3.parts.Things.banner(m, 0, 0, 5.6, 0);

  // --- What each power shows. Each one gets the show, the power, its place, its radius, its strength and its age.

  const drift = (rate, size, up) => (show, s, x, y, r, part, age, seconds) => { for (let i = many(seconds, rate * part); i > 0; i--) { const [dx, dy] = anywhere(r); show.spark(x + dx, y + dy, .3, toneOf(s), size, [0, up, 0]); } };
  const rain = drift(26, .42, 7), held = (key, form, rise) => (show, s, part) => { for (const id of s.held) { const unit = Realm.units.get(id); if (unit) show.move(key, form, unit.x, unit.y, { turn: id, size: Math.max(.05, part) * Math.max(1, show.folk.topOf(unit) / rise) }); } };
  const freeze = held("ICE_BLOCK", block, 1.5), snare = held("THORNS", thorns, 1.9), bind = held("ROOTS", roots, 1.9);
  const beams = (show, s, part, high, r = .3) => hitsOf(s).forEach(([x, y], i) => show.pillar(`${s.id} ${i}`, { x, y, r, high: high * METRE, tone: toneOf(s), part: part * .8 }, performance.now()));
  /** The powers with their blow behind them. The page makes their objects new with each answer, so this needs their numbers. */
  const done = new Set(), isFirst = s => !done.has(s.id) && Boolean(done.add(s.id));
  const burst = (show, s, amount) => { if (!isFirst(s)) return; for (const [x, y] of hitsOf(s)) for (let i = 0; i < amount; i++) { const a = i * 2.4; show.spark(x, y, 1, toneOf(s), .5, [Math.cos(a) * 5, 2 + Math.random() * 8, Math.sin(a) * 5]); } };

  const SHOWS = {
    HARVEST: rain,
    MEND(show, s, x, y, r, part, age, seconds) { for (const [hx, hy] of hitsOf(s)) for (let i = many(seconds, 9 * part); i > 0; i--) show.spark(hx + (Math.random() - .5) * 3, hy + (Math.random() - .5) * 3, 1 + Math.random() * 3, toneOf(s), .45, [0, 4, 0]); },
    /** Dust that goes around the hero. */
    WIND(show, s, x, y, r, part, age, seconds) { for (let i = many(seconds, 34 * part); i > 0; i--) { const a = Math.random() * 6.283, d = r * (.35 + .6 * Math.random()); show.spark(x + Math.cos(a) * d, y + Math.sin(a) * d, .3 + Math.random() * 2, [.55, .58, .55], .38, [-Math.sin(a) * 11, 1, Math.cos(a) * 11]); } },
    SNARE(show, s, x, y, r, part) { snare(show, s, part); },
    WALL(show, s, x, y, r, part, age) { for (let i = 0; i < 18; i++) { const a = i * .349; show.move("SHIELD", shield, x + Math.cos(a) * r * .96, y + Math.sin(a) * r * .96, { turn: Math.PI / 2 - a, owner: 0, up: -1.7 * (1 - Math.min(part, Math.max(0, age - i * .12) / 4)) }); } },
    /** The arrows that are down stay in the ground. */
    VOLLEY(show, s, x, y, r, part, age) { for (let i = 0; i < Math.min(60, (age - 4) / .42); i++) { const [dx, dy] = within(i, 60, r); show.move("SHAFT", shaft, x + dx, y + dy, { turn: 2 + chance(i) * .5, size: Math.min(1, part * 2) }); } },
    GOLD(show, s, x, y, r, part) { burst(show, s, 26); beams(show, s, part, 9); },
    PRAYER(show, s, x, y, r, part, age, seconds) { beams(show, s, part, 8); show.pillar(`${s.id} me`, { x, y, r: .6, high: 16 * METRE, tone: toneOf(s), part }, performance.now()); rain(show, s, x, y, r, part, age, seconds); },
    FROST(show, s, x, y, r, part) { for (let i = 0; i < 24; i++) { const [dx, dy] = within(i, 24, r); show.move("CRYSTAL", crystal, x + dx, y + dy, { turn: i, size: part * (.8 + chance(i) * .9) }); } freeze(show, s, part); },
    QUAKE(show, s, x, y, r, part, age, seconds) { if (age < 9) for (let i = many(seconds, 60); i > 0; i--) { const [dx, dy] = anywhere(r); show.onDust(x + dx, y + dy, 3.2); } },
    BANNER(show, s, x, y, r, part, age, seconds) { show.move("BANNER", pole, x + .35, y - .35, { owner: 0, size: part }); rain(show, s, x, y, r, part, age, seconds); },
    STORM() {},
    DAWN(show, s, x, y, r, part, age, seconds) { show.pillar(`${s.id} me`, { x, y, r: 1.5, high: 34 * METRE, tone: toneOf(s), part: part * 1.3 }, performance.now()); beams(show, s, part, 7, .22); rain(show, s, x, y, r, part, age, seconds); },
    /** What the enemies lose goes to the hero. */
    REAP(show, s, x, y, r, part, age, seconds) { for (const [hx, hy] of hitsOf(s)) for (let i = many(seconds, 16 * part); i > 0; i--) show.spark(hx, hy, 1, toneOf(s), .5, [(x - hx) * UNIT, 1, (y - hy) * UNIT]); },
    METEOR(show, s, x, y, r, part, age, seconds) { if (age < FALL) star(show, x, y, 1 - age / FALL, seconds); else if (isFirst(s)) crash(show, x, y, r); },
    ROOTS(show, s, x, y, r, part) { bind(show, s, part); },
    EMBERS(show, s, x, y, r, part, age, seconds) { const at = show.things.place(x, y); for (let i = many(seconds, 46 * part); i > 0; i--) { const a = Math.random() * 6.283, d = r * (.5 + Math.random() * .45) * UNIT; show.air.blow([at.x + Math.cos(a) * d, at.y + .3, at.z + Math.sin(a) * d], [-Math.sin(a) * 3, 3.4, Math.cos(a) * 3], 1.5); } },
    HOURGLASS(show, s, x, y, r, part) { freeze(show, s, part * .9); }
  };
  /** A rock on fire comes down from the sky. */
  function star(show, x, y, far, seconds) {
    const tx = x - far * 9, ty = y - far * 9, up = far * 46; show.move("STAR", m => m.dye(.5, .4, .34).rock(0, 0, 0, .9, "RUBBLE", 1), tx, ty, { up, turn: far * 9, roll: far * 7 });
    const at = show.things.place(tx, ty); for (let i = many(seconds, 130); i > 0; i--) show.air.blow([at.x, at.y + up * METRE, at.z], [-5, 9, -5], 2.6);
  }
  function crash(show, x, y, r) {
    const at = show.things.place(x, y); for (let i = 0; i < 90; i++) { const a = i * 2.4, d = UNIT * r * (.3 + Math.random() * .7); show.air.blow([at.x, at.y + 1, at.z], [Math.cos(a) * d, 2 + Math.random() * 12, Math.sin(a) * d], 3.2); } for (let i = 0; i < 40; i++) { const [dx, dy] = anywhere(r * .9); show.onDust(x + dx, y + dy, 4.5); }
  }

  guests.moving.push((show, now, seconds) => {
    for (const s of Powers.all().values()) {
      const age = Powers.ageOf(s, now), part = strengthOf(s, age), hero = WITH_HERO.has(s.power) && Realm.units.get(s.hero), { x, y } = hero || s, r = s.range, grow = 1 - (1 - Math.min(1, age / 6)) ** 3;
      show.aura(s.id, { x, y, r: r * grow, kind: KINDS[s.power] ?? "RING", tone: toneOf(s), part: part * .72, age }, now); SHOWS[s.power]?.(show, s, x, y, r, part, age, seconds);
      if (age < 12) show.aura(`${s.id} wave`, { x, y, r: Math.max(.1, r * age / 12), tone: toneOf(s), part: .6 * (1 - age / 12) }, now);
    }
  });

  // --- Lines in the air: lightning, and the arrows that come down

  function bolt(g, lens, s, x, y, i, t) {
    const k = 1 - t / 6, points = Array.from({ length: 11 }, (_, n) => lens.spot(x + (n ? chance(i * 11 + n + Math.floor(t / 2)) - .5 : 0) * .9 + n * .1, y + (n ? chance(i * 7 + n + Math.floor(t / 2)) - .5 : 0) * .9, n * 3.2 * METRE)).filter(([px]) => px > -1e5);
    g.lineJoin = g.lineCap = "round"; for (const [colour, wide] of [[`rgb(150 170 255 / ${.22 * k})`, 16], [`rgb(200 214 255 / ${.5 * k})`, 6], [`rgb(255 255 255 / ${k})`, 2.2]]) { g.beginPath(); points.forEach(([px, py], n) => n ? g.lineTo(px, py) : g.moveTo(px, py)); g.strokeStyle = colour; g.lineWidth = wide; g.stroke(); }
  }
  function volley(g, lens, s, age) {
    g.strokeStyle = "rgb(38 28 18 / .9)"; g.lineWidth = 1.4; for (let i = 0; i < 60; i++) { const t = (age - i * .42) / 4; if (t < 0 || t > 1) continue; const [dx, dy] = within(i, 60, s.range), at = q => lens.spot(s.x + dx - (1 - q) * 5, s.y + dy, (1 - q) * 26 * METRE), a = at(t), b = at(Math.min(1, t + .05)); if (Math.min(a[0], b[0]) < -1e5) continue; g.beginPath(); g.moveTo(...a); g.lineTo(...b); g.stroke(); }
  }
  guests.marks.push((marks, now) => {
    const { g, lens } = marks; for (const s of Powers.all().values()) { const age = Powers.ageOf(s, now); if (s.power === "VOLLEY") volley(g, lens, s, age); if (s.power === "STORM") hitsOf(s).forEach(([x, y], i) => { const t = age - i * 1.1; if (t >= 0 && t < 6) bolt(g, lens, s, x, y, i, t); }); }
  });

  // --- The ring of light around the town

  const ward = { part: 0, circle: null, isStart: true }, PALE = [.3, .68, 1];
  guests.moving.push((show, now, seconds) => {
    const { circle, isShelter } = Realm.state.ward; if (ward.isStart && circle) ward.part = 1; ward.isStart = false;
    ward.circle = circle ?? ward.circle; ward.part = Math.max(0, Math.min(1, ward.part + (circle ? .8 : -1.3) * seconds)); if (!ward.part) { ward.circle = null; return; }
    const [x, y, wide] = ward.circle, r = Math.max(.5, wide * (1 - (1 - ward.part) ** 3)); show.aura("ward", { x, y, r, kind: "RUNES", tone: PALE, part: ward.part * (.85 + Math.sin(now / 700) * .1) }, now);
    for (let i = many(seconds, r * 1.2 * ward.part); i > 0; i--) { const a = Math.random() * 6.283; show.spark(x + Math.cos(a) * r, y + Math.sin(a) * r, .2, PALE, .34, [0, 6, 0]); }
    if (!isShelter) show.dome("ward", { x, y, r, high: r * UNIT * .62, tone: PALE, part: ward.part }, now);
  });
}
