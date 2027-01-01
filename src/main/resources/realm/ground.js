"use strict";
/* The ground: each pixel mixes the terrain of the tiles around it, so rivers and paths have natural edges. */
const TILE_W = 64, TILE_H = 32;
/** From tiles to points on the plane of the map, and back. */
const toPlane = (x, y) => [(x - y) * TILE_W / 2, (x + y) * TILE_H / 2];
const toTile = (px, py) => [(px / (TILE_W / 2) + py / (TILE_H / 2)) / 2, (py / (TILE_H / 2) - px / (TILE_W / 2)) / 2];

const Noise = (() => {
  const SIZE = 256, table = new Float32Array(SIZE * SIZE), random = randomOf(77);
  for (let i = 0; i < table.length; i++) table[i] = random();
  return (x, y) => {
    const cx = Math.floor(x), cy = Math.floor(y), fx = x - cx, fy = y - cy;
    const u = fx * fx * (3 - 2 * fx), v = fy * fy * (3 - 2 * fy);
    const x0 = cx & 255, x1 = cx + 1 & 255, y0 = (cy & 255) * SIZE, y1 = (cy + 1 & 255) * SIZE;
    const top = table[y0 + x0] + (table[y0 + x1] - table[y0 + x0]) * u, low = table[y1 + x0] + (table[y1 + x1] - table[y1 + x0]) * u;
    return top + (low - top) * v;
  };
})();

/** Grass, flowers and small stones. They stay inside their tile, so no part of the ground cuts them. */
function decorate(g, x, y, { code, season, random }) {
  if (code === "w" || code === "o") return;
  const isSnowy = season === "WINTER", count = code === "g" ? isSnowy ? 3 : season === "SPRING" ? 7 : 5 : code === "n" ? 2 : code === "d" ? 3 : 1;
  for (let i = 0; i < count; i++) {
    const [px, py] = toPlane(x + .2 + random() * .6, y + .2 + random() * .6), what = random();
    if (code === "f" || code === "s" || code === "n" || what > .93) {
      if (random() > .4) continue;
      const r = .8 + random() * 1.3;
      g.fillStyle = "rgb(60 50 35 / .3)"; g.beginPath(); g.ellipse(px + .7, py + .5, r * 1.3, r * .7, 0, 0, 7); g.fill();
      g.fillStyle = `rgb(${150 + random() * 40} ${146 + random() * 30} ${132 + random() * 20})`; g.beginPath(); g.ellipse(px, py, r * 1.2, r * .8, 0, 0, 7); g.fill();
    } else if (!isSnowy && what > (season === "SPRING" ? .6 : .86) && code === "g") {
      g.fillStyle = (season === "AUTUMN" ? ["#c8642a", "#d99a34", "#a8432a", "#e0b84a"] : season === "SPRING" ? ["#fff4f8", "#f2d04a", "#f0a0b8", "#c8a8e8"] : ["#e9dfc0", "#d9b74a", "#c9785a", "#b9a3d0"])[random() * 4 | 0];
      for (let k = 0; k < 4; k++) g.fillRect(px + random() * 7 - 3, py + random() * 4 - 2, .9, .9);
    } else {
      g.lineWidth = .6; g.strokeStyle = isSnowy ? "rgb(116 112 84 / .7)" : season === "AUTUMN" && random() > .4 ? "rgb(150 96 40 / .8)" : code === "d" ? "rgb(122 108 52 / .75)" : random() > .5 ? "rgb(62 88 30 / .8)" : "rgb(150 164 84 / .7)";
      g.beginPath();
      for (let k = -2; k <= 2; k++) { g.moveTo(px + k * .7, py); g.quadraticCurveTo(px + k * .8, py - 2, px + k * 1.5, py - 2.6 - random() * 2); }
      g.stroke();
    }
  }
}

