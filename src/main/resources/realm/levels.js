"use strict";
/* The levels of the buildings and of the town: orders, facts in the panel, signs on the map and the light of a new level. */
const Levels = (() => {
  const SHINE = 1700, FAR = .85;
  let shines = [], heard = 0;

  const rules = () => Realm.rules.levels, ruleOf = site => Realm.rules.structures[site.structure];
  const own = () => [...Realm.sites.values()].filter(s => s.owner === 0 && s.level && s.built === 1);
  const centre = () => own().filter(s => s.structure === "TOWN_CENTER").sort((a, b) => b.level - a.level)[0];
  const limitOf = site => site.structure === "TOWN_CENTER" ? rules().last[Realm.state.age] : Realm.state.level;
  const canRise = site => Boolean(site.next) && !site.rise && site.level < limitOf(site);
  const canPay = price => price.every((p, i) => p <= Realm.state.stock[i]);

  /** What a level of this building gives, as in "+12%". */
  function gain(site, level) {
    const { percent } = ruleOf(site).perk; if (!percent) return `+${level - 1}`;
    return `+${Math.round((level - 1) * percent * 10) / 10}%`;
  }

  /** Why the next level must wait, or null. */
  function needs(site) {
    if (site.rise) return "The builders work on it";
    if (site.level < limitOf(site)) return null;
    return site.structure === "TOWN_CENTER" ? `Advance to the ${Realm.rules.ages[Realm.state.age + 1].label} first` : `Raise the Town Center to level ${site.level + 1} first`;
  }

  /** The orders of a building: its next level, and the next level for all of its kind. */
  function orders(site, put) {
    if (site.owner !== 0 || site.built < 1 || !site.next) return;
    const perk = ruleOf(site).perk;
    put(13, { picture: "sign:level", mark: site.level + 1, label: `Level ${site.level + 1}`, price: site.next, text: `${perk.label}: ${gain(site, site.level + 1)}. Its walls get stronger`, needs: needs(site), act: () => Main.order("improve", site.id) });
    const all = own().filter(s => s.structure === site.structure && canRise(s));
    if (all.length > 1) put(12, { picture: "sign:levels", mark: all.length, label: `Next level for ${all.length} at once`, price: all[0].next.map((_, i) => all.reduce((sum, s) => sum + s.next[i], 0)), isPart: true, act: () => Main.order("improve", all.sort((a, b) => a.level - b.level).map(s => s.id).join(",")) });
  }

  /** The level in the panel, with the work on the next one. */
  function facts(site) {
    if (!site.level || site.built < 1) return null;
    const perk = ruleOf(site).perk, isLast = site.level >= rules().most;
    return h("div", { class: "facts level", key: "level" }, h("h3", {}, h("b", {}, `Level ${site.level}`), site.rise && h("span", {}, clock(site.rise[0]))), site.rise && Panel.meter(1 - site.rise[0] / site.rise[1], true),
      site.owner === 0 && h("p", {}, `${perk.label}: `, h("em", {}, gain(site, site.level)), !isLast && [" → ", h("em", {}, gain(site, site.level + 1))]), Works.fact(site) && h("p", {}, Works.fact(site)));
  }

  /** The level of the town beside its age. */
  function town() {
    const s = Realm.state, main = centre();
    return h("button", { class: `level ${main && canRise(main) && canPay(main.next) ? "ready" : ""}`, key: "level", title: `Level of your town: ${s.level} of ${rules().most}. The level of the Town Center`, onclick: () => { if (main) { Main.choose([main.id]); MapView.look(main.x + 2, main.y + 2); } } }, h("b", {}, s.level), h("span", {}, "Level"));
  }

  /** The light of a building that has a new level. */
  function receive(before) {
    const now = performance.now();
    for (const old of before) {
      const site = Realm.sites.get(old.id); if (!site || site.owner !== 0 || !old.level || site.level <= old.level || old.built < 1 || site.built < 1) continue;
      const isTown = site.structure === "TOWN_CENTER", size = ruleOf(site).size;
      shines.push({ x: site.x + size / 2, y: site.y + size / 2, size, level: site.level, at: now, isTown });
      if (isTown) Sound.play("triumph"); else if (now - heard > 400) { heard = now; MapView.noise("level", site.x, site.y); }
    }
  }
  function stretch(dx, dy) { for (const s of shines) { s.x += dx; s.y += dy; } }

  // --- On the map

  function plaque(g, x, y, r, text, isReady) {
    g.beginPath(); for (let i = 0; i < 6; i++) g.lineTo(x + Math.cos(i * Math.PI / 3 + Math.PI / 6) * r, y + Math.sin(i * Math.PI / 3 + Math.PI / 6) * r); g.closePath();
    g.fillStyle = isReady ? "#3f7d2c" : "rgb(30 19 11 / .92)"; g.strokeStyle = isReady ? "#c9f29a" : "#d8b25c"; g.lineWidth = r * .15; g.lineJoin = "round"; g.fill(); g.stroke();
    g.fillStyle = "#fff3d2"; g.font = `700 ${r * 1.08}px system-ui, sans-serif`; g.textAlign = "center"; g.textBaseline = "middle"; g.fillText(text, x, y + r * .06);
  }

  function draw(g, toPlane, isNear, zoom, now) {
    const main = centre(), k = 1 / Math.max(.8, zoom);
    for (const site of own()) {
      const { size } = ruleOf(site), isTown = site === main, isChosen = Realm.selection.has(site.id); if (!isTown && !isChosen && !site.rise && (zoom < FAR || site.structure === "FARM")) continue;
      const [x, py] = toPlane(site.x + size / 2, site.y + size / 2), y = isTown ? py - 116 : py + (site.structure === "FARM" ? 0 : size * 16 - 3); if (!isNear(x, y, 60)) continue;
      if (site.rise) { const part = Math.max(0, 1 - site.rise[0] / site.rise[1]), wide = size * 15; g.fillStyle = "rgb(18 11 6 / .9)"; g.fillRect(x - wide / 2 - 1, y + 9 * k, wide + 2, 6); g.fillStyle = "#f0c85a"; g.fillRect(x - wide / 2, y + 9 * k + 1, wide * Math.max(0, Math.min(1, part)), 4); }
      const isReady = isTown && canRise(site) && canPay(site.next);
      plaque(g, x, y - (isReady ? Math.abs(Math.sin(now / 420)) * 4 : 0), (isTown ? 13 : 8.4) * k, site.level, isReady);
    }
    shine(g, toPlane, now); Works.draw(g, toPlane);
  }

  function shine(g, toPlane, now) {
    shines = shines.filter(s => now - s.at < SHINE);
    for (const s of shines) {
      const t = Math.max(0, (now - s.at) / SHINE), [x, y] = toPlane(s.x, s.y), wide = s.size * 32, tall = s.size * 42;
      g.save(); g.globalCompositeOperation = "screen"; g.globalAlpha = Math.max(0, 1 - t);
      const light = g.createLinearGradient(0, y + wide / 2, 0, y - tall); light.addColorStop(0, "rgb(255 214 110 / .75)"); light.addColorStop(1, "rgb(255 214 110 / 0)");
      g.fillStyle = light; g.beginPath(); g.moveTo(x - wide, y); g.lineTo(x, y + wide / 2); g.lineTo(x + wide, y); g.lineTo(x + wide * .8, y - tall); g.lineTo(x - wide * .8, y - tall); g.closePath(); g.fill();
      g.strokeStyle = "#ffe6a0"; g.lineWidth = 4 * (1 - t); g.beginPath(); g.ellipse(x, y, wide * (.5 + t), wide * (.25 + t / 2), 0, 0, 7); g.stroke();
      for (let i = 0; i < 16; i++) { const q = (t * 1.5 + i / 16) % 1, a = i * 2.4; g.fillStyle = "#fff2c0"; g.beginPath(); g.arc(x + Math.cos(a) * wide * .8, y + Math.sin(a) * wide * .35 - q * tall, 2.6 * (1 - q), 0, 7); g.fill(); }
      g.restore(); g.save(); g.globalAlpha = Math.min(1, (1 - t) * 2); g.font = `700 ${s.isTown ? 30 : 18}px Georgia, serif`; g.textAlign = "center"; g.lineWidth = 4; g.lineJoin = "round"; g.strokeStyle = "rgb(16 10 6 / .85)"; g.fillStyle = "#ffd873";
      const up = y - tall * .5 - t * 34, text = Words.say(`Level ${s.level}`); g.strokeText(text, x, up); g.fillText(text, x, up); g.restore();
    }
  }

  return { orders, facts, town, receive, stretch, draw, plaque, shines: () => shines, isReady: site => canRise(site) && canPay(site.next) };
})();
