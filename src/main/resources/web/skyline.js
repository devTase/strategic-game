"use strict";
/*
 * The city from the front, on three decks, one above the other. The unit is one pixel in a window that is 800 high.
 * The city changes rarely, so it is a picture that this file keeps. What moves comes on top in each frame.
 */
const Skyline = (() => {
  const { mix, css, random, fill, line, dot, glow } = Draw;
  // Deck by deck from the top, from the left to the right.
  const DECKS = [[11, 10, 6, 9], [7, 4, 1, 5], [2, 0, 8, 3]];
  const DECK_Y = [.352, .588, .812], DECK_HEIGHT = 27, WATER = .848;
  const SLOTS = [.30, .92, .07, .52, .73, .185];
  const WALLS = [[58, 62, 78], [74, 62, 66], [52, 68, 78], [70, 66, 84], [62, 72, 74], [82, 72, 66]];
  const WARM = [255, 206, 138], COLD = [186, 220, 238], OFF = [104, 104, 116];
  const still = matchMedia("(prefers-reduced-motion: reduce)").matches;

  let canvas, ctx, city, platforms, k = 1, ratio = 1, W = 1160, C = 1160, H = 800;
  const EMPTY = { owners: [], bases: [], colours: {}, selected: -1 };
  let look = EMPTY, armies = [], pulses = [], loop;
  let moving;

  const deckOf = i => DECKS.findIndex(d => d.includes(i));
  function ground(i) {
    const deck = deckOf(i), column = DECKS[deck].indexOf(i), w = C / 4;
    return { x: column * w + 9, y: DECK_Y[deck] * H, w: w - 18, deck };
  }
  const rect = (g, x, y, w, h, style) => { g.fillStyle = style; g.fillRect(x, y, w, h); };

  // --- Parts of a building ---

  function lightOf(o) {
    const t = o.r();
    return t < o.tint ? mix(o.light, [255, 255, 255], .25) : t < .75 ? WARM : COLD;
  }

  function pane(g, x, y, w, h, o, chance = o.lit) {
    if (o.r() > chance) { rect(g, x, y, w, h, css([14, 18, 28], .75)); return; }
    const c = lightOf(o), a = .5 + o.r() * .5;
    rect(g, x, y, w, h, css(c, a));
    if (w > 3 && o.r() < .3) rect(g, x, y + h * .5, w * (.3 + o.r() * .4), h * .5, css([24, 20, 26], .55));
  }

  const FACADES = [
    function grid(g, x, y, w, h, o) {
      const step = 7.4, columns = Math.floor((w - 4) / 6.4), gap = (w - columns * 4) / (columns + 1);
      for (let j = y + 6; j < y + h - 12; j += step) for (let i = 0; i < columns; i++) pane(g, x + gap + i * (4 + gap), j, 4, 4.4, o);
    },
    function ribbons(g, x, y, w, h, o) {
      for (let j = y + 5; j < y + h - 12; j += 6.2) {
        rect(g, x + 2, j + 3.6, w - 4, .8, css([255, 255, 255], .08));
        for (let i = x + 2.5; i < x + w - 4; i += 5.2) pane(g, i, j, 4.8, 3.4, o, o.lit * .85);
      }
    },
    function fins(g, x, y, w, h, o) {
      for (let i = x + 3; i < x + w - 4; i += 6) {
        for (let j = y + 5; j < y + h - 13; j += 9) pane(g, i, j, 3.2, 7.6, o, o.lit * .8);
        rect(g, i + 4.2, y + 2, .9, h - 12, css([255, 255, 255], .11));
      }
    },
    function balconies(g, x, y, w, h, o) {
      const columns = Math.max(1, Math.floor((w - 3) / 11)), gap = (w - columns * 8) / (columns + 1);
      for (let j = y + 7; j < y + h - 14; j += 10) for (let i = 0; i < columns; i++) {
        const u = x + gap + i * (8 + gap);
        pane(g, u, j, 3.4, 5, o); pane(g, u + 4.2, j, 3.4, 5, o);
        if (o.r() < .6) { rect(g, u - .8, j + 5.2, 9.4, .9, css([12, 14, 20], .9)); for (let b = 0; b < 5; b++) rect(g, u - .4 + b * 2.1, j + 2.8, .5, 2.6, css([150, 152, 164], .55)); }
        else if (o.r() < .6) { rect(g, u + 1, j + 5.6, 3.6, 2.2, "#8d9098"); rect(g, u + 1.6, j + 6.2, 1.4, 1, "#33363e"); }
        if (o.r() < .12) for (let c = 0; c < 4; c++) rect(g, u + c * 2.1, j + 6.4, 1.4, 1.8 + o.r() * 1.4, css([[186, 90, 84], [206, 196, 170], [88, 122, 150], [150, 142, 90]][Math.floor(o.r() * 4)], .8));
      }
    }];

  /** Signs with invented letters. Only the owner of a district has light for them. */
  function sign(g, x, y, w, h, o) {
    const on = o.owned, c = on ? o.light : OFF;
    if (on) glow(g, x + w / 2, y + h / 2, h * .8, h * .75, c, .34);
    rect(g, x - .8, y - .8, w + 1.6, h + 1.6, "#0a0c12");
    g.strokeStyle = css(c, on ? 1 : .5); g.lineWidth = .8; g.strokeRect(x, y, w, h);
    const upright = h > w, size = Math.min(w, h) - 2.6, count = Math.floor((upright ? h : w) / (size + 1.5));
    g.lineWidth = Math.max(.7, size * .14);
    g.strokeStyle = on ? css(mix(c, [255, 255, 255], .45)) : css(c, .55);
    for (let i = 0; i < count; i++) {
      const u = x + 1.3 + (upright ? 0 : i * (size + 1.5)), v = y + 1.3 + (upright ? i * (size + 1.5) : 0);
      g.beginPath();
      for (let s = 0; s < 3; s++) {
        const a = Math.floor(o.r() * 3) / 2, b = Math.floor(o.r() * 3) / 2;
        if (o.r() < .5) { g.moveTo(u, v + a * size); g.lineTo(u + size, v + a * size); } else { g.moveTo(u + b * size, v); g.lineTo(u + b * size, v + size); }
      }
      g.stroke();
    }
  }

  function billboard(g, x, y, w, h, o) {
    for (const p of [.2, .8]) rect(g, x + w * p, y + h, 1, 7, "#474b57");
    rect(g, x - 1, y - 1, w + 2, h + 2, "#0a0c12");
    if (!o.owned) { rect(g, x, y, w, h, "#2a2d38"); for (let i = 0; i < 3; i++) rect(g, x + w * .14, y + h * (.24 + i * .2), w * (.6 - i * .14), h * .08, css(OFF, .35)); return; }
    glow(g, x + w / 2, y + h / 2, w, h * 1.2, o.light, .36);
    const ad = g.createLinearGradient(x, y, x + w, y + h);
    ad.addColorStop(0, css(mix(o.light, [0, 0, 0], .1))); ad.addColorStop(1, css(mix(o.light, [16, 12, 40], .7)));
    g.fillStyle = ad; g.fillRect(x, y, w, h);
    dot(g, x + w * .28, y + h * .42, h * .2, css([255, 255, 255], .9));
    fill(g, [[x + w * .1, y + h], [x + w * .28, y + h * .62], [x + w * .46, y + h]], css([255, 255, 255], .9));
    for (let i = 0; i < 3; i++) rect(g, x + w * .56, y + h * (.24 + i * .2), w * (.34 - i * .08), h * .09, css([255, 255, 255], .85 - i * .2));
    moving.screens.push([x, y, w, h]);
  }

  function roof(g, x, y, w, o) {
    rect(g, x - 1, y - 2, w + 2, 2.6, css(mix(o.wall, [255, 255, 255], .2)));
    let u = x + 3;
    while (u < x + w - 8) {
      const t = o.r();
      if (t < .2) { rect(g, u, y - 10, 8, 6, "#6b5a50"); rect(g, u, y - 11, 8, 1.2, "#857064"); rect(g, u + 1, y - 4, 1, 3, "#3a3d47"); rect(g, u + 6, y - 4, 1, 3, "#3a3d47"); u += 12; }
      else if (t < .5) { rect(g, u, y - 6, 7, 4.4, "#7d828e"); for (let i = 0; i < 3; i++) rect(g, u + 1 + i * 2, y - 5, 1, 2.6, "#343843"); u += 10; }
      else if (t < .72) { const h = 9 + o.r() * 16; rect(g, u, y - h, .9, h - 1, "#7f8594"); rect(g, u - 2, y - h * .8, 5, .7, "#7f8594"); rect(g, u - 1.4, y - h * .6, 3.8, .7, "#7f8594"); if (h > 18) moving.beacons.push([u + .4, y - h - 1]); u += 7; }
      else if (t < .84) { g.beginPath(); g.arc(u + 3, y - 6, 3.4, .6, 3.9); g.fillStyle = "#9aa0ad"; g.fill(); rect(g, u + 2.6, y - 4, .9, 3, "#555a67"); u += 9; }
      else u += 8;
    }
  }

  function tower(g, x, base, w, h, o, style = Math.floor(o.r() * 4)) {
    const wall = o.wall = o.walls ?? WALLS[Math.floor(o.r() * WALLS.length)], y = base - h;
    const body = g.createLinearGradient(x, 0, x + w, 0);
    body.addColorStop(0, css(mix(wall, [255, 255, 255], .07))); body.addColorStop(.8, css(mix(wall, [0, 0, 0], .18))); body.addColorStop(1, css(mix(wall, [0, 0, 0], .42)));
    g.fillStyle = body; g.fillRect(x, y, w, h);
    FACADES[style](g, x, y, w, h, o);
    roof(g, x, y, w, o);
    if (o.r() < .5) rect(g, x + (o.r() < .5 ? 1 : w - 2.4), y + 4, 1.2, h - 4, css([20, 22, 30], .8));
    // The street floor.
    rect(g, x, base - 9, w, 9, css(mix(wall, [0, 0, 0], .5)));
    for (let u = x + 2; u < x + w - 6; u += 9) {
      const open = o.r() < (o.owned ? .8 : .35);
      rect(g, u, base - 6.6, 7, 6.6, open ? css(o.r() < .5 ? WARM : lightOf(o), .9) : "#171a23");
      rect(g, u - .6, base - 8.2, 8.2, 1.8, css(open ? o.light : OFF, open ? .95 : .5));
    }
    if (o.owned) { rect(g, x - 1, y - 2.4, w + 2, 1, css(o.light)); }
    if (h > 46 && o.r() < .5) { const n = 24 + o.r() * Math.min(34, h * .4); sign(g, o.r() < .5 ? x - 3 : x + w - 4, y + 10 + o.r() * (h - n - 26), 7.4, n, o); }
    else if (w > 34 && h > 30 && o.r() < .5) sign(g, x + 5, y + h - 21, w - 10, 7.4, o);
  }

  /** A dark row at the back and a row with all details in front of it. */
  function street(g, p, o, low, high, narrow = 24, wide = 46) {
    for (let x = p.x + 4; x < p.x + p.w - 20;) {
      const w = 20 + o.r() * 24, h = low + (high - low) * (.55 + o.r() * .5);
      rect(g, x, p.y - h, w, h, css(mix(WALLS[Math.floor(o.r() * 6)], [22, 26, 44], .66)));
      for (let j = p.y - h + 5; j < p.y - 8; j += 7) for (let i = x + 3; i < x + w - 4; i += 6) if (o.r() < o.lit * .4) rect(g, i, j, 2.6, 2.6, css(lightOf(o), .5));
      x += w + 3;
    }
    for (let x = p.x + 1; x < p.x + p.w - narrow * .7;) {
      const w = Math.min(p.x + p.w - x - 1, narrow + o.r() * (wide - narrow));
      tower(g, x, p.y, w, low + o.r() * (high - low) * .8, o);
      x += w + 1 + o.r() * 3;
    }
  }

  function chimney(g, x, base, h, o, fire) {
    fill(g, [[x - 6, base], [x - 4, base - h], [x + 4, base - h], [x + 6, base]], "#5d5358");
    fill(g, [[x + 1, base], [x + 1, base - h], [x + 4, base - h], [x + 6, base]], "#40393f");
    for (const t of [.1, .22]) rect(g, x - 4.4 - t, base - h * (1 - t), 9, 4, "#a8584a");
    if (o.owned) rect(g, x - 5, base - h - 1, 10, 1.6, css(o.light));
    moving.smoke.push({ x, y: base - h, fire, phase: o.r() });
  }

  const BOXES = ["#8d4a38", "#3e6a70", "#8c7443", "#4c5a78", "#6d4a62", "#5c6a50"];
  function container(g, x, y, o, w = 26) {
    rect(g, x, y, w, 10, BOXES[Math.floor(o.r() * 6)]);
    for (let i = 2; i < w - 1; i += 2.4) rect(g, x + i, y + 1.2, .8, 7.6, "rgb(0 0 0 / .28)");
    rect(g, x, y, w, 1, "rgb(255 255 255 / .22)");
    if (o.r() < .3) rect(g, x + w * .3, y + 3.4, w * .4, 3, "rgb(240 236 224 / .6)");
  }

  function lamps(g, x1, y1, x2, y2, sag, o, count) {
    g.beginPath(); g.moveTo(x1, y1); g.quadraticCurveTo((x1 + x2) / 2, Math.max(y1, y2) + sag, x2, y2);
    g.strokeStyle = "#11131b"; g.lineWidth = .9; g.stroke();
    for (let i = 1; i < count; i++) {
      const t = i / count, a = (1 - t) ** 2, b = 2 * t * (1 - t), c = t * t;
      const x = a * x1 + b * (x1 + x2) / 2 + c * x2, y = a * y1 + b * (Math.max(y1, y2) + sag) + c * y2;
      dot(g, x, y + 1, 1.3, o.owned ? css(i % 2 ? o.light : WARM) : css(OFF, .7));
    }
  }

  // --- Districts ---

  const DISTRICTS = [
    function smogFlats(g, p, o) {
      for (const [t, h] of [[.16, 118], [.27, 104], [.82, 112]]) chimney(g, p.x + p.w * t, p.y, h, o);
      street(g, p, o, 30, 74, 26, 44);
    },
    function dataCatacombs(g, p, o) {
      for (let i = 0; i < 5; i++) {
        const w = p.w / 5 - 4, x = p.x + 2 + i * (w + 4), h = 74 + (i * 37 % 40), y = p.y - h;
        rect(g, x, y, w, h, "#232936"); rect(g, x + w - 6, y, 6, h, "#181d28"); rect(g, x, y, w, 2, "#4a5468");
        for (let j = y + 24; j < p.y - 6; j += 5) {
          rect(g, x + 4, j, w - 13, 3.4, "#10141d");
          for (let n = x + 6; n < x + w - 11; n += 3) if (o.r() < .75) rect(g, n, j + 1, 1.6, 1.4, css(o.owned ? o.r() < .8 ? o.light : WARM : o.r() < .4 ? WARM : OFF, .5 + o.r() * .5));
        }
        for (const n of [.27, .66]) { const cx = x + w * n, cy = y + 12; dot(g, cx, cy, 8, "#0d1017"); moving.fans.push([cx, cy, 6.6]); }
        if (i) for (let n = 0; n < 3; n++) { g.beginPath(); g.moveTo(x - 6, p.y - 30 - n * 6); g.bezierCurveTo(x - 4, p.y - 12 - n * 6, x + 1, p.y - 12 - n * 6, x + 3, p.y - 32 - n * 6); g.strokeStyle = n === 1 && o.owned ? css(o.light) : "#4b5262"; g.lineWidth = 1.4; g.stroke(); }
      }
      rect(g, p.x + p.w * .5, p.y - 148, 1.4, 66, "#7f8594"); for (const y of [142, 134, 126]) rect(g, p.x + p.w * .5 - 7, p.y - y, 15, .9, "#7f8594");
      moving.beacons.push([p.x + p.w * .5 + .6, p.y - 150]);
    },
    function rustMarket(g, p, o) {
      for (let x = p.x + 6, i = 0; x < p.x + p.w - 28; x += 28, i++) for (let j = 0, n = 2 + Math.floor(o.r() * 5); j < n; j++) container(g, x + (j % 2) * 2, p.y - 32 - j * 10.6, o);
      billboard(g, p.x + p.w * .62, p.y - 122, 54, 26, o);
      for (let x = p.x + 4; x < p.x + p.w - 24; x += 27) {
        rect(g, x + 1, p.y - 17, 22, 17, "#241f22"); rect(g, x + 3, p.y - 14, 18, 9, css(WARM, o.owned ? .92 : .4));
        for (let i = 0; i < 4; i++) rect(g, x + 4 + i * 4.4, p.y - 8 - o.r() * 3, 3, 4, BOXES[Math.floor(o.r() * 6)]);
        for (let i = 0; i < 6; i++) fill(g, [[x + i * 4, p.y - 23], [x + i * 4 + 4, p.y - 23], [x + i * 4 + 4.6, p.y - 15.5], [x + i * 4 + .6, p.y - 15.5]], i % 2 ? "#d8cfbd" : css(o.owned ? mix(o.light, [40, 20, 20], .25) : [120, 84, 70]));
        rect(g, x, p.y - 5, 24, 5, "#4a3a34");
      }
      lamps(g, p.x + 4, p.y - 44, p.x + p.w * .5, p.y - 40, 16, o, 14); lamps(g, p.x + p.w * .5, p.y - 40, p.x + p.w - 4, p.y - 46, 16, o, 14);
    },
    function neonHarbor(g, p, o) {
      street(g, { ...p, w: p.w * .36 }, o, 34, 78, 26, 42);
      for (let x = p.x + p.w * .4; x < p.x + p.w - 28; x += 28) for (let j = 0, n = 1 + Math.floor(o.r() * 4); j < n; j++) container(g, x, p.y - 10.4 - j * 10.6, o);
      for (const t of [.47, .76]) {
        const x = p.x + p.w * t, c = o.owned ? css(mix(o.light, [90, 80, 70], .3)) : "#8a7a58", top = p.y - 104;
        for (const u of [0, 34]) { rect(g, x + u, top, 4, 104, c); for (let j = 0; j < 6; j++) line(g, [[x + 4, top + 22 + j * 14], [x + 34, top + 36 + j * 14]], css([120, 122, 132], .28), 1); }
        rect(g, x - 26, top - 4, 84, 5, c); rect(g, x + 14, top - 26, 3, 24, c);
        line(g, [[x - 26, top - 3], [x + 15, top - 26], [x + 58, top - 3]], css([150, 152, 160]), 1);
        for (let i = 0; i < 14; i++) line(g, [[x - 26 + i * 6, top + 1], [x - 23 + i * 6, top - 4]], "rgb(0 0 0 / .4)", .8);
        rect(g, x + 2, top + 2, 10, 8, "#20242f"); rect(g, x + 3, top + 4, 7, 3.6, css(WARM, .9));
        moving.beacons.push([x + 15, top - 28]); moving.hooks.push([x - 20, top + 1, o.r()]);
      }
    },
    function ghostMetro(g, p, o) {
      street(g, p, o, 58, 122, 26, 44);
      const y = p.y - 34;
      rect(g, p.x - 6, y, p.w + 12, 6, "#4b5160"); rect(g, p.x - 6, y, p.w + 12, 1, "#868da0"); rect(g, p.x - 6, y + 5, p.w + 12, 1.4, css(o.light, o.owned ? 1 : .35));
      for (let x = p.x + 14; x < p.x + p.w; x += 46) { rect(g, x, y + 6, 7, 28, "#3c414e"); fill(g, [[x - 7, y + 6], [x + 14, y + 6], [x + 7, y + 13], [x, y + 13]], "#3c414e"); }
      for (let x = p.x; x < p.x + p.w; x += 46) rect(g, x + 38, y - 22, 1.2, 22, "#6d7382");
      line(g, [[p.x - 6, y - 21], [p.x + p.w + 6, y - 21]], "#6d7382", .8);
      moving.trains.push([p.x - 6, y, p.w + 12]);
    },
    function foundryRow(g, p, o) {
      const fire = [255, 120, 44];
      for (const [t, h] of [[.12, 134], [.24, 118], [.9, 126]]) chimney(g, p.x + p.w * t, p.y, h, o, true);
      for (let i = 0; i < 3; i++) { const x = p.x + p.w * .66 + i * 19; rect(g, x, p.y - 82, 16, 82, "#565a66"); rect(g, x + 10, p.y - 82, 6, 82, "#3e424d"); g.beginPath(); g.ellipse(x + 8, p.y - 82, 8, 5, 0, Math.PI, 0); g.fillStyle = "#6d7280"; g.fill(); for (let j = 1; j < 5; j++) rect(g, x, p.y - j * 17, 16, 1, "#2c303a"); }
      const w = p.w - 8, n = 7;
      for (let i = 0; i < n; i++) { const x = p.x + 4 + i * w / n; fill(g, [[x, p.y - 44], [x, p.y - 64], [x + w / n, p.y - 44]], "#6a5150"); fill(g, [[x, p.y - 46], [x, p.y - 61], [x + 8, p.y - 55], [x + 8, p.y - 46]], css(o.owned ? o.light : WARM, o.owned ? .75 : .3)); }
      rect(g, p.x + 4, p.y - 44, w, 44, "#4d3f42");
      for (let i = 0; i < w; i += 7) rect(g, p.x + 4 + i, p.y - 44, .7, 44, "rgb(0 0 0 / .3)");
      for (let i = 0; i < 5; i++) { const x = p.x + 14 + i * w / 5; glow(g, x + 13, p.y - 10, 34, 26, fire, .5); rect(g, x, p.y - 27, 27, 27, "#1d1416"); const f = g.createLinearGradient(0, p.y - 25, 0, p.y); f.addColorStop(0, "#5a1e10"); f.addColorStop(.6, "#ff7a2c"); f.addColorStop(1, "#ffd98a"); g.fillStyle = f; g.fillRect(x + 2, p.y - 25, 23, 25); for (let j = 1; j < 4; j++) rect(g, x + 2 + j * 5.6, p.y - 25, 1, 25, "#1d1416"); }
      rect(g, p.x + 4, p.y - 36, w, 4, "#7a6a66"); for (let i = 20; i < w; i += 44) rect(g, p.x + i, p.y - 38, 3, 8, "#928079");
      sign(g, p.x + p.w * .36, p.y - 78, 58, 11, o);
    },
    function chromeHeights(g, p, o) {
      const glass = { ...o, r: o.r, walls: [84, 102, 126] };
      [[.02, 48, 116], [.22, 56, 176], [.45, 50, 138], [.66, 58, 158], [.86, 34, 104]].forEach(([t, w, h], i) => {
        const x = p.x + p.w * t;
        tower(g, x, p.y, w, h * .62, glass, i % 2 ? 2 : 1);
        rect(g, x + w * .12, p.y - h * .88, w * .76, h * .27, css([72, 90, 114])); FACADES[1](g, x + w * .12, p.y - h * .88, w * .76, h * .27 + 10, glass);
        rect(g, x + w * .28, p.y - h, w * .44, h * .13, css([92, 112, 138])); rect(g, x + w * .28, p.y - h, w * .44, 1.4, css(o.owned ? o.light : [190, 206, 220]));
        fill(g, [[x + 3, p.y - h * .6], [x + 9, p.y - h * .6], [x + w * .5, p.y - 12], [x + w * .5 - 9, p.y - 12]], "rgb(255 255 255 / .06)");
        rect(g, x + w / 2, p.y - h - 16, 1, 16, "#aab4c4"); moving.beacons.push([x + w / 2 + .5, p.y - h - 17]);
      });
    },
    function wireBazaar(g, p, o) {
      street(g, p, o, 56, 118, 17, 30);
      for (let i = 0; i < 9; i++) { const x = p.x + o.r() * p.w * .6, y = p.y - 34 - o.r() * 66; g.beginPath(); g.moveTo(x, y); const x2 = x + 40 + o.r() * 80, y2 = y + (o.r() - .5) * 30; g.quadraticCurveTo((x + x2) / 2, Math.max(y, y2) + 14, x2, y2); g.strokeStyle = i % 3 || !o.owned ? "#0b0d14" : css(o.light, .85); g.lineWidth = 1; g.stroke(); }
      for (let i = 0; i < 5; i++) sign(g, p.x + 14 + i * p.w / 5 + o.r() * 14, p.y - 46 - o.r() * 34, 7.4 + o.r() * 3, 28 + o.r() * 8, o);
      lamps(g, p.x + 6, p.y - 26, p.x + p.w - 6, p.y - 28, 12, o, 26);
    },
    function theHive(g, p, o) {
      const s = Math.min(13.4, p.w / 23), dx = s * 1.5, dy = s * .866 * 2, cx = p.x + p.w / 2;
      for (let q = -7; q <= 7; q++) {
        const rows = Math.round(5.2 - Math.abs(q) * .42 + (o.r() - .5) * 1.2), x = cx + q * dx;
        for (let j = 0; j < rows; j++) {
          const y = p.y - 12 - j * dy - (Math.abs(q) % 2) * dy / 2, points = n => Array.from({ length: 6 }, (_, i) => [x + n * Math.cos(i * Math.PI / 3), y + n * Math.sin(i * Math.PI / 3)]);
          fill(g, points(s * .97), "#6d6152"); fill(g, points(s * .84), "#2b2830");
          const on = o.r() < o.lit;
          fill(g, points(s * .66), on ? css(lightOf(o), .55 + o.r() * .4) : "#15161e");
          if (on) { rect(g, x - s * .5, y + s * .1, s, .9, "#241f28"); rect(g, x - .5, y - s * .5, .9, s, "#241f28"); }
          if (o.owned) line(g, points(s * .84), css(o.light, .8), .9, true);
          if (j === rows - 1 && o.r() < .5) { rect(g, x, y - s - 14, 1, 14, "#7f8594"); moving.beacons.push([x + .5, y - s - 15]); }
        }
      }
      for (let x = p.x + 6; x < p.x + p.w - 16; x += 25) { rect(g, x, p.y - 9, 20, 9, "#3b3436"); rect(g, x + 3, p.y - 7, 14, 7, css(WARM, o.owned ? .85 : .3)); }
    },
    function orbitalDock(g, p, o) {
      const cx = p.x + p.w * .52;
      street(g, { ...p, w: p.w * .3 }, o, 26, 60, 24, 38); street(g, { ...p, x: p.x + p.w * .76, w: p.w * .24 }, o, 26, 54, 24, 34);
      const beam = g.createLinearGradient(0, p.y - 150, 0, -20); beam.addColorStop(0, css(o.light, .8)); beam.addColorStop(1, css(o.light, .1));
      rect(g, cx - 1.6, -20, 3.2, p.y - 130, beam);
      fill(g, [[cx - 46, p.y], [cx - 9, p.y - 146], [cx - 4, p.y - 146], [cx - 30, p.y]], "#5a6274"); fill(g, [[cx + 46, p.y], [cx + 9, p.y - 146], [cx + 4, p.y - 146], [cx + 30, p.y]], "#434a5a");
      for (let i = 1; i < 9; i++) { const t = i / 9, a = 38 * (1 - t) + 5, y = p.y - 146 * t; rect(g, cx - a, y, 2 * a, 1.6, "#707a8e"); line(g, [[cx - a, y], [cx + a * .85, y - 16]], "#3a4150", 1); line(g, [[cx + a, y], [cx - a * .85, y - 16]], "#3a4150", 1); }
      for (const [y, r] of [[52, 58], [104, 40]]) { g.beginPath(); g.ellipse(cx, p.y - y, r, r * .2, 0, 0, 7); g.strokeStyle = "#8993a8"; g.lineWidth = 6; g.stroke(); g.strokeStyle = css(o.light, o.owned ? 1 : .55); g.lineWidth = 1.4; g.stroke(); for (let i = 0; i < 14; i++) dot(g, cx + r * Math.cos(i * .449), p.y - y + r * .2 * Math.sin(i * .449) + 1.4, .9, css(WARM)); }
      rect(g, cx - 13, p.y - 154, 26, 9, "#8993a8"); rect(g, cx - 11, p.y - 152, 22, 4, css(WARM, .9));
      moving.lifts.push([cx, p.y - 154]);
    },
    function glassSpire(g, p, o) {
      const cx = p.x + p.w / 2, h = 214, half = t => 38 * (1 - t) ** .72 + 1.4;
      street(g, { ...p, w: p.w * .36 }, o, 34, 84, 26, 42); street(g, { ...p, x: p.x + p.w * .66, w: p.w * .34 }, o, 34, 92, 26, 42);
      const edge = side => Array.from({ length: 25 }, (_, i) => [cx + side * half(i / 24), p.y - h * i / 24]);
      const glass = g.createLinearGradient(cx - 38, 0, cx + 38, 0); glass.addColorStop(0, "#7892ac"); glass.addColorStop(.45, "#4a627e"); glass.addColorStop(1, "#24344a");
      fill(g, [...edge(-1), ...edge(1).reverse()], glass);
      g.save(); Draw.path(g, [...edge(-1), ...edge(1).reverse()], true); g.clip();
      for (let y = p.y - 4; y > p.y - h; y -= 5) { rect(g, cx - 40, y, 80, .6, "rgb(10 16 28 / .6)"); for (let x = cx - 38; x < cx + 38; x += 5) if (o.r() < o.lit * .7) rect(g, x, y - 3.8, 4.2, 3.2, css(lightOf(o), .35 + o.r() * .6)); }
      for (let i = -6; i < 12; i++) { line(g, [[cx - 40, p.y - i * 26], [cx + 40, p.y - i * 26 - 66]], css(o.owned ? o.light : [170, 192, 214], .7), 1.1); line(g, [[cx + 40, p.y - i * 26], [cx - 40, p.y - i * 26 - 66]], css(o.owned ? o.light : [170, 192, 214], .7), 1.1); }
      g.restore();
      line(g, edge(-1), css(o.owned ? o.light : [196, 214, 232]), 1.4); line(g, edge(1), css(o.owned ? o.light : [120, 140, 164]), 1.4);
      rect(g, cx - .8, p.y - h - 34, 1.6, 36, "#c4d2e0"); moving.beacons.push([cx, p.y - h - 36]);
    },
    function skylineZero(g, p, o) {
      const at = [[.01, 52, 158, 2], [.22, 58, 206, 1], [.47, 50, 182, 0], [.68, 60, 222, 2], [.88, 30, 132, 0]];
      for (const [t, w, h, style] of at) { const x = p.x + p.w * t; tower(g, x, p.y, w, h, { ...o, r: o.r, walls: [62, 66, 92] }, style); if (h > 170) { rect(g, x + w * .3, p.y - h - 12, w * .4, 10, "#4a4f6c"); rect(g, x + w / 2, p.y - h - 30, 1.2, 18, "#9aa2b4"); moving.beacons.push([x + w / 2 + .6, p.y - h - 32]); } }
      for (const [a, b, y] of [[.2, .26, 120], [.42, .48, 148], [.62, .7, 104]]) { rect(g, p.x + p.w * a, p.y - y, p.w * (b - a) + 4, 7, "#7c86a0"); rect(g, p.x + p.w * a, p.y - y + 2, p.w * (b - a) + 4, 2.6, css(WARM, .9)); }
      billboard(g, p.x + p.w * .245, p.y - 178, 44, 24, o);
      billboard(g, p.x + p.w * .7, p.y - 92, 46, 30, o);
    }];

  // --- The picture of the city ---

  function backdrop(g) {
    const sky = g.createLinearGradient(0, 0, 0, H * .5);
    sky.addColorStop(0, "#0b0d1a"); sky.addColorStop(.55, "#221f38"); sky.addColorStop(1, "#4d3444");
    rect(g, 0, 0, W, H, sky);
    const r = random(4);
    for (const [low, high, c] of [[70, 230, [44, 38, 60]], [40, 160, [34, 31, 52]]]) for (let x = -10; x < W;) {
      const w = 14 + r() * 40, h = low + r() * (high - low), y = DECK_Y[0] * H - h;
      rect(g, x, y, w, WATER * H - y, css(c)); if (r() < .3) rect(g, x + w / 2, y - 16, 1, 16, css(c));
      for (let i = 0; i < h / 7; i++) if (r() < .5) rect(g, x + 2 + r() * (w - 5), y + 4 + r() * h * 2, 1.6, 1.6, css([255, 190, 130], .3));
      x += w + r() * 8;
    }
    glow(g, W * .42, DECK_Y[0] * H, W * .7, 130, [214, 118, 84], .3);
  }

  /** The wall between two decks: columns, pipes and the few windows of the people who live there. */
  function underside(g, deck) {
    const top = DECK_Y[deck] * H + DECK_HEIGHT, bottom = deck < 2 ? DECK_Y[deck + 1] * H : WATER * H + 4, r = random(70 + deck);
    const wall = g.createLinearGradient(0, top, 0, bottom); wall.addColorStop(0, "#0c0e16"); wall.addColorStop(1, deck < 2 ? "#232236" : "#0c0e16");
    rect(g, 0, top, C, bottom - top, wall);
    if (deck === 2) return;
    for (let x = C / 32; x < C; x += C / 16) { rect(g, x - 7, top, 14, bottom - top, "#191b28"); rect(g, x - 7, top, 3, bottom - top, "#262939"); fill(g, [[x - 24, top], [x + 24, top], [x + 7, top + 20], [x - 7, top + 20]], "#191b28"); }
    for (let i = 0; i < 3; i++) rect(g, 0, top + 12 + i * 11, C, 2.6, ["#2d3040", "#3a2e34", "#262a38"][i]);
    for (let i = 0; i < 150; i++) rect(g, r() * C, top + 24 + r() * (bottom - top - 40), 2.4, 3, css(WARM, .15 + r() * .5));
  }

  function deckFront(g, i, owned, colour, isSelected) {
    const p = ground(i), x = p.x - 9, w = p.w + 18, r = random(900 + i);
    const front = g.createLinearGradient(0, p.y, 0, p.y + DECK_HEIGHT); front.addColorStop(0, "#474b5c"); front.addColorStop(.16, "#2c2f3d"); front.addColorStop(1, "#171923");
    rect(g, x, p.y, w, DECK_HEIGHT, front);
    for (let u = x + 12; u < x + w; u += 24) { rect(g, u, p.y + 3, .8, DECK_HEIGHT - 3, "rgb(0 0 0 / .5)"); if (r() < .16) for (let v = 0; v < 4; v++) rect(g, u + 5, p.y + 8 + v * 4, 13, 1.6, "#0d0f16"); }
    rect(g, x, p.y, 1.4, DECK_HEIGHT, "#0a0b10");
    if (owned) glow(g, x + w / 2, p.y + 2, w * .55, 34, colour, .4);
    rect(g, x + 3, p.y - .6, w - 6, isSelected ? 3.6 : 2.4, isSelected ? "#fff" : css(colour, owned ? 1 : .35));
    for (let u = x + 6; u < x + w - 4; u += 7) rect(g, u, p.y - 5, .7, 5, css([160, 164, 178], .5));
    rect(g, x + 4, p.y - 5, w - 8, .8, css([160, 164, 178], .6));
  }

  /** A platform of a player in the bay. Its tower grows with each tech phase. */
  function rig(g, base) {
    const x = SLOTS[base.slot] * C, y = H * .935, c = look.colours[base.id], r = random(300 + base.slot);
    const o = { r, light: c, lit: .72, tint: .55, owned: true };
    glow(g, x, y + 4, 96, 34, c, .42);
    for (const u of [-46, -16, 14, 44]) rect(g, x + u, y, 4, 18, "#2b2e3b");
    for (const u of [-44, -14, 16]) { line(g, [[x + u, y + 2], [x + u + 30, y + 16]], "#23262f", 1.4); line(g, [[x + u + 30, y + 2], [x + u, y + 16]], "#23262f", 1.4); }
    const h = 16 + base.phase * 5.4;
    rect(g, x + 27, y - 40, 2.4, 40, "#6b7080"); line(g, [[x + 28, y - 40], [x + 58, y - 27]], "#8a90a2", 1.8); line(g, [[x + 49, y - 31], [x + 49, y - 14]], "#8a90a2", .7);
    tower(g, x - 48, y, 26, 18 + base.phase * 1.8, o, 3);
    tower(g, x - 18, y, 36, h, o, 0);
    container(g, x + 25, y - 10.4, o, 22); container(g, x + 28, y - 21, o, 20);
    rect(g, x - 54, y - 1, 108, 7, "#3b3f4e"); rect(g, x - 54, y - 1.6, 108, base.selected ? 3.6 : 2.2, css(base.selected ? [255, 255, 255] : c));
    rect(g, x - 1, y - h - 15, 1.2, 13, "#9aa2b4"); moving.beacons.push([x - .4, y - h - 16]);
    sign(g, x - 13, y - h + 5, 26, 7.4, o);
  }

  function paint() {
    moving = { beacons: [], smoke: [], fans: [], trains: [], lifts: [], hooks: [], screens: [] };
    const g = Draw.layer(canvas, k * ratio);
    backdrop(g);
    DECKS.forEach((deck, d) => {
      underside(g, d);
      if (d) { const haze = g.createLinearGradient(0, DECK_Y[d] * H - 130, 0, DECK_Y[d] * H); haze.addColorStop(0, "rgb(70 56 84 / 0)"); haze.addColorStop(1, "rgb(120 78 84 / .34)"); rect(g, 0, DECK_Y[d] * H - 130, C, 130, haze); }
      for (const i of deck) {
        const owner = look.owners[i], owned = owner >= 0, colour = owned ? look.colours[owner] : [170, 160, 140];
        const p = ground(i);
        if (owned) glow(g, p.x + p.w / 2, p.y - 20, p.w * .62, 100, colour, .3);
        DISTRICTS[i](g, p, { r: random(40 + i), light: owned ? colour : [176, 160, 130], lit: owned ? .66 : .3, tint: owned ? .42 : 0, owned });
        deckFront(g, i, owned, colour, look.selected === i);
      }
    });
    bloom(g);
    const y = WATER * H;
    const water = g.createLinearGradient(0, y, 0, H); water.addColorStop(0, "#171a2a"); water.addColorStop(1, "#080a12");
    rect(g, 0, y, W, H - y, water);
    city = g.canvas;
    const front = Draw.layer(canvas, k * ratio);
    look.bases.forEach(b => rig(front, b));
    bloom(front);
    platforms = front.canvas;
  }

  function bloom(g) {
    const b = Draw.layer(canvas, 1);
    b.filter = `contrast(2.2) brightness(.62) saturate(1.5) blur(${3.4 * k * ratio}px)`;
    b.drawImage(g.canvas, 0, 0);
    g.save(); g.setTransform(1, 0, 0, 1, 0, 0); g.globalCompositeOperation = "lighter"; g.globalAlpha = .5; g.drawImage(b.canvas, 0, 0); g.restore();
  }

  // --- What moves ---

  /** The lights of the lowest deck on the water. */
  function reflection(now) {
    const y = WATER * H, s = k * ratio, rows = Math.ceil((H - y) / 3);
    ctx.globalAlpha = .34;
    for (let i = 0; i < rows; i++) {
      const from = (y - 4 - i * 4.4) * s, shift = Math.sin(now / 700 + i * .8) * (1 + i * .16);
      if (from > 0) ctx.drawImage(city, 0, from, canvas.width, 4.4 * s, shift, y + i * 3, W, 3.2);
    }
    ctx.globalAlpha = 1;
    for (let i = 0; i < 46; i++) { const u = (i * 97.3 + now / 90) % (W + 40) - 20, v = y + 4 + (i * 53 % 100) / 100 * (H - y); rect(ctx, u, v, 8 + i % 5 * 5, .7, css([190, 196, 226], .13)); }
  }

  const LANES = [[.095, 26, 1], [.17, -34, .9], [.415, 40, 1.1], [.655, -46, 1.2], [.69, 30, 1.1]];
  function cars(now) {
    LANES.forEach(([lane, speed, size], n) => {
      for (let i = 0; i < 7; i++) {
        const span = W + 80, t = ((now / 1000 * speed + i * span / 7 + (i * 61 + n * 37) % 90) % span + span) % span - 40;
        const y = lane * H + Math.sin(i * 9 + n) * 7, d = Math.sign(speed), w = 9 * size;
        fill(ctx, [[t - w / 2, y], [t - w * .3, y - 2.6 * size], [t + w * .25, y - 2.6 * size], [t + w / 2, y], [t + w * .4, y + 1.6 * size], [t - w * .4, y + 1.6 * size]], ["#7f8798", "#5b6274", "#8a6f66"][i % 3]);
        rect(ctx, t - w * .2, y - 2 * size, w * .38, 1.6, css(COLD, .8));
        dot(ctx, t + d * w / 2, y, 1.1, "#fff3d6"); dot(ctx, t - d * w / 2, y, 1.1, "#ff5a48");
        const beam = ctx.createLinearGradient(t + d * w / 2, 0, t + d * 34, 0); beam.addColorStop(0, "rgb(255 240 206 / .3)"); beam.addColorStop(1, "rgb(255 240 206 / 0)");
        fill(ctx, [[t + d * w / 2, y - .4], [t + d * 34, y - 3], [t + d * 34, y + 5], [t + d * w / 2, y + .8]], beam);
      }
    });
  }

  function above(now) {
    for (const s of moving.smoke) for (let i = 0; i < 7; i++) {
      const t = (now / 6500 + s.phase + i / 7) % 1;
      dot(ctx, s.x + t * t * 30 + Math.sin(i * 2 + now / 1600) * 3 * t, s.y - t * 46, 3 + t * 13, css(s.fire && t < .22 ? [240, 130, 74] : [150, 142, 156], .2 * (1 - t)));
    }
    for (const [x, y, r] of moving.fans) for (let i = 0; i < 4; i++) { const a = now / 260 + i * Math.PI / 2; line(ctx, [[x, y], [x + r * Math.cos(a), y + r * Math.sin(a)]], "#737d92", 2); }
    for (const [x, y, w] of moving.trains) {
      const span = w + 190, head = now / 1000 * 74 % (span * 1.6) - 10;
      ctx.save(); ctx.beginPath(); ctx.rect(x, y - 20, w, 20); ctx.clip();
      for (let c = 0; c < 4; c++) { const u = x + head - c * 45 - 42; rect(ctx, u, y - 14, 43, 13, "#c9c4b6"); rect(ctx, u, y - 5, 43, 2, "#8b4a45"); for (let i = 0; i < 5; i++) rect(ctx, u + 3 + i * 8, y - 11.6, 6, 4.8, css(WARM)); }
      ctx.restore();
    }
    for (const [x, y] of moving.lifts) { const t = now / 6000 % 1; rect(ctx, x - 4, y - t * y * 1.05, 8, 11, "#dfe6f0"); rect(ctx, x - 2.4, y - t * y * 1.05 + 2.4, 4.8, 3, css(WARM)); }
    for (const [x, y, phase] of moving.hooks) { const u = x + (Math.sin(now / 4000 + phase * 6) + 1) * 30, l = 26 + Math.sin(now / 2600 + phase * 9) * 16; rect(ctx, u, y, 6, 3, "#9aa2b4"); rect(ctx, u + 2.6, y, .8, l, "#9aa2b4"); rect(ctx, u - 7, y + l, 20, 8, BOXES[Math.floor(phase * 6)]); }
    for (const [x, y, w, h] of moving.screens) { const t = (now / 2400) % 1; rect(ctx, x, y + t * h, w, 1.4, "rgb(255 255 255 / .35)"); }
    moving.beacons.forEach(([x, y], i) => { if ((now / 1500 + i * .37) % 1 < .5) { dot(ctx, x, y, 3.4, "rgb(255 84 66 / .25)"); dot(ctx, x, y, 1.3, "#ff6450"); } });
  }

  function rain(now) {
    ctx.beginPath();
    for (let i = 0; i < 130; i++) { const x = (i * 137.5 + now * .05) % (W + 40) - 20, y = (i * 71.3 + now * (.42 + i % 5 * .05)) % H; ctx.moveTo(x, y); ctx.lineTo(x + 1.4, y + 11); }
    ctx.strokeStyle = "rgb(190 204 232 / .15)"; ctx.lineWidth = .8; ctx.stroke();
  }

  function reticle(x, y, w, h, colour, alpha) {
    const l = 13;
    for (const [a, b] of [[-1, -1], [1, -1], [1, 1], [-1, 1]]) line(ctx, [[x + a * (w / 2 - l), y + b * h / 2], [x + a * w / 2, y + b * h / 2], [x + a * w / 2, y + b * (h / 2 - l)]], css(colour, alpha), 2.4);
  }

  function flight(army, now) {
    const place = id => { const b = look.bases.find(b => b.id === id); return b && [SLOTS[b.slot] * C, H * .935 - 40]; };
    const spot = i => { const p = ground(i); return [p.x + p.w / 2, p.y - 52]; };
    const to = army.boss ? [C * .74, 74] : army.district >= 0 ? spot(army.district) : place(army.player);
    const from = army.from < 0 ? [W * .97, -20] : place(army.from);
    if (!to || !from) return;
    const colour = army.from < 0 ? [255, 255, 255] : look.colours[army.from];
    const top = [(from[0] + to[0]) / 2, Math.min(from[1], to[1]) - 70 - Math.abs(from[0] - to[0]) * .12];
    const point = t => [0, 1].map(i => (1 - t) ** 2 * from[i] + 2 * t * (1 - t) * top[i] + t * t * to[i]);
    ctx.setLineDash([7, 7]); ctx.lineDashOffset = (army.returning ? 1 : -1) * now / 40;
    line(ctx, Array.from({ length: 41 }, (_, i) => point(i / 40)), css(colour, army.returning ? .45 : .95), 1.8);
    ctx.setLineDash([]);
    army.shown += (army.progress - army.shown) * .06;
    const t = army.returning ? 1 - army.shown : army.shown, back = army.returning ? .028 : -.028;
    for (let i = 5; i >= 0; i--) {
      const [x, y] = point(Math.max(0, Math.min(1, t + back * i))), v = y + (i % 2 ? 7 : -2) * (i > 0);
      dot(ctx, x, v, 9, css(colour, .16));
      fill(ctx, [[x - 6, v - 1], [x, v - 3.4], [x + 6, v - 1], [x, v + 3]], css(i ? mix(colour, [255, 255, 255], .25) : [255, 255, 255]));
      rect(ctx, x - 7.5, v - 2.4, 4, 1, "#e8ecf4"); rect(ctx, x + 3.5, v - 2.4, 4, 1, "#e8ecf4");
    }
    if (!army.returning) {
      const beat = .6 + .4 * Math.sin(now / 240);
      if (army.district >= 0) { const p = ground(army.district); reticle(p.x + p.w / 2, p.y - 58, p.w - 6, 116, colour, beat); } else reticle(to[0], to[1] + 6, 122, 92, colour, beat);
    }
  }

  function frame(now) {
    const time = still ? 0 : now;
    ctx.setTransform(1, 0, 0, 1, 0, 0); ctx.drawImage(city, 0, 0);
    ctx.setTransform(k * ratio, 0, 0, k * ratio, 0, 0);
    reflection(time); above(time); cars(time);
    ctx.setTransform(1, 0, 0, 1, 0, 0); ctx.drawImage(platforms, 0, 0);
    ctx.setTransform(k * ratio, 0, 0, k * ratio, 0, 0);
    if (!still) rain(time);
    pulses = pulses.filter(p => now - p.start < 1400);
    for (const q of pulses) { const p = ground(q.district), t = Math.max(0, (now - q.start) / 1400); rect(ctx, p.x - 9, p.y - 170 * t, p.w + 18, 170 * t, css(q.colour, .5 * (1 - t))); }
    for (const army of armies) flight(army, time);
    loop = requestAnimationFrame(frame);
  }

  // --- For the page ---

  function resize() {
    const w = canvas.clientWidth, h = canvas.clientHeight;
    if (!w || !h) return;
    ratio = Math.min(2, devicePixelRatio || 1);
    canvas.width = w * ratio; canvas.height = h * ratio;
    k = Math.min(h / 800, w / 1000); W = w / k; H = h / k;
    C = W - Number(canvas.dataset.side ?? 0) / k; // The panels stand on the right, next to the city.
    if (look.owners.length) paint();
  }

  return {
    start(element) { canvas = element; ctx = canvas.getContext("2d"); resize(); },
    /** The other map uses the same canvas after this. */
    stop() { cancelAnimationFrame(loop); look = EMPTY; armies = []; pulses = []; },
    resize,
    show(next) {
      const first = !look.owners.length;
      if (!first) next.owners.forEach((owner, i) => { if (owner !== look.owners[i]) pulses.push({ district: i, colour: owner < 0 ? OFF : next.colours[owner], start: performance.now() }); });
      const changed = JSON.stringify(next) !== JSON.stringify(look);
      look = next;
      if (changed) paint();
      if (first) loop = requestAnimationFrame(frame);
    },
    fly(next) { armies = next.map(a => ({ ...a, shown: armies.find(b => b.key === a.key)?.shown ?? a.progress })); },
    labelOf: i => { const p = ground(i); return [(p.x + p.w / 2) * k, (p.y + 5) * k]; },
    placeOfBoss: () => [C * .74 * k, 74 * k],
    labelOfBase: slot => [SLOTS[slot] * C * k, (H * .935 + 17) * k],
    hitBase: (x, y) => SLOTS.findIndex(slot => Math.abs(x / k - slot * C) < 58 && Math.abs(y / k - H * .935 + 22) < 40),
    hit(x, y) { return look.owners.findIndex((_, i) => { const p = ground(i); return x / k > p.x - 9 && x / k < p.x + p.w + 9 && y / k < p.y + DECK_HEIGHT && y / k > p.y - 150; }); },
  };
})();
