"use strict";
/* The panels of the living city: goals, heroes, squads, missions, shop, bag and boss. The match uses none of them. */
const LIVING_TABS = [["today", "Today"], ["build", "Build"], ["heroes", "Heroes"], ["squads", "Squads"], ["missions", "Missions"], ["shop", "Shop"], ["bag", "Bag"], ["city", "City"]];
const PARTS = {
  today: [["goals", "Goals"], ["season", "Season"]], build: [["build", "Buildings"], ["crew", "Crew"], ["research", "Skills"], ["powers", "Powers"]],
  heroes: [["team", "Heroes"], ["recruit", "Recruit"]], squads: [["squads", "Squads"], ["army", "Army"]], shop: [["offers", "Offers"], ["market", "Market"]],
  bag: [["items", "Items"], ["gear", "Equipment"]], city: [["boss", "Boss"], ["cell", "Cell"], ["news", "News"]],
};
const RARITIES = ["COMMON", "RARE", "EPIC", "LEGENDARY"];
const sub = Object.fromEntries(Object.entries(PARTS).map(([tab, parts]) => [tab, parts[0][0]]));
let heroOpen = null, slotOpen = null, gearOpen = null, squadOpen = null, isTrading = false, isAscending = false;

const title = text => text[0].toUpperCase() + text.slice(1).toLowerCase();
const heroOf = id => state.living.heroes.find(x => x.id === id);
const owned = () => state.living.heroes.filter(x => x.owned);
const wornBy = id => state.living.gear.filter(g => g.hero === id);
const coin = (kind, amount, enough = true) => h("span", { class: enough ? "coin" : "coin missing", title: kind === "GOLD" ? "Gold" : kind === "DIAMONDS" ? "Diamonds" : "Hero tickets" }, Heroes.picture(kind), short(amount));
const hasCoins = (kind, amount) => state.living[kind.toLowerCase()] >= amount;
const prizeChip = p => h("span", { class: "prize " + p.rarity.toLowerCase(), title: p.name }, Heroes.picture(p.kind, p.id, p.rarity, p.name), p.kind === "GEAR" ? null : short(p.amount));
const stars = hero => h("span", { class: "stars", title: `${hero.stars} of ${hero.maxStars} stars` }, "★".repeat(hero.stars), h("i", {}, "★".repeat(hero.maxStars - hero.stars)));
const track = (done, all) => h("div", { class: "track" }, h("i", { width: Math.min(100, 100 * done / all) + "%" }));

function go(tab, part) {
  if (part) sub[tab] = part;
  heroOpen = slotOpen = squadOpen = null;
  if (open !== tab) toggle(tab); else { $("#panel").scrollTop = 0; show(); }
}

function livingPanel() {
  const parts = PARTS[open], hints = hintsOf(open);
  return [parts && h("div", { class: "parts", role: "group", "aria-label": "Parts" }, parts.map(([id, name]) =>
      h("button", { "aria-pressed": String(sub[open] === id), onclick: () => go(open, id) }, name, hints[id] > 0 && h("small", {}, hints[id])))),
    PANELS[parts ? sub[open] : open]()];
}

// --- Things that wait for the player ---

function hintsOf(tab) {
  const v = state.living, { goals, season, bag, shop, squads, missions, draw } = v, home = squads.filter(s => s.open && s.home && s.heroes.length);
  const has = id => bag.caches.reduce((sum, c) => sum + c.count, 0);
  return {
    today: () => ({ goals: (goals.story && goals.story.done >= goals.story.amount) + goals.quests.filter(q => !q.claimed && q.done >= q.amount).length + goals.giftReady + !goals.freeCache
      + (!goals.dayComplete && goals.quests.length > 0 && goals.quests.every(q => q.claimed)), season: season.reached - season.claimed }),
    build: () => ({ build: 0 }),
    heroes: () => ({ team: owned().filter(canGrow).length, recruit: Number(draw.free) + v.tickets }),
    squads: () => ({ squads: squads.filter(s => s.hours && !s.back).length }),
    missions: () => ({ all: Number(missions.full >= .5) + (home.some(s => s.power >= missions.need) ? 1 : 0) }),
    shop: () => ({ offers: Number(Boolean(shop.flash)) }),
    bag: () => ({ items: has() }),
    city: () => ({ boss: Number(v.boss.here && home.length > 0) }),
  }[tab]();
}
const canGrow = x => x.shards >= x.needed && x.stars < x.maxStars;

