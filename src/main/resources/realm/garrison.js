"use strict";
/* The soldiers whom the player puts on towers, walls, gates and the castle: who can go, the orders, the panel, and how they stand up there on the 2D map. town3watch.js shows them in 3D. */
const Garrison = {};
{
  /** So many soldiers go with one click, and how long a shot shows who made it. */
  const MANY = 10, SHOT = 900;
  /** How high the soldiers stand on the 2D map, in pixels above the middle of the building. */
  const HIGH = { WATCH_TOWER: 80, WALL: 33, GATE: 46, CASTLE: 58 }, TOWER = [[0, -4], [-8, 2], [8, 2]];
  /** Places on a piece of a wall, on a gate, and on the towers and walls of the castle. */
  const PLACES = { WATCH_TOWER: TOWER, WALL: [[0, 0], [9, 4]], GATE: [[-15, -6], [15, 6], [-5, -4], [6, 1]], CASTLE: [[-62, 14], [62, 14], [-40, 25], [40, 25], [-51, 20], [51, 20], [-29, 31], [29, 31], [-36, -44], [36, -44], [-18, -36], [18, -36]] };

  const ruleOf = site => Realm.rules.structures[site.structure];
  /** So many soldiers have a place on this building. Nobody can stand on a wall of wood. */
  function room(site) {
    if (!site?.structure || site.built < 1) return 0; const { guards, posts, isBarrier } = ruleOf(site);
    return isBarrier && Art.styleOf(MapView.ageOf(site.owner)) < 2 ? 0 : guards + posts;
  }
  const canGo = unit => Realm.rules.kinds[unit.kind].canGuard, isArcher = unit => Realm.rules.kinds[unit.kind].reach > 0;

  // --- Orders

  /** Sends soldiers from the castle. Without them, the nearest free soldiers on foot go, archers first. */
  function send(site, many = 1) {
    const far = u => Math.hypot(u.x - site.x, u.y - site.y) + (isArcher(u) || ruleOf(site).guards ? 0 : 1000);
    const { counts } = Realm.state.muster.castle; if (Object.keys(counts).some(kind => Realm.rules.kinds[kind].canGuard)) { Main.order("man", site.id, many); return; }
    const free = [...Realm.units.values()].filter(u => u.owner === 0 && u.task === "IDLE" && canGo(u)).sort((a, b) => far(a) - far(b)).slice(0, many);
    if (free.length) Main.order("enter", site.id, free.map(u => u.id).join(",")); else Main.refuse("You have no free soldier on foot.");
  }
  /** What the player can do with the building that he chose. */
  function orders(site, put) {
    const most = site?.owner === 0 ? room(site) : 0, { guards, isBarrier } = most ? ruleOf(site) : {}, here = site?.guards?.length ?? 0; if (!most) return;
    if (guards) {
      if (here < most) put(0, { picture: "sign:guard", label: "Send a guard", text: "Each guard makes it shoot faster, and archers hit harder", act: () => send(site) });
      if (here) put(1, { picture: "sign:leave", label: "All guards come down", act: () => Main.order("leave", site.id, 0) });
      return;
    }
    if (here < most || isBarrier) put(5, { picture: "sign:guard", label: "Send a soldier", text: "Archers shoot farther from up there. Others hit who is at the foot of it", act: () => send(site) });
    if (here < most || isBarrier) put(6, { picture: "sign:garrison", label: `Send ${MANY} soldiers`, text: isBarrier ? "They go along the wall" : null, act: () => send(site, MANY) });
    if (here) put(7, { picture: "sign:leave", label: "They come down", act: () => Main.order("leave", site.id, 0) });
    if (isBarrier && [...Realm.walls.values()].some(w => w.owner === 0 && w.guards?.length)) put(8, { picture: "sign:allleave", label: "Everybody leaves the walls", act: () => Main.order("leave", site.id, -1) });
  }

  /** Who is up there. A click brings one of them down. */
  function facts(site) {
    const most = room(site), list = site.guards ?? [], isOwn = site.owner === 0, { guards, range } = ruleOf(site); if (!most || !isOwn && !guards) return null;
    const face = ([, kind, hp]) => [h("canvas", { picture: `unit:${kind}:${site.owner}` }), h("i", { fill: `${hp / Realm.rules.kinds[kind].hp * 100}%` })];
    const empty = guards ? h("p", { class: "warn" }, isOwn ? "It does not shoot without a guard" : "No guards") : null;
    return h("div", { class: "facts wide posts" }, h("ul", { class: "stats" }, range > 0 && h("li", { title: "Range" }, h("canvas", { picture: "sign:reach" }), range), h("li", { title: "Soldiers up there" }, h("canvas", { picture: "sign:guard" }), `${list.length}/${most}`), site.structure === "CASTLE" && isOwn && h("li", { class: "lodged", title: "In the castle" }, h("canvas", { picture: "sign:garrisoned" }), Castle.state().total)),
      list.length ? h("ul", { class: "crowd" }, list.map(x => h("li", { key: x[0] }, isOwn ? h("button", { class: "mini", title: "Come down", onclick: () => Main.order("leave", site.id, x[0]) }, face(x)) : h("span", { class: "mini" }, face(x))))) : empty);
  }

  // --- Shots

  /** The building of the player from which a soldier shoots, or null. */
  function siteOf(shot) {
    if (shot.post !== undefined) return shot.post; const isHouse = !shot.by || shot.by in Realm.rules.structures; if (isHouse) return shot.post = null;
    const x = Math.floor(shot.fromX), y = Math.floor(shot.fromY), isHere = s => { const { size, posts } = ruleOf(s); return posts && s.guards?.length && x >= s.x && y >= s.y && x < s.x + size && y < s.y + size; };
    return shot.post = [...Realm.sites.values()].find(s => s.owner === 0 && isHere(s)) ?? null;
  }
  /** The last shot from this building, if it is not old. */
  function shotOf(site, now) {
    let last = null; const isTower = ruleOf(site).guards > 0;
    for (const s of Realm.shots.values()) if (now - s.at < SHOT && now >= s.at && (isTower ? s.by === site.structure && Math.abs(s.fromX - site.x - .5) < .1 && Math.abs(s.fromY - site.y - .5) < .1 : siteOf(s)?.id === site.id) && (!last || s.at > last.at)) last = s;
    return last;
  }
  /** How high a shot starts on the 2D map, or undefined for a shot from the ground. */
  const lift = shot => HIGH[siteOf(shot)?.structure];

  // --- The 2D map

  /** They stand up there and look at what they shoot at. {@code x} and {@code y} are the first corner of the building. */
  function draw(g, toPlane, site, x, y, now) {
    const { size, guards } = ruleOf(site), shot = shotOf(site, now), middle = y + size * 16 - HIGH[site.structure]; let heading = .6 + Math.sin(now / 4000 + site.id) * 2;
    if (shot) { const [dx, dy] = toPlane(shot.toX - shot.fromX, shot.toY - shot.fromY); heading = Math.atan2(dy * 1.6, dx); }
    const all = site.guards.map(([, kind], i) => [kind, ...PLACES[site.structure][i % PLACES[site.structure].length]]).sort((a, b) => a[2] - b[2]);
    for (const [kind, dx, dy] of all) {
      const isShooting = shot && (guards || shot.by === kind); g.save(); g.translate(x + dx, middle + dy); g.scale(guards ? .86 : .72, guards ? .86 : .72);
      Figures.draw(g, { kind, colour: colourOf(site.owner), heading, step: null, act: isShooting ? Math.min(.99, (now - shot.at) / SHOT) : null, tool: guards ? "bow" : null, load: null }); g.restore();
    }
  }
  Object.assign(Garrison, { HIGH, room, canGo, send, orders, facts, siteOf, shotOf, lift, draw });
}
