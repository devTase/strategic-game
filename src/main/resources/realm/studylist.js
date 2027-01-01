"use strict";
/* The researches in the bar at the right side: the one that goes on, the ones that can come next, and the switch that lets the university choose itself. */
const StudyList = {
  study: () => Realm.state.study,
  /** What the rules permit now, the cheapest first. The engine has the same order. */
  choices() {
    const { now, isOpen } = this.study();
    return isOpen && !now ? Research.choices() : [];
  },
  count() { return this.choices().filter(Research.canPay).length; },

  async start(id) { if (await Main.order("study", id)) Sound.play("order"); },
  async stop() { if (await Main.order("unstudy")) Sound.play("coin"); },
  async automate() { if (await Main.order("autostudy", this.study().isAuto ? "no" : "yes")) Sound.play("select"); },

  line(id) {
    const rule = Realm.rules.study.researches[id], step = Research.stepsOf(id);
    return h("li", { key: id, class: Research.canPay(id) ? "ready" : "poor" }, h("button", { class: "raise", title: Research.effect(id, step + 1), onclick: () => this.start(id) },
      h("span", { class: "face" }, TownList.picture(Research.faceOf(id))),
      h("span", { class: "text" }, h("span", { class: "name" }, rule.label, rule.steps > 1 && h("em", {}, `${step}/${rule.steps}`)), TownList.price(rule.prices[step]))));
  },
  work([id, left, part]) {
    return h("li", { key: id, class: "busy" }, h("button", { class: "raise", onclick: () => this.show() },
      h("span", { class: "face" }, TownList.picture(Research.faceOf(id))),
      h("span", { class: "text" }, h("span", { class: "name" }, Realm.rules.study.researches[id].label), TownList.bar(part, clock(left)))),
      h("span", { class: "aside" }, h("button", { title: "You get the full price back", "aria-label": "Stop", onclick: () => this.stop() }, "×")));
  },

  show() { Research.open(); },
  tools() { return h("button", { class: "whole", onclick: () => this.show() }, "Show all"); },
  automatic() {
    return CrownPass.automatic(this.study().isAuto, "The university starts the cheapest research that you can pay", () => this.automate());
  },
  body() {
    const { now, isOpen } = this.study(), choices = this.choices();
    if (!isOpen) return [now && h("ul", { key: "now" }, this.work(now)), h("p", { key: "none", class: "why" }, "You need a university.")];
    const lines = now ? this.work(now) : choices.map(id => this.line(id));
    return [now || choices.length ? h("ul", { key: now ? "now" : "list" }, lines) : h("p", { key: "none", class: "why" }, "No research can start in this age"), this.automatic()];
  },
};
