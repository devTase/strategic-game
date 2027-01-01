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

  /** A tile for a window. A number in calls is what waits there, and true calls the player without a number. */
  const tile = (label, face, act, { calls = 0, letter, note } = {}) => ({ label, face, act, calls, letter, note });
  /** The same from the button of a window, or nothing while this town has no use for the window. */
  function from(label, button, letter) {
    if (!button) return null;
    const parts = button.children.flat(9).filter(Boolean), mark = parts.find(x => x.tag === "b")?.children[0], isCalling = button.props.class.includes("calls");
    return tile(label, parts.find(x => x.tag === "canvas").props.picture, button.props.onclick, { calls: typeof mark === "number" ? mark : isCalling, letter, note: button.props["aria-label"] });
  }

  function town(s) {
    return [TownList.own().length > 0 && tile("Buildings", "site:HOUSE", () => turn("buildings"), { calls: TownList.ready().length }), from("Merchant", Merchant.button(), "O"), from("Research", Research.button()), from("Museum", Museum.button(), "I"),
      s.isAdmin && tile("Admin", "sign:CROWN", () => Admin.open())];
  }
  /** The number at the heroes is how many of them can come to the map now. */
  function heroes(s) {
    const hasHall = [...Realm.sites.values()].some(x => x.owner === 0 && x.structure === "HERO_HALL" && x.built === 1), places = Realm.rules.ages[s.age].heroes - s.heroes.filter(x => x.unit).length;
    const ready = s.heroes.filter(x => !x.unit && !x.rest), free = hasHall ? Math.max(0, Math.min(places, ready.length)) : 0;
    const hasArmy = hasHall || Object.keys(s.muster.squads[0].lines).length || Object.values(s.muster.kinds).some(k => k[0]);
    return [tile("Heroes", `hero:${s.heroes[0]?.id ?? "ODO"}`, () => Hall.open(free ? ready[0].id : undefined), { calls: free, letter: "Y" }), hasArmy && tile("Squads", "sign:squad", () => Squads.open()),
      hasHall && tile("Missions", "sign:board", () => Missions.open(), { letter: "M" }), from("Inventory", Inventory.button()), from("Companions", Stable.button(), "L")];
  }
  function war(s) {
    const bosses = s.bosses.filter(b => b[1] !== "GNASH").map(b => tile(Realm.rules.kinds[b[1]].label.split(",")[0], `unit:${b[1]}`, () => Main.toBoss(b)));
    return [from("Army", Army.button()), from("Arena", Arena.button(), "J"), from("Dungeons", Dungeon.button(), "U"), s.throne && tile("Black Tower", "sign:throne", () => Throne.select()), ...bosses];
  }
  function world(s) {
    const towns = Council.button(), news = Clan.waiting(), show = isClan => { Council.open(); Council.turn(isClan); };
    const offers = towns && from("Towns", towns, "N");
    return [offers && { ...offers, act: () => show(false), calls: Math.max(0, offers.calls - news) }, towns && tile("Clan", "sign:sagaflag", () => show(true), { calls: news }),
      from("Saga", Saga.button()), tile("Story", "talker:OONA", () => Story.open()), ranking(s)];
  }
  const ranking = s => s.lords.length > 1 && tile("Ranking", "sign:star", () => turn("ranking"));

  /** A town that has fallen can only look at the others. */
  function tiles() {
    const s = Realm.state, all = s.lords[0][2] ? { World: [ranking(s)] } : { Town: town(s), Heroes: heroes(s), War: war(s), World: world(s) };
    return Object.entries(all).map(([name, some]) => [name, some.filter(Boolean)]).filter(([, some]) => some.length);
  }

  /** What waits in a group: the sum of the numbers, or "!" if somebody calls without one. */
  function callsOf(some) { return some.reduce((sum, t) => sum + Number(t.calls === true ? 0 : t.calls), 0) || some.some(t => t.calls === true) && "!"; }
  const mark = calls => Boolean(calls) && h("span", { class: "waits" }, calls === true ? "!" : calls);

  function button([name, some]) {
    const calls = callsOf(some);
    return h("button", { key: name, class: "wing", "aria-expanded": String(name === group), "aria-label": calls ? `${name}, ${calls} for you` : name, onclick: () => { group = group === name ? null : name; draw(); } }, pic(GROUPS[name]), name, mark(calls));
  }
  function fan([name, some]) {
    return h("div", { key: name, class: "tiles", role: "group", "aria-label": name, fill: String(Math.max(2, Math.ceil(some.length / 2))) }, some.map((t, i) => h("button", { key: t.label, class: "tile", ink: `${i * 24}ms`, "aria-label": t.note, onclick: () => { close(); t.act(); } },
      pic(t.face), t.label, t.letter && h("kbd", {}, t.letter), mark(t.calls))));
  }

  /** Opens one of the lists at the right, or closes it. */
  function turn(name) { Dock.list = Dock.list === name ? null : name; close(); TownList.start(); Panel.draw(); TownList.draw(); }
  function close() { group = null; if (Realm.state) draw(); }
  /** For Escape: closes the last thing that is open here, or returns false. */
  function back() {
    if (group) close(); else if (Dock.list) turn(Dock.list); else return false;
    return true;
  }

  function draw() {
    const all = tiles();
    if (Panel.isMenuOpen || Books.all.some(b => b.isOpen) || !all.some(([name]) => name === group)) group = null;
    patch($("dock"), all.map(button));
    patch($("fan"), group && fan(all.find(([name]) => name === group)));
    $("card").hidden = !$("chosen").childNodes.length;
    for (const [name, is] of [["picking", group], ["reading", Dock.list], ["choosing", !$("card").hidden], ["speaking", !$("story").hidden]]) document.body.classList.toggle(name, Boolean(is));
  }

  MapView.canvas.addEventListener("pointerdown", close, { capture: true });
  Object.assign(Dock, { draw, close, back, turn });
}
