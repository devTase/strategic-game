"use strict";
/* The villagers without work: one button selects all of them, and a key shows one after the other. */
const Idlers = (() => {
  let last = 0;
  const all = () => [...Realm.units.values()].filter(u => u.owner === 0 && u.kind === "VILLAGER" && u.task === "IDLE").sort((a, b) => a.id - b.id);
  function show(idle) { const unit = idle.find(u => u.id > last) ?? idle[0]; last = unit.id; MapView.look(unit.x, unit.y); return unit; }

  /** Selects the next one, and shows the place. */
  function next() { const idle = all(); if (idle.length) Main.choose([show(idle).id]); }
  /** Selects all of them. While they are selected, each click shows the place of the next one. */
  function choose() {
    const idle = all(), isSame = idle.length === Realm.selection.size && idle.every(u => Realm.selection.has(u.id)); if (!idle.length) return;
    if (isSame) show(idle); else Main.choose(idle.map(u => u.id));
  }
  return { next, choose };
})();
