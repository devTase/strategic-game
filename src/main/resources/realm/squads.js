"use strict";
/* The window of the squads: the heroes of each one, the number of each kind of soldier, and the smart choice. */
const Squads = {
  isOpen: false,
  number: 1,
  /** The number of soldiers for the smart choice. */
  size: 12,
  /** Why the game refused the last order of this window. */
  no: null,
  box: document.getElementById("muster"),

  open(wish) { Books.close(); this.isOpen = true; this.number = wish ?? this.number; this.no = null; this.box.hidden = false; this.draw(); this.box.querySelector(".close")?.focus(); },
  close() { this.isOpen = false; this.box.hidden = true; },

  async order(...parts) {
    const isDone = await Main.order(...parts);
    this.no = isDone ? null : Main.refusal;
    if (isDone) Sound.play("order");
    this.draw();
  },

  /** Who is in this squad comes first, then the rarest and the strongest. */
  sorted(heroes) {
    const order = Realm.rules.rarities.map(r => r.toUpperCase()), rank = x => order.indexOf(Realm.rules.heroes[x.id].rarity), isIn = x => this.squadOf(x.id) === this.number;
    return [...heroes].sort((a, b) => isIn(b) - isIn(a) || rank(b) - rank(a) || b.level - a.level);
  },
  squadOf(champion) { return Realm.state.muster.squads.findIndex(x => x.heroes.includes(champion)) + 1; },

  tab(x, i) {
    const own = Realm.state.squads[i], busy = Realm.state.muster.squads[i].busy;
    return h("li", { key: x.number }, h("button", { class: busy ? "away" : null, "aria-pressed": String(x.number === this.number), title: busy, onclick: () => { this.number = x.number; this.no = null; this.draw(); } },
      Panel.picture(Panel.squadFace(x)), h("span", {}, h("b", {}, `Squad ${x.number}`), h("small", { title: "Strength" }, Panel.picture("sign:attack"), own.strength)),
      x.mission && h("em", {}, clock(x.left))));
  },

  note(hero) {
    const other = this.squadOf(hero.id);
    if (hero.unit < 0) return Conquest.placeOf(hero.id) ? `Governs ${Realm.rules.names[Conquest.placeOf(hero.id)]}` : "Away";
    if (other && other !== this.number) return `Squad ${other}`;
    if (hero.rest > 0) return `Rests ${clock(hero.rest)}`;
    return hero.unit ? null : "In the hall";
  },

  hero(x, busy) {
    const rule = Realm.rules.heroes[x.id], isIn = this.squadOf(x.id) === this.number, text = this.note(x);
    return h("li", { key: x.id },
      h("button", { class: `who ${rule.rarity}`, "aria-pressed": String(isIn), disabled: Boolean(busy) || x.unit < 0, title: `${rule.label} ${rule.title}`, onclick: () => this.order("appoint", this.number, x.id, isIn ? "no" : "yes") },
        Panel.picture(`hero:${x.id}`), h("span", {}, h("b", {}, rule.label), h("small", {}, `Level ${x.level}`, text && ` · ${text}`))),
      isIn && !x.unit && !x.rest && h("button", { class: "plain", title: "Call this hero to the map", onclick: () => this.order("summon", x.id) }, "Call"));
  },

  /** A button for one step down or up. With Shift the step is 5. */
  step(label, sign, disabled, act) {
    return h("button", { "aria-label": label, title: "With Shift: 5", disabled, onclick: e => act(e.shiftKey ? 5 : 1) }, sign);
  },

  kindRow(name, squad) {
    const rule = Realm.rules.kinds[name], [free, canTrain, castle] = Realm.state.muster.kinds[name] ?? [0, 0, 0], [wish, here, training, missing] = squad.lines[name] ?? [0, 0, 0, 0];
    const change = by => this.order("enlist", this.number, name, Math.max(0, wish + by)), isFull = wish >= Realm.state.muster.most || !canTrain && !free && !castle;
    return h("tr", { key: name, class: wish || here || training ? null : "none" },
      h("th", { scope: "row" }, Panel.picture(`unit:${name}`), rule.label),
      h("td", { class: "count" },
        this.step(`Fewer ${rule.label}`, "−", Boolean(squad.busy) || !wish, by => change(-by)), h("b", {}, wish),
        this.step(`More ${rule.label}`, "+", Boolean(squad.busy) || isFull, change)),
      h("td", {}, free || ""), h("td", {}, castle || ""), h("td", {}, here || ""), h("td", {}, training || ""), h("td", { class: missing ? "bad" : null }, missing || ""));
  },

  soldiers(squad) {
    const names = Object.keys(Realm.rules.kinds).filter(name => name in Realm.state.muster.kinds || name in squad.lines);
    return h("table", {},
      h("thead", {}, h("tr", {}, ["", "In the squad", "Free", "Castle", "Here", "In training", "Missing"].map((text, i) => h(i ? "th" : "td", {}, text)))),
      h("tbody", {}, names.map(name => this.kindRow(name, squad))));
  },

  training(squad) {
    const own = Realm.state.squads[this.number - 1];
    return own.missing > 0 && h("div", { class: "train" }, h("button", { class: "main", disabled: Boolean(squad.busy), onclick: () => this.order("refill", this.number) }, `Train ${own.missing}`),
      h("ul", { class: "loot", title: "Price of who is missing" }, own.price.map((amount, i) => amount > 0 && h("li", { class: amount > Realm.state.stock[i] ? "bad" : null }, Panel.picture(`stuff:${i}`), amount))));
  },

  smart(squad) {
    const change = by => { this.size = Math.max(1, Math.min(Realm.state.muster.largest, this.size + by)); this.draw(); };
    return h("div", { class: "smart" },
      h("span", { class: "count" }, this.step("Smaller squad", "−", false, by => change(-by)), h("b", { title: "Soldiers" }, this.size), this.step("Larger squad", "+", false, change)),
      h("button", { class: "main", disabled: Boolean(squad.busy), title: "The strongest free heroes, and soldiers in front, with a range and on horses", onclick: () => this.order("pick", this.number, this.size) }, "Best squad"));
  },

  draw() {
    if (!this.isOpen || !Realm.state) return;
    const s = Realm.state, squad = s.muster.squads[this.number - 1];
    patch(this.box, h("div", { class: "book muster" },
      h("header", {}, h("h1", {}, "Squads"), h("button", { class: "plain", onclick: () => Missions.open(this.number) }, "Missions"), h("button", { class: "plain close", onclick: () => this.close() }, "Close")),
      h("ul", { class: "squads" }, s.squads.map((x, i) => this.tab(x, i))),
      Castle.line(), squad.busy && h("p", { class: "warn" }, squad.busy),
      h("div", { class: "parts" },
        s.heroes.length ? h("ul", { class: "people" }, this.sorted(s.heroes).map(x => this.hero(x, squad.busy))) : h("p", {}, "No heroes yet"),
        this.soldiers(squad)),
      h("div", { class: "actions" }, Castle.actions(squad, this.number), this.training(squad), this.smart(squad)),
      this.no && h("p", { class: "bad", role: "status" }, this.no)));
  },
};
