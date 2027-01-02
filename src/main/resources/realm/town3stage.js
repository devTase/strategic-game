"use strict";
/* One picture of the town in 3D: the land around the camera, all that stands on it, the people, the smoke and the marks. It has the same functions for the page as the 2D map. */
{
  const { UNIT, SPAN } = Town3, { METRE } = War3, FLAMES = 130;
  /** The sun stands behind the left shoulder of the camera. */
  const SUN = [-.3, .72, .7], HAZE = .0017;
  /** The camera can go so many tiles from the middle before there is new land. */
  const WALK = 36, STEP = 8;

  let engine = null;
  const startEngine = canvas => War3.engineOf(canvas, () => { engine = null; Town3.fail(new Error("The graphics card stopped the picture")); });

  class Stage {
    constructor(canvas, marks) {
      Object.assign(this, { canvas, front: marks, sharpness: new War3.Sharpness(), renderer: engine ??= startEngine(canvas) }); this.marks = new Town3.Marks(marks, this);
      const { camera } = MapView, middle = toTile(camera.x, camera.y); this.build(Stage.cornerOf(middle)); this.lens = new Town3.Lens(this.land); this.resize(); this.lens.follow(camera);
    }
    static cornerOf([x, y]) { return [x, y].map(v => Math.round((v - SPAN / 2) / STEP) * STEP); }

    // --- The parts of the picture

    /** Everything for one season. */
    build(corner) {
      const season = Realm.state.season.id, scene = new THREE.Scene(); Object.assign(this, { season, scene, isNew: true });
      this.sky = new War3.Sky(scene, this.renderer, season, SUN); scene.fog.density = HAZE; this.land = new Town3.Land(scene, corner, season); this.woods = new Town3.Woods(scene, this.land); this.things = new Town3.Things(scene, this.land);
      this.folk = new Town3.Folk(scene, this.land); this.folk.onNew = () => { this.isNew = true; }; this.folk.onDust = (x, y, size) => this.kick(x, y, size);
      this.watch = this.folk.watch = new Town3.Watch(this.folk, this.things); this.fleet = new Town3.Fleet(this.things); this.air = new Town3.Air(scene); this.veil = new Town3.Veil(); this.breaths = []; this.outline = this.folk.outline = new Town3.Outline(scene);
      this.show = new Town3.Show(this); this.show.onDust = (x, y, size) => this.kick(x, y, size);
    }
    /** New land when the camera leaves the middle. The old land goes away last, so the graphics card keeps its programs. */
    move(corner) {
      const { scene, lens, things, folk } = this; this.old = [this.land, this.woods];
      const land = this.land = new Town3.Land(scene, corner, this.season); this.woods = new Town3.Woods(scene, land);
      lens.settle(land); things.settle(land); folk.land = land; this.show.settle(land); this.veil.isNew = true; this.isNew = true;
    }
    /** The map has more land on its low side. Everything gets new numbers and stays where it is. */
    stretch(dx, dy) { this.land.corner[0] += dx; this.land.corner[1] += dy; this.things.forget(); this.watch.forget(); this.marks.stretch(dx, dy); }
    /** The same picture for a new season. */
    turn() { const { now, goal } = this.lens, { corner } = this.land; this.clear(); this.build(corner); this.lens.land = this.land; Object.assign(this.lens, { now, goal }); }
    clear() { for (const one of [this.outline, this.show, this.air, this.folk, this.things, this.woods, this.land, this.sky, this.veil]) one.end(); this.renderer.renderLists.dispose(); }

    // --- One picture

    resize() {
      const { clientWidth: w, clientHeight: h } = this.front, ratio = Math.min(this.sharpness.ratio, devicePixelRatio || 1), wide = Math.round(w * ratio), high = Math.round(h * ratio); this.size = [w, h, this.front.width / w];
      if (this.canvas.width !== wide || this.canvas.height !== high) this.renderer.setSize(wide, high, false); this.lens.resize(w, h, ratio);
    }
    draw(now, seconds) {
      if (!this.front.clientWidth) return; const { season } = Realm.state;
      if (Ground.turn(season.id, season.isFrozen)) SmallMap.renew(); if (this.season !== season.id) this.turn(); this.resize(); this.follow();
      const { lens, scene } = this; lens.advance(seconds); lens.lead(MapView.camera); this.live(now, seconds); if (this.isNew) { this.veil.cover(scene); this.isNew = false; }
      this.renderer.render(scene, lens.camera); for (const one of this.old ?? []) one.end(); this.old = null;
      this.marks.draw(now, seconds, this.size); SmallMap.draw(now); this.sharpness.measure(seconds);
    }
    /** The night of the red moon comes and goes slowly. */
    dusk(seconds) { const { night } = Town3; night.value = Math.max(0, Math.min(1, night.value + (Realm.state.siege.isNight ? seconds : -seconds) * .4)); this.sky.dim(night.value); }
    /** The window of the land goes with the camera. */
    follow() {
      const { lens, land: { corner } } = this, middle = lens.tile(lens.goal), far = middle.map((v, i) => Math.abs(v - corner[i] - SPAN / 2));
      if (Math.max(...far) > WALK) this.move(Stage.cornerOf(middle));
    }
    /** Dust from feet and wheels. Wet or frozen ground has none. */
    kick(x, y, size) { if (this.season !== "WINTER" && !["RAIN", "STORM"].includes(Realm.state.season.weather)) this.puff(x, y, size); }
    puff(x, y, size) { const { land } = this, [u, v] = land.toUnits(x, y); this.air.kick(u, land.height(u, v), v, size); }
    /** A monster breathes fire to a place. The fire starts at the mouth, also if the enemy is below it, and goes a little too far. */
    breathe({ by, fromX, fromY, toX, toY }, now, rise) {
      const { land } = this, { high, ahead, size } = Town3.Beasts.mouthOf(by), far = Math.max(.1, Math.hypot(toX - fromX, toY - fromY)), [dx, dy] = [(toX - fromX) / far, (toY - fromY) / far], past = Math.max(far, ahead) + size * .35;
      const [x, z] = land.toUnits(fromX + dx * ahead, fromY + dy * ahead), [u, v] = land.toUnits(fromX + dx * past, fromY + dy * past), y = land.height(...land.toUnits(fromX, fromY)) + high * METRE + rise;
      const breath = { from: [x, y, z], go: [u - x, land.height(u, v) + .4 * size - y, v - z], size, until: now + 350 + size * 210 }; this.breaths.push(breath); return breath;
    }
    flames(now, seconds) {
      this.breaths = this.breaths.filter(b => now < b.until);
      for (const b of this.breaths) for (let i = Math.ceil(seconds * FLAMES); i > 0; i--) this.air.blow(b.from, b.go, b.size);
    }
    /** Who comes out of the wild, and a house that falls. */
    clouds(now) {
      for (const site of this.things.lost.splice(0)) { const { size } = Realm.rules.structures[site.structure]; for (let i = 0; i < 10 + size * 7; i++) this.puff(site.x + Math.random() * size, site.y + Math.random() * size, 3.5 + Math.random() * 3.5); }
      for (const d of Realm.dust) if (!d.isKicked) { d.isKicked = true; for (let i = 0; i < 5; i++) this.kick(d.x + Math.cos(i * 1.3) * .5, d.y + Math.sin(i * 1.3) * .5, 2.4); } Realm.dust = Realm.dust.filter(d => now - d.at < 900);
    }
    live(now, seconds) {
      this.dusk(seconds);
      const { lens, land, things } = this, { far } = lens.now, target = lens.target();
      if (things.advance(now)) this.woods.set(things.trees); if (things.isFresh) { things.isFresh = false; this.air.set(things.vents); this.folk.meat = things.meat; }
      this.fleet.advance(seconds, now); this.show.advance(seconds, now); things.sketch(Realm.ghost); this.isNew ||= things.countForms(); this.clouds(now);
      this.sky.advance(seconds, target, Math.max(70, Math.min(420, far * 1.3))); land.advance(seconds, now); this.veil.advance(seconds, land.corner); this.woods.advance(seconds, now, lens.before(target), far, lens);
      this.flames(now, Realm.state.speed ? seconds : 0); this.air.advance(Realm.state.speed ? seconds : 0); this.folk.advance(seconds); this.watch.advance(seconds, now); this.outline.things(this); this.folk.write(lens, now);
    }

    // --- What is below the mouse

    /** People first, then the medal above a building, the building or the tree that the eye sees there, and at last the ground. */
    pick(sx, sy, accepts = () => true) {
      const unit = this.pickUnit(sx, sy, accepts); if (unit) return unit; const medal = Town3.Signs.hit(this.marks.medals, sx, sy, accepts); if (medal) return medal; const { things, lens } = this, [tx, ty] = lens.toMap(sx, sy).map(Math.floor), found = things.hit(lens, sx, sy, accepts); if (found) return found;
      const node = Realm.nodeAt(tx, ty); if (node && accepts(node)) return node;
      for (const site of Realm.sites.values()) { const { size } = Realm.rules.structures[site.structure]; if (accepts(site) && tx >= site.x && ty >= site.y && tx < site.x + size && ty < site.y + size) return site; } return null;
    }
    pickUnit(sx, sy, accepts) {
      let best = null, least = 1e9; for (const unit of Realm.units.values()) {
        if (!accepts(unit)) continue; const body = Figures.BODIES[unit.kind], isLarge = Figures.RIDERS.has(unit.kind) || Town3.Fleet.has(unit) || unit.kind === "CATAPULT", tall = Town3.hasModel(unit) ? (isLarge ? 2.7 : this.folk.topOf(unit)) * METRE : (body?.tall ?? 30) / 45 * UNIT, [x, y] = this.lens.spot(unit.x, unit.y), [, top] = this.lens.spot(unit.x, unit.y, tall); if (Math.min(x, top) < -1e5) continue;
        const half = Math.max(8, (y - top) * (isLarge || Town3.Beasts.has(unit.kind) ? .5 : .3)), gap = Math.abs(sx - x) + Math.abs(sy - (y + top) / 2) * .5; if (Math.abs(sx - x) < half && sy < y + 5 && sy > Math.min(top, y - 14) - 3 && gap < least) { best = unit; least = gap; }
      } return best;
    }
    inBox(x0, y0, x1, y1) { return [...Realm.units.values()].filter(u => { if (u.owner !== 0) return false; const [x, y] = this.lens.spot(u.x, u.y, METRE); return x >= x0 && x <= x1 && y >= y0 - 6 && y <= y1 + 6; }); }
    end() { this.clear(); }
  }
  Town3.Stage = Stage;
}
