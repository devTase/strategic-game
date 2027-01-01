"use strict";
/* The pictures of the other ornaments: water and statues, lights and flags, and what stands in a yard. They use the tools of {@code charms.js}. */
{
  const pen = Art.pen, { at } = Art, { shape, line, inside, css, box, top, gable, roofOf } = pen, random = () => pen.random(), { oval, round, shade, drum, leaves, snow, ground, grass, water, isIn } = Charms.tools, { SNOW, WOOD, BEAM, STONE } = Charms.tones, { STUFFS } = Charms;
  const GOLD = [226, 180, 82], COPPER = [176, 104, 64], IRON = [78, 76, 80], PALE = [206, 204, 210];
  const isCold = () => Charms.isWinter;

  /** A square base with its middle at (x, y) of the tile. */
  function base(half, z0, z1, style) {
    box(.5 - half, .5 - half, .5 + half, .5 + half, z0, z1, ["planks", "stone", "stone", "brick", "marble"][style]);
    top(.5 - half, .5 - half, .5 + half, .5 + half, z1, isCold() ? SNOW : STUFFS[style].map(c => c + 20));
  }
  /** A thing with the same width on both sides of its middle: pairs of half a width and a height. */
  function turned(x, y, list, colour, light = 24) {
    const wide = Math.max(...list.map(([w]) => w)), { g } = pen; g.fillStyle = round(x, wide, colour, light); g.beginPath(); g.moveTo(x - list[0][0], y - list[0][1]);
    for (const [w, z] of list) g.lineTo(x - w, y - z); for (const [w, z] of [...list].reverse()) g.lineTo(x + w, y - z); g.closePath(); g.fill();
  }
  const ball = (x, y, r, colour) => {
    oval(x, y, r, r, css(colour, -20)); oval(x - r * .15, y - r * .15, r * .84, r * .84, css(colour)); oval(x - r * .35, y - r * .4, r * .34, r * .3, css(colour, 70, .9));
  };
  /** A round bowl on a foot, full of water or ice. */
  function bowl(x, y, r, deep, colour) {
    const { g } = pen; g.fillStyle = round(x, r, colour); g.beginPath(); g.moveTo(x - r, y); g.bezierCurveTo(x - r * .9, y + deep, x - r * .3, y + deep * 1.1, x, y + deep * 1.1);
    g.bezierCurveTo(x + r * .3, y + deep * 1.1, x + r * .9, y + deep, x + r, y); g.closePath(); g.fill();
    oval(x, y, r, r * .42, css(colour, 30)); water(x, y, r * .84, r * .32);
    if (isCold()) for (let i = 0; i < 6; i++) {
      const a = .4 + i * .46, px = x + Math.cos(a) * r, py = y + Math.sin(a) * r * .42; shape([[px - 1.1, py], [px + 1.1, py], [px, py + 4 + random() * 5]], "rgb(226 240 248 / .9)");
    }
  }
  const reeds = (x, y, n) => {
    for (let i = 0; i < n; i++) {
      const px = x + random() * 9 - 4.5, t = 10 + random() * 8, lean = random() * 4 - 2, c = isCold() ? [176, 156, 104] : Charms.season === "AUTUMN" ? [164, 138, 70] : [92, 122, 58];
      line([[px, y + random() * 2], [px + lean, y - t]], css(c, random() * 30 - 10), 1); if (i % 2) line([[px + lean, y - t], [px + lean * 1.1, y - t - 4]], "#6e4526", 2);
    }
  };

  const WATERS = {
    VILLAGE_FOUNTAIN(style) {
      const [x, y] = at(1, 1), stuff = STUFFS[style]; ground(2, [150, 138, 110], (u, v) => isIn(u, v, 1, 1, .92), .5); shade(x + 4, y + 2, 47, 23);
      if (!style) {
        // A tree trunk with water in it, and a pipe of wood above it.
        const trough = [[-35, -9], [13, -25], [33, -15], [-15, 1]].map(([a, b]) => [x + a, y + b + 4]);
        shape([trough[3], trough[2], [trough[2][0], trough[2][1] + 13], [trough[3][0], trough[3][1] + 13]], css(WOOD, -18));
        shape([trough[0], trough[3], [trough[3][0], trough[3][1] + 13], [trough[0][0], trough[0][1] + 13]], css(WOOD, 12));
        for (let i = 1; i < 4; i++) line([[trough[3][0], trough[3][1] + i * 3.4], [trough[2][0], trough[2][1] + i * 3.4]], css(BEAM, 0, .6), .8); shape(trough, css(WOOD, 34));
        const { g } = pen; g.save(); g.beginPath(); inner(trough).forEach(([a, b], i) => i ? g.lineTo(a, b) : g.moveTo(a, b)); g.closePath(); g.clip(); water(x - 1, y - 8, 36, 17);
        g.restore();
        pen.post(.72, .36, 0, 42, 5); const [px, py] = at(.72, .36, 34); line([[px, py], [px + 5, py + 14]], css(BEAM), 4.4);
        line([[px - .6, py - 1], [px + 4.4, py + 13]], css(WOOD, 26), 1.6);
        for (const [a, b] of [[-32, 10], [22, 9], [34, 2], [-4, 15]]) { oval(x + a, y + b, 5, 3.2, css(STONE, random() * 20 - 10)); oval(x + a - 1, y + b - 1, 2.6, 1.3, css(STONE, 34)); }
        if (isCold()) { snow(px, py - 9, 4, 2); snow(x - 30, y + 2, 7, 3); } return;
      }
      drum(x, y + 3, 46, 11, stuff, { lid: css(stuff, 32) }); water(x, y - 8, 39, 19);
      if (isCold()) for (let i = 0; i < 12; i++) { const a = i / 12 * 6.283; snow(x + Math.cos(a) * 42.5, y - 8 + Math.sin(a) * 21, 6, 2.6); }
      if (style === 1) {
        turned(x, y - 6, [[7, 0], [5, 5], [4.4, 24], [7, 27], [7, 30]], STONE); ball(x, y - 39, 5, STONE);
        for (const s of [-1, 1]) line([[x + s * 4, y - 27], [x + s * 11, y - 25]], css(IRON), 2.4); return;
      }
      const metal = [null, null, STONE, [110, 150, 130], stuff][style]; turned(x, y - 5, [[9, 0], [6, 5], [4, 13], [5.4, 22], [8, 25]], stuff); bowl(x, y - 32, 21, 9, metal);
      if (style > 2) { turned(x, y - 31, [[4, 0], [2.6, 5], [3.4, 13]], metal); bowl(x, y - 46, 10, 5, metal); }
      turned(x, y - (style > 2 ? 45 : 31), [[2.6, 0], [1.8, 6], [2.6, 8]], style > 3 ? GOLD : metal); ball(x, y - (style > 2 ? 56 : 42), 3, style > 3 ? GOLD : metal);
      if (style > 3) { const { g } = pen; g.strokeStyle = css(GOLD); g.lineWidth = 1.5; g.beginPath(); g.ellipse(x, y + 1, 46, 23, 0, .1, 3.04); g.stroke(); }
    },
    FOUNDERS_STATUE(style) {
      const [x, y] = at(.5, .5), stuff = style ? STUFFS[style === 3 ? 2 : style] : [150, 110, 68], rim = style > 3 ? GOLD : stuff; shade(x + 6, y + 1, 21, 10); base(.36, 0, 4, style);
      base(.28, 4, 17, style);
      const plate = [at(.3, .785, 13), at(.7, .785, 13), at(.7, .785, 7), at(.3, .785, 7)]; shape(plate, css(style > 2 ? GOLD : BEAM, 0));
      for (const t of [.35, .65]) line([inside(plate, .15, t), inside(plate, .85, t)], "rgb(40 26 14 / .7)", .7);
      const f = y - 16; // The foot of the figure: a long coat, an arm with a staff, and a small house in the other hand.
      turned(x, f, [[8.4, 0], [7.4, 8], [5.6, 17], [6.8, 24], [5, 28], [2.2, 29.4]], stuff);
      for (const a of [-3.6, 0, 3]) line([[x + a * 1.5, f - 1], [x + a, f - 14]], css(stuff, -40, .55), 1); line([[x - 5.8, f - 16], [x + 5.8, f - 15]], css(rim, style > 3 ? 0 : -44), 1.6);
      ball(x + .3, f - 33, 4.3, stuff); shape([[x - 3.3, f - 32], [x + 3.6, f - 32], [x + 2.2, f - 25], [x, f - 23.4], [x - 2, f - 25.4]], css(stuff, -14));
      for (const s of [-1.3, 1.7]) oval(x + s, f - 33.4, .6, .7, css(stuff, -80)); line([[x - 4.6, f - 35.4], [x + 5, f - 35.4]], css(rim, style > 3 ? 0 : -24), 1.8);
      shape([[x - 3.6, f - 36], [x - 2, f - 41], [x + 2.6, f - 41], [x + 4, f - 36]], css(stuff, 6));
      line([[x - 6, f - 24], [x - 11, f - 17], [x - 12, f - 20]], css(stuff, 8), 3.6); line([[x - 12, f + 1], [x - 12, f - 42]], css(style > 3 ? GOLD : stuff, -26), 1.9);
      ball(x - 12, f - 43, 2.4, rim);
      line([[x + 6, f - 24], [x + 9.6, f - 16], [x + 5, f - 15]], css(stuff, -30), 3.4); shape([[x + 1, f - 15], [x + 9, f - 15], [x + 9, f - 20], [x + 1, f - 20]], css(stuff, 16));
      shape([[x - .6, f - 20], [x + 10.6, f - 20], [x + 5, f - 26]], css(rim, style > 3 ? 0 : -30));
      shape([[x + 4, f - 15], [x + 6, f - 15], [x + 6, f - 18], [x + 4, f - 18]], css(stuff, -60));
      if (isCold()) { snow(x + .4, f - 41, 3.6, 1.8); snow(x + 5, f - 24, 4, 1.8); snow(x - 5, f - 26, 3, 1.5); }
    },
    SWAN_POND() {
      const { g } = pen, [x, y] = at(1, 1), bank = [[-50, 2], [-38, -16], [-8, -22], [24, -20], [49, -5], [44, 13], [16, 22], [-20, 21], [-44, 15]], smooth = k => {
        g.beginPath();
        bank.forEach(([a, b], i) => { const [c, d] = bank[(i + 1) % bank.length], m = [x + (a + c) / 2 * k, y + (b + d) / 2 * k]; if (!i) { const [p, q] = bank.at(-1); g.moveTo(x + (a + p) / 2 * k, y + (b + q) / 2 * k); } g.quadraticCurveTo(x + a * k, y + b * k, ...m); });
        g.closePath();
      };
      smooth(1.06); g.fillStyle = css([120, 104, 68], isCold() ? 60 : 0, .8); g.fill(); g.save(); smooth(.97); g.clip(); water(x, y, 56, 27, [58, 126, 152]);
      const deep = g.createRadialGradient(x, y, 4, x, y, 48); deep.addColorStop(0, isCold() ? "rgb(255 255 255 / .35)" : "rgb(18 70 104 / .5)"); deep.addColorStop(1, "rgb(18 70 104 / 0)");
      g.fillStyle = deep; g.fillRect(x - 60, y - 30, 120, 60); g.restore();
      for (let i = 0; i < 22; i++) {
        const [a, b] = bank[i % 9], [c, d] = bank[(i + 1) % 9], t = random(), px = x + (a + (c - a) * t) * .97, py = y + (b + (d - b) * t) * .97, r = 2.6 + random() * 2.4;
        oval(px + .6, py + .9, r, r * .65, "rgb(40 34 24 / .5)"); oval(px, py, r, r * .65, css(STONE, random() * 30 - 14));
        oval(px - r * .25, py - r * .25, r * .45, r * .25, "rgb(255 255 250 / .35)"); if (isCold()) oval(px, py - r * .3, r * .8, r * .4, css(SNOW));
      }
      reeds(x - 42, y - 5, 8); reeds(x + 40, y - 9, 7); reeds(x + 33, y + 15, 4);
      if (!isCold()) for (const [a, b, r] of [[-26, 11, 5], [-18, 14, 4], [24, -11, 4.4], [31, -5, 3.6]]) {
        g.fillStyle = "#5f8f4a"; g.beginPath(); g.ellipse(x + a, y + b, r, r * .5, 0, .5, 6.1); g.lineTo(x + a, y + b); g.fill();
        if (r > 4.2) { oval(x + a + 1, y + b - 1.4, 2.2, 1.5, "#f7dfe4"); oval(x + a + 1, y + b - 1.8, .9, .7, "#f2c84a"); }
      }
    },
    KINGS_FOUNTAIN(style) {
      const [x, y] = at(1, 1), stuff = style > 3 ? STUFFS[4] : [[176, 166, 148], [176, 166, 148], [184, 182, 180], [200, 180, 160]][style], metal = GOLD; shade(x + 5, y + 2, 52, 25);
      drum(x, y + 5, 52, 5, stuff); drum(x, y, 46, 12, stuff, { lid: css(stuff, 34) }); water(x, y - 12, 40, 19.5);
      const { g } = pen; g.strokeStyle = css(metal); g.lineWidth = 1.7; g.beginPath(); g.ellipse(x, y - 4.6, 46, 23, 0, .05, 3.09); g.stroke();
      for (let a = .3; a < 3; a += .6) { const px = x + Math.cos(a) * 46, py = y - 6 + Math.sin(a) * 23; ball(px, py + 3, 2.5, metal); }
      turned(x, y - 8, [[12, 0], [8, 5], [5, 12], [7, 20], [10, 22]], stuff); bowl(x, y - 32, 27, 10, stuff); turned(x, y - 31, [[6, 0], [3.6, 5], [5, 13]], stuff);
      bowl(x, y - 48, 16.5, 7, stuff); turned(x, y - 47, [[4, 0], [2.6, 5], [3.6, 11]], stuff); bowl(x, y - 61, 8.6, 5, stuff);
      const c = y - 66; shape([[x - 8, c], [x - 9.6, c - 11], [x - 4.6, c - 5.4], [x, c - 13.4], [x + 4.6, c - 5.4], [x + 9.6, c - 11], [x + 8, c]], css(metal));
      shape([[x, c], [x, c - 13.4], [x + 4.6, c - 5.4], [x + 9.6, c - 11], [x + 8, c]], css(metal, -38)); line([[x - 8, c - .6], [x + 8, c - .6]], css(metal, 50), 2);
      for (const [a, b] of [[-9.6, -11], [0, -13.4], [9.6, -11]]) ball(x + a, c + b - 1, 1.7, metal); oval(x, c - 4.4, 1.7, 2, "#c23a2c");
      for (const a of [-5, 5]) oval(x + a, c - 3.2, 1.2, 1.4, "#3f9a5c");
      if (isCold()) {
        for (let i = 0; i < 12; i++) { const a = i / 12 * 6.283; snow(x + Math.cos(a) * 43, y - 12 + Math.sin(a) * 21, 6, 2.6); } snow(x - 14, y - 32, 9, 3); snow(x + 9, y - 48, 5, 2);
      }
    },
    CHAMPIONS_STATUE(style) {
      const [x, y] = at(.5, .5), stuff = style > 3 ? STUFFS[4] : style ? STUFFS[2] : [150, 140, 124]; shade(x + 6, y + 1, 22, 10); base(.38, 0, 5, style > 3 ? 4 : 2);
      base(.3, 5, 19, style > 3 ? 4 : 2); const f = y - 19;
      const sword = s => {
        const tip = [x + s * 13, f - 1], hilt = [x - s * 9, f - 32], dx = tip[0] - hilt[0], dy = tip[1] - hilt[1], n = Math.hypot(dx, dy), [ux, uy] = [dx / n, dy / n], [px, py] = [-uy, ux], p = (k, w) => [hilt[0] + ux * k + px * w, hilt[1] + uy * k + py * w];
        shape([p(0, -2.6), p(n - 5, -2), tip, p(n - 5, 2), p(0, 2.6)], "#8f979e"); shape([p(0, -2.6), p(n - 5, -2), tip, p(0, 0)], "#dfe5ea");
        line([p(2, 0), p(n - 8, 0)], "rgb(70 80 90 / .6)", .7); line([p(-.6, -6.4), p(-.6, 6.4)], css(GOLD), 2.8); line([p(-.6, -6), p(-.6, 2)], css(GOLD, 46), 1);
        line([p(-1, 0), p(-8, 0)], "#5a2c20", 2.8); ball(...p(-9.6, 0), 2.3, GOLD);
      };
      for (let i = 0; i < 18; i++) {
        const s = i % 2 ? 1 : -1, t = Math.floor(i / 2) / 9, a = 1.45 - t * 2.1, px = x + s * Math.cos(a) * 17, py = f - 17 + Math.sin(a) * 15;
        oval(px, py, 3.2, 1.6, css([150, 132, 60], random() * 30 - 6), s * (a + .9));
      }
      sword(-1); sword(1); shape([[x - 6, f - 21], [x + 6, f - 21], [x + 5.2, f - 11], [x, f - 6.4], [x - 5.2, f - 11]], css(GOLD, -18));
      shape([[x - 4.4, f - 19.6], [x + 4.4, f - 19.6], [x + 3.8, f - 11.6], [x, f - 8], [x - 3.8, f - 11.6]], "#6b2233");
      shape([[x, f - 18.4], [x + 1.1, f - 15.4], [x + 3.4, f - 15.2], [x + 1.6, f - 13.2], [x + 2.2, f - 10.8], [x, f - 12.2], [x - 2.2, f - 10.8], [x - 1.6, f - 13.2], [x - 3.4, f - 15.2], [x - 1.1, f - 15.4]], css(GOLD, 20));
      const plate = [at(.28, .805, 16), at(.72, .805, 16), at(.72, .805, 9), at(.28, .805, 9)]; shape(plate, css(GOLD, -10));
      line([inside(plate, .15, .5), inside(plate, .85, .5)], "#6b4a1c", .9); if (isCold()) { snow(x - 9, f - 39, 3, 1.4); snow(x + 9, f - 39, 3, 1.4); }
    },
    TITANS_FOOTPRINT() {
      const { g } = pen, [x, y] = at(1.5, 1.5), mud = [122, 98, 66];
      /** The sole, the heel and five toes. The foot points to the top right corner of the picture. */
      const parts = [[-38, 15, 25, 15, -.3], [-14, 5, 27, 14, -.35], [14, -7, 30, 18, -.3], [58, -12, 10, 7, -.2], [53, -25, 7.6, 5.6, -.3], [41, -33, 6.6, 4.8, -.3], [27, -38, 6, 4.3, -.3], [12, -39, 5.4, 3.9, -.3]], all = (k, colour, dx = 0, dy = 0) => {
        for (const [a, b, rx, ry, t] of parts) if (rx > -k && ry > -k * .6) oval(x + a + dx, y + b + dy, rx + k, ry + k * .6, colour, t);
      };
      ground(3, mud, (u, v) => { const [a, b] = at(u, v); return parts.some(([p, q, rx, ry]) => Math.hypot((a - x - p) / (rx + 13), (b - y - q) / (ry + 9)) < 1); }, .5);
      all(7, css(mud, isCold() ? 70 : 22)); all(4.6, css(mud, 44), -1.4, -1.6); all(2.6, css(mud, -36)); g.save(); g.beginPath();
      for (const [a, b, rx, ry, t] of parts) { g.moveTo(x + a + Math.cos(t) * rx, y + b + Math.sin(t) * rx); g.ellipse(x + a, y + b, rx, ry, t, 0, 6.2832); } g.clip();
      g.fillStyle = css(isCold() ? [200, 220, 232] : [66, 128, 138]); g.fillRect(x - 100, y - 60, 200, 120);
      if (!isCold()) {
        all(-7, "rgb(22 74 92 / .4)");
        for (let i = 0; i < 14; i++) { const a = random() * 110 - 60, b = random() * 50 - 26; line([[x + a, y + b], [x + a + 6 + random() * 12, y + b]], "rgb(206 238 240 / .5)", .9); }
      } else for (let i = 0; i < 14; i++) { const a = random() * 110 - 60, b = random() * 50 - 26; line([[x + a, y + b], [x + a + random() * 16 - 4, y + b + random() * 12 - 6]], "rgb(255 255 255 / .75)", .8); }
      g.restore();
      for (let i = 0; i < 16; i++) {
        const a = random() * 6.283, px = x + Math.cos(a) * 62, py = y + Math.sin(a) * 30 - 3, r = 2 + random() * 3; oval(px, py, r, r * .6, css([136, 126, 106], random() * 30 - 15));
        if (isCold()) oval(px, py - r * .3, r * .8, r * .4, css(SNOW));
      }
      reeds(x - 60, y + 12, 9); reeds(x - 10, y + 24, 7); reeds(x + 50, y + 4, 8); reeds(x - 24, y - 12, 6);
      if (!isCold()) {
        for (const [a, b] of [[-34, 18], [-26, 21], [16, -2], [24, -8]]) { oval(x + a, y + b, 4.4, 2.2, "#5f8f4a"); line([[x + a, y + b], [x + a + 4, y + b - 1]], "#3f6a34", .7); }
        const [fx, fy] = [x + 16, y - 3.6]; oval(fx, fy, 2.4, 1.6, "#7fae3c"); oval(fx + 1.5, fy - 1.4, 1.5, 1.2, "#8fc048"); oval(fx + 1.2, fy - 2.5, .6, .6, "#1c2410");
        oval(fx + 2.4, fy - 2.4, .6, .6, "#1c2410");
      }
    },
  };

  /** The four corners of an opening in something that is flat on its top. */
  const inner = q => [[.06, .16], [.94, .16], [.94, .84], [.06, .84]].map(([s, t]) => inside(q, s, t));

  const LIGHTS = {
    STREET_LANTERN(style) {
      const [x, y] = at(.5, .5), metal = [BEAM, IRON, IRON, COPPER, GOLD][style]; shade(x + 5, y, 9, 4);
      for (const a of [0, 1.6, 3.1, 4.7]) oval(x + Math.cos(a) * 5, y + Math.sin(a) * 2.2, 3, 2, css(STONE, Math.cos(a) * -16));
      if (!style) {
        turned(x, y, [[2.3, 0], [1.9, 32]], WOOD); shape([[x - 4, y - 38], [x + 4, y - 38], [x + 2, y - 30], [x - 2, y - 30]], css(IRON, -10));
        line([[x - 4, y - 38], [x + 4, y - 38]], css(IRON, 40), 1.2); line([[x - 3, y - 20], [x + 3, y - 20]], css([196, 172, 118]), 1.6); return;
      }
      if (style < 3) {
        turned(x, y, [[3, 0], [2, 4], [1.6, 46]], style > 1 ? IRON : WOOD); pen.g.strokeStyle = css(IRON, 8); pen.g.lineWidth = 1.8; pen.g.beginPath(); pen.g.moveTo(x, y - 42);
        pen.g.quadraticCurveTo(x + 2, y - 50, x + 10, y - 47); pen.g.stroke(); line([[x, y - 36], [x + 7, y - 46]], css(IRON, 20), 1.1);
        line([[x + 10, y - 47], [x + 10, y - 44]], css(IRON), 1.2); ball(x, y - 47.6, 2, style > 1 ? IRON : WOOD); lantern(x + 10, y - 33, IRON); return;
      }
      turned(x, y, [[6, 0], [5, 3], [2.6, 7], [1.7, 14], [2.6, 17], [1.5, 20], [1.4, 42], [3, 45]], metal);
      for (const s of [-1, 1]) {
        pen.g.strokeStyle = css(metal, s < 0 ? 20 : -20); pen.g.lineWidth = 1.7; pen.g.beginPath(); pen.g.moveTo(x, y - 36);
        pen.g.bezierCurveTo(x + s * 4, y - 44, x + s * 12, y - 44, x + s * 10, y - 37); pen.g.stroke(); lantern(x + s * 10, y - 26, metal);
      }
      if (style > 3) lantern(x, y - 46, metal, 1.15); else ball(x, y - 48, 2.8, metal);
    },
    /** Only the pole: the wind moves the cloth ({@code charmlife.js}). */
    TOWN_FLAG(style) {
      const [x, y] = at(.5, .5), metal = style > 2 ? GOLD : style ? IRON : BEAM; shade(x + 6, y, 10, 4); drum(x, y + 1, 9, 5, STUFFS[style]); if (isCold()) snow(x - 2, y - 4, 6, 2.6);
      turned(x, y - 3, [[2.1, 0], [1.3, 68]], WOOD); line([[x - 1, y - 67], [x + 19, y - 67]], css(BEAM), 1.8); line([[x - .4, y - 60], [x + 8, y - 67]], css(BEAM, 10), 1);
      ball(x, y - 73, 2.8, metal);
    },
    RIBBON_POLE() {
      const [x, y] = at(1, 1); ground(2, [150, 132, 92], (u, v) => isIn(u, v, 1, 1, .78), .45); shade(x + 5, y + 1, 15, 7); drum(x, y + 2, 14, 6, STONE);
      turned(x, y - 3, [[3, 0], [2, 76]], [226, 214, 184]);
      for (let i = 0; i < 11; i++) line([[x - 2.6 + i * .07, y - 8 - i * 6.6], [x + 2.6 - i * .07, y - 11.4 - i * 6.6]], "#4f7a3e", 1.9);
      for (let i = 0; i < 8; i++) {
        const a = i / 8 * 6.283 + .2, px = x + Math.cos(a) * 46, py = y + Math.sin(a) * 23; line([[px, py], [px, py - 6]], css(BEAM), 2.2); oval(px, py - 6, 1.5, 1.1, css(WOOD, 30));
      }
      if (isCold()) snow(x, y - 3, 11, 4);
    },
    MOON_ARCH() {
      const [x, y] = at(1, 1), { g } = pen, mid = y - 36; ground(2, [160, 156, 150], (u, v) => Math.abs(u + v - 2) < .5 && Math.abs(u - v) < 1.5, .45);
      for (const s of [-1, 1]) { shade(x + s * 31 + 5, y + 1, 14, 7); drum(x + s * 31, y + 2, 12, 7, PALE); }
      // The ring of stones is open below. Each stone has a front, and the inner side on the right.
      const n = 22, p = (a, r, d = 0) => [x + Math.cos(a) * r + d, mid - Math.sin(a) * r * 1.02 - d * .5];
      for (let pass = 0; pass < 2; pass++) for (let i = 0; i < n; i++) {
        const a = -.86 + (Math.PI + 1.72) * i / n, b = -.86 + (Math.PI + 1.72) * (i + .94) / n, tone = random() * 16 - 8;
        if (!pass) {
          shape([p(a, 31), p(b, 31), p(b, 31, 6), p(a, 31, 6)], css(PALE, -62 + tone)); shape([p(a, 41), p(b, 41), p(b, 41, 6), p(a, 41, 6)], css(PALE, -34 + tone));
        } else { shape([p(a, 31), p(a, 41), p(b, 41), p(b, 31)], css(PALE, 8 + tone - Math.cos(a) * 12)); line([p(a, 31), p(a, 41)], "rgb(80 76 90 / .55)", .8); }
      }
      g.strokeStyle = "rgb(255 255 255 / .5)"; g.lineWidth = .9; g.beginPath(); g.ellipse(x, mid, 41, 41.8, 0, 2.5 + .9, 5.6); g.stroke(); const k = mid - 41;
      oval(x, k, 9, 9, css(PALE, -24)); oval(x, k, 7.6, 7.6, "#3a4056"); g.fillStyle = "#f6edc8"; g.beginPath(); g.arc(x, k, 5.6, .6, 5.1); g.arc(x + 2.6, k - .8, 4.4, 4.9, .9, true);
      g.closePath(); g.fill();
      for (const a of [.35, 1, 2.14, 2.79]) {
        const [px, py] = p(a, 36); shape(Array.from({ length: 8 }, (_, i) => { const r = i % 2 ? 1 : 2.7, t = i * .785; return [px + Math.cos(t) * r, py + Math.sin(t) * r]; }), "#6d7390");
      }
      if (isCold()) { for (const a of [.7, 1, 1.9, 2.2, 2.5]) snow(...p(a, 41), 6, 2.4); for (const s of [-1, 1]) snow(x + s * 36, y - 5, 6, 2.6); }
    },
    EVERBURNING_BRAZIER() {
      const [x, y] = at(.5, .5); shade(x + 4, y + 1, 21, 10); drum(x, y + 2, 19, 5, [112, 106, 102]); drum(x, y - 3, 14, 4, [128, 122, 116]);
      for (const [a, b] of [[-9, 1], [9, 1], [0, 5]]) {
        line([[x + a, y - 7 + b], [x + a * .35, y - 19], [x + a * 1.1, y - 31]], css(IRON, a < 0 ? 24 : -8), 2.5); oval(x + a, y - 7 + b, 2.2, 1.3, css(IRON, 20));
      }
      const { g } = pen; g.fillStyle = round(x, 14, IRON, 40); g.beginPath(); g.moveTo(x - 14, y - 33); g.quadraticCurveTo(x - 11, y - 21, x, y - 21);
      g.quadraticCurveTo(x + 11, y - 21, x + 14, y - 33); g.closePath(); g.fill(); oval(x, y - 33, 14, 5, css(IRON, -36));
      for (let i = 0; i < 16; i++) oval(x + random() * 20 - 10, y - 33 + random() * 4 - 2, 2.2, 1.5, ["#3a1a10", "#c2461c", "#f0902c"][i % 3]); g.strokeStyle = css(COPPER, 26);
      g.lineWidth = 1.7; g.beginPath(); g.ellipse(x, y - 33, 14, 5, 0, 0, 3.14); g.stroke(); for (const a of [-8, 0, 8]) oval(x + a, y - 27.4 + (a ? -1 : 1), 1.4, 1.6, css(COPPER, 50));
    },
  };
  /** A lantern with glass on four sides, with its foot at (x, y). */
  function lantern(x, y, metal, k = 1) {
    const w = 3.9 * k, t = 9 * k; shape([[x - w * .7, y], [x + w * .7, y], [x + w, y - t], [x - w, y - t]], "#ffdf8e");
    shape([[x, y], [x + w * .7, y], [x + w, y - t], [x, y - t]], "#f2b24a"); oval(x, y - t * .42, w * .4, t * .28, "#fffbe4");
    for (const [a, b] of [[-w * .7, -w], [0, 0], [w * .7, w]]) line([[x + a, y], [x + b, y - t]], css(metal, a < 0 ? 24 : -20), 1);
    line([[x - w * .8, y], [x + w * .8, y]], css(metal), 1.7);
    shape([[x - w * 1.25, y - t], [x + w * 1.25, y - t], [x + w * .4, y - t - 3.6 * k], [x - w * .4, y - t - 3.6 * k]], css(metal, 12));
    shape([[x, y - t], [x + w * 1.25, y - t], [x + w * .4, y - t - 3.6 * k], [x, y - t - 3.6 * k]], css(metal, -26)); if (isCold()) oval(x - .4, y - t - 3 * k, w * .9, 1.5, css(SNOW));
  }

  /** A round roof with twelve sides and a border of cloth. */
  function tent(x, z, R, peak, tone, pole) {
    const sides = 12;
    oval(x, z + 1, R, R * .5, css(pole, -60));
    for (let i = 0; i < sides; i++) {
      const a = i / sides * 6.283, b = (i + 1) / sides * 6.283, m = (a + b) / 2; if (Math.sin(m) < -.3) continue;
      const q = [peak, [x + Math.cos(a) * R, z + Math.sin(a) * R * .5], [x + Math.cos(b) * R, z + Math.sin(b) * R * .5]], light = -Math.cos(m) * 26 + (i % 2 ? 7 : -7);
      shape(q, css(tone, light));
      for (let k = 1; k < 8; k++) {
        const t = k / 8, p = [0, 1].map(j => [peak[0] + (q[j + 1][0] - peak[0]) * t, peak[1] + (q[j + 1][1] - peak[1]) * t]); line(p, css(tone, light - 30, .55), .8);
      }
      line([peak, q[1]], css(tone, light - 40, .5), .8);
      if (isCold()) {
        const low = [.76, .62, .8, .66].map((t, j) => { const c = [q[1][0] + (q[2][0] - q[1][0]) * j / 3, q[1][1] + (q[2][1] - q[1][1]) * j / 3]; return [peak[0] + (c[0] - peak[0]) * t, peak[1] + (c[1] - peak[1]) * t]; });
        shape([peak, ...low], css(SNOW, light * .35));
      }
      const edge = [q[1], q[2], [q[2][0], q[2][1] + 4.4], [(q[1][0] + q[2][0]) / 2, (q[1][1] + q[2][1]) / 2 + 7.4], [q[1][0], q[1][1] + 4.4]];
      if (Math.sin(m) > 0) shape(edge, i % 2 ? "#f2e8cc" : "#4f7a3e");
    }
  }

  const YARDS = {
    WOODEN_BENCH(style) {
      const z = 8; pen.shadow(.2, .36, .86, .7, 14);
      if (!style) {
        for (const u of [.24, .72]) { const [x, y] = at(u, .56); drum(x, y + 1, 4.4, 5, BEAM, { lid: css(WOOD, 30) }); } const [a, b] = [at(.1, .55, 6), at(.9, .55, 6)];
        line([[a[0], a[1] + 1], [b[0], b[1] + 1]], css(BEAM, -4), 8.4); shape([[a[0] + 1, a[1] - 4], [b[0] + 2, b[1] - 4], [b[0] - 3, b[1] + 1.6], [a[0] - 4, a[1] + 1.4]], css(WOOD, 34));
        for (const t of [.3, .7]) line([[a[0] - 4 + 5 * t, a[1] + 1 - 4.6 * t], [b[0] - 3 + 5 * t, b[1] + 1 - 4.6 * t]], css(WOOD, -12, .7), .7);
        oval(b[0], b[1] + 1.4, 3, 3.8, css(WOOD, 44)); oval(b[0], b[1] + 1.4, 1.6, 2, css(WOOD, 6)); if (isCold()) { snow(a[0] + 9, a[1] + 2, 8, 2.2); snow(b[0] - 9, b[1] - 4, 8, 2.2); }
        return;
      }
      const metal = style > 3 ? GOLD : IRON, isIron = style > 1, plank = (v, z0, c) => {
        const q = [at(.1, v, z0), at(.9, v, z0), at(.9, v + .07, z0), at(.1, v + .07, z0)]; shape(q.map(([x, y]) => [x, y + 1.6]), css(BEAM, -18)); shape(q, css(WOOD, c));
      }, back = (z0, z1, c) => { const q = [at(.1, .38, z1), at(.9, .38, z1), at(.9, .42, z0), at(.1, .42, z0)]; shape(q.map(([x, y]) => [x + .8, y + .8]), css(BEAM, -20)); shape(q, css(WOOD, c)); line([q[0], q[1]], css(WOOD, c + 40), .7); };
      for (const u of [.16, .84]) line([at(u, .4), at(u, .4, 24)], css(isIron ? metal : BEAM, isIron ? 0 : 10), 2.2); back(13, 17, -6); back(18.6, 23.4, 6);
      for (const u of [.16, .84]) line([at(u, .68), at(u, .68, z)], css(isIron ? metal : BEAM), 2.4); for (const [v, c] of [[.44, 4], [.53, 16], [.62, 26]]) plank(v, z, c);
      for (const u of [.12, .88]) {
        const arm = [at(u, .42, 16), at(u, .68, 15), at(u, .68, z)]; line(arm, css(isIron ? metal : BEAM, 16), 2); if (isIron) ball(...at(u, .69, 15.4), 1.6, metal);
      }
      if (isCold()) { for (const u of [.26, .5, .74]) snow(...at(u, .56, z), 7, 2.8); for (const u of [.3, .6]) snow(...at(u, .38, 23.6), 7, 1.4); }
    },
    BIRDHOUSE(style) {
      const [x, y] = at(.5, .5), body = style > 3 ? [226, 220, 206] : style ? [206, 188, 150] : WOOD; shade(x + 5, y, 9, 4); turned(x, y, [[2.5, 0], [1.9, 33]], BEAM);
      line([[x, y - 24], [x - 6, y - 32]], css(BEAM), 1.8); line([[x, y - 24], [x + 6, y - 32]], css(BEAM, -16), 1.8); const a = .33, b = .67, z = 33;
      const left = pen.wallLeft(a, b, b, z, z + 15), right = pen.wallRight(b, a, b, z, z + 15); shape(left, css(body, 8)); shape(right, css(body, -38));
      for (const t of [.33, .66]) { line([inside(left, 0, t), inside(left, 1, t)], css(body, -34, .6), .7); line([inside(right, 0, t), inside(right, 1, t)], css(body, -72, .6), .7); }
      const [hx, hy] = inside(left, .5, .48); oval(hx, hy, 2.9, 3.1, "#2a1a10");
      line([inside(left, .5, .84), [inside(left, .5, .84)[0] - 3.6, inside(left, .5, .84)[1] + 2.4]], css(BEAM, 20), 1.3); top(a - .06, a - .06, b + .06, b + .06, z, body.map(c => c - 20));
      shape(left, css(body, 8)); shape(right, css(body, -38)); oval(hx, hy, 2.9, 3.1, "#2a1a10"); gable(a, a, b, b, z + 15, 11, "v", roofOf(style), "planks", .09);
      for (const t of [.36]) line([at(b, a + .08, z + 11), at(b, b - .08, z + 11)], css(body, -72, .6), .7);
    },
    STORY_POLE() {
      const [x, y] = at(.5, .5), { g } = pen; shade(x + 6, y, 13, 6);
      for (let i = 0; i < 9; i++) { const a = i * .7; oval(x + Math.cos(a) * 10, y + Math.sin(a) * 4.6, 3.4, 2.2, css(STONE, random() * 24 - 12)); }
      const wood = (w, z0, z1, c) => {
        g.fillStyle = round(x, w, c, 30); g.beginPath(); g.moveTo(x - w, y - z0); g.quadraticCurveTo(x - w * 1.16, y - (z0 + z1) / 2, x - w, y - z1); g.lineTo(x + w, y - z1);
        g.quadraticCurveTo(x + w * 1.16, y - (z0 + z1) / 2, x + w, y - z0); g.ellipse(x, y - z0, w, w * .4, 0, 0, Math.PI); g.fill();
      }, eye = (a, b, r = 1.5) => { oval(x + a, y - b, r, r, "#f6ecd0"); oval(x + a + .2, y - b, r * .55, r * .6, "#241608"); }, CUT = "rgb(50 28 12 / .75)", BEAR = [122, 82, 50], OWL = [166, 122, 74], FISH = [96, 138, 128];
      wood(8.4, 0, 25, BEAR);
      for (const s of [-1, 1]) {
        ball(x + s * 6.4, y - 25, 2.9, BEAR); oval(x + s * 6.4, y - 25, 1.4, 1.4, "#5a3420"); eye(s * 3.4, 19.4); line([[x + s * 7.6, y - 11], [x + s * 2.6, y - 6]], css(BEAR, 26), 4);
        for (let i = 0; i < 3; i++) line([[x + s * (1.4 + i * 1.3), y - 5.4 + i * .1], [x + s * (1.2 + i * 1.3), y - 3.2]], "#f6ecd0", .9);
      }
      oval(x, y - 14.6, 4.2, 3.1, css(BEAR, 44)); oval(x, y - 16, 1.7, 1.2, "#241608"); line([[x - 2, y - 13], [x, y - 12.4], [x + 2, y - 13]], CUT, .9);
      wood(7.4, 27, 48, OWL); line([[x - 8, y - 26.4], [x + 8, y - 26.4]], css([178, 66, 44]), 2.2);
      for (const s of [-1, 1]) {
        shape([[x + s * 7.4, y - 44], [x + s * 14, y - 40], [x + s * 12, y - 30], [x + s * 6.6, y - 29]], css(OWL, s < 0 ? 6 : -40));
        for (let i = 0; i < 3; i++) line([[x + s * 8, y - 41 + i * 4], [x + s * 12.6, y - 38.4 + i * 3.4]], CUT, .8);
        shape([[x + s * 2.6, y - 47], [x + s * 7.6, y - 53], [x + s * 7.4, y - 46]], css(OWL, s < 0 ? 24 : -22)); oval(x + s * 3.3, y - 42, 3.2, 3.2, "#f0dcae"); eye(s * 3.3, 42, 2);
      }
      shape([[x - 1.4, y - 40.6], [x + 1.4, y - 40.6], [x, y - 36.8]], "#e0a53a");
      for (let r = 0; r < 2; r++) for (let i = -1; i < 2; i++) line([[x + i * 3.4 - 1.5, y - 34 + r * 3.4], [x + i * 3.4, y - 32.6 + r * 3.4], [x + i * 3.4 + 1.5, y - 34 + r * 3.4]], CUT, .8);
      line([[x - 6.6, y - 49], [x + 6.6, y - 49]], css([232, 214, 170]), 2); g.save(); g.translate(x, y - 61); g.fillStyle = round(0, 9, FISH, 34); g.beginPath(); g.moveTo(0, 12);
      g.quadraticCurveTo(-9, 4, -6, -6); g.quadraticCurveTo(-3, -11, 0, -11); g.quadraticCurveTo(3, -11, 6, -6); g.quadraticCurveTo(9, 4, 0, 12); g.fill(); g.restore();
      shape([[x, y - 71], [x - 8, y - 79], [x, y - 76], [x + 8, y - 79]], css(FISH, 8)); eye(-3, 54.6, 1.4); eye(3, 54.6, 1.4);
      for (let r = 0; r < 3; r++) for (let i = -1; i < 2; i++) line([[x + i * 3.6 - 1.5, y - 60 - r * 3.4], [x + i * 3.6, y - 58.4 - r * 3.4], [x + i * 3.6 + 1.5, y - 60 - r * 3.4]], "rgb(230 244 236 / .7)", .8);
      if (isCold()) { snow(x, y - 77, 6, 1.8); for (const s of [-1, 1]) snow(x + s * 11, y - 41, 3.4, 1.4); }
    },
    MUSIC_PAVILION(style) {
      const [x, y] = at(1.5, 1.5), { g } = pen, stuff = STUFFS[style], pole = style > 3 ? [232, 226, 214] : style > 2 ? COPPER : WOOD;
      ground(3, [150, 138, 110], (u, v) => isIn(u, v, 1.5, 1.5, 1.32), .5); shade(x + 8, y + 4, 62, 30); drum(x, y + 6, 62, 5, stuff);
      drum(x, y + 1, 55, 7, stuff, { lid: css(style ? stuff : WOOD, 18) }); const f = y - 6;
      for (let i = -6; i < 7; i++) { const w = Math.sqrt(1 - (i / 7) ** 2); line([[x - 51 * w, f + i * 3.6], [x + 51 * w, f + i * 3.6]], css(style ? stuff : WOOD, -26, .5), .7); }
      const posts = Array.from({ length: 8 }, (_, i) => { const a = i / 8 * 6.283 + .39; return [x + Math.cos(a) * 46, f + Math.sin(a) * 23]; }), stand = ([px, py]) => {
        turned(px, py, [[3, 0], [2, 3], [1.7, 40], [3.2, 43]], pole); if (style > 3) ball(px, py - 42, 2, GOLD);
      };
      for (const p of posts.filter(p => p[1] < f)) stand(p);
      // A drum, a harp and two stools wait for the players.
      drum(x - 18, f + 3, 8, 11, [150, 74, 48], { seams: false, lid: "#f0e2c2" }); for (let i = 0; i < 6; i++) line([[x - 25 + i * 2.8, f - 6], [x - 24 + i * 2.8, f + 4.6]], "#f0e2c2", .7);
      drum(x + 2, f + 8, 5, 6, WOOD); drum(x + 22, f + 7, 5, 6, WOOD); g.strokeStyle = css(GOLD, -20); g.lineWidth = 2.6; g.beginPath(); g.moveTo(x + 9, f + 4);
      g.quadraticCurveTo(x + 2, f - 14, x + 8, f - 21); g.quadraticCurveTo(x + 16, f - 25, x + 20, f - 16); g.lineTo(x + 10, f + 4); g.stroke();
      for (let i = 0; i < 5; i++) line([[x + 8 + i * 2.1, f - 19 + i * .6], [x + 9 + i * .8, f + 1 - i * 2.4]], "rgb(255 246 214 / .85)", .6);
      for (const p of posts.filter(p => p[1] >= f)) stand(p);
      if (style) for (const [i, j] of [[0, 1], [2, 3]]) { const [a, b] = [posts[i], posts[j]]; for (const z of [5, 11]) line([[a[0], a[1] - z], [b[0], b[1] - z]], css(pole, -14), 1.5); }
      const z = f - 42, peak = [x, z - 38];
      tent(x, z, 58, peak, [[176, 146, 84], [160, 86, 56], [98, 104, 116], [86, 134, 112], [198, 158, 74]][style], pole);
      turned(...peak, [[3.6, -3], [2, 4], [1, 9]], style > 2 ? GOLD : pole); ball(x, peak[1] - 10, 3.2, style > 1 ? GOLD : pole);
    },
    FINDERS_CAIRN() {
      const [x, y] = at(.5, .5), { g } = pen; shade(x + 5, y + 1, 18, 8); const ROWS = [[15, 9, 0], [12.4, 8, 1.4], [10, 7, -1.2], [7.4, 6, .8], [5, 5, -.4]]; let z = 0;
      for (const [w, t, dx] of ROWS) {
        const c = [150 + random() * 16, 146 + random() * 12, 134 + random() * 12], px = x + dx, py = y - z; g.fillStyle = round(px, w, c, 26); g.beginPath(); g.moveTo(px - w, py - t * .4);
        g.quadraticCurveTo(px - w * .9, py - t, px - w * .4, py - t); g.lineTo(px + w * .5, py - t * 1.04); g.quadraticCurveTo(px + w, py - t * .9, px + w, py - t * .4);
        g.quadraticCurveTo(px + w * .8, py + t * .3, px, py + t * .32); g.quadraticCurveTo(px - w * .9, py + t * .3, px - w, py - t * .4); g.fill();
        oval(px - w * .12, py - t * .86, w * .68, t * .24, css(c, 30)); line([[px - w * .7, py + t * .1], [px, py + t * .28], [px + w * .7, py + t * .1]], css(c, -70, .7), .9);
        for (let i = 0; i < w * .8; i++) oval(px + (random() * 1.6 - .8) * w, py - random() * t * .8, .8, .6, random() > .7 ? "rgb(112 140 70 / .8)" : css(c, random() * 40 - 30));
        if (isCold()) snow(px - w * .2, py - t * .95, w * .6, 1.8); z += t * .92;
      }
      const ky = y - z - 1; g.strokeStyle = css(GOLD, -46); g.lineWidth = 3.2; g.beginPath(); g.arc(x, ky - 14, 3.7, 0, 7); g.stroke(); g.strokeStyle = css(GOLD, 6); g.lineWidth = 2;
      g.stroke(); line([[x, ky - 10], [x, ky + 1]], css(GOLD, -46), 3.2); line([[x, ky - 10], [x, ky + 1]], css(GOLD, 10), 1.8);
      for (const b of [-1.4, -4.2]) line([[x, ky + b], [x + 4, ky + b]], css(GOLD, -10), 1.8); oval(x - 1.6, ky - 16.6, .9, .7, "#fff3c0");
    },
  };

  Charms.add(WATERS, { VILLAGE_FOUNTAIN: { tall: 70, isStyled: true }, FOUNDERS_STATUE: { tall: 76, isStyled: true }, SWAN_POND: { tall: 34, isFlat: true }, KINGS_FOUNTAIN: { tall: 96, isStyled: true }, CHAMPIONS_STATUE: { tall: 76, isStyled: true }, TITANS_FOOTPRINT: { tall: 40, isFlat: true } });
  Charms.add(LIGHTS, { STREET_LANTERN: { tall: 78, isStyled: true }, TOWN_FLAG: { tall: 90, isStyled: true }, RIBBON_POLE: { tall: 96 }, MOON_ARCH: { tall: 104 }, EVERBURNING_BRAZIER: { tall: 76 } });
  Charms.add(YARDS, { WOODEN_BENCH: { tall: 40, isStyled: true }, BIRDHOUSE: { tall: 76, isStyled: true }, STORY_POLE: { tall: 96 }, MUSIC_PAVILION: { tall: 110, isStyled: true }, FINDERS_CAIRN: { tall: 64 } });
}