function livingDock() {
  let all = 0;
  const buttons = LIVING_TABS.map(([id, name], i) => {
    const waiting = Object.values(hintsOf(id)).reduce((a, b) => a + b, 0);
    all += waiting;
    return h("button", { "aria-expanded": String(open === id), title: String(i + 1), onclick: () => { heroOpen = squadOpen = null; toggle(id); } }, name, waiting > 0 && h("small", { class: "badge", "aria-label": waiting + " waiting" }, Math.min(99, waiting)));
  });
  document.title = (all ? `(${all}) ` : "") + "Neon Rebellion";
  return buttons;
}

// --- Header, story and questions ---

const shown = {};
let purseTimer;

/** The numbers run to their new value, so the player sees that something came in. */
function purse() {
  let isMoving = false;
  const value = kind => {
    const target = state.living[kind.toLowerCase()], now = shown[kind] ?? target, step = Math.ceil(Math.abs(target - now) * .22);
    shown[kind] = target > now ? now + step : now - step;
    isMoving ||= shown[kind] !== target;
    return shown[kind];
  };
  const parts = [["GOLD", "Gold", "missions"], ["DIAMONDS", "Diamonds", "shop"], ["TICKETS", "Hero tickets", "heroes"]].map(([kind, name, tab]) =>
    h("button", { class: "coin", id: "purse-" + kind, title: name, onclick: () => go(tab, tab === "heroes" ? "recruit" : tab === "shop" ? "offers" : null) }, Heroes.picture(kind, "", "COMMON", name), h("b", {}, short(value(kind)))));
  clearTimeout(purseTimer);
  if (isMoving) purseTimer = setTimeout(() => state.living && showHeader(), 45);
  return parts;
}

const PLACES = {
  FIRST_CACHE: ["bag", "items", "Open the bag"], TRAIN_HERO: ["heroes", "team", "Show heroes"], FIRST_DRAW: ["heroes", "recruit", "Recruit"], DRESS: ["bag", "gear", "Open the bag"],
  CREW: ["build", "crew", "Show the crew"], TROOPS: ["squads", "army", "Train units"], EXPEDITION: ["squads", "squads", "Show squads"], TRADE: ["shop", "market", "Open the market"],
  HEROES: ["heroes", "recruit", "Recruit"], TEN_HEROES: ["heroes", "recruit", "Recruit"], LANDMARK: ["build", "powers", "Show projects"], ASCEND: ["today", "season", "Show it"],
};

/** The next step of the long story, also with a closed panel. */
function storyCard() {
  const { story } = state.living.goals;
  if (!story || $("#show").hidden === false) return null;
  const isDone = story.done >= story.amount, [tab, part, label] = PLACES[story.id] ?? (story.id.startsWith("MISSIONS") ? ["missions", null, "Missions"] : ["build", "build", "Build"]);
  const target = ["DISTRICT", "TWO_DISTRICTS"].includes(story.id) ? state.districts.filter(d => d.owner < 0).sort((a, b) => a.defence - b.defence)[0] : null;
  const isThere = open === tab && (!part || sub[tab] === part);
  return [h("p", {}, story.goal), story.amount > 1 && h("b", {}, `${story.done} of ${story.amount}`), h("span", { class: "chips" }, story.prizes.map(prizeChip)),
    isDone ? h("button", { class: "do claim", onclick: () => act("story") }, "Claim")
      : target ? selected.district !== target.id && h("button", { class: "do plain", onclick: () => choose({ district: target.id }) }, "Show " + target.name)
      : ["SPY", "RAID"].includes(story.id) || isThere ? null : h("button", { class: "do plain", onclick: () => go(tab, part) }, label)];
}

function swapQuestion() {
  const { swap } = state.living ?? {};
  return swap && { id: "swap", text: `${swap.from} offers a trade`, goods: h("span", { class: "chips" }, gift(swap.give), "for"), cost: swap.want, ticks: swap.ticks };
}

const presence = p => p.online ? "Online now" : `Online ${span(Math.max(60, p.away * state.living.tickSeconds))} ago`;

// --- Time ---

/** Buttons that make a work shorter. The last minutes are free. */
function hurry(work, id, ticks) {
  const { bag, shop } = state.living, price = Math.max(1, Math.ceil(ticks / shop.freeTicks)), run = item => act("hurry", work, id, item);
  if (id == null) return null;
  if (ticks <= shop.freeTicks) return h("footer", {}, h("button", { class: "do claim", onclick: () => run("diamonds") }, "Finish free"));
  return h("footer", { class: "hurry" }, bag.boosters.filter(b => b.speedUp && b.count).map(b => h("button", { class: "do plain", title: `${b.name}, you have ${b.count}`, onclick: () => run(b.id) }, "−" + b.name.replace("Speed-up ", ""), h("small", {}, "×" + b.count))),
    h("button", { class: "do gem", disabled: !hasCoins("DIAMONDS", price), onclick: () => run("diamonds") }, "Finish", coin("DIAMONDS", price)));
}

