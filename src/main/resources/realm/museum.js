"use strict";
/* The museum: the maps with their hunt for treasure, the collections, and the medals of the town. */
const Museum = (() => {
  const box = document.getElementById("museum"), pic = (name, props) => Panel.picture(name, props), METALS = ["", "Bronze", "Silver", "Gold"];
  let isOpen = false;

  function open() { Books.close(); isOpen = true; box.hidden = false; draw(); box.querySelector(".close")?.focus(); }
  function close() { isOpen = false; box.hidden = true; }

  const levelOf = i => Realm.rules.medals[i].amounts.filter(a => a <= Realm.state.medals[i][1]).length, isWaiting = i => levelOf(i) > Realm.state.medals[i][0];
  const canRead = () => !Realm.state.hunt && Realm.state.pieces >= Realm.rules.pieces;

  /** The button on the map: medals that wait, and a map that is complete. */
  function button() {
    const s = Realm.state, count = s.medals.filter((_, i) => isWaiting(i)).length + canRead();
    if (!count && !s.hunt && !s.pieces && !s.finds.length && !s.hasMuseum && !s.medals.some(([taken]) => taken)) return false;
    return h("button", { key: "museum", class: `hero ${count ? "calls" : ""}`, title: "Museum (I)", "aria-label": count ? `Museum, ${count} for you` : "Museum", onclick: open }, pic(s.hunt || canRead() ? "sign:piece" : "sign:museum"), count > 0 && h("b", {}, count));
  }

  function draw() {
    if (!isOpen || !Realm.state) return;
    patch(box, h("div", { class: "book gallery" },
      h("header", {}, h("h1", {}, "Museum"), h("span", { class: "purse" }, pic("sign:gem"), Realm.state.gems), h("button", { class: "plain close", onclick: close }, "Close")),
      chase(), h("ul", { class: "troves" }, Realm.rules.troves.map(trove)), h("ul", { class: "medals", "aria-label": "Medals" }, Realm.rules.medals.map(medal))));
  }

  /** The hunt: pieces of a map first, and then one clue after the other. */
  function chase() {
    const { hunt, pieces } = Realm.state, most = Realm.rules.pieces;
    if (hunt) return h("section", { key: "hunt", class: "chase" }, pic("sign:piece"), h("div", {}, h("h2", {}, `Clue ${hunt.step} of ${hunt.steps}`), h("p", {}, hunt.spot ? "Your hero sees the place" : hunt.clue)), h("button", { class: "main", onclick: () => { close(); MapView.look(...(hunt.spot ?? hunt.circle)); } }, "Show"));
    return h("section", { key: "map", class: "chase" }, h("div", { class: "pieces" }, Array.from({ length: most }, (_, i) => pic("sign:piece", { class: i < pieces ? null : "none" }))),
      h("div", {}, h("h2", {}, "Treasure map"), h("p", {}, pieces >= most ? "A hero can follow it and dig" : `${pieces} of ${most} pieces. Chests, bosses, dungeons and missions have them`)),
      h("button", { class: "main", disabled: pieces < most, onclick: async () => { if (await Main.order("map")) { Sound.play("chest1"); } } }, "Read"));
  }

  function trove(t) {
    const own = t.finds.filter(f => Realm.state.finds.includes(f)), isFull = own.length === t.finds.length;
    return h("li", { key: t.id, class: isFull ? "full" : null }, h("h2", {}, t.label), h("div", { class: "finds" }, t.finds.map(f => h("span", { title: own.includes(f) ? Realm.rules.finds[f] : null }, pic(`sign:${f}`, { class: own.includes(f) ? null : "none" })))),
      h("p", { class: isFull && Realm.state.hasMuseum ? "good" : null }, isFull && !Realm.state.hasMuseum ? "Build the museum to use it" : t.effect));
  }

  function medal(m, i) {
    const [taken, done] = Realm.state.medals[i], level = levelOf(i), isNew = level > taken, next = m.amounts[Math.min(taken, m.amounts.length - 1)], isAll = taken === m.amounts.length;
    return h("li", { key: m.id, class: isNew ? "new" : null }, pic(`sign:medal${taken}`), h("div", {}, h("h3", {}, m.label), h("small", {}, m.text), !isNew && !isAll && h("span", { class: "part" }, Panel.meter(done / next, true), `${short(done)}/${short(next)}`)),
      isNew && h("button", { class: "main", "aria-label": `Take the ${METALS[taken + 1].toLowerCase()} medal`, onclick: async () => { if (await Main.order("medal", m.id)) Sound.play(`chest${taken}`); } }, pic("sign:gem"), `+${Realm.rules.medalGems[taken]}`));
  }
  const short = n => n >= 10000 ? `${Math.floor(n / 1000)}k` : String(n);

  return { open, close, draw, button, get isOpen() { return isOpen; } };
})();