const Ground = (() => {
  const PART = 8, FINE = 2, ROUGH = .5, KEPT = 56;
  /** Milliseconds for the finished parts in each frame: fewer while the map moves, so the picture never stops. */
  const WHILE_MOVING = 4, WHILE_STILL = 9;
  /** Finished parts, and rough ones that show at once while the map moves. */
  const parts = new Map(), rough = new Map();
  let seenX = 0, seenY = 0;
  /** The part that gets its details now, some rows in each frame. */
  let job = null;
  /** The season of the land, and the parts that still show the season before. They change one after the other. */
  let season = "SUMMER", isFrozen = false, look = "SUMMER false";
  let size = 0, land = "", water, sand, dry, ford, snow, sea, shiftX = 0, shiftY = 0;

  function start(rules, shift) {
    parts.clear(); rough.clear(); job = null; read(rules, shift);
  }
  function read(rules, [x, y]) {
    size = rules.size; land = rules.land; shiftX = x; shiftY = y;
    [water, sand, dry, ford, snow, sea] = Array.from({ length: 6 }, () => new Uint8Array(size * size));
    for (let i = 0; i < land.length; i++) {
      const c = land[i];
      if (c === "w") water[i] = 1; else if (c === "o") water[i] = sea[i] = 1; else if (c === "f") water[i] = ford[i] = 1; else if (c === "s") sand[i] = 1; else if (c === "d") dry[i] = 1; else if (c === "n") snow[i] = 1;
    }
  }
  /** The map has more land. The finished parts stay, but not those at the old edge, because they have new neighbours. */
  function stretch(rules, shift) {
    const last = size / PART, dx = (shift[0] - shiftX) / PART, dy = (shift[1] - shiftY) / PART;
    read(rules, shift); job = null;
    for (const map of [parts, rough]) {
      const old = [...map]; map.clear();
      for (const [key, part] of old) { const x = key % last, y = key / last | 0; if (x > 0 && y > 0 && x < last - 1 && y < last - 1) map.set((y + dy) * (size / PART) + x + dx, part); }
    }
  }

  /** The colours of grass and dry land, the parts of 100 with snow, and how much of the green is orange. */
  const YEAR = { SPRING: { grass: [-10, 12, 2], snow: 0, rust: 0 }, SUMMER: { grass: [0, 0, 0], snow: 0, rust: 0 }, AUTUMN: { grass: [22, -4, -4], snow: 0, rust: .5 }, WINTER: { grass: [6, 2, 14], snow: 1, rust: 0 } };
  /** True if the land looks different now. */
  function turn(name, isIce) {
    if (name === season && isIce === isFrozen) return false;
    season = name; isFrozen = isIce; look = `${name} ${isIce}`;
    return true;
  }

  /** The value between the centres of four tiles. */
  function smooth(layer, x, y) {
    x = Math.max(0, Math.min(size - 1.001, x - .5)); y = Math.max(0, Math.min(size - 1.001, y - .5));
    const cx = x | 0, cy = y | 0, fx = x - cx, fy = y - cy, i = cy * size + cx;
    const top = layer[i] + (layer[i + 1] - layer[i]) * fx, low = layer[i + size] + (layer[i + size + 1] - layer[i + size]) * fx;
    return top + (low - top) * fy;
  }

  const step = (a, b, v) => { const t = Math.max(0, Math.min(1, (v - a) / (b - a))); return t * t * (3 - 2 * t); };

  /** A part that has no row yet. */
  function begin(cx, cy, SCALE) {
    const width = PART * TILE_W * SCALE, height = PART * TILE_H * SCALE;
    return { cx, cy, SCALE, width, height, look, image: new ImageData(width + 4, height + 4), row: 0 };
  }
  /** The picture of a part with all its rows. */
  function finish({ cx, cy, SCALE, width, look, image }) {
    const canvas = document.createElement("canvas"), [ox, oy] = toPlane(cx * PART, cy * PART);
    canvas.look = look; canvas.width = image.width; canvas.height = image.height;
    const g = canvas.getContext("2d"); g.putImageData(image, 0, 0);
    g.translate(width / 2 + 2 - ox * SCALE, 2 - oy * SCALE);
    g.scale(SCALE, SCALE);
    if (SCALE === FINE) for (let y = cy * PART; y < (cy + 1) * PART; y++) for (let x = cx * PART; x < (cx + 1) * PART; x++) decorate(g, x, y, { code: land[y * size + x], season, random: randomOf((y - shiftY) * 4099 + x - shiftX) });
    return canvas;
  }
  /** Paints rows until the time is over. */
  function paint(job, end) {
    const { cx, cy, SCALE, width, height, image: { data } } = job, year = YEAR[season];
    const [ox, oy] = toPlane(cx * PART, cy * PART), [mx, my] = toPlane(shiftX, shiftY);
    for (; job.row < height + 4 && performance.now() < end; job.row++) {
      const py = job.row;
      const wy = oy + (py - 2) / SCALE, half = (1 - Math.abs((py - 2) / height * 2 - 1)) * width / 2 + 3;
      const from = Math.max(0, Math.floor(width / 2 + 2 - half)), to = Math.min(width + 4, Math.ceil(width / 2 + 2 + half));
      for (let px = from; px < to; px++) {
        const wx = ox + (px - 2 - width / 2) / SCALE;
        // The noise keeps its place when the map gets more land.
        const tx = (wx / 32 + wy / 16) / 2, ty = (wy / 16 - wx / 32) / 2, x = tx - shiftX, y = ty - shiftY;
        const bend = Noise(x * 1.7 + 9, y * 1.7) - .5, fine = Noise(x * 9, y * 9 + 31), grain = Noise((wx - mx) * .9 + 400, (wy - my) * 1.6);
        const bx = tx + bend * .9, by = ty + (Noise(x * 1.7, y * 1.7 + 60) - .5) * .9;
        const wet = smooth(water, bx, by), beach = smooth(sand, bx, by), dust = step(.25, .75, smooth(dry, bx, by) + (fine - .5) * .5);
        const wide = Noise(x * .23 + 80, y * .23), patch = Noise(x * .8, y * .8 + 150);
        // Grass, with darker and yellow areas, and short blades.
        const blade = (grain - .5) * 26 + (fine - .5) * 20;
        let r = 92 + wide * 38 + (patch - .5) * 26 + blade, gr = 116 + wide * 22 + (patch - .5) * 20 + blade, b = 46 + wide * 12 + (patch - .5) * 10 + blade * .6;
        r += year.grass[0]; gr += year.grass[1]; b += year.grass[2];
        if (year.rust) { const k = step(.38, .72, patch) * year.rust; r += (164 + blade - r) * k; gr += (98 + blade * .8 - gr) * k; b += (40 + blade * .5 - b) * k; }
        r += (156 + blade * .8 + patch * 14 - r) * dust * .85; gr += (132 + blade * .8 + patch * 10 - gr) * dust * .85; b += (82 + blade * .6 - b) * dust * .85;
        // In the winter the snow lies everywhere, but thin on the ways and in some places.
        const white = Math.max(step(.3, .7, smooth(snow, bx, by) + (fine - .5) * .5) * (1 - patch * .12), year.snow * step(.16, .46, wide * .5 + patch * .5 + (fine - .5) * .22) * (.93 - dust * .4));
        r += (226 + (grain - .5) * 16 + wide * 8 - r) * white; gr += (232 + (grain - .5) * 15 + wide * 6 - gr) * white; b += (240 + (grain - .5) * 12 - b) * white;
        const shore = Math.max(step(.2, .75, beach + (fine - .5) * .35), step(.08, .4, wet));
        const cold = year.snow * .5;
        r += (198 + (grain - .5) * 22 + 26 * cold - r) * shore; gr += (176 + (grain - .5) * 20 + 52 * cold - gr) * shore; b += (126 + (grain - .5) * 16 + 112 * cold - b) * shore;
        if (wet > .3) {
          const shallow = smooth(ford, bx, by), deep = step(.42, 1, wet) * (1 - shallow * .8), cover = step(.36, .47, wet);
          const pebble = shallow > .2 && fine > .62 ? 26 * shallow : 0, wave = (Noise(x * 2.2 + 7, y * 5) - .5) * 14;
          const wr = 112 - 74 * deep + wave + pebble, wg = 146 - 54 * deep + wave + pebble, wb = 138 - 12 * deep + wave + pebble * .8;
          const salt = sea.length ? smooth(sea, bx, by) : 0;
          const edge = 1 - step(.3, .4, wet); // wet sand
          r *= .82 + edge * .18; gr *= .82 + edge * .18; b *= .84 + edge * .16;
          r += (wr - r) * cover; gr += (wg - gr) * cover; b += (wb - b) * cover;
          if (isFrozen && salt < .5) {
            // Ice: pale blue, darker over deep water, with white cracks and some snow on it.
            const crack = Math.abs(Noise(x * 1.3 + 200, y * 1.3 + 40) - .5) < .012 || Math.abs(Noise(x * 2.7 + 20, y * 2.7 + 90) - .5) < .012 ? 34 : 0, drift = step(.58, .74, patch) * .75, k = cover * (1 - salt * 2);
            const ir = 176 - 34 * deep + crack + (232 - 176) * drift, ig = 206 - 24 * deep + crack + (238 - 206) * drift, ib = 222 - 14 * deep + crack + (244 - 222) * drift;
            r += (ir + (grain - .5) * 8 - r) * k; gr += (ig + (grain - .5) * 8 - gr) * k; b += (ib + (grain - .5) * 6 - b) * k;
          }
          if (salt > .02) {
            // The sea is green at the coast and dark blue far out, with foam where it touches the sand.
            const far = step(.75, 1, salt) * (.62 + wide * .38), swell = (Noise(x * .9 + 31, y * 2.1) - .5) * 20 + wave * .6, k = step(.02, .5, salt) * cover;
            r += (66 - 44 * far + swell * .6 - r) * k; gr += (138 - 58 * far + swell - gr) * k; b += (146 - 26 * far + swell - b) * k;
            const foam = step(.4, .5, wet) * (1 - step(.52, .7, wet)) * (.35 + fine * .75);
            r += (236 - r) * foam; gr += (242 - gr) * foam; b += (236 - b) * foam;
          }
        }
        const i = (py * (width + 4) + px) * 4;
        data[i] = r; data[i + 1] = gr; data[i + 2] = b; data[i + 3] = 255;
      }
    }
  }
  function roughly(cx, cy) { const all = begin(cx, cy, ROUGH); paint(all, Infinity); return finish(all); }

  /** Gives details to the parts that wait, until the time of this frame is over. */
  function refine(waiting, time) {
    const end = performance.now() + time, last = size / PART;
    // A part that is no longer in the view waits until it comes back.
    if (job && (job.look !== look || !waiting.includes(job.cy * last + job.cx))) job = null;
    for (const key of waiting) {
      if (performance.now() >= end) return;
      if (job && job.cy * last + job.cx !== key) continue;
      job ??= begin(key % last, key / last | 0, FINE);
      if (job.row < job.height + 4) { paint(job, end); return; }
      parts.delete(key); parts.set(key, finish(job)); rough.delete(key); job = null;
    }
  }

  /** Draws all parts in the view. Until a part has its details, its rough picture shows, or the one of the season before. */
  function draw(g, view) {
    const last = size / PART;
    const isMoving = view.left !== seenX || view.top !== seenY, waiting = []; seenX = view.left; seenY = view.top;
    let used = 0;
    const corners = [[view.left, view.top], [view.right, view.top], [view.left, view.bottom], [view.right, view.bottom]].map(([a, b]) => toTile(a, b));
    const low = i => Math.max(0, Math.floor(Math.min(...corners.map(c => c[i])) / PART)), high = i => Math.min(last - 1, Math.floor(Math.max(...corners.map(c => c[i])) / PART));
    for (let cy = low(1); cy <= high(1); cy++) {
      for (let cx = low(0); cx <= high(0); cx++) {
        const [px, py] = toPlane(cx * PART, cy * PART), half = PART * TILE_W / 2;
        if (px + half < view.left || px - half > view.right || py > view.bottom || py + PART * TILE_H < view.top) continue;
        const key = cy * last + cx;
        let part = parts.get(key), SCALE = FINE;
        if (part?.look !== look) waiting.push(key);
        if (part) { parts.delete(key); parts.set(key, part); used++; rough.delete(key); } // the last used ones are at the end
        else {
          SCALE = ROUGH; part = rough.get(key); if (part?.look !== look) part = roughly(cx, cy);
          rough.delete(key); rough.set(key, part);
        }
        g.drawImage(part, px - half - 2 / SCALE, py - 2 / SCALE, part.width / SCALE, part.height / SCALE);
      }
    }
    refine(waiting, isMoving ? WHILE_MOVING : WHILE_STILL);
    while (parts.size > Math.max(KEPT, used + 8)) parts.delete(parts.keys().next().value);
    while (rough.size > 200) rough.delete(rough.keys().next().value);
  }

  /** Light that moves on the water. */
  function glitter(g, view, now) {
    const [cx, cy] = toTile((view.left + view.right) / 2, (view.top + view.bottom) / 2);
    const reach = ((view.right - view.left) / TILE_W + (view.bottom - view.top) / TILE_H) / 1.4 + 2 | 0;
    g.lineWidth = .8; g.lineCap = "round";
    for (let y = Math.max(0, cy - reach | 0); y < Math.min(size, cy + reach); y++) {
      for (let x = Math.max(0, cx - reach | 0); x < Math.min(size, cx + reach); x++) {
        const i = y * size + x;
        if (!water[i] || isFrozen && !sea[i]) continue;
        const [px, py] = toPlane(x + .5, y + .5);
        if (px < view.left - 40 || px > view.right + 40 || py < view.top - 20 || py > view.bottom + 20) continue;
        for (let k = 0; k < 2; k++) {
          const seed = i * 1.7 + k * 3.1, wave = Math.sin(now / 900 + seed * 2.4);
          if (wave < .1) continue;
          const ox = Math.sin(seed * 12.9) * 20 + now / 400 % 6, oy = Math.sin(seed * 7.3) * 8, length = 3 + wave * 5;
          g.strokeStyle = `rgb(214 236 232 / ${.3 * wave * (ford[i] ? .7 : 1)})`;
          g.beginPath(); g.moveTo(px + ox - length, py + oy); g.quadraticCurveTo(px + ox, py + oy - 1.6, px + ox + length, py + oy); g.stroke();
        }
      }
    }
  }

  return { start, stretch, turn, draw, glitter, get season() { return season; }, isIce: (x, y) => isFrozen && land[y * size + x] === "w", get size() { return size; }, codeAt: (x, y) => land[y * size + x] };
})();