/** With no free team or not enough resources, the building goes into the plan, and the city builds it alone. */
function buildOrPlan(b) {
  const { crew, teams } = state.base, isFree = crew.filter(o => o.task.startsWith("Builds ")).length < teams;
  return isFree && canPay(b.cost) ? h("button", { class: "do", onclick: () => act("build", b.id) }, b.level ? "Upgrade" : "Build") : h("button", { class: "do plain", onclick: () => act("plan", b.id) }, "Add to plan");
}

const buildingsOfMatch = PANELS.build;
PANELS.build = () => {
  const plan = state.living?.plan ?? [];
  return [plan.length > 0 && [h("h2", {}, "Plan"), h("ol", { class: "plan" }, plan.map((b, i) => h("li", {}, h("span", {}, b.name), h("button", { title: "Remove from the plan", "aria-label": `Remove ${b.name} from the plan`, onclick: () => act("unplan", i) }, "×"))))], buildingsOfMatch()];
};

// --- Today ---

const claim = (label, ready, order, isDone) => isDone ? h("span", { class: "right" }, "Done") : h("button", { class: ready ? "do claim" : "do", disabled: !ready, onclick: () => act(...order) }, label);

PANELS.goals = () => {
  const { goals } = state.living;
  return [h("ol", { class: "gifts-week" }, goals.gifts.map((g, i) => {
      const isNext = goals.giftReady && !g.taken && (i === 0 || goals.gifts[i - 1].taken);
      return h("li", {}, h("button", { class: g.taken ? "taken" : isNext ? "ready" : "", disabled: !isNext, title: g.prizes.map(p => `${p.amount} ${p.name}`).join(", "), onclick: () => act("gift") },
        h("small", {}, "Day " + g.day), Heroes.picture(g.prizes[0].kind, g.prizes[0].id, g.prizes[0].rarity, g.prizes[0].name), h("b", {}, g.taken ? "✓" : short(g.prizes[0].amount))));
    })),
    h("article", { class: "card" }, Heroes.picture("CACHE", "STREET"), h("div", {}, h("h3", {}, "Free street cache"), goals.freeCache > 0 && h("p", {}, "In " + left(goals.freeCache))),
      h("button", { class: goals.freeCache ? "do" : "do claim", disabled: goals.freeCache > 0, onclick: () => act("free-cache") }, "Open")),
    goals.quests.length > 0 && [h("h2", {}, "Goals for today", h("em", {}, "New in " + left(goals.newQuests))),
    goals.quests.map((q, i) => h("article", { key: "q" + i, class: q.claimed ? "locked" : "" }, h("h3", {}, q.goal, h("em", {}, `${short(q.done)} of ${short(q.amount)}`)), !q.claimed && track(q.done, q.amount),
      h("footer", {}, q.prizes.map(prizeChip), claim("Claim", q.done >= q.amount, ["quest", i], q.claimed)))),
    h("article", { key: "all" }, h("h3", {}, "All goals of the day", h("em", {}, `${goals.quests.filter(q => q.claimed).length} of ${goals.quests.length}`)),
      h("footer", {}, goals.dayPrizes.map(prizeChip), claim("Claim", goals.quests.every(q => q.claimed), ["day"], goals.dayComplete)))],
    h("h2", {}, `Achievements ${state.life.jobs.achievements.filter(a => a.done).length} of ${state.life.jobs.achievements.length}`),
    h("ul", { class: "later" }, state.life.jobs.achievements.filter(a => !a.done).map(a => h("li", {}, h("span", {}, a.name), h("span", {}, a.goal))))];
};

PANELS.season = () => {
  const { season, ascend, stars: lives } = state.living, next = Math.min(season.tiers.length, season.reached + 1);
  return [h("h2", {}, `Season ${season.number}, ${season.name}`, h("em", {}, left(season.ticks) + " left")),
    h("article", {}, h("h3", {}, "Level " + season.reached, h("em", {}, `${season.points - season.reached * season.tierPoints} of ${season.tierPoints}`)), track(season.points - season.reached * season.tierPoints, season.tierPoints),
      h("footer", {}, claim("Claim prizes", season.reached > season.claimed, ["season"]))),
    h("ol", { class: "tiers" }, season.tiers.map(t => h("li", { class: t.tier <= season.claimed ? "taken" : t.tier <= season.reached ? "ready" : "" }, h("b", {}, t.tier), h("span", { class: "chips" }, t.prizes.map(prizeChip)), t.tier <= season.claimed && h("em", {}, "✓")))),
    h("h2", {}, "Ranking"), h("ol", { class: "later" }, season.ranking.map(p => h("li", {}, h("span", { class: "who", owner: ownerColour(p.id) }, p.name), h("span", {}, p.points)))),
    h("h2", {}, "A new city"), h("p", { class: "note" }, "In phase 9 you can begin a new city. Your heroes, equipment, skills and coins come with you, and each star adds 10% income, gathering, building speed and hero power for ever."),
    h("article", { key: "ascend" }, h("footer", {}, ascend.problem ? h("span", {}, ascend.problem) : isAscending ? [h("span", {}, "Buildings, units and districts go."), h("button", { class: "do", onclick: () => { isAscending = false; act("ascend"); } }, "Begin again now")]
      : h("button", { class: "do claim", onclick: () => { isAscending = true; show(); } }, `Begin city ${lives + 2}`)))];
};

