"use strict";
/* One picture of the town in 3D: the land around the camera, all that stands on it, the people, the smoke and the marks. It has the same functions for the page as the 2D map. */
{
  const { UNIT, SPAN } = Town3, { METRE } = War3;
  /** The sun stands behind the left shoulder of the camera. */
  const SUN = [-.3, .72, .7], LIGHT = 1.12, HAZE = .0017, MOST_RATIO = 2, LEAST_RATIO = .7, SLOW = 23, FRAMES = 45;
  /** The camera can go so many tiles from the middle before there is new land. */
  const WALK = 36, STEP = 8;

  let engine = null;
  function engineOf(canvas) {
    if (engine) return engine;
    engine = new THREE.WebGLRenderer({ canvas, antialias: true, powerPreference: "high-performance" });
    Object.assign(engine, { toneMapping: THREE.ACESFilmicToneMapping, toneMappingExposure: LIGHT }); Object.assign(engine.shadowMap, { enabled: true, type: THREE.PCFShadowMap });
    canvas.addEventListener("webglcontextlost", e => { e.preventDefault(); engine = null; Town3.fail(new Error("The graphics card stopped the picture")); }); return engine;
  }

  class Stage {
    constructor(canvas, marks) {
      Object.assign(this, { canvas, front: marks, ratio: Math.min(MOST_RATIO, devicePixelRatio || 1), slow: 0, frames: 0 }); this.renderer = engineOf(canvas); this.marks = new Town3.Marks(marks, this);
      const { camera } = MapView, middle = toTile(camera.x, camera.y); this.build(Stage.cornerOf(middle)); this.lens = new Town3.Lens(this.land); this.resize(); this.lens.follow(camera);
    }
    static cornerOf([x, y]) { return [x, y].map(v => Math.round((v - SPAN / 2) / STEP) * STEP); }

    // --- The parts of the picture

    /** Everything for one season. */
    build(corner) {
      const season = Realm.state.season.id, scene = this.scene = new THREE.Scene(); this.season = season;
      this.sky = new War3.Sky(scene, this.renderer, season, SUN); scene.fog.density = HAZE; this.land = new Town3.Land(scene, corner, season); this.woods = new Town3.Woods(scene, this.land); this.things = new Town3.Things(scene, this.land);
      this.folk = new Town3.Folk(scene, this.land); this.watch = this.folk.watch = new Town3.Watch(this.folk, this.things); this.fleet = new Town3.Fleet(this.things); this.air = new Town3.Air(scene); this.veil = new Town3.Veil(); this.folk.onNew = () => { this.isNew = true; }; this.folk.onDust = (x, y, size) => this.kick(x, y, size); this.isNew = true;
    }
    /** New land when the camera leaves the middle. The old land goes away last, so the graphics card keeps its programs. */
    move(corner) {
      const old = [this.land, this.woods], { scene } = this; this.land = new Town3.Land(scene, corner, this.season); this.woods = new Town3.Woods(scene, this.land); this.lens.settle(this.land); this.things.settle(this.land); this.folk.land = this.land; this.veil.isNew = true; this.isNew = true;
      this.after = old;
    }
    /** The map has more land on its low side. Everything gets new numbers and stays where it is. */
    stretch(dx, dy) { this.land.corner[0] += dx; this.land.corner[1] += dy; this.things.forget(); this.watch.forget(); this.marks.stretch(dx, dy); }
    turn() { const { now, goal } = this.lens, { corner } = this.land; this.clear(); this.build(corner); this.lens.land = this.land; Object.assign(this.lens, { now, goal }); }
    clear() { for (const one of [this.air, this.folk, this.things, this.woods, this.land, this.sky, this.veil]) one.end(); this.renderer.renderLists.dispose(); }

    // --- One picture

    resize() {
      const { clientWidth: w, clientHeight: h } = this.front, ratio = Math.min(this.ratio, devicePixelRatio || 1), wide = Math.round(w * ratio), high = Math.round(h * ratio); this.size = [w, h, this.front.width / w];
      if (this.canvas.width !== wide || this.canvas.height !== high) this.renderer.setSize(wide, high, false); this.lens.resize(w, h, ratio);
    }
    draw(now, seconds) {
      if (!this.front.clientWidth) return; if (Ground.turn(Realm.state.season.id, Realm.state.season.isFrozen)) SmallMap.renew(); if (this.season !== Realm.state.season.id) this.turn(); this.resize();
      const { lens, land } = this, [x, y] = lens.tile(lens.goal); if (Math.max(Math.abs(x - land.corner[0] - SPAN / 2), Math.abs(y - land.corner[1] - SPAN / 2)) > WALK) this.move(Stage.cornerOf([x, y]));
      lens.advance(seconds); lens.lead(MapView.camera); this.live(now, seconds); if (this.isNew) { this.veil.cover(this.scene); this.isNew = false; }
      this.renderer.render(this.scene, lens.camera); if (this.after) { for (const one of this.after) one.end(); this.after = null; } this.marks.draw(now, seconds, this.size); SmallMap.draw(now); this.measure(seconds);
    }
    /** Dust from feet and wheels. Wet or frozen ground has none. */
    kick(x, y, size) { if (this.season !== "WINTER" && !["RAIN", "STORM"].includes(Realm.state.season.weather)) this.puff(x, y, size); }
    puff(x, y, size) { const { land } = this, [u, v] = land.toUnits(x, y); this.air.kick(u, land.height(u, v), v, size); }
    /** Who comes out of the wild, and a house that falls. */
    clouds(now) {
      for (const site of this.things.lost.splice(0)) { const { size } = Realm.rules.structures[site.structure]; for (let i = 0; i < 10 + size * 7; i++) this.puff(site.x + Math.random() * size, site.y + Math.random() * size, 3.5 + Math.random() * 3.5); }
      for (const d of Realm.dust) if (!d.isKicked) { d.isKicked = true; for (let i = 0; i < 5; i++) this.kick(d.x + Math.cos(i * 1.3) * .5, d.y + Math.sin(i * 1.3) * .5, 2.4); } Realm.dust = Realm.dust.filter(d => now - d.at < 900);
    }
    live(now, seconds) {
      const { lens, land, things } = this, { x, y, far } = lens.now, target = new THREE.Vector3(x, land.height(x, y), y), near = target.clone().lerp(lens.camera.position, Math.min(.85, 45 / far)), pace = Realm.state.speed ? seconds : 0;
      if (things.advance(now)) this.woods.set(things.trees); if (things.isFresh) { things.isFresh = false; this.air.set(things.vents); this.folk.meat = things.meat; }
      this.fleet.advance(seconds, now); things.sketch(Realm.ghost); this.isNew ||= things.hasNew();
      this.clouds(now); this.sky.advance(seconds, target, Math.max(70, Math.min(420, far * 1.3))); land.advance(seconds, now); this.veil.advance(seconds, land.corner); this.woods.advance(seconds, now, near, far, lens); this.air.advance(pace, now, land); this.folk.advance(seconds); this.watch.advance(seconds, now); this.folk.write(lens, now);
    }
    /** The picture gets less sharp when the computer is too slow. */
    measure(seconds) {
      this.slow += seconds * 1000; if (++this.frames < FRAMES) return; const mean = this.mean = this.slow / this.frames; this.slow = this.frames = 0;
      if (mean > SLOW && this.ratio > LEAST_RATIO && document.hasFocus()) this.ratio = Math.max(LEAST_RATIO, this.ratio * .85);
    }

    // --- What is below the mouse

    /** People first, then the building or the tree that the eye sees there, and at last the ground. */
    pick(sx, sy, accepts = () => true) {
      const unit = this.pickUnit(sx, sy, accepts); if (unit) return unit; const { things, lens } = this, [tx, ty] = lens.toMap(sx, sy).map(Math.floor), found = things.hit(lens, sx, sy, accepts); if (found) return found;
      const node = Realm.nodeAt(tx, ty); if (node && accepts(node)) return node;
      for (const site of Realm.sites.values()) { const { size } = Realm.rules.structures[site.structure]; if (accepts(site) && tx >= site.x && ty >= site.y && tx < site.x + size && ty < site.y + size) return site; } return null;
    }
    pickUnit(sx, sy, accepts) {
      let best = null, least = 1e9; for (const unit of Realm.units.values()) {
        if (!accepts(unit)) continue; const body = Figures.BODIES[unit.kind], isLarge = Figures.RIDERS.has(unit.kind) || Town3.Fleet.has(unit) || unit.kind === "CATAPULT", tall = Town3.hasModel(unit) ? (isLarge ? 2.7 : 1.9 * Town3.Folk.sizeOf(unit)) * METRE : (body?.tall ?? 30) / 45 * UNIT, [x, y] = this.lens.spot(unit.x, unit.y), [, top] = this.lens.spot(unit.x, unit.y, tall); if (Math.min(x, top) < -1e5) continue;
        const half = Math.max(8, (y - top) * (isLarge ? .5 : .3)), gap = Math.abs(sx - x) + Math.abs(sy - (y + top) / 2) * .5; if (Math.abs(sx - x) < half && sy < y + 5 && sy > Math.min(top, y - 14) - 3 && gap < least) { best = unit; least = gap; }
      } return best;
    }
    inBox(x0, y0, x1, y1) { return [...Realm.units.values()].filter(u => { if (u.owner !== 0) return false; const [x, y] = this.lens.spot(u.x, u.y, METRE); return x >= x0 && x <= x1 && y >= y0 - 6 && y <= y1 + 6; }); }
    end() { this.clear(); }
  }
  Town3.Stage = Stage;
}
