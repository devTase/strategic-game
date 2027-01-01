"use strict";
/* The companions that hatch from eggs, after the first six. figures.js has the first ones and the grown-up cloth. */
const Companions = {};
{
  const { pen, beast, pride, TAME, BODIES } = Figures, { limb, area, oval } = pen;
  const swing = o => o.step == null ? 0 : Math.sin(o.step * 6.283), hop = o => o.step == null ? 0 : Math.abs(Math.sin(o.step * 6.283));
  const bite = o => o.act == null ? 0 : Math.max(0, Math.sin(o.act * 3.1416));
  const wave = (speed, shift = 0) => Math.sin(performance.now() / speed + shift);
  const facing = o => pen.g.scale(Math.cos(o.heading) < 0 ? -1 : 1, 1);
  const eye = (x, y, r, iris = "#1c1410") => { oval(x, y, r, r, iris); oval(x + r * .3, y - r * .35, r * .35, r * .35, "#ffffff"); };
  const collar = (o, x, y, x2, y2) => limb([[x, y], [x2, y2]], o.colour, 1.8);
  const gold = o => o.stage > 1;

  /** A raven and an owl stand on two thin legs and flap. */
  function legs(o, x, y, colour) {
    for (const [side, shift] of [[-1, 0], [1, 3.14]]) { const s = o.step == null ? 0 : Math.sin(o.step * 6.283 + shift) * 2.4; limb([[x + side * 2, y], [x + side * 2 + s, -.6]], colour, 1.2); limb([[x + side * 2 + s - 1.6, -.4], [x + side * 2 + s + 2.2, -.4]], colour, .9); }
  }

  function raven(o) {
    facing(o); legs(o, 0, -7, "#6b6660"); pen.g.translate(0, -hop(o) * 3);
    const lift = o.act != null ? bite(o) * 9 : o.step != null ? Math.abs(wave(90)) * 6 : 0, peck = wave(900) > .9 ? 3 : 0;
    area([[-5, -11], [-17, -8], [-16, -4.6], [-4, -8]], "#1d1c22");
    oval(0, -12, 8.4, 6, "#27262d", -.25); oval(2, -10, 4.6, 3.4, "#34333b");
    oval(6, -19 + peck, 4.6, 4.4, "#27262d"); area([[9.6, -21 + peck], [17, -18 + peck], [15.6, -15.8 + peck], [9, -16.6 + peck]], gold(o) ? "#b8b2a4" : "#6b6660"); limb([[10, -18 + peck], [16, -17.4 + peck]], "#3a3835", .6);
    eye(7.6, -20.4 + peck, 1.3, "#d8d2c0"); oval(8, -20.4 + peck, .6, .6, "#100e0c");
    area([[-6, -15 - lift], [4, -15], [1, -9], [-13, -8 - lift * .6]], "#3d3c46"); for (let i = 0; i < 3; i++) limb([[-2 - i * 3, -13 - lift * .3 * i], [-8 - i * 2.6, -9 - lift * .3 * i]], "#1d1c22", .8);
    if (o.stage > 0) { collar(o, 3, -15.6, 8, -15); oval(16.4, -15, 2.2, 2.2, "#f2c84e"); }
    if (gold(o)) for (const [x, y] of [[4, -23.6], [6, -24.4], [8, -23.6]]) limb([[6, -22], [x - 2, y - 1]], "#e6e2d8", .9);
  }

  function badger(o) {
    beast(o, { long: 9, tall: 4.6, body: "#77756f", belly: "#35322f", legs: ["#2b2826", "#1e1c1b"], neck: [1.08, .2], width: 1.9, head(x, y) {
      pride(o, 8, 5.2); limb([[-9, -7], [-13.4, -6]], "#8d8a82", 3.4);
      area([[x - 2, y - 4.4], [x + 5, y - 2.6], [x + 10, y + 1.4], [x + 4, y + 3.4], [x - 2, y + 3]], "#f2eee2");
      limb([[x - 1, y - 2.8], [x + 4, y - 1], [x + 8.6, y + 1.2]], "#1f1c1a", 2.4); eye(x + 3.4, y - 1, .9, "#0d0b0a"); oval(x + 3.6, y - 1.4, .35, .35, "#fff"); oval(x + 10, y + 1.3, 1.2, 1.1, "#141211");
      oval(x - .6, y - 4.6, 1.9, 2, "#1f1c1a"); oval(x - .6, y - 4.8, .8, .9, "#f2eee2"); collar(o, x - 2.6, y + 1.6, x - .6, y + 3.6); } });
  }

  function owl(o) {
    facing(o); legs(o, 0, -6, "#c8952c"); pen.g.translate(0, -hop(o) * 3);
    const flap = o.act != null ? bite(o) * 10 : o.step != null ? Math.abs(wave(110)) * 7 : 0, body = gold(o) ? "#8a6a48" : "#9a7448", pale = "#e6d4ae", tilt = wave(1700) * 1.2;
    for (const side of [-1, 1]) area([[side * 6, -18], [side * (11 + flap * .7), -12 - flap], [side * 9, -6 - flap * .4], [side * 4, -8]], "#6d4e2e");
    oval(0, -13, 8, 9, body); oval(0, -11, 5.4, 6.4, pale); for (const [x, y] of [[-2, -12], [2, -11], [0, -8.6], [-2.6, -8], [2.8, -8]]) limb([[x - 1, y], [x, y + 1], [x + 1, y]], "#9a7448", .6);
    for (const side of [-1, 1]) area([[side * 3 + tilt, -28], [side * 8.6 + tilt, -32 - (o.stage > 1 ? 3 : 0)], [side * 8 + tilt, -23]], body);
    oval(tilt, -23, 8.6, 7, body); for (const side of [-1, 1]) { oval(tilt + side * 3.6, -23, 3.9, 4, pale); oval(tilt + side * 3.6, -23, 2.5, 2.6, "#f2a82e"); eye(tilt + side * 3.6, -23, wave(2300) > .97 ? .4 : 1.4); }
    area([[tilt - 1.4, -21.4], [tilt + 1.4, -21.4], [tilt, -17.6]], "#d89a2a");
    if (o.stage > 0) collar(o, -5.4, -17, 5.4, -17);
    if (gold(o)) { for (const side of [-1, 1]) { pen.g.strokeStyle = "#f0c850"; pen.g.lineWidth = .9; pen.g.beginPath(); pen.g.arc(tilt + side * 3.6, -23, 4, 0, 7); pen.g.stroke(); } limb([[tilt - 7.6, -23], [tilt - 9, -20]], "#f0c850", .8); }
  }

  function boar(o) {
    beast(o, { long: 9, tall: 6, body: gold(o) ? "#4c3426" : "#8a5c3c", belly: "#5e3e2a", legs: ["#4a3020", "#382418"], neck: [1, .2], width: 1.6, head(x, y) {
      pride(o, 8, 7); for (let i = 0; i < 7; i++) limb([[-7 + i * 2.3, -10.6 - Math.sin(i * .5) * 1.4], [-8.4 + i * 2.3, -14.6 - (o.stage > 1 ? 1.6 : 0)]], "#2a1a10", 1.3);
      if (!o.stage) for (const dy of [-10, -8]) limb([[-7, dy], [5, dy - .6]], "#d8b88a", 1);
      oval(x + 1.8, y, 4.6, 4, gold(o) ? "#4c3426" : "#8a5c3c"); oval(x + 6.6, y + 1.2, 2.4, 2.3, "#d8968a"); oval(x + 7.4, y + .6, .45, .6, "#5a2a22"); oval(x + 7.2, y + 2, .45, .6, "#5a2a22");
      for (const k of [0, -1.6]) limb([[x + 4 + k, y + 2.8], [x + 6.6 + k, y + 2], [x + 6 + k, y - 1.6 - o.stage * .7]], "#fff4d8", 1.2);
      eye(x + 2.6, y - 1.4, .8); area([[x - 1.6, y - 2.6], [x - 2, y - 6.8], [x + 1.6, y - 3.4]], "#4c3426"); limb([[-9.4, -10], [-12.6, -11.4], [-11.4, -13.4]], "#5e3e2a", 1.2); collar(o, x - 2.6, y + 2, x, y + 4); } });
  }

  function lynx(o) {
    const fur = gold(o) ? "#9a7a5a" : "#d09a58";
    beast(o, { long: 8.4, tall: 9.4, body: fur, belly: "#f0dcb8", legs: ["#b8844a", "#946838"], neck: [1.1, .7], width: 1.4, head(x, y) {
      pride(o, 7, 10); for (const [px, py] of [[-6, -12], [-2, -13.4], [3, -12.4], [-4, -9.6], [1, -10], [5, -10.6]]) oval(px, py, 1, .8, "#6d4a2a");
      limb([[-8, -12], [-11.4, -13.4]], fur, 3); oval(-12, -13.8, 1.8, 1.7, "#1c1410");
      area([[x - 3, y - .6], [x - 2.6, y + 5], [x + .6, y + 3], [x + 2, y + 5], [x + 3.4, y + 1.6]], "#f0dcb8");
      oval(x + 1.8, y, 4.2, 3.8, fur); oval(x + 4.6, y + 1.4, 2.2, 1.7, "#f4e6cc"); oval(x + 6.2, y + .6, .8, .7, "#8a4a3a"); eye(x + 3.4, y - 1, 1, gold(o) ? "#d8ff8a" : "#e8c020"); limb([[x + 3.4, y - 1.6], [x + 3.4, y - .4]], "#14100c", .6);
      for (const e of [-.6, 2.2]) { area([[x + e - 1.7, y - 2.6], [x + e - .4, y - 7.4], [x + e + 1.6, y - 3]], fur); limb([[x + e - .4, y - 7], [x + e - 1.4, y - 10.4]], "#1c1410", 1); }
      for (const d of [0, 1.6]) limb([[x + 4, y + 2 + d * .5], [x + 9, y + 1.2 + d]], "#fbf4e4", .45); collar(o, x - 2.4, y + 2.4, x + .4, y + 4.2); } });
  }

  /** The hearth cat: black fur with embers in it, and they glow more when she grows. */
  function soot(o) {
    beast(o, { long: 8, tall: 7.4, body: "#28232c", belly: "#3a333f", legs: ["#1f1b20", "#151216"], neck: [1.1, .8], width: 1.3, head(x, y) {
      pride(o, 7, 8); const tip = wave(700) * 2; limb([[-7.6, -10], [-12, -14], [-13 + tip, -20]], "#28232c", 2.6); oval(-13 + tip, -20.6, 1.9, 2.2, "#ff8a2a"); oval(-13 + tip, -20.8, 4 + o.stage, 4 + o.stage, "rgb(255 130 30 / .25)");
      for (const [px, py] of [[-6, -11], [-3, -9], [0, -11.6], [3, -9.4], [5, -11.4], [-4.6, -13]].slice(0, 3 + o.stage * 2)) { const glow = .6 + wave(300, px) * .4; oval(px, py, 1.9, 1.7, `rgb(255 110 20 / ${glow * .4})`); oval(px, py, .8, .7, `rgb(255 190 80 / ${glow})`); }
      oval(x + 1.4, y, 4.4, 3.9, "#28232c"); for (const e of [-1.4, 2.4]) { area([[x + e - 1.7, y - 2.4], [x + e - .2, y - 7.6], [x + e + 1.8, y - 2.8]], "#28232c"); area([[x + e - .7, y - 3], [x + e, y - 5.8], [x + e + .9, y - 3]], "#8a4a44"); }
      for (const e of [0, 3.2]) { oval(x + e + .6, y - .4, 1.3, 1.4, "#ffc030"); limb([[x + e + .7, y - 1.2], [x + e + .7, y + .4]], "#120c0a", .7); } oval(x + 3.4, y + 1.6, .7, .5, "#e07a6a"); for (const d of [0, 1.4]) limb([[x + 4, y + 1.8 + d * .4], [x + 9, y + .8 + d]], "rgb(240 232 220 / .7)", .4); collar(o, x - 2.4, y + 2.6, x + .6, y + 4); } });
  }

  function tortoise(o) {
    facing(o); const s = swing(o) * 2.4, reach = bite(o) * 4 + wave(1100) * .6, skin = "#93a05a", low = "#76824a";
    for (const [x, d, c] of [[-11, -1, low], [8, 1, low], [-7, 1, skin], [11, -1, skin]]) { limb([[x, -7], [x + d * s, -1.6]], c, 5); oval(x + d * s + 1, -1, 2.8, 1.4, c); }
    limb([[11, -9], [17 + reach, -13]], skin, 5.4); oval(19.4 + reach, -14.6, 5, 4.2, skin); eye(20.6 + reach, -15.8, 1.2); limb([[18.6 + reach, -12.6], [24 + reach, -13]], "#4c5a2a", .8); limb([[20 + reach, -18], [22.6 + reach, -17.4]], "#4c5a2a", .9);
    limb([[-13, -7], [-18, -5]], skin, 2.4);
    const top = gold(o) ? -30 : -27;
    pen.g.beginPath(); pen.g.moveTo(-16, -8); pen.g.bezierCurveTo(-16, top, 14, top, 14, -8); pen.g.closePath(); pen.g.fillStyle = "#7a5830"; pen.g.fill();
    for (const [x, y, r] of [[-1, top + 9, 4.6], [-9, -14, 3.6], [7, -14, 3.6]]) { area([[x - r, y], [x - r * .5, y - r * .8], [x + r * .5, y - r * .8], [x + r, y], [x + r * .5, y + r * .8], [x - r * .5, y + r * .8]], "#a88248"); oval(x, y, r * .4, r * .3, "#c8a266"); }
    area([[-17.4, -9], [15.4, -9], [13, -5.4], [-15, -5.4]], "#5a3e20");
    if (o.stage > 0) limb([[-16.6, -8.6], [14.8, -8.6]], o.colour, 2);
    if (gold(o)) { oval(-6, top + 6, 4, 2, "#6d8a3c"); limb([[-6, top + 5], [-6, top - 1]], "#6d4a2a", 1.4); oval(-6, top - 3, 4.4, 3.6, "#5a8a34"); limb([[-12, -8.6], [10, -8.6]], "#f0c850", .9); }
  }

  /** Ugly and funny: eyes on the top, a mouth that is too wide, and warts. */
  function wartToad(o) {
    facing(o); const jump = hop(o) * 7, gulp = bite(o), skin = gold(o) ? "#7a6a32" : "#8a8a3a", low = "#64662a";
    for (const x of [-10, 6]) { limb([[x, -7 - jump], [x - 6, -3 - jump * .3], [x + 1, -.8]], low, 4.2); oval(x + 3, -.8, 3.6, 1.3, low); }
    pen.g.translate(0, -jump);
    oval(-2, -12, 14, 10.4, skin, -.1); oval(4, -7.4, 10, 5.4, "#d8cc88");
    for (const [x, y, r] of [[-11, -16, 2], [-6, -20, 1.5], [-13, -10, 1.7], [-1, -18, 1.1], [-8, -12, 1.3], [1, -13, .9]]) { oval(x, y, r, r, "#b0a050"); oval(x - .4, y - .4, r * .45, r * .45, "#e0d478"); }
    for (const [x, y, r] of [[2, -21.6, 4.4], [11, -20.4, 3.4]]) { oval(x, y, r + .8, r + .8, skin); oval(x, y, r, r, "#f4e8a8"); eye(x + (r > 4 ? 1.4 : -.4), y + .6, r * .4); limb([[x - r, y - r * .5], [x + r, y - r * .8]], low, 1.6); }
    limb([[-1, -12.4], [8, -10 + gulp * 2], [15.4, -14.6]], "#3a2414", 1.6); area([[8, -10.6], [9.4, -10.6], [9, -8]], "#fff4d8");
    if (gulp > .2) limb([[12, -12], [15 + gulp * 12, -11]], "#d86a6a", 2.6); else limb([[13, -11.6], [15, -8], [13.6, -6.6]], "#d86a6a", 2);
    limb([[4, -15], [6.6, -15.4]], low, .8);
    if (o.stage > 0) { area([[-3, -22], [-2.4, -27], [.2, -24.4], [2.6, -27], [3.4, -22]], gold(o) ? "#f0c850" : "#b98048"); limb([[-9, -5], [6, -3]], o.colour, 2.2); }
  }

  function ram(o) {
    beast(o, { long: 8.6, tall: 8.4, body: "#e8ddc2", belly: "#d4c6a4", legs: ["#5a4636", "#443428"], neck: [1.08, .55], width: 1.5, head(x, y) {
      for (const [px, py, r] of [[-8, -12, 4], [-3, -15, 4.6], [2.6, -14.6, 4.4], [7, -12, 3.4], [-4, -10, 4]]) oval(px, py, r, r * .9, "#efe6ce");
      pride(o, 6, 9); oval(x + 2, y + .4, 3.8, 3.2, "#6a5240", .4); oval(x + 4.8, y + 1.8, 2, 1.6, "#8a705a"); eye(x + 3, y - .8, .85);
      const horn = gold(o) ? "#9aa0a6" : "#a87c46", k = [.6, .85, 1.1][o.stage];
      const curl = Array.from({ length: 14 }, (_, i) => { const a = -.5 - i * .42, r = k * (5 - i * .27); return [x - 1.4 * k + Math.cos(a) * r, y - .2 + Math.sin(a) * r]; });
      limb(curl, horn, 2.4 * k); limb(curl.slice(1, 9), "rgb(60 36 12 / .5)", .5);
      if (gold(o)) area([[x + 1, y - 2.8], [x + 5, y - 1], [x + 4.4, y + .2], [x + 1, y - 1]], "#c3cad0");
      collar(o, x - 1.6, y + 3, x + 1.6, y + 4.4); } });
  }

  /** Stones that walk, with moss on top. */
  function golem(o) {
    facing(o); const s = swing(o) * 3, lift = bite(o) * 9, now = o.stage;
    const rock = (x, y, w, tall, tone) => { area([[x - w, y], [x - w * .6, y - tall], [x + w * .5, y - tall * 1.05], [x + w, y - tall * .2], [x + w * .6, y + tall * .8], [x - w * .7, y + tall * .7]], tone); area([[x - w * .6, y - tall], [x + w * .5, y - tall * 1.05], [x, y - tall * .4]], "rgb(255 255 255 / .18)"); };
    const moss = (x, y, w) => { oval(x, y, w, w * .45, "#5f8434"); oval(x - w * .25, y - w * .2, w * .55, w * .3, "#8aae4c"); };
    rock(-6 - s, -4, 4.4, 4.4, "#6d6a60"); rock(6 + s, -4, 4.6, 4.4, "#848176");
    rock(-11 - s * .5, -14 + lift * -1, 3.6, 4.6, "#6d6a60");
    rock(0, -16, 9.6, 8.4, "#8f8c80"); limb([[-3, -20], [0, -15], [-2, -11]], "#57544c", .9); moss(-5, -23, 6);
    rock(2, -29, 6.6, 5.4, "#a09c8e"); moss(1, -34, 6.4); eye(3, -29, 1.5, "#ffc83a"); eye(7, -28.8, 1.3, "#ffc83a"); limb([[2, -25.6], [7.4, -25.8]], "#3e3b34", 1);
    rock(12 + s * .5, -13 - lift, 4.2, 5.4, "#848176"); moss(12 + s * .5, -18 - lift, 3.4);
    if (now > 0) { limb([[-9, -14], [9, -12]], o.colour, 2); for (const [x, y] of [[-4, -36], [3, -37]]) { limb([[x, y + 2], [x, y - 2]], "#5f8434", .9); oval(x, y - 3, 1.8, 1.8, gold(o) ? "#f8e070" : "#f4ecd8"); } }
    if (gold(o)) { limb([[7, -34], [9, -43]], "#6d4a2a", 2); for (const [x, y] of [[9, -45], [6, -43], [12, -42]]) oval(x, y, 3.4, 2.8, "#5a8a34"); }
  }

  /** A tail of a fox, with a white tip. */
  function brush(o, x, y, i) {
    const bx = x - 13 + i * 2.4, by = y - 2 - i * 5.4 + wave(420, i * 1.9) * 1.6;
    limb([[x, y], [x - 6, y - 1 - i * 2], [bx, by]], gold(o) ? "#d8763a" : "#c8602a", 4.6); oval(bx - .6, by - .2, 3, 2.6, "#fbf2df");
  }

  function threeTails(o) {
    const fur = gold(o) ? "#e0813c" : "#cf6a2c";
    for (let i = 0; i < (o.stage ? 3 : 2); i++) { pen.g.save(); facing(o); brush(o, -7, -10, i); pen.g.restore(); }
    beast(o, { long: 8, tall: 7.4, body: fur, belly: "#f6e8cc", legs: ["#4a2a1c", "#321c12"], neck: [1.14, .72], width: 1.1, head(x, y) {
      pride(o, 6, 8.4); oval(x + 1.4, y, 3.6, 3, fur); area([[x + 1, y], [x + 8.4, y + 1], [x + 2, y + 3.2], [x - 1, y + 2]], "#f6e8cc"); oval(x + 8, y + .9, .9, .8, "#1c1410"); eye(x + 3, y - .8, .85);
      for (const e of [-1, 2]) { area([[x + e - 1.6, y - 1.8], [x + e, y - 7.4], [x + e + 1.6, y - 2.2]], fur); area([[x + e - .7, y - 2.6], [x + e, y - 5.4], [x + e + .7, y - 2.8]], "#2a160c"); }
      collar(o, x - 2.2, y + 2, x + .2, y + 3.8); if (gold(o)) { oval(x + 1.2, y - 3.4, 1.3, 1.3, "#fff6d8"); oval(x + 1.8, y - 3.8, 1, 1, fur); } } });
  }

  /** A long body in waves on the grass, with the head held high. */
  function serpent(o) {
    facing(o); const t = o.step == null ? performance.now() / 1400 : o.step * 6.283, hide = gold(o) ? "#4a7a44" : "#6a8a3c", belly = "#e0d490", lunge = bite(o) * 6;
    const path = Array.from({ length: 13 }, (_, i) => [-27 + i * 3, -4 - Math.sin(t + i * .85) * 2.6 - (i < 3 ? 0 : 1)]);
    path.forEach(([x, y], i) => i && limb([path[i - 1], [x, y]], hide, 2 + i * .6));
    path.forEach(([x, y], i) => i > 2 && i % 2 && area([[x - 2, y - i * .28], [x - 1, y - i * .28 - 4.4], [x + 2, y - i * .28]], "#c2642a"));
    area([[-27, -4], [-33, -10], [-31, -3], [-33, 1]], "#c2642a");
    const hx = 15 + lunge, hy = -27 + lunge + wave(800) * 1.2, neck = () => { pen.g.beginPath(); pen.g.moveTo(9, -5); pen.g.bezierCurveTo(19, -10, 6, -18, hx, hy); pen.g.lineCap = "round"; };
    neck(); pen.g.strokeStyle = hide; pen.g.lineWidth = 8.6; pen.g.stroke(); neck(); pen.g.strokeStyle = belly; pen.g.lineWidth = 2.4; pen.g.stroke();
    area([[hx - 5, hy - 1], [hx - 9, hy - 8], [hx - 1, hy - 4]], "#c2642a"); oval(hx + 2, hy - 1, 6, 4.4, hide); oval(hx + 6, hy + .4, 4, 2.4, hide); eye(hx + 3, hy - 2.6, 1.5, "#f0c020"); limb([[hx + 3, hy - 3.6], [hx + 3, hy - 1.6]], "#100c08", .6);
    limb([[hx + 2, hy + 2], [hx + 9.6, hy + 1.2]], "#2a1c10", .8); if (lunge > 1 || wave(600) > .8) limb([[hx + 9.6, hy + 1], [hx + 14, hy + 1], [hx + 16, hy - .8]], "#c8404a", .9);
    if (o.stage > 0) limb([[9, -13], [15, -12]], o.colour, 2.4);
    if (gold(o)) area([[hx - 2, hy - 4.6], [hx - 3, hy - 10], [hx, hy - 7], [hx + 2, hy - 11], [hx + 4, hy - 7], [hx + 6, hy - 9], [hx + 5.4, hy - 4.6]], "#f0c850");
  }

  function unicorn(o) {
    const coat = "#f7f2e8", mane = gold(o) ? "#cfd6e2" : "#e78aa4";
    if (gold(o)) oval(0, -13, 20, 16, `rgb(255 246 214 / ${.22 + wave(700) * .08})`);
    beast(o, { long: 10, tall: 11.4, body: coat, belly: "#e2dac8", legs: ["#e8e0d0", "#c4bba8"], neck: [1.14, 1.04], width: 1.3, head(x, y) {
      pride(o, 8, 11.4); limb([[-10, -15], [-15, -12 + wave(500)], [-14.6, -4]], mane, 3.4); limb([[-10, -14], [-13, -9], [-11.4, -5]], mane, 1.8);
      limb([[x - 1, y - 3], [x - 4, y + 1], [x - 4.6, y + 6]], mane, 3.2);
      oval(x + 2, y, 3.8, 2.6, coat, .5); oval(x + 4.6, y + 1.8, 1.7, 1.4, "#d8b8b0"); eye(x + 2.6, y - .8, .85, "#4a3a6a");
      area([[x - 1, y - 2], [x - .8, y - 6], [x + 1, y - 2.4]], coat); limb([[x, y - 2.4], [x + 3, y - 3.2]], mane, 2.2);
      const long = [4, 8, 11][o.stage]; area([[x + .8, y - 3], [x + 3 + long * .55, y - 3 - long], [x + 3, y - 2.6]], "#f0c850"); for (let i = 1; i < long / 2.4; i++) limb([[x + 1.2 + i * 1.2, y - 3 - i * 2], [x + 2.8 + i * 1, y - 2.8 - i * 1.9]], "#b8862a", .55);
      collar(o, x - 4, y + 4.6, x - .6, y + 5.4); for (const hoof of [-7, 8]) oval(hoof, -.6, 1.4, 1, "#f0c850"); } });
  }

  function phoenix(o) {
    facing(o); const flap = wave(o.step == null && o.act == null ? 260 : 120), y = -22 + wave(420) * 2.4 + bite(o) * 10;
    oval(0, y, 17 + wave(150), 13, "rgb(255 170 60 / .22)");
    for (const [k, c] of [[-1, "#c8301c"], [0, "#f07820"], [1, "#ffc83a"]].slice(0, o.stage + 1)) { limb([[-5, y + 1], [-13, y + 4 + k * 4], [-20, y + 6 + k * 5 + wave(200, k) * 2]], c, 2.2); oval(-20, y + 6 + k * 5 + wave(200, k) * 2, 2.2, 1.6, "#ffe070"); }
    const wing = (k, c, tip) => { area([[2, y - 1], [-4 * k, y - 6 - flap * 9], [-14 * k, y - 8 - flap * 13], [-11 * k, y - 2 - flap * 8], [-13 * k, y - 1 - flap * 6], [-5, y + 3]], c); limb([[-4 * k, y - 6 - flap * 9], [-14 * k, y - 8 - flap * 13]], tip, 1.6); };
    wing(.7, "#b8321c", "#f07820"); oval(0, y, 7, 4.2, "#e8581c"); oval(1, y + 1.4, 5, 2.4, "#ffc83a");
    limb([[5, y - 1], [8, y - 7]], "#e8581c", 3.6); oval(9, y - 8.4, 3.4, 3, "#e8581c"); area([[11.4, y - 9.6], [16, y - 8], [11, y - 6.6]], "#ffd860"); eye(9.8, y - 9, .9);
    for (let i = 0; i < 2 + o.stage; i++) limb([[8, y - 10.6], [5 - i * 2.2, y - 14 - i + wave(230, i)]], i % 2 ? "#ffc83a" : "#f07820", 1.2);
    wing(1, "#e8501c", "#ffc83a"); if (o.stage > 0) collar(o, 4.6, y - 2, 8, y - 3);
    for (let i = 0; i < 3; i++) { const t = (performance.now() / 700 + i / 3) % 1; oval(-8 - i * 5, y + 8 + t * 9, 1.3 * (1 - t), 1.6 * (1 - t), "#ffb03a"); }
  }

  /** Ugly and funny: a round belly on small feet, one tooth, and three hairs. */
  function grumbler(o) {
    facing(o); const s = swing(o) * 3, burp = bite(o), skin = gold(o) ? "#a87a5a" : "#b4906a", low = "#8a6a4a";
    for (const [x, d] of [[-8, 1], [8, -1]]) { limb([[x, -8], [x + d * s, -2]], low, 6); oval(x + d * s + 2, -1.4, 4.6, 2, low); }
    limb([[-13, -22], [-18 - s * .5, -13], [-15, -8]], low, 4);
    oval(0, -19 - hop(o), 15, 14, skin); oval(3, -14 - hop(o), 10, 8 + burp * 1.6, "#d8bc92"); oval(5, -11 - hop(o), 1, 1.4, "#7a5636");
    for (const [x, y] of [[-10, -26], [-7, -12], [-12, -18]]) oval(x, y, 1.5, 1.3, "#7a5636");
    for (const x of [-3, 0, 3]) limb([[x, -32], [x * 1.9 + wave(500, x), -38]], "#3a2616", .8);
    oval(1, -28, 2.6, 2.8, "#f4ecd2"); eye(1.4, -27.6, 1.2); oval(10, -28.6, 4, 4.2, "#f4ecd2"); eye(10.6, -28, 1.5); limb([[-2, -31.6], [4, -30]], low, 1.6); limb([[7, -33.4], [14, -34]], low, 1.6);
    oval(8, -22, 3.4, 2.8, "#c4745a");
    oval(7, -17.6, 6.4, 1.2 + burp * 4.6, "#3a0f14"); area([[9.4, -18.4 - burp * 4], [12, -18.4 - burp * 4], [10.8, -15]], "#efe4bc"); if (burp < .3) limb([[1, -18], [3, -19.4]], "#3a0f14", .9);
    if (burp > .2) for (let i = 0; i < 3; i++) oval(16 + i * 5 * burp, -18 - i * 3, 2 + i, 1.6 + i, "rgb(160 200 80 / .6)");
    limb([[13, -22], [18 + s * .5, -14 - burp * 5], [15, -9 - burp * 5]], skin, 4.4);
    if (o.stage > 0) { limb([[-13.6, -12], [0, -8], [13, -11]], o.colour, 2.6); oval(0, -8, 2.2, 2.2, gold(o) ? "#f0c850" : "#c6cacf"); }
    if (gold(o)) area([[-8, -31], [-9, -37], [-6, -34], [-4, -39], [-2, -34], [1, -36], [-1, -31]], "#f0c850");
  }

  /** The great burp: green rings and bubbles fly to the enemy. */
  function burp(g, ax, ay, bx, by, t) {
    if (t > 1) return;
    for (let i = 0; i < 3; i++) { const k = t - i * .16; if (k < 0) continue; g.strokeStyle = `rgb(150 200 70 / ${.85 * (1 - k)})`; g.lineWidth = 2.6; g.beginPath(); g.ellipse(ax + (bx - ax) * k, ay - 18 + (by - ay) * k, 4 + k * 12, 3 + k * 9, 0, 0, 7); g.stroke(); }
    for (let i = 0; i < 5; i++) { const k = Math.min(1, t * (1 + i * .12)); g.fillStyle = `rgb(176 216 90 / ${.8 * (1 - t)})`; g.beginPath(); g.arc(ax + (bx - ax) * k + Math.sin(i * 2 + t * 9) * 5, ay - 18 + (by - ay) * k - i * 2, 2.2, 0, 7); g.fill(); }
  }

  Object.assign(TAME, { TAME_RAVEN: raven, TAME_BADGER: badger, TAME_OWL: owl, TAME_BOAR: boar, TAME_LYNX: lynx, TORTOISE: tortoise, WART_TOAD: wartToad, TAME_RAM: ram, MOSS_GOLEM: golem, THREE_TAILS: threeTails, LAND_SERPENT: serpent, TAME_UNICORN: unicorn, PHOENIX: phoenix, GRUMBLER: grumbler, HEARTH_CAT: soot });
  Object.assign(BODIES, {
    TAME_RAVEN: { tall: 26, wide: 14 }, TAME_BADGER: { tall: 16, wide: 16 }, TAME_OWL: { tall: 34, wide: 12 }, TAME_BOAR: { tall: 19, wide: 15 }, TAME_LYNX: { tall: 28, wide: 15 }, TORTOISE: { tall: 31, wide: 22 }, WART_TOAD: { tall: 28, wide: 18 },
    TAME_RAM: { tall: 25, wide: 16 }, MOSS_GOLEM: { tall: 40, wide: 17 }, THREE_TAILS: { tall: 28, wide: 19 }, LAND_SERPENT: { tall: 36, wide: 31 }, TAME_UNICORN: { tall: 40, wide: 18 }, PHOENIX: { tall: 40, wide: 21 }, GRUMBLER: { tall: 39, wide: 19 }, HEARTH_CAT: { tall: 26, wide: 15 },
  });
  Object.assign(Companions, { burp });
}