// --- Heroes ---

function heroCard(x, onclick, extra) {
  return h("button", { key: x.id, class: `hero ${x.rarity.toLowerCase()}${x.owned ? "" : " missing-hero"}`, title: x.owned ? `${x.mark}, ${x.talent}` : title(x.rarity), onclick },
    Heroes.portrait(x), x.owned && h("span", { class: "power" }, x.power), x.owned && x.leads && h("span", { class: "leads", title: "City hero" }, "♛"),
    h("b", {}, x.name), x.owned ? h("small", {}, "Level " + x.level, stars(x)) : h("small", {}, title(x.rarity)), extra);
}

PANELS.team = () => {
  if (heroOpen) return heroPage(heroOf(heroOpen));
  const mine = owned().sort((a, b) => b.power - a.power), others = state.living.heroes.filter(x => !x.owned).sort((a, b) => RARITIES.indexOf(b.rarity) - RARITIES.indexOf(a.rarity));
  return [h("h2", {}, `Heroes ${mine.length} of ${state.living.heroes.length}`),
    h("div", { class: "cards" }, mine.map(x => heroCard(x, () => { heroOpen = x.id; slotOpen = null; $("#panel").scrollTop = 0; show(); }, canGrow(x) && h("i", { class: "badge" }, "★"))), others.map(x => heroCard(x, () => go("heroes", "recruit"))))];
};

function gearButton(g, onclick, isOpen) {
  return h("button", { key: "g" + g.id, class: `gear ${g.rarity.toLowerCase()}`, "aria-pressed": String(Boolean(isOpen)), title: `${g.name}, +${g.bonus}% power`, onclick }, Heroes.picture("GEAR", g.slot + ":" + g.rarity, g.rarity, g.name), g.level > 0 && h("small", {}, "+" + g.level),
    g.hero && open === "bag" && h("span", { class: "wearer" }, Heroes.portrait(heroOf(g.hero))));
}

function gearCard(g) {
  return h("article", { key: "o" + g.id, class: "card open-gear " + g.rarity.toLowerCase() }, h("div", {}, h("h3", {}, g.name, g.level > 0 && " +" + g.level), h("p", {}, `${title(g.rarity)}, +${g.bonus}% power` + (g.hero ? `, ${heroOf(g.hero).name} wears it` : ""))),
    h("footer", {}, !g.top && h("button", { class: "do", disabled: !hasCoins("GOLD", g.price), onclick: () => act("upgrade", g.id) }, "Upgrade", coin("GOLD", g.price, hasCoins("GOLD", g.price))),
      g.hero ? h("button", { class: "do plain", onclick: () => act("unequip", g.id) }, "Take off") : h("button", { class: "do plain", onclick: () => { gearOpen = null; act("scrap", g.id); } }, "Sell", coin("GOLD", g.parts))));
}

