"use strict";
/* The moments of joy: a new level of beauty, a rare ornament, new clothes. Each one is a short show with its own sound, in the line of the other prizes. */
const Joys = {};
{
  const V = Voices, S = Sound.SOUNDS, { either, row } = Sound.parts, { poly, oval, stroke } = Pictures.pen, PETALS = 18;
  let last = 0;
  const pic = (name, props) => Panel.picture(name, props), labelsOf = (list, rules) => list.map(id => rules.find(r => r.id === id).label).join(", ");

  /** All that came at one moment is one show. Those from before the page opened do not come again. */
  function receive(joys, isStart) {
    for (const joy of joys) if (joy.number > last && !isStart) Hall.celebrate(joy, show);
    last = Math.max(isStart ? 0 : last, ...joys.map(j => j.number));
  }
  function show(joy, box, close) {
    const { ornaments, attires } = Realm.rules.decor, isBeauty = Boolean(joy.beauty), isCloth = !isBeauty && !joy.ornaments.length, hero = Realm.state.heroes[0]?.id ?? "ODO";
    const [small, big] = isBeauty ? ["Your town is now a", joy.beauty] : isCloth ? ["New clothes", labelsOf(joy.clothes, attires)] : ["New ornament", labelsOf(joy.ornaments, ornaments)], more = [!isCloth && labelsOf(joy.clothes, attires), isBeauty && labelsOf(joy.ornaments, ornaments)].filter(Boolean).join(", ");
    patch(box, h("button", { key: `joy${joy.number}`, class: `find joy ${isBeauty ? "LEGENDARY" : "EPIC"}`, onclick: () => { close(); if (joy.clothes.length) Hall.open(); } }, h("span", { class: "rays" }), isBeauty && h("span", { class: "petals", "aria-hidden": "true" }, Array.from({ length: PETALS }, (_, i) => h("i", { fill: `${i * 360 / PETALS}deg` }))),
      pic(isBeauty ? "sign:beauty" : isCloth ? `hero:${hero}:0:${joy.clothes[0]}` : `ornament:${joy.ornaments[0]}`), h("span", { class: "words" }, h("small", {}, small), h("b", {}, big), more && h("span", {}, more), joy.gems > 0 && h("span", { class: "extra" }, pic("sign:gem"), `+${joy.gems}`))));
    Sound.play(isBeauty ? "beauty" : isCloth ? "silk" : "charm");
  }

  Object.assign(S, {
    /** A small thing goes into soft ground. */
    plant: (c, o, t) => {
      V.hiss(c, o, t, { f: 540, q: .9, len: .13, level: .34, rise: .02 }); V.tone(c, o, t + .02, { f: 170, to: 95, len: .1, level: .2 }); row(c, o, t + .1, [78, 85], .07, .07, .7);
    },
    pave: (c, o, t) => {
      for (let i = 0; i < 4; i++) {
        V.hiss(c, o, t + i * .07, { f: either(1300, 2300), q: 2.4, len: .05, level: .24 }); V.tone(c, o, t + i * .07, { f: either(240, 330), to: 180, len: .05, level: .12 });
      }
    },
    sweep: (c, o, t) => {
      V.hiss(c, o, t, { f: 1500, to: 3400, q: .8, len: .2, level: .2, rise: .07 }); V.hiss(c, o, t + .2, { f: 1400, to: 3100, q: .8, len: .24, level: .18, rise: .08 });
    },
    dress: (c, o, t) => {
      V.hiss(c, o, t, { f: 2600, to: 4800, q: .6, len: .24, level: .12, rise: .09 }); V.hiss(c, o, t + .17, { f: 3600, to: 1900, q: .6, len: .2, level: .1, rise: .05 });
      row(c, o, t + .22, [74, 81], .06, .08, .7);
    },
    silk: (c, o, t) => { S.dress(c, o, t); row(c, o, t + .3, [66, 69, 74, 78, 81, 86], .07, .13, 1.6); V.bell(c, o, t + .74, { f: 1175, len: 2, level: .06 }); },
    charm: (c, o, t) => { row(c, o, t, [62, 69, 74, 76, 81], .09, .14, 1.9); V.bell(c, o, t + .45, { f: 880, len: 2.6, level: .09 }); row(c, o, t + .7, [86, 90, 93], .11, .08, 1.4); },
    /** The birds wake up, and the bells of the town ring. */
    beauty: (c, o, t) => {
      for (const x of [0, .32, 1.9]) for (let i = 0; i < 3; i++) V.tone(c, o, t + x + i * .1, { f: either(2500, 3200), to: either(3300, 4000), len: .08, level: .03, rise: .02 });
      row(c, o, t + .2, [62, 66, 69, 74, 78, 81, 86], .1, .14, 2); [[587, .9], [740, 1.2], [880, 1.5], [1175, 1.8]].forEach(([f, x]) => V.bell(c, o, t + x, { f, len: 2.8, level: .09 }));
      for (const n of [50, 57, 62, 66]) V.horn(c, o, t + 1.8, n, .045, 1.5);
    },
  });

  Object.assign(Pictures.SIGNS, {
    beauty() {
      for (const [x, y] of [[9, 24], [23, 24]]) { oval(x, y, 5.6, 2.8, "#4f7a3e"); oval(x - .6, y - .8, 3.4, 1.2, "#86b060"); } stroke([[16, 18], [16, 30]], "#4f7a3e", 2.4);
      for (let i = 0; i < 6; i++) { const a = i * 1.047 - .52; oval(16 + Math.cos(a) * 7, 12 + Math.sin(a) * 7, 4.9, 4.9, i % 2 ? "#f0a0b4" : "#f8c4d0"); }
      oval(16, 12, 4.4, 4.4, "#e0a53a"); oval(14.8, 10.8, 1.9, 1.7, "#ffe08a");
    },
    broom() {
      stroke([[26, 3], [14, 17]], "#8a5a30", 3); stroke([[25, 3.4], [13.6, 16.4]], "#c08a50", 1); poly([[10, 14], [18, 20], [13, 30], [1, 25]], "#d8b25c");
      for (const [a, b] of [[4, 25.6], [7, 27], [10, 28.4]]) stroke([[12 + a * .25, 18], [a, b]], "#8a6a2a", 1); stroke([[9.6, 15], [17.6, 21]], "#8c2f2a", 2.6);
      oval(22, 27, 3, 1.6, "#a89a84"); oval(27, 24, 1.9, 1.1, "#a89a84");
    },
    /** Arrows to all four sides. */
    shift() {
      stroke([[16, 7], [16, 25]], "#e8cf8a", 3.4); stroke([[7, 16], [25, 16]], "#e8cf8a", 3.4);
      for (const [x, y] of [[0, -1], [1, 0], [0, 1], [-1, 0]]) {
        const tip = [16 + x * 14, 16 + y * 14], foot = [16 + x * 7.4, 16 + y * 7.4];
        poly([tip, [foot[0] - y * 5.4, foot[1] + x * 5.4], [foot[0] + y * 5.4, foot[1] - x * 5.4]], y < 0 || x < 0 ? "#fff0c0" : "#d8b25c");
      }
    },
    return() { stroke([[26, 25], [26, 15], [22, 11], [8, 11]], "#e8cf8a", 3.6); poly([[2, 11], [12, 3], [12, 19]], "#e8cf8a"); poly([[2, 11], [12, 3], [12, 11]], "#fff0c0"); },
  });
  Object.assign(Joys, { receive, show });
}
