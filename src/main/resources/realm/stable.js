"use strict";
/* The companions: eggs in their nests, and the animals that go with the heroes. */
const Stable = (() => {
  const box = document.getElementById("stable"), pic = (name, props) => Panel.picture(name, props), LEVELS = Roster.LEVELS;
  let isOpen = false;

  function open() { Books.close(); isOpen = true; box.hidden = false; draw(); box.querySelector(".close")?.focus(); }
  function close() { isOpen = false; Beasts.forget(); box.hidden = true; }
  const eggOf = rarity => `sign:egg${LEVELS.indexOf(rarity)}`, isReady = egg => egg[2] === 0;

  /** The button on the map. It calls when an egg can hatch. */
  function button() {
    const { eggs, pets } = Realm.state, count = eggs.filter(isReady).length, next = eggs.find(isReady) ?? eggs[0];
    if (!eggs.length && !pets.length) return false;
    const pet = pets.find(p => p.unit) ?? pets[0];
    return h("button", { key: "stable", class: `hero ${count ? "calls" : ""}`, title: "Companions (L)", "aria-label": count ? `Companions, ${count} eggs can hatch` : "Companions", onclick: open }, pic(count || !pet ? eggOf(next[1]) : `pet:${Realm.rules.beasts[pet.beast].kind}:${pet.stage}`), count > 0 && h("b", {}, count));
  }

  function draw() {
    if (!isOpen || !Realm.state) return;
    const s = Realm.state, own = new Map(s.pets.map(p => [p.beast, p]));
    patch(box, h("div", { class: "book ranch" },
      h("header", {}, h("h1", {}, "Companions"), h("span", { class: "purse" }, pic("sign:gem"), s.gems), h("button", { class: "plain close", onclick: close }, "Close")),
      h("ol", { class: "nests", "aria-label": "Eggs" }, Array.from({ length: Realm.rules.nests }, (_, i) => nest(s.eggs[i], i))),
      !s.eggs.length && !own.size && h("p", {}, "Bosses, dungeons and chests on the map have eggs."),
      LEVELS.map((rarity, i) => Beasts.category(rarity, Realm.rules.rarities[i], own, draw))));
  }

  function nest(egg, i) {
    if (!egg) return h("li", { key: `empty${i}`, class: "empty" });
    const [id, rarity, left, gems] = egg, isPoor = left > 0 && gems > Realm.state.gems;
    return h("li", { key: id, class: `${rarity} ${left ? "" : "ready"}` }, pic(eggOf(rarity)), h("small", {}, left ? clock(left) : "Ready"), Panel.meter(1 - left / Research.sooner("WARM_NESTS", Realm.rules.eggs[LEVELS.indexOf(rarity)]), true),
      h("button", { class: left ? isPoor ? "poor" : null : "main", onclick: () => Main.order("hatch", id) }, "Hatch", left > 0 && [pic("sign:gem"), gems]));
  }

  return { open, close, draw, button, get isOpen() { return isOpen; } };
})();