function heroPage(x) {
  const { slots, gear } = state.living, worn = wornBy(x.id), canLevel = x.level < x.cap, hasGold = hasCoins("GOLD", x.price);
  const free = slotOpen && gear.filter(g => g.slot === slotOpen && g.hero !== x.id).sort((a, b) => b.bonus - a.bonus), now = slotOpen && worn.find(g => g.slot === slotOpen);
  return [h("button", { class: "do plain back", onclick: () => { heroOpen = null; show(); } }, "All heroes"),
    h("div", { class: "hero-page " + x.rarity.toLowerCase() }, Heroes.portrait(x), h("div", {}, h("h2", {}, x.name), h("p", { class: "rarity" }, `${title(x.rarity)} ${x.mark.toLowerCase()}`), h("p", {}, x.story),
      h("dl", {}, h("dt", {}, "Power"), h("dd", { class: "big" }, x.power), h("dt", {}, title(x.talent)), h("dd", {}, `+${x.talentBonus}%`)))),
    h("article", {}, h("h3", {}, `Level ${x.level}`, h("em", {}, x.level < x.cap ? `Up to ${x.cap} now` : x.cap < x.most ? `The next phase permits ${x.cap + 10}` : "Maximum level")),
      canLevel && h("footer", {}, coin("GOLD", x.price, hasGold), h("span", { class: "right" }, h("button", { class: "do", disabled: !hasGold, onclick: () => act("level", x.id, 1) }, "Level up"), h("button", { class: "do plain", disabled: !hasGold, onclick: () => act("level", x.id, 10) }, "×10")))),
    h("article", {}, h("h3", {}, stars(x), x.stars < x.maxStars && h("em", {}, `${x.shards} of ${x.needed} shards`)), x.stars < x.maxStars && [track(x.shards, x.needed), canGrow(x) && h("footer", {}, h("button", { class: "do claim", onclick: () => act("star", x.id) }, "Add a star"))]),
    h("article", {}, h("h3", {}, "As city hero", h("em", {}, `+${x.perkBonus}% ${x.perk}`)), h("footer", {}, x.leads ? h("span", {}, "Leads your city now") : h("button", { class: "do plain", onclick: () => act("city-hero", x.id) }, "Lead the city"))),
    h("h2", {}, "Equipment"), h("div", { class: "slots" }, slots.map(s => {
      const g = worn.find(g => g.slot === s.id), pick = () => { slotOpen = slotOpen === s.id ? null : s.id; show(); }, better = gear.some(o => o.slot === s.id && !o.hero && o.bonus > (g?.bonus ?? 0));
      return h("div", { key: s.id }, g ? gearButton(g, pick, slotOpen === s.id) : h("button", { class: "gear empty", "aria-pressed": String(slotOpen === s.id), onclick: pick }, "+"), h("small", { class: better ? "better" : "" }, s.name));
    })),
    slotOpen && [now && gearCard(now), free.length ? h("div", { class: "gears" }, free.map(g => gearButton(g, () => act("equip", x.id, g.id)))) : !now && h("p", { class: "note" }, "Missions, caches and expeditions bring equipment.")]];
}

PANELS.recruit = () => {
  const { draw, tickets, diamonds, heroes } = state.living, best = heroes.filter(x => x.rarity === "LEGENDARY");
  const pay = (count, gems) => count === 1 && draw.free ? "Free" : tickets >= count ? coin("TICKETS", count) : coin("DIAMONDS", gems, diamonds >= gems);
  const can = (count, gems) => count === 1 && draw.free || tickets >= count || diamonds >= gems;
  return [h("div", { class: "poster" }, best.map(x => Heroes.portrait(x)), h("h2", {}, "Legendary hero", h("em", {}, `${draw.sure === 1 ? "Sure with the next draw" : `Sure in ${draw.sure} draws`}`))),
    h("div", { class: "two" }, h("button", { class: draw.free ? "do claim big" : "do big", disabled: !can(1, draw.price), onclick: () => act("draw", 1) }, "Draw 1", h("small", {}, pay(1, draw.price))),
      h("button", { class: "do gem big", disabled: !can(10, draw.tenPrice), onclick: () => act("draw", 10) }, "Draw 10", h("small", {}, pay(10, draw.tenPrice)))),
    !draw.free && h("p", { class: "note" }, "Next free draw in " + left(draw.wait)),
    h("h2", {}, "Chances"), h("ul", { class: "later" }, [["Legendary", draw.legendary], ["Epic", draw.epic], ["Rare", draw.rare]].map(([name, share]) => h("li", { class: name.toLowerCase() }, h("span", { class: "rarity" }, name), h("span", {}, share + "%")))),
    h("p", { class: "note" }, "Ten draws have one epic hero or better. A hero that you have already gives 10 shards for stars.")];
};

// --- Squads ---

const faces = ids => h("span", { class: "faces" }, ids.map(id => h("span", { class: heroOf(id).rarity.toLowerCase(), title: heroOf(id).name }, Heroes.portrait(heroOf(id)))));

