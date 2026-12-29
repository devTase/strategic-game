"use strict";
/* Trees, mines and buildings. Each one is painted one time on its own canvas, and the map then uses that picture. */
const Art = (() => {
  const SCALE = 2.5;
  const css = (c, light = 0, a = 1) => `rgb(${c[0] + light | 0} ${c[1] + light | 0} ${c[2] + light | 0} / ${a})`;
  const dark = (c, k) => c.map(v => v * k);
  const WOOD = [112, 78, 46], BEAM = [74, 50, 30], PLANK = [138, 102, 64], PLASTER = [214, 198, 162], STONE = [156, 150, 136];
  const THATCH = [176, 146, 84], TILES = [160, 86, 56], SLATE = [98, 104, 116], EARTH = [140, 116, 78];
  let g, random;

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
    if (material === "stone") pieces(q, tone(STONE), Math.max(2, Math.round(height / 4.5)), Math.max(2, Math.round(length * 5)), { jitter: 15 });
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
      const colour = material === "slate" ? SLATE : TILES;
      pieces(q, dark(colour, shade), Math.max(4, Math.round(long / 3.6)), Math.max(4, Math.round(length * 9)), { jitter: 17, gap: .5 });
    }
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
      line([q[0], q[1]], css(material === "thatch" ? dark(THATCH, .8) : material === "slate" ? SLATE : TILES, 18), 2.4);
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
      line([q[0], q[1]], css(material === "thatch" ? dark(THATCH, .8) : material === "slate" ? SLATE : TILES, 10), 2.4);
    }
  }

  function pyramid(u0, v0, u1, v1, z, height, material, over = .1) {
    const top = at((u0 + u1) / 2, (v0 + v1) / 2, z + height);
    const left = at(u0 - over, v1 + over, z), front = at(u1 + over, v1 + over, z), right = at(u1 + over, v0 - over, z);
    roofArea([top, top, front, left], material, u1 - u0, 1);
    roofArea([top, top, right, front], material, v1 - v0, .72);
    line([top, front], css(BEAM, 0, .7), 1.2);
  }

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

  // --- The buildings. {@code age} 0 has wood and straw, and 1 has stone and tiles. The result has places for things that move.
  const PLANS = {
    TOWN_CENTER(age) {
      const roof = age ? "tiles" : "thatch", body = age ? "plaster" : "logs";
      yard(4); shadow(.5, .5, 3, 2.9, 74); shadow(.4, 2.9, 3.5, 3.4, 20);
      // The tower at the back.
      box(.45, .45, 1.35, 1.35, 0, 92, age ? "stone" : "planks"); windowAt("left", .75, 1.02, 1.35, 70, 82); windowAt("right", .75, 1.02, 1.35, 70, 82);
      pyramid(.45, .45, 1.35, 1.35, 92, 34, roof, .16);
      // The hall.
      box(.95, .95, 3, 2.85, 0, 12, "stone"); box(.95, .95, 3, 2.85, 12, 46, body);
      windowAt("left", 1.25, 1.5, 2.85, 24, 36); windowAt("left", 2.45, 2.7, 2.85, 24, 36); door("left", 1.75, 2.2, 2.85, 25);
      windowAt("right", 1.3, 1.55, 3, 24, 36); windowAt("right", 2.2, 2.45, 3, 24, 36);
      gable(.95, .95, 3, 2.85, 46, 46, "u", roof, age ? "plaster" : "planks", .18);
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
      const roof = age ? look % 2 ? "tiles" : "slate" : "thatch", body = age ? "plaster" : look % 2 ? "logs" : "plaster";
      yard(2, EARTH, .6);
      if (look % 2) {
        shadow(.35, .4, 1.7, 1.55, 42); box(.35, .4, 1.7, 1.55, 0, 5, "stone"); box(.35, .4, 1.7, 1.55, 5, 24, body);
        door("left", .8, 1.08, 1.55, 17); windowAt("left", 1.25, 1.48, 1.55, 11, 19); windowAt("right", .8, 1.05, 1.7, 11, 19);
        chimney(.62, .72, 34, 58); gable(.35, .4, 1.7, 1.55, 24, 30, "u", roof, body === "logs" ? "planks" : "plaster");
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
      box(.45, .45, 1.45, 1.45, 0, 14, "stone"); box(.5, .5, 1.4, 1.4, 14, 50, age ? "plaster" : "planks");
      door("left", .8, 1.08, 1.45, 18); windowAt("right", .85, 1.08, 1.4, 30, 40);
      pyramid(.5, .5, 1.4, 1.4, 50, 24, age ? "tiles" : "thatch", .12);
      sack(1.72, .8); sack(1.78, .98, "#b89e6c"); sack(1.62, 1.7); sack(.6, 1.75);
      return { sails: at(.95, 1.47, 46), height: 80 };
    },
    LUMBER_CAMP(age) {
      yard(2); shadow(.3, .3, 1.6, .95, 28);
      box(.3, .25, 1.6, .42, 0, 24, "planks"); logs(.45, .55, "u", 3);
      for (const u of [.32, .95, 1.6]) post(u, 1.02, 0, 21);
      roofArea([at(.2, .25, 34), at(1.72, .25, 34), at(1.74, 1.15, 19), at(.18, 1.15, 19)], age ? "tiles" : "thatch", 1.5, 1);
      line([at(.18, 1.15, 19), at(1.74, 1.15, 19)], css(BEAM), 1.6);
      logs(.25, 1.4, "u", 3); logs(1.3, 1.25, "v", 2);
      const [x, y] = at(1.75, 1.75); g.fillStyle = "#6d4a2a"; g.fillRect(x - 4, y - 6, 8, 6); g.fillStyle = "#c9a06a"; g.beginPath(); g.ellipse(x, y - 6, 4, 2, 0, 0, 7); g.fill();
      line([[x + 1, y - 7], [x + 7, y - 16]], "#7a5632", 1.4); shape([[x - 2, y - 9], [x + 3, y - 6], [x + 1, y - 11]], "#b9bcc0");
      return { height: 44 };
    },
    MINING_CAMP(age) {
      yard(2, [128, 116, 98]); shadow(.3, .3, 1.35, 1.1, 34);
      box(.3, .3, 1.35, 1.15, 0, 22, "planks"); door("left", .65, 1, 1.15, 17); gable(.3, .3, 1.35, 1.15, 22, 20, "u", age ? "slate" : "thatch");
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
      const soil = [116, 86, 54];
      shape([at(.05, .05), at(2.95, .05), at(2.95, 2.95), at(.05, 2.95)], css(soil));
      for (let i = 0; i < 500; i++) { const [x, y] = at(.08 + random() * 2.84, .08 + random() * 2.84); g.fillStyle = css(soil, (random() - .5) * 40, .7); g.fillRect(x, y, 2.2, 1); }
      for (let r = 0; r < 12; r++) {
        const v = .2 + r * .238;
        line([at(.12, v + .06), at(2.88, v + .06)], css(soil, -30, .8), 1.8);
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
      const roof = age ? "tiles" : "thatch";
      yard(3); shadow(.3, .3, 2.7, 1.35, 52); shadow(.3, 1.3, 1.2, 2.6, 44);
      box(.3, .3, 2.7, 1.35, 0, 10, "stone"); box(.3, .3, 2.7, 1.35, 10, 32, age ? "stone" : "logs");
      windowAt("left", 1.75, 1.95, 1.35, 16, 25); windowAt("left", 2.25, 2.45, 1.35, 16, 25); windowAt("right", .7, .95, 2.7, 16, 25);
      gable(.3, .3, 2.7, 1.35, 32, 27, "u", roof);
      box(.3, 1.35, 1.25, 2.6, 0, 10, "stone"); box(.3, 1.35, 1.25, 2.6, 10, 30, age ? "stone" : "logs"); door("left", .6, .96, 2.6, 21); windowAt("right", 1.7, 1.95, 1.25, 14, 23);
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
      const roof = age ? "tiles" : "thatch";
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
      const roof = age ? "tiles" : "thatch";
      yard(3); shadow(.3, .3, 2.7, 1.5, 50);
      box(.3, .3, 2.7, 1.5, 0, 28, "planks");
      for (let i = 0; i < 4; i++) { const u = .45 + i * .56; shape(wallLeft(u, u + .38, 1.5, 0, 22), "#2a1d12"); shape(wallLeft(u, u + .38, 1.5, 0, 10), css(WOOD, i * 4)); line([at(u, 1.5, 10), at(u + .38, 1.5, 0)], css(BEAM), 1); }
      windowAt("right", .75, 1.05, 2.7, 13, 22); gable(.3, .3, 2.7, 1.5, 28, 32, "u", roof);
      for (const [u, v] of [[.4, 2.2], [.65, 2.35], [.45, 2.55]]) { const [x, y] = at(u, v); g.fillStyle = "rgb(20 16 8 / .3)"; g.beginPath(); g.ellipse(x + 3, y, 9, 4, 0, 0, 7); g.fill(); shape([[x - 8, y - 2], [x, y + 2], [x + 8, y - 2], [x + 8, y - 9], [x, y - 13], [x - 8, y - 9]], css(THATCH)); shape([[x, y + 2], [x + 8, y - 2], [x + 8, y - 9], [x, y - 5]], css(THATCH, -40)); }
      shape(wallLeft(1.4, 2.2, 2.15, 2, 7), css(PLANK, -8)); shape([at(1.4, 1.95, 7), at(2.2, 1.95, 7), at(2.2, 2.15, 7), at(1.4, 2.15, 7)], "#4d7d8c");
      fence([[.05, 1.7], [.05, 2.92], [2.92, 2.92], [2.92, 1.6]]);
      return { flags: [at(2.72, .9, 62)], height: 74 };
    },
    WATCH_TOWER() {
      yard(1, STONE, .6); shadow(.14, .14, .86, .86, 84);
      box(.1, .1, .9, .9, 0, 8, "stone"); box(.16, .16, .84, .84, 8, 70, "stone"); door("left", .4, .62, .9, 16);
      windowAt("left", .44, .56, .84, 38, 50); windowAt("right", .44, .56, .84, 38, 50);
      box(.06, .06, .94, .94, 70, 80, "stone"); top(.06, .06, .94, .94, 80, [128, 122, 110]); battlements(.06, .06, .94, .94, 80);
      return { flags: [at(.5, .5, 84)], height: 104 };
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

  /** The picture of a building: {canvas, x, y, width, height} from the first corner of its area, and the places that move. */
  function building(name, age, look, size) {
    return once(`${name} ${age} ${look % 2}`, () => {
      const width = size * 64 + 100, height = size * 32 + 170, x = -width / 2, y = -150;
      const [canvas, context] = canvasFor(width, height, -x, -y);
      g = context; random = randomOf(name.length * 31 + look % 2);
      const extra = PLANS[name](age, look % 2);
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

  const GROWTHS = {
    TREE(look) {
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
      const colour = [[72, 96, 38], [86, 104, 42]][look % 3];
      line([[0, 1], [.5, -20 * tall]], "#4a3320", 5); line([[-1.4, 1], [-.8, -18 * tall]], "#7d5b3a", 1.4); line([[0, -14 * tall], [9, -26 * tall]], "#4a3320", 2.4); line([[0, -13 * tall], [-9, -25 * tall]], "#4a3320", 2.4);
      leaves(8 * tall, -28 * tall, 12 * tall, dark(colour, .85), 14); leaves(-9 * tall, -29 * tall, 12.5 * tall, colour, 14); leaves(0, -40 * tall, 15 * tall, colour, 20);
    },
    BERRIES() {
      g.fillStyle = "rgb(20 24 8 / .3)"; g.beginPath(); g.ellipse(4, 1, 17, 7, 0, 0, 7); g.fill();
      leaves(7, -7, 9, [62, 94, 40], 12); leaves(-7, -7, 10, [70, 102, 44], 12); leaves(0, -11, 9, [76, 110, 46], 10);
      for (let i = 0; i < 26; i++) { const a = random() * 6.28, d = Math.sqrt(random()), x = Math.cos(a) * d * 15, y = -9 + Math.sin(a) * d * 7; g.fillStyle = "#7e1c2c"; g.beginPath(); g.arc(x, y, 1.6, 0, 7); g.fill(); g.fillStyle = "#e0566a"; g.beginPath(); g.arc(x - .4, y - .5, .7, 0, 7); g.fill(); }
    },
    GOLD() { rocks([126, 112, 88], [240, 200, 80]); },
    STONE() { rocks([150, 150, 146], [196, 198, 196]); },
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

  /** The picture of a tree or a mine. Its place is the middle of the tile. */
  function growth(name, look) {
    const looks = name === "TREE" ? 9 : 3;
    return once(`${name} ${look % looks}`, () => {
      const width = 76, height = 104, x = -36, y = -84;
      const [canvas, context] = canvasFor(width, height, -x, -y);
      g = context; random = randomOf(look % looks * 7 + name.length);
      GROWTHS[name](look % looks);
      return { canvas, x, y, width, height };
    });
  }

  return { building, growth, at };
})();
