"use strict";
/* The heroes of the town: who is there, what they wear, the bag, the chests, and the prize of each chest. */
const Hall = (() => {
  const $ = id => document.getElementById(id);
  const SIGNS = { WEAPON: "weapon", ARMOUR: "coat", BOOTS: "boots", CHARM: "charm" };
  const SHOW_TIME = 7000;
  const signOf = slot => `sign:${SIGNS[slot]}`;
  let isOpen = false, hero = null, gear = null, last = 0, waiting = [], shown = null, shownAt = 0;

  function open(id) { Books.close(); isOpen = true; hero = id ?? hero; gear = null; $("hall").hidden = false; draw(); $("hall").querySelector(".close")?.focus(); }
  function close() { isOpen = false; $("hall").hidden = true; }

  const pic = (name, props) => Panel.picture(name, props);
  const stars = own => h("span", { class: "stars", "aria-label": `${own.stars} stars` }, Array.from({ length: 5 }, (_, i) => h("i", { class: i < own.stars ? "on" : null }, "★")));
  const rarity = name => Realm.rules.rarities[["COMMON", "RARE", "EPIC", "LEGENDARY"].indexOf(name)];

  function draw() {
    if (!isOpen || !Realm.state) return;
    const s = Realm.state, own = new Map(s.heroes.map(x => [x.id, x])), ids = Object.keys(Realm.rules.heroes);
    if (!own.has(hero)) hero = s.heroes[0]?.id ?? ids[0];
    const hasHall = [...Realm.sites.values()].some(x => x.owner === 0 && x.structure === "HERO_HALL" && x.built === 1);
    patch($("hall"), h("div", { class: "book" },
      h("header", {}, h("h1", {}, "Heroes"), h("span", {}, `${own.size}/${ids.length}`), h("button", { class: "plain close", onclick: close }, "Close")),
      h("ul", { class: "cards" }, ids.map(id => {
        const rule = Realm.rules.heroes[id], x = own.get(id);
        return h("li", { key: id }, h("button", { class: `card ${rule.rarity} ${x ? "" : "unknown"}`, "aria-pressed": String(id === hero), disabled: !x, onclick: () => { hero = id; draw(); } },
          pic(`hero:${id}`), h("b", {}, rule.label.split(" ").at(-1)), x ? h("small", {}, `Level ${x.level}`) : h("small", {}, rarity(rule.rarity))));
      })),
      own.has(hero) ? details(own.get(hero), hasHall) : h("section", { class: "details" }, h("p", {}, hasHall ? "Open a chest to find your first hero." : "Build a hall of heroes. Your first hero comes with it.")),
      bag(s, own.has(hero)), hasHall && shop(s)));
  }

  function details(x, hasHall) {
    const rule = Realm.rules.heroes[x.id], places = Realm.rules.ages[Realm.state.age].heroes;
    return h("section", { class: "details" },
      pic(`hero:${x.id}`, { class: `portrait ${rule.rarity}` }),
      h("div", { class: "facts" }, h("h2", {}, `${rule.label} ${rule.title}`), h("p", { class: `rank ${rule.rarity}` }, rarity(rule.rarity), stars(x)),
        h("p", {}, `Level ${x.level}`), Panel.meter(x.experience, true),
        h("p", {}, x.cardsNeeded ? `Cards for the next star: ${x.cards}/${x.cardsNeeded}` : "All stars"),
        h("ul", { class: "stats" }, h("li", { title: "Health" }, pic("sign:heart"), x.hp), h("li", { title: "Attack" }, pic("sign:attack"), x.attack), h("li", { title: "Armour" }, pic("sign:armour"), x.armour), rule.reach > 0 && h("li", { title: "Range" }, pic("sign:reach"), rule.reach)),
        h("p", { class: "talent" }, rule.talent),
        h("div", { class: "gift", title: `Again after ${rule.power.rest / 10} seconds` }, pic(`sign:p${rule.power.id}`), h("p", {}, h("b", {}, rule.power.label), rule.power.effect))),
      h("ul", { class: "slots" }, Realm.rules.slots.map(slot => { const worn = x.gear.find(g => g.slot === slot.id); return h("li", { key: slot.id, class: worn?.rarity }, pic(signOf(slot.id), { class: worn ? null : "none" }), h("span", {}, worn ? [h("b", {}, worn.name), h("small", {}, worn.effect)] : h("small", {}, slot.label)), worn && h("button", { title: "Put it in the bag", "aria-label": `Take off: ${worn.name}`, onclick: () => takeOff(x.id, worn) }, pic("sign:remove"))); })),
      h("div", { class: "do" }, x.unit < 0 ? h("button", { class: "main", onclick: () => { close(); Missions.open(); } }, "On a mission") : x.unit ? [h("button", { class: "main", onclick: () => { close(); Main.toHero(x.unit); } }, "Show on the map"), h("button", { class: "plain", onclick: () => Main.order("remove", x.unit) }, "Send to the hall")]
        : x.rest > 0 ? h("p", {}, `Rests for ${clock(x.rest)}`)
        : hasHall && h("button", { class: "main", onclick: async () => { if (await Main.order("summon", x.id)) close(); } }, "Call to the map"),
        h("p", {}, `${Realm.state.heroes.filter(y => y.unit).length} of ${places} on the map`)));
  }

  /** The thing is the selected one in the bag then, so a different hero can get it at once. */
  async function takeOff(id, worn) { if (await Main.order("takeoff", id, worn.slot)) gear = worn.id; }

  function bag(s, hasHero) {
    if (!s.bag.some(g => g.id === gear)) gear = null;
    const chosen = s.bag.find(g => g.id === gear), wearer = Realm.state.heroes.find(x => x.id === hero), worn = chosen && wearer?.gear.find(g => g.slot === chosen.slot);
    return h("section", { class: "bag" }, h("h2", {}, "Bag"), s.bag.length ? h("ul", {}, [...s.bag].sort((a, b) => b.power - a.power || a.id - b.id).map(g => h("li", { key: g.id }, h("button", { class: `thing ${g.rarity}`, "aria-pressed": String(g.id === gear), title: `${g.name}: ${g.effect}`, onclick: () => { gear = g.id; draw(); }, ondblclick: () => hasHero && Main.order("equip", hero, g.id) }, pic(signOf(g.slot)))))) : h("p", {}, "Empty"),
      chosen && h("div", { class: "choice" }, h("b", { class: chosen.rarity }, chosen.name), h("span", {}, chosen.effect), worn && h("span", { class: "soft" }, `now ${worn.effect}`),
        hasHero && h("button", { class: "main", onclick: () => Main.order("equip", hero, chosen.id) }, `Give to ${Realm.rules.heroes[hero].label}`), h("button", { onclick: () => Main.order("sellgear", chosen.id) }, `Sell for ${chosen.gold} gold`)));
  }

  function shop(s) {
    const { gold, gems } = Realm.rules.chest;
    return h("section", { class: "shop" },
      h("button", { class: s.stock[2] < gold ? "poor" : null, onclick: () => Main.order("chest", "normal") }, pic("sign:chest"), h("span", {}, h("b", {}, "Chest"), h("small", {}, pic("stuff:2"), gold))),
      h("button", { class: s.gems < gems ? "poor" : null, title: "Always rare or better", onclick: () => Main.order("chest", "royal") }, pic("sign:royal"), h("span", {}, h("b", {}, "Royal chest"), h("small", {}, pic("sign:gem"), s.isAdmin ? gems : `${s.gems}/${gems}`))));
  }

  /** New prizes come one after the other. Those from before the page opened do not come again. */
  function receive(prizes, isStart, away) {
    if (isStart) { last = away ? away.prize : Math.max(0, ...prizes.map(p => p.number)); waiting = []; shown = null; $("prize").hidden = true; if (!away) return; }
    for (const p of prizes) if (p.number > last) { last = p.number; waiting.push(p); }
    if (shown && performance.now() - shownAt > (waiting.length ? SHOW_TIME / 2 : SHOW_TIME)) shown = null;
    if (shown || !waiting.length) { if (!shown) $("prize").hidden = true; return; }
    show(waiting.shift());
  }

  function show(p) {
    shown = p; shownAt = performance.now();
    if (p.offer) { showMission(p); return; }
    if (p.relic) { showRelic(p); return; }
    if (p.egg || p.beast || p.find) { showNews(p); return; }
    if (p.title) { showGift(p); return; }
    const rule = p.hero && Realm.rules.heroes[p.hero], level = rule ? rule.rarity : p.gear.rarity, own = p.hero && Realm.state.heroes.find(x => x.id === p.hero);
    $("prize").hidden = false;
    patch($("prize"), h("button", { key: p.number, class: `find ${level}`, onclick: () => { shown = null; $("prize").hidden = true; if (p.hero) open(p.hero); else { open(); gear = p.gear.id; draw(); } } },
      h("span", { class: "rays" }), pic(p.hero ? `hero:${p.hero}` : signOf(p.gear.slot)),
      h("span", { class: "words" }, h("small", {}, rarity(level)), h("b", {}, p.hero ? `${rule.label} ${rule.title}` : p.gear.name),
        h("span", {}, p.hero ? p.isNew ? "A new hero" : p.isStar ? "A new star" : own?.cardsNeeded ? `Card ${own.cards}/${own.cardsNeeded}` : "One more card" : p.gear.effect),
        p.gold > 0 && h("span", { class: "extra" }, pic("stuff:2"), `+${p.gold}`, pic("sign:gem"), `+${p.gems}`))));
    Sound.play(`chest${["COMMON", "RARE", "EPIC", "LEGENDARY"].indexOf(level)}`);
  }

  function showMission(p) {
    const rule = Realm.rules.missions[p.offer.mission], lost = p.fallen ? `${p.fallen} ${p.fallen === 1 ? "soldier" : "soldiers"} did not come back` : "Everybody is back";
    $("prize").hidden = false;
    patch($("prize"), h("button", { key: p.number, class: `find ${p.isLost ? "COMMON lost" : "RARE"}`, onclick: () => { shown = null; $("prize").hidden = true; Missions.open(); } },
      h("span", { class: "rays" }), pic(`mission:${p.offer.mission}`), h("span", { class: "words" }, h("small", {}, p.isLost ? "No success" : "Success"), h("b", {}, rule.label), p.isLost ? h("span", {}, lost) : Missions.loot(p.offer))));
    Sound.play(p.isLost ? "warn" : "chest1");
  }

  /** A relic works for the town from now on. */
  function showRelic(p) {
    const i = Realm.rules.relics.findIndex(r => r.id === p.relic), relic = Realm.rules.relics[i];
    $("prize").hidden = false;
    patch($("prize"), h("button", { key: p.number, class: "find LEGENDARY", onclick: () => { shown = null; $("prize").hidden = true; Dungeon.open(); } },
      h("span", { class: "rays" }), pic(`sign:${p.relic}`), h("span", { class: "words" }, h("small", {}, `Relic, level ${Realm.state.relics[i]}`), h("b", {}, relic.label), h("span", {}, relic.effect))));
    Sound.play("chest3");
  }

  /** An egg, an animal, or a thing for the museum. */
  function showNews(p) {
    const beast = p.beast && Realm.rules.beasts[p.beast], level = p.egg ?? beast?.rarity ?? "LEGENDARY", number = ["COMMON", "RARE", "EPIC", "LEGENDARY"].indexOf(level), trove = p.find && Realm.rules.troves.find(t => t.finds.includes(p.find));
    const [picture, small, big, text] = p.egg ? [`sign:egg${number}`, rarity(level), "An egg", "It hatches in your stable"] : beast ? [`pet:${beast.kind}:${p.stage}`, rarity(level), beast.names[p.stage], p.isNew ? beast.effect : p.isStar ? "Grows up and is much stronger" : "Learns from its little brother"]
      : [`sign:${p.find}`, trove.label, Realm.rules.finds[p.find], `${trove.finds.filter(f => Realm.state.finds.includes(f)).length} of ${trove.finds.length}`];
    $("prize").hidden = false;
    patch($("prize"), h("button", { key: p.number, class: `find ${level}`, onclick: () => { shown = null; $("prize").hidden = true; p.find ? Museum.open() : Stable.open(); } }, h("span", { class: "rays" }), pic(picture),
      h("span", { class: "words" }, h("small", {}, small), h("b", {}, big), h("span", {}, text), p.find && h("ul", { class: "loot" }, goodsOf(p)))));
    Sound.play(beast ? "hatch" : p.find ? "chest3" : `chest${number}`);
  }
  const goodsOf = p => p.loot.map((amount, i) => [amount, `stuff:${i}`]).concat([[p.gems, "sign:gem"]]).filter(([amount]) => amount > 0).map(([amount, picture]) => h("li", {}, pic(picture), `+${amount}`));

  /** What a group brings home from a dungeon. */
  function showDen(p, den) {
    const goods = p.loot.map((amount, i) => [amount, `stuff:${i}`]).concat([[p.gems, "sign:gem"]]).filter(([amount]) => amount > 0);
    $("prize").hidden = false;
    patch($("prize"), h("button", { key: p.number, class: `find ${p.isLost ? "COMMON lost" : "EPIC"}`, onclick: () => { shown = null; $("prize").hidden = true; } }, h("span", { class: "rays" }), pic(`growth:${den}`),
      h("span", { class: "words" }, h("small", {}, p.isLost ? "Nobody comes back" : p.fallen ? `${p.fallen} fallen` : "Everybody is back"), h("b", {}, p.title), !p.isLost && h("ul", { class: "loot" }, goods.map(([amount, picture]) => h("li", {}, pic(picture), `+${amount}`))))));
    Sound.play(p.isLost ? "warn" : "chest1");
  }

  function showGift(p) {
    const den = Object.keys(Realm.rules.dens).find(id => Realm.rules.dens[id].label === p.title);
    if (den) { showDen(p, den); return; }
    const goods = p.loot.map((amount, i) => [amount, `stuff:${i}`]).concat([[p.gems, "sign:gem"]]).filter(([amount]) => amount > 0);
    const boss = Object.keys(Realm.rules.bosses).find(kind => p.title.endsWith(Realm.rules.kinds[kind].label));
    const season = Realm.rules.seasons.find(s => s.feast === p.title), isNight = / waves$/.test(p.title), large = boss ? `unit:${boss}` : season ? `sign:${season.id}` : isNight ? "sign:moon" : goods[0][1];
    $("prize").hidden = false;
    patch($("prize"), h("button", { key: p.number, class: `find ${boss || isNight ? "LEGENDARY" : "RARE"}`, onclick: () => { shown = null; $("prize").hidden = true; } }, h("span", { class: "rays" }), pic(large),
      h("span", { class: "words" }, h("b", {}, p.title), h("ul", { class: "loot" }, goods.map(([amount, picture]) => h("li", {}, pic(picture), `+${amount}`))))));
    Sound.play(boss || isNight || season ? "triumph" : "coin");
  }

  return { open, close, draw, receive, signOf, get isOpen() { return isOpen; } };
})();
