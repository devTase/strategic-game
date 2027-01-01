"use strict";
/* The ornaments of the events of the week. Keepsakes.stand(g, id, { now, isSnowy, isDark }) draws one of them. The point (0, 0) is the middle of its place of 2 x 2 tiles, and the picture is right in all seasons. */
const Keepsakes = {};
{
  let g, now = 0, isSnowy = false, isDark = false;
  const oval = (x, y, rx, ry, colour) => { g.beginPath(); g.ellipse(x, y, Math.max(0, rx), Math.max(0, ry), 0, 0, 7); g.fillStyle = colour; g.fill(); };
  const area = (points, colour) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); g.fillStyle = colour; g.fill(); };
  const line = (points, colour, width) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.strokeStyle = colour; g.lineWidth = width; g.lineCap = g.lineJoin = "round"; g.stroke(); };
  const at = (x, y, turn, paint) => { g.save(); g.translate(x, y); g.rotate(turn); paint(); g.restore(); };
  const shadow = (rx, ry, y = 2) => oval(6, y, rx, ry, "rgb(24 16 8 / .26)");
  /** A point on the ground or above it, in tiles from the middle. */
  const spot = (x, y, high = 0) => [(x - y) * 32, (x + y) * 16 - high];
  /** A box on the ground: its middle, half of its sides in tiles, where it starts and how high it is. */
  function block(x, y, dx, dy, from, high, [top, left, right]) {
    const a = spot(x - dx, y - dy, from + high), b = spot(x + dx, y - dy, from + high), c = spot(x + dx, y + dy, from + high), d = spot(x - dx, y + dy, from + high), low = ([p, q]) => [p, q + high];
    area([d, c, low(c), low(d)], left); area([c, b, low(b), low(c)], right); area([a, b, c, d], top);
  }
  const STONE = ["#d9d4c4", "#b3ad9c", "#8d8778"], WOOD = ["#c08a4e", "#8f5f31", "#6f4722"];
  /** Snow lies on the top of a block. */
  const snow = (x, y, dx, dy, high) => { if (isSnowy) block(x, y, dx, dy, high, 2.4, ["#f7fbff", "#dbe7f0", "#c3d3e0"]); };
  const plinth = (size, high) => { block(0, 0, size, size, 0, high, STONE); block(0, 0, size * .84, size * .84, high, 4, ["#e6e1d2", "#beb8a6", "#989282"]); snow(0, 0, size * .84, size * .84, high + 4); };

  const DRAW = {
    TABLE() {
      shadow(58, 25, 4);
      for (const x of [-.7, .7]) block(x, -.68, .05, .07, 0, 7, WOOD); block(0, -.68, .84, .1, 7, 3, WOOD); snow(0, -.68, .84, .1, 10);
      for (const [x, y] of [[-.76, -.22], [.76, -.22], [-.76, .22], [.76, .22]]) block(x, y, .06, .06, 0, 20, WOOD);
      block(0, 0, .92, .34, 20, 4, WOOD); block(0, 0, .93, .17, 24, .6, ["#f6ecd2", "#d9c9a0", "#c8b68a"]); { const a = spot(.93, -.17, 24), b = spot(.93, .17, 24); area([a, b, [b[0], b[1] + 11], [(a[0] + b[0]) / 2, (a[1] + b[1]) / 2 + 15], [a[0], a[1] + 11]], "#d8c595"); line([[b[0], b[1] + 9], [a[0], a[1] + 9]], "#a5382a", 1.6); }
      const plate = (x, y, paint) => { const [px, py] = spot(x, y, 25); oval(px, py, 8, 4, "#a8692a"); oval(px, py - .8, 6.6, 3.2, "#d49a58"); paint(px, py - 2); };
      plate(-.62, 0, (x, y) => { oval(x, y - 2, 6.4, 4.4, "#a8642c"); oval(x - 1, y - 3.4, 4.8, 2.8, "#d99a50"); for (const k of [-2, 1]) line([[x + k - 1, y - 5], [x + k + 1, y - 2.4]], "#f4d8a0", 1); });
      { const [x, y] = spot(0, 0, 26); oval(x, y + 1, 15, 6, "#8f5f31"); for (const k of [-1, 0, 1]) { const w = Math.sin(now / 900 + k) * 1.2; line([[x, y - 20], [x + k * 9 + w, y - 34 + Math.abs(k) * 5]], k ? "#5f9a3c" : "#7cb850", 4); } oval(x, y - 9, 13.4, 12, "#c87aa2"); g.save(); g.beginPath(); g.ellipse(x, y - 9, 13.4, 12, 0, 0, 7); g.clip(); oval(x, y + 2, 16, 12, "#fbf3e4"); g.restore(); oval(x - 5, y - 13, 2.8, 4.2, "rgb(255 255 255 / .45)"); if (isSnowy) oval(x, y - 19, 9, 3.2, "#f7fbff"); }
      plate(.6, 0, (x, y) => { for (const [a, b, c] of [[-3, 0, "#c8382c"], [3, 0, "#e0a030"], [0, -3, "#8fae3c"]]) { oval(x + a, y + b, 3.1, 3, c); oval(x + a - .8, y + b - 1, .9, .8, "rgb(255 255 255 / .6)"); } });
      for (const [x, y] of [[-.3, .24], [.34, -.24], [.34, .24]]) { const [px, py] = spot(x, y, 25); area([[px - 2.6, py - 7], [px + 2.6, py - 7], [px + 2.2, py], [px - 2.2, py]], "#9a6a3a"); oval(px, py - 7, 2.7, 1.5, "#fff3d2"); line([[px + 2.6, py - 5.6], [px + 4.6, py - 4], [px + 2.5, py - 1.8]], "#7a5230", 1.1); }
      block(0, .68, .84, .1, 7, 3, WOOD); for (const x of [-.7, .7]) block(x, .76, .05, .04, 0, 7, WOOD); snow(0, .68, .84, .1, 10);
    },
    MILESTONE() {
      shadow(50, 22, 4); plinth(.62, 8); const turn = now / 3800, y = -52, r = 29;
      block(0, 0, .2, .2, 12, 8, ["#e0b050", "#b8862e", "#8a6220"]);
      const ring = (rx, ry, tilt, from, to, wide, colours) => { for (const [colour, w] of [[colours[0], wide], [colours[1], wide * .4]]) { g.beginPath(); g.ellipse(0, y, rx, ry, tilt, from, to); g.strokeStyle = colour; g.lineWidth = w; g.stroke(); } };
      const BRASS = ["#9a6e22", "#f4d27a"], flat = Math.cos(turn) * r, back = Math.sin(turn) > 0;
      ring(r + 6, 10, -.34, Math.PI, 6.283, 4.6, ["#7d5819", "#c89a40"]); ring(Math.abs(flat), r, 0, back ? Math.PI / 2 : -Math.PI / 2, back ? Math.PI * 1.5 : Math.PI / 2, 2.8, ["#7d5819", "#c89a40"]);
      const sea = g.createRadialGradient(-6, y - 7, 2, 0, y, 18); sea.addColorStop(0, "#5ea4b8"); sea.addColorStop(1, "#173a58"); oval(0, y, 17, 17, sea);
      for (let i = 0; i < 9; i++) { const a = turn * 1.6 + i * 2.4, x = Math.sin(a) * 15 * Math.cos((i % 5 - 2) * .42); if (Math.cos(a) > -.1) { const k = 1.5 + i % 3 * .7, sy = y + (i % 5 - 2) * 5.6; line([[x - k, sy], [x + k, sy]], "#ffe9a4", 1); line([[x, sy - k], [x, sy + k]], "#ffe9a4", 1); } }
      line([[0, y - r - 5], [0, y - 16]], "#b8862e", 2); line([[0, y + 16], [0, y + r + 5]], "#b8862e", 3); ring(r, r, 0, 0, 7, 3.6, BRASS);
      ring(Math.abs(flat), r, 0, back ? -Math.PI / 2 : Math.PI / 2, back ? Math.PI / 2 : Math.PI * 1.5, 2.8, BRASS); ring(r + 6, 10, -.34, 0, Math.PI, 4.6, BRASS);
      oval(0, y - r - 5, 3.4, 3.4, "#f4d27a"); const a = turn * 2.1, c = Math.cos(-.34), s = Math.sin(-.34), px = Math.cos(a) * (r + 6), py = Math.sin(a) * 10; oval(px * c - py * s, y + px * s + py * c, 4, 4, "#e0653a"); oval(px * c - py * s - 1, y + px * s + py * c - 1.2, 1.5, 1.4, "#ffd0b8");
      if (isSnowy) { oval(0, y - r - 8, 3.6, 1.8, "#f7fbff"); g.beginPath(); g.arc(0, y, r + 1, -2.3, -.85); g.strokeStyle = "#f7fbff"; g.lineWidth = 2.6; g.stroke(); }
    },
    HAMMER() {
      shadow(56, 24, 4); block(.1, .1, .8, .5, 0, 4, WOOD); snow(.1, .1, .8, .5, 4); const turn = now / 1500, lift = Math.sin(now / 1500) * 7;
      for (const y of [-.34, .34]) line([spot(-.5, y, 4), spot(-.1, y * .3, 92)], "#5e3f20", 5); line([spot(-.5, -.34, 5), spot(-.12, -.1, 90)], "#96683a", 1.6);
      line([spot(-.86, .02, 52), spot(.96, -.06, 104)], "#5e3f20", 7); line([spot(-.84, .02, 54), spot(.94, -.06, 105.6)], "#a87844", 2.2); line([spot(.3, 0, 5), spot(-.1, 0, 88)], "#6d4a28", 5); oval(...spot(-.1, 0, 78), 4, 4, "#3a2818");
      const [ex, ey] = spot(.92, -.06, 100), top = -36 - lift; line([[ex, ey], [ex, top]], "#d9c28c", 1.8); line([spot(-.5, .1, 24), spot(-.1, 0, 84), [ex, ey]], "#d9c28c", 1.3); oval(ex, ey + 2, 4.4, 4.4, "#77583a"); oval(ex, ey + 2, 1.8, 1.8, "#e0b050");
      line([[ex - 9, top + 9], [ex, top], [ex + 9, top + 9]], "#d9c28c", 1.5); area([[ex - 11, top + 9], [ex + 9, top + 9], [ex + 9, top + 23], [ex - 11, top + 23]], "#c9c4b4"); area([[ex + 9, top + 9], [ex + 14, top + 6], [ex + 14, top + 20], [ex + 9, top + 23]], "#8d8778"); area([[ex - 11, top + 9], [ex - 6, top + 6], [ex + 14, top + 6], [ex + 9, top + 9]], isSnowy ? "#f7fbff" : "#ebe6d8"); line([[ex - 4, top + 15], [ex + 3, top + 17]], "#8d8778", 1);
      const [wx, wy] = spot(-.42, .34, 30), R = 23; g.beginPath(); g.ellipse(wx, wy, R * .86, R, 0, 0, 7); g.strokeStyle = "#5e3f20"; g.lineWidth = 6; g.stroke(); g.strokeStyle = "#a87844"; g.lineWidth = 2; g.stroke();
      for (let i = 0; i < 8; i++) { const a = turn + i * .785; line([[wx, wy], [wx + Math.cos(a) * R * .86, wy + Math.sin(a) * R]], i % 2 ? "#96683a" : "#7a5230", 2.4); } for (let i = 0; i < 16; i++) { const a = turn + i * .393; oval(wx + Math.cos(a) * R * .86, wy + Math.sin(a) * R, 1.3, 1.3, "#e0b876"); } oval(wx, wy, 5, 5.4, "#3a2818"); oval(wx, wy, 2.4, 2.6, "#e0b050"); if (isSnowy) { g.beginPath(); g.ellipse(wx, wy - 2, R * .9, R, 0, -2.2, -.9); g.strokeStyle = "#f7fbff"; g.lineWidth = 2.6; g.stroke(); }
      block(.62, .4, .16, .16, 4, 9, STONE); block(.34, .46, .13, .13, 4, 7, STONE); snow(.62, .4, .16, .16, 13);
    },
    HORNS() {
      shadow(50, 22, 4); plinth(.64, 9); const S = ["#f6f4ec", "#d6d6d0", "#a9adb0"]; g.save(); g.translate(0, -13);
      for (const [x, k, c] of [[-16, 0, 2], [13, 1, 2], [-11, 0, 1], [18, 1, 1]]) line([[x, -24], [x + (k ? 2 : -3), -12], [x + (k ? 0 : 1), 2]], S[c], 4.4); for (const x of [-10, 19]) line([[x - .6, -22], [x - .8, -12]], S[0], 1.4);
      g.beginPath(); g.moveTo(-22, -32); g.bezierCurveTo(-18, -41, 6, -40, 17, -38); g.bezierCurveTo(22, -46, 22, -52, 24, -58); g.lineTo(33, -56); g.bezierCurveTo(33, -44, 30, -32, 24, -24); g.bezierCurveTo(12, -17, -10, -18, -18, -22); g.closePath(); const body = g.createLinearGradient(0, -48, 0, -18); body.addColorStop(0, S[0]); body.addColorStop(.6, S[1]); body.addColorStop(1, S[2]); g.fillStyle = body; g.fill();
      oval(-22, -32, 3.6, 4.6, S[0]); area([[23, -66], [33, -67], [44, -59], [43, -54], [34, -53], [25, -55]], S[0]); area([[34, -53], [43, -54], [44, -57], [32, -57]], S[2]); area([[24, -64], [16, -68], [22, -60]], S[1]); oval(33, -61.6, 1.3, 1.4, "#4a90b8"); oval(42.6, -57, 1.1, 1, "#77797c");
      for (const s of [0, 1]) { const c = s ? S[0] : S[2], dx = s * 4; line([[26 + dx, -66], [20 + dx, -78], [24 + dx, -90], [33 + dx, -97]], c, 3); line([[20.6 + dx, -79], [12 + dx, -87]], c, 2.4); line([[23 + dx, -89], [17 + dx, -98]], c, 2.2); line([[22 + dx, -83], [32 + dx, -86]], c, 2.2); }
      if (isSnowy) { line([[-16, -38], [-2, -40], [12, -38.6]], "#ffffff", 3); line([[25, -67.4], [32, -68]], "#ffffff", 2.4); } g.restore();
      const glow = (now / 2600) % 1, x = -24 + glow * 62; g.globalAlpha = Math.sin(glow * Math.PI) * .8; line([[x, -58], [x, -50]], "#ffffff", 1); line([[x - 4, -54], [x + 4, -54]], "#ffffff", 1); g.globalAlpha = 1; line([spot(-.3, .64, 5), spot(.3, .64, 5)], "#e0b050", 2.4);
    },
    LANTERNS() {
      shadow(58, 20, 2); const P = spot(-.72, .5), Q = spot(.5, -.72); if (isDark) { const light = g.createRadialGradient(0, -30, 6, 0, -30, 110); light.addColorStop(0, "rgb(255 190 90 / .5)"); light.addColorStop(1, "rgb(255 170 70 / 0)"); oval(0, -14, 110, 74, light); }
      for (const [x, y] of [[-.72, .5], [.5, -.72]]) { block(x, y, .13, .13, 0, 8, STONE); block(x, y, .07, .07, 8, 62, ["#b8452f", "#9c3626", "#74261b"]); block(x, y, .1, .1, 70, 4, ["#e0b050", "#b8862e", "#8a6220"]); }
      const a = [P[0], P[1] - 74], b = [Q[0], Q[1] - 74], mid = [(a[0] + b[0]) / 2, (a[1] + b[1]) / 2 - 34], arc = t => [(1 - t) ** 2 * a[0] + 2 * t * (1 - t) * mid[0] + t * t * b[0], (1 - t) ** 2 * a[1] + 2 * t * (1 - t) * mid[1] + t * t * b[1]];
      const points = Array.from({ length: 13 }, (_, i) => arc(i / 12)); line(points, "#74261b", 8); line(points.map(([x, y]) => [x, y - 1.6]), "#c8553a", 3); line(points.map(([x, y]) => [x, y + 3]), "#e0b050", 1.4); if (isSnowy) line(points.slice(3, 10).map(([x, y]) => [x, y - 4.6]), "#f7fbff", 3);
      for (let i = 0; i < 5; i++) { const t = .1 + i * .2, [x, y] = arc(t), sway = Math.sin(now / 800 + i * 1.3) * .13, colour = ["#ff9a4a", "#ffcf5a", "#ff7a5a"][i % 3], long = 9 + (i === 2 ? 7 : i % 2 * 3), k = i === 2 ? 1.4 : 1, flame = .84 + Math.sin(now / 130 + i * 2) * .08; at(x, y + 3, sway, () => { line([[0, 0], [0, long]], "#4a2414", 1.2); g.save(); if (isDark) { g.shadowColor = colour; g.shadowBlur = 30; } oval(0, long + 8 * k, 7 * k, 8 * k, colour); g.restore(); g.globalAlpha = (isDark ? .95 : .55) * flame; oval(0, long + 9 * k, 3.6 * k, 5 * k, "#fff3c0"); g.globalAlpha = 1; for (const s of [-.5, .5]) { g.beginPath(); g.ellipse(0, long + 8 * k, Math.abs(s) * 7 * k, 8 * k, 0, 0, 7); g.strokeStyle = "rgb(90 30 14 / .35)"; g.lineWidth = .9; g.stroke(); } line([[-3 * k, long], [3 * k, long]], "#4a2414", 2.4); line([[-3 * k, long + 16 * k], [3 * k, long + 16 * k]], "#4a2414", 2.2); line([[0, long + 17 * k], [0, long + 22 * k]], "#e0b050", 1.8); }); }
    },
    LANCE() {
      shadow(50, 22, 4); plinth(.6, 9); const lance = (x, turn, cloth, tip) => at(x, -14, turn, () => { line([[0, 2], [0, -86]], "#4e3319", 5); line([[-.8, 1], [-.8, -84]], "#d8a860", 2.2); for (let i = 0; i < 4; i++) line([[-2, -14 - i * 16], [2, -20 - i * 16]], cloth, 2.6); area([[-3.6, -85], [0, -101], [3.6, -85]], "#dfe6ec"); area([[0, -101], [3.6, -85], [0, -85]], "#9aa5ae"); area([[-7, -12], [7, -12], [3, -24], [-3, -24]], "#8f979f"); const w = i => Math.sin(now / 260 + i) * 2 * tip; area([[1, -82], [14 * tip, -80 + w(1)], [26 * tip, -76 + w(2)], [14 * tip, -70 + w(1)], [1, -68]], cloth); });
      lance(0, 0, "#e0b050", 1); lance(-15, -.34, "#a5382a", -1); lance(15, .34, "#3f7a5a", 1);
      const shield = (x, y, k, [one, two], sign) => at(x, y, 0, () => { g.scale(k, k); area([[-14, -16], [14, -16], [14, 2], [0, 18], [-14, 2]], "#4e3319"); area([[-12, -14], [12, -14], [12, 1.4], [0, 15], [-12, 1.4]], one); area([[0, -14], [12, -14], [12, 1.4], [0, 15]], two); sign(); if (isSnowy) line([[-12, -16], [12, -16]], "#f7fbff", 3.2); });
      shield(-22, -24, .8, ["#3f7a5a", "#2f5f45"], () => line([[-7, -6], [0, -11], [7, -6]], "#f4e6c0", 3)); shield(22, -24, .8, ["#e0b050", "#b8862e"], () => { line([[0, -11], [0, 9]], "#7a2f24", 3); line([[-8, -4], [8, -4]], "#7a2f24", 3); });
      shield(0, -28, 1.15, ["#b8402e", "#8f2f22"], () => { area(Array.from({ length: 10 }, (_, i) => { const r = i % 2 ? 3 : 7.4, a = i * Math.PI / 5 - 1.571; return [Math.cos(a) * r, -3 + Math.sin(a) * r]; }), "#ffe08a"); });
    }
  };

  /** Draws the ornament of an event at the origin of the context. */
  function stand(context, id, more = {}) { const before = g; g = context; now = more.now ?? 0; isSnowy = Boolean(more.isSnowy); isDark = Boolean(more.isDark); g.save(); DRAW[id](); g.restore(); g = before; }
  /** The height of each picture above its middle, so that a small picture shows all of it. */
  const TALL = { TABLE: 66, MILESTONE: 92, HAMMER: 124, HORNS: 116, LANTERNS: 128, LANCE: 120 };
  for (const id of Object.keys(DRAW)) Pictures.SIGNS[`keepsake${id}`] = () => { const { g } = Pictures.pen, k = Math.min(32 / (TALL[id] + 32), 32 / 126); g.save(); g.translate(16, 31 - 29 * k); g.scale(k, k); stand(g, id, { now: 900 }); g.restore(); };
  Object.assign(Keepsakes, { stand, DRAW });
}