PANELS.squads = () => {
  const { squads, expeditions, escort, squadSize } = state.living;
  return [h("h2", {}, "Squads", h("button", { class: "do plain", onclick: () => act("auto-squads") }, "Best teams")),
    squads.map((s, i) => {
      if (!s.open) return h("article", { key: "s" + i, class: "locked" }, h("h3", {}, `Squad ${i + 1}`, h("em", {}, "Phase " + s.phase)));
      const isDone = s.hours > 0 && !s.back, edit = () => { squadOpen = squadOpen === i ? null : i; show(); };
      const places = Array.from({ length: squadSize }, (_, n) => s.heroes[n]);
      return h("article", { key: "s" + i, class: "squad" }, h("h3", {}, `Squad ${i + 1}`, h("em", {}, `Power ${s.power}` + (s.unity ? `, +${s.unity}% same mark` : ""))),
        h("div", { class: "team" }, places.map(id => id ? h("button", { class: "hero small " + heroOf(id).rarity.toLowerCase(), disabled: !s.home, onclick: edit }, Heroes.portrait(heroOf(id)), h("b", {}, heroOf(id).name)) : h("button", { class: "hero small empty", disabled: !s.home, onclick: edit }, "+"))),
        squadOpen === i && s.home && h("div", { class: "cards tiny" }, owned().filter(x => x.home).sort((a, b) => b.power - a.power).map(x => {
          const isIn = s.heroes.includes(x.id), next = isIn ? s.heroes.filter(id => id !== x.id) : [...s.heroes, x.id].slice(-squadSize);
          return h("button", { key: x.id, class: `hero small ${x.rarity.toLowerCase()}`, "aria-pressed": String(isIn), title: `${x.name}, ${x.mark}, power ${x.power}` + (x.squad >= 0 && !isIn ? `, squad ${x.squad + 1}` : ""), onclick: () => act("squad", i, next.join(",") || "none") }, Heroes.portrait(x), h("b", {}, x.power));
        })),
        s.marching ? [h("p", {}, "On a march"), bar({ progress: s.progress, ticks: s.back })]
          : s.hours ? isDone ? h("footer", {}, h("button", { class: "do claim", onclick: () => act("end-expedition", i) }, "Take the loot")) : [h("p", {}, "On an expedition"), bar({ progress: s.progress, ticks: s.back })]
          : s.heroes.length > 0 && h("footer", {}, h("span", {}, "Expedition"), h("span", { class: "right" }, expeditions.map(n => h("button", { class: "do plain", onclick: () => act("expedition", i, n) }, n + "h")))));
    }),
    h("p", { class: "note" }, escort.length ? `The next squad on a march takes ${escort.map(u => `${u.count} ${u.name}`).join(", ")}.` : "Units from the Training Facility go with your heroes on a march.")];
};

/** Squads that can go to a target on the map. */
function march(goal, id, defence) {
  const { squads } = state.living, { odds, tripTicks } = state.base, ready = squads.map((s, i) => ({ ...s, i })).filter(s => s.open && s.home && s.heroes.length);
  if (!ready.length) return h("p", {}, "No squad is at home.");
  return [h("ul", { class: "marches" }, ready.map(s => {
    const chance = defence > 0 && odds.find(o => s.attack / defence >= o.from);
    return h("li", { key: s.i }, faces(s.heroes), h("span", {}, h("b", {}, s.attack), chance && h("small", { class: chance.from < 1 ? "warn" : "" }, chance.label)), h("button", { class: "do", "aria-label": `Send squad ${s.i + 1}`, onclick: () => act("march", s.i, goal, id) }, "Send"));
  })), h("p", {}, `${clock(tripTicks)} each way`)];
}

function swapForm(p) {
  const goods = state.life.market.prices.filter(r => !r.locked && r.unlockPhase <= p.phase);
  const give = goods.find(r => r.id === offer.give) ?? goods[0], want = goods.find(r => r.id === offer.want && r !== give) ?? goods.find(r => r !== give);
  const amount = Math.floor(amountOf(give.code) * offer.share / 100), received = Math.floor(amount * give.price / want.price * offer.greed);
  const pick = (label, field, chosen) => choices(label, goods.map(r => ({ id: r.id, name: icon(r.code, r.name), title: r.name })), chosen.id, id => { offer[field] = id; show(); });
  return h("div", { class: "swap" }, h("h3", {}, `You give ${short(amount)} ${give.name.toLowerCase()}`), pick("You give", "give", give), choices("Amount", [10, 25, 50].map(n => ({ id: n, name: n + "%" })), offer.share, n => { offer.share = n; show(); }),
    h("h3", {}, `You get ${short(received)} ${want.name.toLowerCase()}`), pick("You get", "want", want), choices("Price", [[.8, "Generous"], [1, "Fair"], [1.2, "Greedy"]].map(([id, name]) => ({ id, name })), offer.greed, n => { offer.greed = n; show(); }),
    h("button", { class: "do", disabled: !amount || !received, onclick: () => { isTrading = false; act("swap", p.id, give.id, amount, want.id, received); } }, "Send the offer"));
}
const offer = { give: "ENERGY", want: "DATA", share: 25, greed: 1 };

// --- Missions ---

