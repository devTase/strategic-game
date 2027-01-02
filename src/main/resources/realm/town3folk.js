"use strict";
/* The people and the animals of the town in 3D. Each one does what the game says: walks, carries, chops, digs, reaps, builds and fights. */
{
  const { UNIT, Beasts } = Town3, { METRE, WEAR, shortTurn } = War3;
  /** The model and the equipment of each kind. All others are the pictures of the 2D map. */
  const list = (model, arm, ...kinds) => kinds.map(kind => [kind, { model, arm }]);
  const BODIES = new Map([
    ...list("WORKER", "WORK", "VILLAGER", "MONK", "CART", "LURKER", "ASH_PRIEST", "TALLOW", "TALLOW_LAST"), ...list("SWORD", "FOOT", "MILITIA", "SWORDSMAN", "ROYAL_GUARD", "YEOMAN", "BERSERKER", "HAMMERER", "HERO", "BANDIT", "SKELETON", "GHOUL", "REAVER", "BANDIT_QUEEN", "WAX_THIEF", "WAX_GUARD", "RUSK", "BONE_KING", "REGENT"), ...list("SPEAR", "SPEARS", "SPEARMAN", "HALBERDIER"),
    ...list("BOW", "ARCHERS", "ARCHER", "CROSSBOWMAN", "LONGBOWMAN", "GUNNER", "BANDIT_ARCHER", "SKELETON_ARCHER"), ...list("RIDER", "RIDERS", "SCOUT", "KNIGHT", "ROYAL_KNIGHT", "LANCER", "CAMEL_ARCHER"), ...list("MACHINE", "MACHINES", "CATAPULT"), ...list("DEER", "BEAST", "DEER", "WHITE_STAG"), ...list("WOLF", "BEAST", "WOLF", "TAME_WOLF")
  ]);
  /** Who goes with a staff and a lantern, and who is larger than a man of 1.8 metres. */
  const STAFF = new Set(["LURKER", "ASH_PRIEST", "TALLOW", "TALLOW_LAST"]), SIZES = { ASH_PRIEST: 1.15, TALLOW: 1.3, TALLOW_LAST: 1.45, BONE_KING: 1.35, REGENT: 1.3 };
  /** What only villagers have, one bit for each. The numbers of these parts are the same in `tools/war3/village.mjs`. */
  const bit = n => 2 ** n, SACK = bit(1), BASKET = bit(3), PICK = bit(5), HOE = bit(10), HAMMER = bit(11), LOGS = bit(12), JOURNEY = bit(13);
  const TOOL = { axe: WEAR.AXE, pick: PICK, hoe: HOE, hammer: HAMMER };
  /** How food, wood, gold and stone look on the way home. */
  const LOAD = [BASKET, LOGS, SACK, SACK];
  /** What somebody does at each growth: the clip, the tool, and the sound when it hits. */
  const WORK = { TREE: ["CHOP", "axe", "chop"], GOLD: ["MINE", "pick", "pick"], STONE: ["MINE", "pick", "pick"], BERRIES: ["SOW", null, null], MEAT: ["SOW", null, null] };
  /** The speed of each clip in units of the field for one second, and the part of a clip at which a tool hits. */
  const PACE = { WALK: 2.9, CARRY: 2.9, RUN: 8, WANDER: 8 }, HIT = .5, BLOW = .34, CLIMB = .7, FADE = .22, FURS = { DEER: .1, WHITE_STAG: .6, WOLF: .62, TAME_WOLF: .62 };
  const seeded = seed => { let x = seed * 9301 + 49297; return () => (x = (x * 9301 + 49297) % 233280) / 233280; };
  /** The way of a unit on the map, from its way in the picture of the 2D map. */
  const wayOf = heading => { const a = Math.cos(heading) / 32, b = Math.sin(heading) / 25.6; return Math.atan2(b - a, a + b); };

  /** What one person looks like. It never changes. */
  function dress(unit, body) {
    const random = seeded(unit.id), team = War3.sober(colourOf(unit.owner));
    if (Beasts.has(unit.kind)) return Beasts.dress(unit, team);
    if (body.arm === "BEAST") return { parts: seedOf(FURS[unit.kind]), tall: METRE, team, model: body.model };
    if (STAFF.has(unit.kind)) return { parts: WEAR.HOOD + WEAR.BEARD + JOURNEY + .25, tall: METRE * (SIZES[unit.kind] ?? 1.04), team, model: "WORKER" };
    if (body.arm === "WORK") return { ...worker(unit, random), team };
    if (unit.hero) return { parts: War3.LEADER + random() * .98, tall: METRE * 1.12, team, model: "SWORD" };
    return { parts: War3.partsOf(body.arm, unit.kind, random), tall: METRE * (SIZES[unit.kind] ?? 1), team, model: body.model };
  }
  function worker({ kind, id }, random) {
    const isWoman = kind === "VILLAGER" && id % 2 > 0, head = kind === "MONK" || random() < (isWoman ? .6 : .35) ? WEAR.HOOD : WEAR.HAIR, beard = !isWoman && random() < .6 ? WEAR.BEARD : 0;
    return { parts: head + beard + random() * .98, tall: METRE * (.96 + random() * .08), model: isWoman ? "WOMAN" : "WORKER" };
  }
  /** The fur of an animal comes from its number, so this finds one with the wished colour. */
  function seedOf(wish) { for (let i = 1; i < 99; i++) { const x = Math.sin(i / 99 * 13 * 127.1 + 3.7) * 43758.5453; if (Math.abs(x - Math.floor(x) - wish) < .06) return i / 99; } return .5; }

  /** What somebody does now: the clip, the tool or the load in the hands, and the sound. */
  function deedOf(unit, clips) {
    const isWorker = "CHOP" in clips, isFighting = unit.task === "FIGHT";
    if (STAFF.has(unit.kind)) return unit.isWalking ? { clip: "WANDER", extra: 0 } : isFighting ? { clip: "HIT", extra: 0, sound: "clash" } : { clip: "LEAN", extra: 0 };
    if (unit.isWalking) return isWorker ? wayOfWorker(unit, clips) : { clip: "WALK", extra: 0 };
    if (isFighting) { const { reach } = unit.hero ? Realm.rules.heroes[unit.hero] : Realm.rules.kinds[unit.kind]; return { clip: reach > 0 && "SHOOT" in clips ? "SHOOT" : "HIT", extra: isWorker ? TOOL.axe : 0, sound: reach > 0 ? null : "clash" }; }
    if (!isWorker) return { clip: unit.kind === "DEER" && unit.id % 2 ? "EAT" : "STAND", extra: 0 };
    if (unit.task === "BUILD") return { clip: unit.id % 3 ? "BUILD" : "KNEEL", extra: TOOL.hammer, sound: "hammer" };
    if (unit.task === "GATHER") return harvest(unit);
    return { clip: unit.id % 5 ? "STAND" : "TALK", extra: loadOf(unit) };
  }
  const loadOf = unit => unit.kind !== "CART" && unit.amount > 0 && unit.load != null ? LOAD[unit.load] ?? 0 : 0;
  /** Who works carries his load home, or his tool to the work. */
  function wayOfWorker(unit, clips) {
    const load = loadOf(unit), node = Realm.nodes.get(unit.target); if (load && "CARRY" in clips) return { clip: "CARRY", extra: load };
    const tool = node ? WORK[node.growth]?.[1] : unit.task === "BUILD" ? "hammer" : unit.task === "FIGHT" ? "axe" : null;
    return { clip: "WALK", extra: TOOL[tool] ?? 0 };
  }
  /** Corn on a farm, or a growth of the land. */
  function harvest(unit) {
    if (Realm.sites.has(unit.target)) return { clip: "REAP", extra: TOOL.hoe };
    const [clip, tool, sound] = WORK[Realm.nodes.get(unit.target)?.growth] ?? ["STAND"]; return { clip, extra: TOOL[tool] ?? 0, sound };
  }

  class Folk {
    constructor(scene, land) { Object.assign(this, { scene, land, crowds: new Map(), people: new Map(), sphere: new THREE.Sphere() }); }
    crowd(name, level) { const all = this.crowds.get(name) ?? this.crowds.set(name, []).get(name); if (!all[level]) { all[level] = new War3.Crowd(this.scene, War3.kinds.get(name), level); this.onNew?.(); } return all[level]; }
    static has({ kind }) { return BODIES.has(kind) || Beasts.has(kind); }
    /** The highest point of somebody above the land, in metres. */
    topOf(unit) { return Beasts.has(unit.kind) ? Beasts.topOf(unit) + this.riseOf(unit) / METRE : 1.9 * (SIZES[unit.kind] ?? 1); }
    /** How high somebody is who flies only from place to place. */
    riseOf({ id }) { const one = this.people.get(id); return one ? Folk.liftOf(one) - one.air : 0; }
    /** Who breathes fire opens its mouth when the game says so. Answers how high it is above the land. */
    strike({ by, fromX, fromY }) {
      for (const unit of Realm.units.values()) if (unit.kind === by && Math.hypot(unit.x - fromX, unit.y - fromY) < 1) { const one = this.people.get(unit.id); if (one?.leap && one.clip === "HIT") one.phase = BLOW; return this.riseOf(unit); }
      return 0;
    }

    person(unit) {
      let one = this.people.get(unit.id); if (one && one.stage === unit.stage) return one;
      const look = dress(unit, BODIES.get(unit.kind)), { clips } = War3.kinds.get(look.model);
      one = { ...look, stage: unit.stage, clips, clip: "STAND", phase: unit.id * .37 % 1, fade: 0, old: 0, turn: wayOf(unit.heading), speed: 0, lastX: unit.x, lastY: unit.y }; this.people.set(unit.id, one); return one;
    }
    advance(seconds) {
      const pace = Realm.state.speed ? 1 : 0; for (const id of this.people.keys()) if (!Realm.units.has(id)) this.people.delete(id);
      for (const unit of Realm.units.values()) if (Folk.has(unit)) this.step(unit, this.person(unit), seconds, pace);
    }
    step(unit, one, seconds, pace) {
      Folk.follow(one, unit, seconds); const { clip, extra, sound } = deedOf(unit, one.clips), name = Folk.nameOf(one, clip, seconds * pace), before = one.phase;
      Folk.change(one, name in one.clips ? name : "STAND"); one.fade = Math.max(0, one.fade - seconds / FADE); one.extra = extra;
      one.phase = (before + seconds * pace * Folk.rateOf(one) / one.clips[one.clip].seconds) % 1;
      const isRider = one.model === "RIDER", isFast = one.speed > (isRider ? 2 : 6), isStep = before < HIT !== one.phase < HIT, isHit = before < HIT && one.phase >= HIT;
      const isHeavy = one.size > 2 && one.clip !== "STAND", isAloft = one.air || one.rise, dust = isHeavy ? one.size * .6 : isRider ? 1.5 : .8;
      if ((isHeavy || isFast) && !isAloft && pace && isStep) this.onDust?.(unit.x, unit.y, dust);
      if (!sound || !isHit) return;
      if (sound !== "clash") this.onDust?.(unit.x, unit.y, .55);
      MapView.noise(sound, unit.x, unit.y);
    }
    /** The speed and the turn follow the unit softly. A jump over the map is no speed. */
    static follow(one, unit, seconds) {
      const moved = Math.hypot(unit.x - one.lastX, unit.y - one.lastY) * UNIT, speed = seconds > 0 && moved < 40 ? moved / seconds : 0; one.lastX = unit.x; one.lastY = unit.y;
      one.speed += (speed - one.speed) * Math.min(1, seconds * 6); one.turn += shortTurn(wayOf(unit.heading) - one.turn) * Math.min(1, seconds * 12);
    }
    /** Begins another clip while the old one goes away. */
    static change(one, name) { if (name === one.clip) return; const old = one.clips[one.clip]; one.old = old.first + Math.round(one.phase * (old.count - 1)); one.fade = 1; one.clip = name; }
    /** The clip for this moment. Who flies from place to place goes up first, and only who is down again can do something else. */
    static nameOf(one, clip, seconds) {
      if (one.leap) { one.rise = Math.max(0, Math.min(1, (one.rise ?? 0) + (clip === "WALK" ? 1 : -1) * seconds * CLIMB)); return one.rise > .3 ? "WALK" : clip; }
      return clip === "WALK" && Folk.runs(one) ? "RUN" : clip;
    }
    /** Large animals walk at a speed at which a man runs. */
    static runs({ clips, size, speed }) { return speed > (size ? clips.WALK.pace * METRE * size * 1.8 : 6.5); }
    /** Feet go as fast as the ground below them. Animals have longer steps. */
    static rateOf({ clip, clips, speed, model, size }) {
      if (size) { const { pace } = clips[clip]; return pace ? Math.max(.5, Math.min(2.2, speed / (pace * METRE * size))) : 1; }
      return PACE[clip] ? Math.max(.6, Math.min(1.9, speed / PACE[clip] / (model === "DEER" || model === "WOLF" ? 1.5 : 1))) : 1;
    }

    /** Somebody who is only in the picture, as a guard on a wall. */
    extra(kind, id, owner) { const look = dress({ id, kind, owner }, BODIES.get(kind)); return { ...look, clips: War3.kinds.get(look.model).clips, clip: "STAND", phase: id * .37 % 1, fade: 0, old: 0, turn: 0, speed: 0 }; }
    /** The level of detail at this place, or -1 if the camera does not see it. */
    level(x, y, z, lens, size = 1) {
      const { sphere } = this; sphere.center.set(x, y + 2 * size, z); sphere.radius = 6 * Math.max(1, size); if (!lens.frustum.intersectsSphere(sphere)) return -1;
      return War3.levelOf(War3.MAN * size * lens.focus / Math.max(4, sphere.center.distanceTo(lens.camera.position)) * lens.ratio / 1.15);
    }
    write(lens, now) {
      for (const all of this.crowds.values()) for (const crowd of all) crowd?.clear();
      this.outline?.clear();
      for (const unit of Realm.units.values()) { const one = this.people.get(unit.id), put = one && this.put(one, unit.x, unit.y, one.phase, lens); if (put && Realm.selection.has(unit.id)) this.outline?.person(one.model, put[0], unit.owner, put[1]); } this.writeFallen(lens, now); this.watch?.write(lens); this.show?.write(lens);
      for (const all of this.crowds.values()) for (const crowd of all) crowd?.send(); this.outline?.send();
    }
    /** Answers the level of detail and the numbers of this picture, or nothing if the camera does not see it. */
    put(one, tx, ty, phase, lens, floor) {
      const [x, z] = this.land.toUnits(tx, ty), y = (floor ?? this.land.height(x, z)) + Folk.liftOf(one, phase), level = this.level(x, y, z, lens, one.size); if (level < 0) return null;
      const clip = one.clips[one.clip], at = Math.min(.9999, phase) * (clip.count - 1), row = clip.first + (at | 0), isFading = one.fade > 0 && level < 2, parts = one.parts + (one.extra ?? 0);
      const film = isFading ? [one.old, clip.first + Math.round(at), 1 - one.fade] : [row, row + 1, at % 1], all = [x, y, z, Math.PI / 2 - one.turn, ...film, one.tall, one.team, parts]; this.crowd(one.model, level).add(...all); return [level, all];
    }
    /** Who flies is above the land, and comes down when it dies. */
    static liftOf({ air, size, clip, leap, rise = 0 }, phase = 0) {
      if (leap) return leap * rise * rise * (3 - 2 * rise);
      return !air ? 0 : clip === "DIE" ? Math.max(.35 * size * METRE, air * (1 - phase * 1.8)) : air;
    }
    /** Who falls stays on the ground for some seconds, and the venison of a hunter lies there too. */
    writeFallen(lens, now) {
      for (const f of Realm.fallen.values()) {
        const t = (now - f.at) / 1000; if (t > 4.5) Realm.fallen.delete(f.id); if (t > 4.5 || !Folk.has(f)) continue;
        f.look ??= this.lying(f); this.put(f.look, f.x, f.y, Math.min(.999, t / f.look.clips.DIE.seconds), lens);
      }
      for (const node of this.meat ?? []) { node.look3 ??= this.lying({ id: node.id, kind: "DEER", owner: -1, heading: node.id }); this.put(node.look3, node.x + .5, node.y + .5, .999, lens); }
    }
    lying(f) { const look = dress(f, BODIES.get(f.kind)); return { ...look, clips: War3.kinds.get(look.model).clips, clip: "DIE", fade: 0, turn: wayOf(f.heading) }; }
    end() { for (const all of this.crowds.values()) for (const crowd of all) crowd?.end(); this.crowds.clear(); }
  }
  Object.assign(Town3, { Folk, wayOf });
}
