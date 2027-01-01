"use strict";
/* The list of all buildings with levels, at the right side: the ones that can go up now, or all. The engine says why one must wait (state.holds). */
const TownList = {
  /** True if the list shows each building, and not only the ones that can go up now. */
  isAll: false,
  /** True after the player raised something in the short list. It closes when nothing is left. */
  hasRaised: false,
  /** The kinds whose group is open. */
  open: new Set(),

  /** A list that opens shows what can go up. With nothing ready it shows all, with the reasons. */
  start() { this.isAll = !this.ready().length; this.hasRaised = false; },
  turn(isAll) { this.isAll = isAll; this.hasRaised = false; this.draw(); },
  toggle(structure) {
    this.open.has(structure) ? this.open.delete(structure) : this.open.add(structure);
    this.draw();
  },

  own: () => [...Realm.sites.values()].filter(s => s.owner === 0 && s.level),
  byLevel: (a, b) => a.level - b.level || a.id - b.id,
  /** 1 if a rule stops it, 0 if only the price does, and nothing if it can go up. */
  holdOf: site => Realm.state.holds[site.id],
  /** The rules permit the next level. The price can still be too high. */
  isFree(site) { return site.built === 1 && Boolean(site.next) && this.holdOf(site)?.[0] !== 1; },
  /** What can go up now with the goods in the stock. */
  ready() { return this.own().filter(s => this.isFree(s) && !this.holdOf(s)); },
  picture: name => h("canvas", { picture: name, "aria-hidden": "true" }),

  /** One group for each kind, with the town center first. */
  kinds() {
    const all = this.isAll ? this.own() : this.ready(), order = Object.keys(Realm.rules.structures);
    const rank = s => s === "TOWN_CENTER" ? -1 : order.indexOf(s);
    return [...new Set(all.map(s => s.structure))].sort((a, b) => rank(a) - rank(b)).map(structure => [structure, all.filter(s => s.structure === structure).sort((a, b) => a.id - b.id)]);
  },

  async raise(sites) {
    if (!await Main.order("improve", sites.map(s => s.id).join(","))) return;
    this.hasRaised = true; Sound.play("order");
  },

  show(site) {
    const { size } = Realm.rules.structures[site.structure];
    Main.choose([site.id]); MapView.look(site.x + size / 2, site.y + size / 2);
  },

  price(cost) { return h("span", { class: "cost" }, cost.map((p, i) => p > 0 && h("span", { class: p > Realm.state.stock[i] ? "short" : null }, this.picture(`stuff:${i}`), p))); },

  bar: (part, label) => h("span", { class: "work" }, Panel.meter(part, true), h("span", {}, label)),

  /** What a line says below the name. The target is the building that a click raises. */
  status(sites, target) {
    const working = sites.filter(s => s.rise).sort((a, b) => a.rise[0] - b.rise[0])[0], build = sites.find(s => s.built < 1);
    const work = working && this.bar(1 - working.rise[0] / working.rise[1], clock(working.rise[0])), hold = this.holdOf(target)?.[1];
    if (this.isFree(target)) return [this.price(target.next), hold && h("small", { class: "why" }, hold), work];
    if (working) return work;
    if (build) return this.bar(build.built, "Under construction");
    return [target.next && this.price(target.next), h("small", { class: "why" }, hold)];
  },

  /** The kind of line: it can go up now, it lacks goods, work goes on, or it must wait. */
  mood(sites, target) {
    if (this.isFree(target)) return this.holdOf(target) ? "poor" : "ready";
    return sites.some(s => s.rise || s.built < 1) ? "busy" : "held";
  },

  /** The large button of a line: a click raises the target. */
  main(sites, target, isReady) {
    const lowest = Math.min(...sites.map(s => s.level)), label = Realm.madeOf(target.structure, Realm.state.age).label;
    return h("button", { class: "raise", disabled: !isReady, "aria-label": `Raise ${label}, level ${lowest}`, onclick: () => this.raise([target]) },
      h("span", { class: "face" }, this.picture(`site:${target.structure}:${Realm.state.age}`), h("b", {}, lowest)),
      h("span", { class: "text" }, h("span", { class: "name" }, label, sites.length > 1 && h("em", {}, `×${sites.length}`)), this.status(sites, target)));
  },

  /** The small buttons of a line: the place on the map, and the buildings of a group. */
  side(target, isGroup) {
    const { structure } = target, label = Realm.madeOf(structure, Realm.state.age).label, isOpen = this.open.has(structure);
    return h("span", { class: "side" },
      h("button", { class: "show", title: "Show on the map", "aria-label": `Show ${label} on the map`, onclick: () => this.show(target) }, "◎"),
      isGroup && h("button", { class: "group", title: "Choose one", "aria-label": `Choose one ${label}`, "aria-expanded": String(isOpen), onclick: () => this.toggle(structure) }, isOpen ? "▴" : "▾"));
  },

  line(key, sites, isMember) {
    const ready = sites.filter(s => s.built === 1).sort(this.byLevel);
    const target = sites.filter(s => this.isFree(s)).sort(this.byLevel)[0] ?? ready[0] ?? sites[0];
    return h("li", { key, class: `${this.mood(sites, target)} ${isMember ? "member" : ""}` }, this.main(sites, target, ready.length > 0), this.side(target, sites.length > 1));
  },

  lines() {
    return this.kinds().flatMap(([structure, sites]) => [this.line(structure, sites),
      sites.length > 1 && this.open.has(structure) ? sites.map(s => this.line(`${structure}${s.id}`, [s], true)) : []]);
  },

  /** All that can go up, the lowest level first. The engine stops at the first one that the town cannot pay. */
  raiseAll() {
    const all = this.own().filter(s => this.isFree(s)).sort(this.byLevel);
    return h("button", { class: "all", disabled: !all.length || Boolean(this.holdOf(all[0])), onclick: () => this.raise(all) }, "Raise all that you can pay");
  },

  /** The first line of a list at the right side: what it shows, and the button that closes it. */
  head: (...parts) => h("div", { class: "head", key: "head" }, parts, h("button", { class: "shut", "aria-label": "Close the list", onclick: () => Dock.back() }, "×")),
  tabs() {
    return h("div", { class: "tabs", role: "tablist" }, [["Ready", false], ["All", true]].map(([label, isAll]) => h("button", { key: label, role: "tab", "aria-selected": String(this.isAll === isAll), disabled: !isAll && !this.ready().length, onclick: () => this.turn(isAll) }, label)));
  },

  /** The short list is at its end: it closes after the last work, or shows why the others wait. */
  finish() {
    if (this.hasRaised) Dock.turn("buildings"); else this.isAll = true;
  },

  draw() {
    const box = document.getElementById("townlist"), isGone = !this.own().length || Boolean(Realm.state.lords[0][2]);
    if (Dock.list === "buildings" && !isGone && !this.isAll && !this.ready().length) this.finish();
    box.hidden = Dock.list !== "buildings" || isGone; if (box.hidden) return;
    patch(box, this.head(this.tabs()), h("ul", { key: `list${this.isAll}` }, this.lines()), this.ready().length > 0 && this.raiseAll());
  },
};
