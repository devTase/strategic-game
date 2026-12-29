"use strict";
/* Small tools that the maps share. A colour is a list of red, green and blue. */
const Draw = {
  mix: (a, b, t) => a.map((v, i) => Math.round(v + (b[i] - v) * t)),
  css: (c, a = 1) => `rgb(${c[0]} ${c[1]} ${c[2]} / ${a})`,
  /** The same seed gives the same numbers, so a building never changes its shape. */
  random(seed) {
    let s = seed * 2654435761 >>> 0;
    return () => { s = s + 0x6D2B79F5 >>> 0; let t = Math.imul(s ^ s >>> 15, 1 | s); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; };
  },
  path(g, points, closed) {
    g.beginPath();
    points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y));
    if (closed) g.closePath();
  },
  fill(g, points, style) { Draw.path(g, points, true); g.fillStyle = style; g.fill(); },
  line(g, points, style, width, closed) { Draw.path(g, points, closed); g.strokeStyle = style; g.lineWidth = width; g.stroke(); },
  dot(g, x, y, radius, style) { g.fillStyle = style; g.beginPath(); g.arc(x, y, radius, 0, 7); g.fill(); },
  glow(g, x, y, rx, ry, colour, strength) {
    g.save();
    g.globalCompositeOperation = "lighter";
    g.translate(x, y); g.scale(1, ry / rx);
    const light = g.createRadialGradient(0, 0, 0, 0, 0, rx);
    light.addColorStop(0, Draw.css(colour, strength)); light.addColorStop(1, Draw.css(colour, 0));
    g.fillStyle = light; g.fillRect(-rx, -rx, 2 * rx, 2 * rx);
    g.restore();
  },
  layer(canvas, scale) {
    const picture = document.createElement("canvas");
    picture.width = canvas.width; picture.height = canvas.height;
    const g = picture.getContext("2d");
    g.scale(scale, scale);
    return g;
  },
};
