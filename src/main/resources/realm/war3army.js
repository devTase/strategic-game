"use strict";
/* The soldiers of a battle in 3D. The server sends blocks. Here each soldier of a block walks to his own place, fights, falls and stays on the ground. */
{
  const STAND = 0, MARCH = 1, FIGHT = 2, SHOOT = 3, FLEE = 4, GONE = 5;
  const KIND = { FOOT: "SWORD", SPEARS: "SPEAR", ARCHERS: "BOW", RIDERS: "RIDER", MACHINES: "MACHINE" };
  /** Soldiers beside and behind each other in a block of size 1, and the speeds (units in a second) of a walk and a run. */
  const RANKS = { FOOT: [10, 7], SPEARS: [10, 7], ARCHERS: [9, 5], RIDERS: [6, 3], MACHINES: [2, 1] }, SPEED = { FOOT: [2.6, 8], SPEARS: [2.6, 8], ARCHERS: [2.6, 8], RIDERS: [3.6, 17], MACHINES: [3, 7] };
  const WIDE = 20, DEEP = 15, MOST_GAP = 3.4, FADE = .22, MOST_BODIES = 12000, CELL = 100;
  /** What a soldier can wear, one bit for each. The numbers of these parts are the same in `tools/war3/shape.mjs`, and the shader knows the last two. */
  const WEAR = { HELMET: 2, HAIR: 4, CLOAK: 8, BEARD: 16, SWORD: 32, AXE: 64, HOOD: 128, MAIL: 256, DEAD: 512 };
  const LEADER = WEAR.HELMET + WEAR.CLOAK + WEAR.BEARD + WEAR.SWORD + WEAR.MAIL;
  const SIZES = { TROLL: 1.55, OGRE: 1.5 }, PALE = new Set(["SKELETON", "GHOUL", "BONE_KING", "REGENT"]);
  const WEIGHT = .8, HEAD = { FOOT: [.62, 0], SPEARS: [.55, .04], ARCHERS: [.15, .42], RIDERS: [.82, 0], MACHINES: [.1, .1] }, MAIL = { FOOT: .42, SPEARS: .28, ARCHERS: .06, RIDERS: .6, MACHINES: 0 };

  /** A colour of the map, as old dyed wool. */
  function sober(hex) { const c = new THREE.Color(hex), hsl = c.getHSL({}); return c.setHSL(hsl.h, Math.min(.4, hsl.s * .55), Math.max(.13, Math.min(.25, hsl.l * .58))); }
  /** What a soldier wears, as bits of {@code WEAR}. The part behind the point makes his colours a little different. */
  function partsOf(arm, kind, random) {
    const [helmet, hood] = HEAD[arm], head = random(); let parts = head < helmet ? WEAR.HELMET : head < helmet + hood ? WEAR.HOOD : WEAR.HAIR;
    if (random() < .13) parts |= WEAR.CLOAK;
    if (random() < .55) parts |= WEAR.BEARD;
    parts |= random() < .6 ? WEAR.SWORD : WEAR.AXE;
    if (random() < MAIL[arm]) parts |= WEAR.MAIL;
    if (PALE.has(kind)) parts |= WEAR.DEAD;
    return parts + random() * .99;
  }

  /** The soldiers of one block. */
  class Troop {
    constructor(block, size, random) {
      const { arm, kind } = block.corps, [beside, behind] = RANKS[arm], grown = SIZES[kind] ?? 1, k = size / grown;
      this.full = Math.max(1, Math.min(block.start, Math.max(1, Math.round(beside * k)) * Math.max(1, Math.round(behind * k)))); this.cols = Math.max(1, Math.min(this.full, Math.round(Math.sqrt(this.full * beside / behind)))); this.rows = Math.ceil(this.full / this.cols);
      this.gapWide = Math.min(MOST_GAP * (arm === "RIDERS" ? 1.3 : arm === "MACHINES" ? 4 : 1), WIDE * size / this.cols); this.gapDeep = Math.min(MOST_GAP * (arm === "RIDERS" ? 2 : 1), DEEP * size / this.rows);
      const n = this.full, floats = () => new Float32Array(n); Object.assign(this, { block, arm, random, size, kind: War3.kinds.get(KIND[arm]), x: floats(), y: floats(), turn: floats(), phase: floats(), speed: floats(), fade: floats(), old: floats(), parts: new Float64Array(n), tall: floats(), offWide: floats(), offDeep: floats(), clip: new Array(n).fill("STAND") });
      for (let i = 0; i < n; i++) { this.parts[i] = partsOf(arm, kind, random); this.tall[i] = War3.METRE * grown * (.95 + random() * .1); this.offWide[i] = (random() - .5) * this.gapWide * .42; this.offDeep[i] = (random() - .5) * this.gapDeep * .5; this.phase[i] = random(); }
      this.heading = block.degrees * Math.PI / 180; this.loose = 1; this.count = this.wish(); this.jump();
    }
    wish() { const { men, start, state } = this.block; return state === GONE || men <= 0 ? 0 : Math.min(this.full, Math.ceil(this.full * men / start)); }
    /** The place of a soldier: who has a low number stands at the front. */
    goal(i) {
      const row = i / this.cols | 0, left = Math.min(this.cols, this.count - row * this.cols), deep = ((this.rows - 1) / 2 - row) * this.gapDeep + this.offDeep[i] * this.loose + this.push(row, i), wide = (i % this.cols - (left - 1) / 2) * this.gapWide + this.offWide[i] * this.loose, c = Math.cos(this.heading), s = Math.sin(this.heading);
      goal.x = this.block.x + c * deep - s * wide; goal.y = this.block.y + s * deep + c * wide;
    }
    /** In a fight the first rows go between the enemies. */
    push(row, i) { return this.block.state === FIGHT && row < 2 ? (2 - row) * (this.parts[i] % 1) * 1.9 : 0; }
    jump() { for (let i = 0; i < this.full; i++) { this.goal(i); this.x[i] = goal.x; this.y[i] = goal.y; this.turn[i] = this.heading; } this.lastX = this.block.x; this.lastY = this.block.y; }

    advance(seconds, army) {
      const b = this.block; if (Math.hypot(b.x - this.lastX, b.y - this.lastY) > 60 || !army.isBegun) { if (b.x !== this.lastX || b.y !== this.lastY) this.jump(); } this.lastX = b.x; this.lastY = b.y;
      if (seconds <= 0) return;
      const wish = b.degrees * Math.PI / 180, gap = shortTurn(wish - this.heading); this.heading += Math.max(-2.2 * seconds, Math.min(2.2 * seconds, gap)); while (this.count > this.wish() && this.count > 0) this.fall(army); if (b.state === GONE) return; this.loosen(seconds);
      for (let i = 0; i < this.count; i++) this.step(i, seconds);
    }
    /** Who runs away forgets his row. */
    loosen(seconds) { const wish = this.block.state === FLEE ? 9 : 1; this.loose += (wish - this.loose) * Math.min(1, seconds * .9); }
    step(i, seconds) {
      this.goal(i); const dx = goal.x - this.x[i], dy = goal.y - this.y[i], far = Math.sqrt(dx * dx + dy * dy), [walk, run] = SPEED[this.arm], { state } = this.block, most = (state === FIGHT ? walk * 1.6 : run * 1.7) * (.9 + this.parts[i] % 1 * .25), keen = state === FIGHT ? 1.4 : 3.2;
      const step = far < .12 ? 0 : Math.min(far, Math.min(most, far * keen) * seconds), speed = step / seconds; this.speed[i] += (speed - this.speed[i]) * Math.min(1, seconds * 7);
      if (step) { this.x[i] += dx / far * step; this.y[i] += dy / far * step; }
      const isGoing = this.speed[i] > walk * .9 && far > 1.2 && state !== FIGHT, to = isGoing ? Math.atan2(dy, dx) : this.heading + (this.parts[i] % 1 - .5) * (state === STAND ? .35 : .18); this.turn[i] += shortTurn(to - this.turn[i]) * Math.min(1, seconds * 6);
      this.act(i, seconds, walk, run);
    }
    act(i, seconds, walk, run) {
      const { state } = this.block, v = this.speed[i], clips = this.kind.clips, isMoving = v > walk * .4 && state !== FIGHT && state !== SHOOT; let name = this.clip[i], rate = 1;
      if (isMoving) { name = state === FLEE ? "FLEE" : v > (walk + run) * .42 ? "RUN" : "WALK"; rate = Math.max(.65, Math.min(1.5, v / (name === "WALK" ? walk : run))); }
      else if (state === SHOOT) name = "SHOOT"; else if (state !== FIGHT) name = state === STAND && this.block.corps.formation !== "SHIELDS" ? "STAND" : "GUARD";
      this.phase[i] += seconds * rate / clips[this.clip[i]].seconds;
      if (this.phase[i] >= 1) { this.phase[i] %= 1; if (state === FIGHT) name = this.blow(i); } else if (state === FIGHT && !this.isBlow(name)) { name = this.blow(i); }
      if (name !== this.clip[i]) this.change(i, name); if (this.fade[i] > 0) this.fade[i] = Math.max(0, this.fade[i] - seconds / FADE);
    }
    isBlow(name) { return name === "GUARD" || name === "HIT" || name === "HIT2"; }
    /** Only the first rows can reach somebody. */
    blow(i) { const row = i / this.cols | 0, chance = this.random(); return chance > (row < 2 ? .78 : row === 2 && this.arm === "SPEARS" ? .5 : .06) ? "GUARD" : chance % .1 > .05 ? "HIT" : "HIT2"; }
    change(i, name) { const clip = this.kind.clips[this.clip[i]], isSame = this.isWay(name) && this.isWay(this.clip[i]); this.old[i] = clip.first + Math.round(this.phase[i] * (clip.count - 1)); this.fade[i] = 1; this.clip[i] = name; if (!isSame) this.phase[i] = name === "SHOOT" || name === "STAND" || name === "GUARD" ? this.random() * .6 : this.random() * .15; }
    isWay(name) { return name === "WALK" || name === "RUN" || name === "FLEE"; }

    /** One soldier falls, and somebody from the last row takes his place. */
    fall(army) {
      const { state } = this.block, front = state === FIGHT ? Math.min(this.count, this.cols * 2) : this.count, i = Math.floor(this.random() * front), last = --this.count;
      army.bury({ kind: this.kind, x: this.x[i], y: this.y[i], turn: this.turn[i] + (this.random() - .5), clip: this.random() < .5 ? "DIE" : "DIE2", phase: 0, tall: this.tall[i], parts: this.parts[i], team: army.teamOf(this.block.corps) });
      for (const list of [this.x, this.y, this.turn, this.phase, this.speed, this.fade, this.old, this.parts, this.tall, this.clip]) list[i] = list[last];
    }
    write(crowd, land, team, isFar) {
      const { clips } = this.kind;
      for (let i = 0; i < this.count; i++) {
        const clip = clips[this.clip[i]], at = Math.min(.9999, this.phase[i]) * (clip.count - 1), first = at | 0, x = this.x[i], y = this.y[i], fade = this.fade[i];
        if (fade > 0 && !isFar) crowd.add(x, land.height(x, y), y, Math.PI / 2 - this.turn[i], this.old[i], clip.first + Math.round(at), 1 - fade, this.tall[i], team, this.parts[i]);
        else crowd.add(x, land.height(x, y), y, Math.PI / 2 - this.turn[i], clip.first + first, clip.first + first + 1, at - first, this.tall[i], team, this.parts[i]);
      }
    }
  }
  const goal = { x: 0, y: 0 };
  /** The shortest way to turn by this angle: never more than half a circle. */
  const shortTurn = a => Math.atan2(Math.sin(a), Math.cos(a));

  class Army {
    constructor(scene, land, number) { Object.assign(this, { scene, land, random: randomOf(number * 13 + 1), troops: new Map(), crowds: new Map(), teams: new Map(), dying: [], cells: new Map(), bodies: 0, sphere: new THREE.Sphere(), isBegun: false }); }
    teamOf(corps) { const { colour } = corps.look; if (!this.teams.has(colour)) this.teams.set(colour, sober(colour)); return this.teams.get(colour); }
    crowd(kind, level) { const list = this.crowds.get(kind) ?? this.crowds.set(kind, []).get(kind); return list[level] ??= new War3.Crowd(this.scene, kind, level); }

    /** Who fell before the 3D picture began lies on the ground already. */
    remember(fallen) { for (const one of fallen.slice(-MOST_BODIES)) { const arm = one.look.arm; this.rest({ kind: War3.kinds.get(KIND[arm]), x: one.x, y: one.y, turn: this.random() * 6.3, clip: this.random() < .5 ? "DIE" : "DIE2", tall: War3.METRE * (SIZES[one.look.kind] ?? 1), parts: partsOf(arm, one.look.kind, this.random), team: this.teamOf({ look: one.look }) }); } }
    bury(one) { this.dying.push(one); this.land.stain(one.x, one.y, 4 + this.random() * 4, .16, .3); }
    rest(one) {
      if (this.bodies >= MOST_BODIES) return; this.bodies++; const key = `${one.x / CELL | 0} ${one.y / CELL | 0}`, clip = one.kind.clips[one.clip]; one.row = clip.first + clip.count - 1; one.high = this.land.height(one.x, one.y);
      if (!this.cells.has(key)) this.cells.set(key, { x: ((one.x / CELL | 0) + .5) * CELL, y: ((one.y / CELL | 0) + .5) * CELL, list: [] }); this.cells.get(key).list.push(one);
    }

    advance(seconds, blocks, size, isBegun) {
      this.isBegun = isBegun;
      for (const b of blocks.values()) { let troop = this.troops.get(b.id); if (!troop) { if (b.state === GONE) continue; troop = new Troop(b, size, this.random); this.troops.set(b.id, troop); } troop.advance(seconds, this); this.tread(b, seconds); }
      this.dying = this.dying.filter(one => { one.phase += seconds / one.kind.clips[one.clip].seconds; if (one.phase < 1) return true; this.rest(one); return false; });
    }
    /** Many feet make mud of the grass. */
    tread(b, seconds) { const chance = b.state === FIGHT ? .5 : b.state === MARCH || b.state === FLEE ? .45 : 0; if (chance && this.random() < chance * seconds) this.land.stain(b.x + (this.random() - .5) * 14, b.y + (this.random() - .5) * 14, 7 + this.random() * 9, b.state === FIGHT ? .08 : .035); }

    /** The level of detail at this place, or -1 if the camera does not see it. */
    level(x, y, room, lens) {
      const { sphere } = this; sphere.center.set(x, this.land.height(x, y) + 2, y); sphere.radius = room; if (!lens.frustum.intersectsSphere(sphere)) return -1;
      const far = Math.max(4, sphere.center.distanceTo(lens.camera.position) - room * .7), pixels = War3.MAN * lens.focus / far * this.quality; return War3.levelOf(pixels);
    }
    write(lens) {
      this.quality = 1.15 / lens.ratio; for (const list of this.crowds.values()) for (const crowd of list) crowd?.clear();
      for (const troop of this.troops.values()) { if (!troop.count) continue; const { x, y } = troop.block, level = this.level(x, y, 14 * troop.size + 12, lens); if (level >= 0) troop.write(this.crowd(troop.kind, level), this.land, this.teamOf(troop.block.corps), level > 1); }
      for (const one of this.dying) { const clip = one.kind.clips[one.clip], at = Math.min(.9999, one.phase) * (clip.count - 1), row = clip.first + (at | 0), level = this.level(one.x, one.y, 4, lens); if (level >= 0) this.crowd(one.kind, level).add(one.x, this.land.height(one.x, one.y), one.y, Math.PI / 2 - one.turn, row, row + 1, at % 1, one.tall, one.team, one.parts); }
      for (const cell of this.cells.values()) { const level = this.level(cell.x, cell.y, CELL * .75, lens); if (level >= 0) for (const one of cell.list) this.crowd(one.kind, Math.min(War3.LAST_LEVEL, level + (level > 0))).add(one.x, one.high, one.y, Math.PI / 2 - one.turn, one.row, one.row, 0, one.tall, one.team, one.parts); }
      const near = lens.now.far; for (const list of this.crowds.values()) list.forEach((crowd, level) => { crowd.send(); if (level > 2) crowd.mesh.castShadow = near > (level > 3 ? 300 : 110); });
    }
    end() { for (const list of this.crowds.values()) for (const crowd of list) crowd?.end(); this.crowds.clear(); }
  }
  /** A small picture of one soldier of each kind for the cards. A leader has a cloak, a helmet and mail. */
  function portraits(renderer, environment, colour) {
    const scene = new THREE.Scene(), sun = new THREE.DirectionalLight("#ffe6c4", 3.4), camera = new THREE.PerspectiveCamera(24, 1, .1, 200), team = sober(colour), still = renderer.shadowMap.enabled; renderer.shadowMap.enabled = false;
    const wornBy = { FOOT: WEAR.HELMET + WEAR.AXE, SPEARS: WEAR.HELMET + WEAR.AXE, ARCHERS: WEAR.HOOD + WEAR.BEARD, RIDERS: WEAR.HELMET + WEAR.AXE + WEAR.MAIL, MACHINES: WEAR.HELMET + WEAR.AXE };
    scene.background = new THREE.Color("#2b2720"); scene.environment = environment; scene.environmentIntensity = .5; sun.position.set(-3, 4, 4); scene.add(sun); renderer.setSize(FACE, FACE, false); const list = {};
    for (const arm of Object.keys(KIND)) for (const isLeader of [false, true]) {
      const kind = War3.kinds.get(KIND[arm]), clip = kind.clips.STAND, crowd = new War3.Crowd(scene, kind, 0), [high, far, side] = VIEW[arm]; crowd.add(0, 0, 0, .35, clip.first, clip.first, 0, 1, team, (isLeader ? LEADER : wornBy[arm]) + .37); crowd.send();
      camera.position.set(side, high + far * .08, far); camera.lookAt(0, high, 0); renderer.render(scene, camera); const face = document.createElement("canvas"); face.width = face.height = FACE; face.getContext("2d").drawImage(renderer.domElement, 0, 0); list[arm + (isLeader ? "1" : "0")] = face; crowd.end();
    }
    renderer.shadowMap.enabled = still; return list;
  }
  const FACE = 128, VIEW = { FOOT: [1.5, 2.1, -.5], SPEARS: [1.5, 2.1, -.5], ARCHERS: [1.5, 2.1, .2], RIDERS: [1.85, 4.3, 1.4], MACHINES: [1.1, 9, 3] };
  Object.assign(War3, { Army, WEAR, LEADER, sober, partsOf, portraits, shortTurn });
}
