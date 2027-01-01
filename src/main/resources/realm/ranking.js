"use strict";
/* The list of the towns: who is in this game, and how strong each town is. */
const Ranking = {};
{
  /** The list of a world has the best towns, and the ones around the player. */
  const BEST = 3, NEXT = 5;

  /** A friend of the player has a sign. */
  function signOf(id) {
    const pact = Council.townOf(id)?.pact;
    return pact && pact !== "WAR" && h("em", { title: { ALLIANCE: "Your ally", RULED: "You rule this town" }[pact] ?? "Truce" }, Panel.picture(Conquest.signOf(pact)));
  }

  function all() {
    return Realm.state.lords.map(([, score, isFallen, level], id) => ({ id, score, isFallen, level }))
      .sort((a, b) => a.isFallen - b.isFallen || b.score - a.score || a.id - b.id).map((l, i) => ({ ...l, place: i + 1 }));
  }
  function shown() {
    const list = all(); if (!Realm.state.isWorld) return list;
    const own = list.findIndex(l => l.id === 0), first = Math.max(BEST, Math.min(own - 2, list.length - NEXT));
    if (first > BEST) list[first].isFar = true;
    return [...list.slice(0, BEST), ...list.slice(first, first + NEXT)];
  }

  function row(l) {
    const { isWorld } = Realm.state, hasWay = Realm.towns.some(t => t.owner === l.id), isMe = isWorld && l.id === 0;
    const title = l.isFallen ? "This town has fallen" : hasWay ? "Show this town" : "Nobody knows the way to this town";
    return h("li", { key: l.id, class: [l.isFallen && "gone", isMe && "me", l.isFar && "far"].filter(Boolean).join(" ") || null },
      h("button", { disabled: Boolean(l.isFallen) || !hasWay, title, onclick: () => Main.toTown(l.id) },
        isWorld && h("u", {}, l.place), Persona.badge(l.id), h("span", {}, Realm.rules.names[l.id]),
        !l.isFallen && h("small", { title: "Level of the town" }, l.level), Throne.crown(l.id), signOf(l.id), h("b", {}, l.isFallen ? "–" : l.score)));
  }

  function draw() {
    const box = document.getElementById("ranking"); box.hidden = Dock.list !== "ranking" || Realm.state.lords.length < 2;
    if (!box.hidden) patch(box, TownList.head(h("h2", {}, "Ranking")), h("ol", { id: "lords" }, shown().map(row)));
  }

  Object.assign(Ranking, { draw });
}
