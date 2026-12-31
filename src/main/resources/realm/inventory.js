"use strict";
/* The inventory: the things that nobody wears, the materials with the smith, and the treasures. A new tab is one more entry in TABS. */
const Inventory = { isOpen: false };
{
  const box = document.getElementById("inventory"), pic = (name, props) => Panel.picture(name, props), number = n => n.toLocaleString("en-US");
  const TABS = [
    { id: "things", label: "Things", draw: things },
    { id: "materials", label: "Materials", draw: () => Smithy.draw() },
    { id: "treasures", label: "Treasures", draw: treasures }
  ];
  /** What each treasure is, how much the town has, and the window for it. */
  const TREASURES = [
    { id: "eggs", picture: s => `sign:egg${Roster.LEVELS.indexOf(s.eggs[0]?.[1] ?? "COMMON")}`, label: "Eggs", count: s => s.eggs.length, most: () => Realm.rules.nests, note: s => s.eggs.some(e => e[2] === 0) && "Ready to hatch", open: () => Stable.open() },
    { id: "pieces", picture: () => "sign:piece", label: "Pieces of a treasure map", count: s => s.pieces, most: () => Realm.rules.pieces, note: s => s.pieces >= Realm.rules.pieces && "The map is complete", open: () => Museum.open() },
    { id: "runes", picture: () => "sign:rune", label: "Runes", count: s => s.runes, most: () => Realm.rules.chest.runes, open: () => Hall.open(Object.keys(Realm.rules.heroes).find(id => Realm.rules.heroes[id].rarity === "MYTHIC")) },
    { id: "finds", picture: () => "sign:museum", label: "Finds for the museum", count: s => s.finds.length, most: () => Object.keys(Realm.rules.finds).length, open: () => Museum.open() }
  ];
  let tab = "things", slot = null, rarity = null, gear = null, mix = null, sure = null;

  /** Without a number it opens at the last tab, and with one it shows this thing. */
  function open(id) {
    Books.close(); Inventory.isOpen = true; mix = sure = null; box.hidden = false;
    if (id) { tab = "things"; slot = rarity = null; gear = id; }
    draw(); box.querySelector(".close")?.focus();
  }
  function close() { Inventory.isOpen = false; box.hidden = true; }

  /** A click that the player must do two times. {@code what} is the same as long as the click means the same. */
  function isSure(what) { return sure === what; }
  async function confirm(what, ...parts) {
    if (sure !== what) { sure = what; draw(); return; }
    sure = null;
    if (await Main.order(...parts)) Sound.play("coin");
  }

  /** The button on the map. It calls when nothing more fits in. */
  function button() {
    const { bag, parts } = Realm.state, isFull = bag.length >= Realm.rules.bag;
    if (!bag.length && !parts.some(Boolean)) return false;
    return h("button", { key: "inventory", class: `hero ${isFull ? "calls" : ""}`, title: "Inventory", "aria-label": isFull ? "Inventory, full" : "Inventory", onclick: () => open() }, pic("sign:bag"), isFull && h("b", {}, "Full"));
  }

  function draw() {
    if (!Inventory.isOpen || !Realm.state) return;
    const s = Realm.state;
    patch(box, h("div", { class: "book pack" },
      h("header", {}, h("h1", {}, "Inventory"), h("div", { class: "tabs", role: "tablist" }, TABS.map(t => h("button", { key: t.id, role: "tab", "aria-selected": String(t.id === tab), onclick: () => { tab = t.id; mix = sure = null; draw(); } }, t.label))),
        h("span", { class: "purse" }, pic("stuff:2"), number(Math.floor(s.stock[2]))), h("button", { class: "plain close", onclick: close }, "Close")),
      h("div", { class: "page", key: tab, role: "tabpanel" }, TABS.find(t => t.id === tab).draw())));
  }

  // --- Things

  /** One row of buttons for a choice. The first one is for all, if there is one. */
  function chips(label, list, chosen, choose) {
    return h("div", { class: "chips", role: "group", "aria-label": label }, list.map(x => h("button", { key: String(x.id), class: x.rarity, "aria-pressed": String(x.id === chosen), title: x.picture ? x.label : null, "aria-label": x.label, onclick: () => { sure = null; choose(x.id); draw(); } }, x.picture ? pic(x.picture) : x.label)));
  }
  const slots = () => Realm.rules.slots.map(s => ({ id: s.id, label: s.label, picture: Things.signOf(s.id) }));
  /** Only heroes are mythic. */
  const levels = () => Roster.LEVELS.slice(0, 4).map((id, i) => ({ id, label: Realm.rules.rarities[i], rarity: id }));

  function things() {
    const { bag } = Realm.state, shown = bag.filter(g => (!slot || g.slot === slot) && (!rarity || g.rarity === rarity)).sort((a, b) => b.worth - a.worth || a.id - b.id);
    if (!bag.some(g => g.id === gear)) gear = null;
    if (mix) { mix = mix.filter(id => bag.some(g => g.id === id)); if (!mix.length) mix = null; }
    const chosen = bag.find(g => g.id === gear);
    return [
      h("div", { class: "filter" }, chips("Place", [{ id: null, label: "All" }, ...slots()], slot, id => { slot = id; }), chips("Category", [{ id: null, label: "All" }, ...levels()], rarity, id => { rarity = id; }), h("span", { class: "soft" }, `${bag.length}/${Realm.rules.bag}`)),
      h("div", { class: "store" }, h("ul", { class: "goods-of" }, shown.map(tile)), !shown.length && h("p", {}, bag.length ? "None of these" : "Chests, dungeons and the merchant have things for your heroes."), !mix && sale(shown)),
      mix ? mixer(bag) : chosen ? facts(chosen) : h("section", { class: "one", key: "none" }, shown.length > 0 && h("p", {}, "Choose a thing"))
    ];
  }

  function tile(g) {
    const isOut = mix && kindOfMix() !== g.rarity;
    return h("li", { key: g.id }, h("button", { class: `thing ${g.rarity}`, disabled: Boolean(isOut), "aria-pressed": String(mix ? mix.includes(g.id) : g.id === gear), "aria-label": `${g.name}: ${Things.text(g)}`, title: `${g.name}: ${Things.text(g)}`, onclick: () => pick(g) }, pic(Things.signOf(g.slot)), h("small", {}, g.worth)));
  }

  function pick(g) {
    sure = null;
    if (!mix) gear = g.id;
    else if (mix.includes(g.id)) mix = mix.filter(id => id !== g.id);
    else if (mix.length < Realm.rules.smithy.fuse) mix = [...mix, g.id];
    draw();
  }

  /** Sells all that the filter shows. The second click has the sum. */
  function sale(shown) {
    if (!shown.length) return false;
    const ids = shown.map(g => g.id).join(), gold = shown.reduce((sum, g) => sum + g.gold, 0), what = `all ${ids}`;
    return h("button", { class: isSure(what) ? "all again" : "all", onclick: () => confirm(what, "sellgear", ids) }, isSure(what) ? `Sell ${shown.length === 1 ? "this thing" : `these ${shown.length} things`} for ${number(gold)} gold?` : [slot || rarity ? "Sell all of these" : "Sell all", pic("stuff:2"), number(gold)]);
  }

  function facts(g) {
    const dust = Realm.rules.smithy.reforge[Roster.LEVELS.indexOf(g.rarity)], i = Realm.rules.parts.findIndex(p => p.id === "DUST"), same = Realm.state.bag.filter(x => x.rarity === g.rarity).length;
    return h("section", { class: `one ${g.rarity}`, key: "one" }, pic(Things.signOf(g.slot)), h("h2", {}, g.name), h("p", {}, g.effect), Things.traits(g), h("p", {}, `Worth ${g.worth}`),
      h("button", { class: Realm.state.parts[i] < dust ? "poor" : null, onclick: async () => { if (await Main.order("reforge", g.id)) Sound.play("coin"); } }, "New buffs", pic("sign:mDUST"), `${Realm.state.parts[i]}/${dust}`),
      g.rarity !== "LEGENDARY" && h("button", { disabled: same < Realm.rules.smithy.fuse, onclick: () => startMix(g) }, "Combine four"),
      h("button", { onclick: async () => { if (await Main.order("sellgear", g.id)) Sound.play("coin"); } }, "Sell", pic("stuff:2"), g.gold));
  }

  // --- Four things become one

  const kindOfMix = () => Realm.state.bag.find(g => g.id === mix[0])?.rarity;
  /** The chosen thing gives the place. The others are the ones with the least worth. */
  function startMix(g) {
    const others = Realm.state.bag.filter(x => x.rarity === g.rarity && x.id !== g.id).sort((a, b) => a.worth - b.worth || a.id - b.id);
    mix = [g, ...others.slice(0, Realm.rules.smithy.fuse - 1)].map(x => x.id); draw();
  }

  function mixer(bag) {
    const own = mix.map(id => bag.find(g => g.id === id)), i = Roster.LEVELS.indexOf(own[0].rarity) + 1, next = Realm.rules.smithy.forge[own[0].slot][i], need = Realm.rules.smithy.fuse;
    return h("section", { class: "one mix", key: "mix" },
      h("ul", {}, Array.from({ length: need }, (_, k) => own[k] ? h("li", { key: own[k].id }, h("button", { class: `thing ${own[k].rarity}`, title: `${own[k].name}: ${Things.text(own[k])}`, "aria-label": `Take out: ${own[k].name}`, onclick: () => pick(own[k]) }, pic(Things.signOf(own[k].slot)))) : h("li", { key: `empty${k}`, class: "empty" }))),
      h("div", { class: `made ${Roster.LEVELS[i]}` }, pic(Things.signOf(own[0].slot)), h("b", {}, next.name), h("small", {}, `${Realm.rules.rarities[i]}, ${Smithy.buffs(next.buffs)}`)),
      h("button", { class: "main", disabled: own.length < need, onclick: async () => { const ids = mix.join(); mix = null; if (await Main.order("fuse", ids)) Sound.play(`chest${i}`); draw(); } }, "Combine"),
      h("button", { onclick: () => { mix = null; draw(); } }, "Back"));
  }

  // --- Treasures

  function treasures() {
    const s = Realm.state;
    return h("ul", { class: "treasures" }, TREASURES.map(t => { const note = t.note?.(s); return h("li", { key: t.id }, h("button", { class: note ? "calls" : null, onclick: t.open }, pic(t.picture(s)), h("span", {}, h("b", {}, t.label), h("span", {}, `${t.count(s)}/${t.most()}`), note && h("small", {}, note)))); }));
  }

  Object.assign(Inventory, { open, close, draw, button, chips, slots, levels, isSure, confirm });
}
