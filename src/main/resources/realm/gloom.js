"use strict";
/* The black tower and its dead village: the ground, the ruins, the tower, and the light of who sits on its throne. */
const Gloom = {};
{
  /** Pixels of a picture for each pixel of the plane. The tower is large, so it has fewer than a house. */
  const FINE = 2, STONE = [62, 58, 64], ASH = [96, 88, 82], BRICK = [122, 112, 100], BURNT = [58, 44, 34], SNOW = "rgb(236 241 248 / .92)";
  const TOP = 452, DEMONS = "#7fe04a";
  let g, seed = 1;
  const random = () => { seed = Math.imul(seed ^ seed >>> 15, 0x2c1b3c6d) + 0x6d2b79f5 | 0; return ((seed ^ seed >>> 13) >>> 0) / 4294967296; };
  const css = (c, light = 0, alpha = 1) => `rgb(${c.map(v => Math.max(0, Math.min(255, Math.round(v + light)))).join(" ")} / ${alpha})`;
  const shape = (points, style) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); g.fillStyle = style; g.fill(); };
  const line = (points, style, width = 1) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.strokeStyle = style; g.lineWidth = width; g.lineCap = g.lineJoin = "round"; g.stroke(); };
  const oval = (x, y, rx, ry, style) => { g.beginPath(); g.ellipse(x, y, rx, ry, 0, 0, 7); g.fillStyle = style; g.fill(); };
  const mix = (a, b, t) => [a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t], inside = ([a, b, c, d], s, t) => mix(mix(a, b, s), mix(d, c, s), t);

  function paper(x, y, width, height, fine, paint) {
    const canvas = document.createElement("canvas"); canvas.width = Math.ceil(width * fine); canvas.height = Math.ceil(height * fine);
    g = canvas.getContext("2d"); g.scale(fine, fine); g.translate(-x, -y);
    return { canvas, x, y, width, height, extra: { height: -y, ...paint() } };
  }
  const made = new Map(), once = (key, make) => { if (!made.has(key)) made.set(key, make()); return made.get(key); };

  /** Rough stones in a wall with four corners: top left, top right, bottom right, bottom left. */
  function stones(q, colour, rows, cols, shade, rough = 15) {
    shape(q, css(colour, shade - 26));
    for (let r = 0; r < rows; r++) for (let c = -1; c < cols; c++) {
      const s0 = Math.max(0, (c + r % 2 * .5) / cols), s1 = Math.min(1, (c + 1 + r % 2 * .5) / cols); if (s1 - s0 < .02) continue;
      shape([[s0 + .01, r / rows + .012], [s1 - .01, r / rows + .012], [s1 - .01, (r + .93) / rows], [s0 + .01, (r + .93) / rows]].map(([s, t]) => inside(q, s, t)), css(colour, shade + (random() - .5) * 2 * rough - r / rows * 10));
    }
  }

  // --- The tower

  const MIDDLE = 96, turn = (a, r, z) => [Math.cos(a) * r, MIDDLE + Math.sin(a) * r / 2 - z];
  /** A round part of the tower with 14 sides. The light comes from the left. */
  function drum(r0, r1, z0, z1, { x = 0, y = 0, colour = STONE, sides = 14 } = {}) {
    const put = (a, r, z) => { const [px, py] = turn(a, r, z); return [px + x, py + y]; };
    for (let i = 0; i < sides; i++) {
      const a = i / sides * 6.2832, b = (i + 1) / sides * 6.2832, mid = (a + b) / 2; if (Math.sin(mid) < -.12) continue;
      stones([put(b, r1, z1), put(a, r1, z1), put(a, r0, z0), put(b, r0, z0)], colour, Math.max(2, Math.round((z1 - z0) / 11)), Math.max(1, Math.round(r0 / 34)), -Math.cos(mid) * 24 - 8);
    }
  }
  function lid(r, z, isWhite, x = 0, y = 0) { const [, py] = turn(0, 0, z); oval(x, py + y, r, r / 2, isWhite ? "#dfe6ef" : css(STONE, 10)); if (!isWhite) oval(x, py + y, r * .86, r * .43, css(STONE, -18)); }
  /** Iron thorns around the edge of a floor. */
  function thorns(r, z, tall, count, isWhite) {
    for (let i = 0; i < count; i++) {
      const a = i / count * 6.2832 + .1; if (Math.sin(a) < -.05) continue;
      const [x, y] = turn(a, r, z), [tx, ty] = turn(a, r + tall * .55, z + tall); shape([[x - 6, y], [tx, ty], [x + 6, y + 3]], css(STONE, -Math.cos(a) * 20 - 16)); line([[x - 5, y], [tx, ty]], "rgb(190 180 190 / .35)", 1); if (isWhite) line([[x - 4, y - 4], [x + 5, y - 1]], SNOW, 3);
    }
  }
  function light(x, y, w, tall, hot = "#ffb23a") {
    g.save(); g.shadowColor = "#ff7a1e"; g.shadowBlur = 16; g.beginPath(); g.moveTo(x - w, y); g.lineTo(x - w, y - tall * .5); g.quadraticCurveTo(x - w * .8, y - tall * .8, x, y - tall); g.quadraticCurveTo(x + w * .8, y - tall * .8, x + w, y - tall * .5); g.lineTo(x + w, y); g.closePath(); g.fillStyle = hot; g.fill(); g.restore();
    g.strokeStyle = "#1a1519"; g.lineWidth = 2.6; g.stroke(); line([[x, y], [x, y - tall]], "#2a1d1a", 1.6); line([[x - w, y - tall * .42], [x + w, y - tall * .42]], "#2a1d1a", 1.4);
  }
  function lava(points, wide) { g.save(); g.shadowColor = "#ff5a14"; g.shadowBlur = 14; line(points, "#e2561c", wide); g.restore(); line(points, "#ffc45a", wide * .4); }
  function claw(a, isWhite) {
    const from = turn(a, 50, 372), mid = turn(a, 104, 420), to = turn(a, 34, TOP + 22), side = -Math.cos(a) * 22;
    for (let i = 0; i < 44; i++) { const t = i / 44, u = 1 - t; oval(u * u * from[0] + 2 * u * t * mid[0] + t * t * to[0], u * u * from[1] + 2 * u * t * mid[1] + t * t * to[1], 11 * (1 - t * .9), 11 * (1 - t * .9), css(STONE, side - 8 + (i % 7 > 4 ? -14 : 0))); }
    if (isWhite) oval(from[0] * 1.35, from[1] - 26, 9, 4, SNOW);
  }
  /** The door is a mouth, and the two windows above it are eyes. */
  function face() {
    const [x, y] = turn(2.36, 121, 22);
    shape([[x - 40, y + 14], [x - 36, y - 48], [x - 14, y - 74], [x + 14, y - 66], [x + 34, y - 34], [x + 36, y + 32]], css(STONE, 14)); line([[x - 40, y + 14], [x - 36, y - 48], [x - 14, y - 74], [x + 14, y - 66], [x + 34, y - 34], [x + 36, y + 32]], css(STONE, -30), 2);
    g.save(); g.shadowColor = "#ff6a1e"; g.shadowBlur = 26; shape([[x - 26, y + 14], [x - 25, y - 26], [x - 9, y - 46], [x + 8, y - 40], [x + 22, y - 14], [x + 23, y + 28]], "#a5341a"); g.restore(); shape([[x - 19, y + 16], [x - 18, y - 18], [x - 6, y - 33], [x + 6, y - 28], [x + 15, y - 8], [x + 16, y + 26]], "#e8772a"); shape([[x - 11, y + 18], [x - 10, y - 8], [x, y - 18], [x + 8, y - 4], [x + 9, y + 22]], "#ffc65e");
    for (let i = 0; i < 6; i++) { const t = i / 5, px = x - 24 + t * 45, py = y - 29 - Math.sin(t * 3.14) * 16 + t * 14, k = i % 2 ? 11 : 17; shape([[px - 4, py - 3], [px + 4.4, py], [px + .6, py + k]], "#d8cba6"); if (i && i < 5) shape([[px - 4, py + 48 + t * 5], [px + 4, py + 50 + t * 5], [px, py + 50 - k * .5]], "#c3b48a"); }
    for (const [ex, ey, w] of [[-20, -96, 13], [21, -84, 12]]) { g.save(); g.shadowColor = "#ff7a1e"; g.shadowBlur = 20; shape([[x + ex - w, y + ey - 10], [x + ex + w, y + ey + 3], [x + ex + w * .3, y + ey + 14], [x + ex - w * .7, y + ey + 6]], "#ffb23a"); g.restore(); oval(x + ex, y + ey + 2, 2.8, 6.4, "#3a120a"); line([[x + ex - w - 4, y + ey - 14], [x + ex + w + 3, y + ey + 1]], css(STONE, 26), 5); }
    for (let i = 0; i < 5; i++) shape([[x - 30 - i * 5, y + 17 + i * 6], [x + 28 - i * 3, y + 31 + i * 7], [x + 24 - i * 4, y + 37 + i * 7], [x - 35 - i * 5, y + 23 + i * 6]], css(STONE, 26 - i * 5));
  }
  function turret(a, r, tall, isWhite) {
    const [x, py] = turn(a, r, 0), y = py - MIDDLE; drum(33, 25, 0, tall, { x, y, sides: 10 }); drum(32, 32, tall, tall + 9, { x, y, sides: 10 }); const base = py - tall - 9, tip = [x + Math.cos(a) * 14, base - 82];
    for (let i = 0; i < 10; i++) { const p = i / 10 * 6.2832, q = (i + 1) / 10 * 6.2832, mid = (p + q) / 2; if (Math.sin(mid) < -.35) continue; shape([[x + Math.cos(p) * 37, base + Math.sin(p) * 18], tip, [x + Math.cos(q) * 37, base + Math.sin(q) * 18]], isWhite ? css([222, 230, 240], -Math.cos(mid) * 16 - 8) : css([74, 40, 40], -Math.cos(mid) * 22)); }
    line([tip, [tip[0], tip[1] - 22]], "#8b8078", 1.8); light(x - 3, py - tall * .55, 5, 19); light(x + 10, py - tall * .85, 4, 14);
  }
  function tower(isWhite) {
    seed = 77; const fire = [];
    oval(18, MIDDLE + 14, 206, 92, "rgb(10 6 8 / .45)"); for (const a of [4.2, 5.3]) turret(a, 128, 132, isWhite);
    drum(168, 152, 0, 22); lid(152, 22, isWhite); drum(126, 98, 22, 178);
    for (const [a, z0, z1] of [[.55, 40, 120], [1.15, 30, 88], [1.6, 60, 160]]) { const pts = Array.from({ length: 6 }, (_, i) => { const z = z0 + (z1 - z0) * i / 5; return turn(a + (i % 2 ? .07 : -.05), 127 - z * .18, z); }); lava(pts, 3.4); }
    turret(3.3, 148, 104, isWhite); face(); for (const [a, z] of [[.95, 124], [.4, 88], [1.75, 48]]) light(...turn(a, 125 - z * .18, z), 7, 28);
    turret(.12, 136, 104, isWhite); turret(1.27, 142, 76, isWhite);
    drum(100, 112, 178, 192); lid(112, 192, isWhite); thorns(108, 192, 34, 18, isWhite); drum(84, 66, 192, 312);
    for (const [a, z] of [[2.5, 222], [1.9, 252], [1.2, 218], [.6, 258], [2.7, 276]]) light(...turn(a, 88 - z * .068, z), 6.4, 26); lava([turn(1.55, 78, 200), turn(1.5, 76, 226), turn(1.62, 73, 250), turn(1.55, 70, 290)], 3);
    drum(66, 80, 312, 325); lid(80, 325, isWhite); thorns(77, 325, 28, 14, isWhite); for (const a of [3.9, 4.7, 5.5]) claw(a, isWhite); drum(54, 46, 325, 378); for (const a of [1, 2.2]) light(...turn(a, 51, 340), 6, 24); drum(46, 56, 378, 388); lid(56, 388, isWhite); for (const a of [.15, 1.1, 2.05, 3]) claw(a, isWhite);
    for (const a of [2.02, 2.72]) { const [x, y] = turn(a, 166, 20); drum(9, 7, 0, 22, { x, y: y - MIDDLE + 20, sides: 8 }); oval(x, y - 3, 9, 4.4, "#1a1417"); fire.push([x, y - 3], [x - 4, y - 1], [x + 4, y - 2]); }
    return { fire, flags: [], isTower: true };
  }

  // --- The dead village: five kinds of ruins on two tiles

  const at = (u, v, z = 0) => [(u - v) * 32, (u + v) * 16 - z];
  /** A wall with a broken top along u (left side) or v (right side). */
  function broken(isLeft, line0, from, to, tall, shade, colour, isWhite) {
    const n = 7, tops = Array.from({ length: n + 1 }, (_, i) => tall * (.45 + random() * .55) * (i === 0 || i === n ? 1 : .9)), put = (s, z) => isLeft ? at(from + (to - from) * s, line0, z) : at(line0, to + (from - to) * s, z);
    for (let i = 0; i < n; i++) { const high = (tops[i] + tops[i + 1]) / 2, q = [put(i / n, high), put((i + 1) / n, high), put((i + 1) / n, 0), put(i / n, 0)]; stones(q, colour, Math.max(2, Math.round(high / 6)), 2, shade); shape([put(i / n, high), put((i + .5) / n, high + 3), put((i + 1) / n, high)], isWhite ? SNOW : css(colour, shade - 34)); }
    return put;
  }
  function rubble(count, wide, isWhite) { for (let i = 0; i < count; i++) { const [x, y] = at(random() * wide, random() * wide), r = 2 + random() * 4; oval(x, y, r, r * .66, css(ASH, random() * 40 - 34)); oval(x - r * .2, y - r * .3, r * .6, r * .3, isWhite ? SNOW : css(ASH, 26, .6)); } }
  function beam(a, b, wide = 4) { line([a, b], css(BURNT, -30), wide + 1.4); line([[a[0] - 1, a[1] - 1], [b[0] - 1, b[1] - 1]], css(BURNT, 14), wide * .5); }

  function house(isWhite) {
    broken(false, .2, .2, 1.8, 40, -30, BRICK, isWhite); broken(true, .2, .2, 1.8, 44, -14, BRICK, isWhite); rubble(22, 2, isWhite); beam(at(.4, 1.5), at(1, .3, 58)); beam(at(1.5, .3), at(.6, .8, 50));
    broken(true, 1.8, .2, 1.8, 26, 10, BRICK, isWhite); broken(false, 1.8, .2, 1.8, 30, -22, BRICK, isWhite); const [x, y] = at(1.3, 1.8); shape([[x - 7, y], [x - 7, y - 18], [x + 5, y - 14], [x + 5, y + 6]], "#1b1210"); beam(at(1.9, 1.2), at(1.2, 1.9, 34), 5);
    return { fire: [at(.9, .9)], smoke: [at(.9, .9, 26)] };
  }
  function chimney(isWhite) {
    broken(false, .3, .2, 1.8, 26, -28, BRICK, isWhite); rubble(16, 2, isWhite); const face = (a, b, c, d, shade) => stones([a, b, c, d], BRICK, 13, 2, shade); face(at(.5, 1, 86), at(1.1, 1, 86), at(1.1, 1, 0), at(.5, 1, 0), 8); face(at(1.1, 1, 86), at(1.1, .5, 86), at(1.1, .5, 0), at(1.1, 1, 0), -28);
    shape([at(.45, 1.05, 88), at(1.15, 1.05, 88), at(1.15, .45, 88), at(.45, .45, 88)], isWhite ? SNOW : css(BRICK, -46)); const [x, y] = at(.8, 1); shape([[x - 7, y - 2], [x - 7, y - 14], [x + 1, y - 18], [x + 7, y - 8], [x + 7, y + 5]], "#170f0d");
    beam(at(1.7, .4), at(1.2, 1.7, 5), 5); beam(at(.3, 1.7), at(1.5, 1.8, 8), 4); broken(true, 1.75, .9, 1.8, 15, 6, BRICK, isWhite); return { smoke: [at(.8, .75, 92)] };
  }
  function corner(isWhite) {
    broken(true, .7, 0, 2, 50, 4, ASH, isWhite); broken(false, 1.6, .5, 1.9, 38, -26, ASH, isWhite); rubble(26, 2, isWhite); for (const [u, v] of [[.5, 1.4], [1, 1.6]]) { const [x, y] = at(u, v); line([[x, y], [x + 2, y - 26]], css(BURNT, -10), 2.6); oval(x + 2, y - 29, 5, 5.4, "#dccfa8"); oval(x + .4, y - 29, 1.2, 1.5, "#241612"); oval(x + 4, y - 29, 1.2, 1.5, "#241612"); }
    const [x, y] = at(1.4, 1.2); line([[x, y], [x + 1, y - 46]], css(BURNT, -20), 3); shape([[x + 1, y - 46], [x + 24, y - 41], [x + 17, y - 33], [x + 25, y - 24], [x + 14, y - 26], [x + 1, y - 22]], "#4c4644"); return {};
  }
  function trees(isWhite) {
    const branch = (x, y, a, long, wide, depth) => { const tx = x + Math.cos(a) * long, ty = y + Math.sin(a) * long; line([[x, y], [(x + tx) / 2 + (random() - .5) * 6, (y + ty) / 2], [tx, ty]], css(BURNT, -26 + random() * 14), wide); if (isWhite && Math.abs(Math.cos(a)) > .5) line([[x, y - wide * .6], [tx, ty - wide * .5]], SNOW, wide * .5); if (depth) for (const k of [-1, 1, .2]) if (random() > .16) branch(tx, ty, a + k * (.4 + random() * .4), long * (.55 + random() * .2), wide * .6, depth - 1); };
    for (const [u, v, k] of [[.5, .6, 1], [1.5, 1.2, 1.24], [.6, 1.7, .74]]) { const [x, y] = at(u, v); oval(x + 6, y, 14 * k, 5 * k, "rgb(10 6 6 / .3)"); branch(x, y, -1.57 + (random() - .5) * .3, 30 * k, 7.4 * k, 3); for (const d of [-1, 1]) line([[x, y - 3], [x + d * 9 * k, y + 2]], css(BURNT, -26), 3.4 * k); } rubble(6, 2, isWhite); return {};
  }
  function well(isWhite) {
    rubble(14, 2, isWhite); const [x, y] = at(1, 1); oval(x + 5, y + 3, 30, 13, "rgb(10 6 6 / .35)"); for (let i = 0; i < 12; i++) { const a = i / 12 * 6.2832; if (Math.sin(a + .26) < -.3) continue; const p = [x + Math.cos(a) * 24, y + Math.sin(a) * 12], q = [x + Math.cos(a + .52) * 24, y + Math.sin(a + .52) * 12], tall = 13 + random() * 7; stones([[q[0], q[1] - tall], [p[0], p[1] - tall], p, q], ASH, 3, 1, -Math.cos(a) * 20); }
    oval(x, y - 16, 21, 9.6, isWhite ? "#dfe6ef" : css(ASH, 4)); oval(x, y - 16, 16, 7, "#130c10"); g.save(); g.shadowColor = DEMONS; g.shadowBlur = 14; oval(x, y - 14, 11, 4.4, "rgb(110 210 70 / .8)"); g.restore(); beam([x - 22, y - 8], [x - 20, y - 52]); beam([x + 22, y - 8], [x + 10, y - 40]); beam([x - 24, y - 50], [x + 12, y - 41], 3.4); return { smoke: [[x, y - 18]] };
  }
  const RUINS = [house, trees, chimney, corner, well];
  const ruin = (look, isWhite) => { seed = 31 + look * 977; return RUINS[look % 5](isWhite); };

  // --- The ground of the village

  function burnt(village, isWhite) {
    const w = village * 32 * Math.SQRT2 + 60, tall = w / 2;
    return paper(-w, -tall, w * 2, tall * 2, 1, () => {
      seed = 5; const spread = (count, use) => { for (let i = 0; i < count; i++) { const a = random() * 6.2832, d = Math.sqrt(random()); use(Math.cos(a) * d * (w - 50), Math.sin(a) * d * (tall - 25), d); } };
      const soft = g.createRadialGradient(0, 0, 0, 0, 0, 1); for (const [stop, alpha] of [[0, .92], [.55, .8], [.82, .45], [1, 0]]) soft.addColorStop(stop, isWhite ? `rgb(74 70 74 / ${alpha * .8})` : `rgb(44 36 34 / ${alpha})`); g.save(); g.scale(w, tall); oval(0, 0, 1, 1, soft); g.restore();
      spread(900, (x, y, d) => oval(x, y, 6 + random() * 26, 3 + random() * 12, random() < (isWhite ? .5 : .1) ? `rgb(210 214 222 / ${.16 * (1.2 - d)})` : css(random() < .5 ? [34, 28, 28] : ASH, random() * 20 - 20, .16 * (1.25 - d))));
      const [dx, dy] = [-.894, .447]; for (let i = 0; i < 90; i++) { const t = i / 90, x = dx * (130 + t * (w - 220)) + Math.sin(t * 9) * 16, y = dy * (130 + t * (w - 220)) + (random() - .5) * 26; oval(x + (random() - .5) * 30, y, 9 + random() * 9, 4 + random() * 4, css(ASH, random() * 26, .5 * (1 - t))); }
      for (let i = 0; i < 9; i++) { let a = i * .7 + random() * .3, x = Math.cos(a) * 190, y = 0 + Math.sin(a) * 95; const points = [[x, y]]; for (let k = 0; k < 7; k++) { a += (random() - .5) * 1.1; x += Math.cos(a) * 30; y += Math.sin(a) * 15; points.push([x, y]); } line(points, "rgb(16 10 10 / .8)", 5); lava(points.slice(0, 5), 2); }
      spread(46, (x, y) => { if (Math.hypot(x, y * 2) < 220) return; const a = random() * 6; line([[x, y], [x + Math.cos(a) * 9, y + Math.sin(a) * 4]], "#cfc3a0", 1.8); oval(x + Math.cos(a) * 9, y + Math.sin(a) * 4, 2, 1.6, "#cfc3a0"); if (random() < .3) { oval(x - 6, y - 2, 4, 3.8, "#d8cca8"); oval(x - 7, y - 2, 1, 1.2, "#1e1412"); oval(x - 4.6, y - 2, 1, 1.2, "#1e1412"); } });
      return {};
    });
  }
  const state = () => Realm.state?.throne;
  function ground(g2, toPlane, view) {
    const throne = state(); if (!throne) return;
    const [x, y] = toPlane(...throne.place), { village } = Realm.rules.throne, isWhite = Ground.season === "WINTER", p = once(`ground${isWhite}`, () => burnt(village, isWhite));
    if (x + p.x < view.right && x - p.x > view.left && y + p.y < view.bottom && y - p.y > view.top) { g2.drawImage(p.canvas, x + p.x, y + p.y, p.width, p.height); g = g2; ring(x, y, throne, performance.now()); }
  }

  // --- What moves: the fire at the top, the banners, the bats and the ring of the conquest

  const inkOf = throne => throne.holder < 0 ? DEMONS : colourOf(throne.holder);
  function orb(x, y, colour, now, isHeld) {
    const beat = 1 + Math.sin(now / 480) * .08; g.save(); g.globalCompositeOperation = "screen";
    const glow = g.createRadialGradient(x, y, 4, x, y, 150 * beat); glow.addColorStop(0, colour); glow.addColorStop(1, "rgb(0 0 0 / 0)"); g.globalAlpha = .5; g.fillStyle = glow; g.fillRect(x - 160, y - 160, 320, 320);
    if (isHeld) { const beam = g.createLinearGradient(0, y, 0, y - 420); beam.addColorStop(0, colour); beam.addColorStop(1, "rgb(0 0 0 / 0)"); g.globalAlpha = .34 + Math.sin(now / 700) * .06; shape([[x - 9, y], [x - 30, y - 420], [x + 30, y - 420], [x + 9, y]], beam); }
    g.restore(); for (let i = 0; i < 7; i++) { const a = now / 700 + i * .9, r = 17 * beat; oval(x + Math.cos(a) * 7, y + Math.sin(a * 1.3) * 6, r * .7, r * .62, i % 2 ? colour : "rgb(255 255 255 / .16)"); } oval(x, y, 9, 9, "rgb(255 255 255 / .82)");
    for (let i = 0; i < 9; i++) { const t = (now / 1500 + i / 9) % 1, s = Math.sin(i * 2.4 + now / 600) * 16 * (1 - t * .5); g.globalAlpha = 1 - t; oval(x + s, y - 8 - t * 52, 6.4 * (1 - t) + .6, 8 * (1 - t) + .6, colour); } g.globalAlpha = 1;
  }
  function banner(x, y, wide, tall, colour, now) {
    const wave = t => Math.sin(now / 420 - t * 4 + x) * 4 * t, left = [], right = []; for (let i = 0; i <= 8; i++) { const t = i / 8; left.push([x - wide + wave(t), y + tall * t]); right.push([x + wide + wave(t), y + wide * .5 + tall * t]); }
    line([[x - wide - 4, y - 2], [x + wide + 4, y + wide * .5 + 2]], "#241c1a", 4); shape([...left, [x + wave(1), y + tall + 16], ...right.reverse()], colour); shape([left[0], [x, y + wide * .25], [x + wave(1), y + tall + 16], ...left.slice(1).reverse()], "rgb(255 255 255 / .1)");
    const cy = y + tall * .42, sway = wave(.42), k = wide / 13; shape([[-8, 6], [-10, -6], [-4, 0], [0, -9], [4, 2], [10, -2], [8, 10]].map(([a, b]) => [x + sway + a * k, cy + b * k]), "#f0cc6a");
  }
  function bats(x, y, now) {
    for (let i = 0; i < 7; i++) { const a = now / (2400 + i * 260) + i * 1.7, r = 90 + i * 17, px = x + Math.cos(a) * r, py = y - 40 + Math.sin(a) * r * .32 + Math.sin(now / 500 + i) * 9, f = Math.sin(now / 90 + i * 2) * 4; shape([[px - 9, py - f], [px - 4, py - 1.6], [px - 1.4, py - 4], [px + 1.4, py - 4], [px + 4, py - 1.6], [px + 9, py - f], [px + 4, py + 2.4], [px, py + 4], [px - 4, py + 2.4]], "#1c1518"); }
  }
  /** The ring on the ground where the soldiers must stand, and how much of the time is done. */
  function ring(x, y, throne, now) {
    if (throne.taker < 0 && !Realm.selection.has(throne.site)) return;
    const { range, seconds } = Realm.rules.throne, r = range * 32 * Math.SQRT2, part = Math.min(1, throne.seconds / seconds), isMine = throne.taker === 0;
    g.lineWidth = 5; g.setLineDash([16, 12]); g.lineDashOffset = -now / 60; g.strokeStyle = throne.isContested ? "rgb(255 96 64 / .85)" : "rgb(244 234 208 / .5)"; g.beginPath(); g.ellipse(x, y, r, r / 2, 0, 0, 7); g.stroke(); g.setLineDash([]); if (throne.taker < 0) return;
    g.lineWidth = 12; g.lineCap = "round"; g.strokeStyle = "rgb(16 10 8 / .7)"; g.beginPath(); g.ellipse(x, y, r, r / 2, 0, -1.571, -1.571 + part * 6.2832); g.stroke(); g.lineWidth = 8; g.strokeStyle = isMine ? "#ffd873" : colourOf(throne.taker); g.stroke();
  }
  function plate(x, y, throne, k) {
    const name = Words.say(throne.holder < 0 ? "The Black Tower" : Realm.rules.names[throne.holder]); g.font = `600 ${16 * k}px Georgia, serif`; g.textAlign = "left"; g.textBaseline = "middle"; const wide = g.measureText(name).width + 46 * k;
    g.fillStyle = "rgb(24 15 9 / .9)"; g.strokeStyle = inkOf(throne); g.lineWidth = 2 * k; g.beginPath(); g.roundRect(x - wide / 2, y - 14 * k, wide, 28 * k, 4 * k); g.fill(); g.stroke(); g.drawImage(MapView.signOf(throne.holder < 0 ? "sign:throne" : "sign:CROWN"), x - wide / 2 + 7 * k, y - 11 * k, 22 * k, 22 * k); g.fillStyle = "#f4ead0"; g.fillText(name, x - wide / 2 + 34 * k, y + .5 * k);
    if (throne.taker >= 0) { const part = throne.seconds / Realm.rules.throne.seconds; g.fillStyle = "rgb(18 11 6 / .9)"; g.fillRect(x - 61 * k, y + 19 * k, 122 * k, 10 * k); g.fillStyle = throne.isContested ? "#e0604a" : throne.taker === 0 ? "#ffd873" : colourOf(throne.taker); g.fillRect(x - 60 * k, y + 20 * k, 120 * k * part, 8 * k); }
  }
  function draw(g2, toPlane, isNear, zoom, now) {
    const throne = state(); if (!throne) return;
    const [x, y] = toPlane(...throne.place); if (!isNear(x, y, 620)) return; g = g2; const colour = inkOf(throne), isHeld = throne.holder >= 0, top = y - TOP - 6;
    if (isHeld) for (const [a, r, z, wide, tall] of [[2.36, 80, 302, 15, 84], [.95, 78, 302, 13, 76]]) banner(x + Math.cos(a) * r, y + Math.sin(a) * r / 2 - z, wide, tall, colour, now);
    bats(x, top, now); orb(x, top, colour, now, isHeld); plate(x, top - 74 - 10 / zoom, throne, 1 / zoom);
  }

  /** Fire that falls from the sky on an enemy of the holder. */
  function rain(g2, ax, ay, bx, by, t) {
    if (t > 1.4) return;
    g = g2; const k = Math.min(1, t), put = q => [ax + (bx - ax) * q + 70 * (1 - q), ay - 120 + (by - ay + 120) * q]; if (t <= 1) for (let i = 9; i >= 0; i--) { const [x, y] = put(Math.max(0, k - i * .03)); oval(x, y, 9 - i * .8, 9 - i * .8, ["#fff0b8", "#ffc44a", "#ff8a2a", "#e2561c"][Math.min(3, i >> 1)]); }
    if (t > .9) { const q = (t - .9) / .5; g.globalAlpha = 1 - q; oval(bx, by, 10 + q * 34, 5 + q * 17, "#ff8a2a"); oval(bx, by - 4, 6 + q * 18, 5 + q * 12, "#ffe29a"); for (let i = 0; i < 10; i++) { const a = i * .63; oval(bx + Math.cos(a) * q * 44, by + Math.sin(a) * q * 20 - Math.sin(q * 3.14) * 26, 3 * (1 - q) + .5, 3 * (1 - q) + .5, i % 2 ? "#ffc44a" : "#e2561c"); } g.globalAlpha = 1; }
  }

  // Both are too large, or too crooked, for the plans of the other buildings.
  const plain = Art.building;
  Art.building = (name, age, look, size, isWhite) => name === "BLACK_TOWER" ? once(`tower${isWhite}`, () => paper(-240, -430, 480, 640, FINE, () => tower(isWhite)))
    : name === "RUIN" ? once(`ruin${look % 5}${isWhite}`, () => paper(-90, -96, 180, 180, 3, () => ruin(look, isWhite))) : plain(name, age, look, size, isWhite);

  Object.assign(Gloom, { ground, draw, rain, inkOf });
}
