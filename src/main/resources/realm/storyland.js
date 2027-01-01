"use strict";
/* What the story puts on the map: the wax cart, beacons, the toll house, wax drops, the cat, the wax town, the First Hearth and Oona on her way. */
const StoryLand = {};
{
  const { flame, WAX, SHADE, LIGHT } = StoryFoes, SNOW = "rgb(238 243 250 / .94)";
  let g, walker = null, before = new Map();
  const limb = (points, colour, width) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.strokeStyle = colour; g.lineWidth = width; g.lineCap = g.lineJoin = "round"; g.stroke(); };
  const area = (points, colour) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); g.fillStyle = colour; g.fill(); };
  const oval = (x, y, rx, ry, colour) => { g.beginPath(); g.ellipse(x, y, rx, ry, 0, 0, 7); g.fillStyle = colour; g.fill(); };
  const pen = { limb, area, oval, get g() { return g; } }, fire = (x, y, k, shift) => flame(pen, x, y, k, shift);
  const story = () => Realm.state.story, plane = (x, y) => [(x - y) * 32, (x + y) * 16], wave = (speed, shift = 0) => Math.sin(performance.now() / speed + shift);

  function figure(x, y, look, more) { g.save(); g.translate(x, y); Figures.draw(g, { heading: .6, step: null, act: null, load: null, colour: "#7a5a3a", ...look, ...more }); g.restore(); }
  const oona = (x, y, more) => figure(x, y, { kind: "HERO", hero: "OONA_WALK" }, more), snip = (x, y, more) => figure(x, y, { kind: "HERO", hero: "SNIP" }, more);
  const stone = (x, y, w, tall, colour, light) => { area([[x, y], [x + 1, y - tall], [x + w - 1, y - tall], [x + w, y]], colour); limb([[x + 1.6, y - tall + 1], [x + w - 2, y - tall + 1]], light, 1); };
  function wall(x, y, w, tall, seed, base = "#8f887c", light = "#b4ac9e") {
    area([[x, y], [x, y - tall], [x + w, y - tall], [x + w, y]], "#5e584f");
    for (let row = 0; row * 9 < tall; row++) for (let i = -1; i * 15 < w; i++) { const left = Math.max(x, x + i * 15 + (row % 2) * 7 + 1), right = Math.min(x + w, x + i * 15 + (row % 2) * 7 + 14); if (right - left > 3) stone(left, y - row * 9 - .6, right - left, Math.min(8, tall - row * 9), (i * 7 + row * 3 + seed) % 4 ? base : "#a09888", light); }
  }

  // --- One drawing for each thing. The place is at (0, 0).

  /** A cage of cold wax on wheels, with an apprentice in it. */
  function cart(spot, isSnowy) {
    oval(2, 4, 42, 13, "rgb(20 14 8 / .3)"); const wheel = (x, y) => { oval(x, y, 9, 10, "#4a3220"); oval(x, y, 6.4, 7.4, "#8a6238"); for (let i = 0; i < 4; i++) limb([[x - Math.cos(i * .785) * 6, y - Math.sin(i * .785) * 7], [x + Math.cos(i * .785) * 6, y + Math.sin(i * .785) * 7]], "#4a3220", 1.6); oval(x, y, 2, 2.2, "#c8a878"); };
    wheel(-18, -7); wheel(24, -5); area([[-36, -14], [30, -20], [40, -11], [-24, -4]], "#7a5432"); area([[-24, -4], [40, -11], [40, -6], [-24, 2]], "#5a3c22"); limb([[40, -9], [62, 0]], "#5a3c22", 4);
    if (spot.isDone) { for (const [x, y, r] of [[-20, -12, 6], [6, -13, 8], [24, -14, 5]]) oval(x, y, r, r * .4, LIGHT); limb([[-30, -14], [-34, -34]], WAX, 5); snip(56, 8, { act: null, step: null }); }
    else {
      area([[-34, -16], [-32, -52], [28, -58], [30, -21]], "rgb(40 28 18 / .75)"); snip(-1, -17); for (let i = 0; i < 7; i++) { const x = -33 + i * 10.4; limb([[x, -13 - i * .7], [x + .6, -52 - i]], i % 2 ? WAX : SHADE, 4.4); oval(x + 1, -16 - i, 3.4, 3.8, LIGHT); }
      area([[-39, -50], [-30, -60], [30, -66], [35, -56], [30, -51], [-32, -46]], WAX); area([[-39, -50], [-32, -46], [30, -51], [35, -56]], SHADE); for (const [x, y] of [[-24, -48], [-6, -50], [16, -51]]) { limb([[x, y], [x, y + 8]], LIGHT, 3); oval(x, y + 8, 2.2, 3, LIGHT); } for (const x of [-20, 2, 22]) { limb([[x, -60], [x, -67]], LIGHT, 4); fire(x, -68, .9, x); }
    }
    if (isSnowy) { if (!spot.isDone) area([[-40, -51], [-30, -62], [30, -68], [35, -58], [0, -56]], SNOW); oval(-8, 7, 30, 5, SNOW); }
  }

  /** A pile of logs in an iron basket. The player lights it. */
  function beacon(spot, isSnowy) {
    oval(0, 2, 28, 11, "rgb(20 14 8 / .3)"); for (let i = 0; i < 9; i++) { const a = i * .698, x = Math.cos(a) * 21, y = Math.sin(a) * 9; stone(x - 5, y + 3, 10, 6 + i % 3 * 1.4, i % 2 ? "#8f887c" : "#7b746a", "#b8b0a2"); }
    for (const x of [-12, 12]) limb([[x, 0], [x * .45, -34]], "#4a3220", 3.4); limb([[-9, -14], [9, -14]], "#4a3220", 2.4); area([[-15, -46], [15, -46], [10, -31], [-10, -31]], "#2c2826"); limb([[-15, -46], [15, -46]], "#5d5750", 2.4); limb([[-12.6, -39], [12.6, -39]], "#5d5750", 1.6);
    for (const [ax, bx, y] of [[-12, 9, -47], [-8, 13, -49], [-10, 8, -52], [-4, 11, -54]]) limb([[ax, y], [bx, y - 3]], "#7a5432", 5);
    if (spot.isDone) { oval(0, -52, 46, 36, `rgb(255 170 60 / ${.16 + wave(210) * .03})`); fire(-7, -48, 2.3, 1); fire(7, -49, 2.5, 4); fire(0, -51, 3.5, 7); for (let i = 0; i < 5; i++) { const t = (performance.now() / 1700 + i * .2) % 1; oval(Math.sin(i * 2.1 + t * 3) * 9, -76 - t * 44, 1.4 * (1 - t) + .3, 1.4 * (1 - t) + .3, "#ffb84a"); } }
    else if (spot.work > 0) for (let i = 0; i < 3; i++) { const t = (performance.now() / 1300 + i * .33) % 1; oval(Math.sin(i * 2 + t * 4) * 5, -56 - t * 34, 3 + t * 6, 3 + t * 5, `rgb(210 204 196 / ${.5 * (1 - t)})`); }
    if (isSnowy && !spot.isDone) area([[-13, -51], [-5, -58], [9, -59], [14, -53], [2, -54]], SNOW);
  }

  /** An empty toll house, a striped pole, and a knight who guards both. */
  function toll(spot, isSnowy) {
    oval(0, 8, 92, 34, "rgb(20 14 8 / .22)"); wall(-52, -4, 76, 46, 1); area([[24, -4], [24, -50], [52, -40], [52, 8]], "#6d675d"); for (let i = 0; i < 4; i++) limb([[25, -14 - i * 10], [51, -4 - i * 10]], "rgb(40 34 28 / .4)", 1.2);
    area([[-16, -4], [-16, -28], [-12, -33], [-4, -33], [0, -28], [0, -4]], "#4a3220"); for (const x of [-11, -5]) limb([[x, -5], [x, -30]], "#33210f", 1.2); oval(-3, -16, 1.3, 1.3, "#d8b25c"); for (const x of [-40, 8]) { area([[x, -20], [x, -34], [x + 11, -34], [x + 11, -20]], "#ffcf6a"); limb([[x + 5.5, -20], [x + 5.5, -34]], "#4a3220", 1.6); limb([[x, -27], [x + 11, -27]], "#4a3220", 1.6); }
    area([[-60, -46], [-44, -82], [18, -84], [32, -50]], isSnowy ? "#eef2f8" : "#8a5236"); area([[18, -84], [32, -50], [58, -38], [40, -72]], isSnowy ? "#ccd6e2" : "#673a24"); if (!isSnowy) for (let i = 1; i < 4; i++) limb([[-60 + 16 * i / 4, -46 - 36 * i / 4], [32 - 14 * i / 4, -50 - 34 * i / 4]], "rgb(50 22 10 / .45)", 1.4);
    wall(-36, -72, 14, 26, 3); oval(-29, -98, 7, 2.6, "#3a3430"); for (let i = 0; i < 3; i++) { const t = (performance.now() / 3200 + i * .33) % 1; oval(-29 + t * 14, -102 - t * 30, 4 + t * 7, 3 + t * 6, `rgb(214 208 200 / ${.34 * (1 - t)})`); }
    limb([[66, 12], [66, -18]], "#5a3c22", 5); const up = spot.isDone ? -46 : 0; for (let i = 0; i < 7; i++) limb([[66 + i * 8, -14 + i * 4 + up * i / 6], [66 + i * 8 + 7, -10 + i * 4 + up * (i + .9) / 6]], i % 2 ? "#f4ead0" : "#b8322a", 4.4);
    limb([[-68, 10], [-68, -30]], "#5a3c22", 3.4); area([[-82, -32], [-54, -32], [-54, -14], [-82, -14]], "#a87a4a"); oval(-73, -23, 4.4, 4.4, "#d8b25c"); limb([[-65, -26], [-58, -26]], "#4a3220", 1.6); limb([[-65, -20], [-60, -20]], "#4a3220", 1.6);
    if (!spot.isDone) figure(4, 12, { kind: "HERO", hero: "HESPER" }, { act: spot.work < 6 ? .55 + spot.work / 14 : null });
    if (isSnowy) oval(-10, 20, 70, 9, SNOW);
  }

  function drop(spot, isSnowy) {
    const k = spot.isDone ? .55 : 1; g.globalAlpha = k; oval(0, 0, 17, 8, SHADE); oval(-1, -1.4, 15, 6.6, WAX); oval(-4, -3, 6.4, 2.4, LIGHT); oval(15, 6, 5, 2.4, WAX); oval(-17, 5, 4, 2, WAX); if (isSnowy) oval(0, 0, 21, 10, "rgb(255 236 190 / .3)");
    if (!spot.isDone) { const t = wave(420) * .5 + .5; oval(0, -2, 24 + t * 8, 12 + t * 4, `rgb(255 190 80 / ${.22 - t * .1})`); limb([[2, -3], [2, -11]], LIGHT, 5); fire(2, -12, 1.1, 2); } g.globalAlpha = 1;
  }

  const headingTo = ({ place: [x, y], from: [fx, fy] }) => Math.atan2((x - fx + y - fy) * .8, x - fx - y + fy);
  function cat(spot) {
    const t = Math.min(1, spot.age / 22), isRunning = t < 1;
    figure(0, 0, { kind: "HEARTH_CAT" }, { stage: 0, step: isRunning ? performance.now() / 300 % 1 : null, heading: isRunning ? headingTo(spot) : .6, colour: "rgb(0 0 0 / 0)" });
  }

  /** The ground of the copy of the town: a lake of wax with candles for trees. */
  function town() {
    const shade = g.createRadialGradient(0, 0, 30, 0, 0, 250); shade.addColorStop(0, "rgb(244 230 186 / .95)"); shade.addColorStop(.75, "rgb(226 206 150 / .85)"); shade.addColorStop(1, "rgb(226 206 150 / 0)"); g.save(); g.scale(1, .5); oval(0, 0, 250, 250, shade); g.restore();
    for (let i = 0; i < 13; i++) { const a = i * .4833 + .2, x = Math.cos(a) * (190 + i % 3 * 22), y = Math.sin(a) * (92 + i % 3 * 11), tall = 16 + i * 7 % 20; oval(x, y, 9, 4, SHADE); limb([[x, y], [x, y - tall]], WAX, 9); limb([[x + 2.6, y], [x + 2.6, y - tall + 1]], SHADE, 2.6); fire(x, y - tall - 4, 1.2, i); }
    limb([[0, 6], [0, -44]], WAX, 6); area([[2, -44], [36, -38], [2, -26]], "#d8693a"); oval(14, -36, 4.4, 4.4, "#ffe9a4"); fire(0, -47, 1.3, 5);
  }

  /** The First Hearth: older than each town. It is cold until the story is over. */
  function hearth(spot, isSnowy) {
    const isLit = story().chapter >= Realm.rules.story.chapters.length; oval(0, 6, 88, 34, "rgb(20 14 8 / .26)"); for (let i = 0; i < 14; i++) { const a = i * .449, x = Math.cos(a) * 82, y = 6 + Math.sin(a) * 32; stone(x - 8, y + 4, 16, 5 + i % 3 * 2, i % 2 ? "#847d72" : "#9a9284", "#bbb3a4"); }
    if (isLit) { const glow = g.createRadialGradient(0, -10, 10, 0, -10, 170); glow.addColorStop(0, `rgb(255 180 70 / ${.44 + wave(260) * .04})`); glow.addColorStop(1, "rgb(255 140 40 / 0)"); g.fillStyle = glow; g.fillRect(-170, -180, 340, 340); }
    wall(-46, -6, 92, 22, 2); wall(-46, -28, 24, 34, 5); wall(22, -28, 24, 34, 4); area([[-23, -8], [-23, -50], [-12, -61], [12, -61], [23, -50], [23, -8]], "#1c1512"); area([[-54, -60], [-44, -72], [44, -72], [54, -60], [50, -56], [-50, -56]], "#a29a8c"); limb([[-52, -58], [52, -58]], "#655e54", 2.6); wall(-25, -72, 50, 58, 1); wall(-29, -128, 58, 10, 3);
    for (const [x, y] of [[-34, -44], [34, -44]]) { oval(x, y, 6, 6, "#5d564c"); oval(x, y, 4, 4, isLit ? "#ffc44a" : "#7b7468"); } area([[-8, -88], [0, -104], [8, -88], [4, -80], [-4, -80]], isLit ? "#ffb040" : "#5d564c"); area([[-4, -86], [0, -95], [4, -86], [0, -82]], isLit ? "#fff0b0" : "#7b7468");
    for (const [ax, bx, y] of [[-16, 14, -10], [-13, 16, -14], [-8, 11, -19]]) limb([[ax, y], [bx, y - 1]], "#5a3c22", 6);
    if (isLit) { fire(-9, -16, 3, 2); fire(9, -16, 3.2, 5); fire(0, -18, 4.6, 8); for (let i = 0; i < 4; i++) { const t = (performance.now() / 3000 + i * .25) % 1; oval(t * 18, -140 - t * 46, 6 + t * 12, 5 + t * 9, `rgb(214 206 196 / ${.36 * (1 - t)})`); } }
    if (isSnowy && !isLit) { area([[-54, -61], [-44, -74], [44, -74], [54, -61], [0, -65]], SNOW); area([[-29, -138], [0, -143], [29, -138], [0, -134]], SNOW); }
  }

  /** Candles that he put around his place. */
  function lair() {
    oval(0, 0, 66, 31, "rgb(30 18 12 / .34)"); for (let i = 0; i < 12; i++) { const a = i * .5236, x = Math.cos(a) * 60, y = Math.sin(a) * 28, tall = 5 + i * 5 % 9; oval(x, y, 5.6, 2.6, SHADE); limb([[x, y], [x, y - tall]], WAX, 5); fire(x, y - tall - 2, .85, i); }
  }

  function meeting() {
    oval(0, 2, 20, 9, "rgb(20 14 8 / .3)"); for (const [a, b] of [[-10, 8], [10, -8]]) limb([[a, 3], [b, -4]], "#6d4a2a", 4.4); limb([[-13, 4], [0, -30]], "#5a3c22", 2.2); limb([[13, 4], [0, -30]], "#5a3c22", 2.2); limb([[0, -29], [0, -19]], "#2c2826", 1.4); area([[-8, -19], [8, -19], [6, -9], [-6, -9]], "#33302e"); oval(0, -19, 8, 2.6, "#c8893c"); fire(-3, 0, 1.2, 1); fire(4, 0, 1.2, 3);
    for (let i = 0; i < 3; i++) { const t = (performance.now() / 2100 + i * .33) % 1; oval(Math.sin(t * 5 + i) * 4, -23 - t * 24, 2.6 + t * 4, 2.4 + t * 3, `rgb(236 230 218 / ${.4 * (1 - t)})`); }
  }

  /** Rusk runs, and his hat stays. */
  function rusk(spot) {
    const far = spot.age * 5, fade = Math.max(0, 1 - Math.max(0, spot.age - 40) / 20); g.globalAlpha = fade; g.save(); g.translate(far, far * .22); g.scale(1.4, 1.4); Figures.draw(g, { kind: "HERO", hero: "RUSK_BARE", colour: "#7a2b22", heading: .4, step: performance.now() / 330 % 1, act: null, load: null }); g.restore(); g.globalAlpha = 1;
    oval(-10, 4, 17, 6, "#3a2620"); area([[-18, 3], [-17, -9], [-10, -7], [-3, -10], [-2, 3]], "#4c332a"); limb([[-18, 1], [-2, 1]], "#c8372c", 2.6); limb([[-14, -1], [-24, -13], [-31, -14]], "#e8c24a", 3.4);
  }
  /** Tallow becomes smoke. */
  function smoke(spot) {
    const t = Math.min(1, spot.age / 55); g.globalAlpha = Math.max(0, 1 - t * 1.6); g.save(); g.scale(1.7, 1.7 * (1 - t * .5)); Figures.draw(g, { kind: "HERO", hero: "TALLOW", colour: "#7a2b22", heading: .6, step: null, act: null, load: null }); g.restore(); g.globalAlpha = 1;
    for (let i = 0; i < 16; i++) { const a = i * 2.4 + t * 5, r = 8 + t * 40 * (i % 4 + 1) / 4; oval(Math.cos(a) * r, -26 - t * 60 + Math.sin(a) * r * .5, 9 + t * 15, 8 + t * 12, `rgb(74 58 86 / ${.42 * (1 - t)})`); }
  }
  /** The end: a brother and a sister, one fire and two bowls of soup. */
  function together() {
    figure(-52, 26, { kind: "HERO", hero: "TALLOW_BARE" }); oona(50, 28, { heading: 2.6 }); for (const x of [-42, 41]) { area([[x - 5, 8], [x + 5, 8], [x + 3, 13], [x - 3, 13]], "#a5774a"); oval(x, 8, 5, 1.8, "#d8893c"); const t = performance.now() / 1800 % 1; oval(x + Math.sin(t * 6) * 2, 4 - t * 12, 2 + t * 2, 2 + t * 2, `rgb(240 236 226 / ${.5 * (1 - t)})`); }
  }

  const DRAWN = { WAX_CART: cart, BEACON: beacon, TOLL_HOUSE: toll, WAX_DROP: drop, CAT: cat, WAX_TOWN: town, HEARTH: hearth, LAIR: lair, MEETING: meeting, RUSK: rusk, TALLOW: smoke, BROTHER: together };
  /** Flat things lie below everybody. The friends at the fire stand in front of it. */
  const LAYER = { WAX_TOWN: -1e5, LAIR: -1e5, WAX_DROP: -1e5, BROTHER: 3 };

  // --- The map

  /** The cat runs from one place to the next one. */
  function placeOf(spot) {
    if (spot.prop !== "CAT") return spot.place;
    const t = Math.min(1, spot.age / 22), [x, y] = spot.place, [fx, fy] = spot.from; return [fx + (x - fx) * t, fy + (y - fy) * t];
  }
  function things(isNear) {
    const all = story().spots.filter(s => isNear(...plane(...placeOf(s)), 270)).map(s => { const [x, y] = placeOf(s); return [x + y + (LAYER[s.prop] ?? .5), 3, { prop: s.prop, spot: s, x, y }]; });
    if (walker) all.push([walker.x + walker.y, 3, { prop: "OONA", x: walker.x, y: walker.y }]);
    return all;
  }
  function stand(context, thing) {
    g = context; const [x, y] = plane(thing.x, thing.y);
    if (thing.prop === "OONA") { oona(x, y, { step: walker.isWalking ? performance.now() / 640 % 1 : null, heading: walker.heading }); return; }
    g.save(); g.translate(x, y); DRAWN[thing.prop](thing.spot, Ground.season === "WINTER" || Ground.codeAt(Math.floor(thing.x), Math.floor(thing.y)) === "n"); g.restore();
  }

  function bar(x, y, wide, part, colour) { g.fillStyle = "rgb(18 11 6 / .9)"; g.fillRect(x - wide / 2 - 1.4, y - 1.4, wide + 2.8, 8.8); g.fillStyle = colour; g.fillRect(x - wide / 2, y, wide * part, 6); }
  const HIGH = { WAX_CART: 84, BEACON: 92, TOLL_HOUSE: 122, HEARTH: 156, CAT: 34, WAX_DROP: 34, WAX_TOWN: 74, LAIR: 30, MEETING: 48 };
  /** Above everything: the flame at the next place, the ring to hold, and how far the work is. */
  function air(context, isNear, zoom, now) {
    g = context; const k = 1 / Math.max(.6, zoom), { step } = story();
    for (const spot of story().spots) {
      const [x, y] = plane(...placeOf(spot)); if (spot.isDone || !isNear(x, y, 300)) continue;
      if (step?.unit === "seconds" && spot.isNext) ring(x, y, now);
      if (spot.prop === "BEACON" && spot.work > 0) bar(x, y + 14, 54, spot.work, "#ffb040");
      if (spot.isNext && !(spot.prop === "LAIR" && isSeen(spot)) && !(spot.prop === "MEETING" && walker)) mark(x, y - HIGH[spot.prop] - 18 * k + Math.sin(now / 420) * 3, 15 * k);
    }
    if (!walker) return;
    const [x, y] = plane(walker.x, walker.y); mark(x, y - 52 - 14 * k + Math.sin(now / 420) * 3, 13 * k); if (walker.health < 1) bar(x, y - 47, 34, walker.health, walker.isHurt ? "#d0452f" : "#6fbf44");
  }
  const isSeen = spot => [...Realm.units.values()].some(u => Story.isFoe(u.kind) && Math.hypot(u.x - spot.place[0], u.y - spot.place[1]) < 14);
  function mark(x, y, r) { g.fillStyle = "rgb(24 15 9 / .88)"; g.strokeStyle = "#ffb040"; g.lineWidth = r * .12; g.beginPath(); g.arc(x, y, r, 0, 7); g.fill(); g.stroke(); g.drawImage(MapView.signOf("sign:story"), x - r * .74, y - r * .74, r * 1.48, r * 1.48); }
  function ring(x, y, now) { const r = Realm.rules.story.held * 32 * Math.SQRT2; g.lineWidth = 3; g.setLineDash([14, 11]); g.lineDashOffset = -now / 70; g.strokeStyle = "rgb(255 190 90 / .6)"; g.beginPath(); g.ellipse(x, y, r, r / 2, 0, 0, 7); g.stroke(); g.setLineDash([]); }

  /** The news of the server: Oona goes on, a beacon burns, and the cat runs. */
  function receive(s, isStart) {
    const { walk, spots } = s.story, keys = new Map(spots.map((p, i) => [`${p.prop}${i}`, p]));
    if (walk) {
      const [x, y] = walk.place, old = isStart ? null : walker, dx = x - (old?.x ?? x), dy = y - (old?.y ?? y);
      walker = { ...walk, x: old && Math.hypot(dx, dy) < 6 ? old.x + dx * .4 : x, y: old && Math.hypot(dx, dy) < 6 ? old.y + dy * .4 : y, heading: Math.hypot(dx, dy) > .04 ? Math.atan2((dx + dy) * .8, dx - dy) : old?.heading ?? .6 };
    } else walker = null;
    if (!isStart) for (const [key, p] of keys) {
      const old = before.get(key); if (!old) continue;
      if (p.prop === "BEACON" && p.isDone && !old.isDone) MapView.noise("fire", ...p.place);
      if (p.prop === "CAT" && p.age < old.age) MapView.noise("meow", ...p.place);
    }
    before = keys;
  }
  Object.assign(StoryLand, { things, stand, air, receive, placeOf, isSeen, walker: () => walker });
}
