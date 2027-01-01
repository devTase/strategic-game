"use strict";
/* The clan: a tab in the window of the other towns. Who is in it, its banner, its level, its help and its boss. The fight is in clanfight.js. */
const Clan = { rules: null };
{
  const pic = (name, props) => Panel.picture(name, props), number = n => n.toLocaleString("en-US"), GOODS = ["FOOD", "WOOD", "GOLD", "STONE"];
  const now = () => Realm.state?.clan, own = () => now()?.clan, bossOf = id => Clan.rules.bosses[id], act = (...parts) => Main.order("clan", ...parts);
  /** What the player chooses for his own clan, the people for the next attack, and if the page asks him before he leaves. */
  const wish = { weave: "HALVES", emblem: "OAK", cloth: 0, ink: 1 };
  let heroes = null, squad = 0, isAsked = false, isMaking = false, refusal = null, level = null, fell = null;

  /** Prizes, a boss that is over, and a member that asks: all of them wait for the player. */
  const waiting = () => { const s = now(); return s ? (s.clan?.waits ?? 0) + s.falls.length + (s.plea ? 1 : 0) : 0; };
  const has = id => Boolean(own()?.towns.some(t => t[0] === id));
  const left = id => now().left.find(([town]) => town === id)?.[1] ?? 0, done = id => now().chase?.done.find(([town]) => town === id)?.[1] ?? 0;
  /** The part of the boss that a town took, and a small light for each attack that it has left. */
  const percentOf = id => Math.round(done(id) / now().chase.most * 100), lights = (id, most) => Array.from({ length: most }, (_, i) => h("i", { class: i < left(id) ? "on" : null }));

  /** Who gives the last blow sees the fall at once. */
  const fights = () => { const f = now()?.fight; return f && !(f.isOver && f.health <= 0 && now().falls.length) ? f : null; };

  function receive(s, isStart) {
    if (isStart) { Clan.rules = s.clanRules; heroes = null; level = null; fell = null; isMaking = isAsked = false; refusal = null; }
    ClanFight.receive(s.clan.fight, isStart);
    const present = s.clan.clan?.level ?? null; if (level != null && present > level) Sound.play("clanlevel"); level = present;
  }

  async function join(...parts) {
    refusal = null;
    if (await act(...parts)) { isMaking = false; Sound.play("fellowship"); } else refusal = Main.refusal;
    Council.draw();
  }
  async function please(id) { refusal = null; if (await act("invite", id)) Sound.play("fellowship"); else refusal = Main.refusal; Council.draw(); }
  async function help(...parts) { if (await act(...parts)) Sound.play("coin"); }

  /** Real days begin at midnight. */
  function tomorrow() {
    const from = new Date(), midnight = new Date(from.getFullYear(), from.getMonth(), from.getDate() + 1);
    const minutes = Math.ceil((midnight - from) / 60000), hours = Math.floor(minutes / 60);
    return [hours && `${hours} h`, `${minutes % 60} min`].filter(Boolean).join(" ");
  }

  /** The top of the window with its two tabs. "offers" is the number of towns that wait for an answer. */
  function header(isClan, offers) {
    const tab = (label, is, count) => h("button", { key: label, role: "tab", "aria-selected": String(isClan === is), onclick: () => Council.turn(is) }, label, count > 0 && h("b", {}, count));
    return h("header", { key: "head" }, h("div", { class: "tabs", role: "tablist" }, tab("Other towns", false, offers), tab("Clan", true, waiting())), h("span", { class: "purse" }, Realm.state.stock.map((amount, i) => [pic(`stuff:${i}`), number(amount)])), h("button", { class: "plain close", onclick: Council.close }, "Close"));
  }

  function draw() {
    const s = now();
    if (fights()) return ClanFight.draw(() => act("retreat"));
    if (s.falls.length) return fall(s.falls[0]);
    return h("div", { key: "clan", class: "book clan" }, Council.header(), own() ? home(own()) : lobby(s));
  }

  // --- Without a clan

  function lobby(s) {
    return h("div", { key: "lobby", class: "lobby" }, s.hold && h("p", { class: "hold" }, s.hold),
      h("ul", { class: "clans", "aria-label": "Clans near you" }, s.offers.map(c => h("li", { key: c.number }, pic(Banners.nameOf(c.banner, c.level)),
        h("div", {}, h("h2", {}, Words.keep(c.name)), h("p", { class: "soft" }, `Level ${c.level}`), h("ul", { class: "folk" }, c.towns.map(t => h("li", { key: t[0] }, Persona.badge(t[0]), t[1])))),
        h("button", { class: "main", disabled: Boolean(s.hold), onclick: () => join("join", c.number) }, "Join")))),
      !s.hold && (isMaking ? maker() : h("button", { key: "make", class: "own", onclick: () => { isMaking = true; Council.draw(); } }, "Make your own clan")));
  }
  function maker() {
    const nameNow = (more = {}) => { const w = { ...wish, ...more }; return Banners.nameOf([w.weave, w.emblem, w.cloth, w.ink], 1); }, set = more => { Object.assign(wish, more); Council.draw(); };
    const choice = (label, list, key) => h("div", { class: "choice", role: "group", "aria-label": label }, list.map(x => h("button", { key: x, type: "button", "aria-pressed": String(wish[key] === x), "aria-label": x.toLowerCase(), onclick: () => set({ [key]: x }) }, pic(nameNow({ [key]: x })))));
    const inks = (label, key, other) => h("div", { class: "inks", role: "group", "aria-label": label }, Banners.NAMES.map((name, i) => h("button", { key: i, type: "button", ink: Banners.COLOURS[i][0], disabled: wish[other] === i, "aria-pressed": String(wish[key] === i), "aria-label": name, title: name, onclick: () => set({ [key]: i }) })));
    return h("form", { key: "maker", class: "maker", onsubmit: e => { e.preventDefault(); const name = e.target.querySelector("input").value.trim(); join("found", name, wish.weave, wish.emblem, wish.cloth, wish.ink); } },
      pic(nameNow(), { class: "large" }), h("div", {},
        h("label", {}, refusal ? h("strong", { role: "alert" }, refusal) : h("span", {}, "Name"), h("input", { "aria-label": "Name of the clan", type: "text", maxlength: Clan.rules.longest, autocomplete: "off", spellcheck: "false" })),
        choice("Sign", Clan.rules.emblems, "emblem"), choice("Pattern", Clan.rules.weaves, "weave"), h("div", { class: "both" }, inks("First colour", "cloth", "ink"), inks("Second colour", "ink", "cloth"))),
      h("button", { class: "main" }, "Make the clan"));
  }

  // --- In a clan

  function home(c) {
    return h("div", { key: "home", class: "home" }, h("section", { class: "kin" }, crest(c), members(c), c.towns.length > 1 && aid()), lair(), leave());
  }

  function crest(c) {
    const prize = c.waits > 0 && c.level - c.waits + 1, royal = l => l % Clan.rules.royal === 0, chest = l => pic(royal(l) ? "sign:royal" : "sign:chest");
    return h("div", { class: "crest" }, h("canvas", { id: "crest", "aria-hidden": "true" }), h("div", {}, h("h2", {}, Words.keep(c.name)), h("p", {}, `Level ${c.level}`, c.next > 0 && h("span", {}, `${number(c.points)}/${number(c.next)}`)),
      c.next > 0 && h("div", { class: "track", "aria-label": "Points" }, h("i", { fill: `${(c.points - c.from) / (c.next - c.from) * 100}%` })),
      prize ? h("button", { key: "prize", class: "main calls", "aria-label": `Take the prize for level ${prize}`, onclick: () => act("level") }, pic("sign:gem"), Clan.rules.gems, chest(prize), c.waits > 1 && h("b", {}, c.waits))
        : c.next > 0 && h("p", { key: "next", class: "soon", title: `Prize for level ${c.level + 1}` }, pic("sign:gem"), Clan.rules.gems, chest(c.level + 1))));
  }

  function members(c) {
    const chase = now().chase, free = Clan.rules.most - c.towns.length, isKnown = id => Realm.state.towns.some(t => t.id === id);
    const guests = free > 0 ? Realm.state.towns.filter(t => t.pact !== "RULED" && !has(t.id) && !Realm.state.lords[t.id][2]).sort((a, b) => b.trust - a.trust).slice(0, 3) : [];
    return [h("ol", { class: "members", "aria-label": "Members" }, c.towns.map(([id, name]) => h("li", { key: id, class: id ? null : "me" }, Persona.badge(id), h("b", { title: id && !isKnown(id) ? "Far from your town" : null }, name),
      chase && h("span", { class: "tries", title: "Attacks left today", "aria-label": `${left(id)} attacks left today` }, lights(id, id ? Clan.rules.others : Clan.rules.attacks)),
      chase && h("span", { class: "part" }, `${percentOf(id)}%`, h("small", {}, number(done(id))))))),
      guests.length > 0 && h("div", { class: "guests", key: "guests" }, h("h3", {}, "Invite"), guests.map(t => h("button", { key: t.id, class: t.trust < Clan.rules.trust ? "poor" : null, title: `Trust ${t.trust}/${Clan.rules.trust}`, onclick: () => please(t.id) }, Persona.badge(t.id), Realm.rules.names[t.id])), refusal && h("p", { role: "alert" }, refusal))];
  }

  function aid() {
    const { plea, askIn } = now(), gift = Clan.rules.gift;
    return h("div", { class: "aid" },
      h("h3", {}, "Ask all for", askIn > 0 && h("span", {}, clock(askIn))), h("div", { class: "asks" }, GOODS.map((stuff, i) => h("button", { key: stuff, disabled: askIn > 0, title: `Each town with ${Clan.rules.rich} or more sends ${gift}`, "aria-label": `Ask the clan for ${stuff.toLowerCase()}`, onclick: () => help("ask", stuff) }, pic(`stuff:${i}`), gift))),
      plea && h("div", { key: "plea", class: "plea" }, Persona.badge(plea.town), h("p", {}, `${own().towns.find(t => t[0] === plea.town)?.[1]} asks for`, h("span", { class: "sum" }, pic(`stuff:${plea.stuff}`), gift)), h("button", { class: "main", disabled: Realm.state.stock[plea.stuff] < gift, onclick: () => help("aid", "yes") }, "Give"), h("button", { onclick: () => act("aid", "no") }, "Refuse")));
  }

  /** The boss, and who attacks it. */
  function lair() {
    const chase = now().chase; if (!chase) return h("section", { key: "calm", class: "lair calm" }, h("p", {}, `The next boss comes in ${tomorrow()}`));
    const rule = bossOf(chase.boss), mine = left(0);
    return h("section", { key: "lair", class: "lair" }, h("div", { class: "stage" }, h("canvas", { id: "lair", "aria-hidden": "true" }), h("h2", {}, rule.label, h("small", {}, rule.title)), h("span", { class: "days" }, chase.days === 1 ? "Last day" : `${chase.days} days left`)),
      h("div", { class: "track health", "aria-label": "Health" }, h("i", { fill: `${chase.health / chase.most * 100}%` }), h("b", {}, `${number(chase.health)}/${number(chase.most)}`)),
      h("p", { class: "blow" }, h("b", {}, rule.blow), rule.effect),
      h("p", { class: "loot", title: "Each town gets its part of the damage" }, pic("stuff:2"), number(chase.gold), pic("sign:gem"), chase.gems, pic("sign:royal"), h("small", {}, `from ${Clan.rules.parts.royal}%`), pic("sign:chest"), h("small", {}, `from ${Clan.rules.parts.chest}%`)),
      mine > 0 ? group() : h("p", { key: "rest", class: "rest" }, `0 of ${Clan.rules.attacks} attacks. New ones in ${tomorrow()}`));
  }

  function group() {
    const s = Realm.state, free = s.heroes.filter(x => x.unit >= 0).sort((a, b) => b.hp * b.attack - a.hp * a.attack), most = Clan.rules.heroes;
    if (!heroes) heroes = free.slice(0, most).map(x => x.id);
    heroes = heroes.filter(id => free.some(x => x.id === id));
    const teams = s.squads.map((x, i) => ({ ...x, i: i + 1 })).filter(x => x.count > 0 && !x.mission); if (squad && !teams.some(x => x.i === squad)) squad = 0;
    const toggle = id => { squad = 0; heroes = heroes.includes(id) ? heroes.filter(x => x !== id) : [...heroes, id].slice(-most); Council.draw(); };
    const go = () => squad ? ClanFight.start("squad", squad) : ClanFight.start("heroes", heroes.join(","));
    return h("div", { key: "group", class: "group" }, h("div", { class: "fighters", role: "group", "aria-label": `Up to ${most} heroes, or a squad` },
      free.map(x => h("button", { key: x.id, "aria-pressed": String(!squad && heroes.includes(x.id)), title: Realm.rules.heroes[x.id].label, "aria-label": `${Realm.rules.heroes[x.id].label}, level ${x.level}`, onclick: () => toggle(x.id) }, pic(`hero:${x.id}`), h("small", {}, x.level))),
      teams.map(x => h("button", { key: `squad${x.i}`, "aria-pressed": String(squad === x.i), title: `Squad ${x.i}`, "aria-label": `Squad ${x.i}, ${x.count} fighters`, onclick: () => { squad = squad === x.i ? 0 : x.i; Council.draw(); } }, pic(x.leader ? `hero:${x.leader}` : "sign:squad"), h("b", {}, x.i), h("small", {}, x.count)))),
      h("button", { class: "main calls", disabled: !squad && !heroes.length, onclick: go }, pic("sign:attack"), "Attack", h("span", { class: "tries", "aria-label": `${left(0)} attacks left today` }, lights(0, Clan.rules.attacks))));
  }

  function leave() {
    if (!isAsked) return h("button", { key: "leave", class: "quiet", onclick: () => { isAsked = true; Council.draw(); } }, "Leave the clan");
    const part = now().chase && done(0) > 0 ? `You lose your ${percentOf(0)}% of the prize. ` : "";
    return h("div", { key: "sure", class: "sure" }, h("p", {}, `${part}The peace of the clan ends after one minute.`), h("button", { class: "bad", onclick: async () => { isAsked = false; if (await act("quit")) Sound.play("order"); } }, "Leave"), h("button", { onclick: () => { isAsked = false; Council.draw(); } }, "Stay"));
  }

  // --- The end of a boss

  function fall(f) {
    const rule = bossOf(f.boss), best = [...f.shares].sort((a, b) => b[1] - a[1]), nameOf = id => own()?.towns.find(t => t[0] === id)?.[1] ?? Realm.rules.names[id];
    return h("div", { key: `fall${f.number}`, class: `book clan fell ${f.isWon ? "won-it" : ""}` }, h("div", { class: "stage" }, h("canvas", { id: "fell", "aria-hidden": "true" }), h("h1", {}, f.isWon ? `${rule.label} has fallen` : `${rule.label} goes away`)),
      h("ol", { class: "shares", "aria-label": "Damage and gold" }, best.map(([id, percent, gold]) => h("li", { key: id, class: id ? null : "me" }, Persona.badge(id), h("b", {}, nameOf(id)), h("div", { class: "track" }, h("i", { fill: `${percent}%` })), h("span", {}, `${percent}%`), h("span", {}, pic("stuff:2"), number(gold))))),
      h("p", { class: "loot" }, [[f.gold, "stuff:2"], [f.gems, "sign:gem"]].filter(([n]) => n > 0).map(([n, sign]) => h("span", {}, pic(sign), `+${number(n)}`)), f.chest && pic(f.chest === "ROYAL" ? "sign:royal" : "sign:chest")),
      h("button", { class: "main", onclick: async () => { if (now().fight) await act("retreat"); act("cheer"); } }, "To the clan"));
  }

  // --- Each frame

  function frame(at) {
    if (!Council.isOpen || !Council.isClan) return;
    const s = now(), crestBox = document.getElementById("crest"), lairBox = document.getElementById("lair"), fellBox = document.getElementById("fell");
    if (fights()) ClanFight.frame(at);
    if (crestBox && s?.clan) paintCrest(crestBox, s.clan, at);
    if (lairBox && s?.chase) Behemoths.paint(lairBox, s.chase.boss, {}, at);
    if (fellBox && s?.falls.length) paintFall(fellBox, s.falls[0], at);
    requestAnimationFrame(frame);
  }
  /** The banner has 88 x 132 points. */
  function paintCrest(canvas, { banner, level }, at) {
    const c = canvas.getContext("2d"), wide = Math.round(canvas.clientWidth * Math.min(2, devicePixelRatio || 1)), k = wide / 88;
    if (canvas.width !== wide) { canvas.width = wide; canvas.height = wide * 1.5; }
    c.setTransform(k, 0, 0, k, 0, 0); c.clearRect(0, 0, 88, 132); c.translate(44, 25); Banners.draw(c, banner, level, at);
  }
  function paintFall(canvas, { number, boss, isWon }, at) {
    if (fell?.number !== number) { fell = { number, at }; Sound.play(isWon ? "giantfall" : "warn"); }
    Behemoths.paint(canvas, boss, { gone: isWon ? Math.min(.5, (at - fell.at) / 2600) : 0, open: isWon }, at);
  }

  /** The keys of the window. In a fight they also give the orders. */
  function key(e, isClan) { if (e.key === "Escape" || e.key.toLowerCase() === "n" && e.target.localName !== "input") Council.close(); else if (isClan) ClanFight.key(e); }

  Object.assign(Clan, { receive, header, draw, frame, waiting, has, key });
}
