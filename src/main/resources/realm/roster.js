"use strict";
/* All heroes of the game in the window of the heroes: one row of cards for each category, and who a missing hero is. */
const Roster = {};
{
  const LEVELS = ["COMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC"];
  const pic = (name, props) => Panel.picture(name, props);
  const label = level => Realm.rules.rarities[LEVELS.indexOf(level)];
  const idsOf = level => Object.keys(Realm.rules.heroes).filter(id => Realm.rules.heroes[id].rarity === level);

  /** The categories, and the cards of the one that the chosen hero has. {@code picked} has the cards with a frame. */
  function draw(own, hero, choose, picked) {
    const level = Realm.rules.heroes[hero].rarity;
    return [
      h("ul", { class: "ranks", key: "ranks" }, LEVELS.map(one => {
        const ids = idsOf(one);
        return h("li", { key: one }, h("button", { class: one, "aria-pressed": String(one === level), onclick: () => one !== level && choose(ids.find(id => own.has(id)) ?? ids[0]) }, label(one), h("small", {}, `${ids.filter(id => own.has(id)).length}/${ids.length}`)));
      })),
      h("ul", { class: "cards", key: level }, idsOf(level).map(id => card(id, own.get(id), picked.has(id), choose))),
      level === "MYTHIC" && runes()
    ];
  }

  function card(id, x, isChosen, choose) {
    const rule = Realm.rules.heroes[id];
    return h("li", { key: id }, h("button", { class: `card ${rule.rarity} ${x ? Recycle.isOn && x.unit ? "away" : "" : "unknown"}`, "aria-pressed": String(isChosen), "aria-label": x ? null : `${rule.label}, not in your town`, onclick: () => choose(id) },
      pic(`hero:${id}`), h("b", {}, rule.label.split(" ").at(-1)), x && h("small", {}, Recycle.isOn ? `${x.allCards} ${x.allCards === 1 ? "card" : "cards"}` : `Level ${x.level}`)));
  }

  /** The way to the next mythic hero. */
  function runes() {
    const have = Realm.state.runes, need = Realm.rules.chest.runes;
    return h("section", { class: "runes MYTHIC", key: "runes" }, pic("sign:rune"), h("b", {}, `${have}/${need}`), Panel.meter(have / need, true),
      h("p", {}, `${need} runes call a mythic hero. A titan leaves 3 runes, and a dungeon 1. One royal chest in ${Realm.rules.chest.mythic} has a mythic hero too.`));
  }

  /** A hero who is not in the town yet: what the player can hope for. */
  function lure(id, hasHall) {
    const rule = Realm.rules.heroes[id];
    return h("section", { class: "details lure" }, h("span", { class: `portrait unknown ${rule.rarity}` }, pic(`hero:${id}`)),
      h("div", { class: "facts" }, h("h2", {}, `${rule.label} ${rule.title}`), h("p", { class: `rank ${rule.rarity}` }, label(rule.rarity)), h("p", { class: "talent" }, rule.talent),
        h("div", { class: "gift", title: `Again after ${Math.round(Research.sooner("FOCUS", rule.power.rest) / 10)} seconds` }, pic(`sign:p${rule.power.id}`), h("p", {}, h("b", {}, rule.power.label), rule.power.effect)),
        rule.isFromStory && h("p", {}, "Comes with the story The Last Flame."),
        !hasHall && !rule.isFromStory && h("p", {}, "Build a hall of heroes. Your first hero comes with it.")));
  }

  Object.assign(Roster, { LEVELS, draw, lure });
  Object.assign(Pictures.SIGNS, {
    rune() {
      const { poly, stroke, oval } = Pictures.pen;
      oval(16, 28, 12, 3, "rgb(0 0 0 / .35)"); poly([[8, 28], [6, 10], [12, 2], [22, 3], [26, 11], [24, 28]], "#6f6a78"); poly([[17, 2.6], [22, 3], [26, 11], [24, 28], [17, 28]], "#524d5c");
      stroke([[13, 24], [13, 8], [20, 13], [13, 17]], "rgb(255 122 140 / .45)", 5); stroke([[13, 24], [13, 8], [20, 13], [13, 17]], "#ffb3bd", 1.9);
    }
  });
}