PANELS.missions = () => {
  const { missions: m, squads } = state.living, ready = squads.map((s, i) => ({ ...s, i })).filter(s => s.open && s.home && s.heroes.length).sort((a, b) => b.power - a.power)[0];
  const first = m.next - (m.next - 1) % m.stages;
  return [h("h2", {}, m.chapter, h("em", {}, "Mission " + m.next)),
    h("ol", { class: "stages" }, Array.from({ length: m.stages }, (_, i) => h("li", { class: (first + i < m.next ? "won" : first + i === m.next ? "now" : "") + (i === m.stages - 1 ? " chief" : "") }, i === m.stages - 1 ? "☠" : first + i))),
    h("article", { class: "duel" }, ready ? faces(ready.heroes) : h("span", {}, "No squad at home"), h("div", {}, h("b", { class: ready?.power >= m.need ? "" : "warn" }, ready?.power ?? 0), h("small", {}, "your power")), h("div", {}, h("b", {}, m.need), h("small", {}, m.boss ? "boss" : "needed"))),
    h("button", { class: ready?.power >= m.need ? "do claim big" : "do big", disabled: !ready || ready.power < m.need, onclick: () => Show.battle(ready, () => act("fight", ready.i)) }, m.boss ? "Fight the boss" : "Fight"),
    ready && ready.power < m.need && h("div", { class: "two" }, h("button", { class: "do plain", onclick: () => go("heroes", "team") }, "Train heroes"), h("button", { class: "do plain", onclick: () => go("bag", "gear") }, "Equipment")),
    h("h2", {}, "Spoils", h("em", {}, `${short(m.goldPerHour)} gold per hour`)),
    h("article", { class: "card spoils" }, Heroes.picture("GOLD"), h("div", {}, h("h3", { class: "count" }, short(m.gold)), track(m.full, 1), h("p", {}, m.full >= 1 ? "Full" : `Full in ${span(Math.max(0, m.hours / Math.max(m.full, 1e-9) - m.hours) * 3600)}`)),
      h("button", { class: m.full >= .1 ? "do claim" : "do", disabled: m.gold < 1, onclick: () => act("spoils") }, "Collect"))];
};

// --- Shop ---

function dealCard(d, order, ticks) {
  return h("article", { key: order + d.name, class: `deal${order === "flash" ? " flash" : ""}${d.sold ? " locked" : ""}` }, h("span", { class: "off" }, `−${d.discount}%`), h("h3", {}, d.name, ticks > 0 && h("em", {}, left(ticks))),
    h("div", { class: "chips" }, d.prizes.map(prizeChip)), h("footer", {}, h("s", {}, short(d.normal)), h("button", { class: "do gem", disabled: d.sold || !hasCoins("DIAMONDS", d.price), onclick: () => act("deal", order) }, d.sold ? "Bought" : coin("DIAMONDS", d.price, hasCoins("DIAMONDS", d.price)))));
}

PANELS.offers = () => {
  const { shop } = state.living;
  return [shop.flash && [h("h2", {}, "Flash offer"), dealCard(shop.flash, "flash", shop.flashTicks)],
    h("h2", {}, "Offers", h("em", {}, "New in " + left(shop.newDeals))), shop.deals.map((d, i) => dealCard(d, String(i))),
    h("h2", {}, "Always there"), h("div", { class: "shelf" }, shop.items.map(i => h("button", { key: i.id, class: "item " + i.prize.rarity.toLowerCase(), disabled: !hasCoins("DIAMONDS", i.price), title: i.prize.name, onclick: () => act("buy", i.id) },
      Heroes.picture(i.prize.kind, i.prize.id, i.prize.rarity, i.prize.name), h("small", {}, i.prize.name), coin("DIAMONDS", i.price, hasCoins("DIAMONDS", i.price)))))];
};

// --- Bag ---

PANELS.items = () => {
  const { bag } = state.living, caches = bag.caches.filter(c => c.count), boosters = bag.boosters.filter(b => b.count);
  return [caches.length > 0 && [h("h2", {}, "Caches"), caches.map(c => h("article", { key: c.id, class: "card " + c.rarity.toLowerCase() }, Heroes.picture("CACHE", c.id), h("div", {}, h("h3", {}, c.name), h("p", {}, "×" + c.count)),
      h("span", { class: "right" }, h("button", { class: "do claim", onclick: () => act("open", c.id, 1) }, "Open"), c.count > 1 && h("button", { class: "do plain", onclick: () => act("open", c.id, Math.min(10, c.count)) }, c.count > 10 ? "Open 10" : "Open all")))),],
    boosters.length > 0 && [h("h2", {}, "Boosters"), boosters.map(b => h("article", { key: b.id, class: "card " + b.rarity.toLowerCase() }, Heroes.picture("BOOSTER", b.id), h("div", {}, h("h3", {}, b.name, h("em", {}, "×" + b.count)), h("p", {}, b.effect)),
      !b.speedUp && h("button", { class: "do", onclick: () => act("use", b.id) }, "Use")))],
    !caches.length && !boosters.length && [h("h2", {}, "Your bag is empty"), h("p", { class: "note" }, "Goals, missions and expeditions fill it.")]];
};

