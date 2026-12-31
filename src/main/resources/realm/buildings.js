"use strict";
/* Trees, mines and buildings. Each one is painted one time on its own canvas, and the map then uses that picture. */
const Art = (() => {
  const SCALE = 2.5;
  const css = (c, light = 0, a = 1) => `rgb(${c[0] + light | 0} ${c[1] + light | 0} ${c[2] + light | 0} / ${a})`;
  const dark = (c, k) => c.map(v => v * k);
  const WOOD = [112, 78, 46], BEAM = [74, 50, 30], PLANK = [138, 102, 64], PLASTER = [214, 198, 162], STONE = [156, 150, 136];
  const THATCH = [176, 146, 84], TILES = [160, 86, 56], SLATE = [98, 104, 116], COPPER = [86, 134, 112], GILT = [198, 158, 74], BRICK = [158, 100, 76], MARBLE = [214, 208, 194], EARTH = [140, 116, 78];
  /** The look of a town changes with its ages: wood and straw, plaster and tiles, stone and slate, brick and copper, marble and gold. */
  const STYLES = 5, styleOf = age => Math.min(STYLES - 1, Math.ceil((age ?? 0) / 2));
  const ROOFS = { tiles: TILES, slate: SLATE, copper: COPPER, gilt: GILT }, WALLS = { stone: STONE, brick: BRICK, marble: MARBLE };
  const roofOf = style => ["thatch", "tiles", "slate", "copper", "gilt"][style], bodyOf = style => ["logs", "plaster", "stone", "brick", "marble"][style], baseOf = style => style > 3 ? "marble" : "stone";
  let g, random, style = 0, isWhite = false;

  // --- Tools. A point is [u, v, z]: two lengths in tiles and a height in pixels.
  const at = (u, v, z = 0) => [(u - v) * 32, (u + v) * 16 - z];
  function shape(points, style) {
    g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); g.fillStyle = style; g.fill();
  }
  function line(points, style, width = 1) {
    g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.strokeStyle = style; g.lineWidth = width; g.lineCap = "round"; g.lineJoin = "round"; g.stroke();
  }
  const between = (a, b, t) => [a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t];
  /** The point at (s, t) in the area with the corners a, b, c, d. */
  const inside = ([a, b, c, d], s, t) => between(between(a, b, s), between(d, c, s), t);
  const part = (q, s0, t0, s1, t1) => [inside(q, s0, t0), inside(q, s1, t0), inside(q, s1, t1), inside(q, s0, t1)];

  /** Fills an area with rows of pieces. Each piece has its own light. */
  function pieces(q, colour, rows, cols, { jitter = 16, brick = true, gap = .5, fade = 0 } = {}) {
    shape(q, css(colour, -26));
    for (let r = 0; r < rows; r++) {
      const shift = brick && r % 2 ? .5 / cols : 0;
      for (let c = brick ? -1 : 0; c < cols; c++) {
        const s0 = Math.max(0, c / cols + shift), s1 = Math.min(1, (c + 1) / cols + shift);
        if (s1 - s0 < .004) continue;
        const cell = part(q, s0, r / rows, s1, (r + 1) / rows);
        const light = (random() - .5) * 2 * jitter + fade * (r / rows - .5);
        shape(cell, css(colour, light));
        if (gap) { line([cell[3], cell[2]], css(colour, -48, .55), gap); line([cell[1], cell[2]], css(colour, -48, .4), gap); }
      }
    }
  }

  const wallLeft = (u0, u1, v, z0, z1) => [at(u0, v, z1), at(u1, v, z1), at(u1, v, z0), at(u0, v, z0)];
  const wallRight = (u, v0, v1, z0, z1) => [at(u, v1, z1), at(u, v0, z1), at(u, v0, z0), at(u, v1, z0)];

  function wall(q, material, length, height, shade) {
    const tone = c => dark(c, shade);
    if (WALLS[material]) pieces(q, tone(WALLS[material]), Math.max(2, Math.round(height / 4.5)), Math.max(2, Math.round(length * 5)), { jitter: 15 });
    else if (material === "planks") pieces(q, tone(PLANK), 1, Math.max(3, Math.round(length * 9)), { jitter: 14, brick: false, gap: .6 });
    else if (material === "logs") pieces(q, tone(WOOD), Math.max(3, Math.round(height / 3.4)), 1, { jitter: 12, brick: false, gap: .8 });
    else {
      // Plaster between beams.
      shape(q, css(tone(PLASTER)));
      for (let i = 0; i < length * 40; i++) { const p = inside(q, random(), random()); g.fillStyle = css(tone(PLASTER), (random() - .6) * 36, .5); g.fillRect(p[0], p[1], 1.6, 1.1); }
      const beam = css(tone(BEAM)), posts = Math.max(1, Math.round(length * 2));
      for (let i = 0; i <= posts; i++) line([inside(q, i / posts, 0), inside(q, i / posts, 1)], beam, 1.7);
      line([inside(q, 0, .04), inside(q, 1, .04)], beam, 1.8); line([inside(q, 0, .55), inside(q, 1, .55)], beam, 1.3); line([inside(q, 0, 1), inside(q, 1, 1)], beam, 2);
      line([inside(q, 0, 1), inside(q, 1 / posts, .55)], beam, 1.3); line([inside(q, 1, 1), inside(q, 1 - 1 / posts, .55)], beam, 1.3);
    }
    line([q[3], q[2]], "rgb(40 28 16 / .5)", 1.2);
  }

  /** The two walls that the player sees. The light comes from the left. */
  function box(u0, v0, u1, v1, z0, z1, material) {
    wall(wallLeft(u0, u1, v1, z0, z1), material, u1 - u0, z1 - z0, 1);
    wall(wallRight(u1, v0, v1, z0, z1), material, v1 - v0, z1 - z0, .72);
  }

  function roofArea(q, material, length, shade) {
    const long = Math.hypot(q[0][0] - q[3][0], q[0][1] - q[3][1]);
    if (material === "thatch") {
      shape(q, css(dark(THATCH, shade)));
      const strokes = length * long * 7;
      for (let i = 0; i < strokes; i++) {
        const s = random(), t = random() * .9, a = inside(q, s, t), b = inside(q, s + (random() - .5) * .02, Math.min(1.03, t + .1 + random() * .12));
        line([a, b], css(dark(THATCH, shade), (random() - .55) * 62, .8), .8);
      }
      for (const t of [.34, .68]) line([inside(q, 0, t), inside(q, 1, t)], css(dark(THATCH, shade), -44, .5), 1);
    } else {
      const colour = ROOFS[material];
      pieces(q, dark(colour, shade), Math.max(4, Math.round(long / 3.6)), Math.max(4, Math.round(length * 9)), { jitter: 17, gap: .5 });
    }
    if (isWhite) snowOn(q, shade);
  }

  /** Snow from the ridge down, with an uneven end, so the roof is still there below it. */
  function snowOn(q, shade) {
    const n = 14, white = [238, 243, 250].map(v => v * (.8 + shade * .2)), low = Array.from({ length: n + 1 }, (_, i) => inside(q, i / n, .62 + random() * .26));
    shape([q[0], q[1], ...low.reverse()], css(white, 0, .93));
    for (let i = 0; i < 16; i++) line([inside(q, random(), random() * .5), inside(q, random(), random() * .5)], css(white, -14, .18), 1.4);
  }

  /** A roof with two sides. {@code axis} is the direction of the ridge. */
  function gable(u0, v0, u1, v1, z, height, axis, material, front = "planks", over = .14) {
    const um = (u0 + u1) / 2, vm = (v0 + v1) / 2;
    if (axis === "u") {
      const a = u0 - over, b = u1 + over, drop = height * over / (v1 - vm);
      shape([at(u1, v0, z), at(u1, v1, z), at(u1, vm, z + height)], css(dark(front === "planks" ? PLANK : PLASTER, .72)));
      if (front === "planks") for (let i = 1; i < 9; i++) { const t = i / 9, top = height * (1 - Math.abs(t * 2 - 1)); line([at(u1, v0 + (v1 - v0) * t, z), at(u1, v0 + (v1 - v0) * t, z + top)], css(BEAM, 0, .5), .6); }
      else { line([at(u1, vm, z), at(u1, vm, z + height)], css(dark(BEAM, .8)), 1.5); line([at(u1, (v0 + vm) / 2, z), at(u1, vm, z + height * .5), at(u1, (v1 + vm) / 2, z)], css(dark(BEAM, .8)), 1.3); }
      const q = [at(a, vm, z + height), at(b, vm, z + height), at(b, v1 + over, z - drop), at(a, v1 + over, z - drop)];
      roofArea(q, material, b - a, 1);
      line([at(b, vm, z + height), at(b, v0 - over, z - drop)], css(dark(BEAM, .9)), 2.2);
      line([at(b, vm, z + height), at(b, v1 + over, z - drop)], css(BEAM), 1.8);
      line([q[3], q[2]], css(material === "thatch" ? THATCH : BEAM, -50), 1.3);
      line([q[0], q[1]], css(material === "thatch" ? dark(THATCH, .8) : ROOFS[material], 18), 2.4);
    } else {
      const a = v0 - over, b = v1 + over, drop = height * over / (u1 - um);
      shape([at(u0, v1, z), at(u1, v1, z), at(um, v1, z + height)], css(front === "planks" ? PLANK : PLASTER));
      if (front === "planks") for (let i = 1; i < 9; i++) { const t = i / 9, top = height * (1 - Math.abs(t * 2 - 1)); line([at(u0 + (u1 - u0) * t, v1, z), at(u0 + (u1 - u0) * t, v1, z + top)], css(BEAM, 0, .5), .6); }
      else { line([at(um, v1, z), at(um, v1, z + height)], css(BEAM), 1.5); line([at((u0 + um) / 2, v1, z), at(um, v1, z + height * .5), at((u1 + um) / 2, v1, z)], css(BEAM), 1.3); }
      const q = [at(um, b, z + height), at(um, a, z + height), at(u1 + over, a, z - drop), at(u1 + over, b, z - drop)];
      roofArea(q, material, b - a, .74);
      line([at(um, b, z + height), at(u0 - over, b, z - drop)], css(BEAM), 2.2);
      line([at(um, b, z + height), at(u1 + over, b, z - drop)], css(BEAM, -10), 1.8);
      line([q[3], q[2]], css(material === "thatch" ? THATCH : BEAM, -60), 1.3);
      line([q[0], q[1]], css(material === "thatch" ? dark(THATCH, .8) : ROOFS[material], 10), 2.4);
    }
  }

  function pyramid(u0, v0, u1, v1, z, height, material, over = .1) {
    const top = at((u0 + u1) / 2, (v0 + v1) / 2, z + height);
    const left = at(u0 - over, v1 + over, z), front = at(u1 + over, v1 + over, z), right = at(u1 + over, v0 - over, z);
    roofArea([top, top, front, left], material, u1 - u0, 1);
    roofArea([top, top, right, front], material, v1 - v0, .72);
    line([top, front], css(BEAM, 0, .7), 1.2);
    if (style > 2) knob(top);
  }
  /** A ball of gold on the top of a roof. */
  function knob([x, y]) { line([[x, y], [x, y - 7]], "#8a6a2a", 1.4); g.fillStyle = "#f0cc6a"; g.beginPath(); g.arc(x, y - 7, 2.6, 0, 7); g.fill(); g.fillStyle = "#fff3c0"; g.beginPath(); g.arc(x - .8, y - 7.8, .9, 0, 7); g.fill(); }
  /** A round tower with a pointed roof, or with a wall on its top. */
  function turret(u, v, r, z0, z1, material, roof) {
    const [x, y] = at(u, v), rx = r * 45, ry = rx / 2, colour = WALLS[material] ?? STONE;
    const light = g.createLinearGradient(x - rx, 0, x + rx, 0); light.addColorStop(0, css(colour, 14)); light.addColorStop(.45, css(colour, -4)); light.addColorStop(1, css(colour, -66));
    g.fillStyle = light; g.beginPath(); g.ellipse(x, y - z0, rx, ry, 0, 0, Math.PI); g.lineTo(x - rx, y - z1); g.ellipse(x, y - z1, rx, ry, 0, Math.PI, 0, true); g.closePath(); g.fill();
    for (let z = z0 + 5, k = 0; z < z1; z += 5, k++) { g.strokeStyle = css(colour, -56, .4); g.lineWidth = .6; g.beginPath(); g.ellipse(x, y - z, rx, ry, 0, 0, Math.PI); g.stroke(); for (let a = .3 + k % 2 * .25; a < 3.1; a += .5) line([[x + Math.cos(a) * rx, y - z + Math.sin(a) * ry], [x + Math.cos(a) * rx, y - z - 5 + Math.sin(a) * ry]], css(colour, -56, .35), .6); }
    if (!roof) {
      g.fillStyle = css(colour, -20); g.beginPath(); g.ellipse(x, y - z1, rx, ry, 0, 0, 7); g.fill();
      for (let a = 0; a < 6.2; a += .63) { const px = x + Math.cos(a) * rx * .9, py = y - z1 + Math.sin(a) * ry * .9; g.fillStyle = css(colour, Math.cos(a) < 0 ? 16 : -30); g.fillRect(px - 1.8, py - 5, 3.6, 5); }
      return;
    }
    const tall = rx * 2.1, c = roof === "thatch" ? THATCH : ROOFS[roof], cone = g.createLinearGradient(x - rx, 0, x + rx, 0); cone.addColorStop(0, css(c, 24)); cone.addColorStop(.5, css(c)); cone.addColorStop(1, css(c, -58));
    g.fillStyle = cone; g.beginPath(); g.ellipse(x, y - z1, rx * 1.18, ry * 1.18, 0, 0, Math.PI); g.lineTo(x, y - z1 - tall); g.closePath(); g.fill();
    if (isWhite) { g.fillStyle = "rgb(238 243 250 / .92)"; g.beginPath(); g.moveTo(x, y - z1 - tall); for (let k = -4; k <= 4; k++) g.lineTo(x + k / 4 * rx * .8, y - z1 - tall * .32 + Math.sqrt(16 - k * k) / 4 * ry * .8 + k % 2 * 3); g.closePath(); g.fill(); }
    for (let k = 1; k < 5; k++) { g.strokeStyle = css(c, -46, .5); g.lineWidth = .7; g.beginPath(); g.ellipse(x, y - z1 - tall * k / 5, rx * 1.18 * (1 - k / 5), ry * 1.18 * (1 - k / 5), 0, 0, Math.PI); g.stroke(); }
    if (style > 2) knob([x, y - z1 - tall]);
  }
  /** A high window with a pointed top and coloured glass. */
  function glass(side, a, b, fixed, z0, z1) {
    const q = side === "left" ? wallLeft(a, b, fixed, z0, z1) : wallRight(fixed, a, b, z0, z1), tip = inside(q, .5, -.28);
    shape([q[0], tip, q[1], q[2], q[3]], "#2a2018");
    ["#c9853a", "#5f8f86", "#b9563f", "#d6b654"].forEach((c, i) => shape(part(q, i % 2 * .45 + .1, (i >> 1) * .5 + .04, i % 2 * .45 + .45, (i >> 1) * .5 + .46), side === "left" ? c : dimmed(c)));
  }
  const dimmed = c => `color-mix(in srgb, ${c} 72%, black)`;

  function door(side, a, b, fixed, height) {
    const q = side === "left" ? wallLeft(a, b, fixed, 0, height) : wallRight(fixed, a, b, 0, height);
    shape(q, css([46, 32, 22]));
    const leaf = part(q, .1, .1, .9, 1);
    for (let i = 0; i < 4; i++) shape(part(leaf, i / 4 + .02, 0, (i + 1) / 4 - .02, 1), css(dark(WOOD, side === "left" ? .95 : .7), (random() - .5) * 14));
    line([inside(leaf, 0, .3), inside(leaf, 1, .3)], "rgb(30 26 24 / .8)", .9); line([inside(leaf, 0, .75), inside(leaf, 1, .75)], "rgb(30 26 24 / .8)", .9);
  }
  function windowAt(side, a, b, fixed, z0, z1) {
    const q = side === "left" ? wallLeft(a, b, fixed, z0, z1) : wallRight(fixed, a, b, z0, z1);
    shape(q, "#2a2018"); shape(part(q, .16, .14, .84, .9), "#6d5426"); shape(part(q, .16, .14, .5, .5), "#c79a45");
    line([inside(q, .5, 0), inside(q, .5, 1)], css(BEAM), .8); line([q[3], q[2]], css(BEAM, 20), 1.4);
  }

  /** The ground around a building, without grass. */
  function yard(size, colour = EARTH, strength = .8) {
    for (let i = 0; i < size * size * 26; i++) {
      const u = random() * size, v = random() * size, edge = Math.min(u, v, size - u, size - v);
      if (edge < .08 || edge < random() * .3) continue;
      const [x, y] = at(u, v), r = 4 + random() * 8;
      g.fillStyle = css(colour, (random() - .5) * 30, strength * .4); g.beginPath(); g.ellipse(x, y, r, r / 2, 0, 0, 7); g.fill();
    }
  }
  function shadow(u0, v0, u1, v1, z) {
    // The sun is on the left, so the shadow goes to the right and to the back.
    const k = z / 60;
    shape([at(u1, v0), at(u1, v1), at(u1 + k, v1 - k * .25), at(u1 + k, v0 - k * .25), at(u0 + k, v0 - k * .25), at(u0, v0)], "rgb(24 22 12 / .33)");
  }
  function barrel(u, v) {
    const [x, y] = at(u, v);
    g.fillStyle = "rgb(20 16 8 / .3)"; g.beginPath(); g.ellipse(x + 2, y, 4, 2, 0, 0, 7); g.fill();
    const wood = g.createLinearGradient(x - 3, 0, x + 3, 0); wood.addColorStop(0, "#a97c48"); wood.addColorStop(1, "#5e4022");
    g.fillStyle = wood; g.beginPath(); g.ellipse(x, y - 3.6, 3.3, 4.4, 0, 0, 7); g.fill();
    g.strokeStyle = "#3c3028"; g.lineWidth = .7; g.beginPath(); g.moveTo(x - 3.1, y - 5); g.lineTo(x + 3.1, y - 5); g.moveTo(x - 3.1, y - 2); g.lineTo(x + 3.1, y - 2); g.stroke();
    g.fillStyle = "#8a6238"; g.beginPath(); g.ellipse(x, y - 7.4, 2.4, 1.1, 0, 0, 7); g.fill();
  }
  function crate(u, v, s = .16, z = 0) {
    shape(wallLeft(u, u + s, v + s, z, z + 7), css(PLANK, 6)); shape(wallRight(u + s, v, v + s, z, z + 7), css(PLANK, -38));
    shape([at(u, v, z + 7), at(u + s, v, z + 7), at(u + s, v + s, z + 7), at(u, v + s, z + 7)], css(PLANK, 26));
    line([at(u, v + s, z + 7), at(u + s, v + s, z)], css(BEAM), .7);
  }
  function sack(u, v, colour = "#c9b58a") {
    const [x, y] = at(u, v);
    g.fillStyle = colour; g.beginPath(); g.ellipse(x, y - 3, 3.6, 3.4, 0, 0, 7); g.fill();
    g.fillStyle = "rgb(60 40 20 / .28)"; g.beginPath(); g.ellipse(x + 1.3, y - 2.4, 2.2, 2.8, 0, 0, 7); g.fill();
    g.fillStyle = colour; g.fillRect(x - 1, y - 7.4, 2, 1.8);
  }
  function logs(u, v, along, count) {
    for (let row = 0; row < count; row++) for (let i = 0; i < count - row; i++) {
      const off = (i + row / 2) * .13, z = row * 3.6 + 2;
      const a = along === "u" ? at(u, v + off, z) : at(u + off, v, z), b = along === "u" ? at(u + .75, v + off, z) : at(u + off, v + .75, z);
      line([a, b], css(WOOD, -22 + random() * 18), 4.4); line([[a[0], a[1] - 1], [b[0], b[1] - 1]], css(WOOD, 14, .7), 1.4);
      g.fillStyle = "#c9a06a"; g.beginPath(); g.ellipse(b[0], b[1], 1.9, 2.1, 0, 0, 7); g.fill();
      g.strokeStyle = "#8a6238"; g.lineWidth = .5; g.beginPath(); g.arc(b[0], b[1], 1, 0, 7); g.stroke();
    }
  }
  function fence(points) {
    for (let k = 0; k + 1 < points.length; k++) {
      const [a, b] = [points[k], points[k + 1]], n = Math.max(2, Math.round(Math.hypot(b[0] - a[0], b[1] - a[1]) * 4));
      for (const z of [4, 7.5]) line([at(a[0], a[1], z), at(b[0], b[1], z)], css(PLANK, -20), 1.2);
      for (let i = 0; i <= n; i++) { const u = a[0] + (b[0] - a[0]) * i / n, v = a[1] + (b[1] - a[1]) * i / n; line([at(u, v), at(u, v, 9.5)], css(WOOD, random() * 16), 1.6); }
    }
  }
  function post(u, v, z0, z1, width = 2.4) { line([at(u, v, z0), at(u, v, z1)], css(BEAM, -8), width); line([at(u, v, z0).map((c, i) => c - (i ? 0 : .6)), at(u, v, z1).map((c, i) => c - (i ? 0 : .6))], css(WOOD, 20, .7), width / 3); }
  function chimney(u, v, z0, z1) { box(u, v, u + .16, v + .16, z0, z1, "stone"); shape([at(u, v, z1), at(u + .16, v, z1), at(u + .16, v + .16, z1), at(u, v + .16, z1)], "#2c2620"); }
  function top(u0, v0, u1, v1, z, colour) { shape([at(u0, v0, z), at(u1, v0, z), at(u1, v1, z), at(u0, v1, z)], css(colour)); }
  function battlements(u0, v0, u1, v1, z) {
    const n = Math.max(2, Math.round((u1 - u0) * 4));
    const merlon = (u, v) => { const s = (u1 - u0) / n * .55; box(u, v, u + s, v + s, z, z + 5, "stone"); top(u, v, u + s, v + s, z + 5, [186, 180, 164]); };
    for (let i = 0; i < n; i++) { merlon(u0 + (u1 - u0) * i / n, v0); if (i) merlon(u0, v0 + (v1 - v0) * i / n); }
    for (let i = 0; i < n; i++) { merlon(u1 - .12, v0 + (v1 - v0) * i / n); merlon(u0 + (u1 - u0) * i / n, v1 - .12); }
    merlon(u1 - .12, v1 - .12);
  }

  /** Sharp logs that look out of the ground in all directions. */
  function spikeAt(u, v, du, dv, tall) { const [x, y] = at(u, v), [tx, ty] = at(u + du, v + dv, tall); line([[x, y], [tx, ty]], css(BEAM, -6), 3.4); line([[x - .6, y - .4], [tx, ty]], css(WOOD, 34), 1.5); shape([[tx - 1.5, ty + 3], [tx + (tx - x) * .24, ty - 4.4], [tx + 1.5, ty + 2]], "#e8d8b0"); }

  // --- The buildings. {@code age} 0 has wood and straw, and 1 has stone and tiles. The result has places for things that move.
  const PLANS = {
    MUSEUM(age) {
      const body = age > 2 ? bodyOf(age) : "stone", roof = roofOf(Math.max(1, age));
      yard(3, [150, 138, 112]); shadow(.4, .5, 2.6, 2.2, 62);
      for (let i = 0; i < 3; i++) box(.24 + i * .06, .4 + i * .04, 2.76 - i * .06, 2.62 - i * .1, i * 3, i * 3 + 3, baseOf(age));
      box(.5, .6, 2.5, 2, 9, 42, body); door("left", 1.3, 1.7, 2.01, 34); for (const v of [.85, 1.4]) glass("right", v, v + .28, 2.5, 18, 36);
      // Six columns carry the roof above the door.
      const [u0, u1, v] = [.42, 2.52, 2.32];
      for (let i = 0; i < 6; i++) {
        const u = u0 + .08 + (u1 - u0 - .16) * i / 5, [x, y] = at(u, v, 9), light = g.createLinearGradient(x - 3.6, 0, x + 3.6, 0); light.addColorStop(0, "#efe8d6"); light.addColorStop(.6, "#cfc6b0"); light.addColorStop(1, "#8f8874");
        g.fillStyle = light; g.fillRect(x - 3, y - 31, 6, 31); g.fillStyle = "#e6dec8"; g.fillRect(x - 4.4, y - 34, 8.8, 3.4); g.fillRect(x - 4.2, y - 2.4, 8.4, 2.8);
      }
      box(u0 - .06, .5, u1 + .08, v + .12, 43, 49, baseOf(age)); gable(u0 - .06, .5, u1 + .08, v + .12, 49, 26, "v", roof, "plaster", .06);
      const [cx, cy] = at((u0 + u1) / 2, v + .14, 60); g.fillStyle = "#8a6a2a"; g.beginPath(); g.arc(cx, cy, 6.4, 0, 7); g.fill(); g.fillStyle = "#f0cc6a"; g.beginPath(); g.arc(cx, cy, 5, 0, 7); g.fill(); shape([[cx - 3, cy + 2.4], [cx - 3.4, cy - 2], [cx - 1.4, cy], [cx, cy - 3.4], [cx + 1.4, cy], [cx + 3.4, cy - 2], [cx + 3, cy + 2.4]], "#8a5a1c");
      for (const [u, w] of [[.34, 2.76], [2.72, 2.76]]) { const [x, y] = at(u, w); shape([[x - 5, y], [x - 4, y - 9], [x + 4, y - 9], [x + 5, y]], "#b0a890"); g.fillStyle = "#c8a24a"; g.beginPath(); g.ellipse(x, y - 15, 3, 6.4, 0, 0, 7); g.fill(); g.beginPath(); g.arc(x, y - 23, 2.6, 0, 7); g.fill(); }
      return { flags: [at(.6, 2.3, 66), at(2.5, 2.3, 66)], height: 100 };
    },
    SPIKES() {
      yard(1, EARTH, .7);
      for (const [u, v] of [[.2, .24], [.5, .16], [.8, .24], [.14, .55], [.46, .5], [.8, .56], [.22, .84], [.54, .82], [.84, .86]]) { const a = random() * .16 - .08; spikeAt(u, v, .1 + a, .08 - a, 13 + random() * 4); }
      line([at(.08, .4), at(.92, .4)], css(BEAM), 2); line([at(.08, .72), at(.92, .72)], css(BEAM, 8), 2);
      return { flags: [], height: 18, isFlat: true };
    },
    OIL_CAULDRON(age) {
      const body = age ? age > 1 ? bodyOf(age) : "stone" : "logs", tall = 40;
      yard(1, STONE, .6); shadow(.14, .14, .86, .86, 50);
      box(.08, .08, .92, .92, 0, 6, "stone"); box(.14, .14, .86, .86, 6, tall, body); top(.08, .08, .92, .92, tall, [128, 122, 110]);
      battlements(.08, .08, .92, .92, tall);
      // Two posts hold the pot above its fire.
      const [x, y] = at(.5, .5, tall + 4); line([[x - 13, y + 2], [x - 13, y - 21]], "#3a3230", 2.6); line([[x + 13, y + 2], [x + 13, y - 21]], "#3a3230", 2.6); line([[x - 14, y - 20], [x + 14, y - 20]], "#544a46", 2.4);
      const pot = g.createLinearGradient(x - 11, 0, x + 11, 0); pot.addColorStop(0, "#6b6460"); pot.addColorStop(.5, "#403a38"); pot.addColorStop(1, "#1d1917");
      g.fillStyle = pot; g.beginPath(); g.ellipse(x, y - 9, 11, 9, 0, 0, 7); g.fill(); g.fillStyle = "#8a827c"; g.beginPath(); g.ellipse(x, y - 14.5, 10, 3.6, 0, 0, 7); g.fill(); g.fillStyle = "#e08a24"; g.beginPath(); g.ellipse(x, y - 14.4, 8, 2.6, 0, 0, 7); g.fill(); g.fillStyle = "#ffd270"; g.beginPath(); g.ellipse(x - 2, y - 14.8, 3, 1, 0, 0, 7); g.fill();
      return { fire: [[x - 4, y + 3], [x + 4, y + 3]], smoke: [[x, y - 16]], height: 74 };
    },
    BALLISTA(age) {
      const body = age > 2 ? bodyOf(age) : "stone", tall = 66;
      yard(2, STONE, .6); shadow(.3, .3, 1.7, 1.7, 80);
      box(.2, .2, 1.8, 1.8, 0, 10, "stone"); box(.32, .32, 1.68, 1.68, 10, tall, body); door("left", .84, 1.16, 1.68, 24); windowAt("right", .6, .78, 1.68, 34, 48); windowAt("right", 1.2, 1.38, 1.68, 34, 48);
      box(.2, .2, 1.8, 1.8, tall, tall + 9, body); top(.2, .2, 1.8, 1.8, tall + 9, [128, 122, 110]); battlements(.2, .2, 1.8, 1.8, tall + 9);
      return { flags: [at(.36, .36, tall + 14)], turn: at(1, 1, tall + 16), height: 118 };
    },
    TOWN_CENTER(age) {
      const roof = roofOf(age), body = bodyOf(age);
      yard(4); shadow(.5, .5, 3, 2.9, 74); shadow(.4, 2.9, 3.5, 3.4, 20);
      // The tower at the back.
      box(.45, .45, 1.35, 1.35, 0, 92, age > 2 ? body : age ? "stone" : "planks"); windowAt("left", .75, 1.02, 1.35, 70, 82); windowAt("right", .75, 1.02, 1.35, 70, 82);
      pyramid(.45, .45, 1.35, 1.35, 92, 34, roof, .16);
      // The hall.
      box(.95, .95, 3, 2.85, 0, 12, "stone"); box(.95, .95, 3, 2.85, 12, 46, body);
      windowAt("left", 1.25, 1.5, 2.85, 24, 36); windowAt("left", 2.45, 2.7, 2.85, 24, 36); door("left", 1.75, 2.2, 2.85, 25);
      windowAt("right", 1.3, 1.55, 3, 24, 36); windowAt("right", 2.2, 2.45, 3, 24, 36);
      gable(.95, .95, 3, 2.85, 46, 46, "u", roof, age ? "plaster" : "planks", .18);
      if (age > 1) { turret(3.05, 2.9, .3, 0, 64, age > 2 ? body : "stone", roof); turret(.95, 2.9, .24, 0, 58, age > 2 ? body : "stone", roof); }
      chimney(1.35, 1.55, 72, 100);
      // Open roofs on both sides, with goods below.
      crate(.6, 3.2); crate(.8, 3.25); crate(.68, 3.2, .16, 7); sack(1.2, 3.35); sack(1.32, 3.42, "#b89e6c"); barrel(2.65, 3.35); barrel(2.82, 3.3);
      for (const u of [.5, 1.45, 2.4, 3.3]) post(u, 3.6, 0, 21);
      roofArea([at(.4, 2.85, 34), at(3.4, 2.85, 34), at(3.42, 3.75, 19), at(.35, 3.75, 19)], roof, 3, 1);
      line([at(.35, 3.75, 19), at(3.42, 3.75, 19)], css(BEAM), 1.8);
      barrel(3.35, 2.5); barrel(3.42, 2.3); sack(3.4, 1.4); sack(3.35, 1.6, "#a98f60"); logs(3.15, .75, "v", 2);
      for (const v of [.7, 1.6, 2.5]) post(3.65, v, 0, 21);
      roofArea([at(3, 2.7, 34), at(3, .6, 34), at(3.8, .55, 19), at(3.8, 2.75, 19)], roof, 2, .74);
      line([at(3.8, .55, 19), at(3.8, 2.75, 19)], css(BEAM, -16), 1.8);
      return { flags: [at(.9, .9, 126), at(3.05, 1.9, 92)], smoke: [at(1.43, 1.63, 102)], height: 140 };
    },
    HOUSE(age, look) {
      const roof = age === 1 && !(look % 2) ? "slate" : roofOf(age), body = age === 0 && !(look % 2) || age === 2 && look % 2 ? "plaster" : bodyOf(age);
      yard(2, EARTH, .6);
      if (look % 2) {
        shadow(.35, .4, 1.7, 1.55, 42); box(.35, .4, 1.7, 1.55, 0, 5, "stone"); box(.35, .4, 1.7, 1.55, 5, 24, body);
        door("left", .8, 1.08, 1.55, 17); windowAt("left", 1.25, 1.48, 1.55, 11, 19); windowAt("right", .8, 1.05, 1.7, 11, 19);
        chimney(.62, .72, 34, 58); gable(.35, .4, 1.7, 1.55, 24, 30, "u", roof, body === "logs" ? "planks" : "plaster");
        if (age > 3) knob(at(1.84, .975, 54));
        barrel(1.82, 1.3); logs(.3, 1.68, "u", 2);
        return { smoke: [at(.7, .8, 60)], height: 70 };
      }
      shadow(.45, .3, 1.6, 1.65, 42); box(.45, .3, 1.6, 1.65, 0, 5, "stone"); box(.45, .3, 1.6, 1.65, 5, 24, body);
      door("left", .88, 1.16, 1.65, 17); windowAt("right", .6, .85, 1.6, 11, 19); windowAt("right", 1.15, 1.4, 1.6, 11, 19);
      chimney(.8, .55, 36, 60); gable(.45, .3, 1.6, 1.65, 24, 30, "v", roof, "plaster");
      sack(.5, 1.82); crate(1.66, 1.42);
      return { smoke: [at(.88, .63, 62)], height: 70 };
    },
    MILL(age) {
      yard(2); shadow(.5, .5, 1.4, 1.4, 60);
      box(.45, .45, 1.45, 1.45, 0, 14, "stone"); box(.5, .5, 1.4, 1.4, 14, 50, age ? bodyOf(age) : "planks");
      door("left", .8, 1.08, 1.45, 18); windowAt("right", .85, 1.08, 1.4, 30, 40);
      pyramid(.5, .5, 1.4, 1.4, 50, 24, roofOf(age), .12);
      sack(1.72, .8); sack(1.78, .98, "#b89e6c"); sack(1.62, 1.7); sack(.6, 1.75);
      return { sails: at(.95, 1.47, 46), height: 80 };
    },
    LUMBER_CAMP(age) {
      yard(2); shadow(.3, .3, 1.6, .95, 28);
      box(.3, .25, 1.6, .42, 0, 24, "planks"); logs(.45, .55, "u", 3);
      for (const u of [.32, .95, 1.6]) post(u, 1.02, 0, 21);
      roofArea([at(.2, .25, 34), at(1.72, .25, 34), at(1.74, 1.15, 19), at(.18, 1.15, 19)], roofOf(age), 1.5, 1);
      line([at(.18, 1.15, 19), at(1.74, 1.15, 19)], css(BEAM), 1.6);
      logs(.25, 1.4, "u", 3); logs(1.3, 1.25, "v", 2);
      const [x, y] = at(1.75, 1.75); g.fillStyle = "#6d4a2a"; g.fillRect(x - 4, y - 6, 8, 6); g.fillStyle = "#c9a06a"; g.beginPath(); g.ellipse(x, y - 6, 4, 2, 0, 0, 7); g.fill();
      line([[x + 1, y - 7], [x + 7, y - 16]], "#7a5632", 1.4); shape([[x - 2, y - 9], [x + 3, y - 6], [x + 1, y - 11]], "#b9bcc0");
      return { height: 44 };
    },
    MINING_CAMP(age) {
      yard(2, [128, 116, 98]); shadow(.3, .3, 1.35, 1.1, 34);
      box(.3, .3, 1.35, 1.15, 0, 22, "planks"); door("left", .65, 1, 1.15, 17); gable(.3, .3, 1.35, 1.15, 22, 20, "u", age === 1 ? "slate" : roofOf(age));
      for (const [u, v, c, r] of [[1.65, .6, [178, 172, 158], 5], [1.78, .8, [150, 146, 136], 4], [1.6, .85, [196, 190, 176], 4], [.5, 1.65, [214, 176, 62], 4.6], [.7, 1.72, [234, 200, 90], 3.8], [.58, 1.8, [190, 146, 44], 3.6]]) {
        const [x, y] = at(u, v); shape([[x - r, y], [x - r * .6, y - r], [x + r * .3, y - r * 1.25], [x + r, y - r * .4], [x + r * .7, y + r * .3]], css(c)); shape([[x + r * .3, y - r * 1.25], [x + r, y - r * .4], [x + r * .7, y + r * .3], [x, y - r * .3]], css(c, -40));
      }
      // A cart.
      const [x, y] = at(1.45, 1.5); shape([[x - 9, y - 9], [x + 8, y - 9], [x + 5, y - 2], [x - 6, y - 2]], css(PLANK, -10)); line([[x - 9, y - 9], [x + 8, y - 9]], css(BEAM), 1.4);
      for (let i = 0; i < 6; i++) { g.fillStyle = css(STONE, random() * 40 - 10); g.beginPath(); g.arc(x - 6 + i * 2.4, y - 10 - random() * 2, 2.3, 0, 7); g.fill(); }
      g.strokeStyle = css(BEAM, -14); g.lineWidth = 1.5; for (const w of [-4, 4]) { g.beginPath(); g.arc(x + w, y, 3, 0, 7); g.stroke(); }
      return { height: 46 };
    },
    FARM() {
      const soil = isWhite ? [196, 190, 182] : [116, 86, 54];
      shape([at(.05, .05), at(2.95, .05), at(2.95, 2.95), at(.05, 2.95)], css(soil));
      for (let i = 0; i < 500; i++) { const [x, y] = at(.08 + random() * 2.84, .08 + random() * 2.84); g.fillStyle = css(soil, (random() - .5) * 40, .7); g.fillRect(x, y, 2.2, 1); }
      for (let r = 0; r < 12; r++) {
        const v = .2 + r * .238;
        line([at(.12, v + .06), at(2.88, v + .06)], css(soil, isWhite ? -48 : -30, isWhite ? .5 : .8), 1.8);
        if (isWhite) {
          // Only short dry stalks in rows of snow.
          line([at(.1, v + .16), at(2.9, v + .16)], css([232, 238, 246], 0, .95), 5.4);
          for (let u = .15; u < 2.9; u += .16) { const [x, y] = at(u + random() * .1, v); line([[x, y], [x + random() * 2 - 1, y - 2 - random() * 2.4]], css([150, 122, 72], random() * 24 - 12), .9); }
          continue;
        }
        for (let u = .15; u < 2.9; u += .075) {
          const [x, y] = at(u + random() * .04, v), tall = 5 + random() * 3, ripe = Noise(u * 1.3 + 5, v * 1.3) * .8 + random() * .3;
          const c = [126 + ripe * 92, 134 + ripe * 40, 48 + ripe * 24];
          line([[x, y], [x + random() * 1.4 - .7, y - tall]], css(c, random() * 24 - 14), .9);
          if (ripe > .5) { g.fillStyle = css([222, 186, 92], random() * 20); g.fillRect(x - .5, y - tall - 1.6, 1.3, 2.4); }
        }
      }
      fence([[.02, 2.98], [.02, .02], [2.98, .02]]); 
      return { height: 14, isFlat: true };
    },
    BARRACKS(age) {
      const roof = roofOf(age);
      yard(3); shadow(.3, .3, 2.7, 1.35, 52); shadow(.3, 1.3, 1.2, 2.6, 44);
      box(.3, .3, 2.7, 1.35, 0, 10, "stone"); box(.3, .3, 2.7, 1.35, 10, 32, age ? age > 2 ? bodyOf(age) : "stone" : "logs");
      windowAt("left", 1.75, 1.95, 1.35, 16, 25); windowAt("left", 2.25, 2.45, 1.35, 16, 25); windowAt("right", .7, .95, 2.7, 16, 25);
      gable(.3, .3, 2.7, 1.35, 32, 27, "u", roof);
      box(.3, 1.35, 1.25, 2.6, 0, 10, "stone"); box(.3, 1.35, 1.25, 2.6, 10, 30, age ? age > 2 ? bodyOf(age) : "stone" : "logs"); door("left", .6, .96, 2.6, 21); windowAt("right", 1.7, 1.95, 1.25, 14, 23);
      gable(.3, 1.35, 1.25, 2.6, 30, 25, "v", roof);
      // Weapons and a straw man on the yard.
      line([at(1.65, 1.7, 9), at(2.35, 1.7, 9)], css(BEAM), 1.8); post(1.65, 1.7, 0, 11, 1.8); post(2.35, 1.7, 0, 11, 1.8);
      for (let i = 0; i < 5; i++) { const u = 1.72 + i * .14; line([at(u, 1.78), at(u, 1.68, 20)], "#7a5632", 1); line([at(u, 1.69, 18), at(u, 1.67, 24)], "#c3c8cc", 1.5); }
      const [x, y] = at(2.3, 2.4); line([[x, y], [x, y - 17]], css(BEAM), 1.8); line([[x - 7, y - 13], [x + 7, y - 13]], css(BEAM), 1.6);
      g.fillStyle = "#c8a95e"; g.beginPath(); g.ellipse(x, y - 11, 3.6, 5, 0, 0, 7); g.fill(); g.beginPath(); g.arc(x, y - 19, 2.8, 0, 7); g.fill(); line([[x - 3, y - 11], [x + 3, y - 11]], "#8a6238", .9);
      fence([[1.35, 2.85], [2.85, 2.85], [2.85, 1.5]]); barrel(1.5, 2.6);
      return { flags: [at(2.72, .82, 60), at(.78, 2.65, 56)], height: 74 };
    },
    ARCHERY_RANGE(age) {
      const roof = roofOf(age);
      yard(3, [134, 126, 80]); shadow(.3, .3, 2.6, 1, 42);
      box(.3, .3, 2.6, .5, 0, 28, "planks"); for (const u of [.32, 1.05, 1.8, 2.58]) post(u, 1.1, 0, 25);
      box(.3, .3, .95, 1.1, 0, 28, "logs");
      roofArea([at(.15, .3, 40), at(2.75, .3, 40), at(2.78, 1.25, 23), at(.12, 1.25, 23)], roof, 2.6, 1); line([at(.12, 1.25, 23), at(2.78, 1.25, 23)], css(BEAM), 1.8);
      for (const [u, v] of [[.7, 2.5], [1.4, 2.6], [2.1, 2.5]]) {
        const [x, y] = at(u, v); g.fillStyle = "rgb(20 16 8 / .3)"; g.beginPath(); g.ellipse(x + 3, y, 8, 3, 0, 0, 7); g.fill();
        line([[x - 5, y + 1], [x, y - 18]], css(BEAM), 1.5); line([[x + 5, y + 1], [x, y - 18]], css(BEAM), 1.5);
        for (const [r, c] of [[8, "#d8c08a"], [6, "#b34a34"], [4, "#ead9ae"], [2, "#b34a34"]]) { g.fillStyle = c; g.beginPath(); g.ellipse(x, y - 11, r * .86, r, 0, 0, 7); g.fill(); }
        line([[x + 1, y - 12], [x + 7, y - 15]], "#5a4028", .8);
      }
      for (const v of [1.5, 1.75, 2]) { const [x, y] = at(2.55, v); g.fillStyle = css(THATCH, random() * 10); g.beginPath(); g.ellipse(x, y - 4, 6, 5, 0, 0, 7); g.fill(); line([[x - 5, y - 4], [x + 5, y - 4]], css(THATCH, -50), .7); }
      fence([[.05, 2.92], [2.92, 2.92], [2.92, 1.3]]);
      return { flags: [at(2.6, .4, 42)], height: 60 };
    },
    STABLE(age) {
      const roof = roofOf(age);
      yard(3); shadow(.3, .3, 2.7, 1.5, 50);
      box(.3, .3, 2.7, 1.5, 0, 28, "planks");
      for (let i = 0; i < 4; i++) { const u = .45 + i * .56; shape(wallLeft(u, u + .38, 1.5, 0, 22), "#2a1d12"); shape(wallLeft(u, u + .38, 1.5, 0, 10), css(WOOD, i * 4)); line([at(u, 1.5, 10), at(u + .38, 1.5, 0)], css(BEAM), 1); }
      windowAt("right", .75, 1.05, 2.7, 13, 22); gable(.3, .3, 2.7, 1.5, 28, 32, "u", roof);
      for (const [u, v] of [[.4, 2.2], [.65, 2.35], [.45, 2.55]]) { const [x, y] = at(u, v); g.fillStyle = "rgb(20 16 8 / .3)"; g.beginPath(); g.ellipse(x + 3, y, 9, 4, 0, 0, 7); g.fill(); shape([[x - 8, y - 2], [x, y + 2], [x + 8, y - 2], [x + 8, y - 9], [x, y - 13], [x - 8, y - 9]], css(THATCH)); shape([[x, y + 2], [x + 8, y - 2], [x + 8, y - 9], [x, y - 5]], css(THATCH, -40)); }
      shape(wallLeft(1.4, 2.2, 2.15, 2, 7), css(PLANK, -8)); shape([at(1.4, 1.95, 7), at(2.2, 1.95, 7), at(2.2, 2.15, 7), at(1.4, 2.15, 7)], "#4d7d8c");
      fence([[.05, 1.7], [.05, 2.92], [2.92, 2.92], [2.92, 1.6]]);
      return { flags: [at(2.72, .9, 62)], height: 74 };
    },
    WATCH_TOWER(age) {
      if (!age) return woodTower();
      const body = age > 2 ? bodyOf(age) : "stone";
      yard(1, STONE, .6); shadow(.14, .14, .86, .86, 84);
      box(.1, .1, .9, .9, 0, 8, "stone"); box(.16, .16, .84, .84, 8, 70, body); door("left", .4, .62, .9, 16);
      windowAt("left", .44, .56, .84, 38, 50); windowAt("right", .44, .56, .84, 38, 50);
      box(.06, .06, .94, .94, 70, 80, body); top(.06, .06, .94, .94, 80, [128, 122, 110]); battlements(.06, .06, .94, .94, 80);
      return { flags: [at(.5, .5, 84)], height: 104 };
    },
    HERO_HALL(age) {
      const roof = roofOf(age), body = bodyOf(age);
      yard(3); shadow(.4, .5, 2.6, 2.1, 66);
      box(.3, .4, 2.6, 2.1, 0, 7, baseOf(age)); box(.4, .5, 2.5, 2, 7, 36, body);
      for (let i = 0; i < 3; i++) box(1.05 - i * .04, 2.1 + i * .12, 1.85 + i * .04, 2.22 + i * .12, 0, 7 - i * 2.2, baseOf(age));
      door("left", 1.22, 1.68, 2, 30); windowAt("left", .6, .84, 2, 18, 29); windowAt("left", 2.05, 2.29, 2, 18, 29); windowAt("right", .8, 1.05, 2.5, 18, 29); windowAt("right", 1.4, 1.65, 2.5, 18, 29);
      gable(.4, .5, 2.5, 2, 36, 44, "u", roof, age ? "plaster" : "planks", .2);
      // Crossed beams on the roof, shields on the wall and a fire on each side of the door.
      for (const u of [.22, 2.7]) { line([at(u, 1.25, 78), at(u, .95, 94)], css(BEAM), 2.6); line([at(u, 1.25, 78), at(u, 1.55, 94)], css(BEAM, 14), 2.6); }
      for (const [u, c] of [[.96, "#b8893a"], [1.92, "#8f979f"]]) { const [x, y] = at(u, 2.02, 24); g.fillStyle = "#3a2616"; g.beginPath(); g.ellipse(x, y, 5, 5.8, 0, 0, 7); g.fill(); g.fillStyle = c; g.beginPath(); g.ellipse(x, y, 3.8, 4.6, 0, 0, 7); g.fill(); g.fillStyle = "#f0e4c8"; g.beginPath(); g.arc(x, y, 1.3, 0, 7); g.fill(); }
      for (const u of [.75, 2.2]) { post(u, 2.6, 0, 12, 2); const [x, y] = at(u, 2.6, 12); shape([[x - 4.4, y - 3], [x + 4.4, y - 3], [x + 2.6, y + 2], [x - 2.6, y + 2]], "#4c4640"); }
      return { flags: [at(1.45, 2.05, 74)], fire: [at(.75, 2.6, 15), at(2.2, 2.6, 15)], height: 100 };
    },
    MARKET(age) {
      yard(3, [150, 128, 92]); shadow(1.1, .3, 2.3, 1.3, 40);
      box(1, .25, 2.4, 1.15, 0, 26, age ? bodyOf(age) : "planks"); door("left", 1.5, 1.85, 1.15, 19); windowAt("right", .55, .8, 2.4, 10, 19); gable(1, .25, 2.4, 1.15, 26, 24, "u", roofOf(age));
      const stall = (u, v, c, goods) => {
        for (const [a, b] of [[u, v], [u + .8, v], [u, v + .55], [u + .8, v + .55]]) post(a, b, 0, b > v ? 17 : 24, 1.6);
        shape(wallLeft(u, u + .8, v + .55, 0, 8), css(PLANK, -6)); shape(wallRight(u + .8, v + .1, v + .55, 0, 8), css(PLANK, -44)); shape([at(u, v + .1, 8), at(u + .8, v + .1, 8), at(u + .8, v + .55, 8), at(u, v + .55, 8)], css(PLANK, 20));
        for (let i = 0; i < 9; i++) { const [x, y] = at(u + .1 + i % 5 * .15, v + .24 + (i > 4 ? .16 : 0), 10); g.fillStyle = goods[i % goods.length]; g.beginPath(); g.arc(x, y, 2.3, 0, 7); g.fill(); }
        const cloth = [at(u - .06, v - .05, 28), at(u + .86, v - .05, 28), at(u + .88, v + .68, 17), at(u - .08, v + .68, 17)];
        for (let i = 0; i < 6; i++) shape(part(cloth, i / 6, 0, (i + 1) / 6, 1), i % 2 ? "#efe4c8" : c);
      };
      stall(.2, .5, "#c98a35", ["#a9282f", "#d86a4a"]); stall(.25, 1.7, "#a8552f", ["#d8c39c", "#c9a06a"]); stall(1.6, 1.75, "#6d8a3c", ["#eec24c", "#8aa04a", "#c05a6a"]);
      barrel(2.7, 1.5); barrel(2.75, 1.68); crate(2.6, .5); crate(2.6, .75); crate(2.6, .6, .16, 7); sack(1.3, 2.6); sack(1.42, 2.72, "#b89e6c");
      return { flags: [at(2.42, .7, 52)], height: 62 };
    },
    /** It stands in the water: posts, a floor of planks, a house for the nets and a crane. */
    DOCK(age) {
      const floor = 9, lift = f => { g.save(); g.translate(0, -floor); f(); g.restore(); };
      shape([at(.1, .1), at(3.05, .1), at(3.05, 3.05), at(.1, 3.05)], "rgb(10 34 48 / .34)");
      for (const [u, v] of [[.12, 1.5], [.12, 2.88], [1, 2.88], [1.95, 2.88], [2.88, 2.88], [2.88, 1.95], [2.88, 1], [2.88, .12]]) { post(u, v, -5, floor + 6, 3.4); const [x, y] = at(u, v, -4); g.strokeStyle = "rgb(236 246 246 / .55)"; g.lineWidth = .9; g.beginPath(); g.ellipse(x, y, 4.4, 1.8, 0, 0, 7); g.stroke(); }
      const planks = (u0, v0, u1, v1) => { shape(wallLeft(u0, u1, v1, floor - 4, floor), css(BEAM, 8)); shape(wallRight(u1, v0, v1, floor - 4, floor), css(BEAM, -14)); const deck = [at(u0, v0, floor), at(u1, v0, floor), at(u1, v1, floor), at(u0, v1, floor)]; if (age > 2) pieces(deck, WALLS[age > 3 ? "marble" : "stone"], 8, 8, { jitter: 9 }); else pieces(deck, PLANK, Math.round((v1 - v0) * 7), 2, { jitter: 14 }); };
      planks(.05, .05, 2.95, 2.95);
      lift(() => {
        box(.35, .35, 1.75, 1.5, 0, 24, age ? bodyOf(age) : "planks"); door("left", .85, 1.25, 1.5, 17); windowAt("right", .7, 1.05, 1.75, 9, 17);
        gable(.35, .35, 1.75, 1.5, 24, 22, "u", roofOf(age));
        if (age > 1) turret(2.5, .5, .2, 0, 48, baseOf(age), roofOf(age));
        // The crane with a bale on its rope.
        post(2.35, 2.35, 0, 40, 3.4); line([at(2.35, 2.35, 37), at(2.95, 2.75, 50)], css(BEAM), 2.6); line([at(2.35, 2.35, 22), at(2.7, 2.58, 44)], css(BEAM, 10), 1.6); line([at(2.95, 2.75, 50), at(2.95, 2.75, 22)], "#d9c9a0", .9); const [x, y] = at(2.95, 2.75, 22); shape([[x - 5, y], [x + 5, y], [x + 5, y + 8], [x - 5, y + 8]], "#c9b58a"); line([[x - 5, y + 4], [x + 5, y + 4]], "#7d5a36", .8);
        barrel(.5, 2.1); barrel(.68, 2.1); barrel(.58, 2.32); crate(1.3, 2.35); crate(1.55, 2.35); crate(1.42, 2.35, .16, 7);
        // A net that dries between two posts, and a box of fish.
        post(2.3, 1.05, 0, 17, 1.6); post(2.3, 1.75, 0, 17, 1.6); const net = [at(2.3, 1.75, 16), at(2.3, 1.05, 16), at(2.3, 1.1, 4), at(2.3, 1.7, 4)]; for (let i = 0; i <= 6; i++) { line([inside(net, i / 6, 0), inside(net, i / 6, 1)], "rgb(222 208 170 / .75)", .6); line([inside(net, 0, i / 6), inside(net, 1, i / 6)], "rgb(222 208 170 / .75)", .6); }
        for (let i = 0; i < 7; i++) { const [fx, fy] = at(1.9 + i % 4 * .09, 2.5 + (i > 3 ? .12 : 0), 3); g.fillStyle = i % 2 ? "#b8cad2" : "#93a9b4"; g.beginPath(); g.ellipse(fx, fy, 3.2, 1.3, .4, 0, 7); g.fill(); }
      });
      return { flags: [at(1.8, .92, floor + 46)], height: 66 };
    },
    BLACKSMITH(age) {
      const roof = roofOf(age);
      yard(3, [112, 100, 86]); shadow(.3, .3, 1.7, 1.7, 50);
      box(.3, .3, 1.7, 1.6, 0, 28, age ? age > 2 ? bodyOf(age) : "stone" : "logs"); windowAt("left", .55, .85, 1.6, 12, 22); door("left", 1.1, 1.42, 1.6, 20);
      box(.55, .45, 1.05, .95, 28, 74, age > 2 ? "brick" : "stone"); top(.55, .45, 1.05, .95, 74, [40, 32, 28]); gable(.3, .3, 1.7, 1.6, 28, 28, "u", roof);
      for (const [u, v] of [[1.8, .5], [2.7, .5], [2.7, 1.6], [1.8, 1.6]]) post(u, v, 0, 22, 2);
      // The open part with the fire, the anvil and the water.
      box(1.85, .5, 2.3, .8, 0, 10, "stone"); const [fx, fy] = at(2.08, .8, 10); g.fillStyle = "#e2641e"; g.beginPath(); g.ellipse(fx, fy, 8, 3.4, 0, 0, 7); g.fill(); g.fillStyle = "#ffd873"; g.beginPath(); g.ellipse(fx, fy, 4, 1.7, 0, 0, 7); g.fill();
      const [ax, ay] = at(2.3, 1.35); g.fillStyle = "#5c4028"; g.fillRect(ax - 4, ay - 6, 8, 6); shape([[ax - 9, ay - 12], [ax + 6, ay - 12], [ax + 6, ay - 8], [ax + 3, ay - 6], [ax - 3, ay - 6], [ax - 4, ay - 9]], "#565b62"); line([[ax - 9, ay - 12], [ax + 6, ay - 12]], "#9aa0a6", 1.1);
      roofArea([at(1.62, .35, 34), at(2.9, .35, 34), at(2.92, 1.72, 20), at(1.6, 1.72, 20)], roof, 1.3, 1); line([at(1.6, 1.72, 20), at(2.92, 1.72, 20)], css(BEAM), 1.8);
      barrel(.45, 2); barrel(.62, 2.1); logs(.9, 2.2, "u", 2); line([at(2, 2.3, 11), at(2.7, 2.3, 11)], css(BEAM), 1.8); post(2, 2.3, 0, 12, 1.8); post(2.7, 2.3, 0, 12, 1.8);
      for (let i = 0; i < 4; i++) { const u = 2.08 + i * .16; line([at(u, 2.38), at(u, 2.28, 17)], "#c3c8cc", 1.7); line([at(u - .03, 2.36, 4), at(u + .05, 2.36, 4)], "#b48a3a", 1.3); }
      return { smoke: [at(.8, .7, 78)], fire: [[fx, fy - 1]], height: 84 };
    },
    CASTLE(age) {
      const body = age > 2 ? bodyOf(age) : "stone", roof = age > 2 ? roofOf(age) : null;
      yard(4, [140, 128, 106]); shadow(.4, .4, 3.6, 3.6, 90);
      turret(.6, .6, .46, 0, 96, body, roof);
      box(.6, .45, 3.4, .75, 0, 54, body); box(.45, .6, .75, 3.4, 0, 54, body);
      // The keep in the middle.
      box(1.05, 1.05, 2.55, 2.55, 0, 104, body); for (const u of [1.35, 1.95]) windowAt("left", u, u + .2, 2.55, 74, 90); for (const v of [1.35, 1.95]) windowAt("right", v, v + .2, 2.55, 74, 90);
      top(1.05, 1.05, 2.55, 2.55, 104, [128, 122, 110]); battlements(1.05, 1.05, 2.55, 2.55, 104);
      if (roof) pyramid(1.3, 1.3, 2.3, 2.3, 106, 34, roof, .05);
      turret(3.4, .6, .46, 0, 82, body, roof); turret(.6, 3.4, .46, 0, 82, body, roof);
      box(.75, 3.15, 3.3, 3.45, 0, 48, body); top(.75, 3.15, 3.3, 3.45, 48, [150, 143, 128]); box(3.15, .75, 3.45, 3.3, 0, 48, body); top(3.15, .75, 3.45, 3.3, 48, [140, 133, 118]);
      for (let i = 0; i < 8; i++) { const u = .95 + i * .27; box(u, 3.36, u + .14, 3.45, 48, 54, body); box(3.36, u, 3.45, u + .14, 48, 54, body); }
      // The gate.
      const gate = wallLeft(1.65, 2.35, 3.46, 0, 30), arch = inside(gate, .5, -.2); shape([gate[0], arch, gate[1], gate[2], gate[3]], "#1d1510"); for (let i = 1; i < 6; i++) line([inside(gate, i / 6, 0), inside(gate, i / 6, 1)], "#6a5a48", 1.1); for (const t of [.25, .55, .85]) line([inside(gate, 0, t), inside(gate, 1, t)], "#6a5a48", 1.1);
      shape(wallRight(3.46, 1.5, 1.62, 18, 34), "#1d1510"); shape(wallRight(3.46, 2.3, 2.42, 18, 34), "#1d1510");
      turret(3.4, 3.4, .5, 0, 74, body, roof);
      return { flags: [at(1.8, 1.8, roof ? 146 : 110), at(3.4, 3.4, roof ? 122 : 78)], height: 158 };
    },
    CHURCH(age) {
      const body = age > 2 ? bodyOf(age) : "stone", roof = roofOf(age);
      yard(3, [128, 132, 88], .6); shadow(.4, .6, 2.7, 1.9, 74);
      box(.35, .75, 1.15, 1.65, 0, 84, body); glass("left", .62, .88, 1.65, 54, 72); glass("right", 1.05, 1.32, 1.15, 62, 76);
      pyramid(.35, .75, 1.15, 1.65, 84, 52, roof, .08);
      box(1.15, .65, 2.75, 1.85, 0, 34, body); for (const u of [1.35, 1.8, 2.25]) glass("left", u, u + .24, 1.85, 11, 26);
      for (const u of [1.28, 1.72, 2.17, 2.62]) box(u - .05, 1.85, u + .05, 1.98, 0, 25, body);
      const rose = at(2.76, 1.25, 38); door("right", 1.05, 1.45, 2.75, 22); gable(1.15, .65, 2.75, 1.85, 34, 40, "u", roof, "plaster", .12);
      g.fillStyle = "#2a2018"; g.beginPath(); g.ellipse(...rose, 5, 7, 0, 0, 7); g.fill(); g.fillStyle = "#c9853a"; g.beginPath(); g.ellipse(...rose, 3.6, 5.4, 0, 0, 7); g.fill(); line([[rose[0], rose[1] - 6], [rose[0], rose[1] + 6]], "#2a2018", 1); line([[rose[0] - 4, rose[1]], [rose[0] + 4, rose[1]]], "#2a2018", 1);
      const [cx, cy] = at(.75, 1.2, 136); line([[cx, cy + 2], [cx, cy - 13]], "#e8c766", 1.8); line([[cx - 4, cy - 8], [cx + 4, cy - 8]], "#e8c766", 1.8);
      for (const [u, v] of [[.6, 2.4], [.95, 2.5], [1.3, 2.4]]) { const [x, y] = at(u, v); shape([[x - 3, y], [x - 3, y - 6], [x, y - 8.4], [x + 3, y - 6], [x + 3, y]], "#a7a69e"); shape([[x, y - 8.4], [x + 3, y - 6], [x + 3, y], [x + 1, y]], "#7d7c74"); }
      return { height: 158 };
    },
    SIEGE_WORKSHOP(age) {
      const roof = roofOf(age);
      yard(3, [132, 112, 80]); shadow(.3, .3, 2.7, 1.4, 60);
      box(.3, .3, 2.7, 1.4, 0, 38, "planks"); shape(wallLeft(.7, 1.6, 1.4, 0, 30), "#241810"); line([at(.7, 1.4, 30), at(1.6, 1.4, 30)], css(BEAM), 2.4); windowAt("left", 2, 2.3, 1.4, 16, 28); windowAt("right", .7, 1, 2.7, 16, 28);
      gable(.3, .3, 2.7, 1.4, 38, 34, "u", roof);
      // A machine that is not ready, and a crane.
      const [x, y] = at(1.1, 2.15); line([[x - 16, y - 7], [x + 14, y - 7]], css(BEAM), 3.4); line([[x - 10, y - 7], [x + 2, y - 24], [x + 9, y - 7]], css(WOOD, 10), 2.6); line([[x - 8, y - 2], [x + 14, y - 30]], css(PLANK), 2.6); for (const w of [-11, 9]) { g.strokeStyle = css(BEAM, -14); g.lineWidth = 2; g.beginPath(); g.arc(x + w, y - 3, 5, 0, 7); g.stroke(); line([[x + w - 5, y - 3], [x + w + 5, y - 3]], css(BEAM), 1); line([[x + w, y - 8], [x + w, y + 2]], css(BEAM), 1); }
      post(2.5, 1.9, 0, 52, 3); line([at(2.5, 1.9, 52), at(1.7, 1.9, 46)], css(BEAM), 2.6); line([at(1.7, 1.9, 46), at(1.7, 1.9, 22)], "#cbb98a", .9); crate(1.62, 1.82, .16, 15);
      logs(2.05, 2.35, "u", 3); for (const [u, v] of [[.4, 2.3], [.52, 2.5], [.7, 2.62]]) { const [a, b] = at(u, v); g.fillStyle = "#8b8a84"; g.beginPath(); g.arc(a, b - 4, 4.6, 0, 7); g.fill(); g.fillStyle = "#c0beb4"; g.beginPath(); g.arc(a - 1.4, b - 5.6, 1.8, 0, 7); g.fill(); }
      return { flags: [at(2.72, .85, 74)], height: 84 };
    },
    MONUMENT() {
      yard(4, [188, 178, 154], .9); shadow(.7, .7, 3.3, 3.3, 120);
      for (let i = 0; i < 4; i++) { const k = .3 + i * .22; box(k, k, 4 - k, 4 - k, i * 6, i * 6 + 6, "marble"); top(k, k, 4 - k, 4 - k, i * 6 + 6, dark(MARBLE, 1.03)); }
      for (const [u, v] of [[1.1, 1.1], [2.9, 1.1], [1.1, 2.9]]) turret(u, v, .16, 24, 70, "marble", "gilt");
      box(1.35, 1.35, 2.65, 2.65, 24, 72, "marble"); glass("left", 1.6, 1.85, 2.65, 38, 62); glass("left", 2.15, 2.4, 2.65, 38, 62); glass("right", 1.6, 1.85, 2.65, 38, 62); glass("right", 2.15, 2.4, 2.65, 38, 62);
      turret(2, 2, .74, 72, 86, "marble"); const [x, y] = at(2, 2, 86), dome = g.createRadialGradient(x - 11, y - 26, 3, x, y - 8, 42); dome.addColorStop(0, "#fff1b8"); dome.addColorStop(.35, "#e6bb55"); dome.addColorStop(1, "#8a6424");
      g.fillStyle = dome; g.beginPath(); g.moveTo(x - 31, y); g.bezierCurveTo(x - 33, y - 34, x - 12, y - 44, x, y - 50); g.bezierCurveTo(x + 12, y - 44, x + 33, y - 34, x + 31, y); g.ellipse(x, y, 31, 15, 0, 0, Math.PI); g.fill();
      for (const k of [-.6, -.2, .2, .6]) { g.strokeStyle = "rgb(110 78 24 / .5)"; g.lineWidth = 1; g.beginPath(); g.moveTo(x + k * 31, y + 11 * Math.sqrt(1 - k * k)); g.quadraticCurveTo(x + k * 32, y - 32, x, y - 50); g.stroke(); }
      knob([x, y - 50]); turret(2.9, 2.9, .16, 24, 70, "marble", "gilt");
      return { flags: [at(.45, 3.55, 26), at(3.55, 3.55, 26)], height: 152 };
    },
    // The buildings that only one people has.
    VILLAGE_GREEN(age) {
      yard(3, [112, 128, 66], .9); shadow(.25, .3, 1.5, 1.25, 38);
      box(.25, .3, 1.5, 1.2, 0, 24, bodyOf(age)); door("left", .7, 1, 1.2, 18); windowAt("left", 1.15, 1.35, 1.2, 10, 19); windowAt("right", .6, .85, 1.5, 10, 19); gable(.25, .3, 1.5, 1.2, 24, 26, "u", roofOf(age));
      // An old tree with a bench, and a pole with ribbons for the dance.
      const [tx, ty] = at(2.35, .75); g.fillStyle = "rgb(20 24 8 / .3)"; g.beginPath(); g.ellipse(tx + 12, ty + 2, 30, 13, 0, 0, 7); g.fill(); line([[tx, ty], [tx, ty - 26]], "#4a3320", 7); line([[tx - 2, ty], [tx - 1, ty - 24]], "#7d5b3a", 2); leaves(tx + 11, ty - 38, 17, [72, 98, 38], 18); leaves(tx - 12, ty - 40, 17, [80, 108, 42], 18); leaves(tx, ty - 54, 19, [88, 116, 46], 22);
      const [px, py] = at(1.75, 2.2); line([[px, py], [px, py - 50]], "#e8dcc0", 2.6); for (let i = 0; i < 8; i++) { const a = i * .785, x = px + Math.cos(a) * 25, y = py + Math.sin(a) * 12; g.beginPath(); g.moveTo(px, py - 48); g.quadraticCurveTo(px + Math.cos(a) * 7, py - 22, x, y - 5); g.strokeStyle = ["#d8b25c", "#a9443a", "#efe6d0", "#6d8f3c"][i % 4]; g.lineWidth = 1.5; g.stroke(); } g.fillStyle = "#6d9a3c"; g.beginPath(); g.ellipse(px, py - 47, 7, 3.6, 0, 0, 7); g.fill();
      const [wx, wy] = at(.75, 2.1); g.fillStyle = css(STONE, -26); g.beginPath(); g.ellipse(wx, wy, 11, 5.6, 0, 0, 7); g.fill(); g.fillRect(wx - 11, wy - 8, 22, 8); g.fillStyle = css(STONE, 14); g.beginPath(); g.ellipse(wx, wy - 8, 11, 5.6, 0, 0, 7); g.fill(); g.fillStyle = "#1c3038"; g.beginPath(); g.ellipse(wx, wy - 8, 8, 3.8, 0, 0, 7); g.fill(); for (const s of [-9, 9]) line([[wx + s, wy - 8], [wx + s, wy - 25]], css(BEAM), 2); shape([[wx - 14, wy - 23], [wx, wy - 33], [wx + 14, wy - 23]], css(THATCH, -14));
      fence([[.05, 2.92], [2.92, 2.92], [2.92, 1.5]]); sack(1.65, 1.1); barrel(.4, 1.45);
      return { flags: [at(1.44, .75, 48)], smoke: [at(.5, .75, 50)], height: 74 };
    },
    MEAD_HALL(age) {
      const roof = roofOf(age);
      yard(3, [122, 108, 82]); shadow(.3, .5, 2.7, 2, 64);
      box(.3, .5, 2.7, 2, 0, 6, "stone"); box(.38, .56, 2.62, 1.94, 6, 26, age > 2 ? bodyOf(age) : "logs"); door("left", 1.25, 1.75, 1.94, 25);
      for (const u of [.55, .82, 2.05, 2.32]) { const [x, y] = at(u, 1.97, 17); g.fillStyle = "#3a2616"; g.beginPath(); g.ellipse(x, y, 5, 6, 0, 0, 7); g.fill(); g.fillStyle = u < 1 ? "#b8893a" : "#7d8a8f"; g.beginPath(); g.ellipse(x, y, 3.9, 4.8, 0, 0, 7); g.fill(); line([[x, y - 5], [x, y + 5]], "#efe4c8", 1); }
      gable(.38, .56, 2.62, 1.94, 26, 56, "u", roof, "planks", .26);
      // Heads of dragons at both ends of the roof.
      for (const [u, k] of [[.12, -1], [2.88, 1]]) { const [x, y] = at(u, 1.25, 80); g.beginPath(); g.moveTo(x, y + 4); g.quadraticCurveTo(x + k * 11, y - 5, x + k * 6, y - 19); g.quadraticCurveTo(x + k * 9, y - 25, x + k * 17, y - 20); g.strokeStyle = css(BEAM, 8); g.lineWidth = 4; g.lineCap = "round"; g.stroke(); line([[x + k * 7, y - 22], [x + k * 2, y - 27]], css(BEAM, 26), 2); g.fillStyle = "#ffb63a"; g.fillRect(x + k * 9 - 1, y - 23, 2, 2); }
      const [x, y] = at(1.5, 2.55); for (let i = 0; i < 8; i++) { g.fillStyle = css(STONE, -random() * 40); g.beginPath(); g.arc(x + Math.cos(i * .785) * 11, y + Math.sin(i * .785) * 5.4, 2.6, 0, 7); g.fill(); } line([[x - 7, y], [x + 7, y - 3]], "#3a2616", 3); line([[x - 6, y - 3], [x + 7, y]], "#3a2616", 3);
      barrel(.45, 2.35); barrel(.62, 2.45); barrel(.52, 2.62); logs(2.2, 2.5, "u", 2);
      return { flags: [at(1.5, 1.98, 60)], smoke: [at(1.1, 1.25, 86)], fire: [[x, y - 3]], height: 108 };
    },
    TOURNEY_GROUND(age) {
      yard(3, [186, 160, 110], .95); shadow(.25, .2, 2.75, .85, 40);
      // The stand with its striped roof.
      box(.25, .25, 2.75, .85, 0, 12, age > 2 ? bodyOf(age) : "planks"); box(.25, .25, 2.75, .55, 12, 21, "planks"); for (const u of [.28, 1.1, 1.92, 2.72]) post(u, .85, 12, 42, 2);
      for (let i = 0; i < 9; i++) { const [x, y] = at(.5 + i * .26, .68, 14); g.fillStyle = ["#8a5a3a", "#d8c39c", "#6d8a3c", "#a87a3a"][i % 4]; g.fillRect(x - 2.4, y - 7, 4.8, 7); g.fillStyle = "#d9a877"; g.beginPath(); g.arc(x, y - 9, 2.2, 0, 7); g.fill(); }
      const cloth = [at(.15, .2, 56), at(2.85, .2, 56), at(2.88, .98, 40), at(.12, .98, 40)]; for (let i = 0; i < 12; i++) shape(part(cloth, i / 12, 0, (i + 1) / 12, 1), i % 2 ? "#efe4c8" : "#c98a35"); for (let i = 0; i < 12; i++) { const a = inside(cloth, i / 12, 1), b = inside(cloth, (i + 1) / 12, 1); shape([a, b, [(a[0] + b[0]) / 2, (a[1] + b[1]) / 2 + 6]], i % 2 ? "#d9cba8" : "#a86f26"); }
      // The fence between the two riders, and the lances.
      for (const u of [.45, 1.15, 1.85, 2.55]) post(u, 1.95, 0, 14, 2.4); shape(wallLeft(.4, 2.6, 1.95, 5, 13), "#efe4c8"); for (let i = 0; i < 11; i += 2) shape(wallLeft(.4 + i * .2, .6 + i * .2, 1.95, 5, 13), "#a9443a");
      line([at(.3, 2.55, 10), at(1.05, 2.55, 10)], css(BEAM), 2); post(.3, 2.55, 0, 12, 2); post(1.05, 2.55, 0, 12, 2); for (let i = 0; i < 4; i++) { const u = .42 + i * .16; line([at(u, 2.64), at(u, 2.5, 40)], ["#d8b25c", "#efe4c8"][i % 2], 1.8); }
      const [x, y] = at(2.35, 2.55); line([[x, y], [x, y - 22]], css(BEAM), 2.4); line([[x - 12, y - 19], [x + 10, y - 19]], css(BEAM), 2); g.fillStyle = "#a9443a"; g.beginPath(); g.ellipse(x - 12, y - 16, 4, 5.4, 0, 0, 7); g.fill(); g.fillStyle = "#c8a95e"; g.beginPath(); g.arc(x + 10, y - 13, 3.6, 0, 7); g.fill();
      return { flags: [at(.2, .22, 58), at(2.8, .22, 58)], height: 82 };
    },
    GREAT_OAK(age) {
      yard(3, [104, 118, 62], .9);
      const [x, y] = at(1.4, 1.4); g.fillStyle = "rgb(16 22 6 / .36)"; g.beginPath(); g.ellipse(x + 26, y + 6, 74, 32, 0, 0, 7); g.fill();
      for (const [a, b] of [[-34, 11], [-14, 18], [18, 17], [36, 8]]) { g.beginPath(); g.moveTo(x + a * .4, y - 18); g.quadraticCurveTo(x + a * .5, y, x + a, y + b); g.strokeStyle = "#4a3320"; g.lineWidth = 9; g.lineCap = "round"; g.stroke(); }
      const bark = g.createLinearGradient(x - 19, 0, x + 19, 0); bark.addColorStop(0, "#8a6540"); bark.addColorStop(.55, "#64452a"); bark.addColorStop(1, "#38261a"); shape([[x - 23, y + 5], [x - 15, y - 34], [x - 17, y - 76], [x + 17, y - 76], [x + 15, y - 34], [x + 23, y + 5]], bark); for (let i = 0; i < 9; i++) line([[x - 14 + i * 3.5, y], [x - 12 + i * 3, y - 72]], "rgb(40 26 14 / .45)", 1);
      shape([[x - 8, y + 5], [x - 8, y - 13], [x, y - 20], [x + 8, y - 13], [x + 8, y + 5]], "#1f140b"); g.fillStyle = "#ffcf6a"; g.fillRect(x - 3, y - 43, 7, 8);
      line([[x - 12, y - 58], [x - 46, y - 84]], "#4a3320", 7); line([[x + 12, y - 58], [x + 46, y - 86]], "#4a3320", 7);
      const green = [70, 98, 40]; leaves(x - 44, y - 92, 28, dark(green, .86), 24); leaves(x + 44, y - 94, 29, dark(green, .82), 24); leaves(x, y - 112, 36, green, 34); leaves(x - 22, y - 122, 23, dark(green, 1.08), 20);
      // A floor for the archers around the tree, with a small house and a rope ladder.
      const deck = y - 57; g.fillStyle = css(BEAM); g.beginPath(); g.ellipse(x, deck + 5, 42, 16, 0, 0, 7); g.fill(); g.fillStyle = css(PLANK, 10); g.beginPath(); g.ellipse(x, deck, 42, 16, 0, 0, 7); g.fill(); for (let i = -3; i < 4; i++) line([[x + i * 11, deck - 13], [x + i * 11 + 3, deck + 13]], css(PLANK, -36), .8); shape([[x - 17, deck + 3], [x - 15, deck - 20], [x + 17, deck - 20], [x + 15, deck + 3]], bark);
      for (let i = 0; i <= 9; i++) { const a = i / 9 * Math.PI, px = x + Math.cos(a) * 41, py = deck + Math.sin(a) * 15; line([[px, py], [px, py - 11]], css(BEAM, 12), 1.8); } g.beginPath(); g.ellipse(x, deck - 10, 41, 15, 0, 0, Math.PI); g.strokeStyle = css(PLANK, 20); g.lineWidth = 1.8; g.stroke();
      for (const s of [22, 30]) line([[x + s, deck + 12], [x + s + 3, y + 14]], "#cbb98a", 1.1); for (let i = 0; i < 9; i++) line([[x + 22 + i * .3, deck + 16 + i * 6.4], [x + 30 + i * .3, deck + 16 + i * 6.4]], "#cbb98a", 1.1);
      for (const [u, v] of [[.4, 2.35], [2.45, 2.35]]) { const [a, b] = at(u, v); line([[a - 5, b + 1], [a, b - 18]], css(BEAM), 1.5); line([[a + 5, b + 1], [a, b - 18]], css(BEAM), 1.5); for (const [r, c] of [[8, "#d8c08a"], [5.6, "#b34a34"], [2.8, "#ead9ae"]]) { g.fillStyle = c; g.beginPath(); g.ellipse(a, b - 11, r * .86, r, 0, 0, 7); g.fill(); } }
      if (age > 1) for (const [a, b] of [[-50, -74], [49, -74], [-28, -92], [29, -96]]) { line([[x + a, y + b - 7], [x + a, y + b]], "#cbb98a", .8); g.fillStyle = "rgb(255 208 110 / .35)"; g.beginPath(); g.arc(x + a, y + b + 3, 7, 0, 7); g.fill(); g.fillStyle = "#ffdf8a"; g.fillRect(x + a - 2, y + b, 4, 6); }
      return { flags: [[x - 40, deck - 8], [x + 40, deck - 8]], height: 128 };
    },
    DEEP_FORGE(age) {
      yard(3, [104, 96, 88], .95); const rock = [122, 118, 114], [x, y] = at(1.15, 1.15);
      g.fillStyle = "rgb(16 14 10 / .36)"; g.beginPath(); g.ellipse(x + 22, y + 8, 78, 34, 0, 0, 7); g.fill();
      cliff(x, y + 14, 74, 92, rock);
      box(1, 1.75, 1.9, 2.1, 0, 46, bodyOf(Math.max(2, age))); shape(wallLeft(1.16, 1.74, 2.1, 0, 34), "#1c100a"); shape(wallLeft(1.24, 1.66, 2.1, 0, 27), "#7a2410"); shape(wallLeft(1.32, 1.58, 2.1, 0, 18), "#ff9a3a"); top(.96, 1.72, 1.94, 2.14, 46, dark(STONE, 1.1)); battlements(1, 1.75, 1.9, 2.1, 46);
      // Two chimneys come out of the rock.
      box(.45, .55, .8, .9, 58, 112, age > 2 ? "brick" : "stone"); box(1.25, .3, 1.55, .6, 52, 98, age > 2 ? "brick" : "stone");
      // Hot metal runs to the anvil.
      shape([at(1.38, 2.14), at(1.52, 2.14), at(1.62, 2.62), at(1.44, 2.62)], "#ff8a2e"); shape([at(1.43, 2.14), at(1.47, 2.14), at(1.55, 2.62), at(1.5, 2.62)], "#ffe08a");
      const [ax, ay] = at(2.25, 2.35); g.fillStyle = "#5c4028"; g.fillRect(ax - 5, ay - 7, 10, 7); shape([[ax - 11, ay - 14], [ax + 8, ay - 14], [ax + 7, ay - 9], [ax + 3, ay - 7], [ax - 4, ay - 7], [ax - 5, ay - 10]], "#565b62"); line([[ax - 11, ay - 14], [ax + 8, ay - 14]], "#b0b6bc", 1.4);
      for (const [u, v, c] of [[.4, 2.45, [240, 200, 80]], [.62, 2.6, [196, 198, 196]], [.42, 2.68, [240, 200, 80]]]) { const [px, py] = at(u, v); for (let i = 0; i < 6; i++) { const a = px + random() * 14 - 7, b = py - random() * 7; shape([[a - 3, b], [a, b - 4], [a + 3.4, b - .4], [a, b + 2.6]], css(c, random() * 40 - 30)); } }
      const heat = at(1.45, 2.1, 9); return { flags: [at(1.9, 2.1, 50)], smoke: [at(.62, .72, 116), at(1.4, .45, 102)], fire: [heat], height: 122 };
    },
    CARAVANSERAI(age) {
      const wallOf = age > 2 ? bodyOf(age) : "stone", sand = [206, 178, 126];
      yard(3, [200, 172, 118], .95); shadow(.25, .25, 2.75, 1, 44);
      // Low houses with flat roofs around a yard, and a tower with a dome.
      const house = (u0, v0, u1, v1, z) => { box(u0, v0, u1, v1, 0, z, wallOf); top(u0, v0, u1, v1, z, sand); };
      house(.25, .25, 2.75, .95, 30); house(.25, .95, .85, 2.6, 26);
      for (const u of [1.05, 1.5, 1.95, 2.4]) { const q = wallLeft(u, u + .3, .95, 0, 22), arch = inside(q, .5, -.22); shape([q[0], arch, q[1], q[2], q[3]], "#2c1c10"); } for (const v of [1.2, 1.65, 2.1]) { const q = wallRight(.85, v, v + .3, 0, 19), arch = inside(q, .5, -.22); shape([q[0], arch, q[1], q[2], q[3]], "#241609"); }
      for (let i = 0; i < 9; i++) { const u = .3 + i * .28; box(u, .88, u + .14, .95, 30, 36, wallOf); }
      turret(.6, .6, .34, 26, 62, wallOf); const [x, y] = at(.6, .6, 62), dome = g.createRadialGradient(x - 7, y - 15, 2, x, y - 6, 24); dome.addColorStop(0, "#c8efe6"); dome.addColorStop(.45, "#3f9c98"); dome.addColorStop(1, "#1d5558"); g.fillStyle = dome; g.beginPath(); g.moveTo(x - 15, y); g.bezierCurveTo(x - 18, y - 17, x - 5, y - 23, x, y - 30); g.bezierCurveTo(x + 5, y - 23, x + 18, y - 17, x + 15, y); g.ellipse(x, y, 15, 7, 0, 0, Math.PI); g.fill(); knob([x, y - 29]);
      // A palm, water, and the wares of the riders below a cloth.
      const [px, py] = at(1.35, 1.6); g.fillStyle = css(STONE, -20); g.beginPath(); g.ellipse(px + 20, py + 8, 21, 9.6, 0, 0, 7); g.fill(); g.fillStyle = "#3a93a8"; g.beginPath(); g.ellipse(px + 20, py + 6.4, 17, 7, 0, 0, 7); g.fill(); g.beginPath(); g.moveTo(px, py + 5); g.quadraticCurveTo(px + 6, py - 20, px + 1, py - 44); g.strokeStyle = "#7d5a36"; g.lineWidth = 4.4; g.stroke(); for (let i = 0; i < 9; i++) { const a = i * .7, ex = px + 1 + Math.cos(a) * 24, ey = py - 42 + Math.sin(a) * 10 + 7; g.beginPath(); g.moveTo(px + 1, py - 44); g.quadraticCurveTo(px + 1 + Math.cos(a) * 14, py - 57 + Math.sin(a) * 4, ex, ey); g.strokeStyle = i % 2 ? "#5d8a3c" : "#456e30"; g.lineWidth = 3.6; g.stroke(); }
      for (const [a, b] of [[1.9, 1.75], [2.75, 1.75], [1.9, 2.55], [2.75, 2.55]]) post(a, b, 0, b > 2 ? 18 : 26, 1.8); crate(2.05, 2.05); crate(2.3, 2); sack(2.55, 2.3); sack(2.1, 2.4, "#c98a4a"); const cloth = [at(1.82, 1.68, 30), at(2.83, 1.68, 30), at(2.86, 2.66, 18), at(1.8, 2.66, 18)]; for (let i = 0; i < 6; i++) shape(part(cloth, i / 6, 0, (i + 1) / 6, 1), i % 2 ? "#efe0bc" : "#c2703a");
      barrel(1.05, 2.5); barrel(1.22, 2.6);
      return { flags: [at(2.65, .4, 36)], height: 92 };
    },
    TENT() {
      yard(2, [120, 98, 66]); shadow(.3, .3, 1.7, 1.6, 34);
      const top0 = at(.35, 1, 38), top1 = at(1.7, 1, 38), hide = [150, 112, 74];
      shape([at(1.7, .3), at(1.7, 1.65), top1], css(dark(hide, .62))); shape([at(1.7, .8), at(1.7, 1.25), at(1.7, 1, 28)], "#1d140d");
      pieces([top0, top1, at(1.75, 1.7), at(.3, 1.7)], hide, 3, 5, { jitter: 18, gap: 1 });
      line([top0, top1], css(BEAM), 2); line([top1, at(1.7, .95, 46)], css(BEAM), 1.8); line([top1, at(1.75, 1.7)], css(hide, -50), 1.4);
      const [x, y] = at(1.78, 1.8); for (let i = 0; i < 6; i++) { g.fillStyle = css(STONE, -random() * 40); g.beginPath(); g.arc(x + Math.cos(i) * 5, y + Math.sin(i) * 2.6, 1.8, 0, 7); g.fill(); }
      line([[x - 4, y], [x + 4, y - 2]], "#3a2616", 1.8); line([[x - 3, y - 2], [x + 4, y]], "#3a2616", 1.8);
      return { fire: [[x, y - 2]], smoke: [[x, y - 12]], height: 50 };
    },
  };

  function canvasFor(width, height, ox, oy, scale = SCALE) {
    const canvas = document.createElement("canvas");
    canvas.width = Math.ceil(width * scale); canvas.height = Math.ceil(height * scale);
    const context = canvas.getContext("2d"); context.scale(scale, scale); context.translate(ox, oy);
    return [canvas, context];
  }

  const made = new Map();
  function once(key, make) { if (!made.has(key)) made.set(key, make()); return made.get(key); }

  /** The first tower: four posts, a floor and a fence of planks. */
  function woodTower() {
    yard(1, EARTH, .7); shadow(.18, .18, .82, .82, 74);
    const cross = (a, b) => { for (const [z0, z1] of [[2, 32], [32, 62]]) { line([at(...a, z0), at(...b, z1)], css(BEAM, 6), 2); line([at(...b, z0), at(...a, z1)], css(BEAM, 18), 2); } };
    post(.18, .18, 0, 66, 4); cross([.18, .18], [.82, .18]); cross([.18, .18], [.18, .82]);
    post(.82, .18, 0, 66, 4.4); post(.18, .82, 0, 66, 4.4); cross([.82, .18], [.82, .82]); cross([.18, .82], [.82, .82]); post(.82, .82, 0, 66, 4.8);
    for (let z = 4; z < 64; z += 6) line([at(.42, .86, z), at(.6, .86, z)], css(WOOD, 24), 1.5);
    line([at(.42, .86, 0), at(.42, .86, 66)], css(WOOD, 10), 1.6); line([at(.6, .86, 0), at(.6, .86, 66)], css(WOOD, 10), 1.6);
    box(.06, .06, .94, .94, 64, 70, "planks"); top(.06, .06, .94, .94, 80, dark(PLANK, .7)); box(.06, .06, .94, .94, 70, 80, "logs");
    for (const [u, v] of [[.94, .06], [.06, .94], [.94, .94]]) post(u, v, 64, 86, 3);
    return { flags: [at(.5, .5, 84)], height: 104 };
  }

  // --- Walls. A piece reaches from the middle of its tile to each neighbour that is a wall too, so all pieces hold together.

  /** The eight neighbours, from the back to the front of the picture. The place in this list is the bit in the mask of a piece. */
  const SIDES = [[-1, -1], [0, -1], [-1, 0], [1, -1], [-1, 1], [1, 0], [0, 1], [1, 1]];
  const WALL_LOOKS = [null, { material: "planks", tall: 30, half: .13, base: 7 }, { material: "stone", tall: 32, half: .17 }, { material: "brick", tall: 35, half: .18, base: 6 }, { material: "marble", tall: 38, half: .19, base: 5 }];
  const TOPS = { logs: dark(WOOD, 1.1), planks: dark(PLANK, 1.1), stone: [186, 180, 164], brick: [182, 126, 98], marble: [236, 232, 222] };

  /** A straight piece between two points on the ground, with the faces that the player sees. */
  function slab([u0, v0], [u1, v1], half, z0, z1, material) {
    const length = Math.hypot(u1 - u0, v1 - v0), nu = -(v1 - v0) / length * half, nv = (u1 - u0) / length * half;
    const corners = [[u0 + nu, v0 + nv], [u1 + nu, v1 + nv], [u1 - nu, v1 - nv], [u0 - nu, v0 - nv]], [mu, mv] = [(u0 + u1) / 2, (v0 + v1) / 2];
    const faces = corners.map((a, i) => { const b = corners[(i + 1) % 4], ou = (a[0] + b[0]) / 2 - mu, ov = (a[1] + b[1]) / 2 - mv, far = Math.hypot(ou, ov); return { a, b, out: (ou + ov) / far, right: (ou - ov) / far }; }).filter(f => f.out > .05).sort((a, b) => a.out - b.out);
    for (const { a, b, right } of faces) {
      const [p, q] = at(...a)[0] < at(...b)[0] ? [a, b] : [b, a];
      wall([at(...p, z1), at(...q, z1), at(...q, z0), at(...p, z0)], material, Math.hypot(a[0] - b[0], a[1] - b[1]), z1 - z0, 1 - Math.max(0, right + 1) * .14);
    }
    shape(corners.map(c => at(...c, z1)), css(TOPS[material] ?? TOPS.stone));
    line(corners.concat([corners[0]]).map(c => at(...c, z1)), "rgb(40 28 16 / .28)", .6);
  }
  const middle = [.5, .5], endOf = i => [.5 + SIDES[i][0] / 2, .5 + SIDES[i][1] / 2];
  /** Logs with a sharp end, from the back to the front. */
  function palisade(ends) {
    const logs = [[.5, .5]];
    for (const i of ends) { const [u, v] = endOf(i), n = SIDES[i][0] && SIDES[i][1] ? 5 : 4; for (let k = 1; k <= n; k++) logs.push([.5 + (u - .5) * (k - .25) / n, .5 + (v - .5) * (k - .25) / n]); }
    for (const [u, v] of logs.sort((a, b) => a[0] + a[1] - b[0] - b[1])) {
      const tall = 27 + random() * 5, [x, y] = at(u, v), wide = 3.1, light = g.createLinearGradient(x - wide, 0, x + wide, 0), tone = random() * 16 - 8;
      light.addColorStop(0, css(WOOD, 26 + tone)); light.addColorStop(.5, css(WOOD, tone)); light.addColorStop(1, css(WOOD, -40 + tone));
      g.fillStyle = light; g.beginPath(); g.moveTo(x - wide, y); g.lineTo(x - wide, y - tall); g.lineTo(x, y - tall - 6); g.lineTo(x + wide, y - tall); g.lineTo(x + wide, y); g.ellipse(x, y, wide, 1.5, 0, 0, Math.PI); g.fill();
      g.strokeStyle = css(BEAM, -20, .55); g.lineWidth = .6; g.stroke();
      for (const z of [9, 20]) line([[x - wide, y - z], [x + wide, y - z]], "rgb(196 172 118 / .8)", 1.3);
    }
  }
  function wallShadow(ends, tall) { for (const i of ends) { const [u, v] = endOf(i), k = tall / 75; shape([at(.5, .5), at(u, v), at(u + k, v - k * .25), at(.5 + k, .5 - k * .25)], "rgb(24 22 12 / .3)"); } }

  /** @param mask one bit for each neighbour in {@code SIDES} */
  function paintWall(age, mask) {
    const ends = SIDES.map((_, i) => i).filter(i => mask >> i & 1), look = WALL_LOOKS[age];
    wallShadow(ends, 32);
    if (!age) { palisade(ends); return { flags: [], height: 34 }; }
    const { material, tall, half, base } = look, thick = half + .06;
    const pillar = () => {
      slab([.5 - thick, .5], [.5 + thick, .5], thick, 0, tall + 5, material);
      if (age === 4) knob(at(.5, .5, tall + 5));
    };
    let isMiddleDone = false;
    for (const i of ends) {
      if (!isMiddleDone && SIDES[i][0] + SIDES[i][1] >= 0) { pillar(); isMiddleDone = true; }
      const end = endOf(i);
      if (base) slab(middle, end, half + .04, 0, base, "stone");
      slab(middle, end, half, base ?? 0, tall, material);
      if (age === 1) { line([at(...middle, tall + 1), at(...end, tall + 1)], css(BEAM), 3); continue; }
      const long = Math.hypot(end[0] - .5, end[1] - .5);
      for (let k = 0; k < 2; k++) { const a = (k + .5) / 2 + .02, b = a + .13 / long * .8, p = t => [.5 + (end[0] - .5) * t, .5 + (end[1] - .5) * t]; slab(p(a), p(Math.min(1, b)), half, tall, tall + 6, material); }
    }
    if (!isMiddleDone) pillar();
    return { flags: [], height: tall + 8 };
  }

  /** The wall of a gate goes to the two neighbours that are opposite, and the doors are between two towers. */
  function paintGate(age, mask, isOpen) {
    const pairs = [[2, 5], [1, 6], [3, 4], [0, 7]], [a, b] = pairs.find(([p, q]) => mask >> p & 1 && mask >> q & 1) ?? pairs.find(([p, q]) => mask >> p & 1 || mask >> q & 1) ?? pairs[0];
    const look = WALL_LOOKS[age] ?? { material: "logs", half: .14 }, { material, half } = look, from = endOf(a), to = endOf(b), tall = 46, p = t => [from[0] + (to[0] - from[0]) * t, from[1] + (to[1] - from[1]) * t], long = Math.hypot(to[0] - from[0], to[1] - from[1]);
    wallShadow([a, b], 44);
    const rest = SIDES.map((_, i) => i).filter(i => mask >> i & 1 && i !== a && i !== b);
    for (const i of rest) if (!age) palisade([i]); else slab(middle, endOf(i), half, 0, look.tall, material);
    const side = .17 / long, towers = [[0, side * 1.25], [1 - side * 1.25, 1]].sort((x, y) => p(x[0])[0] + p(x[0])[1] - p(y[0])[0] - p(y[0])[1]);
    const tower = ([s, t]) => { slab(p(s), p(t), half + .07, 0, tall, material); if (age > 1) slab(p(s), p((s + t) / 2), half + .07, tall, tall + 6, material); };
    tower(towers[0]);
    // The dark way through, the doors, and the beam above them.
    const n = [-(to[1] - from[1]) / long * half * .4, (to[0] - from[0]) / long * half * .4], front = n[0] + n[1] < 0 ? [-n[0], -n[1]] : n, q = (t, z) => at(p(t)[0] + front[0], p(t)[1] + front[1], z);
    const s0 = side, s1 = 1 - side, leaf = (x, y) => { const c = [q(x, 28), q(y, 28), q(y, 0), q(x, 0)]; shape(c, css(dark(WOOD, .9))); for (let i = 1; i < 4; i++) line([inside(c, i / 4, 0), inside(c, i / 4, 1)], css(BEAM, -14), .8); for (const z of [.22, .75]) line([inside(c, 0, z), inside(c, 1, z)], age ? "rgb(44 40 38 / .9)" : css(BEAM), 1.7); };
    if (Math.abs(q(s0, 0)[0] - q(s1, 0)[0]) > 3) {
      if (isOpen) { shape([q(s0, 28), q(s1, 28), q(s1, 0), q(s0, 0)], "rgb(34 24 15 / .55)"); const w = (s1 - s0) * .17; leaf(s0, s0 + w); leaf(s1 - w, s1); } else { leaf(s0, .5); leaf(.5, s1); }
    }
    slab(p(s0), p(s1), half, 28, 38, age ? material : "planks");
    tower(towers[1]);
    return { flags: [at(...p(.06), tall - 2), at(...p(.94), tall - 2)], height: 66 };
  }

  /** The picture of a piece of a wall or of a gate. */
  function barrier(name, age, mask, isOpen = false) {
    const step = styleOf(age);
    return once(`${name} ${step} ${mask} ${isOpen}`, () => {
      const width = 108, height = 116, x = -54, y = -80; style = step;
      const [canvas, context] = canvasFor(width, height, -x, -y);
      g = context; random = randomOf(name.length * 31 + mask * 7);
      return { canvas, x, y, width, height, extra: name === "GATE" ? paintGate(step, mask, isOpen) : paintWall(step, mask) };
    });
  }

  /** The picture of a building: {canvas, x, y, width, height} from the first corner of its area, and the places that move. */
  function building(name, age, look, size, isSnowy = false) {
    if (name === "WALL" || name === "GATE") return barrier(name, age, 1 << 2 | 1 << 5);
    const step = styleOf(age);
    return once(`${name} ${step} ${look % 2} ${isSnowy}`, () => {
      const width = size * 64 + 100, height = size * 32 + 200, x = -width / 2, y = -180; style = step;
      const [canvas, context] = canvasFor(width, height, -x, -y);
      g = context; random = randomOf(name.length * 31 + look % 2);
      isWhite = isSnowy;
      const extra = PLANS[name](step, look % 2);
      isWhite = false;
      return { canvas, x, y, width, height: height, extra };
    });
  }

  function leaves(x, y, radius, colour, count) {
    // From the dark ones below to the light ones on the side of the sun.
    for (let layer = 0; layer < 4; layer++) {
      for (let i = 0; i < count; i++) {
        const a = random() * 6.283, d = Math.sqrt(random()) * radius * (1 - layer * .13), r = radius * (.2 + random() * .14);
        const px = x + Math.cos(a) * d - layer * radius * .1, py = y + Math.sin(a) * d * .85 - layer * radius * .13;
        g.fillStyle = css(colour, -34 + layer * 19 + (random() - .5) * 16 - (px - x) / radius * 9); g.beginPath(); g.ellipse(px, py, r, r * .8, a, 0, 7); g.fill();
      }
    }
    for (let i = 0; i < count * 5; i++) {
      const a = random() * 6.283, d = Math.sqrt(random()) * radius, px = x + Math.cos(a) * d - 1, py = y + Math.sin(a) * d * .85 - radius * .18;
      g.fillStyle = css(colour, (random() - .35) * 60 - (px - x) / radius * 14, .75); g.fillRect(px, py, 1.3, .9);
    }
  }

  /** A rock of many flat parts, with its foot at (x, y). */
  function cliff(x, y, wide, tall, colour) {
    for (const [dx, k, w] of [[-.42, .62, .62], [.44, .56, .6], [0, 1, .78], [-.2, .5, .5], [.26, .4, .5]]) {
      const cx = x + dx * wide, h = tall * k, r = wide * w, n = 9, foot = Array.from({ length: n + 1 }, (_, i) => { const a = Math.PI * i / n; return [cx - Math.cos(a) * r, y - 4 + Math.sin(a) * r * .34]; });
      const ledge = foot.map(([px], i) => { const s = i / n * 2 - 1; return [cx + (px - cx) * (.6 + random() * .12), y - h * (.72 + random() * .2) * (1 - s * s * .34)]; });
      const crown = [cx - r * .08, y - h];
      for (let i = 0; i < n; i++) { const light = 34 - i / n * 84; shape([foot[i], foot[i + 1], ledge[i + 1], ledge[i]], css(colour, light + random() * 16 - 16)); shape([ledge[i], ledge[i + 1], crown], css(colour, light + 20 + random() * 12)); line([foot[i + 1], ledge[i + 1]], css(colour, light - 34, .5), .7); }
    }
  }
  /** A dark way into the ground, with a light deep inside. */
  function cave(x, y, wide, tall, light) {
    const path = k => { g.beginPath(); g.moveTo(x - wide * k, y); g.lineTo(x - wide * k * .92, y - tall * .55 * k); g.quadraticCurveTo(x, y - tall * 1.35 * k, x + wide * k * .92, y - tall * .55 * k); g.lineTo(x + wide * k, y); g.closePath(); };
    path(1); g.fillStyle = "#0e0906"; g.fill(); const glow = g.createRadialGradient(x, y - 3, 1, x, y - 3, tall * .8); glow.addColorStop(0, `rgb(${light} / .85)`); glow.addColorStop(1, `rgb(${light} / 0)`); path(.9); g.fillStyle = glow; g.fill();
  }

  const GROWTHS = {
    // The entrances of the dungeons.
    OLD_MINE() {
      g.fillStyle = "rgb(20 18 10 / .34)"; g.beginPath(); g.ellipse(8, 5, 50, 18, 0, 0, 7); g.fill(); cliff(0, 4, 40, 50, [136, 114, 86]); cave(0, 12, 13, 21, "255 170 70");
      line([[-15, 13], [-14, -14]], css(WOOD, 6), 4.6); line([[15, 13], [14, -14]], css(WOOD, -20), 4.6); line([[-19, -14], [19, -14]], css(WOOD, 18), 5.4); line([[-18, -16], [18, -16]], css(PLANK, 26), 1.4);
      for (const s of [-5, 5]) line([[s, 9], [s * 2.1 + 3, 20]], "#8f959b", 1.4); for (let i = 0; i < 3; i++) line([[-8 - i, 12 + i * 3], [10 + i * 2, 12 + i * 3]], css(BEAM), 2);
      line([[17, -13], [17, -8]], "#3a2616", 1); g.fillStyle = "rgb(255 196 96 / .4)"; g.beginPath(); g.arc(17, -5, 7, 0, 7); g.fill(); g.fillStyle = "#ffd873"; g.fillRect(15, -8, 4, 6);
      shape([[-37, 9], [-21, 9], [-23, 17], [-35, 17]], css(PLANK, -14)); for (let i = 0; i < 6; i++) { g.fillStyle = i % 2 ? "#e8c04a" : "#8b8a84"; g.beginPath(); g.arc(-34 + i * 2.2, 8 - i % 3, 2.6, 0, 7); g.fill(); } for (const x of [-33, -25]) { g.fillStyle = "#3a2616"; g.beginPath(); g.arc(x, 18, 2.8, 0, 7); g.fill(); }
    },
    CRYPT() {
      g.fillStyle = "rgb(16 20 12 / .36)"; g.beginPath(); g.ellipse(8, 6, 50, 19, 0, 0, 7); g.fill();
      g.save(); g.translate(0, -16); const kept = style; style = 2; box(-.05, -.05, 1.05, 1.05, 0, 5, "stone"); box(.08, .08, .92, .92, 5, 32, "stone"); gable(.08, .08, .92, .92, 32, 19, "v", "slate", "stone", .1);
      const gate = wallLeft(.32, .7, .92, 5, 26), arch = inside(gate, .5, -.24); shape([gate[0], arch, gate[1], gate[2], gate[3]], "#0b1210"); shape([inside(gate, .15, .3), inside(gate, .5, .1), inside(gate, .85, .3), inside(gate, .85, 1), inside(gate, .15, 1)], "rgb(120 236 176 / .45)"); for (const t of [.3, .55, .8]) line([inside(gate, t, 0), inside(gate, t, 1)], "#2a302c", 1.1);
      for (const u of [.14, .86]) { const [px, py] = at(u, .97, 5); line([[px, py], [px, py - 27]], "#c6c4b8", 3.6); line([[px + 1.2, py], [px + 1.2, py - 27]], "#8b8a84", 1.2); } g.restore(); style = kept;
      for (const [x, y] of [[-40, 6], [-33, 14], [36, 13], [43, 5]]) { shape([[x - 4, y], [x - 4, y - 9], [x, y - 12.6], [x + 4, y - 9], [x + 4, y]], "#a7a69e"); shape([[x, y - 12.6], [x + 4, y - 9], [x + 4, y], [x + 1.4, y]], "#74736c"); }
      line([[38, -4], [36, -30]], "#3f3428", 2.6); line([[36.6, -20], [46, -32]], "#3f3428", 1.6); line([[36, -28], [28, -38]], "#3f3428", 1.6); line([[41, -26], [40, -36]], "#3f3428", 1.1);
    },
    NEST() {
      g.fillStyle = "rgb(16 14 18 / .36)"; g.beginPath(); g.ellipse(8, 5, 50, 18, 0, 0, 7); g.fill(); cliff(0, 4, 40, 46, [104, 94, 110]); cave(0, 12, 17, 23, "190 110 236");
      const thread = "rgb(240 236 246 / .8)"; for (const a of [-2.7, -2.2, -1.6, -1, -.5]) line([[0, -2], [Math.cos(a) * 31, -2 + Math.sin(a) * 27]], thread, .8); for (const r of [.35, .6, .85]) line([-2.7, -2.2, -1.6, -1, -.5].map(a => [Math.cos(a) * 31 * r, -2 + Math.sin(a) * 27 * r]), thread, .7);
      for (const [x, y, s] of [[-34, 8, 1], [33, 10, 1.1], [24, -22, .7]]) { g.fillStyle = "#d8d2de"; g.beginPath(); g.ellipse(x, y - 6 * s, 5.4 * s, 9 * s, .2, 0, 7); g.fill(); for (let k = -2; k < 3; k++) line([[x - 5 * s, y - 6 * s + k * 3], [x + 5 * s, y - 5 * s + k * 3]], "rgb(120 108 134 / .7)", .7); }
      for (const [x, y] of [[-6, 2], [-2, .4], [3, .6], [7, 2.2]]) { g.fillStyle = "#ff6a4a"; g.beginPath(); g.arc(x, y, 1.3, 0, 7); g.fill(); }
    },
    TEMPLE() {
      g.fillStyle = "rgb(14 24 24 / .36)"; g.beginPath(); g.ellipse(8, 6, 54, 20, 0, 0, 7); g.fill();
      g.save(); g.translate(0, -16); for (let i = 0; i < 3; i++) { const k = -.32 + i * .15; box(k, k, 1 - k, 1 - k, i * 5, i * 5 + 5, "marble"); top(k, k, 1 - k, 1 - k, i * 5 + 5, [168, 184, 174]); }
      const [x, y] = at(.5, .5, 15); g.fillStyle = "#0c2a30"; g.beginPath(); g.ellipse(x, y, 24, 11.4, 0, 0, 7); g.fill(); const pool = g.createRadialGradient(x, y, 1, x, y, 22); pool.addColorStop(0, "#d8fff8"); pool.addColorStop(.4, "#4cc8c8"); pool.addColorStop(1, "rgb(30 120 130 / .5)"); g.fillStyle = pool; g.beginPath(); g.ellipse(x, y, 20, 9, 0, 0, 7); g.fill();
      for (const [u, v, tall] of [[.02, .02, 47], [.98, .02, 30], [.02, .98, 41], [.98, .98, 19]]) { const [px, py] = at(u, v, 13), shade = g.createLinearGradient(px - 5, 0, px + 5, 0); shade.addColorStop(0, "#e2e6d8"); shade.addColorStop(1, "#7f8f86"); g.fillStyle = shade; g.fillRect(px - 4.4, py - tall, 8.8, tall); g.fillStyle = "#cfd6c8"; g.fillRect(px - 6.4, py - tall - 4, 12.8, 4.4); g.fillRect(px - 6, py - 3, 12, 4); line([[px - 3, py - tall * .4], [px - 5, py - tall * .7], [px - 1, py - tall]], "#5d8a4c", 2); } g.restore();
    },
    VAULT() {
      g.fillStyle = "rgb(24 12 6 / .4)"; g.beginPath(); g.ellipse(8, 5, 54, 20, 0, 0, 7); g.fill(); cliff(0, 4, 43, 62, [104, 78, 70]); cave(0, 13, 19, 29, "255 96 30");
      for (const k of [-1, 1]) { g.beginPath(); g.moveTo(k * 20, -4); g.quadraticCurveTo(k * 40, -24, k * 24, -54); g.quadraticCurveTo(k * 28, -24, k * 11, -14); g.fillStyle = k < 0 ? "#e2d6b8" : "#b0a382"; g.fill(); }
      for (let i = 0; i < 5; i++) shape([[-14 + i * 6, -9 - (i === 2 ? 4 : i % 2 * 2)], [-9 + i * 6, -9 - (i === 2 ? 4 : i % 2 * 2)], [-11.5 + i * 6, 0]], "#efe6d0");
      for (let i = 0; i < 46; i++) { const a = random() * 6.28, r = Math.sqrt(random()); g.fillStyle = ["#ffe08a", "#e8b83a", "#c8952c"][i % 3]; g.beginPath(); g.ellipse(Math.cos(a) * r * 24, 15 + Math.sin(a) * r * 5 - (1 - r) * 4, 2, 1.1, 0, 0, 7); g.fill(); }
      line([[-34, -8], [-28, -18], [-31, -27]], "#ff8a3a", 1.6); line([[34, -4], [30, -14], [35, -24]], "#ff8a3a", 1.6);
    },
    TREE(look, season) {
      const tall = .85 + random() * .35;
      g.fillStyle = "rgb(20 24 8 / .3)"; g.beginPath(); g.ellipse(9, 1, 19 * tall, 8 * tall, -.12, 0, 7); g.fill();
      if (look % 3 === 2) {
        line([[0, 0], [0, -14]], "#4d3420", 4);
        const colour = [50, 82, 50];
        for (let level = 0; level < 6; level++) {
          const y = -8 - level * 9.5 * tall, w = (17 - level * 2.6) * tall;
          for (let i = 0; i < 44; i++) { const s = random() * 2 - 1, reach = Math.abs(s); line([[s * w * .4, y - 9 + reach * 4], [s * w, y + reach * 3 + random() * 3]], css(colour, -26 + (1 - s) * 16 + level * 3 + random() * 18), 1.5); }
        }
        line([[0, -62 * tall], [0, -68 * tall]], css(colour, 14), 1.4);
        return;
      }
      const colour = (season === "AUTUMN" ? [[178, 88, 32], [196, 142, 46], [158, 58, 34]][(look + (look / 3 | 0)) % 3] : season === "SPRING" ? [[232, 172, 190], [112, 140, 54], [92, 128, 48]][(look + (look / 3 | 0)) % 3] : [[72, 96, 38], [86, 104, 42]][look % 3]);
      line([[0, 1], [.5, -20 * tall]], "#4a3320", 5); line([[-1.4, 1], [-.8, -18 * tall]], "#7d5b3a", 1.4); line([[0, -14 * tall], [9, -26 * tall]], "#4a3320", 2.4); line([[0, -13 * tall], [-9, -25 * tall]], "#4a3320", 2.4);
      if (season === "WINTER") {
        // Only the branches are left, with snow on them.
        const branch = (x, y, a, long, wide) => { const ex = x + Math.cos(a) * long, ey = y + Math.sin(a) * long; line([[x, y], [ex, ey]], "#4a3626", wide); line([[x, y - wide * .45], [ex, ey - wide * .45]], "rgb(240 245 251 / .9)", wide * .5); if (long > 5) for (const d of [-.55 - random() * .25, .4 + random() * .3]) branch(ex, ey, a + d, long * .68, wide * .66); };
        for (const a of [-2.2, -1.57, -.95]) branch(0, -15 * tall, a, 13 * tall, 2.7);
        return;
      }
      leaves(8 * tall, -28 * tall, 12 * tall, dark(colour, .85), 14); leaves(-9 * tall, -29 * tall, 12.5 * tall, colour, 14); leaves(0, -40 * tall, 15 * tall, colour, 20);
    },
    BERRIES() {
      g.fillStyle = "rgb(20 24 8 / .3)"; g.beginPath(); g.ellipse(4, 1, 17, 7, 0, 0, 7); g.fill();
      leaves(7, -7, 9, [62, 94, 40], 12); leaves(-7, -7, 10, [70, 102, 44], 12); leaves(0, -11, 9, [76, 110, 46], 10);
      for (let i = 0; i < 26; i++) { const a = random() * 6.28, d = Math.sqrt(random()), x = Math.cos(a) * d * 15, y = -9 + Math.sin(a) * d * 7; g.fillStyle = "#7e1c2c"; g.beginPath(); g.arc(x, y, 1.6, 0, 7); g.fill(); g.fillStyle = "#e0566a"; g.beginPath(); g.arc(x - .4, y - .5, .7, 0, 7); g.fill(); }
    },
    GOLD() { rocks([126, 112, 88], [240, 200, 80]); },
    STONE() { rocks([150, 150, 146], [196, 198, 196]); },
    CHEST() {
      g.fillStyle = "rgb(20 16 8 / .34)"; g.beginPath(); g.ellipse(3, 1, 17, 7, 0, 0, 7); g.fill();
      const q = [[-13, -11], [2, -5], [2, 5], [-13, -1]], r = [[2, -5], [13, -10], [13, 0], [2, 5]];
      shape(q, "#8a5a2c"); shape(r, "#603c1c"); for (const t of [.33, .66]) line([inside(q, 0, t), inside(q, 1, t)], "#4a2e16", .8);
      shape([[-13, -11], [-11, -17], [4, -11.5], [2, -5]], "#a56e38"); shape([[-11, -17], [0, -21], [14, -15], [4, -11.5]], "#b98048"); shape([[4, -11.5], [14, -15], [13, -10], [2, -5]], "#6d4522");
      for (const s of [.16, .84]) { line([inside(q, s, 0), inside(q, s, 1)], "#e0b24a", 2); } line([[-13, -11], [2, -5], [13, -10]], "#e0b24a", 1.8); line([[2, -5], [2, 5]], "#c8952c", 1.6);
      g.fillStyle = "#ffe08a"; g.fillRect(-7.6, -9.6, 4.4, 5.4); g.fillStyle = "#4a2e16"; g.fillRect(-6, -7.8, 1.3, 2.4);
      for (const [x, y, s] of [[-12, -24, 2.6], [9, -25, 2], [16, -8, 1.6]]) { line([[x - s, y], [x + s, y]], "#fff0b0", .9); line([[x, y - s], [x, y + s]], "#fff0b0", .9); }
    },
    /** Fish near the top of the water. The map draws the one that jumps. */
    FISH() {
      g.fillStyle = "rgb(12 48 66 / .5)"; g.beginPath(); g.ellipse(0, 0, 24, 10, 0, 0, 7); g.fill();
      for (let i = 0; i < 9; i++) {
        const x = (random() - .5) * 34, y = (random() - .5) * 12, k = random() > .5 ? 1 : -1, light = random() > .45;
        g.fillStyle = light ? "rgb(176 206 214 / .9)" : "rgb(84 122 138 / .9)"; g.beginPath(); g.ellipse(x, y, 4.6, 1.6, k * .2, 0, 7); g.fill(); shape([[x - k * 4, y - k * .8], [x - k * 7.4, y - 2.6], [x - k * 7, y + 1.6]], light ? "rgb(176 206 214 / .9)" : "rgb(84 122 138 / .9)");
      }
      for (const [x, y, r] of [[-9, -3, 6], [10, 3, 5], [2, -5, 4]]) { g.strokeStyle = "rgb(232 244 246 / .7)"; g.lineWidth = 1; g.beginPath(); g.ellipse(x, y, r, r * .42, 0, 0, 7); g.stroke(); }
    },
    MEAT() {
      g.fillStyle = "rgb(20 16 8 / .3)"; g.beginPath(); g.ellipse(1, 0, 12, 5, 0, 0, 7); g.fill();
      g.fillStyle = "#9a6c42"; g.beginPath(); g.ellipse(0, -3, 10, 4.4, 0, 0, 7); g.fill(); g.fillStyle = "#b64a3c"; g.beginPath(); g.ellipse(2, -3, 5, 2.8, 0, 0, 7); g.fill();
      line([[0, -4.4], [4, -1.4]], "#ead9c0", .8); line([[2, -5], [6, -2]], "#ead9c0", .8); line([[-8, -4], [-13, 0]], "#7d5432", 1.6); line([[-7, -2], [-11, 2]], "#7d5432", 1.6);
      g.fillStyle = "#8a5e38"; g.beginPath(); g.ellipse(11, -3, 3.4, 2.4, .4, 0, 7); g.fill();
    },
  };
  function rocks(stone, vein) {
    g.fillStyle = "rgb(20 18 10 / .34)"; g.beginPath(); g.ellipse(5, 1, 25, 10, 0, 0, 7); g.fill();
    for (const [x, y, r] of [[9, -5, 13], [-9, -4, 14], [1, 3, 11], [-15, 3, 7], [17, 4, 7]]) {
      const n = 7, ring = Array.from({ length: n }, (_, i) => { const a = i / n * 6.283 + random() * .5, k = r * (.8 + random() * .35); return [x + Math.cos(a) * k, y + Math.sin(a) * k * .55 - r * .35]; });
      const peak = [x - r * .15 + random() * 3, y - r * 1.15];
      ring.forEach((p, i) => { const q = ring[(i + 1) % n], mid = (p[0] + q[0]) / 2 - x, low = (p[1] + q[1]) / 2 - y + r * .35; shape([peak, p, q], css(stone, -mid / r * 34 - low / r * 26 + (random() - .5) * 14)); });
      for (let i = 0; i < r * .9; i++) {
        const a = random() * 6.283, d = random() * .75, px = x + Math.cos(a) * d * r, py = y - r * .55 + Math.sin(a) * d * r * .55, s = 1 + random() * 1.9;
        shape([[px - s, py], [px, py - s * 1.1], [px + s, py - .2], [px + .2, py + s * .8]], css(vein, (random() - .5) * 50)); shape([[px - s, py], [px, py - s * 1.1], [px, py]], css(vein, 40));
      }
    }
  }

  const DENS = new Set(["OLD_MINE", "CRYPT", "NEST", "TEMPLE", "VAULT"]);

  /** The picture of a tree or a mine. Its place is the middle of the tile. */
  function growth(name, look, season = "") {
    const looks = name === "TREE" ? 9 : 3, isDen = DENS.has(name), isSnow = season === "SNOW" || season === "WINTER" && (look % looks) % 3 === 2;
    return once(`${name} ${look % looks} ${name === "TREE" ? season : ""}`, () => {
      const width = isDen ? 136 : 76, height = isDen ? 112 : 104, x = isDen ? -64 : -36, y = -84;
      const [canvas, context] = canvasFor(width, height, -x, -y);
      g = context; random = randomOf(look % looks * 7 + name.length);
      GROWTHS[name](look % looks, season);
      if (isSnow && name === "TREE") {
        g.globalCompositeOperation = "source-atop";
        for (let i = 0; i < 230; i++) { const a = random() * 6.283, d = Math.sqrt(random()) * 21; g.fillStyle = `rgb(238 243 250 / ${.35 + random() * .5})`; g.beginPath(); g.ellipse(Math.cos(a) * d - 3, -37 + Math.sin(a) * d * 1.2, 1.6 + random() * 2.6, .9 + random() * 1.1, -.3, 0, 7); g.fill(); }
        g.globalCompositeOperation = "source-over";
      }
      return { canvas, x, y, width, height };
    });
  }

  /** The large bow of a ballista tower, with its foot at (x, y). {@code back} is 1 right after a shot, and 0 when the next bolt is there. */
  function bow(g, x, y, a, back) {
    const p = (along, side) => [x + Math.cos(a) * along - Math.sin(a) * side, y + (Math.sin(a) * along + Math.cos(a) * side) * .7];
    const draw = (points, colour, w) => { g.beginPath(); points.forEach(([u, v], i) => i ? g.lineTo(u, v) : g.moveTo(u, v)); g.strokeStyle = colour; g.lineWidth = w; g.lineCap = g.lineJoin = "round"; g.stroke(); };
    draw([[x, y + 12], [x, y]], "#4a3320", 5); draw([p(-15 - back * 3, 0), p(17 - back * 3, 0)], "#6d4a2a", 5); draw([p(5, -21), p(12, -11), p(14, 0), p(12, 11), p(5, 21)], "#8a5a30", 3.4); draw([p(5, -21), p(-10 + back * 14, 0), p(5, 21)], "#e6dcc2", 1);
    if (!back) { draw([p(-10, 0), p(20, 0)], "#d8c9a0", 1.8); draw([p(17, -2.4), p(22, 0), p(17, 2.4)], "#c6cacf", 2); }
  }

  return { building, barrier, growth, bow, at, styleOf, SIDES, PLANS, kit: { yard, shadow, box, top, gable, turret, glass, door, windowAt, shape, line, css, dark, roofOf, bodyOf, baseOf, tones: { THATCH, TILES, COPPER, GILT }, get g() { return g; }, get isWhite() { return isWhite; } }, pen: { shape, line, inside, wallLeft, wallRight, box, roofArea, gable, pyramid, knob, turret, door, windowAt, yard, shadow, barrel, crate, sack, logs, fence, post, chimney, top, battlements, css, dark, roofOf, bodyOf, baseOf, random: () => random(), get g() { return g; }, get isWhite() { return isWhite; } } };
})();
