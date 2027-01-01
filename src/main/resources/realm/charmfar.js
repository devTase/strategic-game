"use strict";
/* The ornaments from far away: the ones of the events, and the ones of the peoples in the unknown sea. Keepsakes has the drawings of the events. They move as a whole, so the map draws them new each time, and a click finds their still picture. */
{
  const pen = Art.pen, { at } = Art, { shape, line, css, post } = pen, { oval, round, shade, leaves, snow, ground, grass, isIn } = Charms.tools, { WOOD, BEAM, STONE, LEAF, SNOW } = Charms.tones, random = () => pen.random(), DEPTH = 32;
  function still(event) {
    const { g } = pen; g.save(); g.translate(...at(1, 1)); Keepsakes.stand(g, event, { isSnowy: Charms.isWinter }); g.restore();
  }
  const moving = event => (x, y, look, g, time) => {
    g.save(); g.translate(x, y + DEPTH); Keepsakes.stand(g, event, { now: time, isSnowy: look.season === "WINTER", isDark: look.isDim }); g.restore();
  };

  const FAR = {
    FEAST_TABLE() { still("TABLE"); },
    STAR_GLOBE() { still("MILESTONE"); },
    MASONS_CRANE() { still("HAMMER"); },
    WHITE_STAG() { still("HORNS"); },
    LANTERN_ARCH() { still("LANTERNS"); },
    TROPHY_OF_LANCES() { still("LANCE"); },
  };

  // --- The treasures of the peoples in the unknown sea

  const CLOTHS = [[222, 210, 178], [204, 150, 70], [126, 132, 78], [168, 92, 62], [146, 142, 134]], GLOW = "200 176 255";
  const stones = (x, y, rx, ry, n) => { for (let i = 0; i < n; i++) { const a = i / n * 6.283 + random() * .3, px = x + Math.cos(a) * rx, py = y + Math.sin(a) * ry, r = 4 + random() * 2.6; oval(px + 1, py + 1, r, r * .6, "rgb(30 24 14 / .35)"); oval(px, py, r, r * .66, css(STONE, random() * 24 - 14)); oval(px - r * .25, py - r * .2, r * .5, r * .26, css(Charms.isWinter ? SNOW : STONE, 34)); } };
  /** The envelopes in the tree: where each one hangs, and how long its string is. */
  const LETTERS = [[-34, -50, 9], [-22, -42, 13], [-9, -38, 8], [6, -37, 14], [19, -41, 9], [33, -49, 12]];

  const SEA = {
    PATCHWORK_MAST() {
      const [x, y] = at(1, 1), { g } = pen; ground(2, [140, 124, 96], (u, v) => isIn(u, v, 1, 1, .7), .5); shade(x + 6, y + 2, 34, 15, .26); stones(x, y, 17, 9, 10);
      line([[x, y], [x, y - 124]], css(BEAM, -12), 6.4); line([[x - 1.4, y - 2], [x - 1.4, y - 122]], css(WOOD, 24), 2); for (const z of [16, 62, 108]) line([[x - 3.6, y - z], [x + 3.6, y - z + 1]], "#cdb98a", 2.6);
      const top = t => [x - 36 + t * 72, y - 104 + t * 12 + Math.sin(t * 3.14) * 1.6], low = t => [x - 31 + t * 64 + 3, y - 40 + t * 9 + Math.sin(t * 3.14) * 9], on = (s, t) => { const [a, b] = top(s), [c, d] = low(s), k = Math.sin(t * 3.14) * 5; return [a + (c - a) * t + k, b + (d - b) * t]; };
      for (let i = 0; i < 4; i++) for (let j = 0; j < 4; j++) {
        const q = [on(i / 4, j / 4), on((i + 1) / 4, j / 4), on((i + 1) / 4, (j + 1) / 4), on(i / 4, (j + 1) / 4)]; shape(q, css(CLOTHS[(i * 3 + j * 2 + (i * j) % 2) % 5], 22 - i * 9 - Math.abs(j - 1) * 7 + random() * 8));
        g.setLineDash([2.4, 2]); line([q[0], q[1]], "rgb(60 40 20 / .55)", .9); line([q[0], q[3]], "rgb(60 40 20 / .55)", .9); g.setLineDash([]);
      }
      line([on(0, 0), on(0, .5), on(0, 1), on(.5, 1), on(1, 1)], "rgb(60 40 20 / .5)", 1); const [a, b] = on(.62, .4); shape([[a, b - 5], [a + 6, b + 3], [a - 6, b + 4]], css(CLOTHS[0], 26)); line([[a - 4, b + 2], [a, b - 3], [a + 4, b + 2]], "rgb(60 40 20 / .6)", .7);
      line([[x - 40, y - 105], [x + 40, y - 91]], css(BEAM, -10), 4.4); line([[x - 39, y - 106.2], [x + 39, y - 92.2]], css(WOOD, 30), 1.4); line([[x, y - 118], [x - 38, y - 105]], "rgb(80 64 40 / .8)", .9); line([[x, y - 118], [x + 38, y - 92]], "rgb(80 64 40 / .8)", .9);
      for (const s of [-1, 1]) line([low(s < 0 ? 0 : 1), [x + s * 27, y + 4]], "rgb(80 64 40 / .8)", .9);
      if (Charms.isWinter) { for (let i = 0; i < 8; i++) snow(x - 34 + i * 9.6, y - 106 + i * 1.8, 5.4, 1.9); snow(x, y + 1, 12, 5); }
    },
    HUMMING_STONE() {
      const [x, y] = at(.5, .5), { g } = pen, tone = [132, 126, 146]; shade(x + 5, y + 1, 19, 9); if (!Charms.isWinter) for (let i = 0; i < 14; i++) grass(x - 17 + random() * 34, y + 2 + random() * 6, 4 + random() * 4, LEAF);
      g.fillStyle = round(x, 15, tone, 34); g.beginPath(); g.moveTo(x - 14, y + 2); g.bezierCurveTo(x - 17, y - 22, x - 13, y - 48, x - 3, y - 54); g.bezierCurveTo(x + 9, y - 56, x + 14, y - 34, x + 14, y + 1); g.quadraticCurveTo(x, y + 8, x - 14, y + 2); g.fill();
      for (let i = 0; i < 26; i++) oval(x - 11 + random() * 22, y - 2 - random() * 42, .8 + random(), .6 + random() * .6, css(tone, random() * 50 - 30, .6));
      oval(x + 1, y - 37, 6.6, 8.6, css(tone, -44)); oval(x + 2, y - 36, 4.8, 7, "#241f34"); line([[x - 9, y - 12], [x - 5, y - 17], [x - 1, y - 11], [x + 3, y - 17], [x + 7, y - 12]], `rgb(${GLOW})`, 1.7);
      for (const s of [-7, 0, 6]) oval(x + s, y - 5, 1.3, 1, `rgb(${GLOW})`); if (Charms.isWinter) { snow(x - 1, y - 53, 6, 2.6); snow(x - 10, y + 3, 7, 2.6); }
    },
    SNAIL_SHELL() {
      const [x, y] = at(1, 1), { g } = pen, warm = [206, 138, 92], pale = [240, 208, 160], cx = x - 4, cy = y - 30; ground(2, [120, 132, 78], (u, v) => isIn(u, v, 1, 1, .8), .4); shade(x + 6, y + 3, 46, 20);
      shape([[x - 4, y + 7], [x + 34, y + 9], [x + 46, y - 1], [x + 34, y - 15], [x + 12, y - 18]], css(pale, -26));
      for (let i = 0; i < 9; i++) { const k = 1 - i * .108, r = 37 * k, ox = cx + (1 - k) * 8, oy = cy + (1 - k) * 4; oval(ox, oy, r, r * .96, css(i % 2 ? pale : warm, 12 - i * 3)); g.strokeStyle = css(warm, -62, .6); g.lineWidth = 1; g.beginPath(); g.ellipse(ox, oy, r, r * .96, 0, 0, 7); g.stroke(); }
      for (let i = 0; i < 22; i++) { const a = i / 22 * 6.283; line([[cx + Math.cos(a) * 36, cy + Math.sin(a) * 34.4], [cx + Math.cos(a) * 32.6, cy + Math.sin(a) * 31]], css(warm, -44, .6), 1.5); }
      oval(cx - 15, cy - 19, 9, 5, "rgb(255 250 232 / .4)", -.7); const [dx, dy] = [x + 25, y + 4];
      g.fillStyle = "#7a5230"; g.beginPath(); g.moveTo(dx - 8, dy); g.lineTo(dx - 8, dy - 13); g.arc(dx, dy - 13, 8, Math.PI, 0); g.lineTo(dx + 8, dy + 1); g.closePath(); g.fill(); g.strokeStyle = "#4e3319"; g.lineWidth = 1.8; g.stroke();
      line([[dx, dy - 20], [dx, dy]], "#5b3c20", 1); oval(dx + 4.6, dy - 8, 1.3, 1.3, "#e8c25c"); stones(x + 20, y + 15, 12, 3, 4); if (!Charms.isWinter) for (let i = 0; i < 20; i++) grass(x - 40 + random() * 48, y + 4 + random() * 7, 5 + random() * 5, LEAF);
      if (Charms.isWinter) { for (let i = 0; i < 7; i++) { const a = -2.5 + i * .3; snow(cx + Math.cos(a) * 33, cy + Math.sin(a) * 33, 9, 4); } snow(x - 30, y + 6, 12, 4); }
    },
    LETTER_TREE() {
      const [x, y] = at(1, 1), { g } = pen, bark = [112, 80, 54], COLOUR = { SPRING: [122, 164, 84], SUMMER: [84, 128, 66], AUTUMN: [204, 138, 58] }[Charms.season]; shade(x + 6, y + 2, 44, 19);
      const limb = (a, b, c, w) => { for (const [colour, wide, dx] of [[css(bark, -14), w, 0], [css(bark, 34, .6), w * .3, -w * .24]]) { g.strokeStyle = colour; g.lineWidth = wide; g.lineCap = "round"; g.beginPath(); g.moveTo(a[0] + dx, a[1]); g.quadraticCurveTo(b[0] + dx, b[1], c[0] + dx, c[1]); g.stroke(); } };
      shape([[x - 12, y + 4], [x - 5, y - 12], [x + 5, y - 12], [x + 13, y + 5], [x, y + 2]], css(bark, -18)); limb([x, y - 2], [x - 5, y - 24], [x + 1, y - 46], 10);
      const ARMS = [[-40, -62], [-24, -78], [-4, -90], [18, -82], [38, -64], [26, -54], [-26, -54]]; for (const [a, b] of ARMS) limb([x, y - 34], [x + a * .4, y + b * .68], [x + a, y + b], 4);
      if (COLOUR) for (const [a, b, r] of [[-32, -62, 17], [32, -63, 17], [0, -62, 19], [-20, -80, 17], [21, -81, 17], [0, -92, 15], [0, -77, 19]]) leaves(x + a, y + b, r, r * .78, COLOUR, 13);
      else { for (const [a, b] of ARMS) for (let i = 0; i < 4; i++) { const px = x + a * (.62 + i * .12), py = y + b * (.74 + i * .08); limb([px, py], [px + a * .1, py - 5], [px + random() * 16 - 8, py - 7 - random() * 8], 1.3); } for (const [a, b] of ARMS) line([[x + a * .5, y + b * .76 - 2], [x + a, y + b - 2]], css(SNOW), 2.6); snow(x, y + 2, 20, 7); }
      const [bx, by] = at(1.62, 1.5); shade(bx + 2, by, 9, 4); line([[bx, by], [bx, by - 15]], css(BEAM), 3); shape([[bx - 7, by - 14], [bx + 7, by - 14], [bx + 7, by - 24], [bx - 7, by - 24]], "#a4653a"); shape([[bx - 8.6, by - 23], [bx + 8.6, by - 23], [bx, by - 30]], Charms.isWinter ? css(SNOW) : "#6f4522"); line([[bx - 4, by - 19], [bx + 4, by - 19]], "#3a2212", 1.6);
    },
  };
  /** Something that hangs on a string and moves in the wind. */
  function letter(g, x, y, long, time, i) {
    const turn = Math.sin(time / 900 + i * 1.7) * .16; g.save(); g.translate(x, y); g.rotate(turn); g.strokeStyle = "rgb(90 70 44 / .9)"; g.lineWidth = .8; g.beginPath(); g.moveTo(0, 0); g.lineTo(0, long); g.stroke();
    if (i % 3 === 1) { g.fillStyle = "rgb(140 190 170 / .85)"; g.beginPath(); g.roundRect(-3, long + 3, 6, 10, 2.4); g.fill(); g.fillRect(-1.3, long, 2.6, 4); g.fillStyle = "#f8efd2"; g.fillRect(-1.6, long + 5, 3.2, 6); } else {
      g.fillStyle = i % 2 ? "#f0e0b4" : "#f8efd2"; g.fillRect(-6, long, 12, 8.4); g.strokeStyle = "#a8895a"; g.lineWidth = .7; g.strokeRect(-6, long, 12, 8.4); g.beginPath(); g.moveTo(-6, long); g.lineTo(0, long + 4.8); g.lineTo(6, long); g.stroke(); g.fillStyle = "#b5432f"; g.beginPath(); g.arc(0, long + 4.8, 1.5, 0, 7); g.fill();
    }
    g.restore();
  }
  Object.assign(Charms.LIFE, {
    PATCHWORK_MAST(x, y, look, g, time) {
      const w = i => Math.sin(time / 260 + i * .9) * i * .7; g.fillStyle = "#cc9646"; g.beginPath(); g.moveTo(x, y + DEPTH - 125); for (const i of [1, 2, 3]) g.lineTo(x + i * 8, y + DEPTH - 124 + i * 1.6 + w(i)); for (const i of [2, 1, 0]) g.lineTo(x + i * 8, y + DEPTH - 114 - i * 2 + w(i)); g.fill();
    },
    /** The stone hums: rings go out of its hole. */
    HUMMING_STONE(x, y, look, g, time) {
      for (const shift of [0, .5]) { const t = (time / 3000 + shift) % 1; g.strokeStyle = `rgb(${GLOW} / ${.75 * (1 - t)})`; g.lineWidth = 1.5; g.beginPath(); g.ellipse(x + 2, y + 16 - 36, 6 + t * 20, 8 + t * 20, 0, 0, 7); g.stroke(); }
      Charms.glow(g, x + 2, y - 20, 15 + Math.sin(time / 700) * 2, look.isDim ? .55 : .3);
    },
    LETTER_TREE(x, y, look, g, time) { LETTERS.forEach(([a, b, long], i) => letter(g, x + a, y + DEPTH + b, long, time, i)); },
  });
  Charms.add(SEA, { PATCHWORK_MAST: { tall: 100 }, HUMMING_STONE: { tall: 46 }, SNAIL_SHELL: { tall: 44 }, LETTER_TREE: { tall: 82 } });

  Charms.add(FAR, {
    FEAST_TABLE: { tall: 40, isMoving: true }, STAR_GLOBE: { tall: 68, isMoving: true }, MASONS_CRANE: { tall: 100, isMoving: true },
    WHITE_STAG: { tall: 92, isMoving: true }, LANTERN_ARCH: { tall: 104, isMoving: true }, TROPHY_OF_LANCES: { tall: 96, isMoving: true },
  });
  Object.assign(Charms.LIFE, {
    FEAST_TABLE: moving("TABLE"), STAR_GLOBE: moving("MILESTONE"), MASONS_CRANE: moving("HAMMER"), WHITE_STAG: moving("HORNS"), LANTERN_ARCH: moving("LANTERNS"), TROPHY_OF_LANCES: moving("LANCE"),
  });
  Charms.LAMPS.LANTERN_ARCH = [-16, 120];
}
