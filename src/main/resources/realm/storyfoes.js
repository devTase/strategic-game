"use strict";
/* The small enemies of the story: wax thieves, wax guards and wax houses. storybosses.js has the bosses. */
const StoryFoes = {};
{
  const swing = o => o.step == null ? 0 : Math.sin(o.step * 6.283), hop = o => o.step == null ? 0 : Math.abs(Math.cos(o.step * 6.283));
  const strike = o => o.act == null ? 0 : o.act < .6 ? -o.act / .6 : -1 + 1.7 * Math.min(1, (o.act - .6) / .18);
  const wave = (speed, shift = 0) => Math.sin(performance.now() / speed + shift);
  const facing = (o, p) => p.g.scale(Math.cos(o.heading) < 0 ? -1 : 1, 1);
  const WAX = "#efe2b8", SHADE = "#c9b57e", LIGHT = "#fff8de";

  /** A flame that moves. {@code k} is its size. */
  function flame(p, x, y, k = 1, shift = x) {
    const lean = wave(170, shift) * k * .8, tall = (7 + wave(90, shift * 2) * .8) * k;
    p.oval(x, y - tall * .4, 6.4 * k, 6.4 * k, "rgb(255 170 60 / .22)"); p.area([[x - 2 * k, y - k], [x - 1.4 * k, y - 3.6 * k], [x + lean, y - tall], [x + 1.6 * k, y - 3.4 * k], [x + 2 * k, y - k], [x, y + .8 * k]], "#ff9a2e"); p.area([[x - k, y - .6 * k], [x + lean * .5, y - tall * .6], [x + k, y - .6 * k], [x, y + .5 * k]], "#fff0b0");
  }
  /** Drops that run down slowly. */
  function drips(p, places, colour = LIGHT) {
    for (const [x, y, long, w] of places) { const t = long * (.8 + wave(900, x) * .2); p.limb([[x, y], [x, y + t]], colour, w); p.oval(x, y + t, w * .66, w * .85, colour); }
  }

  /** A candle that learned to steal: a hood of wax, a sack with stolen fire, and long fingers. */
  function thief(o, p) {
    facing(o, p); const s = swing(o), a = strike(o);
    p.limb([[-2, -8], [-3 - s * 4, -.8]], SHADE, 3); p.limb([[2, -8], [3 + s * 4, -.8]], WAX, 3); p.g.translate(0, -hop(o));
    p.oval(-8, -15, 6, 6.6, "#5a4430"); p.oval(-8.6, -14, 3.6, 4, `rgb(255 150 40 / ${.55 + wave(300, o.id ?? 0) * .2})`); p.limb([[-6, -21], [-3, -18]], "#3a2a1c", 1.6);
    p.area([[-5, -20], [4, -20], [6.4, -6.4], [3, -7.6], [1, -5], [-2, -7.4], [-5.6, -5.6]], WAX); p.area([[1, -20], [4, -20], [6.4, -6.4], [3.4, -7.4]], SHADE);
    p.area([[-5, -18], [-5, -26], [-1, -30.6], [4.4, -28], [6, -23], [4, -18.4]], WAX); p.area([[-.4, -19.4], [-.6, -25.4], [3, -27], [5.4, -23], [4, -19]], "#2a1a12"); p.oval(1.6, -23, .95, 1.1, "#ffb040"); p.oval(4.2, -22.8, .85, 1, "#ffb040");
    drips(p, [[-4.6, -20, 4, 1.7], [5, -19, 3, 1.5]]); p.limb([[-.6, -30], [-1.4, -33]], "#3a2a1c", 1); flame(p, -1.4, -33, .62, o.id ?? 0);
    p.limb([[3, -17], [8 + a * 5, -15 + a * 5]], WAX, 2.4); p.limb([[8 + a * 5, -15 + a * 5], [13 + a * 6, -18 + a * 8]], "#c6cacf", 1.5);
  }

  /** A soldier of wax with a wick instead of a feather. */
  function guard(o, p) {
    facing(o, p); const s = swing(o), a = strike(o);
    p.limb([[-3, -11], [-4 - s * 4, -1]], SHADE, 4.4); p.limb([[3, -11], [4 + s * 4, -1]], WAX, 4.4); p.g.translate(0, -hop(o));
    p.area([[-7, -26], [7, -26], [8, -9], [3, -11], [0, -8], [-3, -11], [-8, -9]], "#a82a34"); p.area([[-6, -27], [6, -27], [5, -15], [0, -12], [-5, -15]], WAX); p.area([[1, -27], [6, -27], [5, -15], [1, -13]], SHADE); p.limb([[-6.6, -14], [6.6, -14]], "#6b4a24", 1.8);
    p.oval(-7.4, -24.6, 3.6, 3, WAX); p.oval(7.4, -24.6, 3.6, 3, SHADE); p.oval(.4, -31, 4.6, 5, WAX); p.area([[-4.6, -30.6], [-4.4, -36], [.4, -38.4], [5.2, -36], [5.4, -30.6], [3, -32.6], [-2, -32.6]], "#d0a83a"); p.oval(2, -30.6, .9, 1.2, "#5a1a10"); p.oval(4, -30.6, .8, 1.1, "#5a1a10");
    p.limb([[.4, -38], [.4, -41]], "#3a2a1c", 1.2); flame(p, .4, -41, .8, o.id ?? 0); drips(p, [[-5, -23, 6, 2], [4.4, -23, 5, 1.8], [-3.4, -28, 3, 1.4]]);
    p.g.save(); p.g.translate(9, -20); p.g.rotate(a * .9 + .1); p.limb([[0, 14], [0, -20]], "#7d5a36", 1.8); p.area([[-.6, -20], [6.6, -23], [7.4, -14], [0, -13]], "#d8dce0"); p.area([[-1.4, -19], [0, -28], [1.4, -19]], "#eef1f4"); p.g.restore(); p.limb([[6, -24], [9, -19]], WAX, 3.2);
  }

  /** A house of the town, made by somebody who saw it only once. It melts. */
  function house(o, p) {
    const sag = wave(1500, o.id ?? 0) * .6, look = Math.abs(o.id ?? 0) % 3;
    p.oval(0, 1, 34, 13, "#d8c896"); p.oval(-16, 5, 11, 4.4, LIGHT); p.oval(19, 4, 9, 3.6, WAX);
    p.area([[-26, -4], [-24, -30], [0, -20], [1, 10]], WAX); p.area([[1, 10], [0, -20], [25, -31], [26, -5]], SHADE); p.area([[-9, 5], [-8.4, -11], [-15, -14], [-16, 2]], "#7a5a34"); p.area([[8, -8], [8, -17], [17, -21], [17, -12]], "#ffb84a"); p.limb([[12.4, -10], [12.4, -19]], SHADE, 1.4);
    const top = -56 + sag; p.area([[-30, -27], [-10 + look, top], [14, top - 5 + look], [2, -16]], "#d9693a"); p.area([[2, -16], [14, top - 5 + look], [30, -29]], "#a8482a"); for (const t of [.3, .6]) p.limb([[-30 + 20 * t, -27 + (top + 27) * t], [2 + 12 * t, -16 + (top + 11) * t]], "rgb(90 30 14 / .4)", 1.2);
    drips(p, [[-26, -26, 11, 4], [-17, -22, 7, 3.4], [-6, -18, 13, 4], [9, -18, 6, 3.4], [22, -25, 14, 4], [29, -28, 7, 3]], "#f0a070"); drips(p, [[-22, -10, 9, 3], [21, -12, 9, 3]]);
    p.area([[-19, top + 12], [-19, top - 4], [-11, top - 4], [-11, top + 8]], WAX); p.limb([[-15, top - 4], [-15, top - 8]], "#3a2a1c", 1.4); flame(p, -15, top - 8, 1.1, look);
  }

  Object.assign(Figures.MONSTERS, { WAX_THIEF: thief, WAX_GUARD: guard, WAX_HOUSE: house });
  Object.assign(Figures.BODIES, { WAX_THIEF: { tall: 38, wide: 11 }, WAX_GUARD: { tall: 58, wide: 14, scale: 1.2 }, WAX_HOUSE: { tall: 74, wide: 34, scale: 1.05 } });
  Object.assign(StoryFoes, { flame, drips, facing, swing, hop, strike, wave, WAX, SHADE, LIGHT });
}
