/* The shop: the Crown Pass, the packs for gems, and the gems. The engine has the rules (Parcels and Till). */
const Shop = { isOpen: false };
{
  const box = document.getElementById("shop"), pic = (name, props) => Panel.picture(name, props);
  const number = n => n.toLocaleString("en-US"), euros = cents => `${(cents / 100).toFixed(2)} €`;
  const TABS = [["PASS", "Crown Pass", () => CrownPass.body()], ["PACKS", "Packs", packs], ["GOODS", "Resources", goods], ["GEMS", "Gems", gems]];
  /** `wish` is the resource that the player clicked, which stands first. */
  let tab = "PASS", wish = 0;

  /** Without a tab the one from before opens again. */
  function open(id = tab, stuff = wish) { Books.close(); tab = id; wish = stuff; Shop.isOpen = true; box.hidden = false; draw(); box.querySelector("[aria-selected=true]").focus(); }
  function close() { Shop.isOpen = false; box.hidden = true; }
  async function buy(...order) { if (await Main.order(...order)) Sound.play("triumph"); }

  // --- The packs

  function inside(rule, loot) {
    const goods = loot.map((amount, i) => [amount, `stuff:${i}`]).filter(([amount]) => amount > 0);
    if (rule.soldiers) goods.push([rule.soldiers, `unit:${Realm.state.shop.soldier}`, "soldiers"]);
    return h("span", { class: "inside" }, goods.map(([amount, picture, label]) => h("span", { key: picture }, pic(picture), label ? `${amount} ${label}` : number(amount))),
      rule.royal && h("span", { key: "royal" }, pic("sign:royal"), "Royal chest"));
  }

  function pack({ id, loot, hold }) {
    const rule = Realm.rules.packs.find(p => p.id === id), missing = rule.price - Realm.state.gems, why = hold ?? (missing > 0 ? `You need ${missing} more gems.` : null);
    return h("li", { key: id }, pic(`sign:pack${id}`), h("div", { class: "words" }, h("b", {}, rule.label), inside(rule, loot), h("span", {}, rule.text)),
      h("div", { class: "act" }, h("button", { class: "main", disabled: Boolean(why), "aria-label": Words.keep(`${Words.say(rule.label)}: ${rule.price} ${Words.say("gems")}`), onclick: () => buy("buypack", id) }, pic("sign:gem"), rule.price), why && h("small", {}, why)));
  }
  function packs() { return h("ul", { key: "packs", class: "crates" }, Realm.state.shop.packs.map(pack)); }

  // --- The resources

  const STUFF = ["Food", "Wood", "Gold", "Stone"];
  function load([id, label, price, amount], i) {
    const missing = price - Realm.state.gems, name = `${Words.say(label)}: ${number(amount)} ${Words.say(STUFF[i])}, ${price} ${Words.say("gems")}`;
    return h("button", { key: id, disabled: missing > 0, title: missing > 0 ? `You need ${missing} more gems.` : label, "aria-label": Words.keep(name), onclick: () => buy("buyload", STUFF[i].toUpperCase(), id) }, h("b", {}, `+${number(amount)}`), h("span", {}, pic("sign:gem"), price));
  }
  function goods() {
    const order = [wish, ...[0, 1, 2, 3].filter(i => i !== wish)];
    return h("ul", { key: "goods", class: "loads" }, order.map(i => h("li", { key: STUFF[i], class: i === wish ? "wish" : null }, pic(`stuff:${i}`), h("div", { class: "words" }, h("b", {}, STUFF[i]), h("span", {}, number(Realm.state.stock[i]))), Realm.state.shop.loads.map(l => load(l, i)))));
  }

  // --- The gems

  /** How many more gems a euro buys than in the smallest bundle, in percent. */
  function bonus(bundle) { const [first] = Realm.rules.bundles; return Math.round((bundle.gems / bundle.cents) / (first.gems / first.cents) * 100 - 100); }

  function sack(bundle) {
    const more = bonus(bundle);
    return h("li", { key: bundle.id }, pic(`sign:gems${bundle.id}`), more > 0 && h("em", { title: "More gems for each euro" }, `+${more}%`), h("b", {}, number(bundle.gems)),
      h("button", { class: "main", disabled: !Realm.state.isTestShop, "aria-label": Words.keep(`${Words.say(bundle.label)}: ${Words.say(euros(bundle.cents))}`), onclick: () => buy("buygems", bundle.id) }, euros(bundle.cents)));
  }
  function gems() {
    return [h("ul", { key: "gems", class: "sacks" }, Realm.rules.bundles.map(sack)), h("p", { key: "note", class: "soft" }, Realm.state.isTestShop ? "Test shop: nobody pays" : "Not for sale yet")];
  }

  // --- The window

  function draw() {
    if (!Shop.isOpen || !Realm.state) return;
    patch(box, h("div", { class: "book deals-of" },
      h("header", {}, h("h1", {}, "Shop"),
        h("div", { class: "tabs", role: "tablist" }, TABS.map(([id, label]) => h("button", { key: id, role: "tab", "aria-selected": String(id === tab), onclick: () => { tab = id; draw(); } }, label))),
        h("span", { class: "purse" }, pic("sign:gem"), number(Realm.state.gems)), h("button", { class: "plain close", onclick: close }, "Close")),
      TABS.find(([id]) => id === tab)[2]()));
  }

  /** The tile in the dock. The gems of the pass call the player. */
  const dockTile = () => ({ face: "sign:shop", act: () => open(Realm.state.pass.gems ? "PASS" : tab), calls: Realm.state.pass.gems });

  Object.assign(Shop, { open, close, draw, dockTile });

  // --- The pictures

  const { poly, oval, stroke } = Pictures.pen, SIGNS = Pictures.SIGNS;
  /** One sign as a part of a different one. */
  function small(name, x, y, size) { const { g } = Pictures.pen; g.save(); g.translate(x, y); g.scale(size, size); SIGNS[name](); g.restore(); }
  function crate(front, side, top) {
    poly([[2, 16], [20, 19], [20, 31], [2, 27]], front); poly([[20, 19], [30, 15], [30, 26], [20, 31]], side); poly([[2, 16], [12, 12.4], [30, 15], [20, 19]], top);
    stroke([[2, 20], [20, 23.2], [30, 19]], "#e0b24a", 1.5); stroke([[20, 19], [20, 31]], "#00000040", 1);
  }
  function pile(places, size) { for (const [x, y] of places) small("gem", x, y, size); }
  Object.assign(SIGNS, {
    shop() {
      poly([[4, 13], [28, 13], [28, 29], [4, 29]], "#7a5230"); poly([[7, 16], [25, 16], [25, 24], [7, 24]], "#2a1a10"); small("gem", 10.6, 15, .34); poly([[3, 24], [29, 24], [29, 30], [3, 30]], "#9a6a3c");
      for (let i = 0; i < 6; i++) { const x = 2 + i * 4.67; poly([[x + 1, 3], [x + 4.2, 3], [x + 4.67, 12], [x, 12]], i % 2 ? "#f0e4c8" : "#6b3f86"); oval(x + 2.33, 12, 2.33, 2.4, i % 2 ? "#f0e4c8" : "#6b3f86"); }
    },
    masons() { small("tools", 0, 4, .86); poly([[14, 21], [31, 21], [31, 30], [14, 30]], "#a8543a"); stroke([[14, 25.5], [31, 25.5]], "#e6cdb4", 1.1); stroke([[22.5, 21], [22.5, 25.5]], "#e6cdb4", 1.1); for (const x of [18, 27]) stroke([[x, 25.5], [x, 30]], "#e6cdb4", 1.1); },
    packBEGINNER() { stroke([[14, 16], [14, 5]], "#5d8a3a", 2); oval(9.4, 7, 4.8, 2.7, "#86b850"); oval(19, 4.4, 4.8, 2.7, "#9ccc62"); crate("#5d7f46", "#476436", "#7da05e"); },
    packBUILDER() { small("tools", 5, 0, .66); crate("#96683a", "#754e2a", "#b98a54"); },
    packWAR() { stroke([[7, 1], [20, 16]], "#dfe4e8", 2.6); stroke([[24, 1], [11, 16]], "#c4ccd2", 2.6); stroke([[13, 14], [18, 9.6]], "#e0b24a", 1.8); stroke([[13, 9.6], [18, 14]], "#e0b24a", 1.8); crate("#9a3428", "#74241c", "#bc5040"); },
    gemsHANDFUL() { pile([[3, 14], [15, 15], [9, 9]], .42); },
    gemsPOUCH() { pile([[6, 2], [14, 1]], .4); poly([[10, 11], [22, 11], [28, 22], [25, 30], [7, 30], [4, 22]], "#8a5a34"); poly([[18, 11], [22, 11], [28, 22], [25, 30], [18, 30]], "#6f4626"); stroke([[9, 12.4], [23, 12.4]], "#e0b24a", 2); },
    gemsCASKET() { pile([[3, 4], [16, 4], [9.5, 1]], .42); poly([[3, 15], [29, 15], [29, 29], [3, 29]], "#6b3f86"); poly([[3, 22], [29, 22], [29, 29], [3, 29]], "#573070"); stroke([[3, 15], [29, 15], [29, 29], [3, 29], [3, 15]], "#e0b24a", 1.6); poly([[13.4, 17], [18.6, 17], [18.6, 22.6], [13.4, 22.6]], "#f0c850"); },
    gemsVAULT() { oval(16, 27, 15, 4, "#00000038"); pile([[1, 17], [11, 18], [20.6, 17], [5.6, 9.6], [15.6, 9.6], [10.6, 1.6]], .36); oval(5, 29, 2.8, 1.5, "#f0c850"); oval(27, 29, 2.8, 1.5, "#e0b24a"); oval(16, 30, 2.8, 1.5, "#f6d470"); },
  });
}
