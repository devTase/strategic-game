/* The Crown Pass, a tab in the window of the shop: what it gives, its price in gems, and the gems of each day. The engine has the rules (Passes). */
const CrownPass = {};
{
  const pic = (name, props) => Panel.picture(name, props);
  const FACES = { STUDY: "sign:study", RAISE: "site:TOWN_CENTER", SPEED: "sign:tools", WORK: "unit:VILLAGER", AWAY: "sign:moonwork", GEMS: "sign:gem", SAGA: "sign:sagaflag", FRAME: "sign:frameCROWN" };
  const rules = () => Realm.rules.pass, now = () => Realm.state.pass;

  const isActive = () => now().days > 0;
  const canBuy = () => now().days <= rules().early;

  async function buy() { if (await Main.order("buypass")) Sound.play("triumph"); }
  async function takeGems() { if (await Main.order("passgems")) Sound.play("coin"); }

  function gift({ id, label }) {
    const { gems } = now(), waits = id === "GEMS" && gems > 0;
    return h("li", { key: id }, pic(FACES[id]), h("span", {}, label), waits && h("button", { class: "main", "aria-label": `Take ${gems} gems`, onclick: takeGems }, "Take", pic("sign:gem"), gems));
  }

  function offer() {
    const { price, days } = rules(), missing = price - Realm.state.gems;
    return h("footer", { key: "offer" }, missing > 0 && h("p", {}, `You need ${missing} more gems.`),
      h("button", { class: "main", disabled: missing > 0, onclick: buy }, isActive() ? `Renew for ${days} days` : `Start for ${days} days`, pic("sign:gem"), price));
  }

  const body = () => [
    isActive() && h("p", { key: "left", class: "soft" }, now().days === 1 ? "Last day" : `${now().days} days left`),
    h("ul", { key: "gives", class: "gives" }, rules().gives.map(gift)),
    canBuy() && offer()];

  /** A switch for something that the pass gives. Without the pass it has a crown, and a click shows the pass. */
  function automatic(isOn, title, turn) {
    if (!isActive()) return h("button", { class: "auto", key: "auto", title: "With the Crown Pass", onclick: () => Shop.open("PASS") }, "Automatic", pic("sign:crownpass"));
    return h("button", { class: "auto", key: "auto", role: "switch", "aria-checked": String(isOn), title, onclick: turn }, "Automatic", h("i", {}));
  }

  Object.assign(CrownPass, { body, isActive, automatic });

  const { poly, oval, stroke } = Pictures.pen;
  Object.assign(Pictures.SIGNS, {
    crownpass() {
      poly([[5, 9], [27, 9], [27, 27], [16, 31], [5, 27]], "#5a2f78"); poly([[16, 9], [27, 9], [27, 27], [16, 31]], "#452260"); stroke([[5, 9], [27, 9], [27, 27], [16, 31], [5, 27], [5, 9]], "#e0b24a", 1.8);
      poly([[7, 13], [5, 1], [11, 6], [16, 0], [21, 6], [27, 1], [25, 13]], "#f0c850"); poly([[16, 0], [21, 6], [27, 1], [25, 13], [16, 13]], "#d09a30"); stroke([[7, 12.4], [25, 12.4]], "#a87820", 2); oval(16, 7.6, 1.9, 2.3, "#c23a3a");
      poly([[16, 16], [20.6, 21], [16, 26.6], [11.4, 21]], "#54bdd2"); poly([[16, 16], [16, 26.6], [11.4, 21]], "#a9e6f0");
    },
    moonwork() {
      const { g } = Pictures.pen; oval(20, 12, 10, 10, "#f4e6a8"); g.save(); g.globalCompositeOperation = "destination-out"; oval(25, 9, 9, 9, "#000"); g.restore();
      for (const [x, y] of [[27, 7], [24, 13], [29, 15]]) oval(x, y, 1.1, 1.1, "#fff3c0"); stroke([[4, 29], [15, 16]], "#8a6238", 3); poly([[8, 13], [13, 11], [20, 18], [18, 23]], "#aab2b8"); poly([[8, 13], [13, 11], [16, 14]], "#dfe6ea");
    },
  });
}
