"use strict";
/* The companions: eggs in their nests, and the animals that go with the heroes. */
const Stable = (() => {
  const box = document.getElementById("stable"), pic = (name, props) => Panel.picture(name, props), LEVELS = ["COMMON", "RARE", "EPIC", "LEGENDARY"];
  let isOpen = false;

  function open() { Books.close(); isOpen = true; box.hidden = false; draw(); box.querySelector(".close")?.focus(); }
  function close() { isOpen = false; box.hidden = true; }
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
      h("ul", { class: "beasts" }, Object.entries(Realm.rules.beasts).map(([id, rule]) => beast(id, rule, own.get(id))))));
  }

  function nest(egg, i) {
    if (!egg) return h("li", { key: `empty${i}`, class: "empty" });
    const [id, rarity, left, gems] = egg, isPoor = left > 0 && gems > Realm.state.gems;
    return h("li", { key: id, class: `${rarity} ${left ? "" : "ready"}` }, pic(eggOf(rarity)), h("small", {}, left ? clock(left) : "Ready"), Panel.meter(1 - left / Realm.rules.eggs[LEVELS.indexOf(rarity)], true),
      h("button", { class: left ? isPoor ? "poor" : null : "main", onclick: () => Main.order("hatch", id) }, "Hatch", left > 0 && [pic("sign:gem"), gems]));
  }

  function beast(id, rule, pet) {
    if (!pet) return h("li", { key: id, class: `${rule.rarity} unknown` }, pic(`pet:${rule.kind}:1`), h("div", {}, h("small", {}, Realm.rules.rarities[LEVELS.indexOf(rule.rarity)]), h("p", {}, "Still in an egg")));
    const heroes = Realm.state.heroes;
    return h("li", { key: id, class: rule.rarity }, pic(`pet:${rule.kind}:${pet.stage}`), h("div", {}, h("h2", {}, rule.names[pet.stage]), h("p", { class: "level" }, `Level ${pet.level}`, pet.next > 0 && h("small", {}, `Grows at ${pet.next}`)), Panel.meter(pet.experience, true),
        h("ul", { class: "stats" }, h("li", { title: "Health" }, pic("sign:heart"), pet.hp), h("li", { title: "Attack" }, pic("sign:attack"), pet.attack), pet.rest > 0 && h("li", { class: "warn" }, `Rests ${clock(pet.rest)}`)), h("p", {}, rule.effect)),
      h("div", { class: "masters", role: "group", "aria-label": `The hero of ${rule.names[pet.stage]}` }, heroes.length ? heroes.map(x => { const isMine = pet.master === x.id, other = Realm.state.pets.find(p => p.master === x.id && p !== pet);
        return h("button", { key: x.id, class: `mini ${other ? "taken" : ""}`, "aria-pressed": String(isMine), title: `${Realm.rules.heroes[x.id].label}${other ? `, now with ${Realm.rules.beasts[other.beast].names[other.stage]}` : ""}`, onclick: async () => { if (await Main.order(...(isMine ? ["follow", id] : ["follow", id, x.id]))) Sound.play("order"); } }, pic(`hero:${x.id}`)); }) : h("p", {}, "Goes with a hero, and you have none yet")));
  }

  return { open, close, draw, button, get isOpen() { return isOpen; } };
})();
