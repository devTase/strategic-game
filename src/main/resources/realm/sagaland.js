"use strict";
/* The land of a saga: hills, trees and signs of its story, with the road from the bottom left to the top right. */
const SagaLand = {};
{
  /** The size of the land, the steps in a row, the height of each row, and the first step and the distance in it. A phone that stands up has short rows, and more of them. */
  const LYING = { WIDE: 936, TALL: 348, ROW: 10, ROWS: [294, 182, 74], LEFT: 58, GAP: 91 }, STANDING = { WIDE: 374, TALL: 640, ROW: 5, ROWS: [584, 486, 388, 290, 192, 94], LEFT: 50, GAP: 68.5 };
  const format = () => isUpright() ? STANDING : LYING;
  const LOOKS = {
    EMBER: { sky: ["#54251b", "#8a3f24"], hills: ["#5c3324", "#4c3a26", "#3f4527"], grass: "#4d5a2e", tree: ["#2f3a22", "#435229"] },
    STORM: { sky: ["#232c3d", "#46566c"], hills: ["#3a4757", "#34484a", "#33503d"], grass: "#3c5c40", tree: ["#21382f", "#315345"] },
    CROWN: { sky: ["#6a86a6", "#d9b98a"], hills: ["#7a8a72", "#5f7f4a", "#567a3c"], grass: "#5f8540", tree: ["#2f5530", "#47753d"] }
  };
  let g, shown = "";

  /** The place of a step in pixels. The road goes from side to side and climbs. */
  function spot(step) {
    const { ROW, ROWS, LEFT, GAP } = format(), i = Math.max(0, step - 1), row = Math.min(ROWS.length - 1, Math.floor(i / ROW)), c = i - row * ROW, k = row % 2 ? ROW - 1 - c : c;
    return [LEFT + k * GAP, ROWS[row] + Math.sin(c * 1.25 + row * 2) * 13];
  }
  const share = ([x, y]) => [x / format().WIDE, y / format().TALL], place = step => share(spot(step));
  /** The place between two steps. Before the first one the road comes from the left edge. */
  const at = t => share(t < 1 ? [12 + t * 14, format().ROWS[0] + 22 - t * 6] : along(t));

  /** A point of the smooth line through all steps. */
  function along(t) {
    const { ROW, ROWS } = format(), i = Math.floor(t), k = t - i, points = [-1, 0, 1, 2].map(d => spot(Math.max(1, Math.min(ROW * ROWS.length, i + d))));
    return [0, 1].map(n => { const [a, b, c, d] = points.map(p => p[n]); return .5 * (2 * b + (c - a) * k + (2 * a - 5 * b + 4 * c - d) * k * k + (3 * b - a - 3 * c + d) * k * k * k); });
  }

  function road(to, colour, width) {
    g.beginPath(); g.moveTo(-20, format().ROWS[0] + 36); g.lineTo(...spot(1));
    for (let t = 1; t < to; t += .05) g.lineTo(...along(t));
    g.lineTo(...along(to)); g.strokeStyle = colour; g.lineWidth = width; g.lineCap = g.lineJoin = "round"; g.stroke();
  }

  function hills(look, id) {
    const { WIDE, TALL } = format(), sky = g.createLinearGradient(0, 0, 0, TALL * .5); sky.addColorStop(0, look.sky[0]); sky.addColorStop(1, look.sky[1]); g.fillStyle = sky; g.fillRect(0, 0, WIDE, TALL);
    look.hills.concat(look.grass).forEach((colour, i) => {
      const y = 46 + i * 74; g.beginPath(); g.moveTo(0, TALL);
      for (let x = 0; x <= WIDE; x += 12) g.lineTo(x, y + Math.sin(x / (120 + i * 30) + i * 2.1) * 16 + Math.sin(x / 47 + i) * 5);
      g.lineTo(WIDE, TALL); g.closePath(); const fill = g.createLinearGradient(0, y - 20, 0, y + 90); fill.addColorStop(0, colour); fill.addColorStop(1, look.hills[Math.min(2, i)]); g.fillStyle = fill; g.fill();
      if (!i) { g.save(); g.translate(WIDE - LYING.WIDE, 0); FAR[id]?.(); g.restore(); }
    });
  }

  const shape = (points, colour) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); g.fillStyle = colour; g.fill(); };
  const dot = (x, y, rx, ry, colour) => { g.beginPath(); g.ellipse(x, y, rx, ry, 0, 0, 7); g.fillStyle = colour; g.fill(); };

  function tree(x, y, size, [dark, light], isPine) {
    dot(x, y, size * .5, size * .16, "rgb(0 0 0 / .25)");
    if (!isPine) { shape([[x - 1.6, y], [x + 1.6, y], [x + 1.2, y - size * .5], [x - 1.2, y - size * .5]], "#4a3018"); dot(x, y - size * .72, size * .42, size * .4, dark); dot(x - size * .1, y - size * .82, size * .28, size * .24, light); return; }
    for (let i = 0; i < 3; i++) { const w = size * (.42 - i * .1), at = y - size * .28 * i; shape([[x - w, at], [x + w, at], [x, at - size * .52]], dark); shape([[x - w, at], [x, at], [x, at - size * .52]], light); }
  }

  /** Trees stand where the road and the prizes are not. */
  function woods(look, id) {
    const { WIDE, TALL } = format(), chance = randomOf(id.length * 97 + id.charCodeAt(0)), taken = Array.from({ length: 291 }, (_, i) => along(1 + i / 10)), all = [];
    for (let i = 0; i < 420; i++) {
      const x = chance() * WIDE, y = 74 + chance() * (TALL - 78);
      if (taken.some(([a, b]) => Math.hypot(a - x, (b - y + 10) * 1.1) < 43) || all.some(([a, b]) => Math.hypot(a - x, b - y) < 13)) continue;
      all.push([x, y, 17 + chance() * 11, chance() < (id === "CROWN" ? .3 : .8)]);
    }
    for (const [x, y, size, isPine] of all.sort((a, b) => a[1] - b[1])) tree(x, y, size, look.tree, isPine);
  }

  /** What stands behind the hills. */
  const FAR = {
    /** A mountain with fire in it. */
    EMBER() {
      shape([[650, 160], [716, 74], [786, 8], [812, 18], [838, 7], [900, 62], [960, 100], [960, 160]], "#3a201a"); shape([[786, 8], [812, 18], [838, 7], [826, 30], [800, 28]], "#ff9a3c");
      for (const [x, k] of [[806, -14], [824, 12]]) { g.beginPath(); g.moveTo(x, 22); g.quadraticCurveTo(x + k, 50, x + k * 2.4, 92); g.strokeStyle = "#ff7a2a"; g.lineWidth = 3.4; g.stroke(); }
      const glow = g.createRadialGradient(812, 14, 4, 812, 14, 150); glow.addColorStop(0, "rgb(255 150 60 / .55)"); glow.addColorStop(1, "rgb(255 120 40 / 0)"); g.fillStyle = glow; g.fillRect(620, 0, 316, 170);
    },
    /** The castle that the queen wants. */
    CROWN() {
      for (const [x, y, w, t] of [[726, 66, 26, 38], [752, 60, 40, 28], [790, 62, 24, 50]]) { shape([[x, y + 96], [x, y - t], [x + w, y - t], [x + w, y + 96]], "#d6cdb8"); shape([[x + w * .6, y + 96], [x + w * .6, y - t], [x + w, y - t], [x + w, y + 96]], "#b3a890"); for (let i = 0; i < 3; i++) shape([[x + i * w * .38, y - t], [x + i * w * .38, y - t - 5], [x + i * w * .38 + w * .22, y - t - 5], [x + i * w * .38 + w * .22, y - t]], "#d6cdb8"); }
      for (const [x, y] of [[739, 23], [802, 7]]) { shape([[x - 1, y], [x + 1, y], [x + 1, y - 7], [x - 1, y - 7]], "#6b4a28"); shape([[x + 1, y - 7], [x + 15, y - 3], [x + 1, y + 1]], "#e2ab35"); }
    }
  };

  /** What is in front of the hills: the weather and the flowers. */
  const NEAR = {
    EMBER() {
      const { WIDE, TALL } = format(), chance = randomOf(5); for (let i = 0; i < 60; i++) dot(chance() * WIDE, chance() * TALL, 1.3, 1.3, `rgb(255 ${150 + chance() * 70 | 0} 80 / ${.25 + chance() * .5})`);
    },
    STORM() {
      const { WIDE, TALL } = format(), chance = randomOf(9);
      for (let i = 0; i < 46; i++) dot(chance() * WIDE, 4 + chance() * 26, 40 + chance() * 46, 10 + chance() * 12, `rgb(${70 + i} ${84 + i} ${104 + i} / .5)`);
      for (const x of [214, 566, 742].map(x => x * WIDE / LYING.WIDE)) { g.beginPath(); g.moveTo(x, 20); g.lineTo(x - 13, 47); g.lineTo(x - 2, 45); g.lineTo(x - 20, 82); g.strokeStyle = "#ffe98a"; g.lineWidth = 3; g.shadowColor = "#ffe04a"; g.shadowBlur = 18; g.stroke(); g.shadowBlur = 0; }
      g.strokeStyle = "rgb(190 214 236 / .2)"; g.lineWidth = 1; for (let i = 0; i < 170; i++) { const x = chance() * WIDE, y = chance() * TALL; g.beginPath(); g.moveTo(x, y); g.lineTo(x - 5, y + 15); g.stroke(); }
    },
    CROWN() {
      const { WIDE, TALL } = format(), chance = randomOf(3); for (let i = 0; i < 90; i++) dot(chance() * WIDE, 120 + chance() * (TALL - 122), 1.7, 1.4, ["#f6e08a", "#f2b8c0", "#fff4e0"][i % 3]);
    }
  };

  /** {@code done} is the number of the last open step, and the part of the way to the next one. */
  function paint(canvas, id, done) {
    const { WIDE, TALL, ROW, ROWS } = format(), key = `${id} ${done.toFixed(2)}`;
    if (canvas.width === WIDE * 2 && shown === key) return;
    shown = key; canvas.width = WIDE * 2; canvas.height = TALL * 2; g = canvas.getContext("2d"); g.scale(2, 2);
    const look = LOOKS[id], end = ROW * ROWS.length;
    hills(look, id); NEAR[id](); woods(look, id);
    road(end, "rgb(20 12 6 / .55)", 21); road(end, "#8d734d", 15); road(end, "#a98c60", 9);
    if (done >= 1) { road(Math.min(end, done), "#ffd873", 11); road(Math.min(end, done), "#fff0b8", 4); }
  }

  Object.assign(SagaLand, { paint, place, at });
}
