"use strict";
/* The animals in the stable window, by category. */
const Beasts = {};
{
  const pic = (name, props) => Panel.picture(name, props);
  /** The animal whose choice of a hero is open, or null. */
  let picking = null;

  const whereIs = id => Realm.rules.story.chapters.some(c => c.bounty.beast === id) ? "Comes with the story" : "Still in an egg";
  /** A card for each animal that the town has, and a shadow for each other one. {@code draw} draws the window again. */
  function category(rarity, label, own, draw) {
    const all = Object.entries(Realm.rules.beasts).filter(([, rule]) => rule.rarity === rarity);
    if (!all.length) return false;
    const mine = all.filter(([id]) => own.has(id)), others = all.filter(([id]) => !own.has(id));
    return h("section", { key: rarity, class: `kind ${rarity}` }, h("h2", {}, label, h("small", {}, `${mine.length}/${all.length}`)),
      mine.length > 0 && h("ul", { class: "beasts" }, mine.map(([id, rule]) => card(id, rule, own.get(id), draw))),
      others.length > 0 && h("ul", { class: "shadows" }, others.map(([id, rule]) => h("li", { key: id, title: whereIs(id), "aria-label": whereIs(id) }, pic(`pet:${rule.kind}:1`)))));
  }

  function card(id, rule, pet, draw) {
    const master = pet.master && Realm.state.heroes.some(x => x.id === pet.master) ? pet.master : null, name = rule.names[pet.stage];
    return h("li", { key: id, class: rule.rarity }, pic(`pet:${rule.kind}:${pet.stage}`), h("div", {}, h("h3", {}, name), h("p", { class: "level" }, `Level ${pet.level}`, pet.next > 0 && h("small", {}, `Grows at ${pet.next}`)), Panel.meter(pet.experience, true),
        h("ul", { class: "stats" }, h("li", { title: "Health" }, pic("sign:heart"), pet.hp), h("li", { title: "Attack" }, pic("sign:attack"), pet.attack), pet.rest > 0 && h("li", { class: "warn" }, `Rests ${clock(pet.rest)}`))),
      h("button", { class: "mini master", "aria-expanded": String(picking === id), "aria-label": `The hero of ${name}`, title: master ? `Follows ${Realm.rules.heroes[master].label}` : "Follows no hero", onclick: () => { picking = picking === id ? null : id; draw(); } }, pic(master ? `hero:${master}` : "sign:unknown")),
      h("p", { class: "knack" }, rule.effect[pet.stage]), picking === id && masters(id, pet, name, draw));
  }

  function masters(id, pet, name, draw) {
    const heroes = Realm.state.heroes;
    return h("div", { class: "masters", role: "group", "aria-label": `The hero of ${name}` }, heroes.length ? heroes.map(x => choice(id, pet, x, draw)) : h("p", {}, "Goes with a hero, and you have none yet"));
  }

  function choice(id, pet, hero, draw) {
    const isMine = pet.master === hero.id, other = Realm.state.pets.find(p => p.master === hero.id && p !== pet);
    const title = `${Realm.rules.heroes[hero.id].label}${other ? `, now with ${Realm.rules.beasts[other.beast].names[other.stage]}` : ""}`;
    const follow = async () => { picking = null; if (await Main.order(...(isMine ? ["follow", id] : ["follow", id, hero.id]))) Sound.play("order"); draw(); };
    return h("button", { key: hero.id, class: `mini ${other ? "taken" : ""}`, "aria-pressed": String(isMine), title, onclick: follow }, pic(`hero:${hero.id}`));
  }

  Object.assign(Beasts, { category, forget: () => { picking = null; } });
}
