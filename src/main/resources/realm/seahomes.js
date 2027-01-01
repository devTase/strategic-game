"use strict";
/* The peoples of the unknown sea with their trade, and the colonies of the player. */
const SeaHomes = {};
{
  const pic = (name, props) => Panel.picture(name, props), number = n => n.toLocaleString("en-US"), now = () => Realm.state.sea, rules = () => Sea.rules;
  let chosen = null, isAsked = false;

  function reset() { chosen = null; isAsked = false; }
  function pick(id) { if (id != null) chosen = id; isAsked = false; }

  // --- The peoples

  const goods = (list, sign) => list.map((n, i) => n > 0 && h("span", { key: i, class: sign === "−" && n > Realm.state.stock[i] ? "short" : null }, pic(`stuff:${i}`), `${sign}${number(n)}`));
  function people(t, isLong = false) {
    const rule = rules().tribes[t.id];
    return h("div", { class: "people", key: t.id }, pic(`talker:${t.id}`), h("div", {}, h("b", {}, rule.label), h("small", {}, `${t.standing}${t.next ? `. ${t.trust}/${t.next}` : ""}`), h("div", { class: "track", title: "Trust" }, h("i", { fill: `${t.trust}%` }))),
      h("p", { class: "speech" }, isLong ? rule.about : `“${t.trades ? rule.thanks : rule.hello}”`),
      isLong && h("p", { class: t.isFriend ? "favour" : "favour soon" }, !t.isFriend && h("small", {}, "As friends"), rule.help),
      h("button", { class: "swap", disabled: Boolean(t.hold), title: t.hold, onclick: async () => { if (await Sea.act("trade", t.id)) Sound.play("seatrade"); } }, goods(t.asks, "−"), h("i", { "aria-hidden": "true" }, "→"), goods(t.pays, "+"), t.left > 0 && h("em", {}, clock(t.left))),
      t.hold && t.left === 0 && h("p", { class: "hold" }, t.hold));
  }

  // --- The colonies

  function draw() {
    const all = now().colonies, own = all.find(c => c.number === chosen) ?? all[0]; chosen = own.number;
    return h("section", { key: "colonies", class: "colonies" }, h("h2", {}, h("span", {}, own.name), h("em", { title: "Your colonies, and how many your town can have" }, `${all.length}/${now().most}`)),
      all.length > 1 && h("div", { class: "isles", role: "group", "aria-label": "Colonies" }, all.map(c => h("button", { key: c.number, "aria-pressed": String(c === own), title: c.name, "aria-label": c.name, class: c.storm > 0 ? "storm" : null, onclick: () => { pick(c.number); Missions.draw(); } }, pic(`sign:seaisle${c.kind}`)))),
      h("canvas", { class: "seaview", "data-view": `isle:${own.mark}` }), own.left > 0 ? h("p", { class: "line" }, "Ready in", h("em", {}, clock(own.left))) : [gives(own), h("ul", { class: "huts" }, own.huts.map(x => hut(own, x)))], giveUp(own));
  }
  function gives(c) {
    const isCalm = c.storm === 0;
    return h("div", { class: "gives" }, isCalm ? h("ul", { class: "loot", title: "Each minute" }, c.goods.map((n, i) => n > 0 && h("li", { key: i }, pic(`stuff:${i}`), `+${number(n)}`)), h("li", { class: "soft" }, "each minute")) : h("p", { class: "line short" }, "A storm stops the work", h("em", {}, clock(c.storm))),
      c.good && h("p", { class: isCalm ? "good" : "good soft" }, pic(`sign:seagood${c.kind}`), h("b", {}, c.good)));
  }
  function hut(c, x) {
    const rule = rules().buildings[x.id], isWork = c.work === x.id, most = rules().huts;
    return h("li", { key: x.id }, pic(`sign:seahut${x.id}`), h("div", {}, h("b", {}, rule.label, h("span", { class: "dots", "aria-label": `Level ${x.level} of ${most}` }, Array.from({ length: most }, (_, i) => h("i", { class: i < x.level ? "on" : null })))), h("p", {}, x.effect ?? x.next, x.effect && x.next && h("em", { title: x.next }, ` → ${x.next.match(/[\d.]+%?/)[0]}`))),
      isWork ? h("div", { class: "track", key: "work" }, h("i", { fill: `${(1 - c.workLeft / x.ticks) * 100}%` }), h("b", {}, clock(c.workLeft)))
        : x.next && h("button", { key: "raise", disabled: Boolean(x.hold), title: x.hold, onclick: async () => { if (await Sea.act("raise", c.number, x.id)) Sound.play("built"); } }, h("span", {}, x.level ? "Raise" : "Build", h("em", {}, clock(x.ticks))), SeaPanel.price(x.price)));
  }
  function giveUp(c) {
    if (!isAsked) return h("button", { key: "up", class: "quiet", onclick: () => { isAsked = true; Missions.draw(); } }, "Give up this colony");
    return h("div", { key: "sure", class: "sure" }, h("p", {}, "All its buildings are lost."), h("button", { class: "bad", onclick: async () => { isAsked = false; if (await Sea.act("giveup", c.number)) reset(); } }, "Give up"), h("button", { onclick: () => { isAsked = false; Missions.draw(); } }, "Keep"));
  }

  Object.assign(SeaHomes, { reset, pick, people, draw });
}
