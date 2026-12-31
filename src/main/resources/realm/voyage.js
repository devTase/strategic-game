"use strict";
/* The people on the galleons: how they go in and out, the panel of the ship, and the signs on the map. */
const Voyage = {};
{
  /** So many heads stand on the deck at the most. */
  const HEADS = 9;
  const SKIN = ["#e2b48c", "#c98f64", "#f0c8a0"];
  const crewOf = ship => Realm.state.crews[ship.id] ?? [], placesOf = unit => Realm.rules.kinds[unit.kind].places;
  const isOwnShip = unit => Boolean(unit?.kind) && unit.owner === 0 && placesOf(unit) > 0;
  const ids = units => units.map(u => u.id).join(",");
  /** The ship that carries a hero, or undefined. */
  const shipOf = hero => Number(Object.keys(Realm.state.crews).find(id => Realm.state.crews[id].some(p => p[4] === hero))) || undefined;

  /** People can go out here: on the land, and on the ice of the winter. */
  function isLand(x, y) {
    const code = Ground.codeAt(Math.floor(x), Math.floor(y));
    return code !== "o" && (code !== "w" || Realm.state.season.isFrozen);
  }

  function go(x, y) { MapView.mark(x, y, "move"); Sound.play("order"); }

  /** The right button with a ship: soldiers go in, or the people of a ship go on land. False if this click means a different thing. */
  function direct(units, thing, x, y) {
    if (isOwnShip(thing) && units.some(Main.canJoin)) {
      Main.order("board", thing.id, ids(units.filter(Main.canJoin)));
      go(thing.x, thing.y);
      return true;
    }
    const loaded = units.filter(u => isOwnShip(u) && crewOf(u).length), others = units.filter(u => !loaded.includes(u));
    const isEnemy = thing && thing.owner !== undefined && Realm.isEnemy(0, thing.owner);
    if (!loaded.length || isEnemy || !isLand(x, y)) return false;
    Main.order("land", x.toFixed(2), y.toFixed(2), ids(loaded));
    if (others.length) Main.order("move", x.toFixed(2), y.toFixed(2), ids(others));
    go(x, y);
    return true;
  }

  const unload = (ship, people) => Main.order("unload", ship.id, ...people.length ? [people.map(p => p[0]).join(",")] : []);

  function orders(units, put) {
    const loaded = units.filter(u => isOwnShip(u) && crewOf(u).length);
    if (!loaded.length || !units.every(isOwnShip)) return;
    put(0, { picture: "sign:landing", label: "Go on land", text: "All people go out at the nearest coast. A right click on land brings them to a different one", act: () => loaded.forEach(ship => unload(ship, [])) });
  }

  // --- The panel of the ship

  function face(ship, people, picture, name, mark) {
    const health = people.reduce((sum, p) => sum + p[2], 0) / people.reduce((sum, p) => sum + p[3], 0);
    return h("li", { key: picture }, h("button", { class: "mini", title: `${name}: go on land`, onclick: () => unload(ship, people) }, Panel.picture(picture), mark && h("b", {}, mark), h("i", { fill: `${health * 100}%` })));
  }

  function facts(ship) {
    if (!isOwnShip(ship)) return null;
    const crew = crewOf(ship), kinds = [...new Set(crew.filter(p => !p[4]).map(p => p[1]))];
    return h("div", { class: "facts wide aboard" }, h("ul", { class: "stats" }, h("li", { title: "People on board" }, Panel.picture("sign:people"), `${crew.length}/${placesOf(ship)}`)),
      crew.length ? h("ul", { class: "crowd" }, crew.filter(p => p[4]).map(p => face(ship, [p], `hero:${p[4]}`, Realm.rules.heroes[p[4]].label)),
        kinds.map(kind => { const all = crew.filter(p => !p[4] && p[1] === kind); return face(ship, all, `unit:${kind}`, Realm.rules.kinds[kind].label, all.length); }))
        : h("p", {}, "Right click here with soldiers and heroes"));
  }

  // --- On the map

  /** The colours of the heads on the deck. More people, more heads. */
  function heads(unit) {
    const count = unit.owner === 0 ? crewOf(unit).length : 0;
    return Array.from({ length: Math.min(HEADS, Math.ceil(count / placesOf(unit) * HEADS)) }, (_, i) => SKIN[(unit.id + i) % SKIN.length]);
  }

  function draw(g, toPlane, isNear, zoom) {
    const k = 1 / Math.max(.8, zoom);
    for (const ship of Realm.units.values()) {
      const count = isOwnShip(ship) ? crewOf(ship).length : 0, [x, y] = toPlane(ship.x, ship.y);
      if (count && isNear(x, y, 90)) plaque(g, x, y + 17 * k, count, k);
    }
  }

  function plaque(g, x, y, count, k) {
    const wide = (22 + String(count).length * 8) * k, tall = 17 * k, left = x - wide / 2;
    g.beginPath(); g.roundRect(left, y - tall / 2, wide, tall, 4 * k);
    g.fillStyle = "rgb(30 19 11 / .92)"; g.strokeStyle = "#d8b25c"; g.lineWidth = 1.3 * k; g.fill(); g.stroke();
    g.fillStyle = "#e2b48c"; g.beginPath(); g.arc(left + 9 * k, y - 3 * k, 2.7 * k, 0, 7); g.fill();
    g.beginPath(); g.ellipse(left + 9 * k, y + 4.6 * k, 4.6 * k, 3.6 * k, 0, Math.PI, 0); g.fill();
    g.fillStyle = "#fff3d2"; g.font = `700 ${12 * k}px system-ui, sans-serif`; g.textAlign = "left"; g.textBaseline = "middle"; g.fillText(count, left + 16 * k, y + .6 * k);
  }

  Object.assign(Voyage, { direct, orders, facts, heads, draw, shipOf });

  const { poly, oval, stroke } = Pictures.pen;
  Object.assign(Pictures.SIGNS, {
    landing() { oval(8, 27, 13, 5, "#3f7f9c"); poly([[12, 31], [17, 22], [31, 19], [31, 31]], "#c9b27a"); poly([[1, 19], [16, 19], [13, 26], [3, 26]], "#7d5432"); stroke([[8, 19], [8, 3]], "#5a3f26", 2); poly([[8.6, 4], [16, 14], [8.6, 14]], "#f0e8d2"); stroke([[15, 21], [23, 19]], "#d8b25c", 2.4); oval(24, 8, 3, 3.2, "#e2b48c"); poly([[20, 19], [21, 12], [27, 12], [28, 19]], "#5f93d8"); }
  });
}
