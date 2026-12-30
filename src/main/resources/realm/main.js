"use strict";
/* The state of the game on this page, the connection to the server, and the mouse and the keys. */
const Realm = {
  /** The dungeon behind an entrance, or null for all other things on the ground. */
  denOf: node => Realm.rules.dens[node.growth] ? node.growth : null,
  rules: null, state: null, units: new Map(), sites: new Map(), nodes: new Map(), shots: new Map(), fallen: new Map(), pings: [], dust: [], gains: [],
  /** True if the next click sends the soldiers on a march. */
  isAiming: false,
  selection: new Set(), ghost: null, explored: null, visible: null, tiles: null,
  /** Tiles of new land in front of the first map. */
  shift: [0, 0],
  /** Walls and spikes come in lines. */
  isLine: structure => structure === "WALL" || structure === "SPIKES",
  isTame: unit => unit.stage != null,
  /** The animal of the stable that a unit is. */
  beastOf(unit) { return Object.values(this.rules.beasts).find(b => b.kind === unit.kind); },
  /** All town centers, and what a wall holds on to: the walls, gates and towers by their tile. */
  towns: [], walls: new Map(),
  /** The name, price and health of a building change with its material. */
  madeOf(structure, age) { const rule = this.rules.structures[structure]; return rule.ages ? rule.ages[age] : rule; },
  hpOf(site) { return site.most ?? this.madeOf(site.structure, MapView.ageOf(site.owner)).hp; },
  /** First the diagonal part and then the straight one, as on the server. */
  lineOf({ from, x, y }) {
    const tiles = [[...(from ?? [x, y])]];
    for (let [a, b] = tiles[0]; a !== x || b !== y;) { a += Math.sign(x - a); b += Math.sign(y - b); tiles.push([a, b]); }
    return tiles;
  },
  nodeAt(x, y) { return this.nodes.get(this.tiles[y * this.rules.size + x]); },
  /** True if these two fight each other. */
  isEnemy(one, two) { return one !== two && !this.state.pacts.some(([a, b]) => a === one && b === two || a === two && b === one); },
  /** True if a dock can stand here: at the deep water, and beside the land. */
  isCoast(x, y) {
    let deep = 0, isAtLand = false, hasExit = false;
    for (let v = -1; v <= 3; v++) for (let u = -1; u <= 3; u++) {
      const code = Ground.codeAt(x + u, y + v), isGround = u >= 0 && v >= 0 && u < 3 && v < 3, isBeside = !isGround && (u >= 0 && u < 3 || v >= 0 && v < 3);
      if (code === "o") { deep++; hasExit ||= isBeside; } else if (isBeside && "gdsnf".includes(code) && !this.nodeAt(x + u, y + v)) isAtLand = true;
    }
    return deep >= 5 && isAtLand && hasExit;
  },
  /** True if a building can have this tile. The server examines it again. */
  isFree(x, y, structure) {
    const n = this.rules.size;
    if (x < 0 || y < 0 || x >= n || y >= n || !this.explored[y * n + x] || !(structure === "DOCK" ? "owfs" : "gdsn").includes(Ground.codeAt(x, y)) || this.nodeAt(x, y)) return false;
    if (["GATE", "WATCH_TOWER", "OIL_CAULDRON"].includes(structure)) { const wall = this.walls.get(y * n + x); if (wall?.structure === "WALL" && wall.owner === 0) return true; }
    for (const site of this.sites.values()) { const s = this.rules.structures[site.structure].size; if (x >= site.x && y >= site.y && x < site.x + s && y < site.y + s) return false; }
    return true;
  },
};

