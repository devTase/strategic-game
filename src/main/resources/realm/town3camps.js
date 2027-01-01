"use strict";
/* The camps with deals for the trade carts, in 3D, and the price above each one. */
{
  const { V, guests, Names, works: { stall } } = Town3, { Things, SIDES, OAK, DARK_OAK } = Town3.parts, WHITE = "#fff3d2";
  const LINEN = [1.35, 1.25, 1.05], GOLD = [1.9, 1.25, .36];

  /** A roof of linen on four poles. */
  function awning(m, x, z, half, deep, high, tone) {
    m.turn(0, x, 0, z); m.dye(...OAK); for (const s of SIDES) for (const e of SIDES) m.beam(V(s * half, -.2, e * deep), V(s * half * .96, high, e * deep), .1); m.beam(V(0, high + .55, -deep - .2), V(0, high + .55, deep + .2), .08);
    for (const s of SIDES) { const low = [V(s * (half + .25), high - .12, deep + .2), V(s * (half + .25), high - .12, -deep - .2)], top = [V(0, high + .6, -deep - .2), V(0, high + .6, deep + .2)], c = s > 0 ? [...low, ...top] : [low[1], low[0], top[1], top[0]]; m.quad(...c, "SMOOTH", { colour: tone, rows: 3, dark: [.8, 1] }).quad(c[1], c[0], c[3], c[2], "SMOOTH", { colour: tone.map(t => t * .5) }); }
    m.turn(0);
  }
  /** A fire with a pot, and the seats around it. */
  function fire(m, x, z) { m.dye(.7); for (let i = 0; i < 8; i++) m.rock(x + Math.sin(i * .785) * .5, .03, z + Math.cos(i * .785) * .5, .15, "STONE"); m.dye(.2, .16, .13); for (let i = 0; i < 4; i++) m.beam(V(x + Math.sin(i * 1.57) * .35, .05, z + Math.cos(i * 1.57) * .35), V(x, .4, z), .1); m.vent(x, .25, z, .42, 1); }
  function crate(m, x, z, size, fill) { m.box(x - size, 0, z - size * .7, x + size, size * .9, z + size * .7, "PLANKS", { colour: [.8, .66, .5] }); m.dye(...fill); for (let i = 0; i < 9; i++) m.rock(x + (m.random() - .5) * size * 1.5, size * .92, z + (m.random() - .5) * size, size * .24, "SMOOTH", 1); }
  const wheel = (m, x, z, r) => { const ring = a => V(x, r + Math.sin(a) * r, z + Math.cos(a) * r); m.dye(...DARK_OAK); for (let i = 0; i < 12; i++) m.beam(ring(i * .5236), ring((i + 1) * .5236), .1, { rough: .02 }); for (let i = 0; i < 4; i++) m.beam(ring(i * .7854), ring(i * .7854 + Math.PI), .06); };

  const FORMS = {
    FARMERS(m) { awning(m, -.8, -.5, 1.3, 1, 2.2, LINEN); m.box(-1.9, .7, -.1, .3, .78, .5, "PLANKS", { colour: [.8, .68, .52] }); for (const x of [-1.8, .2]) m.dye(...OAK).beam(V(x, 0, .2), V(x, .72, .2), .1); [[-1.5, [.62, .1, .05]], [-.8, [.32, .42, .12]], [-.1, [.85, .42, .1]]].forEach(([x, tone]) => Things.basket(m, x, 1.05, tone, .32)); for (const [x, z] of [[1.3, -.6], [1.8, 0], [1.4, .5]]) Things.sack(m, x, z, .36); crate(m, 1.6, 1.4, .42, [.75, .6, .25]); Things.hay(m, 1.9, -1.6, .5); fire(m, .4, 2.1); },
    WOODCUTTERS(m) { Things.logs(m, -1.1, -.3, 3, 4, 8, .2); m.dye(.8, .64, .46).log(1.3, .7, .36, 0, .62, { n: 9 }); m.dye(...OAK).beam(V(1.3, .6, .7), V(1.75, 1.35, .55), .06); m.dye(.5, .5, .52).box(1.1, .6, .64, 1.36, .84, .7, "SMOOTH"); for (let i = 0; i < 14; i++) m.dye(1.1, .9, .6).rock(1.3 + (m.random() - .5) * 1.6, .03, .8 + (m.random() - .5) * 1.4, .07, "PLANKS"); m.dye(...OAK); for (const s of SIDES) m.beam(V(.6 + s * .5, 0, -1.9), V(.6 - s * .5, 1.3, -1.9), .11).beam(V(2.3 + s * .5, 0, -1.9), V(2.3 - s * .5, 1.3, -1.9), .11); m.beam(V(.1, .95, -1.9), V(2.9, .95, -1.9), .3, { skin: "LOGS" }); fire(m, .4, 2.2); },
    STONECUTTERS(m) { for (const [x, y, z, s] of [[-1.6, 0, .2, .5], [-.5, 0, .5, .46], [-1.1, 0, -.9, .5], [-1.2, .95, -.1, .42], [-.2, 0, 1.6, .36]]) m.turn(x * 30, x, y, z).box(-s, 0, -s * .8, s, s * 1.5, s * .8, "STONE", { colour: [1.05, 1.02, .95], dark: [.7, 1] }); m.turn(0); m.dye(...OAK); const top = V(1.5, 3.7, -.2); for (const [x, z] of [[.5, -1], [2.5, -1], [1.5, 1.2]]) m.beam(V(x, -.1, z), top, .14); m.dye(.75, .62, .42).beam(V(1.5, 3.6, -.2), V(1.5, 1.5, -.2), .05); m.box(1.15, .9, -.5, 1.85, 1.5, .1, "STONE", { colour: [1.05, 1.02, .95] }); Things.logs(m, 2.2, 1.8, 1.4, 2, 70, .12); m.dye(.8); for (let i = 0; i < 12; i++) m.rock(-.6 + (m.random() - .5) * 2.6, .02, 1.9 + (m.random() - .5), .09, "STONE"); },
    GOLD_WASHERS(m) { awning(m, -1.2, -.7, 1.1, .9, 2.1, [.95, .8, .55]); m.dye(...OAK); for (const [x, y] of [[.3, .55], [2.5, 1.15]]) for (const s of SIDES) m.beam(V(x, 0, .3 + s * .35), V(x, y, .3 + s * .3), .1); m.beam(V(0, .5, .3), V(2.8, 1.25, .3), .1, { wide: .6, skin: "PLANKS" }); for (const s of SIDES) m.beam(V(0, .66, .3 + s * .3), V(2.8, 1.41, .3 + s * .3), .2, { wide: .05, skin: "PLANKS" }); m.dye(.35, .5, .55).beam(V(.05, .58, .3), V(2.75, 1.33, .3), .04, { wide: .5, skin: "SMOOTH" }); m.dye(...GOLD); for (let i = 0; i < 9; i++) m.rock(.3 + i * .22, .66 + i * .06, .3 + (m.random() - .5) * .3, .045, "SMOOTH"); for (const [x, z] of [[-1.5, .5], [-.8, .7]]) { Things.sack(m, x, z, .32); m.dye(...GOLD).rock(x, .6, z, .14, "SMOOTH", .6); } Things.barrel(m, 2.5, 1.4); crate(m, 1, 1.9, .34, GOLD); fire(m, -.5, 2); },
    PEDDLER(m) { for (const z of [-1, 1]) for (const s of SIDES) wheel(m, s * 1, z, .55); m.dye(...DARK_OAK).beam(V(0, .6, -1.8), V(0, .6, 1.8), .16); m.box(-.95, .75, -1.7, .95, 2.35, 1.5, "PLANKS", { colour: [.52, .3, .22], rows: 2, dark: [.75, 1] }); for (const s of SIDES) m.slope(s, 3.7, [0, 3.1], [1.2, 2.35], "PLANKS", { thick: .08, sag: .04, colour: [.75, .66, .5], flare: .02 }); m.pane(-.3, 1.4, 1.48, .3, 2, 1.53); m.box(.94, 1.25, -1.1, 1.62, 1.32, .7, "PLANKS", { colour: [.85, .7, .5] }); m.dye(.25, .5, .55).rock(1.25, 1.42, -.7, .11, "SMOOTH").dye(.6, .16, .2).rock(1.3, 1.42, -.2, .1, "SMOOTH").dye(.3, .5, .25).rock(1.24, 1.42, .3, .1, "SMOOTH"); stall(m, -2.1, 1.4, [.4, .2, .16], 25); m.dye(...OAK).beam(V(0, .6, 1.6), V(0, .25, 3), .09); Things.barrel(m, 1.5, 1.9, .8); Things.sack(m, 1.6, -1.9); fire(m, -1.9, -1.7); }
  };
  /** Who waits in each camp: the place beside the middle in tiles, the clip and the turn. */
  const PEOPLE = { FARMERS: [[-.5, -.1, "TALK", 1.4], [.5, .35, "STAND", 2.2]], WOODCUTTERS: [[.9, .35, "CHOP", 3.2]], STONECUTTERS: [[-.2, 1, "MINE", -2], [.95, .25, "TALK", 3]], GOLD_WASHERS: [[.5, .6, "SOW", -1.4], [-.7, .55, "STAND", 1.2]], PEDDLER: [[-.75, .1, "TALK", 2], [.95, -.1, "LEAN", 0]] };
  const middle = deal => [deal.x + .5, deal.y + .5];

  guests.still.push(show => { for (const deal of Deals.all()) show.stand(`camp ${deal.stall}`, FORMS[deal.stall], ...middle(deal), { thing: deal, turn: .5 }); });
  guests.moving.push(show => {
    for (const deal of Deals.all()) { const [x, y] = middle(deal); PEOPLE[deal.stall].forEach(([dx, dy, clip, turn], i) => show.person(`${deal.id} ${i}`, "VILLAGER", x + dx, y + dy, { clip, turn, extra: clip === "CHOP" ? War3.WEAR.AXE : clip === "MINE" ? 2 ** 5 : 0 })); }
  });
  /** The good and the amount above each camp. An edge in red tells that enemies are near. */
  function price(g, deal, x, y) {
    g.font = "700 14px system-ui, sans-serif"; g.textAlign = "left"; g.textBaseline = "middle"; const text = g.measureText(deal.amount).width, wide = text + (deal.gems ? 50 : 33), left = x - wide / 2;
    g.fillStyle = "rgb(20 21 24 / .88)"; g.strokeStyle = deal.isDangerous ? "#e0503a" : "#d8b25c"; g.lineWidth = 1.5; g.beginPath(); g.roundRect(left, y - 12, wide, 24, 12); g.fill(); g.stroke();
    g.drawImage(MapView.signOf(`stuff:${Realm.rules.stalls[deal.stall].stuff}`), left + 6, y - 9, 18, 18); g.fillStyle = WHITE; g.fillText(deal.amount, left + 26, y + .6); if (deal.gems) g.drawImage(MapView.signOf("sign:gem"), left + wide - 22, y - 8, 16, 16);
  }
  guests.marks.push((marks, now) => {
    const { g } = marks;
    for (const deal of Deals.all()) { const [x, y] = middle(deal); if (Realm.selection.has(deal.id)) { marks.circle(x, y, 1.35); marks.line("#f0cf62", 1.8); } const at = Names.spotOf(marks, x, y, 4.4); if (at) price(g, deal, at[0], at[1] - 8); }
    for (const id of Realm.selection) { const unit = Realm.units.get(id), goal = unit && Deals.goalOf(unit); if (!goal) continue; marks.trace([[unit.x, unit.y], goal], false); g.setLineDash([6, 6]); g.lineDashOffset = -now / 60; marks.line("rgb(244 234 208 / .7)", 1.6); g.setLineDash([]); }
  });
}
