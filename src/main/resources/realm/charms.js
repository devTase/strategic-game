"use strict";
/* The pictures of the ornaments: the tools, the ways, and the gardens. Each one is painted one time for its season, its age and its neighbours. */
const Charms = {};
{
  /** Pixels of a picture for each pixel of the plane, as for the buildings. */
  const SCALE = 2.5, SEASONS = { SPRING: 0, SUMMER: 1, AUTUMN: 2, WINTER: 3 };
  const pen = Art.pen, { at } = Art, { shape, line, inside, css, post } = pen, random = () => pen.random();
  const SNOW = [238, 243, 250], WOOD = [138, 102, 64], BEAM = [84, 58, 36], STONE = [162, 156, 142], LEAF = [74, 104, 48], SOIL = [104, 80, 52];
  /** What an ornament is made of in each style of the ages. */
  const STUFFS = [WOOD, STONE, [150, 148, 144], [168, 110, 84], [222, 216, 204]];

  // --- Tools

  function oval(x, y, rx, ry, colour, turn = 0) { const { g } = pen; g.fillStyle = colour; g.beginPath(); g.ellipse(x, y, rx, ry, turn, 0, 7); g.fill(); }
  /** Light from the left, as on the buildings. */
  function round(x, wide, colour, light = 24) {
    const c = pen.g.createLinearGradient(x - wide, 0, x + wide, 0); c.addColorStop(0, css(colour, light)); c.addColorStop(.45, css(colour)); c.addColorStop(1, css(colour, -56)); return c;
  }
  const shade = (x, y, rx, ry = rx / 2, strength = .3) => oval(x + rx * .22, y + ry * .1, rx, ry, `rgb(20 18 10 / ${strength})`);
  /** A round block with its foot at (x, y). {@code seams} draws the stones of it. */
  function drum(x, y, rx, tall, colour, { low = rx, seams = true, lid = css(colour, 30) } = {}) {
    const { g } = pen, ry = rx / 2, foot = low / 2;
    g.fillStyle = round(x, rx, colour); g.beginPath(); g.ellipse(x, y, low, foot, 0, 0, Math.PI); g.lineTo(x - rx, y - tall); g.ellipse(x, y - tall, rx, ry, 0, Math.PI, 0, true);
    g.closePath(); g.fill();
    if (seams) for (let a = .3; a < 3; a += .46) line([[x + Math.cos(a) * low, y + Math.sin(a) * foot], [x + Math.cos(a) * rx, y - tall + Math.sin(a) * ry]], css(colour, -52, .45), .6);
    if (lid) oval(x, y - tall, rx, ry, lid);
  }
  /** Leaves from the dark ones below to the light ones on the side of the sun. */
  function leaves(x, y, rx, ry, colour, count) {
    for (let layer = 0; layer < 4; layer++) for (let i = 0; i < count; i++) {
      const a = random() * 6.283, d = Math.sqrt(random()) * (1 - layer * .14), r = rx * (.15 + random() * .12);
      oval(x + Math.cos(a) * d * rx - layer * rx * .09, y + Math.sin(a) * d * ry - layer * ry * .13, r, r * .8, css(colour, -32 + layer * 18 + (random() - .5) * 18), a);
    }
    for (let i = 0; i < count * 4; i++) {
      const a = random() * 6.283, d = Math.sqrt(random()); pen.g.fillStyle = css(colour, random() * 70 - 20, .8);
      pen.g.fillRect(x + Math.cos(a) * d * rx, y + Math.sin(a) * d * ry - ry * .1, 1.3, .9);
    }
  }
  /** Snow that lies on something, with an uneven edge. */
  function snow(x, y, rx, ry) {
    for (let i = 0; i < 16; i++) {
      const a = random() * 6.283, d = Math.sqrt(random()) * .7; oval(x + Math.cos(a) * d * rx, y + Math.sin(a) * d * ry, rx * .42, ry * .42, css(SNOW, -random() * 8, .8));
    }
  }
  /** Ground without grass, with a soft edge. {@code covers} tells which places belong to it. */
  function ground(size, colour, covers, strength = .5, from = 0) {
    for (let i = 0; i < (size - from) ** 2 * 90; i++) {
      const u = from + random() * (size - from * 2), v = from + random() * (size - from * 2); if (!covers(u, v)) continue;
      const [x, y] = at(u, v), r = 2.4 + random() * 4.6; oval(x, y, r, r / 2, css(colour, (random() - .5) * 26, strength));
    }
  }
  function grass(x, y, tall, colour = LEAF) { for (let i = -1; i < 2; i++) line([[x, y], [x + i * tall * .3, y - tall * (1 - Math.abs(i) * .25)]], css(colour, random() * 50 - 10), .8); }
  const isIn = (u, v, mu, mv, r) => Math.hypot(u - mu, v - mv) < r;
  /** An oval of water with a stone edge, or ice in the winter. */
  function water(x, y, rx, ry, colour = [62, 134, 166]) {
    const { g } = pen, isIce = Charms.isWinter; oval(x, y, rx, ry, css(isIce ? [186, 212, 226] : colour, -24));
    oval(x - rx * .05, y + ry * .07, rx * .93, ry * .9, css(isIce ? [206, 226, 236] : colour));
    g.save(); g.beginPath(); g.ellipse(x, y, rx * .93, ry * .9, 0, 0, 7); g.clip();
    if (isIce) for (let i = 0; i < 5; i++) {
      const a = random() * 6.28, px = x + Math.cos(a) * rx * .5, py = y + Math.sin(a) * ry * .5;
      line([[px, py], [px + rx * (random() - .3) * .5, py + ry * (random() - .5) * .5], [px + rx * .4, py + ry * .3]], "rgb(255 255 255 / .7)", .7);
    }
    else for (let i = 0; i < 4; i++) line([[x - rx * (.6 - random() * .5), y - ry * .5 + ry * i * .3], [x + rx * random() * .5, y - ry * .5 + ry * i * .3]], "rgb(200 236 244 / .55)", .9);
    g.restore();
  }

  // --- The neighbours of a way or a hedge

  const bit = (du, dv) => 1 << Art.SIDES.findIndex(([a, b]) => a === du && b === dv), SIDES = Art.SIDES, STRAIGHT = [[-1, 0], [0, -1], [1, 0], [0, 1]], CORNERS = [[-1, -1], [1, -1], [-1, 1], [1, 1]];
  /**
   * The neighbours that change a picture. A corner counts between two neighbours, where it closes the gap, and also
   * without both of them, where the line goes on through the corner.
   */
  Charms.maskOf = is => SIDES.reduce((mask, [du, dv], i) => is(du, dv) && !(du && dv && is(du, 0) !== is(0, dv)) ? mask | 1 << i : mask, 0);
  const has = (mask, du, dv) => Boolean(mask & bit(du, dv));
  /** True if this place of a tile belongs to a way that is {@code half} wide on each side of its middle. */
  function onWay(mask, half) {
    const arms = STRAIGHT.filter(([a, b]) => has(mask, a, b)), turns = CORNERS.filter(([a, b]) => has(mask, a, b));
    return (u, v) => {
      const x = u - .5, y = v - .5, isMine = Math.abs(x) <= .5 && Math.abs(y) <= .5;
      if (isMine && Math.hypot(x, y) < half * 1.12) return true;
      if (isMine && arms.some(([a, b]) => a ? x * a > 0 && Math.abs(y) < half : y * b > 0 && Math.abs(x) < half)) return true;
      return turns.some(([a, b]) => { const along = (x * a + y * b) / 2, side = Math.abs(x * b - y * a) / 1.414; return has(mask, a, 0) ? isMine && x * a > half - .1 && y * b > half - .1 : along > 0 && along <= .5 && side < half; });
    };
  }

  // --- Ways. They lie flat on the ground.

  const WAYS = {
    GRAVEL_PATH(style, mask) {
      const on = onWay(mask, .36), base = Charms.isWinter ? [196, 192, 184] : [184, 168, 136]; ground(1.3, base, on, .55, -.3);
      for (let i = 0; i < 560; i++) {
        const u = random() * 1.6 - .3, v = random() * 1.6 - .3; if (!on(u, v)) continue;
        const [x, y] = at(u, v), r = .8 + random() * 1.5, c = random() > .3 ? [206, 196, 172] : [158, 148, 130]; oval(x + .4, y + .5, r, r * .6, "rgb(70 56 36 / .4)");
        oval(x, y, r, r * .6, css(c, random() * 34 - 12));
      }
      if (Charms.isWinter) for (let i = 0; i < 26; i++) { const u = random(), v = random(); if (on(u, v)) snow(...at(u, v), 4, 1.8); }
    },
    PLANK_PATH(style, mask) {
      const tone = Charms.isWinter ? 16 : 0;
      /** Boards across the way from one place to another one. */
      const boards = ([u0, v0], [u1, v1], count, half = .36) => {
        const long = Math.hypot(u1 - u0, v1 - v0), du = (u1 - u0) / long, dv = (v1 - v0) / long;
        for (let i = 0; i < count; i++) {
          const a = long * i / count, b = long * (i + .9) / count, s = half + random() * .035, t = half + random() * .035, c = random() * 30 - 15 + tone, q = [[a, -s], [b, -s], [b, t], [a, t]].map(([k, w]) => at(u0 + du * k - dv * w, v0 + dv * k + du * w, 1.6));
          shape(q.map(([x, y]) => [x + .5, y + 2.2]), "rgb(44 28 14 / .75)"); shape(q, css(WOOD, c)); line([inside(q, .5, .1), inside(q, .5, .9)], css(WOOD, c - 26, .5), .5);
          line([q[0], q[3]], css(WOOD, c + 34, .7), .6);
          for (const k of [.1, .9]) oval(...inside(q, .5, k), .6, .5, "#3a2a1c");
          if (Charms.isWinter && random() > .45) line([inside(q, .3, random() * .5), inside(q, .3, .5 + random() * .5)], css(SNOW, 0, .85), 1.8);
        }
      };
      const arms = STRAIGHT.filter(([a, b]) => has(mask, a, b)), turns = CORNERS.filter(([a, b]) => has(mask, a, b) && !has(mask, a, 0)), isAlongV = arms.length && arms.every(([a]) => !a), end = ([a, b]) => [.5 + a * .5, .5 + b * .5];
      if (arms.length && arms.every(([a]) => Boolean(a) === !isAlongV)) {
        const all = arms.map(end).sort((p, q) => p[0] + p[1] - q[0] - q[1]);
        boards(all.length > 1 ? all[0] : arms[0][0] + arms[0][1] < 0 ? all[0] : [isAlongV ? .5 : .12, isAlongV ? .12 : .5], all.length > 1 ? all[1] : arms[0][0] + arms[0][1] < 0 ? [isAlongV ? .5 : .88, isAlongV ? .88 : .5] : all[0], 7);
      }
      else if (arms.length) {
        const full = CORNERS.filter(([a, b]) => has(mask, a, b) && has(mask, a, 0)).length; for (const arm of arms) if (full < 2) boards([.5 + arm[0] * .34, .5 + arm[1] * .34], end(arm), 2);
        boards(full > 1 ? [0, .5] : [.14, .5], full > 1 ? [1, .5] : [.86, .5], full > 1 ? 8 : 6, full > 1 ? .47 : .36);
      }
      for (const [a, b] of turns) boards([.5, .5], [.5 + a * .5, .5 + b * .5], 5);
      if (!arms.length && turns.length < 2) boards([.16, .5], [.84, .5], 6);
    },
    COBBLED_ROAD(style, mask) {
      const on = onWay(mask, .42), isSlab = style > 2, colour = [STONE, STONE, [142, 142, 142], [170, 158, 142], [214, 208, 194]][style], tone = Charms.isWinter ? 14 : 0;
      ground(1.3, [112, 104, 88], on, .8, -.3);
      const n = isSlab ? 3 : 6;
      for (let r = -2; r < n + 2; r++) for (let c = -2; c < n + 2; c++) {
        const shift = r % 2 ? .5 / n : 0, u = (c + .5) / n + shift, v = (r + .5) / n; if (!on(u, v)) continue;
        const e = .46 / n, c0 = css(colour, random() * 30 - 15 + tone), [x, y] = at(u, v, 1);
        if (isSlab) {
          const q = [at(u - e, v - e, 1), at(u + e, v - e, 1), at(u + e, v + e, 1), at(u - e, v + e, 1)]; shape(q, c0); line([q[3], q[0], q[1]], css(colour, 34, .6), .6);
          line([q[1], q[2], q[3]], css(colour, -50, .6), .7); if (random() > .7) line([inside(q, random(), 0), inside(q, .5, .5), inside(q, random(), 1)], css(colour, -40, .4), .5);
        }
        else {
          const w = 4.4 + random() * .9, h = w * .56; oval(x + .4, y + 1, w, h, "rgb(46 40 30 / .6)"); oval(x, y, w, h, c0);
          oval(x - w * .25, y - h * .3, w * .5, h * .36, css(colour, 32 + tone, .55));
        }
      }
      if (Charms.isWinter) for (let i = 0; i < 20; i++) { const u = random(), v = random(); if (on(u, v)) snow(...at(u, v, 1), 4, 1.8); }
    },
  };

  // --- Gardens

  const BLOSSOMS = { SPRING: ["#f4b6c6", "#fbe9a0", "#f6f1e4", "#ef8a6a"], SUMMER: ["#e9583e", "#f7ecd0", "#f2b23c", "#f09ab0", "#ffffff"], AUTUMN: ["#a8702e", "#8a5626", "#c89a4c"] };
  const GARDENS = {
    FLOWER_BED() {
      const { g } = pen, [cx, cy] = at(.5, .5); oval(cx, cy + 1, 25, 12.4, "rgb(40 30 16 / .35)"); oval(cx, cy, 24, 11.6, css(SOIL, -12));
      ground(1, SOIL, (u, v) => isIn(u, v, .5, .5, .33), .7);
      for (let a = 0; a < 6.2; a += .36) {
        const x = cx + Math.cos(a) * 24, y = cy + Math.sin(a) * 11.6; oval(x + .5, y + .8, 3.4, 2.2, "rgb(40 34 24 / .5)");
        oval(x, y, 3.3, 2.2, css(STONE, random() * 26 - Math.cos(a) * 12)); oval(x - .8, y - .7, 1.5, .8, "rgb(255 255 250 / .3)");
      }
      const plants = Array.from({ length: 34 }, () => { const a = random() * 6.283, d = Math.sqrt(random()); return [cx + Math.cos(a) * d * 19, cy + Math.sin(a) * d * 8 + 1]; }).sort((a, b) => a[1] - b[1]), colours = BLOSSOMS[Charms.season];
      for (const [x, y] of plants) {
        const tall = 4 + random() * 5, lean = random() * 2 - 1;
        if (Charms.isWinter) {
          line([[x, y], [x + lean, y - tall * .8]], "#3f6138", 1);
          for (let i = 1; i < 4; i++) line([[x + lean * i / 4 - 2, y - tall * .2 * i - 1.4], [x + lean * i / 4, y - tall * .2 * i], [x + lean * i / 4 + 2, y - tall * .2 * i - 1.4]], "#4f7646", .9);
          if (random() > .4) { oval(x + lean, y - tall * .8, 1.3, 1.3, "#c23a2c"); oval(x + lean - .4, y - tall * .8 - .4, .5, .5, "#ffb0a0"); } continue;
        }
        line([[x, y], [x + lean, y - tall]], css(Charms.season === "AUTUMN" ? [126, 112, 58] : LEAF, 6), .9); line([[x - 2, y - tall * .5], [x, y - 1]], css(LEAF, 14), 1);
        const c = colours[Math.floor(random() * colours.length)], r = 1.5 + random() * .9; oval(x + lean, y - tall, r * 1.15, r, c);
        oval(x + lean - .5, y - tall - .5, r * .5, r * .4, "rgb(255 255 255 / .55)"); g.fillStyle = "#8a5a1c"; g.fillRect(x + lean - .4, y - tall - .1, .9, .9);
      }
      if (Charms.isWinter) for (let i = 0; i < 6; i++) { const a = random() * 6.283; snow(cx + Math.cos(a) * 17, cy + Math.sin(a) * 7.4 + 2, 6, 2.4); }
    },
    CLIPPED_HEDGE(style, mask) {
      const tall = 15, half = .2, arms = STRAIGHT.filter(([a, b]) => has(mask, a, b)).concat(CORNERS.filter(([a, b]) => has(mask, a, b) && !has(mask, a, 0))), pieces = arms.map(([a, b]) => ({ depth: a + b, from: [.5, .5], to: [.5 + a * .5, .5 + b * .5] }));
      pieces.push(arms.length ? { depth: 0, from: [.5 - half, .5], to: [.5 + half, .5] } : { depth: 0, from: [.14, .5], to: [.86, .5] });
      for (const { from, to } of pieces) shape([at(...from), at(...to), at(to[0] + .2, to[1] - .05), at(from[0] + .2, from[1] - .05)], "rgb(20 22 10 / .28)");
      for (const { from, to } of pieces.sort((a, b) => a.depth - b.depth)) block(from, to, half, tall);
    },
    HERB_GARDEN() {
      const isStraw = Charms.isWinter; ground(2, [150, 130, 92], (u, v) => u > .12 && v > .12 && u < 1.88 && v < 1.88, .55);
      fence([[.1, .1], [1.9, .1]]); fence([[.1, .1], [.1, 1.9]]);
      const HERBS = [[LEAF, null], [[104, 128, 86], "#b89ad0"], [[92, 124, 50], "#f6e27a"], [[128, 150, 74], "#f3efe0"]];
      [[.28, .28], [1.08, .28], [.28, 1.08], [1.08, 1.08]].forEach(([u, v], k) => {
        const s = .64; pen.box(u, v, u + s, v + s, 0, 4, "planks"); pen.top(u, v, u + s, v + s, 4, [122, 92, 58]); pen.top(u + .05, v + .05, u + s - .05, v + s - .05, 3.6, [92, 70, 46]);
        if (isStraw) {
          const [x, y] = at(u + s / 2, v + s / 2, 4); pen.g.fillStyle = round(x, 16, [206, 172, 96]); pen.g.beginPath(); pen.g.ellipse(x, y, 16.6, 8, 0, 0, Math.PI);
          pen.g.quadraticCurveTo(x - 15, y - 11, x, y - 11); pen.g.quadraticCurveTo(x + 15, y - 11, x + 16.6, y); pen.g.fill();
          for (let i = 0; i < 26; i++) { const a = random() * 30 - 15; line([[x + a * .4, y - 9], [x + a, y + 4 - Math.abs(a) * .2]], css([206, 172, 96], random() * 60 - 34, .8), .7); }
          snow(x - 2, y - 7, 11, 4); return;
        }
        const [colour, blossom] = HERBS[k], isLate = Charms.season === "AUTUMN";
        for (let r = 0; r < 4; r++) for (let c = 0; c < 4; c++) {
          const [x, y] = at(u + .12 + c * .135, v + .12 + r * .135, 4);
          if (!blossom) { oval(x, y - 1, 3.4, 2.4, css(colour, -12)); oval(x - .5, y - 1.8, 2.5, 1.7, css(colour, 26)); oval(x - .6, y - 2.2, 1.1, .8, css(colour, 62)); continue; }
          for (let i = 0; i < 4; i++) {
            const lean = random() * 4 - 2, t = 4 + random() * 4; line([[x, y], [x + lean, y - t]], css(isLate ? [140, 120, 66] : colour, random() * 30 - 10), .8);
            oval(x + lean, y - t, 1, 1.3, isLate ? "#b08a4a" : blossom);
          }
        }
      });
      fence([[1.9, .1], [1.9, 1.9]]); fence([[.1, 1.9], [.8, 1.9]]); fence([[1.2, 1.9], [1.9, 1.9]]);
    },
    BLOSSOM_TREE() {
      const [x, y] = at(.5, .5), { g } = pen, bark = [98, 70, 50]; shade(x + 4, y, 21, 9);
      const COLOUR = { SPRING: [238, 168, 188], SUMMER: [88, 126, 56], AUTUMN: [214, 154, 52] }[Charms.season];
      if (COLOUR) for (let i = 0; i < 16; i++) {
        const a = random() * 6.283, d = Math.sqrt(random()); oval(x + Math.cos(a) * d * 22, y + Math.sin(a) * d * 9, 1.4, .8, css(COLOUR, 20, .85), a);
      }
      const limb = (a, b, c, w) => {
        g.strokeStyle = css(bark, -8); g.lineWidth = w; g.lineCap = "round"; g.beginPath(); g.moveTo(...a); g.quadraticCurveTo(...b, ...c); g.stroke(); g.strokeStyle = css(bark, 36, .6);
        g.lineWidth = w * .3; g.beginPath(); g.moveTo(a[0] - w * .25, a[1]); g.quadraticCurveTo(b[0] - w * .25, b[1], c[0] - w * .2, c[1]); g.stroke();
      };
      shape([[x - 5, y + 1], [x - 2.4, y - 9], [x + 2.6, y - 9], [x + 5.4, y + 1.6]], css(bark, -14)); limb([x, y], [x - 3, y - 12], [x + .4, y - 24], 5);
      const TWIGS = [[-15, -36], [-8, -49], [3, -53], [13, -46], [17, -33], [-5, -38], [8, -37]];
      for (const [a, b] of TWIGS) limb([x + .2, y - 18 - random() * 6], [x + a * .35, y + b * .66], [x + a, y + b], 2.2);
      if (!COLOUR) {
        for (const [a, b] of TWIGS) for (let i = 0; i < 4; i++) {
          const px = x + a * (.6 + i * .13), py = y + b * (.72 + i * .08); limb([px, py], [px + a * .1, py - 4], [px + (random() - .4) * 12, py - 5 - random() * 6], .9);
        }
        for (const [a, b] of TWIGS) { line([[x + a * .55, y + b * .74 - 1], [x + a, y + b - 1.2]], css(SNOW, 0, .95), 1.9); } snow(x, y + 1, 15, 5); return;
      }
      for (const [a, b, r] of [[-12, -33, 11], [13, -33, 11], [0, -30, 11], [-9, -45, 11], [10, -45, 11], [0, -53, 9], [1, -41, 13]]) leaves(x + a, y + b, r, r * .84, COLOUR, 11);
      if (Charms.season === "SPRING") for (let i = 0; i < 60; i++) {
        const a = random() * 6.283, d = Math.sqrt(random()); oval(x + Math.cos(a) * d * 20, y - 41 + Math.sin(a) * d * 17, 1.1, .9, "rgb(255 244 246 / .9)");
      }
    },
    GLOWCAP_RING() {
      const [cx, cy] = at(1, 1); ground(2, [78, 104, 54], (u, v) => isIn(u, v, 1, 1, .78) && !isIn(u, v, 1, 1, .4), .4);
      if (!Charms.isWinter) for (let i = 0; i < 40; i++) {
        const a = random() * 6.283, d = .5 + random() * .55; grass(cx + Math.cos(a) * d * 44, cy + Math.sin(a) * d * 22, 4 + random() * 3);
      }
      for (const [x, y, k] of Charms.caps) {
        const tall = 9 * k, r = 6.4 * k; oval(x + 1.4, y + .6, r * .9, r * .4, "rgb(20 20 10 / .35)");
        shape([[x - 1.9 * k, y], [x - 1.2 * k, y - tall], [x + 1.2 * k, y - tall], [x + 2.1 * k, y]], "#efe6cc");
        line([[x + 1 * k, y - .6], [x + .8 * k, y - tall]], "rgb(120 100 70 / .5)", .9 * k);
        const { g } = pen; g.fillStyle = round(x, r, [224, 178, 104], 30); g.beginPath(); g.moveTo(x - r, y - tall + 1);
        g.quadraticCurveTo(x - r * .9, y - tall - r * 1.2, x, y - tall - r * 1.2); g.quadraticCurveTo(x + r * .9, y - tall - r * 1.2, x + r, y - tall + 1);
        g.ellipse(x, y - tall + 1, r, r * .3, 0, 0, Math.PI); g.fill(); oval(x, y - tall + 1.3, r * .86, r * .22, "#fff0c0");
        for (const [a, b, s] of [[-.4, -.6, .17], [.25, -.8, .14], [.5, -.25, .13], [-.05, -.3, .12]]) oval(x + a * r, y - tall + b * r, r * s, r * s * .8, "#fff6d8");
        if (Charms.isWinter) snow(x - r * .1, y - tall - r * .9, r * .62, r * .32);
      }
    },
  };
  /** The mushrooms: the place of each one and its size, from the back to the front. */
  Charms.caps = Array.from({ length: 11 }, (_, i) => { const a = i / 11 * 6.283 + Math.sin(i * 7) * .1, d = 41 + Math.sin(i * 5) * 3; return [Math.cos(a) * d, 32 + Math.sin(a) * d * .5, .8 + (i * 37 % 10) / 20]; }).sort((a, b) => a[1] - b[1]);
  function fence(points) {
    for (let k = 0; k + 1 < points.length; k++) {
      const [a, b] = [points[k], points[k + 1]], n = Math.round(Math.hypot(b[0] - a[0], b[1] - a[1]) * 7); line([at(...a, 4.6), at(...b, 4.6)], css(WOOD, -26), 1.1);
      for (let i = 0; i <= n; i++) {
        const u = a[0] + (b[0] - a[0]) * i / n, v = a[1] + (b[1] - a[1]) * i / n, [x, y] = at(u, v), t = 6.4 + random();
        shape([[x - 1, y], [x - 1, y - t], [x, y - t - 1.4], [x + 1, y - t], [x + 1, y]], css(WOOD, random() * 26 - 8)); if (Charms.isWinter) oval(x, y - t - 1.2, 1.3, .8, css(SNOW));
      }
    }
  }

  /** A piece of a hedge with the faces that the player sees. */
  function block([u0, v0], [u1, v1], half, tall) {
    const long = Math.hypot(u1 - u0, v1 - v0), nu = -(v1 - v0) / long * half, nv = (u1 - u0) / long * half, corners = [[u0 + nu, v0 + nv], [u1 + nu, v1 + nv], [u1 - nu, v1 - nv], [u0 - nu, v0 - nv]], green = [66, 98, 50];
    const faces = corners.map((a, i) => { const b = corners[(i + 1) % 4], ou = (a[0] + b[0]) / 2 - (u0 + u1) / 2, ov = (a[1] + b[1]) / 2 - (v0 + v1) / 2, far = Math.hypot(ou, ov); return { q: [at(...a, tall), at(...b, tall), at(...b), at(...a)], out: (ou + ov) / far, tone: -Math.max(0, (ou - ov) / far + 1) * 15 }; }).filter(f => f.out > .05);
    const fill = (q, tone, count) => {
      shape(q, css(green, tone - 14));
      for (let i = 0; i < count; i++) {
        const [x, y] = inside(q, random(), random()); oval(x, y, 1.5 + random() * .9, 1.1 + random() * .5, css(green, tone + random() * 54 - 30), random() * 3);
      }
    };
    for (const { q, tone } of faces) fill(q, tone, Math.round(90 * Math.hypot(q[0][0] - q[1][0], q[0][1] - q[1][1]) / 32));
    const lid = corners.map(c => at(...c, tall)); fill(lid, 24, Math.round(110 * long));
    if (Charms.isWinter) for (let i = 0; i < 34 * long; i++) snow(...inside(lid, .08 + random() * .84, .12 + random() * .76), 3.4, 1.5);
  }

  // --- The pictures

  /** One drawing for each ornament, how high it is, and whether it lies on the ground. */
  const DRAWN = {}, add = (drawings, rules) => { for (const [id, paint] of Object.entries(drawings)) DRAWN[id] = { paint, tall: 24, isFlat: false, ...rules[id] }; };
  add(WAYS, Object.fromEntries(Object.keys(WAYS).map(id => [id, { isFlat: true, isStyled: id === "COBBLED_ROAD" }])));
  add(GARDENS, { FLOWER_BED: { isFlat: true }, CLIPPED_HEDGE: { tall: 26 }, HERB_GARDEN: { isFlat: true }, BLOSSOM_TREE: { tall: 76 }, GLOWCAP_RING: { isFlat: true } });

  const made = new Map();
  /** The picture of an ornament, from the first corner of its area. {@code mask} has its neighbours, and a white place has snow in each season. */
  function art(id, { age = 0, season = "SUMMER", isWhite = false, mask = 0 } = {}) {
    const rule = DRAWN[id], size = sizeOf(id), step = rule.isStyled ? Art.styleOf(age) : 0, key = `${id} ${step} ${isWhite ? "WINTER" : season} ${mask}`, ready = made.get(key);
    if (ready) return ready;
    const side = rule.side ?? 20, x = -size * 32 - side, y = -rule.tall, width = size * 64 + side * 2, height = size * 32 + rule.tall + 16, canvas = document.createElement("canvas");
    canvas.width = Math.ceil(width * SCALE); canvas.height = Math.ceil(height * SCALE);
    const context = canvas.getContext("2d"); context.scale(SCALE, SCALE); context.translate(-x, -y);
    Charms.season = isWhite ? "WINTER" : season; Charms.isWinter = Charms.season === "WINTER";
    Art.paint(context, step, Charms.isWinter, id.length * 31 + mask * 7 + size, () => rule.paint(step, mask));
    const one = { canvas, x, y, width, height }; made.set(key, one); return one;
  }
  const sizeOf = id => Realm.rules.decor.ornaments.find(o => o.id === id).size;

  Object.assign(Charms, { art, add, DRAWN, SEASONS, STUFFS, tools: { oval, round, shade, drum, leaves, snow, ground, grass, water, isIn }, tones: { SNOW, WOOD, BEAM, STONE, LEAF, SOIL } });
}
