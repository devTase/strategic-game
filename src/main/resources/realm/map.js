"use strict";
/* The view on the map: camera, everything on the ground, the fog and the small map. It reads from Realm (main.js). */
const COLOURS = { 0: "#2f6fd0", 1: "#8b4fc0", 2: "#e3b52e", 3: "#1fa08a", "-1": "#8c3a2c" };
/** The same on the small map, where the land is dark. */
const LIGHTS = { 0: "#9cc4ff", 1: "#cf9cff", 2: "#ffe066", 3: "#58e6cc", "-1": "#ff7a5c" };
const colourOf = owner => COLOURS[owner] ?? "#999";

const MapView = (() => {
  const canvas = document.getElementById("map"), g = canvas.getContext("2d");
  const small = document.getElementById("small"), sg = small.getContext("2d");
  const camera = { x: 0, y: 0, zoom: 1.25 };
  /** The fog is this many tiles larger than the map, because trees at the edge stand above it. */
  const EDGE = 4;
  const MIN_ZOOM = .55, MAX_ZOOM = 2.6;
  const TOOLS = { TREE: "axe", GOLD: "pick", STONE: "pick", BERRIES: "", MEAT: "" };
  let width = 0, height = 0, ratio = 1, fog, fogG, fogImage, dim, base, marks = [], chests = [], fogTime = 0, baseAt = -1e9;

  function resize() {
    ratio = Math.min(2, devicePixelRatio || 1); width = canvas.clientWidth; height = canvas.clientHeight;
    canvas.width = width * ratio; canvas.height = height * ratio;
    small.width = small.clientWidth * ratio; small.height = small.clientHeight * ratio;
  }

  function start() {
    Ground.start(Realm.rules);
    const n = Realm.rules.size;
    fog = document.createElement("canvas"); fog.width = fog.height = n + 2 * EDGE; fogG = fog.getContext("2d"); fogImage = fogG.createImageData(fog.width, fog.width); dim = new Float32Array(n * n).fill(1);
    base = document.createElement("canvas"); base.width = base.height = n;
    marks = []; fogTime = 1; baseAt = -1e9;
  }

  const toScreen = (x, y) => { const [px, py] = toPlane(x, y); return [(px - camera.x) * camera.zoom + width / 2, (py - camera.y) * camera.zoom + height / 2]; };
  const toMap = (sx, sy) => toTile((sx - width / 2) / camera.zoom + camera.x, (sy - height / 2) / camera.zoom + camera.y);
  /** Puts a place in the middle of the free area between the two bars. */
  function look(x, y) { [camera.x, camera.y] = toPlane(x, y); camera.y += 74 / camera.zoom; clamp(); }
  function pan(dx, dy) { camera.x += dx / camera.zoom; camera.y += dy / camera.zoom; clamp(); }
  function clamp() {
    const n = Realm.rules?.size ?? 240;
    let [x, y] = toTile(camera.x, camera.y);
    x = Math.max(0, Math.min(n, x)); y = Math.max(0, Math.min(n, y));
    [camera.x, camera.y] = toPlane(x, y);
  }
  function zoom(factor, sx = width / 2, sy = height / 2) {
    const before = camera.zoom;
    camera.zoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, before * factor));
    camera.x += (sx - width / 2) * (1 / before - 1 / camera.zoom); camera.y += (sy - height / 2) * (1 / before - 1 / camera.zoom);
    clamp();
  }

  /** 1 in the middle of the view, 0 outside. */
  function nearness(x, y) { const [sx, sy] = toScreen(x, y); return Math.max(0, 1 - Math.hypot((sx - width / 2) / width, (sy - height / 2) / height) * 1.3); }

  function picture(p, x, y) { g.drawImage(p.canvas, x + p.x, y + p.y, p.width, p.height); }

  function drawSite(site, now) {
    const rule = Realm.rules.structures[site.structure], [x, y] = toPlane(site.x, site.y), p = siteArt(site);
    if (site.built < 1) {
      drawWork(site, p, rule.size, x, y);
      return;
    }
    picture(p, x, y);
    const { flags = [], smoke = [], sails, fire = [] } = p.extra;
    flags.forEach(([fx, fy], i) => flag(x + fx, y + fy, colourOf(site.owner), now + i * 700 + site.id * 130));
    for (const [sx, sy] of smoke) puff(x + sx, y + sy, now + site.id * 977);
    for (const [fx, fy] of fire) flame(x + fx, y + fy, now);
    if (sails) drawSails(x + sails[0], y + sails[1], now);
    if (site.hp < rule.hp * .5) flame(x, y + rule.size * 14 - 20, now + site.id);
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
    if (unit.isWalking) return null;
    const beat = ms => ((now + unit.id * 371) % ms) / ms;
    if (unit.task === "GATHER") {
      const node = Realm.nodes.get(unit.target);
      if (!node) return Realm.sites.has(unit.target) ? { act: beat(1300), tool: "hoe", sound: null } : null;
      return { act: beat(node.growth === "BERRIES" || node.growth === "MEAT" ? 1500 : 1100), tool: TOOLS[node.growth], sound: { TREE: "chop", GOLD: "pick", STONE: "pick" }[node.growth] };
    }
    if (unit.task === "BUILD") return { act: beat(800), tool: "hammer", sound: "hammer" };
    if (unit.task === "FIGHT") return { act: beat(1700), tool: unit.kind === "VILLAGER" ? "axe" : undefined, sound: reachOf(unit) > 0 ? null : "clash" };
    return null;
  }

  const isRider = unit => Figures.RIDERS.has(unit.kind), isMachine = unit => Figures.MACHINES.has(unit.kind);
  const reachOf = unit => unit.hero ? Realm.rules.heroes[unit.hero].reach : Realm.rules.kinds[unit.kind].reach;
  const tallOf = unit => isRider(unit) ? 42 : unit.hero ? 41 : unit.kind === "WOLF" ? 18 : 33;
  function drawUnit(unit, now) {
    const [x, y] = toPlane(unit.x, unit.y), work = handwork(unit, now), isHorse = isRider(unit), beat = isHorse ? 420 : isMachine(unit) ? 1500 : 640;
    if (work?.sound && work.act >= .78 && (unit.lastAct ?? 1) < .78) Sound.hit(work.sound, nearness(unit.x, unit.y) * Math.min(1, camera.zoom));
    unit.lastAct = work?.act;
    g.save(); g.translate(x, y);
    Figures.draw(g, { kind: unit.kind, hero: unit.hero, glow: unit.hero && Realm.rules.heroes[unit.hero].rarity, colour: colourOf(unit.owner), heading: unit.heading, step: unit.isWalking ? ((now + unit.id * 97) / beat) % 1 : null, act: work?.act ?? null, tool: work?.tool, load: unit.amount > 0 ? unit.load : null });
    g.restore();
  }

  function ring(x, y, r, colour) { g.strokeStyle = colour; g.lineWidth = 1.5; g.beginPath(); g.ellipse(x, y, r, r / 2, 0, 0, 7); g.stroke(); }
  function bar(x, y, w, part) {
    g.fillStyle = "rgb(12 8 4 / .8)"; g.fillRect(x - w / 2 - 1, y - 1, w + 2, 4.4);
    g.fillStyle = part > .6 ? "#6fbf44" : part > .3 ? "#e0b03a" : "#d0452f"; g.fillRect(x - w / 2, y, w * Math.max(0, Math.min(1, part)), 2.4);
  }

  function draw(now, seconds) {
    if (!width) resize();
    g.setTransform(ratio, 0, 0, ratio, 0, 0); g.fillStyle = "#0b0906"; g.fillRect(0, 0, width, height);
    const z = camera.zoom;
    g.setTransform(ratio * z, 0, 0, ratio * z, ratio * (width / 2 - camera.x * z), ratio * (height / 2 - camera.y * z));
    const view = { left: camera.x - width / 2 / z, right: camera.x + width / 2 / z, top: camera.y - height / 2 / z, bottom: camera.y + height / 2 / z };
    Ground.draw(g, view); Ground.glitter(g, view, now);
    const isNear = (px, py, margin) => px > view.left - margin && px < view.right + margin && py > view.top - margin && py < view.bottom + margin + 60;

    // Rings are on the ground, below everything that stands.
    for (const id of Realm.selection) {
      const unit = Realm.units.get(id), site = Realm.sites.get(id), node = Realm.nodes.get(id);
      if (unit) { const [x, y] = toPlane(unit.x, unit.y); ring(x, y, isMachine(unit) ? 22 : isRider(unit) || unit.hero ? 15 : 10, unit.owner === 0 ? "#f4ead0" : "#e0604a"); }
      if (node) { const [x, y] = toPlane(node.x + .5, node.y + .5); ring(x, y, 24, "#f0cf62"); }
      if (site) {
        const s = Realm.rules.structures[site.structure].size, e = .08;
        trace([[site.x - e, site.y - e], [site.x + s + e, site.y - e], [site.x + s + e, site.y + s + e], [site.x - e, site.y + s + e]].map(([a, b]) => toPlane(a, b)));
        g.strokeStyle = site.owner === 0 ? "#f4ead0" : "#e0604a"; g.lineWidth = 1.6; g.stroke();
      }
    }

    // Everything that stands, from the back to the front. Fields are flat, so they come first.
    const things = [];
    for (const site of Realm.sites.values()) {
      const s = Realm.rules.structures[site.structure].size, [x, y] = toPlane(site.x + s / 2, site.y + s / 2);
      if (isNear(x, y, s * 32 + 90)) things.push([site.structure === "FARM" ? -1e6 + site.x + site.y : site.x + site.y + s, 0, site]);
    }
    nodesIn(view.left - 50, view.right + 50, view.top - 50, view.bottom + 110, node => things.push([node.x + node.y + 1, 1, node]));
    for (const unit of Realm.units.values()) if (isNear(...toPlane(unit.x, unit.y), 30)) things.push([unit.x + unit.y, 2, unit]);
    things.sort((a, b) => a[0] - b[0]);
    drawFallen(now);
    for (const [, type, thing] of things) {
      if (type === 0) drawSite(thing, now);
      else if (type === 1) picture(Art.growth(thing.growth, nodeLook(thing)), ...nodePlace(thing));
      else drawUnit(thing, now);
    }
    drawArrows(now);
    drawFog(seconds);

    for (const thing of Realm.units.values()) {
      const isChosen = Realm.selection.has(thing.id), most = thing.maxHp;
      if (thing.hero) drawRank(thing);
      if (!isChosen && (thing.hp >= most || thing.kind === "DEER")) continue;
      const [x, y] = toPlane(thing.x, thing.y); if (isNear(x, y, 20)) bar(x, y - tallOf(thing), thing.hero ? 24 : 18, thing.hp / most);
    }
    for (const site of Realm.sites.values()) {
      const rule = Realm.rules.structures[site.structure], isWork = site.built < 1, [x, y] = toPlane(site.x + rule.size / 2, site.y + rule.size / 2);
      if (!isNear(x, y, 100) || !isWork && !Realm.selection.has(site.id) && site.hp >= rule.hp) continue;
      bar(x, y - Math.min(70, rule.size * 22) - 14, rule.size * 18, isWork ? site.built : site.hp / rule.hp);
    }
    drawMarks(now); drawGhost(); drawRally(now);
    drawSmall(now);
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
      g.save(); g.globalAlpha = Math.min(1, (1 - t) * 1.6); g.translate(x, y); g.rotate(Math.min(1, t * 9) * (f.heading > 1.6 || f.heading < -1.6 ? -1.45 : 1.45));
      Figures.draw(g, { kind: f.kind, hero: f.hero, colour: colourOf(f.owner), heading: f.heading, step: null, act: null, load: null });
      g.restore();
    }
  }

  function drawArrows(now) {
    for (const s of Realm.shots.values()) {
      const t = (now - s.at) / 380;
      if (t < 0 || t > 1.4) { if (t > 1.4) Realm.shots.delete(s.key); continue; }
      if (!s.isHeard) { s.isHeard = true; Sound.hit("arrow", nearness(s.fromX, s.fromY)); }
      const [ax, ay] = toPlane(s.fromX, s.fromY), [bx, by] = toPlane(s.toX, s.toY), k = Math.min(1, t);
      const isBall = s.by === "CATAPULT" || s.by === "CANNON", isShot = s.by === "GUNNER" || s.by === "CANNON", isStorm = s.by === "HERO";
      if (isShot && t < .5) { g.fillStyle = `rgb(214 208 196 / ${.5 - t})`; g.beginPath(); g.arc(ax + (bx - ax) * .05, ay - 18 - t * 8, 4 + t * 12, 0, 7); g.fill(); }
      const arc = s.by === "CATAPULT" ? 60 : isShot ? 3 : 22;
      const place = q => [ax + (bx - ax) * q, ay - 17 + (by - ay + 6) * q - Math.sin(q * 3.1416) * arc];
      const [x, y] = place(k), [px, py] = place(Math.max(0, k - .09));
      if (isBall || isShot) {
        const r = s.by === "CATAPULT" ? 3.4 : s.by === "CANNON" ? 2.8 : 1.3;
        if (t <= 1) { g.fillStyle = s.by === "CATAPULT" ? "#8b8a84" : "#2a2c30"; g.beginPath(); g.arc(x, y, r, 0, 7); g.fill(); }
        else if (isBall) { g.fillStyle = `rgb(150 124 84 / ${1.4 - t})`; for (let i = 0; i < 5; i++) { g.beginPath(); g.arc(bx + Math.cos(i * 1.3) * (t - 1) * 34, by - 8 - Math.sin(i * 1.3) * (t - 1) * 16, 5, 0, 7); g.fill(); } }
        continue;
      }
      if (isStorm) { g.strokeStyle = "rgb(255 238 170 / .4)"; g.lineWidth = 4; g.beginPath(); g.moveTo(px, py); g.lineTo(x, y); g.stroke(); }
      g.strokeStyle = isStorm ? "#fff3c0" : "#3e2a18"; g.lineWidth = 1.3; g.beginPath(); g.moveTo(px, py); g.lineTo(x, y); g.stroke();
    }
  }

  /** One pixel for each tile. The browser makes it smooth when it draws it large. */
  function drawFog(seconds) {
    fogTime += seconds;
    if (fogTime > .045) { mixFog(fogTime); fogTime = 0; }
    const wide = fog.width;
    g.save(); g.imageSmoothingEnabled = true; g.transform(32, 16, -32, 16, 0, 0); g.drawImage(fog, -EDGE, -EDGE, wide, wide); g.restore();
  }
  function mixFog(seconds) {
    const n = Realm.rules.size, data = fogImage.data, part = Math.min(1, seconds * 5);
    for (let i = 0; i < dim.length; i++) {
      const wish = !Realm.explored[i] ? 1 : Realm.visible[i] ? 0 : .42;
      dim[i] += (wish - dim[i]) * part;
    }
    const wide = fog.width, near = i => Math.max(0, Math.min(n - 1, i - EDGE));
    for (let y = 0, i = 0; y < wide; y++) for (let x = 0; x < wide; x++, i += 4) { data[i] = 10; data[i + 1] = 8; data[i + 2] = 5; data[i + 3] = dim[near(y) * n + near(x)] * 255; }
    fogG.putImageData(fogImage, 0, 0);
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
    const size = Realm.rules.structures[ghost.structure].size, [x, y] = toPlane(ghost.x, ghost.y);
    for (let v = 0; v < size; v++) for (let u = 0; u < size; u++) {
      trace([[0, 0], [1, 0], [1, 1], [0, 1]].map(([a, b]) => toPlane(ghost.x + u + a, ghost.y + v + b)));
      g.fillStyle = Realm.isFree(ghost.x + u, ghost.y + v) ? "rgb(120 200 90 / .42)" : "rgb(214 60 40 / .55)"; g.fill();
    }
    g.globalAlpha = .72; picture(Art.building(ghost.structure, Realm.state.age, ghost.x * 7 + ghost.y * 3, size), x, y); g.globalAlpha = 1;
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

  const LAND = { g: [98, 118, 50], d: [146, 124, 76], s: [190, 168, 118], f: [112, 146, 140], w: [52, 96, 126] };
  function paintBase() {
    const n = Realm.rules.size, bg = base.getContext("2d"), image = bg.createImageData(n, n), data = image.data;
    const paint = (i, c, k = 1) => { data[i * 4] = c[0] * k; data[i * 4 + 1] = c[1] * k; data[i * 4 + 2] = c[2] * k; };
    for (let i = 0; i < n * n; i++) { data[i * 4 + 3] = 255; if (Realm.explored[i]) paint(i, LAND[Realm.rules.land[i]], Realm.visible[i] ? 1.1 : .72); else paint(i, [14, 11, 8]); }
    const TINT = { TREE: [44, 70, 30], GOLD: [240, 200, 70], STONE: [190, 190, 186], BERRIES: [186, 60, 80], MEAT: [170, 80, 60], CHEST: [255, 226, 120] };
    chests = [];
    for (const node of Realm.nodes.values()) { paint(node.y * n + node.x, TINT[node.growth]); if (node.growth === "CHEST") chests.push(node); }
    bg.putImageData(image, 0, 0);
  }
  function drawSmall(now) {
    if (now - baseAt > 400) { paintBase(); baseAt = now; }
    const n = Realm.rules.size, dot = Math.max(1.5, n / 75), w = small.width, k = w / 2 / n;
    sg.setTransform(1, 0, 0, 1, 0, 0); sg.clearRect(0, 0, w, small.height);
    sg.setTransform(k, k / 2, -k, k / 2, w / 2, 0); sg.imageSmoothingEnabled = true; sg.drawImage(base, 0, 0);
    for (const site of Realm.sites.values()) { const s = Realm.rules.structures[site.structure].size; const edge = Math.max(.3, (dot * 1.3 - s) / 2); sg.fillStyle = LIGHTS[site.owner]; sg.fillRect(site.x - edge, site.y - edge, s + edge * 2, s + edge * 2); }
    for (const unit of Realm.units.values()) { if (unit.kind === "DEER") continue; sg.fillStyle = unit.owner === 0 ? "#fff" : LIGHTS[unit.owner]; sg.fillRect(unit.x - dot / 2, unit.y - dot / 2, dot, dot); }
    for (const c of chests) { sg.fillStyle = "#ffe27a"; sg.beginPath(); sg.arc(c.x + .5, c.y + .5, dot * .7, 0, 7); sg.fill(); }
    for (const unit of Realm.units.values()) if (unit.hero) { sg.fillStyle = LIGHTS[unit.owner]; sg.strokeStyle = "#fff"; sg.lineWidth = dot * .35; sg.beginPath(); sg.arc(unit.x, unit.y, dot * 1.1, 0, 7); sg.fill(); sg.stroke(); }
    for (const p of Realm.pings) { const t = (now - p.at) / 2500; if (t > 1) continue; sg.strokeStyle = `rgb(255 90 60 / ${1 - t})`; sg.lineWidth = 1.4; sg.beginPath(); sg.arc(p.x, p.y, (2 + (t * 3 % 1) * 9) * dot / 1.5, 0, 7); sg.stroke(); }
    sg.setTransform(1, 0, 0, 1, 0, 0);
    const corners = [[0, 0], [width, 0], [width, height], [0, height]].map(([a, b]) => toMap(a, b)).map(([a, b]) => [w / 2 + (a - b) * k, (a + b) * k / 2]);
    sg.strokeStyle = "#f4ead0"; sg.lineWidth = ratio; sg.beginPath(); corners.forEach(([a, b], i) => i ? sg.lineTo(a, b) : sg.moveTo(a, b)); sg.closePath(); sg.stroke();
  }
  function smallToMap(sx, sy) { const k = small.clientWidth / 2 / Realm.rules.size, a = (sx - small.clientWidth / 2) / k, b = sy / k * 2; return [(a + b) / 2, (b - a) / 2]; }

  /** What is below the mouse: units first, then what stands in front. */
  function pick(sx, sy, accepts = () => true) {
    const px = (sx - width / 2) / camera.zoom + camera.x, py = (sy - height / 2) / camera.zoom + camera.y;
    let best = null, bestGap = 1e9;
    for (const unit of Realm.units.values()) {
      if (!accepts(unit)) continue;
      const [x, y] = toPlane(unit.x, unit.y), isLow = unit.kind === "DEER" || unit.kind === "WOLF", isLarge = isRider(unit) || unit.hero, tall = isLarge ? 40 : isLow ? 22 : 28, wide = isMachine(unit) ? 18 : isLarge || isLow ? 14 : 9;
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
    nodesIn(px - 80, px + 80, py - 110, py + 110, node => {
      const [x, y] = nodePlace(node);
      if (accepts(node) && Math.abs(px - x) < 40 && Math.abs(py - y) < 90) things.push({ thing: node, depth: node.x + node.y + 1, x, y, art: Art.growth(node.growth, nodeLook(node)), isOn: Math.floor(tx) === node.x && Math.floor(ty) === node.y });
    });
    things.sort((a, b) => b.depth - a.depth);
    return (things.find(t => t.art && isPainted(t.art, px - t.x, py - t.y)) ?? things.find(t => t.isOn))?.thing ?? null;
  }

  /** True if the picture has a pixel here that is not only shadow. */
  function isPainted(art, x, y) {
    const k = art.canvas.width / art.width, cx = Math.round((x - art.x) * k), cy = Math.round((y - art.y) * k);
    return cx >= 0 && cy >= 0 && cx < art.canvas.width && cy < art.canvas.height && art.canvas.getContext("2d").getImageData(cx, cy, 1, 1).data[3] > 170;
  }
  const siteArt = site => Art.building(site.structure, ageOf(site.owner), site.x * 7 + site.y * 3, Realm.rules.structures[site.structure].size);
  const ageOf = owner => Realm.state.lords[owner]?.[0] ?? 0;
  const nodeLook = node => node.x * 5 + node.y * 11;
  /** Trees do not stand exactly in the middle, so a forest has no lines. */
  function nodePlace(node) {
    const [x, y] = toPlane(node.x + .5, node.y + .5);
    return node.growth === "TREE" ? [x + node.x * 37 % 9 - 4, y + node.y * 23 % 5 - 2] : [x, y];
  }

  function inBox(x0, y0, x1, y1) {
    return [...Realm.units.values()].filter(u => { const [x, y] = toScreen(u.x, u.y); return u.owner === 0 && x >= x0 && x <= x1 && y - 10 * camera.zoom >= y0 - 12 && y - 10 * camera.zoom <= y1; });
  }

  addEventListener("resize", resize);
  return { start, draw, look, pan, zoom, pick, inBox, toMap, toScreen, smallToMap, mark, resize, ageOf, camera, canvas, small };
})();
