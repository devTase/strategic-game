"use strict";
/* The tab for the materials: what the town has, where it comes from, and what the smith makes of it. */
const Smithy = {};
{
  const pic = (name, props) => Panel.picture(name, props), number = n => n.toLocaleString("en-US");
  let slot = "WEAPON", level = "COMMON";

  const buffs = n => n === 0 ? "Sometimes a buff" : n === 1 ? "1 buff" : `${n} buffs`;
  const hasSmith = () => [...Realm.sites.values()].some(x => x.owner === 0 && x.structure === "BLACKSMITH" && x.built === 1);

  function draw() {
    const { parts } = Realm.state, gold = Realm.rules.parts.reduce((sum, p, i) => sum + p.gold * parts[i], 0), isSure = Inventory.isSure("parts");
    return [
      h("ul", { class: "stocks" }, Realm.rules.parts.map((p, i) => part(p, parts[i]))),
      gold > 0 && h("button", { class: isSure ? "all again" : "all", onclick: () => Inventory.confirm("parts", "sellparts") }, isSure ? `Sell all materials for ${number(gold)} gold?` : ["Sell all", pic("stuff:2"), number(gold)]),
      forge(parts)
    ];
  }

  function part(p, count) {
    const isSure = Inventory.isSure(p.id), gold = p.gold * count;
    return h("li", { key: p.id, class: count ? null : "none" }, pic(`sign:m${p.id}`), h("strong", {}, number(count)), h("b", {}, p.label), h("small", {}, p.source),
      count > 0 && h("button", { class: isSure ? "again" : null, "aria-label": `Sell all ${p.label} for ${gold} gold`, onclick: () => Inventory.confirm(p.id, "sellparts", p.id) }, isSure ? "Sell all?" : "Sell", pic("stuff:2"), number(gold)));
  }

  function forge(parts) {
    const i = Roster.LEVELS.indexOf(level), next = Realm.rules.smithy.forge[slot][i], needs = next.parts.map((n, k) => [`sign:m${Realm.rules.parts[k].id}`, parts[k], n, Realm.rules.parts[k].label]).concat([["stuff:2", Math.floor(Realm.state.stock[2]), next.gold, "Gold"]]).filter(([, , n]) => n > 0);
    return h("section", { class: "forge" },
      h("div", { class: "filter" }, h("h2", {}, "Make a thing"), Inventory.chips("Place", Inventory.slots(), slot, id => { slot = id; }), Inventory.chips("Category", Inventory.levels(), level, id => { level = id; })),
      h("div", { class: `made ${level}` }, pic(Things.signOf(slot)), h("b", {}, next.name), h("small", {}, buffs(next.buffs))),
      h("ul", { class: "needs" }, needs.map(([picture, have, need, label]) => h("li", { key: picture, class: have < need ? "poor" : null, title: label }, pic(picture), `${number(Math.min(have, need))}/${number(need)}`))),
      hasSmith() ? h("button", { class: "main", disabled: needs.some(([, have, need]) => have < need), onclick: async () => { if (await Main.order("forge", slot, level)) Sound.play(`chest${i}`); } }, "Make") : h("p", {}, "Needs a blacksmith"));
  }

  Object.assign(Smithy, { draw, buffs });
}
