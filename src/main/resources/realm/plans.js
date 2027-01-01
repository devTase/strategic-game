"use strict";
/* The pictures of the buildings that only the player has, from the well to the treasury. They use the tools of {@code Art}. */
{
  const pen = Art.pen, { at } = Art, { shape, line, inside, wallLeft, wallRight, box, roofArea, gable, pyramid, knob, turret, door, windowAt, yard, shadow, barrel, crate, sack, logs, fence, post, chimney, top, css, roofOf, bodyOf, baseOf, random } = pen;
  /** The flat stones of the beacon, under snow in the winter. */
  const step = (a, b, z) => top(a, a, b, b, z, pen.isWhite ? SNOW : [156, 150, 136]);
  const PLANK = [138, 102, 64], BEAM = [74, 50, 30], STRAW = [214, 178, 96], SAND = [196, 172, 124], GOLD = [240, 196, 84], GRASS = [104, 132, 62], SNOW = [238, 243, 250];

  function oval(x, y, rx, ry, colour) { const { g } = pen; g.fillStyle = colour; g.beginPath(); g.ellipse(x, y, rx, ry, 0, 0, 7); g.fill(); }
  /** A ring of stones around something. */
  function ring(u, v, r, tall, colour, middle) {
    const { g } = pen, [x, y] = at(u, v), rx = r * 45, ry = rx / 2, light = g.createLinearGradient(x - rx, 0, x + rx, 0);
    light.addColorStop(0, css(colour, 18)); light.addColorStop(.5, css(colour, -6)); light.addColorStop(1, css(colour, -62));
    g.fillStyle = light; g.beginPath(); g.ellipse(x, y, rx, ry, 0, 0, Math.PI); g.lineTo(x - rx, y - tall); g.ellipse(x, y - tall, rx, ry, 0, Math.PI, 0, true); g.closePath(); g.fill();
    for (let a = .25; a < 3.1; a += .42) line([[x + Math.cos(a) * rx, y - tall + Math.sin(a) * ry], [x + Math.cos(a) * rx, y + Math.sin(a) * ry]], css(colour, -60, .5), .7);
    line(Array.from({ length: 9 }, (_, i) => [x + Math.cos(Math.PI * i / 8) * rx, y - tall / 2 + Math.sin(Math.PI * i / 8) * ry]), css(colour, -60, .5), .7);
    oval(x, y - tall, rx, ry, css(colour, 26)); oval(x, y - tall, rx * .74, ry * .72, middle);
  }
  /** A heap with a round top. */
  function heap(u, v, wide, tall, colour) {
    const { g } = pen, [x, y] = at(u, v), light = g.createLinearGradient(x - wide, 0, x + wide, 0); light.addColorStop(0, css(colour, 24)); light.addColorStop(1, css(colour, -48));
    g.fillStyle = light; g.beginPath(); g.moveTo(x - wide, y); g.quadraticCurveTo(x - wide * .3, y - tall * 1.5, x + wide * .2, y - tall); g.quadraticCurveTo(x + wide * .8, y - tall * .5, x + wide, y); g.ellipse(x, y, wide, wide * .3, 0, 0, Math.PI); g.fill();
    for (let i = 0; i < wide * 3; i++) { const k = random() * 2 - 1; g.fillStyle = css(colour, random() * 70 - 25); g.fillRect(x + k * wide * .8, y + 1 - random() * tall * .8 * (1 - Math.abs(k)), 1.5, 1.1); }
  }
  /** A board on a post, with a small picture. */
  function board(u, v, tall, draw) {
    post(u, v, 0, tall + 3, 2.2); const [x, y] = at(u, v, tall);
    line([[x, y], [x + 13, y]], css(BEAM), 1.8); shape([[x + 2, y + 2], [x + 13, y + 2], [x + 13, y + 14], [x + 2, y + 14]], css(BEAM, -14)); shape([[x + 3.2, y + 3.2], [x + 11.8, y + 3.2], [x + 11.8, y + 12.8], [x + 3.2, y + 12.8]], css(PLANK, 24)); draw(x + 7.5, y + 8);
  }
  function rock(u, v, r) { const [x, y] = at(u, v), c = [142, 138, 128]; shape([[x - r, y], [x - r * .7, y - r * .8], [x + r * .1, y - r * 1.1], [x + r, y - r * .3], [x + r * .8, y + r * .3]], css(c, 10)); shape([[x + r * .1, y - r * 1.1], [x + r, y - r * .3], [x + r * .8, y + r * .3], [x, y - r * .1]], css(c, -34)); if (pen.isWhite) shape([[x - r * .7, y - r * .8], [x + r * .1, y - r * 1.1], [x + r * .7, y - r * .5], [x, y - r * .5]], css(SNOW)); }
  /** A lawn, or snow in the winter. */
  function lawn(u0, v0, u1, v1, colour = GRASS) { shape([at(u0, v0), at(u1, v0), at(u1, v1), at(u0, v1)], css(pen.isWhite ? [214, 220, 226] : colour)); }

  const PLANS = {
    WELL(age) {
      yard(1, [150, 138, 112], .8); shadow(.24, .2, .8, .74, 26);
      post(.5, .14, 0, 32, 2.6); ring(.5, .5, .33, 12, age > 3 ? [214, 208, 194] : age > 2 ? [158, 100, 76] : [156, 150, 136], "#17303c");
      const [x, y] = at(.5, .5, 12), [bx, by] = at(.5, .5, 18); oval(x - 1, y + .8, 9, 3.4, "#3d86a6"); oval(x - 4, y, 3.4, 1.1, "#a8dcec");
      line([at(.5, .14, 27), at(.5, .86, 27)], css(BEAM, 10), 3); line([[bx, by - 10], [bx, by + 1]], "#d8c79a", 1.1);
      shape([[bx - 4, by], [bx + 4, by], [bx + 3, by + 7], [bx - 3, by + 7]], css(PLANK, 8)); line([[bx - 4, by + 2.4], [bx + 4, by + 2.4]], "#4a4440", 1);
      post(.5, .86, 0, 32, 2.6); line([at(.5, .86, 27), at(.66, .92, 24), at(.66, .92, 19)], "#4a4440", 1.5);
      gable(.2, .12, .8, .88, 31, 15, "v", roofOf(age), "planks", .08);
      return { height: 52 };
    },
    GRANARY(age) {
      const roof = roofOf(age), body = bodyOf(age);
      yard(2, [168, 146, 98], .8); shadow(.3, .3, 1.7, 1.5, 58);
      turret(.56, .62, .4, 0, 50, body, roof); turret(1.4, .62, .4, 0, 50, body, roof);
      // A house between the two round stores, with its door above the ground.
      box(.62, .7, 1.4, 1.3, 0, 8, "stone"); box(.62, .7, 1.4, 1.3, 8, 34, "planks"); gable(.62, .7, 1.4, 1.3, 34, 22, "v", roof, "planks");
      const [x, y] = at(1.01, 1.31, 16); shape([[x - 7, y - 14], [x + 7, y - 10], [x + 7, y + 4], [x - 7, y]], "#2a1c10"); shape([[x - 6, y - 5], [x + 6, y - 2], [x + 6, y + 3.4], [x - 6, y - .6]], css(GOLD, -10));
      heap(1.12, 1.66, 17, 13, STRAW); line([at(.72, 1.72), at(.84, 1.32, 24)], css(PLANK, 18), 1.5); line([at(.86, 1.8), at(.98, 1.36, 24)], css(PLANK, 18), 1.5);
      for (let i = 1; i < 6; i++) { const [a, b] = at(.72 + .12 * i / 6, 1.72 - .4 * i / 6, 4 * i), [c, d] = at(.86 + .12 * i / 6, 1.8 - .44 * i / 6, 4 * i); line([[a, b], [c, d]], css(PLANK), 1.2); }
      sack(1.62, 1.42); sack(1.74, 1.5, "#b89e6c"); sack(1.72, 1.3, "#d8c69a"); sack(.4, 1.6); sack(.32, 1.44, "#b89e6c");
      return { flags: [at(1.01, .7, 56)], height: 84 };
    },
    TAVERN(age) {
      const roof = roofOf(age), body = age > 2 ? bodyOf(age) : "plaster";
      yard(3, [150, 124, 84], .8); shadow(.4, .4, 2.5, 1.9, 60);
      box(.35, .35, 1.4, 2.05, 0, 7, "stone"); box(.35, .35, 1.4, 2.05, 7, 46, body); chimney(.55, .7, 60, 92); gable(.35, .35, 1.4, 2.05, 46, 34, "v", roof, "plaster");
      box(1.4, .5, 2.6, 1.6, 0, 7, "stone"); box(1.4, .5, 2.6, 1.6, 7, 34, body); chimney(2.2, .7, 46, 74); gable(1.4, .5, 2.6, 1.6, 34, 28, "u", roof, "plaster");
      lamps([["left", .5, .74, 2.05, 14, 26], ["left", .96, 1.2, 2.05, 14, 26], ["left", .72, .98, 2.05, 33, 43], ["left", 2.05, 2.36, 1.6, 13, 25], ["right", .7, .96, 2.6, 13, 25], ["right", 1.16, 1.42, 2.6, 13, 25]]);
      door("left", 1.55, 1.86, 1.6, 23); board(1.52, 2.18, 34, mug);
      // Tables with benches in front of the house.
      for (const [u, v] of [[1.95, 2.1], [2.35, 2.5]]) table(u, v);
      barrel(.6, 2.35); barrel(.8, 2.4); barrel(.7, 2.55); barrel(2.75, 1.85); crate(2.7, 1.2);
      return { flags: [at(.88, 2.1, 82)], smoke: [at(.63, .78, 94), at(2.28, .78, 76)], height: 100 };
    },
    LIGHTHOUSE(age) {
      const { g } = pen, body = age > 2 ? bodyOf(age) : "stone", [x, y] = at(1, 1), tall = 112;
      yard(2, [166, 156, 132], .7); shadow(.7, .6, 1.4, 1.3, 120);
      for (const [u, v, r] of [[.3, .9, 10], [.6, .4, 9], [1.5, .5, 11]]) rock(u, v, r);
      turret(1, 1, .56, 0, 12, "stone"); turret(1, 1, .44, 12, tall, body);
      // Light bands, so nobody takes it for a tower of a castle.
      for (const z of [38, 78]) { const r = 19.8; g.fillStyle = "rgb(244 238 222 / .82)"; g.beginPath(); g.ellipse(x, y - z, r, r / 2, 0, 0, Math.PI); g.lineTo(x - r, y - z - 15); g.ellipse(x, y - z - 15, r, r / 2, 0, Math.PI, 0, true); g.closePath(); g.fill(); g.fillStyle = "rgb(40 34 26 / .26)"; g.beginPath(); g.moveTo(x + r * .3, y - z + r * .47); g.quadraticCurveTo(x + r * .8, y - z + r * .4, x + r, y - z); g.lineTo(x + r, y - z - 15); g.quadraticCurveTo(x + r * .8, y - z - 15 + r * .4, x + r * .3, y - z - 15 + r * .47); g.closePath(); g.fill(); }
      for (const z of [30, 70]) { shape([[x - 9, y - z + 5], [x - 4, y - z + 7], [x - 4, y - z - 3], [x - 6.5, y - z - 7], [x - 9, y - z - 5]], "#2a2018"); }
      shape([[x - 5, y + 8], [x + 5, y + 8], [x + 5, y - 7], [x, y - 12], [x - 5, y - 7]], "#3a2616"); lantern(x, y - tall, roofOf(age), age);
      for (const [u, v, r] of [[.4, 1.6, 9], [1.7, 1.2, 10], [1.2, 1.75, 11]]) rock(u, v, r);
      return { fire: [[x, y - tall - 9]], height: 168 };
    },
    INFIRMARY(age) {
      const roof = roofOf(age), body = age > 2 ? bodyOf(age) : age ? "stone" : "plaster";
      yard(3, [150, 142, 116], .7); shadow(.4, .3, 2.6, 1.4, 50);
      box(.35, .3, 2.65, 1.3, 0, 7, baseOf(age)); box(.35, .3, 2.65, 1.3, 7, 36, body); gable(.35, .3, 2.65, 1.3, 36, 30, "u", roof, "plaster");
      windowAt("right", .66, .94, 2.65, 14, 28); for (const u of [.5, 1, 1.95, 2.35]) windowAt("left", u, u + .2, 1.3, 16, 28);
      box(1.3, 1.2, 1.8, 1.66, 0, 30, body); gable(1.3, 1.2, 1.8, 1.66, 30, 18, "v", roof, "plaster"); door("left", 1.4, 1.7, 1.66, 22); leaf(...at(1.55, 1.8, 37), 5.4);
      // White cloth on a line, and beds of herbs.
      post(.3, 1.75, 0, 20, 2); post(1.1, 2.1, 0, 20, 2); line([at(.3, 1.75, 19), at(.7, 1.92, 17), at(1.1, 2.1, 19)], "#cbbf9c", 1);
      for (let i = 0; i < 4; i++) { const u = .38 + i * .18, v = 1.79 + i * .08; shape([at(u, v, 18), at(u + .14, v + .06, 18), at(u + .14, v + .06, 5 + i % 2 * 2), at(u, v, 5)], i % 2 ? "#e4ddcc" : "#f6f1e4"); }
      herbs(1.95, 1.7); herbs(1.95, 2.25); herbs(.7, 2.4); barrel(2.75, 1.5);
      return { flags: [at(2.6, .8, 66)], smoke: [at(.7, .6, 62)], height: 84 };
    },
    TRAINING_YARD(age) {
      yard(3); lawn(.15, .15, 2.85, 2.85, SAND); const { g } = pen;
      for (let i = 0; i < 160; i++) { const [x, y] = at(.2 + random() * 2.6, .2 + random() * 2.6); g.fillStyle = css(pen.isWhite ? [206, 212, 218] : SAND, random() * 44 - 26, .6); g.fillRect(x, y, 2.4, 1.2); }
      fence([[.12, 2.88], [.12, .12], [2.88, .12]]);
      // An open house for the weapons at the back.
      box(.35, .3, 1.9, .46, 0, 30, age > 1 ? bodyOf(age) : "planks"); for (let i = 0; i < 5; i++) { const u = .5 + i * .28; line([at(u, .6, 1), at(u + .08, .46, 27)], css(PLANK, 26), 1.7); const [x, y] = at(u + .08, .46, 27); shape([[x - 2, y + 2], [x + .6, y - 6], [x + 2.4, y + 2]], "#d4dae0"); }
      for (const u of [.36, 1.12, 1.88]) post(u, 1, 0, 26); roofArea([at(.24, .3, 40), at(2, .3, 40), at(2.02, 1.14, 24), at(.22, 1.14, 24)], roofOf(age), 1.7, 1); line([at(.22, 1.14, 24), at(2.02, 1.14, 24)], css(BEAM), 1.8);
      target(2.35, .55); target(2.55, 1.15);
      dummy(.75, 1.75); dummy(1.45, 2.2); dummy(2.1, 1.85); crate(.3, 2.3); barrel(.42, 2.72);
      fence([[2.88, .12], [2.88, 2.88], [1.9, 2.88]]); fence([[1.1, 2.88], [.12, 2.88]]);
      return { flags: [at(1.1, 2.88, 10), at(1.9, 2.88, 10)], height: 62 };
    },
    BEACON(age) {
      const body = age > 2 ? bodyOf(age) : "stone";
      yard(2, [150, 142, 124], .7); shadow(.3, .3, 1.7, 1.6, 86); logs(.15, 1.7, "u", 2);
      box(.2, .2, 1.72, 1.72, 0, 24, "stone"); step(.2, 1.72, 24); box(.38, .38, 1.54, 1.54, 24, 54, body); step(.38, 1.54, 54); box(.56, .56, 1.36, 1.36, 54, 80, body); step(.5, 1.42, 80);
      // Steps in front, up to the fire.
      for (let i = 0; i < 6; i++) box(.8, 1.72 + (5 - i) * .05, 1.1, 1.77 + (5 - i) * .05, 0, 4 + i * 4, "stone");
      line([at(1.28, 1.54, 24), at(1.28, 1.38, 80)], css(PLANK, 10), 1.5); line([at(1.12, 1.54, 24), at(1.12, 1.38, 80)], css(PLANK, 10), 1.5); for (let z = 30; z < 80; z += 7) line([at(1.12, 1.54 - (z - 24) * .0029, z), at(1.28, 1.54 - (z - 24) * .0029, z)], css(PLANK, 10), 1.2);
      const [x, y] = at(.96, .96, 80); basket(x, y);
      return { fire: [[x - 9, y - 21], [x + 9, y - 21], [x, y - 17], [x - 4, y - 27], [x + 5, y - 28]], smoke: [[x, y - 50]], height: 128 };
    },
    MENAGERIE(age) {
      yard(3); lawn(.12, .12, 2.88, 2.88); fence([[.1, 2.9], [.1, .1], [2.9, .1]]);
      box(.3, .3, 1.15, 1.1, 0, 26, bodyOf(age)); door("left", .55, .88, 1.1, 19); gable(.3, .3, 1.15, 1.1, 26, 22, "u", roofOf(age), "planks");
      const [px, py] = at(.95, 2.2); oval(px, py, 31, 14, "#8d8672"); oval(px, py, 28, 12, pen.isWhite ? "#cfe2ee" : "#3f8cae"); oval(px - 9, py - 3, 10, 3, pen.isWhite ? "#f0f7fc" : "#8cc8de");
      cage(...at(1.95, 1.15), age); nest(2.35, 2.3); nest(1.8, 2.55); bush(.4, 1.55); bush(2.65, .4); bush(2.65, 1.75);
      fence([[2.9, .1], [2.9, 2.9], [1.9, 2.9]]); fence([[1.3, 2.9], [.1, 2.9]]);
      return { flags: [at(1.3, 2.9, 10)], height: 88 };
    },
    TREASURY(age) {
      const body = age ? age > 1 ? bodyOf(age) : "stone" : "stone", roof = roofOf(Math.max(1, age));
      yard(3, [160, 150, 126], .8); shadow(.35, .35, 2.6, 2.4, 66);
      for (let i = 0; i < 2; i++) box(.2 + i * .08, .2 + i * .08, 2.72 - i * .08, 2.62 - i * .08, i * 4, i * 4 + 4, baseOf(age));
      turret(.5, .5, .24, 8, 66, body, roof); box(.45, .45, 2.45, 2.35, 8, 50, body); box(.38, .38, 2.52, 2.42, 50, 58, baseOf(age)); pyramid(.5, .5, 2.4, 2.3, 58, 38, roof, .04);
      turret(2.45, .5, .24, 8, 66, body, roof); turret(.5, 2.35, .24, 8, 66, body, roof);
      for (const v of [.85, 1.25]) bars(wallRight(2.45, v, v + .24, 24, 38)); bars(wallLeft(.75, .95, 2.35, 24, 38)); bars(wallLeft(1.92, 2.12, 2.35, 24, 38));
      vault(...at(1.44, 2.35, 26)); turret(2.45, 2.35, .24, 8, 66, body, roof);
      heap(2.05, 2.75, 12, 9, GOLD); heap(2.78, 1.9, 9, 7, GOLD); crate(.75, 2.68); crate(1, 2.72, .13);
      return { flags: [at(1.45, 1.4, 96)], height: 112 };
    },
  };

  /** Windows with light in them. */
  function lamps(list) { for (const [side, a, b, fixed, z0, z1] of list) { windowAt(side, a, b, fixed, z0, z1); const q = side === "left" ? wallLeft(a, b, fixed, z0, z1) : wallRight(fixed, a, b, z0, z1); shape([inside(q, .2, .18), inside(q, .8, .18), inside(q, .8, .86), inside(q, .2, .86)], side === "left" ? "rgb(255 206 104 / .85)" : "rgb(226 164 70 / .85)"); line([inside(q, .5, 0), inside(q, .5, 1)], css(BEAM), 1); line([inside(q, 0, .5), inside(q, 1, .5)], css(BEAM), 1); } }
  function mug(x, y) { shape([[x - 3, y - 2.4], [x + 1.6, y - 2.4], [x + 1.6, y + 3.6], [x - 3, y + 3.6]], "#c98a2c"); oval(x - .7, y - 2.8, 2.9, 1.6, "#fff6dc"); line([[x + 1.8, y - 1], [x + 3.6, y - .6], [x + 3.4, y + 1.8], [x + 1.8, y + 2]], "#8a5a1c", 1.1); }
  function table(u, v) {
    for (const d of [-.17, .17]) shape([at(u - .24, v + d - .04, 5), at(u + .24, v + d - .04, 5), at(u + .24, v + d + .04, 5), at(u - .24, v + d + .04, 5)], css(PLANK, -20));
    for (const [a, b] of [[-.2, .07], [.2, .07], [.2, -.07]]) line([at(u + a, v + b), at(u + a, v + b, 9)], css(BEAM), 1.6);
    shape([at(u - .26, v - .1, 9.5), at(u + .26, v - .1, 9.5), at(u + .26, v + .1, 9.5), at(u - .26, v + .1, 9.5)], css(PLANK, 26)); for (const k of [-.14, .1]) { const [x, y] = at(u + k, v, 10); shape([[x - 1.5, y], [x + 1.5, y], [x + 1.5, y - 4], [x - 1.5, y - 4]], "#c98a2c"); oval(x, y - 4, 1.7, .9, "#fff6dc"); }
  }
  /** The room for the light on the top of the lighthouse. */
  function lantern(x, y, roof, age) {
    const { g } = pen, stone = age > 3 ? [224, 218, 204] : [150, 144, 130]; oval(x, y + 2, 26, 13, css(stone, -44)); oval(x, y - 1, 26, 13, css(stone, 12));
    const glow = g.createRadialGradient(x, y - 14, 2, x, y - 14, 46); glow.addColorStop(0, "rgb(255 226 140 / .75)"); glow.addColorStop(1, "rgb(255 210 110 / 0)"); g.fillStyle = glow; g.fillRect(x - 48, y - 62, 96, 96);
    shape([[x - 12, y + 3], [x + 12, y + 3], [x + 12, y - 25], [x - 12, y - 25]], "rgb(255 220 130 / .85)"); oval(x, y + 3, 12, 6, "rgb(255 220 130 / .85)");
    for (const k of [-12, -5, 5, 12]) line([[x + k, y + (Math.abs(k) > 6 ? 3 : 8)], [x + k, y - 24]], "#4a4038", 1.8);
    for (let a = 0; a <= 3.15; a += .35) { const [px, py] = [x + Math.cos(a) * 25, y - 1 + Math.sin(a) * 12.5]; line([[px, py], [px, py - 8]], "#4a4038", 1.2); } line(Array.from({ length: 10 }, (_, i) => [x + Math.cos(i * .35) * 25, y - 9 + Math.sin(i * .35) * 12.5]), "#4a4038", 1.4);
    const colour = { thatch: [176, 146, 84], tiles: [160, 86, 56], slate: [98, 104, 116], copper: [86, 134, 112], gilt: [198, 158, 74] }[roof], cone = g.createLinearGradient(x - 17, 0, x + 17, 0); cone.addColorStop(0, css(colour, 26)); cone.addColorStop(1, css(colour, -56));
    g.fillStyle = cone; g.beginPath(); g.ellipse(x, y - 24, 17, 8, 0, 0, Math.PI); g.lineTo(x, y - 48); g.closePath(); g.fill(); if (pen.isWhite) shape([[x, y - 48], [x - 11, y - 28], [x - 4, y - 24], [x + 3, y - 27], [x + 10, y - 29]], css(SNOW, 0, .93)); knob([x, y - 47]);
  }
  /** The sign of the healers. */
  function leaf(x, y, r) { const { g } = pen; oval(x, y, r * 1.5, r * 1.5, "#f6f1e4"); g.fillStyle = "#4f8f3a"; g.beginPath(); g.moveTo(x - r * .9, y + r * .8); g.quadraticCurveTo(x - r, y - r * .9, x + r * .9, y - r * .8); g.quadraticCurveTo(x + r, y + r * .8, x - r * .9, y + r * .8); g.fill(); line([[x - r, y + r], [x + r * .5, y - r * .4]], "#d8f0b8", 1); }
  function herbs(u, v) {
    shape([at(u, v), at(u + .75, v), at(u + .75, v + .38), at(u, v + .38)], css(pen.isWhite ? [206, 208, 210] : [104, 76, 48])); line([at(u, v), at(u, v + .38), at(u + .75, v + .38), at(u + .75, v)], css(PLANK, -8), 2);
    for (let i = 0; i < 18; i++) { const [x, y] = at(u + .08 + i % 6 * .12, v + .08 + (i / 6 | 0) * .11); oval(x, y - 2, 2.6, 2.2, pen.isWhite ? "#dfe7e2" : ["#5d8f3e", "#7aa84c", "#4c7a4a"][i % 3]); if (i % 3 === 0 && !pen.isWhite) oval(x + 1, y - 4, 1.2, 1.2, ["#e8d8f4", "#f0e08a"][i % 2]); }
  }
  /** A man of straw. */
  function dummy(u, v) {
    const [x, y] = at(u, v); oval(x + 4, y + 1, 10, 4, "rgb(24 22 12 / .3)"); post(u, v, 0, 30, 2.8); line([[x - 11, y - 20], [x + 11, y - 18]], css(BEAM, 6), 2.8);
    oval(x, y - 16, 6, 8.4, css(STRAW)); oval(x + 2, y - 15, 3.4, 7, css(STRAW, -34)); oval(x, y - 29, 4.8, 5.2, css(STRAW, 14)); line([[x - 5.6, y - 19], [x + 5.6, y - 13]], "#6d4a2a", 1.4); line([[x - 5.4, y - 11], [x + 5.4, y - 11]], "#6d4a2a", 1.4); line([[x - 4, y - 26], [x + 4, y - 26]], "#6d4a2a", 1.2);
    for (const k of [-11, 11]) for (let i = -1; i < 2; i++) line([[x + k, y - 19], [x + k * 1.36, y - 19 + i * 2.6]], css(STRAW, 10), 1);
  }
  function target(u, v) { const [x, y] = at(u, v); line([[x - 6, y + 2], [x, y - 24]], css(BEAM), 2); line([[x + 7, y + 1], [x, y - 24]], css(BEAM), 2); [[11, "#e8d6a4"], [8.4, "#4c7a4a"], [5.8, "#f4ead0"], [3, "#e8b83a"]].forEach(([r, c]) => oval(x, y - 15, r * .92, r, c)); line([[x - 1, y - 16], [x - 9, y - 21]], "#5a3a1c", 1.2); line([[x + 4, y - 11], [x - 4, y - 15]], "#5a3a1c", 1.2); }
  /** An iron basket full of wood. */
  function basket(x, y) {
    const iron = "#2e2a2a"; oval(x, y - 1, 14, 6, "rgb(20 14 8 / .4)"); for (const k of [-10, 0, 10]) line([[x + k, y + (k ? 0 : 4)], [x + k * 1.4, y - 14]], iron, 2.4);
    oval(x, y - 15, 21, 9, iron); oval(x, y - 16, 18, 7, "#7a2e10"); for (let i = 0; i < 9; i++) { const a = i * .7; line([[x + Math.cos(a) * 14, y - 15 + Math.sin(a) * 5], [x - Math.cos(a) * 5, y - 24]], css(PLANK, i % 2 ? -34 : 6), 3); }
    oval(x, y - 19, 9, 4, "#ffb040"); line(Array.from({ length: 10 }, (_, i) => [x + Math.cos(i * .35) * 21, y - 15 + Math.sin(i * .35) * 9]), "#5a5452", 2.4); for (let a = .2; a < 3.1; a += .45) line([[x + Math.cos(a) * 21, y - 15 + Math.sin(a) * 9], [x + Math.cos(a) * 15, y - 4 + Math.sin(a) * 6]], iron, 1.6);
  }
  /** A high round cage with birds in it. */
  function cage(x, y, age) {
    const metal = ["#7a5a34", "#5a5550", "#4c5a62", "#4f8a74", "#c89a3a"][age], r = 33, tall = 40, { g } = pen; oval(x, y, r + 3, (r + 3) / 2, "#9a927c"); oval(x, y - 2, r, r / 2, pen.isWhite ? "#dfe5ea" : "#86985a");
    line([[x, y - 2], [x - 2, y - 30]], css(BEAM), 3); line([[x - 1, y - 20], [x - 15, y - 34]], css(BEAM), 2); line([[x - 1, y - 24], [x + 14, y - 40]], css(BEAM), 2);
    for (const [bx, by, c] of [[-14, -38, "#e8b83a"], [13, -44, "#5fa8a0"], [2, -30, "#e07a9a"], [8, -8, "#f4f0e4"]]) { oval(x + bx, y + by, 4, 3, c); oval(x + bx + 3.4, y + by - 3, 2.1, 2.1, c); line([[x + bx - 3, y + by], [x + bx - 8, y + by + 3]], c, 1.8); }
    g.strokeStyle = metal; for (let i = 0; i < 12; i++) { const a = i * Math.PI / 6, px = x + Math.cos(a) * r, py = y + Math.sin(a) * r / 2; g.lineWidth = Math.sin(a) > 0 ? 1.8 : 1; g.globalAlpha = Math.sin(a) > -.1 ? 1 : .5; g.beginPath(); g.moveTo(px, py); g.lineTo(px, py - tall); g.quadraticCurveTo(px, py - tall - 24, x, y - tall - 32); g.stroke(); }
    g.globalAlpha = 1; for (const z of [2, tall / 2, tall]) { g.lineWidth = 2; g.beginPath(); g.ellipse(x, y - z, r, r / 2, 0, 0, Math.PI); g.stroke(); } knob([x, y - tall - 31]);
    if (pen.isWhite) for (let i = -3; i < 4; i++) oval(x + i * 6, y - tall - 26 + Math.abs(i) * 4, 5, 2.6, css(SNOW));
  }
  function nest(u, v) { const [x, y] = at(u, v); oval(x, y, 12, 6, css(STRAW, -46)); oval(x, y - 2, 11, 5, css(STRAW)); oval(x, y - 2.4, 7.6, 3, css(STRAW, -56)); for (const [k, c] of [[-3.4, "#f4ecd8"], [3.2, "#a8d0dc"], [0, "#e8c8a0"]]) oval(x + k, y - 5 + (k ? 0 : 1.4), 2.9, 3.9, c); }
  function bush(u, v) { const [x, y] = at(u, v); for (let i = 0; i < 9; i++) oval(x + (random() - .5) * 15, y - 4 - random() * 9, 5, 4.4, pen.isWhite && i > 3 ? css(SNOW, random() * -16) : css([78, 112, 52], random() * 40 - 16)); }
  /** Iron bars in front of a window. */
  function bars(q) { shape(q, "#1c1612"); for (const s of [.2, .5, .8]) line([inside(q, s, 0), inside(q, s, 1)], "#8a8680", 1.3); line([inside(q, 0, .5), inside(q, 1, .5)], "#8a8680", 1.3); }
  /** The round iron door of the treasury. */
  function vault(x, y) {
    const { g } = pen; g.save(); g.transform(1, .5, 0, 1, x, y); oval(0, 2, 16, 17, "#3a322a"); oval(0, 1, 14, 15, "#b08a3a"); oval(0, 1, 11.6, 12.6, "#6d737a"); oval(-2, -1, 9, 9.6, "#8f969e");
    for (let i = 0; i < 8; i++) { const a = i * Math.PI / 4; oval(Math.cos(a) * 12.8, 1 + Math.sin(a) * 13.8, 1.3, 1.3, "#ffe08a"); } for (let i = 0; i < 3; i++) { const a = i * Math.PI / 3 + .3; line([[-Math.cos(a) * 7, 1 - Math.sin(a) * 7], [Math.cos(a) * 7, 1 + Math.sin(a) * 7]], "#e8b83a", 2); } oval(0, 1, 2.6, 2.6, "#fff0b8"); g.restore();
  }

  Object.assign(Art.PLANS, PLANS);

  /** The large bow of a ballista tower, with its foot at (x, y). {@code back} is 1 right after a shot, and 0 when the next bolt is there. */
  Art.bow = (g, x, y, a, back) => {
    const p = (along, side) => [x + Math.cos(a) * along - Math.sin(a) * side, y + (Math.sin(a) * along + Math.cos(a) * side) * .7];
    const draw = (points, colour, w) => { g.beginPath(); points.forEach(([u, v], i) => i ? g.lineTo(u, v) : g.moveTo(u, v)); g.strokeStyle = colour; g.lineWidth = w; g.lineCap = g.lineJoin = "round"; g.stroke(); };
    draw([[x, y + 12], [x, y]], "#4a3320", 5); draw([p(-15 - back * 3, 0), p(17 - back * 3, 0)], "#6d4a2a", 5); draw([p(5, -21), p(12, -11), p(14, 0), p(12, 11), p(5, 21)], "#8a5a30", 3.4); draw([p(5, -21), p(-10 + back * 14, 0), p(5, 21)], "#e6dcc2", 1);
    if (!back) { draw([p(-10, 0), p(20, 0)], "#d8c9a0", 1.8); draw([p(17, -2.4), p(22, 0), p(17, 2.4)], "#c6cacf", 2); }
  };
}
