"use strict";
/* The ground of a great battle: grass, hills, the river and the trees. It is painted one time for each battle, and the fallen stay on it. */
const WarLand = {};
{
  /** A place (x, y) of the field is at (x, y * SQUASH - height * LIFT) in the picture. */
  const SQUASH = .6, LIFT = 24;
  /** Land around the field, and pixels of the picture for one unit. */
  const EDGE = 170, FAR = 300, SHARP = 2;
  const COLOURS = { SPRING: [[116, 150, 70], [150, 172, 88], [120, 100, 62]], SUMMER: [[128, 146, 66], [166, 166, 84], [132, 108, 66]], AUTUMN: [[142, 130, 64], [172, 146, 78], [118, 92, 58]], WINTER: [[212, 219, 224], [232, 237, 241], [168, 166, 160]] };
  let field = null, canvas = null, g = null, trees = [], tufts = [], W = 1500, H = 1200, top = 0;

  const depthOf = ([x, y, wide, high], px, py) => 1 - ((px - x) / wide) ** 2 - ((py - y) / high) ** 2;
  /** From 0 on the plain to 1 on a hill, without a sharp edge. */
  function height(x, y) {
    let best = 0;
    for (const hill of field.hills) best = Math.max(best, depthOf(hill, x, y) * 1.6);
    const h = Math.min(1, best);
    return h * h * (3 - 2 * h);
  }
  const shade = (x, y) => field.woods.reduce((most, wood) => Math.max(most, depthOf(wood, x, y)), -1), isWood = (x, y) => shade(x, y) > 0;
  /** The distance to the middle of the river. */
  function river(x, y) { return field.river.length ? Math.abs(x - W / 2 - field.river[0] * Math.sin((y - H / 2) / Realm.rules.war.field[3])) : 1e9; }
  const isFord = y => Math.abs(Math.abs(y - H / 2) - field.river[1]) < Realm.rules.war.field[4];

  /** Soft spots of different sizes. */
  function clouds(random) {
    const n = 64, grid = Float32Array.from({ length: n * n }, random), smooth = t => t * t * (3 - 2 * t);
    return (x, y) => { x = (x % n + n) % n; y = (y % n + n) % n; const i = x | 0, j = y | 0, u = smooth(x - i), v = smooth(y - j), at = (a, b) => grid[(b % n) * n + a % n]; return (at(i, j) * (1 - u) + at(i + 1, j) * u) * (1 - v) + (at(i, j + 1) * (1 - u) + at(i + 1, j + 1) * u) * v; };
  }

  function tint(x, y, cloud, [grass, dry, earth]) {
    const a = cloud(x / 90, y / 90), b = cloud(x / 21 + 9, y / 21), c = cloud(x / 6, y / 6 + 31), h = height(x, y), light = 1 + Math.max(-.34, Math.min(.2, (height(x + 7, y + 7) - height(x - 7, y - 7)) * .8)) + (c - .5) * .13 + h * .06;
    let mix = Math.max(0, Math.min(1, (a * .7 + b * .5 - .35) * 1.5)), bare = Math.max(0, b * .6 + c * .5 - .72) * 1.6;
    const wood = shade(x, y); if (wood > -.4) bare = Math.max(bare, Math.max(0, Math.min(1, (wood + (b - .5) * .8 + (c - .5) * .5 + .05) * 2.2)) * (.42 + c * .25));
    const gap = river(x, y) + (c - .5) * 5, wide = Realm.rules.war.field[2];
    if (gap < wide + 9) {
      const isShallow = isFord(y), depth = Math.max(0, Math.min(1, (wide + 1 - gap) / (isShallow ? 40 : 12)));
      const bank = [156, 136, 96], water = isShallow ? [134, 158, 150] : [52, 98, 128], shine = 1 + (c - .5) * .22;
      return [0, 1, 2].map(i => (bank[i] * (1 - depth) + water[i] * depth) * shine);
    }
    return [0, 1, 2].map(i => { const green = grass[i] * (1 - mix) + dry[i] * mix; return (green * (1 - Math.min(.8, bare)) + earth[i] * Math.min(.8, bare)) * light; });
  }

  /** Goes down each column from the back to the front. A hill hides what is behind it. */
  function shape(season, cloud) {
    const wide = W + 2 * EDGE, high = Math.ceil((H + 2 * FAR) * SQUASH + LIFT), [low, c] = WarPaint.canvasOf(wide, high), image = c.createImageData(wide, high), data = image.data, colours = COLOURS[season];
    for (let px = 0; px < wide; px++) {
      let last = -1;
      for (let y = -FAR; last < high - 1; y += 1.4) {
        const x = px - EDGE, row = Math.min(high - 1, Math.round((y + FAR) * SQUASH + LIFT - height(x, y) * LIFT));
        if (row <= last) continue;
        const [r, gr, b] = tint(x, y, cloud, colours);
        for (let at = last + 1; at <= row; at++) { const i = (at * wide + px) * 4; data[i] = r; data[i + 1] = gr; data[i + 2] = b; data[i + 3] = 255; }
        last = row;
      }
    }
    c.putImageData(image, 0, 0);
    return low;
  }

  function blade(g, { colour, high }, x, y, k) {
    g.strokeStyle = colour; g.lineWidth = .45 * k; g.beginPath(); for (let i = -1; i < 2; i++) { g.moveTo(x + i * .7 * k, y); g.lineTo(x + i * 1.3 * k, y - high[i + 1] * k); } g.stroke();
  }
  /** The painted land is not sharp from very near, so the grass comes again above it. */
  function grass(g, view) {
    for (const tuft of tufts) { const x = (tuft.a - view.a) * view.scale + view.width / 2, y = (tuft.b - view.b) * view.scale + view.height / 2; if (x > -20 && y > -5 && x < view.width + 20 && y < view.height + 40) blade(g, tuft, x, y, view.scale); }
  }

  /** Grass, flowers and stones, sharp enough for a near look. */
  function details(random, season) {
    const isWhite = season === "WINTER", blades = isWhite ? ["#a9b0a0", "#c9d2d8"] : ["rgb(70 96 38 / .55)", "rgb(196 200 116 / .5)"];
    tufts = [];
    for (let i = 0; i < 9000; i++) {
      const x = random() * (W + 2 * EDGE) - EDGE, y = random() * (H + 2 * FAR) - FAR;
      if (river(x, y) < 34) continue;
      const [a, b] = toPicture(x, y), px = a * SHARP, py = b * SHARP;
      const tuft = { a, b, colour: blades[i % 2], high: [0, 1, 2].map(() => 1.5 + random() * 1.5) }; if (i % 23) tufts.push(tuft); blade(g, tuft, px, py, SHARP);
      if (i % 9 === 0 && !isWhite) { g.fillStyle = ["#f1e9c0", "#d8b0d8", "#f0c850", "#e58a6a"][i % 4]; g.fillRect(px, py - 5, 1.8, 1.8); }
      if (i % 23 === 0) { g.fillStyle = "rgb(30 24 14 / .3)"; g.beginPath(); g.ellipse(px + 1, py + 1, 5, 2.4, 0, 0, 7); g.fill(); g.fillStyle = "#9b9a90"; g.beginPath(); g.ellipse(px, py - 1, 4.4, 3, .2, 0, 7); g.fill(); g.fillStyle = "#bcbbb0"; g.beginPath(); g.ellipse(px - 1, py - 2, 2.6, 1.6, .2, 0, 7); g.fill(); }
    }
    if (!field.river.length) return;
    for (let y = -FAR; y < H + FAR; y += 5) {
      const x = W / 2 + field.river[0] * Math.sin((y - H / 2) / Realm.rules.war.field[3]) + (random() - .5) * 38, [a, b] = toPicture(x, y);
      if (isFord(y)) { g.fillStyle = random() < .5 ? "#b9b4a2" : "#8f8b7c"; g.beginPath(); g.ellipse(a * SHARP, b * SHARP, 3 + random() * 4, 2 + random() * 2, 0, 0, 7); g.fill(); }
      else { g.strokeStyle = "rgb(226 240 244 / .4)"; g.lineWidth = 1.2; g.beginPath(); g.moveTo(a * SHARP - 6, b * SHARP); g.quadraticCurveTo(a * SHARP, b * SHARP - 2.4, a * SHARP + 6, b * SHARP); g.stroke(); }
    }
  }

  function plant(random, season) {
    trees = [];
    const look = season === "SUMMER" ? "" : season, put = (x, y) => { if (river(x, y) > 40) { const [a, b] = toPicture(x, y); trees.push({ x, y, a, b, art: Art.growth("TREE", Math.floor(random() * 9), look), size: .26 + random() * .1 }); } };
    for (const [x, y, wide, high] of field.woods) for (let v = -high; v < high; v += 17) for (let u = -wide; u < wide; u += 21) {
      const tx = x + u + random() * 16, ty = y + v + random() * 13;
      if (depthOf([x, y, wide, high], tx, ty) > .02) put(tx, ty);
    }
    // The forest around the field shows where it ends.
    for (let i = 0; i < 340; i++) { const x = random() * (W + 2 * EDGE) - EDGE; put(x, i % 2 ? -FAR + random() * (FAR - 40) : H + 50 + random() * (FAR - 50)); }
    trees.sort((one, two) => one.b - two.b);
  }

  function paint(land, number, season) {
    [W, H] = Realm.rules.war.field; field = land; top = FAR * SQUASH + LIFT;
    const random = randomOf(number * 97 + 5), low = shape(season, clouds(random));
    [canvas, g] = WarPaint.canvasOf(low.width * SHARP, low.height * SHARP);
    g.imageSmoothingQuality = "high"; g.drawImage(low, 0, 0, canvas.width, canvas.height);
    details(random, season); plant(random, season);
    return canvas;
  }

  /** From the field to the picture of the land, in units, with (0, 0) at the corner of the field. */
  function toPicture(x, y) { return [x + EDGE, y * SQUASH - height(x, y) * LIFT + top]; }
  /** The place on the field below a place of the picture. A hill moves it, so this needs some steps. */
  function toField(a, b) {
    const x = a - EDGE; let y = (b - top) / SQUASH;
    for (let i = 0; i < 6; i++) y = (b - top + height(x, y) * LIFT) / SQUASH;
    return [x, y];
  }

  /** Paints something on the ground that stays there. */
  function stamp(draw) { draw(g, SHARP); }

  Object.defineProperties(WarLand, Object.getOwnPropertyDescriptors({ SQUASH, EDGE, paint, toPicture, toField, stamp, grass, isWood, get canvas() { return canvas; }, get trees() { return trees; }, get SHARP() { return SHARP; } }));
}
