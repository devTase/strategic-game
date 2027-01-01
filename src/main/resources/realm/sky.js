"use strict";
/* The sky: snow, rain, leaves and the light of the red moon, and the signs for the season and for a siege night. */
const Sky = (() => {
  const $ = id => document.getElementById(id), pic = (name, props) => Panel.picture(name, props);
  /** How much is in the air for each 100,000 pixels of the view. */
  const MANY = { SNOW: 13, RAIN: 13, STORM: 22, SPRING: 1.4, AUTUMN: 1.8 };
  const isCalm = matchMedia("(prefers-reduced-motion: reduce)");
  let drops = [], kind = null, strength = 0, night = 0, flash = 0, nextFlash = 0, before = null;

  /** What falls from the sky now: the weather, or some petals and leaves in a clear sky. */
  function falling() {
    const { weather, id } = Realm.state.season;
    return weather !== "CLEAR" ? weather : MANY[id] ? id : null;
  }
  const drop = (width, height) => ({ x: Math.random() * width, y: Math.random() * height, far: .5 + Math.random() * .5, turn: Math.random() * 6.28, look: Math.random() });

  /** {@code isDeep}: the town in 3D has its own red light, and this canvas above it must stay clear. */
  function draw(g, width, height, now, seconds, camera, ratio, lamps, isDeep = false) {
    g.save(); g.setTransform(ratio, 0, 0, ratio, 0, 0);
    light(g, width, height, seconds, isDeep); if (night > 0) shine(g, lamps, now);
    const wish = isCalm.matches ? null : falling();
    // The old weather goes away before the new one comes.
    strength = Math.max(0, Math.min(1, strength + (kind === wish ? seconds : -seconds) * .7));
    if (strength === 0 && kind !== wish) { kind = wish; drops = []; }
    if (kind) {
      const count = Math.round(MANY[kind] * width * height / 1e5); while (drops.length < count) drops.push(drop(width, height)); drops.length = count;
      fall(g, width, height, now, Realm.state.speed ? seconds : 0, camera);
    }
    g.restore();
  }

  /** Everything here falls in front of the camera, and it moves a little when the map moves. */
  function fall(g, width, height, now, seconds, camera) {
    const [dx, dy] = before ? [(before.x - camera.x) * camera.zoom, (before.y - camera.y) * camera.zoom] : [0, 0]; before = { x: camera.x, y: camera.y };
    const isRain = kind === "RAIN" || kind === "STORM", wind = kind === "STORM" ? -260 : kind === "RAIN" ? -90 : kind === "SNOW" ? -26 : 34, speed = isRain ? 760 : kind === "SNOW" ? 62 : 40;
    const wrap = (v, n) => (v % n + n) % n;
    if (isRain) { g.strokeStyle = `rgb(196 220 236 / ${.34 * strength})`; g.lineWidth = 1; g.beginPath(); }
    for (const d of drops) {
      const sway = isRain ? 0 : Math.sin(now / 900 + d.turn) * 22;
      d.x = wrap(d.x + (wind + sway) * d.far * seconds + dx * d.far, width); d.y = wrap(d.y + speed * d.far * seconds + dy * d.far, height);
      if (isRain) { const long = 15 * d.far; g.moveTo(d.x, d.y); g.lineTo(d.x + wind / speed * long, d.y + long); }
      else if (kind === "SNOW") { g.fillStyle = `rgb(250 252 255 / ${(.45 + d.far * .4) * strength})`; g.beginPath(); g.arc(d.x, d.y, 1 + d.far * d.look * 2.2, 0, 7); g.fill(); }
      else {
        g.fillStyle = kind === "SPRING" ? d.look > .5 ? "#fbd3de" : "#f4b3c6" : d.look > .6 ? "#d9842c" : d.look > .3 ? "#b9502a" : "#e0b040"; g.globalAlpha = strength * .9;
        g.beginPath(); g.ellipse(d.x, d.y, 3 + d.far * 2, (1.2 + d.far) * (.35 + Math.abs(Math.sin(now / 500 + d.turn)) * .65), d.turn + now / 1500, 0, 7); g.fill(); g.globalAlpha = 1;
      }
    }
    if (isRain) g.stroke();
  }

  let glow = null;
  /** Warm light around the houses, a little different each moment. */
  function shine(g, lamps, now) {
    if (!glow) { glow = document.createElement("canvas"); glow.width = glow.height = 128; const c = glow.getContext("2d"), light = c.createRadialGradient(64, 64, 0, 64, 64, 64); light.addColorStop(0, "rgb(255 190 90 / .8)"); light.addColorStop(.35, "rgb(255 140 50 / .34)"); light.addColorStop(1, "rgb(255 110 30 / 0)"); c.fillStyle = light; c.fillRect(0, 0, 128, 128); }
    g.save(); g.globalCompositeOperation = "screen";
    for (const [x, y, r] of lamps) { g.globalAlpha = night * (.5 + Math.sin(now / 170 + x) * .05 + Math.sin(now / 61 + y) * .04); g.drawImage(glow, x - r, y - r * .62, r * 2, r * 1.24); }
    g.restore();
  }

  /** A grey light below clouds, a red one below the red moon, and now and then a flash in a storm. */
  function light(g, width, height, seconds, isDeep) {
    const { weather } = Realm.state.season, isNight = Realm.state.siege.isNight, now = performance.now();
    night = Math.max(0, Math.min(1, night + (isNight ? seconds : -seconds) * .4));
    const grey = weather === "STORM" ? .2 : weather === "RAIN" ? .11 : 0; if (grey) { g.fillStyle = `rgb(34 46 62 / ${grey * (kind === weather ? strength : 0) * (1 - night * .7)})`; g.fillRect(0, 0, width, height); }
    if (night && !isDeep) {
      g.globalCompositeOperation = "multiply"; const red = 1 - night * .1, dark = 1 - night * .44; g.fillStyle = `rgb(${255 * red} ${255 * dark} ${255 * dark})`; g.fillRect(0, 0, width, height); g.globalCompositeOperation = "source-over";
      const edge = g.createRadialGradient(width / 2, height * .42, height * .3, width / 2, height * .42, width * .68); edge.addColorStop(0, "rgb(40 0 10 / 0)"); edge.addColorStop(1, `rgb(30 0 10 / ${.5 * night})`); g.fillStyle = edge; g.fillRect(0, 0, width, height);
    }
    if (weather === "STORM" && !isCalm.matches && Realm.state.speed) {
      if (!nextFlash) nextFlash = now + 5000;
      if (now > nextFlash) { flash = .16; nextFlash = now + 14000 + Math.random() * 16000; setTimeout(() => Sound.hit("thunder", .55 + Math.random() * .4, Math.random() * 2 - 1), 500 + Math.random() * 1400); }
    } else nextFlash = 0;
    if (flash > 0) { g.fillStyle = `rgb(226 234 255 / ${flash})`; g.fillRect(0, 0, width, height); flash -= seconds * .4; }
  }

  let wardAt = -1e9;
  /** Raises the ring of light, or gives it more time. A second click by accident must not cost gems. */
  function protect() { if (performance.now() - wardAt < 1500) return; wardAt = performance.now(); Main.order("ward"); }

  function showWard() {
    const { ward, gems } = Realm.state, box = $("ward"), more = clock(Realm.rules.ward); box.hidden = Boolean(Realm.state.lords[0][2]);
    if (ward.isShelter) { box.className = "on"; patch(box, h("div", { key: "shelter", tabindex: 0, title: "No enemy can attack your town while it is small. If you attack a town, the ring is gone for 10 minutes" }, pic("sign:ward"), h("b", { class: "words" }, `Safe until level ${Realm.rules.levels.safe}`))); return; }
    const cost = [pic("sign:gem"), h("span", {}, ward.gems)], state = `cost ${gems < ward.gems ? "poor" : ""}`;
    box.className = ward.circle ? "on" : ward.gems ? "rest" : "ready";
    patch(box, ward.circle ? [h("div", { key: "on", class: ward.left < 600 ? "late" : null, title: "Enemies cannot come into the ring of light. It breaks if you attack a town" }, pic("sign:ward"), h("b", {}, clock(ward.left))),
        h("button", { key: "more", class: state, title: "More time (0)", onclick: protect }, h("b", {}, `+${more}`), cost)]
      : h("button", { key: "raise", class: ward.gems ? state : null, title: `Ring of light (0). No enemy can come into your town for ${more}`, onclick: protect }, pic("sign:ward"),
        ward.gems ? [h("span", { title: "Free after this time" }, clock(ward.left)), h("span", { class: "pay" }, cost)] : h("b", {}, "Protect the town")));
  }

  let last = null;
  /** The sounds for what changed since the last answer. */
  function receive(s, isStart) {
    const now = { season: s.season.id, isNight: s.siege.isNight, wave: s.siege.wave, isWarded: Boolean(s.ward.circle) };
    if (!isStart && last) {
      if (now.isWarded !== last.isWarded) { wardAt = performance.now(); Sound.play(now.isWarded ? "shield" : "unshield"); }
      if (now.season !== last.season) Sound.play("season");
      if (now.isNight !== last.isNight) Sound.play(now.isNight ? "moon" : "dawn"); else if (now.isNight && now.wave > last.wave) Sound.play("howl");
    }
    last = now;
  }

  function show() {
    showWard();
    const s = Realm.state, { season, siege } = s, rule = Realm.rules.seasons.find(x => x.id === season.id), weather = Realm.rules.weathers[season.weather];
    const prize = season.loot.map((amount, i) => amount > 0 && [pic(`stuff:${i}`), amount]);
    $("season").hidden = Boolean(s.lords[0][2]);
    patch($("season"), h("div", { class: "year", tabindex: 0, title: [`${rule.label} of year ${season.year}`, rule.effect, weather.effect].filter(Boolean).join(". ") }, pic(`sign:${season.id}`), h("b", {}, clock(season.left)), season.weather !== "CLEAR" && pic(`sign:${season.weather}`, { class: "weather" })),
      season.isDone ? h("div", { key: "done", class: "feast done" }, rule.feast, h("span", { class: "tick", "aria-label": "Done" }, "✓"))
        : h("div", { key: "feast", class: "feast" }, h("span", {}, `${rule.feast}: ${rule.task.toLowerCase()}`), h("em", {}, `${season.done.toLocaleString("en-US")}/${season.amount.toLocaleString("en-US")}`), Panel.meter(season.done / season.amount, true), h("span", { class: "pay" }, prize, pic("sign:gem"), season.gems)));
    const isSoon = !siege.isNight && siege.next >= 0 && siege.next <= Realm.rules.siegeWarning, box = $("siege"); box.hidden = !isSoon && !siege.isNight;
    document.body.classList.toggle("besieged", !box.hidden);
    if (box.hidden) return;
    patch(box, pic("sign:moon"), siege.isNight ? h("div", { key: "night" }, h("b", {}, siege.wave ? `Wave ${siege.wave} of ${siege.waves}` : "The horde comes"), h("span", {}, h("span", { title: "Enemies" }, pic("sign:skull"), siege.left), siege.until > 0 && h("span", {}, `next in ${clock(siege.until)}`)),
      h("span", { class: "pips" }, Array.from({ length: siege.waves }, (_, i) => h("i", { class: i < siege.held ? "on" : i < siege.wave ? "now" : null })))) : h("div", { key: "soon" }, h("b", {}, "Red moon"), h("span", {}, clock(siege.next))));
  }

  return { draw, receive, show, protect };
})();
