"use strict";
/* The merchant: the gift of the day, the three tasks of the day, and the wares that change after some time. */
const Merchant = (() => {
  const box = document.getElementById("trade"), visit = document.getElementById("visit"), pic = (name, props) => Panel.picture(name, props);
  const STUFF = ["food", "wood", "gold", "stone"], SIGNS = { CHEST: "chest", ROYAL: "royal", FEAST: "feast", DRUMS: "drums" };
  let isOpen = false;

  function open() { Books.close(); isOpen = true; box.hidden = false; draw(); box.querySelector(".close")?.focus(); }
  function close() { isOpen = false; box.hidden = true; }
  async function act(...parts) { if (await Main.order(...parts)) Sound.play("coin"); }

  const isDone = e => !e.isPaid && e.done >= e.amount;
  const number = n => n.toLocaleString("en-US");

  /** The button on the map: how much waits there, and what helps the town now. */
  function button() {
    const s = Realm.state, count = s.daily.isGiftReady + s.daily.errands.filter(isDone).length;
    visit.hidden = Boolean(s.lords[0][2]);
    patch(visit, h("button", { class: `hero ${count ? "calls" : ""}`, title: "Merchant (O)", "aria-label": count ? `Merchant, ${count} for you` : "Merchant", onclick: open }, pic("sign:merchant"), count > 0 && h("b", {}, count)), Saga.button(), Council.button(), Dungeon.button(), Inventory.button(), Arena.button(), Stable.button(), Museum.button(), Research.button(), Army.button(),
      [["feast", "FEAST"], ["drums", "DRUMS"]].map(([key, name]) => s.merchant[key] > 0 && h("span", { key, class: "help", title: Realm.rules.goods[name].text }, pic(`sign:${key}`), clock(s.merchant[key]))), Panel.bosses());
  }

  function draw() {
    if (!Realm.state) return;
    button();
    if (!isOpen) return;
    const s = Realm.state, { merchant, daily } = s;
    patch(box, h("div", { class: "book stall" },
      h("header", {}, h("h1", {}, "Merchant"), h("span", { class: "purse" }, pic("stuff:2"), number(s.stock[2]), pic("sign:gem"), number(s.gems)), h("button", { class: "plain close", onclick: close }, "Close")),
      h("ol", { class: "gifts", "aria-label": "Gifts" }, daily.gifts.map((gift, i) => present(gift, i, daily))),
      h("section", { class: "errands" }, h("h2", {}, "Today"), h("ul", {}, daily.errands.map(errand)),
        h("p", { class: `all ${daily.errands.every(e => e.isPaid) ? "got" : ""}` }, pic("sign:chest"), daily.errands.every(e => e.isPaid) ? "All done. New tasks tomorrow" : "A chest for all three")),
      h("section", { class: "wares" }, h("div", { class: "line" }, h("h2", {}, "Wares"), h("span", { class: "soft" }, `New ones in ${clock(merchant.left)}`), h("button", { class: `plain cost ${s.gems < Realm.rules.renew ? "poor" : ""}`, onclick: () => act("renew") }, "Change now", pic("sign:gem"), Realm.rules.renew)),
        h("ul", {}, merchant.wares.map(ware)))));
  }

  function present(gift, i, daily) {
    const isTaken = i < daily.taken, isNow = i === daily.taken && daily.isGiftReady, goods = gift.loot.map((amount, k) => [amount, `stuff:${k}`]).filter(([amount]) => amount > 0);
    if (gift.gems) goods.push([gift.gems, "sign:gem"]);
    if (gift.chest) goods.push([null, `sign:${gift.chest}`]);
    const inside = [h("small", {}, `Day ${i + 1}`), h("span", { class: "goods" }, goods.map(([amount, picture]) => h("span", {}, pic(picture), amount && number(amount)))), isNow ? h("b", {}, "Take") : isTaken && h("b", { class: "tick", "aria-label": "Taken" }, "✓")];
    return h("li", { key: i, class: isTaken ? "taken" : null }, isNow ? h("button", { class: "now", onclick: () => act("gift") }, inside) : h("div", {}, inside));
  }

  function errand(e, i) {
    return h("li", { key: i, class: e.isPaid ? "got" : null }, h("span", {}, e.label), h("small", {}, `${number(e.done)}/${number(e.amount)}`), Panel.meter(e.done / e.amount, true),
      e.isPaid ? h("b", { class: "tick", "aria-label": "Taken" }, "✓") : h("button", { class: isDone(e) ? "main" : null, disabled: !isDone(e), "aria-label": `Take ${Realm.rules.errand} gems`, onclick: () => act("claim", i) }, pic("sign:gem"), Realm.rules.errand));
  }

  /** Picture, name, words and rarity of one ware. */
  function about(w) {
    if (w.loot) { const i = w.loot.findIndex(amount => amount > 0); return [`stuff:${i}`, `${number(w.loot[i])} ${STUFF[i]}`]; }
    if (w.gear) return [Things.signOf(w.gear.slot), w.gear.name, [w.gear.effect, Things.traits(w.gear)], w.gear.rarity];
    if (!w.hero) return [`sign:${SIGNS[w.goods]}`, Realm.rules.goods[w.goods].label, Realm.rules.goods[w.goods].text];
    const rule = Realm.rules.heroes[w.hero], own = Realm.state.heroes.find(x => x.id === w.hero);
    return [`hero:${w.hero}`, rule.label, w.isSold ? null : own ? own.cardsNeeded ? `Card ${own.cards + 1}/${own.cardsNeeded} for a star` : "All stars" : "A new hero", rule.rarity];
  }

  function ware(w) {
    const [picture, name, text, rarity] = about(w), isPoor = w.gold > Realm.state.stock[2] || w.gems > Realm.state.gems;
    return h("li", { key: w.id }, h("button", { class: `ware ${rarity ?? "COMMON"} ${w.isSold ? "sold" : isPoor ? "poor" : ""}`, disabled: w.isSold, onclick: () => act("purchase", w.id) },
      pic(picture), w.sale > 0 && !w.isSold && h("em", { class: w.sale >= 30 ? "best" : null }, `−${w.sale}%`), h("b", {}, name), text && h("small", {}, text),
      h("span", { class: "cost" }, w.isSold ? "Sold" : [pic(w.gems ? "sign:gem" : "stuff:2"), w.sale > 0 && h("s", {}, number(w.full)), h("strong", {}, number(w.gems || w.gold))])));
  }

  return { open, close, draw, get isOpen() { return isOpen; } };
})();
