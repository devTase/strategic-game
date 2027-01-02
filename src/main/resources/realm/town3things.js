"use strict";
/* What stands on the land of the town in 3D: the buildings, the trees, the mines, the bushes and the chests. */
{
  const { UNIT, SPAN, V } = Town3, { METRE } = War3;
  /** Two matrices for all things, because there are thousands of them in each picture. */
  const spot = new THREE.Matrix4(), tilt = new THREE.Matrix4();
  const mixed = (x, y) => { const n = Math.imul(x + 7, 73856093) ^ Math.imul(y + 3, 19349663); return Math.imul(n ^ n >>> 15, 0x45d9f3b) >>> 8; };
  /** The place without the land that came later, so each thing keeps its look. */
  const lookOf = thing => mixed(thing.x - Realm.shift[0] + 9000, thing.y - Realm.shift[1] + 9000);

  // --- Forms of the land

  const FORMS = {
    STONE(m) { for (let i = 0; i < 9; i++) { const k = .8 + m.random() * .4; m.dye(.95 * k, k, 1.06 * k).rock((m.random() - .5) * 1.6, .25 + (i > 5 ? .5 : 0), (m.random() - .5) * 1.6, .4 + m.random() * .35, "ROCK", .85); } },
    GOLD(m) { for (let i = 0; i < 6; i++) m.dye(.62, .58, .55).rock((m.random() - .5) * 1.4, .25 + (i > 3 ? .5 : 0), (m.random() - .5) * 1.4, .5 + m.random() * .32, "RUBBLE", .85); for (let i = 0; i < 16; i++) { const a = m.random() * 6.3; m.dye(1.9, 1.25, .36).rock(Math.cos(a) * (.5 + m.random() * .6), .25 + m.random() * .75, Math.sin(a) * (.5 + m.random() * .6), .09 + m.random() * .08, "PLASTER", .8); } },
    BERRIES(m) { leaves(m, 150, .95, .75, [.2, .29, .12]); for (let i = 0; i < 26; i++) { const a = m.random() * 6.3, b = m.random() * 1.3; m.dye(.5, .05, .06).rock(Math.cos(a) * Math.cos(b) * .86, .55 + Math.sin(b) * .62, Math.sin(a) * Math.cos(b) * .86, .055, "PLASTER", 1); } },
    CHEST(m) { m.dye(.8, .62, .44).box(-.5, 0, -.32, .5, .45, .32, "PLANKS", { dark: [.6, 1] }); m.turn(90); m.lathe(0, 0, [[.01, -.5], [.32, -.5], [.32, .5], [.01, .5]], 10, "PLANKS"); m.turn(0); m.dye(.3, .28, .25); for (const x of [-.38, 0, .38]) m.box(x - .05, 0, -.34, x + .05, .52, .34, "LOGS"); m.dye(1.6, 1.15, .4).box(-.08, .3, .32, .08, .48, .37, "PLASTER"); },
    /** An entrance below the earth: stones and a dark door. */
    DEN(m) { for (let i = 0; i < 12; i++) { const a = i / 12 * 6.3; if (Math.abs(a - 1.57) > .55) m.dye(.8).rock(Math.cos(a) * 1.05, .3, Math.sin(a) * 1.05, .55 + m.random() * .25, "STONE", 1.15); } m.dye(.02).box(-.5, 0, .2, .5, 1.5, .8, "LOGS"); m.dye(.9).box(-.75, 0, .5, -.45, 1.7, .95, "STONE").box(.45, 0, .5, .75, 1.7, .95, "STONE").box(-.85, 1.6, .45, .85, 2, 1, "STONE"); for (let i = 0; i < 5; i++) m.rock((i - 2) * .4, 1.7, -.1, .5, "STONE"); },
    STUMP(m) { m.dye(.8, .66, .5).log(0, 0, .2, -.2, .38, { n: 9 }); },
    /** Dark water, and the place for a click. town3shoals.js has the fish. */
    FISH(m) { m.dye(.05, .09, .11).lathe(0, 0, [[2.3, -.12], [0, -.1]], 16, "SMOOTH", { rough: .12 }); }
  };
  /** Small leaves on a round form. */
  function leaves(m, count, wide, tall, tone, s = .17) {
    for (let i = 0; i < count; i++) {
      const a = m.random() * 6.3, b = Math.acos(m.random()) - .2, n = V(Math.cos(a) * Math.sin(b + .2), Math.cos(b), Math.sin(a) * Math.sin(b + .2)).normalize(), p = V(n.x * wide, .12 + Math.max(0, n.y) * tall + m.random() * .1, n.z * wide).multiplyScalar(.78 + m.random() * .3), k = (.55 + m.random() * .7) * (.7 + .3 * n.y);
      const x = V(m.random() - .5, m.random() - .5, m.random() - .5).cross(n).normalize().multiplyScalar(s), y = n.clone().cross(x).add(n.clone().multiplyScalar(s * (m.random() - .3))), ids = [[-1, -1], [1, -1], [1, 1], [-1, 1]].map(([u, v]) => m.point(p.clone().addScaledVector(x, u).addScaledVector(y, v), n, u * .1, v * .1, "THATCH", tone.map(c => c * k)));
      m.twoSided(ids);
    }
  }
  /** One piece of a stone wall out of so many has a round tower in it. */
  const BASTION = 11;
  /** Trees and herbs grow there, so these places change with the seasons. */
  const GREEN = new Set(["GREAT_OAK", "VILLAGE_GREEN", "MENAGERIE", "INFIRMARY"]);
  /** So many of the houses have a fire now. The smith always has one. */
  const LIT = .4;
  const PLAIN = new Set(Object.keys(FORMS));

  // --- All things of one form are one drawing

  class Group {
    constructor(scene, geometry, paint, dark) { Object.assign(this, { scene, geometry, paint, dark, list: [], room: 0 }); this.high = geometry.boundingBox.max.y; }
    grow() {
      this.mesh?.removeFromParent(); this.mesh?.dispose(); this.room = Math.max(4, this.list.length * 2); const g = this.geometry; this.state = new THREE.InstancedBufferAttribute(new Float32Array(this.room * 4), 4); this.cloth = new THREE.InstancedBufferAttribute(new Float32Array(this.room * 3), 3); g.setAttribute("iState", this.state); g.setAttribute("iCloth", this.cloth);
      this.mesh = new THREE.InstancedMesh(g, this.paint, this.room); Object.assign(this.mesh, { customDepthMaterial: this.dark, castShadow: true, receiveShadow: true, frustumCulled: false }); this.scene.add(this.mesh);
    }
    write() {
      if (this.list.length > this.room) this.grow(); if (!this.mesh) return; this.mesh.count = this.list.length; this.mesh.visible = this.list.length > 0;
      this.list.forEach(({ x, y, z, turn, built, hurt, seed, team, size = 1, roll = 0 }, i) => {
        spot.makeRotationY(turn).scale(new THREE.Vector3(size, size, size)); if (roll) spot.multiply(tilt.makeRotationZ(roll)); spot.setPosition(x, y, z); this.mesh.setMatrixAt(i, spot);
        this.state.setXYZW(i, built < 1 ? Math.max(.3, this.high * built) : 1e5, 0, hurt, seed); this.cloth.setXYZ(i, team.r, team.g, team.b);
      });
      this.mesh.instanceMatrix.needsUpdate = this.state.needsUpdate = this.cloth.needsUpdate = true;
    }
    end() { this.mesh?.removeFromParent(); this.mesh?.dispose(); this.geometry.dispose(); }
  }

  const NO_CLOTH = { r: .5, g: .5, b: .5 }, DARK = new Set(["FARM", "SPIKES", "WALL"]);
  class Things {
    constructor(scene, land) { Object.assign(this, { scene, land, groups: new Map(), teams: new Map(), vents: [], shapes: [], meat: [], next: 0, sign: null, stumps: new Map(), trees: [], lost: [], hearts: { next: 0, all: [] } }); this.paint = Town3.masonry(land.year.snow > 0); this.dark = Town3.masonryShadow(); this.glass = Object.assign(Town3.masonry(land.year.snow > 0), { transparent: true, opacity: .62, depthWrite: false }); }
    teamOf(owner) { if (!this.teams.has(owner)) this.teams.set(owner, War3.sober(colourOf(owner))); return this.teams.get(owner); }
    group(key, make) { let one = this.groups.get(key); if (!one) { one = new Group(this.scene, make(), this.paint, this.dark); this.groups.set(key, one); } return one; }

    /** The form of a building and how it stands. */
    formOf(site) {
      const { structure, owner } = site, rule = Realm.rules.structures[structure], step = Art.styleOf(MapView.ageOf(owner)), look = lookOf(site), { homes, works, castle } = Town3, season = Realm.state.season.id;
      if (rule.isBarrier) return this.barrierOf(site, step, look);
      if (structure === "CASTLE" || structure === "CHURCH") return [`${structure} ${step}`, () => castle[structure.toLowerCase()](step, 3), 0];
      if (structure === "TOWN_CENTER") return [`centre ${step}`, () => homes.centre(step, 1), 0];
      if (structure === "HOUSE") return [`house ${step} ${look % 3}`, () => homes.house(step, look % 3), (look >> 3) % 2 * Math.PI / 2];
      if (structure === "FARM") return [`farm ${season} ${look % 2}`, () => homes.farm(season, look % 2), 0];
      return [`${structure} ${step} ${GREEN.has(structure) ? season : ""}`, () => works.work(structure, step, rule.size, structure.length, season), 0];
    }
    /** A piece of a wall: its form depends on what stands beside it and on where the town is. */
    barrierOf(site, step, look) {
      const { structure } = site, mask = maskOf(site), seed = look % 2 + 1, out = step > 1 ? this.outside(site) : null, isGate = structure === "GATE", isOpen = isGate && isGateOpen(site), beside = isGate ? this.gatesNear(site, 1) : [];
      const isBastion = structure === "WALL" && ((site.x - Realm.shift[0]) * 2 + (site.y - Realm.shift[1]) * 3 + BASTION * 900) % BASTION === 0 && !this.gatesNear(site, 3).length;
      return [`${structure} ${step} ${mask} ${isOpen} ${isBastion} ${seed} ${out} ${beside.join("|")}`, () => Town3.walls.barrier(structure, step, mask, { isOpen, seed, isBastion, out, beside }), 0];
    }
    /** The ways from a piece of a wall to the gates beside it. */
    gatesNear({ x, y, id }, far) { const n = Realm.rules.size, list = []; for (let dy = -far; dy <= far; dy++) for (let dx = -far; dx <= far; dx++) { const other = Realm.walls.get((y + dy) * n + x + dx); if (other?.structure === "GATE" && other.id !== id) list.push([dx, dy]); } return list; }
    /** The turn of a gate in degrees. */
    turnOf(site) { const mask = maskOf(site); return Town3.gates.turnOf(Art.SIDES.filter((_, i) => mask & 1 << i), this.outside(site)); }
    /** The way from the heart of the town to a piece of its wall, as one of eight directions. Null without a heart. */
    outside({ x, y, owner }) {
      const now = performance.now(); if (now > this.hearts.next) this.hearts = { next: now + 1000, all: [...Realm.sites.values()].filter(s => s.structure === "TOWN_CENTER").map(s => ({ owner: s.owner, x: s.x + 1.5, y: s.y + 1.5 })) };
      let best = null, least = Infinity; for (const heart of this.hearts.all) { const far = Math.hypot(heart.x - x, heart.y - y); if (heart.owner === owner && far < least) { best = heart; least = far; } }
      if (!best) return null; const a = Math.round(Math.atan2(y - best.y, x - best.x) / Math.PI * 4) / 4 * Math.PI; return [Math.cos(a), Math.sin(a)].map(c => Math.round(c * 100) / 100);
    }
    place(tx, ty) { const [x, z] = this.land.toUnits(tx, ty); return { x, y: this.land.height(x, z), z }; }
    isNear({ x, z }) { return x > 0 && z > 0 && x < this.land.W && z < this.land.H; }
    addSite(site) {
      const rule = Realm.rules.structures[site.structure], half = rule.size / 2, at = this.place(site.x + half, site.y + half); if (!this.isNear(at) || site.structure === "BLACK_TOWER" || site.structure === "RUIN") return;
      const [key, make, turn] = this.formOf(site), group = this.group(key, make), hurt = Math.max(0, 1 - site.hp / Realm.hpOf(site)), seed = lookOf(site) % 97 / 97, one = { ...at, turn, built: site.built, hurt: site.built < 1 ? 0 : hurt * hurt, seed, team: this.teamOf(site.owner) };
      if (site.structure === "DOCK") one.y = Math.max(one.y, -1.2); group.list.push(one); this.shapes.push([site, group, one]); this.smoke(site, group, one, hurt); this.lamp(site, rule, one);
      const high = Math.max(rule.size + 1.2, Math.round(group.high / METRE * .8)); if (site.built < 1 && !rule.isBarrier && site.structure !== "FARM") this.group(`scaffold ${rule.size} ${high}`, () => Town3.works.scaffold(rule.size, high, 1)).list.push({ ...one, built: 1, turn: 0 });
    }
    /** The building that the player wants to put here. Lines have only their tiles. */
    sketch(ghost) {
      const isShown = ghost?.structure && ghost.x != null && !Realm.isLine(ghost.structure), [key, make, turn] = isShown ? this.formOf({ ...ghost, owner: 0 }) : [null]; if (this.draft && this.draft.key !== key) { this.draft.group.end(); this.draft = null; }
      if (!isShown) return; this.draft ??= { key, group: new Group(this.scene, make(), this.glass, this.dark) }; this.known = -1;
      const half = Realm.rules.structures[ghost.structure].size / 2, { group } = this.draft; group.list = [{ ...this.place(ghost.x + half, ghost.y + half), turn, built: 1, hurt: 0, seed: 0, team: this.teamOf(0) }]; group.write(); group.mesh.castShadow = false;
    }
    /** In the night of the red moon, there is light at the houses. */
    lamp({ structure, built }, { size }, one) {
      if (built < 1 || DARK.has(structure) || !Realm.state.siege.isNight) return; const far = size * UNIT * .42;
      this.vents.push({ x: one.x + far, y: one.y + 1.6 * METRE, z: one.z + far, size: (1.5 + size * .8) * METRE, kind: 4, seed: one.seed });
    }
    /** Smoke from the fire in the house, and more of it from a house that burns. */
    smoke(site, group, one, hurt) {
      if (site.built < 1) return; this.breathe(group, one, site.structure === "BLACKSMITH" || one.seed < LIT);
      if (hurt > .5) for (let i = 0; i < 2; i++) this.vents.push({ x: one.x + (i - .5) * 4, y: one.y + group.high * .45, z: one.z + (one.seed - .5) * 5, size: 1.5 + hurt, kind: 1, seed: one.seed + i * .3 });
    }
    /** The smoke and the fire that belong to a form. Without a fire in the house there is no smoke, but torches burn. */
    breathe({ geometry }, one, isLit = true) {
      const k = one.size ?? 1, c = Math.cos(one.turn) * k, s = Math.sin(one.turn) * k;
      for (const [x, y, z, size, kind] of geometry.userData.vents) if (kind || isLit) this.vents.push({ x: one.x + c * x + s * z, y: one.y + y * k, z: one.z + c * z - s * x, size: size * k, kind, seed: one.seed });
    }
    addNode(node) {
      if (node.growth === "MEAT") { this.meat.push(node); return; } const form = PLAIN.has(node.growth) ? node.growth : "DEN", look = lookOf(node), at = this.place(node.x + .5, node.y + .5), full = Realm.rules.growths?.[node.growth]?.amount, size = full ? .6 + .4 * Math.min(1, node.amount / full) : 1; if (form === "FISH") at.y = -1.75;
      const group = this.group(`${form} ${look % 2}`, () => { const m = new Town3.Mason(look % 2 + 3); FORMS[form](m); return m.geometry(); }); const one = { ...at, turn: look % 628 / 100, built: 1, hurt: 0, seed: look % 97 / 97, team: NO_CLOTH, size }; group.list.push(one); this.shapes.push([node, group, one]);
    }

    /** The same things on a new piece of land. */
    settle(land) { this.land = land; this.next = 0; this.sign = null; }
    forget() { this.next = 0; this.sign = null; this.stumps.clear(); }
    /** Counts the forms. Answers true if a new one is there since the last time. */
    countForms() { const many = this.groups.size, isNew = many !== this.known; this.known = many; return isNew; }

    /** Looks at the map now and then. Answers true if the trees changed. */
    advance(now) {
      if (now < this.next) return false; const before = this.shapes;
      this.next = now + 250; this.isFresh = true; this.shapes = []; this.meat = []; this.vents.length = 0; for (const [key, g] of this.groups) if (!key.startsWith("unit")) g.list.length = 0;
      for (const site of Realm.sites.values()) this.addSite(site); const isNew = this.scan(); this.show?.still(); for (const g of this.groups.values()) g.write();
      for (const [thing, , one] of before) if (thing.structure && one.built === 1 && this.isGone(thing)) this.lost.push(thing); return isNew;
    }
    /** The player saw how this building fell. */
    isGone(site) { return !Realm.sites.has(site.id) && Boolean(Realm.visible[site.y * Realm.rules.size + site.x]); }
    /** All growths of the window. A tree that is gone leaves its stump. */
    scan() {
      const [left, top] = this.land.corner, n = Realm.rules.size, trees = []; let sign = 0;
      for (let y = Math.max(0, top); y < Math.min(n, top + SPAN); y++) for (let x = Math.max(0, left); x < Math.min(n, left + SPAN); x++) { const node = Realm.nodeAt(x, y); if (!node) continue; if (node.growth === "TREE") { trees.push(node); sign = (sign * 31 + node.id) | 0; } else this.addNode(node); }
      const isNew = sign !== this.sign; if (isNew && this.sign !== null) for (const old of this.trees) if (!Realm.nodes.has(old.id) && Realm.visible[old.y * n + old.x]) this.stumps.set(old.y * n + old.x, old);
      for (const [tile, old] of this.stumps) { if (Realm.tiles[tile] && Realm.nodeAt(old.x, old.y) || !Realm.isFree(old.x, old.y)) { this.stumps.delete(tile); continue; } this.group("STUMP", () => { const m = new Town3.Mason(4); FORMS.STUMP(m); return m.geometry(); }).list.push({ ...this.place(...treeSpot(old)), turn: old.id % 6, built: 1, hurt: 0, seed: old.id % 97 / 97, team: NO_CLOTH }); }
      this.sign = sign; this.trees = trees; return isNew;
    }
    /** The building or the growth that the eye sees at a pixel. */
    hit(lens, sx, sy, accepts) {
      const { camera } = lens, way = new THREE.Vector3(sx / lens.width * 2 - 1, 1 - sy / lens.height * 2, .5).unproject(camera).sub(camera.position).normalize(), ray = new THREE.Ray(camera.position, way); let best = null, least = lens.now.far * 3;
      for (const [thing, group, one] of this.shapes) { if (!accepts(thing)) continue; const far = meet(ray, group, one); if (far < least) { least = far; best = thing; } }
      for (const tree of this.trees) { if (!accepts(tree) || !isOnTree(lens, tree, sx, sy)) continue; const { x, y, z } = this.place(...treeSpot(tree)), far = camera.position.distanceTo(new THREE.Vector3(x, y, z)); if (far < least) { least = far; best = tree; } }
      return best;
    }
    end() { for (const g of this.groups.values()) g.end(); this.draft?.group.end(); for (const one of [this.paint, this.dark, this.glass]) one.dispose(); }
  }

  /** How far a ray goes until it meets a form. */
  function meet(ray, group, { x, y, z, turn, size = 1, built }) {
    spot.makeRotationY(turn).scale(new THREE.Vector3(size, size, size)).setPosition(x, y, z).invert(); const own = ray.clone().applyMatrix4(spot), { geometry } = group;
    const at = geometry.attributes.position, ids = geometry.index.array, met = new THREE.Vector3(), corners = [0, 1, 2].map(() => new THREE.Vector3()), high = built < 1 ? group.high * built : 1e5;
    if (!own.intersectsBox(geometry.boundingBox)) return Infinity; let least = Infinity;
    for (let i = 0; i < ids.length; i += 3) { corners.forEach((c, k) => c.fromBufferAttribute(at, ids[i + k])); if (own.intersectTriangle(...corners, false, met) && met.y < high) least = Math.min(least, met.distanceTo(own.origin) * size); }
    return least;
  }

  /** A tree is thin at its trunk and wide at its leaves. */
  function isOnTree(lens, tree, sx, sy) {
    const at = treeSpot(tree), [x, y] = lens.spot(...at), beside = Math.abs(sx - x); if (beside > 40 || sy > y + 6) return false;
    const [, top] = lens.spot(...at, 13), high = y - top, isTrunk = sy > y - high * .25; return sy > top && beside < high * (isTrunk ? .1 : .24);
  }

  /** Which neighbours of a piece belong to the same wall: the same rule as on the other map. */
  function maskOf({ x, y, owner }) {
    const n = Realm.rules.size, is = (dx, dy) => Realm.walls.get((y + dy) * n + x + dx)?.owner === owner;
    return Art.SIDES.reduce((mask, [dx, dy], i) => is(dx, dy) && !(dx && dy && (is(dx, 0) || is(0, dy))) ? mask | 1 << i : mask, 0);
  }
  const isGateOpen = site => { for (const u of Realm.units.values()) if (Math.abs(u.x - site.x - .5) < 1.5 && Math.abs(u.y - site.y - .5) < 1.5 && !Realm.isEnemy(u.owner, site.owner)) return true; return false; };

  // --- Trees

  /** Trees do not stand in the middle of their tiles, so a forest has no lines. */
  function treeSpot(node) { const look = lookOf(node); return [node.x + .28 + look % 45 / 100, node.y + .28 + (look >> 7) % 45 / 100]; }
  const CELL = 12 * UNIT, ROOM = 1024;
  /** How thin a tree is in front of somebody who is chosen, and how many tiles in front of him. */
  const THIN = .28, AHEAD = 5, tileOf = (x, y) => (y | 0) * 4096 + (x | 0);

  /** The trees of the battle on the places of the map. Only those that the camera sees are painted. */
  class Woods extends War3.Flora {
    constructor(scene, land) { super(scene, land, 3); this.sphere = new THREE.Sphere(); }
    plant() { this.cells = new Map(); this.kinds = []; }
    /** The form of one kind of tree, with room for the ones that the camera sees. */
    kind(form) { const room = Array.from({ length: ROOM }, () => ({ x: 0, y: 0, size: 1, wide: 1, turn: 0, tint: 0 })), first = this.meshes.length; super.kind(form, room); this.kinds.push({ meshes: this.meshes.slice(first), room: ROOM, place: room[0].slot.look, count: 0 }); }
    set(nodes) {
      this.cells = new Map();
      for (const node of nodes) { const look = lookOf(node), [x, y] = this.land.toUnits(...treeSpot(node)), key = `${x / CELL | 0} ${y / CELL | 0}`; if (!this.cells.has(key)) this.cells.set(key, { x: ((x / CELL | 0) + .5) * CELL, y: ((y / CELL | 0) + .5) * CELL, list: [] }); this.cells.get(key).list.push([look % 3, x, this.land.height(x, y), y, look % 628 / 100, 12.5 + look % 71 / 10, (look >> 5) % 100 / 100, 1 + (look >> 3) % 30 / 100, tileOf(node.x, node.y)]); }
    }
    /** The tiles between the camera and who is chosen. Their trees are thin, so the player sees his people in the forest. */
    open(lens) {
      const { turn } = lens.now, busy = this.busy = new Set();
      for (const id of Realm.selection) { const unit = Realm.units.get(id); if (!unit) continue; for (let far = -.5; far < AHEAD; far += .7) for (const side of [-.9, 0, .9]) busy.add(tileOf(unit.x - Math.cos(turn) * far - Math.sin(turn) * side, unit.y - Math.sin(turn) * far + Math.cos(turn) * side)); }
    }
    /** Chooses the trees for this picture. */
    choose(lens) {
      this.open(lens);
      for (const k of this.kinds) k.list = []; const { sphere } = this;
      for (const cell of this.cells.values()) { sphere.center.set(cell.x, 8, cell.y); sphere.radius = CELL * .75 + 46; if (lens.frustum.intersectsSphere(sphere)) for (const tree of cell.list) this.kinds[tree[0]].list.push(tree); }
      for (const k of this.kinds) this.fill(k);
    }
    fill(k) {
      if (k.list.length > k.room) { k.room = k.list.length * 2; for (const name of ["iPlace", "iLook"]) { const part = new THREE.InstancedBufferAttribute(new Float32Array(k.room * 4), 4); for (const mesh of k.meshes) { mesh.geometry.dispose(); mesh.geometry.setAttribute(name, part); } } }
      const { iPlace, iLook } = k.meshes[0].geometry.attributes; k.list.forEach(([, x, y, z, turn, size, tint, wide, tile], i) => { iPlace.setXYZW(i, x, y, z, turn); iLook.setXYZW(i, size, tint, this.busy.has(tile) ? THIN : 1, wide); });
      for (const part of [iPlace, iLook]) { part.clearUpdateRanges(); part.addUpdateRange(0, k.list.length * 4); part.needsUpdate = true; } for (const mesh of k.meshes) { mesh.geometry.instanceCount = k.list.length; mesh.visible = k.list.length > 0; }
    }
    advance(seconds, now, target, distance, lens) { this.clock.value += seconds; this.middle.value.set(target.x, target.z); this.blades.visible = distance < 420; this.choose(lens); }
  }
  Object.assign(Town3, { Things, Woods, lookOf, treeSpot, leaves });
}
