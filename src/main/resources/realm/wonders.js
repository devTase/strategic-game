"use strict";
/* The powers of the mythic heroes: their signs, their pictures on the map and their sounds. */
{
  const { oval, line, poly, light, chance, hitsOf, sparks, ice } = Spells.parts, pen = Spells.parts;

  Object.assign(Spells.LIGHT, { DAWN: "255 214 110", REAP: "127 232 192", METEOR: "255 150 70", ROOTS: "150 220 100", EMBERS: "255 120 50", HOURGLASS: "200 170 255" });
  Object.assign(Powers.NOISE, { DAWN: "daybreak", REAP: "reaping", METEOR: "starfall", ROOTS: "roots", EMBERS: "dragonfire", HOURGLASS: "hourglass" });

  // --- On the map

  Object.assign(Spells.GROUND, {
    ROOTS(s, x, y, r, part, age) {
      for (let i = 0; i < 14; i++) {
        const a = i * .449 + chance(i) * .3, grow = Math.min(1, age / 8), points = [];
        for (let k = 0; k <= 6; k++) { const d = r * grow * k / 6, turn = a + Math.sin(k * 1.3 + i) * .16; points.push([x + Math.cos(turn) * d, y + Math.sin(turn) * d / 2]); }
        line(points, `rgb(58 40 22 / ${.85 * part})`, 5); line(points, `rgb(122 160 70 / ${.7 * part})`, 1.6);
      }
    },
    METEOR(s, x, y, r, part, age) {
      if (age < 10) { pen.g.strokeStyle = light(s, .4 + age * .05); pen.g.lineWidth = 3; pen.g.beginPath(); pen.g.ellipse(x, y, r * (1.6 - age * .06), r * (.8 - age * .03), 0, 0, 7); pen.g.stroke(); return; }
      oval(x, y, r * .8, r * .4, `rgb(30 18 10 / ${.7 * part})`); oval(x, y, r * .5, r * .25, `rgb(255 120 40 / ${.6 * part})`);
    },
    HOURGLASS(s, x, y, r, part, age) {
      const g = pen.g; g.save(); g.translate(x, y); g.scale(1, .5); g.strokeStyle = light(s, .7 * part); g.lineWidth = 4;
      for (let i = 0; i < 12; i++) { const a = i * .5236; g.beginPath(); g.moveTo(Math.cos(a) * r * .84, Math.sin(a) * r * .84); g.lineTo(Math.cos(a) * r * .97, Math.sin(a) * r * .97); g.stroke(); }
      for (const [a, k, w] of [[-age * .5, .78, 5], [-age * .06, .5, 8]]) { g.lineWidth = w; g.beginPath(); g.moveTo(0, 0); g.lineTo(Math.cos(a) * r * k, Math.sin(a) * r * k); g.stroke(); }
      g.restore();
    }
  });

  /** A flame that stands at a place and moves a little. */
  function flame(x, y, size, part, now, seed) {
    const lean = Math.sin(now / 120 + seed * 5) * size * .25;
    poly([[x - size * .5, y], [x - size * .4, y - size * .7], [x + lean, y - size * 1.8], [x + size * .4, y - size * .7], [x + size * .5, y]], `rgb(255 110 30 / ${.7 * part})`);
    poly([[x - size * .25, y], [x + lean * .6, y - size], [x + size * .25, y]], `rgb(255 226 120 / ${.9 * part})`);
  }

  Object.assign(Spells.AIR, {
    DAWN(s, x, y, r, part, age, now) {
      const g = pen.g, up = Math.min(1, age / 10), top = y - 70 - up * 60, glow = g.createRadialGradient(x, top, 4, x, top, 90);
      glow.addColorStop(0, `rgb(255 250 220 / ${part})`); glow.addColorStop(.25, light(s, .7 * part)); glow.addColorStop(1, light(s, 0)); g.fillStyle = glow; g.fillRect(x - 90, top - 90, 180, 180);
      for (let i = 0; i < 12; i++) { const a = i * .5236 + age * .02; line([[x + Math.cos(a) * 32, top + Math.sin(a) * 32], [x + Math.cos(a) * (52 + i % 2 * 16), top + Math.sin(a) * (52 + i % 2 * 16)]], light(s, .8 * part), 3); }
      for (const [hx, hy] of hitsOf(s)) line([[x, top], [hx, hy - 8]], light(s, .35 * part), 3);
      sparks(s, x, y, r, part, now, 20, 1200, (px, py, k) => oval(px, py, 2.4, 2.4, `rgb(255 244 190 / ${k})`));
    },
    REAP(s, x, y, r, part, age) {
      const g = pen.g, turn = Math.min(1, age / 7) * 6.6 - 1.2; g.save(); g.translate(x, y - 12); g.scale(1, .5); g.lineCap = "round";
      for (let i = 0; i < 9; i++) { g.strokeStyle = light(s, part * (1 - i / 9)); g.lineWidth = 16 - i; g.beginPath(); g.arc(0, 0, r * .8, turn - (i + 1) * .16, turn - i * .16); g.stroke(); } g.restore();
      for (const [hx, hy] of hitsOf(s)) { const t = Math.min(1, age / 14), px = hx + (x - hx) * t, py = hy + (y - hy) * t - 18 - Math.sin(t * 3.14) * 26; oval(px, py, 7, 7, light(s, .4 * part)); oval(px, py, 3, 3, `rgb(230 255 246 / ${part})`); }
    },
    METEOR(s, x, y, r, part, age) {
      if (age < 10) {
        const t = age / 10, px = x + (1 - t) * 190, py = y - (1 - t) * 420;
        for (let i = 9; i >= 0; i--) oval(px + i * 9, py - i * 20, 15 - i * 1.2, 15 - i * 1.2, `rgb(255 ${220 - i * 16} ${120 - i * 11} / ${.8 - i * .07})`);
        oval(px, py, 14, 14, "#4a4038"); oval(px - 3, py + 3, 8, 8, "#ffb04a"); return;
      }
      const t = (age - 10) / 12; if (t > 1) return;
      oval(x, y - 10, r * (.5 + t * .7), r * (.36 + t * .4), `rgb(255 200 110 / ${.6 * (1 - t)})`);
      for (let i = 0; i < 26; i++) { const a = i * 2.4, d = r * (.3 + chance(i)) * t, up = Math.sin(t * 3.14) * (30 + chance(i + 5) * 60); oval(x + Math.cos(a) * d, y + Math.sin(a) * d / 2 - up, 4, 4, i % 2 ? `rgb(80 70 62 / ${1 - t * .5})` : `rgb(255 160 60 / ${1 - t})`); }
    },
    ROOTS(s, x, y, r, part) {
      for (const id of s.held) {
        const unit = Realm.units.get(id); if (!unit) continue; const [ux, uy] = Spells.plane(unit.x, unit.y);
        for (const k of [-1, 1]) { line([[ux + k * 14, uy + 3], [ux + k * 11, uy - 10], [ux + k * 2, uy - 15], [ux - k * 6, uy - 11]], `rgb(74 52 28 / ${part})`, 3.6); oval(ux + k * 10, uy - 12, 3.4, 2, `rgb(150 214 92 / ${part})`); }
      }
    },
    EMBERS(s, x, y, r, part, age, now) {
      for (let i = 0; i < 22; i++) { const a = i * .571 + now / 1500, d = r * (.55 + chance(i) * .42); flame(x + Math.cos(a) * d, y + Math.sin(a) * d / 2, 10 + chance(i + 3) * 8, part, now, i); }
      sparks(s, x, y, r, part, now, 24, 900, (px, py, k) => oval(px, py, 1.8, 1.8, `rgb(255 190 80 / ${k})`));
    },
    HOURGLASS(s, x, y, r, part, age, now) {
      const at = y - 96, k = 1 + Math.sin(now / 260) * .04; poly([[x - 18 * k, at - 28], [x + 18 * k, at - 28], [x + 3, at], [x + 18 * k, at + 28], [x - 18 * k, at + 28], [x - 3, at]], `rgb(226 212 255 / ${.5 * part})`);
      const sand = age / s.most; poly([[x - 14 * (1 - sand), at - 22 * (1 - sand)], [x + 14 * (1 - sand), at - 22 * (1 - sand)], [x, at]], `rgb(255 206 90 / ${part})`); poly([[x - 15, at + 26], [x + 15, at + 26], [x, at + 26 - 20 * sand]], `rgb(255 206 90 / ${part})`);
      for (const q of [-28, 28]) line([[x - 21, at + q], [x + 21, at + q]], `rgb(226 171 53 / ${part})`, 4); ice(s, .7 * part);
    }
  });

  // --- The signs, 32 x 32

  const sign = Pictures.pen, ring = (r, colour, width) => { sign.g.beginPath(); sign.g.arc(16, 16, r, 0, 7); sign.g.strokeStyle = colour; sign.g.lineWidth = width; sign.g.stroke(); };
  Object.assign(Pictures.SIGNS, {
    pDAWN() { for (let i = 0; i < 9; i++) { const a = -3.05 + i * .37; sign.stroke([[16 + Math.cos(a) * 11, 21 + Math.sin(a) * 11], [16 + Math.cos(a) * 15.4, 21 + Math.sin(a) * 15.4]], "#ffe08a", 2.6); } sign.oval(16, 21, 8.4, 8.4, "#ffb52e"); sign.oval(16, 20, 5.6, 5.4, "#fff0b0"); sign.poly([[1, 22], [31, 22], [31, 31], [1, 31]], "#7a4a22"); sign.stroke([[1, 22], [31, 22]], "#ffd873", 1.8); },
    pREAP() { sign.stroke([[8, 31], [20, 3]], "#6b5a4a", 2.8); sign.g.beginPath(); sign.g.moveTo(18, 4); sign.g.bezierCurveTo(30, 4, 33, 14, 29, 24); sign.g.bezierCurveTo(28, 14, 24, 10, 16, 10); sign.g.fillStyle = "#bff5de"; sign.g.fill(); sign.oval(7, 10, 3.4, 3.4, "rgb(127 232 192 / .5)"); sign.oval(7, 10, 1.6, 1.6, "#e6fff6"); },
    pMETEOR() { sign.poly([[31, 1], [17, 22], [9, 14]], "#ff8a3c"); sign.poly([[31, 1], [15, 20], [11, 16]], "#ffe08a"); sign.oval(11, 20, 8, 8, "#5a4e46"); sign.oval(9, 22, 4.4, 4.4, "#ffa23c"); sign.stroke([[2, 30], [24, 30]], "#c8965a", 2); },
    pROOTS() { for (const k of [-1, 1]) { sign.stroke([[16, 14], [16 + k * 5, 20], [16 + k * 4, 25], [16 + k * 11, 30]], "#a8743e", 2.8); sign.stroke([[16, 18], [16 + k * 1.6, 24], [16 + k * 1, 31]], "#8a5c30", 2.2); } sign.stroke([[16, 18], [16, 9]], "#a8743e", 3.4); for (const [x, y, r] of [[10, 8, 5], [22, 8, 5], [16, 5, 5.4]]) sign.oval(x, y, r, r * .86, y < 6 ? "#a8e868" : "#6fbf4a"); },
    pEMBERS() { sign.poly([[16, 1], [22, 10], [27, 9], [27, 22], [22, 30], [10, 30], [5, 22], [7, 12], [11, 15]], "#e8482a"); sign.poly([[17, 9], [22, 18], [20, 28], [12, 28], [10, 21], [14, 20]], "#ffa23c"); sign.poly([[16, 18], [19, 24], [17, 29], [13, 28], [13, 24]], "#fff0b0"); },
    pHOURGLASS() { ring(14.4, "rgb(200 170 255 / .55)", 2); sign.poly([[8, 6], [24, 6], [17.4, 16], [24, 26], [8, 26], [14.6, 16]], "#e6dcff"); sign.poly([[11.4, 10], [20.6, 10], [16, 16.4]], "#ffc94a"); sign.poly([[9.6, 25], [22.4, 25], [16, 19]], "#ffc94a"); for (const y of [5, 27]) sign.stroke([[6, y], [26, y]], "#e2ab35", 3); }
  });

  // --- The sounds

  const V = Voices, SOUNDS = Sound.SOUNDS, { either, row, brass, knock } = Sound.parts;
  Object.assign(SOUNDS, {
    /** A mythic hero: the chest of a legend, and then a second and higher call. */
    chest4: (c, o, t) => { SOUNDS.chest3(c, o, t); brass(c, o, t + 2.4, [[[57, 62, 66, 69], .3], [[59, 64, 67, 71], .3], [[62, 66, 69, 74], 1.8]]); V.drum(c, o, t + 2.4, .28, 60); V.drum(c, o, t + 3, .34, 52); V.bell(c, o, t + 3, { f: 1568, len: 3.4, level: .1 }); row(c, o, t + 3, [86, 90, 93, 98, 102], .1, .08, 1.6); },
    daybreak: (c, o, t) => { V.hiss(c, o, t, { f: 400, to: 3200, q: 1.2, len: .8, level: .22, rise: .5 }); [57, 62, 66, 69, 74].forEach((n, i) => V.fiddle(c, o, t + i * .1, n, .026, 1.6)); V.bell(c, o, t + .5, { f: 880, len: 2.4, level: .12 }); row(c, o, t + .5, [78, 81, 86, 90], .1, .09, 1.3); },
    reaping: (c, o, t) => { V.hiss(c, o, t, { f: 700, to: 3600, q: 2.4, len: .45, level: .36, rise: .2 }); V.metal(c, o, t + .3, { f: 980, len: 1.1, level: .16 }); V.growl(c, o, t + .2, { f: 52, len: 1.3, level: .2 }); for (let i = 0; i < 5; i++) V.tone(c, o, t + .5 + i * .12, { f: 640 - i * 70, to: 420 - i * 50, len: .5, level: .03, rise: .1 }); },
    starfall: (c, o, t) => { V.hiss(c, o, t, { f: 3000, to: 300, q: .9, len: 1, level: .3, rise: .8 }); V.tone(c, o, t + 1, { f: 90, to: 26, len: 1.5, level: .4 }); SOUNDS.great(c, o, t + 1); for (let i = 0; i < 8; i++) V.hiss(c, o, t + 1.05 + i * .1, { f: either(200, 1000), q: 1.1, len: .3, level: .18 }); },
    roots: (c, o, t) => { for (let i = 0; i < 9; i++) { knock(c, o, t + i * .09 + either(0, .03), either(.14, .3)); V.hiss(c, o, t + i * .09, { f: either(260, 700), q: 3, len: .16, level: .22 }); } V.growl(c, o, t, { f: 44, len: 1.2, level: .16 }); row(c, o, t + .6, [62, 65, 69], .12, .07, 1.2); },
    dragonfire: (c, o, t) => { V.growl(c, o, t, { f: 60, len: 1.1, level: .3 }); V.hiss(c, o, t + .1, { f: 500, to: 1500, q: .6, len: 2, level: .32, rise: .25 }); for (let i = 0; i < 12; i++) V.hiss(c, o, t + .4 + either(0, 1.8), { f: either(1800, 4200), q: 4, len: .05, level: .14 }); },
    hourglass: (c, o, t) => { for (let i = 0; i < 6; i++) V.metal(c, o, t + i * i * .05, { f: i % 2 ? 1500 : 1900, len: .12, level: .14 }); V.bell(c, o, t + .2, { f: 392, len: 3, level: .16 }); V.bell(c, o, t + 1.3, { f: 294, len: 3, level: .14 }); V.hiss(c, o, t, { f: 3000, to: 500, q: 2, len: 1.2, level: .12, rise: .3 }); }
  });
}
