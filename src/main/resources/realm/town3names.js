"use strict";
/* The signs above the town in 3D: names of towns and bosses, levels, ranks of heroes, what comes in, and where something waits. */
{
  const { guests } = Town3, { METRE } = War3, PLATE = "rgb(20 21 24 / .88)", GOLD = "#d8b25c", INK = "rgb(12 13 15 / .85)";
  /** From so many tiles a name of a town, and a sign of a lair, is no longer there. */
  const FAR = 130, GAIN = 1500, SHINE = 2600, HUNT = [1, .7, .2];
  const { sin, hypot } = Math, isBoss = unit => Boolean(Realm.rules.bosses[unit.kind]);

  /** A place in the picture, or null if it is behind the camera, too far away or outside. */
  function spotOf({ lens }, x, y, up = 0, far = FAR) {
    const [cx, cy] = lens.tile(); if (hypot(x - cx, y - cy) > far) return null;
    const [sx, sy] = lens.spot(x, y, up * METRE); return sx < -120 || sy < -60 || sx > lens.width + 120 || sy > lens.height + 80 ? null : [sx, sy];
  }
  function badge(g, picture, x, y, r, edge = GOLD) { g.fillStyle = PLATE; g.strokeStyle = edge; g.lineWidth = r * .1; g.beginPath(); g.arc(x, y, r, 0, 7); g.fill(); g.stroke(); g.drawImage(MapView.signOf(picture), x - r * .74, y - r * .74, r * 1.48, r * 1.48); }
  function words(g, text, x, y, size, colour, wide = 3) { g.font = `600 ${size}px Georgia, serif`; g.textAlign = "center"; g.textBaseline = "alphabetic"; g.lineWidth = wide; g.lineJoin = "round"; g.strokeStyle = INK; g.fillStyle = colour; g.strokeText(text, x, y); g.fillText(text, x, y); }
  /** A plate with a name. {@code sign} paints at its left side. */
  function plate(g, x, y, text, colour, sign, more = 0) {
    g.font = "600 15px Georgia, serif"; g.textAlign = "left"; g.textBaseline = "middle"; const wide = g.measureText(text).width + 34 + more, left = x - wide / 2;
    g.fillStyle = PLATE; g.strokeStyle = colour; g.lineWidth = 1.6; g.beginPath(); g.roundRect(left, y - 13, wide, 26, 4); g.fill(); g.stroke(); sign(left); g.fillStyle = "#f4ead0"; g.fillText(text, left + 26, y + .5); return left + wide;
  }

  // --- Towns and levels

  function towns(marks) {
    const { g } = marks, { size } = Realm.rules.structures.TOWN_CENTER;
    for (const site of Realm.towns) {
      if (!site.owner && !Realm.state.me.name) continue; const medal = marks.medals.find(m => m.site.id === site.id), at = medal ? [medal.x, medal.y - medal.r] : spotOf(marks, site.x + size / 2, site.y + size / 2, 15); if (!at) continue;
      const [x, y] = [at[0], at[1] - 20], pact = Council.townOf(site.owner)?.pact, hasSign = pact && pact !== "WAR", colour = colourOf(site.owner), name = Words.say(`${Realm.rules.names[site.owner]}  ${Realm.state.lords[site.owner][3]}`);
      const end = plate(g, x, y, name, colour, left => { g.fillStyle = colour; g.fillRect(left + 9, y - 5.5, 11, 11); }, hasSign ? 26 : 0); if (!hasSign) continue;
      Conquest.mark(g, MapView.signOf(Conquest.signOf(pact)), pact, end - 27, y - 10, 20, marks.lens.spot(site.x + size / 2, site.y + size / 2, 12 * METRE));
    }
  }
  /** The level at the edge of the medal, and a ring that shows how far the next one is. */
  function levels(marks) {
    const { g } = marks;
    for (const { site, x, y, r, clear } of marks.medals) {
      if (site.owner || !site.level || site.built < 1) continue; g.globalAlpha = clear;
      if (site.rise) { g.lineWidth = r * .2; g.lineCap = "round"; g.strokeStyle = "#f6d272"; g.beginPath(); g.arc(x, y, r * 1.08, -Math.PI / 2, -Math.PI / 2 + Math.PI * 2 * Math.max(0, Math.min(1, 1 - site.rise[0] / site.rise[1]))); g.stroke(); }
      Levels.plaque(g, x + r * .82, y + r * .62, Math.max(6.6, r * .46), site.level, site.structure === "TOWN_CENTER" && Levels.isReady(site));
    }
    g.globalAlpha = 1;
  }
  /** A building that got a new level. */
  function shines(marks, now) { for (const s of Levels.shines()) { const t = (now - s.at) / SHINE, at = spotOf(marks, s.x, s.y, 4 + s.size * 1.5); if (t < 0 || t > 1 || !at) continue; marks.g.globalAlpha = Math.min(1, (1 - t) * 2); words(marks.g, Words.say(`Level ${s.level}`), at[0], at[1] - 46 - t * 40, s.isTown ? 30 : 18, "#ffd873", 4); marks.g.globalAlpha = 1; } }
  guests.moving.push((show, now) => { for (const s of Levels.shines()) { const t = (now - s.at) / SHINE; if (t >= 0 && t < 1) { show.pillar(`level ${s.x} ${s.y}`, { x: s.x, y: s.y, r: s.size * .55, high: (8 + s.size * 5) * METRE, tone: HUNT, part: Math.min(1, t * 8) * (1 - t) }, now); show.aura(`level ${s.x} ${s.y}`, { x: s.x, y: s.y, r: s.size * (.4 + t * .9), tone: HUNT, part: 1 - t }, now); } } });

  // --- People

  /** Bosses have a name and a long bar, and each hero a small medal with the level. */
  function people(marks) {
    const { g, lens, stage } = marks;
    for (const unit of Realm.units.values()) {
      if (!unit.hero && !isBoss(unit)) continue; const at = spotOf(marks, unit.x, unit.y, Town3.hasModel(unit) ? stage.folk.topOf(unit) + .5 : 2.6); if (!at) continue; const [x, y] = at;
      if (isBoss(unit)) { const wide = Realm.rules.bosses[unit.kind].isTitan || unit.kind === "DRAGON" ? 130 : 78; marks.bar(x, y - 8, wide, unit.hp / unit.maxHp); words(g, Words.say(Realm.rules.kinds[unit.kind].label.split(",")[0]), x, y - 14, 13, "#ffd9a8"); continue; }
      g.fillStyle = colourOf(unit.owner); g.strokeStyle = "#f0cc6a"; g.lineWidth = 1.2; g.beginPath(); g.arc(x, y - 9, 7, 0, 7); g.fill(); g.stroke(); g.fillStyle = unit.owner === 2 ? "#21160c" : "#fff"; g.font = "700 9px system-ui, sans-serif"; g.textAlign = "center"; g.textBaseline = "middle"; g.fillText(unit.level, x, y - 8.5);
    }
    Voyage.draw(g, (x, y) => lens.spot(x, y), (x, y) => x > -90 && y > -90, 1);
  }
  /** The way of the lurker that the player selected. */
  function lurker({ lens, g }) { Lurker.air(g, (x, y) => lens.spot(x, y)); }

  // --- What comes in, and what waits

  function gains(marks, now) {
    Realm.gains = Realm.gains.filter(d => now - d.at < GAIN);
    for (const d of Realm.gains) { const t = (now - d.at) / GAIN, at = spotOf(marks, d.x, d.y, 2.4); if (t < 0 || !at) continue; marks.g.globalAlpha = Math.min(1, (1 - t) * 2); words(marks.g, `+${d.gold}`, at[0], at[1] - t * 30, 15, d.ink ?? "#ffd873"); } marks.g.globalAlpha = 1;
  }
  function lairs(marks, now) {
    for (const den of SmallMap.dens()) { const at = Realm.nodes.has(den.id) && spotOf(marks, den.x + .5, den.y + .5, 4.5); if (at) badge(marks.g, "sign:den", at[0], at[1] - 18 + sin(now / 700 + den.id) * 2, 15); }
    for (const [id, kind, x, y] of Realm.state.bosses) { const at = !Realm.units.has(id) && kind !== "GNASH" && spotOf(marks, x, y, 1); if (at) badge(marks.g, "sign:skull", at[0], at[1] - 14 + sin(now / 600 + id) * 2, 17); }
  }
  /** A watch tower of the player without a guard does not shoot. */
  function empty({ medals, g }, now) { for (const { site, x, y, r } of medals) if (!site.owner && site.built === 1 && Realm.rules.structures[site.structure].guards && !site.guards?.length) badge(g, "sign:noguard", x, y - r * 2 - 4 + sin(now / 400) * 2, 12); }

  // --- The hunt for a treasure: a ring to search in, and then a cross to dig

  guests.moving.push((show, now) => {
    const { hunt } = Realm.state; if (!hunt) return; const [cx, cy, r] = hunt.circle;
    if (hunt.spot) show.aura("hunt", { x: hunt.spot[0], y: hunt.spot[1], r: .7 + sin(now / 300) * .04, kind: "CROSS" }, now); else show.aura("hunt", { x: cx, y: cy, r, kind: "DASHES", tone: HUNT, part: .9 }, now);
  });
  function dig(marks) { const { hunt } = Realm.state, at = hunt?.spot && hunt.dug > 0 && spotOf(marks, ...hunt.spot); if (at) marks.bar(at[0], at[1] + 18, 46, hunt.dug); }

  for (const paint of [towns, levels, shines, people, lurker, gains, lairs, empty, dig]) guests.marks.push(paint);
  Object.assign(Town3, { Names: { spotOf, badge, words, plate } });
}
