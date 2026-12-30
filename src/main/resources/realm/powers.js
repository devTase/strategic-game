"use strict";
/* The powers of the heroes: what goes on now, their buttons and their signs. The pictures on the map are in spells.js. */
const Powers = {};
{
  const POLL = 110;
  const NOISE = { HARVEST: "harvest", MEND: "mend", WIND: "gale", SNARE: "snare", WALL: "shields", VOLLEY: "volley", GOLD: "golden", PRAYER: "prayer", FROST: "frost", QUAKE: "tremor", BANNER: "rally", STORM: "lightning" };
  let spells = new Map();

  function receive(s, isStart) {
    const now = performance.now(), next = new Map();
    for (const x of s.spells) {
      const old = spells.get(x.id), [age, most] = x.time;
      if (!old && !isStart && age < 12) MapView.noise(NOISE[x.power], x.x, x.y);
      next.set(x.id, { ...x, most, from: old ? ageOf(old, now) : age, to: age, at: now });
    }
    spells = next;
  }
  const ageOf = (s, now) => s.from + (s.to - s.from) * Math.min(1, (now - s.at) / POLL);
  /** New land in front of the old one moves everything. */
  function stretch(dx, dy) { for (const s of spells.values()) { s.x += dx; s.y += dy; s.hits = s.hits.map((v, i) => v + (i % 2 ? dy : dx)); } }

  // --- The buttons

  const ruleOf = hero => Realm.rules.heroes[hero.id].power, secondsOf = hero => Math.ceil(hero.wait / 10);
  const use = hero => Main.order("power", hero.id);

  /** The power of a hero beside its picture. */
  function button(hero) {
    if (hero.unit <= 0) return null;
    const rule = ruleOf(hero);
    return h("button", { key: `power${hero.id}`, class: `power ${hero.wait ? "resting" : hero.isWorth ? "worth" : ""}`, title: `${rule.label}: ${rule.effect}`, "aria-label": `${rule.label}, ${Realm.rules.heroes[hero.id].label}`, fill: `${hero.wait / rule.rest * 100}%`, onclick: () => use(hero) },
      Panel.picture(`sign:p${rule.id}`), hero.wait > 0 && h("small", {}, secondsOf(hero)));
  }
  /** The powers of the heroes in the selection. */
  function orders(units, put) {
    const slots = [8, 9, 12, 13];
    Realm.state.heroes.filter(x => units.some(u => u.owner === 0 && u.id === x.unit)).slice(0, slots.length).forEach((hero, i) => {
      const rule = ruleOf(hero);
      put(slots[i], { picture: `sign:p${rule.id}`, label: rule.label, text: rule.effect, isWaiting: hero.wait > 0, mark: hero.wait ? secondsOf(hero) : null, act: () => use(hero) });
    });
  }

  Object.assign(Powers, { receive, stretch, button, orders, ageOf, NOISE, all: () => spells });

  // --- The signs, 32 x 32

  const { poly, oval, stroke } = Pictures.pen, pen = Pictures.pen;
  Object.assign(Pictures.SIGNS, {
    pHARVEST() { stroke([[16, 31], [16, 8]], "#c8952c", 2.4); for (let i = 0; i < 4; i++) for (const k of [-1, 1]) { pen.g.save(); pen.g.translate(16 + k * 4.6, 22 - i * 5); pen.g.rotate(k * .6); oval(0, 0, 2.7, 4.8, i % 2 ? "#f0c04a" : "#ffd873"); pen.g.restore(); } oval(16, 4, 2.6, 4.6, "#ffe9a4"); },
    pMEND() { Pictures.SIGNS.great(); poly([[6, 5], [10, 5], [10, 9], [14, 9], [14, 13], [10, 13], [10, 17], [6, 17], [6, 13], [2, 13], [2, 9], [6, 9]], "#8fd45c"); },
    pWIND() { pen.g.lineCap = "round"; for (const [y, x, r, colour] of [[11, 19, 5, "#f2fbf8"], [18, 23, 5, "#bfe3da"], [25, 15, 3.4, "#e2f2ee"]]) { pen.g.strokeStyle = colour; pen.g.lineWidth = 3; pen.g.beginPath(); pen.g.moveTo(3, y); pen.g.lineTo(x, y); pen.g.arc(x, y - r, r, 1.57, -2.4, true); pen.g.stroke(); } },
    pSNARE() { pen.g.beginPath(); pen.g.ellipse(16, 20, 13, 8, 0, 0, 7); pen.g.strokeStyle = "#8a6a42"; pen.g.lineWidth = 3; pen.g.stroke(); for (let i = 0; i < 8; i++) { const a = i * .785 + .2, x = 16 + Math.cos(a) * 13, y = 20 + Math.sin(a) * 8; poly([[x - 2.6, y], [x + 2.6, y], [16 + Math.cos(a) * 8, y - 9]], i % 2 ? "#dfe3e7" : "#aab2ba"); } },
    pWALL() { for (const [x, y, k] of [[8, 13, .72], [24, 13, .72], [16, 16, 1]]) { poly([[x - 9 * k, y - 10 * k], [x + 9 * k, y - 10 * k], [x + 8 * k, y + 4 * k], [x, y + 13 * k], [x - 8 * k, y + 4 * k]], "#3a2819"); poly([[x - 7 * k, y - 8 * k], [x + 7 * k, y - 8 * k], [x + 6 * k, y + 3 * k], [x, y + 10 * k], [x - 6 * k, y + 3 * k]], "#d5dce2"); poly([[x, y - 8 * k], [x + 7 * k, y - 8 * k], [x + 6 * k, y + 3 * k], [x, y + 10 * k]], "#8f9ba6"); } },
    pVOLLEY() { for (const [x, y] of [[8, 25], [17, 29], [26, 24]]) { stroke([[x, y - 3], [x - 5, y - 21]], "#8a6238", 2.2); poly([[x + 1, y + 2], [x - 3.4, y - 4], [x + 2.2, y - 5.4]], "#eef2f5"); stroke([[x - 5, y - 21], [x - 6, y - 24]], "#e0503a", 3.6); } },
    pGOLD() { pen.g.beginPath(); pen.g.moveTo(3, 9); pen.g.bezierCurveTo(14, -3, 32, 6, 28, 27); pen.g.bezierCurveTo(27, 12, 15, 6, 3, 9); pen.g.fillStyle = "#ffe08a"; pen.g.fill(); for (const [x, y] of [[8, 24], [16, 27], [13, 18]]) { oval(x, y, 5, 4.4, "#b07f20"); oval(x, y - 1, 4.4, 3.6, "#f6c454"); } },
    pPRAYER() { for (let i = 0; i < 12; i++) stroke([[16 + Math.cos(i * .524) * 10, 16 + Math.sin(i * .524) * 10], [16 + Math.cos(i * .524) * 14.4, 16 + Math.sin(i * .524) * 14.4]], "#ffe9a4", 2); poly([[13, 7], [19, 7], [19, 13], [25, 13], [25, 19], [19, 19], [19, 25], [13, 25], [13, 19], [7, 19], [7, 13], [13, 13]], "#fff6d8"); },
    pFROST() { poly([[16, 1], [22, 12], [19, 29], [13, 29], [10, 12]], "#a9dcf4"); poly([[16, 1], [22, 12], [16, 14]], "#e6f7ff"); poly([[16, 1], [10, 12], [16, 14]], "#d0eefc"); poly([[6, 12], [10, 20], [9, 30], [3, 30], [2, 20]], "#86c6e6"); poly([[26, 10], [30, 19], [29, 30], [23, 30], [22, 19]], "#6fb4da"); },
    pQUAKE() { poly([[1, 22], [12, 17], [31, 21], [28, 30], [4, 30]], "#8a6a48"); stroke([[17, 17], [13, 22], [18, 25], [14, 30]], "#2a1608", 3); stroke([[17, 17], [13, 22], [18, 25], [14, 30]], "#ff9a3c", 1.2); for (const [x, y, r] of [[7, 12, 3.6], [16, 7, 4.6], [25, 11, 3.8]]) poly([[x - r, y], [x - r * .2, y - r], [x + r, y - r * .3], [x + r * .5, y + r]], "#b9a684"); },
    pBANNER() { stroke([[6, 31], [6, 3]], "#7a5230", 2.8); oval(6, 3, 2.4, 2.4, "#ffe08a"); poly([[7.6, 5], [29, 5], [24, 12.6], [29, 20], [7.6, 20]], "#e2ab35"); poly([[11, 16.6], [11, 9], [14, 12], [17, 7.6], [20, 12], [23, 9], [23, 16.6]], "#fff3cc"); },
    pSTORM() { oval(16, 9, 14, 6, "#8b98a6"); oval(12, 6.6, 7, 5, "#b3bfca"); poly([[17, 10], [8, 21], [14, 21], [10, 31], [23, 18], [17, 18], [22, 10]], "#ffe04a"); }
  });
}
