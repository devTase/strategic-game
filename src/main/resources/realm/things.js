"use strict";
/* The things of the heroes: how each window shows one with its buffs, the places on a hero, and what fits there. Also the signs for buffs and materials. */
const Things = {};
{
  const SIGNS = { WEAPON: "weapon", ARMOUR: "coat", BOOTS: "boots", CHARM: "charm" };
  const pic = (name, props) => Panel.picture(name, props);
  const signOf = slot => `sign:${SIGNS[slot]}`;
  let place = "WEAPON";

  /** The buffs of a thing, one below the other. */
  const traits = g => g.traits.length > 0 && h("ul", { class: "traits" }, g.traits.map(([buff, text]) => h("li", { key: buff }, pic(`sign:b${buff}`), text)));
  /** The same in one line, for a hint. */
  const text = g => [g.effect, ...g.traits.map(([, words]) => words)].join(", ");

  const wornBy = (x, slot) => x.gear.find(g => g.slot === slot);
  const gain = (x, g) => g.worth - (wornBy(x, g.slot)?.worth ?? 0);
  const fits = slot => Realm.state.bag.filter(g => g.slot === slot).sort((a, b) => b.worth - a.worth || a.id - b.id);
  const hasBetter = x => Realm.state.bag.some(g => gain(x, g) > 0);

  async function act(sound, ...parts) { if (await Main.order(...parts)) Sound.play(sound); }

  /** What a hero wears. A click shows what else fits there. */
  function slots(x) {
    return h("ul", { class: "slots" }, Realm.rules.slots.map(({ id, label }) => {
      const worn = wornBy(x, id);
      return h("li", { key: id, class: worn?.rarity },
        h("button", { class: "place", "aria-pressed": String(place === id), "aria-label": worn ? `${label}: ${worn.name}, ${text(worn)}` : label, onclick: () => { place = id; Hall.draw(); } }, pic(signOf(id), { class: worn ? null : "none" }),
          h("span", {}, worn ? [h("b", {}, worn.name), h("small", {}, worn.effect), traits(worn)] : h("small", {}, label))),
        worn && h("button", { class: "off", title: "Put it in the inventory", "aria-label": `Take off: ${worn.name}`, onclick: () => act("order", "takeoff", x.id, id) }, pic("sign:remove")));
    }));
  }

  /** What is in the inventory for the chosen place, and the buttons for the best things. */
  function side(x) {
    const label = Realm.rules.slots.find(s => s.id === place).label, list = x ? fits(place) : [], { heroes } = Realm.state;
    return h("section", { class: "side", key: "side" },
      x && h("h2", {}, label), x && (list.length ? h("ul", { class: "offers-of", key: place }, list.map(g => offer(x, g))) : h("p", {}, "Nothing in your inventory")),
      h("div", { class: "best" },
        x && h("button", { class: "main", disabled: !hasBetter(x), onclick: () => act("order", "best", x.id) }, `Best things for ${Realm.rules.heroes[x.id].label.split(" ").at(-1)}`),
        heroes.length > 0 && h("button", { title: "The rarest and strongest heroes choose first", disabled: !heroes.some(hasBetter), onclick: () => act("order", "best") }, "Best things for all heroes"),
        heroes.length > 0 && h("button", { onclick: () => Recycle.start() }, "Recycle heroes")));
  }

  function offer(x, g) {
    const more = gain(x, g);
    return h("li", { key: g.id }, h("button", { class: g.rarity, "aria-label": `Give ${g.name} to ${Realm.rules.heroes[x.id].label}: ${text(g)}`, onclick: () => act("order", "equip", x.id, g.id) },
      pic(signOf(g.slot)), h("span", {}, h("b", {}, g.name), h("small", {}, g.effect), traits(g)), h("em", { class: more > 0 ? "up" : more < 0 ? "down" : null, title: "Worth, beside what the hero wears" }, more > 0 ? `+${more}` : more < 0 ? `−${-more}` : "=")));
  }

  Object.assign(Things, { signOf, traits, text, slots, side });

  // --- The signs, 32 x 32

  const { poly, oval, stroke } = Pictures.pen, S = Pictures.SIGNS;
  Object.assign(S, {
    bag() { oval(16, 21, 13, 10, "#8a5a30"); poly([[4, 19], [11, 9], [21, 9], [28, 19]], "#8a5a30"); oval(12, 19, 6, 7, "#b07a44"); poly([[10, 9], [7, 2], [13, 4], [16, 1], [19, 4], [25, 2], [22, 9]], "#c9954f"); stroke([[10, 9.4], [22, 9.4]], "#e8d8a8", 2.6); stroke([[21, 10], [25, 15]], "#e8d8a8", 1.8); stroke([[14, 24], [21, 17]], "#f0d28a", 2.4); stroke([[14, 18.6], [19.6, 24]], "#f0d28a", 2.4); },
    // The materials
    mIRON() { poly([[3, 27], [6, 20], [13, 22], [15, 28]], "#6d757d"); poly([[12, 28], [16, 19], [27, 21], [29, 28]], "#8b949c"); poly([[16, 19], [27, 21], [24, 24], [15, 23]], "#b9c2ca"); poly([[7, 19], [20, 3], [25, 5], [23, 10], [18, 9], [12, 21]], "#aab3bb"); poly([[7, 19], [20, 3], [22, 4], [9, 20]], "#dfe5ea"); for (const [x, y] of [[8, 24], [20, 25], [25, 25.4]]) oval(x, y, 1.3, 1, "#a5532c"); },
    mHIDE() { poly([[9, 2], [12, 7], [20, 7], [23, 2], [28, 5], [25, 11], [26, 20], [31, 25], [27, 30], [21, 26], [16, 31], [11, 26], [5, 30], [1, 25], [6, 20], [7, 11], [4, 5]], "#7a4c28"); poly([[12, 9], [20, 9], [23, 13], [23, 21], [16, 27], [9, 21], [9, 13]], "#b07c48"); for (const [x, y, r] of [[13, 14, 1.8], [19, 17, 2.2], [14, 20.6, 1.6]]) oval(x, y, r, r * .8, "#8a5a30"); },
    mBONE() { for (const [a, b, colour] of [[[7, 25], [25, 7], "#d8ccac"], [[7, 7], [25, 25], "#f2e9d2"]]) { stroke([a, b], colour, 4.6); const k = Math.sign(b[1] - a[1]); for (const [[x, y], out] of [[a, -1], [b, 1]]) { oval(x + out * 2.6, y - out * k * .6, 3.2, 3.2, colour); oval(x - out * .6, y + out * k * 2.6, 3.2, 3.2, colour); } } },
    mDUST() { poly([[2, 28], [9, 21], [16, 19], [24, 22], [30, 28]], "#5b4a9a"); poly([[7, 26], [13, 22], [18, 21.6], [24, 26]], "#9a86e0"); for (const [x, y, r] of [[16, 10, 8], [6, 14, 4], [26, 13, 4.6], [22, 24, 2.6], [11, 25, 2.4]]) poly([[x, y - r], [x + r * .22, y - r * .22], [x + r, y], [x + r * .22, y + r * .22], [x, y + r], [x - r * .22, y + r * .22], [x - r, y], [x - r * .22, y - r * .22]], r > 5 ? "#fff3b8" : "#dcd2ff"); },
    mHEART() { poly([[16, 30], [3, 17], [3, 8], [9, 3], [16, 8], [23, 3], [29, 8], [29, 17]], "#4b4f56"); poly([[16, 8], [23, 3], [29, 8], [29, 17], [16, 30]], "#33363c"); stroke([[9, 7], [13, 13], [8, 17], [14, 21], [16, 27]], "#7dffb0", 2.2); stroke([[13, 13], [20, 12], [24, 17], [18, 21]], "#7dffb0", 1.8); stroke([[20, 12], [23, 7]], "#c8ffe0", 1.4); oval(16, 16, 3, 3, "#d8ffe8"); },
    // The buffs
    bATTACK() { S.attack(); }, bHEALTH() { S.heart(); }, bARMOUR() { S.armour(); }, bUNDEAD() { S.skull(); }, bSOLDIERS() { S.arena(); }, bBOSSES() { S.CROWN(); },
    bSPEED() { poly([[13, 4], [21, 4], [21, 18], [28, 22], [28, 27], [12, 27]], "#a5774a"); poly([[12, 4], [22, 4], [22, 8], [12, 8]], "#dcb680"); stroke([[12, 27], [28, 27]], "#3a2616", 2.2); for (const [x, y] of [[4, 10], [2, 16], [4, 22]]) stroke([[x, y], [x + 6, y]], "#dff2fa", 2.4); },
    bHASTE() { poly([[8, 5], [24, 5], [17.4, 16], [24, 27], [8, 27], [14.6, 16]], "#cfe8f2"); poly([[11, 9], [21, 9], [16, 16]], "#e8b83a"); poly([[10.4, 26], [16, 19], [21.6, 26]], "#e8b83a"); for (const y of [4, 28]) stroke([[7, y], [25, y]], "#8a5a30", 3.4); },
    bLUCK() { stroke([[16, 17], [18, 25], [15, 30]], "#4f8a30", 2.4); for (const [x, y] of [[11, 7.4], [21, 7.4], [11, 16.6], [21, 16.6]]) { oval(x, y, 5.4, 5, "#5ea83a"); oval(x - 1, y - 1, 2.6, 2.2, "#96d86a"); } },
    bBEASTS() { oval(16, 21, 8, 7, "#c98a4e"); for (const [x, y] of [[6, 14], [12, 7], [20, 7], [26, 14]]) oval(x, y, 3.1, 4.2, "#c98a4e"); oval(16, 22, 4.6, 3.6, "#8a5a30"); },
    bGIANTS() { stroke([[6, 28], [15, 18]], "#7a5230", 5); poly([[12, 17], [17, 7], [25, 3], [30, 8], [27, 17], [17, 22]], "#a5774a"); for (const [x, y] of [[18, 10], [24, 7], [26, 13], [19, 17]]) oval(x, y, 1.9, 1.9, "#dfe3e7"); },
    bOUTLAWS() { oval(16, 14, 9, 11, "#d9a877"); poly([[5, 12], [7, 4], [16, 1], [25, 4], [27, 12]], "#4a3a2a"); poly([[6, 16], [26, 16], [23, 26], [16, 31], [9, 26]], "#a5382a"); poly([[16, 16], [26, 16], [23, 26], [16, 31]], "#7f2a20"); oval(12.4, 13.6, 1.4, 1.2, "#1c1410"); oval(19.6, 13.6, 1.4, 1.2, "#1c1410"); }
  });
}
