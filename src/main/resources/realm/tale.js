"use strict";
/* The dragon, the tournament and the plague: the card with the decision, and their pictures on the map. */
const Tale = (() => {
  const $ = id => document.getElementById(id), pic = (name, props) => Panel.picture(name, props);
  /** How high the dragon flies, in pixels of the map, and how long the ground burns and stays black. */
  const HIGH = 120, FLAMES = 7000, BLACK = 45000, POLL = 110;
  /** The cloth of the three knights. */
  const FOES = ["#e9e4d6", "#3f8f45", "#2b2b30"], KNIGHTS = ["The White Knight", "The Green Knight", "The Black Knight"];
  let last = null, chosen = null, answered = 0, flight = null, ride = null, scars = [], sick = new Set(), inBed = false, fallen = null;

  const now = () => performance.now();
  const between = (a, b, t) => a + (b - a) * t;

  /** The news of the last answer of the server: sounds, marks on the ground and the movement between two answers. */
  function receive(s, isStart) {
    const tale = s.tale, isNew = tale && tale.number !== last?.number;
    if (isStart) { last = null; flight = ride = null; scars = []; }
    if (isNew) { chosen = null; answered = 0; fallen = null; flight = ride = null; if (!isStart) Sound.play({ DRAGON: "roar", TOURNEY: "fanfare", PLAGUE: "plague" }[tale.omen]); }
    if (tale && last && tale.left > 0 && !last.left) answered = 0;
    sick = new Set(tale?.sick ?? []); inBed = tale?.choice === "REST";
    if (tale?.dragon) {
      const [x, y, hp, most, isFire, isLeaving] = tale.dragon, at = now(), place = flight ? dragonAt(at) : [x, y];
      if (!isFire && flight?.isFire) flight.isFire = false;
      if (isFire && !flight?.isFire) { scars.push({ x, y, at, seed: scars.length }); MapView.noise("fire", x, y); }
      if (!isStart && flight && Math.floor(at / 620) !== flight.beat) MapView.noise("wings", x, y);
      flight = { fromX: place[0], fromY: place[1], x, y, at, hp, most, isFire: Boolean(isFire), fireAt: isFire ? flight?.isFire ? flight.fireAt : at : 0, isLeaving, heading: headingOf(flight, x, y), beat: Math.floor(at / 620) };
    } else flight = null;
    if (tale?.lists?.ride >= 0) {
      const { ride: tick } = tale.lists, at = now(), from = ride && ride.tick <= tick ? rideAt(at) : tick;
      if (!ride || tick < ride.tick) { ride = null; if (!isStart) MapView.noise("hoofs", ...tale.lists.place); }
      if (tale.lists.isHit != null && ride?.isHit == null && !isStart) { MapView.noise("clash", ...tale.lists.place); Sound.play("cheer"); }
      ride = { from, tick, at, isHit: tale.lists.isHit };
    } else if (ride) { if (ride.isHit != null) fallen = { isHit: ride.isHit, at: now() }; ride = null; }
    last = tale;
  }

  const dragonAt = at => { const t = Math.min(1, (at - flight.at) / POLL); return [between(flight.fromX, flight.x, t), between(flight.fromY, flight.y, t)]; };
  const rideAt = at => between(ride.from, ride.tick, Math.min(1, (at - ride.at) / POLL));
  function headingOf(before, x, y) {
    if (!before || Math.hypot(x - before.x, y - before.y) < .05) return before?.heading ?? 0;
    const dx = x - before.x, dy = y - before.y; return Math.atan2((dx + dy) * .8, dx - dy);
  }
  /** New land in front of the old one moves everything. */
  function stretch(dx, dy) {
    for (const s of scars) { s.x += dx; s.y += dy; }
    if (flight) { flight.x += dx; flight.fromX += dx; flight.y += dy; flight.fromY += dy; }
  }

  // --- The card

  function answer(choice) {
    if (answered && now() - answered < 700) return;
    answered = now(); Main.order("decide", ...choice === "JOIN" ? [choice, chosen] : [choice]);
  }
  const PLACE = { DRAGON: () => last.dragon, TOURNEY: () => last.lists.place, PLAGUE: () => { const u = last.sick.map(id => Realm.units.get(id)).find(Boolean); return u && [u.x, u.y]; } };
  function show() { const place = PLACE[last.omen](); if (place) { MapView.look(place[0], place[1]); if (last.left) MapView.pan(0, -130); } }
  const cost = price => price.map((amount, i) => amount > 0 && h("span", { class: Realm.state.stock[i] < amount ? "poor" : null }, pic(`stuff:${i}`), amount));
  const face = tale => h("button", { class: "face", title: "Show on the map", onclick: show }, pic(`sign:${tale.omen.toLowerCase()}`));

  function draw() {
    const tale = last, box = $("tale"), isGone = !tale || Realm.state.lords[0][2]; box.hidden = isGone;
    document.body.classList.toggle("told", !isGone && tale.left > 0);
    if (isGone) return;
    box.className = `${tale.omen.toLowerCase()} ${tale.left ? "open" : ""}`;
    if (!tale.left) { patch(box, face(tale), news(tale)); return; }
    const lists = tale.lists; if (lists) { if (!lists.chances.some(c => c[0] === chosen)) chosen = [...lists.chances].sort((a, b) => b[1] - a[1])[0]?.[0]; }
    const title = lists?.wins ? `${KNIGHTS[lists.wins - 1]} falls` : tale.label;
    patch(box, face(tale), h("div", { key: `ask${lists?.wins ?? ""}`, class: "ask" }, h("h2", {}, title, h("span", { class: "left", title: "Time to decide" }, Panel.meter(tale.left / Realm.rules.answerTicks, true), clock(tale.left))),
      lists ? joust(lists) : h("p", {}, tale.text),
      h("div", { class: "choices" }, tale.choices.map(([id, label, text, price], i) => h("button", { key: id, class: i ? null : "main", disabled: price.some((amount, k) => Realm.state.stock[k] < amount), onclick: () => answer(id) },
        h("b", {}, label, h("span", { class: "cost" }, cost(price))), text && h("small", {}, text))))));
  }

  /** Who rides, against whom, and what there is to win. */
  function joust(lists) {
    return h("div", { class: "joust" },
      h("div", { class: "riders" }, lists.chances.map(([id, chance]) => h("button", { key: id, "aria-pressed": lists.hero || lists.chances.length < 2 ? null : String(id === chosen), disabled: Boolean(lists.hero), title: `${Realm.rules.heroes[id].label}: chance to win the next ride`, onclick: () => { chosen = id; draw(); } }, pic(`hero:${id}`), h("b", {}, `${chance}%`)))),
      h("ol", { class: "purses" }, lists.purses.map(([gold, gems], i) => h("li", { key: i, class: i < lists.wins ? "won" : i === lists.wins ? "next" : null, title: KNIGHTS[i] }, pic(`sign:knight${i}`), h("span", {}, pic("stuff:2"), gold), h("span", {}, pic("sign:gem"), gems, i === lists.purses.length - 1 && pic("sign:royal"))))));
  }

  /** One line while the tale goes on without the player. */
  function news(tale) {
    if (tale.omen === "DRAGON") return h("div", { key: "dragon", class: "news" }, h("b", {}, tale.choice === "PAY" ? "It takes your tribute" : tale.dragon?.[5] ? "The dragon flies away" : "The dragon burns your town"), tale.choice === "DEFEND" && tale.dragon && Panel.meter(tale.dragon[2] / tale.dragon[3]));
    if (tale.omen === "TOURNEY") return h("div", { key: "ride", class: "news" }, h("b", {}, `${Realm.rules.heroes[tale.lists.hero].label} against ${KNIGHTS[tale.lists.wins].toLowerCase()}`));
    return h("div", { key: "plague", class: "news" }, h("b", {}, `${tale.sick.length} sick`), h("span", {}, clock(tale.rest)));
  }

  // --- The pictures on the map

  let g, plane;
  const poly = (points, colour) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); g.fillStyle = colour; g.fill(); };
  const oval = (x, y, rx, ry, colour) => { g.beginPath(); g.ellipse(x, y, Math.max(0, rx), Math.max(0, ry), 0, 0, 7); g.fillStyle = colour; g.fill(); };
  const line = (points, colour, width) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.strokeStyle = colour; g.lineWidth = width; g.lineCap = "round"; g.stroke(); };

  /** What lies on the ground: burnt earth and the lists. */
  function ground(context, toPlane, at) {
    g = context; plane = toPlane;
    scars = scars.filter(s => at - s.at < BLACK);
    for (const s of scars) {
      const [x, y] = plane(s.x, s.y), part = Math.min(1, Math.max(0, (at - s.at) / 500)) * Math.min(1, (BLACK - at + s.at) / 8000);
      for (let i = 0; i < 9; i++) { const a = i * 2.4 + s.seed, r = 14 + i * 6.4; oval(x + Math.cos(a) * r, y + Math.sin(a) * r * .5, 26 - i, 13 - i * .5, `rgb(22 14 10 / ${.26 * part})`); }
    }
    if (last?.lists) lists(last.lists, at);
  }

  function lists(l, at) {
    const [px, py] = l.place, on = (dx, dy, up = 0) => { const [x, y] = plane(px + dx, py + dy); return [x, y - up]; };
    poly([on(-5.2, -2.2), on(5.2, -2.2), on(5.2, 2.2), on(-5.2, 2.2)], "#b99a64"); poly([on(-5, -2), on(5, -2), on(5, 2), on(-5, 2)], "#d3b67e");
    for (let i = 0; i < 40; i++) { const [x, y] = on((i * 3.7) % 9.4 - 4.7, (i * 1.9) % 3.6 - 1.8); oval(x, y, 4, 1.4, i % 2 ? "rgb(110 80 40 / .2)" : "rgb(255 240 200 / .28)"); }
    people(on, at);
    const t = ride ? rideAt(at) / Realm.rules.rideTicks : null, own = l.hero ?? chosen;
    // The knight rides behind the fence, and the hero in front of it.
    const foe = Math.min(l.wins, FOES.length - 1), isLying = fallen && at - fallen.at < 2600;
    knight(on, t, true, FOES[foe], at); fence(on); if (own) knight(on, t, false, colourOf(0), at);
    if (isLying && !ride) lie(on, fallen.isHit, FOES[Math.max(0, l.wins - 1)], 1);
  }

  /** Banners, two tents and the people who watch. */
  function people(on, at) {
    const tent = (dx, dy, colour) => { const [x, y] = on(dx, dy); oval(x, y, 26, 11, "rgb(20 14 6 / .25)"); poly([[x - 22, y - 2], [x - 19, y - 24], [x + 19, y - 24], [x + 22, y - 2], [x, y + 8]], "#eee2c6"); for (const k of [-1, 1]) poly([[x + k * 8 - 4, y + 3], [x + k * 8 - 3, y - 23], [x + k * 8 + 3, y - 23], [x + k * 8 + 4, y + 3]], colour); poly([[x - 23, y - 22], [x, y - 48], [x + 23, y - 22], [x, y - 15]], colour); poly([[x, y - 48], [x + 23, y - 22], [x, y - 15]], "rgb(0 0 0 / .18)"); line([[x, y - 47], [x, y - 60]], "#5a3a20", 1.6); poly([[x, y - 60], [x + 13 + Math.sin(at / 240) * 2, y - 56.4], [x, y - 52]], "#e8c65a"); };
    tent(-4.4, -3.4, colourOf(0)); tent(4.4, -3.4, "#a8382c");
    for (let i = 0; i < 13; i++) {
      const isWild = ride?.isHit != null || fallen && at - fallen.at < 2200, [x, y0] = on(-3 + i * .5, -2.7 - (i % 2) * .45), y = y0 - Math.max(0, Math.sin(at / (isWild ? 110 : 460) + i * 2)) * (isWild ? 6 : 1.2);
      oval(x, y0, 6, 2.6, "rgb(20 14 6 / .25)"); poly([[x - 5, y], [x - 4, y - 12], [x + 4, y - 12], [x + 5, y]], ["#8a7a5a", "#6d7f4a", "#9a5f3a", "#54687a"][i % 4]); oval(x, y - 15, 3.4, 3.8, ["#e0b48a", "#c08f60", "#8f6440"][i % 3]);
      if (isWild) for (const k of [-1, 1]) line([[x + k * 4, y - 11], [x + k * 6, y - 21]], "#d9a877", 1.8);
    }
    for (const dx of [-5, -2.5, 0, 2.5, 5]) { const [x, y] = on(dx, 2.3); line([[x, y], [x, y - 34]], "#5a3a20", 2); poly([[x, y - 34], [x + 15, y - 31 + Math.sin(at / 260 + dx) * 1.6], [x + 11, y - 26], [x + 15, y - 21 + Math.sin(at / 260 + dx) * 1.6], [x, y - 19]], dx % 5 ? "#e8c65a" : colourOf(0)); }
  }
  function fence(on) {
    for (let i = 0; i < 16; i++) { const a = -4 + i * .5; poly([on(a, 0, 3), on(a + .5, 0, 3), on(a + .5, 0, 13), on(a, 0, 13)], i % 2 ? "#f0e6cc" : "#a8382c"); }
    line([on(-4, 0, 13), on(4, 0, 13)], "#6b4524", 2);
  }

  /** {@code t} is the part of the ride. The two meet in the middle at one half. */
  function knight(on, t, isFoe, colour, at) {
    const k = isFoe ? -1 : 1, lost = ride?.isHit != null && (isFoe ? ride.isHit : !ride.isHit), way = t == null ? -4.3 : -4.3 + Math.min(1, t * 1.04) * 8.6, [x, y] = on(way * k, isFoe ? -.75 : .75), isDown = lost && t > .5;
    g.save(); g.translate(x, y); g.scale(1.25, 1.25);
    // Along the lists the ground goes down to the right, so who rides back looks to the left.
    Figures.draw(g, { id: isFoe ? 7 : 3, kind: isDown ? "SCOUT" : isFoe ? "ROYAL_KNIGHT" : "LANCER", colour, heading: isFoe ? Math.PI : 0, isAlone: isDown, step: t == null ? null : (at / 330) % 1, act: t != null && t < .56 ? .5 : null, load: null });
    g.restore();
    if (t != null) for (let i = 0; i < 5; i++) { const q = (at / 420 + i / 5) % 1; oval(x - k * (10 + q * 34), y - q * 8 - k * q * 10, 3 + q * 6, 2 + q * 4, `rgb(190 160 110 / ${.45 * (1 - q)})`); }
    if (isDown) lie(on, isFoe, colour, Math.min(1, (t - .5) * 6));
    if (t != null && t > .49 && t < .6 && !isFoe) { const [cx, cy] = on(0, 0, 32), q = (t - .49) / .11; for (let i = 0; i < 9; i++) line([[cx + Math.cos(i * .7) * (4 + q * 18), cy + Math.sin(i * .7) * (3 + q * 13)], [cx + Math.cos(i * .7) * (9 + q * 30), cy + Math.sin(i * .7) * (6 + q * 20)]], `rgb(255 226 140 / ${1 - q})`, 2.6); }
  }
  function lie(on, isFoe, colour, part) {
    const [x, y] = on(isFoe ? -.6 : .6, isFoe ? -1.2 : 1.2); g.save(); g.translate(x, y - Math.sin(part * 3.1416) * 22); g.rotate((isFoe ? 1 : -1) * 1.45 * part); g.scale(1.25, 1.25);
    Figures.draw(g, { id: 5, kind: "SWORDSMAN", colour, heading: isFoe ? Math.PI : 0, step: null, act: null, load: null }); g.restore();
  }

  /** What is above the ground and the fog: flames, smoke and the dragon itself. */
  function air(context, toPlane, at) {
    g = context; plane = toPlane;
    for (const s of scars) {
      const age = at - s.at; if (age < 350) continue;
      const [x, y] = plane(s.x, s.y), heat = Math.max(0, 1 - age / FLAMES), smoke = Math.max(0, 1 - age / (FLAMES * 1.8));
      for (let i = 0; i < 12; i++) { const a = i * 2.4 + s.seed, r = 8 + i * 5, fx = x + Math.cos(a) * r, fy = y + Math.sin(a) * r * .5, tall = (13 + Math.sin(at / 90 + i * 1.7) * 5) * heat; if (heat > .04) { poly([[fx - 5 * heat, fy], [fx + Math.sin(at / 130 + i) * 3, fy - tall * 1.6], [fx + 5 * heat, fy]], "rgb(240 110 30 / .85)"); poly([[fx - 2.6 * heat, fy], [fx + Math.sin(at / 110 + i) * 2, fy - tall * .9], [fx + 2.6 * heat, fy]], "rgb(255 216 110 / .95)"); } }
      for (let i = 0; i < 6; i++) { const q = (at / 2600 + i / 6) % 1; oval(x + Math.sin(i * 3 + q * 3) * 16 + q * 18, y - 10 - q * 84, 6 + q * 16, 5 + q * 13, `rgb(60 52 48 / ${.34 * smoke * (1 - q)})`); }
    }
    if (flight) dragon(at);
  }

  function dragon(at) {
    const [mx, my] = dragonAt(at), [x, y] = plane(mx, my), isLeft = Math.cos(flight.heading) < 0, k = isLeft ? -1 : 1, bob = Math.sin(at / 260) * 5, up = HIGH + bob, breath = flight.isFire ? (at - flight.fireAt) / 1600 : null;
    oval(x, y, 74 - bob, 24 - bob * .3, "rgb(8 8 4 / .34)");
    if (breath != null) {
      const mouth = [x + k * 88, y - up - 60];
      for (let i = 0; i < 26; i++) { const q = i / 25; if (q > breath * 5 || q < breath * 5 - 4.4) continue; const wide = 5 + q * 30, sway = Math.sin(at / 50 + i * 1.7) * q * 12; oval(mouth[0] + (x - mouth[0]) * q + sway, mouth[1] + (y - 6 - mouth[1]) * q, wide, wide * .8, `rgb(255 ${Math.round(226 - q * 130)} ${Math.round(120 - q * 90)} / .5)`); }
    }
    g.save(); g.translate(x, y - up); g.scale(1.55, 1.55);
    Figures.draw(g, { id: 0, kind: "DRAGON", colour: colourOf(-1), heading: isLeft ? Math.PI : 0, step: .12, act: breath == null ? null : .5, load: null, isFlying: true }); g.restore();
    if (last?.choice === "DEFEND" && !flight.isLeaving) { const wide = 110, part = Math.max(0, flight.hp / flight.most); g.fillStyle = "rgb(12 8 4 / .8)"; g.fillRect(x - wide / 2 - 1, y - up - 128, wide + 2, 7); g.fillStyle = part > .6 ? "#6fbf44" : part > .3 ? "#e0b03a" : "#d0452f"; g.fillRect(x - wide / 2, y - up - 127, wide * part, 5); }
    if (last?.choice === "DEFEND" && flight.isLeaving) for (let i = 0; i < 7; i++) { const q = (at / 1200 + i / 7) % 1; oval(x - k * (20 + q * 70), y - up - 20 + q * 10, 5 + q * 12, 4 + q * 9, `rgb(50 44 42 / ${.4 * (1 - q)})`); }
  }

  /** Green bubbles over who is sick, and sleep over who is in bed. */
  function mark(context, unit, x, y, at) {
    if (!sick.has(unit.id)) return;
    g = context; const t = at / 900 + unit.id * .37;
    if (inBed && !unit.isWalking) { g.font = "700 11px Georgia, serif"; g.textAlign = "center"; for (let i = 0; i < 2; i++) { const q = (t * .6 + i / 2) % 1; g.fillStyle = `rgb(226 236 255 / ${1 - q})`; g.fillText("z", x + 6 + q * 9, y - 30 - q * 15); } }
    for (let i = 0; i < 4; i++) { const q = (t + i / 4) % 1; oval(x + Math.sin(i * 2.2 + q * 4) * 8, y - 27 - q * 20, 2.4 + q * 2.8, 2.4 + q * 2.8, `rgb(164 232 60 / ${.95 * (1 - q * q)})`); }
  }

  /** The place for a sign on the small map, or null. */
  function spot() { return flight ? ["dragon", flight.x, flight.y] : last?.lists ? ["tourney", ...last.lists.place] : null; }
  /** Arrows for the dragon go up to it. */
  function lift(x, y) { return flight && Math.hypot(x - flight.x, y - flight.y) < 1.2 ? HIGH : 0; }

  /** All that the 3D view shows of a tale. */
  function scene() { const at = now(); return { tale: last, chosen, scars, sick, flight, dragon: flight && dragonAt(at), ride, part: ride ? rideAt(at) / Realm.rules.rideTicks : null, fallen }; }

  return { scene, receive, draw, stretch, ground, air, mark, spot, lift, isInBed: id => inBed && sick.has(id) };
})();
