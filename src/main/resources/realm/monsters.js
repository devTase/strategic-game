"use strict";
/* Large and ugly monsters. figures.js draws all others. */
const Monsters = {};
{
  const swing = o => o.step == null ? 0 : Math.sin(o.step * 6.283);
  const hop = o => o.step == null ? 0 : Math.abs(Math.cos(o.step * 6.283));
  const bite = o => o.act == null ? 0 : Math.max(0, Math.sin(o.act * 3.1416));
  const strike = phase => phase < .6 ? -2.3 * (phase / .6) : -2.3 + 3 * Math.min(1, (phase - .6) / .18);
  const breath = (speed = 700, shift = 0) => Math.sin(performance.now() / speed + shift);
  const facing = (o, p) => p.g.scale(Math.cos(o.heading) < 0 ? -1 : 1, 1);

  /** An eye that looks around, with red lines in it. */
  function eye(p, x, y, r, iris, shift = 0, lid = null) {
    const look = breath(1300, shift) * r * .25;
    p.oval(x, y, r, r, "#f4ecd2");
    for (const a of [2.4, 3.3, 4.1]) p.limb([[x + Math.cos(a) * r * .95, y + Math.sin(a) * r * .95], [x + Math.cos(a) * r * .5, y + Math.sin(a) * r * .5]], "#c8584a", r * .1);
    p.oval(x + r * .25 + look, y, r * .56, r * .56, iris); p.oval(x + r * .3 + look, y, r * .27, r * .34, "#17100c"); p.oval(x + r * .1 + look, y - r * .25, r * .13, r * .13, "#ffffff");
    if (!lid) return;
    const isShut = breath(900, shift * 3) > .985;
    p.g.save(); p.g.beginPath(); p.g.rect(x - r * 1.2, y - r * 1.2, r * 2.4, isShut ? r * 2.4 : r * .75); p.g.clip(); p.oval(x, y, r * 1.12, r * 1.12, lid); p.g.restore();
  }

  /** A mouth full of teeth that do not fit. */
  function maw(p, x, y, w, open, count, drool = true) {
    p.oval(x, y, w, open, "#3a0f14"); p.oval(x + w * .1, y + open * .45, w * .6, open * .45, "#b8454e");
    for (let i = 0; i < count; i++) {
      const a = (i + .5) / count * 2 - 1, edge = open * Math.sqrt(1 - a * a), tall = (i % 3 === 0 ? .95 : i % 3 === 1 ? .5 : .7) * Math.min(open, w * .5), d = w / count * .75;
      p.area([[x + a * w - d, y - edge], [x + a * w + d, y - edge], [x + a * w + (i % 2 ? .6 : -.6), y - edge + tall]], i % 4 === 2 ? "#cdb46a" : "#efe4bc");
      if (i % 2) p.area([[x + a * w - d, y + edge], [x + a * w + d, y + edge], [x + a * w, y + edge - tall * .8]], "#e2d49c");
    }
    if (drool) for (const [k, shift] of [[-.45, 0], [.5, 2]]) { const long = (breath(500, shift) + 1.4) * open * .5; p.limb([[x + w * k, y + open * .8], [x + w * k, y + open * .8 + long]], "rgb(196 226 150 / .8)", w * .09); p.oval(x + w * k, y + open * .8 + long, w * .08, w * .1, "rgb(206 236 160 / .85)"); }
  }

  const warts = (p, places, colour, light) => { for (const [x, y, r] of places) { p.oval(x, y, r, r * .8, colour); p.oval(x - r * .25, y - r * .3, r * .45, r * .3, light); } };

  // --- Toads

  function toad(o, p) {
    facing(o, p);
    const isKing = o.kind === "GULPMAW", s = swing(o), up = hop(o) * 5, b = bite(o), puff = 1 + breath(620) * .04;
    const skin = isKing ? "#6b5a3c" : "#6f7d34", dark = isKing ? "#46391f" : "#4a5620", belly = isKing ? "#c9ad74" : "#c3bf78", wart = isKing ? "#8d9a3c" : "#8f8f3a", spot = isKing ? "#c6cf6a" : "#c9c670";
    p.g.translate(0, -up);
    p.oval(-13, -7, 8.6, 6.8, dark); p.limb([[-15, -3], [-19 - s * 2, -.6 + up * .5], [-11 - s * 2, -.4 + up * .5]], dark, 3.4);
    p.oval(0, -12.6, 17.6, 11.6 * puff, skin); p.oval(5, -8.4, 13, 7.4 * puff, belly);
    for (let i = 0; i < 3; i++) p.limb([[-2 + i, -5.6 + i * 1.7], [14 - i, -5.6 + i * 1.7]], "rgb(90 70 30 / .35)", .7);
    p.limb([[9, -7], [13, -3], [11 + s * 2, -.4 + up * .4], [17 + s * 2, -.2 + up * .4]], skin, 3.4); p.limb([[-9, -6], [-6, -2], [-10 - s * 2, -.2 + up * .4]], skin, 4);
    warts(p, [[-12, -17, 2.4], [-7, -21.4, 1.9], [-3, -17, 1.5], [-14, -11, 1.8], [-8, -13, 1.3], [1, -22.4, 1.4]], wart, spot);
    maw(p, 9, -13.6 + b, 10.4, 3 + b * 4.6, 9);
    if (b > .1) { p.g.beginPath(); p.g.moveTo(11, -12); p.g.quadraticCurveTo(18, -20, 15 + b * 19, -12); p.g.strokeStyle = "#e0707c"; p.g.lineWidth = 3; p.g.stroke(); p.oval(15 + b * 19, -12, 3, 2.6, "#ee8a94"); }
    p.oval(3, -23, 5.2, 4.8, skin); eye(p, 3.6, -23.6, 4.1, "#d8932c", 0, dark); p.oval(12, -20.6, 3.8, 3.6, skin); eye(p, 12.6, -21, 2.8, "#d8932c", 1.4, dark);
    if (isKing) { for (const [x, y, k] of [[-10, -23, 1], [-6, -25, 1.35], [-14.4, -19, .8]]) { p.limb([[x, y + 3], [x - .6, y - 2 * k]], "#e6dcc0", 1.6 * k); p.g.beginPath(); p.g.ellipse(x - .6, y - 2 * k, 3.4 * k, 2.8 * k, 0, 3.1416, 6.2832); p.g.fillStyle = "#b8402f"; p.g.fill(); p.oval(x - 1.6, y - 3.4 * k, .7 * k, .5 * k, "#f4e6cc"); } p.limb([[15, -11], [19, -7], [17, -4]], "#e8e0c8", 1.4); }
  }

  // --- Ogres and the cyclops

  const BRUTES = {
    OGRE: { skin: "#a08a5a", dark: "#7c6940", belly: "#bba878", cloth: "#5a3a26" },
    OGRE_KING: { skin: "#8d9462", dark: "#686f42", belly: "#b0b484", cloth: "#7a2b22", isKing: true },
    CYCLOPS: { skin: "#b08474", dark: "#8a6052", belly: "#caa08e", cloth: "#6b5236", isOneEyed: true }
  };

  function brute(o, p) {
    facing(o, p);
    const look = BRUTES[o.kind], s = swing(o), a = o.act == null ? -.25 + s * .2 : strike(o.act), b = bite(o), jelly = breath(600) * .7;
    p.limb([[-6, -17], [-8 - s * 4, -8], [-7 - s * 6, -1.8]], look.dark, 8.4); p.limb([[6, -17], [8 + s * 4, -8], [8 + s * 6, -1.8]], look.skin, 8.4);
    for (const [x, d] of [[-5 - s * 6, look.dark], [11 + s * 6, look.skin]]) for (let i = 0; i < 3; i++) { p.oval(x - 1 + i * 2.2, -1.2, 1.5, 1.4, d); p.oval(x - .4 + i * 2.2, -1, .7, .6, "#3e3420"); }
    p.g.translate(0, -hop(o) * 2);
    if (look.isKing) p.area([[-12, -46], [6, -48], [-8, -8], [-20 - s * 2, -5], [-18, -26]], "#7a2b22");
    p.limb([[-11, -41], [-18 - s * 2, -29], [-15 - s * 4, -17]], look.dark, 7.4); p.oval(-15 - s * 4, -15, 4.8, 4.4, look.dark);
    p.oval(0, -38, 14, 11.6, look.skin); p.oval(1, -25, 16, 13.4 + jelly * .4, look.skin); p.oval(4.4, -23.6 + jelly * .4, 12.4, 11, look.belly); p.oval(7, -21, 1.3, 1.6, "#5a4630");
    p.limb([[-9, -38], [-3, -34.4], [2, -36]], look.dark, 1.2); p.limb([[12, -30], [9, -27]], "#7a3a30", 1.1); for (const t of [0, .5, 1]) p.limb([[12.6 - 3 * t, -28.4 + 3 * t - 2], [10.4 - 3 * t, -30 + 3 * t]], "#7a3a30", .7);
    for (const [x, y] of [[-8, -43], [-4, -41], [-10, -39], [-6, -45]]) p.limb([[x, y], [x - 1.2, y - 2.4]], "#3a2a1a", .8);
    p.area([[-15, -17], [16, -17], [14, -8], [9, -11], [5, -6], [0, -10], [-5, -6], [-10, -10], [-14, -7]], look.cloth); p.limb([[-15, -17], [16, -17]], "#2e1d12", 2.4); p.oval(4, -16.6, 3, 3, "#e8e0c8"); p.oval(3, -17, .8, .9, "#2e1d12"); p.oval(5.4, -17, .8, .9, "#2e1d12");
    warts(p, [[-11, -31, 1.7], [-6, -28, 1.2], [-12, -24, 1.3]], look.dark, look.belly);
    p.g.save(); p.g.translate(7, -53); p.g.scale(1.5, 1.5); if (look.isOneEyed) oneEyed(p, look, b); else ogreHead(p, look, b); p.g.restore();
    club(p, a, look);
  }

  function ogreHead(p, look, b) {
    p.area([[-6, -2], [-14, -6], [-7, 3]], look.dark); p.limb([[-10, -2], [-10.4, .6]], "#d8b04a", 1);
    p.oval(0, 0, 8, 7.4, look.skin); p.oval(3, 5, 7.6, 5, look.skin); maw(p, 4, 5 + b, 6, 1.5 + b * 2.4, 7);
    p.area([[-1.6, 6.6], [.8, 6.6], [-1.2, -.6]], "#f4ecd0"); p.area([[7.4, 6.4], [9.8, 6], [10, 1.4]], "#f4ecd0");
    eye(p, 1.6, -2.4, 2.5, "#b8452a", 0, look.dark); eye(p, 7, -2.6, 1.6, "#b8452a", 2, look.dark); p.limb([[-2, -6], [4, -4.4], [9.6, -5.6]], "#3a2a1a", 1.8);
    p.oval(6, 1.2, 3.4, 2.7, look.belly); p.oval(5, 2.2, .8, .7, "#3a1a14"); p.oval(7.6, 2.2, .8, .7, "#3a1a14"); warts(p, [[8.6, -.4, 1.1], [-3, 2, 1.2]], "#9a5a44", "#c88a6a");
    if (look.isKing) { p.limb([[-6, -6.4], [8, -6.8]], "#c9bd98", 2.4); for (const [x, t] of [[-5, 5], [-1.6, 7.6], [2, 5.6], [5.4, 8], [8.4, 4.6]]) p.area([[x - 1.4, -7], [x + 1.4, -7], [x + .4, -7 - t]], "#efe6c8"); } else for (const x of [-4, -1, 2]) p.limb([[x, -6.6], [x - 1.6, -11]], "#3a2a1a", 1.1);
  }

  function oneEyed(p, look, b) {
    p.area([[-6, 0], [-12, -3], [-7, 4]], look.dark); p.oval(1, 0, 9, 9, look.skin); p.oval(3, 6, 8, 5.4, look.skin);
    p.area([[-1.6, -8], [4, -8.6], [-1, -19]], "#d9cda4"); p.limb([[-.8, -10.6], [2.6, -11.2]], "#a89868", .9); p.limb([[-1, -13.4], [1.2, -13.8]], "#a89868", .8);
    maw(p, 4, 7 + b, 6.8, 1.9 + b * 2.6, 8); eye(p, 4, -1.6, 5, "#5f9a3c", 0, look.dark); p.limb([[-2.6, -7], [4, -8], [10.6, -6]], "#3a2018", 2.2);
    p.oval(5.4, 4, 2.4, 1.5, look.belly); warts(p, [[-4, 3, 1.5], [-5, -3, 1.1], [10, 3.4, 1]], "#8a4a3c", "#d89a84");
  }

  function club(p, a, look) {
    const x = 14 + Math.sin(-a + .4) * 15, y = -35 + Math.cos(a - .4) * 14;
    p.g.save(); p.g.translate(x, y); p.g.rotate(a + 1.05); p.limb([[0, 5], [0, -9]], "#5f4026", 4); p.area([[-3, -8], [3, -8], [6.4, -26], [2, -30], [-4, -29.4], [-6, -24]], "#7d5835"); p.area([[1, -8], [3, -8], [6.4, -26], [2, -30]], "#5f4026");
    if (look.isKing) { p.oval(0, -24, 7.4, 7, "#e6dec4"); p.oval(-2.6, -24, 1.7, 2, "#2e1d12"); p.oval(3, -24, 1.7, 2, "#2e1d12"); } else for (const [k, t] of [[-1, -14], [1, -18], [-1, -23], [1, -26]]) p.limb([[k * 4, t], [k * 8.4, t - 1.6]], "#c6cacf", 1.8);
    p.g.restore(); p.limb([[12, -36], [(12 + x) / 2 + 3, (-36 + y) / 2 + 2], [x, y]], look.skin, 8); p.oval(x, y, 4.6, 4.2, look.skin);
  }

  // --- The one with a hundred eyes

  function gazer(o, p) {
    facing(o, p);
    const float = breath(640) * 2, b = bite(o), hide = "#7a4a58", dark = "#54303c", light = "#a4707c";
    p.g.translate(0, -12 + float);
    for (let i = 0; i < 6; i++) { const x = -13 + i * 5.2, w = breath(420, i) * 4; p.g.beginPath(); p.g.moveTo(x, -16); p.g.bezierCurveTo(x - 4, -6, x + 5 + w, -4, x + w * 1.4, 7 + i % 2 * 3); p.g.strokeStyle = i % 2 ? dark : hide; p.g.lineWidth = 4 - i % 2; p.g.lineCap = "round"; p.g.stroke(); }
    for (let i = 0; i < 7; i++) {
      const a = -2.75 + i * .39, w = breath(560, i * 1.9) * 2.4, tx = Math.cos(a) * (27 + i % 2 * 5) + w, ty = -32 + Math.sin(a) * (26 + i % 2 * 6);
      p.g.beginPath(); p.g.moveTo(Math.cos(a) * 14, -32 + Math.sin(a) * 14); p.g.quadraticCurveTo(Math.cos(a) * 20 - w * 2, -34 + Math.sin(a) * 26, tx, ty); p.g.strokeStyle = i % 2 ? hide : dark; p.g.lineWidth = 3; p.g.stroke();
      p.oval(tx, ty, 4.2, 4.2, hide); eye(p, tx + .4, ty, 3.1, ["#c8452a", "#d8a02c", "#6f9a3c"][i % 3], i, dark);
    }
    p.oval(0, -30, 20, 18.6, hide); p.oval(-5, -26, 14, 13, dark); p.oval(3, -30, 16.6, 16, hide); warts(p, [[-14, -36, 2.4], [-16, -28, 1.8], [-10, -42, 2], [-12, -21, 1.8], [-4, -45, 1.6]], dark, light);
    eye(p, 7, -36, 8.4, b > .3 ? "#ff6a2a" : "#c8452a", 0, dark); eye(p, -6, -34, 3, "#d8a02c", 3, dark); eye(p, -9, -26.6, 2, "#6f9a3c", 5, dark); eye(p, 17, -27.4, 2.2, "#d8a02c", 4, dark);
    maw(p, 5, -20 + b, 11, 3.6 + b * 3.4, 10); if (b > .2) p.oval(7, -36, 11 * b, 11 * b, `rgb(255 150 60 / ${b * .35})`);
  }

  // --- The mud titan

  function sludge(o, p) {
    facing(o, p);
    const s = swing(o), b = bite(o), now = performance.now(), mud = "#5f5a2e", dark = "#403c1c", wet = "#8a8444", w = breath(800) * 1.4;
    p.area([[-34, 0], [-31 + s, -6], [-22, -9], [20, -9], [30 - s, -6], [35, 0], [20, 3], [-20, 3]], dark);
    const lift = o.act == null ? 0 : o.act < .6 ? o.act / .6 : Math.max(0, 1 - (o.act - .6) / .15);
    const arm = (x, k, colour) => { const hy = -14 - lift * 38 + s * k * 3, hx = x + k * (12 - lift * 5); p.g.beginPath(); p.g.moveTo(x * .9, -31); p.g.quadraticCurveTo(x + k * 12, -38 - lift * 8, hx, hy); p.g.strokeStyle = colour; p.g.lineWidth = 9; p.g.lineCap = "round"; p.g.stroke(); p.oval(hx, hy, 7, 6.4, colour); for (const d of [-4, 0, 4]) p.limb([[hx + d, hy + 3], [hx + d * 1.3, hy + 9 + breath(500, d) * 1.4]], colour, 2.8); };
    arm(-20, -1, dark);
    p.area([[-30, 0], [-27, -16], [-22 + w, -34], [-15, -50 + w], [-6, -62], [4, -66 + w], [13, -60], [19, -46 + w], [24 + w, -30], [28, -14], [31, 0], [14, 2.6], [-14, 2.6]], mud);
    p.area([[4, -66 + w], [13, -60], [19, -46 + w], [24 + w, -30], [28, -14], [31, 0], [19, 1.6], [16, -20], [11, -42]], "#4f4a24"); p.oval(-11, -44, 5, 10, "rgb(150 144 80 / .5)", .3);
    for (const [x, y, long, k] of [[-19, -30, 14, 0], [-9, -16, 12, 2], [2, -20, 10, 4], [15, -14, 11, 1], [21, -26, 12, 3]]) { const drop = (now / 2600 + k * .21) % 1; p.limb([[x, y], [x, y + long * drop]], wet, 3); p.oval(x, y + long * drop, 2, 2.6, wet); }
    p.g.save(); p.g.translate(-15, -20); p.g.rotate(.5); p.g.beginPath(); p.g.arc(0, 0, 7, 0, 7); p.g.strokeStyle = "#7d5835"; p.g.lineWidth = 2; p.g.stroke(); for (let i = 0; i < 3; i++) p.limb([[Math.cos(i * 1.05) * 7, Math.sin(i * 1.05) * 7], [-Math.cos(i * 1.05) * 7, -Math.sin(i * 1.05) * 7]], "#7d5835", 1.3); p.g.restore();
    p.limb([[14, -52], [23, -62]], "#e6dec4", 2.2); p.oval(23.4, -63.4, 1.9, 1.8, "#e6dec4"); p.oval(24.8, -61.6, 1.8, 1.7, "#e6dec4"); p.oval(19, -9, 4, 3.8, "#e6dec4"); p.oval(17.8, -9.4, 1.1, 1.2, "#2e1d12"); p.oval(20.8, -9.4, 1.1, 1.2, "#2e1d12");
    eye(p, 1, -53, 5.4, "#d8932c", 0, dark); eye(p, 11.4, -51, 3.4, "#c8452a", 1.7, dark); eye(p, -7.6, -47, 2.4, "#d8932c", 3, dark); eye(p, 6, -61, 2, "#c8452a", 4, dark);
    maw(p, 5, -36 + b * 2, 13, 5 + b * 5, 11); maw(p, -7, -12, 5.4, 2.2 + (breath(900) + 1) * .8, 6, false);
    for (let i = 0; i < 5; i++) { const t = (now / 1700 + i * .23) % 1, x = -22 + i * 11; p.oval(x, -4 - t * 5, 2.6 * t + .4, 2.4 * t + .4, `rgb(168 162 90 / ${1 - t})`); }
    arm(21, 1, mud);
  }

  /** The look of the one with a hundred eyes burns. */
  function ray(g, ax, ay, bx, by, t) {
    if (t > 1) return;
    const from = ay - 62, to = by - 10, power = 1 - t;
    for (const [w, colour] of [[11, "255 110 40"], [5, "255 190 90"], [1.8, "255 250 220"]]) { g.strokeStyle = `rgb(${colour} / ${power * .8})`; g.lineWidth = w * (.5 + power); g.lineCap = "round"; g.beginPath(); g.moveTo(ax, from); g.lineTo(bx, to); g.stroke(); }
    for (let i = 0; i < 8; i++) { const a = i * .785 + t; g.fillStyle = `rgb(255 170 70 / ${power})`; g.beginPath(); g.ellipse(bx + Math.cos(a) * t * 30, to + Math.sin(a) * t * 15, 2.4, 2, 0, 0, 7); g.fill(); }
  }

  Object.assign(Figures.MONSTERS, { TOAD: toad, GULPMAW: toad, OGRE: brute, OGRE_KING: brute, CYCLOPS: brute, GAZER: gazer, SLUDGE: sludge });
  Object.assign(Figures.BODIES, {
    TOAD: { tall: 29, wide: 20 }, OGRE: { tall: 72, wide: 21 }, CYCLOPS: { tall: 100, wide: 26, scale: 1.25 },
    GULPMAW: { tall: 64, wide: 42, scale: 2.1 }, OGRE_KING: { tall: 116, wide: 34, scale: 1.6 }, GAZER: { tall: 106, wide: 42, scale: 1.4 }, SLUDGE: { tall: 150, wide: 78, scale: 2.2 }
  });
  Object.assign(Monsters, { ray, eye, maw, warts });
}
