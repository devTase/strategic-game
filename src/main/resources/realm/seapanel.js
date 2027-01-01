"use strict";
/* What stands beside the chart: the harbour, the ship with its load, and what the crew can do where it waits. */
const SeaPanel = {};
{
  const pic = (name, props) => Panel.picture(name, props), number = n => n.toLocaleString("en-US"), STUFF = ["FOOD", "WOOD", "GOLD", "STONE"];
  const now = () => Realm.state.sea, rules = () => Sea.rules;
  const wish = { squad: 0, barrels: 5, isRented: null };
  let view = "SHIP";

  function reset() { view = "SHIP"; wish.squad = 0; wish.barrels = 5; wish.isRented = null; SeaHomes.reset(); }
  function show(next, colony) { if (view !== next) document.querySelector(".chart .side")?.scrollTo(0, 0); view = next; SeaHomes.pick(colony); }

  // --- Small parts

  const price = list => h("ul", { class: "price" }, list.map((p, i) => p > 0 && h("li", { class: p > Realm.state.stock[i] ? "short" : null }, pic(`stuff:${i}`), number(p))));
  /** What each yield looks like: its picture and its words. */
  const YIELDS = {
    GEMS: n => ["sign:gem", n, "Gems"], BARRELS: n => ["sign:seabarrel", n, "Barrels"], CHEST: n => ["sign:chest", n > 1 && n, "A chest"], ROYAL: n => ["sign:royal", n > 1 && n, "A royal chest"], HULL: n => ["sign:seahull", `${n > 0 ? "+" : "−"}${Math.abs(n)}%`, "Health of the ship"],
    LESSON: n => ["sign:star", `+${number(n)}`, "Experience for each hero on board"], LATE: n => ["sign:seaTURN", `+${n} s`, "The next way is longer"], HASTE: () => ["sign:seaTURN", "Fast", "The next way is shorter"], KEEPSAKE: () => ["sign:museum", "Ornament", "An ornament for your town"],
    WRECK: () => ["sign:seachart", "New point", "A wreck is on your chart"], SIGHT: () => ["sign:seachart", "New signs", "Your chart shows one more row"], ISLE: () => ["sign:seachart", "New island", "An island is on your chart"], PEACE: () => ["sign:truce", null, "A monster goes away"]
  };
  function loot(yields) {
    return h("ul", { class: "loot" }, yields.map(([type, amount]) => {
      const stuff = STUFF.indexOf(type), [picture, text, title] = stuff >= 0 ? [`stuff:${stuff}`, amount, null] : YIELDS[type](amount);
      return h("li", { key: type, title, class: amount < 0 ? "short" : null }, pic(picture), typeof text === "number" ? `${text > 0 ? "+" : "−"}${number(Math.abs(text))}` : text);
    }));
  }
  const hold = text => text && h("p", { class: "hold" }, text);

  // --- The harbour

  const ready = squads => squads.find(x => x.number === wish.squad && x.count) ?? squads.find(x => !x.hold) ?? squads.find(x => x.count);
  function change(more) { Object.assign(wish, more); Missions.draw(); }
  function harbour() {
    const { squads, hold: no, rentHold } = now().harbour, all = squads.filter(x => x.count), own = ready(squads), to = Sea.target();
    const isRented = wish.isRented ?? Boolean(no && !rentHold), obstacle = (isRented ? rentHold : no) ?? own?.hold;
    return h("section", { key: "harbour", class: "harbour" }, !now().tribes.length && !now().colonies.length && h("h2", {}, "Harbour"),
      all.length ? h("ul", { class: "crews", "aria-label": "Squads" }, all.map(x => crew(x, x === own))) : h("p", {}, "Select a hero and some soldiers, and press Control + 1. Then they are squad 1."),
      fleet(isRented), barrels(), leg(to, obstacle, () => depart(own, to, isRented)));
  }
  function crew(x, isChosen) {
    return h("li", { key: x.number }, h("button", { "aria-pressed": String(isChosen), class: x.hold ? "away" : null, title: x.hold, onclick: () => change({ squad: x.number }) },
      pic(x.leader ? `hero:${x.leader}` : "sign:squad"), h("span", {}, h("b", {}, `Squad ${x.number}`), h("small", { title: "Strength" }, pic("sign:attack"), number(x.strength)))));
  }
  /** The own galleon, or the ship of the harbour master. */
  function fleet(isRented) {
    const { galleon } = now().harbour;
    return h("div", { class: "fleet", role: "group", "aria-label": "Ship" },
      h("button", { "aria-pressed": String(!isRented), onclick: () => change({ isRented: false }) }, h("b", {}, "Your galleon"), galleon > 0 && h("small", {}, pic("sign:heart"), `${galleon}%`)),
      h("button", { "aria-pressed": String(isRented), onclick: () => change({ isRented: true }) }, h("b", {}, "Borrowed ship"), h("small", {}, pic("stuff:2"), rules().rent)));
  }
  function barrels() {
    const [least, most] = rules().barrels, load = by => () => change({ barrels: Math.max(least, Math.min(most, wish.barrels + by)) }), food = rules().barrel * (wish.barrels - (now().harbour.isFree ? 1 : 0));
    return h("div", { class: "load", title: "One barrel for each new point" }, pic("sign:seabarrel"), h("button", { "aria-label": "One barrel less", disabled: wish.barrels <= least, onclick: load(-1) }, "−"), h("b", {}, wish.barrels),
      h("button", { "aria-label": "One barrel more", disabled: wish.barrels >= most, onclick: load(1) }, "+"), price([food, 0, 0, 0]));
  }
  async function depart(own, to, isRented) { if (await Sea.act("depart", own.number, wish.barrels, to.id, isRented ? "rent" : "own")) { Sound.play("seasail"); Sound.play("seabell"); } }

  /** The next way: the selected point, its time, and the button. */
  function leg(to, obstacle, go) {
    const way = to && Sea.wayTo(to.id);
    return h("div", { class: "leg", key: "leg" }, to && h("h3", {}, h("span", {}, Sea.labelOf(to)), way && h("em", { title: "Time" }, clock(way[1]))), !to ? h("p", {}, "Select a point on the chart.") : !way && to.id !== now().ship?.mark && h("p", {}, "No way from here"), hold(obstacle), way && h("button", { class: "main sail", disabled: Boolean(obstacle), onclick: go }, "Sail"));
  }

  // --- The ship

  const placeOf = s => s.phase === "HOMING" ? "On the way home" : Sea.labelOf(Sea.markOf(s.phase === "SAILING" ? s.target : s.mark));
  function ship(s) {
    const isAtSea = s.phase === "SAILING" || s.phase === "HOMING", isMoving = s.left > 0 && s.phase !== "WAITING", land = isAtSea ? null : Sea.markOf(s.mark)?.land;
    return h("section", { key: "ship", class: "ship" },
      h("h2", {}, h("span", {}, placeOf(s)), isMoving && s.phase !== "EXPLORING" ? h("em", {}, clock(s.left)) : land && h("em", {}, rules().isles[land.kind].label)),
      isMoving && h("div", { class: "track" }, h("i", { fill: `${(1 - s.left / s.length) * 100}%` })),
      h("ul", { class: "state" }, h("li", { title: "Health of the ship", class: s.hull < 40 ? "short" : null }, pic("sign:seahull"), `${s.hull}%`), h("li", { title: "Barrels. Each new point needs one" }, pic("sign:seabarrel"), s.barrels), h("li", { title: "People on board" }, pic("sign:squad"), s.people[1])),
      s.phase === "EXPLORING" ? island(Sea.markOf(s.mark), s) : isMoving ? h("canvas", { class: "seaview", "data-view": "ship:" }) : stop(s),
      s.phase !== "HOMING" && s.phase !== "FIGHTING" && h("button", { class: "home", onclick: async () => { if (await Sea.act("home")) Sound.play("seasail"); } }, "Sail home", h("em", {}, clock(s.home))));
  }
  /** What the crew finds where the ship waits. */
  function stop(s) {
    const mark = Sea.markOf(s.mark), { event, monster } = now(), to = Sea.target(); if (!mark) return null;
    if (event) return question(event);
    if (monster) return beast(mark, monster, s);
    return [mark.land && island(mark, s), to?.id !== mark.id && leg(to, to && !to.isFound && s.barrels === 0 ? "The ship has no barrel for a new point." : null, async () => { if (await Sea.act("steer", to.id)) Sound.play("seasail"); })];
  }
  /** The news that the page shows below the chart. */
  const TOLD = ["EVENT", "FIND", "PLACE", "TREASURE", "CALM", "WIN", "LOSS", "DIVE"];
  /** Below the chart: the last thing that occurred, and what the ship has on board. */
  function strip() {
    const { ship: own, reports, event } = now(), last = reports.at(-1), isNews = own && !event && TOLD.includes(last?.type), load = own ? loadOf(own) : [];
    if (!isNews && !load.length) return null;
    return h("div", { class: "strip", key: "strip" }, isNews && log(last), load.length > 0 && h("div", { class: "hull", key: "hull" }, h("h3", {}, "On board"), loot(load)));
  }
  function loadOf({ goods, prizes: [gems, chests, royals] }) {
    return [...goods.map((n, i) => [STUFF[i], n]), ["GEMS", gems], ["CHEST", chests], ["ROYAL", royals]].filter(([, n]) => n > 0);
  }
  function log(r) {
    return h("div", { class: `log ${r.type}`, key: `log${r.number}` }, pic(SeaShow.pictureOf(r)), h("div", {}, h("b", {}, r.type === "TREASURE" ? `Treasure: ${r.title}` : r.title), h("p", {}, r.text)), r.yields.length > 0 && loot(r.yields));
  }
  function question(e) {
    return h("div", { class: "event", key: e.id }, pic(`sign:sea${e.id}`), h("p", {}, e.text),
      e.ways.map((w, i) => h("button", { key: i, disabled: Boolean(w.hold), title: w.hold, onclick: () => Sea.act("choose", i) }, h("span", {}, w.label), w.cost.length > 0 && loot(w.cost.map(([type, n]) => [type, -n])), w.hold && h("small", {}, w.hold))));
  }
  function beast(mark, { need, strength }, s) {
    const rule = rules().monsters[mark.monster];
    return h("div", { class: "beast", key: "beast" }, h("canvas", { class: "seaview", "data-view": `beast:${mark.monster}` }), h("p", {}, rule.text), h("ul", { class: "state" }, h("li", { title: "Strength of your squad", class: strength < need ? "short" : null }, pic("sign:attack"), number(strength)), h("li", { title: "Strength that the fight needs" }, pic("sign:skull"), number(need))),
      h("button", { class: "main", onclick: () => SeaFight.start() }, "Fight"), h("button", { disabled: s.barrels === 0, title: s.barrels === 0 ? "The ship has no barrel for this." : null, onclick: () => Sea.act("back") }, "Turn back", loot([["BARRELS", -1]])));
  }
  function island(mark, s) {
    const { land } = mark, { settle } = now(), tribe = now().tribes.find(t => t.id === land.tribe), isKnown = now().colonies.some(c => c.mark === mark.id);
    return h("div", { class: "island", key: `island${mark.id}` }, tribe ? SeaHomes.people(tribe) : h("canvas", { class: "seaview", "data-view": `isle:${mark.id}` }),
      h("ol", { class: "places" }, land.places.map((place, i) => nook(place, i, s))),
      settle && land.count === land.places.length && !isKnown && h("div", { class: "settle" }, price(settle.price), hold(settle.hold), h("button", { class: "main", disabled: Boolean(settle.hold), onclick: found }, "Found a colony")));
  }
  /** One place of an island: what it had, the time of the people who are there now, or the button. */
  function nook([label, text, isExplored, isTreasure], i, s) {
    const isBusy = s.left > 0;
    return h("li", { key: i, class: isTreasure ? "treasure" : isExplored ? "known" : null }, h("span", { title: text || null }, label),
      isTreasure ? pic("sign:chest", { title: "The treasure was here" })
        : isExplored ? h("i", { "aria-label": "Explored" }, "✓")
        : isBusy && s.place === i ? h("em", {}, clock(s.left))
        : h("button", { disabled: isBusy, onclick: () => Sea.act("explore", i) }, "Explore"));
  }
  async function found() { if (await Sea.act("settle")) { Sound.play("built"); show("COLONIES", now().colonies.at(-1)?.number); } }

  // --- The window

  function draw() {
    const { ship: own, tribes, colonies } = now(), views = [["SHIP", own ? "Ship" : "Harbour", true], ["PEOPLES", "Peoples", tribes.length], ["COLONIES", "Colonies", colonies.length]].filter(v => v[2]);
    if (!views.some(v => v[0] === view)) view = "SHIP";
    return h("aside", { key: "side", class: "side" }, views.length > 1 && h("div", { class: "views", role: "tablist" }, views.map(([id, label]) => h("button", { key: id, role: "tab", "aria-selected": String(view === id), onclick: () => { show(id); Missions.draw(); } }, label))), page(own));
  }
  function page(own) {
    if (view === "PEOPLES") return h("section", { key: "peoples", class: "peoples" }, now().tribes.map(t => SeaHomes.people(t, true)));
    if (view === "COLONIES") return SeaHomes.draw();
    return own ? [ship(own), own.phase !== "WAITING" && far()] : harbour();
  }
  /** A point that the player looks at while the ship does something else. */
  function far() { const to = Sea.target(); return to && h("section", { key: "far", class: "far" }, h("h3", {}, Sea.labelOf(to)), to.land?.places.length > 0 && h("p", {}, `${rules().isles[to.land.kind].label}. ${to.land.count}/${to.land.places.length} places explored`)); }

  /** The pictures that move: one island, one monster, or the ship on its way. */
  function paint(canvas, time) {
    const wide = canvas.clientWidth, sharp = Brush.sharpness(), w = Math.round(wide * sharp), t = Math.round(canvas.clientHeight * sharp); if (!wide) return;
    Brush.fit(canvas, w, t);
    const g = canvas.getContext("2d"), kept = Brush.on(g), [kind, id] = canvas.dataset.view.split(":"), mark = kind === "isle" ? Sea.markOf(Number(id)) : null, water = mark ? SeaPaper.waterOf(mark.sea) : Sea.waterOf(), k = t / 190;
    g.setTransform(1, 0, 0, 1, 0, 0); g.drawImage(Leviathans.water(water, k), (w - Leviathans.W * k) / 2, -130 * k); g.setTransform(k, 0, 0, k, w / 2, 130 * k);
    if (mark) isle(time, mark); else if (kind === "ship") sailing(time, water); else monster(time, id, water);
    Brush.on(kept);
  }
  function isle(time, mark) {
    const colony = now().colonies.find(c => c.mark === mark.id); Brush.g.scale(1.14, 1.14);
    Isles.draw(mark.land.kind, time, colony ? Sea.coloured(colony) : null);
  }
  function monster(time, id, water) { Brush.g.scale(.62, .62); Leviathans.draw(id, {}, time); Leviathans.front(water, time, -400, 400, 34); }
  function sailing(time, water) {
    const { phase } = now().ship, side = phase === "HOMING" ? -1 : 1; Leviathans.waves(water, time, -6);
    Brush.at(0, 26 + Math.sin(time / 620) * 3, .95, () => { Brush.g.scale(side, 1); Brush.ship(time, { wind: 1 }); }, Math.sin(time / 760) * .03); Leviathans.front(water, time, -400, 400, 28);
  }

  Object.assign(SeaPanel, { draw, strip, reset, show, loot, price, hold, paint });
}
