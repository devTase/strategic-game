"use strict";
/* The window of a great battle: the camera, the mouse and the keys, the orders for the battalions, and the result. */
const Warfield = { isOpen: false };
{
  const box = document.getElementById("battle"), pic = (name, props) => Panel.picture(name, props), number = n => n.toLocaleString("en-US");
  const DRAG = 6, MOST_ZOOM = 9, PLACES = 215;
  const chosen = new Set(), keys = new Set(), signs = new Map();
  let war = null, shown = 0, canvas = null, g = null, before = 0, drag = null, hovered = null, marks = [], view = { a: 0, b: 0, scale: 1, width: 1, height: 1 }, roarAt = 0, heard = null, isLeaving = false;

  const own = () => war.corps.filter(c => c.side === 0), isFight = () => war.isBegun && war.winner < 0, list = () => [...chosen].join(",");
  const armOf = c => Realm.rules.war.arms.find(a => a.id === c.arm), indexOf = c => Realm.rules.war.arms.findIndex(a => a.id === c.arm);
  const nameOf = c => c.hero ? Realm.rules.heroes[c.hero].label : armOf(c).label, faceOf = c => c.hero ? `hero:${c.hero}` : `unit:${c.kind}:0`;
  /** How much harder the first one hits the second one. */
  const against = (one, two) => armOf(one).against[indexOf(two)];

  function open() {
    if (!Realm.state.host.war) return;
    Books.close(); Warfield.isOpen = true; box.hidden = false; war = Realm.state.host.war; draw(); prepare();
    if (Realm.state.speed !== 1) Main.order("speed", 1);
    before = performance.now(); requestAnimationFrame(frame); canvas.focus({ preventScroll: true });
  }
  /** A retreat asks one time, because the button is near others. */
  function leave() {
    if (war.isBegun && !isLeaving) { isLeaving = true; setTimeout(() => { isLeaving = false; }, 4000); draw(); } else { isLeaving = false; Main.order("withdraw"); }
  }
  /** Nobody fights while the player looks at the town. */
  function close() {
    if (!Warfield.isOpen) return;
    Warfield.isOpen = false; box.hidden = true; keys.clear(); drag = null;
    if (war && isFight() && war.pace) Main.order("tempo", 0);
  }

  function receive(s, isStart) {
    const next = s.host.war, isNew = next && next.number !== war?.number && !isStart;
    war = next;
    if (!war) { shown = 0; heard = null; if (Warfield.isOpen) { Warfield.isOpen = false; box.hidden = true; Army.open(); } return; }
    if (isStart && isFight() && war.pace) Main.order("tempo", 0);
    if (isNew && !Warfield.isOpen) { open(); return; }
    if (!Warfield.isOpen) return;
    prepare(); WarPlay.receive(war); listen(); draw();
  }
  /** Paints the land of a new battle. */
  function prepare() {
    if (shown === war.number) return;
    shown = war.number; isLeaving = false; chosen.clear(); marks = []; heard = null;
    WarPaint.clear(); WarLand.paint(war.field, war.number, Realm.state.season.id); WarPlay.reset(); WarPlay.receive(war);
    resize(); view.scale = least(); view.a = WarLand.canvas.width / WarLand.SHARP / 2; view.b = WarLand.toPicture(0, Realm.rules.war.field[1] / 2)[1] + 30 / view.scale; hold();
  }
  function listen() {
    const now = { begun: war.isBegun, end: war.winner };
    if (heard && now.begun && !heard.begun) { Sound.play("horde"); Sound.play("horn"); }
    if (heard && now.end >= 0 && heard.end < 0) Sound.play(now.end === 0 ? "victory" : "defeat");
    heard = now;
  }

  // --- The camera

  function resize() {
    const ratio = Math.min(2, devicePixelRatio || 1), wide = Math.round(innerWidth * ratio), high = Math.round(innerHeight * ratio);
    if (canvas.width !== wide || canvas.height !== high) { canvas.width = wide; canvas.height = high; g = canvas.getContext("2d", { alpha: false }); }
    view.ratio = ratio; view.width = wide; view.height = high; g = canvas.getContext("2d", { alpha: false });
  }
  /** The complete field is on the screen, between the bars. */
  const least = () => { const { canvas: land, SHARP } = WarLand; return Math.max(view.width / land.width * SHARP, view.height / land.height * SHARP, Math.min(view.width / 1540, (view.height - 190 * view.ratio) / 760)); };
  function hold() {
    const { canvas: land, SHARP } = WarLand, wide = land.width / SHARP, high = land.height / SHARP, a = Math.min(wide / 2, view.width / view.scale / 2), b = Math.min(high / 2, view.height / view.scale / 2);
    view.a = Math.max(a, Math.min(wide - a, view.a)); view.b = Math.max(b, Math.min(high - b, view.b));
  }
  function zoom(by, x, y) {
    const old = view.scale, dx = x * view.ratio - view.width / 2, dy = y * view.ratio - view.height / 2;
    view.scale = Math.max(least(), Math.min(MOST_ZOOM * view.ratio, old * by)); view.a += dx / old - dx / view.scale; view.b += dy / old - dy / view.scale; hold();
  }
  function pan(x, y) { view.a += x * view.ratio / view.scale; view.b += y * view.ratio / view.scale; hold(); }
  function look(c) { [view.a, view.b] = WarLand.toPicture(...WarPlay.corps.get(c.id).at); view.scale = Math.max(view.scale, 3 * view.ratio); hold(); }

  // --- Orders

  function choose(id, isMore) {
    if (!isMore) { const isOnly = chosen.size === 1 && chosen.has(id); chosen.clear(); if (isOnly && id != null) { look(war.corps[id]); } }
    if (id != null) { if (isMore && chosen.has(id)) chosen.delete(id); else chosen.add(id); Sound.play("select"); }
    draw();
  }
  async function send(...parts) { if (await Main.order(...parts)) { Sound.play("order"); return true; } return false; }
  function needs() { if (!chosen.size) Main.refuse("Choose a battalion first."); return chosen.size > 0; }
  const array = formation => needs() && send("array", formation, list()), stance = will => needs() && send("stance", will, list());
  async function inspire(c) { await Main.order("inspire", c.id); }
  async function tempo(pace) { if (Realm.state.speed !== 1) await Main.order("speed", 1); Main.order("tempo", pace); }

  /** The right button: an enemy below the mouse is a target, and all other places are a way. */
  function direct(sx, sy) {
    if (!needs()) return;
    const id = WarPlay.pick(sx * view.ratio, sy * view.ratio), foe = id != null && war.corps[id].side === 1 ? id : null, [x, y] = WarPlay.toField(sx * view.ratio, sy * view.ratio);
    if (!war.isBegun) { place([...chosen], x, y); return; }
    if (foe != null) send("storm", foe, list()); else send("drive", x.toFixed(1), y.toFixed(1), list());
    marks.push({ x: foe != null ? WarPlay.corps.get(foe).at[0] : x, y: foe != null ? WarPlay.corps.get(foe).at[1] : y, isFoe: foe != null, at: performance.now() });
  }
  /** Before the battle the player moves the battalions with the mouse. */
  function place(ids, x, y) {
    const sorted = ids.map(id => war.corps[id]).sort((one, two) => one.place[1] - two.place[1]);
    sorted.forEach((c, i) => Main.order("deploy", c.id, x.toFixed(1), (y + (i - (sorted.length - 1) / 2) * PLACES).toFixed(1)));
    Sound.play("order");
  }

  // --- Mouse and keys

  function down(e) {
    canvas.focus({ preventScroll: true }); canvas.setPointerCapture(e.pointerId);
    const at = { x: e.clientX, y: e.clientY, startX: e.clientX, startY: e.clientY };
    if (e.button === 1) { e.preventDefault(); drag = { type: "pan", ...at }; return; }
    if (e.button === 2 || e.ctrlKey) { drag = { type: "order", ...at }; return; }
    if (e.button !== 0) return;
    const id = WarPlay.pick(e.clientX * view.ratio, e.clientY * view.ratio), isOwn = id != null && war.corps[id].side === 0;
    if (isOwn && !war.isBegun && !chosen.has(id) && !e.shiftKey) choose(id);
    drag = { type: isOwn && !war.isBegun ? "place" : "box", id, isOwn, ...at };
  }
  function move(e) {
    hovered = WarPlay.pick(e.clientX * view.ratio, e.clientY * view.ratio);
    if (!drag) return;
    drag.isFar ||= Math.hypot(e.clientX - drag.startX, e.clientY - drag.startY) > DRAG;
    if (drag.type === "order" && drag.isFar) drag.type = "pan";
    if (drag.type === "pan") pan(drag.x - e.clientX, drag.y - e.clientY);
    drag.x = e.clientX; drag.y = e.clientY;
  }
  function up(e) {
    const last = drag; drag = null;
    if (!last) return;
    if (last.type === "order") direct(last.startX, last.startY);
    if (last.type === "place" && last.isFar) place([...chosen], ...WarPlay.toField(last.x * view.ratio, last.y * view.ratio));
    else if ((last.type === "box" || last.type === "place") && !last.isFar) { if (last.isOwn) { if (last.type === "box" || e.shiftKey) choose(last.id, e.shiftKey); } else if (!e.shiftKey) choose(null); }
    else if (last.type === "box") {
      const [x0, x1] = [last.startX, last.x].sort((a, b) => a - b), [y0, y1] = [last.startY, last.y].sort((a, b) => a - b); if (!e.shiftKey) chosen.clear();
      for (const b of WarPlay.blocks.values()) if (b.corps.side === 0 && b.state < 4) { const [x, y] = WarPlay.toScreen(b.x, b.y).map(v => v / view.ratio); if (x >= x0 && x <= x1 && y >= y0 && y <= y1) chosen.add(b.corps.id); }
      if (chosen.size) Sound.play("select"); draw();
    }
  }
  function wheel(e) {
    e.preventDefault();
    const isWheel = e.deltaMode !== 0 || e.deltaX === 0 && Math.abs(e.wheelDeltaY) >= 120 && Math.abs(e.wheelDeltaY) % 120 === 0;
    if (e.ctrlKey) zoom(Math.exp(-e.deltaY / 90), e.clientX, e.clientY); else if (isWheel) zoom(e.deltaY < 0 ? 1.18 : 1 / 1.18, e.clientX, e.clientY); else pan(e.deltaX, e.deltaY);
  }
  const FORMATIONS = { q: "LINE", w: "WEDGE", e: "SHIELDS" };
  function key(e) {
    const name = e.key.toLowerCase(), digit = Number(/^Digit([1-9])$/.exec(e.code)?.[1]);
    if (e.metaKey || e.ctrlKey || e.altKey) return;
    if (e.key.startsWith("Arrow")) { keys.add(e.key); e.preventDefault(); return; }
    if (e.key === "Escape") { if (chosen.size) choose(null); else close(); return; }
    if (e.key === "+" || e.key === "=") zoom(1.18, innerWidth / 2, innerHeight / 2); else if (e.key === "-") zoom(1 / 1.18, innerWidth / 2, innerHeight / 2);
    else if (e.repeat) return;
    else if (digit && digit <= own().length) choose(own()[digit - 1].id, e.shiftKey);
    else if (name === "a") { for (const c of own()) if (c.standing) chosen.add(c.id); draw(); }
    else if (name === "p" && war.isBegun) tempo(war.pace ? 0 : 1);
    else if (name === "k") Sound.toggle();
    else if (FORMATIONS[name]) array(FORMATIONS[name]);
    else if (name === "h") stance("HOLD"); else if (name === "f") stance("AUTO");
    else if (name === "r") for (const id of chosen) if (war.corps[id].hero) inspire(war.corps[id]);
  }
  addEventListener("keyup", e => keys.delete(e.key)); addEventListener("blur", () => keys.clear());

  // --- The bars around the field

  const PACES = [[0, "Pause"], [1, "1×"], [2, "2×"], [4, "4×"]];
  function draw() {
    if (!Warfield.isOpen || !war) return;
    const [mine, others] = [0, 1].map(side => war.corps.filter(c => c.side === side).reduce((sum, c) => sum + c.standing, 0)), foe = war.owner;
    patch(box, h("canvas", { key: "field", id: "field", tabindex: "0", "aria-label": "Battlefield" }),
      h("div", { key: "top", class: "wartop" },
        h("div", { class: "force" }, Persona.badge(0), h("b", {}, number(mine))),
        h("div", { class: "tug", title: `${number(mine)} against ${number(others)}` }, h("i", { fill: `${mine / Math.max(1, mine + others) * 100}%`, ink: foe < 0 ? "#8c3a2c" : colourOf(foe) })),
        h("div", { class: "force foe" }, h("b", {}, number(others)), h("span", {}, war.foe), foe < 0 ? pic(`sign:war${war.menace}`) : Persona.badge(foe)),
        war.isBegun && war.winner < 0 && h("div", { class: "speeds", role: "group", "aria-label": "Speed of the battle" }, PACES.map(([pace, label]) => h("button", { "aria-pressed": String(war.pace === pace), onclick: () => tempo(pace) }, label))),
        war.isBegun && war.winner < 0 && h("span", { class: "time" }, clock(war.left)),
        !war.end && (war.winner < 0) && h("button", { class: "plain leave", onclick: leave }, !war.isBegun ? "Go home" : isLeaving ? Conquest.defended(war) != null ? `Give up ${Realm.rules.names[Conquest.defended(war)]}?` : "Give up this battle?" : "Retreat"),
        h("button", { class: "plain close", onclick: close }, "To the town")),
      !war.isBegun && h("div", { key: "begin", class: "begin" }, h("p", {}, Conquest.defended(war) != null && h("b", {}, `Defend ${Realm.rules.names[Conquest.defended(war)]}. `), "Drag your battalions to their places"), h("button", { class: "main", onclick: () => Main.order("begin") }, "Begin the battle")),
      war.end ? result(war.end) : h("div", { key: "low", class: "warlow" }, h("ol", { class: "corps", "aria-label": "Your battalions" }, own().map(card)), orders()));
    if (canvas !== box.firstChild) bind(box.firstChild);
  }
  function bind(element) {
    canvas = element; g = canvas.getContext("2d", { alpha: false });
    Object.assign(canvas, { onpointerdown: down, onpointermove: move, onpointerup: up, onpointercancel: () => { drag = null; }, onpointerleave: () => { hovered = null; } });
    canvas.addEventListener("wheel", wheel, { passive: false }); resize();
  }

  const heartOf = c => WarPlay.corps.get(c.id)?.heart ?? 1;
  function card(c, i) {
    const power = c.hero && Realm.rules.heroes[c.hero].power, wait = c.featLeft / Realm.rules.war.rest, state = !c.standing ? c.men > c.start * .05 ? "Ran away" : "Defeated" : null;
    return h("li", { key: c.id, class: state ? "out" : null },
      h("button", { class: "unit", "aria-pressed": String(chosen.has(c.id)), disabled: Boolean(state), title: `${nameOf(c)} (${i + 1})`, onclick: e => choose(c.id, e.shiftKey) }, pic(faceOf(c)), pic(`sign:arm${c.arm}`, { class: "arm" }),
        h("span", {}, h("b", {}, state ?? number(c.standing)), Panel.meter(c.standing / c.start), Panel.meter(heartOf(c), true))),
      power && !state && war.isBegun && h("button", { class: `feat ${c.canInspire ? "able" : ""}`, disabled: !c.canInspire, fill: `${wait * 100}%`, title: `${power.label}: ${Realm.rules.war.feats[power.id]}`, onclick: () => inspire(c) }, pic(`sign:p${power.id}`)));
  }

  function orders() {
    const group = own().filter(c => chosen.has(c.id)), all = (name, value) => group.length > 0 && group.every(c => c[name] === value), button = (sign, label, text, isOn, act) => h("button", { key: sign, title: text ? `${label}: ${text}` : label, "aria-label": label.replace(/ \(.\)$/, ""), "aria-pressed": String(isOn), disabled: !group.length, onclick: act }, pic(`sign:${sign}`));
    return h("div", { class: "commands", role: "toolbar", "aria-label": "Orders" },
      Realm.rules.war.formations.map((f, i) => button(`form${f.id}`, `${f.label} (${"QWE"[i]})`, f.text, all("formation", f.id), () => array(f.id))),
      war.isBegun && [button("hold", "Hold this place (H)", null, all("will", "HOLD"), () => stance("HOLD")), button("free", "Decide yourselves (F)", null, all("will", "AUTO"), () => stance("AUTO"))]);
  }

  function result(end) {
    const glory = Realm.rules.war.glories[Realm.state.host.glory], goods = end.loot.map((n, i) => [n, `stuff:${i}`]).concat([[end.gems, "sign:gem"], [end.chests, "sign:chest"], [end.royals, "sign:royal"]]).filter(([n]) => n > 0);
    return h("div", { key: "end", class: `warend ${end.isWon ? "triumph" : "beaten"}` }, h("div", {},
      pic(end.isWon ? `sign:glory${Realm.state.host.glory}` : "sign:warLost"), h("h1", {}, end.isWon ? "Victory" : end.isRetreat ? "You left the field" : "Defeat"), end.isNewGlory && h("h2", {}, glory.label),
      h("dl", {}, h("dt", {}, "Enemies defeated"), h("dd", {}, number(end.beaten)), h("dt", {}, "Soldiers lost"), h("dd", {}, number(end.fallen)), end.saved > 0 && [h("dt", {}, "Wounded who come home"), h("dd", {}, number(end.saved))]),
      goods.length > 0 && h("ul", { class: "loot" }, goods.map(([n, name]) => h("li", {}, pic(name), number(n)))),
      Conquest.outcome(war.number), h("button", { class: "main", onclick: () => Main.order("withdraw") }, "Go home")));
  }

  // --- Each frame

  function frame(now) {
    if (!Warfield.isOpen) return;
    requestAnimationFrame(frame);
    if (!war || shown !== war.number) return;
    const seconds = Math.min(.1, (now - before) / 1000); before = now; resize();
    if (keys.size) pan((keys.has("ArrowRight") - keys.has("ArrowLeft")) * 800 * seconds, (keys.has("ArrowDown") - keys.has("ArrowUp")) * 800 * seconds);
    if (view.scale < least()) view.scale = least(); hold();
    WarPlay.advance(seconds); WarPlay.draw(g, view, chosen, hovered);
    if (!war.isBegun) zone(); goals(now); plates(); selection(); din(now);
    canvas.style.cursor = hovered == null ? "" : war.corps[hovered].side ? chosen.size ? "crosshair" : "" : "pointer";
  }
  /** A large battle makes noise all the time. */
  function din(now) {
    if (now < roarAt || !isFight() || !war.pace) return;
    roarAt = now + 1700; const count = WarPlay.fighting; if (count) Sound.hit("din", Math.min(1, .25 + count / 90));
    if (war.corps.some(c => c.will === "GO" || c.will === "STORM" || c.will === "AUTO")) Sound.hit("tramp", .5);
  }

  function zone() {
    const [first, last, edge] = Realm.rules.war.zone, high = Realm.rules.war.field[1], corners = []; for (let i = 0; i <= 20; i++) corners.push([last + 90, edge - 90 + i / 20 * (high - 2 * edge + 180)]); corners.push([first - 80, high - edge + 90], [first - 80, edge - 90]);
    g.beginPath(); corners.forEach(([x, y], i) => { const at = WarPlay.toScreen(x, y); i ? g.lineTo(...at) : g.moveTo(...at); }); g.closePath(); g.fillStyle = "rgb(80 140 230 / .13)"; g.fill(); g.setLineDash([9 * view.ratio, 7 * view.ratio]); g.strokeStyle = "rgb(210 228 255 / .75)"; g.lineWidth = 1.5 * view.ratio; g.stroke(); g.setLineDash([]);
    if (drag?.type === "place" && drag.isFar) { const r = 58 * view.scale; g.beginPath(); g.ellipse(drag.x * view.ratio, drag.y * view.ratio, r, r * .75, 0, 0, 7); g.fillStyle = "rgb(255 240 170 / .3)"; g.fill(); g.strokeStyle = "#ffe9a4"; g.stroke(); }
  }
  /** Where the chosen battalions go, and the place of the last order. */
  function goals(now) {
    const k = view.ratio;
    for (const c of own()) {
      if (!chosen.has(c.id) || !war.isBegun || !c.standing || c.will === "HOLD") continue;
      const prey = c.prey >= 0 ? WarPlay.corps.get(c.prey).at : c.will === "GO" ? c.goal : null; if (!prey) continue;
      const [x, y] = WarPlay.toScreen(...WarPlay.corps.get(c.id).at), [tx, ty] = WarPlay.toScreen(...prey), colour = c.prey >= 0 ? "rgb(255 130 90 / .9)" : "rgb(190 235 140 / .9)", turn = Math.atan2(ty - y, tx - x);
      if (Math.hypot(tx - x, ty - y) < 30 * k) continue;
      g.strokeStyle = colour; g.lineWidth = 2.5 * k; g.setLineDash([10 * k, 8 * k]); g.beginPath(); g.moveTo(x, y); g.lineTo(tx, ty); g.stroke(); g.setLineDash([]);
      g.fillStyle = colour; g.beginPath(); for (const [d, a] of [[0, 0], [16, 2.7], [16, -2.7]]) g.lineTo(tx + Math.cos(turn + a) * d * k, ty + Math.sin(turn + a) * d * k); g.fill();
    }
    marks = marks.filter(m => now - m.at < 700);
    for (const m of marks) { const t = (now - m.at) / 700, [x, y] = WarPlay.toScreen(m.x, m.y); g.strokeStyle = m.isFoe ? `rgb(255 110 80 / ${1 - t})` : `rgb(190 245 140 / ${1 - t})`; g.lineWidth = 3 * k; g.beginPath(); g.ellipse(x, y, (8 + t * 30) * k, (5 + t * 18) * k, 0, 0, 7); g.stroke(); }
  }
  function selection() {
    if (drag?.type !== "box" || !drag.isFar) return;
    const k = view.ratio; g.fillStyle = "rgb(244 234 208 / .12)"; g.strokeStyle = "#f4ead0"; g.lineWidth = k; g.beginPath(); g.rect(drag.startX * k, drag.startY * k, (drag.x - drag.startX) * k, (drag.y - drag.startY) * k); g.fill(); g.stroke();
  }

  function signOf(name) { if (!signs.has(name)) { const small = document.createElement("canvas"); Pictures.paint(small, name); signs.set(name, small); } return signs.get(name); }
  /** The places of the flags, from the front to the back. No flag hides another one. */
  function spread(k) {
    const list = [];
    for (const c of WarPlay.corps.values()) if (c.standing) { const [x, y] = WarPlay.toScreen(...c.at); list.push({ c, x, y, top: Math.max(60 * k, y - 34 * view.scale - 46 * k) }); }
    list.sort((one, two) => two.top - one.top);
    list.forEach((one, i) => { for (let again = true; again;) { again = false; for (const other of list.slice(0, i)) if (Math.abs(other.x - one.x) < 106 * k && Math.abs(other.top - one.top) < 32 * k && other.top - 34 * k > 50 * k) { one.top = other.top - 34 * k; again = true; } } });
    return list.reverse();
  }

  /** A flag above each battalion, with its kind, its number and its heart. */
  function plates() {
    const k = view.ratio, near = view.scale > 3.4 * k, group = own().filter(c => chosen.has(c.id));
    if (near) numbers(k);
    for (const { c, x, y, top } of spread(k)) {
      const colour = c.side ? war.owner < 0 ? "#8c3a2c" : colourOf(war.owner) : colourOf(0), text = number(c.standing), wide = 84 * k, high = 30 * k, left = x - wide / 2;
      g.strokeStyle = "#3a2819"; g.lineWidth = 2.4 * k; g.beginPath(); g.moveTo(x, y); g.lineTo(x, top + high); g.stroke();
      const isGood = c.side && group.some(o => against(o, c) > 1.3), isBad = c.side && group.some(o => against(c, o) > 1.3);
      g.fillStyle = "rgb(24 15 9 / .88)"; g.strokeStyle = chosen.has(c.id) ? "#ffe9a4" : colour; g.lineWidth = (chosen.has(c.id) ? 2.6 : 2) * k; g.beginPath(); g.roundRect(left, top, wide, high, 4 * k); g.fill(); g.stroke();
      g.fillStyle = colour; g.fillRect(left + 3 * k, top + 3 * k, 24 * k, 24 * k); g.drawImage(signOf(`sign:arm${c.arm}`), left + 4 * k, top + 4 * k, 22 * k, 22 * k);
      g.fillStyle = "#f4ead0"; g.font = `600 ${14 * k}px "Iowan Old Style", Georgia, serif`; g.textAlign = "left"; g.textBaseline = "alphabetic"; g.fillText(text, left + 31 * k, top + 15 * k);
      g.fillStyle = "#120b06"; g.fillRect(left + 31 * k, top + 20 * k, 48 * k, 5 * k); g.fillStyle = c.heart > .5 ? "#e0b850" : c.heart > .25 ? "#e08a3a" : "#e0503a"; g.fillRect(left + 31 * k, top + 20 * k, 48 * k * Math.min(1, c.heart), 5 * k);
      if (isGood !== isBad) { const up = isGood ? 1 : -1, cx = left + wide + 11 * k, cy = top + high / 2; g.fillStyle = isGood ? "#8fd45a" : "#ff6a4a"; g.beginPath(); g.moveTo(cx - 7 * k, cy + 5 * k * up); g.lineTo(cx + 7 * k, cy + 5 * k * up); g.lineTo(cx, cy - 7 * k * up); g.fill(); }
      (c.signs ?? []).forEach((name, i) => g.drawImage(signOf(`sign:feat${name}`), left + (i * 20 - 2) * k, top - 20 * k, 19 * k, 19 * k));
    }
  }
  /** From near each block shows how many still stand in it. */
  function numbers(k) {
    g.font = `600 ${11 * k}px system-ui, sans-serif`; g.textAlign = "center"; g.lineWidth = 3 * k; g.strokeStyle = "rgb(20 12 6 / .75)";
    for (const b of WarPlay.blocks.values()) { if (b.state > 3) continue; const [x, y] = WarPlay.toScreen(b.x, b.y), at = y - 10 * view.scale; if (x < 0 || at < 0 || x > view.width || at > view.height) continue; g.strokeText(b.men, x, at); g.fillStyle = b.heart < 30 ? "#ff9a7a" : "#f4ead0"; g.fillText(b.men, x, at); }
  }

  Object.assign(Warfield, { open, close, receive, draw, key });
}
