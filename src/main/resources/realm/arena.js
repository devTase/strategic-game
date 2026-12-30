"use strict";
/* The arena: the ranking of the towns, the choice of the fighters, and the duel itself. */
const Arena = (() => {
  const box = document.getElementById("arena"), pic = (name, props) => Panel.picture(name, props);
  const W = 900, H = 340, FLOOR = 170;
  let isOpen = false, asked = false, last = 0, g, before = 0, own = null;
  /** Where each one stands in the picture, the hits that the page knows, and who is on the ground. */
  let places = new Map(), blows = new Map(), fallen = new Map(), known = new Map(), number = null, walls = null, isShown = false, heard = null;

  function open() { Hall.close(); Missions.close(); Merchant.close(); Council.close(); Dungeon.close(); isOpen = true; asked = false; box.hidden = false; draw(); box.querySelector(".close")?.focus(); requestAnimationFrame(frame); }
  function close() { isOpen = false; box.hidden = true; }
  async function act(...parts) { asked = false; if (await Main.order(...parts)) Sound.play(parts[0] === "duel" ? "horn" : "order"); }

  const nameOf = id => Realm.rules.names[id], isOver = d => d.winner >= 0;

  /** What the page does with a new answer of the server. */
  function receive(s, isStart) {
    const d = s.duel;
    if (isStart) { last = d?.number ?? 0; number = null; }
    if (!d) { number = null; return; }
    if (d.number !== number) { number = d.number; places = new Map(); blows = new Map(); fallen = new Map(); known = new Map(); isShown = isOver(d); heard = null; }
    if (d.number > last) { last = d.number; if (!isOpen) open(); }
    const now = performance.now(), alive = new Set(d.sides.flatMap(x => x.people.map(p => p[0])));
    for (const [id, x] of known) if (!alive.has(id) && !fallen.has(id)) fallen.set(id, { ...x, at: now });
    d.sides.forEach((side, i) => side.people.forEach(p => known.set(p[0], { kind: p[1], hero: p[4], side: i })));
    for (const [tick, from, to, amount, isGreat, isBlocked] of d.hits) {
      const id = `${tick} ${from} ${to}`;
      if (blows.has(id) || tick > s.tick) continue;
      blows.set(id, { from, to, amount, isGreat, isBlocked, at: now });
      if (isOpen && amount >= 0) Sound.hit(isGreat ? isBlocked ? "block" : "great" : (d.sides.flatMap(x => x.people).find(p => p[0] === from)?.[5] ?? 0) > 0 ? "arrow" : "clash", isGreat ? 1 : .6, d.sides[0].people.some(p => p[0] === to) ? -.4 : .4);
    }
    for (const [id, blow] of blows) if (now - blow.at > 1400) blows.delete(id);
    if (isOver(d) && !isShown) { isShown = true; if (isOpen) Sound.play(d.winner === d.sides[0].lord ? "roars" : "defeat"); }
    // The player hears when the enemy lifts its weapon, when the own bar is full and when the fight begins.
    const [one, two] = d.sides, sign = { lift: two.lift > 0, full: one.fury >= Realm.rules.ring.full, cheer: d.start === 0 && !isOver(d) };
    if (isOpen && !isOver(d)) for (const name of Object.keys(sign)) if (sign[name] && heard && !heard[name]) Sound.play(name);
    heard = sign;
  }

  function button() {
    const s = Realm.state, { towns } = s.arena;
    if (!s.duel && !towns.some(t => t.hero)) return false;
    return h("button", { key: "arena", class: `hero ${s.duel ? "calls" : ""}`, title: "Arena (J)", "aria-label": s.duel ? "Arena, your people are inside" : "Arena", onclick: open }, pic("sign:arena"));
  }

  function draw() {
    if (!isOpen || !Realm.state) return;
    patch(box, Realm.state.duel ? duel(Realm.state.duel) : lobby());
  }

  // --- Before a duel

  /** The heroes and squads that can fight: what the order needs, the picture, the name and the strength. */
  function fighters() {
    if (![...Realm.sites.values()].some(x => x.owner === 0 && x.structure === "HERO_HALL" && x.built === 1)) return [];
    const s = Realm.state, list = s.arena.heroes.filter(x => !x[3]).map(([id, level, power]) => ({ key: id, parts: [0, id], picture: `hero:${id}`, label: Realm.rules.heroes[id].label, note: `Level ${level}`, power, rarity: Realm.rules.heroes[id].rarity })).sort((x, y) => y.power - x.power);
    s.arena.squads.forEach(([count, power], i) => { const squad = s.squads[i]; if (count) list.push({ key: `squad${i + 1}`, squad: i, parts: [i + 1], picture: squad?.leader ? `hero:${squad.leader}` : "sign:squad", label: `Squad ${i + 1}`, note: `${count} fighters`, power, rarity: "COMMON" }); });
    return list;
  }

  function lobby() {
    const s = Realm.state, a = s.arena, ranks = Realm.rules.ranks, me = a.towns.find(t => t.id === 0), rank = ranks[me.rank], next = ranks[a.best + 1], list = fighters();
    if (!list.some(x => x.key === own)) own = list[0]?.key ?? null;
    const mine = list.find(x => x.key === own), order = [...a.towns].sort((x, y) => x.isFallen - y.isFallen || y.points - x.points || x.id - y.id);
    return h("div", { key: "lobby", class: "book ring" },
      h("header", {}, h("h1", {}, "Arena"), h("button", { class: "plain close", onclick: close }, "Close")),
      h("div", { class: "standing" }, pic(`sign:rank${me.rank}`), h("div", {}, h("h2", {}, rank.label), h("p", {}, `${me.points} points, ${a.victories} ${a.victories === 1 ? "win" : "wins"}`)),
        next && h("div", { class: "next" }, h("p", {}, `${next.label} at ${next.points}`, h("span", {}, pic("sign:gem"), next.gems, pic(`sign:${next.chest}`))), h("div", { class: "track" }, h("i", { fill: `${Math.min(100, me.points / next.points * 100)}%` }))),
        h("div", { class: "row3", title: "Three wins in a row bring a chest" }, h("span", { class: "dots", "aria-label": `${a.streak} wins in a row` }, [0, 1, 2].map(i => h("i", { class: i < a.streak % 3 ? "on" : null }))), pic("sign:chest"))),
      h("div", { class: "own", role: "group", "aria-label": "Who fights for you" }, list.length ? list.map(x => h("button", { key: x.key, "aria-pressed": String(x.key === own), onclick: () => { own = x.key; draw(); } }, pic(x.picture), h("span", {}, h("b", {}, x.label), h("small", {}, x.note)), h("span", { class: "power" }, pic("sign:attack"), x.power)))
        : h("p", {}, "To fight here you need a hall of heroes and a hero.")),
      h("ol", { class: "table" }, order.map(t => row(t, mine))));
  }

  function row(t, mine) {
    const power = mine?.squad != null ? t.teams?.[mine.squad] : t.power;
    return h("li", { key: t.id, class: t.id === 0 ? "me" : t.isFallen ? "gone" : null }, pic(`sign:rank${t.rank}`, { title: Realm.rules.ranks[t.rank].label }), h("i", { ink: colourOf(t.id) }), h("b", {}, nameOf(t.id)), h("span", { class: "points" }, t.points),
      t.hero ? h("span", { class: "champion" }, pic(`hero:${t.hero}:${t.id}`), h("span", {}, Realm.rules.heroes[t.hero].label, h("small", {}, `Level ${t.level}`))) : h("span", { class: "champion soft" }, t.id === 0 ? null : t.isFallen ? "Fallen" : "No hero yet"),
      t.hero ? h("span", { class: "power" }, pic("sign:attack"), h("b", { class: !mine ? null : power > mine.power * 1.25 ? "bad" : power < mine.power * .8 ? "good" : null }, power)) : h("span"),
      t.hero ? h("button", { class: "main", disabled: !mine || t.wait > 0, onclick: () => act("duel", t.id, ...mine.parts) }, t.wait > 0 ? clock(t.wait) : "Duel") : h("span"));
  }

  // --- The duel

  function duel(d) {
    const [one, two] = d.sides, isWon = d.winner === one.lord, isReady = one.fury >= Realm.rules.ring.full && !one.lift && !isOver(d) && d.start === 0, canGuard = one.tired === 0 && !isOver(d) && d.start === 0;
    return h("div", { key: "duel", class: "book delve ring" },
      h("header", {}, h("h1", {}, "Arena"), h("span", { class: "time" }, isOver(d) ? null : clock(d.left)), h("button", { class: "plain close", onclick: close }, "Close")),
      h("div", { class: "sides" }, [one, two].map((side, i) => h("div", { key: i, class: i ? "right" : null }, h("h2", {}, h("i", { ink: colourOf(side.lord) }), nameOf(side.lord)),
        h("div", { class: "track health", "aria-label": "Health" }, h("i", { fill: `${side.health * 100}%` })), h("div", { class: `track fury ${side.fury >= Realm.rules.ring.full ? "full" : ""}`, "aria-label": "Fury" }, h("i", { fill: `${side.fury / Realm.rules.ring.full * 100}%` }))))),
      h("div", { class: "stage" }, h("canvas", { id: "sand", "aria-label": "The duel" }), isOver(d) && result(d, isWon)),
      h("div", { class: "line", key: "line" }, !isOver(d) && [
        h("button", { class: `main ${isReady ? "calls" : ""}`, disabled: !isReady, onclick: () => act("blow") }, pic("sign:great"), "Great blow", h("kbd", {}, "1")),
        h("button", { class: two.lift ? "danger" : null, disabled: !canGuard, title: "Stops almost all of a great blow, and gives fury", onclick: () => act("shield") }, pic("sign:armour"), one.tired > 0 ? `Shield ${Math.ceil(one.tired / 10)}` : "Shield", h("kbd", {}, "2")),
        asked ? h("span", { class: "sure" }, "You lose this duel.", h("button", { class: "bad", onclick: () => act("yield") }, "Give up"), h("button", { onclick: () => { asked = false; draw(); } }, "Stay")) : h("button", { onclick: () => { asked = true; draw(); } }, "Give up")]));
  }

  function result(d, isWon) {
    const prizes = [[d.gold, "stuff:2"], [d.gems, "sign:gem"], [d.chests, "sign:chest"], [d.royals, "sign:royal"]].filter(([amount]) => amount > 0), me = Realm.state.arena.towns.find(t => t.id === 0);
    return h("div", { class: `won over ${isWon ? "" : "lost"}`, key: "won" }, pic(`sign:rank${me.rank}`), h("b", {}, isWon ? "Victory" : "Defeat"), d.isNewRank && h("strong", {}, `New rank: ${Realm.rules.ranks[me.rank].label}`),
      h("p", {}, d.points !== 0 && `${d.points > 0 ? "+" : ""}${d.points} points`, prizes.map(([amount, name]) => h("span", {}, pic(name), amount))), h("button", { class: "main", onclick: () => act("yield") }, "Leave the arena"));
  }

  function key(e) {
    const name = e.key.toLowerCase(), d = Realm.state.duel;
    if (name === "escape" || name === "j") close();
    else if (e.repeat || !d || isOver(d)) return;
    else if (e.code === "Digit1") act("blow");
    else if (e.code === "Digit2") act("shield");
  }

  // --- The picture

  const poly = (points, colour) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); g.fillStyle = colour; g.fill(); };
  const oval = (x, y, rx, ry, colour) => { g.beginPath(); g.ellipse(x, y, rx, ry, 0, 0, 7); g.fillStyle = colour; g.fill(); };
  const stroke = (points, colour, width) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.strokeStyle = colour; g.lineWidth = width; g.lineCap = "round"; g.lineJoin = "round"; g.stroke(); };
  const luck = seed => { let s = seed * 7919 + 13; return () => (s = (s * 16807) % 2147483647) / 2147483647; };

  /** The people on the seats. Each one has its colours and its own time to jump. */
  const crowd = (() => { const random = luck(5), list = []; for (let row = 0; row < 4; row++) for (let x = 10 + row % 2 * 9; x < W; x += 18) if (random() > .12) list.push({ x: x + random() * 5, y: 34 + row * 24, skin: ["#e0b48a", "#c08f60", "#8f6440"][random() * 3 | 0], cloth: random(), beat: random() * 6 }); return list; })();

  /** The sand and the walls do not move, so the page paints them one time for each duel. */
  function paintWalls(d, scale) {
    const name = `${d.number} ${scale}`;
    if (walls?.name === name) return walls.canvas;
    const canvas = document.createElement("canvas"), random = luck(d.number);
    canvas.width = W * scale; canvas.height = H * scale;
    const kept = g; g = canvas.getContext("2d"); g.scale(scale, scale);
    g.fillStyle = "#4d4438"; g.fillRect(0, 0, W, FLOOR);
    for (let row = 0; row < 5; row++) { g.fillStyle = row % 2 ? "#6a5e4c" : "#75684f"; g.fillRect(0, 20 + row * 24, W, 24); g.fillStyle = "rgb(0 0 0 / .32)"; g.fillRect(0, 41 + row * 24, W, 3); }
    const sky = g.createLinearGradient(0, 0, 0, 24); sky.addColorStop(0, "#7fa6bd"); sky.addColorStop(1, "#c9d3c4"); g.fillStyle = sky; g.fillRect(0, 0, W, 20);
    for (let x = 0; x < W; x += 30) { g.fillStyle = "#8f8064"; g.fillRect(x, 12, 18, 12); }
    g.fillStyle = "#8f8064"; g.fillRect(0, 122, W, FLOOR - 118); for (let row = 0; row < 2; row++) for (let x = row ? -30 : 0; x < W; x += 60) { g.fillStyle = `rgb(${152 + random() * 22} ${136 + random() * 18} ${106 + random() * 16})`; g.fillRect(x + 1, 128 + row * 21, 58, 19); }
    g.fillStyle = "#b8a67e"; g.fillRect(0, 118, W, 8);
    const sand = g.createLinearGradient(0, FLOOR, 0, H); sand.addColorStop(0, "#b08d58"); sand.addColorStop(1, "#dcbc82"); g.fillStyle = sand; g.fillRect(0, FLOOR, W, H - FLOOR);
    for (let i = 0; i < 260; i++) { const t = random(); oval(random() * W, FLOOR + t * (H - FLOOR), (3 + random() * 14) * (.5 + t), (1 + random() * 2.4) * (.5 + t), random() > .5 ? "rgb(120 90 50 / .2)" : "rgb(255 236 190 / .22)"); }
    g.strokeStyle = "rgb(255 244 214 / .5)"; g.lineWidth = 3; g.beginPath(); g.ellipse(W / 2, FLOOR + 96, 330, 58, 0, 0, 7); g.stroke();
    g.fillStyle = "rgb(0 0 0 / .3)"; g.fillRect(0, FLOOR - 1, W, 5);
    d.sides.forEach((side, i) => { for (const x of i ? [560, 700, 840] : [60, 200, 340]) { const c = colourOf(side.lord); poly([[x - 17, 124], [x + 17, 124], [x + 17, 160], [x, 169], [x - 17, 160]], c); poly([[x, 124], [x + 17, 124], [x + 17, 160], [x, 169]], "rgb(0 0 0 / .18)"); stroke([[x - 20, 124], [x + 20, 124]], "#e0b24a", 4); } });
    poly([[W / 2 - 34, FLOOR + 2], [W / 2 - 34, 138], [W / 2 - 18, 124], [W / 2 + 18, 124], [W / 2 + 34, 138], [W / 2 + 34, FLOOR + 2]], "#241a12"); for (let x = -26; x < 30; x += 10) stroke([[W / 2 + x, 134], [W / 2 + x, FLOOR]], "#7d7568", 2.4); for (const y of [142, 156]) stroke([[W / 2 - 32, y], [W / 2 + 32, y]], "#7d7568", 2.4);
    g = kept; walls = { name, canvas };
    return canvas;
  }

  function cheer(d, now) {
    const isWild = isOver(d) || [...blows.values()].some(b => b.isGreat && now - b.at < 900);
    for (const one of crowd) {
      const jump = Math.max(0, Math.sin(now / (isWild ? 110 : 420) + one.beat)) * (isWild ? 6 : 1.4), y = one.y - jump, side = d.sides[one.x < W / 2 ? 0 : 1];
      oval(one.x, y + 11, 6, 8, one.cloth > .55 ? colourOf(side.lord) : one.cloth > .3 ? "#8a7a5a" : "#6d5a48"); oval(one.x, y, 4, 4.6, one.skin);
      if (isWild && one.beat > 3) for (const k of [-1, 1]) stroke([[one.x + k * 5, y + 8], [one.x + k * 7, y - 5]], one.skin, 2);
    }
  }

  function stand(d, seconds) {
    const put = (id, x, y) => { const old = places.get(id); if (!old) places.set(id, { x: x < W / 2 ? x - 260 : x + 260, y }); else { const t = Math.min(1, seconds * 5); old.x += (x - old.x) * t; old.y += (y - old.y) * t; } };
    d.sides.forEach((side, i) => {
      const k = i ? 1 : -1, gap = d.start > 0 ? 150 : 56;
      if (!d.isTeam) { side.people.forEach(p => put(p[0], W / 2 + k * gap, FLOOR + 118)); return; }
      const back = side.people.filter(p => p[5] > 0 || p[1] === "MONK"), front = side.people.filter(p => !back.includes(p));
      const line = (list, x0) => list.forEach((p, n) => { const size = Math.min(4, list.length - Math.floor(n / 4) * 4), at = n % 4; put(p[0], x0 + k * (Math.floor(n / 4) * 62 + at * 9), FLOOR + 46 + (size === 1 ? 56 : at * (112 / (size - 1)))); });
      line(front, W / 2 + k * gap); line(back, W / 2 + k * (gap + 74 * Math.max(1, Math.ceil(front.length / 4)) + 24));
    });
  }

  const sizeOf = (d, kind, y) => (d.isTeam ? Figures.BODIES[kind]?.tall > 40 ? 1.8 : 2.2 : 4.1) * (d.isTeam ? .86 + (y - FLOOR) / 160 * .2 : 1);

  function figure(d, p, i, now) {
    const [id, kind, hp, most, hero, reach] = p, side = d.sides[i], at = places.get(id), k = sizeOf(d, kind, at.y), k1 = i ? -1 : 1, isLeader = side.people[0][0] === id;
    let blow = null, hurt = null;
    for (const b of blows.values()) { if (b.from === id && now - b.at < 420 && (!blow || b.isGreat)) blow = b; if (b.to === id && b.amount > 0 && now - b.at < 240) hurt = b; }
    const isLifting = side.lift > 0 && isLeader, t = blow ? (now - blow.at) / 420 : null;
    const lunge = t == null || reach > 0 ? 0 : Math.sin(t * 3.14) * (blow.isGreat ? 48 : 18) * k1, px = at.x + lunge - (isLifting ? k1 * 14 : 0) + (hurt ? Math.sin(now / 16) * (hurt.isGreat ? 6 : 3) : 0), py = at.y;
    const tall = (hero ? 36 : Figures.BODIES[kind]?.tall ?? (Figures.RIDERS.has(kind) ? 42 : 29)) * k;
    if (isLifting) { const r = tall * (.8 + Math.sin(now / 50) * .08), glow = g.createRadialGradient(px, py - tall * .5, 4, px, py - tall * .5, r); glow.addColorStop(0, "rgb(255 190 60 / .75)"); glow.addColorStop(1, "rgb(255 120 30 / 0)"); g.fillStyle = glow; g.fillRect(px - r, py - tall * .5 - r, r * 2, r * 2); }
    oval(px, py, 11 * k, 3.4 * k, "rgb(40 24 8 / .3)");
    g.save(); g.translate(px, py); g.scale(k, k); if (hurt) g.filter = "brightness(1.4)";
    Figures.draw(g, { id: Math.abs(id), kind, hero: hero || undefined, glow: hero && Realm.rules.heroes[hero].rarity, colour: colourOf(side.lord), heading: i ? Math.PI - .3 : .3, step: d.start > 0 ? now / 560 % 1 : null, act: isLifting ? .5 : t, load: null });
    g.restore();
    if (side.guard > 0) { g.save(); g.translate(px + k1 * 12 * k, py - tall * .45); const s = tall / 38; g.scale(s, s); g.globalAlpha = .9; poly([[-10, -15], [10, -15], [9, 5], [0, 17], [-9, 5]], "#5d6a78"); poly([[-8, -13], [8, -13], [7, 4], [0, 14], [-7, 4]], colourOf(side.lord)); stroke([[0, -12], [0, 12]], "#f0cc6a", 2.4); stroke([[-7, -3], [7, -3]], "#f0cc6a", 2.4); g.restore(); }
    if (d.isTeam) { g.fillStyle = "rgb(12 8 4 / .8)"; g.fillRect(px - 20, py - tall - 9, 40, 6); g.fillStyle = hp / most > .35 ? "#7cc850" : "#e0b03a"; g.fillRect(px - 19, py - tall - 8, 38 * hp / most, 4); }
    if (isLifting) { g.font = "800 44px system-ui, sans-serif"; g.textAlign = "center"; g.lineWidth = 7; g.strokeStyle = "#3a0f06"; g.fillStyle = i ? "#ff6a3c" : "#ffd35a"; g.strokeText("!", px, py - tall - 14); g.fillText("!", px, py - tall - 14); }
    if (blow && reach > 0 && places.has(blow.to)) { const to = places.get(blow.to), s = Math.min(1, t * 1.6), ax = px + (to.x - px) * s, ay = py - tall * .6 + (to.y - 30 - py + tall * .6) * s - Math.sin(s * 3.14) * 18; if (s < 1) stroke([[ax, ay], [ax - 15 * k1, ay + 1]], "#3a2616", 2.4); }
  }

  function numbers(d, now) {
    g.textAlign = "center";
    for (const b of blows.values()) {
      const at = places.get(b.to), t = (now - b.at) / 1000;
      if (!at || t > 1.2) continue;
      const high = d.isTeam ? 66 : 128, x = at.x + (((b.at | 0) * 13) % 40) - 20, y = at.y - high - t * 46, text = b.amount < 0 ? `+${-b.amount}` : b.isBlocked && b.isGreat ? "Blocked" : b.amount;
      if (b.isGreat && t < .35) { const r = 20 + t * 260; g.strokeStyle = `rgb(255 226 140 / ${1 - t / .35})`; g.lineWidth = 9 * (1 - t / .35) + 1; g.beginPath(); g.ellipse(at.x, at.y - high * .5, r, r * .8, 0, 0, 7); g.stroke(); }
      g.globalAlpha = Math.min(1, 2.4 - t * 2); g.font = `700 ${b.isGreat ? 38 : 23}px system-ui, sans-serif`; g.lineWidth = b.isGreat ? 7 : 5; g.strokeStyle = "rgb(30 14 4 / .9)"; g.fillStyle = b.amount < 0 ? "#b4f07e" : b.isBlocked ? "#bfe0ff" : b.isGreat ? "#ffb43c" : "#fff0c8";
      g.strokeText(text, x, y); g.fillText(text, x, y); g.globalAlpha = 1;
    }
  }

  function frame(now) {
    if (!isOpen) return;
    const canvas = document.getElementById("sand"), d = Realm.state?.duel;
    if (canvas && d) {
      const wide = canvas.clientWidth, ratio = Math.min(2, devicePixelRatio || 1), scale = wide * ratio / W, seconds = Math.min(.1, (now - before) / 1000);
      if (wide && canvas.width !== Math.round(W * scale)) { canvas.width = Math.round(W * scale); canvas.height = Math.round(H * scale); }
      g = canvas.getContext("2d"); g.setTransform(1, 0, 0, 1, 0, 0);
      const great = [...blows.values()].find(b => b.isGreat && !b.isBlocked && now - b.at < 260), shake = great && !matchMedia("(prefers-reduced-motion: reduce)").matches ? Math.sin(now / 14) * 5 * scale : 0;
      g.drawImage(paintWalls(d, scale), shake, 0); g.setTransform(scale, 0, 0, scale, shake, 0);
      cheer(d, now); stand(d, seconds);
      for (const [id, x] of fallen) { const at = places.get(id); if (!at) continue; const t = Math.min(1, (now - x.at) / 420), k = sizeOf(d, x.kind, at.y); g.save(); g.globalAlpha = 1 - t * .25; g.translate(at.x, at.y); g.rotate((x.side ? 1 : -1) * t * 1.35); g.scale(k, k); Figures.draw(g, { kind: x.kind, hero: x.hero || undefined, colour: colourOf(d.sides[x.side].lord), heading: x.side ? Math.PI - .3 : .3, step: null, act: null, load: null }); g.restore(); }
      const all = d.sides.flatMap((side, i) => side.people.map(p => [p, i])).sort((a, b) => places.get(a[0][0]).y - places.get(b[0][0]).y);
      for (const [p, i] of all) figure(d, p, i, now);
      numbers(d, now);
      if (d.start > 0) { g.font = "700 54px Palatino, Georgia, serif"; g.textAlign = "center"; g.lineWidth = 8; g.strokeStyle = "rgb(30 14 4 / .85)"; g.fillStyle = "#ffe08a"; const text = d.start > 9 ? Math.ceil(d.start / 10) : "Fight!"; g.strokeText(text, W / 2, 218); g.fillText(text, W / 2, 218); }
    }
    before = now;
    requestAnimationFrame(frame);
  }

  return { open, close, draw, receive, button, key, get isOpen() { return isOpen; } };
})();
