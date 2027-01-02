"use strict";
/* The calm music: long tones, much air and few notes. It has the same form as the other tunes (`music.js`), and its own way to play them. */
const Ambient = {};
{
  const V = Voices, AIR = { style: "AMBIENT", meter: 4 };
  Object.assign(Music.TUNES, {
    HIGH_MOOR: { ...AIR, mood: "PEACE", beat: .74, root: 50, key: {}, singers: ["felt", "whistle", "choir", "felt"],
      A: ["Dm F C Am Dm F G Dm", "z4 A4|c4 A2 G2|G8|z4 E4|A4 d4|c6 A2|B4 G4|A8"],
      B: ["F C G Dm F C Am Dm", "f4 c4|e6 d2|d4 B4|A8|z4 c4|e4 g4|e4 c4|d8"] },
    STILL_WATER: { ...AIR, mood: "PEACE", beat: .8, root: 45, key: {}, singers: ["felt", "choir", "whistle", "felt"],
      A: ["Am F C G Am F G Am", "z4 e4|c6 A2|G8|z4 d4|e4 a4|a4 f4|g4 d4|e8"],
      B: ["F G Am Em F C G Am", "f4 a4|g6 d2|e8|z4 B4|c4 f4|e4 c4|B4 d4|A8"] },
    LONG_BARROW: { ...AIR, mood: "PEACE", beat: .7, root: 43, key: {}, singers: ["whistle", "felt", "felt", "whistle"],
      A: ["G F C G G F C G", "z4 d4|c4 A4|G8|z4 B4|d4 g4|f4 c4|e4 c4|d8"],
      B: ["C G F C Am F C G", "e4 g4|d6 B2|c4 f4|e8|z4 a4|a4 f4|g4 e4|d8"] },
    FIRST_FROST: { ...AIR, mood: "PEACE", beat: .82, root: 40, key: { F: 1 }, singers: ["felt", "felt", "choir", "whistle"],
      A: ["Em C G D Em C D Em", "z4 B4|g6 e2|d8|z4 A4|B4 e4|e4 c4|d4 f4|e8"],
      B: ["C D Em G C D Bm Em", "e4 g4|f6 d2|e8|z4 d4|c4 e4|d4 A4|B4 d4|B8"] },
    HARBOUR_LIGHT: { ...AIR, mood: "PEACE", beat: .76, root: 41, key: { B: -1 }, singers: ["choir", "felt", "whistle", "felt"],
      A: ["F Bb Dm C F Bb C F", "z4 c4|d4 f4|a8|z4 g4|f4 c4|d6 B2|c4 e4|f8"],
      B: ["Dm C Bb F Gm Dm C F", "f4 a4|g6 e2|d4 f4|c8|z4 d4|f4 d4|e4 c4|c8"] },
    SHIELD_LINE: { ...AIR, mood: "BATTLE", beat: .42, root: 38, key: { B: -1 }, singers: ["choir", "warm"],
      A: ["Dm Dm Bb C Dm Dm Gm Am", "D6 F2|A8|F4 B4|G8|D6 F2|A4 d4|B4 G4|A8"],
      B: ["F C Gm Dm Bb C Am Dm", "c4 A4|G8|B4 G4|A8|d4 B4|c4 e4|c4 A4|d8"] },
    ASH_AND_IRON: { ...AIR, mood: "BATTLE", beat: .46, root: 40, key: { F: 1 }, singers: ["warm", "choir"],
      A: ["Em C D Em Em C Bm Em", "E4 G4|G8|F4 A4|B8|e4 B4|c4 G4|d4 B4|e8"],
      B: ["G D C Em Am C D Em", "g4 d4|f8|e4 c4|B8|c4 e4|e4 g4|f4 d4|e8"] },
    RING_OF_STONES: { ...AIR, mood: "BATTLE", beat: .42, meter: 6, root: 38, key: {}, singers: ["choir", "warm"],
      A: ["Dm C Dm Am Dm C Am Dm", "D3 A3|G3 c3|A6|E3 A3|d3 A3|c3 G3|e3 c3|d6"],
      B: ["F C G Dm F C Am Dm", "c3 f3|e6|d3 B3|A6|f3 c3|e3 c3|c3 A3|d6"] },
    LOW_MOON: { ...AIR, mood: "NIGHT", beat: .58, root: 38, key: { B: -1 }, singers: ["choir", "whistle"],
      A: ["Dm Bb Gm Dm Dm Bb Am Dm", "z4 D4|F8|z4 G4|F8|A4 d4|d4 B4|c4 A4|D8"],
      B: ["Gm Dm Bb Am Gm Dm Am Dm", "d4 B4|A8|z4 F4|E8|G4 B4|A4 F4|E4 A4|D8"] },
    THE_WAKING: { ...AIR, mood: "BOSS", beat: .5, root: 36, key: { E: -1, A: -1, B: -1 }, singers: ["warm", "choir"],
      A: ["Cm Ab Fm Gm Cm Ab Gm Cm", "C4 E4|E8|F4 A4|G8|c4 G4|A4 E4|D4 G4|C8"],
      B: ["Fm Cm Ab Gm Fm Ab Gm Cm", "c4 A4|G8|c4 e4|d8|c4 F4|A4 c4|B4 G4|c8"] },
    UNDERSTONE: { ...AIR, mood: "DUNGEON", beat: .8, root: 40, key: {}, singers: ["felt", "choir"],
      A: ["Em F Em Am Em F Dm Em", "z4 E4|F8|z4 B4|A8|z4 G4|A4 F4|F4 D4|E8"],
      B: ["Am Em F Em Am Dm F Em", "z4 c4|B8|z4 A4|G8|c4 A4|z4 F4|C4 A4|z4 E4"] },
  });

  /** What lies below the tune: the long tones, how often a single note falls, and the drums with their place in the bar. */
  const BEDS = {
    PEACE: { pad: .05, light: 1, drops: .42, drums: [] },
    DUNGEON: { pad: .042, light: .6, drops: .3, drums: [] },
    NIGHT: { pad: .05, light: .7, drops: .12, drums: [[0, .17], [.14, .09]] },
    BATTLE: { pad: .042, light: 1.1, drops: 0, drums: [[0, .22], [.375, .09], [.5, .15], [.875, .08]] },
    BOSS: { pad: .048, light: .8, drops: 0, drums: [[0, .28], [.5, .18], [.625, .1]] },
  };
  BEDS.ARENA = BEDS.BATTLE;
  /** How loud a singer is, and its step down in half tones. */
  const SINGERS = { felt: [.12, 0], whistle: [.05, 0], choir: [.075, 0], warm: [.034, -12] };
  const about = (level, part = .14) => level * (1 + (Math.random() - .5) * 2 * part);

  /** The long tones. They go on into the next bar, so the chords flow into each other. */
  function lie(c, out, at, [root, third, fifth], { pad, light }, long) {
    const near = note => note > 64 ? note - 12 : note, quick = long < 4.5, how = { rise: quick ? 1.1 : 2.4, fall: quick ? 1.8 : 3.4, light };
    for (const [note, part] of [[root - 12, 1], [fifth - 12, .7], [near(root), .5], [near(third), .42], [near(fifth), .36]]) V.pad(c, out, at, note, about(pad * part), long, how);
  }
  /** Single notes that fall here and there. Nobody can count them, so the music never repeats itself. */
  function fall(c, out, at, [root, third, fifth], chance, { beat, meter }) {
    const tones = [root, fifth, root + 12, third + 12, fifth + 12];
    for (let x = 1; x < meter * 2; x++) if (Math.random() < chance * (x % 2 ? .45 : .8)) V.felt(c, out, at + (x + Math.random() * .2) * beat, tones[Math.random() * tones.length | 0], about(.05, .4), 3.6);
  }
  function sing(c, out, at, tune, notes, singer) {
    const [level, shift] = SINGERS[singer];
    for (const n of notes) V[singer](c, out, at + n.at * tune.beat + Math.random() * .03, n.note + shift, about(level), singer === "felt" ? 4 : n.eighths * tune.beat * .92);
  }

  /** Plays one bar. The first two bars of a tune are only air. */
  Ambient.bar = (c, out, at, tune, { chord, notes, length }, { mood, turn, index, isLast }) => {
    const bed = BEDS[mood], long = length * tune.beat;
    lie(c, out, at, chord, bed, isLast ? long * 1.5 : long);
    if (isLast) { V.felt(c, out, at, chord[0], .1, 6); return; }
    for (const [x, level] of bed.drums) V.deep(c, out, at + x * long, about(level), mood === "BOSS" ? 38 : 46);
    if (bed.drops) fall(c, out, at, chord, bed.drops, tune);
    if (index > 1) sing(c, out, at, tune, notes, tune.singers[turn % tune.singers.length]);
  };
}
