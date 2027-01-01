"use strict";
/* The view on the map: camera, everything on the ground, the fog and the small map. It reads from Realm (main.js). */
const COLOURS = { 0: "#2f6fd0", 1: "#8b4fc0", 2: "#e3b52e", 3: "#1fa08a", "-1": "#8c3a2c" };
/** The same on the small map, where the land is dark. */
const LIGHTS = { 0: "#9cc4ff", 1: "#cf9cff", 2: "#ffe066", 3: "#58e6cc", "-1": "#ff7a5c" };
/** The cloth of the other towns of a world. Towns with near numbers live near each other, so two neighbours are always different. */
const CLOTHS = [["#dd7f2c", "#efc29a"], ["#5a8d35", "#9acb76"], ["#c84197", "#e5a4cd"], ["#3096a6", "#7dcdd9"], ["#96962c", "#d5d56d"], ["#663875", "#a972bb"], ["#2a6f41", "#59c07b"], ["#cf8195", "#e3b5c1"], ["#a6cc33", "#d2e699"], ["#c0a97c", "#ded2ba"], ["#bb81bb", "#dbbddb"], ["#81bbad", "#bddbd4"]];
const colourOf = owner => COLOURS[owner] ?? CLOTHS[(owner - 4) % CLOTHS.length][0];
const lightOf = owner => LIGHTS[owner] ?? CLOTHS[(owner - 4) % CLOTHS.length][1];

