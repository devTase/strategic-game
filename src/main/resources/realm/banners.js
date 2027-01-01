"use strict";
/* The banners of the clans: two colours, one sign, and more gold with each level. One of them flies over the town of the player. */
const Banners = {};
{
  /** Crimson, ivory, charcoal, silver, wine and bronze. No town has one of them. */
  const COLOURS = [["#a5282c", "#d8584e", "#6d1519"], ["#e9ddbf", "#fff7e0", "#b3a27c"], ["#33343c", "#565863", "#1a1b21"], ["#a9b4bd", "#dbe4ea", "#6d7982"], ["#5a1f38", "#87405c", "#351020"], ["#a8713a", "#d8a263", "#6e451d"]];
  const NAMES = ["Crimson", "Ivory", "Charcoal", "Silver", "Wine", "Bronze"], GOLD = "#e2b550", LIGHT = "#ffe9a0", DARK = "#7d5718";
  let g;
  const poly = (points, colour) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); g.fillStyle = colour; g.fill(); };
  const line = (points, colour, width) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.strokeStyle = colour; g.lineWidth = width; g.lineCap = g.lineJoin = "round"; g.stroke(); };
  const oval = (x, y, rx, ry, colour) => { g.beginPath(); g.ellipse(x, y, rx, ry, 0, 0, 7); g.fillStyle = colour; g.fill(); };

  // --- The signs. The middle is 0, and they are 44 wide.

  const EMBLEMS = {
    OAK(c, d) { line([[0, 22], [0, 2]], c, 6); line([[0, 8], [-9, 0]], c, 3.4); line([[0, 6], [10, -2]], c, 3.4); for (const [x, y, r] of [[-12, -4, 8], [12, -5, 8], [-7, -14, 8], [7, -15, 8], [0, -8, 9]]) oval(x, y, r, r, c); for (const [x, y] of [[-11, -9], [1, -13], [10, -8]]) line([[x - 3, y + 2], [x, y - 1], [x + 3, y + 2]], d, 1.8); line([[-8, 22], [8, 22]], c, 3); },
    SUN(c, d) { for (let i = 0; i < 12; i++) { const a = i * .5236, r = i % 2 ? 17 : 23; poly([[Math.cos(a - .17) * 11, Math.sin(a - .17) * 11], [Math.cos(a) * r, Math.sin(a) * r], [Math.cos(a + .17) * 11, Math.sin(a + .17) * 11]], c); } oval(0, 0, 11, 11, c); oval(-3.6, -2, 1.6, 2, d); oval(3.6, -2, 1.6, 2, d); g.beginPath(); g.arc(0, 1, 5, .4, 2.74); g.strokeStyle = d; g.lineWidth = 1.8; g.stroke(); },
    TOWER(c, d) { poly([[-12, 22], [-10, -8], [-15, -8], [-15, -21], [-9, -21], [-9, -15], [-3, -15], [-3, -21], [3, -21], [3, -15], [9, -15], [9, -21], [15, -21], [15, -8], [10, -8], [12, 22]], c); g.beginPath(); g.arc(0, 11, 5, 3.14, 0); g.lineTo(5, 22); g.lineTo(-5, 22); g.closePath(); g.fillStyle = d; g.fill(); poly([[-2, -4], [2, -4], [2, 3], [-2, 3]], d); },
    KEY(c, d) { oval(0, -12, 10, 10, c); oval(0, -12, 4.6, 4.6, d); poly([[-3, -4], [3, -4], [3, 22], [-3, 22]], c); poly([[3, 12], [12, 12], [12, 17], [8, 17], [8, 20], [3, 20]], c); poly([[3, 4], [9, 4], [9, 8], [3, 8]], c); for (const a of [2.4, 3.14, 0, .74]) oval(Math.cos(a) * 10, -12 - Math.sin(a) * 10, 3, 3, c); },
    BOAR(c, d) { poly([[-20, 2], [-13, -9], [2, -13], [15, -10], [20, -1], [19, 9], [13, 9], [13, 18], [8, 18], [7, 10], [-3, 11], [-4, 18], [-9, 18], [-9, 9], [-16, 9], [-22, 6]], c); for (let i = 0; i < 6; i++) poly([[-9 + i * 4.4, -10], [-6 + i * 4.4, -18 + i], [-4 + i * 4.4, -11]], c); poly([[-19, 6], [-23, -1], [-16, 4]], d); oval(-12, -3, 1.7, 1.7, d); line([[20, -2], [24, -6], [22, -10]], c, 2); },
    STAR(c, d) { const all = []; for (let i = 0; i < 16; i++) { const a = i * .3927 - 1.571, r = i % 2 ? 8 : i % 4 ? 15 : 23; all.push([Math.cos(a) * r, Math.sin(a) * r]); } poly(all, c); for (let i = 0; i < 4; i++) { const a = i * 1.571 - 1.571; poly([[0, 0], [Math.cos(a) * 23, Math.sin(a) * 23], [Math.cos(a + .39) * 8, Math.sin(a + .39) * 8]], d); } },
    ANVIL(c, d) { poly([[-22, -8], [-8, -11], [18, -11], [18, -3], [8, 1], [6, 8], [14, 14], [14, 19], [-12, 19], [-12, 14], [-4, 8], [-6, 0], [-15, -2]], c); line([[-10, -14], [8, -23]], d, 3.4); line([[-10, -14], [8, -23]], c, 2.2); poly([[3, -27], [10, -27], [15, -18], [8, -16]], c); for (const [x, y] of [[-15, -16], [-19, -13], [-13, -21]]) oval(x, y, 1.4, 1.4, c); },
    SHIP(c, d) { poly([[-22, 8], [-15, 9], [15, 9], [23, 3], [17, 19], [-14, 19]], c); line([[1, 9], [1, -22]], c, 2.6); poly([[-1, -19], [-1, 4], [-17, 4]], c); poly([[4, -16], [17, 3], [4, 3]], c); poly([[1, -23], [10, -20], [1, -17]], c); line([[-13, 13], [15, 13]], d, 1.6); }
  };

  /** The second colour. The cloth is 60 wide and 92 tall, and its middle is 0. */
  const WEAVES = {
    PLAIN: () => {},
    HALVES: c => poly([[0, -46], [30, -46], [30, 60], [0, 60]], c),
    STRIPES: c => { for (const x of [-23, 15]) poly([[x, -46], [x + 8, -46], [x + 8, 60], [x, 60]], c); },
    CROSS: c => { poly([[-7, -46], [7, -46], [7, 60], [-7, 60]], c); poly([[-30, -13], [30, -13], [30, 1], [-30, 1]], c); },
    CHEVRON: c => poly([[-30, 24], [0, -2], [30, 24], [30, 42], [0, 16], [-30, 42]], c),
    QUARTERS: c => { poly([[0, -46], [30, -46], [30, -6], [0, -6]], c); poly([[-30, -6], [0, -6], [0, 60], [-30, 60]], c); }
  };

  /** The cloth hangs from a bar at (0, 0). It is 60 wide and 100 tall before the scale. */
  function draw(canvas, [weave, emblem, cloth, ink], level, now = 0) {
    g = canvas;
    const [base, light, dark] = COLOURS[cloth], [mark, , shade] = COLOURS[ink], swing = now ? Math.sin(now / 700) * 1.6 : 0;
    const edge = [[-30, 0], [30, 0], [30 + swing, 80], [15 + swing, 90], [swing, 100], [-15 + swing, 90], [-30 + swing, 80]];
    const all = g.createLinearGradient(-30, 0, 30, 0); for (const [at, colour] of [[0, dark], [.25, base], [.45, light], [.62, base], [1, dark]]) all.addColorStop(at, colour);
    g.save(); poly(edge.map(([x, y]) => [x + 3, y + 4]), "rgb(0 0 0 / .35)"); poly(edge, all);
    g.beginPath(); edge.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); g.clip(); g.translate(swing / 2, 46);
    g.globalAlpha = .82; WEAVES[weave](mark); g.globalAlpha = 1;
    // The sign has a round field, so it is clear on each cloth.
    if (weave !== "PLAIN") { oval(0, -6, 27, 27, shade); oval(0, -6, 25, 25, base); }
    g.save(); g.translate(0, -6); if (weave !== "PLAIN") g.scale(.86, .86); EMBLEMS[emblem](mark, dark); g.restore();
    for (const x of [-18, 6]) { g.fillStyle = "rgb(0 0 0 / .1)"; g.fillRect(x, -60, 7, 130); } g.fillStyle = "rgb(255 255 255 / .09)"; g.fillRect(-8, -60, 8, 130);
    g.restore();
    if (level >= 2) line([[-28, 3], [-28 + swing, 78.5], [swing, 97], [28 + swing, 78.5], [28, 3]], DARK, level >= 6 ? 6 : 3.6), line([[-28, 3], [-28 + swing, 78.5], [swing, 97], [28 + swing, 78.5], [28, 3]], GOLD, level >= 6 ? 4 : 2);
    if (level >= 4) for (let i = 0; i <= 6; i++) { const t = i / 6, x = -30 + 60 * t + swing, y = 80 + 20 * (1 - Math.abs(t * 2 - 1)); line([[x, y], [x + swing * .4, y + 9]], i % 2 ? GOLD : LIGHT, 3); oval(x + swing * .4, y + 10, 2.2, 2.2, GOLD); }
    if (level >= 7) for (const [x, y] of [[-20, 72], [20, 72]]) { oval(x + swing, y, 4.4, 4.4, DARK); oval(x + swing, y, 3.2, 3.2, LIGHT); }
    line([[-36, 0], [36, 0]], "#3d2815", 7); line([[-36, -1], [36, -1]], level >= 3 ? GOLD : "#8a623a", 4); for (const k of [-1, 1]) { oval(k * 38, -.5, 5, 5, DARK); oval(k * 38, -1, 3.8, 3.8, level >= 3 ? LIGHT : "#a97c4c"); }
    if (level >= 5) { poly([[-15, -4], [-19, -19], [-8, -12], [0, -24], [8, -12], [19, -19], [15, -4]], DARK); poly([[-13, -5], [-16, -16], [-7, -10], [0, -21], [7, -10], [16, -16], [13, -5]], GOLD); if (level >= 8) for (const [x, y] of [[-16, -17], [0, -22], [16, -17]]) oval(x, y, 3, 3, level >= 10 ? "#e8503c" : LIGHT); }
    if (level >= 9) for (const k of [-1, 1]) { line([[k * 34, 2], [k * 40, 20], [k * 35, 40]], GOLD, 2.4); oval(k * 35, 43, 4, 5.4, LIGHT); }
  }

  /** For {@code Pictures.paint}: weave, sign, two colours and the level, with a - between them. */
  function fill(canvas, name) {
    const [weave, emblem, cloth, ink, level] = name.split("-"), c = canvas.getContext("2d");
    canvas.width = 176; canvas.height = 264; c.scale(2, 2); c.translate(44, 24); c.scale(.94, .94);
    draw(c, [weave, emblem, Number(cloth), Number(ink)], Number(level));
  }
  const nameOf = (banner, level) => `banner:${banner.join("-")}-${level}`;

  /** The pole beside the town center of the player. */
  function fly(c, toPlane, isNear, now) {
    const own = Realm.state.clan?.clan, home = own && Realm.towns.find(t => t.owner === 0); if (!home || home.built < 1) return;
    const size = Realm.rules.structures.TOWN_CENTER.size, [x, y] = toPlane(home.x + size + .1, home.y + .4); if (!isNear(x, y, 130)) return;
    c.save(); c.translate(x, y); g = c; oval(0, 0, 7, 3, "rgb(0 0 0 / .35)"); line([[0, 0], [0, -78]], "#3d2815", 3.6); line([[-.6, 0], [-.6, -78]], "#a07445", 1.6); c.translate(0, -78); c.scale(.42, .42); draw(c, own.banner, own.level, now); c.restore();
  }

  Object.assign(Banners, { draw, fill, nameOf, fly, COLOURS, NAMES });
}
