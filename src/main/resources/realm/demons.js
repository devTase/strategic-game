"use strict";
/* The demons of the black tower: large, ugly, and proud of it. */
{
  const { eye, maw, warts } = Monsters, breath = (speed, shift = 0) => Math.sin(performance.now() / speed + shift);
  const swing = o => o.step == null ? 0 : Math.sin(o.step * 6.283), hop = o => o.step == null ? 0 : Math.abs(Math.cos(o.step * 6.283));
  const bite = o => o.act == null ? 0 : Math.max(0, Math.sin(o.act * 3.1416));
  const strike = phase => phase < .6 ? -2.2 * (phase / .6) : -2.2 + 3 * Math.min(1, (phase - .6) / .18);
  const facing = (o, p) => p.g.scale(Math.cos(o.heading) < 0 ? -1 : 1, 1);
  const EMBER = "#ff8a2a", GLOW = "#ffd27a";

  /** A horn that turns: thick at the head, and a point at its end. */
  function horn(p, x, y, dx, dy, turn, r, colour = "#d9cba4") {
    const mx = x + dx * .45 + turn, my = y + dy * .7;
    for (let i = 0; i < 9; i++) { const t = i / 9, u = 1 - t; p.oval(u * u * x + 2 * u * t * mx + t * t * (x + dx), u * u * y + 2 * u * t * my + t * t * (y + dy), r * (1 - t * .86), r * (1 - t * .86), i % 3 === 2 ? "#8f7f58" : colour); }
  }
  /** Fire that shows through a skin. */
  function crack(p, points, wide) { const hot = .6 + breath(420, points[0][0]) * .3; p.limb(points, `rgb(255 96 20 / ${hot * .6})`, wide * 2.6); p.limb(points, EMBER, wide); p.limb(points, GLOW, wide * .4); }
  function flame(p, x, y, r, shift = 0) {
    const s = breath(110, shift) * r * .3, up = r * (2.3 + breath(83, shift) * .4);
    p.area([[x - r, y], [x - r * .7, y - r], [x + s, y - up], [x + r * .7, y - r], [x + r, y]], "#d8521e"); p.area([[x - r * .55, y], [x - r * .3, y - r * .8], [x + s * .7, y - up * .66], [x + r * .4, y - r * .7], [x + r * .55, y]], "#ffb63a");
  }
  function sparks(p, wide, tall, count) { for (let i = 0; i < count; i++) { const t = (performance.now() / 1900 + i * .31) % 1; p.oval(Math.sin(i * 2.7 + t * 3) * wide, -6 - t * tall, 1.1 * (1 - t) + .3, 1.1 * (1 - t) + .3, `rgb(255 170 70 / ${1 - t})`); } }

  // --- The imp: more ears and teeth than anything else

  function imp(o, p) {
    facing(o, p);
    const s = swing(o), b = bite(o), skin = "#b4a03c", dark = "#83702a", belly = "#dbcb7a", flap = breath(260) * 1.6;
    p.g.translate(0, -hop(o) * 4);
    p.g.beginPath(); p.g.moveTo(-3, -5); p.g.bezierCurveTo(-11, -2, -13, -9, -10 + flap * .4, -13); p.g.strokeStyle = dark; p.g.lineWidth = 1.5; p.g.stroke(); p.area([[-12.4 + flap * .4, -12], [-7.8 + flap * .4, -12.4], [-10.4 + flap * .4, -16.6]], dark);
    p.limb([[-2, -5], [-3 - s * 3, -.8]], dark, 2.4); p.limb([[2, -5], [3 + s * 3, -.8]], skin, 2.4); for (const x of [-2.4 - s * 3, 4 + s * 3]) p.oval(x, -.6, 2.6, 1.2, dark);
    p.limb([[-3.6, -9], [-7, -6 + s], [-6, -3]], dark, 1.8); p.oval(0, -7.4, 4.8, 4.6, skin); p.oval(1.2, -6.4, 3.5, 3.5, belly); p.oval(2, -5.6, .5, .6, dark);
    for (const [k, c] of [[-1, dark], [1, skin]]) { p.area([[k * 3, -15.6], [k * 14, -21 + flap * k], [k * 11, -15 + flap * k], [k * 4, -12]], c); p.area([[k * 4, -15], [k * 11.4, -19 + flap * k], [k * 9.4, -15 + flap * k]], "#d98c6a"); }
    p.oval(0, -15, 7, 6, skin); p.area([[-5, -19], [-3, -20], [-6, -24]], "#d9cba4"); p.area([[2, -20.4], [4.4, -19.6], [5.4, -25.4]], "#d9cba4");
    maw(p, 1.4, -11.8 + b, 5.6, 1.5 + b * 2, 7, b > 0); eye(p, -1.6, -16.6, 2.7, "#c8452a", o.id ?? 0); eye(p, 4, -16.2, 1.9, "#c8452a", 2); p.oval(2.4, -13.8, 1.3, .9, dark); warts(p, [[-5, -13.6, .9]], dark, belly);
    const a = o.act == null ? -.4 + s * .3 : strike(o.act); p.g.save(); p.g.translate(4, -9.6); p.g.rotate(a + .9); p.limb([[0, 0], [5, 0]], skin, 1.9); p.limb([[3, 1.6], [6.4, -9]], "#4a3a34", 1.3); for (const d of [-2, 0, 2]) p.limb([[6.4, -9], [7.4 + d, -14 + Math.abs(d) * .4]], "#aeb4ba", 1); p.g.restore();
  }

  // --- The brute with the great horns: black stone with fire below it

  function gorehorn(o, p) {
    facing(o, p);
    const s = swing(o), a = o.act == null ? -.2 + s * .2 : strike(o.act), b = bite(o), hide = "#3d3536", light = "#5a4d4b", dark = "#271f21";
    p.limb([[-6, -19], [-9 - s * 5, -11], [-6 - s * 6, -5]], dark, 8); p.limb([[-6 - s * 6, -6], [-8 - s * 6, -1.6]], dark, 5); p.limb([[6, -19], [10 + s * 5, -11], [7 + s * 6, -5]], hide, 8.4); p.limb([[7 + s * 6, -6], [6 + s * 6, -1.6]], hide, 5.4);
    for (const x of [-9 - s * 6, 6 + s * 6]) { p.area([[x - 4, 0], [x - 2, -4], [x + 3, -4], [x + 5, 0]], "#151012"); p.limb([[x + .6, -3.4], [x + 1, 0]], light, .8); }
    p.g.translate(0, -hop(o) * 2.4); p.limb([[-14, -41], [-23 - s * 2, -29], [-20 - s * 4, -15]], dark, 8.6); p.oval(-20 - s * 4, -13, 6, 5.6, dark); for (const d of [-3, 0, 3]) p.limb([[-20 - s * 4 + d, -10], [-20.6 - s * 4 + d, -5.4]], "#d9cba4", 1.6);
    p.area([[-13, -20], [-20, -40], [-12, -52], [6, -52], [18, -41], [13, -19]], hide); p.area([[4, -51], [18, -41], [13, -19], [5, -19], [10, -36]], dark); p.oval(-7, -41, 8, 6, light, -.3); p.oval(6, -40, 7, 6, light, .3); for (const y of [-31, -26]) p.limb([[-6, y], [6, y + 1]], dark, 1.4);
    crack(p, [[-15, -45], [-11, -38], [-14, -33], [-10, -26]], 1.1); crack(p, [[11, -45], [8, -39], [12, -33]], 1); crack(p, [[-1, -47], [1, -39], [-2, -33], [1, -24]], 1.3);
    for (const [x, y, k] of [[-19, -46, 9], [-14, -51, 10], [-8, -53, 7]]) p.area([[x - 2.4, y + 4], [x + 3, y + 1], [x - 2.4, y - k]], "#d9cba4");
    p.area([[-14, -22], [14, -22], [12, -10], [6, -14], [1, -8], [-5, -14], [-12, -9]], "#4c3b2c"); p.limb([[-14, -21], [14, -21]], "#8b8478", 2.6); for (const x of [-9, 0, 9]) { p.oval(x, -19, 2.6, 2.6, "#e6dec4"); p.oval(x - .9, -19.2, .7, .8, dark); p.oval(x + .9, -19.2, .7, .8, dark); }
    horn(p, 1, -61, -23, -7, -8, 4.6); horn(p, 13, -62, 17, -11, 12, 4.4);
    p.oval(7, -56, 9.6, 8.6, hide); p.oval(13, -51.6, 7.4, 5.6, light); eye(p, 5, -58, 2.6, EMBER, 0, dark); eye(p, 13, -58.4, 2.2, EMBER, 1.6, dark); p.limb([[0, -62], [8, -59.6]], dark, 2.6); p.limb([[10, -59.8], [16, -62]], dark, 2.4);
    p.oval(17, -53.4, 1.2, 1, "#120c0d"); p.oval(12.6, -53.2, 1.2, 1, "#120c0d"); p.g.beginPath(); p.g.arc(15, -50.6, 2.4, .1, 3); p.g.strokeStyle = "#e8b83a"; p.g.lineWidth = 1.2; p.g.stroke(); maw(p, 12, -47 + b, 6.4, 1.6 + b * 2.4, 7);
    for (const x of [7, 17]) p.area([[x - 1.3, -47], [x + 1.3, -47], [x + .4, -52.4]], "#efe4bc"); if (o.act != null || o.step != null) for (const i of [0, 1]) { const t = (performance.now() / 700 + i * .5) % 1; p.oval(20 + t * 9, -53 - t * 5, 1.4 + t * 3, 1.2 + t * 2.4, `rgb(90 80 78 / ${.6 * (1 - t)})`); }
    cleaver(p, a, hide);
  }
  function cleaver(p, a, hide) {
    const x = 18 + Math.sin(-a + .4) * 15, y = -36 + Math.cos(a - .4) * 15;
    p.g.save(); p.g.translate(x, y); p.g.rotate(a + 1.1); p.limb([[0, 7], [0, -10]], "#5f4026", 3.6); p.area([[-3, -9], [9, -11], [13, -24], [9, -34], [-3, -32]], "#6d6f76"); p.area([[9, -11], [13, -24], [9, -34], [6.6, -33], [10, -24], [7, -11]], "#c3cad0");
    p.area([[13, -22], [9.6, -20.6], [12.4, -18]], "#26211f"); crack(p, [[0, -13], [3, -19], [0, -24], [4, -29]], .9); p.g.restore(); p.limb([[15, -42], [(15 + x) / 2 + 4, (-42 + y) / 2 + 3], [x, y]], hide, 8.4); p.oval(x, y, 5, 4.6, hide);
  }

  // --- The winged one: a belly full of fire that its wings can only just carry

  function emberwing(o, p) {
    facing(o, p);
    const b = bite(o), beat = Math.sin(performance.now() / 150 + (o.id ?? 0)), up = 19 + beat * 2.4, skin = "#7d4b59", dark = "#52303c", fat = 1 + b * .14;
    p.g.translate(0, -up);
    for (const [k, c, web] of [[-1, dark, "#6b2c36"], [1, skin, "#93404a"]]) {
      const tip = -16 - beat * 15; p.area([[k * 5, -20], [k * 17, -30 - beat * 7], [k * 33, tip - 12], [k * 29, tip + 3], [k * 23, tip + 1], [k * 19, tip + 9], [k * 14, tip + 5], [k * 6, -9]], web); for (const [x, y] of [[33, tip - 12], [29, tip + 3], [19, tip + 9]]) p.limb([[k * 5, -19], [k * 17, -30 - beat * 7], [k * x, y]], c, 1.6);
      p.area([[k * 15.6, -30 - beat * 7], [k * 18.4, -30 - beat * 7], [k * 17.6, -36 - beat * 7]], "#d9cba4"); p.oval(k * 24, tip - 1, 1.6, 2.4, "#2b1318");
    }
    for (const x of [-4, 4]) { p.limb([[x, -4], [x + 1, 3], [x - 1, 6]], dark, 2.4); for (const d of [-2, 0, 2]) p.limb([[x - 1, 6], [x - 1 + d, 9.4]], "#d9cba4", 1); } p.limb([[-6, -5], [-14, 1], [-18, -4 + beat * 2]], dark, 2.6);
    p.oval(0, -10, 11 * fat, 11 * fat, skin); p.oval(2.6, -8.4, 8.6 * fat, 8.8 * fat, "#c65a24"); p.oval(3, -7.6, 6 * fat, 6.2 * fat, EMBER); p.oval(3.4, -7, 3.2 * fat, 3.6 * fat, GLOW); for (const y of [-14, -9.6, -5]) p.limb([[-5, y], [3, y + 1.6], [10, y]], dark, 1);
    p.oval(3, -24, 8, 7, skin); p.area([[-4, -27], [-9, -36], [1, -30]], dark); p.area([[6, -30], [13, -37], [10, -27]], skin); p.area([[8, -28], [22, -21], [9, -19]], skin); p.limb([[10, -24], [21, -21]], dark, .9);
    eye(p, 1.4, -26, 3.2, "#e0b23a", 0, dark); eye(p, 8.4, -26.4, 2.3, "#e0b23a", 1.9, dark); maw(p, 11, -19.6 + b * 1.4, 7, 1.5 + b * 3.2, 9, false); p.oval(18, -23, 1, .8, "#1d0d12"); if (b > .2) { p.oval(16, -18, 5 * b, 4.4 * b, `rgb(255 170 60 / ${b * .8})`); flame(p, 18, -16, 3 * b); }
    warts(p, [[-6, -16, 1.6], [-8, -10, 1.3], [-3, -28, 1.1]], dark, "#a5707c"); for (const i of [0, 1, 2]) { const t = (performance.now() / 900 + i / 3) % 1; p.oval(2 + i * 2, 2 + t * 15, 1.2 * (1 - t) + .3, 1.7 * (1 - t) + .3, `rgb(255 150 50 / ${1 - t})`); }
  }

  // --- The priest: the skull of a goat above a robe, and nobody knows what is in the robe

  function priest(o, p) {
    facing(o, p);
    const s = swing(o), b = bite(o), robe = "#4b4a45", dark = "#2f2e2b", light = "#77746a", bone = "#e3d9ba", w = breath(700) * 1.2, now = performance.now();
    for (let i = 0; i < 5; i++) { const t = (now / 2600 + i / 5) % 1; p.oval(-12 + i * 6 + w, -2 - t * 7, 5 * t + 2, 2.6 * t + 1, `rgb(150 144 134 / ${.34 * (1 - t)})`); }
    p.area([[-10, -44], [-15, -18], [-17 + s * 2, 0], [-9, -3], [-4 + s * 2, 1], [2, -3], [8 + s * 2, 1], [14, -2], [11, -22], [8, -45]], robe); p.area([[0, -44], [2, -3], [8 + s * 2, 1], [14, -2], [11, -22], [8, -45]], dark); p.area([[-4, -40], [3, -40], [5, -7], [0, -11], [-6, -6]], "#7c2f26"); p.limb([[-1, -34], [0, -14]], "#e0b24a", 1); p.limb([[-4, -28], [4, -28]], "#e0b24a", 1);
    for (const [x, y] of [[-7, -37], [-3.6, -35.4], [0, -35], [3.8, -36]]) { p.oval(x, y, 2, 2, bone); p.oval(x - .6, y, .5, .6, dark); p.oval(x + .7, y, .5, .6, dark); }
    p.area([[-12, -42], [-7, -60], [4, -63], [10, -55], [9, -42], [0, -37]], dark); horn(p, -4, -60, -13, -9, -14, 3.4, "#a89868"); horn(p, 7, -60, 12, -13, 14, 3.2, "#a89868"); horn(p, -1, -63, -5, -13, 4, 2, "#a89868");
    p.area([[-4, -59], [7, -60], [10, -53], [15, -43 + b], [11, -40 + b], [2, -46], [-4, -52]], bone); p.area([[-4, -52], [2, -46], [11, -40 + b], [7, -46], [0, -52]], "#b7aa84"); p.limb([[4, -43 + b * 2], [12, -37 + b * 4]], bone, 2.4); for (const i of [0, 1, 2, 3]) p.limb([[5 + i * 2, -44 + i * 1.4 + b], [4.8 + i * 2, -42 + i * 1.4 + b]], "#8f7f58", .7);
    for (const [x, y, r] of [[1.4, -54.6, 2.8], [8.6, -54.4, 2.2]]) { p.oval(x, y, r, r * .9, "#170c08"); p.oval(x + .4, y, r * .5, r * .5, "#9be86a"); p.oval(x + .4, y, r * 1.4, r * 1.4, `rgb(140 230 90 / ${.2 + breath(500) * .1})`); } p.oval(12, -45 + b, .8, 1.2, "#3a2f20");
    const lift = o.act == null ? 0 : Math.sin(Math.min(1, o.act * 1.4) * 1.57) * 12; p.limb([[-9, -40], [-15, -31], [-13, -23]], robe, 6); p.limb([[-13, -23], [-12, -19]], bone, 2); const c = breath(420) * 4; p.limb([[-12, -19], [-13 + c, -8]], "#8b8478", .8); p.oval(-13 + c, -6, 3, 3, "#a8692a"); p.oval(-13 + c, -6, 1.5, 1.4, "#9be86a");
    const x = 18, y = -30 - lift; p.limb([[x, y + 29 + lift], [x, y - 32]], "#4a3626", 2.2); p.oval(x, y - 36, 5, 5, dark); for (const k of [-1, 1]) p.area([[x + k * 3, y - 34], [x + k * 9, y - 44], [x + k * 5, y - 37]], bone); p.oval(x, y - 36, 3.4 + b * 2, 3.4 + b * 2, "#9be86a"); p.oval(x, y - 36, 8 + b * 6, 8 + b * 6, `rgb(140 230 90 / ${.18 + b * .3})`); p.limb([[7, -41], [13, -34], [x, y - 3]], dark, 6); p.limb([[x - 2, y - 3], [x + 1, y - 3]], bone, 2.6);
  }

  // --- Old Gnash: one mouth was not enough for him

  function gnash(o, p) {
    facing(o, p);
    const s = swing(o), a = o.act == null ? -.2 + s * .15 : strike(o.act), b = bite(o), jelly = breath(700), skin = "#6e3a3c", dark = "#46242a", light = "#96585a", belly = "#a8705f";
    p.area([[-20, -48], [-36, -38], [-40 - s * 2, -4], [-24, -8], [-12, -3], [6, -10]], "#262024"); p.area([[-36, -38], [-40 - s * 2, -4], [-33, -6], [-30, -30]], "#17131a"); for (const x of [-37, -27, -16]) flame(p, x, -3, 2.2, x);
    for (const [k, c] of [[-1, dark], [1, skin]]) { const x = k * 12 + s * k * 5; p.limb([[k * 10, -17], [x + k * 4, -10], [x + k * 2, -3]], c, 13); for (let i = 0; i < 3; i++) { p.oval(x - 3 + i * 5, -1.6, 3.2, 2.6, c); p.area([[x - 4 + i * 5, -1], [x - 1 + i * 5, -1.4], [x + i * 5 + 1, 1.4]], "#d9cba4"); } }
    p.g.translate(0, -hop(o) * 2); p.limb([[-20, -50], [-34 - s * 2, -40], [-31 - s * 3, -24]], dark, 10); p.oval(-31 - s * 3, -21, 7, 6.6, dark); for (const d of [-4, 0, 4]) p.limb([[-31 - s * 3 + d, -17], [-32 - s * 3 + d * 1.3, -10]], "#d9cba4", 2.2);
    p.oval(0, -46, 25, 19, skin); p.oval(1, -29, 29 + jelly * .5, 23 + jelly * .5, skin); p.oval(7, -28, 21, 19, belly); warts(p, [[-20, -40, 3], [-24, -29, 2.4], [-17, -21, 2.6], [-13, -52, 2.2], [-22, -34, 1.6]], dark, light);
    for (const [x, y, k] of [[-25, -53, 13], [-18, -61, 15], [-9, -66, 11]]) p.area([[x - 4, y + 7], [x + 5, y + 2], [x - 5, y - k]], "#d9cba4"); crack(p, [[-19, -48], [-14, -42], [-18, -35], [-12, -30]], 1.4); crack(p, [[22, -46], [18, -41], [23, -35]], 1.3);
    const open = 7 + jelly * 1.4 + b * 7; p.oval(8, -26, 19, open + 2.4, dark); maw(p, 8, -26, 17, open, 13); p.g.beginPath(); p.g.moveTo(3, -23); p.g.quadraticCurveTo(10, -12 + jelly * 3, 18 + jelly * 4, -10 + b * 7); p.g.strokeStyle = "#e0707c"; p.g.lineWidth = 5; p.g.lineCap = "round"; p.g.stroke(); flame(p, 2, -25 + open * .5, 3.2, 1); flame(p, 14, -25 + open * .5, 2.6, 4);
    p.limb([[15, -42], [27, -37 - b * 4], [31, -45 - b * 8]], light, 6.6); p.oval(32, -48 - b * 8, 5, 4.6, light); for (const d of [-3, 0, 3]) p.limb([[32 + d, -51 - b * 8], [33 + d * 1.6, -57 - b * 8]], "#d9cba4", 1.8);
    horn(p, -5, -76, -24, -15, -17, 5.6); horn(p, 16, -77, 21, -18, 18, 5.4); horn(p, 0, -80, -9, -17, -6, 3.2);
    p.oval(6, -67, 15, 13, skin); p.oval(11, -59, 14, 9, skin); p.oval(8, -53, 11, 5, light); eye(p, 1.6, -70, 5, "#e0b23a", 0, dark); eye(p, 13.6, -71, 3.6, "#e0b23a", 1.6, dark); eye(p, 7.4, -77.6, 2.4, "#9be86a", 3, dark); p.limb([[-5, -77], [5, -73.6]], dark, 3); p.limb([[10, -74.6], [19, -77.4]], dark, 2.8);
    p.oval(11, -64.4, 5.2, 4, light); p.oval(9, -63, 1.3, 1.1, "#1d0d10"); p.oval(13.4, -63.2, 1.3, 1.1, "#1d0d10"); maw(p, 11, -57 + b * 1.6, 11, 2.6 + b * 3.6, 11); p.area([[1, -55], [4.6, -55], [.6, -67]], "#efe4bc"); p.area([[18, -56], [21.6, -56.6], [23, -67]], "#efe4bc");
    p.g.save(); p.g.translate(6, -80); p.g.rotate(-.16); p.area([[-9, 3], [-11, -8], [-6, -3], [-3, -11], [0, -4], [3, -7], [5, -4], [9, -12], [9, 3]], "#d8a42c"); p.area([[3, -7], [5, -4], [9, -12], [9, 3], [3, 3]], "#a5761c"); p.oval(-4, 0, 1.7, 1.7, "#9be86a"); p.oval(4, 0, 1.7, 1.7, "#c23a3a"); p.g.restore();
    mace(p, a, skin); sparks(p, 34, 76, 9);
  }
  /** His mace is the bell of the village. */
  function mace(p, a, skin) {
    const x = 25 + Math.sin(-a + .4) * 21, y = -44 + Math.cos(a - .4) * 20;
    p.g.save(); p.g.translate(x, y); p.g.rotate(a + 1.1); p.limb([[0, 11], [0, -26]], "#3b2a1e", 5); p.area([[-6, -25], [6, -25], [9, -30], [12, -47], [16, -51], [-16, -51], [-12, -47], [-9, -30]], "#8a6a2c"); p.area([[6, -25], [9, -30], [12, -47], [16, -51], [6, -51], [6, -46]], "#5f4718"); p.limb([[-11, -44], [11, -44]], "#c39a46", 1.6); p.oval(0, -52, 16, 3.6, "#c39a46"); p.oval(0, -52.4, 12, 2.4, "#241a10");
    for (const [u, v] of [[-13, -36], [13, -38], [-15, -47]]) p.area([[u * .6, v + 3], [u * .6, v - 3], [u * 1.5, v - 1]], "#c6cacf"); p.g.restore(); p.limb([[20, -51], [(20 + x) / 2 + 6, (-51 + y) / 2 + 4], [x, y]], skin, 11); p.oval(x, y, 6.4, 6, skin);
  }

  /** A green light of the priest, and the fire of the winged one. Old Gnash lets the ground break. */
  function spit(g, ax, ay, bx, by, t, colours) {
    if (t > 1.3) return;
    const k = Math.min(1, t), from = ay - 34, to = by - 10, put = q => [ax + (bx - ax) * q, from + (to - from) * q - Math.sin(q * 3.1416) * 12];
    if (t <= 1) for (let i = 6; i >= 0; i--) { const [x, y] = put(Math.max(0, k - i * .045)), r = 6 - i * .75; g.fillStyle = colours[i > 3 ? 0 : i > 1 ? 1 : 2]; g.globalAlpha = 1 - i * .12; g.beginPath(); g.arc(x, y, Math.max(.6, r * (i ? 1 : .6)), 0, 7); g.fill(); }
    g.globalAlpha = 1; if (t > .92) { const q = (t - .92) / .38; g.globalAlpha = 1 - q; for (let i = 0; i < 9; i++) { const a = i * .7; g.fillStyle = colours[1 + i % 2]; g.beginPath(); g.arc(bx + Math.cos(a) * q * 18, to + Math.sin(a) * q * 10 - q * 6, 3 * (1 - q) + .6, 0, 7); g.fill(); } g.globalAlpha = 1; }
  }
  Object.assign(Monsters, { fire: (g, ...way) => spit(g, ...way, ["#a5321a", "#ff8a2a", "#ffe29a"]), hex: (g, ...way) => spit(g, ...way, ["#3f6a2c", "#8ee05c", "#e6ffc8"]) });
  Object.assign(Figures.MONSTERS, { IMP: imp, GOREHORN: gorehorn, EMBERWING: emberwing, ASH_PRIEST: priest, GNASH: gnash });
  Object.assign(Figures.BODIES, { IMP: { tall: 28, wide: 11 }, GOREHORN: { tall: 82, wide: 24, scale: 1.08 }, EMBERWING: { tall: 66, wide: 22, scale: 1.1 }, ASH_PRIEST: { tall: 84, wide: 18, scale: 1.1 }, GNASH: { tall: 176, wide: 56, scale: 1.75 } });
}
