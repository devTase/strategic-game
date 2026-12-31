"use strict";
/* The lurker: his look, his orders and facts at the town center, his way on the map and his sign on the small map. */
const Lurker = {};
{
  const state = () => Realm.state.lurker;
  const isCentre = site => site?.owner === 0 && site.structure === "TOWN_CENTER" && site.built === 1;
  const picture = () => h("canvas", { class: "face", picture: "unit:LURKER:0" });
  const doing = () => state().rest ? `${state().text} ${clock(state().rest)}` : state().text;

  /** A hooded man with a stick, a lantern and a bag. */
  function figure(o, pen) {
    const g = pen.g, swing = o.step == null ? 0 : Math.sin(o.step * 6.283), bob = o.step == null ? 0 : Math.abs(Math.cos(o.step * 6.283));
    g.scale(Math.cos(o.heading) < 0 ? -1.1 : 1.1, 1.1);
    pen.limb([[-1.3, -9], [-1.8 - swing * 4, -.6]], "#3d2d1e", 2.6); pen.limb([[1.3, -9], [1.8 + swing * 4, -.6]], "#4f3b27", 2.6);
    g.translate(0, -bob);
    pen.oval(-6, -15, 4.2, 4.8, "#8a6a42"); pen.limb([[-8.6, -18], [-3.6, -17.4]], "#5a3f24", 1.3);
    pen.area([[-4.6, -20], [3.6, -20], [6, -7.6], [-6.4, -7.6]], "#5d6647"); pen.area([[.6, -20], [3.6, -20], [6, -7.6], [1.6, -7.6]], "#4a5238");
    pen.limb([[-3.8, -19.4], [3.4, -12]], o.colour, 1.8);
    pen.oval(.6, -23.6, 3.3, 3.6, "#d9a877");
    pen.area([[-4.4, -20.4], [-4.2, -26.4], [-.4, -30.4], [3.8, -27.4], [4.4, -24.6], [1, -25.4], [-.6, -21]], "#47502f");
    pen.oval(1.9, -23.4, .55, .65, "#2a1c11"); pen.area([[-.2, -22], [3.8, -21.8], [1.8, -19]], "#b9b2a0");
    pen.limb([[8.4, .2], [7.2, -27]], "#7d5a36", 1.5); pen.limb([[2.4, -17], [7.6, -15]], "#5d6647", 2.4); pen.oval(7.9, -15, 1.5, 1.6, "#d9a877");
    pen.limb([[7.2, -27], [11.4, -26], [11.4, -22.6]], "#7d5a36", 1);
    pen.oval(11.4, -20, 6, 6, "rgb(255 208 100 / .22)"); pen.area([[9.4, -22.6], [13.4, -22.6], [12.8, -17.4], [10, -17.4]], "#3a2a18"); pen.oval(11.4, -20, 1.3, 1.9, "#ffd873");
  }
  Figures.MONSTERS.LURKER = figure;

  function call(isOut) { Main.order("lurk", isOut ? "out" : "home").then(ok => ok && Sound.play("order")); }

  /** At the town center, and while he is selected. */
  function orders(site, put) {
    const [id] = Realm.selection, own = state().unit && id === state().unit;
    if (!own && !isCentre(site)) return;
    const isOut = state().isOut;
    put(own ? 0 : 10, { picture: isOut ? "sign:leave" : "unit:LURKER:0", label: isOut ? "Call the lurker home" : "Send the lurker to explore",
      text: isOut ? null : "He walks by himself, uncovers the land and runs from enemies", needs: state().rest ? doing() : null, act: () => call(!isOut) });
  }

  function choose() {
    const unit = Realm.units.get(state().unit);
    if (unit) { Main.choose([unit.id]); MapView.look(unit.x, unit.y); }
  }

  function facts(site) {
    if (!isCentre(site)) return null;
    return h("div", { class: "lurker", key: "lurker" }, h("button", { class: "mini", "aria-label": "Lurker", disabled: !state().unit, onclick: choose }, picture()), h("p", {}, doing()));
  }

  const card = unit => [picture(), h("div", { class: "facts", key: "lurking" }, h("h2", {}, Realm.rules.kinds[unit.kind].label), h("p", {}, state().text))];

  /** The right button and the small map. True if the lurker is selected and goes there. */
  function direct(x, y) {
    if (!state().unit || !Realm.selection.has(state().unit)) return false;
    Main.order("lurkto", x.toFixed(2), y.toFixed(2)); MapView.mark(x, y, "move"); Sound.play("order");
    return true;
  }

  /** The way of the selected lurker. */
  function air(g, toPlane) {
    const unit = Realm.units.get(state().unit), to = state().to;
    if (!unit || !to || !Realm.selection.has(unit.id)) return;
    const [x, y] = toPlane(unit.x, unit.y), [tx, ty] = toPlane(...to);
    g.save(); g.strokeStyle = "rgb(255 224 140 / .9)"; g.lineWidth = 2; g.setLineDash([8, 7]);
    g.beginPath(); g.moveTo(x, y); g.lineTo(tx, ty); g.stroke();
    g.setLineDash([]); g.beginPath(); g.ellipse(tx, ty, 12, 6, 0, 0, 7); g.stroke(); g.restore();
  }

  /** A lantern on the small map, at its edge if he is far. */
  function sign(g, pin, ratio) {
    const unit = Realm.units.get(state().unit); if (!unit) return;
    const [x, y] = pin(unit.x, unit.y), r = 4.6 * ratio;
    g.beginPath(); g.arc(x, y, r, 0, 7); g.fillStyle = "#47502f"; g.strokeStyle = "#ffd873"; g.lineWidth = 1.6 * ratio; g.fill(); g.stroke();
    g.beginPath(); g.arc(x, y, r * .35, 0, 7); g.fillStyle = "#ffe9a8"; g.fill();
  }

  Object.assign(Lurker, { orders, facts, card, direct, air, sign });
}
