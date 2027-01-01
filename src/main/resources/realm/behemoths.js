"use strict";
/* The enormous bosses of a clan: the land behind them, and the beasts themselves. A picture has 900 x 340 points. */
const Behemoths = {};
{
  const W = 900, H = 340, FLOOR = 214;
  let g;
  const clamp = t => Math.max(0, Math.min(1, t)), ease = t => t * t * (3 - 2 * t), mix = (a, b, t) => a + (b - a) * t;
  const path = points => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); };
  const poly = (points, colour) => { path(points); g.closePath(); g.fillStyle = colour; g.fill(); };
  const line = (points, colour, width) => { path(points); g.strokeStyle = colour; g.lineWidth = width; g.lineCap = g.lineJoin = "round"; g.stroke(); };
  const oval = (x, y, rx, ry, colour, turn = 0) => { g.beginPath(); g.ellipse(x, y, Math.max(0, rx), Math.max(0, ry), turn, 0, 7); g.fillStyle = colour; g.fill(); };
  /** A closed shape without corners through these points. */
  function curve(points) {
    const n = points.length, at = i => points[(i + n) % n];
    g.beginPath(); g.moveTo(...at(0));
    for (let i = 0; i < n; i++) { const [a, b, c, d] = [at(i - 1), at(i), at(i + 1), at(i + 2)]; g.bezierCurveTo(b[0] + (c[0] - a[0]) / 6, b[1] + (c[1] - a[1]) / 6, c[0] - (d[0] - b[0]) / 6, c[1] - (d[1] - b[1]) / 6, c[0], c[1]); }
    g.closePath();
  }
  const blob = (points, colour) => { curve(points); g.fillStyle = colour; g.fill(); };
  /** Paints only in a shape. */
  function inside(points, paint) { g.save(); curve(points); g.clip(); paint(); g.restore(); }
  const down = (y0, y1, ...colours) => { const all = g.createLinearGradient(0, y0, 0, y1); colours.forEach((c, i) => all.addColorStop(i / (colours.length - 1), c)); return all; };
  const glow = (x, y, r, colour, much = 1) => { const all = g.createRadialGradient(x, y, 0, x, y, r); all.addColorStop(0, colour); all.addColorStop(1, "rgb(0 0 0 / 0)"); g.save(); g.globalAlpha *= clamp(much); g.fillStyle = all; g.fillRect(x - r, y - r, 2 * r, 2 * r); g.restore(); };
  /** An arm that is thick at its start and thin at its end. */
  function arm(points, from, to, colour) {
    const last = points.length - 1, side = k => points.map(([x, y], i) => { const [ax, ay] = points[Math.max(0, i - 1)], [bx, by] = points[Math.min(last, i + 1)], long = Math.hypot(bx - ax, by - ay) || 1, r = mix(from, to, i / last) * k; return [x - (by - ay) / long * r, y + (bx - ax) / long * r]; });
    poly([...side(1), ...side(-1).reverse()], colour); oval(...points[last], to, to, colour);
  }
  const bend = (a, b, c, d, n = 18) => Array.from({ length: n + 1 }, (_, i) => { const t = i / n, s = 1 - t; return [0, 1].map(k => s ** 3 * a[k] + 3 * s * s * t * b[k] + 3 * s * t * t * c[k] + t ** 3 * d[k]); });

  // --- The land. It does not move, so the page paints it one time.

  function hills() {
    g.fillStyle = down(0, FLOOR, "#54728c", "#a9b7a4", "#e3c98f"); g.fillRect(0, 0, W, FLOOR + 20);
    const random = randomOf(11);
    for (let i = 0; i < 9; i++) { const x = random() * W, y = 22 + random() * 60; for (let k = 0; k < 5; k++) oval(x + k * 22, y + random() * 8, 30, 7 + random() * 5, "rgb(255 244 220 / .16)"); }
    for (const [y, tall, colour, seed] of [[150, 46, "#7f957f", 3], [178, 36, "#647d5a", 7], [204, 26, "#4d6841", 5]]) { const r = randomOf(seed), all = [[0, H]]; for (let x = 0; x <= W; x += 60) all.push([x, y - r() * tall]); poly([...all, [W, H]], colour); }
    g.fillStyle = down(FLOOR - 14, H, "#5d7a3f", "#7f9a4c", "#5b7437"); g.fillRect(0, FLOOR - 8, W, H);
    for (let i = 0; i < 360; i++) { const t = random(), x = random() * W, y = FLOOR + t * (H - FLOOR); line([[x, y], [x + random() * 4 - 2, y - 3 - t * 6]], random() > .5 ? "rgb(40 62 24 / .5)" : "rgb(190 208 120 / .45)", 1.4); }
    for (let i = 0; i < 26; i++) { const t = random(), x = random() * W, y = FLOOR + 8 + t * (H - FLOOR), k = 3 + t * 9; oval(x, y + k * .4, k * 1.2, k * .5, "rgb(20 26 10 / .3)"); poly([[x - k, y + k * .4], [x - k * .6, y - k * .5], [x + k * .3, y - k * .7], [x + k, y + k * .3]], "#8b8a78"); poly([[x - k * .6, y - k * .5], [x + k * .3, y - k * .7], [x, y]], "#aeab94"); }
  }
  function lake() {
    g.fillStyle = down(0, FLOOR, "#28394a", "#4d6a70", "#93a78d"); g.fillRect(0, 0, W, FLOOR + 20);
    const random = randomOf(23);
    for (const [y, tall, colour, seed] of [[166, 60, "#3d5558", 9], [186, 40, "#2f4544", 4]]) { const r = randomOf(seed), all = [[0, H]]; for (let x = 0; x <= W; x += 14) all.push([x, y - r() * tall * (.5 + .5 * Math.sin(x / 90))]); poly([...all, [W, H]], colour); }
    g.fillStyle = down(FLOOR - 26, H, "#48645f", "#2c4a49", "#1f3536"); g.fillRect(0, FLOOR - 26, W, H);
    for (let i = 0; i < 120; i++) { const t = random(), y = FLOOR - 20 + t * 140, x = 330 + random() * 580; line([[x, y], [x + 14 + t * 40, y]], `rgb(190 220 200 / ${.08 + random() * .13})`, 1 + t * 1.4); }
    const shore = [[-20, FLOOR - 4], [120, FLOOR - 12], [260, FLOOR], [360, FLOOR + 26], [420, FLOOR + 66], [440, H + 20], [-20, H + 20]];
    blob(shore.map(([x, y]) => [x + 14, y + 5]), "#22312a"); blob(shore, down(FLOOR - 10, H, "#5f6a45", "#77754c", "#5d5a39"));
    inside(shore, () => { for (let i = 0; i < 230; i++) { const t = random(), x = random() * 440, y = FLOOR + t * 130; oval(x, y, 3 + t * 8, 1 + t * 2, random() > .5 ? "rgb(40 44 24 / .3)" : "rgb(190 184 128 / .2)"); } });
    for (let i = 0; i < 46; i++) { const x = random() > .6 ? 380 + random() * 60 : random() * 60, y = FLOOR + 30 + random() * 90, tall = 24 + random() * 34; line([[x, y], [x + random() * 8 - 4, y - tall]], "#56683a", 2); oval(x + 1, y - tall, 2, 6, "#5b3d22"); }
  }
  function woods() {
    g.fillStyle = down(0, FLOOR, "#120d1e", "#3a1c26", "#9a3d1c"); g.fillRect(0, 0, W, FLOOR + 20);
    const random = randomOf(31);
    for (let i = 0; i < 60; i++) oval(random() * W, random() * 110, .7 + random(), .7 + random(), `rgb(255 236 200 / ${.2 + random() * .5})`);
    oval(150, 58, 24, 24, "#e9d9b0"); oval(159, 53, 21, 21, "#1b1120");
    for (const [y, tall, colour, step, seed] of [[212, 118, "#43202a", 30, 2], [220, 158, "#23121c", 58, 6]]) { const r = randomOf(seed); for (let x = -10; x < W + 20; x += step * (.7 + r() * .6)) { const top = y - tall * (.5 + r() * .5); line([[x, y + 10], [x + r() * 8 - 4, top]], colour, step / 7); for (let k = 0; k < 6; k++) { const t = .25 + r() * .7, long = 10 + r() * step * .6, side = r() > .5 ? 1 : -1, yy = mix(y, top, t); line([[x, yy], [x + side * long, yy - long * .8]], colour, step / 16); } } }
    g.fillStyle = down(FLOOR - 10, H, "#4b2518", "#38201a", "#1f1413"); g.fillRect(0, FLOOR - 6, W, H);
    for (let i = 0; i < 260; i++) { const t = random(), y = FLOOR + t * 120; oval(random() * W, y, 4 + t * 16, 1 + t * 3, random() > .4 ? "rgb(10 6 8 / .35)" : "rgb(190 96 50 / .18)"); }
    for (let i = 0; i < 70; i++) { const x = random() * W, y = FLOOR + random() * 120; glow(x, y, 7 + random() * 7, "rgb(255 130 40 / .5)"); oval(x, y, 1.4, 1, "#ffc766"); }
  }
  const lands = new Map(), LANDS = { BARROWBACK: hills, MIREMAW: lake, CINDERMOTH: woods };
  function land(id, scale) {
    const key = `${id} ${scale}`;
    if (!lands.has(key)) {
      const canvas = document.createElement("canvas"), kept = g; canvas.width = Math.round(W * scale); canvas.height = Math.round(H * scale);
      g = canvas.getContext("2d"); g.scale(scale, scale); LANDS[id](); g = kept;
      if (lands.size > 5) lands.clear();
      lands.set(key, canvas);
    }
    return lands.get(key);
  }

  // --- The hill that walks

  function leg(x, y, lift, k, colour, light) {
    const foot = y - lift * 74, all = [[x - 30 * k, y - 96], [x + 30 * k, y - 96], [x + 27 * k, foot - 26], [x + 37 * k, foot], [x - 39 * k, foot], [x - 28 * k, foot - 26]];
    oval(x, y + 2, 46 * k, 9 * k, `rgb(12 16 6 / ${.45 - lift * .25})`);
    poly(all, colour); poly([[x - 30 * k, y - 96], [x - 8 * k, y - 96], [x - 12 * k, foot], [x - 39 * k, foot], [x - 28 * k, foot - 26]], light);
    for (const i of [-1, 0, 1]) oval(x + i * 24 * k - 2, foot - 5, 11 * k, 9 * k, "#c9bf9c");
    for (let i = 0; i < 3; i++) line([[x - 22 * k, foot - 34 - i * 15], [x + 4 * k, foot - 30 - i * 15], [x + 20 * k, foot - 36 - i * 15]], "rgb(30 28 18 / .45)", 2.4);
  }
  const SHELL = [[-176, 6], [-168, -50], [-128, -112], [-62, -154], [10, -166], [84, -146], [140, -98], [168, -36], [172, 10], [90, 28], [-60, 30]];
  function shell(now) {
    blob(SHELL.map(([x, y]) => [x * 1.03, y * 1.02 + 8]), "#4c4531");
    blob(SHELL, down(-170, 30, "#94ad55", "#6b8a3e", "#4b6530"));
    inside(SHELL, () => {
      const random = randomOf(4);
      for (let i = 0; i < 190; i++) { const x = -176 + random() * 350, y = -166 + random() * 190; line([[x, y], [x + random() * 5 - 2, y - 5 - random() * 6]], random() > .45 ? "rgb(36 56 18 / .55)" : "rgb(200 216 124 / .5)", 1.7); }
      for (const [x, y, rx, ry] of [[-94, -56, 40, 26], [40, -90, 44, 24], [106, -30, 36, 24], [-20, -12, 44, 22]]) { oval(x, y + 5, rx, ry, "rgb(24 34 12 / .35)"); oval(x, y, rx, ry, "#829c4a"); oval(x - 7, y - 6, rx * .72, ry * .6, "rgb(196 212 118 / .3)"); }
      blob([[-190, -8], [-100, 10], [0, 16], [100, 10], [190, -14], [190, 50], [-190, 50]], "#6f6849");
      for (let i = 0; i < 15; i++) { const x = -176 + i * 25; poly([[x, 4 + i % 3 * 3], [x + 18, 1 + i % 2 * 5], [x + 23, 26], [x - 2, 29]], i % 2 ? "#a19a78" : "#8b8465"); line([[x, 4 + i % 3 * 3], [x + 18, 1 + i % 2 * 5]], "rgb(240 232 196 / .45)", 2); }
    });
    // An old grave with its stones and a dead tree.
    poly([[-46, -148], [-34, -190], [22, -194], [38, -152]], "#7d785f"); poly([[-34, -190], [22, -194], [30, -204], [-44, -200]], "#b2ac8c"); poly([[-14, -150], [-12, -180], [8, -181], [12, -152]], "#1d1a12"); glow(-1, -164, 20, "rgb(255 190 80 / .8)", .5 + .2 * Math.sin(now / 400));
    for (const [x, y, tall, tilt] of [[-104, -128, 32, -8], [-76, -146, 38, -3], [70, -150, 34, 5], [100, -130, 28, 10]]) { poly([[x - 8, y + 8], [x - 6 + tilt, y - tall], [x + 7 + tilt, y - tall + 4], [x + 9, y + 8]], "#8f8a70"); poly([[x - 8, y + 8], [x - 6 + tilt, y - tall], [x - 1 + tilt, y - tall], [x - 1, y + 8]], "#bab495"); }
    line([[134, -96], [140, -134], [132, -170]], "#4a3826", 8); for (const [a, b] of [[[139, -130], [166, -160]], [[135, -152], [112, -184]], [[133, -166], [146, -194]], [[156, -148], [174, -150]]]) line([a, b], "#4a3826", 4);
  }
  function barrow(p, now) {
    const lift = ease(p.lift), breath = Math.sin(now / 900) * 2, sink = p.open ? 22 : 0, sway = p.hurt ? Math.sin(now / 18) * 3 : 0;
    g.save(); g.translate(650 + sway, 300);
    oval(4, 4, 214, 24, "rgb(10 14 4 / .42)");
    leg(122, -16, 0, .86, "#514c38", "#625c44"); leg(-82, -16, lift, .86, "#514c38", "#625c44"); leg(70, 2, 0, 1.1, "#6d664b", "#8d8563"); leg(-128, 2, lift, 1.1, "#6d664b", "#8d8563");
    g.save(); g.translate(120, -96); g.rotate(lift * .2); g.translate(-120, 34 + sink + breath);
    // The neck and the head.
    const nod = p.open ? 34 : -lift * 16, HEAD = [[-296, -78], [-284, -112], [-246, -132], [-204, -122], [-180, -90], [-190, -52], [-232, -36], [-282, -42]].map(([x, y]) => [x, y + nod]);
    arm(bend([-120, -58], [-160, -54], [-180, -70 + nod * .6], [-214, -80 + nod]), 52, 38, "#7a7355"); arm(bend([-120, -74], [-160, -72], [-180, -88 + nod * .6], [-214, -98 + nod]), 22, 14, "#958d6b");
    blob(HEAD, down(-134 + nod, -34 + nod, "#a89f7a", "#7f7857", "#58523b"));
    inside(HEAD, () => { oval(-234, -130 + nod, 52, 18, "#6d8a3f"); for (let i = 0; i < 9; i++) line([[-270 + i * 9, -120 + nod], [-272 + i * 9, -104 + nod - i % 3 * 5]], "#557032", 4); for (let i = 0; i < 4; i++) line([[-190 - i * 8, -90 + nod], [-196 - i * 8, -60 + nod]], "rgb(40 36 22 / .35)", 2); });
    poly([[-300, -74 + nod], [-262, -78 + nod], [-224, -66 + nod], [-262, -52 + nod], [-296, -54 + nod]], "#3a3323"); if (p.lift > .1 || p.hurt) poly([[-290, -68 + nod], [-236, -66 + nod], [-262, -48 + nod], [-286, -46 + nod]], "#8c3a2a");
    poly([[-306, -84 + nod], [-262, -90 + nod], [-222, -72 + nod], [-262, -68 + nod], [-298, -62 + nod]], "#c4b88e"); for (const x of [-292, -276, -258]) poly([[x - 5, -68 + nod], [x + 5, -69 + nod], [x, -56 + nod]], "#efe6c4");
    const eye = p.open ? "#8d8a6a" : p.lift > .1 ? "#ff5a24" : "#ffc23c"; glow(-248, -100 + nod, 26, eye, p.open ? .1 : .8); oval(-248, -100 + nod, 11, p.open ? 3 : 9, "#2a2114"); oval(-249, -100 + nod, 8, p.open ? 1.6 : 6.6, eye); if (!p.open) oval(-250, -100 + nod, 2.4, 6, "#1a1108"); line([[-266, -112 + nod], [-232, -108 + nod]], "#4c4630", 7);
    shell(now);
    g.restore();
    g.restore();
  }

  // --- The hunger of the lake

  /** One of the three arms. {@code rise} is 0 in the water, 1 high in the air, and it falls to the left. */
  function tentacle(x, rise, fall, now, i) {
    const wave = Math.sin(now / 460 + i * 2) * 12, top = [mix(x - 34 + wave, 236 + i * 20, fall), mix(mix(170, 22, rise), 296, fall)], way = bend([x, 268], [x + 46, 170], [mix(x + 60, x - 60, fall), mix(mix(150, 10, rise), 60, fall)], top);
    oval(x, 272, 34, 8, "rgb(180 214 196 / .35)");
    const thin = 6 + fall * 9; arm(way, 26, thin, "#33503f"); arm(way.map(([a, b]) => [a - 5, b - 2]), 15, thin / 2, "#5d8060");
    way.forEach(([a, b], n) => { if (n > 2 && n % 2) { const r = mix(8, 2.4, n / way.length); oval(a + 9 - n * .4, b + 3, r, r * .8, "#c98a8e"); oval(a + 9 - n * .4, b + 3, r * .45, r * .4, "#6d3440"); } });
    if (rise > .2 && fall < .3) for (let k = 0; k < 4; k++) { const t = (now / 700 + k * .27) % 1; oval(top[0] + 10 + k * 13, top[1] + 20 + t * 130, 2, 4, `rgb(190 226 214 / ${.6 - t * .5})`); }
  }
  const MAW = [[-150, 42], [-166, -10], [-138, -84], [-78, -134], [0, -150], [76, -134], [134, -86], [160, -14], [146, 44], [0, 62]];
  function mire(p, now) {
    const open = p.open ? .35 : .72 + p.lift * .28 + Math.sin(now / 700) * .05, bob = Math.sin(now / 1100) * 5 + (p.open ? 34 : 0), sway = p.hurt ? Math.sin(now / 18) * 4 : 0;
    const rise = i => p.open ? .1 : p.arms > i ? 1 : p.arms >= 0 ? .1 : .55, fall = i => p.fallen === i ? p.fall : 0;
    tentacle(820, rise(0), fall(0), now, 0); tentacle(520, rise(1), fall(1), now, 1);
    g.save(); g.translate(668 + sway, 246 + bob);
    blob(MAW, down(-150, 60, "#688a62", "#3f6050", "#233b38"));
    inside(MAW, () => {
      const random = randomOf(8);
      for (let i = 0; i < 70; i++) { const x = -160 + random() * 320, y = -150 + random() * 200, r = 3 + random() * 9; oval(x, y, r, r * .8, random() > .5 ? "rgb(24 44 38 / .45)" : "rgb(160 188 128 / .3)"); }
      for (let i = 0; i < 9; i++) line([[-140 + i * 35, -150], [-150 + i * 38, -60 + i % 3 * 16], [-146 + i * 36, 60]], "rgb(18 34 30 / .25)", 7);
    });
    // The mouth is a ring of teeth, and deeper there is one more.
    oval(0, -22, 112, 74 * open, "#1c2a26"); oval(0, -22, 104, 67 * open, "#a4525a"); oval(0, -20, 88, 54 * open, "#64242f"); oval(0, -16, 62, 36 * open, "#2a0c14"); if (!p.open) glow(0, -14, 60, "rgb(150 240 120 / .55)", .4 + p.lift * .6);
    for (const [r, k, n, long] of [[104, 67, 20, 25], [68, 40, 13, 15]]) for (let i = 0; i < n; i++) { const a = i / n * 6.283 + .1, x = Math.cos(a) * r, y = -21 + Math.sin(a) * k * open, w = long * .24; poly([[x - Math.sin(a) * w, y + Math.cos(a) * w], [x + Math.sin(a) * w, y - Math.cos(a) * w], [x - Math.cos(a) * long, y - Math.sin(a) * long * open]], i % 3 ? "#efe7c6" : "#d2c69a"); }
    for (const [x, y, r] of [[-92, -98, 13], [-56, -122, 17], [-8, -132, 12], [42, -126, 19], [88, -102, 14], [116, -70, 10], [-122, -66, 9]]) { oval(x, y, r + 4, r + 3, "#243c34"); oval(x, y, r, p.open ? r * .3 : r, "#e8d44a"); if (!p.open) { oval(x - r * .3, y + r * .1, r * .32, r * .75, "#1a1408"); oval(x - r * .45, y - r * .45, r * .18, r * .18, "#fffbe0"); } }
    for (const [x, y] of [[-140, -30], [136, -36], [128, 6], [-132, 8]]) { poly([[x - 12, y + 9], [x - 5, y - 9], [x + 5, y - 9], [x + 12, y + 9]], "#b9b29a"); oval(x, y - 9, 5, 3, "#3a382c"); }
    g.restore();
    for (let i = 0; i < 7; i++) oval(668 + Math.sin(now / 900 + i) * 8, 290 + i * 2, 186 - i * 4, 15 - i, i % 2 ? "rgb(46 76 72 / .75)" : "rgb(160 200 182 / .22)");
    tentacle(462, rise(2), fall(2), now, 2);
  }

  // --- The night with wings

  function wing(k, open, now) {
    g.save(); g.scale(k * Math.max(.16, open), 1);
    const back = [[10, 10], [70, 0], [140, 34], [158, 88], [118, 128], [66, 112], [26, 66]], front = [[8, -8], [50, -78], [130, -138], [206, -150], [232, -112], [214, -46], [160, 6], [80, 26]];
    for (const [all, a, b, c] of [[back, "#b04a1c", "#5d2320", "#2d1420"], [front, "#d8742a", "#6b2a22", "#2a1322"]]) {
      blob(all.map(([x, y]) => [x * 1.03, y * 1.03 + 2]), "#170c14"); blob(all, down(-150, 130, c, b, a));
      inside(all, () => { for (let i = 0; i < 9; i++) line([[0, 0], [260 * Math.cos(-1.1 + i * .27), 260 * Math.sin(-1.1 + i * .27)]], "rgb(20 8 12 / .4)", 3); for (let i = 0; i < 16; i++) oval(...all[i % all.length].map(v => v * .93), 13, 11, "rgb(24 10 16 / .5)"); });
    }
    for (const [x, y, r] of [[148, -84, 36], [96, 66, 22]]) { glow(x, y, r * 2, "rgb(255 150 50 / .6)", .7 + .3 * Math.sin(now / 300)); oval(x, y, r, r, "#1c0e14"); oval(x, y, r * .82, r * .82, "#ffb23c"); oval(x, y, r * .56, r * .56, "#c8401c"); oval(x, y, r * .3, r * .3, "#160a10"); oval(x - r * .3, y - r * .35, r * .14, r * .14, "#fff3c8"); }
    g.restore();
  }
  function moth(p, now) {
    const fold = p.lift > 0 ? 1 - ease(clamp(p.lift * 3)) * .82 : p.open ? .5 : .84 + Math.sin(now / 260) * .16, y = (p.open ? 236 : 168) + Math.sin(now / 520) * 8, shiver = p.hurt || p.lift > .3 ? Math.sin(now / 20) * 3 : 0;
    oval(656, 306, 150 * (.4 + fold * .6), 15, "rgb(6 2 6 / .5)"); glow(656, y, 260, "rgb(255 110 30 / .5)", .5 + p.lift * .5);
    g.save(); g.translate(656 + shiver, y); if (p.open) g.rotate(.22);
    for (const k of [1, -1]) wing(k, fold, now);
    for (const k of [1, -1]) for (let i = 0; i < 3; i++) line([[k * 12, 6 + i * 14], [k * (40 + i * 5), 22 + i * 17], [k * (30 + i * 9), 56 + i * 16]], "#1f1118", 5);
    for (let i = 6; i >= 0; i--) { const yy = 16 + i * 17, r = 27 - i * 2.6; oval(0, yy, r, 14, i % 2 ? "#3a1a1c" : "#8a3f20"); oval(-r * .3, yy - 4, r * .5, 5, "rgb(255 190 110 / .3)"); } glow(0, 112, 36, "rgb(255 160 60 / .9)", .8);
    const random = randomOf(6); oval(0, -14, 36, 32, "#4a241d"); for (let i = 0; i < 90; i++) { const a = random() * 6.28, r = 22 + random() * 17; line([[Math.cos(a) * r * .8, -14 + Math.sin(a) * r * .74], [Math.cos(a) * r * 1.16, -10 + Math.sin(a) * r * 1.04]], ["#d99a5a", "#a65f34", "#f0c98a"][i % 3], 3); }
    oval(0, -48, 25, 21, "#2c161a"); for (const k of [1, -1]) {
      oval(k * 14, -50, 12, 14, "#120a0e"); glow(k * 14, -50, 24, p.lift > 0 ? "rgb(255 70 30 / .9)" : "rgb(255 190 60 / .8)", p.open ? .1 : .8); oval(k * 14, -50, 9, p.open ? 3 : 11, p.lift > 0 ? "#ff5a2a" : "#ffb03c"); oval(k * 12, -54, 3, 4, "#fff0c0");
      const way = bend([k * 8, -64], [k * 20, -110], [k * 60, -120], [k * 82, -96]); arm(way, 3.4, 1.4, "#d99a5a"); way.forEach(([a, b], i) => { if (i > 3) { line([[a, b], [a + k * 2, b + 13]], "#a65f34", 2); line([[a, b], [a + k * 7, b - 9]], "#a65f34", 2); } });
      line([[k * 5, -34], [k * 9, -22], [k * 2, -14]], "#e7d9b0", 4);
    }
    g.restore();
    for (let i = 0; i < 34; i++) { const t = (now / (1700 + i * 37) + i * .13) % 1, a = i * 2.4; oval(656 + Math.cos(a) * (60 + i * 6) + Math.sin(now / 400 + i) * 14, y + 110 - t * 230, 2.4 * (1 - t) + .6, 2.4 * (1 - t) + .6, i % 3 ? "#ff9a3c" : "#ffe08a"); }
  }

  /** @param pose lift: 0 to 1 while it lifts itself, open: it cannot defend itself, hurt: somebody hits it hard, gone: 0 to 1 while it falls.
      For the lake: arms are the ones in the air or -1, fallen is the arm that falls now, and fall its way from 0 to 1. */
  function draw(canvas, id, pose, now) {
    g = canvas;
    const p = { lift: 0, open: false, hurt: false, gone: 0, arms: -1, fallen: -1, fall: 0, ...pose };
    g.save();
    if (p.gone > 0) { g.globalAlpha = 1 - ease(clamp(p.gone * 1.2 - .2)); g.translate(Math.sin(now / 24) * 5 * (1 - p.gone), p.gone * 120); }
    ({ BARROWBACK: barrow, MIREMAW: mire, CINDERMOTH: moth })[id](p, now);
    g.restore();
  }

  /** The beast in its land in a canvas that has the size of the page. Gives the context, so others can paint on it. */
  function paint(canvas, id, pose, now, shake = 0) {
    const wide = canvas.clientWidth; if (!wide) return null;
    const ratio = Math.min(2, devicePixelRatio || 1), scale = wide * ratio / W, across = Math.round(W * scale), tall = Math.round(H * scale);
    if (canvas.width !== across || canvas.height !== tall) { canvas.width = across; canvas.height = tall; }
    const c = canvas.getContext("2d"); c.setTransform(1, 0, 0, 1, 0, 0); c.drawImage(land(id, scale), 0, 0); c.setTransform(scale, 0, 0, scale, shake * scale, 0);
    draw(c, id, pose, now);
    return c;
  }

  Object.assign(Behemoths, { W, H, FLOOR, draw, paint });
}
