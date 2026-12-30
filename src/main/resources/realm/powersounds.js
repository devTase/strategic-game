"use strict";
/* One sound for each power of a hero. */
{
  const V = Voices, SOUNDS = Sound.SOUNDS, { either, row, brass, knock, crowd } = Sound.parts;
  Object.assign(SOUNDS, {
    harvest: (c, o, t) => { V.horn(c, o, t, 57, .07, .3); V.horn(c, o, t + .3, 62, .08, .5); row(c, o, t + .3, [74, 78, 81], .09, .1, 1.2); },
    mend: (c, o, t) => { [0, .13, .26, .42].forEach(x => { knock(c, o, t + x, .3); V.metal(c, o, t + x, { f: either(1300, 1500), len: .22, level: .08 }); }); row(c, o, t + .5, [69, 74, 78], .07, .1, 1); },
    gale: (c, o, t) => { V.hiss(c, o, t, { f: 320, to: 1900, q: 1.6, len: 1, level: .42, rise: .35 }); V.hiss(c, o, t + .25, { f: 900, to: 2600, q: 3, len: .9, level: .2, rise: .3 }); },
    snare: (c, o, t) => { V.hiss(c, o, t, { f: 1500, to: 500, q: 1.4, len: .16, level: .3, rise: .05 }); [.15, .2, .27].forEach(x => { knock(c, o, t + x, .3); V.metal(c, o, t + x, { f: either(700, 900), len: .3, level: .16 }); }); },
    shields: (c, o, t) => { for (let i = 0; i < 6; i++) { V.metal(c, o, t + i * .055, { f: either(520, 760), len: .4, level: .13 }); V.drum(c, o, t + i * .055, .12, 90); } V.horn(c, o, t + .34, 50, .09, .5); },
    volley: (c, o, t) => { for (let i = 0; i < 16; i++) V.hiss(c, o, t + i * .15 + either(0, .06), { f: either(2400, 3400), to: 800, q: 2.4, len: .24, level: .2, rise: .04 }); },
    golden: (c, o, t) => { V.hiss(c, o, t, { f: 900, to: 4200, q: 1.8, len: .2, level: .36, rise: .1 }); V.metal(c, o, t + .16, { f: 1250, len: .9, level: .3 }); V.tone(c, o, t + .16, { f: 160, to: 50, len: .3, level: .32 }); SOUNDS.coin(c, o, t + .36); },
    prayer: (c, o, t) => { V.bell(c, o, t, { f: 587, len: 2.6, level: .13 }); [62, 66, 69, 74].forEach((n, i) => V.fiddle(c, o, t + i * .09, n, .025, 1.3)); row(c, o, t + .2, [74, 78, 81, 86], .11, .09, 1.4); },
    frost: (c, o, t) => { V.hiss(c, o, t, { f: 5200, to: 1100, q: .8, len: .9, level: .28, rise: .12 }); for (let i = 0; i < 9; i++) V.tone(c, o, t + .12 + i * .055, { f: either(1900, 4200), len: either(.2, .5), level: .035, rise: .003 }); V.metal(c, o, t + .5, { f: 2300, len: .5, level: .1 }); },
    ray: (c, o, t) => { V.tone(c, o, t, { f: 1500, to: 190, len: .5, level: .16 }); V.hiss(c, o, t, { f: 2600, to: 500, q: 1.4, len: .5, level: .2 }); },
    tremor: (c, o, t) => { SOUNDS.great(c, o, t); V.growl(c, o, t + .1, { f: 38, len: 1.5, level: .3 }); for (let i = 0; i < 7; i++) V.hiss(c, o, t + .15 + i * .11, { f: either(200, 900), q: 1.2, len: .3, level: .2 }); },
    rally: (c, o, t) => { brass(c, o, t, [[[62], .16], [[62, 66], .16], [[57, 62, 66, 69], .7]]); V.drum(c, o, t, .26); V.drum(c, o, t + .32, .32); crowd(c, o, t + .4, 1.2, .14); },
    lightning: (c, o, t) => { for (let i = 0; i < 4; i++) V.hiss(c, o, t + i * .11, { f: 7200, to: 700, q: .5, len: .16, level: .34 }); V.hiss(c, o, t + .05, { f: 1000, to: 80, type: "lowpass", len: 1.9, level: .36, rise: .03 }); V.tone(c, o, t + .03, { f: 72, to: 28, len: 1.2, level: .3 }); }
  });
}
