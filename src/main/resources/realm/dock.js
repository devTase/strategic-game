"use strict";
/* The bar at the bottom left: four groups with the windows of the game, and the two lists at the right side. */
const Dock = {
  /** The open list at the right side: "buildings", "ranking" or null. */
  list: null,
};

{
  const GROUPS = { Town: "site:TOWN_CENTER", Heroes: "unit:KNIGHT", War: "sign:attack", World: "sign:COMPASS" };
  const $ = id => document.getElementById(id), pic = (name, props) => Panel.picture(name, props);
  /** The open group of tiles. */
  let group = null;

  // --- The tiles of each group. A tile that this town cannot use is false or null.

  /** A tile for a window. A number in calls is what waits there, and true calls the player without a number. */
  const tile = (label, face, act, { calls = 0, letter, note } = {}) => ({ label, face, act, calls, letter, note });
  /** The tile of a window that knows itself what waits there, or null while this town has no use for the window. */
  function tileOf(book, label, letter) { const own = book.dockTile(); return own && { label, letter, ...own }; }

  function town(s) {
    return [
      TownList.own().length > 0 && tile("Buildings", "site:HOUSE", () => toggleList("buildings"), { calls: TownList.ready().length }),
      tileOf(Merchant, "Merchant", "O"),
      tileOf(Research, "Research"),
      tileOf(Museum, "Museum", "I"),
      s.isAdmin && tile("Admin", "sign:CROWN", () => Admin.open()),
    ];
  }

  /** The heroes who can come to the map now, if there is room for one. */
  function heroesToCall(s, hasHall) {
    const room = Realm.rules.ages[s.age].heroes - s.heroes.filter(x => x.unit).length;
    return hasHall ? s.heroes.filter(x => !x.unit && !x.rest).slice(0, Math.max(0, room)) : [];
  }
  function heroes(s) {
    const hasHall = [...Realm.sites.values()].some(x => x.owner === 0 && x.structure === "HERO_HALL" && x.built === 1), ready = heroesToCall(s, hasHall);
    const hasArmy = hasHall || Object.keys(s.muster.squads[0].lines).length || Object.values(s.muster.kinds).some(k => k[0]);
    return [
      tile("Heroes", `hero:${s.heroes[0]?.id ?? "ODO"}`, () => Hall.open(ready[0]?.id), { calls: ready.length, letter: "Y" }),
      hasArmy && tile("Squads", "sign:squad", () => Squads.open()),
      hasHall && tile("Missions", "sign:board", () => Missions.open(), { letter: "M" }),
      tileOf(Inventory, "Inventory"),
      tileOf(Stable, "Companions", "L"),
    ];
  }

  function war(s) {
    const bosses = s.bosses.filter(b => b[1] !== "GNASH");
    return [
      tileOf(Army, "Army"),
      tileOf(Arena, "Arena", "J"),
      tileOf(Dungeon, "Dungeons", "U"),
      s.throne && tile("Black Tower", "sign:throne", () => Throne.select()),
      ...bosses.map(b => tile(Realm.rules.kinds[b[1]].label.split(",")[0], `unit:${b[1]}`, () => Main.toBoss(b))),
    ];
  }

  /** The other towns and the clan are two tiles for one window. */
  function neighbours() {
    const towns = tileOf(Council, "Towns", "N"); if (!towns) return [];
    return [towns, tile("Clan", "sign:sagaflag", () => { Council.open(); Council.turn(true); }, { calls: Clan.waiting() })];
  }
  /** The saga, the story and the event of the week are three tiles for one window. */
  function tales(s) {
    return [
      tile("Saga", "sign:saga", () => { Story.isTab = Jubilee.isTab = false; Saga.open(); }, { calls: Saga.waiting() }),
      tile("Story", "talker:OONA", () => Story.open()),
      s.fair.event && tile("Event", `sign:toy${s.fair.event}`, () => { Jubilee.open(); Jubilee.center(); }, { calls: Jubilee.waiting() }),
    ];
  }
  const chart = s => s.sea && tile("Chart", "sign:seachart", () => Sea.open(), { calls: Sea.waits() });
  const ranking = s => s.lords.length > 1 && tile("Ranking", "sign:star", () => toggleList("ranking"));
  const world = s => [...neighbours(), ...tales(s), chart(s), ranking(s)];

  /** The groups with at least one tile. A town that has fallen can only look at the others. */
  function groups() {
    const s = Realm.state, hasFallen = s.lords[0][2];
    const all = hasFallen ? { World: [ranking(s)] } : { Town: town(s), Heroes: heroes(s), War: war(s), World: world(s) };
    return Object.entries(all).map(([name, tiles]) => [name, tiles.filter(Boolean)]).filter(([, tiles]) => tiles.length);
  }

  // --- The bar, and the open group

  /** What waits in a group: the sum of the numbers, or true if somebody calls without one. */
  function callsOf(tiles) {
    const sum = tiles.reduce((all, t) => all + (t.calls === true ? 0 : Number(t.calls)), 0);
    return sum || tiles.some(t => t.calls === true);
  }
  const signOf = calls => calls === true ? "!" : calls;
  const mark = calls => Boolean(calls) && h("span", { class: "waits" }, signOf(calls));

  function wing([name, tiles]) {
    const calls = callsOf(tiles), toggle = () => { group = group === name ? null : name; draw(); };
    return h("button", { key: name, class: "wing", "aria-expanded": String(name === group), "aria-label": calls ? `${name}, ${signOf(calls)} for you` : name, onclick: toggle }, pic(GROUPS[name]), name, mark(calls));
  }
  function tileButton(t, i) {
    return h("button", { key: t.label, class: "tile", ink: `${i * 24}ms`, "aria-label": t.note, onclick: () => { close(); t.act(); } }, pic(t.face), t.label, t.letter && h("kbd", {}, t.letter), mark(t.calls));
  }
  function fan([name, tiles]) {
    const columns = Math.max(2, Math.ceil(tiles.length / 2));
    return h("div", { key: name, class: "tiles", role: "group", "aria-label": name, fill: String(columns) }, tiles.map(tileButton));
  }

  // --- What opens and closes

  /** Opens one of the lists at the right, or closes it. */
  function toggleList(name) { Dock.list = Dock.list === name ? null : name; close(); TownList.start(); Panel.draw(); TownList.draw(); }
  function close() { group = null; if (Realm.state) draw(); }
  /** For Escape: closes the last thing that is open here, or returns false. */
  function back() {
    if (group) close(); else if (Dock.list) toggleList(Dock.list); else return false;
    return true;
  }
  /** The first line of a list at the right side: what it shows, and the button that closes it. */
  const head = (...parts) => h("div", { class: "head", key: "head" }, parts, h("button", { class: "shut", "aria-label": "Close the list", onclick: () => toggleList(Dock.list) }, "×"));

  /** The styles move the other parts of the main screen by what is open now. */
  function arrange() {
    $("card").hidden = !$("chosen").childNodes.length;
    const open = { picking: group, reading: Dock.list, choosing: !$("card").hidden, speaking: !$("story").hidden };
    for (const [name, is] of Object.entries(open)) document.body.classList.toggle(name, Boolean(is));
  }

  function draw() {
    const all = groups();
    if (Panel.isMenuOpen || Books.all.some(b => b.isOpen) || !all.some(([name]) => name === group)) group = null;
    patch($("dock"), all.map(wing));
    patch($("fan"), group && fan(all.find(([name]) => name === group)));
    arrange();
  }

  MapView.canvas.addEventListener("pointerdown", close, { capture: true });
  Object.assign(Dock, { draw, close, back, toggleList, head });
}
