"use strict";
/* The saga: a road of prizes. What the player does gives fame, and fame opens the steps. The land behind the road is in sagaland.js. */
const Saga = { isOpen: false };
{
  const box = document.getElementById("saga"), pic = (name, props) => Panel.picture(name, props);
  /** The pictures of what gives fame, in the order of the page. */
  const WAYS = { MISSION: "sign:squad", DUEL: "sign:arena", CHEST: "sign:chest", DUNGEON: "sign:den", BUY: "sign:merchant", FIGHT: "sign:attack", SOLDIERS: "unit:SWORDSMAN:0", BUILD: "sign:tools", FOOD: "stuff:0", WOOD: "stuff:1", GOLD: "stuff:2", STONE: "stuff:3", WAR: "sign:army" };
  const SIGNS = { GEMS: "sign:gem", CHEST: "sign:chest", ROYAL: "sign:royal", EGG: "sign:egg0", ROYAL_EGG: "sign:egg2", PIECE: "sign:piece" };
  const steps = () => Realm.rules.steps, now = () => Realm.state.saga, last = () => steps().length;

  function open() { Books.close(); Saga.isOpen = true; box.hidden = false; draw(); box.querySelector(".ready, .close")?.focus(); }
  function close() { Saga.isOpen = false; box.hidden = true; }

  const isReady = i => !now().taken[i] && steps()[i].fame <= now().fame;
  /** The chests after the end of the road that wait. */
  const chests = () => Math.max(0, Math.floor((now().fame - steps().at(-1).fame) / Realm.rules.fame.more)) - now().chests;
  const waiting = () => steps().filter((_, i) => isReady(i)).length + Math.max(0, chests());

  /** The fame of the last step, and of the next one. After the end of the road it is the next chest. */
  function gap() {
    const { fame } = now(), i = steps().findIndex(s => s.fame > fame), { more } = Realm.rules.fame, end = steps().at(-1).fame;
    if (i < 0) { const from = end + Math.floor((fame - end) / more) * more; return { from, to: from + more, step: last() }; }
    return { from: i ? steps()[i - 1].fame : 0, to: steps()[i].fame, step: i };
  }
  const part = () => { const { from, to } = gap(); return (now().fame - from) / (to - from); };

  /** The button on the map: the prizes that wait, and the way to the next one. */
  function button() {
    if (!now()) return false;
    const count = waiting() + Jubilee.waiting();
    return h("button", { key: "saga", class: `hero road ${count ? "calls" : ""}`, title: Realm.rules.sagas[now().id].label, "aria-label": count ? `Saga, ${count} for you` : "Saga", onclick: () => { Jubilee.prefer(waiting() > 0); open(); Jubilee.center(); } }, pic("sign:saga"), count > 0 && h("b", {}, count), Panel.meter(part(), true));
  }

  async function take(step) {
    if (!await Main.order("step", step)) return;
    const treat = steps()[step - 1]?.treat;
    if (treat === "LAST") Sound.play("triumph"); else if (treat === "PIECE") Sound.play("chest1");
  }

  function draw() {
    if (!Saga.isOpen || !now()) return;
    if (Jubilee.isTab) { patch(box, Jubilee.page()); return; }
    if (Story.isTab) { patch(box, Story.page()); return; }
    const saga = Realm.rules.sagas[now().id], { from, to } = gap(), days = now().days;
    patch(box, h("div", { key: "road", class: `book road ${now().id}` },
      h("header", {}, h("h1", {}, saga.label), Story.tabs(), h("span", { class: "soft" }, days === 1 ? "Last day" : `${days} days left`),
        h("span", { class: "fame" }, pic("sign:fame"), Panel.meter(part(), true), `${now().fame - from}/${to - from}`),
        chests() > 0 && h("button", { class: "main", "aria-label": "Take the chest after the end of the road", onclick: () => take(last() + 1) }, pic("sign:chest"), chests() > 1 && chests()),
        h("button", { class: "plain close", onclick: close }, "Close")),
      h("p", {}, saga.text),
      h("div", { class: "land" }, h("canvas", { "aria-hidden": "true" }), h("ol", { "aria-label": "Prizes" }, steps().map((s, i) => step(s, i, saga)), flag())),
      ways()));
    SagaLand.paint(box.querySelector(".land > canvas"), now().id, gap().step + part());
  }

  function step(s, i, saga) {
    const isTaken = now().taken[i] === 1, ready = isReady(i), isLarge = s.treat === "LAST" || s.treat === "FRIEND", friend = s.treat === "LAST" ? saga.last : saga.friend, [x, y] = SagaLand.place(i + 1);
    const state = isTaken ? "taken" : ready ? "ready" : "far", name = isLarge ? nameOf(friend) : s.label;
    return h("li", { key: i, place: `${x * 100} ${y * 100}`, class: isLarge ? "large" : null },
      h("button", { class: state, disabled: !ready, title: isTaken ? null : name, "aria-label": `${name}, ${isTaken ? "taken" : ready ? "take it" : `${s.fame} fame`}`, onclick: () => take(i + 1) },
        isLarge ? pic(friend.hero ? `hero:${friend.hero}` : `pet:${Realm.rules.beasts[friend.beast].kind}:${s.treat === "LAST" ? 2 : 1}`) : goods(s)),
      isTaken && h("b", { class: "tick", "aria-hidden": "true" }, "✓"));
  }
  /** Where the town is on the road. */
  function flag() {
    const at = gap().step + part(), [x, y] = SagaLand.at(at);
    return at < last() && h("li", { key: "flag", class: "flag", place: `${x * 100} ${y * 100}`, "aria-hidden": "true" }, pic("sign:sagaflag"));
  }
  const nameOf = friend => friend.hero ? Realm.rules.heroes[friend.hero].label : Realm.rules.beasts[friend.beast].names[1];

  function goods(s) {
    const loot = now().loot[s.treat]?.map((amount, i) => [amount, i]).filter(([amount]) => amount > 0);
    if (!loot) return [pic(SIGNS[s.treat]), s.gems > 0 && h("small", {}, s.gems)];
    return [h("span", { class: "pair" }, loot.map(([, i]) => pic(`stuff:${i}`))), h("small", {}, loot[0][0])];
  }

  /** What gives fame. The tasks of the day are with the merchant. */
  function ways() {
    const { errands, isGiftReady } = Realm.state.daily, paid = errands.filter(e => e.isPaid).length, rules = Realm.rules.fame, all = new Map(now().ways.map(w => [w[0], w]));
    return h("ul", { class: "ways", "aria-label": "Fame" },
      h("li", { key: "tasks" }, h("button", { onclick: () => Merchant.open() }, pic("sign:board"), h("span", {}, "Tasks of today", h("small", {}, `${paid}/${errands.length}`)), h("b", {}, `+${rules.errand}`))),
      h("li", { key: "gift", class: isGiftReady ? null : "done" }, h("button", { onclick: () => Merchant.open() }, pic("sign:feast"), h("span", {}, "Gift of today"), h("b", {}, `+${rules.gift}`))),
      Object.keys(WAYS).map(id => { const [, label, share, fame] = all.get(id); return h("li", { key: id }, pic(WAYS[id]), h("span", {}, label, share > 1 && h("small", {}, share.toLocaleString("en-US"))), h("b", {}, `+${fame}`)); }));
  }

  Object.assign(Saga, { open, close, draw, button });

  const { poly, oval, stroke } = Pictures.pen;
  Object.assign(Pictures.SIGNS, {
    saga() {
      oval(16, 25, 15, 7, "#4f7a3a"); oval(18, 18, 9.6, 5.4, "#639148");
      const { g } = Pictures.pen, line = (colour, width) => { g.beginPath(); g.moveTo(5, 29); g.bezierCurveTo(16, 31, 30, 27, 21, 23.6); g.bezierCurveTo(13, 20.6, 10, 18, 18, 14.6); g.strokeStyle = colour; g.lineWidth = width; g.lineCap = "round"; g.stroke(); };
      line("#5a3f22", 5.4); line("#f0d491", 3.2); stroke([[18, 15], [18, 2]], "#8a6238", 2.2); poly([[19, 2], [29, 5.6], [19, 9.8]], "#e2ab35"); poly([[19, 2], [29, 5.6], [19, 6]], "#ffe08a");
    },
    sagaflag() { oval(8, 29.6, 5, 1.8, "rgb(0 0 0 / .4)"); stroke([[8, 29], [8, 3]], "#3a2413", 4); stroke([[8, 29], [8, 3]], "#d9b07a", 2.2); poly([[9.2, 3], [29, 8.6], [9.2, 16]], "#2f6fd0"); poly([[9.2, 3], [29, 8.6], [9.2, 9.4]], "#6fa4f0"); },
    fame() {
      for (const k of [-1, 1]) for (let i = 0; i < 5; i++) { const a = 2.5 - i * .52, x = 16 + k * Math.sin(a) * 11.5, y = 16 - Math.cos(a) * 11.5; stroke([[x, y], [x + k * 3.4, y - 4.6]], i % 2 ? "#f0cf7a" : "#d8b25c", 3.8); }
      oval(16, 16, 5, 5, "#ffe9a4"); oval(16, 16, 3, 3, "#c8952c");
    }
  });
}
