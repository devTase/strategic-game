"use strict";
/* The camera of the 2D picture of a great battle. The one of the 3D picture (`war3camera.js`) has the same functions. */
const WarLens = {};
{
  const MOST_ZOOM = 9, view = { a: 0, b: 0, scale: 1, width: 1, height: 1, ratio: 1 };

  function begin() { view.scale = least(); view.a = isUpright() ? ownSide() : WarLand.canvas.width / WarLand.SHARP / 2; view.b = WarLand.toPicture(0, Realm.rules.war.field[1] / 2)[1] + 30 / view.scale; hold(); }
  /** A phone that stands up shows a part of the field: the camera starts at the own battalions. */
  function ownSide() { const all = [...WarPlay.corps.values()].filter(c => c.side === 0).map(c => WarLand.toPicture(...c.at)[0]); return all.reduce((sum, x) => sum + x, 0) / Math.max(1, all.length); }
  function resize(width, height, ratio) { Object.assign(view, { width, height, ratio }); }
  /** The complete field is on the screen, between the bars. */
  const least = () => { const { canvas: land, SHARP } = WarLand; return Math.max(view.width / land.width * SHARP, view.height / land.height * SHARP, Math.min(view.width / 1540, (view.height - 190 * view.ratio) / 760)); };
  function hold() {
    const { canvas: land, SHARP } = WarLand, wide = land.width / SHARP, high = land.height / SHARP, a = Math.min(wide / 2, view.width / view.scale / 2), b = Math.min(high / 2, view.height / view.scale / 2);
    view.a = Math.max(a, Math.min(wide - a, view.a)); view.b = Math.max(b, Math.min(high - b, view.b));
  }
  function advance() { if (view.scale < least()) view.scale = least(); hold(); }
  function zoom(by, x, y) {
    const old = view.scale, dx = x - view.width / 2, dy = y - view.height / 2;
    view.scale = Math.max(least(), Math.min(MOST_ZOOM * view.ratio, old * by)); view.a += dx / old - dx / view.scale; view.b += dy / old - dy / view.scale; hold();
  }
  function pan(x, y) { view.a += x / view.scale; view.b += y / view.scale; hold(); }
  function look([x, y]) { [view.a, view.b] = WarLand.toPicture(x, y); view.scale = Math.max(view.scale, 3 * view.ratio); hold(); }

  Object.defineProperties(WarLens, Object.getOwnPropertyDescriptors({ view, begin, resize, advance, zoom, pan, look, spin() {}, toScreen(x, y) { const [a, b] = WarLand.toPicture(x, y); return [(a - view.a) * view.scale + view.width / 2, (b - view.b) * view.scale + view.height / 2]; },
    toField(sx, sy) { return WarLand.toField((sx - view.width / 2) / view.scale + view.a, (sy - view.height / 2) / view.scale + view.b); }, scaleAt: () => view.scale, get isNear() { return view.scale > 3.4 * view.ratio; },
    hear(x, y) { const [sx, sy] = this.toScreen(x, y), far = Math.hypot(sx - view.width / 2, sy - view.height / 2) / Math.hypot(view.width, view.height); return [Math.max(0, 1 - far * 1.3) * Math.min(1, .4 + view.scale * .16), (sx - view.width / 2) / view.width * 2]; } }));
}
