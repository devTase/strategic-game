"use strict";
/* The buildings that only the player has, from the well to the treasury: how many a town can have, their orders, and how far they reach. */
const Works = {
  /** The lighthouse stands so near to the sea. */
  COAST: 4,
  ruleOf: name => Realm.rules.works[name],

  /** Why the town cannot build one more of these, or null. */
  full(name) {
    const most = Works.ruleOf(name)?.most; if (!most) return null;
    const count = [...Realm.sites.values()].filter(s => s.owner === 0 && s.structure === name).length;
    return count < most ? null : most === 1 ? "Your town has one, and it can have only one" : `Your town has all ${most}`;
  },

  place(name) {
    const reason = Works.full(name);
    if (reason) Main.refuse(`${reason}.`); else Main.place(name);
  },

  /** False for a tile that is too far from the sea for a lighthouse. */
  isNearSea(x, y) {
    for (let ty = y - Works.COAST; ty <= y + Works.COAST; ty++) for (let tx = x - Works.COAST; tx <= x + Works.COAST; tx++) if (tx >= 0 && ty >= 0 && tx < Realm.rules.size && ty < Realm.rules.size && Ground.codeAt(tx, ty) === "o") return true;
    return false;
  },

  /** What this building does now, in numbers. */
  fact: site => Realm.state.works.facts[site.id],

  orders(site, put) {
    if (site.owner !== 0 || site.built < 1) return;
    if (site.structure === "TAVERN" && Realm.state.works.tavern) {
      const { waiting, next, offers } = Realm.state.works.tavern;
      offers.forEach(([kind, price], i) => put(i, { picture: `unit:${kind}`, mark: waiting || null, label: `Hire: ${Realm.rules.kinds[kind].label}`, price, stats: Realm.rules.kinds[kind], text: next ? `The next mercenary comes in ${clock(next)}` : null, needs: waiting ? null : "Nobody waits at the tables", act: () => Works.hire(site, kind) }));
    }
    if (site.structure === "BEACON") put(0, { picture: "sign:horn", label: "Call the soldiers", text: "All soldiers without work, up to 90 tiles away, march to this beacon", act: () => Works.call(site) });
    if (site.structure === "MENAGERIE") put(0, { picture: "sign:egg1", label: "Companions", act: () => Stable.open() });
    if (site.structure === "TRAINING_YARD") put(0, { picture: `hero:${Realm.state.heroes[0]?.id ?? "ODO"}`, label: "Heroes", act: () => Hall.open() });
  },
  async hire(site, kind) { if (await Main.order("hire", site.id, kind)) Sound.play("coin"); },
  async call(site) { if (await Main.order("callguards", site.id)) Sound.play("horn"); },

  /** A ring on the ground shows how far a chosen building reaches, or the one on the mouse. */
  draw(g, toPlane) {
    const chosen = Realm.selection.size === 1 && Realm.sites.get([...Realm.selection][0]), ghost = Realm.ghost;
    const one = ghost ?? (chosen?.owner === 0 ? chosen : null), range = one && Works.ruleOf(one.structure)?.range; if (!range) return;
    const half = Realm.rules.structures[one.structure].size / 2, [x, y] = toPlane(one.x + half, one.y + half);
    g.save(); g.setLineDash([10, 8]); g.lineWidth = 2; g.strokeStyle = "rgb(255 230 160 / .75)"; g.fillStyle = "rgb(255 230 160 / .06)"; g.beginPath(); g.ellipse(x, y, range * 45.25, range * 22.63, 0, 0, 7); g.fill(); g.stroke(); g.restore();
  },
};
