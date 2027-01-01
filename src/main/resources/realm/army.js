"use strict";
/* The window of the army: the battalions of the town, who can be the enemy, and the won wars. */
const Army = { isOpen: false };
{
  const box = document.getElementById("army"), pic = (name, props) => Panel.picture(name, props), number = n => n.toLocaleString("en-US");
  const WILD = -1;
  let seen = null, foe = null, picking = null, isRaising = false, isAsked = null;
  const host = () => Realm.state.host, rules = () => Realm.rules.war, heroOf = id => Realm.state.heroes.find(x => x.id === id);

  function open() {
    if (host().war) { Warfield.open(); return; }
    Books.close(); Army.isOpen = true; seen = host().menace; picking = isAsked = null; Conquest.reset(); isRaising = false; box.hidden = false; draw(); box.querySelector(".close")?.focus();
  }
  function close() { Army.isOpen = false; box.hidden = true; }
  async function act(sound, ...parts) { if (await Main.order(...parts)) Sound.play(sound); draw(); }

  /** The button on the map calls while the battalions are on a field, and until the player saw the offer of a great enemy. */
  function button() {
    const { war, menace } = host(), isNew = menace && menace !== seen || Conquest.calls(), label = war ? "Army, your battalions are on the field" : Conquest.calls() ? "Army, a town waits for your answer" : menace ? "Army, a great enemy is here" : "Army";
    return h("button", { key: "army", class: `hero ${war || isNew ? "calls" : ""}`, title: "Army", "aria-label": label, onclick: open }, pic("sign:army"));
  }

  function draw() {
    if (!Army.isOpen || !Realm.state) return;
    const s = host(), glory = rules().glories[s.glory], next = rules().glories[s.glory + 1], from = glory.laurels;
    patch(box, h("div", { class: "book host" },
      h("header", {}, h("h1", {}, "Army"),
        s.isOpen && h("span", { class: "glory" }, pic(`sign:glory${s.glory}`), h("b", {}, glory.label), next && Panel.meter((s.laurels - from) / (next.laurels - from), true), next && h("small", { title: next.label }, `${s.laurels}/${next.laurels}`)),
        h("button", { class: "plain close", onclick: close }, "Close")),
      s.isOpen ? [Conquest.section(), battalions(s), wars(s), s.triumphs.length > 0 && triumphs(s)] : locked()));
  }

  /** What is missing, and what then comes. */
  function locked() {
    const { first } = rules();
    return h("div", { key: "locked", class: "closed" }, h("div", { class: "row" }, rules().arms.map(a => pic(`sign:arm${a.id}`))),
      h("p", {}, `Battalions with thousands of soldiers fight for a king. Your town center needs level ${first}.`), h("div", { class: "row" }, Panel.meter(Realm.state.level / first, true), h("b", {}, `${Realm.state.level}/${first}`)));
  }

  // --- Battalions

  function battalions(s) {
    const missing = s.battalions.filter(b => b[5] > 0);
    return h("section", { key: "own", class: "battalions" },
      h("div", { class: "line" }, h("h2", {}, "Battalions"), h("span", { class: "soft" }, `${number(s.battalions.reduce((sum, b) => sum + b[2], 0))} soldiers`), missing.length > 1 && h("button", { class: "plain", onclick: () => act("horn", "fill", 0) }, "Fill all")),
      h("ul", {}, s.battalions.map(b => battalion(b, s)), s.battalions.length < s.slots && h("li", { key: "new", class: "new" }, isRaising || !s.battalions.length ? arms(s) : h("button", { class: "add", onclick: () => { isRaising = true; draw(); } }, "New battalion")), later(s)));
  }
  /** A place that a higher town gives. */
  function later(s) {
    const level = rules().steps.find(x => x > Realm.state.level);
    return s.battalions.length === s.slots && level && h("li", { key: "later", class: "later soft" }, `One more at level ${level}`);
  }

  const price = list => h("ul", { class: "price" }, list.map((n, i) => n > 0 && h("li", { class: n > Realm.state.stock[i] ? "short" : null }, pic(`stuff:${i}`), number(n))));
  function arms(s) {
    return h("div", { class: "arms" }, rules().arms.map((a, i) => h("button", { key: a.id, onclick: () => { isRaising = false; act("horn", "raise", a.id); } }, pic(`unit:${s.kinds[i]}:0`), h("span", {}, h("b", {}, a.label), h("small", {}, a.text)), price(s.prices[i]))),
      h("p", { class: "soft" }, `${number(s.most)} soldiers, ready in ${span(s.ticks)}`));
  }

  function battalion([id, arm, ready, target, hero, missing, cost], s) {
    const i = rules().arms.findIndex(a => a.id === arm), coming = target - ready;
    return h("li", { key: id, class: "battalion" },
      h("button", { class: `leader ${hero ? Realm.rules.heroes[hero].rarity : "empty"}`, title: hero ? Realm.rules.heroes[hero].label : "Choose a hero", "aria-label": hero ? `${Realm.rules.heroes[hero].label}, choose another hero` : "Choose a hero", "aria-expanded": String(picking === id), onclick: () => { picking = picking === id ? null : id; draw(); } }, pic(hero ? `hero:${hero}` : `unit:${s.kinds[i]}:0`), !hero && h("b", { "aria-hidden": "true" }, "+")),
      h("div", { class: "facts" }, h("span", { class: "name" }, pic(`sign:arm${arm}`), h("b", {}, rules().arms[i].label), h("strong", {}, number(ready)), h("small", {}, `/${number(s.most)}`)),
        Panel.meter(ready / s.most), coming > 0 ? h("small", { class: "soft" }, `${number(coming)} come in ${clock(coming / s.rate)}`) : hero && h("small", { class: "soft" }, effect(hero))),
      missing > 0 && h("button", { class: "fill", title: `${number(missing)} soldiers are missing`, onclick: () => act("horn", "fill", id) }, "Fill", price(cost)),
      picking === id ? heroes(id, hero) : null, picking === id && h("button", { class: "plain away", onclick: () => { if (isAsked !== id) { isAsked = id; draw(); } else { picking = isAsked = null; act("order", "disband", id); } } }, isAsked === id ? `Send ${number(ready)} home for good?` : "End this battalion"));
  }
  const effect = id => { const { power } = Realm.rules.heroes[id]; return `${power.label}: ${rules().feats[power.id]}`; };

  /** The heroes of the town, the best ones first. */
  function heroes(id, now) {
    const list = [...Realm.state.heroes].sort((x, y) => y.level + y.attack / 8 + y.hp / 90 - x.level - x.attack / 8 - x.hp / 90), busy = new Map(host().battalions.filter(b => b[4]).map(b => [b[4], b[0]]));
    return h("div", { class: "pick" }, list.length === 0 && h("p", { class: "soft" }, "You have no hero."), list.map(x => { const rule = Realm.rules.heroes[x.id]; return h("button", { key: x.id, class: `hero ${rule.rarity}`, "aria-pressed": String(now === x.id), title: `${rule.label}. ${rules().talents[talentOf(x.id)] ?? ""}. ${effect(x.id)}`, "aria-label": `${rule.label}, level ${x.level}`, onclick: () => { picking = null; act("order", "lead", id, ...(now === x.id ? [] : [x.id])); } }, pic(`hero:${x.id}`), h("b", {}, x.level), busy.has(x.id) && busy.get(x.id) !== id && h("small", {}, "busy")); }));
  }
  const talentOf = id => rules().leaders[id];

  // --- Wars

  function wars(s) {
    const list = s.foes ?? [], one = list.find(f => f[0] === foe) ?? list[0];
    if (!one) return h("section", { key: "wars", class: "wars" }, h("h2", {}, "Wars"), h("p", { class: "soft" }, s.battalions.some(b => b[2] >= 50) ? "You know no enemy." : s.battalions.length ? "Your first soldiers are on their way." : "Raise a battalion first."));
    const [id, foes, sizes, rest, left] = one, kinds = [...new Set(foes)];
    return h("section", { key: "wars", class: "wars" }, h("h2", {}, "Wars"),
      h("ul", { class: "foes", role: "listbox", "aria-label": "Enemy" }, list.map(([other, , , left, resistance]) => h("li", { key: other }, h("button", { "aria-pressed": String(other === id), onclick: () => { foe = other; draw(); } }, other === WILD ? pic(`sign:war${s.menace}`) : Persona.badge(other), h("span", {}, other === WILD ? rules().menaces[s.menace].label : Realm.rules.names[other], other === WILD ? h("small", {}, `leaves in ${clock(s.menaceLeft)}`) : [left > 0 && h("small", {}, `new army in ${clock(left)}`), Conquest.bar(resistance)]))))),
      h("div", { class: "enemy" }, id === WILD && h("p", {}, rules().menaces[s.menace].text), h("ul", { class: "line up", "aria-label": "Its battalions" }, kinds.map(arm => h("li", { title: rules().arms.find(a => a.id === arm).text }, foes.filter(x => x === arm).length > 1 && `${foes.filter(x => x === arm).length}×`, pic(`sign:arm${arm}`), rules().arms.find(a => a.id === arm).label))),
        id !== WILD && h("div", { class: "line hold" }, h("span", {}, "Resistance"), Conquest.bar(left), h("b", {}, left)), Conquest.need(id),
        h("ul", { class: "choices" }, rules().odds.map((o, i) => choice(o, sizes[i], s.prizes[i], id, rest > 0)))));
  }
  function choice(o, size, [loot, gems, chests, royals, laurels], id, isResting) {
    const goods = [...loot.map((n, i) => [n, `stuff:${i}`]), [gems, "sign:gem"], [chests, "sign:chest"], [royals, "sign:royal"], [laurels, "sign:glory1"]].filter(([n]) => n > 0);
    return h("li", { key: o.id, class: o.id }, h("b", {}, o.label), h("strong", {}, number(size)), h("small", {}, "enemies"), Conquest.promise(id, o), h("ul", { class: "loot" }, goods.map(([n, name]) => h("li", {}, pic(name), number(n)))), h("button", { class: "main", disabled: isResting, "aria-label": `March, ${o.label}`, onclick: () => act("horn", "declare", id, o.id) }, "March"));
  }

  function triumphs(s) {
    return h("section", { key: "won", class: "triumphs" }, h("div", { class: "line" }, h("h2", {}, "Won wars"), h("span", { class: "soft" }, `${s.won} won, ${s.lost} lost`)),
      h("ol", {}, s.triumphs.slice(0, 10).map(([id, name, owner, odds, own, others, lost]) => h("li", { key: id, class: odds }, Realm.rules.names[owner] === name ? Persona.badge(owner) : pic("sign:skull"), h("b", {}, name), h("span", {}, `${number(own)} against ${number(others)}`), h("small", {}, `${number(lost)} lost`)))));
  }

  Object.assign(Army, { open, close, draw, button });
}