const Main = (() => {
  const POLL = 100, NOTICE_TIME = 7000;
  /** Orders with a place on the map. */
  const PLACED = new Set(["move", "march", "build", "wall", "rally"]);
  /** The end of a wall goes to a tower or a wall in this distance. */
  const GLUE = 1.7;
  /** A mouse that moves less than this many pixels made a click. */
  const DRAG = 6;
  const canvas = MapView.canvas, box = document.getElementById("box");
  const groups = {}, keys = new Set();
  let game = 0, revision = 0, notices = [], lastNotice = 0, isLost = false, drag = null, lastClick = { at: 0 }, before = performance.now(), refusals = 0, lastIdle = 0, ended = null, told = null;

  // --- The server

  async function poll() {
    try {
      const answer = await fetch(`/api/realm?${game}-${revision}`);
      if (!answer.ok) throw new Error(answer.status);
      receive(await answer.json());
      if (isLost) { isLost = false; showNotices(); }
    } catch (e) {
      if (!isLost) console.warn(e);
      isLost = true; showNotices();
    }
    setTimeout(poll, isLost ? 1000 : POLL);
  }

  Books.all.push(Hall, Missions, Merchant, Council, Dungeon, Arena, Stable, Museum);

  function receive(s) {
    const now = performance.now(), isStart = s.isFresh;
    if (isStart) {
      Realm.rules = s.rules;
      for (const map of [Realm.units, Realm.sites, Realm.nodes, Realm.shots, Realm.fallen]) map.clear();
      Realm.dust = []; Realm.gains = []; Realm.selection.clear(); Realm.ghost = null; Realm.isAiming = false; notices = []; lastNotice = 0;
      const tiles = s.rules.size ** 2; Realm.explored = new Uint8Array(tiles); Realm.visible = new Uint8Array(tiles); Realm.tiles = new Int32Array(tiles); Realm.shift = s.shift;
      MapView.start();
    } else if (s.land) stretch(s);
    const oldAge = Realm.state?.age, oldSites = [...Realm.sites.values()], oldBosses = new Set(Realm.state?.bosses.map(b => b[0]));
    Realm.state = s; game = s.game; revision = s.revision;
    if (s.explored) for (let i = 0; i < s.explored.length; i++) { const four = parseInt(s.explored[i], 16); for (let k = 0; k < 4; k++) Realm.explored[i * 4 + k] = four >> k & 1; }
    for (const [id, growth, x, y, amount] of s.nodes) { Realm.nodes.set(id, { id, growth, x, y, amount }); Realm.tiles[y * Realm.rules.size + x] = id; }
    for (const id of s.gone) { const node = Realm.nodes.get(id); if (node) { Realm.tiles[node.y * Realm.rules.size + node.x] = 0; Realm.nodes.delete(id); } }
    for (const [tick, id, kind, owner, x, y, gold] of s.fallen) if (!Realm.fallen.has(id) && s.tick - tick < 8 && kind !== "DEER") {
      if (gold) Realm.gains.push({ x, y, gold, at: now });
      MapView.noise(Figures.SHIPS.has(kind) ? "splash" : "fall", x, y); if (gold) MapView.noise("coin", x, y);
      Realm.fallen.set(id, { id, kind, hero: Realm.units.get(id)?.hero, owner, x, y, heading: Realm.units.get(id)?.heading ?? 0, at: now });
    }
    const seen = new Set();
    for (const [id, owner, kind, x, y, hp, task, walks, target, load, amount, hero, level, maxHp, stage] of s.units) {
      seen.add(id);
      if (!isStart && owner < 0 && !Figures.SHIPS.has(kind) && !Realm.units.has(id) && isInSight(x, y)) Realm.dust.push({ x, y, at: now });
      if (!isStart && owner === 0 && !Realm.units.has(id)) MapView.noise("trained", x, y);
      const unit = Realm.units.get(id) ?? { id, owner, kind, x, y, heading: (id * 1.7) % 6.28 - 3.14, toX: x, toY: y };
      Object.assign(unit, { fromX: unit.x, fromY: unit.y, toX: x, toY: y, from: now, hp, task, isWalking: walks === 1, target, load, amount, hero, level, stage, maxHp: maxHp ?? Realm.rules.kinds[kind].hp });
      Realm.units.set(id, unit);
    }
    for (const id of Realm.units.keys()) if (!seen.has(id)) Realm.units.delete(id);
    Realm.sites.clear(); Realm.walls.clear(); for (const site of s.sites) {
      Realm.sites.set(site.id, site);
      if (Realm.rules.structures[site.structure].isBarrier || site.structure === "WATCH_TOWER") Realm.walls.set(site.y * Realm.rules.size + site.x, site);
    }
    if (!isStart) { hearSites(oldSites); Levels.receive(oldSites); }
    Realm.towns = s.sites.filter(x => x.structure === "TOWN_CENTER");
    for (const [tick, fromX, fromY, toX, toY, by] of s.shots) { const key = `${tick} ${fromX} ${fromY}`; if (!Realm.shots.has(key) && s.tick - tick < 6) Realm.shots.set(key, { key, fromX, fromY, toX, toY, by, at: now }); }
    for (const id of Realm.selection) if (!Realm.units.has(id) && !Realm.sites.has(id) && !Realm.nodes.has(id)) Realm.selection.delete(id);
    look();
    for (const [number, tone, text, x, y] of s.notices) {
      if (number <= lastNotice) continue;
      lastNotice = number;
      if (isStart) continue;
      notices.push({ key: number, tone, text, x, y, at: now });
      if (tone === "ALARM" && x >= 0) Realm.pings.push({ x, y, at: now });
      Sound.play(tone !== "ALARM" ? "ready" : isAttacked(x, y) ? "alarm" : "warn");
    }
    if (oldAge != null && !isStart && s.age > oldAge) Sound.play("age");
    const newBoss = !isStart && s.bosses.find(b => !oldBosses.has(b[0])); if (newBoss) Sound.play(Realm.rules.bosses[newBoss[1]].isTitan ? "wake" : "roar");
    if (isStart) home();
    showNotices(); Sky.receive(s, isStart); Tale.receive(s, isStart); Powers.receive(s, isStart); Dungeon.receive(s, isStart); Arena.receive(s, isStart); Panel.draw(); Hall.receive(s.prizes, isStart, s.away);
    if (s.away && `${game} ${s.away.number} ${s.away.seconds}` !== told) { told = `${game} ${s.away.number} ${s.away.seconds}`; Panel.welcome(s.away); }
    else if (isStart && s.isSmall) Panel.offer();
    else if (isStart) Panel.first();
    const end = s.lords[0][2] ? "lost" : s.isWon ? "won" : null;
    // A victory from before does not come again each time that the page opens.
    if (end && end !== ended && !(isStart && end === "won")) { Sound.play(end === "won" ? "victory" : "defeat"); Books.close(); Panel.end(end); }
    ended = end;
  }

  /** A building that is complete, and one that falls. A gate in a wall takes the place of its piece, so nothing falls there. */
  function hearSites(before) {
    for (const old of before) {
      const site = Realm.sites.get(old.id), rule = Realm.rules.structures[old.structure];
      if (site ? site.owner === 0 && old.built < 1 && site.built === 1 && !rule.isBarrier : old.built === 1 && Realm.visible[old.y * Realm.rules.size + old.x] && !Realm.walls.has(old.y * Realm.rules.size + old.x)) MapView.noise(site ? "built" : "collapse", old.x + rule.size / 2, old.y + rule.size / 2);
    }
  }
  /** True if an enemy is near this place. The horn is for them, and not for a town without houses. */
  function isAttacked(x, y) { return x >= 0 && [...Realm.units.values()].some(u => u.kind !== "DEER" && Realm.isEnemy(0, u.owner) && Math.hypot(u.x - x, u.y - y) < 14); }

  /** New land appeared. All that the page knows moves with the old land, and the camera too. */
  function stretch(s) {
    const [dx, dy] = [s.shift[0] - Realm.shift[0], s.shift[1] - Realm.shift[1]], n = s.size, move = thing => { thing.x += dx; thing.y += dy; };
    Realm.rules.size = n; Realm.rules.land = s.land; Realm.shift = s.shift;
    Realm.explored = new Uint8Array(n * n); Realm.visible = new Uint8Array(n * n); Realm.tiles = new Int32Array(n * n);
    for (const node of Realm.nodes.values()) { move(node); Realm.tiles[node.y * n + node.x] = node.id; }
    for (const unit of Realm.units.values()) { move(unit); unit.fromX += dx; unit.fromY += dy; unit.toX += dx; unit.toY += dy; }
    for (const shot of Realm.shots.values()) { shot.fromX += dx; shot.fromY += dy; shot.toX += dx; shot.toY += dy; }
    for (const list of [Realm.fallen.values(), Realm.dust, Realm.gains, Realm.pings, notices.filter(x => x.x >= 0)]) for (const thing of list) move(thing);
    if (Realm.ghost?.x != null) { move(Realm.ghost); if (Realm.ghost.from) Realm.ghost.from = [Realm.ghost.from[0] + dx, Realm.ghost.from[1] + dy]; }
    MapView.stretch(dx, dy); Tale.stretch(dx, dy); Levels.stretch(dx, dy); Powers.stretch(dx, dy);
  }

  /** True if the player saw this place and the ground around it already, so who is new here did not walk in. */
  function isInSight(x, y) {
    const n = Realm.rules.size;
    return [[0, 0], [2, 0], [-2, 0], [0, 2], [0, -2]].every(([dx, dy]) => Realm.visible[(y + dy | 0) * n + (x + dx | 0)]);
  }

  /** The same circles as on the server. */
  function look() {
    const n = Realm.rules.size, visible = Realm.visible; visible.fill(0);
    const see = (x, y, r) => { for (let ty = Math.max(0, (y | 0) - r); ty <= Math.min(n - 1, y + r); ty++) for (let tx = Math.max(0, (x | 0) - r); tx <= Math.min(n - 1, x + r); tx++) if (Math.hypot(tx + .5 - x, ty + .5 - y) <= r + .3) visible[ty * n + tx] = 1; };
    // An ally shows what it sees.
    const ally = Realm.state.towns.find(t => t.pact === "ALLIANCE")?.id ?? 0, isOurs = thing => thing.owner === 0 || thing.owner === ally;
    for (const u of Realm.units.values()) if (isOurs(u)) see(u.toX, u.toY, Realm.rules.kinds[u.kind].sight);
    for (const s of Realm.sites.values()) if (isOurs(s)) { const rule = Realm.rules.structures[s.structure]; see(s.x + rule.size / 2, s.y + rule.size / 2, s.built === 1 ? rule.sight : 2); }
  }

  /** Sends one order. The next answer of the server shows what it did. */
  async function order(...parts) {
    // The server knows if new land gave this place other numbers since the last answer.
    if (PLACED.has(parts[0])) parts[0] += `@${Realm.shift.join("-")}`;
    try {
      const answer = await fetch(`/api/${parts.map(p => encodeURIComponent(p)).join("/")}`, { method: "POST" });
      if (!answer.ok) throw new Error(answer.status);
      const reply = await answer.json();
      if (!reply.ok) refuse(reply.text);
      return reply.ok;
    } catch (e) { console.warn(e); return false; }
  }

  function refuse(text) {
    notices = notices.filter(n => n.tone !== "REFUSED");
    notices.push({ key: `no${++refusals}`, tone: "REFUSED", text, x: -1, y: -1, at: performance.now() });
    Sound.play("refused"); showNotices();
  }

  function showNotices() {
    const now = performance.now();
    notices = notices.filter(n => now - n.at < NOTICE_TIME).slice(-5);
    const extra = isLost ? [{ key: "lost", tone: "ALARM", text: "The game does not answer. Start it again.", x: -1 }] : Realm.state?.isSaveBroken ? [{ key: "save", tone: "ALARM", text: "The game cannot save on this computer.", x: -1 }] : [];
    Panel.notices([...notices, ...extra]);
  }

  // --- Selection and orders

  const chosenUnits = () => [...Realm.selection].map(id => Realm.units.get(id)).filter(u => u?.owner === 0 && !Realm.isTame(u));
  const chosenSite = () => { const site = Realm.sites.get([...Realm.selection][0]); return site?.owner === 0 ? site : null; };
  function choose(ids) { Realm.selection = new Set(ids); Realm.lair = null; Realm.ghost = null; Realm.isAiming = false; Panel.draw(); }
  const ruleOf = u => Realm.rules.kinds[u.kind], isSoldier = u => Boolean(u.hero) || ruleOf(u).isSoldier, canJoin = u => !ruleOf(u).isShip && !ruleOf(u).isTrader && !ruleOf(u).isWorker;
  function aim() { Realm.isAiming = !Realm.isAiming; Realm.ghost = null; Panel.draw(); }
  function march(sx, sy, isMore) {
    const [x, y] = MapView.toMap(sx, sy);
    order("march", x.toFixed(2), y.toFixed(2), list(chosenUnits())); MapView.mark(x, y, "attack"); Sound.play("order");
    if (!isMore) aim();
  }
  const list = units => units.map(u => u.id).join(",");
  function command(name, ...parts) { const units = chosenUnits(); return units.length ? order(name, ...parts, list(units)) : false; }

  function home() {
    const site = [...Realm.sites.values()].find(s => s.owner === 0 && s.structure === "TOWN_CENTER");
    if (site) MapView.look(site.x + 1.5, site.y + 1.5);
    return site;
  }

  /** Selects a hero who is on the map, and shows the place. */
  function toHero(id) { const unit = Realm.units.get(id); if (unit) { choose([id]); MapView.look(unit.x, unit.y); } }

  const squadOf = number => Realm.state.squads[number - 1];
  /** Selects a squad. A second time shows its place. */
  function toSquad(number) {
    const squad = squadOf(number), isSame = squad.units.length > 0 && isChosen(squad);
    if (squad.mission) { Missions.open(); return; }
    choose(squad.units);
    const unit = Realm.units.get(squad.units.find(id => Realm.units.get(id)?.hero) ?? squad.units[0]);
    if (unit && isSame) MapView.look(unit.x, unit.y);
  }
  const isChosen = squad => squad.units.length === Realm.selection.size && squad.units.every(id => Realm.selection.has(id));
  async function form(number) {
    const units = chosenUnits().filter(canJoin);
    if (!units.length) { refuse("Select soldiers or a hero first."); return; }
    choose(units.map(u => u.id));
    if (await order("form", number, list(units))) Sound.play("order");
  }
  /** Sends a squad to the hall of heroes. */
  function callHome(squad) {
    const hall = [...Realm.sites.values()].find(s => s.owner === 0 && s.structure === "HERO_HALL" && s.built === 1);
    if (hall) order("move", hall.x + 1.5, hall.y + 4.5, squad.units.join(","));
  }

  function nextIdle() {
    const idle = [...Realm.units.values()].filter(u => u.owner === 0 && u.kind === "VILLAGER" && u.task === "IDLE").sort((a, b) => a.id - b.id);
    const unit = idle.find(u => u.id > lastIdle) ?? idle[0];
    if (!unit) return;
    lastIdle = unit.id; choose([unit.id]); MapView.look(unit.x, unit.y);
  }

  /** Sends the nearest free soldier on foot to a tower. */
  function sendGuard(site) {
    const free = [...Realm.units.values()].filter(u => u.owner === 0 && u.task === "IDLE" && canGuard(u)).sort((a, b) => Math.hypot(a.x - site.x, a.y - site.y) - Math.hypot(b.x - site.x, b.y - site.y));
    if (free.length) order("enter", site.id, free[0].id); else refuse("You have no free soldier on foot.");
  }
  const canGuard = u => Realm.rules.kinds[u.kind].canGuard;
  /** Shows a boss, or the place where it lives. An army that waits for its order stays selected. */
  function toBoss([id, , x, y]) { const unit = Realm.units.get(id); if (!chosenUnits().length) { choose(unit ? [id] : []); Realm.lair = id; Panel.draw(); } MapView.look(unit?.x ?? x, unit?.y ?? y); }

  /** Shows a town. */
  function toTown(owner) { const site = Realm.towns.find(s => s.owner === owner); if (site) MapView.look(site.x + 1.5, site.y + 1.5); }

  async function repeat(count, ...parts) { for (let i = 0; i < count; i++) if (!await order(...parts)) return; }
  async function train(site, kind, count) { for (let i = 0; i < count; i++) if (!await order("train", site.id, kind)) return; }

  function remove() {
    const units = chosenUnits(), site = chosenSite();
    if (units.length) units.forEach(u => order("remove", u.id)); else if (site) order("remove", site.id);
  }

  function place(structure) {
    Realm.isAiming = false; Realm.ghost = Realm.ghost?.structure === structure ? null : { structure };
    if (Realm.ghost && drag?.x != null) moveGhost(drag.x, drag.y); else if (Realm.ghost && mouse) moveGhost(mouse.x, mouse.y);
    Panel.draw();
  }
  function moveGhost(sx, sy) {
    const size = Realm.rules.structures[Realm.ghost.structure].size, [x, y] = MapView.toMap(sx, sy);
    Realm.ghost.x = Math.round(x - size / 2); Realm.ghost.y = Math.round(y - size / 2);
    const { structure } = Realm.ghost;
    if (!["WALL", "GATE", "WATCH_TOWER", "OIL_CAULDRON"].includes(structure)) return;
    // A wall holds on to towers first. A gate or a tower goes into a wall that is already there.
    let best = null, least = structure === "WALL" ? GLUE : 1;
    for (const site of Realm.walls.values()) {
      if (site.owner !== 0 || structure !== "WALL" && site.structure !== "WALL") continue;
      const gap = Math.hypot(site.x + .5 - x, site.y + .5 - y) - (structure === "WALL" && site.structure === "WATCH_TOWER" ? .8 : 0);
      if (gap < least) { least = gap; best = site; }
    }
    if (best) { Realm.ghost.x = best.x; Realm.ghost.y = best.y; }
  }
  /** The end of a line. With a drag the next wall can start everywhere, and with two clicks it starts where this one ended. */
  async function endWall(isDrag) {
    const { from, x, y, structure } = Realm.ghost, builders = chosenUnits().filter(u => u.kind === "VILLAGER");
    Realm.ghost.from = isDrag ? null : [x, y];
    if (await order("wall", ...from, x, y, list(builders), structure)) Sound.play("order");
  }
  /** The mouse is free at once. If the server refuses the place, the building is on the mouse again. */
  async function build(isMore) {
    const ghost = Realm.ghost, builders = chosenUnits().filter(u => u.kind === "VILLAGER");
    if (!isMore) { Realm.ghost = null; Panel.draw(); }
    if (await order("build", ghost.structure, ghost.x, ghost.y, list(builders))) Sound.play("order");
    else if (!isMore && !Realm.ghost && builders.every(u => Realm.selection.has(u.id))) { Realm.ghost = ghost; Panel.draw(); }
  }

  /** A group goes into a dungeon. */
  async function explore(node, ids) {
    const units = ids.map(id => Realm.units.get(id)).filter(Boolean);
    if (!units.some(u => u.hero)) { refuse("A hero must lead the way into a dungeon."); return; }
    if (await order("explore", node.id, list(units))) { MapView.mark(node.x + .5, node.y + .5, "move"); Sound.play("order"); }
  }

  /** The right button: the thing below the mouse decides what the order is. */
  function direct(sx, sy) {
    if (Realm.ghost?.from) { Realm.ghost.from = null; return; }
    if (Realm.ghost || Realm.isAiming) { Realm.ghost = null; Realm.isAiming = false; Panel.draw(); return; }
    const units = chosenUnits(), site = chosenSite(), [x, y] = MapView.toMap(sx, sy);
    const thing = MapView.pick(sx, sy, t => !Realm.selection.has(t.id));
    if (!units.length) {
      if (!site || site.built < 1) return;
      const isWork = thing?.growth && Realm.rules.growths[thing.growth].stuff >= 0 || thing?.structure === "FARM" && thing.built === 1;
      const at = thing?.growth ? [thing.x + .5, thing.y + .5] : [x, y];
      order("rally", site.id, at[0].toFixed(2), at[1].toFixed(2), isWork ? thing.id : 0); MapView.mark(...at, "move"); Sound.play("order");
      return;
    }
    if (thing?.growth && Realm.denOf(thing)) {
      explore(thing, units.map(u => u.id));
      return;
    }
    if (thing?.growth === "CHEST") {
      const heroes = units.filter(u => u.hero);
      if (!heroes.length) { refuse("Only a hero can open a chest."); return; }
      order("move", thing.x + .5, thing.y + .5, list(heroes.slice(0, 1))); MapView.mark(thing.x + .5, thing.y + .5, "move"); Sound.play("order");
      return;
    }
    const workers = units.filter(u => ruleOf(u).isWorker), others = units.filter(u => !ruleOf(u).isWorker), traders = units.filter(u => ruleOf(u).isTrader);
    const isEnemy = thing && thing.owner !== undefined && Realm.isEnemy(0, thing.owner);
    const middle = thing?.structure ? Realm.rules.structures[thing.structure].size / 2 : 0;
    // Traders go to the building of another town. At war the server tells why not.
    if (thing?.structure && traders.length && (thing.owner > 0 || traders.some(u => u.amount > 0))) {
      if (traders.length === units.length || !isEnemy) { order("route", thing.id, list(traders)); MapView.mark(thing.x + middle, thing.y + middle, "move"); Sound.play("order"); return; }
    }
    // Soldiers go with an own trader.
    if (thing?.kind && thing.owner === 0 && ruleOf(thing).isTrader && units.some(isSoldier)) { order("escort", thing.id, list(units.filter(isSoldier))); MapView.mark(thing.x, thing.y, "move"); Sound.play("order"); return; }
    Sound.play("order");
    if (isEnemy) {
      const isDeer = thing.kind === "DEER", hunters = isDeer ? units.filter(u => u.kind === "VILLAGER") : units;
      if (hunters.length) { order("attack", thing.id, list(hunters)); const s = Realm.rules.structures[thing.structure]?.size ?? 0; MapView.mark(thing.x + s / 2, thing.y + s / 2, "attack"); return; }
    }
    const guards = thing?.structure && thing.built === 1 && Realm.rules.structures[thing.structure].guards ? units.filter(canGuard) : [];
    if (guards.length && !isEnemy) { order("enter", thing.id, list(guards)); MapView.mark(thing.x + .5, thing.y + .5, "move"); return; }
    if (!isEnemy && thing && !(thing.owner > 0) && workers.length) {
      let name = null;
      if (thing.growth || thing.structure === "FARM" && thing.built === 1) name = "gather";
      else if (thing.structure && thing.built < 1) name = "help";
      else if (thing.structure && workers.some(w => w.amount > 0 && Realm.rules.structures[thing.structure].takes.includes(w.load))) name = "deliver";
      else if (thing.structure && thing.hp < Realm.hpOf(thing)) name = "help";
      if (name) {
        const s = thing.structure ? Realm.rules.structures[thing.structure].size : 1;
        order(name, thing.id, list(workers)); MapView.mark(thing.x + s / 2, thing.y + s / 2, "move");
        if (others.length) order("move", x.toFixed(2), y.toFixed(2), list(others));
        return;
      }
    }
    order("move", x.toFixed(2), y.toFixed(2), list(units)); MapView.mark(x, y, "move");
  }

  function click(sx, sy, isMore) {
    const now = performance.now(), thing = MapView.pick(sx, sy), isTwice = now - lastClick.at < 350 && lastClick.id === thing?.id;
    lastClick = { at: now, id: thing?.id };
    if (!thing) { if (!isMore) choose([]); return; }
    Sound.play("select");
    if (thing.kind && thing.owner === 0) {
      if (isTwice) { choose(MapView.inBox(0, 0, innerWidth, innerHeight).filter(u => u.kind === thing.kind && !Realm.isTame(u)).map(u => u.id)); return; }
      if (isMore) { const ids = new Set(chosenUnits().map(u => u.id)); ids.has(thing.id) ? ids.delete(thing.id) : ids.add(thing.id); choose(ids); return; }
    }
    choose([thing.id]);
  }

  // --- Mouse

  let mouse = null;
  canvas.addEventListener("pointerdown", e => {
    if (!Realm.state) return;
    canvas.focus({ preventScroll: true });
    if (e.button === 1) { e.preventDefault(); drag = { type: "pan", x: e.clientX, y: e.clientY }; canvas.setPointerCapture(e.pointerId); return; }
    // The right button moves the map if the mouse moves, and gives an order if it does not.
    if (e.button === 2 || e.ctrlKey) { drag = { type: "order", x: e.clientX, y: e.clientY }; canvas.setPointerCapture(e.pointerId); return; }
    if (e.button !== 0) return;
    if (Realm.isLine(Realm.ghost?.structure)) {
      moveGhost(e.clientX, e.clientY);
      const isStart = !Realm.ghost.from; if (isStart) Realm.ghost.from = [Realm.ghost.x, Realm.ghost.y];
      drag = { type: "wall", isStart, x: e.clientX, y: e.clientY }; canvas.setPointerCapture(e.pointerId); return;
    }
    if (Realm.ghost) { moveGhost(e.clientX, e.clientY); build(e.shiftKey); return; }
    if (Realm.isAiming) { march(e.clientX, e.clientY, e.shiftKey); return; }
    drag = { type: "box", startX: e.clientX, startY: e.clientY, x: e.clientX, y: e.clientY }; canvas.setPointerCapture(e.pointerId);
  });
  canvas.addEventListener("pointermove", e => {
    mouse = { x: e.clientX, y: e.clientY };
    if (Realm.ghost) moveGhost(e.clientX, e.clientY);
    if (!drag) return;
    if (drag.type === "order") { if (Math.hypot(e.clientX - drag.x, e.clientY - drag.y) <= DRAG) return; drag.type = "pan"; canvas.classList.add("moving"); }
    if (drag.type === "pan") MapView.pan(drag.x - e.clientX, drag.y - e.clientY);
    drag.x = e.clientX; drag.y = e.clientY;
    if (drag.type !== "box") return;
    const isBox = Math.hypot(drag.x - drag.startX, drag.y - drag.startY) > DRAG; box.hidden = !isBox;
    if (isBox) Object.assign(box.style, { left: `${Math.min(drag.x, drag.startX)}px`, top: `${Math.min(drag.y, drag.startY)}px`, width: `${Math.abs(drag.x - drag.startX)}px`, height: `${Math.abs(drag.y - drag.startY)}px` });
  });
  canvas.addEventListener("pointerup", e => {
    const last = drag; drag = null; canvas.classList.remove("moving");
    if (last?.type === "order") { direct(last.x, last.y); return; }
    if (last?.type === "wall") {
      const from = Realm.ghost?.from;
      // One click is only the start of a line.
      if (from && !(last.isStart && from[0] === Realm.ghost.x && from[1] === Realm.ghost.y)) endWall(last.isStart);
      return;
    }
    if (last?.type !== "box") return;
    if (box.hidden) { click(last.startX, last.startY, e.shiftKey); return; }
    box.hidden = true;
    const units = MapView.inBox(Math.min(last.x, last.startX), Math.min(last.y, last.startY), Math.max(last.x, last.startX), Math.max(last.y, last.startY)).filter(u => !Realm.isTame(u)).map(u => u.id);
    if (units.length) { Sound.play("select"); choose(e.shiftKey ? [...chosenUnits().map(u => u.id), ...units] : units); } else if (!e.shiftKey) choose([]);
  });
  canvas.addEventListener("pointercancel", () => { drag = null; box.hidden = true; canvas.classList.remove("moving"); });
  addEventListener("contextmenu", e => e.preventDefault());
  /** A wheel of a mouse zooms. Two fingers on a trackpad move the map, and a pinch zooms. */
  canvas.addEventListener("wheel", e => {
    e.preventDefault();
    const isWheel = e.deltaMode !== 0 || e.deltaX === 0 && Math.abs(e.wheelDeltaY) >= 120 && Math.abs(e.wheelDeltaY) % 120 === 0;
    if (e.ctrlKey) MapView.zoom(Math.exp(-e.deltaY / 90), e.clientX, e.clientY);
    else if (isWheel) MapView.zoom(e.deltaY < 0 ? 1.15 : 1 / 1.15, e.clientX, e.clientY);
    else MapView.pan(e.deltaX, e.deltaY);
  }, { passive: false });

  let isOnSmall = false;
  const smallPoint = e => { const r = MapView.small.getBoundingClientRect(); return MapView.smallToMap(e.clientX - r.left, e.clientY - r.top); };
  MapView.small.addEventListener("pointerdown", e => {
    if (!Realm.state) return;
    const [x, y] = smallPoint(e);
    if (e.button === 2 || e.ctrlKey) { if (command("move", x.toFixed(2), y.toFixed(2))) MapView.mark(x, y, "move"); return; }
    isOnSmall = true; MapView.small.setPointerCapture(e.pointerId); MapView.look(x, y);
  });
  MapView.small.addEventListener("pointermove", e => { if (isOnSmall) MapView.look(...smallPoint(e)); });
  for (const name of ["pointerup", "pointercancel"]) MapView.small.addEventListener(name, () => { isOnSmall = false; });

  // --- Keys

  addEventListener("keydown", e => {
    if (!Realm.state || e.metaKey) return;
    if (Hall.isOpen) { if (e.key === "Escape" || e.key.toLowerCase() === "y") Hall.close(); return; }
    if (Missions.isOpen) { if (e.key === "Escape" || e.key.toLowerCase() === "m") Missions.close(); return; }
    if (Council.isOpen) { if (e.key === "Escape" || e.key.toLowerCase() === "n") Council.close(); return; }
    if (Dungeon.isOpen) { Dungeon.key(e); return; }
    if (Arena.isOpen) { Arena.key(e); return; }
    if (Merchant.isOpen) { if (e.key === "Escape" || e.key.toLowerCase() === "o") Merchant.close(); return; }
    if (Stable.isOpen) { if (e.key === "Escape" || e.key.toLowerCase() === "l") Stable.close(); return; }
    if (Museum.isOpen) { if (e.key === "Escape" || e.key.toLowerCase() === "i") Museum.close(); return; }
    if (Panel.isMenuOpen) { if (e.key === "Escape") { if (Realm.state.away) order("welcome"); Panel.menu(false); } return; }
    const digit = /^Digit([1-9])$/.exec(e.code)?.[1];
    if (digit >= 1 && digit <= Realm.state.squads.length) { if (e.ctrlKey || e.altKey) { e.preventDefault(); form(digit); } else toSquad(digit); return; }
    if (e.key === "0") { if (!e.repeat) Sky.protect(); return; }
    if (digit) {
      if (e.ctrlKey || e.altKey) { groups[digit] = [...Realm.selection]; e.preventDefault(); }
      else if (groups[digit]) { const ids = groups[digit].filter(id => Realm.units.has(id) || Realm.sites.has(id)); choose(ids); if (e.repeat || performance.now() - (groups.at ?? 0) < 350) { const t = Realm.units.get(ids[0]) ?? Realm.sites.get(ids[0]); if (t) MapView.look(t.x, t.y); } groups.at = performance.now(); }
      return;
    }
    if (e.ctrlKey || e.altKey) return;
    if (e.key.startsWith("Arrow")) { keys.add(e.key); e.preventDefault(); return; }
    if (e.key === "Escape") { if (Realm.ghost?.from) Realm.ghost.from = null; else if (Realm.ghost || Realm.isAiming) { Realm.ghost = null; Realm.isAiming = false; Panel.draw(); } else if (Realm.selection.size) choose([]); else Panel.menu(true); return; }
    if (e.key === "Delete" || e.key === "Backspace") { remove(); return; }
    if (e.key === "+" || e.key === "=") MapView.zoom(1.15);
    else if (e.key === "-") MapView.zoom(1 / 1.15);
    else if (e.key === ".") nextIdle();
    else if (e.repeat) return;
    else if (e.key.toLowerCase() === "p") order("speed", Realm.state.speed ? 0 : 1);
    else if (e.key.toLowerCase() === "k") Sound.toggle();
    else if (e.key.toLowerCase() === "y") Hall.open();
    else if (e.key.toLowerCase() === "m") Missions.open();
    else if (e.key.toLowerCase() === "o") Merchant.open();
    else if (e.key.toLowerCase() === "u") Dungeon.open();
    else if (e.key.toLowerCase() === "l") Stable.open();
    else if (e.key.toLowerCase() === "i") Museum.open();
    else if (e.key.toLowerCase() === "j") { if (Realm.state.towns.length) Arena.open(); }
    else if (e.key.toLowerCase() === "n") { if (Realm.state.towns.length) Council.open(); }
    else if (e.key.toLowerCase() === "h") { const site = home(); if (site) choose([site.id]); }
    else Panel.key(e.key.toUpperCase(), e.shiftKey);
  });
  addEventListener("keyup", e => keys.delete(e.key));
  addEventListener("blur", () => keys.clear());

  // --- Each frame

  function frame(now) {
    // First of all, so an error in one picture never stops the map.
    requestAnimationFrame(frame);
    const seconds = Math.min(.1, (now - before) / 1000); before = now;
    if (Realm.state) {
      const step = 900 * seconds;
      if (keys.size) MapView.pan((keys.has("ArrowRight") - keys.has("ArrowLeft")) * step, (keys.has("ArrowDown") - keys.has("ArrowUp")) * step);
      for (const unit of Realm.units.values()) turn(unit, now, seconds);
      Realm.pings = Realm.pings.filter(p => now - p.at < 2500);
      canvas.classList.toggle("placing", Boolean(Realm.ghost) || Realm.isAiming);
      MapView.draw(now, seconds);
    }
  }

  /** Between two answers of the server a unit continues its way, and it looks at its work. */
  function turn(unit, now, seconds) {
    const t = Math.min(1, (now - unit.from) / (POLL + 25));
    unit.x = unit.fromX + (unit.toX - unit.fromX) * t; unit.y = unit.fromY + (unit.toY - unit.fromY) * t;
    let dx = unit.toX - unit.fromX, dy = unit.toY - unit.fromY;
    if (!unit.isWalking) {
      const target = unit.task === "IDLE" ? null : Realm.nodes.get(unit.target) ?? Realm.units.get(unit.target) ?? Realm.sites.get(unit.target);
      if (!target) return;
      const half = target.structure ? Realm.rules.structures[target.structure].size / 2 : target.growth ? .5 : 0;
      dx = target.x + half - unit.x; dy = target.y + half - unit.y;
    }
    if (Math.hypot(dx, dy) < .02) return;
    const [px, py] = toPlane(dx, dy), wish = Math.atan2(py * 1.6, px), gap = Math.atan2(Math.sin(wish - unit.heading), Math.cos(wish - unit.heading));
    unit.heading = Math.atan2(Math.sin(unit.heading + gap * Math.min(1, seconds * 14)), Math.cos(unit.heading + gap * Math.min(1, seconds * 14)));
  }

  MapView.resize(); poll(); requestAnimationFrame(frame);
  return { order, refuse, choose, explore, chosenUnits, chosenSite, command, train, remove, place, aim, isSoldier, canJoin, nextIdle, toHero, repeat, toSquad, form, callHome, isChosen, sendGuard, toBoss, toTown };
})();
