"use strict";
/* The fight of the player with the boss of his clan. The rules are in the engine: this file has the stage, the people and the sounds. */
const ClanFight = {};
{
  const { W, FLOOR } = Behemoths, pic = (name, props) => Panel.picture(name, props), number = n => n.toLocaleString("en-US");
  const TICK = 100, SIGN = 900, RING = [440, 104];
  /** What the player hears when a boss lifts itself, and when its blow lands. */
  const NOISE = { BARROWBACK: ["heave", "quake"], MIREMAW: ["gurgle", "surge"], CINDERMOTH: ["flutter", "inferno"] };
  let last = 0, g, hits = new Map(), places = new Map(), landAt = 0, landed = { at: -1e9 }, heard = null, before = 0, shown = 0, kept = null;

  const fight = () => Realm.state?.clan?.fight, isBlocking = f => f.guard > 0;

  /** What the page does with a new answer of the server. */
  function receive(f, isStart) {
    if (kept != null && (!f || f.isOver)) { const speed = kept; kept = null; Main.order("speed", speed); }
    if (!f) { last = isStart ? 0 : last; heard = null; return; }
    const now = performance.now(), speed = Math.max(.25, Realm.state.speed), tick = Realm.state.tick;
    if (f.number !== last) { last = f.number; hits = new Map(); places = new Map(); landed = { at: -1e9 }; heard = null; shown = f.damage; }
    landAt = f.lift ? now + f.lift * TICK / speed : 0;
    for (const [at, from, to, amount, isGreat, isBlocked] of f.hits) {
      const key = `${at} ${from} ${to}`; if (hits.has(key) || at > tick) continue;
      hits.set(key, { from, to, amount, isGreat, isBlocked, at: now });
      if (from === 0 && now - landed.at > 300) land(f, now, isBlocked);
      else if (from !== 0 && Council.isOpen) Sound.hit(isGreat ? "great" : (f.people.find(p => p[0] === from)?.[5] ?? 0) > 0 ? "arrow" : "clash", isGreat ? .8 : .34, .2);
    }
    for (const [key, hit] of hits) if (now - hit.at > 1500) hits.delete(key);
    listen(f);
  }
  function land(f, now, isBlocked) {
    landed = { at: now, isBlocked, arm: f.hitsLeft };
    if (Council.isOpen) { Sound.play(NOISE[f.boss][1]); if (isBlocked) Sound.play("block"); }
  }
  function listen(f) {
    const sign = { lift: f.lift > 0, full: f.fury >= 100, open: f.open > 0, over: f.isOver, start: f.start === 0 };
    if (heard && Council.isOpen) {
      if (sign.lift && !heard.lift) Sound.play(NOISE[f.boss][0]);
      if (sign.full && !heard.full) Sound.play("full");
      if (sign.open && !heard.open) Sound.play("opening");
      if (sign.start && !heard.start) Sound.play("warhorn");
      if (sign.over && !heard.over && f.health > 0) Sound.play(f.isStanding ? "cheer" : "defeat");
    }
    heard = sign;
  }

  /** The player needs his eyes and his fingers, so the fight has normal speed. */
  async function start(...parts) {
    const speed = Realm.state.speed;
    if (!await Main.order("clan", ...parts) || speed === 1) return;
    await Main.order("speed", 1); kept = speed;
  }
  const smite = () => Main.order("clan", "smite"), brace = () => Main.order("clan", "brace");
  function key(e) {
    const f = fight(); if (e.repeat || !f || f.isOver || f.start > 0) return;
    if (e.code === "Digit1") smite();
    else if (e.code === "Digit2" || e.code === "Space") { e.preventDefault(); brace(); }
  }

  // --- The window

  function draw(leave) {
    const f = fight(), rule = Clan.rules.bosses[f.boss], isOn = !f.isOver && f.start === 0, canSmite = isOn && f.fury >= 100 && !f.dazed;
    return h("div", { key: "fight", class: "book delve ring clanfight" },
      h("header", {}, h("h1", {}, rule.label), h("span", { class: "time" }, f.isOver ? null : clock(f.left)), h("button", { class: "plain close", onclick: Council.close }, "Close")),
      h("div", { class: "track health", "aria-label": "Health of the boss" }, h("i", { fill: `${Math.max(0, f.health - (f.isOver ? 0 : f.damage)) / f.most * 100}%` })),
      h("div", { class: "stage" }, h("canvas", { id: "giant", "aria-label": "The fight" }), f.isOver && result(f)),
      h("div", { class: "line", key: "line" }, !f.isOver && [
        h("button", { class: `main ${canSmite ? "calls" : ""}`, disabled: !canSmite, title: "Best while the boss is open", onclick: smite }, pic("sign:great"), "Great blow", h("kbd", {}, "1")),
        h("div", { class: `track fury ${f.fury >= 100 ? "full" : ""}`, "aria-label": "Fury" }, h("i", { fill: `${f.fury}%` })),
        h("button", { class: f.isSure ? "danger" : null, disabled: !isOn || f.tired > 0, title: "Lift the shields a moment before the blow lands", onclick: brace }, pic("sign:armour"), "Shields", h("kbd", {}, "2")),
        h("button", { title: "The damage until now counts", onclick: leave }, "Go home")]));
  }
  const result = f => h("div", { class: "won over", key: "won" }, h("b", {}, `${number(f.dealt)} damage`), h("p", {}, h("span", {}, pic("sign:armour"), `${f.blocks} of ${f.blows} blows stopped`)), h("button", { class: "main", onclick: () => Main.order("clan", "retreat") }, "Go home"));

  // --- The people

  function stand(f, seconds) {
    f.people.forEach((p, i) => {
      const row = Math.floor(i / 4), at = i % 4, isFew = f.people.length <= 4, x = (isFew ? 318 - at * 74 : 338 - row * 92 - at * 13) - (f.start > 0 ? 40 : 0), y = FLOOR + 34 + (isFew ? [34, 66, 12, 48][at] : at * 24);
      const old = places.get(p[0]); if (!old) places.set(p[0], { x: x - 320, y }); else { const t = Math.min(1, seconds * 4); old.x += (x - old.x) * t; old.y += (y - old.y) * t; }
    });
  }
  function person(f, p, now) {
    const [id, kind, hp, most, hero, reach] = p, at = places.get(id), k = (f.people.length <= 4 ? 2.5 : 1.75) * (.86 + (at.y - FLOOR) / 160 * .24), isDown = hp <= 0 || f.dazed > 0;
    const blow = [...hits.values()].filter(x => x.from === id && now - x.at < 420).at(-1), t = blow ? (now - blow.at) / 420 : null, lunge = t == null || reach > 0 ? 0 : Math.sin(t * 3.14) * (blow.isGreat ? 90 : 26), tall = (hero ? 36 : Figures.BODIES[kind]?.tall ?? (Figures.RIDERS.has(kind) ? 42 : 29)) * k;
    g.save(); g.translate(at.x + lunge, at.y); g.beginPath(); g.ellipse(0, 0, 11 * k, 3.4 * k, 0, 0, 7); g.fillStyle = "rgb(10 8 6 / .35)"; g.fill();
    if (hp <= 0) g.globalAlpha = .55; if (isDown) g.rotate(-1.35); g.scale(k, k);
    Figures.draw(g, { id: Math.abs(id), kind, hero: hero || undefined, glow: hero && Realm.rules.heroes[hero].rarity, colour: colourOf(0), heading: .3, step: f.start > 0 ? now / 560 % 1 : null, act: t, load: null });
    g.restore();
    if (hp <= 0) return;
    if (isBlocking(f)) shield(at.x + 16 * k, at.y - tall * .36, tall / 48);
    g.fillStyle = "rgb(12 8 4 / .8)"; g.fillRect(at.x - 20, at.y - tall - 9, 40, 6); g.fillStyle = hp / most > .35 ? "#7cc850" : "#e0b03a"; g.fillRect(at.x - 19, at.y - tall - 8, 38 * hp / most, 4);
    if (t != null && t < .7 && reach > 0) { const s = t / .7, x = at.x + (600 - at.x) * s, y = at.y - tall * .6 + (170 - at.y + tall * .6) * s - Math.sin(s * 3.14) * 40; g.beginPath(); g.moveTo(x, y); g.lineTo(x - 17, y + 3 - s * 6); g.strokeStyle = "#f0dfb4"; g.lineWidth = 2.4; g.stroke(); }
  }
  function shield(x, y, k) {
    const own = Realm.state.clan.clan?.banner, [base, light, dark] = Banners.COLOURS[own ? own[2] : 0];
    g.save(); g.translate(x, y); g.scale(k, k); g.beginPath(); g.moveTo(-11, -15); g.lineTo(11, -15); g.quadraticCurveTo(11, 8, 0, 18); g.quadraticCurveTo(-11, 8, -11, -15); g.fillStyle = base; g.fill(); g.lineWidth = 2.6; g.strokeStyle = "#f0cc6a"; g.stroke();
    g.beginPath(); g.moveTo(0, -13); g.lineTo(9, -13); g.quadraticCurveTo(9, 7, 0, 15); g.fillStyle = dark; g.fill(); g.beginPath(); g.arc(0, -2, 4, 0, 7); g.fillStyle = light; g.fill(); g.restore();
  }

  // --- The blow, the ring that tells its time, and the numbers

  const RAYS = { BARROWBACK: ["#d9c79a", "#8a7a4e"], MIREMAW: ["#cfeee2", "#5d9aa0"], CINDERMOTH: ["#ffd07a", "#e2571e"] };
  function blast(f, now) {
    const t = (now - landed.at) / 620; if (t > 1) return;
    const [light, dark] = RAYS[f.boss], much = landed.isBlocked ? .45 : 1, x = 250, y = FLOOR + 70, random = randomOf(Math.round(landed.at));
    g.save(); g.globalAlpha = (1 - t) * much;
    for (const [k, colour] of [[1, dark], [.8, light]]) { g.beginPath(); g.ellipse(x, y, 60 + t * 330 * k, 16 + t * 72 * k, 0, 0, 7); g.lineWidth = 14 * (1 - t) + 1; g.strokeStyle = colour; g.stroke(); }
    for (let i = 0; i < 54; i++) { const a = random() * 6.28, v = 90 + random() * 210, up = 130 + random() * 230; g.beginPath(); g.arc(x + Math.cos(a) * v * t * 1.3, y + Math.sin(a) * v * t * .3 - up * t + 330 * t * t, (2 + random() * 5) * (1 - t * .6), 0, 7); g.fillStyle = i % 3 ? light : dark; g.fill(); }
    g.restore();
    if (t < .16 && !landed.isBlocked) { g.fillStyle = `rgb(255 240 210 / ${(.16 - t) * 3})`; g.fillRect(-20, 0, W + 40, Behemoths.H); }
  }
  /** The outer ring comes to the inner one. The shields must go up while it is gold. */
  function ring(f, now) {
    if (!f.lift || f.isOver) return;
    const rest = landAt - now, isNow = f.isSure && rest < SIGN && rest > -60, total = Clan.rules.bosses[f.boss].lift * TICK, [x, y] = RING, r = 27 + Math.max(0, Math.min(1, rest / total)) * 66, colour = isBlocking(f) ? "#bfe0ff" : isNow ? "#ffd35a" : "#ff6a3c";
    g.save(); g.beginPath(); g.arc(x, y, 27, 0, 7); g.fillStyle = "rgb(16 8 4 / .72)"; g.fill(); g.lineWidth = 4; g.strokeStyle = colour; g.stroke();
    g.beginPath(); g.arc(x, y, r, 0, 7); g.lineWidth = isNow ? 7 : 4; g.stroke(); if (isNow) { g.globalAlpha = .3; g.lineWidth = 16; g.stroke(); g.globalAlpha = 1; }
    shield(x, y - 1, .95); g.restore();
  }
  /** Text with a dark edge, so the player can read it on each picture. */
  function write(text, x, y, { align = "center", font, colour, edge, width }) {
    g.textAlign = align; g.font = font; g.fillStyle = colour; g.strokeStyle = edge; g.lineWidth = width; const said = Words.say(text); g.strokeText(said, x, y); g.fillText(said, x, y);
  }
  /** The damage of each hit goes up and away: on the boss, and on the people of the player. */
  function numbers(f, now) {
    for (const hit of hits.values()) {
      const t = (now - hit.at) / 1000, isOwn = hit.to !== 0, spot = isOwn ? places.get(hit.to) : { x: 610 + (((hit.at | 0) * 13 + hit.from * 37) % 90), y: 190 };
      if (!spot || t > 1.1 || isOwn && hit.isBlocked) continue;
      const y = spot.y - (isOwn ? 92 : 0) - t * 52, size = isOwn ? 19 : hit.isGreat ? 46 : 25, colour = isOwn ? "#ff9a7c" : f.open > 0 || hit.isGreat ? "#ffb43c" : "#fff0c8";
      g.globalAlpha = Math.min(1, 2.2 - t * 2); write(hit.amount, spot.x, y, { font: `700 ${size}px system-ui, sans-serif`, colour, edge: "rgb(30 14 4 / .9)", width: 6 });
    }
    g.globalAlpha = 1;
  }
  /** What the last blow of the boss means for the player. */
  function words(f, now) {
    const isBlocked = now - landed.at < 900 && landed.isBlocked; if (f.isOver || !isBlocked && f.open <= 0) return;
    write(isBlocked ? "Blocked" : "Hit it now", RING[0], 232, { font: "700 34px Palatino, Georgia, serif", colour: isBlocked ? "#bfe0ff" : "#ffe08a", edge: "rgb(20 10 4 / .85)", width: 7 });
  }
  /** All damage until now, and the seconds before the fight. */
  function counters(f) {
    const look = { colour: "#ffe9a0", edge: "rgb(20 10 4 / .8)" };
    shown += (f.damage - shown) * .2; write(number(Math.round(shown)), 18, 40, { ...look, align: "left", font: "700 30px system-ui, sans-serif", width: 6 });
    if (f.start > 0) write(f.start > 8 ? Math.ceil(f.start / 10) : "Fight!", W / 2, 120, { ...look, font: "700 54px Palatino, Georgia, serif", width: 8 });
  }

  const poseOf = (f, now) => {
    const rest = landAt - now, total = Clan.rules.bosses[f.boss].lift * TICK, up = f.lift ? Math.max(0, Math.min(1, 1 - rest / total)) : 0, since = now - landed.at, isHurt = [...hits.values()].some(x => x.isGreat && x.to === 0 && now - x.at < 260);
    const pose = { lift: f.boss === "BARROWBACK" && f.lift ? Math.min(1, up * 1.6, Math.max(0, rest / 130)) : f.lift ? Math.max(.12, up) : 0, open: f.open > 0, hurt: isHurt, gone: f.isOver && f.health <= 0 ? 1 : 0 };
    if (f.boss !== "MIREMAW") return pose;
    if (since < 300) return { ...pose, arms: landed.arm, fallen: landed.arm, fall: 1 - since / 300 };
    return f.lift ? { ...pose, arms: f.hitsLeft, fallen: rest < 300 ? f.hitsLeft - 1 : -1, fall: Math.max(0, Math.min(1, 1 - rest / 300)) } : pose;
  };

  function frame(now) {
    const canvas = document.getElementById("giant"), f = fight(); if (!canvas || !f) return;
    const isStill = matchMedia("(prefers-reduced-motion: reduce)").matches, since = now - landed.at;
    g = Behemoths.paint(canvas, f.boss, poseOf(f, now), now, !isStill && !landed.isBlocked && since < 420 ? Math.sin(now / 13) * 7 * (1 - since / 420) : 0); if (!g) return;
    stand(f, Math.min(.1, (now - before) / 1000)); before = now;
    for (const p of [...f.people].sort((a, b) => places.get(a[0]).y - places.get(b[0]).y)) person(f, p, now);
    blast(f, now); ring(f, now); numbers(f, now); words(f, now); counters(f);
  }

  const V = Voices, { row, brass, crowd } = Sound.parts;
  Object.assign(Sound.SOUNDS, {
    warhorn: (c, o, t) => { V.horn(c, o, t, 38, .1, .5); V.horn(c, o, t, 45, .08, .5); V.horn(c, o, t + .5, 45, .1, 1.2); V.horn(c, o, t + .5, 50, .08, 1.2); V.drum(c, o, t, .24); V.drum(c, o, t + .5, .3); },
    heave: (c, o, t) => { V.growl(c, o, t, { f: 58, len: 1.3, level: .26 }); V.hiss(c, o, t, { f: 180, to: 420, q: 1, len: 1.4, level: .2, rise: 1.1 }); },
    quake: (c, o, t) => { V.tone(c, o, t, { f: 84, to: 30, len: .9, level: .5 }); V.hiss(c, o, t, { f: 260, to: 90, q: .7, len: .9, level: .5, rise: .004 }); for (let i = 0; i < 5; i++) V.hiss(c, o, t + .12 + i * .1, { f: 900 - i * 110, q: 2, len: .1, level: .16 }); },
    gurgle: (c, o, t) => { for (let i = 0; i < 6; i++) V.tone(c, o, t + i * .13, { f: 110 + i % 3 * 40, to: 210 + i * 26, len: .12, level: .14 }); V.growl(c, o, t, { f: 72, len: 1, level: .15 }); },
    surge: (c, o, t) => { V.hiss(c, o, t, { f: 420, to: 1500, q: .7, len: .7, level: .4, rise: .03 }); V.tone(c, o, t, { f: 120, to: 46, len: .4, level: .36 }); V.hiss(c, o, t + .16, { f: 3200, to: 1800, q: 1.2, len: .5, level: .1, rise: .1 }); },
    flutter: (c, o, t) => { for (let i = 0; i < 12; i++) V.hiss(c, o, t + i * .07 * (1 - i * .022), { f: 520 + i * 60, q: 1.3, len: .06, level: .3 + i * .03 }); V.tone(c, o, t, { f: 420, to: 960, type: "triangle", len: 1, level: .1, rise: .7 }); },
    inferno: (c, o, t) => { V.hiss(c, o, t, { f: 320, to: 1900, q: .6, len: 1, level: .42, rise: .02 }); V.tone(c, o, t, { f: 150, to: 44, len: .5, level: .34 }); for (let i = 0; i < 9; i++) V.hiss(c, o, t + .1 + Math.random() * .7, { f: 2600 + Math.random() * 2600, q: 3, len: .03, level: .14 }); },
    opening: (c, o, t) => row(c, o, t, [69, 76], .07, .16, .7),
    giantfall: (c, o, t) => { V.growl(c, o, t, { f: 50, len: 1.8, level: .3 }); Sound.SOUNDS.quake(c, o, t + .9); crowd(c, o, t + 1.2, 3, .2); brass(c, o, t + 1.5, [[[50, 57], .26], [[50, 57], .13], [[54, 62], .26], [[57, 62, 66], .26], [[62, 66, 69, 74], 1.5]]); V.drum(c, o, t + 1.5, .3); V.drum(c, o, t + 2.4, .34); },
    clanlevel: (c, o, t) => { brass(c, o, t, [[[57, 62], .18], [[57, 62], .18], [[62, 66, 69], .9]]); V.drum(c, o, t, .24); V.drum(c, o, t + .36, .3); row(c, o, t + .42, [74, 78, 81, 86], .07, .12, 1.3); },
    fellowship: (c, o, t) => { for (const [i, n] of [50, 57, 62, 66].entries()) V.horn(c, o, t + i * .12, n, .05, 1.4 - i * .12); V.drum(c, o, t, .2); row(c, o, t + .5, [69, 74], .12, .1, 1.2); }
  });

  Object.assign(ClanFight, { receive, draw, frame, start, key });
}