const MapView = (() => {
  const canvas = document.getElementById("map"), g = canvas.getContext("2d");
  const camera = { x: 0, y: 0, zoom: 1.25 };
  /** The fog is this many tiles larger than the map, because trees at the edge stand above it. */
  const EDGE = 4;
  const MIN_ZOOM = .55, MAX_ZOOM = 2.6;
  /** Height of the floor on top of a watch tower. */
  const TOWER = 80;
  const TOOLS = { TREE: "axe", GOLD: "pick", STONE: "pick", BERRIES: "", MEAT: "", FISH: "" };
  let width = 0, height = 0, ratio = 1, fog, fogG, fogImage, fogArea, dim, marks = [], fogTime = 0;

  /** The next picture has the new size. */
  function resize() { width = 0; }
  /** The new size at once. */
  function fit() {
    ratio = Math.min(2, devicePixelRatio || 1); width = canvas.clientWidth; height = canvas.clientHeight;
    canvas.width = width * ratio; canvas.height = height * ratio;
    SmallMap.resize(ratio);
  }

  function start() {
    Ground.start(Realm.rules, Realm.shift);
    fog = document.createElement("canvas"); fogG = fog.getContext("2d");
    marks = []; measure();
  }
  function measure() {
    const n = Realm.rules.size;
    dim = new Float32Array(n * n).fill(1); fogArea = null; fogTime = 1;
    SmallMap.measure();
  }
  /** The map has more land. The player sees the same place as before. */
  function stretch(dx, dy) {
    Ground.stretch(Realm.rules, Realm.shift);
    const [px, py] = toPlane(dx, dy); camera.x += px; camera.y += py;
    for (const m of marks) { m.x += dx; m.y += dy; }
    ward.circle = null;
    measure();
  }

  const toScreen = (x, y) => { const [px, py] = toPlane(x, y); return [(px - camera.x) * camera.zoom + width / 2, (py - camera.y) * camera.zoom + height / 2]; };
  const toMap = (sx, sy) => toTile((sx - width / 2) / camera.zoom + camera.x, (sy - height / 2) / camera.zoom + camera.y);
  /** Puts a place in the middle of the screen. */
  function look(x, y) { [camera.x, camera.y] = toPlane(x, y); clamp(); }
  function pan(dx, dy) { camera.x += dx / camera.zoom; camera.y += dy / camera.zoom; clamp(); }
  function clamp() {
    const n = Realm.rules?.size ?? 240;
    let [x, y] = toTile(camera.x, camera.y);
    x = Math.max(0, Math.min(n, x)); y = Math.max(0, Math.min(n, y));
    [camera.x, camera.y] = toPlane(x, y);
  }
  /** Moves the camera by tiles. */
  function slide(dx, dy) { const [px, py] = toPlane(dx, dy); camera.x += px; camera.y += py; clamp(); }
  function zoom(factor, sx = width / 2, sy = height / 2) {
    const before = camera.zoom;
    camera.zoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, before * factor));
    camera.x += (sx - width / 2) * (1 / before - 1 / camera.zoom); camera.y += (sy - height / 2) * (1 / before - 1 / camera.zoom);
    clamp();
  }

  /** 1 in the middle of the view, 0 outside. A view from far above is quieter. */
  function nearness(x, y) { const [sx, sy] = toScreen(x, y); return Math.max(0, 1 - Math.hypot((sx - width / 2) / width, (sy - height / 2) / height) * 1.3); }

  /** A sound at a place of the map. In a pause the picture moves, but nobody makes a noise. */
  function noise(name, x, y) { if (Realm.state.speed) Sound.hit(name, nearness(x, y) * Math.min(1, .35 + camera.zoom * .6), (toScreen(x, y)[0] - width / 2) / width * 2); }

  function picture(p, x, y) { g.drawImage(p.canvas, x + p.x, y + p.y, p.width, p.height); }

  function drawSite(site, now) {
    const rule = Realm.rules.structures[site.structure], [x, y] = toPlane(site.x, site.y), p = siteArt(site);
    if (site.built < 1 && rule.isBarrier) {
      // A wall grows out of the ground, and before that the player sees where it will be.
      const shown = 14 + (p.extra.height + 8) * site.built;
      g.globalAlpha = .4; picture(p, x, y); g.globalAlpha = 1;
      if (site.built > 0) { g.save(); g.beginPath(); g.rect(x - 60, y + 34 - shown, 120, shown + 6); g.clip(); picture(p, x, y); g.restore(); }
      return;
    }
    if (site.built < 1) {
      drawWork(site, p, rule.size, x, y);
      return;
    }
    picture(p, x, y);
    const { flags = [], smoke = [], sails, fire = [] } = p.extra;
    flags.forEach(([fx, fy], i) => flag(x + fx, y + fy, Conquest.flagOf(site), now + i * 700 + site.id * 130));
    for (const [sx, sy] of smoke) puff(x + sx, y + sy, now + site.id * 977);
    for (const [fx, fy] of fire) flame(x + fx, y + fy, now);
    if (p.extra.turn) drawBow(site, x + p.extra.turn[0], y + p.extra.turn[1], now);
    if (sails) drawSails(x + sails[0], y + sails[1], now);
    if (rule.guards && site.guards) drawGuards(site, x, y + 16 - TOWER, now);
    if (site.hp < Realm.hpOf(site) * .5) flame(x, y + rule.size * 14 - 20, now + site.id);
  }

  const isHouse = shot => !shot.by || Boolean(Realm.rules.structures[shot.by]);
  /** The large bow of a ballista tower looks at its last target. */
  function drawBow(site, x, y, now) {
    const [cx, cy] = [site.x + 1, site.y + 1]; let shot = null;
    for (const s of Realm.shots.values()) if (isHouse(s) && Math.abs(s.fromX - cx) < .1 && Math.abs(s.fromY - cy) < .1 && (!shot || s.at > shot.at)) shot = s;
    if (shot) { const [dx, dy] = toPlane(shot.toX - cx, shot.toY - cy); turns[site.id] = Math.atan2(dy, dx); }
    Art.bow(g, x, y, turns[site.id] ?? .5, shot ? Math.max(0, 1 - (now - shot.at) / 500) : 0);
  }
  const turns = {};

  /** The guards stand on top of their tower and look at what they shoot at. */
  function drawGuards(site, x, y, now) {
    const [cx, cy] = [site.x + .5, site.y + .5];
    let shot = null;
    for (const s of Realm.shots.values()) if (isHouse(s) && Math.abs(s.fromX - cx) < .1 && Math.abs(s.fromY - cy) < .1 && now - s.at < 900 && (!shot || s.at > shot.at)) shot = s;
    let heading = .6 + Math.sin(now / 4000 + site.id) * 2;
    if (shot) { const [dx, dy] = toPlane(shot.toX - cx, shot.toY - cy); heading = Math.atan2(dy * 1.6, dx); }
    [[0, -4], [-8, 2], [8, 2]].slice(0, site.guards.length).forEach(([dx, dy], i) => {
      g.save(); g.translate(x + dx, y + dy); g.scale(.86, .86);
      Figures.draw(g, { kind: site.guards[i][1], colour: colourOf(site.owner), heading, step: null, act: shot ? Math.min(.99, (now - shot.at) / 900) : null, tool: "bow", load: null });
      g.restore();
    });
  }

  /** The building grows out of its ground, between poles. */
  function drawWork(site, p, size, x, y) {
    const corner = (u, v, z = 0) => { const [a, b] = Art.at(u, v, z); return [x + a, y + b]; }, tall = Math.min(70, p.extra.height * .6);
    g.fillStyle = "rgb(128 102 66 / .75)"; trace([corner(0, 0), corner(size, 0), corner(size, size), corner(0, size)]); g.fill();
    g.strokeStyle = "#5e4328"; g.lineWidth = 1.4; g.stroke();
    if (site.built > .02) {
      const full = p.extra.height + size * 32, shown = full * Math.min(1, .12 + site.built * .9);
      g.save(); g.beginPath(); g.rect(x - size * 32 - 40, y + size * 32 - shown, size * 64 + 80, shown + 20); g.clip(); picture(p, x, y); g.restore();
    }
    if (p.extra.isFlat) return;
    g.lineWidth = 1.8; g.lineCap = "round";
    for (const [u, v] of [[0, size], [size, size], [size, 0], [size / 2, size], [size, size / 2]]) {
      const [a, b] = corner(u, v), top = corner(u, v, tall); g.strokeStyle = "#7d5a36"; g.beginPath(); g.moveTo(a, b); g.lineTo(top[0], top[1]); g.stroke();
    }
    g.lineWidth = 1.2; g.strokeStyle = "#96704a";
    for (const z of [tall * .45, tall * .9]) { const [a, b, c] = [corner(0, size, z), corner(size, size, z), corner(size, 0, z)]; g.beginPath(); g.moveTo(...a); g.lineTo(...b); g.lineTo(...c); g.stroke(); }
  }

  function trace(points) { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); }

  function flag(x, y, colour, now) {
    g.strokeStyle = "#4a3320"; g.lineWidth = 1.5; g.beginPath(); g.moveTo(x, y + 6); g.lineTo(x, y - 16); g.stroke();
    const wave = i => Math.sin(now / 260 - i * 1.1) * i * .55;
    g.fillStyle = colour; g.beginPath(); g.moveTo(x, y - 16);
    for (let i = 1; i <= 5; i++) g.lineTo(x + i * 3, y - 16 + wave(i) + i * .3);
    for (let i = 5; i >= 0; i--) g.lineTo(x + i * 3 - (i === 5 ? 2.4 : 0), y - 8.4 + wave(i) - i * .3 + (i === 5 ? -2.6 : 0));
    g.closePath(); g.fill(); g.strokeStyle = "rgb(0 0 0 / .25)"; g.lineWidth = .5; g.stroke();
  }

  function puff(x, y, now) {
    for (let i = 0; i < 5; i++) {
      const t = (now / 3800 + i / 5) % 1;
      g.fillStyle = `rgb(214 208 196 / ${.26 * Math.sin(t * 3.14)})`; g.beginPath(); g.arc(x + t * 16 + Math.sin(t * 6 + i) * 2, y - t * 30, 2 + t * 6, 0, 7); g.fill();
    }
  }

  function flame(x, y, now) {
    for (const [w, tall, colour] of [[3.6, 12, "#d8521e"], [2.4, 8.4, "#f2a02c"], [1.3, 5, "#fde68a"]]) {
      const sway = Math.sin(now / 90 + w) * 1.4, up = tall * (.85 + Math.sin(now / 70 + w * 3) * .15);
      g.fillStyle = colour; g.beginPath(); g.moveTo(x - w, y); g.quadraticCurveTo(x - w, y - up * .5, x + sway, y - up); g.quadraticCurveTo(x + w, y - up * .5, x + w, y); g.closePath(); g.fill();
    }
  }

  function drawSails(x, y, now) {
    g.save(); g.translate(x, y); g.transform(1, .5, 0, 1, 0, 0); g.rotate(now / 2600);
    for (let i = 0; i < 4; i++) {
      g.rotate(Math.PI / 2);
      g.fillStyle = "#e6d9b8"; g.fillRect(1.6, -33, 8, 27); g.strokeStyle = "#7d5a36"; g.lineWidth = .7;
      for (let k = 0; k <= 5; k++) { g.beginPath(); g.moveTo(1.6, -33 + k * 5.4); g.lineTo(9.6, -33 + k * 5.4); g.stroke(); }
      g.lineWidth = 1.8; g.strokeStyle = "#5a3f26"; g.beginPath(); g.moveTo(0, 0); g.lineTo(0, -34); g.stroke();
    }
    g.fillStyle = "#4a3320"; g.beginPath(); g.arc(0, 0, 3, 0, 7); g.fill();
    g.restore();
  }

  /** What the hands of a unit do now. */
  function handwork(unit, now) {
    if (unit.isWalking || Tale.isInBed(unit.id)) return null;
    const spot = unit.hero && unit.owner === 0 && unit.task !== "FIGHT" && Realm.state.hunt?.spot;
    if (spot && Math.hypot(unit.x - spot[0], unit.y - spot[1]) <= 1.6) return { act: ((now + unit.id * 371) % 950) / 950, tool: "hoe", sound: "dig" };
    const beat = ms => ((now + unit.id * 371) % ms) / ms;
    if (unit.task === "GATHER") {
      const node = Realm.nodes.get(unit.target);
      if (!node) return Realm.sites.has(unit.target) ? { act: beat(1300), tool: "hoe", sound: null } : null;
      return { act: beat(node.growth === "FISH" ? 2600 : node.growth === "BERRIES" || node.growth === "MEAT" ? 1500 : 1100), tool: TOOLS[node.growth], sound: { TREE: "chop", GOLD: "pick", STONE: "pick" }[node.growth] };
    }
    if (unit.task === "BUILD") return { act: beat(800), tool: "hammer", sound: "hammer" };
    if (unit.task === "FIGHT") return { act: beat(1700), tool: unit.kind === "VILLAGER" ? "axe" : undefined, sound: reachOf(unit) > 0 ? null : blowOf(unit) };
    return null;
  }

  /** Teeth and clubs sound different from a blade, and a blade on a wall different from one on a shield. */
  const BEASTS = new Set(["IMP", "GOREHORN", "WOLF", "BOAR", "BEAR", "SPIDER", "TROLL", "TOAD", "OGRE", "CYCLOPS", "GHOUL", "TAME_WOLF", "FALCON", "TAME_BEAR", "WHITE_STAG", "GRIFFIN"]);
  const blowOf = unit => isBoss(unit) || unit.kind === "REAVER" ? "stomp" : BEASTS.has(unit.kind) ? "thump" : isMachine(unit) || Realm.sites.has(unit.target) ? "smash" : BEASTS.has(Realm.units.get(unit.target)?.kind) || Realm.units.get(unit.target)?.kind === "DEER" ? "thump" : "clash";
  const isRider = unit => Figures.RIDERS.has(unit.kind), isMachine = unit => Figures.MACHINES.has(unit.kind);
  const reachOf = unit => unit.hero ? Realm.rules.heroes[unit.hero].reach : Realm.rules.kinds[unit.kind].reach;
  const isBoss = unit => Boolean(Realm.rules.bosses[unit.kind]);
  const tallOf = unit => Figures.BODIES[unit.kind]?.tall ?? (isRider(unit) ? 42 : unit.hero ? 41 : 33);
  function drawUnit(unit, now) {
    const [x, y] = toPlane(unit.x, unit.y), work = handwork(unit, now), isHorse = isRider(unit), beat = isHorse ? 420 : isMachine(unit) ? 1500 : tallOf(unit) > 48 ? 1000 : 640;
    if (work?.sound && work.act >= .78 && (unit.lastAct ?? 1) < .78) noise(work.sound, unit.x, unit.y);
    unit.lastAct = work?.act;
    g.save(); g.translate(x, y);
    Figures.draw(g, { id: unit.id, kind: unit.kind, stage: unit.stage, hero: unit.hero, glow: unit.hero && Realm.rules.heroes[unit.hero].rarity, colour: colourOf(unit.owner), heading: unit.heading, step: unit.isWalking ? ((now + unit.id * 97) / beat) % 1 : null, act: work?.act ?? null, tool: work?.tool, load: unit.amount > 0 ? unit.load : null, heads: Voyage.heads(unit) });
    g.restore(); Tale.mark(g, unit, x, y, now);
  }

  /** The own things, the ones of a friend, and the ones of an enemy. */
  const ringOf = owner => owner === 0 ? "#f4ead0" : Realm.isEnemy(0, owner) ? "#e0604a" : "#a5dc7c";
  function ring(x, y, r, colour) { g.strokeStyle = colour; g.lineWidth = 1.5; g.beginPath(); g.ellipse(x, y, r, r / 2, 0, 0, 7); g.stroke(); }
  function bar(x, y, w, part) {
    g.fillStyle = "rgb(12 8 4 / .8)"; g.fillRect(x - w / 2 - 1, y - 1, w + 2, 4.4);
    g.fillStyle = part > .6 ? "#6fbf44" : part > .3 ? "#e0b03a" : "#d0452f"; g.fillRect(x - w / 2, y, w * Math.max(0, Math.min(1, part)), 2.4);
  }

  function draw(now, seconds) {
    if (!width) fit();
    g.setTransform(ratio, 0, 0, ratio, 0, 0); g.fillStyle = "#0b0906"; g.fillRect(0, 0, width, height);
    const z = camera.zoom;
    g.setTransform(ratio * z, 0, 0, ratio * z, ratio * (width / 2 - camera.x * z), ratio * (height / 2 - camera.y * z));
    const view = { left: camera.x - width / 2 / z, right: camera.x + width / 2 / z, top: camera.y - height / 2 / z, bottom: camera.y + height / 2 / z };
    if (Ground.turn(Realm.state.season.id, Realm.state.season.isFrozen)) SmallMap.renew();
    Ground.draw(g, view); Ground.glitter(g, view, now); Gloom.ground(g, toPlane, view); drawHunt(now); wardGround(now, seconds); Tale.ground(g, toPlane, now); Spells.ground(g, toPlane, now);
    const isNear = (px, py, margin) => px > view.left - margin && px < view.right + margin && py > view.top - margin && py < view.bottom + margin + 60; Ornaments.ground(g, isNear, now);

    // Rings are on the ground, below everything that stands.
    for (const id of Realm.selection) {
      const unit = Realm.units.get(id), site = Realm.sites.get(id), node = Realm.nodes.get(id);
      if (unit) { const [x, y] = toPlane(unit.x, unit.y); ring(x, y, Figures.BODIES[unit.kind]?.wide ?? (isMachine(unit) ? 22 : isRider(unit) || unit.hero ? 15 : 10), ringOf(unit.owner)); }
      if (node) { const [x, y] = toPlane(node.x + .5, node.y + .5); ring(x, y, 24, "#f0cf62"); }
      if (site) {
        const s = Realm.rules.structures[site.structure].size, e = .08;
        trace([[site.x - e, site.y - e], [site.x + s + e, site.y - e], [site.x + s + e, site.y + s + e], [site.x - e, site.y + s + e]].map(([a, b]) => toPlane(a, b)));
        g.strokeStyle = ringOf(site.owner); g.lineWidth = 1.6; g.stroke();
        if (site.built === 1) reachRing(site.structure, site.x, site.y, !Realm.isEnemy(0, site.owner));
      }
    }

    // Everything that stands, from the back to the front. Fields are flat, so they come first.
    const things = [];
    for (const site of Realm.sites.values()) {
      const s = Realm.rules.structures[site.structure].size, [x, y] = toPlane(site.x + s / 2, site.y + s / 2);
      if (isNear(x, y, s > 5 ? 480 : s * 32 + 90)) things.push([site.structure === "FARM" ? -1e6 + site.x + site.y : site.x + site.y + s, 0, site]);
    }
    nodesIn(view.left - 70, view.right + 70, view.top - 50, view.bottom + 110, node => things.push([node.x + node.y + 1, 1, node]));
    for (const unit of Realm.units.values()) if (isNear(...toPlane(unit.x, unit.y), 30)) things.push([unit.x + unit.y, 2, unit]);
    things.push(...Deals.things(isNear), ...StoryLand.things(isNear), ...Ornaments.things(isNear), ...Toys.things(isNear), ...Jubilee.things());
    things.sort((a, b) => a[0] - b[0]);
    drawFallen(now);
    for (const [, type, thing] of things) {
      if (type === 0) drawSite(thing, now);
      else if (type === 1) { picture(nodeArt(thing), ...nodePlace(thing)); if (thing.growth === "FISH") leap(thing, now); }
      else if (type === 3) (thing.prop ? StoryLand : thing.charm ? Ornaments : thing.stall ? Deals : Toys).stand(g, thing);
      else drawUnit(thing, now);
    }
    drawArrows(now); drawDust(now);
    drawFog(seconds);
    wardDome(now); Spells.air(g, toPlane, now); Tale.air(g, toPlane, now); Lurker.air(g, toPlane);
    // In the night of the red moon, there is light at the houses.
    const lamps = Realm.state.siege.isNight ? things.filter(([, type, site]) => type === 0 && site.built === 1 && !["FARM", "SPIKES", "WALL"].includes(site.structure)).map(([, , site]) => { const s = Realm.rules.structures[site.structure].size, [x, y] = toScreen(site.x + s * .85, site.y + s * .85); return [x, y - 10 * z, (46 + s * 30) * z]; }).concat(Ornaments.lamps(isNear, z)) : [];
    Sky.draw(g, width, height, now, seconds, camera, ratio, lamps);
    drawTowns(isNear); drawLairs(now); drawGains(now);

    for (const thing of Realm.units.values()) {
      const isChosen = Realm.selection.has(thing.id), most = thing.maxHp;
      if (thing.hero) drawRank(thing);
      if (isBoss(thing)) { drawBossName(thing); continue; }
      if (!isChosen && (thing.hp >= most || thing.kind === "DEER")) continue;
      const [x, y] = toPlane(thing.x, thing.y); if (isNear(x, y, 20)) bar(x, y - tallOf(thing), thing.hero ? 24 : 18, thing.hp / most);
    }
    for (const site of Realm.sites.values()) {
      const rule = Realm.rules.structures[site.structure], isWork = site.built < 1, [x, y] = toPlane(site.x + rule.size / 2, site.y + rule.size / 2);
      if (rule.guards && site.owner === 0 && !isWork && !site.guards.length && isNear(x, y, 130)) badge("sign:noguard", x, y - 122 + Math.sin(now / 400) * 2, 12);
      if (!isNear(x, y, 100) || !isWork && !Realm.selection.has(site.id) && site.hp >= Realm.hpOf(site)) continue;
      if (Throne.isPlace(site) || rule.isBarrier && isWork && !site.built) continue;
      bar(x, y - Math.min(70, rule.size * 22) - 14, rule.size * 18, isWork ? site.built : site.hp / Realm.hpOf(site));
    }
    Gloom.draw(g, toPlane, isNear, camera.zoom, now);
    Levels.draw(g, toPlane, isNear, camera.zoom, now);
    Banners.fly(g, toPlane, isNear, now);
    Voyage.draw(g, toPlane, isNear, camera.zoom);
    Deals.draw(g, isNear, camera.zoom, now); StoryLand.air(g, isNear, camera.zoom, now); Toys.draw(g, isNear, camera.zoom, now);
    const hunt = Realm.state.hunt; if (hunt?.spot && hunt.dug > 0) { const [x, y] = toPlane(...hunt.spot); bar(x, y + 22, 46, hunt.dug); }
    drawMarks(now); drawGhost(); Ornaments.drawHand(g); drawRally(now);
    SmallMap.draw(now);
  }

  /** Now and then a fish jumps out of the water. */
  function leap(node, now) {
    const t = (now / 5200 + node.id * .37) % 1 * 6; if (t > 1) return;
    const [x, y] = nodePlace(node), px = x - 11 + t * 22, py = y - Math.sin(t * 3.1416) * 15;
    g.save(); g.translate(px, py); g.rotate((t - .5) * 2); g.fillStyle = "#c3d6de"; g.beginPath(); g.ellipse(0, 0, 5, 1.9, 0, 0, 7); g.fill(); g.fillStyle = "#7f9aa8"; g.beginPath(); g.moveTo(-4, 0); g.lineTo(-7.6, -2.6); g.lineTo(-7.6, 2.4); g.closePath(); g.fill(); g.restore();
    g.strokeStyle = `rgb(236 246 246 / ${1 - t})`; g.lineWidth = 1; g.beginPath(); g.ellipse(x - 11, y, 3 + t * 8, 1.4 + t * 3.4, 0, 0, 7); g.stroke();
  }

  /** How far a building shoots. A circle on the ground is an ellipse in the picture. */
  function reachRing(structure, x, y, isOwn = true) {
    const { range, size } = Realm.rules.structures[structure];
    if (!range) return;
    const [cx, cy] = toPlane(x + size / 2, y + size / 2), r = range * 32 * Math.SQRT2;
    g.beginPath(); g.ellipse(cx, cy, r, r / 2, 0, 0, 7); g.fillStyle = isOwn ? "rgb(244 234 208 / .07)" : "rgb(224 96 74 / .1)"; g.fill();
    g.setLineDash([9, 7]); g.strokeStyle = isOwn ? "rgb(244 234 208 / .7)" : "rgb(224 96 74 / .8)"; g.lineWidth = 1.6; g.stroke(); g.setLineDash([]);
  }

  const signs = {};
  function signOf(picture) { if (!signs[picture]) { signs[picture] = document.createElement("canvas"); Pictures.paint(signs[picture], picture); } return signs[picture]; }
  /** A round sign on the map. */
  function badge(picture, x, y, r) {
    g.fillStyle = "rgb(24 15 9 / .88)"; g.strokeStyle = "#d8b25c"; g.lineWidth = r * .1; g.beginPath(); g.arc(x, y, r, 0, 7); g.fill(); g.stroke();
    g.drawImage(signOf(picture), x - r * .74, y - r * .74, r * 1.48, r * 1.48);
  }

  /** The place of each boss that nobody sees now. */
  function drawLairs(now) {
    for (const den of SmallMap.dens()) { const [px, py] = toPlane(den.x + .5, den.y + .5), k = 1 / camera.zoom; if (Realm.nodes.has(den.id)) badge("sign:den", px, py - 74 - 18 * k + Math.sin(now / 700 + den.id) * 2 * k, 15 * k); }
    for (const [id, kind, x, y] of Realm.state.bosses) if (!Realm.units.has(id) && kind !== "GNASH") { const [px, py] = toPlane(x, y), k = 1 / camera.zoom; badge("sign:skull", px, py - 14 * k + Math.sin(now / 600 + id) * 2, 17 * k); }
  }

  /** The name of each town above its center, also from far away. The own town has one when the player chose it. */
  function drawTowns(isNear) {
    const k = 1 / camera.zoom;
    for (const site of Realm.towns) {
      if (!site.owner && !Realm.state.me.name || !isNear(...toPlane(site.x + 2, site.y + 2), 260)) continue;
      const size = Realm.rules.structures.TOWN_CENTER.size, [x, py] = toPlane(site.x + size / 2, site.y + size / 2), y = py - 128 - 16 * k, name = Words.say(`${Realm.rules.names[site.owner]}  ${Realm.state.lords[site.owner][3]}`), pact = Council.townOf(site.owner)?.pact, hasSign = pact && pact !== "WAR";
      g.font = `600 ${15 * k}px Georgia, serif`; g.textAlign = "left"; g.textBaseline = "middle";
      const wide = g.measureText(name).width + (hasSign ? 60 : 34) * k;
      g.fillStyle = "rgb(24 15 9 / .88)"; g.strokeStyle = colourOf(site.owner); g.lineWidth = 1.6 * k; g.beginPath(); g.roundRect(x - wide / 2, y - 13 * k, wide, 26 * k, 4 * k); g.fill(); g.stroke();
      g.fillStyle = colourOf(site.owner); g.fillRect(x - wide / 2 + 9 * k, y - 5.5 * k, 11 * k, 11 * k);
      g.fillStyle = "#f4ead0"; g.fillText(name, x - wide / 2 + 26 * k, y + .5 * k);
      if (hasSign) Conquest.mark(g, signOf(Conquest.signOf(pact)), pact, x + wide / 2 - 27 * k, y - 10 * k, 20 * k, [x, py - 74]);
    }
  }

  function drawBossName(unit) {
    const [x, py] = toPlane(unit.x, unit.y), y = py - tallOf(unit) - 14;
    bar(x, y, Realm.rules.bosses[unit.kind].isTitan ? 130 : 78, unit.hp / unit.maxHp);
    g.font = "600 13px Georgia, serif"; g.textAlign = "center"; g.textBaseline = "alphabetic"; g.lineWidth = 3; g.lineJoin = "round"; g.strokeStyle = "rgb(16 10 6 / .85)"; g.fillStyle = "#ffd9a8";
    const name = Words.say(Realm.rules.kinds[unit.kind].label.split(",")[0]); g.strokeText(name, x, y - 5); g.fillText(name, x, y - 5);
  }

  /** Dust where an enemy came out of the ground. */
  function drawDust(now) {
    Realm.dust = Realm.dust.filter(d => now - d.at < 1100);
    for (const d of Realm.dust) {
      const t = (now - d.at) / 1100, [x, y] = toPlane(d.x, d.y);
      for (let i = 0; i < 8; i++) { const a = i * .785; g.fillStyle = `rgb(150 124 92 / ${.6 * (1 - t)})`; g.beginPath(); g.arc(x + Math.cos(a) * (6 + t * 20), y - 4 - t * 9 + Math.sin(a) * (3 + t * 9), 3 + t * 7, 0, 7); g.fill(); }
    }
  }

  /** The gold for an enemy that fell. */
  function drawGains(now) {
    Realm.gains = Realm.gains.filter(d => now - d.at < 1500);
    g.font = "700 14px Georgia, serif"; g.textAlign = "center"; g.textBaseline = "alphabetic"; g.lineWidth = 3; g.lineJoin = "round";
    for (const d of Realm.gains) {
      const t = (now - d.at) / 1500, [x, y] = toPlane(d.x, d.y); g.globalAlpha = Math.min(1, (1 - t) * 2);
      g.strokeStyle = "rgb(16 10 6 / .85)"; g.fillStyle = d.ink ?? "#ffd873"; g.strokeText(`+${d.gold}`, x, y - 30 - t * 26); g.fillText(`+${d.gold}`, x, y - 30 - t * 26);
    }
    g.globalAlpha = 1;
  }

  /** The level of a hero above its head. */
  function drawRank(unit) {
    const [px, py] = toPlane(unit.x, unit.y), x = px, y = py - tallOf(unit) - 8;
    g.fillStyle = colourOf(unit.owner); g.strokeStyle = "#f0cc6a"; g.lineWidth = 1.2; g.beginPath(); g.arc(x, y, 6.2, 0, 7); g.fill(); g.stroke();
    g.fillStyle = unit.owner === 2 ? "#21160c" : "#fff"; g.font = "700 8px system-ui, sans-serif"; g.textAlign = "center"; g.textBaseline = "middle"; g.fillText(unit.level, x, y + .5);
  }

  /** All known nodes in a part of the plane. A large map has many more, so nothing looks at all of them. */
  function nodesIn(left, right, top, bottom, use) {
    const n = Realm.rules.size;
    for (let sum = Math.max(0, Math.floor(top / 16) - 1); sum <= Math.min(2 * n - 2, bottom / 16); sum++) {
      let gap = Math.max(-sum, sum - 2 * n + 2, Math.floor(left / 32));
      if ((gap + sum) % 2) gap++;
      for (const last = Math.min(sum, 2 * n - 2 - sum, right / 32); gap <= last; gap += 2) {
        const node = Realm.nodeAt((sum + gap) / 2, (sum - gap) / 2);
        if (node) use(node);
      }
    }
  }

  function drawFallen(now) {
    for (const f of Realm.fallen.values()) {
      const t = (now - f.at) / 4500;
      if (t > 1) { Realm.fallen.delete(f.id); continue; }
      const [x, y] = toPlane(f.x, f.y);
      if (Figures.SHIPS.has(f.kind)) { sink(f, x, y, t); continue; }
      g.save(); g.globalAlpha = Math.min(1, (1 - t) * 1.6); g.translate(x, y); g.rotate(Math.min(1, t * 9) * (f.heading > 1.6 || f.heading < -1.6 ? -1.45 : 1.45));
      Figures.draw(g, { kind: f.kind, hero: f.hero, colour: colourOf(f.owner), heading: f.heading, step: null, act: null, load: null });
      g.restore();
    }
  }

  /** A ship goes down with its bow in the air. */
  function sink(f, x, y, t) {
    const { tall, wide } = Figures.BODIES[f.kind];
    g.save(); g.beginPath(); g.rect(x - wide * 2, y - tall * 2, wide * 4, tall * 2 + 4); g.clip(); g.translate(x, y + t * tall * 1.1); g.rotate((Math.cos(f.heading) < 0 ? 1 : -1) * Math.min(.5, t * 1.4));
    Figures.draw(g, { id: f.id, kind: f.kind, colour: colourOf(f.owner), heading: f.heading, step: null, act: null, load: null }); g.restore();
    for (let i = 0; i < 6; i++) { const q = (t * 3 + i / 6) % 1; g.strokeStyle = `rgb(236 246 246 / ${(1 - q) * (1 - t)})`; g.lineWidth = 1.2; g.beginPath(); g.ellipse(x + Math.sin(i * 2.4) * wide * .6, y + Math.cos(i * 1.7) * 5, 3 + q * 9, 1.4 + q * 4, 0, 0, 7); g.stroke(); }
  }

  const SHOTS = { GUNNER: "gun", CANNON: "boom", GALLEON: "boom", CATAPULT: "fling", DRAGON: "fire", HYDRA: "fire", STONE_GIANT: "stomp", TREANT: "stomp", COLOSSUS: "stomp", OGRE_KING: "stomp", SLUDGE: "stomp", GAZER: "ray", DRAKE: "fire", EMBERWING: "fire", ASH_PRIEST: "ray", GNASH: "stomp", BLACK_TOWER: "fire", OIL_CAULDRON: "oil", BALLISTA: "bolt", GRUMBLER: "burp", TALLOW: "fire", TALLOW_LAST: "fire", LAMPBLACK: "wings", GRABB: "stomp", REGENT: "great", LONG_THREAD: "stomp" };
  const shake = (ax, ay, bx, by, t) => quake(bx, by, t);
  /** Shots that are no arrows and no balls. */
  const BLASTS = { DRAGON: (...way) => breathe(...way, false), HYDRA: (...way) => breathe(...way, true), GAZER: (...way) => Monsters.ray(g, ...way), EMBERWING: (...way) => Monsters.fire(g, ...way), ASH_PRIEST: (...way) => Monsters.hex(g, ...way), BLACK_TOWER: (...way) => Gloom.rain(g, ...way), GNASH: (...way) => shake(...way), OIL_CAULDRON: pour, STONE_GIANT: shake, TREANT: shake, COLOSSUS: shake, OGRE_KING: shake, SLUDGE: shake, GRUMBLER: (...way) => Companions.burp(g, ...way), TALLOW: (...way) => StoryFoes.wax(g, ...way), TALLOW_LAST: (...way) => StoryFoes.wax(g, ...way), LAMPBLACK: (...way) => StoryFoes.soot(g, ...way), GRABB: shake, REGENT: shake, LONG_THREAD: shake };
  function drawArrows(now) {
    for (const s of Realm.shots.values()) {
      const t = (now - s.at) / 380;
      if (t < 0 || t > 1.4) { if (t > 1.4) Realm.shots.delete(s.key); continue; }
      if (!s.isHeard) { s.isHeard = true; noise(SHOTS[s.by] ?? "arrow", s.fromX, s.fromY); }
      const [ax, ay] = toPlane(s.fromX, s.fromY), [bx, by] = toPlane(s.toX, s.toY), k = Math.min(1, t);
      const isBall = ["CATAPULT", "CANNON", "GALLEON"].includes(s.by), isShot = ["GUNNER", "CANNON", "GALLEON"].includes(s.by), isStorm = s.by === "HERO";
      if (BLASTS[s.by]) { BLASTS[s.by](ax, ay, bx, by, t); continue; }
      if (s.by === "DRAKE") { g.save(); g.translate(ax, ay); g.scale(.55, .55); breathe(0, 0, (bx - ax) / .55, (by - ay) / .55, t, false); g.restore(); continue; }
      if (isShot && t < .5) { g.fillStyle = `rgb(214 208 196 / ${.5 - t})`; g.beginPath(); g.arc(ax + (bx - ax) * .05, ay - 18 - t * 8, 4 + t * 12, 0, 7); g.fill(); }
      const isBolt = s.by === "BALLISTA", arc = s.by === "CATAPULT" ? 60 : isShot ? 3 : isBolt ? 9 : 22;
      const from = ay - (isHouse(s) ? TOWER : 17), to = by - 11 - (s.lift ??= Tale.lift(s.toX, s.toY));
      const place = q => [ax + (bx - ax) * q, from + (to - from) * q - Math.sin(q * 3.1416) * arc];
      const [x, y] = place(k), [px, py] = place(Math.max(0, k - .09));
      if (isBall || isShot) {
        const r = s.by === "CATAPULT" ? 3.4 : isBall ? 2.8 : 1.3;
        if (t <= 1) { g.fillStyle = s.by === "CATAPULT" ? "#8b8a84" : "#2a2c30"; g.beginPath(); g.arc(x, y, r, 0, 7); g.fill(); }
        else if (isBall) { g.fillStyle = `rgb(150 124 84 / ${1.4 - t})`; for (let i = 0; i < 5; i++) { g.beginPath(); g.arc(bx + Math.cos(i * 1.3) * (t - 1) * 34, by - 8 - Math.sin(i * 1.3) * (t - 1) * 16, 5, 0, 7); g.fill(); } }
        continue;
      }
      if (isBolt) { if (t <= 1) { const [qx, qy] = place(Math.max(0, k - .13)); g.strokeStyle = "#5a3a20"; g.lineWidth = 2.8; g.lineCap = "round"; g.beginPath(); g.moveTo(qx, qy); g.lineTo(x, y); g.stroke(); g.strokeStyle = "#dfe3e7"; g.beginPath(); g.moveTo(px + (x - px) * .6, py + (y - py) * .6); g.lineTo(x, y); g.stroke(); } continue; }
      if (isStorm) { g.strokeStyle = "rgb(255 238 170 / .4)"; g.lineWidth = 4; g.beginPath(); g.moveTo(px, py); g.lineTo(x, y); g.stroke(); }
      g.strokeStyle = isStorm ? "#fff3c0" : "#3e2a18"; g.lineWidth = 1.3; g.beginPath(); g.moveTo(px, py); g.lineTo(x, y); g.stroke();
    }
  }

  function breathe(ax, ay, bx, by, t, isPoison) {
    const mouth = [ax + Math.sign(bx - ax) * 46, ay - 44], fade = Math.min(1, (1.4 - t) * 1.6);
    for (let i = 0; i < 14; i++) {
      const q = i / 13; if (q > t * 1.6) break;
      const wide = 4 + q * 17, wave = Math.sin(t * 22 + i * 1.9) * q * 7;
      g.fillStyle = isPoison ? `rgb(${Math.round(190 - q * 90)} ${Math.round(235 - q * 60)} ${Math.round(90 - q * 30)} / ${.55 * fade})` : `rgb(${255} ${Math.round(210 - q * 120)} ${Math.round(90 - q * 60)} / ${.62 * fade})`; g.beginPath(); g.arc(mouth[0] + (bx - mouth[0]) * q, mouth[1] + (by - 8 - mouth[1]) * q + wave, wide, 0, 7); g.fill();
    }
  }
  /** Hot oil falls from the wall and burns on the ground. */
  function pour(ax, ay, bx, by, t) {
    const fall = Math.min(1, t * 1.9);
    for (let i = 0; i < 10; i++) { const q = Math.max(0, fall - i * .045), x = ax + (bx - ax) * q + Math.sin(i * 2.1) * 4 * q, y = ay - 52 + (by - ay + 50) * q * q; g.fillStyle = i % 3 ? "#e08a24" : "#ffd270"; g.beginPath(); g.ellipse(x, y, 2.4, 4.4, 0, 0, 7); g.fill(); }
    if (fall < 1) return;
    const k = (t - .52) / .88; g.fillStyle = `rgb(224 128 30 / ${.75 * (1 - k)})`; g.beginPath(); g.ellipse(bx, by, 16 + k * 32, 8 + k * 16, 0, 0, 7); g.fill();
    for (let i = 0; i < 6; i++) puffOf(bx + Math.cos(i * 1.05) * 22, by + Math.sin(i * 1.05) * 10 - k * 24, 4 + k * 6, .45 * (1 - k));
  }
  function puffOf(x, y, r, part) { g.fillStyle = `rgb(236 226 206 / ${Math.max(0, part)})`; g.beginPath(); g.arc(x, y, r, 0, 7); g.fill(); }

  /** The part of the land where the treasure is, and the X when a hero sees it. */
  function drawHunt(now) {
    const hunt = Realm.state.hunt; if (!hunt) return;
    const [cx, cy, r] = hunt.circle, [x, y] = toPlane(cx, cy), wide = r * 32 * Math.SQRT2;
    if (!hunt.spot) { g.save(); g.fillStyle = "rgb(240 200 98 / .1)"; g.beginPath(); g.ellipse(x, y, wide, wide / 2, 0, 0, 7); g.fill(); g.setLineDash([16, 12]); g.lineDashOffset = -now / 40; g.strokeStyle = "rgb(250 214 110 / .9)"; g.lineWidth = 3; g.stroke(); g.restore(); return; }
    const [px, py] = toPlane(...hunt.spot), k = 1 + Math.sin(now / 300) * .06;
    g.lineCap = "round"; for (const [colour, w] of [["rgb(40 10 6 / .6)", 10], ["#c9322a", 6]]) { g.strokeStyle = colour; g.lineWidth = w; g.beginPath(); g.moveTo(px - 17 * k, py - 8.5 * k); g.lineTo(px + 17 * k, py + 8.5 * k); g.moveTo(px + 17 * k, py - 8.5 * k); g.lineTo(px - 17 * k, py + 8.5 * k); g.stroke(); }
  }

  /** The ring of light: how much of it is there (0 to 1), and its last place, for the moment when it goes away. */
  const ward = { part: 0, circle: null, isStart: true };
  function wardShape() { const [cx, cy, r] = ward.circle, [x, y] = toPlane(cx, cy), wide = r * 32 * Math.SQRT2 * (1 - (1 - ward.part) ** 3); return [x, y, wide, wide / 2, wide * .62]; }
  function wardGround(now, seconds) {
    const circle = Realm.state.ward.circle; if (ward.isStart && circle) ward.part = 1; ward.isStart = false; ward.circle = circle ? ward.circle?.map((v, i) => v + (circle[i] - v) * Math.min(1, i < 2 ? 1 : seconds * 2)) ?? circle : ward.circle;
    ward.part = Math.max(0, Math.min(1, ward.part + (circle ? seconds : -seconds * 1.6) * .8)); if (!ward.part) { ward.circle = null; return; }
    const [x, y, a, b] = wardShape(), beat = .85 + Math.sin(now / 700) * .15;
    g.save(); g.globalAlpha = ward.part;
    g.beginPath(); g.ellipse(x, y, a, b, 0, 0, 7); g.lineWidth = 26; g.strokeStyle = `rgb(130 216 255 / ${.13 * beat})`; g.stroke(); g.lineWidth = 11; g.strokeStyle = `rgb(170 232 255 / ${.28 * beat})`; g.stroke(); g.lineWidth = 3; g.strokeStyle = "rgb(236 252 255 / .95)"; g.stroke();
    // Signs that go around on the ground, between two thin lines.
    g.lineWidth = 1.4; g.strokeStyle = "rgb(200 242 255 / .6)"; g.beginPath(); g.ellipse(x, y, Math.max(0, a - 30), Math.max(0, b - 15), 0, 0, 7); g.stroke();
    const many = Math.max(12, Math.round(a / 34)); g.lineWidth = 2.2; g.strokeStyle = `rgb(214 246 255 / ${.75 * beat})`; g.beginPath();
    for (let i = 0; i < many; i++) {
      const t = i / many * 2 * Math.PI + now / 26000, on = (far, turn) => [x + Math.cos(t + turn) * (a - far), y + Math.sin(t + turn) * (b - far / 2)], w = 7 / a;
      const sign = [[[[8, 0], [22, 0]], [[8, 0], [14, w]], [[14, 0], [20, w]]], [[[8, -w], [22, -w]], [[8, w], [22, w]], [[10, -w], [20, w]]], [[[8, 0], [15, w]], [[15, w], [22, 0]], [[22, 0], [15, -w]], [[15, -w], [8, 0]]], [[[8, 0], [22, 0]], [[12, -w], [12, w]]]][i % 4];
      for (const [p, q] of sign) { g.moveTo(...on(...p)); g.lineTo(...on(...q)); }
    }
    g.stroke(); g.restore();
  }
  /** The dome over the town. It is almost clear, so the player sees and selects everything below it. */
  function wardDome(now) {
    // Over a small town it is there all the time, so only the ring shows it.
    if (!ward.part || Realm.state.ward.isShelter) return;
    const [x, y, a, b, tall] = wardShape(), top = () => { g.beginPath(); g.ellipse(x, y, a, tall, 0, Math.PI, 2 * Math.PI); g.ellipse(x, y, a, b, 0, 0, Math.PI); g.closePath(); };
    g.save(); g.globalAlpha = ward.part;
    const light = g.createRadialGradient(x, y - tall * .1, a * .45, x, y - tall * .1, a); light.addColorStop(0, "rgb(150 224 255 / 0)"); light.addColorStop(.7, "rgb(150 224 255 / .07)"); light.addColorStop(1, "rgb(176 236 255 / .3)");
    top(); g.fillStyle = light; g.fill(); g.clip();
    // Light runs up the dome.
    g.globalCompositeOperation = "screen"; g.lineWidth = 1.5;
    for (let i = 0; i < 9; i++) { const t = ((now / 9000 + i / 9) % 1), k = Math.cos(t * Math.PI); g.strokeStyle = `rgb(176 236 255 / ${.17 * Math.sin(t * Math.PI)})`; g.beginPath(); g.ellipse(x, y, a * Math.abs(k) + .1, tall, 0, k > 0 ? 1.5 * Math.PI : Math.PI, k > 0 ? 2 * Math.PI : 1.5 * Math.PI); g.stroke(); }
    g.restore(); g.save(); g.globalAlpha = ward.part;
    g.lineWidth = 7; g.strokeStyle = "rgb(150 224 255 / .16)"; g.beginPath(); g.ellipse(x, y, a, tall, 0, Math.PI, 2 * Math.PI); g.stroke(); g.lineWidth = 2; g.strokeStyle = "rgb(216 247 255 / .7)"; g.stroke();
    // The ring gives light, so it is also bright in the fog.
    g.lineWidth = 12; g.strokeStyle = "rgb(150 224 255 / .16)"; g.beginPath(); g.ellipse(x, y, a, b, 0, 0, 7); g.stroke(); g.lineWidth = 2.6; g.strokeStyle = "rgb(228 250 255 / .6)"; g.stroke();
    g.lineCap = "round"; g.lineWidth = 5; g.strokeStyle = "rgb(255 255 255 / .32)"; g.beginPath(); g.ellipse(x, y, a * .93, tall * .92, 0, 1.16 * Math.PI, 1.34 * Math.PI); g.stroke();
    // Sparks rise from the ring.
    for (let i = 0; i < 26; i++) { const t = (now / 3200 + i * .381) % 1, turn = i * 2.4; g.fillStyle = `rgb(228 250 255 / ${(1 - t) * .8})`; g.beginPath(); g.arc(x + Math.cos(turn) * a, y + Math.sin(turn) * b - t * 46, 1.8 * (1 - t * .5), 0, 7); g.fill(); }
    g.restore();
  }

  function quake(x, y, t) {
    const k = Math.min(1, t / 1.1); g.strokeStyle = `rgb(196 170 124 / ${1 - k})`; g.lineWidth = 5 * (1 - k) + 1; g.beginPath(); g.ellipse(x, y, 14 + k * 74, 7 + k * 37, 0, 0, 7); g.stroke();
    for (let i = 0; i < 7; i++) { const a = i * .9; g.fillStyle = `rgb(126 118 104 / ${1 - k})`; g.beginPath(); g.arc(x + Math.cos(a) * k * 52, y + Math.sin(a) * k * 24 - Math.sin(k * 3.14) * 22, 2.6, 0, 7); g.fill(); }
  }

  /** One pixel for each tile. The browser makes it smooth when it draws it large. */
  function drawFog(seconds) {
    fogTime += seconds;
    const area = fogView();
    if (fogTime > .045 || !fogArea || area.some((v, i) => v !== fogArea[i])) { mixFog(fogTime, area); fogTime = 0; }
    g.save(); g.imageSmoothingEnabled = true; g.transform(32, 16, -32, 16, 0, 0); g.drawImage(fog, fogArea[0], fogArea[1]); g.restore();
  }
  /** The tiles in the view, in steps of 16: [left, top, right, bottom]. A very large map has far too many to look at all of them. */
  function fogView() {
    const n = Realm.rules.size, corners = [[0, 0], [width, 0], [width, height + 90 * camera.zoom], [0, height + 90 * camera.zoom]].map(([x, y]) => toMap(x, y)), STEP = 16;
    const low = i => Math.max(-EDGE, Math.floor(Math.min(...corners.map(c => c[i])) / STEP) * STEP - EDGE), high = i => Math.min(n + EDGE, Math.ceil(Math.max(...corners.map(c => c[i])) / STEP) * STEP + EDGE);
    return [low(0), low(1), Math.max(low(0) + 1, high(0)), Math.max(low(1) + 1, high(1))];
  }
  function mixFog(seconds, area) {
    const n = Realm.rules.size, part = Math.min(1, seconds * 5), [left, top, right, bottom] = area, old = fogArea, wide = right - left, tall = bottom - top;
    if (!old || fog.width !== wide || fog.height !== tall) { fog.width = wide; fog.height = tall; fogImage = fogG.createImageData(wide, tall); }
    const data = fogImage.data, near = v => Math.max(0, Math.min(n - 1, v));
    for (let y = Math.max(0, top); y < Math.min(n, bottom); y++) for (let x = Math.max(0, left); x < Math.min(n, right); x++) {
      const i = y * n + x, wish = !Realm.explored[i] ? 1 : Realm.visible[i] ? 0 : .42;
      // A tile that comes into the view has its light at once.
      if (!old || x < old[0] || y < old[1] || x >= old[2] || y >= old[3]) dim[i] = wish; else dim[i] += (wish - dim[i]) * part;
    }
    for (let y = top, i = 0; y < bottom; y++) for (let x = left; x < right; x++, i += 4) { data[i] = 10; data[i + 1] = 8; data[i + 2] = 5; data[i + 3] = dim[near(y) * n + near(x)] * 255; }
    fogG.putImageData(fogImage, 0, 0); fogArea = area;
  }

  function mark(x, y, kind) { marks.push({ x, y, kind, at: performance.now() }); }
  function drawMarks(now) {
    marks = marks.filter(m => now - m.at < 700);
    for (const m of marks) {
      const t = (now - m.at) / 700, [x, y] = toPlane(m.x, m.y), colour = m.kind === "attack" ? "224 76 54" : "244 226 150";
      g.strokeStyle = `rgb(${colour} / ${1 - t})`; g.lineWidth = 2; g.beginPath(); g.ellipse(x, y, 16 * (1 - t * .7), 8 * (1 - t * .7), 0, 0, 7); g.stroke();
    }
  }

  /** The place of a new building below the mouse. */
  function drawGhost() {
    const ghost = Realm.ghost;
    if (!ghost?.structure || ghost.x == null) return;
    if (Realm.isLine(ghost.structure)) { drawWallGhost(ghost); return; }
    const size = Realm.rules.structures[ghost.structure].size, [x, y] = toPlane(ghost.x, ghost.y);
    reachRing(ghost.structure, ghost.x, ghost.y);
    const fits = ghost.structure !== "DOCK" || Realm.isCoast(ghost.x, ghost.y);
    for (let v = 0; v < size; v++) for (let u = 0; u < size; u++) {
      trace([[0, 0], [1, 0], [1, 1], [0, 1]].map(([a, b]) => toPlane(ghost.x + u + a, ghost.y + v + b)));
      g.fillStyle = fits && Realm.isFree(ghost.x + u, ghost.y + v, ghost.structure) ? "rgb(120 200 90 / .42)" : "rgb(214 60 40 / .55)"; g.fill();
    }
    g.globalAlpha = .72; picture(ghost.structure === "GATE" ? Art.barrier("GATE", Realm.state.age, maskOf(ghost.x, ghost.y, 0)) : Art.building(ghost.structure, Realm.state.age, ghost.x * 7 + ghost.y * 3, size), x, y); g.globalAlpha = 1;
  }

  /** The complete line of a new wall, its price, and the piece or the tower that its end holds on to. */
  function drawWallGhost(ghost) {
    const line = Realm.lineOf(ghost), tiles = new Set(line.map(([x, y]) => y * Realm.rules.size + x)), free = line.filter(([x, y]) => Realm.isFree(x, y, ghost.structure)), isWall = ghost.structure === "WALL";
    for (const [x, y] of line) {
      const isFree = Realm.isFree(x, y, ghost.structure);
      if (!isFree && Realm.walls.has(y * Realm.rules.size + x)) continue;
      trace([[0, 0], [1, 0], [1, 1], [0, 1]].map(([a, b]) => toPlane(x + a, y + b))); g.fillStyle = isFree ? "rgb(120 200 90 / .42)" : "rgb(214 60 40 / .5)"; g.fill();
    }
    g.globalAlpha = .78;
    for (const [x, y] of free.sort((a, b) => a[0] + a[1] - b[0] - b[1])) picture(isWall ? Art.barrier("WALL", Realm.state.age, maskOf(x, y, 0, tiles)) : Art.building(ghost.structure, Realm.state.age, x * 7 + y * 3, 1), ...toPlane(x, y));
    g.globalAlpha = 1;
    for (const [x, y] of [ghost.from ?? [], [ghost.x, ghost.y]]) {
      if (x == null || !isWall || !Realm.walls.has(y * Realm.rules.size + x)) continue;
      const [px, py] = toPlane(x + .5, y + .5); g.strokeStyle = "#f0cf62"; g.lineWidth = 2.4; g.beginPath(); g.ellipse(px, py, 27, 13.5, 0, 0, 7); g.stroke();
    }
    if (!free.length) return;
    const price = Realm.madeOf(ghost.structure, Realm.state.age).price.map(p => p * free.length), names = ["food", "wood", "gold", "stone"], isPoor = price.some((p, i) => p > Realm.state.stock[i]);
    const [px, py] = toPlane(ghost.x + .5, ghost.y + .5), k = 1 / camera.zoom, text = price.map((p, i) => p && `${p} ${names[i]}`).filter(Boolean).map(Words.say).join(", ");
    g.font = `600 ${14 * k}px Georgia, serif`; g.textAlign = "center"; g.textBaseline = "middle"; const wide = g.measureText(text).width + 18 * k, y = py - 46 - 16 * k;
    g.fillStyle = "rgb(24 15 9 / .9)"; g.beginPath(); g.roundRect(px - wide / 2, y - 12 * k, wide, 24 * k, 4 * k); g.fill(); g.fillStyle = isPoor ? "#ff8a6c" : "#f4ead0"; g.fillText(text, px, y + .5 * k);
  }

  function drawRally(now) {
    for (const id of Realm.selection) {
      const site = Realm.sites.get(id);
      if (!site?.rally) continue;
      const [x, y] = toPlane(...site.rally), s = Realm.rules.structures[site.structure].size, [fx, fy] = toPlane(site.x + s / 2, site.y + s / 2);
      g.setLineDash([5, 5]); g.lineDashOffset = -now / 60; g.strokeStyle = "rgb(244 234 208 / .6)"; g.lineWidth = 1.2; g.beginPath(); g.moveTo(fx, fy); g.lineTo(x, y); g.stroke(); g.setLineDash([]);
      flag(x, y - 6, colourOf(0), now);
    }
  }

  /** What is below the mouse: units first, then what stands in front. */
  function pick(sx, sy, accepts = () => true) {
    const px = (sx - width / 2) / camera.zoom + camera.x, py = (sy - height / 2) / camera.zoom + camera.y;
    let best = null, bestGap = 1e9;
    for (const unit of Realm.units.values()) {
      if (!accepts(unit)) continue;
      const [x, y] = toPlane(unit.x, unit.y), body = Figures.BODIES[unit.kind], isLarge = isRider(unit) || unit.hero, tall = body ? body.tall + 3 : isLarge ? 40 : 28, wide = body?.wide ?? (isMachine(unit) ? 18 : isLarge ? 14 : 9);
      if (Math.abs(px - x) > wide || py > y + 5 || py < y - tall) continue;
      const gap = Math.abs(px - x) + Math.abs(py - y + tall / 2) * .5;
      if (gap < bestGap) { best = unit; bestGap = gap; }
    }
    if (best) return best;
    // Then what stands at this point of the picture, from the front to the back, and at last the ground of each thing.
    const [tx, ty] = toTile(px, py), things = [];
    for (const site of Realm.sites.values()) {
      const size = Realm.rules.structures[site.structure].size, [x, y] = toPlane(site.x, site.y);
      if (accepts(site) && Math.abs(px - x) < size * 32 + 40) things.push({ thing: site, depth: site.structure === "FARM" ? -1 : site.x + site.y + size, x, y, art: site.built < 1 || site.structure === "FARM" ? null : siteArt(site), isOn: tx >= site.x && ty >= site.y && tx < site.x + size && ty < site.y + size });
    }
    nodesIn(px - 100, px + 100, py - 110, py + 110, node => {
      const [x, y] = nodePlace(node);
      if (accepts(node) && Math.abs(px - x) < (Realm.denOf(node) ? 70 : 40) && Math.abs(py - y) < 90) things.push({ thing: node, depth: node.x + node.y + 1, x, y, art: nodeArt(node), isOn: Math.floor(tx) === node.x && Math.floor(ty) === node.y });
    });
    things.push(...Deals.near(px, py, accepts), ...Ornaments.near(px, py, accepts));
    things.sort((a, b) => b.depth - a.depth);
    return (things.find(t => t.art && isPainted(t.art, px - t.x, py - t.y)) ?? things.find(t => t.isOn))?.thing ?? null;
  }

  /** True if the picture has a pixel here that is not only shadow. */
  function isPainted(art, x, y) {
    const k = art.canvas.width / art.width, cx = Math.round((x - art.x) * k), cy = Math.round((y - art.y) * k);
    return cx >= 0 && cy >= 0 && cx < art.canvas.width && cy < art.canvas.height && art.canvas.getContext("2d").getImageData(cx, cy, 1, 1).data[3] > 170;
  }
  /** Which neighbours of a piece belong to the same wall. {@code more} has the tiles of a wall that is not there yet. */
  function maskOf(x, y, owner, more) {
    const n = Realm.rules.size, is = (dx, dy) => { const tile = (y + dy) * n + x + dx; return Realm.walls.get(tile)?.owner === owner || Boolean(more?.has(tile)); };
    // Two pieces that touch only with a corner need no link if a third one is between them.
    return Art.SIDES.reduce((mask, [dx, dy], i) => is(dx, dy) && !(dx && dy && (is(dx, 0) || is(0, dy))) ? mask | 1 << i : mask, 0);
  }
  /** A gate opens for the people of its town and their friends. */
  const isGateOpen = site => [...Realm.units.values()].some(u => !Realm.isEnemy(u.owner, site.owner) && Math.abs(u.x - site.x - .5) < 1.5 && Math.abs(u.y - site.y - .5) < 1.5);
  const siteArt = site => Realm.rules.structures[site.structure].isBarrier ? Art.barrier(site.structure, ageOf(site.owner), maskOf(site.x, site.y, site.owner), site.structure === "GATE" && isGateOpen(site)) : Art.building(site.structure, ageOf(site.owner), site.x * 7 + site.y * 3, Realm.rules.structures[site.structure].size, Ground.season === "WINTER");
  const ageOf = owner => Realm.state.lords[owner]?.[0] ?? 0;
  /** The place without the land that came later, so a tree keeps its shape. */
  const oldX = node => node.x - Realm.shift[0] + 9000, oldY = node => node.y - Realm.shift[1] + 9000;
  /** Mixed, so the trees of one colour do not stand in lines. */
  const nodeLook = node => { const n = Math.imul(oldX(node) + 7, 73856093) ^ Math.imul(oldY(node) + 3, 19349663); return (Math.imul(n ^ n >>> 15, 0x45d9f3b) >>> 8); };
  const nodeArt = node => Art.growth(node.growth, nodeLook(node), node.growth !== "TREE" ? "" : Ground.codeAt(node.x, node.y) === "n" ? "SNOW" : Ground.season === "SUMMER" ? "" : Ground.season);
  /** Trees do not stand exactly in the middle, so a forest has no lines. */
  function nodePlace(node) {
    const [x, y] = toPlane(node.x + .5, node.y + .5);
    return node.growth === "TREE" ? [x + oldX(node) * 37 % 9 - 4, y + oldY(node) * 23 % 5 - 2] : [x, y];
  }

  function inBox(x0, y0, x1, y1) {
    return [...Realm.units.values()].filter(u => { const [x, y] = toScreen(u.x, u.y); return u.owner === 0 && x >= x0 && x <= x1 && y - 10 * camera.zoom >= y0 - 12 && y - 10 * camera.zoom <= y1; });
  }

  return { start, stretch, draw, noise, look, pan, slide, zoom, pick, inBox, toMap, toScreen, mark, signOf, resize, fit, ageOf, camera, canvas, soundOf: by => SHOTS[by] ?? "arrow" };
})();
