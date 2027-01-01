"use strict";
/* The camera of the town in 3D. It looks at the same place as the 2D map, and it can also turn and tilt. */
{
  const { UNIT, SPAN } = Town3, NEAREST = 20, FARTHEST = 330;
  /** At this turn the top of the screen is the same side of the map as in 2D. */
  const NORTH = -Math.PI * 3 / 4;
  /** The place in the middle stands this much above the middle of the screen, because the bar is below. */
  const BAR = 74;
  /** Distance of the camera for one pixel of the height at the zoom 1. */
  const REACH = .175;
  /** The mouse does not find land that is farther away than this, in tiles. */
  const HORIZON = SPAN * .45;

  class Lens extends War3.Lens {
    get nearest() { return NEAREST; }
    get farthest() { return FARTHEST; }
    constructor(land) { super(land, 0); this.goal.turn = this.now.turn = NORTH; this.goal.lift = this.now.lift = 2; }

    resize(width, height, ratio) {
      if (this.width !== width || this.height !== height) this.camera.setViewOffset(width, height, 0, Math.min(BAR, height * .1), width, height);
      super.resize(width, height, ratio);
    }

    /** Takes the place and the distance of the 2D camera. */
    follow(camera) {
      const [tx, ty] = toTile(camera.x, camera.y - BAR / camera.zoom), [x, y] = this.land.toUnits(tx, ty);
      Object.assign(this.goal, { x, y, far: this.height * REACH / camera.zoom }); this.hold(); Object.assign(this.now, this.goal); this.place(this.now);
    }
    /** Gives the place and the distance to the 2D camera, so the small map and the sounds are right. */
    lead(camera) {
      const zoom = Math.max(.55, Math.min(2.6, this.height * REACH / this.now.far)), [px, py] = toPlane(...this.tile());
      Object.assign(camera, { x: px, y: py + BAR / zoom, zoom });
    }
    /** The tile in the middle. */
    tile(state = this.now) { return this.land.toTiles(state.x, state.y); }

    /** The same place on a piece of land that starts somewhere else. */
    settle(land) {
      const { corner } = this.land, dx = (corner[0] - land.corner[0]) * UNIT, dy = (corner[1] - land.corner[1]) * UNIT;
      for (const state of [this.goal, this.now]) { state.x += dx; state.y += dy; }
      this.land = land; this.place(this.now);
    }

    /** The camera stays on the map, also when the piece of land is larger. */
    hold() {
      super.hold(); const n = Realm.rules.size, [x0, y0] = this.land.toUnits(0, 0), [x1, y1] = this.land.toUnits(n, n), { goal } = this;
      goal.x = Math.max(x0, Math.min(x1, goal.x)); goal.y = Math.max(y0, Math.min(y1, goal.y)); goal.lift = Math.max(-24, Math.min(44, goal.lift));
    }

    /** The tile below a pixel. A pixel in the sky gives the land before the horizon. */
    toMap(sx, sy) {
      let [x, y] = this.hit(sx, sy); const { now } = this, far = HORIZON * UNIT, gap = Math.hypot(x - now.x, y - now.y);
      if (!(gap < far)) { const part = Number.isFinite(gap) ? far / gap : 0; x = now.x + (x - now.x) * part; y = now.y + (y - now.y) * part; }
      return this.land.toTiles(x, y);
    }
    spot(tx, ty, up = 0) { return this.toScreen(...this.land.toUnits(tx, ty), up); }
    lookAt(tx, ty) {
      [this.goal.x, this.goal.y] = this.land.toUnits(tx, ty); const { goal, now } = this;
      if (Math.hypot(goal.x - now.x, goal.y - now.y) > 40 * UNIT) { now.x = goal.x; now.y = goal.y; }
      this.place(now);
    }
    slide(dx, dy) { this.goal.x += dx * UNIT; this.goal.y += dy * UNIT; this.hold(); }
  }
  Town3.Lens = Lens;
}
