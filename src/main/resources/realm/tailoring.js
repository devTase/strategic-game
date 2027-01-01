"use strict";
/* The clothes in the window of a hero: who chooses some sees the hero in them first. */
const Tailoring = {};
{
  const OWN = "OWN";
  let owned = new Set(), origins = {}, looking = null, tried = null, hero = null;
  const pic = (name, props) => Panel.picture(name, props), ruleOf = id => Realm.rules.decor.attires.find(a => a.id === id), wornBy = id => Attire.worn[id] ?? OWN;

  function receive(decor) {
    owned = new Set(decor.clothes); origins = decor.origins; const before = JSON.stringify(Attire.worn); Attire.worn = decor.worn; if (before !== JSON.stringify(decor.worn)) repaint();
  }
  /** Each picture of a hero that is on the page now shows the new clothes. */
  function repaint() {
    for (const canvas of document.querySelectorAll("canvas")) if (canvas.known?.picture?.startsWith("hero:")) Pictures.paint(canvas, canvas.known.picture);
  }

  /** What the player looks at: the clothes below the mouse, or the ones that the town does not have yet, or the ones that the hero wears. */
  const shownFor = x => looking ?? tried ?? wornBy(x.id);
  function portrait(x, rarity) {
    if (hero !== x.id) { hero = x.id; looking = tried = null; }
    return pic(`hero:${x.id}:0:${shownFor(x)}`, { class: `portrait ${rarity}` });
  }
  function look(id) { looking = id; Hall.draw(); }
  async function choose(x, id) {
    if (id !== OWN && !owned.has(id)) { tried = tried === id ? null : id; Hall.draw(); return; }
    tried = null; if (id !== wornBy(x.id) && await Main.order("wear", x.id, ...(id === OWN ? [] : [id]))) Sound.play("dress"); Hall.draw();
  }
  /** The town buys the clothes, and the hero who tried them puts them on. */
  async function buy(x, id) { if (!await Main.order("tailor", id)) return; tried = null; if (await Main.order("wear", x.id, id)) Sound.play("dress"); }

  const labelOf = id => id === OWN ? "Own clothes" : ruleOf(id).label;
  function choice(x) {
    const one = id => {
      const rule = ruleOf(id), isMine = id === OWN || owned.has(id);
      return h("button", { key: id, class: isMine ? null : "missing", "aria-label": labelOf(id), "aria-pressed": String(wornBy(x.id) === id), onclick: () => choose(x, id), onpointerenter: () => look(id), onpointerleave: () => look(null) }, rule?.tone ? h("i", { ink: rule.tone }) : pic(`attire:${x.id}:${id}`));
    };
    return h("section", { class: "clothes", key: "clothes", "aria-label": "Clothes" }, h("div", {}, [OWN, ...Realm.rules.decor.attires.map(a => a.id)].map(one)), caption(x, shownFor(x)));
  }
  function caption(x, id) {
    const rule = ruleOf(id), isMissing = id !== OWN && !owned.has(id);
    return h("p", {}, h("b", {}, labelOf(id)), isMissing && (rule.gems ? h("button", { key: "buy", class: `main ${Realm.state.gems < rule.gems && !Realm.state.isAdmin ? "poor" : ""}`, disabled: looking != null && looking !== tried, onclick: () => buy(x, id) }, pic("sign:gem"), rule.gems) : h("span", { key: "origin" }, origins[id])));
  }
  /** The head and the shoulders of a hero in some clothes, for a small button. */
  function paint(g, id, attire, size) {
    const k = size / 18.5; g.translate(size * .48, size * 1.66); g.scale(k, k);
    Figures.draw(g, { kind: "HERO", hero: id, attire, colour: colourOf(0), heading: .6, step: null, act: null, load: null, tool: "none" });
  }

  Object.assign(Tailoring, { receive, portrait, choice, paint });
}
