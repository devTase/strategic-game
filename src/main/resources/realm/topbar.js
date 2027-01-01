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
    return h("div", { class: "stuff", title: `${name}. ${i ? "Villagers" : "Villagers and boats"}: ${s.workers[i]}` }, pic(`stuff:${i}`), h("b", {}, s.isAdmin ? "∞" : number(amount)), h("small", {}, s.workers[i] || ""),
      !s.isAdmin && signs[i] > 0 && h("em", { key: round, "aria-hidden": "true" }, `+${number(signs[i])}`));
  }
  function stock(s) {
    return h("div", { class: "plate stock", key: "stock" }, s.stock.map((amount, i) => good(s, amount, i)),
      h("div", { class: `stuff ${s.people >= s.room ? "short" : ""}`, title: "People and room for people" }, pic("sign:people"), h("b", {}, s.isAdmin ? s.people : `${s.people}/${s.room}`)),
      h("button", { class: "stuff", key: "gems", title: "Gems. Open your heroes (Y)", onclick: () => Hall.open() }, pic("sign:gem"), h("b", {}, s.isAdmin ? "∞" : number(s.gems))));
  }

  /** A phone has one button that goes through all speeds. */
  function oneSpeed(s) {
    const at = SPEEDS.findIndex(([speed]) => speed === s.speed), [, sign, label] = SPEEDS[at], [next] = SPEEDS[(at + 1) % SPEEDS.length];
    return h("button", { class: "turn", key: "turn", "aria-label": `Speed: ${label ?? sign}`, onclick: () => Main.order("speed", next) }, sign);
  }
  function allSpeeds(s) {
    return h("div", { class: "pace", key: "pace", role: "group", "aria-label": "Speed" }, SPEEDS.map(([speed, sign, label]) =>
      h("button", { title: label && `${label} (P)`, "aria-label": label ?? sign, "aria-pressed": String(s.speed === speed), onclick: () => Main.order("speed", speed) }, sign)));
  }
  function time(s) {
    const idle = s.workers[4];
    return h("div", { class: "plate time", key: "time" },
      idle > 0 && h("button", { class: "idle", key: "idle", title: "Next villager without work (.)", "aria-label": `Next villager without work, ${idle}`, onclick: () => Main.nextIdle() }, pic("unit:VILLAGER"), h("b", {}, idle)),
      phone.matches ? oneSpeed(s) : allSpeeds(s),
      !phone.matches && Town3.button(),
      h("button", { class: "menu", key: "menu", title: "Menu (Escape)", "aria-label": "Menu", onclick: () => Panel.menu(true) }, "☰"));
  }

  function goal(s) {
    const box = $("goal"); box.hidden = !s.goal || Boolean(s.lords[0][2]); if (box.hidden) return;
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

  Object.defineProperty(Topbar, "isPhone", { get: () => phone.matches });
  Topbar.draw = () => {
    const s = Realm.state; count(s);
    patch($("top"), h("div", { class: "plate me", key: "me" }, Persona.button(), Levels.town(), h("span", { class: "age", title: `Age ${s.age + 1} of ${Realm.rules.ages.length}` }, Realm.rules.ages[s.age].label)), stock(s), time(s));
    goal(s); helps(s);
  };
}
