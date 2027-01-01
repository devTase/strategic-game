"use strict";
/* The voices of the story, and the sounds of its large moments. */
{
  const V = Voices, SOUNDS = Sound.SOUNDS, { either, row, brass } = Sound.parts;
  /** Nobody says real words: some short tones for each voice. The tone in Hz, how many, the time between them, and the wave. */
  const VOICES = { OONA: [196, 4, .13, "triangle"], SNIP: [330, 7, .075, "triangle"], HESPER: [165, 3, .15, "triangle"], RUSK: [123, 5, .13, "sawtooth"], TALLOW: [147, 4, .19, "sine"], GRABB: [73, 3, .24, "sawtooth"], REGENT: [110, 4, .17, "square"], LAMPBLACK: [523, 6, .06, "sine"], LONG_THREAD: [62, 3, .28, "sawtooth"], DRIPSNOUT: [87, 2, .2, "sawtooth"] };
  const LOUD = { sine: .085, triangle: .075, sawtooth: .1, square: .07 };
  for (const [name, [f, count, step, type]] of Object.entries(VOICES)) SOUNDS[`voice${name}`] = (c, o, t) => { for (let i = 0; i < count; i++) { const tone = f * either(.9, 1.18); V.tone(c, o, t + i * step * either(.92, 1.08), { f: tone, to: tone * (i === count - 1 ? .82 : either(.94, 1.1)), type, len: step * .95, level: LOUD[type], rise: .015 }); } };
  Object.assign(SOUNDS, {
    voiceSOOT: (c, o, t) => SOUNDS.meow(c, o, t),
    meow: (c, o, t) => { V.tone(c, o, t, { f: 520, to: 780, type: "triangle", len: .16, level: .08, rise: .04 }); V.tone(c, o, t + .14, { f: 780, to: 430, type: "triangle", len: .3, level: .08, rise: .03 }); },
    /** The end of a chapter: silence, one flame, and then the full brass. */
    chapter: (c, o, t) => {
      V.hiss(c, o, t, { f: 420, to: 1900, q: .7, len: .7, level: .2, rise: .3 }); V.drum(c, o, t + .5, .3, 58);
      brass(c, o, t + .5, [[[50, 57, 62], .42], [[55, 59, 62], .42], [[57, 62, 66], .42], [[50, 57, 62, 66, 69], 1.9]]); for (const x of [.92, 1.34, 1.76]) V.drum(c, o, t + x, .28, 62);
      row(c, o, t + 1.8, [74, 78, 81, 86, 90, 93], .1, .12, 2); V.bell(c, o, t + 1.76, { f: 587, len: 3.4, level: .12 }); V.bell(c, o, t + 2.4, { f: 880, len: 3, level: .07 });
    }
  });
}
