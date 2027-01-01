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
  /** The same from the button of a window, or nothing while this town has no use for the window. */
  function from(label, button, letter) {
    if (!button) return null;
    const parts = button.children.flat(9).filter(Boolean), face = parts.find(x => x.tag === "canvas").props.picture;
    const count = parts.find(x => x.tag === "b")?.children[0], isCalling = button.props.class.includes("calls");
    return tile(label, face, button.props.onclick, { calls: typeof count === "number" ? count : isCalling, letter, note: button.props["aria-label"] });
  }

  function town(s) {
    return [
      TownList.own().length > 0 && tile("Buildings", "site:HOUSE", () => turn("buildings"), { calls: TownList.ready().length }),
      from("Merchant", Merchant.button(), "O"),
      from("Research", Research.button()),
      from("Museum", Museum.button(), "I"),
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
      from("Inventory", Inventory.button()),
      from("Companions", Stable.button(), "L"),
    ];
  }

  function war(s) {
    const bosses = s.bosses.filter(b => b[1] !== "GNASH");
    return [
      from("Army", Army.button()),
      from("Arena", Arena.button(), "J"),
      from("Dungeons", Dungeon.button(), "U"),
      s.throne && tile("Black Tower", "sign:throne", () => Throne.select()),
      ...bosses.map(b => tile(Realm.rules.kinds[b[1]].label.split(",")[0], `unit:${b[1]}`, () => Main.toBoss(b))),
    ];
  }

  /** The other towns and the clan are two tiles for one window. Its button counts both, so the towns get what is left. */
  function neighbours() {
    const towns = from("Towns", Council.button(), "N"); if (!towns) return [];
    const news = Clan.waiting(), show = isClan => { Council.open(); Council.turn(isClan); };
    return [{ ...towns, act: () => show(false), calls: Math.max(0, towns.calls - news) }, tile("Clan", "sign:sagaflag", () => show(true), { calls: news })];
  }
  /** The saga, the story and the event of the week are three tiles for one window. The button of the saga counts the event too. */
  function tales(s) {
    const saga = from("Saga", Saga.button()), prizes = Jubilee.waiting();
    return [
      { ...saga, act: () => { Story.isTab = Jubilee.isTab = false; Saga.open(); }, calls: Math.max(0, saga.calls - prizes), note: null },
      tile("Story", "talker:OONA", () => Story.open()),
      s.fair.event && tile("Event", `sign:toy${s.fair.event}`, () => { Jubilee.open(); Jubilee.center(); }, { calls: prizes }),
    ];
  }
  const chart = s => s.sea && tile("Chart", "sign:seachart", () => Sea.open(), { calls: Sea.waits() });
  const ranking = s => s.lords.length > 1 && tile("Ranking", "sign:star", () => turn("ranking"));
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
  function turn(name) { Dock.list = Dock.list === name ? null : name; close(); TownList.start(); Panel.draw(); TownList.draw(); }
  function close() { group = null; if (Realm.state) draw(); }
  /** For Escape: closes the last thing that is open here, or returns false. */
  function back() {
    if (group) close(); else if (Dock.list) turn(Dock.list); else return false;
    return true;
  }
  /** The first line of a list at the right side: what it shows, and the button that closes it. */
  const head = (...parts) => h("div", { class: "head", key: "head" }, parts, h("button", { class: "shut", "aria-label": "Close the list", onclick: () => turn(Dock.list) }, "×"));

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
  Object.assign(Dock, { draw, close, back, turn, head });
}
