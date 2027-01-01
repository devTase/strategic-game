"use strict";
/* The pictures of the six toys of the events. Each one has a picture while the player plays, and one for the end of its game. toys.js has their rules. */
const ToyArt = {};
{
  /** How long the end of a game shows, in milliseconds, and when its points appear. */
  const LONG = 3600, STRAW = ["#e8c86a", "#d8b04a", "#f4e09a", "#c99a3a"];
  let g;
  const oval = (x, y, rx, ry, colour) => { g.beginPath(); g.ellipse(x, y, Math.max(0, rx), Math.max(0, ry), 0, 0, 7); g.fillStyle = colour; g.fill(); };
  const area = (points, colour) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); g.fillStyle = colour; g.fill(); };
  const limb = (points, colour, width) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.strokeStyle = colour; g.lineWidth = width; g.lineCap = g.lineJoin = "round"; g.stroke(); };
  const curve = ([a, b], [cx, cy], [x, y], colour, width) => { g.beginPath(); g.moveTo(a, b); g.quadraticCurveTo(cx, cy, x, y); g.strokeStyle = colour; g.lineWidth = width; g.lineCap = "round"; g.stroke(); };
  const at = (x, y, turn, size, paint) => { g.save(); g.translate(x, y); g.rotate(turn); g.scale(size, size); paint(); g.restore(); };
  const part = (time, from, long) => Math.max(0, Math.min(1, (time - from) / long)), soft = t => t * t * (3 - 2 * t);
  /** A spring after a hit: it swings and comes to rest. */
  const spring = (time, slow, rest) => time < 0 ? 0 : Math.exp(-time / rest) * Math.sin(time / slow);
  const shadow = (x, y, rx, ry) => oval(x, y, rx, ry, "rgb(24 16 8 / .28)");

  /** The eyes and the mouth of a thing that has no face in real life. @param mood CALM, CROSS, WIDE or GLAD */
  function face(x, y, k, mood, look = 0) {
    at(x, y, 0, k, () => {
      if (mood === "GLAD") { for (const s of [-1, 1]) { g.beginPath(); g.arc(s * 6, 1, 3, Math.PI, 0); g.strokeStyle = "#2b1a12"; g.lineWidth = 1.7; g.lineCap = "round"; g.stroke(); } g.beginPath(); g.arc(0, 4.4, 5, 0, Math.PI); g.fillStyle = "#5a1e1e"; g.fill(); oval(0, 7.6, 2.8, 1.7, "#e07a7a"); return; }
      const r = mood === "WIDE" ? 4.2 : 3.1;
      for (const s of [-1, 1]) { oval(s * 6, 0, r, r + .5, "#fffdf4"); oval(s * 6 + look, .5, 1.6, 1.8, "#2b1a12"); }
      if (mood === "CROSS") { limb([[-10.4, -5.4], [-3, -2.6]], "#3a2018", 1.9); limb([[10.4, -5.4], [3, -2.6]], "#3a2018", 1.9); limb([[-4, 7.4], [0, 6], [4, 7.4]], "#3a2018", 1.7); }
      else if (mood === "WIDE") { oval(0, 8.6, 3, 3.8, "#4a1a1a"); for (const s of [-1, 1]) limb([[s * 9, -7.6], [s * 4, -8.8]], "#3a2018", 1.5); }
      else limb([[-3, 6.6], [3, 6.6]], "#3a2018", 1.6);
    });
  }
  function star(x, y, r, colour, turn = 0) { at(x, y, turn, 1, () => area(Array.from({ length: 8 }, (_, i) => { const q = i % 2 ? r * .3 : r, a = i * Math.PI / 4; return [Math.sin(a) * q, -Math.cos(a) * q]; }), colour)); }
  /** Stars that fly away from a point. */
  function burst(x, y, time, count, colours, far = 46) {
    const t = time / 900; if (t < 0 || t > 1) return;
    g.globalAlpha = 1 - t * t;
    for (let i = 0; i < count; i++) { const a = i * 2.4 + 1, q = (1 - (1 - t) ** 2) * far * (.55 + i % 3 * .22); star(x + Math.cos(a) * q, y + Math.sin(a) * q * .8 + t * t * 14, 5.4 - t * 3, colours[i % colours.length], t * 3 + i); }
    g.globalAlpha = 1;
  }
  /** Small pieces that fly up, fall to the ground and stay there for a moment. */
  function crumbs(x, y, time, count, colours, { far = 30, up = 40, size = 2.4, isLong = false } = {}) {
    const t = time / 1000; if (t < 0 || t > 2.2) return;
    g.globalAlpha = Math.min(1, (2.2 - t) * 2);
    for (let i = 0; i < count; i++) {
      const a = i * 2.399, high = up * (.35 + i % 5 * .16), q = Math.min(1, t / (.45 + high / 110)), px = x + Math.cos(a) * far * (.35 + i % 4 * .22) * q, py = y * (1 - q) + (7 + Math.sin(a) * 9) * q - high * 4 * q * (1 - q);
      if (isLong) at(px, py, a + q * 7, 1, () => limb([[-4, 0], [4, 0]], colours[i % colours.length], 1.5)); else oval(px, py, size * (.6 + i % 3 * .3), size * (.5 + i % 3 * .25), colours[i % colours.length]);
    }
    g.globalAlpha = 1;
  }
  /** The stars around a head that got a hit. */
  function dizzy(x, y, now) { for (let i = 0; i < 4; i++) { const a = now / 260 + i * 1.571; star(x + Math.cos(a) * 11, y + Math.sin(a) * 3.6, 2.9, "#ffe27a", a); } }
  const person = (x, y, look) => { g.save(); g.translate(x, y); Figures.draw(g, { kind: "VILLAGER", colour: "#8a7a5c", heading: .4, step: null, act: null, load: null, tool: "", ...look }); g.restore(); };

  // --- The stubborn turnip

  const turnipOf = isLucky => isLucky ? ["#fff3b8", "#ffd34a", "#d8921c"] : ["#fbf3e4", "#d98fb4", "#96386f"];
  /** The turnip stands on its root at (0, 0). */
  function turnip(isLucky, mood, now, look = 0) {
    const [low, middle, top] = turnipOf(isLucky), skin = g.createLinearGradient(0, -52, 0, 2);
    skin.addColorStop(0, top); skin.addColorStop(.34, middle); skin.addColorStop(.62, low); skin.addColorStop(1, low);
    for (let i = -2; i <= 2; i++) { const sway = Math.sin(now / 420 + i) * 2.4; curve([i * 2, -46], [i * 9, -66], [i * 15 + sway, -74 + Math.abs(i) * 8], i % 2 ? "#4f8a34" : "#6fae45", 7); curve([i * 2, -46], [i * 9, -66], [i * 15 + sway, -74 + Math.abs(i) * 8], "#a5d06a", 1.2); }
    g.beginPath(); g.moveTo(0, 8); g.bezierCurveTo(-5, 2, -10, -2, -20, -9); g.bezierCurveTo(-34, -24, -24, -49, 0, -49); g.bezierCurveTo(24, -49, 34, -24, 20, -9); g.bezierCurveTo(10, -2, 5, 2, 0, 8); g.fillStyle = skin; g.fill(); g.strokeStyle = "rgb(70 24 44 / .4)"; g.lineWidth = 1; g.stroke();
    oval(-13, -35, 5, 7.6, "rgb(255 255 255 / .38)"); curve([-18, -14], [-10, -11], [-5, -12], "rgb(140 90 110 / .35)", 1); curve([17, -18], [12, -15], [8, -16], "rgb(140 90 110 / .35)", 1);
    face(0, -25, 1, mood, look);
  }
  function soil(x, y, isOpen) { oval(x, y, 33, 12.4, "#5a3d24"); oval(x, y - 1, 29, 10, isOpen ? "#2c1a0e" : "#6d4b2c"); for (let i = 0; i < 9; i++) oval(x + Math.cos(i * .7) * 30, y + Math.sin(i * .7) * 10.6, 4.6, 3.2, i % 2 ? "#7a5635" : "#64452a"); }

  function TABLE(t, l, now) {
    const pull = now - l.at, tug = pull < 620 ? Math.sin(Math.min(1, pull / 480) * Math.PI) : 0, rise = l.step * 8 + tug * 7, lean = tug * .5;
    shadow(0, 5, 42, 15); soil(8, 2, false);
    g.save(); g.beginPath(); g.moveTo(-50, -140); g.lineTo(70, -140); g.lineTo(70, 2); g.ellipse(8, 2, 29, 9, 0, 0, Math.PI); g.lineTo(-50, 2); g.closePath(); g.clip();
    at(8 + spring(pull, 26, 200) * 3.4, 14 - rise, spring(pull, 34, 260) * .13, 1 + tug * .04, () => turnip(t.isLucky, tug ? "WIDE" : l.step ? "CALM" : "CROSS", now, Math.sin(now / 1700) * 1.2)); g.restore();
    for (let i = 0; i < 6; i++) oval(8 + Math.cos(.3 + i * .5) * 28, 4 + Math.sin(.3 + i * .5) * 9, 5, 3.4, i % 2 ? "#7a5635" : "#64452a");
    if (pull < 1500) crumbs(8, 2, pull, 12, ["#6d4b2c", "#8a6238", "#5a3d24"], { far: 62, up: 9 });
    at(-32, 6, -lean, 1.16, () => person(0, 0, { heading: 0, step: tug ? (now / 190) % 1 : null }));
    curve([-22 - lean * 20, -20], [-16, -44 - rise], [-4, -58 - rise], "#6fae45", 2.6);
    if (t.isLucky) star(8 + Math.sin(now / 500) * 22, -48 - rise + Math.cos(now / 700) * 14, 3 + Math.sin(now / 160) * 2, "#fff6c8");
  }
  function endTABLE(e, time, now) {
    const fly = part(time, 0, 620), run = part(time, 1750, 1700), x = 8 + 30 * fly + run * run * 190, y = 10 - Math.sin(fly * Math.PI) * 62 - Math.abs(spring(time - 620, 70, 260)) * 16, flat = time > 620 ? spring(time - 620, 46, 170) * .2 : -.1;
    shadow(0, 5, 42, 15); soil(8, 2, true); shadow(x, 8, 24 * (1 - Math.sin(fly * Math.PI) * .5), 8);
    const tip = soft(part(time, 60, 340));
    at(-34 - tip * 12, 8 + tip * 2, -1.5 * tip, 1.16, () => person(0, 0, { heading: 0, step: tip === 1 && time < 1900 ? (now / 300) % 1 : null }));
    if (tip === 1) dizzy(-80, -4, now);
    if (run) for (const s of [-1, 1]) { const a = Math.sin(now / 45 + s * 1.57); limb([[x + s * 6, y - 4], [x + s * 6 + a * 7, y + 5], [x + s * 6 + a * 7 + 4, y + 5]], "#7a4a5e", 2.6); }
    g.save(); g.translate(x, y - (run ? 5 + Math.abs(Math.sin(now / 45)) * 3 : 0)); g.rotate(fly < 1 ? fly * 6.28 : run ? .16 : spring(time - 620, 60, 300) * .2); g.scale(1 + flat, 1 - flat); g.translate(0, fly < 1 ? 20 : 0); turnip(e.isLucky, run ? "GLAD" : time < 900 ? "WIDE" : "GLAD", now); g.restore();
    crumbs(8, -4, time, 22, ["#6d4b2c", "#8a6238", "#5a3d24", "#6fae45"], { far: 56, up: 60 }); burst(8, -40, time, e.isLucky ? 18 : 10, e.isLucky ? ["#ffd34a", "#fff6c8"] : ["#ffe9a4", "#f4b8d2"]);
  }

  // --- The crooked signpost

  /** The arrow turns around the post like a real one: its long side is an axis on the ground. */
  function arrow(quarters, high, isRight) {
    const a = quarters * Math.PI / 2, ax = (Math.cos(a) - Math.sin(a)) * 32 / 36, ay = (Math.cos(a) + Math.sin(a)) * 16 / 36;
    const plank = (dy, colour, edge) => { g.beginPath(); for (const [x, y] of [[-16, -8], [27, -8], [27, -13], [42, 0], [27, 13], [27, 8], [-16, 8], [-12, 0]]) g.lineTo(x, y + dy); g.closePath(); g.fillStyle = colour; g.fill(); if (edge) { g.strokeStyle = edge; g.lineWidth = 1.2; g.stroke(); } };
    g.save(); g.translate(0, high); g.transform(ax, ay, 0, 1, 0, 0);
    plank(3, "#4e3319"); plank(0, isRight ? "#e2b45c" : "#c08a4e", "#5e3f20"); limb([[-10, -3], [24, -4]], "rgb(255 236 190 / .4)", 1); limb([[-9, 4], [22, 3]], "rgb(80 50 24 / .35)", 1);
    area([[2, -1], [9, -7], [16, -1]], "#8f2f22"); area([[4, -1], [14, -1], [14, 6], [4, 6]], "#fff0cc"); area([[7.6, 2], [10.6, 2], [10.6, 6], [7.6, 6]], "#5e3f20"); g.restore();
    oval(0, high, 2.2, 2.2, "#2e1d0e");
  }
  function post(tilt, quarters, t, isRight, now) {
    shadow(4, 4, 22, 8); for (const [x, y, r] of [[-9, 2, 6], [8, 4, 7], [1, 7, 5]]) { oval(x, y, r, r * .66, "#8b8a84"); oval(x - 1, y - 1.4, r * .6, r * .36, "#b9b7ae"); }
    g.save(); g.rotate(tilt); const isFront = Math.sin(quarters * Math.PI / 2) + Math.cos(quarters * Math.PI / 2) > 0;
    if (!isFront) arrow(quarters, -52, isRight);
    limb([[0, 4], [0, -70]], "#5e3f20", 7.4); limb([[-1.4, 2], [-1.4, -69]], "#94683a", 2.6); oval(0, -71, 4.4, 2.4, "#c89a60");
    if (isFront) arrow(quarters, -52, isRight);
    if (t.isLucky) { oval(0, -76, 11, 5.4, "#6d4a28"); for (let i = 0; i < 9; i++) limb([[-10 + i * 2.4, -77 + i % 2 * 2], [-6 + i * 2.2, -73]], i % 2 ? "#a07844" : "#543618", 1.2); for (const x of [-4, 1, 5]) oval(x, -79.6 + Math.sin(now / 300 + x) * .4, 2.7, 3.4, "#bfe6ee"); }
    g.restore();
  }
  function bird(x, y, isOpen, now) { const flap = isOpen ? Math.sin(now / 38) * 8 : 0; oval(x, y, 6, 4.8, "#e0653a"); oval(x - 1, y + 1.4, 4, 3, "#fbe3b4"); oval(x + 5, y - 4.6, 3.8, 3.6, "#e0653a"); oval(x + 6.4, y - 5.2, .9, 1, "#1d120a"); area([[x + 8, y - 5.4], [x + 12.4, y - 4], [x + 8, y - 3]], "#f0b030"); area(isOpen ? [[x - 2, y - 2], [x - 8, y - 6 - flap], [x + 2, y - 3]] : [[x - 2, y - 2.6], [x - 10, y + 2], [x, y + 2]], "#9c3d22"); if (!isOpen) for (const s of [0, 3]) limb([[x + s - 1, y + 4], [x + s - 1, y + 7.4]], "#8a5a2a", 1); }

  const TILT = -.24;
  function MILESTONE(t, l, now) {
    const gone = now - l.at, turn = l.turns - (gone < 340 ? 1 - soft(gone / 340) : 0) + spring(gone - 340, 38, 170) * .09;
    post(TILT + spring(gone, 46, 320) * .09 + Math.sin(now / 1500) * .012, turn, t, false, now);
  }
  function endMILESTONE(e, time, now) {
    const turn = e.turns - (1 - soft(part(time, 0, 300))), up = part(time, 320, 260), tilt = TILT * (1 - soft(up)) + spring(time - 580, 52, 300) * .07, fly = soft(part(time, 700, 800));
    post(tilt, turn, e, time > 320, now); burst(0, -54, time - 330, e.isLucky ? 18 : 11, ["#ffe9a4", "#fff6d8", "#a9dcea"]);
    const sits = fly === 1, hop = sits ? Math.abs(Math.sin(now / 130)) * 3 * part(time, 1500, 200) : 0; bird(130 * (1 - fly) + 2, (e.isLucky ? -86 : -80) - Math.sin(fly * 3.14) * 46 - 90 * (1 - fly) - hop, !sits, now);
    if (sits && time < 3000) for (let i = 0; i < 2; i++) { const q = ((time - 1500) / 700 + i * .5) % 1; g.globalAlpha = 1 - q; at(18 + q * 16, -92 - q * 20 - i * 6, 0, 1, () => { oval(0, 0, 2.4, 1.9, "#fff6d8"); limb([[2, 0], [2, -8], [6, -6]], "#fff6d8", 1.2); }); g.globalAlpha = 1; }
  }

  // --- The swinging stone

  const WIDE = 24, HIGH = -122, HANGS = -86, TOP = -32;
  function gallows() {
    shadow(0, 6, 52, 16); for (const s of [-1, 1]) { limb([[s * 44, 6], [s * 36, HIGH]], "#5e3f20", 6.4); limb([[s * 43, 4], [s * 35.4, HIGH + 2]], "#96683a", 2.2); limb([[s * 37, HIGH + 22], [s * 20, HIGH]], "#6d4a28", 3.4); }
    limb([[-42, HIGH], [42, HIGH]], "#5e3f20", 7); limb([[-41, HIGH - 1.6], [41, HIGH - 1.6]], "#a87844", 2); oval(0, HIGH + 1, 6, 6, "#3a2818"); oval(0, HIGH + 1, 3.6, 3.6, "#c8a060");
  }
  function tower(lean) {
    for (let row = 0; row < 3; row++) { const x = lean * (row + 1) * 1.5, y = 8 - row * 13.4; area([[x - 17, y], [x - 16, y - 13], [x + 16, y - 13], [x + 17, y]], row % 2 ? "#a7a394" : "#98948a"); limb([[x - 15, y - 12.2], [x + 15, y - 12.2]], "#d2cebe", 1.3); for (const q of row % 2 ? [-6, 6] : [0]) limb([[x + q, y - 1], [x + q, y - 11]], "#6b675d", 1.1); }
    limb([[lean * 4.6 - 3, TOP + 1.6], [lean * 4.6 + 3, TOP + 1.6]], "#fff6d8", 1.6);
  }
  function stone(x, y, turn, mood, look) { at(x, y, turn, 1, () => { area([[-12, -9], [-10, -11], [10, -11], [12, -9], [12, 9], [10, 11], [-10, 11], [-12, 9]], "#c9c4b4"); area([[6, -11], [10, -11], [12, -9], [12, 9], [10, 11], [7, 11]], "#a39e90"); limb([[-10, -9.6], [9, -9.6]], "#f2eee0", 1.4); face(0, -1, .74, mood, look); }); }
  const nods = (now, kind) => person(64, 10, { kind: "VILLAGER", tool: "hammer", heading: kind === "NO" ? (Math.sin(now / 90) > 0 ? 2.7 : 3.9) : 3.1, act: kind === "YES" ? (now % 420) / 420 : null });

  function HAMMER(t, l, now) {
    const place = ToyArt.swing(t), x = place * WIDE, a = Math.asin(Math.min(1, Math.abs(x) / 40)) * Math.sign(x);
    gallows(); tower(0); nods(now); limb([[0, HIGH + 4], [x, HANGS - 11]], "#d9c28c", 2.2); stone(x, HANGS, -a * .5, "CALM", place * 2); limb([[x - 7, HANGS - 11], [x, HANGS - 16], [x + 7, HANGS - 11]], "#d9c28c", 1.8);
  }
  function endHAMMER(e, time, now) {
    const fall = part(time, 0, 280), hit = time - 280, side = e.spot / 100, x = side * (WIDE - 10 * soft(part(hit, 0, 120))), y = HANGS + (TOP - 11 - HANGS) * fall * fall, jolt = hit > 0 ? spring(hit, 50, 340) : 0, lean = hit > 0 && !e.isFine ? side * 3.2 * soft(part(hit, 0, 200)) + jolt * 1.6 : 0;
    gallows(); tower(lean); limb([[0, HIGH + 4], [spring(time, 120, 700) * 16, HANGS - 30 + part(time, 0, 200) * 6]], "#d9c28c", 2.2);
    if (e.isFine) { if (hit > 0) burst(0, TOP - 8, hit, 16, ["#fff6d8", "#ffe27a", "#cfe6ff"], 54); g.save(); g.translate(0, hit > 0 && hit > 500 ? -Math.abs(Math.sin(hit / 170)) * 5 * (1 - part(hit, 500, 1500)) : 0); } else g.save();
    stone(x + lean * 4.5, y - (hit > 0 ? Math.abs(spring(hit, 44, 110)) * 5 : 0), hit > 0 && !e.isFine ? side * .24 + jolt * .1 : 0, hit < 0 ? "WIDE" : e.isFine ? "GLAD" : "WIDE", 0); g.restore();
    crumbs(x, TOP, hit, 9, ["#d2cebe", "#a7a394"], { far: 30, up: 16 }); nods(now, hit < 200 ? "" : e.isFine ? "YES" : "NO");
  }

  // --- The silver tracks and the white stag

  function hoof(x, y, turn, light) { at(x, y, turn, 1, () => { for (const s of [-1, 1]) { g.beginPath(); g.ellipse(s * 2.9, 0, 2.8, 5.6, s * .22, 0, 7); g.fillStyle = `rgb(250 253 255 / ${light})`; g.fill(); g.strokeStyle = `rgb(52 78 116 / ${light})`; g.lineWidth = .9; g.stroke(); } }); }
  /** Some steps in the snow or the grass around one place. */
  function prints(seed, light, now) {
    const a = seed * 2.4;
    g.save(); g.scale(1.3, .62); const beat = .75 + Math.sin(now / 420) * .25, glow = g.createRadialGradient(0, 0, 4, 0, 0, 44); glow.addColorStop(0, `rgb(190 228 255 / ${light * beat * .85})`); glow.addColorStop(1, "rgb(150 205 255 / 0)"); oval(0, 0, 44, 44, glow); g.restore(); g.save(); g.scale(1.3, 1.3);
    for (let i = 0; i < 6; i++) { const q = i - 2.5, s = i % 2 ? 1 : -1; hoof(Math.cos(a) * q * 12 - Math.sin(a) * s * 7, (Math.sin(a) * q * 12 + Math.cos(a) * s * 7) * .55, a + 1.57, light * (.86 + .14 * Math.sin(now / 340 - i * .8))); }
    g.restore();
    for (let i = 0; i < 4; i++) { const q = (now / 1500 + i * .27) % 1; star(Math.cos(i * 2.1 + seed) * 26, Math.sin(i * 2.1 + seed) * 10 - q * 20, 5 * Math.sin(q * 3.14) * light, "#f4faff", q * 2); }
  }
  function stag(now, x, more, heading, step) { g.save(); g.translate(x, more.y ?? 0); g.globalAlpha = more.shown ?? 1; const glow = g.createRadialGradient(0, -26, 4, 0, -26, 50); glow.addColorStop(0, `rgb(232 244 255 / ${.5 + Math.sin(now / 500) * .1})`); glow.addColorStop(1, "rgb(232 244 255 / 0)"); oval(0, -26, 50, 50, glow); g.scale(1.75, 1.75); Figures.draw(g, { id: 1, kind: "WHITE_STAG", stage: 1, heading, step, act: null, load: null, colour: "#f0ece2" }); g.restore(); }
  function HORNS(t, l, now) {
    const old = t.trail ?? []; for (let i = 0; i < old.length; i += 2) { g.save(); g.translate(...toPlane(old[i] - t.x, old[i + 1] - t.y)); prints(t.id + i / 2, .35, 0); g.restore(); }
    if (t.step < 3) { prints(t.id + t.step, 1, now); burst(0, -4, now - l.at, 9, ["#f4faff", "#bcd8f4"]); return; }
    shadow(0, 2, 26, 9); stag(now, 0, { shown: part(now, l.came, 500), y: -Math.max(0, spring(now - l.came, 90, 200)) * 8 }, Math.sin(now / 1400) > .4 ? .5 : 1.2, null); for (let i = 0; i < 5; i++) { const q = (now / 1900 + i * .2) % 1; star(Math.cos(i * 1.9) * 34, -12 - q * 44, 3.2 * Math.sin(q * 3.14), "#f4faff", q * 3); }
  }
  function endHORNS(e, time, now) {
    const bow = e.isFine ? part(time, 0, 900) : 1, run = part(time, e.isFine ? 1100 : 300, 1900), x = run * run * 260, leap = Math.abs(Math.sin(run * 9.4)) * 24 * (run ? 1 : 0);
    if (!run) shadow(0, 2, 26, 9); g.save(); g.translate(0, 0); if (bow < 1) { g.translate(-16, 0); g.rotate(-Math.sin(bow * Math.PI) * .34); g.translate(16, 0); }
    stag(now, x, { shown: 1 - part(time, e.isFine ? 2300 : 1400, 700), y: -leap }, 0, run ? (now / 420) % 1 : null); g.restore();
    if (e.isFine) burst(0, -40, time, 22, ["#f4faff", "#bcd8f4", "#ffe9a4"], 74); if (run) for (let i = 0; i < 6; i++) { const q = (now / 700 + i / 6) % 1; star(x - 12 - i * 13, -8 - leap * .4 - q * 12, 3.6 * (1 - q), "#dcecff", q * 4); }
  }

  // --- The player of cups

  const CUP = 27, SHOW = 1500, SWAP = 470, PAUSE = 60, CHANGES = [[0, 1], [1, 2], [0, 2]];
  const ring = (x, y, k = 1) => { g.beginPath(); g.ellipse(x, y, 5.4 * k, 3.6 * k, 0, 0, 7); g.strokeStyle = "#ffcf3a"; g.lineWidth = 2.6 * k; g.stroke(); oval(x, y - 4.2 * k, 2.5 * k, 2.3 * k, "#e0405a"); oval(x - .7, y - 5 * k, .8, .7, "#ffd0d8"); };
  function cup(x, y, lift, tilt = 0) { at(x, y - lift, tilt, 1, () => { area([[-7, -21], [7, -21], [10.4, 0], [-10.4, 0]], "#c8763a"); area([[-7, -21], [-3, -21], [-4.4, 0], [-10.4, 0]], "#eda462"); area([[4, -21], [7, -21], [10.4, 0], [6, 0]], "#9a4f22"); oval(0, -21, 7, 2.3, "#e8a060"); limb([[-10, -3.6], [10, -3.6]], "#ffd98a", 1.8); }); }
  /** @param mood CALM, LAUGH or AMAZED */
  function trickster(now, mood, hands) {
    const laugh = mood === "LAUGH" ? Math.abs(Math.sin(now / 85)) * 3 : 0, up = mood === "AMAZED" ? 1 : 0; g.save(); g.translate(0, -laugh);
    area([[-17, -18], [-14, -50], [-7, -56], [7, -56], [14, -50], [17, -18]], "#4f7a4a"); area([[-4, -56], [4, -56], [3, -20], [-3, -20]], "#f4e6c0"); for (const y of [-46, -38, -30]) oval(0, y, 1.5, 1.5, "#c8952c");
    for (const s of [-1, 1]) { const [hx, hy] = hands[s < 0 ? 0 : 1]; limb([[s * 13, -48], [s * 22, -38 - up * 14], [hx, hy]], "#3f653b", 6); oval(hx, hy, 3.7, 3.5, "#e2b084"); }
    oval(0, -67, 10.5, 11, "#e2b084"); for (const s of [-1, 1]) { if (mood === "LAUGH") { g.beginPath(); g.arc(s * 4, -68, 2.2, Math.PI, 0); g.strokeStyle = "#2b1a12"; g.lineWidth = 1.4; g.stroke(); } else { oval(s * 4, -69, up ? 2.7 : 2, up ? 3 : 2.2, "#fffdf4"); oval(s * 4, -68.8, 1.1, 1.2, "#2b1a12"); } }
    if (mood !== "CALM") oval(0, -59.6, 3.8, mood === "LAUGH" ? 3.4 : 4, "#5a1e1e"); oval(0, -64.6, 2.4, 2, "#d08a68"); for (const s of [-1, 1]) curve([0, -62.6], [s * 6, -60 + Math.sin(now / 200) * .5], [s * 11.4, -66.4], "#4a2a16", 2.7);
    g.translate(0, mood === "AMAZED" ? -8 - Math.abs(Math.sin(now / 150)) * 7 : -laugh); oval(0, -75, 15.6, 4, "#7b3f6b"); area([[-9.6, -76], [-8, -89], [8, -89], [9.6, -76]], "#94508a"); limb([[-9.4, -78], [9.4, -78]], "#f0cf7a", 2.4); curve([8, -80], [19, -92], [13, -101], "#f4ecd8", 3.4); g.restore();
  }
  function stall(context) {
    shadow(0, 8, 58, 18); context(); for (const s of [-1, 1]) limb([[s * 40, -14], [s * 44, 10]], "#5e3f20", 5);
    area([[-50, -20], [50, -20], [54, -11], [-54, -11]], "#a5382a"); for (let i = 0; i < 9; i++) area([[-54 + i * 12, -11], [-42 + i * 12, -11], [-42 + i * 12, 2], [-48 + i * 12, 7], [-54 + i * 12, 2]], i % 2 ? "#f4e6c0" : "#a5382a"); limb([[-50, -20], [50, -20]], "#e0705a", 1.6);
  }
  /** The places of the cups at this time of the trick, the ring (null below its cup), and if the cups stand still. */
  function trick(moves, time) {
    const cups = [0, 1, 2]; let order = [0, 1, 2]; const count = moves.length - 1, turn = Math.floor((time - SHOW) / (SWAP + PAUSE)), lift = time < SHOW ? 20 * Math.min(1, time / 200) * (1 - soft(part(time, SHOW - 420, 300))) : 0;
    const places = cups.map(i => ({ x: (i - 1) * CUP, depth: 0 }));
    for (let i = 0; i < Math.min(count, Math.max(0, turn + 1)); i++) {
      const [a, b] = CHANGES[moves[i + 1]], one = order[a], two = order[b], q = i < turn ? 1 : soft(part(time - SHOW - i * (SWAP + PAUSE), 0, SWAP)), from = (a - 1) * CUP, to = (b - 1) * CUP, middle = (from + to) / 2, r = (to - from) / 2;
      places[one] = { x: middle - Math.cos(q * Math.PI) * r, depth: Math.sin(q * Math.PI) }; places[two] = { x: middle + Math.cos(q * Math.PI) * r, depth: -Math.sin(q * Math.PI) }; if (q === 1) places[one].depth = places[two].depth = 0;
      order = [...order]; order[a] = two; order[b] = one;
    }
    return { places, lift, isReady: time > SHOW + count * (SWAP + PAUSE), turn };
  }
  function LANTERNS(t, l, now) {
    if (!t.step) { const q = (now / 900) % 1, y = -40 - Math.sin(q * 3.14) * 40, clap = now - l.at < 400; stall(() => trickster(now, clap ? "AMAZED" : "CALM", [[-9, -36], [9, -36]])); for (const i of [-1, 0, 1]) cup(i * CUP, -12, 0); ring(0, y, 1.1); return; }
    const { places, lift, isReady } = trick(t.moves, now - l.came), busy = places.filter(p => p.depth), still = [[-32, -26], [32, -26]], hands = busy.length ? busy.map(p => [p.x, -32 + p.depth * 5]).sort((a, b) => a[0] - b[0]) : still;
    stall(() => trickster(now, "CALM", hands)); if (lift) ring((t.moves[0] - 1) * CUP, -14);
    for (const [i, p] of [...places.entries()].sort((a, b) => a[1].depth - b[1].depth)) cup(p.x, -12 + p.depth * 6, lift, isReady ? spring((now + i * 260) % 1700, 40, 150) * .12 : 0);
  }
  function endLANTERNS(e, time, now) {
    const lift = 24 * soft(part(time, 0, 260)), late = 24 * soft(part(time, 1000, 300)), ends = time > 260;
    stall(() => trickster(now, !ends ? "CALM" : e.isFine ? "AMAZED" : "LAUGH", ends && e.isFine ? [[-34, -72], [34, -72]] : [[-32, -26], [32, -26]]));
    if (e.isFine || time > 1000) ring((e.spot - 1) * CUP, -14 - (e.isFine && time > 500 ? Math.abs(Math.sin(time / 170)) * 9 : 0), 1.15);
    for (const i of [0, 1, 2]) cup((i - 1) * CUP, -12, i === e.part ? lift : i === e.spot ? late : 0, i === e.part ? -.12 * lift / 24 : 0);
    if (e.isFine) burst((e.spot - 1) * CUP, -30, time - 260, 18, ["#ffcf3a", "#ffe9a4", "#ff9a5a"], 64); else if (ends && time < 2600) for (let i = 0; i < 3; i++) { const q = ((time - 260) / 800 + i / 3) % 1; g.globalAlpha = 1 - q; g.font = "700 12px Georgia, serif"; g.textAlign = "center"; g.fillStyle = "#fff3d2"; g.strokeStyle = "rgb(20 12 6 / .8)"; g.lineWidth = 3; g.strokeText("ha", 24 + i * 8 + q * 10, -78 - q * 24); g.fillText("ha", 24 + i * 8 + q * 10, -78 - q * 24); g.globalAlpha = 1; }
  }

  // --- The straw knight

  /** Where the shield is: at the left, at the right, and before the head. */
  const SHIELD = [[-27, -42], [27, -42], [0, -76]];
  function straw(size, step, now) {
    for (let i = 0; i < 20; i++) { const a = i * .314 - 3.1, r = 15 * size + i % 3 * 2.4; limb([[Math.cos(a) * 9, -40 + Math.sin(a) * 14], [Math.cos(a) * r + Math.sin(now / 600 + i) * .5, -40 + Math.sin(a) * (20 * size)]], STRAW[i % 4], 2); }
    oval(0, -40, 13 * size, 18 * size, "#d8b04a"); for (let i = -3; i <= 3; i++) limb([[i * 3.4 * size, -54], [i * 3 * size, -25]], i % 2 ? "#f4e09a" : "#c99a3a", 1.2); for (const y of [-48, -33]) curve([-12 * size, y], [0, y + 4], [12 * size, y], "#7a5230", 2.4);
    for (let i = 0; i < step * 5; i++) { const a = i * 1.9; limb([[Math.cos(a) * 8, -39 + Math.sin(a) * 12], [Math.cos(a) * 19, -37 + Math.sin(a) * 18]], STRAW[i % 4], 1.5); }
  }
  const pole = () => { limb([[0, 6], [0, -58]], "#5e3f20", 5); limb([[-1, 4], [-1, -57]], "#96683a", 1.8); }, arms = () => { limb([[-27, -46], [27, -46]], "#6d4a28", 4.4); for (const s of [-1, 1]) for (let i = 0; i < 4; i++) limb([[s * 24, -46], [s * (30 + i % 2 * 2), -50 + i * 3]], STRAW[i], 1.7); };
  function bucket(x, y, turn, look = 0) { at(x, y, turn, 1, () => { area([[-9, -13], [9, -13], [12, 9], [-12, 9]], "#9aa5ae"); area([[-9, -13], [-4, -13], [-6, 9], [-12, 9]], "#cfd8de"); area([[5, -13], [9, -13], [12, 9], [7, 9]], "#717c86"); limb([[-11.6, 7.6], [11.6, 7.6]], "#5d666e", 2); oval(0, -13, 9, 2.6, "#b4bec6"); area([[-8.4, -5], [8.4, -5], [8.8, 0], [-8.8, 0]], "#1c1712"); for (const s of [-1, 1]) { oval(s * 4 + look, -2.5, 1.8, 2, "#ffe27a"); } g.beginPath(); g.arc(0, -13, 9, Math.PI, 0); g.strokeStyle = "#5d666e"; g.lineWidth = 1.5; g.stroke(); curve([6, -12], [18, -28], [21, -14], "#c0392b", 4.4); }); }
  function shield(x, y, k = 1) { at(x, y, 0, k, () => { oval(0, 0, 13.4, 15.4, "#4e3319"); oval(0, 0, 11.6, 13.6, "#b5734f"); g.beginPath(); g.ellipse(0, 0, 11.6, 13.6, 0, -1.57, 1.57); g.fillStyle = "#f0dfb4"; g.fill(); oval(0, 0, 3.6, 3.8, "#8f979f"); oval(-1, -1, 1.5, 1.5, "#e0e6ea"); }); }

  function LANCE(t, l, now) {
    const gone = now - l.at, tilt = spring(gone, 60, 380) * .3 * (l.side === 0 ? 1 : l.side === 1 ? -1 : .6), [from, to, q] = ToyArt.shieldOf(t), k = soft(q), [ax, ay] = SHIELD[from], [bx, by] = SHIELD[to], isStop = l.isStop && gone < 700;
    shadow(2, 5, 24, 9); g.save(); g.rotate(tilt + Math.sin(now / 900) * .015); pole(); straw(1 - l.step * .13, l.step, now); arms(); bucket(0, -68, isStop ? Math.sin(now / 50) * .12 : 0, Math.max(-2, Math.min(2, bx / 12)));
    limb([[0, -46], [ax + (bx - ax) * k, ay + (by - ay) * k]], "#6d4a28", 3); shield(ax + (bx - ax) * k + (isStop ? spring(gone, 30, 130) * 4 : 0), ay + (by - ay) * k, isStop ? 1.12 : 1); g.restore();
    const [hx, hy] = SHIELD[l.side ?? 0]; if (isStop) burst(hx, hy, gone, 7, ["#fff6d8", "#c3cad0"], 26); else crumbs(hx * .6, hy, gone, 16, STRAW, { far: 44, up: 34, isLong: true });
  }
  function chick(x, y, now) { oval(x, y, 7.4, 6.6, "#ffe27a"); oval(x + 3.6, y - 7.6, 5, 4.8, "#ffe27a"); oval(x + 5.4, y - 8.4, 1, 1.2, "#1d120a"); area([[x + 8, y - 8.4], [x + 12.4, y - 7], [x + 8, y - 5.6]], "#f08a2a"); const flap = Math.sin(now / 60) * 4; area([[x - 1, y - 2], [x - 9, y - 3 - flap], [x - 3, y + 3]], "#f0c040"); for (const s of [-2, 2]) limb([[x + s, y + 6], [x + s, y + 9.4]], "#f08a2a", 1.3); }
  function endLANCE(e, time, now) {
    const t = time / 1000, fly = part(time, 0, 900), bx = fly * 46, by = -68 - Math.sin(fly * 2.4) * 54 + fly * fly * 74, hop = time > 700 ? Math.abs(Math.sin(now / 150)) * 7 * (1 - part(time, 2600, 400)) : 0, away = part(time, 2700, 900);
    shadow(2, 5, 24, 9); g.save(); g.rotate(spring(time, 60, 420) * .3); pole(); arms(); chick(0 + away * away * -120, -66 - hop - Math.sin(away * 3.14) * 24, now); g.restore();
    for (let i = 0; i < 9; i++) limb([[-20 + i * 5, 7 + i % 3 * 3], [-12 + i * 5, 5 + i % 4 * 3]], STRAW[i % 4], 2); at(-34, 2, 1.35, 1, () => shield(0, 0)); crumbs(0, -40, time, 46, STRAW, { far: 74, up: 62, isLong: true });
    bucket(fly < 1 ? bx : 46, fly < 1 ? by : -4 - Math.abs(spring(time - 900, 60, 240)) * 14, fly < 1 ? t * 11 : 1.75 + spring(time - 900, 80, 300) * .5); if (e.isFine) burst(0, -52, time, 18, ["#ffe27a", "#fff6d8", "#ff9a5a"], 70);
  }

  const PLAY = { TABLE, MILESTONE, HAMMER, HORNS, LANTERNS, LANCE }, END = { TABLE: endTABLE, MILESTONE: endMILESTONE, HAMMER: endHAMMER, HORNS: endHORNS, LANTERNS: endLANTERNS, LANCE: endLANCE };
  /** When the points of each toy appear, in milliseconds after the last touch. */
  const REVEAL = { TABLE: 250, MILESTONE: 420, HAMMER: 380, HORNS: 200, LANTERNS: 420, LANCE: 200 };
  function paint(context, paintIt) { const before = g; g = context; paintIt(); g = before; }
  Object.assign(ToyArt, { LONG, REVEAL, trick, CUP, PLAY, END,
    play(context, toy, local, now) { paint(context, () => PLAY[toy.event](toy, local, now)); },
    end(context, end, now) { const time = now - end.at; paint(context, () => { g.save(); g.globalAlpha = 1 - part(time, LONG - 500, 500); END[end.event](end, time, now); g.restore(); }); },
    glint(context, x, y, r, turn, colour = "#f4faff") { paint(context, () => star(x, y, r, colour, turn)); },
  });
}
