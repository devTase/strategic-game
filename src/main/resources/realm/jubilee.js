"use strict";
/* The event of the week: its tab in the window of the saga, the short show for each step, and the show for its end. The toys are in toys.js. */
const Jubilee = { isTab: false, isBusy: false };
{
  const $ = id => document.getElementById(id), pic = (name, props) => Panel.picture(name, props), number = n => n.toLocaleString("en-US");
  const box = $("jubilee");
  /** How long the small show for a step and the card of a new event stay, in milliseconds. */
  const MOMENT = 3000, CARD = 7000;
  /** The colours of each event, for flags, hats and its page. */
  const INKS = { TABLE: ["#f0c85a", "#c8382c", "#8fae3c"], MILESTONE: ["#a9e0d2", "#3f8f7e", "#f0cf7a"], HAMMER: ["#e6e1d0", "#c87a3a", "#8f979f"], HORNS: ["#eef5fa", "#7fb4d8", "#c9d6e0"], LANTERNS: ["#ffb04a", "#d8452f", "#ffe08a"], LANCE: ["#f4e6c0", "#c0392b", "#4f9a70"] };
  const WAYS = { FOOD: "stuff:0", WOOD: "stuff:1", GOLD: "stuff:2", STONE: "stuff:3", LAND: "sign:COMPASS", CHEST: "sign:chest", MISSION: "sign:squad", DUNGEON: "sign:den", BUILD: "sign:tools", LEVEL: "sign:levels", WILD: "sign:attack", DEER: "unit:DEER:-1", BOSS: "sign:skull", LOAD: "sign:cart", BUY: "sign:merchant", FIGHT: "sign:attack", SOLDIERS: "unit:SWORDSMAN:0", DUEL: "sign:arena", WAR: "sign:army" };
  const TREATS = { GEMS: "sign:gem", CHEST: "sign:chest", ROYAL: "sign:royal", PIECE: "sign:piece" };
  const rules = () => Realm.rules.fair, now = () => Realm.state.fair, event = () => rules().events[now().event], steps = () => rules().steps;
  const reached = () => steps().filter(s => s.points <= now().points).length;
  const isReady = i => !now().taken[i] && steps()[i].points <= now().points;
  const waiting = () => now()?.event ? steps().filter((_, i) => isReady(i)).length : 0;

  // --- What changed

  let seen = null, known = 0, due = false, moment = -1e6, card = null, cardAt = 0;
  function receive(s, isStart) {
    const time = performance.now(), { fair } = s;
    if (isStart) reset(fair);
    if (fair.event !== seen) { seen = fair.event; known = 0; due = false; if (seen) card = seen; }
    if (fair.event && reached() > known) { known = reached(); due = true; }
    if (fair.farewell) card = null;
    Jubilee.isBusy = Farewell.isOpen || Boolean(fair.farewell) || Boolean(card) && box.hidden;
    if (!box.hidden && time - cardAt > CARD) box.hidden = true;
    if (!isFree()) return;
    if (fair.farewell) Farewell.open();
    else if (card) announce(time);
    else if (due && box.hidden) { due = false; moment = time; Sound.play(`tune${fair.event}`); }
  }
  function reset(fair) {
    seen = fair.event; known = fair.event ? reached() : 0; due = false; card = null; moment = -1e6;
    box.hidden = $("farewell").hidden = true; Farewell.isOpen = false;
  }
  /** A show waits for windows, dialogues, battles and other prizes. */
  const isFree = () => !Books.all.some(b => b.isOpen) && !Panel.isMenuOpen && ["menu", "story", "chapter", "conquest", "prize", "seashow"].every(id => $(id).hidden) && !document.hidden;
  const party = id => h("div", { class: "party", "aria-hidden": "true" }, Array.from({ length: 24 }, (_, i) => h("i", { place: `${(i * 37 + 9) % 100} ${-(i * 13) % 30 - 4}`, ink: INKS[id][i % 3] })));

  function announce(time) {
    const e = rules().events[card], id = card; card = null; cardAt = time; box.hidden = false;
    patch(box, party(id), h("button", { key: `${id} ${time}`, class: `herald ${id}`, onclick: () => { box.hidden = true; open(); } }, pic(`sign:toy${id}`), h("span", {}, h("small", {}, "The event of the week"), h("b", {}, e.label), h("span", {}, e.text))));
    Sound.play(`tune${id}`);
  }

  const places = n => `${n}${n % 100 > 10 && n % 100 < 14 ? "th" : ["th", "st", "nd", "rd"][n % 10] ?? "th"}`;
  const Farewell = {
    isOpen: false,
    open() { Books.close(); Farewell.isOpen = Jubilee.isBusy = true; $("farewell").hidden = false; Farewell.draw(); Sound.play("fairend"); $("farewell").querySelector(".main").focus(); },
    close() {
      if (!Farewell.isOpen) return;
      Farewell.isOpen = Jubilee.isBusy = false; $("farewell").hidden = true; now().farewell = null; Main.order("fair", "close");
    },
    draw() {
      const [, id, place, towns, points, gems, hasChest, isRoyal] = now().farewell, e = rules().events[id], next = now().event && event();
      patch($("farewell"), party(id), h("div", { class: `end ${id}`, key: id }, h("p", { class: "soft" }, e.label), h("div", { class: `rosette ${place <= 3 ? "high" : ""}`, ink: INKS[id][1] }, pic("sign:rosette"), h("b", {}, place)),
        h("h1", {}, place === 1 ? "You won the week" : `${places(place)} of ${towns} towns`), h("p", { class: "points" }, pic("sign:jubilee"), h("b", {}, number(points))),
        gems > 0 && h("ul", { class: "prizes", "aria-label": "Prizes" }, h("li", { title: "Gems" }, pic("sign:gem"), h("b", {}, `+${gems}`)), hasChest && h("li", { title: isRoyal ? "Royal chest" : "Chest" }, pic(isRoyal ? "sign:royal" : "sign:chest"))),
        next && h("div", { class: "next" }, pic(`sign:toy${now().event}`), h("span", {}, h("small", {}, "Now"), h("b", {}, next.label))), h("button", { class: "main", onclick: Farewell.close }, "Continue")));
    }
  };
  Books.all.push(Farewell);

  // --- The tab in the window of the saga

  function open() { Jubilee.isTab = true; Story.isTab = false; Saga.open(); }
  /** The button on the map opens the page where a prize waits. */
  function prefer(hasSaga) { if (waiting()) { Jubilee.isTab = true; Story.isTab = false; } else if (hasSaga) Jubilee.isTab = Story.isTab = false; }

  function page() {
    const head = () => h("header", {}, h("h1", {}, now().event ? event().label : "Event"), Story.tabs(), h("button", { class: "plain close", onclick: Saga.close }, "Close"));
    if (!now().event) return h("div", { class: "book road fair early", key: "early" }, head(), h("p", {}, rules().early), h("ul", { class: "all" }, Object.entries(rules().events).map(([id, e]) => h("li", { key: id, title: e.text }, pic(`sign:toy${id}`), e.label))));
    const id = now().event, { points, days } = now(), next = steps()[reached()];
    return h("div", { class: `book road fair ${id}`, key: "fair" }, head(),
      h("div", { class: "week" }, h("p", {}, event().text), h("span", { class: "soft" }, days === 1 ? "Last day" : `${days} days left`), h("span", { class: "fame", title: "Points" }, pic("sign:jubilee"), next && Panel.meter(points / next.points, true), next ? `${number(points)}/${number(next.points)}` : number(points))),
      h("ol", { class: "rungs", "aria-label": "Prizes", fill: `${along() * 100}%` }, steps().map(step)), h("div", { class: "both" }, ways(id), table()));
  }
  /** How far the town is on the line of the steps: the same distance for each step. */
  function along() {
    const i = reached(), all = steps(), { points } = now(); if (i === all.length) return 1;
    const from = i ? all[i - 1].points : 0; return Math.max(0, (i - .5 + (points - from) / (all[i].points - from)) / all.length);
  }

  async function take(i) {
    if (!await Main.order("fair", "prize", i + 1)) return;
    const { treat } = steps()[i]; Sound.play(i === steps().length - 1 ? "triumph" : treat === "PIECE" ? "chest1" : treat === "GEMS" ? "coin" : "chest0");
  }
  function step(s, i) {
    const isLast = i === steps().length - 1, e = event(), name = isLast ? `${s.label}, ${e.frame} and ${e.ornament}` : s.label;
    const state = now().taken[i] ? "taken" : isReady(i) ? "ready" : "far", words = { taken: "taken", ready: "take it", far: `${s.points} points` }[state];
    return h("li", { key: i, class: isLast ? "large" : null },
      h("button", { class: state, disabled: state !== "ready", title: state === "taken" ? null : name, "aria-label": `${name}, ${words}`, onclick: () => take(i) }, prize(s), isLast && extras()),
      state === "taken" ? h("span", { class: "tick", "aria-hidden": "true" }, "✓") : h("small", {}, number(s.points)));
  }
  function prize(s) {
    const gems = s.gems > 0 && h("b", {}, s.gems), { harvest } = now(); if (s.treat !== "HARVEST") return [pic(TREATS[s.treat]), gems];
    return [h("span", { class: "pair" }, harvest.map((n, k) => n > 0 && pic(`stuff:${k}`))), h("b", {}, number(Math.max(...harvest))), gems];
  }
  /** The frame and the ornament that only the last step has. */
  const extras = () => [h("span", { key: "frame", class: "wears" }, Persona.badge(0, now().event)), pic(`sign:keepsake${now().event}`, { key: "ornament", class: "ornament" })];

  /** What gives points. The first ones are the same in each event. */
  function ways(id) {
    const { errands } = Realm.state.daily, paid = errands.filter(e => e.isPaid).length;
    return h("ul", { class: "ways", "aria-label": "What gives points" }, toy(id),
      h("li", { key: "tasks" }, h("button", { onclick: () => Merchant.open() }, pic("sign:board"), h("span", {}, "Tasks of today", h("small", {}, `${paid}/${errands.length}`)), h("b", {}, `+${rules().errand}`))),
      now().ways.map(([way, label, share, points]) => h("li", { key: way }, pic(WAYS[way]), h("span", {}, label, share > 1 && h("small", {}, number(share))), h("b", {}, `+${points}`))));
  }
  /** The toy of this event. A click shows one on the map. */
  function toy(id) {
    const isHere = Toys.all().length > 0, e = event();
    return h("li", { key: "toy", class: isHere ? "toy" : "toy done" }, h("button", { disabled: !isHere, title: isHere ? "Show it on the map" : "The next one comes soon", onclick: () => { Saga.close(); Toys.visit(); } },
      pic(`sign:toy${id}`), h("span", {}, e.toy, h("small", { class: "give" }, pic(`stuff:${e.stuff}`), `+${now().loot}`)), h("b", {}, `+${rules().toy.points}`)));
  }

  function table() {
    const cup = place => rules().cups.find(c => place <= c.last);
    return h("ol", { class: "contest", "aria-label": "Towns" }, now().places.map(([id, name, points], i) => {
      const pact = Council.townOf(id)?.pact, c = cup(i + 1);
      return h("li", { key: id, class: id === 0 ? "me" : null }, h("u", {}, i + 1), Persona.badge(id), h("span", {}, name, pact && pact !== "WAR" && pic(Conquest.signOf(pact), { class: "pact" })), h("b", {}, number(points)),
        h("span", { class: "cup" }, c && [pic("sign:gem"), h("i", {}, c.gems), c.hasChest && pic(c.isRoyal ? "sign:royal" : "sign:chest")]));
    }));
  }
  /** The own town is in the middle of the table when the page opens. */
  function center() { const me = document.querySelector("#saga .contest .me"); if (me) me.parentElement.scrollTop = me.offsetTop - me.parentElement.offsetTop - me.parentElement.clientHeight / 2 + 16; }

  // --- The moment of a step on the map

  /** How high a toy jumps now. */
  function hop(id, time) { const t = time - moment - id % 3 * 90; return t < 0 || t > MOMENT - 300 ? 0 : Math.abs(Math.sin(t / 190)) * 20 * (1 - t / MOMENT); }
  const home = () => { const site = Realm.towns.find(s => s.owner === 0 && s.built === 1); return site && { site, size: Realm.rules.structures.TOWN_CENTER.size }; };

  /** The town has small flags from the last step to the end of the event. */
  function things() {
    const place = now().event && reached() === steps().length && home(); if (!place) return [];
    const { site: { x, y }, size: s } = place, [a, b, c] = [[x - .2, y + s + .2], [x + s + .2, y + s + .2], [x + s + .2, y - .2]];
    return [{ isFlag: true, from: a, to: b }, { isFlag: true, from: b, to: c }].map((f, i) => [x + y + s * 1.5 + .3 + i * .01, 3, f]);
  }
  const TALL = 46;
  function flags(g, { from, to }) {
    const [ax, ay] = toPlane(...from), [bx, by] = toPlane(...to), time = performance.now(), colours = INKS[now().event], deep = 17, point = t => [ax + (bx - ax) * t, ay + (by - ay) * t - TALL + 4 * deep * t * (1 - t)];
    g.save(); g.lineCap = "round"; for (const [x, y] of [[ax, ay], [bx, by]]) { g.strokeStyle = "#5e3f20"; g.lineWidth = 4; g.beginPath(); g.moveTo(x, y); g.lineTo(x, y - TALL - 3); g.stroke(); g.fillStyle = colours[0]; g.beginPath(); g.arc(x, y - TALL - 5, 3.4, 0, 7); g.fill(); }
    g.strokeStyle = "#4a3620"; g.lineWidth = 1.2; g.beginPath(); for (let i = 0; i <= 20; i++) g.lineTo(...point(i / 20)); g.stroke();
    const n = 11; for (let i = 0; i < n; i++) { const [x1, y1] = point((i + .12) / n), [x2, y2] = point((i + .88) / n), sway = Math.sin(time / 330 + i * .9) * 2.6; g.fillStyle = colours[i % 3]; g.beginPath(); g.moveTo(x1, y1); g.lineTo(x2, y2); g.lineTo((x1 + x2) / 2 + sway, (y1 + y2) / 2 + 13); g.closePath(); g.fill(); }
    g.restore();
  }

  /** The people at the town center throw up their hats. */
  function draw(g, isNear, time) {
    const t = time - moment; if (t < 0 || t > MOMENT || !now().event) return;
    const place = home(); if (!place) return; const { site, size } = place, [cx, cy] = toPlane(site.x + size / 2, site.y + size / 2); if (!isNear(cx, cy, 260)) return;
    const near = [...Realm.units.values()].filter(u => u.owner === 0 && u.kind === "VILLAGER" && Math.hypot(u.x - site.x - size / 2, u.y - site.y - size / 2) < size + 5).slice(0, 9).map(u => toPlane(u.x, u.y));
    const row = Array.from({ length: Math.max(5, 11 - near.length) }, (_, i, all = 11 - near.length) => { const q = (i + .5) / Math.max(5, all); return [cx - size * 32 + size * 64 * q, cy + size * 16 * (1 - Math.abs(q * 2 - 1)) + 10]; });
    const colours = INKS[now().event]; [...near.map(p => [...p, true]), ...row].forEach(([x, y, isReal], i) => { if (!isReal) cheerer(g, x, y, i, t, colours); hat(g, x, y - 34, i, t, colours); });
  }
  function cheerer(g, x, y, i, t, colours) { const jump = Math.abs(Math.sin(t / 150 + i * 1.3)) * 7, fade = Math.min(1, t / 150, (MOMENT - t) / 400); g.save(); g.globalAlpha = fade; g.translate(x, y - jump); Figures.draw(g, { id: i, kind: "VILLAGER", colour: colourOf(0), heading: 1.6, step: null, act: null, load: null, tool: "" }); g.strokeStyle = "#e2b084"; g.lineWidth = 2.6; g.lineCap = "round"; for (const s of [-1, 1]) { g.beginPath(); g.moveTo(s * 4, -17); g.lineTo(s * 9, -29 - Math.sin(t / 90 + i) * 2); g.stroke(); } g.restore(); }
  function hat(g, x, y, i, t, colours) {
    const q = ((t - i * 70) % 1000) / 1000; if (t < i * 70 || t > MOMENT - 150) return;
    g.save(); g.translate(x + Math.sin(i * 2.3) * 16 * q, y - Math.sin(q * Math.PI) * (52 + i % 4 * 13)); g.rotate(q * 6.283 * (i % 2 ? 1 : -1)); g.fillStyle = "#5a3a20"; g.beginPath(); g.ellipse(0, 2, 8.4, 3, 0, 0, 7); g.fill(); g.fillStyle = colours[i % 3]; g.beginPath(); g.ellipse(0, -1, 5, 5.4, 0, Math.PI, 0); g.lineTo(5, 2); g.lineTo(-5, 2); g.closePath(); g.fill(); g.strokeStyle = "#3a2414"; g.lineWidth = 1.5; g.beginPath(); g.moveTo(-5, 1); g.lineTo(5, 1); g.stroke(); g.restore();
  }

  // --- Small pictures

  const { poly, oval, stroke } = Pictures.pen, pen = Pictures.pen, star = (x, y, r, colour) => poly(Array.from({ length: 10 }, (_, k) => { const q = k % 2 ? r * .44 : r, a = k * Math.PI / 5 - Math.PI / 2; return [x + Math.cos(a) * q, y + Math.sin(a) * q]; }), colour);
  Object.assign(Pictures.SIGNS, {
    jubilee() { poly([[9, 15], [15, 18], [11, 31], [8.6, 26.6], [3.6, 27.6]], "#c8382c"); poly([[23, 15], [17, 18], [21, 31], [23.4, 26.6], [28.4, 27.6]], "#a5281f"); star(16, 12.6, 12.4, "#8a5a14"); star(16, 12.4, 10.8, "#ffd34a"); star(14.9, 11, 5, "#fff3b8"); },
    rosette() { const { g } = pen; poly([[10, 18], [15, 20], [11.4, 31.6], [8.8, 28], [4.6, 29]], "#8f2219"); poly([[22, 18], [17, 20], [20.6, 31.6], [23.2, 28], [27.4, 29]], "#c8382c"); for (let i = 0; i < 16; i++) { const a = i * .3927; oval(16 + Math.cos(a) * 10.4, 13 + Math.sin(a) * 10.4, 2.7, 2.7, i % 2 ? "#ffd34a" : "#c8382c"); } oval(16, 13, 10.4, 10.4, "#c8382c"); oval(16, 13, 8.6, 8.6, "#ffe9a4"); g.beginPath(); g.arc(16, 13, 8.6, 0, 7); g.strokeStyle = "#b8862e"; g.lineWidth = .9; g.stroke(); },
  });
  /** The toys as signs: the same pictures as on the map. */
  const SHOTS = { TABLE: [.3, 15, 22, { step: 2 }], MILESTONE: [.33, 14, 29, { turns: 3 }], HAMMER: [.225, 16, 29.6, {}], HORNS: [.36, 17, 30, { step: 3 }], LANTERNS: [.27, 16, 29, {}], LANCE: [.31, 15.6, 29.4, {}] };
  for (const [id, [k, x, y, more]] of Object.entries(SHOTS)) Pictures.SIGNS[`toy${id}`] = () => { const { g } = pen, toy = { id: 1, event: id, isLucky: false, step: more.step ?? 0, turn: 0, at: 0, moves: [0], l: {} }; g.save(); g.translate(x, y); g.scale(k, k); ToyArt.play(g, toy, { at: -1e6, came: -1e6, step: more.step ?? 0, turns: more.turns ?? 0 }, 700); g.restore(); };

  Object.assign(Jubilee, { receive, page, waiting, open, prefer, center, hop, things, flags, draw, INKS });
}
