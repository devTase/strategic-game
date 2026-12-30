"use strict";
/* The dungeons: the rooms with the fight inside, the doors, and the relics that the player has. */
const Dungeon = (() => {
  const box = document.getElementById("dungeon"), pic = (name, props) => Panel.picture(name, props);
  const W = 900, H = 340, FLOOR = 178;
  /** The rock, the ground and the light of each dungeon. */
  const LOOKS = {
    OLD_MINE: { rock: [92, 72, 52], floor: [104, 84, 60], light: "255 176 84", isRough: true },
    CRYPT: { rock: [70, 80, 82], floor: [84, 92, 90], light: "130 232 176" },
    NEST: { rock: [66, 58, 72], floor: [78, 70, 80], light: "206 150 236", isRough: true },
    TEMPLE: { rock: [74, 100, 100], floor: [96, 122, 116], light: "110 224 224" },
    VAULT: { rock: [88, 52, 42], floor: [98, 64, 50], light: "255 118 56", isRough: true },
  };
  const TEXTS = { TRAP: "A trap! Everybody is hurt.", SPRING: "The water heals everybody and gives one more war cry.", TREASURE: "Nobody guards this treasure.", HOARD: "The guards are gone. The treasure is yours.", FOES: "The room is quiet.", BOSS: "The boss has fallen." };
  let isOpen = false, asked = false, last = 0, g, before = 0;
  /** Where each one stands in the picture, the hits that the page knows, and who fell. */
  let places = new Map(), blows = new Map(), falls = [], room = null, entered = 0, walls = null, known = [];

  function open() { Hall.close(); Missions.close(); Merchant.close(); Council.close(); Arena.close(); isOpen = true; asked = false; box.hidden = false; draw(); box.querySelector(".close")?.focus(); requestAnimationFrame(frame); }
  function close() { isOpen = false; box.hidden = true; }
  async function act(...parts) { asked = false; if (await Main.order(...parts)) Sound.play(parts[0] === "cry" ? "horn" : "order"); }

  const entrances = () => [...Realm.nodes.values()].filter(n => Realm.denOf(n));
  const levelOf = den => Realm.state.relics[Realm.rules.relics.findIndex(r => r.id === den.relic)];

  /** What the page does with a new answer of the server. */
  function receive(s, isStart) {
    if (isStart) { last = s.delve?.number ?? 0; places = new Map(); blows = new Map(); falls = []; room = null; }
    const d = s.delve;
    if (!d) { if (room && isOpen) close(); room = null; return; }
    if (d.number > last) { last = d.number; Sound.play("door"); open(); }
    const now = performance.now(), key = `${d.number} ${d.room}`;
    if (key !== room) { if (isOpen && room && d.room > 1) Sound.play("door"); room = key; entered = now; places = new Map(); blows = new Map(); falls = []; known = []; }
    const alive = new Set([...d.people, ...d.foes].map(x => x[0]));
    for (const x of known) if (!alive.has(x[0]) && places.has(x[0])) falls.push({ ...places.get(x[0]), kind: x[1], hero: x[0] > 0 ? x[4] : "", at: now });
    known = [...d.people, ...d.foes];
    falls = falls.filter(f => now - f.at < 900);
    for (const [tick, from, to, amount] of d.hits) {
      const id = `${tick} ${from} ${to}`;
      if (blows.has(id) || tick > s.tick) continue;
      blows.set(id, { from, to, amount, at: now });
      if (isOpen && from) Sound.hit(from > 0 && d.people.find(x => x[0] === from)?.[5] > 0 ? "arrow" : "clash", .7);
    }
    for (const [id, blow] of blows) if (now - blow.at > 1300) blows.delete(id);
  }

  function button() {
    const d = Realm.state.delve, isKnown = d || entrances().length || Realm.state.relics.some(Boolean);
    return isKnown && h("button", { key: "dungeon", class: `hero ${d && !d.isFight ? "calls" : ""}`, title: "Dungeons (U)", "aria-label": d ? "Dungeons, your people are inside" : "Dungeons", onclick: open }, pic("sign:den"), d && h("b", {}, `${d.room}/${Realm.rules.dens[d.den].rooms}`));
  }

  // --- The book

  function draw() {
    if (!isOpen || !Realm.state) return;
    patch(box, Realm.state.delve ? visit(Realm.state.delve) : list());
  }

  function list() {
    const s = Realm.state, all = Object.entries(Realm.rules.dens), near = new Map(entrances().map(n => [Realm.denOf(n), n]));
    return h("div", { key: "list", class: "book dens" }, h("header", {}, h("h1", {}, "Dungeons"), h("button", { class: "plain close", onclick: close }, "Close")),
      h("ul", {}, all.map(([id, den]) => {
        const relic = Realm.rules.relics.find(r => r.id === den.relic), level = levelOf(den), node = near.get(id);
        return h("li", { key: id }, pic(`growth:${id}`), h("div", {}, h("h2", {}, den.label), h("p", { title: "The strength that your group needs" }, pic("sign:attack"), den.needs[s.age], h("span", {}, `${den.rooms} rooms`))),
          h("div", { class: level ? "relic" : "relic none" }, pic(`sign:${relic.id}`), h("div", {}, h("b", {}, relic.label), h("small", {}, relic.effect), h("span", { class: "dots", "aria-label": `Level ${level} of ${relic.levels}` }, Array.from({ length: relic.levels }, (_, i) => h("i", { class: i < level ? "on" : null }))))),
          node ? h("button", { class: "main", onclick: () => { close(); Main.choose([node.id]); MapView.look(node.x, node.y); } }, "Show") : h("span", { class: "soft" }, "Not found"));
      })));
  }

  function visit(d) {
    const den = Realm.rules.dens[d.den], isWalking = d.walk > 0, loot = d.loot.map((amount, i) => [amount, `stuff:${i}`]).concat([[d.gems, "sign:gem"], [d.chests, "sign:chest"]]).filter(([amount]) => amount > 0);
    const isLow = d.people.reduce((sum, x) => sum + x[2] / x[3], 0) / Math.max(1, d.people.length) < .5;
    return h("div", { key: "visit", class: "book delve" },
      h("header", {}, h("h1", {}, den.label), h("ol", { class: "rooms", "aria-label": `Room ${d.room} of ${den.rooms}` }, Array.from({ length: den.rooms }, (_, i) => h("li", { class: i + 1 === d.room ? "now" : i < d.room ? "done" : null }, i + 1 === den.rooms ? pic("sign:skull") : i + 1))),
        h("span", { class: "purse", "aria-label": "Treasure" }, loot.map(([amount, name]) => [pic(name), h("span", {}, amount)])), h("button", { class: "plain close", onclick: close }, "Close")),
      h("div", { class: "stage" }, h("canvas", { id: "scene", "aria-label": "The room" }),
        !d.isFight && !isWalking && !d.isWon && h("ul", { class: "doors", key: "doors" }, d.doors.map((name, i) => h("li", { key: `${d.room} ${i}` }, h("button", { onclick: () => act("door", i) }, pic(`door:${name}:${d.den}`), h("b", {}, name === "BOSS" ? Realm.rules.kinds[den.boss].label.split(",")[0] : Realm.rules.chambers[name]), h("kbd", {}, i + 1))))),
        d.isWon && !isWalking && h("div", { class: "won", key: "won" }, pic(`sign:${den.relic}`), h("b", {}, Realm.rules.relics.find(r => r.id === den.relic).label), h("button", { class: "main", onclick: () => act("climb") }, "Take everything home"))),
      h("div", { class: "line" }, d.isFight
        ? h("button", { class: `main ${isLow && d.cries ? "calls" : ""}`, disabled: !d.cries || d.cry > 0, title: "Heals a little, and everybody hits two times as fast for 5 seconds (C)", onclick: () => act("cry") }, pic("sign:horn"), d.cry > 0 ? `War cry ${Math.ceil(d.cry / 10)}` : `War cry ×${d.cries}`)
        : h("p", {}, d.isWon ? null : !d.room ? "Choose a door." : d.chamber && TEXTS[d.chamber]),
        h("span", { class: "power", title: "The strength of your group, and the strength that this dungeon needs" }, pic("sign:attack"), h("b", { class: d.strength < den.needs[Math.max(d.level, den.age)] * .6 ? "bad" : null }, d.strength), h("small", {}, `/ ${den.needs[Math.max(d.level, den.age)]}`)),
        !d.isWon && (d.isFight && asked ? h("span", { class: "sure" }, "You lose half of the treasure.", h("button", { class: "bad", onclick: () => act("climb") }, "Run"), h("button", { onclick: () => { asked = false; draw(); } }, "Stay"))
          : h("button", { onclick: () => { if (d.isFight) { asked = true; draw(); } else act("climb"); } }, d.isFight ? "Run away" : d.room ? "Go home with the treasure" : "Go home"))));
  }

  function key(e) {
    const name = e.key.toLowerCase(), d = Realm.state.delve, digit = Number(/^Digit([1-3])$/.exec(e.code)?.[1]);
    if (name === "escape" || name === "u") close();
    else if (e.repeat || !d) return;
    else if (name === "c" && d.isFight) act("cry");
    else if (digit && !d.isFight && d.walk === 0 && digit <= d.doors.length) act("door", digit - 1);
  }

  // --- The room

  const css = (c, light = 0, a = 1) => `rgb(${c.map(v => Math.max(0, v + light) | 0).join(" ")} / ${a})`;
  function poly(points, colour) { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); g.fillStyle = colour; g.fill(); }
  function oval(x, y, rx, ry, colour) { g.beginPath(); g.ellipse(x, y, rx, ry, 0, 0, 7); g.fillStyle = colour; g.fill(); }
  function stroke(points, colour, width) { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.strokeStyle = colour; g.lineWidth = width; g.lineCap = "round"; g.lineJoin = "round"; g.stroke(); }
  function luck(seed) { let s = seed * 7919 + 13; return () => (s = (s * 16807) % 2147483647) / 2147483647; }

  /** The walls and the ground do not move, so the page paints them one time for each room. */
  function paintWalls(d, scale) {
    const name = `${d.number} ${d.room} ${scale}`;
    if (walls?.name === name) return walls.canvas;
    const canvas = document.createElement("canvas"), look = LOOKS[d.den], random = luck(d.number * 31 + d.room * 7 + d.den.length);
    canvas.width = W * scale; canvas.height = H * scale;
    const kept = g; g = canvas.getContext("2d"); g.scale(scale, scale);
    g.fillStyle = css(look.rock, -52); g.fillRect(0, 0, W, FLOOR);
    if (look.isRough) {
      for (let i = 0; i < 190; i++) { const x = random() * W, y = random() * FLOOR, r = 22 + random() * 40; poly(Array.from({ length: 6 }, (_, k) => [x + Math.cos(k * 1.05 + random() * .5) * r, y + Math.sin(k * 1.05 + random() * .5) * r * .62]), css(look.rock, -56 + random() * 44, .75)); }
      for (let i = 0; i < 15; i++) { const x = random() * W, tall = 14 + random() * 46, w = 6 + random() * 12; poly([[x - w, 0], [x + w, 0], [x + random() * 4 - 2, tall]], css(look.rock, -40 + random() * 22)); }
    } else {
      for (let row = 0; row * 22 < FLOOR; row++) for (let x = row % 2 ? -26 : 0; x < W; x += 52) { g.fillStyle = css(look.rock, -34 + random() * 26); g.fillRect(x + 1, row * 22 + 1, 50, 20); g.fillStyle = css(look.rock, -4, .35); g.fillRect(x + 1, row * 22 + 1, 50, 2); }
      for (const x of [70, 312, 588, 830]) { const c = look.rock; for (const [w, a, b, light] of [[25, 0, 16, 6], [18, 16, FLOOR - 12, -6], [25, FLOOR - 12, FLOOR + 5, 6]]) { const shade = g.createLinearGradient(x - w, 0, x + w, 0); shade.addColorStop(0, css(c, light + 26)); shade.addColorStop(1, css(c, light - 40)); g.fillStyle = shade; g.fillRect(x - w, a, w * 2, b - a); } }
    }
    const ground = g.createLinearGradient(0, FLOOR, 0, H); ground.addColorStop(0, css(look.floor, -46)); ground.addColorStop(1, css(look.floor, 6)); g.fillStyle = ground; g.fillRect(0, FLOOR, W, H - FLOOR);
    for (let i = 0; i < 230; i++) { const t = random(), y = FLOOR + t * (H - FLOOR); oval(random() * W, y, (3 + random() * 15) * (.5 + t), (1 + random() * 3) * (.5 + t), css(look.floor, -50 + random() * 60, .4)); }
    g.fillStyle = "rgb(0 0 0 / .35)"; g.fillRect(0, FLOOR - 2, W, 5);
    props(d.den, random, look);
    const edge = g.createRadialGradient(W / 2, H * .6, 200, W / 2, H * .6, 560); edge.addColorStop(0, "rgb(0 0 0 / 0)"); edge.addColorStop(1, "rgb(0 0 0 / .78)"); g.fillStyle = edge; g.fillRect(0, 0, W, H);
    g = kept; walls = { name, canvas };
    return canvas;
  }

  function props(den, random, look) {
    if (den === "OLD_MINE") {
      for (const x of [150, 450, 750]) { stroke([[x - 62, FLOOR + 6], [x - 58, 40]], "#4a3320", 13); stroke([[x + 62, FLOOR + 6], [x + 58, 40]], "#3d2a1a", 13); stroke([[x - 76, 38], [x + 76, 38]], "#5d4229", 15); stroke([[x - 72, 33], [x + 72, 33]], "#7d5a36", 3); }
      for (const y of [H - 40, H - 14]) stroke([[0, y], [W, y - 8]], "#6b7077", 3); for (let x = 12; x < W; x += 46) stroke([[x, H - 48], [x - 14, H - 5]], "#4a3320", 7);
      for (let i = 0; i < 16; i++) { const x = random() * W, y = 60 + random() * 100; poly([[x - 5, y], [x, y - 6], [x + 6, y + 1], [x, y + 5]], i % 3 ? "#e8c04a" : "#b9c4c8"); }
    } else if (den === "CRYPT") {
      for (const x of [190, 450, 710]) { poly([[x - 40, FLOOR], [x - 40, 88], [x, 52], [x + 40, 88], [x + 40, FLOOR]], "#1c2423"); poly([[x - 30, FLOOR + 10], [x - 30, 118], [x - 18, 104], [x + 18, 104], [x + 30, 118], [x + 30, FLOOR + 10]], "#6b5a44"); stroke([[x, 116], [x, 158]], "#a08a64", 3); stroke([[x - 10, 128], [x + 10, 128]], "#a08a64", 3); }
      for (let i = 0; i < 9; i++) { const x = random() * W, y = FLOOR + 20 + random() * 130; stroke([[x, y], [x + 16, y - 4]], "#cfc4a8", 3); oval(x, y, 2.6, 2.6, "#cfc4a8"); oval(x + 16, y - 4, 2.6, 2.6, "#cfc4a8"); }
    } else if (den === "NEST") {
      for (const [x, y, r] of [[0, 0, 190], [W, 0, 220], [470, 0, 120]]) { for (let k = 0; k < 9; k++) stroke([[x, y], [x + Math.cos(k * .4) * r * (x === W ? -1 : 1), y + Math.sin(k * .4) * r]], "rgb(232 228 240 / .34)", 1.2); for (let ring = 1; ring < 6; ring++) stroke(Array.from({ length: 9 }, (_, k) => [x + Math.cos(k * .4) * r * ring / 6 * (x === W ? -1 : 1), y + Math.sin(k * .4) * r * ring / 6 + 4]), "rgb(232 228 240 / .3)", 1); }
      for (let i = 0; i < 7; i++) { const x = 60 + random() * 780, y = 96 + random() * 60; stroke([[x, 0], [x, y - 24]], "rgb(232 228 240 / .5)", 1.4); oval(x, y, 13, 26, "#cfc8d4"); for (let k = -3; k < 4; k++) stroke([[x - 11, y + k * 6], [x + 11, y + k * 6 + 4]], "rgb(120 110 134 / .6)", 1); }
    } else if (den === "TEMPLE") {
      for (const x of [190, 710]) { poly([[x - 46, FLOOR], [x - 46, 52], [x + 46, 52], [x + 46, FLOOR]], css(look.rock, -58)); oval(x, 100, 30, 30, "#c9a23e"); oval(x, 100, 22, 22, "#7d6424"); oval(x, 100, 13, 13, "#f0d070"); for (let k = 0; k < 12; k++) stroke([[x + Math.cos(k * .524) * 32, 100 + Math.sin(k * .524) * 32], [x + Math.cos(k * .524) * 41, 100 + Math.sin(k * .524) * 41]], "#c9a23e", 3); }
      for (const [x, y, w] of [[120, H - 34, 130], [520, H - 14, 190], [800, H - 70, 100]]) { oval(x, y, w, w * .16, "rgb(40 110 122 / .8)"); oval(x - w * .2, y - 3, w * .5, w * .05, "rgb(170 236 236 / .35)"); }
    } else {
      for (const [x, k] of [[40, 1], [300, .7], [640, .8], [870, 1.2]]) { oval(x, FLOOR + 22 * k, 90 * k, 34 * k, "#a87820"); for (let i = 0; i < 90; i++) { const a = random() * 6.28, r = Math.sqrt(random()); oval(x + Math.cos(a) * r * 88 * k, FLOOR + 14 * k + Math.sin(a) * r * 30 * k - (1 - r) * 20 * k, 4, 2, ["#ffe08a", "#e8b83a", "#c8952c"][i % 3]); } }
      for (const x of [180, 450, 760]) poly([[x - 12, 0], [x + 14, 0], [x + 5, 60], [x - 3, 120], [x + 3, 60]], "rgb(255 104 40 / .8)");
    }
  }

  function flame(x, y, now, light) {
    const glow = g.createRadialGradient(x, y, 2, x, y, 120 + Math.sin(now / 130 + x) * 8); glow.addColorStop(0, `rgb(${light} / .42)`); glow.addColorStop(1, `rgb(${light} / 0)`); g.fillStyle = glow; g.fillRect(x - 135, y - 135, 270, 270);
    stroke([[x, y + 22], [x, y + 6]], "#3a2616", 5);
    for (const [size, colour] of [[1, `rgb(${light} / .8)`], [.55, "#fff3c8"]]) { const sway = Math.sin(now / 90 + x * 3) * 2; g.beginPath(); g.moveTo(x - 6 * size, y + 6); g.quadraticCurveTo(x - 8 * size, y - 4, x + sway, y - 18 * size); g.quadraticCurveTo(x + 8 * size, y - 4, x + 6 * size, y + 6); g.fillStyle = colour; g.fill(); }
  }

  /** What stands in the middle of a room. */
  function furniture(d, now) {
    const x = 450, y = FLOOR + 26, { chamber } = d;
    if (chamber === "HOARD" || chamber === "TREASURE" || chamber === "BOSS") {
      const k = chamber === "BOSS" ? 1.35 : 1; g.save(); g.translate(x, y); g.scale(k, k);
      oval(0, 8, 78, 17, "#8a6424"); for (let i = 0; i < 70; i++) { const a = i * 2.4, r = Math.sqrt(i / 70); oval(Math.cos(a) * r * 74, 4 + Math.sin(a) * r * 14 - (1 - r) * 12, 4.4, 2.3, ["#ffe08a", "#e8b83a", "#c8952c"][i % 3]); }
      poly([[-30, -34], [30, -34], [28, -2], [-28, -2]], "#8a5a2c"); poly([[-30, -34], [-25, -54], [25, -54], [30, -34]], "#a56e38"); stroke([[-30, -34], [30, -34]], "#e0b24a", 4); for (const s of [-18, 18]) stroke([[s, -53], [s, -3]], "#e0b24a", 4); poly([[-6, -40], [6, -40], [6, -24], [-6, -24]], "#ffe08a");
      const spark = (now / 700) % 1, at = [[-40, -8], [34, -46], [52, 0]][Math.floor(now / 700) % 3], r = Math.sin(spark * 3.14) * 9; stroke([[at[0] - r, at[1]], [at[0] + r, at[1]]], "#fffbe0", 1.6); stroke([[at[0], at[1] - r], [at[0], at[1] + r]], "#fffbe0", 1.6); g.restore();
    } else if (chamber === "SPRING") {
      const glow = g.createRadialGradient(x, y, 5, x, y, 150); glow.addColorStop(0, "rgb(120 230 255 / .5)"); glow.addColorStop(1, "rgb(120 230 255 / 0)"); g.fillStyle = glow; g.fillRect(x - 150, y - 150, 300, 300);
      oval(x, y + 6, 76, 23, "#777c7c"); oval(x, y, 76, 22, "#a3a8a4"); oval(x, y, 65, 17, "#2f93ac"); for (let i = 0; i < 3; i++) { const t = (now / 1800 + i / 3) % 1; g.strokeStyle = `rgb(206 246 255 / ${1 - t})`; g.lineWidth = 1.6; g.beginPath(); g.ellipse(x, y, 60 * t, 15 * t, 0, 0, 7); g.stroke(); }
      for (let i = 0; i < 9; i++) { const t = (now / 2200 + i / 9) % 1; oval(x + Math.sin(i * 2.4) * 54, y - t * 92, 2.6, 2.6, `rgb(200 246 255 / ${1 - t})`); }
    } else if (chamber === "TRAP") {
      const t = Math.min(1, (now - entered) / 1100), up = t < 1 ? Math.min(1, Math.max(0, t - .5) * 5) : .55;
      for (let i = 0; i < 24; i++) { const px = 90 + i * 31, py = FLOOR + 58 + (i % 3) * 32; oval(px, py, 8, 3, "#120c08"); poly([[px - 5, py], [px, py - 38 * up], [px + 5, py]], "#aeb4ba"); poly([[px, py], [px, py - 38 * up], [px + 5, py]], "#6f757c"); }
    }
  }

  /** The place of each one: soldiers in front, archers behind them, and the monsters on the other side. */
  function stand(d, now, seconds) {
    const put = (id, x, y) => { const old = places.get(id); if (!old) places.set(id, { x, y }); else { const t = Math.min(1, seconds * 4); old.x += (x - old.x) * t; old.y += (y - old.y) * t; } };
    const line = (list, x0, step) => list.forEach((x, i) => { const row = Math.floor(i / 4), n = Math.min(4, list.length - row * 4), k = i % 4; put(x[0], x0 + row * step + k * -step * .16, FLOOR + 48 + (n === 1 ? 50 : k * (108 / (n - 1)))); });
    const front = d.people.filter(x => x[5] === 0 && x[1] !== "MONK"), back = d.people.filter(x => x[5] > 0 || x[1] === "MONK");
    line(front, d.isFight ? 356 : 300, -66); line(back, (d.isFight ? 356 : 300) - 66 * Math.max(1, Math.ceil(front.length / 4)) - 14, -58);
    const boss = d.foes.find(x => x[4]), others = d.foes.filter(x => !x[4]);
    if (boss) { put(boss[0], 660, FLOOR + 112); others.forEach((x, i) => put(x[0], 540 + i * 34, FLOOR + (i ? 142 : 52))); } else line(others, 548, 74);
  }

  function sizeOf(kind, isBoss) {
    const body = Figures.BODIES[kind];
    return isBoss ? Math.min(3.4, 205 / (body?.tall ?? 27), 150 / (body?.wide ?? 12)) : body?.tall > 40 ? 1.9 : 2.3;
  }

  function figure(x, now, d) {
    const [id, kind, hp, most] = x, isFoe = id < 0, hero = isFoe ? "" : x[4], isBoss = isFoe && x[4] === 1, at = places.get(id), k = sizeOf(kind, isBoss) * (.86 + (at.y - FLOOR) / 160 * .2), reach = isFoe ? Realm.rules.kinds[kind].reach : x[5];
    const walk = Math.min(1, (now - entered) / 1200), isWalking = walk < 1 && !isFoe;
    let blow = null, hurt = null;
    for (const b of blows.values()) { if (b.from === id && now - b.at < 420 && (!blow || b.at > blow.at)) blow = b; if (b.to === id && b.amount > 0 && now - b.at < 220) hurt = b; }
    const t = blow ? (now - blow.at) / 420 : null, lunge = t == null || reach > 0 ? 0 : Math.sin(t * 3.14) * (isBoss ? 40 : 20) * (isFoe ? -1 : 1);
    const px = at.x + lunge - (isWalking ? (1 - walk) * 330 : 0) + (hurt ? Math.sin(now / 18) * 3 : 0);
    g.save(); g.translate(px, at.y); g.scale(k, k); if (hurt) g.filter = "brightness(1.35)";
    Figures.draw(g, { id: Math.abs(id), kind, hero: hero || undefined, glow: hero && Realm.rules.heroes[hero].rarity, colour: colourOf(isFoe ? -1 : 0), heading: isFoe ? Math.PI - .3 : .3, step: isWalking ? now / 560 % 1 : null, act: t, load: null });
    g.restore();
    const tall = (isBoss ? (Figures.BODIES[kind]?.tall ?? 27) : hero ? 36 : Figures.BODIES[kind]?.tall ?? (Figures.RIDERS.has(kind) ? 42 : 29)) * k, w = isBoss ? 150 : 38;
    g.fillStyle = "rgb(12 8 4 / .8)"; g.fillRect(px - w / 2 - 1, at.y - tall - 9, w + 2, isBoss ? 9 : 6); g.fillStyle = isFoe ? "#d0553c" : hp / most > .35 ? "#7cc850" : "#e0b03a"; g.fillRect(px - w / 2, at.y - tall - 8, w * Math.max(0, hp / most), isBoss ? 7 : 4);
    if (blow && reach > 0 && places.has(blow.to)) { const to = places.get(blow.to), s = Math.min(1, t * 1.6), ax = px + (to.x - px) * s, ay = at.y - tall * .6 + (to.y - 30 - at.y + tall * .6) * s - Math.sin(s * 3.14) * 18; if (s < 1) stroke([[ax, ay], [ax + (isFoe ? 15 : -15), ay + 1]], isBoss ? "#ff9a3a" : "#efe4c8", isBoss ? 8 : 2.4); }
  }

  function numbers(now) {
    g.textAlign = "center";
    for (const b of blows.values()) {
      const at = places.get(b.to) ?? falls.find(f => now - f.at < 900), t = (now - b.at) / 1000;
      if (!at || t > 1) continue;
      g.globalAlpha = Math.min(1, 2 - t * 2); g.font = "700 21px system-ui, sans-serif"; g.lineWidth = 4; g.strokeStyle = "rgb(10 6 3 / .85)"; g.fillStyle = b.amount < 0 ? "#9fe070" : b.to < 0 ? "#ffe08a" : "#ff8a6a";
      const x = at.x + ((b.from * 13) % 26) - 13, y = at.y - 66 - t * 42, text = b.amount < 0 ? `+${-b.amount}` : b.amount; g.strokeText(text, x, y); g.fillText(text, x, y); g.globalAlpha = 1;
    }
  }

  function frame(now) {
    if (!isOpen) return;
    const canvas = document.getElementById("scene"), d = Realm.state?.delve;
    if (canvas && d) {
      const wide = canvas.clientWidth, ratio = Math.min(2, devicePixelRatio || 1), scale = wide * ratio / W, seconds = Math.min(.1, (now - before) / 1000);
      if (wide && canvas.width !== Math.round(W * scale)) { canvas.width = Math.round(W * scale); canvas.height = Math.round(H * scale); }
      g = canvas.getContext("2d"); g.setTransform(1, 0, 0, 1, 0, 0); g.drawImage(paintWalls(d, scale), 0, 0); g.setTransform(scale, 0, 0, scale, 0, 0);
      for (const x of [252, 648]) flame(x, 84, now, LOOKS[d.den].light);
      furniture(d, now); stand(d, now, seconds);
      for (const f of falls) { const t = (now - f.at) / 900; g.save(); g.globalAlpha = Math.max(0, 1 - t); g.translate(f.x, f.y + t * 5); g.rotate((f.hero === "" ? 1 : -1) * Math.min(1, t * 2.4) * .9); const k = sizeOf(f.kind, false); g.scale(k, k); Figures.draw(g, { kind: f.kind, hero: f.hero || undefined, colour: colourOf(0), heading: 0, step: null, act: null, load: null }); g.restore(); }
      for (const x of [...d.people, ...d.foes].sort((a, b) => places.get(a[0]).y - places.get(b[0]).y)) figure(x, now, d);
      if (d.cry > 0) { const glow = g.createRadialGradient(300, 260, 20, 300, 260, 260); glow.addColorStop(0, `rgb(255 220 120 / ${.2 + Math.sin(now / 80) * .06})`); glow.addColorStop(1, "rgb(255 220 120 / 0)"); g.fillStyle = glow; g.fillRect(0, 0, 600, H); }
      numbers(now);
      if (now - entered < 420) { g.fillStyle = `rgb(6 4 2 / ${1 - (now - entered) / 420})`; g.fillRect(0, 0, W, H); }
    }
    before = now;
    requestAnimationFrame(frame);
  }

  return { open, close, draw, receive, button, key, get isOpen() { return isOpen; } };
})();
