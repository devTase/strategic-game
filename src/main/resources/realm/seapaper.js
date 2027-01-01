"use strict";
/* The old chart of the unknown sea: paper, ink, and fog that goes away where the ship was. One sheet has 900 x 560 points and one sea. */
const SeaPaper = {};
{
  const W = 900, H = 560, HARBOUR = [62, 286], { poly, line, oval, ring, blob, trace, inside, at, down, glow, mix, ease, clamp } = Brush;
  /** The colours of each sea: the water on the paper, the deep water, and the ink. */
  const INKS = { NEAR_BLUE: ["#8cc9cc", "#4f9fb2", "#3c4f52"], FOG_SHELF: ["#a5b89c", "#6d8f7e", "#37473c"], ICE_TEETH: ["#b4d4de", "#6fa4bc", "#2f4658"], WARM_DARK: ["#b58470", "#83493f", "#41201c"], EDGE: ["#a49cc4", "#6a62a0", "#2c2852"] };
  const waterOf = sea => Object.keys(INKS)[(sea - 1) % Object.keys(INKS).length];
  /** Where a point is on its sheet. It never stands exactly in its row, because nobody draws so well. */
  function spot(mark) { const random = randomOf(mark.id * 31 + mark.sea); return [158 + (mark.row - 1) * 130 + (random() - .5) * 34, 92 + mark.column * 122 + (random() - .5) * 34]; }

  // --- The sheet under the fog. It does not move, so the page paints it one time.

  function wave(x, y, k, ink) { trace([[x - 9 * k, y], [x - 4 * k, y - 4 * k], [x, y], [x + 4 * k, y - 4 * k], [x + 9 * k, y]], ink, 1.1); }
  function rose(x, y, r, ink) {
    ring(x, y, r, r, ink, 1.2); ring(x, y, r * .72, r * .72, ink, .7);
    for (let i = 0; i < 16; i++) { const a = i * Math.PI / 8, long = i % 4 ? i % 2 ? r * .62 : r * .9 : r * 1.28, wide = .15; poly([[x, y], [x + Math.cos(a - wide) * long * .3, y + Math.sin(a - wide) * long * .3], [x + Math.cos(a) * long, y + Math.sin(a) * long]], ink); poly([[x, y], [x + Math.cos(a + wide) * long * .3, y + Math.sin(a + wide) * long * .3], [x + Math.cos(a) * long, y + Math.sin(a) * long]], "#efe0b6"); line([[x, y], [x + Math.cos(a) * long, y + Math.sin(a) * long]], ink, .6); }
  }
  function sheet(sea) {
    const [light, deep, ink] = INKS[waterOf(sea)], g = Brush.g, random = randomOf(sea * 97); g.fillStyle = "#e9d5a4"; g.fillRect(0, 0, W, H);
    for (let i = 0; i < 7; i++) { const x = 90 + random() * W * .9, y = random() * H; glow(x, y, 190 + random() * 130, light, .75); } for (let i = 0; i < 9; i++) glow(random() * W, random() * H, 60 + random() * 90, deep, .28);
    g.save(); g.globalAlpha = .24; for (const [x, y] of [[760, 110], [210, 470]]) for (let i = 0; i < 16; i++) { const a = i * Math.PI / 8; line([[x, y], [x + Math.cos(a) * 1100, y + Math.sin(a) * 1100]], ink, .8); } g.restore();
    g.save(); g.globalAlpha = .4; for (let i = 0; i < 64; i++) wave(20 + random() * (W - 40), 20 + random() * (H - 40), .7 + random() * .6, ink); g.restore();
    g.save(); g.globalAlpha = .6; rose(808, 92, 40, ink); g.restore();
    for (let i = 0; i < 260; i++) oval(random() * W, random() * H, random() * 1.5, random() * 1.5, `rgb(90 60 24 / ${random() * .22})`);
    ring(700, 480, 34, 32, "rgb(120 78 34 / .14)", 5, .4, 5.9);
  }
  /** A port with two houses and a light. */
  function harbour() {
    const [x, y] = HARBOUR; blob([[-20, y - 120], [22, y - 96], [34, y - 40], [56, y - 14], [40, y + 20], [44, y + 70], [18, y + 118], [-20, y + 130]], "#c9ad6c"); blob([[-20, y - 112], [14, y - 88], [24, y - 36], [44, y - 12], [30, y + 18], [34, y + 66], [10, y + 108], [-20, y + 118]], "#9cae62");
    for (const [a, b, k] of [[4, y - 50, .8], [8, y + 52, .9]]) at(a, b, k, () => { oval(0, 0, 9, 4, "rgb(40 30 10 / .3)"); oval(0, -8, 9, 9, "#5f8a44"); oval(-2, -11, 6, 6, "#86ac58"); });
    for (const [a, b, colour] of [[10, y - 10, "#b5532f"], [26, y + 6, "#3f6fb8"]]) at(a, b, 1, () => { poly([[-9, 8], [-9, -4], [9, -4], [9, 8]], "#efe2c0"); poly([[-12, -3], [0, -15], [12, -3]], colour); poly([[-2, 8], [-2, 1], [3, 1], [3, 8]], "#4a3018"); });
    poly([[40, y + 2], [84, y + 6], [84, y + 11], [40, y + 9]], "#7a5430"); for (const a of [52, 66, 80]) line([[a, y + 6], [a, y + 16]], "#4a3018", 2.4);
  }
  const papers = new Map();
  function paper(sea, scale, kind, paint) {
    const key = `${kind} ${sea} ${scale}`;
    if (!papers.has(key)) {
      const canvas = document.createElement("canvas"); canvas.width = Math.round(W * scale); canvas.height = Math.round(H * scale);
      const g = canvas.getContext("2d"), kept = Brush.on(g); g.scale(scale, scale); paint(sea); Brush.on(kept);
      if (papers.size > 6) papers.clear();
      papers.set(key, canvas);
    }
    return papers.get(key);
  }

  // --- The fog

  function clouds() {
    const random = randomOf(77), g = Brush.g; g.fillStyle = "#dccfae"; g.fillRect(0, 0, W, H);
    for (let i = 0; i < 90; i++) { const x = random() * W, y = random() * H, r = 34 + random() * 60; for (const far of [-W, 0, W]) if (Math.abs(x + far - W / 2) < W / 2 + r) { glow(x + far, y + 8, r, "rgb(140 120 88 / .4)"); glow(x + far - 4, y - 6, r * .86, "rgb(250 243 220 / .7)"); } }
    g.save(); g.globalAlpha = .34; for (let i = 0; i < 34; i++) { const x = 50 + random() * (W - 100), y = random() * H, k = .7 + random() * .9; at(x, y, k, () => { trace([[-26, 6], [-22, -4], [-12, -4], [-8, -13], [6, -14], [10, -5], [22, -5], [26, 6]], "#8a7448", 1.3); trace([[-10, 4], [-2, -1], [8, 4]], "#8a7448", .9); }); } g.restore();
  }
  let veil = null;
  /** holes: [x, y, r] for each place without fog. */
  function fog(scale, holes, now) {
    const cloud = paper(0, scale, "fog", clouds), w = cloud.width, tall = cloud.height; veil ??= document.createElement("canvas"); Brush.fit(veil, w, tall);
    const g = veil.getContext("2d"), shift = Math.round(now / 90 * scale) % w; g.setTransform(1, 0, 0, 1, 0, 0); g.globalCompositeOperation = "copy"; g.drawImage(cloud, shift, 0); g.globalCompositeOperation = "destination-over"; g.drawImage(cloud, shift - w, 0);
    g.globalCompositeOperation = "destination-out"; g.setTransform(scale, 0, 0, scale, 0, 0);
    for (const [x, y, r] of holes) { const breath = r + Math.sin(now / 1500 + x) * 2.5, all = g.createRadialGradient(x, y, breath * .5, x, y, breath); all.addColorStop(0, "rgb(0 0 0 / 1)"); all.addColorStop(.6, "rgb(0 0 0 / .8)"); all.addColorStop(1, "rgb(0 0 0 / 0)"); g.fillStyle = all; g.fillRect(x - breath, y - breath, breath * 2, breath * 2); }
    return veil;
  }

  // --- What lives on the chart

  function whale(now, number, ink) {
    const t = (now / 46000 + number * .47) % 1, x = mix(-70, W + 70, number % 2 ? 1 - t : t), y = 150 + number * 210 + Math.sin(now / 5200 + number) * 40, up = Math.sin(now / 1900 + number), k = number % 2 ? -1 : 1;
    if (up < -.25) { ring(x, y, 20 * -up, 5 * -up, ink, .9); return; }
    Brush.g.save(); Brush.g.globalAlpha *= clamp((up + .25) * 2) * .75; at(x, y, .85, () => { Brush.g.scale(k, 1); blob([[-34, 3], [-20, -13], [6, -16], [30, -5], [36, 4], [0, 8]], ink); oval(22, -3, 1.6, 1.6, "#efe0b6"); blob([[-32, 2], [-46, -12], [-54, -10], [-44, 2]], ink); trace([[8, -16], [8, -27], [1, -31]], ink, 1.5); trace([[8, -27], [15, -31]], ink, 1.5); line([[-44, 9], [44, 9]], ink, 1); }); Brush.g.restore();
  }
  function shadows(now) { for (let i = 0; i < 3; i++) { const x = (now / (70 + i * 16) + i * 380) % (W + 320) - 160, y = 110 + i * 170; for (let k = 0; k < 4; k++) oval(x + k * 34, y + k % 2 * 12, 44, 17, "rgb(40 44 40 / .05)"); } }

  // --- The points

  /** The sign of a point that nobody visited yet, in ink. */
  const SIGNS = {
    ISLAND(ink) { blob([[-20, 7], [-13, -6], [0, -13], [13, -6], [20, 7], [0, 12]], "rgb(240 224 180 / .85)"); trace([[-20, 7], [-13, -6], [0, -13], [13, -6], [20, 7]], ink, 1.8); line([[0, -12], [2, -24]], ink, 1.8); for (const a of [-1, 0, 1]) trace([[2, -24], [2 + a * 6, -28], [2 + a * 10, -22]], ink, 1.8); },
    EVENT(ink) { oval(0, 0, 14, 14, "rgb(240 224 180 / .85)"); trace([[0, 1], [4, -2], [2, -7], [-5, -7], [-8, 0], [-4, 8], [5, 8], [11, 1], [9, -9]], ink, 2); },
    FIND(ink) { poly([[-13, -3], [13, -3], [12, 10], [-12, 10]], "rgb(240 224 180 / .9)"); for (const all of [[[-13, -3], [-12, 10], [12, 10], [13, -3], [-13, -3], [-10, -11], [10, -11], [13, -3]], [[-3, -3], [-3, 3], [3, 3], [3, -3]]]) line(all, ink, 1.8); },
    MONSTER(ink) { for (const [x, tall] of [[-13, 15], [0, 24], [13, 17]]) { trace([[x - 7, 8], [x - 7, -tall * .6], [x, -tall], [x + 7, -tall * .6], [x + 7, 8]], ink, 2.6); } line([[-22, 9], [22, 9]], ink, 1.4); oval(7, -15, 1.6, 1.8, ink); },
    CALM(ink) { wave(0, -3, 1.3, ink); wave(4, 6, 1, ink); }
  };
  const cross = ink => { line([[-5, -5], [5, 5]], ink, 2.4); line([[5, -5], [-5, 5]], ink, 2.4); };
  /** What stands at a point after the ship was there: its size, and what draws it. */
  function lookOf(mark) {
    if (mark.land) return { size: .36, draw: (ink, now, colony) => Isles.draw(mark.land.kind, now, colony) };
    if (mark.sign === "MONSTER" && !mark.isDone) return { size: .2, draw: (ink, now) => { glow(0, -40, 240, "rgb(200 40 20 / .4)", .7 + .3 * Math.sin(now / 400)); Leviathans.draw(mark.monster, {}, now); } };
    if (mark.sign === "EVENT" && !mark.isDone) return { size: 1.15, draw: (ink, now) => { glow(0, 0, 30, "rgb(255 214 90 / .9)", .8 + .2 * Math.sin(now / 300)); SIGNS.EVENT(ink); } };
    return { size: 1, draw: mark.sign === "CALM" ? SIGNS.CALM : cross };
  }
  function point(mark, { ink, now, colonies, isNear }) {
    const [x, y] = spot(mark);
    if (mark.isFound) { const { size, draw } = lookOf(mark); at(x, y, size, () => draw(ink, now, colonies.get(mark.id) ?? null)); return; }
    if (isNear) glow(x, y, 34, "rgb(255 232 150 / .8)", .7);
    at(x, y, isNear ? 1 + Math.sin(now / 420 + mark.id) * .05 : 1, () => SIGNS[mark.sign](ink));
  }
  /** The name of an island or a monster, in the hand of an old mapmaker. */
  function write(english, x, y, ink) { const g = Brush.g, text = Words.say(english); g.font = "italic 600 16px Palatino, Georgia, serif"; g.textAlign = "center"; g.lineWidth = 4; g.strokeStyle = "rgb(238 222 180 / .9)"; g.strokeText(text, x, y); g.fillStyle = ink; g.fillText(text, x, y); }

  // --- The ship and its way

  const startOf = sea => sea === 1 ? [HARBOUR[0] + 34, HARBOUR[1] + 6] : [-26, H / 2];
  /** The ship stops beside an island or a monster, and not on it. */
  const berth = mark => { const [x, y] = spot(mark); return mark.sign === "ISLAND" ? [x - 50, y - 2] : mark.sign === "MONSTER" && !mark.isDone ? [x - 56, y] : [x, y]; };
  /** One end of a way on this sheet. A point of a different sea is behind the side of the sheet. */
  const endOf = (mark, sea, beyond) => mark?.sea === sea ? berth(mark) : mark?.sea > sea ? [W + beyond, H / 2] : startOf(sea);
  /** A soft curve between two places: the place at each part of it, from 0 to 1. */
  function curveOf(start, end) {
    const bow = [(start[0] + end[0]) / 2, (start[1] + end[1]) / 2 + (Math.abs(end[1] - start[1]) < 40 ? 34 : 14)];
    return t => [0, 1].map(i => (1 - t) ** 2 * start[i] + 2 * t * (1 - t) * bow[i] + t * t * end[i]);
  }
  /** Where the ship is on this sheet, or null. */
  function shipAt(sea, ship, byId, progress) {
    if (!ship) return null;
    const from = byId.get(ship.mark), to = byId.get(ship.target), isHere = from?.sea === sea, isHoming = ship.phase === "HOMING";
    if (ship.phase !== "SAILING" && !isHoming) { if (!isHere) return null; const [x, y] = berth(from); return { x, y: y + 10, k: 1, line: null }; }
    if (!isHere && (isHoming || to?.sea !== sea)) return null;
    const start = endOf(from, sea, 20), end = isHoming ? startOf(sea) : endOf(to, sea, 30), curve = curveOf(start, end), [x, y] = curve(ease(progress));
    return { x, y: y + 10, k: end[0] < start[0] ? -1 : 1, line: Array.from({ length: 25 }, (_, i) => curve(i / 24)) };
  }
  function sailing(place, now) {
    if (place.line) { const g = Brush.g; g.save(); g.setLineDash([7, 7]); g.lineDashOffset = -now / 60; line(place.line, "#8c2f1c", 2.6); g.restore(); const [x, y] = place.line.at(-1); at(x, y, 1, () => { ring(0, 0, 18 + Math.sin(now / 260) * 2, 18 + Math.sin(now / 260) * 2, "#8c2f1c", 2); }); }
    const roll = Math.sin(now / 620) * .05; for (let i = 0; i < 3; i++) { const t = (now / 1500 + i / 3) % 1; if (place.line) ring(place.x - place.k * (12 + t * 24), place.y + 1, 5 + t * 9, 1.6 + t * 2, `rgb(255 255 250 / ${.8 * (1 - t)})`, 1.4); }
    oval(place.x, place.y + 2, 26, 5, "rgb(30 40 40 / .28)"); Brush.g.save(); Brush.g.translate(place.x, place.y); Brush.g.rotate(roll); Brush.g.scale(place.k * .34, .34); Brush.ship(now, { wind: place.line ? 1 : .15, lamp: !place.line }); Brush.g.restore();
  }

  /** Lays a sheet with the real size of the canvas over all of it. */
  function lay(sheet, scale) { const g = Brush.g; g.setTransform(1, 0, 0, 1, 0, 0); g.drawImage(sheet, 0, 0); g.setTransform(scale, 0, 0, scale, 0, 0); }
  /** The lines between the points, and from the harbour to the first ones. */
  function ways(sea, own, byId, ink) {
    const g = Brush.g; g.save(); g.setLineDash([3, 6]);
    for (const m of own) for (const id of m.lines) { const other = byId.get(id); if (other) line([spot(m), other.sea === sea ? spot(other) : [W + 20, mix(spot(m)[1], H / 2, .4)]], ink, 1.6); }
    if (sea === 1) for (const m of own) if (m.row === 1) line([startOf(1), spot(m)], ink, 1.2);
    g.restore();
  }
  function names(own, ink) {
    for (const m of own) if (m.label && (m.land || m.sign === "MONSTER" && !m.isDone)) { const [x, y] = spot(m); write(m.label, x, y + (m.land ? 30 : 34), ink); }
  }

  /** The chart in a canvas that has the size of the page. view: sea, marks, near (ids in reach), colonies by point, ship, progress, and when the page saw each point. */
  function paint(canvas, view, now) {
    const wide = canvas.clientWidth; if (!wide) return;
    const scale = wide * Brush.sharpness() / W; Brush.fit(canvas, Math.round(W * scale), Math.round(H * scale));
    const kept = Brush.on(canvas.getContext("2d")), { sea } = view, ink = INKS[waterOf(sea)][2], byId = new Map(view.marks.map(m => [m.id, m]));
    const own = view.marks.filter(m => m.sea === sea), place = shipAt(sea, view.ship, byId, view.progress);
    lay(paper(sea, scale, "sheet", sheet), scale);
    shadows(now); for (const i of [0, 1]) whale(now, i, ink); if (sea === 1) harbour();
    ways(sea, own, byId, ink);
    lay(fog(scale, holes(view, own, place, now), now), scale);
    for (const m of [...own].sort((a, b) => spot(a)[1] - spot(b)[1])) point(m, { ink, now, colonies: view.colonies, isNear: view.near.has(m.id) });
    names(own, ink);
    if (place) sailing(place, now);
    frameOf(ink); Brush.on(kept);
  }
  /** The fog opens slowly when the ship finds something. */
  function holes(view, own, place, now) {
    const all = own.map(m => { const since = clamp((now - (view.seenAt.get(`${m.id}${m.isFound}`) ?? -1e9)) / 1600), [x, y] = spot(m); return [x, y, m.isFound ? mix(56, 118, ease(since)) : mix(8, 56, ease(since))]; });
    if (view.sea === 1) all.push([...HARBOUR, 150]); else all.push([0, H / 2, 90]);
    if (place) all.push([place.x, place.y, 74]);
    return all;
  }
  function frameOf(ink) { const g = Brush.g, all = g.createRadialGradient(W / 2, H / 2, 300, W / 2, H / 2, 560); all.addColorStop(0, "rgb(70 40 10 / 0)"); all.addColorStop(1, "rgb(70 40 10 / .5)"); g.fillStyle = all; g.fillRect(0, 0, W, H); g.strokeStyle = ink; g.lineWidth = 1.4; g.strokeRect(9, 9, W - 18, H - 18); g.lineWidth = .8; g.strokeRect(14, 14, W - 28, H - 28); }

  Object.assign(SeaPaper, { W, H, paint, spot, waterOf });
}
