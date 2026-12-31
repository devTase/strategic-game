"use strict";
/* The list of all buildings with levels, at the right side. The engine says why one must wait (state.holds). */
const TownList = {
  SAVED: "realm.townlist",
  /** The kinds whose group is open. */
  open: new Set(),
  /** Null until the first picture, then what the page remembers. */
  isFolded: null,

  read() { try { return localStorage.getItem(this.SAVED) === "folded"; } catch (e) { console.warn(e); return false; } },
  fold() {
    this.isFolded = !this.isFolded;
    try { localStorage.setItem(this.SAVED, this.isFolded ? "folded" : "open"); } catch (e) { console.warn(e); }
    this.draw();
  },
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
  picture: name => h("canvas", { picture: name, "aria-hidden": "true" }),

  /** One group for each kind, with the town center first. */
  kinds() {
    const all = this.own(), order = Object.keys(Realm.rules.structures);
    const rank = s => s === "TOWN_CENTER" ? -1 : order.indexOf(s);
    return [...new Set(all.map(s => s.structure))].sort((a, b) => rank(a) - rank(b)).map(structure => [structure, all.filter(s => s.structure === structure).sort((a, b) => a.id - b.id)]);
  },

  async raise(sites) { if (await Main.order("improve", sites.map(s => s.id).join(","))) Sound.play("order"); },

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

  draw() {
    const box = document.getElementById("townlist");
    this.isFolded ??= this.read();
    box.hidden = !this.own().length || Boolean(Realm.state.lords[0][2]);
    box.className = this.isFolded ? "folded" : "open";
    const label = this.isFolded ? "Show your buildings" : "Hide the list";
    const toggle = h("button", { class: "fold", key: "fold", title: label, "aria-label": label, "aria-expanded": String(!this.isFolded), onclick: () => this.fold() }, this.isFolded ? this.picture("sign:levels") : "»");
    patch(box, h("div", { class: "head", key: "head" }, !this.isFolded && this.raiseAll(), toggle), !this.isFolded && h("ul", { key: "list" }, this.lines()));
  },
};
