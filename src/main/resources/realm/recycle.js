"use strict";
/* Some heroes of one category become one hero of the next category. It is a part of the window of the heroes. */
const Recycle = { isOn: false, picked: new Set() };
{
  const pic = (name, props) => Panel.picture(name, props);
  const ownOf = id => Realm.state.heroes.find(x => x.id === id);
  /** The heroes for whom the player clicked one time already. */
  let sure = null;

  function start() { Recycle.isOn = true; clear(); Hall.draw(); }
  function clear() { Recycle.picked.clear(); sure = null; }
  function stop() { Recycle.isOn = false; clear(); }
  /** Only heroes in the hall can leave the town. */
  function toggle(id) {
    if (Recycle.picked.has(id)) Recycle.picked.delete(id);
    else if (ownOf(id)?.unit === 0) Recycle.picked.add(id);
    sure = null;
  }

  async function finish() {
    const ids = [...Recycle.picked].join();
    if (sure !== ids) { sure = ids; Hall.draw(); return; }
    if (await Main.order("recycle", ids)) stop(); else sure = null;
    Hall.draw();
  }

  function panel(level) {
    for (const id of Recycle.picked) if (ownOf(id)?.unit !== 0) toggle(id);
    const i = Roster.LEVELS.indexOf(level), need = Realm.rules.smithy.recycle[i], heroes = [...Recycle.picked].map(ownOf), cards = heroes.reduce((sum, x) => sum + x.allCards, 0);
    const isAway = Realm.state.heroes.some(x => x.unit && Realm.rules.heroes[x.id].rarity === level), back = h("button", { onclick: () => { stop(); Hall.draw(); } }, "Back");
    if (!need) return h("section", { class: "recycle", key: "recycle" }, h("h2", {}, "Recycle heroes"), h("p", {}, "Nobody is better than a mythic hero."), h("div", { class: "do" }, back));
    const next = Roster.LEVELS[i + 1], best = Math.floor(Math.max(0, ...heroes.map(x => x.level)) / 2), isSure = heroes.length > 0 && sure === [...Recycle.picked].join();
    return h("section", { class: "recycle", key: "recycle" }, h("h2", {}, "Recycle heroes"),
      h("div", { class: "swap" },
        h("ul", { class: level }, heroes.length ? heroes.map(x => h("li", { key: x.id }, h("button", { class: "mini", "aria-label": `Keep ${Realm.rules.heroes[x.id].label}`, onclick: () => { toggle(x.id); Hall.draw(); } }, pic(`hero:${x.id}`)))) : h("li", { key: "none" }, "Choose heroes above")),
        h("span", { class: "arrow", "aria-hidden": "true" }, "→"),
        h("div", { class: `prey ${next}` }, pic("sign:unknown"), h("b", {}, `One ${Realm.rules.rarities[i + 1].toLowerCase()} hero`), best > 1 && h("small", {}, `Starts at level ${best}`))),
      h("p", { class: "count" }, Panel.meter(Math.min(1, cards / need), true), `${cards}/${need} cards`, cards > need && h("strong", {}, `${cards - need} more than you need`)),
      isAway && h("p", {}, "Heroes on the map or on a mission cannot leave."),
      heroes.some(x => x.gear.length) && h("p", {}, "Their things go to your inventory."),
      h("div", { class: "do" }, h("button", { class: isSure ? "main again" : "main", disabled: cards < need, onclick: finish }, isSure ? `${heroes.length === 1 ? "This hero leaves" : `These ${heroes.length} heroes leave`} for ever. Recycle?` : "Recycle"), back));
  }

  Object.assign(Recycle, { start, stop, clear, toggle, panel });
}
