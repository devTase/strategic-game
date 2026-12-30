"use strict";
/* The list of all dungeons with their relics. dungeon.js has the rooms. */
const Dens = {};
{
  const pic = (name, props) => Panel.picture(name, props);
  const entrances = () => [...Realm.nodes.values()].filter(n => Realm.denOf(n));
  const levelOf = den => Realm.state.relics[Realm.rules.relics.findIndex(r => r.id === den.relic)];

  function list(close) {
    const s = Realm.state, all = Object.entries(Realm.rules.dens), near = new Map(entrances().map(n => [Realm.denOf(n), n]));
    return h("div", { key: "list", class: "book dens" }, h("header", {}, h("h1", {}, "Dungeons"), h("button", { class: "plain close", onclick: close }, "Close")),
      h("ul", {}, all.map(([id, den]) => {
        const relic = Realm.rules.relics.find(r => r.id === den.relic), level = levelOf(den), node = near.get(id);
        return h("li", { key: id }, pic(`growth:${id}`), h("div", {}, h("h2", {}, den.label), h("p", { title: "The strength that your group needs" }, pic("sign:attack"), den.needs[s.age], h("span", {}, `${den.rooms} rooms`))),
          h("div", { class: level ? "relic" : "relic none" }, pic(`sign:${relic.id}`), h("div", {}, h("b", {}, relic.label), h("small", {}, relic.effect), h("span", { class: "dots", "aria-label": `Level ${level} of ${relic.levels}` }, Array.from({ length: relic.levels }, (_, i) => h("i", { class: i < level ? "on" : null }))))),
          node ? h("button", { class: "main", onclick: () => { close(); Main.choose([node.id]); MapView.look(node.x, node.y); } }, "Show") : h("span", { class: "soft" }, "Not found"));
      })));
  }

  Object.assign(Dens, { entrances, list });
}
