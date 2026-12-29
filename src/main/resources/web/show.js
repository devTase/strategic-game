"use strict";
/* The happy moments of the living city: prizes, a fight, the return after an absence. They stand on top of the page. */
const Show = (() => {
  const still = matchMedia("(prefers-reduced-motion: reduce)").matches;
  /** Prizes of small claims fly to the purse and need no click. */
  const SMALL = ["GOLD", "DIAMONDS", "TICKETS", "POINTS", "GOODS", "BOOSTER"];
  let current = null, queue = [], opened = 0, seenReport = null, hasClosedReport = false;

  const isOpen = () => Boolean(current);

  function open(scene) {
    if (current) { queue.push(scene); return; }
    current = scene;
    opened++;
    draw();
    scene.start?.();
  }

  function close() {
    const last = current;
    if (!last || last.locked) return;
    current = null;
    last.end?.();
    if (queue.length) open(queue.shift()); else draw();
    show();
  }

  function draw() {
    const box = $("#show");
    box.hidden = !current;
    if (current) patch(box, h("div", { key: "scene" + opened, class: "scene " + (current.look ?? ""), onclick: e => { if (e.target === e.currentTarget) close(); } }, current.draw()));
    else patch(box);
  }

  // --- Prizes ---

  const best = prizes => prizes.reduce((top, p) => Math.max(top, RARITIES.indexOf(p.rarity)), 0);

  function card(p, i) {
    const hero = p.kind === "HERO" && heroOf(p.id), size = p.kind === "GEAR" ? "" : hero ? p.amount ? `+${p.amount} shards` : "New" : "×" + short(p.amount);
    return h("li", { class: p.rarity.toLowerCase() + (hero ? " person" : ""), key: "c" + i, delay: i * .11 + "s" }, h("div", {}, hero ? Heroes.portrait(hero) : Heroes.picture(p.kind, p.id, p.rarity, p.name), h("b", {}, p.name), h("small", { class: hero && !p.amount ? "new" : "" }, size)));
  }

  function prizes(reveal) {
    const top = best(reveal.prizes), isDraw = reveal.prizes.some(p => p.kind === "HERO"), count = reveal.prizes.length;
    const cache = !isDraw && state.living.bag.caches.find(c => reveal.title.endsWith(c.name) && c.name === reveal.title);
    return {
      look: RARITIES[top].toLowerCase(),
      start() { Sound.play(top === 3 ? "legend" : top === 2 ? "epic" : "loot"); if (top >= 2) sparks(top === 3 ? 90 : 40, top); },
      end() { fly(reveal.prizes); },
      draw() {
        const { draw: rules, tickets, diamonds } = state.living, more = cache && state.living.bag.caches.find(c => c.id === cache.id).count;
        const can = n => tickets >= n || diamonds >= (n === 1 ? rules.price : rules.tenPrice), again = (...order) => { queue = []; close(); act(...order); };
        return [h("i", { class: "rays", "aria-hidden": "true" }), h("h2", {}, reveal.title), h("ul", { class: "loot" + (count > 5 ? " many" : "") }, reveal.prizes.map(card)),
          h("div", { class: "after" }, isDraw && can(count === 10 ? 10 : 1) && h("button", { class: "do gem", onclick: () => again("draw", count === 10 ? 10 : 1) }, "Draw again", tickets >= (count === 10 ? 10 : 1) ? coin("TICKETS", count === 10 ? 10 : 1) : coin("DIAMONDS", count === 10 ? rules.tenPrice : rules.price)),
            more > 0 && h("button", { class: "do gem", onclick: () => again("open", cache.id, 1) }, `Open the next, ${more} left`), h("button", { class: "do claim", onclick: close }, "Continue"))];
      },
    };
  }

  function sparks(count, top) {
    if (still) return;
    const colours = top === 3 ? ["#ffb52e", "#ffe4a0", "#ff7a45"] : ["#b56bff", "#e3c8ff", "#4aa3ff"];
    for (let i = 0; i < count; i++) {
      const s = document.createElement("i"), a = Math.random() * 2 * Math.PI, d = 180 + Math.random() * 420;
      s.className = "spark";
      s.style.background = colours[i % 3];
      s.style.left = innerWidth / 2 + "px"; s.style.top = innerHeight * .42 + "px";
      $("#coins").append(s);
      s.animate([{ transform: "translate(0,0) rotate(0)", opacity: 1 }, { transform: `translate(${Math.cos(a) * d}px, ${Math.sin(a) * d * .7 + 160}px) rotate(${400 * Math.random()}deg)`, opacity: 0 }], { duration: 900 + Math.random() * 900, delay: 180, easing: "cubic-bezier(.1,.7,.4,1)", fill: "both" }).onfinish = () => s.remove();
    }
  }

  /** The coins go to their number in the header, from the last click or from the middle. */
  function fly(prizes, from = [innerWidth / 2, innerHeight * .45]) {
    if (still) return;
    let delay = 0;
    for (const p of prizes) {
      const target = $("#purse-" + p.kind) ?? (["CACHE", "BOOSTER", "GEAR"].includes(p.kind) ? [...document.querySelectorAll("#dock button")][6] : p.kind === "GOODS" ? $("#resources") : null);
      if (!target) continue;
      const to = target.getBoundingClientRect(), n = ["GOLD", "DIAMONDS"].includes(p.kind) ? 9 : 3;
      for (let i = 0; i < n; i++) {
        const s = document.createElement("span");
        s.className = "fly";
        patch(s, Heroes.picture(p.kind, p.id, p.rarity, p.name));
        s.style.left = from[0] + "px"; s.style.top = from[1] + "px";
        $("#coins").append(s);
        const x = (Math.random() - .5) * 130, y = (Math.random() - .5) * 90;
        s.animate([{ transform: "translate(0,0) scale(.4)", opacity: 0 }, { transform: `translate(${x}px, ${y}px) scale(1)`, opacity: 1, offset: .35 }, { transform: `translate(${to.left + 18 - from[0]}px, ${to.top + 14 - from[1]}px) scale(.55)`, opacity: .9 }], { duration: 850, delay: delay + i * 35, easing: "ease-in", fill: "both" }).onfinish = () => s.remove();
      }
      delay += 90;
    }
  }

  let click = null;
  addEventListener("pointerdown", e => { click = [e.clientX, e.clientY]; }, true);

  // --- Fight ---

  /** A short fight. The server has the rules: a squad with enough power always wins. */
  function battle(squad, then) {
    if (still) return then();
    const heroes = squad.heroes.map(heroOf), { missions } = state.living;
    let done = false;
    const finish = () => { if (done) return; done = true; current = null; draw(); then(); };
    open({
      look: "battle", locked: true, start() { [250, 600, 950].forEach(t => setTimeout(() => !done && Sound.play("hit"), t)); setTimeout(finish, 1500); },
      draw: () => [h("h2", {}, `Mission ${missions.next}`), h("div", { class: "field-of-battle", onclick: finish }, h("div", { class: "ours" }, heroes.map((x, i) => h("span", { key: x.id, class: x.rarity.toLowerCase(), delay: i * .35 + "s" }, Heroes.portrait(x)))),
        h("div", { class: "theirs" + (missions.boss ? " chief" : "") }, bossFace(), [0, 1, 2].map(i => h("b", { key: "d" + i, delay: .3 + i * .35 + "s" }, "−" + Math.round(missions.need * (.25 + .06 * i))))))],
    });
  }

  // --- Return ---

  function report(r) {
    return {
      look: "report", end() { hasClosedReport = true; act("close-report"); },
      draw: () => [h("h2", {}, "Your city worked for ", span(r.ticks * state.living.tickSeconds)),
        r.earned.length > 0 && h("ul", { class: "loot many" }, r.earned.map((e, i) => h("li", { class: "common", key: e.code, delay: i * .07 + "s" }, h("div", {}, h("svg", { class: "goods", viewBox: "0 0 24 24" }, h("path", { d: ICONS[e.code] })), h("b", {}, nameOfResource(e.code)), h("small", {}, "+" + short(e.amount)))))),
        r.news.length > 0 && h("ol", { class: "log" }, r.news.map(n => h("li", { class: n.kind.toLowerCase() }, h("time", {}, when(n.tick)), h("span", {}, plain(n.text))))),
        h("div", { class: "after" }, h("button", { class: "do claim", onclick: close }, "Continue"))],
    };
  }

  // --- For the page ---

  return {
    isOpen, close, battle,
    reset() { current = null; queue = []; seenReport = null; hasClosedReport = false; draw(); },
    /** The city does the time that it missed. This stands on top until it is in the present. */
    update() {
      if (!state.living) return;
      const share = state.living.caughtUp;
      if (share < 1 && !current?.wakes) { current = { wakes: true, locked: true, look: "waking", draw: () => [h("h2", {}, "Your city wakes up"), track(state.living.caughtUp, 1)] }; opened++; }
      else if (share === 1 && current?.wakes) current = null;
      draw();
    },
    /** Compares the last two states and shows what is new. */
    news(before) {
      const { reveal, report: r, caughtUp } = state.living;
      if (caughtUp < 1) return;
      if (r && r.ticks !== seenReport && !hasClosedReport) { seenReport = r.ticks; open(report(r)); }
      if (!r) { hasClosedReport = false; seenReport = null; }
      if (!before?.living || before.number !== state.number || !reveal || reveal.number === before.living.reveal?.number) return;
      if (reveal.prizes.every(p => SMALL.includes(p.kind)) && reveal.prizes.length <= 4) {
        toast(`${reveal.title}: ${reveal.prizes.map(p => `${short(p.amount)} ${p.name.toLowerCase()}`).join(", ")}`, true);
        Sound.play("coins");
        fly(reveal.prizes, click ?? undefined);
      } else open(prizes(reveal));
    },
  };
})();
