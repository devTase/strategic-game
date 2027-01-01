"use strict";
/* The sounds of the toys and the tunes of the events. */
{
  const V = Voices, S = Sound.SOUNDS, { either, row, brass, knock, crowd } = Sound.parts;
  /** A tone that slides up and down like a voice in a cartoon. */
  const slide = (c, o, t, f, to, len, level, type = "triangle") => V.tone(c, o, t, { f, to, type, len, level, rise: len * .12 });
  const rustle = (c, o, t, count, level) => { for (let i = 0; i < count; i++) V.hiss(c, o, t + i * .035, { f: either(2600, 5200), q: 1.2, len: .06, level: level * either(.6, 1) }); };

  Object.assign(S, {
    // The turnip
    tug: (c, o, t) => { const f = either(150, 190); slide(c, o, t, f, f * 2.1, .3, .17); slide(c, o, t + .3, f * 2.1, f * 1.2, .16, .12); rustle(c, o, t, 7, .2); V.hiss(c, o, t + .08, { f: 420, q: .8, len: .3, level: .32, rise: .08 }); },
    plop: (c, o, t) => { slide(c, o, t, 130, 900, .13, .4, "sine"); V.hiss(c, o, t + .05, { f: 700, to: 2400, q: 1, len: .16, level: .34 }); V.drum(c, o, t + .36, .26, 82); slide(c, o, t + .4, 420, 190, .24, .1); },
    bounce: (c, o, t) => [0, .17, .29].forEach((x, i) => { V.tone(c, o, t + x, { f: 140 + i * 24, to: 68, len: .13, level: .32 / (i + 1) }); slide(c, o, t + x + .02, 240, 420, .1, .07 / (i + 1)); }),
    scamper: (c, o, t) => { for (let i = 0; i < 13; i++) { const x = i * .075; V.drum(c, o, t + x, .1 * (1 - i / 15), i % 2 ? 210 : 260); } slide(c, o, t + .05, 500, 760, .2, .07); slide(c, o, t + .3, 620, 980, .24, .06); },
    golden: (c, o, t) => row(c, o, t, [81, 86, 90, 93], .06, .11, 1.1),
    // The signpost
    creak: (c, o, t) => { const f = either(190, 240); for (let i = 0; i < 9; i++) V.tone(c, o, t + i * .032, { f: f * (1 + i * .05), type: "sawtooth", len: .024, level: .05 }); V.hiss(c, o, t, { f: 900, to: 1500, q: 3, len: .3, level: .16, rise: .1 }); knock(c, o, t + .32, .22); },
    upright: (c, o, t) => { slide(c, o, t, 170, 620, .2, .15); knock(c, o, t + .2, .34); V.tone(c, o, t + .22, { f: 196, to: 180, type: "triangle", len: .5, level: .14 }); row(c, o, t + .26, [69, 74, 78], .05, .1, .9); },
    chirp: (c, o, t) => [0, .11, .2, .46, .55].forEach((x, i) => V.tone(c, o, t + x, { f: 2500 + i % 3 * 340, to: 3500 - i % 2 * 500, len: .075, level: .075, rise: .01 })),
    // The stone
    snip: (c, o, t) => { V.metal(c, o, t, { f: 3100, len: .08, level: .14 }); V.hiss(c, o, t + .02, { f: 1400, to: 420, q: 1.3, len: .24, level: .2, rise: .05 }); slide(c, o, t + .03, 760, 260, .24, .09, "sine"); },
    tock: (c, o, t) => { V.tone(c, o, t, { f: 320, to: 300, len: .24, level: .36 }); V.tone(c, o, t, { f: 830, to: 800, len: .09, level: .16 }); V.hiss(c, o, t, { f: 1700, q: 2, len: .05, level: .3 }); V.drum(c, o, t, .24, 92); },
    crunch: (c, o, t) => { V.drum(c, o, t, .28, 80); for (let i = 0; i < 6; i++) V.hiss(c, o, t + .03 + i * .045, { f: either(500, 1300), q: 1.5, len: .07, level: .24 * (1 - i / 8) }); },
    sigh: (c, o, t) => { slide(c, o, t, 260, 205, .26, .08); slide(c, o, t + .28, 205, 140, .44, .08); },
    // The tracks
    shimmer: (c, o, t) => { row(c, o, t, [74, 78, 81, 85, 90], .075, .085, 1.3); V.hiss(c, o, t, { f: 5600, to: 9000, q: 3, len: .8, level: .045, rise: .3 }); },
    stag: (c, o, t) => { V.horn(c, o, t, 62, .05, .5); V.horn(c, o, t + .42, 69, .055, 1); row(c, o, t + .3, [78, 81, 86], .14, .07, 1.8); },
    greet: (c, o, t) => { V.flute(c, o, t, 74, .07, .22); V.flute(c, o, t + .22, 81, .08, .6); V.bell(c, o, t + .24, { f: 1174, len: 2, level: .08 }); row(c, o, t + .3, [86, 90, 93], .08, .08, 1.5); },
    gallop: (c, o, t) => { for (let i = 0; i < 15; i++) V.drum(c, o, t + Math.floor(i / 3) * .31 + i % 3 * .075, .17 * (1 - i / 17), 118 + i % 3 * 16); },
    // The player of cups
    flourish: (c, o, t) => { row(c, o, t, [69, 73, 76, 81], .055, .1, .6); slide(c, o, t + .24, 330, 560, .14, .08); slide(c, o, t + .4, 420, 640, .16, .07); },
    shuffle: (c, o, t) => { V.hiss(c, o, t, { f: either(800, 1100), to: 1700, q: 1.6, len: .3, level: .2, rise: .08 }); knock(c, o, t + .36, .1); },
    cup: (c, o, t) => { knock(c, o, t, .2); slide(c, o, t + .02, 300, 640, .16, .08, "sine"); },
    ringfound: (c, o, t) => { V.bell(c, o, t, { f: 1568, len: 1.5, level: .12 }); row(c, o, t + .06, [76, 81, 85, 88, 93], .065, .11, 1.1); crowd(c, o, t + .2, .8, .07); },
    haha: (c, o, t) => { for (let i = 0; i < 6; i++) { const f = 290 - i * 16; slide(c, o, t + i * .14, f * 1.25, f * .82, .1, .12); V.hiss(c, o, t + i * .14, { f: 1100, q: 1, len: .05, level: .09 }); } },
    // The straw knight
    straw: (c, o, t) => { rustle(c, o, t, 10, .3); V.tone(c, o, t, { f: 190, to: 80, len: .13, level: .32 }); knock(c, o, t + .01, .14); },
    blocked: (c, o, t) => { V.metal(c, o, t, { f: 760, len: .26, level: .2 }); knock(c, o, t, .34); slide(c, o, t + .1, 210, 160, .18, .09); },
    bucket: (c, o, t) => [0, .15, .25, .31].forEach((x, i) => V.metal(c, o, t + x, { f: 560 + i * 60, len: .36 - i * .07, level: .26 / (i + 1) })),
    cheep: (c, o, t) => [0, .12].forEach(x => V.tone(c, o, t + x, { f: 2900, to: 2100, type: "triangle", len: .08, level: .09, rise: .01 })),
  });

  /** One short tune for each event: the notes with their start and length in beats, the time of a beat, and who plays. */
  const TUNES = {
    TABLE: [.15, "fiddle", [[74, 0, 1], [76, 1, 1], [78, 2, 1], [81, 3, 2], [78, 5, 1], [79, 6, 1], [76, 7, 1], [74, 8, 3]], [50, 57, 50, 57, 55, 57]],
    MILESTONE: [.17, "flute", [[69, 0, 2], [74, 2, 1], [76, 3, 3], [78, 6, 1], [81, 7, 1], [86, 8, 3]], [50, 54, 57, 62, 57, 50]],
    HAMMER: [.16, "pluck", [[62, 0, 1], [66, 1, 1], [69, 2, 2], [74, 4, 1], [73, 5, 1], [74, 6, 1], [78, 7, 3]], [38, 50, 45, 50, 38, 50]],
    HORNS: [.18, "horn", [[62, 0, 2], [62, 2, 1], [69, 3, 3], [66, 6, 1], [69, 7, 1], [74, 8, 3]], [50, 50, 57, 57, 50, 50]],
    LANTERNS: [.17, "flute", [[78, 0, 1], [76, 1, 1], [74, 2, 2], [71, 4, 1], [74, 5, 1], [76, 6, 2], [78, 8, 3]], [47, 54, 59, 52, 57, 50]],
    LANCE: [.15, "brass", [[62, 0, 1], [62, 1, 1], [66, 2, 1], [69, 3, 2], [66, 5, 1], [69, 6, 2], [74, 8, 3]], [50, 50, 50, 57, 57, 50]],
  };
  const LOUD = { fiddle: .075, flute: .11, pluck: .22, horn: .085, brass: .075 };
  for (const [event, [beat, voice, notes, low]] of Object.entries(TUNES)) S[`tune${event}`] = (c, o, t) => {
    for (const [note, at, len] of notes) { if (voice === "brass") V.horn(c, o, t + at * beat, note, LOUD.brass, len * beat); else V[voice](c, o, t + at * beat, note, LOUD[voice], len * beat * (voice === "pluck" ? 2.4 : .95)); }
    low.forEach((n, i) => V.pluck(c, o, t + i * 2 * beat, n, .15, .9)); for (let i = 0; i < 6; i++) V.drum(c, o, t + i * 2 * beat, i % 3 ? .07 : .15, 92);
    if (event === "HAMMER") for (const i of [0, 4, 8]) V.metal(c, o, t + i * beat, { f: 1900, len: .3, level: .09 });
    crowd(c, o, t + .5, 1.5, .07);
  };
  /** The end of an event: the drums, then the place. */
  S.fairend = (c, o, t) => { for (let i = 0; i < 9; i++) V.drum(c, o, t + i * .07, .05 + i * .018, 120); brass(c, o, t + .7, [[[57, 62, 66], .2], [[57, 62, 66], .2], [[62, 66, 69], .36], [[57, 64, 69], .22], [[62, 66, 69, 74], 1.2]]); V.drum(c, o, t + .7, .3); V.bell(c, o, t + 1.7, { f: 587, len: 2.6, level: .1 }); crowd(c, o, t + 1.5, 2, .12); };
}
