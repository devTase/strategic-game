"use strict";
/* The other towns: truces, alliances, gifts, tributes and trade. */
const Council = (() => {
  const box = document.getElementById("council"), pic = (name, props) => Panel.picture(name, props);
  const STUFF = ["FOOD", "WOOD", "GOLD", "STONE"];
  /** From which trust on a town feels like this about the player. */
  const MOODS = [[45, "Trusts you"], [15, "Likes you"], [-15, "Has no opinion of you"], [-45, "Distrusts you"], [-101, "Hates you"]];
  let isOpen = false, isClan = false, asked = null;

  function open() { Books.close(); isOpen = true; asked = null; box.hidden = false; if (Clan.waiting() || Realm.state.clan.fight) isClan = true; draw(); box.querySelector(".close")?.focus(); requestAnimationFrame(Clan.frame); }
  function close() { isOpen = false; box.hidden = true; }
  async function act(...parts) { asked = null; if (await Main.order(...parts)) Sound.play(parts[0] === "give" ? "coin" : "order"); }

  const nameOf = id => Realm.rules.names[id], townOf = id => Realm.state.towns.find(t => t.id === id), hasOffer = t => t.offer && !t.offer.isMine;
  const isStanding = t => !Realm.state.lords[t.id][2];

  /** The button on the map. It calls the player when a town waits for an answer. */
  function button() {
    const towns = Realm.state.towns.filter(isStanding), count = towns.filter(hasOffer).length + Clan.waiting();
    return towns.length > 0 && h("button", { key: "council", class: `hero ${count ? "calls" : ""}`, title: "Other towns (N)", "aria-label": count ? `Other towns, ${count} for you` : "Other towns", onclick: open }, pic("sign:truce"), count > 0 && h("b", {}, count));
  }

  const goods = price => price.map((p, i) => p > 0 && h("span", { class: "sum" }, pic(`stuff:${i}`), p));

  function draw() {
    if (!isOpen || !Realm.state) return;
    if (isClan) { patch(box, Clan.draw()); return; }
    patch(box, h("div", { key: "towns", class: "book towns" }, header(), Realm.state.towns.map(town)));
  }

  /** Shows the towns or the clan. */
  function turn(is) { if (isClan === is) return; isClan = is; draw(); if (is) requestAnimationFrame(Clan.frame); }
  const header = () => Clan.header(isClan, Realm.state.towns.filter(t => isStanding(t) && hasOffer(t)).length);

  function town(t) {
    const s = Realm.state, [age, score, isFallen] = s.lords[t.id], own = s.lords[0][1], friends = s.pacts.filter(([a, b, pact]) => (a === t.id || b === t.id) && a && b && pact !== "RULED").map(([a, b, pact]) => `${pact === "ALLIANCE" ? "Ally of" : "Truce with"} ${nameOf(a === t.id ? b : a)}`);
    if (isFallen) return h("section", { key: t.id, class: "gone" }, h("h2", {}, Persona.badge(t.id), nameOf(t.id)), h("p", {}, "This town has fallen"));
    const ratio = score / Math.max(1, own), strength = ratio > 1.5 ? "Much stronger than you" : ratio > 1.12 ? "Stronger than you" : ratio > .88 ? "As strong as you" : ratio > .66 ? "Weaker than you" : "Much weaker than you";
    return h("section", { key: t.id, class: t.pact }, h("h2", {}, Persona.badge(t.id), nameOf(t.id), Throne.crown(t.id)),
      h("p", { class: "pact" }, pic(t.pact === "WAR" ? "sign:attack" : Conquest.signOf(t.pact)), h("b", {}, t.pact === "RULED" ? "You rule this town" : t.pact === "ALLIANCE" ? "Your ally" : Clan.has(t.id) ? "In your clan" : t.pact === "TRUCE" ? t.isEnding ? "The peace ends" : "Truce" : "War"), t.left > 0 && h("span", {}, clock(t.left))),
      h("ul", { class: "about" }, h("li", { title: Realm.rules.folks[Realm.rules.folk[t.id]].effect }, Realm.rules.folks[Realm.rules.folk[t.id]].label), h("li", {}, Realm.rules.ages[age].label), h("li", {}, strength), h("li", {}, MOODS.find(([trust]) => t.trust >= trust)[1], h("div", { class: `mood ${t.trust < 0 ? "bad" : ""}` }, h("i", { fill: `${Math.abs(t.trust) / 2}%` }))), friends.map(text => h("li", { class: "soft" }, text))),
      t.offer ? offer(t) : t.pact !== "RULED" && wishes(t),
      h("div", { class: "presents" }, h("h3", {}, "Send a gift"), h("div", {}, STUFF.map((stuff, i) => h("button", { class: s.stock[i] < Realm.rules.present ? "poor" : null, "aria-label": `Give ${Realm.rules.present} ${stuff.toLowerCase()}`, onclick: () => act("give", t.id, stuff) }, pic(`stuff:${i}`), Realm.rules.present)))),
      t.pact !== "WAR" && t.pact !== "RULED" && !t.isEnding && !Clan.has(t.id) && (asked === t.id
        ? h("div", { key: "sure", class: "sure" }, h("p", {}, "All towns will trust you less. War begins after one minute."), h("div", {}, h("button", { class: "bad", onclick: () => act("endpeace", t.id) }, "Break the peace"), h("button", { onclick: () => { asked = null; draw(); } }, "Keep it")))
        : h("button", { key: "break", class: "quiet", onclick: () => { asked = t.id; draw(); } }, t.pact === "ALLIANCE" ? "End the alliance" : "End the truce")));
  }

  function offer(t) {
    const { isMine, wish, price, left } = t.offer, cost = goods(price), isPaid = price.some(p => p > 0);
    const text = isMine ? { TRUCE: "You offer a truce", ALLIANCE: "You offer an alliance", TRIBUTE: "You ask for" }[wish] : { TRUCE: "Offers you a truce", ALLIANCE: "Offers you an alliance", TRIBUTE: "Asks you for" }[wish];
    return h("div", { key: "offer", class: `offer ${isMine ? "" : "calls"}` }, h("p", {}, text, isPaid && wish !== "TRIBUTE" && " for", isPaid && cost, h("small", {}, clock(left))),
      !isMine && h("div", {}, h("button", { class: "main", disabled: price.some((p, i) => p > Realm.state.stock[i]), onclick: () => act("answer", t.id, "yes") }, isPaid ? "Pay" : "Accept"), h("button", { onclick: () => act("answer", t.id, "no") }, "Refuse")));
  }

  function wishes(t) {
    const isQuiet = t.quiet > 0, ask = (label, price, ...parts) => h("button", { disabled: isQuiet, onclick: () => act("propose", t.id, ...parts) }, label, price);
    const list = [];
    if (t.pact === "WAR" || t.canRenew || t.isEnding) list.push(ask(t.canRenew ? "Offer a longer truce" : "Offer a truce", null, "TRUCE"));
    if (t.pact === "WAR") list.push(ask("Sell a truce for", goods([0, 0, t.demand, 0]), "TRUCE", "GOLD", t.demand));
    if (t.canAlly) list.push(ask("Offer an alliance", null, "ALLIANCE"));
    if (t.pact !== "WAR" && !t.isEnding) list.push(h("div", { class: "tribute" }, h("span", {}, "Ask for"), [0, 1, 2, 3].map(i => h("button", { disabled: isQuiet, "aria-label": `Ask for ${Realm.rules.present} ${STUFF[i].toLowerCase()}`, onclick: () => act("propose", t.id, "TRIBUTE", STUFF[i], Realm.rules.present) }, pic(`stuff:${i}`), Realm.rules.present))));
    return h("div", { key: "wishes", class: "wishes" }, list, t.refusal && h("p", {}, t.refusal), isQuiet && h("p", { class: "soft" }, `Hears you again in ${clock(t.quiet)}`));
  }

  return { open, close, draw, header, turn, key: e => Clan.key(e, isClan), button, townOf, get isOpen() { return isOpen; }, get isClan() { return isClan; } };
})();
