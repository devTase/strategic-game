"use strict";
/* The tools for all pictures of the unknown sea, and the ship. Brush.on(g) selects the canvas for the next strokes. */
const Brush = {};
{
  let g;
  const clamp = t => Math.max(0, Math.min(1, t)), ease = t => t * t * (3 - 2 * t), mix = (a, b, t) => a + (b - a) * t;
  const on = canvas => { const kept = g; g = canvas; return kept; };
  /** Real pixels for each pixel of the page. */
  const sharpness = () => Math.min(2, devicePixelRatio || 1);
  /** Gives the canvas so many real pixels. A new size makes it empty, so it changes only if it must. */
  function fit(canvas, wide, tall) { if (canvas.width !== wide || canvas.height !== tall) { canvas.width = wide; canvas.height = tall; } }
  const path = points => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); };
  const poly = (points, colour) => { path(points); g.closePath(); g.fillStyle = colour; g.fill(); };
  const line = (points, colour, width) => { path(points); g.strokeStyle = colour; g.lineWidth = width; g.lineCap = g.lineJoin = "round"; g.stroke(); };
  const oval = (x, y, rx, ry, colour, turn = 0) => { g.beginPath(); g.ellipse(x, y, Math.max(0, rx), Math.max(0, ry), turn, 0, 7); g.fillStyle = colour; g.fill(); };
  const ring = (x, y, rx, ry, colour, width, from = 0, to = 7) => { g.beginPath(); g.ellipse(x, y, Math.max(0, rx), Math.max(0, ry), 0, from, to); g.strokeStyle = colour; g.lineWidth = width; g.lineCap = "round"; g.stroke(); };
  /** A closed shape without corners through these points. */
  function curve(points) {
    const n = points.length, at = i => points[(i + n) % n];
    g.beginPath(); g.moveTo(...at(0));
    for (let i = 0; i < n; i++) { const [a, b, c, d] = [at(i - 1), at(i), at(i + 1), at(i + 2)]; g.bezierCurveTo(b[0] + (c[0] - a[0]) / 6, b[1] + (c[1] - a[1]) / 6, c[0] - (d[0] - b[0]) / 6, c[1] - (d[1] - b[1]) / 6, c[0], c[1]); }
    g.closePath();
  }
  const blob = (points, colour) => { curve(points); g.fillStyle = colour; g.fill(); };
  /** An open soft line through these points. */
  function trace(points, colour, width) {
    g.beginPath(); g.moveTo(...points[0]);
    for (let i = 1; i < points.length; i++) { const [a, b] = [points[i - 1], points[i]]; if (i === points.length - 1) g.quadraticCurveTo(...a, ...b); else g.quadraticCurveTo(...a, (a[0] + b[0]) / 2, (a[1] + b[1]) / 2); }
    g.strokeStyle = colour; g.lineWidth = width; g.lineCap = g.lineJoin = "round"; g.stroke();
  }
  /** Paints only in a shape. */
  function inside(points, paint) { g.save(); curve(points); g.clip(); paint(); g.restore(); }
  /** Paints with its own centre, size and angle. */
  function at(x, y, k, paint, turn = 0) { g.save(); g.translate(x, y); if (turn) g.rotate(turn); g.scale(k, Math.abs(k)); paint(); g.restore(); }
  const shade = (x0, y0, x1, y1, ...colours) => { const all = g.createLinearGradient(x0, y0, x1, y1); colours.forEach((c, i) => all.addColorStop(i / (colours.length - 1), c)); return all; };
  const down = (y0, y1, ...colours) => shade(0, y0, 0, y1, ...colours);
  /** The same colour without any of it, so the edge of a light does not get dark. */
  const clear = colour => colour[0] === "#" ? `${colour.slice(0, 7)}00` : colour.replace(/\/ [\d.]+\)/, "/ 0)");
  const glow = (x, y, r, colour, much = 1) => { const all = g.createRadialGradient(x, y, 0, x, y, r); all.addColorStop(0, colour); all.addColorStop(1, clear(colour)); g.save(); g.globalAlpha *= clamp(much); g.fillStyle = all; g.fillRect(x - r, y - r, 2 * r, 2 * r); g.restore(); };
  /** An arm that is thick at its start and thin at its end. */
  function arm(points, from, to, colour) {
    const last = points.length - 1, side = k => points.map(([x, y], i) => { const [ax, ay] = points[Math.max(0, i - 1)], [bx, by] = points[Math.min(last, i + 1)], long = Math.hypot(bx - ax, by - ay) || 1, r = mix(from, to, i / last) * k; return [x - (by - ay) / long * r, y + (bx - ax) / long * r]; });
    poly([...side(1), ...side(-1).reverse()], colour); oval(...points[last], to, to, colour);
  }
  const bend = (a, b, c, d, n = 18) => Array.from({ length: n + 1 }, (_, i) => { const t = i / n, s = 1 - t; return [0, 1].map(k => s ** 3 * a[k] + 3 * s * s * t * b[k] + 3 * s * t * t * c[k] + t ** 3 * d[k]); });
  /** An eye with a lid: open is 0 to 1, and look moves the pupil. */
  function eye(x, y, r, iris, open = 1, look = 0) {
    oval(x, y, r * 1.2, r * Math.max(.16, open), "#f8f2dc"); if (open > .3) { oval(x + look * r * .4, y, r * .68, r * .74 * open, iris); oval(x + look * r * .4, y, r * .34, r * .44 * open, "#120d0a"); oval(x + look * r * .4 - r * .22, y - r * .26 * open, r * .17, r * .17, "#fff"); }
    ring(x, y, r * 1.2, r * Math.max(.16, open), "rgb(20 12 8 / .55)", Math.max(.6, r * .14));
  }

  // --- The ship. It looks to the right, the water is at 0, and it is about 150 points long and 150 tall.

  const HULL = [[-74, -34], [-70, -50], [-46, -48], [-42, -30], [34, -28], [44, -36], [70, -40], [84, -48], [70, -16], [56, 4], [-60, 6], [-70, -8]];
  function sail(x, top, low, wide, wind, colour, dark, hasCrown) {
    const puff = 9 + wind * 9;
    g.beginPath(); g.moveTo(x - wide, top); g.lineTo(x + wide, top); g.quadraticCurveTo(x + wide + puff * 1.2, (top + low) / 2, x + wide * .92 + puff * .4, low); g.quadraticCurveTo(x + puff * .7, low - 5, x - wide * .92 + puff * .2, low); g.quadraticCurveTo(x - wide + puff * .9, (top + low) / 2, x - wide, top); g.closePath();
    g.fillStyle = shade(x - wide, 0, x + wide + puff, 0, dark, colour, colour, "#fff8e4"); g.fill(); g.strokeStyle = "rgb(60 40 20 / .5)"; g.lineWidth = 1; g.stroke();
    for (const t of [.33, .66]) line([[x - wide * .9 + puff * .5, mix(top, low, t)], [x + wide * .9 + puff * .9, mix(top, low, t)]], "rgb(80 60 30 / .18)", 1);
    line([[x - wide - 4, top], [x + wide + 4, top]], "#4a3018", 3);
    if (!hasCrown) return;
    const y = mix(top, low, .5), m = x + puff * .7; poly([[m - 11, y + 7], [m - 12, y - 7], [m - 5, y], [m, y - 10], [m + 5, y], [m + 12, y - 7], [m + 11, y + 7]], "#d8b25c");
  }
  /** pose: wind 0 to 1, fire 0 to 1 after a broadside, guard true while the crew holds fast, hurt 0 to 1 for the holes. */
  function ship(now, { wind = .7, fire = 0, guard = false, hurt = 0, lamp = false } = {}) {
    const wave = Math.sin(now / 300) * 2;
    for (const [x, top, foot] of [[-44, -112, -46], [4, -142, -30], [48, -108, -34]]) line([[x, foot], [x, top]], "#4a3018", 4.6);
    line([[70, -38], [112, -62]], "#4a3018", 4); for (const [a, b] of [[[48, -106], [108, -60]], [[4, -140], [48, -106]], [[4, -140], [-44, -110]], [[-44, -110], [-72, -50]]]) line([a, b], "rgb(40 28 16 / .6)", 1);
    sail(-44, -106, -66, 17, wind, "#ead9b2", "#b79d6c"); sail(4, -136, -106, 17, wind, "#f0e2be", "#c2a976"); sail(4, -102, -52, 25, wind, "#f0e2be", "#c2a976", true); sail(48, -102, -58, 18, wind, "#ead9b2", "#b79d6c");
    poly([[74, -42], [106, -60], [60, -80]], "#e2d0a6");
    g.beginPath(); g.moveTo(4, -142); g.quadraticCurveTo(18, -148 + wave, 34, -141 - wave); g.lineTo(34, -131 - wave); g.quadraticCurveTo(18, -138 + wave, 4, -132); g.fillStyle = "#3f7fd8"; g.fill();
    curve(HULL); g.fillStyle = down(-50, 6, "#9a6a3c", "#70472a", "#3f2817"); g.fill(); g.strokeStyle = "#2a190d"; g.lineWidth = 2; g.stroke();
    inside(HULL, () => { for (let y = -42; y < 6; y += 7) line([[-76, y + 3], [88, y]], "rgb(20 10 4 / .28)", 1.2); g.fillStyle = "#3f6fb8"; g.fillRect(-76, -31, 170, 5); line([[-76, -31.5], [90, -31.5]], "#d8b25c", 1.4); line([[-76, -25], [90, -25]], "#d8b25c", 1.4); });
    for (let x = -66; x <= -50; x += 8) { poly([[x - 2.6, -45], [x + 2.6, -45], [x + 2.6, -38], [x - 2.6, -38]], "#ffd98a"); }
    for (let i = 0; i < 6; i++) { const x = -50 + i * 18; poly([[x - 4.4, -20], [x + 4.4, -20], [x + 4.4, -11], [x - 4.4, -11]], "#1a100a"); line([[x, -15.5], [x + 2 + fire * 4, -15]], "#2f3338", 4.4); oval(x + 3 + fire * 4, -15, 2.6, 2.6, "#0d0f12"); }
    for (let i = 0; i < Math.round(hurt * 5); i++) { const x = [-26, 30, -60, 58, 6][i], y = [-4, -6, -16, -22, -34][i]; poly([[x - 6, y - 3], [x - 1, y - 7], [x + 6, y - 3], [x + 3, y + 4], [x - 4, y + 5]], "#140b06"); line([[x - 7, y - 6], [x + 4, y + 6]], "#a5794a", 1.6); }
    if (lamp) glow(-72, -56, 26, "rgb(255 200 90 / .8)", .6 + .2 * wave / 2); oval(-72, -56, 3.4, 4.4, "#ffe08a"); line([[-72, -50], [-72, -44]], "#4a3018", 2);
    if (guard) for (let i = 0; i < 7; i++) at(-58 + i * 19, -37, .62, () => { blob([[-11, -14], [0, -17], [11, -14], [9, 8], [0, 17], [-9, 8]], "#3f6fb8"); poly([[0, -15], [9, -12], [8, 6], [0, 14]], "#2f5490"); oval(0, -1, 4, 4, "#d8b25c"); });
  }

  Object.assign(Brush, { on, sharpness, fit, clamp, ease, mix, poly, line, oval, ring, curve, blob, trace, inside, at, shade, down, glow, arm, bend, eye, ship });
  Object.defineProperty(Brush, "g", { get: () => g });
}
