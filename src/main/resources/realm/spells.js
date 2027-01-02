"use strict";
/* What the player sees on the map when a hero uses a power. */
const Spells = {};
{
  /** The light of each power on the ground. */
  const LIGHT = { HARVEST: "240 200 80", MEND: "255 190 96", WIND: "226 244 240", SNARE: "196 150 92", WALL: "214 222 230", VOLLEY: "250 214 130", GOLD: "255 208 72", PRAYER: "255 236 168", FROST: "170 230 255", QUAKE: "196 140 84", BANNER: "255 196 72", STORM: "255 244 170" };
  let g, plane;
  const oval = (x, y, rx, ry, colour) => { g.beginPath(); g.ellipse(x, y, Math.max(0, rx), Math.max(0, ry), 0, 0, 7); g.fillStyle = colour; g.fill(); };
  const line = (points, colour, width) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.strokeStyle = colour; g.lineWidth = width; g.lineCap = "round"; g.lineJoin = "round"; g.stroke(); };
  const poly = (points, colour) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); g.fillStyle = colour; g.fill(); };
  const light = (s, part) => `rgb(${LIGHT[s.power]} / ${Math.max(0, part)})`;
  /** A number from 0 to 1 that is always the same for the same spark. */
  const chance = n => { const x = Math.sin(n * 127.1 + 11.7) * 43758.5453; return x - Math.floor(x); };
  /** The middle and the half width of a power, in the picture. */
  function placeOf(s) { const hero = ["HARVEST", "WIND", "WALL", "BANNER", "EMBERS"].includes(s.power) && Realm.units.get(s.hero), [x, y] = plane(hero ? hero.x : s.x, hero ? hero.y : s.y); return [x, y, s.range * 32 * Math.SQRT2]; }
  const hitsOf = s => Array.from({ length: s.hits.length / 2 }, (_, i) => plane(s.hits[i * 2], s.hits[i * 2 + 1]));
  /** It comes fast and goes away softly. */
  const strengthOf = (s, age) => Math.max(0, Math.min(1, age / 3, (s.most - age) / 6));

  /** What lies on the ground, below everybody. */
  function ground(context, toPlane, now) {
    g = context; plane = toPlane;
    for (const s of Powers.all().values()) {
      const age = Math.max(0, Powers.ageOf(s, now)), part = strengthOf(s, age), [x, y, r] = placeOf(s), grow = 1 - (1 - Math.min(1, age / 6)) ** 3;
      oval(x, y, r * grow, r * grow / 2, light(s, .11 * part));
      g.strokeStyle = light(s, .75 * part); g.lineWidth = 2.4; g.beginPath(); g.ellipse(x, y, r * grow, r * grow / 2, 0, 0, 7); g.stroke();
      if (age < 12) { const wave = r * (age / 12); g.strokeStyle = light(s, .6 * (1 - age / 12)); g.lineWidth = 7; g.beginPath(); g.ellipse(x, y, wave, wave / 2, 0, 0, 7); g.stroke(); }
      GROUND[s.power]?.(s, x, y, r * grow, part, age, now);
    }
  }
  /** What is above the people. */
  function air(context, toPlane, now) {
    g = context; plane = toPlane;
    for (const s of Powers.all().values()) { const age = Powers.ageOf(s, now), [x, y, r] = placeOf(s); AIR[s.power]?.(s, x, y, r, strengthOf(s, age), age, now); }
  }

  const GROUND = {
    QUAKE(s, x, y, r, part) {
      for (let i = 0; i < 9; i++) {
        const points = [[x, y]]; let a = i * .7 + chance(i + 3) * .4;
        for (let k = 1; k <= 5; k++) { a += (chance(i * 7 + k) - .5) * .7; const d = r * k / 5 * (.7 + chance(i) * .3); points.push([x + Math.cos(a) * d, y + Math.sin(a) * d / 2]); }
        line(points, `rgb(24 14 8 / ${.75 * part})`, 5); line(points.map(([px, py]) => [px, py + 1.6]), `rgb(255 140 50 / ${.55 * part})`, 1.4);
      }
    },
    SNARE(s, x, y, r, part) {
      for (const id of s.held) {
        const unit = Realm.units.get(id); if (!unit) continue;
        const [ux, uy] = plane(unit.x, unit.y);
        g.strokeStyle = `rgb(74 50 28 / ${part})`; g.lineWidth = 3; g.beginPath(); g.ellipse(ux, uy, 15, 7.5, 0, 0, 7); g.stroke();
        for (let i = 0; i < 10; i++) { const a = i * .628, tx = ux + Math.cos(a) * 15, ty = uy + Math.sin(a) * 7.5; poly([[tx - 2.4, ty], [tx + 2.4, ty], [ux + Math.cos(a) * 11, ty - 8]], `rgb(214 208 196 / ${part})`); }
      }
    },
    FROST(s, x, y, r, part) {
      for (let i = 0; i < 26; i++) {
        const a = i * 2.4, d = r * Math.sqrt((i + 1) / 27), px = x + Math.cos(a) * d, py = y + Math.sin(a) * d / 2, k = 7 + chance(i) * 9;
        oval(px, py, k * 1.5, k * .7, `rgb(226 246 255 / ${.4 * part})`); poly([[px - k * .32, py], [px + (chance(i + 9) - .5) * 6, py - k * 1.5], [px + k * .32, py]], `rgb(188 232 252 / ${.85 * part})`);
      }
    },
    VOLLEY(s, x, y, r, part, age) {
      for (let i = 0; i < Math.min(60, (age - 4) / .42); i++) { const a = i * 2.4, d = r * Math.sqrt(chance(i)), px = x + Math.cos(a) * d, py = y + Math.sin(a) * d / 2; line([[px, py], [px - 3, py - 13]], `rgb(80 54 30 / ${part})`, 1.6); line([[px - 3, py - 13], [px - 4, py - 17]], `rgb(240 232 214 / ${part})`, 2.6); }
    }
  };

  /** Small lights that go up from the ground around the hero. */
  function sparks(s, x, y, r, part, now, amount, speed, draw) {
    for (let i = 0; i < amount; i++) { const t = (now / speed + chance(i)) % 1, a = chance(i + 40) * 6.283, d = r * Math.sqrt(chance(i + 80)); draw(x + Math.cos(a) * d, y + Math.sin(a) * d / 2 - t * 44, Math.sin(t * 3.1416) * part, i); }
  }
  const AIR = {
    HARVEST: (s, x, y, r, part, age, now) => sparks(s, x, y, r, part, now, 22, 1700, (px, py, k) => { line([[px, py + 9], [px + 1, py]], `rgb(214 168 60 / ${k})`, 1.6); for (let n = 0; n < 3; n++) for (const q of [-1, 1]) oval(px + q * 2, py - n * 3, 1.5, 2.6, `rgb(255 222 110 / ${k})`); }),
    MEND(s, x, y, r, part, age, now) {
      for (const [hx, hy] of hitsOf(s)) for (let i = 0; i < 12; i++) { const t = Math.min(1, age / s.most * 1.2 + chance(i) * .2), a = i * .524, px = hx + Math.cos(a) * (24 + t * 34), py = hy - 18 + Math.sin(a) * (14 + t * 18) - t * 26; oval(px, py, 3.4 * (1 - t) + 1, 3.4 * (1 - t) + 1, light(s, part)); }
    },
    WIND(s, x, y, r, part, age, now) {
      g.lineCap = "round";
      for (let i = 0; i < 9; i++) { const a = now / 420 + i * .7, d = r * (.35 + .62 * chance(i)); g.strokeStyle = light(s, .6 * part); g.lineWidth = 2 + chance(i + 5) * 2; g.beginPath(); g.ellipse(x, y - 8 - chance(i + 2) * 34, d, d / 2, 0, a, a + .75); g.stroke(); }
    },
    WALL(s, x, y, r, part, age) {
      for (let i = 0; i < 16; i++) {
        const a = i * .3927 + .2, px = x + Math.cos(a) * r * .97, rise = Math.min(1, Math.max(0, age - i * .12) / 4), py = y + Math.sin(a) * r * .485 - 16 * rise, k = 11 * rise;
        poly([[px - k, py - k], [px + k, py - k], [px + k * .9, py + k * .3], [px, py + k * 1.3], [px - k * .9, py + k * .3]], `rgb(66 44 26 / ${.8 * part})`); poly([[px - k * .78, py - k * .78], [px + k * .78, py - k * .78], [px + k * .7, py + k * .2], [px, py + k], [px - k * .7, py + k * .2]], `rgb(206 214 222 / ${.8 * part})`); poly([[px, py - k * .78], [px + k * .78, py - k * .78], [px + k * .7, py + k * .2], [px, py + k]], `rgb(120 132 146 / ${.7 * part})`);
      }
    },
    VOLLEY(s, x, y, r, part, age) {
      for (let i = 0; i < 60; i++) { const t = (age - i * .42) / 4; if (t < 0 || t > 1) continue; const a = i * 2.4, d = r * Math.sqrt(chance(i)), px = x + Math.cos(a) * d - (1 - t) * 60, py = y + Math.sin(a) * d / 2 - (1 - t) * 250; line([[px, py], [px - 5, py - 21]], "#3e2a18", 1.8); line([[px, py], [px - 1, py - 4]], "#eef2f5", 2.6); }
    },
    GOLD(s, x, y, r, part, age) {
      for (const [hx, hy] of hitsOf(s)) {
        const t = Math.min(1, age / 4); g.strokeStyle = light(s, part); g.lineWidth = 9 * part; g.lineCap = "round"; g.beginPath(); g.arc(hx, hy - 16, 34, -2.6, -2.6 + t * 3.3); g.stroke(); g.strokeStyle = `rgb(255 255 236 / ${part})`; g.lineWidth = 3 * part; g.stroke();
        for (let i = 0; i < 14; i++) { const k = age / 10, a = i * .449, px = hx + Math.cos(a) * (12 + k * 26), py = hy - 16 - Math.sin(k * 1.57) * (24 + chance(i) * 26) + k * k * 20; oval(px, py, 3.4, 3.4 * Math.abs(Math.cos(age / 2 + i)) + .6, `rgb(200 149 44 / ${part})`); oval(px, py - .6, 2.4, 2.4 * Math.abs(Math.cos(age / 2 + i)), `rgb(255 232 150 / ${part})`); }
      }
    },
    PRAYER(s, x, y, r, part, age, now) {
      for (const [hx, hy] of [...hitsOf(s), [x, y]]) { const beam = g.createLinearGradient(0, hy, 0, hy - 130); beam.addColorStop(0, light(s, .62 * part)); beam.addColorStop(1, light(s, 0)); g.fillStyle = beam; g.beginPath(); g.moveTo(hx - 13, hy); g.lineTo(hx - 21, hy - 130); g.lineTo(hx + 21, hy - 130); g.lineTo(hx + 13, hy); g.closePath(); g.fill(); oval(hx, hy, 15, 7, light(s, .6 * part)); }
      sparks(s, x, y, r, part, now, 16, 1300, (px, py, k) => { line([[px - 3.6, py], [px + 3.6, py]], `rgb(255 250 224 / ${k})`, 2); line([[px, py - 3.6], [px, py + 3.6]], `rgb(255 250 224 / ${k})`, 2); });
    },
    FROST(s, x, y, r, part, age) {
      if (age < 9) for (let i = 0; i < 30; i++) { const a = i * 2.4, d = r * Math.min(1, age / 7) * (.5 + chance(i) * .5); oval(x + Math.cos(a) * d, y + Math.sin(a) * d / 2 - 12, 13, 8, `rgb(236 248 255 / ${.4 * (1 - age / 9)})`); }
      ice(s, part);
    },
    QUAKE(s, x, y, r, part, age) {
      for (let i = 0; i < 24; i++) { const t = age / 14; if (t > 1) break; const a = i * 2.4, d = r * (.2 + .8 * chance(i)) * Math.min(1, t * 2), px = x + Math.cos(a) * d, py = y + Math.sin(a) * d / 2, up = Math.sin(t * 3.1416) * (18 + chance(i + 7) * 34); oval(px, py, 14, 8, `rgb(170 146 112 / ${.5 * (1 - t)})`); poly([[px - 4, py - up], [px, py - up - 5], [px + 5, py - up - 1], [px + 2, py - up + 4]], `rgb(96 80 62 / ${1 - t * .6})`); }
    },
    BANNER(s, x, y, r, part, age, now) {
      const top = y - 96 - Math.min(1, age / 5) * 14, wave = k => Math.sin(now / 170 + k) * 2.4;
      const glow = g.createRadialGradient(x, top + 18, 4, x, top + 18, 56); glow.addColorStop(0, light(s, .55 * part)); glow.addColorStop(1, light(s, 0)); g.fillStyle = glow; g.fillRect(x - 60, top - 40, 120, 120);
      g.globalAlpha = part; line([[x - 17, top + 58], [x - 17, top - 4]], "#5a3a20", 3.4); oval(x - 17, top - 6, 3.4, 3.4, "#ffe08a");
      poly([[x - 16, top], [x - 2, top + wave(0)], [x + 26, top + 2 + wave(1.4)], [x + 17, top + 15 + wave(1.2)], [x + 26, top + 29 + wave(1.4)], [x - 2, top + 28 + wave(0)], [x - 16, top + 28]], "#e2ab35"); poly([[x - 9, top + 19], [x - 9, top + 9], [x - 5, top + 13], [x - 1, top + 7], [x + 3, top + 13], [x + 7, top + 9], [x + 7, top + 19]], "#fff3cc"); g.globalAlpha = 1;
      sparks(s, x, y, r, part, now, 14, 1100, (px, py, k) => poly([[px, py - 6], [px + 3.4, py], [px, py + 6], [px - 3.4, py]], light(s, .9 * k)));
    },
    STORM(s, x, y, r, part, age) {
      hitsOf(s).forEach(([hx, hy], i) => {
        const t = age - i * 1.1; if (t < 0 || t > 6) return;
        const k = 1 - t / 6, points = [[hx, hy - 8]]; for (let n = 1; n <= 9; n++) points.push([hx + (chance(i * 11 + n + Math.floor(t / 2)) - .5) * 44 + n * 5, hy - 8 - n * 34]);
        line(points, `rgb(255 232 130 / ${.4 * k})`, 11); line(points, `rgb(255 252 226 / ${k})`, 3); oval(hx, hy, 34 * (1.2 - k * .5), 17 * (1.2 - k * .5), `rgb(255 244 180 / ${.6 * k})`);
        for (let n = 0; n < 6; n++) { const a = n * 1.05; line([[hx + Math.cos(a) * t * 5, hy - 6 - Math.sin(a) * t * 3], [hx + Math.cos(a) * (t * 5 + 7), hy - 6 - Math.sin(a) * (t * 3 + 4)]], `rgb(255 250 210 / ${k})`, 1.8); }
      });
    }
  };
  /** A block of ice around everybody who is frozen. */
  function ice(s, part) {
    for (const id of s.held) {
      const unit = Realm.units.get(id); if (!unit) continue;
      const [x, y] = plane(unit.x, unit.y), body = Figures.BODIES[unit.kind], tall = (body?.tall ?? (Figures.RIDERS.has(unit.kind) ? 42 : 33)) + 3, w = Math.max(11, (body?.wide ?? 12) * .95);
      poly([[x - w, y + 1], [x - w * 1.08, y - tall * .5], [x - w * .5, y - tall], [x + w * .4, y - tall * 1.04], [x + w * 1.05, y - tall * .55], [x + w * .9, y + 2], [x, y + w * .45]], `rgb(176 226 250 / ${.55 * part})`);
      poly([[x - w * .5, y - tall], [x - w * .1, y - tall * .5], [x - w * .2, y + w * .4], [x - w, y + 1], [x - w * 1.08, y - tall * .5]], `rgb(236 250 255 / ${.42 * part})`); line([[x + w * .4, y - tall * 1.04], [x + w * .3, y - tall * .45], [x + w * .9, y + 2]], `rgb(255 255 255 / ${.6 * part})`, 1.2);
    }
  }

  Object.assign(Spells, { ground, air, plane: (x, y) => plane(x, y), LIGHT, GROUND, AIR, parts: { oval, line, poly, light, chance, hitsOf, sparks, ice, get g() { return g; } } });
}
