"use strict";
/* The plates at the top: who the player is, the goods of the town, and the time. Also the next goal and what helps the town for some minutes. */
const Topbar = {};

{
  const STUFF = ["food", "wood", "gold", "stone"], SPEEDS = [[0, "❚❚", "Pause"], [1, "1×"], [2, "2×"], [4, "4×"]];
  /** Milliseconds between two signs for new goods. */
  const RISE = 2000;
  /** The same rule as in hud.css. */
  const phone = matchMedia("(max-width: 700px), (max-height: 500px)");
  const $ = id => document.getElementById(id), pic = (name, props) => Panel.picture(name, props);
  /** The stock at the last answer, what came in since the last signs, and the signs that the page shows now. Each round of signs has its number. */
  let before = null, won = [0, 0, 0, 0], signs = [], round = 0, signsAt = 0;

  /** A phone has no room for 12,340, so it shows 12.3k. */
  const number = n => phone.matches && n >= 10000 ? `${(n / 1000).toFixed(n < 100000 ? 1 : 0)}k` : n.toLocaleString("en-US");

  /** Counts what comes into the stock, and shows it from time to time and not for each villager. */
  function count(s) {
    if (!before || s.isFresh) { before = s.stock; won = [0, 0, 0, 0]; signs = []; return; }
    won = won.map((sum, i) => sum + Math.max(0, s.stock[i] - before[i])); before = s.stock;
    const now = performance.now(); if (now - signsAt < RISE) return;
    signsAt = now; round++; signs = won; won = [0, 0, 0, 0];
  }

  function good(s, amount, i) {
    const name = STUFF[i][0].toUpperCase() + STUFF[i].slice(1);
    return h("button", { class: "stuff", key: name, onclick: () => Shop.open("GOODS", i), title: `${name}. ${i ? "Villagers" : "Villagers and boats"}: ${s.workers[i]}` }, pic(`stuff:${i}`), h("b", {}, s.isAdmin ? "∞" : number(amount)), h("small", {}, s.workers[i] || ""),
      !s.isAdmin && signs[i] > 0 && h("em", { key: round, "aria-hidden": "true" }, `+${number(signs[i])}`));
  }
  function stock(s) {
    return h("div", { class: "plate stock", key: "stock" }, s.stock.map((amount, i) => good(s, amount, i)),
      h("div", { class: `stuff ${s.people >= s.room ? "short" : ""}`, title: "People and room for people" }, pic("sign:people"), h("b", {}, s.isAdmin ? s.people : `${s.people}/${s.room}`)),
      h("button", { class: "stuff", key: "gems", title: "Gems. Open the shop", onclick: () => Shop.open("GEMS") }, pic("sign:gem"), h("b", {}, s.isAdmin ? "∞" : number(s.gems))));
  }

  /** A phone has one button that goes through all speeds. */
  function oneSpeed(s) {
    const at = SPEEDS.findIndex(([speed]) => speed === s.speed), [, sign, label] = SPEEDS[at], [next] = SPEEDS[(at + 1) % SPEEDS.length];
    return h("button", { class: "turn", key: "turn", "aria-label": `Speed: ${label ?? sign}`, onclick: () => Main.order("speed", next) }, sign);
  }
  /** The speed of the game when it does not wait, and whether the list of the other speeds is open. */
  let pace = 1, isPicking = false;
  function pick(isOpen) { isPicking = isOpen; Topbar.draw(); }
  const pause = () => Main.order("speed", Realm.state.speed ? 0 : pace);
  /** One button for the pause, and one that shows the speed. A click on the speed opens the others below it. */
  function speeds(s) {
    if (s.speed) pace = s.speed; const signOf = speed => SPEEDS.find(([x]) => x === speed)[1], others = [1, 2, 4].filter(x => x !== pace);
    return [h("button", { key: "pause", title: "Pause (P)", "aria-label": "Pause", "aria-pressed": String(!s.speed), onclick: pause }, SPEEDS[0][1]),
      h("div", { class: "pace", key: "pace" }, h("button", { class: "now", title: "Speed", "aria-label": `Speed: ${signOf(pace)}`, "aria-expanded": String(isPicking), onclick: () => pick(!isPicking) }, signOf(pace)),
        isPicking && h("div", { class: "others", role: "group", "aria-label": "Speed" }, others.map(x => h("button", { key: x, onclick: () => { pace = x; pick(false); Main.order("speed", x); } }, signOf(x)))))];
  }
  document.addEventListener("pointerdown", e => { if (isPicking && !e.target.closest?.(".pace")) pick(false); }, true);
  function time(s) {
    const idle = s.workers[4];
    return h("div", { class: "plate time", key: "time" },
      idle > 0 && h("button", { class: "idle", key: "idle", title: "Select all villagers without work", "aria-label": `Select all villagers without work, ${idle}`, onclick: () => Idlers.choose() }, pic("unit:VILLAGER"), h("b", {}, idle)),
      phone.matches ? oneSpeed(s) : speeds(s),
      !phone.matches && Town3.button(),
      h("button", { class: "menu", key: "menu", title: "Menu (Escape)", "aria-label": "Menu", onclick: () => Panel.menu(true) }, "☰"));
  }

  /** The way out for a player who looks at the map after the end. */
  const lost = box => { box.style.setProperty("--done", "0%"); patch(box, h("div", { class: "lost", key: "lost" }, "Your town has fallen", h("button", { class: "main", onclick: Panel.ask }, "New game"))); };
  function goal(s) {
    const box = $("goal"), hasFallen = Boolean(s.lords[0][2]); box.hidden = !s.goal && !hasFallen; if (box.hidden) return; if (hasFallen) { lost(box); return; }
    const { done, amount } = s.goal, percent = amount > 1 ? Math.min(100, done / amount * 100) : 0;
    patch(box, Story.goal(s.goal)); box.style.setProperty("--done", `${percent}%`);
  }

  /** The feast, the drums and the titans: each one is there for some minutes only. */
  function helps(s) {
    const wares = [["feast", "FEAST"], ["drums", "DRUMS"]].map(([key, name]) => s.merchant[key] > 0 && h("span", { key, class: "help", title: Realm.rules.goods[name].text }, pic(`sign:${key}`), clock(s.merchant[key])));
    const masons = s.shop.masons > 0 && h("span", { key: "masons", class: "help", title: Realm.rules.packs.find(p => p.id === "BUILDER").text }, pic("sign:masons"), clock(s.shop.masons));
    const titans = s.bosses.filter(b => b[4] > 0).map(b => h("button", { key: `titan${b[0]}`, class: "help titan", title: `${Realm.rules.kinds[b[1]].label}. It goes back to sleep after this time`, onclick: () => Main.toBoss(b) }, pic(`unit:${b[1]}`), clock(b[4])));
    patch($("helps"), !s.lords[0][2] && [wares, masons, titans]);
  }

  Topbar.pause = pause;
  /** For Escape: closes the list of the speeds, or returns false. */
  Topbar.back = () => { if (!isPicking) return false; pick(false); return true; };
  Object.defineProperty(Topbar, "isPhone", { get: () => phone.matches });
  Topbar.draw = () => {
    const s = Realm.state; count(s);
    patch($("top"), h("div", { class: "plate me", key: "me" }, Persona.button(), Levels.town(), h("span", { class: "age", title: `Age ${s.age + 1} of ${Realm.rules.ages.length}` }, Realm.rules.ages[s.age].label)), stock(s), time(s));
    goal(s); helps(s);
  };
}