PANELS.gear = () => {
  const { gear } = state.living, order = [...gear].sort((a, b) => RARITIES.indexOf(b.rarity) - RARITIES.indexOf(a.rarity) || b.bonus - a.bonus), chosen = gear.find(g => g.id === gearOpen);
  const old = rarity => gear.some(g => !g.hero && RARITIES.indexOf(g.rarity) <= RARITIES.indexOf(rarity));
  return [h("h2", {}, plural(gear.length, "piece")), gear.length ? [h("div", { class: "deals three" }, h("button", { class: "do", onclick: () => act("auto-equip") }, "Wear the best"),
      h("button", { class: "do plain", disabled: !old("COMMON"), onclick: () => act("scrap-all", "COMMON") }, "Sell common"), h("button", { class: "do plain", disabled: !old("RARE"), onclick: () => act("scrap-all", "RARE") }, "Sell up to rare")),
    chosen && gearCard(chosen), h("div", { class: "gears" }, order.map(g => gearButton(g, () => { gearOpen = gearOpen === g.id ? null : g.id; show(); }, g.id === gearOpen)))] : h("p", { class: "note" }, "Missions, caches and expeditions bring equipment.")];
};

// --- Boss ---

const bossFace = () => h("svg", { class: "boss-face", viewBox: "0 0 100 100", role: "img", "aria-label": state.living.boss.name ?? "" }, [["M14 30 L30 8 L40 24 H60 L70 8 L86 30 L92 62 L70 92 H30 L8 62Z", "#2b1218"], ["M20 34 L50 28 L80 34 L84 58 L66 84 H34 L16 58Z", "#4a1a22"], ["M24 42 L46 50 L42 58 L26 54ZM76 42 L54 50 L58 58 L74 54Z", "#ff4d3d"], ["M36 68H64L60 78H40Z", "#120a0d"]].map(([d, fill]) => h("path", { d, fill, stroke: "none" })),
  h("path", { d: "M42 68V78M50 68V78M58 68V78M50 28V46", stroke: "#ff8a6b", "stroke-width": 1.5 }));

function bossMark() {
  const { boss } = state.living;
  $("#boss").onclick = () => go("city", "boss");
  return [bossFace(), h("b", {}, boss.name), track(boss.health, boss.maxHealth)];
}

PANELS.boss = () => {
  const { boss } = state.living;
  return [h("h2", {}, boss.here ? boss.name : "NovaCorp prepares a machine", h("em", {}, boss.here ? "Leaves in " + left(boss.ticks) : left(boss.ticks))),
    boss.here && [h("div", { class: "arena" }, bossFace(), track(boss.health, boss.maxHealth), h("p", {}, `${short(boss.health)} of ${short(boss.maxHealth)}`)), march("BOSS", 0, -1)],
    !boss.here && h("p", { class: "note" }, "All players fight it together. The best fighter gets a vault, and all others who hit it get a case."),
    boss.damage.length > 0 && [h("h2", {}, boss.here ? "Damage" : "Damage to the last one"), h("ol", { class: "later" }, boss.damage.map(p => h("li", {}, h("span", { class: "who", owner: ownerColour(p.id) }, p.name), h("span", {}, short(p.damage)))))]];
};

// --- Start ---

function cityStart(s) {
  if (s.city) return [h("button", { class: "do big claim", onclick: () => act("city") }, "Open your city", h("small", {}, `${s.city.name}, ${s.city.stars ? plural(s.city.stars, "star") + ", " : ""}phase ${s.city.phase}, ${plural(s.city.heroes, "hero", "heroes")}`))];
  const origin = s.origins.find(o => o.id === draft.origin);
  return [s.cityBroken && h("p", { class: "warn" }, "Your saved city does not open. If you begin a new one, the old file stays in the folder."),
    h("p", { class: "pitch" }, "A city that never ends. Collect heroes, dress them, send your squads out, and close the game when you like: the city and your rivals continue without you."),
    h("form", { onsubmit: event => { event.preventDefault(); act("city", draft.name || " ", draft.origin); } },
      h("label", { class: "field" }, h("h3", {}, "Your name"), h("input", { maxlength: s.nameLength, value: draft.name, autocomplete: "off", spellcheck: "false", oninput: e => { draft.name = e.target.value; } })),
      h("div", { class: "field" }, h("h3", {}, "Origin"), choices("Origin", s.origins, draft.origin, id => { draft.origin = id; show(); }), h("p", {}, origin.effect)),
      h("button", { class: "do big claim" }, "Begin"))];
}
