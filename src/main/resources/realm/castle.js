"use strict";
/* The soldiers who live in the castle: how many train together, the way in and out, and their part in the window of the squads. */
const Castle = {
  /** The place of the group in {@code SIZES}: so many soldiers train with one click. */
  size: 0,
  SIZES: [1, 10, 100, 1000],
  state: () => Realm.state.muster.castle,
  lives: kind => { const rule = Realm.rules.kinds[kind]; return Boolean(rule.home) && !rule.isShip && !rule.isTrader && !rule.isWorker && kind !== "VILLAGER"; },
  /** How many of this kind train together now. */
  many(kind) { return this.state().isOpen && this.lives(kind) ? this.SIZES[this.size] : 1; },

  // --- The card of a building and of soldiers

  train(site, kind, isMany) { const many = this.many(kind); if (many === 1) Main.train(site, kind, isMany ? 5 : 1); else Main.repeat(isMany ? 5 : 1, "drill", site.id, kind, many); },
  /** The button of a kind: its price is the one of the group. */
  button(kind, order) { const many = this.many(kind); return many === 1 ? order : { ...order, mark: `×${many}`, price: order.price.map(p => p * many) }; },
  orders(site, units, put) {
    const isOpen = this.state().isOpen, isBarracks = site?.owner === 0 && site.built === 1 && Object.entries(Realm.rules.kinds).some(([name, kind]) => kind.home === site.structure && this.lives(name));
    if (isOpen && isBarracks) put(10, { picture: "sign:group", mark: `×${this.SIZES[this.size]}`, label: "Soldiers for each click", text: "They go into the castle and need no houses", act: () => { this.size = (this.size + 1) % this.SIZES.length; Panel.draw(); } });
    if (isOpen && site?.owner === 0 && site.structure === "CASTLE" && site.built === 1) put(1, { picture: "sign:squad", label: "Call soldiers", text: "Squads from the soldiers in the castle", act: () => Squads.open() });
    const home = units.filter(u => u.owner === 0 && !u.hero && this.lives(u.kind));
    if (isOpen && home.length) put(8, { picture: "sign:gohome", label: "Into the castle", text: "They rest there and need no houses", act: () => this.goIn(home) });
  },
  goIn(units) { return Main.order("goin", units.map(u => u.id).join(",")); },

  // --- The window of the squads

  /** How many live in the castle, and how many of them are on the map. */
  line() {
    const { isOpen, total, out, most } = this.state(); if (!isOpen && !total) return null;
    return h("ul", { class: "stats castle" }, h("li", {}, h("canvas", { picture: "sign:garrisoned" }), h("span", {}, "In the castle"), h("b", {}, total)), h("li", { title: "So many soldiers from the castle can be on the map" }, h("canvas", { picture: "sign:people" }), h("span", {}, "On the map"), h("b", {}, `${out}/${most}`)));
  },
  /** Who is missing in this squad and lives in the castle. */
  waiting(squad) { return Object.entries(squad.lines).reduce((n, [kind, [, , , missing]]) => n + Math.min(missing, this.state().counts[kind] ?? 0), 0); },
  actions(squad, number) {
    const { isOpen, out, most } = this.state(), waiting = Math.min(this.waiting(squad), most - out), here = Realm.state.squads[number - 1].units.map(id => Realm.units.get(id)).filter(u => u && !u.hero && this.lives(u.kind));
    return [waiting > 0 && h("button", { class: "main", disabled: Boolean(squad.busy), onclick: () => Squads.order("callout", number) }, `Call ${waiting} from the castle`),
      isOpen && here.length > 0 && h("button", { disabled: Boolean(squad.busy), onclick: () => this.goIn(here).then(() => Squads.draw()) }, "Into the castle")];
  },
};
