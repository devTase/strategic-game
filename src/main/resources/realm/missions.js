"use strict";
/* The board with missions: the squads of the town, who is away, and what the next missions pay. */
const Missions = (() => {
  const box = document.getElementById("quests"), pic = (name, props) => Panel.picture(name, props);
  let isOpen = false, squad = null;

  function open(number, isChart = false) { Books.close(); isOpen = true; Sea.isTab = isChart; squad = number ?? squad; box.hidden = false; turn(isChart); box.querySelector(".close")?.focus(); }
  function turn(isChart) { Sea.isTab = isChart; draw(); if (isChart) requestAnimationFrame(Sea.frame); }
  /** In a fight at sea the keys belong to the ship. */
  function key(e) { if (e.key === "Escape") close(); else SeaFight.key(e); }
  function close() { isOpen = false; box.hidden = true; }

  const isReady = s => s.leader && !s.mission && s.isHome;
  const loot = o => h("ul", { class: "loot" }, o.loot.map((amount, i) => amount > 0 && h("li", {}, pic(`stuff:${i}`), amount)), h("li", {}, pic("sign:gem"), o.gems),
    Realm.rules.missions[o.mission].chest && h("li", { title: Realm.rules.missions[o.mission].chest === "royal" ? "A royal chest" : "A chest" }, pic(`sign:${Realm.rules.missions[o.mission].chest}`)));

  function draw() {
    if (!isOpen || !Realm.state) return;
    if (Sea.isTab) { patch(box, Sea.draw()); return; }
    const s = Realm.state, all = s.squads.filter(x => x.count);
    if (!all.some(x => x.number === squad)) squad = (all.find(isReady) ?? all.find(x => !x.mission) ?? all[0])?.number ?? null;
    const own = all.find(x => x.number === squad);
    patch(box, h("div", { key: "board", class: "book board" },
      h("header", {}, Sea.tabs(), h("button", { class: "plain", onclick: () => Squads.open(squad) }, "Squads"), h("button", { class: "plain close", onclick: close }, "Close")),
      all.length ? h("ul", { class: "squads" }, all.map(x => h("li", { key: x.number }, h("button", { class: x.mission ? "away" : null, "aria-pressed": String(x.number === squad), onclick: () => { squad = x.number; draw(); } },
          pic(Panel.squadFace(x)), h("span", {}, h("b", {}, `Squad ${x.number}`), x.mission ? h("small", {}, x.isRecalled ? "On its way home" : Realm.rules.missions[x.mission].label) : h("small", { title: "Strength" }, pic("sign:attack"), x.strength)),
          x.mission && h("em", {}, clock(x.left)), x.mission && x.mission !== "SEA" && !x.isRecalled && Panel.meter(1 - x.left / Research.sooner("ROAD_MAPS", Realm.rules.missions[x.mission].ticks), true)))))
        : h("p", {}, "Select a hero and some soldiers, and press Control + 1. Then they are squad 1."),
      own?.mission && own.mission !== "SEA" && !own.isRecalled && h("div", { class: "back" }, h("span", {}, `${own.chance}% success`), h("button", { class: "plain", title: "The squad comes home without a prize", onclick: () => Main.order("recall", own.number) }, "Call back")),
      h("ul", { class: "offers" }, s.offers.map(o => offer(o, own)))));
  }

  function offer(o, own) {
    const rule = Realm.rules.missions[o.mission], chance = own && !own.mission ? o.chances[own.number - 1] : null;
    return h("li", { key: o.id }, pic(`mission:${o.mission}`), h("div", {}, h("h2", {}, rule.label), h("p", {}, rule.text), loot(o)),
      h("div", { class: "go" }, h("span", { title: "Time" }, span(Research.sooner("ROAD_MAPS", rule.ticks))), h("span", { title: "Strength that the mission needs" }, pic("sign:attack"), o.need),
        chance != null && own.leader && h("b", { class: chance >= 80 ? "good" : chance < 50 ? "bad" : null }, `${chance}% success`),
        own && !own.mission && (own.leader ? own.isHome ? h("button", { class: "main", disabled: chance < 20, onclick: async () => { if (await Main.order("send", own.number, o.id)) Sound.play("order"); } }, "Send") : h("button", { onclick: () => Main.callHome(own) }, "Call home")
          : h("small", {}, "Needs a hero"))));
  }

  return { open, turn, close, draw, loot, isReady, get isOpen() { return isOpen; }, get key() { return Sea.isTab && SeaFight.isOn ? key : undefined; } };
})();
