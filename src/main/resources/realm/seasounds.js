"use strict";
/* The sounds of the unknown sea: the ship, the islands, the peoples, and the monsters with their signs. */
{
  const V = Voices, { either, row, brass, crowd } = Sound.parts;
  Object.assign(Sound.SOUNDS, {
    seabell: (c, o, t) => { V.bell(c, o, t, { f: 660, len: 1.1, level: .1 }); V.bell(c, o, t + .32, { f: 660, len: 1.4, level: .09 }); V.hiss(c, o, t, { f: 420, to: 900, q: .5, len: 1.8, level: .1, rise: .7 }); },
    seasail: (c, o, t) => { V.hiss(c, o, t, { f: 300, to: 1100, q: .7, len: .5, level: .22, rise: .05 }); V.hiss(c, o, t + .34, { f: 500, to: 900, q: .4, len: 1.6, level: .12, rise: .6 }); for (const x of [.1, .3]) V.tone(c, o, t + x, { f: 190, to: 120, type: "triangle", len: .16, level: .1 }); },
    seafind: (c, o, t) => row(c, o, t, [66, 71, 74], .09, .13, 1),
    seaisland: (c, o, t) => { V.hiss(c, o, t, { f: 420, to: 900, q: .5, len: 2, level: .12, rise: .8 }); row(c, o, t + .1, [62, 69, 74, 78, 81], .12, .13, 1.6); V.flute(c, o, t + .75, 86, .05, .9); },
    seatreasure: (c, o, t) => { V.hiss(c, o, t, { f: 900, q: 1.2, len: .1, level: .2 }); V.tone(c, o, t + .1, { f: 220, to: 120, len: .12, level: .2 }); row(c, o, t + .3, [69, 74, 78, 81, 86, 90], .07, .15, 1.5); for (let i = 0; i < 5; i++) V.metal(c, o, t + .6 + i * .06, { f: either(2300, 3300), len: .22, level: .12 }); },
    seatribe: (c, o, t) => { V.drum(c, o, t, .16, 110); V.drum(c, o, t + .24, .14, 130); V.drum(c, o, t + .36, .14, 130); [62, 65, 69, 67, 74].forEach((n, i) => V.flute(c, o, t + .3 + i * .2, n + 12, .06, .34)); },
    seatrade: (c, o, t) => { Sound.SOUNDS.coin(c, o, t); row(c, o, t + .16, [67, 74], .1, .1, .8); },
    seacolony: (c, o, t) => { for (const x of [0, .2, .4]) { V.hiss(c, o, t + x, { f: either(1100, 1500), q: 2.2, len: .06, level: .2 }); V.tone(c, o, t + x, { f: 280, to: 190, len: .07, level: .16 }); } brass(c, o, t + .6, [[[57, 62], .22], [[57, 62, 66], .22], [[62, 66, 69], .9]]); row(c, o, t + .9, [74, 78, 81], .08, .1, 1.2); },
    seawon: (c, o, t) => { V.growl(c, o, t, { f: 52, len: 1.1, level: .22 }); V.hiss(c, o, t + .3, { f: 700, to: 200, q: .6, len: 1.2, level: .24, rise: .05 }); crowd(c, o, t + .7, 2.2, .18); brass(c, o, t + .9, [[[57, 62], .2], [[57, 62], .12], [[62, 66, 69], .24], [[66, 69, 74], 1.1]]); },
    seadive: (c, o, t) => { V.hiss(c, o, t, { f: 900, to: 160, q: .6, len: 1.3, level: .26, rise: .04 }); for (let i = 0; i < 6; i++) V.tone(c, o, t + .5 + i * .12, { f: 180 + i * 30, to: 340 + i * 30, len: .1, level: .07 }); },
    seanew: (c, o, t) => { V.hiss(c, o, t, { f: 400, to: 1600, q: .5, len: 2.6, level: .12, rise: 1.4 }); brass(c, o, t + .2, [[[50, 57], .4], [[55, 62], .4], [[57, 62, 66], .4], [[62, 66, 69, 74], 1.6]]); row(c, o, t + 1.4, [74, 78, 81, 86, 90], .08, .1, 1.6); },
    // The fight
    seabroadside: (c, o, t) => { for (let i = 0; i < 5; i++) { const x = t + i * .055; V.tone(c, o, x, { f: 120, to: 38, len: .3, level: .24 }); V.hiss(c, o, x, { f: 900, to: 200, q: .6, len: .26, level: .2, rise: .003 }); } V.hiss(c, o, t + .3, { f: 260, to: 120, q: .7, len: .9, level: .16 }); },
    seashot: (c, o, t) => { V.tone(c, o, t, { f: 130, to: 52, len: .13, level: .12 }); V.hiss(c, o, t, { f: 800, to: 300, q: .7, len: .1, level: .09 }); },
    seaturn: (c, o, t) => { for (let i = 0; i < 6; i++) V.hiss(c, o, t + i * .05, { f: 1500, q: 3, len: .03, level: .15 }); V.hiss(c, o, t + .1, { f: 300, to: 1200, q: .6, len: .6, level: .18, rise: .2 }); },
    seabrace: (c, o, t) => { V.tone(c, o, t, { f: 170, to: 90, len: .16, level: .28 }); V.hiss(c, o, t, { f: 500, q: 1.2, len: .12, level: .2 }); V.tone(c, o, t + .1, { f: 300, to: 260, type: "triangle", len: .2, level: .08 }); },
    seastop: (c, o, t) => { V.metal(c, o, t, { f: 760, len: .5, level: .24 }); row(c, o, t + .05, [74, 81], .07, .15, .8); },
    seahurt: (c, o, t) => { V.tone(c, o, t, { f: 90, to: 34, len: .5, level: .4 }); for (let i = 0; i < 5; i++) V.hiss(c, o, t + i * .07, { f: either(700, 1500), q: 1.8, len: .07, level: .22 }); V.hiss(c, o, t + .12, { f: 600, to: 200, q: .6, len: .8, level: .18 }); },
    seaclaw: (c, o, t) => { for (const x of [0, .16, .3]) V.metal(c, o, t + x, { f: 420, len: .12, level: .16 }); V.tone(c, o, t, { f: 110, to: 230, type: "triangle", len: .7, level: .16, rise: .5 }); },
    seawhale: (c, o, t) => { V.tone(c, o, t, { f: 120, to: 330, len: 1.1, level: .22, rise: .5 }); V.tone(c, o, t + .1, { f: 181, to: 490, len: 1, level: .1, rise: .5 }); V.hiss(c, o, t, { f: 200, to: 700, q: .6, len: 1.2, level: .16, rise: .9 }); },
    sealamp: (c, o, t) => { V.bell(c, o, t, { f: 520, len: .24, level: .14 }); V.tone(c, o, t + .1, { f: 400, to: 60, type: "triangle", len: .8, level: .18 }); V.hiss(c, o, t + .2, { f: 2200, to: 400, q: 1.4, len: .6, level: .07, rise: .3 }); },
    seabreath: (c, o, t) => { V.hiss(c, o, t, { f: 300, to: 1400, q: .9, len: .9, level: .26, rise: .6 }); V.growl(c, o, t, { f: 66, len: .9, level: .14 }); },
    seablock: (c, o, t) => { for (const f of [2400, 3100, 1900]) V.metal(c, o, t + Math.random() * .05, { f, len: .16, level: .11 }); V.hiss(c, o, t, { f: 1800, to: 900, q: 1, len: .22, level: .14 }); },
    seawhistle: (c, o, t) => { V.tone(c, o, t, { f: 880, to: 1900, len: 1.9, level: .11, rise: .5 }); V.tone(c, o, t, { f: 890, to: 1935, len: 1.9, level: .07, rise: .5 }); V.hiss(c, o, t, { f: 4200, to: 6400, q: 1.2, len: 1.9, level: .09, rise: .8 }); },
    sealunge: (c, o, t) => { V.hiss(c, o, t, { f: 500, to: 2200, q: .8, len: .6, level: .2, rise: .4 }); V.growl(c, o, t, { f: 90, len: .6, level: .16 }); },
    seayawn: (c, o, t) => { V.growl(c, o, t, { f: 44, len: 1.5, level: .2 }); V.tone(c, o, t, { f: 90, to: 210, len: 1.3, level: .16, rise: .7 }); V.hiss(c, o, t, { f: 200, to: 900, q: .5, len: 1.4, level: .2, rise: 1 }); },
    seawide: (c, o, t) => { V.tone(c, o, t, { f: 210, to: 70, len: .8, level: .22, rise: .08 }); V.hiss(c, o, t, { f: 900, to: 260, q: .6, len: .7, level: .16 }); }
  });
}
