"use strict";
/* Signs and sounds of the great battles. */
{
  const { poly, oval, stroke } = Pictures.pen, dot = (x, y, colour) => { poly([[x - 2.4, y - 2.4], [x + 2.4, y - 2.4], [x + 2.4, y + 2.4], [x - 2.4, y + 2.4]], colour); };
  const LIGHT = "#f4ead0", STEEL = "#cdd4da", WOODEN = "#b98048";
  const rows = (places, colour = "#9fc4f4") => places.forEach(([x, y]) => dot(x, y, colour));
  /** A round sign for the feat of a hero that goes on. */
  const seal = (colour, draw) => { oval(16, 16, 15, 15, "#1d130b"); oval(16, 16, 13, 13, colour); draw(); };
  const shield = (colour, light) => { poly([[7, 7], [25, 7], [24, 18], [16, 27], [8, 18]], colour); poly([[9.5, 9.5], [16, 9.5], [16, 23.5], [10.4, 17]], light); };
  /** A wreath with a crown that grows with the glory. */
  function glory(level) {
    const leaf = ["#a08a68", "#8fae5a", "#b9c4cc", "#e2ab35", "#f0cf7a", "#ffe9a4"][level];
    for (const k of [-1, 1]) for (let i = 0; i < 6; i++) { const a = 2.7 - i * .44, x = 16 + k * Math.sin(a) * 12, y = 16 - Math.cos(a) * 12; stroke([[x, y], [x + k * 2.6, y - 4]], leaf, 3.6); }
    stroke([[10, 22], [22, 9]], STEEL, 2.8); stroke([[22, 22], [10, 9]], STEEL, 2.8); stroke([[9, 18], [14, 23]], "#b48a3a", 2.2); stroke([[23, 18], [18, 23]], "#b48a3a", 2.2);
    if (level > 1) poly([[10, 7], [10, 1], [13, 4], [16, 0], [19, 4], [22, 1], [22, 7]], leaf);
    if (level > 3) oval(16, 5, 1.6, 1.6, "#b2392c");
  }
  Object.assign(Pictures.SIGNS, {
    army() { for (const [x, c, l] of [[4, "#2456a6", "#4b86dc"], [22, "#2456a6", "#4b86dc"], [13, "#2f6fd0", "#6fa4f0"]]) { stroke([[x, 30], [x, 3]], "#8a6238", 2); poly([[x + 1, 3], [x + 9, 5.4], [x + 1, 11]], c); poly([[x + 1, 3], [x + 9, 5.4], [x + 1, 6]], l); } for (let i = 0; i < 5; i++) { const x = 4 + i * 6; oval(x, 20, 2.5, 2.7, STEEL); poly([[x - 3.2, 30], [x - 2.8, 22.5], [x + 2.8, 22.5], [x + 3.2, 30]], i % 2 ? "#2456a6" : "#2f6fd0"); } },
    armFOOT() { stroke([[8, 26], [25, 6]], LIGHT, 3.4); stroke([[7, 19], [14, 26]], LIGHT, 2.8); stroke([[9, 24], [5, 28]], LIGHT, 3); },
    armSPEARS() { for (const x of [8, 16, 24]) { stroke([[x, 29], [x, 9]], LIGHT, 2.2); poly([[x - 3.2, 11], [x, 2], [x + 3.2, 11]], LIGHT); } },
    armARCHERS() { const { g } = Pictures.pen; g.beginPath(); g.arc(8, 16, 13, -1.15, 1.15); g.strokeStyle = LIGHT; g.lineWidth = 3; g.stroke(); stroke([[13, 4], [13, 28]], LIGHT, 1.2); stroke([[3, 16], [27, 16]], LIGHT, 2); poly([[25, 12], [31, 16], [25, 20]], LIGHT); },
    armRIDERS() { poly([[8, 29], [9, 20], [5, 19], [3, 15], [11, 7], [13, 3], [16, 7], [23, 11], [27, 20], [27, 29]], LIGHT); oval(12.4, 12, 1.4, 1.4, "#3a2413"); stroke([[17, 8], [23, 15], [24, 24]], "#b9a684", 1.8); },
    armMACHINES() { stroke([[4, 24], [28, 24]], LIGHT, 3); stroke([[9, 24], [16, 12], [22, 24]], LIGHT, 2.6); stroke([[26, 20], [9, 6]], LIGHT, 2.6); oval(8, 5, 3.6, 3.6, LIGHT); for (const x of [8, 24]) { oval(x, 26, 3.8, 3.8, LIGHT); oval(x, 26, 1.5, 1.5, "#3a2413"); } },
    formLINE() { rows([[12, 5], [12, 12], [12, 19], [12, 26], [19, 5], [19, 12], [19, 19], [19, 26]]); },
    formWEDGE() { rows([[25, 16], [18, 11], [18, 16], [18, 21], [11, 6], [11, 11], [11, 16], [11, 21], [11, 26]], "#ffc47a"); },
    formSHIELDS() { rows([[7, 9], [7, 15], [7, 21], [13, 9], [13, 15], [13, 21]]); for (const y of [6, 12.6, 19.2]) poly([[18, y], [25, y], [25, y + 5.6], [18, y + 5.6]], LIGHT); },
    hold() { stroke([[16, 29], [16, 4]], WOODEN, 2.6); poly([[17, 4], [29, 8], [17, 14]], "#2f6fd0"); poly([[17, 4], [29, 8], [17, 8]], "#6fa4f0"); oval(16, 29, 9, 2.4, "#b9a684"); },
    free() { for (const [a, b] of [[0, -1], [1, 0], [0, 1], [-1, 0]]) { stroke([[16 + a * 3, 16 + b * 3], [16 + a * 10, 16 + b * 10]], LIGHT, 2.8); poly([[16 + a * 14.5, 16 + b * 14.5], [16 + a * 9 + b * 4, 16 + b * 9 + a * 4], [16 + a * 9 - b * 4, 16 + b * 9 - a * 4]], LIGHT); } },
    featHASTE() { seal("#2f8a6a", () => { for (const x of [7, 14]) stroke([[x, 9], [x + 8, 16], [x, 23]], LIGHT, 3.2); }); },
    featWARD() { seal("#24508f", () => shield("#9fc4f4", LIGHT)); },
    featFURY() { seal("#a02f22", () => { poly([[16, 4], [21, 12], [20, 16], [24, 14], [23, 23], [16, 28], [9, 23], [8, 15], [12, 17], [12, 11]], "#ffb04a"); poly([[16, 14], [19, 20], [16, 26], [13, 20]], "#ffe9a4"); }); },
    featBIND() { seal("#4a6f8f", () => { for (let i = 0; i < 3; i++) { const a = i * 1.047; stroke([[16 - Math.cos(a) * 10, 16 - Math.sin(a) * 10], [16 + Math.cos(a) * 10, 16 + Math.sin(a) * 10]], "#e8f6ff", 2.4); } }); },
    warHORDE() { Pictures.SIGNS.armRIDERS(); stroke([[28, 28], [28, 4]], WOODEN, 2); poly([[27, 4], [16, 7], [27, 11]], "#b2392c"); },
    warDEAD() { Pictures.SIGNS.skull(); },
    warOUTLAWS() { oval(16, 17, 9.5, 11, "#d9a877"); poly([[5, 14], [27, 14], [26, 21], [16, 23], [6, 21]], "#2a1c14"); oval(12, 18, 1.8, 1.4, LIGHT); oval(20, 18, 1.8, 1.4, LIGHT); poly([[5, 13], [8, 4], [16, 7], [24, 4], [27, 13]], "#8c3a2c"); poly([[9, 8], [11, 1], [16, 5], [21, 1], [23, 8]], "#e2ab35"); },
    warTROLLS() { oval(16, 18, 12, 11, "#7a8a5c"); oval(4, 15, 3, 4.4, "#6a784e"); oval(28, 15, 3, 4.4, "#6a784e"); oval(11.5, 15, 2.2, 2, "#ffe08a"); oval(20.5, 15, 2.2, 2, "#ffe08a"); stroke([[9, 23], [23, 23]], "#3a2819", 2.4); poly([[10, 23], [12.6, 23], [11.3, 16.6]], LIGHT); poly([[19.4, 23], [22, 23], [20.7, 16.6]], LIGHT); stroke([[8, 11], [14, 12.6]], "#4a5434", 2.4); stroke([[24, 11], [18, 12.6]], "#4a5434", 2.4); },
    warLost() { stroke([[8, 30], [14, 12]], "#8a6238", 2.6); stroke([[14, 12], [19, 3]], "#8a6238", 2.6); poly([[15, 11], [19.4, 3.4], [29, 11], [25, 13], [27, 18], [21, 15], [19, 19]], "#2456a6"); poly([[15, 11], [19.4, 3.4], [24, 7], [18, 10]], "#4b86dc"); oval(14, 30, 11, 2.2, "#4a3826"); },
    ...Object.fromEntries([0, 1, 2, 3, 4, 5].map(level => [`glory${level}`, () => glory(level)]))
  });

  const V = Voices, SOUNDS = Sound.SOUNDS, { either, crowd, brass } = Sound.parts;
  Object.assign(SOUNDS, {
    /** Many people far away: voices, iron and feet. */
    din(c, o, t) { crowd(c, o, t, 2.4, .13); V.hiss(c, o, t, { f: 240, q: .6, type: "lowpass", len: 2.4, level: .2, rise: .5 }); for (let i = 0; i < 9; i++) V.metal(c, o, t + Math.random() * 2, { f: either(1300, 3000), len: either(.12, .35), level: either(.03, .09) }); },
    /** The steps of a thousand feet. */
    tramp(c, o, t) { for (let i = 0; i < 5; i++) { const x = t + i * .35; V.tone(c, o, x, { f: 88, to: 44, len: .16, level: .17 }); V.hiss(c, o, x, { f: 520, q: .8, len: .12, level: .1 }); } },
    /** An army that begins: the cry of all and the drums. */
    horde(c, o, t) { crowd(c, o, t + .2, 2.6, .3); [0, .3, .6, .75, .9].forEach((x, i) => V.drum(c, o, t + x, .22 + i * .03, 58)); brass(c, o, t + .1, [[[50, 57], .4], [[50, 57, 62], .9]]); },
    /** Hundreds of arrows leave their bows. */
    flight(c, o, t) { V.hiss(c, o, t, { f: 3000, to: 1100, q: 1.4, len: .5, level: .26, rise: .1 }); for (let i = 0; i < 5; i++) V.pluck(c, o, t + Math.random() * .14, 43 + (i % 3) * 2, .06, .12); },
    boulder(c, o, t) { V.tone(c, o, t, { f: 110, to: 34, len: .42, level: .36 }); V.hiss(c, o, t, { f: 900, to: 160, type: "lowpass", len: .5, level: .3 }); },
    feat(c, o, t) { V.horn(c, o, t, 57, .07, .3); V.horn(c, o, t + .28, 64, .08, .8); V.bell(c, o, t + .28, { f: 660, len: 1.6, level: .07 }); }
  });
}
