"use strict";
/*
 * The city from straight above, as a plan. The map is 160 units wide and 104 units high.
 * Each district is the part of the island that is nearest to its centre, and a river divides the island.
 */
const Tactical = (() => {
  const { mix, css, random, fill, line, dot, glow } = Draw;
  const WIDTH = 160, HEIGHT = 104;
  const CENTRES = [[45, 77], [89, 62], [30, 55], [69, 82], [63, 55], [114, 62], [107, 25], [42, 32], [97, 84], [130, 42], [86, 40], [66, 28]];
  const SLOTS = [[11, 84], [149, 70], [11, 24], [140, 12], [126, 95], [42, 7]];
  const RIVER = ["7-11", "4-7", "2-4", "0-4", "0-3"];
  const PAPER = [232, 226, 212], GREY = [92, 100, 114], WATER = [13, 24, 36];
  const still = matchMedia("(prefers-reduced-motion: reduce)").matches;

  let canvas, ctx, picture, k = 1, ratio = 1, left = 0, top = 0;
  const EMPTY = { owners: [], bases: [], colours: {}, selected: -1 };
  let look = EMPTY, armies = [], pulses = [], loop, moving;

  // --- Geometry ---

  /** The part of a shape behind a line. The line goes through p, and n points to the side that goes away. */
  function clip(shape, p, n) {
    const side = q => (q[0] - p[0]) * n[0] + (q[1] - p[1]) * n[1], out = [];
    shape.forEach((a, i) => {
      const b = shape[(i + 1) % shape.length], u = side(a), v = side(b);
      if (u <= 0) out.push(a);
      if (u < 0 !== v < 0 && u !== v) out.push([a[0] + (b[0] - a[0]) * u / (u - v), a[1] + (b[1] - a[1]) * u / (u - v)]);
    });
    return out;
  }
  const area = s => Math.abs(s.reduce((sum, a, i) => { const b = s[(i + 1) % s.length]; return sum + a[0] * b[1] - b[0] * a[1]; }, 0)) / 2;
  const middle = s => [0, 1].map(c => s.reduce((sum, p) => sum + p[c], 0) / s.length);
  const shrink = (s, t, [x, y] = middle(s)) => s.map(p => [x + (p[0] - x) * t, y + (p[1] - y) * t]);
  const distance = (a, b) => Math.hypot(a[0] - b[0], a[1] - b[1]);
  const circle = (x, y, r, n = 6, turn = 0) => Array.from({ length: n }, (_, i) => [x + r * Math.cos(turn + i * 2 * Math.PI / n), y + r * Math.sin(turn + i * 2 * Math.PI / n)]);
  function inside(s, [x, y]) {
    let is = false;
    s.forEach((a, i) => { const b = s[(i + 1) % s.length]; if (a[1] > y !== b[1] > y && x < (b[0] - a[0]) * (y - a[1]) / (b[1] - a[1]) + a[0]) is = !is; });
    return is;
  }

  const COAST = Array.from({ length: 120 }, (_, i) => {
    const a = i / 120 * 2 * Math.PI;
    const r = 1 + .05 * Math.sin(3 * a + 1) + .035 * Math.sin(5 * a + 2.4) + .02 * Math.sin(11 * a) + .012 * Math.sin(19 * a + 1);
    return [80 + 63 * r * Math.cos(a), 54 + 40 * r * Math.sin(a)];
  });
  const isRiver = (i, j) => RIVER.includes(Math.min(i, j) + "-" + Math.max(i, j));

  function cell(i, gapOf) {
    return CENTRES.reduce((shape, c, j) => {
      if (j === i) return shape;
      const d = distance(c, CENTRES[i]), n = [(c[0] - CENTRES[i][0]) / d, (c[1] - CENTRES[i][1]) / d], gap = gapOf(j);
      return clip(shape, [(c[0] + CENTRES[i][0]) / 2 - n[0] * gap, (c[1] + CENTRES[i][1]) / 2 - n[1] * gap], n);
    }, COAST);
  }
  const CELLS = CENTRES.map((_, i) => cell(i, () => 0));
  const PLOTS = CENTRES.map((_, i) => cell(i, j => isRiver(i, j) ? 2.1 : .75));
  /** The lines between two districts: streets, and the parts of the river. */
  const BORDERS = CELLS.flatMap((shape, i) => shape.flatMap((a, n) => {
    const b = shape[(n + 1) % shape.length];
    const j = CENTRES.findIndex((c, j) => j > i && [a, b].every(p => Math.abs(distance(p, c) - distance(p, CENTRES[i])) < 1e-6));
    return j < 0 || distance(a, b) < 1 ? [] : [{ i, j, a, b, river: isRiver(i, j) }];
  }));

  /** Divides a block again and again with streets until the parts have the size of a house. */
  function divide(shape, o, out = [], depth = 0) {
    const size = area(shape);
    if (shape.length < 3 || size < o.size * .22) return out;
    if (size < o.size * (.7 + o.r() * .9)) { out.push(shape); return out; }
    const axis = [Math.cos(o.angle), Math.sin(o.angle)], across = [-axis[1], axis[0]];
    const span = n => { const v = shape.map(p => p[0] * n[0] + p[1] * n[1]); return [Math.min(...v), Math.max(...v)]; };
    const [a, b] = [span(axis), span(across)], isLong = (a[1] - a[0]) * (o.stretch ?? 1) > b[1] - b[0];
    const n = isLong ? axis : across, s = isLong ? a : b, at = s[0] + (s[1] - s[0]) * (.38 + o.r() * .24);
    const gap = depth < 3 ? .42 : depth < 5 ? .24 : .1;
    divide(clip(shape, [n[0] * (at - gap), n[1] * (at - gap)], n), o, out, depth + 1);
    return divide(clip(shape, [n[0] * (at + gap), n[1] * (at + gap)], [-n[0], -n[1]]), o, out, depth + 1);
  }

  // --- Houses ---

  function shadow(g, shape, height) {
    const s = [height * .34, height * .42];
    g.fillStyle = "rgb(3 6 11 / .62)";
    g.beginPath();
    shape.forEach((a, i) => { const b = shape[(i + 1) % shape.length]; g.moveTo(...a); g.lineTo(...b); g.lineTo(b[0] + s[0], b[1] + s[1]); g.lineTo(a[0] + s[0], a[1] + s[1]); g.closePath(); });
    shape.forEach((a, i) => i ? g.lineTo(a[0] + s[0], a[1] + s[1]) : g.moveTo(a[0] + s[0], a[1] + s[1]));
    g.closePath(); g.fill("nonzero");
  }

  function house(g, shape, o, kind) {
    const tone = o.roof(o.r()), big = area(shape), [x, y] = middle(shape);
    fill(g, shape, css(tone));
    line(g, shape, css(mix(tone, [255, 255, 255], .34)), .09, true);
    if (kind === "tower") { for (const t of [.78, .55]) { const s = shrink(shape, t); shadow(g, s, .9); fill(g, s, css(mix(tone, [255, 255, 255], (1 - t) * .5))); line(g, s, css(mix(tone, [255, 255, 255], .55)), .09, true); } dot(g, x, y, .22, css(PAPER)); return; }
    if (kind === "court" && big > 5) { fill(g, shrink(shape, .44), css(o.ground)); line(g, shrink(shape, .44), css(mix(tone, [0, 0, 0], .45)), .1, true); return; }
    if (kind === "halls") {
      const [a, b, c, d] = [shape[0], shape[1], shape[2], shape[3] ?? shape[2]], along = distance(a, b) > distance(b, c), n = 7;
      for (let i = 1; i < n; i++) { const t = i / n, p = (u, v) => [u[0] + (v[0] - u[0]) * t, u[1] + (v[1] - u[1]) * t]; line(g, along ? [p(a, b), p(d, c)] : [p(b, c), p(a, d)], css(mix(tone, [0, 0, 0], .34)), .16); }
      return;
    }
    line(g, shrink(shape, .82), css(mix(tone, [0, 0, 0], .3)), .08, true);
    for (let i = 0, n = Math.min(4, big / 1.7); i < n; i++) {
      const u = x + (o.r() - .5) * Math.sqrt(big) * .5, v = y + (o.r() - .5) * Math.sqrt(big) * .5;
      if (o.r() < .3) dot(g, u, v, .24, css(mix(tone, [255, 255, 255], .4)));
      else { g.fillStyle = css(mix(tone, o.r() < .5 ? [255, 255, 255] : [0, 0, 0], .32)); g.fillRect(u - .26, v - .2, .52, .4); }
    }
  }

  function town(g, shapes, o, height, kindOf) {
    const all = shapes.map(s => shrink(s, .95)).sort((a, b) => middle(a)[1] - middle(b)[1]);
    all.forEach(s => shadow(g, s, height * (.6 + o.r() * .8)));
    all.forEach(s => house(g, s, o, kindOf?.(s)));
  }
  const away = (shapes, centre, radius) => shapes.filter(s => s.every(p => distance(p, centre) > radius));

  // --- Districts. Each one has its own plan. ---

  const PLANS = [
    function smogFlats(g, plot, o) {
      town(g, divide(plot, { ...o, size: 3.2, angle: .5, stretch: .5 }), o, 1.2);
      for (const [x, y] of [[40, 73], [48, 80], [52, 73]]) { shadow(g, circle(x, y, 1.1, 14), 5); dot(g, x, y, 1.2, css(o.roof(.9))); dot(g, x, y, .65, "#0a0d13"); moving.smoke.push([x, y]); }
    },
    function dataCatacombs(g, plot, o) {
      const halls = divide(plot, { ...o, size: 19, angle: -.12, stretch: .3 });
      town(g, halls, o, 1.5, () => "halls");
      halls.forEach(s => { const [x, y] = middle(s); if (area(s) > 9) for (const d of [-1.7, 0, 1.7]) { dot(g, x + d, y - d * .12, .62, "#0a0d13"); moving.fans.push([x + d, y - d * .12, .5]); } });
    },
    function rustMarket(g, plot, o) {
      divide(plot, { ...o, size: 9, angle: .2 }).forEach(block => {
        if (o.r() < .42) { house(g, shrink(block, .9), o, "court"); return; }
        divide(block, { ...o, size: .95, angle: .2, stretch: .45 }, [], 6).forEach(s => { shadow(g, s, .5); const t = o.roof(o.r()); fill(g, s, css(t)); line(g, [s[0], s[2] ?? s[1]], css(mix(t, [0, 0, 0], .4)), .14); });
      });
    },
    function neonHarbor(g, plot, o) {
      town(g, divide(plot, { ...o, size: 7, angle: 0 }), o, 1.4);
      for (let i = 0; i < 4; i++) {
        const x = 61.5 + i * 5.2, y = 90;
        fill(g, [[x, y], [x + 1.7, y], [x + 1.7, y + 8.4], [x, y + 8.4]], css(mix(o.ground, [255, 255, 255], .16)));
        for (let j = 0; j < 7; j++) { const t = o.roof(o.r()); g.fillStyle = css(t); g.fillRect(x + .2, y + 1.1 + j, 1.3, .7); }
        if (i % 2 === 0) { const s = [[x + 2.1, y + 1.6], [x + 3.6, y + 1.6], [x + 3.6, y + 6.6], [x + 2.85, y + 8.2], [x + 2.1, y + 6.6]]; fill(g, s, "#59616f"); line(g, s, css(PAPER, .5), .1, true); g.fillStyle = "#8b93a1"; g.fillRect(x + 2.4, y + 2, .9, .9); }
      }
    },
    function ghostMetro(g, plot, o) {
      const p = [63, 56], n = [.25, .968];
      for (const side of [1, -1]) town(g, divide(clip(plot, [p[0] - n[0] * 1.1 * side, p[1] - n[1] * 1.1 * side], [n[0] * side, n[1] * side]), { ...o, size: 5.4, angle: -.253 }), o, 1.9, s => area(s) > 5.5 ? "court" : "");
      const track = clip(clip(plot, [p[0] + n[0] * .7, p[1] + n[1] * .7], n), [p[0] - n[0] * .7, p[1] - n[1] * .7], [-n[0], -n[1]]);
      fill(g, track, "#0a0e15");
      const x = track.map(q => q[0]), at = u => [u, p[1] - (u - p[0]) * n[0] / n[1]], a = at(Math.min(...x)), b = at(Math.max(...x));
      for (const d of [-.32, .32]) line(g, [[a[0], a[1] + d], [b[0], b[1] + d]], css(PAPER, .75), .1);
      for (let u = a[0]; u < b[0]; u += .8) { const q = at(u); line(g, [[q[0], q[1] - .5], [q[0] + .2, q[1] + .5]], css(PAPER, .28), .1); }
      moving.trains.push([a, b]);
    },
    function foundryRow(g, plot, o) {
      const tanks = [[108, 68], [112.6, 69.4], [109.6, 72.4]];
      town(g, away(divide(plot, { ...o, size: 15, angle: .35, stretch: .55 }), [110, 70], 5.4), o, 1.7, () => "halls");
      for (const [x, y] of tanks) { shadow(g, circle(x, y, 1.9, 20), 2.4); const t = o.roof(.8); dot(g, x, y, 1.95, css(t)); for (const r of [1.4, .8]) line(g, circle(x, y, r, 24), css(mix(t, [0, 0, 0], .35)), .12, true); }
      moving.smoke.push([118, 58], [113, 54]);
    },
    function chromeHeights(g, plot, o) { town(g, divide(plot, { ...o, size: 21, angle: .78 }), o, 4.2, () => "tower"); },
    function wireBazaar(g, plot, o) {
      const houses = divide(plot, { ...o, size: 1.7, angle: -.35 });
      town(g, houses, o, 1.3);
      for (let i = 0; i < 26; i++) { const a = middle(houses[Math.floor(o.r() * houses.length)]), b = middle(houses[Math.floor(o.r() * houses.length)]); if (distance(a, b) < 11) line(g, [a, b], css(PAPER, .5), .07); }
    },
    function theHive(g, plot, o) {
      const s = 1.62;
      for (let q = -12; q <= 12; q++) for (let j = -12; j <= 12; j++) {
        const x = 97 + q * s * 1.5, y = 84 + (j + (q & 1) / 2) * s * 1.732, hex = circle(x, y, s * .92);
        if (!hex.every(p => inside(plot, p)) || o.r() < .07) continue;
        shadow(g, hex, 1.4);
        const t = o.roof(o.r());
        fill(g, hex, css(t)); line(g, hex, css(mix(t, [255, 255, 255], .34)), .1, true);
        fill(g, circle(x, y, s * .5), css(o.r() < .3 ? mix(t, [255, 255, 255], .45) : mix(t, [0, 0, 0], .45)));
      }
    },
    function orbitalDock(g, plot, o) {
      const [x, y] = [130, 43];
      town(g, away(divide(plot, { ...o, size: 6, angle: .3 }), [x, y], 10), o, 1.4);
      for (const [r, w] of [[8.8, .9], [5.9, .6], [3, .5]]) line(g, circle(x, y, r, 60), css(o.roof(.75)), w, true);
      for (let i = 0; i < 24; i++) { const a = i * Math.PI / 12, p = r => [x + r * Math.cos(a), y + r * Math.sin(a)]; line(g, [p(i % 6 ? 7.4 : 3), p(8.4)], css(PAPER, i % 6 ? .35 : .8), i % 6 ? .1 : .3); }
      shadow(g, circle(x, y, 1.5, 8), 5); fill(g, circle(x, y, 1.6, 8), css(PAPER));
      moving.radars.push([x, y, 8.4]);
    },
    function glassSpire(g, plot, o) {
      const [x, y] = [86, 42];
      town(g, away(divide(plot, { ...o, size: 6.5, angle: 1.1 }), [x, y], 6.2), o, 2, s => area(s) > 6 ? "court" : "");
      line(g, circle(x, y, 5.6, 48), css(PAPER, .4), .14, true);
      shadow(g, circle(x, y, 2.8, 8), 13);
      for (let i = 0; i < 4; i++) { const t = o.roof(.7 + i * .1), s = circle(x, y, 4.2 - i * 1.05, 8, i * .39); fill(g, s, css(mix(t, [255, 255, 255], i * .16))); line(g, s, css(PAPER, .8), .1, true); }
    },
    function skylineZero(g, plot, o) { town(g, divide(plot, { ...o, size: 15, angle: .08 }), o, 6, () => "tower"); }];

  // --- The picture of the city ---

  function district(g, i) {
    const owner = look.owners[i], owned = owner >= 0, colour = owned ? look.colours[owner] : GREY, plot = PLOTS[i];
    const ground = owned ? mix([15, 20, 29], colour, .24) : [24, 30, 40];
    const o = { r: random(40 + i), ground, roof: t => owned ? mix(mix(colour, [18, 22, 32], .62), colour, t * .72) : mix([50, 57, 69], [88, 96, 110], t) };
    fill(g, plot, css(ground));
    PLANS[i](g, plot, o);
    if (owned) { g.save(); Draw.path(g, plot, true); g.clip(); line(g, plot, css(colour, .3), 2.6, true); g.restore(); }
    line(g, plot, css(look.selected === i ? [255, 255, 255] : colour, owned || look.selected === i ? 1 : .7), look.selected === i ? .62 : owned ? .36 : .16, true);
  }

  /** The platform of a player. It has one more part for each tech phase. */
  function base(g, b) {
    const [x, y] = SLOTS[b.slot], c = look.colours[b.id];
    glow(g, x, y, 11, 11, c, .34);
    const plate = circle(x, y, 6, 6, Math.PI / 6);
    shadow(g, plate, 1.6); fill(g, plate, css(mix([15, 20, 29], c, .24))); line(g, plate, css(b.selected ? [255, 255, 255] : c), b.selected ? .7 : .4, true);
    for (let i = 0; i < 6; i++) {
      const a = (i - 1.5) * Math.PI / 3, s = circle(x + 3.5 * Math.cos(a), y + 3.5 * Math.sin(a), 1.35, 6, Math.PI / 6);
      if (i < b.phase) { shadow(g, s, 1.6); fill(g, s, css(mix(c, [18, 22, 32], .35))); line(g, s, css(mix(c, [255, 255, 255], .4)), .1, true); } else line(g, s, css(c, .5), .12, true);
    }
    const core = circle(x, y, 1.6, 6, Math.PI / 6); shadow(g, core, 3); fill(g, core, css(mix(c, [255, 255, 255], .3)));
  }

  function transform(g) { g.setTransform(k * ratio, 0, 0, k * ratio, left * ratio, top * ratio); }

  function paint() {
    moving = { smoke: [], fans: [], trains: [], radars: [] };
    const g = Draw.layer(canvas, 1);
    g.lineJoin = g.lineCap = "round";
    g.fillStyle = css(WATER); g.fillRect(0, 0, canvas.width, canvas.height);
    transform(g);
    // The depth of the water around the island.
    [[17, 2], [12, 5], [7.4, 8], [3.6, 12]].forEach(([w, light]) => { line(g, COAST, css(mix(WATER, [70, 116, 150], light / 40)), w * 2, true); });
    look.bases.forEach(b => { const p = SLOTS[b.slot], i = CENTRES.reduce((best, c, n) => distance(c, p) < distance(CENTRES[best], p) ? n : best, 0); line(g, [p, CENTRES[i]], "#0b1018", 1.3); line(g, [p, CENTRES[i]], css(PAPER, .3), .12); });
    fill(g, COAST, "#0b1018"); line(g, COAST, css(PAPER, .5), .16, true);
    for (const b of BORDERS) if (b.river) line(g, [b.a, b.b], css(mix(WATER, [70, 116, 150], .28)), 3.6);
    for (const b of BORDERS) if (b.river) {
      const m = [(b.a[0] + b.b[0]) / 2, (b.a[1] + b.b[1]) / 2], d = distance(b.a, b.b), n = [(b.b[1] - b.a[1]) / d * 2.4, (b.a[0] - b.b[0]) / d * 2.4];
      const deck = [[m[0] - n[0], m[1] - n[1]], [m[0] + n[0], m[1] + n[1]]];
      g.lineCap = "butt"; line(g, deck, css(PAPER, .75), 1.3); line(g, deck, "#141a25", 1); g.lineCap = "round";
    }
    look.owners.forEach((owner, i) => { if (owner >= 0) { const [x, y] = middle(PLOTS[i]); glow(g, x, y, 17, 14, look.colours[owner], .26); } });
    look.owners.forEach((_, i) => district(g, i));
    look.bases.forEach(b => base(g, b));
    picture = g.canvas;
  }

  // --- What moves ---

  function traffic(now) {
    BORDERS.forEach((b, n) => {
      if (b.river) return;
      const d = distance(b.a, b.b), count = Math.ceil(d / 4);
      for (let i = 0; i < count; i++) for (const way of [1, -1]) {
        const t = (now / 1000 * (1.5 + n % 3 * .4) / d + i / count + n * .13 + (way > 0 ? 0 : .4 / count)) % 1, u = way > 0 ? t : 1 - t;
        const side = .24 * way, x = b.a[0] + (b.b[0] - b.a[0]) * u - (b.b[1] - b.a[1]) / d * side, y = b.a[1] + (b.b[1] - b.a[1]) * u + (b.b[0] - b.a[0]) / d * side;
        dot(ctx, x, y, .15, way > 0 ? "rgb(255 236 200 / .95)" : "rgb(255 150 120 / .8)");
      }
    });
  }

  function above(now) {
    for (const [x, y, r] of moving.fans) for (let i = 0; i < 3; i++) { const a = now / 320 + i * 2.094; line(ctx, [[x, y], [x + r * Math.cos(a), y + r * Math.sin(a)]], "#a5aebd", .13); }
    for (const [x, y] of moving.smoke) for (let i = 0; i < 6; i++) { const t = (now / 7000 + i / 6 + x) % 1; dot(ctx, x + t * 7, y - t * 3.4, .6 + t * 1.9, css([190, 190, 200], .2 * (1 - t))); }
    for (const [a, b] of moving.trains) {
      const t = (now / 9000) % 2, u = t < 1 ? t : 2 - t, d = distance(a, b), step = 2.2 / d;
      for (let c = 0; c < 4; c++) { const v = u * (1 - 4 * step) + c * step, p = q => [a[0] + (b[0] - a[0]) * q, a[1] + (b[1] - a[1]) * q]; ctx.lineCap = "butt"; line(ctx, [p(v), p(v + step * .88)], css(PAPER), .8); }
    }
    for (const [x, y, r] of moving.radars) { const a = now / 1800; ctx.beginPath(); ctx.moveTo(x, y); ctx.arc(x, y, r, a, a + .7); ctx.closePath(); ctx.fillStyle = css(PAPER, .13); ctx.fill(); line(ctx, [[x, y], [x + r * Math.cos(a + .7), y + r * Math.sin(a + .7)]], css(PAPER, .7), .12); }
  }

  function flight(army, now) {
    const place = id => { const b = look.bases.find(b => b.id === id); return b && SLOTS[b.slot]; };
    const to = army.boss ? [93, 9] : army.district >= 0 ? CENTRES[army.district] : place(army.player), from = army.from < 0 ? [WIDTH / 2, -6] : place(army.from);
    if (!to || !from) return;
    const colour = army.from < 0 ? [255, 255, 255] : look.colours[army.from], d = distance(from, to);
    const bend = [(from[0] + to[0]) / 2 + (to[1] - from[1]) * .16, (from[1] + to[1]) / 2 - (to[0] - from[0]) * .16];
    const point = t => [0, 1].map(i => (1 - t) ** 2 * from[i] + 2 * t * (1 - t) * bend[i] + t * t * to[i]);
    const route = Array.from({ length: 41 }, (_, i) => point(i / 40));
    if (!army.returning) {
      ctx.save();
      Draw.path(ctx, army.district >= 0 ? PLOTS[army.district] : circle(...to, 6, 6, Math.PI / 6), true); ctx.clip();
      const move = now / 700 % 2.4;
      for (let u = -60; u < 60; u += 2.4) line(ctx, [[to[0] + u + move, to[1] - 24], [to[0] + u - 24 + move, to[1] + 24]], css(colour, .5), .5);
      ctx.restore();
    }
    line(ctx, route, "rgb(5 8 13 / .8)", .95);
    ctx.setLineDash([1.2, .9]); ctx.lineDashOffset = (army.returning ? 1 : -1) * now / 320;
    line(ctx, route, css(colour, army.returning ? .5 : 1), .42);
    ctx.setLineDash([]);
    army.shown += (army.progress - army.shown) * .06;
    const t = army.returning ? 1 - army.shown : army.shown, way = army.returning ? -1 : 1;
    for (let i = 4; i >= 0; i--) {
      const v = Math.max(0, Math.min(1, t - way * i * 2.1 / d)), [x, y] = point(v), [x2, y2] = point(Math.max(0, v - .01)), [x3, y3] = point(Math.min(1, v + .01));
      const a = Math.atan2(y3 - y2, x3 - x2) + (way < 0 ? Math.PI : 0), p = (r, turn) => [x + r * Math.cos(a + turn), y + r * Math.sin(a + turn)], s = i ? 1 : 1.5;
      const arrow = [p(1.1 * s, 0), p(1.1 * s, 2.5), p(.35 * s, Math.PI), p(1.1 * s, -2.5)];
      line(ctx, arrow, "#05080d", .5, true); fill(ctx, arrow, css(i ? colour : [255, 255, 255]));
    }
  }

  function frame(now) {
    const time = still ? 0 : now;
    ctx.setTransform(1, 0, 0, 1, 0, 0); ctx.drawImage(picture, 0, 0);
    transform(ctx);
    traffic(time); above(time);
    pulses = pulses.filter(p => now - p.start < 1400);
    for (const q of pulses) { const t = Math.max(0, (now - q.start) / 1400); fill(ctx, PLOTS[q.district], css(q.colour, .7 * (1 - t))); line(ctx, shrink(PLOTS[q.district], 1 + t * .5, CENTRES[q.district]), css(q.colour, 1 - t), .5, true); }
    for (const army of armies) flight(army, time);
    loop = requestAnimationFrame(frame);
  }

  // --- For the page ---

  function resize() {
    const w = canvas.clientWidth, h = canvas.clientHeight;
    if (!w || !h) return;
    ratio = Math.min(2, devicePixelRatio || 1);
    canvas.width = w * ratio; canvas.height = h * ratio;
    const free = w - Number(canvas.dataset.side ?? 0);
    k = Math.min(free / WIDTH, (h - 24) / HEIGHT);
    left = (free - WIDTH * k) / 2; top = (h - HEIGHT * k) / 2;
    if (look.owners.length) paint();
  }
  const screen = ([x, y]) => [left + x * k, top + y * k];

  return {
    start(element) { canvas = element; ctx = canvas.getContext("2d"); resize(); },
    /** The other map uses the same canvas after this. */
    stop() { cancelAnimationFrame(loop); look = EMPTY; armies = []; pulses = []; },
    resize,
    show(next) {
      const first = !look.owners.length;
      if (!first) next.owners.forEach((owner, i) => { if (owner !== look.owners[i]) pulses.push({ district: i, colour: owner < 0 ? GREY : next.colours[owner], start: performance.now() }); });
      const changed = JSON.stringify(next) !== JSON.stringify(look);
      look = next;
      if (changed) paint();
      if (first) loop = requestAnimationFrame(frame);
    },
    fly(next) { armies = next.map(a => ({ ...a, shown: armies.find(b => b.key === a.key)?.shown ?? a.progress })); },
    labelOf: i => { const [x, y] = screen(CENTRES[i]); return [x, y - 10 + (i === 9 || i === 10 ? 7 * k : 0)]; },
    placeOfBoss: () => screen([93, 9]),
    labelOfBase: slot => screen([SLOTS[slot][0], SLOTS[slot][1] + 6.4]),
    hitBase: (x, y) => SLOTS.findIndex(slot => distance(slot, [(x - left) / k, (y - top) / k]) < 6.5),
    hit: (x, y) => look.owners.findIndex((_, i) => inside(CELLS[i], [(x - left) / k, (y - top) / k])),
  };
})();
