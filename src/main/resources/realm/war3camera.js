"use strict";
/* The camera of a battle in 3D. It has the same work as the one of the 2D picture, and it can also turn and look up and down. */
{
  const ANGLE = 36, NEAREST = 24, FARTHEST = 1500, LOW = 9, HIGH = 46, EASE = 13, RAD = Math.PI / 180, START = 500;

  class Lens {
    /** How near and how far the camera can be. */
    get nearest() { return NEAREST; }
    get farthest() { return FARTHEST; }
    /** The camera begins behind the army of the player. */
    constructor(land, x) {
      Object.assign(this, { land, camera: new THREE.PerspectiveCamera(ANGLE, 1, 2, 9500), frustum: new THREE.Frustum(), width: 1, height: 1, focus: 1, ratio: 1, matrix: new THREE.Matrix4(), ray: new THREE.Vector3(), point: new THREE.Vector4(), eye: new THREE.Vector3() });
      this.goal = { x, y: land.H / 2, far: START, turn: 0, lift: -15 }; this.now = { ...this.goal };
    }
    resize(width, height, ratio) { if (this.width !== width || this.height !== height) { this.width = width; this.height = height; this.camera.aspect = width / height; this.camera.updateProjectionMatrix(); } this.ratio = ratio; this.focus = height / 2 / Math.tan(ANGLE * RAD / 2); this.place(this.now); }
    tilt({ far, lift }) { const part = Math.log(far / this.nearest) / Math.log(this.farthest / this.nearest); return Math.max(3, Math.min(82, LOW + (HIGH - LOW) * part + lift)) * RAD; }

    /** Puts the camera where this state needs it, but never below the ground. */
    place(state) {
      const { camera, land } = this, tilt = this.tilt(state), high = land.height(state.x, state.y) + 2.5, wide = Math.cos(tilt) * state.far, x = state.x - Math.cos(state.turn) * wide, y = state.y - Math.sin(state.turn) * wide;
      camera.position.set(x, Math.max(high + Math.sin(tilt) * state.far, land.height(x, y) + 4), y); camera.lookAt(state.x, high, state.y); camera.updateMatrixWorld();
      this.matrix.multiplyMatrices(camera.projectionMatrix, camera.matrixWorldInverse); this.frustum.setFromProjectionMatrix(this.matrix);
    }
    advance(seconds) { const part = 1 - Math.exp(-seconds * EASE); for (const key of Object.keys(this.goal)) { const gap = this.goal[key] - this.now[key]; this.now[key] = Math.abs(gap) < 1e-4 ? this.goal[key] : this.now[key] + gap * part; } this.place(this.now); }
    /** The place in the middle of the picture, on the ground. */
    target() { const { x, y } = this.now; return new THREE.Vector3(x, this.land.height(x, y), y); }
    /** A place between the middle and the camera. The grass stands around it. */
    before(target) { return target.clone().lerp(this.camera.position, Math.min(.85, 45 / this.now.far)); }
    hold() { const { goal, land } = this; goal.x = Math.max(0, Math.min(land.W, goal.x)); goal.y = Math.max(0, Math.min(land.H, goal.y)); goal.far = Math.max(this.nearest, Math.min(this.farthest, goal.far)); goal.lift = Math.max(-45, Math.min(60, goal.lift)); }

    // --- Between the field and the screen, in pixels

    toScreen(x, y, up = 0) {
      const p = this.point.set(x, this.land.height(x, y) + up, y, 1).applyMatrix4(this.matrix);
      return p.w < 1 ? [-1e6, -1e6] : [(p.x / p.w + 1) / 2 * this.width, (1 - p.y / p.w) / 2 * this.height];
    }
    /** Pixels for one unit at this place. */
    scaleAt(x, y) { this.eye.set(x, this.land.height(x, y), y); return this.focus / Math.max(4, this.eye.distanceTo(this.camera.position)); }
    /** The place of the ground below a pixel, also outside the field. */
    hit(sx, sy) {
      const { camera, land, ray } = this, { x: ex, y: ey, z: ez } = camera.position; ray.set(sx / this.width * 2 - 1, 1 - sy / this.height * 2, .5).unproject(camera).sub(camera.position).normalize();
      const under = t => ey + ray.y * t < land.height(ex + ray.x * t, ez + ray.z * t); let before = 0, t = 2;
      while (t < 5000 && !under(t)) { before = t; t += Math.max(1.5, t * .012); }
      for (let i = 0; i < 14; i++) { const middle = (before + t) / 2; if (under(middle)) t = middle; else before = middle; } return [ex + ray.x * t, ez + ray.z * t];
    }
    toField(sx, sy) { const [x, y] = this.hit(sx, sy); return [Math.max(0, Math.min(this.land.W, x)), Math.max(0, Math.min(this.land.H, y))]; }

    // --- What the player does with the camera

    /** The place below the mouse stays below the mouse. */
    zoom(by, sx, sy) { const { goal } = this; this.hold(); this.place(goal); const [x0, y0] = this.hit(sx, sy); goal.far = Math.max(this.nearest, Math.min(this.farthest, goal.far / by)); this.place(goal); const [x1, y1] = this.hit(sx, sy), gap = Math.hypot(x0 - x1, y0 - y1), part = Math.min(1, goal.far * .6 / (gap || 1)); goal.x += (x0 - x1) * part; goal.y += (y0 - y1) * part; this.hold(); this.place(this.now); }
    pan(dx, dy) { const { goal } = this, unit = goal.far / this.focus, c = Math.cos(goal.turn), s = Math.sin(goal.turn), ahead = -dy * unit / Math.max(.3, Math.sin(this.tilt(goal))), beside = dx * unit; goal.x += c * ahead - s * beside; goal.y += s * ahead + c * beside; this.hold(); }
    spin(turn, lift) { this.goal.turn += turn; this.goal.lift += lift; this.hold(); }
    look([x, y]) { Object.assign(this.goal, { x, y, far: Math.min(this.goal.far, 130) }); this.hold(); }
    /** How near the camera is to a place, and on which side it is, for the sounds. */
    hear(x, y) { const { now } = this, dx = x - now.x, dy = y - now.y, room = 120 + now.far * .9; return [Math.max(0, 1 - Math.hypot(dx, dy) / room) * Math.min(1, .35 + 90 / now.far), (-Math.sin(now.turn) * dx + Math.cos(now.turn) * dy) / room]; }
    get isNear() { return this.now.far < 190; }
  }
  War3.Lens = Lens;
}
