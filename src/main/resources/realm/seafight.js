"use strict";
/* The fight of the ship with a monster of the sea. The rules are in the engine: this file has the stage, the buttons and the signs. */
const SeaFight = { speed: null };
{
  const { W, H, SURFACE } = Leviathans, pic = (name, props) => Panel.picture(name, props), TICK = 100, HELMS = ["FIRE", "BRACE", "TURN"];
  const SHIP = [196, SURFACE + 22], FOE = [652, SURFACE + 18], RING = [424, 82];
  /** The sound of each part of an attack. */
  const NOISE = { PINCHBOTTOM: ["seaclaw"], BURBLEBACK: ["seawhale"], DIMLIGHT: ["sealamp"], HOARBELLY: ["seabreath", "seablock", "seablock"], KETTLEWYRM: ["seawhistle", "sealunge"], YAWN: ["seayawn", "seawide"] };
  const BLOWS = { SHOT: "seashot", BROADSIDE: "seabroadside", STOP: "seastop", HIT: "seahurt", BRACE: null, TURN: null };
  let number = 0, seen = new Map(), sign = null, pressed = { at: -1e9 }, over = null, ended = 0;

  const now = () => Realm.state?.sea?.fight ?? null, isOpen = () => Sea.isOpen && SeaFight.isOn;

  function receive(sea, isStart) {
    const f = sea?.fight ?? null; if (isStart) { ended = f?.end ? f.number : 0; number = 0; over = null; sign = null; }
    SeaFight.isOn = Boolean(f) && !(f.end && ended === f.number);
    if (SeaFight.speed != null && (!f || f.end)) { const speed = SeaFight.speed; SeaFight.speed = null; Main.order("speed", speed); }
    if (!SeaFight.isOn) { sign = null; return; }
    if (f.number !== number) { number = f.number; seen = new Map(); sign = null; over = null; pressed = { at: -1e9 }; }
    const time = performance.now();
    listen(f, time); strikes(f, time);
    if (f.end && !over) { over = { at: time }; if (isOpen()) Sound.play(f.end === "WON" ? "seawon" : f.end === "LOST" ? "defeat" : "seadive"); }
  }
  /** A new part of an attack: when it ends, and its sound. */
  function listen(f, time) {
    const key = f.sign && `${f.attacks} ${f.sign.beat}`, pace = TICK / Math.max(.25, Realm.state.speed);
    if (f.sign && key !== sign?.key && isOpen()) Sound.play(NOISE[f.monster][f.sign.beat]);
    sign = f.sign && { key, beat: f.sign.beat, answer: f.sign.answer, from: key === sign?.key ? sign.from : time, ends: time + f.sign.left * pace, length: f.sign.length * pace };
  }
  function strikes(f, time) {
    for (const [tick, type, amount] of f.blows) {
      const key = `${tick} ${type}`; if (seen.has(key)) continue;
      seen.set(key, { type, amount, at: time, isOpen: f.open > 0 });
      if (BLOWS[type] && isOpen() && !(type === "BROADSIDE" && time - pressed.at < 500)) Sound.play(BLOWS[type]);
    }
  }

  async function start() {
    const speed = Realm.state.speed;
    if (!await Sea.act("engage") || speed === 1) return;
    await Main.order("speed", 1); SeaFight.speed = speed;
  }
  /** The ship moves at once, and the answer of the engine comes a moment later. */
  function press(helm) {
    const f = now(); if (!f || f.end || f.start > 0) return;
    if (!sign && (helm === "FIRE" ? f.reload : f.rest) > 1) return;
    pressed = { helm, at: performance.now() }; Sound.play({ FIRE: f.reload > 0 ? "seashot" : "seabroadside", BRACE: "seabrace", TURN: "seaturn" }[helm]);
    Main.order("sea", "act", helm);
  }
  function key(e) { const i = ["Digit1", "Digit2", "Digit3"].indexOf(e.code); if (i < 0 || e.repeat || !SeaFight.isOn) return false; press(HELMS[i]); return true; }
  function leave() { ended = number; SeaFight.isOn = false; Missions.draw(); }

  // --- The window

  function draw() {
    const f = now(), ship = Realm.state.sea.ship, rule = Sea.rules.monsters[f.monster], isOn = !f.end && f.start === 0, rest = { FIRE: [f.reload, 80], BRACE: [f.rest, 20], TURN: [f.rest, 20] };
    return h("div", { key: "seafight", class: "book delve seafight" },
      h("header", {}, h("h1", {}, rule.label), h("span", { class: "time" }, !f.end && clock(f.left)), h("button", { class: "plain close", onclick: Missions.close }, "Close")),
      h("div", { class: "track health", "aria-label": "Health of the monster" }, h("i", { fill: `${f.health / 10}%` })),
      h("div", { class: "stage" }, h("canvas", { id: "seafight", "aria-label": "The fight" }), f.end && over && performance.now() - over.at > 1800 && result(f)),
      h("div", { class: "line", key: "line" }, !f.end && [HELMS.map((helm, i) => h("button", { key: helm, class: `helm ${helm === "FIRE" ? "main" : ""}`, disabled: !isOn, title: HINTS[helm], onclick: () => press(helm) }, h("i", { class: "rest", fill: `${sign ? 0 : rest[helm][0] / rest[helm][1] * 100}%` }), pic(`sign:sea${helm}`), Sea.rules.helm[helm].label, h("kbd", {}, i + 1))),
        h("div", { class: "track hull", title: "Health of the ship", "aria-label": "Health of the ship" }, h("i", { fill: `${ship?.hull ?? 0}%` }), h("b", {}, pic("sign:seahull"), `${ship?.hull ?? 0}%`))]));
  }
  const HINTS = { FIRE: "All guns at the same time", BRACE: "Everybody holds fast behind the shields", TURN: "The ship turns away" };
  const WORDS = { WON: "The sea is free", LOST: "Not this time", DIVED: "It dives" };
  function result(f) {
    const news = Realm.state.sea.reports.findLast(r => ["WIN", "LOSS", "DIVE"].includes(r.type));
    return h("div", { class: `won over ${f.end}`, key: "over" }, f.end === "WON" && [h("i", { class: "beams" }), pic(`sign:seabeast${f.monster}`)], h("b", {}, WORDS[f.end]), news && h("p", {}, news.text), news?.yields.length > 0 && Sea.loot(news.yields), h("button", { class: "main", onclick: leave }, "To the chart"));
  }

  // --- The stage

  const since = (time, type, life) => { let best = null; for (const blow of seen.values()) if (blow.type === type && time - blow.at < life) best = Math.max(best ?? 0, 1 - (time - blow.at) / life); return best ?? 0; };
  function splash(x, y, t, colour) { for (let i = 0; i < 9; i++) { const a = -2.7 + i * .29; Brush.oval(x + Math.cos(a) * 40 * t, y + Math.sin(a) * 60 * t + 70 * t * t, 5 * (1 - t) + 1, 7 * (1 - t) + 1, colour); } }
  /** Balls fly from the ship to the monster. */
  function shots(time) {
    for (const blow of seen.values()) {
      const t = (time - blow.at) / 420, isGreat = blow.type === "BROADSIDE"; if (t > 1.5 || !isGreat && blow.type !== "SHOT") continue;
      for (let i = 0; i < (isGreat ? 6 : 1); i++) {
        const s = t - i * .05, from = SHIP[0] - 50 + i * 30 + 40, to = FOE[0] - 70 + i * 24, x = from + (to - from) * s, y = SHIP[1] - 24 + (-44 + i % 3 * 26) * s - Math.sin(s * 3.14) * 46;
        if (s > 0 && s < 1) { Brush.oval(x, y, isGreat ? 6 : 4, isGreat ? 6 : 4, "#14171a"); Brush.line([[x - 16, y + 3], [x - 5, y + 1]], "rgb(255 220 160 / .5)", 2.4); } else if (s >= 1 && s < 1.5) Brush.glow(to, SHIP[1] - 68 + i % 3 * 26, 44 * (s - .6), "rgb(255 190 90 / .9)", 2 - s * 1.3);
        if (s > 0 && s < .5) for (let k = 0; k < 2; k++) Brush.oval(from + 14 + k * 9 + s * 20, SHIP[1] - 26 - s * 20, 8 + s * 22, 7 + s * 16, `rgb(240 236 226 / ${.7 - s * 1.4})`);
      }
    }
  }
  /** The ring shows how long the crew has. In the first attacks it shows the button too, and the whistle always. */
  function ringOf(f, time) {
    if (!sign || f.end) return;
    const rest = Brush.clamp((sign.ends - time) / sign.length), isHold = !sign.answer, colour = isHold ? "#ff5a3a" : rest < .35 ? "#ff8a4a" : "#ffd35a", [x, y] = RING, g = Brush.g;
    Brush.oval(x, y, 38, 38, "rgb(14 10 8 / .74)"); Brush.ring(x, y, 42, 42, "rgb(255 255 255 / .2)", 7); g.beginPath(); g.arc(x, y, 42, -1.57, -1.57 + 6.283 * rest); g.strokeStyle = colour; g.lineWidth = 7; g.stroke();
    if (isHold) { icon("FIRE", x, y); Brush.line([[x - 24, y - 24], [x + 24, y + 24]], "#ff5a3a", 7); text("Hold the fire", x, y + 78, "#ffb49a", 24); } else if (f.attacks <= 2) icon(sign.answer, x, y); else text("!", x, y + 16, colour, 46);
  }
  function icon(helm, x, y) { Brush.at(x, y, 1.6, () => { Brush.g.translate(-16, -16); drawSign(helm); }); }
  const pictures = {};
  function drawSign(helm) { if (!pictures[helm]) { pictures[helm] = document.createElement("canvas"); Pictures.paint(pictures[helm], `sign:sea${helm}`); } Brush.g.drawImage(pictures[helm], 0, 0, 32, 32); }
  function text(words, x, y, colour, size) { const g = Brush.g; g.textAlign = "center"; g.font = `700 ${size}px Palatino, Georgia, serif`; g.lineWidth = size / 5; g.strokeStyle = "rgb(16 10 6 / .85)"; g.strokeText(words, x, y); g.fillStyle = colour; g.fillText(words, x, y); }
  /** The damage of a broadside, and what the last answer was worth. */
  function numbers(f, time) {
    for (const blow of seen.values()) {
      const t = (time - blow.at) / 1100; if (t > 1) continue; Brush.g.globalAlpha = Math.min(1, 2.4 - t * 2.4);
      if (blow.type === "BROADSIDE") text(`−${Math.max(1, Math.round(blow.amount / 10))}%`, FOE[0], SURFACE - 120 - t * 46, blow.isOpen ? "#ffb43c" : "#fff0c8", blow.isOpen ? 42 : 30);
      if (blow.type === "STOP" && f.open > 0) text("Stopped", SHIP[0] + 20, SURFACE - 150 - t * 24, "#bfe8ff", 32);
      if (blow.type === "HIT") text(`−${Math.round(blow.amount / 10)}%`, SHIP[0], SURFACE - 140 - t * 34, "#ff8a6a", 38);
    }
    Brush.g.globalAlpha = 1; if (f.start > 0) text(f.start > 10 ? Math.ceil(f.start / 10) : "Fire!", W / 2, 130, "#ffe9a0", 56);
    if (f.open > 0 && !sign && !f.end) text("Fire now", FOE[0], 46, "#ffe08a", 30);
  }
  function crew(f, time, water) {
    const hull = (Realm.state.sea.ship?.hull ?? 30) / 100, press = Brush.clamp(1 - (time - pressed.at) / 700), turn = pressed.helm === "TURN" ? Math.sin(press * 3.14) : 0, hurt = since(time, "HIT", 600), isLost = f.end === "LOST", gone = isLost ? Math.min(1, (time - over.at) / 2600) : 0;
    Brush.g.save(); Brush.g.translate(SHIP[0] - turn * 74 - gone * 420, SHIP[1] + turn * 16 + Math.sin(time / 640) * 4); Brush.g.rotate(Math.sin(time / 760) * .03 - turn * .12 + hurt * Math.sin(time / 30) * .08); Brush.g.scale(1.28 * (isLost && gone > .05 ? -1 : 1) * (1 - turn * .2), 1.28);
    Brush.ship(time, { wind: .6 + turn * .4, fire: Math.max(since(time, "BROADSIDE", 300), pressed.helm === "FIRE" ? press * .6 : 0), guard: pressed.helm === "BRACE" && press > 0, hurt: 1 - hull, lamp: water !== "NEAR_BLUE" }); Brush.g.restore();
    for (const blow of seen.values()) if (blow.type === "HIT" && time - blow.at < 700) splash(SHIP[0] + 30, SHIP[1] - 20, (time - blow.at) / 700, "rgb(225 245 252 / .9)");
  }

  function frame(time) {
    const canvas = document.getElementById("seafight"), f = now(), wide = canvas?.clientWidth; if (!wide || !f) return;
    const scale = wide * Math.min(2, devicePixelRatio || 1) / W, across = Math.round(W * scale), tall = Math.round(H * scale), g = canvas.getContext("2d"), water = Sea.waterOf(); if (canvas.width !== across || canvas.height !== tall) { canvas.width = across; canvas.height = tall; }
    const isStill = matchMedia("(prefers-reduced-motion: reduce)").matches, hurt = since(time, "HIT", 420), kept = Brush.on(g), up = sign ? Brush.clamp((time - sign.from) / (sign.ends - sign.from)) : 0;
    g.setTransform(1, 0, 0, 1, 0, 0); g.drawImage(Leviathans.water(water, scale), 0, 0); g.setTransform(scale, 0, 0, scale, isStill ? 0 : Math.sin(time / 14) * 8 * hurt * scale, 0);
    Leviathans.waves(water, time);
    Brush.at(FOE[0], FOE[1], .98, () => Leviathans.draw(f.monster, { beat: sign?.beat ?? -1, up, open: f.open > 0, hurt: since(time, "BROADSIDE", 380), strike: since(time, "HIT", 380), gone: f.end === "WON" || f.end === "DIVED" ? Math.min(1, (time - over.at) / 1900) : 0 }, time));
    Leviathans.front(water, time, 380, W + 10, SURFACE + 32); crew(f, time, water); Leviathans.front(water, time + 900, -10, 420, SURFACE + 34); shots(time); ringOf(f, time); numbers(f, time); Brush.on(kept);
  }

  Object.assign(SeaFight, { receive, draw, frame, start, key, isOn: false });
}
