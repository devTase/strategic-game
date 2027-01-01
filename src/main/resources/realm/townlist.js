"use strict";
/* The bar at the right side, always on the map: the buildings that can go up with the step to the next age, and the researches (studylist.js).
   The engine says why something must wait (state.holds and state.step). */
const TownList = {
  /** True if the list shows each building, and not only the ones that can go up now. */
  isAll: false,
  /** The kinds whose group is open. */
  open: new Set(),
  /** The sections that the player folded. Null until the first picture. */
  folded: null,
  KEY: "realm.bar",

  /** A phone has little room, so both sections start folded there. */
  read() {
    try { this.folded = new Set(JSON.parse(localStorage.getItem(this.KEY)) ?? (Topbar.isPhone ? ["Buildings", "Researches"] : [])); }
    catch (e) { console.warn(e); this.folded = new Set(); }
  },
  fold(name) {
    this.folded.has(name) ? this.folded.delete(name) : this.folded.add(name);
    try { localStorage.setItem(this.KEY, JSON.stringify([...this.folded])); } catch (e) { console.warn(e); }
    this.draw(); Dock.draw();
  },
  turn(isAll) { this.isAll = isAll; this.draw(); },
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

  /** One group for each kind, with the town center first. A town center that waits for the next age has the line of this step. */
  kinds() {
    const all = (this.isAll ? this.own() : this.ready()).filter(s => s.id !== Realm.state.step?.site), order = Object.keys(Realm.rules.structures);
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
    return h("span", { class: "aside" },
      h("button", { class: "show", title: "Show on the map", "aria-label": `Show ${label} on the map`, onclick: () => this.show(target) }, "◎"),
      isGroup && h("button", { class: "choose", title: "Choose one", "aria-label": `Choose one ${label}`, "aria-expanded": String(isOpen), onclick: () => this.toggle(structure) }, isOpen ? "▴" : "▾"));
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

  // --- The step to the next age

  /** True if the town can start the next age now. */
  isStepReady: () => Realm.state.step?.hold?.length === 0,
  async advance() { if (await Main.order("advance", Realm.state.step.site)) Sound.play("order"); },

  /** The line of the town center after the last level of its age. */
  step() {
    const { step, age } = Realm.state; if (!step || !(this.isAll || this.isStepReady() || step.part != null)) return null;
    const next = Realm.rules.ages[age + 1], site = Realm.sites.get(step.site), isBusy = step.part != null;
    return h("li", { key: "step", class: `age ${isBusy ? "busy" : this.isStepReady() ? "ready" : step.hold[0] ? "held" : "poor"}` },
      h("button", { class: "raise", disabled: isBusy, onclick: () => this.advance() },
        h("span", { class: "face" }, this.picture(`site:TOWN_CENTER:${age + 1}`), h("b", {}, site.level + 1)),
        h("span", { class: "text" }, h("span", { class: "name" }, `Advance to the ${next.label}`), isBusy ? Panel.meter(step.part, true) : [this.price(next.price), step.hold[1] && h("small", { class: "why" }, step.hold[1])])),
      this.side(site));
  },

  // --- All at once

  /** The age first, if the town can pay it, and then the buildings with the goods that are left, from the lowest level. */
  async raiseEverything() {
    const { stock, age } = Realm.state, isNext = this.isStepReady(), price = isNext ? Realm.rules.ages[age + 1].price : [0, 0, 0, 0];
    const all = this.own().filter(s => this.isFree(s)).sort(this.byLevel);
    if (isNext) await this.advance();
    if (all.some(s => s.next.every((p, i) => p <= stock[i] - price[i]))) await this.raise(all);
  },
  raiseAll() {
    return h("button", { class: "raiseall", key: "raiseall", disabled: !this.count(), onclick: () => this.raiseEverything() }, "Raise all that you can pay");
  },
  async automate() { if (await Main.order("autoraise", Realm.state.pass.isAutoRaise ? "no" : "yes")) Sound.play("select"); },
  automatic() {
    return CrownPass.automatic(Realm.state.pass.isAutoRaise, "The town raises the cheapest building that you can pay", () => this.automate());
  },
  count() { return this.ready().length + this.isStepReady(); },

  // --- The bar

  tabs() {
    return h("div", { class: "tabs", role: "tablist" }, [["Ready", false], ["All", true]].map(([label, isAll]) => h("button", { key: label, role: "tab", "aria-selected": String(this.isAll === isAll), onclick: () => this.turn(isAll) }, label)));
  },
  buildings() {
    const lines = [this.step(), this.lines()].flat(3).filter(Boolean);
    return [lines.length ? h("ul", { key: `list${this.isAll}` }, lines) : h("p", { key: "none", class: "why" }, "You cannot raise anything now"), this.raiseAll(), this.automatic()];
  },

  /** A heading folds its section, and shows how many things can start now. */
  section(name, face, count, tools, body) {
    const isOpen = !this.folded.has(name);
    return h("section", { key: name, class: isOpen ? "open" : null },
      h("div", { class: "top" }, h("button", { class: "fold", "aria-expanded": String(isOpen), "aria-label": `${name}, ${count}`, onclick: () => this.fold(name) }, this.picture(face), h("span", {}, name), h("i", { class: count ? "some" : null }, count)), isOpen && tools),
      isOpen && body());
  },
  isGone() { return !this.own().length || Boolean(Realm.state.lords[0][2]); },
  /** True if the bar shows more than its headings. */
  isOpen() { return Boolean(this.folded) && !this.isGone() && this.folded.size < 2; },

  draw() {
    const box = document.getElementById("townlist"); if (!this.folded) this.read();
    box.hidden = this.isGone(); if (box.hidden) return;
    patch(box, this.section("Buildings", "site:HOUSE", this.count(), this.tabs(), () => this.buildings()),
      this.section("Researches", "sign:study", StudyList.count(), StudyList.tools(), () => StudyList.body()));
  },
};
