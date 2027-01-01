"use strict";
/* What moves at the ornaments: water, flames, flags, ribbons, a cat, birds and swans, and the light of the lamps. */
{
  const { at } = Art, isCalm = matchMedia("(prefers-reduced-motion: reduce)"), TURN = Math.PI * 2;
  let g, time = 0, glowing = null;
  const line = (points, colour, width) => {
    g.strokeStyle = colour; g.lineWidth = width; g.lineCap = g.lineJoin = "round"; g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.stroke();
  };
  const area = (points, colour) => { g.fillStyle = colour; g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); g.fill(); };
  const oval = (x, y, rx, ry, colour, turn = 0) => { g.fillStyle = colour; g.beginPath(); g.ellipse(x, y, rx, ry, turn, 0, 7); g.fill(); };
  const wave = (speed, shift = 0) => Math.sin(time / speed + shift);

  /** A soft light around a lamp. */
  function glow(x, y, r, strength) {
    if (!glowing) {
      glowing = document.createElement("canvas"); glowing.width = glowing.height = 96; const c = glowing.getContext("2d"), light = c.createRadialGradient(48, 48, 0, 48, 48, 48);
      light.addColorStop(0, "rgb(255 214 130 / .9)"); light.addColorStop(.3, "rgb(255 180 84 / .36)"); light.addColorStop(1, "rgb(255 150 50 / 0)"); c.fillStyle = light;
      c.fillRect(0, 0, 96, 96);
    }
    g.globalAlpha = strength; g.globalCompositeOperation = "screen"; g.drawImage(glowing, x - r, y - r, r * 2, r * 2); g.globalCompositeOperation = "source-over"; g.globalAlpha = 1;
  }
  /** Water that falls from one place to another one. */
  function jet(x0, y0, x1, y1, rise, width = 1.8) {
    const draw = (colour, w) => { g.strokeStyle = colour; g.lineWidth = w; g.beginPath(); g.moveTo(x0, y0); g.quadraticCurveTo(x0 + (x1 - x0) * .6, y0 - rise, x1, y1); g.stroke(); };
    g.lineCap = "round"; draw("rgb(170 220 236 / .7)", width);
    g.setLineDash([3, 4.6]); g.lineDashOffset = -time / 34 + x1; draw("rgb(250 254 255 / .95)", width * .62); g.setLineDash([]);
    oval(x1, y1, 2.2 + wave(90, x1) * .5, 1.1, "rgb(244 252 255 / .8)");
  }
  function ripple(x, y, r, shift, k = .44) {
    const t = (time / 2400 + shift) % 1; g.strokeStyle = `rgb(238 250 252 / ${.6 * (1 - t)})`; g.lineWidth = .9; g.beginPath(); g.ellipse(x, y, r * (.15 + t), r * (.15 + t) * k, 0, 0, 7);
    g.stroke();
  }
  function glint(x, y, shift, size = 4) {
    const t = (time / 4200 + shift) % 1 * 7; if (t > 1) return; const s = Math.sin(t * Math.PI) * size; line([[x - s, y], [x + s, y]], "rgb(255 252 226 / .95)", .9);
    line([[x, y - s], [x, y + s]], "rgb(255 252 226 / .95)", .9);
  }
  function flame(x, y, k, shift) {
    for (const [w, tall, colour] of [[3.8, 13, "#d8521e"], [2.6, 9.4, "#f2a02c"], [1.4, 5.4, "#fdeaa0"]]) {
      const sway = wave(92, w + shift) * 1.5 * k, up = tall * k * (.86 + wave(71, w * 3 + shift) * .14), v = w * k; g.fillStyle = colour; g.beginPath(); g.moveTo(x - v, y);
      g.quadraticCurveTo(x - v * 1.1, y - up * .5, x + sway, y - up); g.quadraticCurveTo(x + v * 1.1, y - up * .5, x + v, y); g.quadraticCurveTo(x, y + v * .8, x - v, y); g.fill();
    }
  }
  /** Petals or leaves that fall slowly. */
  function petals(x, y, count, colour, seed) {
    for (let i = 0; i < count; i++) {
      const t = (time / 6200 + i / count + seed * .13) % 1, a = seed + i * 2.4; oval(x + Math.cos(a) * 17 + Math.sin(t * 9 + i) * 5 + t * 7, y - 46 + t * 46, 1.5, .9, colour, t * 9 + i);
    }
  }

  // --- Animals

  function swan(x, y, way, isOnIce, shift) {
    const white = "#fbfaf4", dark = "#d4d3cc", dip = isOnIce ? 0 : Math.max(0, wave(1900, shift) - .82) * 5, bob = isOnIce ? 0 : wave(620, shift) * .4; g.save(); g.translate(x, y + bob);
    g.scale(way, 1);
    if (isOnIce) {
      for (const a of [-1.6, 1.8]) line([[a, -4], [a, 1], [a + 2, 1.4]], "#4a4640", 1); oval(0, 1.6, 8, 2.2, "rgb(40 60 80 / .22)"); g.translate(0, -3.4);
    } else { oval(0, 1.4, 9, 2.6, "rgb(12 44 62 / .35)"); line([[-9, 1.4], [-16, 3]], "rgb(240 250 252 / .6)", .8); line([[-9, .4], [-16, -1.2]], "rgb(240 250 252 / .5)", .8); }
    oval(0, -1.8, 8.4, 4.4, white); area([[-5, -4], [-12.4, -6.6], [-8, .2]], white); oval(-1.6, -3, 6, 3, dark, -.12); oval(-1.4, -3.5, 5.6, 2.6, white, -.14);
    line([[-6, -4.4], [-1, -3], [3, -3.6]], "rgb(150 150 146 / .6)", .6);
    g.strokeStyle = white; g.lineWidth = 2.5; g.lineCap = "round"; g.beginPath(); g.moveTo(6, -3); g.bezierCurveTo(12, -5 + dip, 3.4, -11 + dip * 5, 9 + dip, -14 + dip * 9); g.stroke();
    const hx = 9.6 + dip, hy = -14 + dip * 9; oval(hx, hy, 2.1, 1.7, white); area([[hx + 1.2, hy - .9], [hx + 5, hy + 1], [hx + 1.2, hy + 1.2]], "#e07a2c");
    oval(hx + 1.3, hy - .6, .9, .7, "#1e1a18"); g.restore();
  }
  function cat(x, y, shift) {
    const breath = 1 + wave(900, shift) * .035, fur = "#c98a4a", dark = "#9a6230"; oval(x + 1, y + 1.4, 8.4, 2.6, "rgb(30 20 8 / .3)"); oval(x, y - 2.4, 7.6, 4.2 * breath, fur);
    for (const a of [-3, 0, 3]) line([[x + a, y - 6 * breath], [x + a + .8, y - 3.4]], dark, 1); oval(x + 6, y - 3, 3.3, 2.8, fur);
    for (const a of [-1.7, 1.5]) area([[x + 6 + a - 1.2, y - 4.6], [x + 6 + a * 1.2, y - 8], [x + 6 + a + 1.4, y - 4.8]], dark); line([[x + 5, y - 2.8], [x + 6, y - 2.4]], "#3a2410", .6);
    line([[x + 7.4, y - 2.6], [x + 8.2, y - 2.9]], "#3a2410", .6); const tail = wave(1300, shift) * 2.4; g.strokeStyle = fur; g.lineWidth = 2.3; g.beginPath(); g.moveTo(x - 6.6, y - 1);
    g.quadraticCurveTo(x - 11, y + 2, x - 8 + tail * .5, y + 4); g.stroke(); oval(x - 8 + tail * .5, y + 4, 1.3, 1.2, dark);
  }
  function bird(x, y, way, colour, peck = 0, wings = null) {
    g.save(); g.translate(x, y); g.scale(way, 1); g.rotate(peck * .9); if (wings == null) { line([[-.6, 0], [-.6, -1.6]], "#5a4630", .6); line([[.8, 0], [.8, -1.6]], "#5a4630", .6); }
    area([[-2.4, -3.4], [-6, -3.4], [-2.4, -2]], "#6b5a48"); oval(0, -3.2, 3, 2.1, colour); oval(.8, -2.5, 2, 1.2, "#f2e6cc"); oval(2.4, -5, 1.6, 1.5, colour);
    area([[3.6, -5.3], [5.6, -4.7], [3.6, -4.2]], "#e0a040"); oval(2.9, -5.4, .4, .4, "#1a1410");
    if (wings == null) oval(-.6, -3.5, 2.2, 1.3, "#6b5a48", .2); else area([[1, -4], [-2, -4], [-2.6, -4 - wings * 7]], "#6b5a48"); g.restore();
  }
  function birds(x, y, seed) {
    for (let i = 0; i < 3; i++) {
      const t = time / 1500 + i * 1.7 + seed, hop = t % 3 < .5 ? Math.abs(Math.sin(t % 3 * TURN)) * 2.4 : 0, step = Math.floor(t / 3), px = x + Math.sin(step * 2.3 + i * 2) * 13, before = x + Math.sin((step - 1) * 2.3 + i * 2) * 13, k = Math.min(1, t % 3 * 2), peck = t % 3 > 1 && t % 1 < .4 ? .8 : 0;
      bird(before + (px - before) * k, y + i * 4 - 4 - hop, px > before ? 1 : -1, ["#a8683c", "#7f8a92", "#b88a4a"][i], peck);
    }
  }

  // --- One function for each ornament that lives. The first corner of its area is at (x, y).

  const LIFE = {
    BLOSSOM_TREE(x, y, { season, seed }) { const colour = { SPRING: "#fbd0dc", AUTUMN: "#e2a83c" }[season]; if (colour) petals(x, y + 16, season === "SPRING" ? 4 : 3, colour, seed); },
    GLOWCAP_RING(x, y) {
      const a = .2 + (wave(1500) + 1) * .09; for (const [cx, cy, k] of Charms.caps) glow(x + cx, y + cy - 11 * k, 15 * k, a + wave(900, cx) * .04);
      for (let i = 0; i < 5; i++) {
        const t = (time / 5200 + i * .2) % 1, a = i * 1.3 + t; oval(x + Math.cos(a) * 34, y + 30 + Math.sin(a) * 16 - t * 26, .9, .9, `rgb(255 232 160 / ${Math.sin(t * Math.PI) * .9})`);
      }
    },
    VILLAGE_FOUNTAIN(x, y, { style, isCold }) {
      const cy = y + 32; if (isCold) { glint(x - 14, cy - 10, .2, 3); glint(x + 16, cy - 4, .6, 3); return; }
      if (!style) { const [a, b] = at(.72, .36, 34); jet(x + a + 5, y + b + 15, x + a + 6, cy - 7, 0, 2.6); ripple(x + a + 6, cy - 7, 13, 0); ripple(x + a + 6, cy - 7, 13, .5); return; }
      if (style === 1) { for (const s of [-1, 1]) { jet(x + s * 11, cy - 25, x + s * 22, cy - 6, 3, 2.1); ripple(x + s * 22, cy - 6, 11, s * .25 + .3); } return; }
      for (let i = 0; i < 6; i++) { const a = i / 6 * TURN + .5; jet(x + Math.cos(a) * 20, cy - 31 + Math.sin(a) * 8, x + Math.cos(a) * 29, cy - 8 + Math.sin(a) * 14, 2); }
      if (style > 2) for (let i = 0; i < 4; i++) {
        const a = i / 4 * TURN + .8; jet(x + Math.cos(a) * 9, cy - 45 + Math.sin(a) * 3.6, x + Math.cos(a) * 14, cy - 32 + Math.sin(a) * 5, 1.5, 1.3);
      }
      const top = cy - (style > 2 ? 59 : 45); for (const s of [-1, 1]) jet(x, top, x + s * 6, top + 13, 9, 1.4); ripple(x + 12, cy - 5, 20, .1); ripple(x - 16, cy - 6, 20, .6);
    },
    SWAN_POND(x, y, { isCold, seed }) {
      const cy = y + 32; if (isCold) { swan(x - 13, cy + 2, 1, true, seed); swan(x + 15, cy + 7, -1, true, seed + 3); return; }
      const all = [0, 3.1].map((shift, i) => { const a = time / 9000 + shift + Math.sin(time / 5200 + i * 2) * .6 + seed; return { x: x + Math.cos(a) * 25, y: cy + 1 + Math.sin(a) * 10, way: Math.sin(a) < 0 ? 1 : -1, i }; });
      ripple(x + 8, cy + 4, 22, .2); ripple(x - 18, cy - 4, 16, .7); for (const s of all.sort((p, q) => p.y - q.y)) swan(s.x, s.y, s.way, false, s.i * 3);
    },
    KINGS_FOUNTAIN(x, y, { isCold }) {
      const cy = y + 32; glint(x - 4, cy - 72, .1); glint(x + 7, cy - 70, .55); if (isCold) return;
      for (let i = 0; i < 8; i++) { const a = i / 8 * TURN + .2; jet(x + Math.cos(a) * 26, cy - 31 + Math.sin(a) * 10.6, x + Math.cos(a) * 33, cy - 12 + Math.sin(a) * 15, 2, 2); }
      for (let i = 0; i < 6; i++) { const a = i / 6 * TURN + .6; jet(x + Math.cos(a) * 15.6, cy - 47 + Math.sin(a) * 6.4, x + Math.cos(a) * 21, cy - 32 + Math.sin(a) * 8, 1.6, 1.5); }
      for (let i = 0; i < 4; i++) { const a = i / 4 * TURN + .8; jet(x + Math.cos(a) * 8, cy - 60 + Math.sin(a) * 3, x + Math.cos(a) * 12.6, cy - 48 + Math.sin(a) * 4.6, 1.4, 1.2); }
      ripple(x + 14, cy - 8, 20, 0); ripple(x - 16, cy - 9, 20, .5);
    },
    CHAMPIONS_STATUE(x, y, { seed }) { glint(x - 8, y - 32, seed * .1); glint(x + 9, y - 30, seed * .1 + .5); },
    TITANS_FOOTPRINT(x, y, { isCold }) {
      const cy = y + 48; if (isCold) { glint(x + 20, cy - 10, .3); glint(x - 30, cy + 10, .7); return; } ripple(x - 30, cy + 9, 22, 0); ripple(x + 14, cy - 7, 26, .4);
      ripple(x + 52, cy - 14, 9, .8); const a = time / 1700, px = x + Math.cos(a) * 34 + wave(300) * 3, py = cy - 22 + Math.sin(a * 1.7) * 9;
      line([[px - 3, py], [px + 3, py + .6]], "#3f8a8a", 1.3); for (const s of [-1, 1]) oval(px + s * .8, py - 2, 1, 3 + wave(28) * 1.2, "rgb(232 246 250 / .7)", s * .6);
    },
    STREET_LANTERN(x, y, { style, isDim }) {
      const cy = y + 16, k = (isDim ? .62 : .4) + wave(160, x) * .03; if (!style) { glow(x, cy - 44, 30, k * 1.15); flame(x, cy - 38, 1, x); return; }
      if (style < 3) { glow(x + 10, cy - 38, 26, k); return; } for (const s of [-1, 1]) glow(x + s * 10, cy - 30, 24, k); if (style > 3) glow(x, cy - 51, 24, k);
    },
    TOWN_FLAG(x, y, { seed }) { flag(x + 2, y + 16 - 67, seed); },
    RIBBON_POLE(x, y, { isCold }) {
      const cy = y + 32, top = cy - 77;
      for (let i = 0; i < 8; i++) {
        const a = i / 8 * TURN + .2, px = x + Math.cos(a) * 46, py = cy + Math.sin(a) * 23 - 6, sway = wave(780, i * 1.9) * 4;
        for (const [colour, w, d] of [[i % 2 ? "#4f7a3e" : "#f4ead0", 3, 0], [i % 2 ? "#7fa866" : "#ffffff", 1, -.8]]) {
          g.strokeStyle = colour; g.lineWidth = w; g.lineCap = "butt"; g.beginPath(); g.moveTo(x, top + 3);
          g.bezierCurveTo(x + (px - x) * .2 + sway + d, top + 34, x + (px - x) * .62 + sway + d, py - 6, px + d, py); g.stroke();
        }
      }
      for (let i = 0; i < 12; i++) {
        const a = i / 12 * TURN; oval(x + Math.cos(a) * 9, top + 5 + Math.sin(a) * 4, 2.7, 2.1, isCold ? i % 2 ? "#2f5a34" : "#3f6f42" : i % 3 ? "#5f8f4a" : "#3f6a34");
      }
      for (let i = 0; i < 6; i++) {
        const a = i / 6 * TURN + .3; oval(x + Math.cos(a) * 9, top + 4.4 + Math.sin(a) * 4, 1.6, 1.5, isCold ? "#c23a2c" : ["#f4b6c6", "#fbe9a0", "#ffffff"][i % 3]);
      }
      oval(x, top - 2, 3, 3, "#e0b452"); oval(x - .9, top - 3, 1, 1, "#fff3c0");
    },
    MOON_ARCH(x, y, { seed }) {
      const cy = y - 4; glow(x, cy - 41, 22, .22 + wave(1700, seed) * .06);
      for (let i = 0; i < 6; i++) {
        const t = (time / 5600 + i / 6) % 1, a = i * 2.1 + seed;
        oval(x + Math.cos(a) * 22 + Math.sin(t * 6 + i) * 3, cy + 26 - t * 50, .9, .9, `rgb(236 240 255 / ${Math.sin(t * Math.PI) * .85})`);
      }
    },
    EVERBURNING_BRAZIER(x, y) {
      const cy = y + 16 - 33; glow(x, cy - 10, 46, .5 + wave(130) * .04); flame(x - 6, cy + 1, 1.5, 1); flame(x + 6, cy + 1, 1.5, 4); flame(x, cy + 2, 2.3, 7);
      for (let i = 0; i < 5; i++) { const t = (time / 1500 + i * .2) % 1; oval(x + Math.sin(i * 2.1 + t * 4) * 7, cy - 20 - t * 26, 1.1 * (1 - t) + .2, 1.1 * (1 - t) + .2, "#ffc45a"); }
    },
    WOODEN_BENCH(x, y, { style, seed, isCold }) { const kind = seed % 3; if (kind === 0 && !isCold) cat(x - 1, y + (style ? 9 : 7), seed); else if (kind === 1) birds(x + 2, y + 29, seed); },
    BIRDHOUSE(x, y, { seed }) {
      const t = (time / 1000 + seed * 3.1) % 18, home = [x - 9, y - 21]; if (t > 11) { bird(home[0] - .4, home[1], -1, "#c2603c", t % 2.4 < .3 ? .5 : 0); return; }
      const a = t / 11 * TURN, k = Math.sin(t / 11 * Math.PI);
      bird(home[0] - Math.sin(a) * 30 * k, home[1] - 14 * k + Math.sin(a * 2) * 7, Math.cos(a) > 0 ? -1 : 1, "#c2603c", 0, Math.sin(time / 46));
    },
    MUSIC_PAVILION(x, y, { isDim }) {
      const f = y + 42;
      for (let i = 0; i < 3; i++) {
        const t = (time / 4600 + i / 3) % 1, px = x + 14 + Math.sin(t * 7 + i * 2) * 9 + i * 7 - 7, py = f - 26 - t * 30, a = Math.sin(t * Math.PI); g.globalAlpha = a;
        oval(px, py, 1.9, 1.4, "#fff3cf", -.3); line([[px + 1.7, py], [px + 1.7, py - 7], ...(i % 2 ? [[px + 4.4, py - 5.4]] : [])], "#fff3cf", .9); g.globalAlpha = 1;
      }
      for (const [a, b] of [[-32, 8], [32, 8]]) {
        const px = x + a, py = f - 32 + b; line([[px, py - 9], [px, py - 4]], "#3a2c1c", .8); oval(px, py, 2.6, 3.4, "#ffd98a"); glow(px, py, 20, isDim ? .6 : .36);
      }
    },
    FINDERS_CAIRN(x, y, { seed }) { glint(x - 1, y + 16 - 50, seed * .17, 3.4); },
  };

  /** A long flag that hangs from a bar. */
  function flag(x, y, seed) {
    const ROWS = 9, WIDE = 15, TALL = 41, sway = (k, s) => wave(420, seed - k * 3.2 + s * .8) * k * 3.4 + k * 1.5, edge = (k, s) => [x + 1 + s * WIDE + sway(k, s), y + 1.6 + k * TALL + s * .3 + (k === 1 ? Math.abs(s - .5) * 9 - 4.5 : 0)];
    const left = Array.from({ length: ROWS }, (_, i) => edge(i / (ROWS - 1), 0)), right = Array.from({ length: ROWS }, (_, i) => edge(i / (ROWS - 1), 1)).reverse(), tip = edge(1, .5);
    area([...left, [tip[0], tip[1] + 9], ...right], colourOf(0));
    for (let i = 0; i < ROWS - 1; i++) {
      const light = wave(420, seed - i * .4 + .9);
      area([edge(i / 8, .1), edge(i / 8, .9), edge((i + 1) / 8, .9), edge((i + 1) / 8, .1)], light > 0 ? `rgb(255 255 255 / ${light * .16})` : `rgb(0 10 40 / ${-light * .2})`);
    }
    for (const s of [.09, .91]) line(Array.from({ length: ROWS }, (_, i) => edge(i / 8, s)), "#e8c260", 1.3);
    const p = (s, k) => edge(k, s); area([p(.24, .42), p(.2, .25), p(.37, .34), p(.5, .2), p(.63, .34), p(.8, .25), p(.76, .42)], "#f0cf72");
    line([p(.25, .46), p(.75, .46)], "#f0cf72", 1.6); const [fx, fy] = p(.5, .7); flameSign(fx, fy);
  }
  function flameSign(x, y) {
    g.fillStyle = "#f0cf72"; g.beginPath(); g.moveTo(x, y + 5); g.quadraticCurveTo(x - 5, y + 2, x - 2.6, y - 3); g.quadraticCurveTo(x - 1.4, y - 1, x, y - 7);
    g.quadraticCurveTo(x + 4.6, y - 1, x + 3, y + 2.6); g.quadraticCurveTo(x + 2, y + 5, x, y + 5); g.fill();
  }

  /** Which ornaments shine in the red night: the place of the light above the first corner, and how far it goes. */
  Charms.LAMPS = { STREET_LANTERN: [16 - 38, 92], EVERBURNING_BRAZIER: [16 - 40, 150], GLOWCAP_RING: [24, 96], MUSIC_PAVILION: [26, 130], MOON_ARCH: [-12, 84] };
  /** Draws what moves at one ornament. */
  Charms.live = (context, id, x, y, now, look) => { const draw = LIFE[id]; if (!draw) return; g = context; time = isCalm.matches ? 4000 : now; draw(x, y, look, g, time); };
  Charms.LIFE = LIFE; Charms.glow = (context, ...rest) => { g = context; glow(...rest); };
}
