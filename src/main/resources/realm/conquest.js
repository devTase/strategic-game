"use strict";
/* The towns that the player broke or rules: their part of the window of the army, the celebration, the banner on the map and the sound. */
const Conquest = {};
{
  const box = document.getElementById("conquest"), pic = (name, props) => Panel.picture(name, props), number = n => n.toLocaleString("en-US");
  const MOST = 100, SHOWN = 6500;
  const now = () => Realm.state?.host.conquest, nameOf = id => Realm.rules.names[id], heroName = id => Realm.rules.heroes[id].label;
  let picking = null, isAsked = null, timer = 0, last = null, news = null;

  const fiefOf = town => now()?.towns.find(t => t.id === town), rules = town => Boolean(fiefOf(town));
  /** The town that this hero governs. */
  const placeOf = hero => now()?.towns.find(t => t.hero === hero)?.id;
  const calls = () => Boolean(now().assault || now().broken.length);
  async function act(sound, ...parts) { picking = isAsked = null; if (await Main.order(...parts)) Sound.play(sound); Army.draw(); }

  // --- The window of the army

  const goods = (list, unit) => h("ul", { class: "loot" }, list.map((n, i) => n > 0 && h("li", {}, pic(`stuff:${i}`), number(n))), unit && h("li", { class: "soft" }, unit));
  /** The resistance as a bar. An enemy without a loss of it has none. */
  const bar = (left, text = "Resistance") => h("div", { class: "resolve", role: "img", "aria-label": `${text} ${left} of ${MOST}`, title: `${text} ${left}/${MOST}` }, h("i", { fill: `${left}%` }));

  function section() {
    const { towns, broken, assault, most, next } = now();
    if (!towns.length && !broken.length && !news) return null;
    return h("section", { key: "conquest", class: "conquest" }, news && verdict(news), assault && attack(assault), broken.map(choice),
      towns.length > 0 && [h("div", { key: "head", class: "line" }, h("h2", {}, "Your towns"), h("span", { class: "soft", title: next ? `One more at level ${next}` : null }, `${towns.length}/${most}`)), h("ul", { key: "towns", class: "fiefs" }, towns.map(fief))]);
  }

  function attack(a) {
    const fief = fiefOf(a.town), guard = fief.hero ? `${heroName(fief.hero)} and the guard` : "The guard alone", who = a.isRebellion ? `${a.name} rebels` : `${a.name} will attack ${nameOf(a.town)}`;
    return h("div", { key: "assault", class: "assault", role: "group", "aria-label": who }, h("div", { class: "threat" }, a.foe < 0 ? pic(`sign:war${a.menace}`) : Persona.badge(a.foe), h("b", {}, who), h("strong", { title: "Time to answer" }, clock(a.left))),
      h("div", { class: "answers" },
        a.soldiers > 0 && h("button", { key: "battle", class: "main", onclick: () => act("horn", "defend", "battle") }, h("b", {}, "Send your battalions"), h("span", {}, `${number(a.soldiers)} enemies`), prize(a.prize)),
        h("button", { key: "guard", class: "guard", onclick: () => act("order", "defend", "guard") }, h("b", {}, guard), h("span", {}, `${a.chance}% to hold the town`))));
  }
  const prize = ([loot, gems, chests, royals, laurels]) => h("span", { class: "loot" }, [...loot.map((n, i) => [n, `stuff:${i}`]), [gems, "sign:gem"], [chests, "sign:chest"], [royals, "sign:royal"], [laurels, "sign:glory1"]].filter(([n]) => n > 0).map(([n, name]) => h("span", {}, pic(name), number(n))));

  function choice(town) {
    const { loot, gifts, towns, most, next } = now(), isFull = towns.length >= most;
    return h("div", { key: `broken${town}`, class: "broken" }, h("div", { class: "threat" }, Persona.badge(town), h("b", {}, `${nameOf(town)} gives up`)),
      h("div", { class: "answers" },
        h("button", { key: "rule", class: isFull ? "guard poor" : "main", onclick: () => act("order", "conquer", town) }, h("b", {}, pic("sign:rule"), "Rule the town"), isFull ? h("span", {}, next ? `One more at level ${next}` : `You rule ${most} towns`) : goods(gifts, "each minute")),
        h("button", { key: "loot", class: "guard", onclick: () => act("chest", "plunder", town) }, h("b", {}, pic("sign:chest"), "Take the loot"), goods(loot))));
  }

  function fief(t) {
    const hero = t.hero, name = nameOf(t.id), isOpen = picking === t.id, isSure = isAsked === t.id;
    return h("li", { key: t.id, class: "fief" },
      h("button", { class: `leader ${hero ? Realm.rules.heroes[hero].rarity : "empty"}`, title: hero ? `${heroName(hero)} governs ${name}` : "Choose a governor", "aria-label": hero ? `${heroName(hero)} governs ${name}` : `Choose a governor for ${name}`, "aria-expanded": String(isOpen), onclick: () => { picking = isOpen ? null : t.id; isAsked = null; Army.draw(); } }, hero ? pic(`hero:${hero}`) : pic("sign:CROWN"), !hero && h("b", { "aria-hidden": "true" }, "+")),
      h("div", { class: "facts" }, h("span", { class: "name" }, Persona.badge(t.id), h("b", {}, name), t.held > 0 && h("small", { title: "Attacks that it held" }, pic("sign:armour"), t.held)), goods(t.gifts, "each minute"), !hero && h("span", { class: "unrest" }, h("small", {}, "Unrest"), bar(t.unrest, "Unrest"))),
      isOpen && governors(t), isOpen && h("div", { class: "do" }, hero && h("button", { class: "plain", onclick: () => act("order", "govern", t.id) }, `Call ${heroName(hero)} back`),
        h("button", { class: "plain free", onclick: () => { if (isSure) act("order", "release", t.id); else { isAsked = t.id; Army.draw(); } } }, isSure ? `Give up ${name}?` : "Set the town free")));
  }

  /** The heroes who can come at once stand first, and the ones with the highest level before the others. */
  function governors(t) {
    const isFree = x => x.unit >= 0 && !x.rest, list = [...Realm.state.heroes].filter(x => x.id !== t.hero).sort((x, y) => isFree(y) - isFree(x) || y.level - x.level);
    const { guard, goods } = Realm.rules.war.governor, stateOf = x => placeOf(x.id) ? "governs" : x.unit < 0 ? "away" : "rests";
    return h("div", { class: "pick" }, list.length === 0 && h("p", { class: "soft" }, "You have no other hero."), list.map(x => {
      const { label, rarity } = Realm.rules.heroes[x.id];
      return h("button", { key: x.id, class: `hero ${rarity} ${isFree(x) ? "" : "busy"}`, title: `${label}: ${x.level * goods}% more goods, ${guard + x.level}% to hold an attack`, "aria-label": `${label}, level ${x.level}`, onclick: () => act("order", "govern", t.id, x.id) },
        pic(`hero:${x.id}`), h("b", {}, x.level), !isFree(x) && h("small", {}, stateOf(x)));
    }));
  }

  /** What a win against this town changes. */
  function promise(town, odds) {
    if (town < 0) return null;
    return now().isGreat && h("small", { class: "breach" }, `−${odds.breach} resistance`);
  }
  const need = town => town >= 0 && !now().isGreat && h("p", { class: "soft" }, "Your army is too small to break the resistance of a town.");

  // --- After a battle

  /** The town for that this war is a defence. */
  const defended = war => now()?.assault?.war === war.number ? now().assault.town : null;
  function outcome(war) {
    const fate = now()?.fate;
    return fate && fate[3] === war ? verdict(fate) : null;
  }
  function verdict(fate) {
    const [, kind, town, , left] = fate, name = nameOf(town);
    const text = { WEAKER: null, BROKEN: `${name} gives up`, FIRM: `Your army was too small to break the resistance of ${name}`, HELD: `${name} stays yours`, LOST: `${name} is free again` }[kind];
    return h("div", { key: "fate", class: `fate ${kind}` }, Persona.badge(town), h("div", {}, text && h("b", {}, text), kind !== "HELD" && kind !== "LOST" && h("span", {}, "Resistance", bar(left), left)));
  }

  // --- The celebration

  function celebrate(town) {
    clearTimeout(timer); const { gifts } = fiefOf(town) ?? {}; box.hidden = false; box.classList.remove("on"); void box.offsetWidth; box.classList.add("on");
    patch(box, h("div", { class: "rays" }), h("div", { class: "drape" }, pic("sign:rule"), h("h1", {}, nameOf(town)), h("p", {}, "is your town"), gifts && goods(gifts, "each minute")), Array.from({ length: 26 }, (_, i) => h("i", { key: `spark${i}`, class: "spark", place: `${(i * 37) % 100} ${-(i * 13) % 30}`, ink: ["#f0cc6a", "#2f6fd0", "#f4ead0"][i % 3] })));
    timer = setTimeout(() => { box.hidden = true; }, SHOWN);
  }

  /** Something occurred without a battle of the player, so the window of the army tells it for some seconds. */
  function announce(fate) {
    news = fate;
    setTimeout(() => { if (news === fate) news = null; }, SHOWN);
    Sound.play(fate[1] === "HELD" ? "cheer" : "defeat");
  }

  function receive(s, isStart) {
    const { fate } = s.host.conquest, hasWar = Boolean(s.host.war);
    if (!isStart && last && fate && fate[0] !== last.fate) {
      const [, verdict, town, war] = fate;
      if (verdict === "RULED") { celebrate(town); Sound.play("conquest"); } else if (!war) announce(fate);
    }
    // The choice comes at once after the battle that broke the town.
    if (!isStart && last?.hasWar && !hasWar && s.host.conquest.broken.length && fate?.[1] === "BROKEN") queueMicrotask(Army.open);
    last = { fate: fate?.[0], hasWar };
  }

  const V = Voices, { row, brass } = Sound.parts;
  Object.assign(Sound.SOUNDS, {
    conquest: (c, o, t) => { for (const [x, level] of [[0, .3], [.18, .16], [.36, .3]]) V.drum(c, o, t + x, level); brass(c, o, t + .5, [[[53, 57, 60], .24], [[53, 57, 60], .24], [[58, 62, 65], .5], [[60, 64, 67, 72], 1.3]]); V.bell(c, o, t + 1.5, { f: 262, len: 3, level: .13 }); V.drum(c, o, t + 1.5, .34); row(c, o, t + 1.8, [72, 76, 79, 84, 88], .09, .07, 1.4); }
  });

  // --- The map

  const COLOURS = { ALLIANCE: "ally", RULED: "rule" };
  const signOf = pact => `sign:${COLOURS[pact] ?? "truce"}`;
  /** The town center of a ruled town has the flags of the player. */
  const flagOf = site => colourOf(site.structure === "TOWN_CENTER" && rules(site.owner) ? 0 : site.owner);

  /** The sign on the plate with the name, and the long banner of the player at the tower of a ruled town. */
  function mark(g, sign, pact, x, y, size, ground) {
    g.drawImage(sign, x, y, size, size); if (pact !== "RULED") return;
    const time = performance.now() / 520, [left, top] = ground, wide = 15, tall = 62, sway = t => Math.sin(time - t * 3.4) * 4 * t, edge = [];
    for (let i = 0; i <= 8; i++) edge.push([sway(i / 8), i / 8 * tall]);
    g.save(); g.translate(left, top); g.lineWidth = 3; g.lineCap = "round"; g.strokeStyle = "#3a2719"; g.beginPath(); g.moveTo(-wide - 4, 0); g.lineTo(wide + 4, 0); g.stroke();
    g.beginPath(); edge.forEach(([a, b]) => g.lineTo(a - wide, b)); g.lineTo(sway(1), tall + 13); [...edge].reverse().forEach(([a, b]) => g.lineTo(a + wide, b)); g.closePath(); g.fillStyle = colourOf(0); g.fill(); g.lineWidth = 2; g.strokeStyle = "#e8c668"; g.stroke();
    crown(g, sway(.45), tall * .45, .82); g.restore();
  }
  function crown(g, x, y, k) {
    g.beginPath(); for (const [a, b] of [[-11, 8], [-13, -7], [-5.6, 0], [0, -11], [5.6, 0], [13, -7], [11, 8]]) g.lineTo(x + a * k, y + b * k); g.closePath(); g.fillStyle = "#f0cc6a"; g.fill();
  }

  const { poly, stroke } = Pictures.pen, pen = Pictures.pen;
  Pictures.SIGNS.rule = () => { stroke([[4, 3.4], [28, 3.4]], "#6d4a2a", 3); poly([[6, 4], [26, 4], [26, 24], [16, 30], [6, 24]], "#2f6fd0"); poly([[16, 4], [26, 4], [26, 24], [16, 30]], "#2559ab"); stroke([[6, 5], [6, 24], [16, 30], [26, 24], [26, 5]], "#e8c668", 1.4); crown(pen.g, 16, 15.6, .62); };

  Object.assign(Conquest, { section, bar, rules, promise, need, calls, placeOf, defended, outcome, receive, signOf, flagOf, mark, isShown: () => !box.hidden, reset() { picking = isAsked = null; } });
}
