"use strict";
/* The mixer and all short sounds. Something on the map is louder in the middle of the view, and it comes from its side. */
const Sound = (() => {
  const V = Voices, KEY = "realm-volume";
  const either = (a, b) => a + Math.random() * (b - a);
  const row = (c, o, at, notes, step, level, len) => notes.forEach((n, i) => V.felt(c, o, at + i * step * 1.4, n > 79 ? n - 12 : n, level * .5, len * 1.7));
  const brass = (c, o, at, chords) => { let t = at; for (const [notes, len] of chords) { for (const n of notes) V.warm(c, o, t, n, .05, len); t += len; } };

  /** Each sound is one function: the context, where it plays and when. */
  const SOUNDS = {
    // Orders and messages
    select: (c, o, t) => tap(c, o, t, 311, .05),
    order: (c, o, t) => tap(c, o, t, 247, .065),
    refused: (c, o, t) => { V.felt(c, o, t, 53, .07, .5); V.felt(c, o, t + .13, 50, .07, .8); },
    ready: (c, o, t) => row(c, o, t, [62, 69], .12, .13, 1.3),
    warn: (c, o, t) => { row(c, o, t, [65, 62], .2, .17, 1.4); V.warm(c, o, t, 50, .03, .9); },
    alarm: (c, o, t) => { V.deep(c, o, t, .15); V.deep(c, o, t + .6, .17); V.warm(c, o, t, 50, .055, .5); V.warm(c, o, t + .6, 57, .06, 1.2); },
    horn: (c, o, t) => { V.warm(c, o, t, 50, .075, .5); V.warm(c, o, t + .5, 57, .08, 1.1); },
    coin: (c, o, t) => { for (let i = 0; i < 2; i++) V.metal(c, o, t + i * .08, { f: either(1250, 1550), len: .3, level: .05 }); V.felt(c, o, t + .05, 69, .045, .9); },
    built: (c, o, t) => { knock(c, o, t, .09); knock(c, o, t + .16, .08); row(c, o, t + .32, [57, 62, 66], .1, .12, 1.3); },
    level: (c, o, t) => { knock(c, o, t, .05); row(c, o, t + .1, [62, 66, 69], .1, .09, 1.2); },
    trained: (c, o, t) => { V.deep(c, o, t, .09, 70); V.felt(c, o, t + .12, 62, .05, 1.2); },
    age: (c, o, t) => { brass(c, o, t, [[[50, 57, 62], .7], [[52, 60, 64], .7], [[55, 62, 67], .7], [[50, 57, 62, 66], 2.4]]); [0, 1.4, 2.1].forEach(x => V.deep(c, o, t + x, .3)); row(c, o, t + 2.2, [62, 66, 69, 74, 78], .16, .1, 2.4); V.bell(c, o, t + 2.1, { f: 294, len: 3.6, level: .1 }); },
    triumph: (c, o, t) => { brass(c, o, t, [[[57, 62, 66], .45], [[60, 64, 67], .55], [[50, 57, 62, 66], 1.5]]); [0, 1].forEach(x => V.deep(c, o, t + x, .26)); row(c, o, t + 1, [66, 69, 74], .14, .1, 1.8); },
    victory: (c, o, t) => { SOUNDS.age(c, o, t); for (let i = 0; i < 4; i++) V.bell(c, o, t + 2.6 + i * .7, { f: [294, 247, 220, 196][i], len: 3.4, level: .08 }); },
    defeat: (c, o, t) => { [[50, 0], [48, .9], [45, 1.8]].forEach(([n, x]) => { V.warm(c, o, t + x, n, .07, 1); V.deep(c, o, t + x, .22, 42); }); V.bell(c, o, t + 2.8, { f: 147, len: 4.5, level: .14 }); },
    door: (c, o, t) => { V.growl(c, o, t, { f: 46, len: .9, level: .1 }); V.drum(c, o, t + .75, .34, 48); V.hiss(c, o, t + .75, { f: 500, type: "lowpass", len: .4, level: .12 }); },
    // Chests: a rare prize plays longer
    chest0: (c, o, t) => chest(c, o, t, [74, 78, 81]),
    chest1: (c, o, t) => chest(c, o, t, [69, 74, 78, 81, 86]),
    chest2: (c, o, t) => { chest(c, o, t, [62, 69, 74, 78, 81, 86, 90]); V.bell(c, o, t + .95, { f: 880, len: 2, level: .09 }); },
    chest3: (c, o, t) => { chest(c, o, t, [62, 66, 69, 74, 78, 81, 86, 90, 93, 98]); brass(c, o, t + 1.15, [[[50, 57, 62, 66], 1.3]]); V.bell(c, o, t + 1.15, { f: 1175, len: 3, level: .1 }); V.drum(c, o, t + 1.15, .3, 60); },
    // Work
    chop: (c, o, t) => { V.hiss(c, o, t, { f: either(520, 700), q: 1.3, len: .1, level: .2, rise: .006 }); V.tone(c, o, t, { f: either(150, 180), to: 95, len: .11, level: .15 }); },
    pick: (c, o, t) => { V.metal(c, o, t, { f: either(1150, 1400), len: .18, level: .06 }); V.hiss(c, o, t, { f: 1300, q: 1, len: .06, level: .09, rise: .006 }); },
    hammer: (c, o, t) => knock(c, o, t, .2),
    // Fights
    clash: (c, o, t) => { V.metal(c, o, t, { f: either(950, 1500), len: either(.3, .5), level: .2 }); V.hiss(c, o, t, { f: 2400, q: .9, len: .07, level: .14, rise: .006 }); V.tone(c, o, t, { f: 180, to: 80, len: .1, level: .2 }); },
    thump: (c, o, t) => { V.tone(c, o, t, { f: either(120, 160), to: 55, len: .14, level: .34 }); V.hiss(c, o, t, { f: 700, type: "lowpass", len: .08, level: .22 }); },
    stomp: (c, o, t) => { V.tone(c, o, t, { f: 90, to: 32, len: .5, level: .3 }); V.hiss(c, o, t, { f: 420, type: "lowpass", len: .4, level: .26 }); },
    smash: (c, o, t) => { V.tone(c, o, t, { f: 150, to: 60, len: .16, level: .3 }); for (let i = 0; i < 3; i++) V.hiss(c, o, t + i * .035, { f: either(400, 1500), q: 2, len: .1, level: .42 }); },
    arrow: (c, o, t) => V.hiss(c, o, t, { f: 1700, to: 620, q: 2.2, len: .26, level: .26, rise: .05 }),
    fling: (c, o, t) => { knock(c, o, t, .24); V.hiss(c, o, t + .04, { f: 420, to: 1100, q: 1.4, len: .45, level: .4, rise: .16 }); },
    gun: (c, o, t) => { V.hiss(c, o, t, { f: 2600, to: 300, type: "lowpass", len: .26, level: .28 }); V.tone(c, o, t, { f: 130, to: 46, len: .2, level: .28 }); },
    boom: (c, o, t) => { V.hiss(c, o, t, { f: 2400, to: 120, type: "lowpass", len: .8, level: .46 }); V.tone(c, o, t, { f: 95, to: 30, len: .7, level: .36 }); },
    fire: (c, o, t) => V.hiss(c, o, t, { f: 380, to: 1500, q: .5, len: 1, level: .34, rise: .2 }),
    fall: (c, o, t) => { V.hiss(c, o, t, { f: 600, type: "lowpass", len: .16, level: .2 }); V.tone(c, o, t + .06, { f: 100, to: 46, len: .2, level: .24 }); },
    splash: (c, o, t) => { V.hiss(c, o, t, { f: 1800, to: 300, q: .5, len: 1.4, level: .3, rise: .08 }); V.tone(c, o, t, { f: 80, to: 34, len: .9, level: .26 }); },
    collapse: (c, o, t) => { V.tone(c, o, t, { f: 80, to: 28, len: 1.2, level: .42 }); for (let i = 0; i < 9; i++) V.hiss(c, o, t + i * either(.06, .12), { f: either(240, 1300), q: 1.2, len: either(.12, .4), level: .26 }); },
    // Bosses
    burp: (c, o, t) => { V.growl(c, o, t, { f: 62, len: .55, level: .2 }); V.tone(c, o, t + .05, { f: 120, to: 62, type: "triangle", len: .5, level: .14 }); V.tone(c, o, t + .5, { f: 210, to: 330, len: .09, level: .1 }); },
    roar: (c, o, t) => { V.growl(c, o, t, { f: 88, len: 1.5, level: .3 }); V.drum(c, o, t, .4, 46); V.drum(c, o, t + .6, .32, 46); },
    wake: (c, o, t) => { [0, .7, 1.4].forEach((x, i) => SOUNDS.stomp(c, o, t + x + i * .02)); V.growl(c, o, t + 1.6, { f: 54, len: 2.8, level: .4 }); V.horn(c, o, t + 1.6, 38, .1, 2.4); V.horn(c, o, t + 1.6, 44, .07, 2.4); V.bell(c, o, t + 1.6, { f: 110, len: 4, level: .16 }); },
    // Seasons, eggs, treasures and the red moon
    season: (c, o, t) => { row(c, o, t, [62, 66, 69, 74, 78], .11, .13, 1.8); V.bell(c, o, t + .5, { f: 587, len: 2.2, level: .07 }); },
    thunder: (c, o, t) => { V.hiss(c, o, t, { f: 900, to: 90, type: "lowpass", len: 2.6, level: .3, rise: .05 }); V.tone(c, o, t + .1, { f: 60, to: 28, len: 1.8, level: .22 }); },
    gust: (c, o, t) => V.hiss(c, o, t, { f: 320, to: 620, q: 2.6, len: 3.4, level: .2, rise: 1.5 }),
    hatch: (c, o, t) => { [0, .16, .27].forEach(x => V.hiss(c, o, t + x, { f: 2600, q: 3, len: .05, level: .4 })); for (let i = 0; i < 3; i++) V.tone(c, o, t + .5 + i * .14, { f: 1500 + i * 220, to: 2300 + i * 200, len: .1, level: .07, rise: .02 }); row(c, o, t + .55, [69, 74, 78, 81, 86], .08, .15, 1.6); },
    dig: (c, o, t) => { V.hiss(c, o, t, { f: 620, q: .9, len: .2, level: .7, rise: .03 }); V.tone(c, o, t, { f: 130, to: 70, len: .1, level: .3 }); },
    oil: (c, o, t) => V.hiss(c, o, t, { f: 5200, to: 2400, q: .6, len: 1.1, level: .28, rise: .12 }),
    bolt: (c, o, t) => { knock(c, o, t, .36); V.hiss(c, o, t + .02, { f: 1700, to: 500, q: 1.6, len: .34, level: .46, rise: .03 }); V.pluck(c, o, t, 33, .22, .3); },
    howl: (c, o, t) => [0, .5, 1.1].forEach((x, i) => V.tone(c, o, t + x, { f: 260 + i * 30, to: 420 + i * 30, len: 1.9, level: .045, rise: .8 })),
    moon: (c, o, t) => { V.bell(c, o, t, { f: 98, len: 5, level: .24 }); V.bell(c, o, t + 1.8, { f: 98, len: 5, level: .2 }); V.warm(c, o, t + .5, 38, .08, 2); V.warm(c, o, t + 2.5, 39, .07, 2.4); SOUNDS.howl(c, o, t + 2.8); },
    dawn: (c, o, t) => { brass(c, o, t, [[[50, 57, 62], .5], [[55, 59, 62], .5], [[57, 61, 64], .5], [[50, 57, 62, 66], 1.6]]); row(c, o, t + 1.5, [74, 78, 81, 86], .1, .14, 2); },
    shield: (c, o, t) => { V.tone(c, o, t, { f: 147, to: 294, type: "triangle", len: 1.6, level: .13, rise: .7 }); V.hiss(c, o, t, { f: 500, to: 3600, q: 2, len: 1.4, level: .1, rise: .9 }); row(c, o, t + .5, [62, 69, 74, 78, 81], .12, .12, 2.2); V.bell(c, o, t + 1.1, { f: 587, len: 3, level: .09 }); },
    unshield: (c, o, t) => { V.tone(c, o, t, { f: 294, to: 98, type: "triangle", len: 1.3, level: .13 }); [81, 78, 74, 69].forEach((n, i) => V.metal(c, o, t + i * .09, { f: 440 * 2 ** ((n + 12 - 69) / 12), len: .5, level: .07 })); },
    // The dragon, the tournament and the plague
    wings: (c, o, t) => { V.hiss(c, o, t, { f: 240, to: 520, q: .7, type: "lowpass", len: .42, level: .5, rise: .16 }); V.tone(c, o, t + .08, { f: 74, to: 44, len: .24, level: .16, rise: .06 }); },
    fanfare: (c, o, t) => brass(c, o, t, [[[62], .16], [[62], .16], [[62, 66], .16], [[57, 62, 66, 69], .55], [[62, 66], .16], [[62, 66, 69, 74], 1]]),
    hoofs: (c, o, t) => { for (let i = 0; i < 24; i++) { const x = t + Math.floor(i / 3) * .4 + i % 3 * .095; V.tone(c, o, x, { f: either(150, 200), to: 80, len: .06, level: .16 + i * .005 }); V.hiss(c, o, x, { f: 900, q: 1.2, len: .04, level: .16 }); } },
    plague: (c, o, t) => { V.bell(c, o, t, { f: 147, len: 3.4, level: .2 }); V.bell(c, o, t + 1.1, { f: 139, len: 3.8, level: .2 }); for (const x of [.6, .84]) V.hiss(c, o, t + x, { f: either(700, 900), q: 1.4, len: .13, level: .22, rise: .02 }); },
    // Arena
    cheer: (c, o, t) => crowd(c, o, t, 1.6, .2),
    roars: (c, o, t) => { crowd(c, o, t, 3.4, .3); SOUNDS.triumph(c, o, t); },
    lift: (c, o, t) => { V.tone(c, o, t, { f: 220, to: 660, type: "triangle", len: .5, level: .16, rise: .3 }); V.hiss(c, o, t, { f: 600, to: 3000, q: 2, len: .5, level: .1, rise: .3 }); },
    great: (c, o, t) => { SOUNDS.stomp(c, o, t); V.metal(c, o, t, { f: 1100, len: .7, level: .22 }); crowd(c, o, t + .08, 1.3, .2); },
    block: (c, o, t) => { V.metal(c, o, t, { f: 620, len: .6, level: .4 }); V.tone(c, o, t, { f: 170, to: 80, len: .12, level: .3 }); crowd(c, o, t + .08, .9, .13); },
    full: (c, o, t) => row(c, o, t, [74, 81, 86], .05, .17, .8),
    // The land
    bird: (c, o, t) => { const f = either(1900, 2900), n = 2 + Math.random() * 3 | 0; for (let i = 0; i < n; i++) V.tone(c, o, t + i * .16, { f: f * either(.95, 1.08), to: f * either(1.03, 1.2), len: .11, level: .016, rise: .035 }); },
    wave: (c, o, t) => V.hiss(c, o, t, { f: 420, to: 800, q: .4, len: 3.2, level: .07, rise: 1.3 }),
    drip: (c, o, t) => V.tone(c, o, t, { f: either(900, 1300), to: 1900, len: .07, level: .07 }),
  };
  /** A finger on wood: short, low and soft, because the player hears it all the time. */
  function tap(c, o, t, f, level) { f *= either(.97, 1.03); V.tone(c, o, t, { f, to: f * .8, len: .09, level, rise: .006 }); V.hiss(c, o, t, { f: 420, type: "lowpass", len: .05, level: level * .4, rise: .006 }); }
  function knock(c, o, t, level) { V.hiss(c, o, t, { f: either(700, 950), q: 1.8, len: .07, level: level * .8, rise: .005 }); V.tone(c, o, t, { f: either(260, 320), to: 190, len: .07, level: level * .8 }); }
  /** The lid opens, and then the prize shines. */
  function chest(c, o, t, notes) { V.tone(c, o, t, { f: 90, to: 210, type: "triangle", len: .3, level: .03, rise: .12 }); knock(c, o, t + .3, .12); row(c, o, t + .38, notes.map(n => n - 12), .09, .17, 1.8); }
  function crowd(c, o, t, len, level) { for (const [f, q] of [[520, 2], [980, 2.4], [1700, 3]]) V.hiss(c, o, t, { f, to: f * 1.15, q, len, level: level * either(.45, .6), rise: len * .34 }); }

  /** Sounds of one name do not come nearer together than this, in milliseconds. */
  const GAPS = { lightning: 700, tremor: 700, rally: 1200, volley: 900, harvest: 1200, prayer: 900, wings: 400, oil: 500, dig: 700, gust: 2800, thunder: 3000, howl: 4000, chop: 700, pick: 800, hammer: 620, alarm: 9000, warn: 4000, ready: 2600, trained: 2600, built: 1600, collapse: 500, coin: 420, roar: 3000, level: 900, cheer: 1500, fall: 160, wave: 2800, burp: 900 };
  const NEW_GAP = 110;
  /** So many sounds from the map can play in one moment. A large battle must stay clear. */
  const MOST = 14;
  const last = {}, volume = { effects: .8, music: .55, ...JSON.parse(localStorage.getItem(KEY) ?? "{}") };
  let context, effects, music, room, isOn = localStorage.getItem("realm-sound") !== "off", busy = [];

  /** The way of all sound: two controls, an echo, and a limit so that nothing is too loud. */
  function mixer(c) {
    const limit = c.createDynamicsCompressor(), dull = c.createBiquadFilter(), echo = c.createConvolver(), wet = c.createGain(), end = c.createGain(), one = c.createGain(), two = c.createGain(), toRoom = c.createGain();
    limit.threshold.value = -9; limit.knee.value = 6; limit.ratio.value = 12; limit.attack.value = .003; limit.release.value = .18; limit.connect(end); end.gain.value = .75; end.connect(c.destination);
    echo.buffer = V.hall(c, 2.8); wet.gain.value = .6; echo.connect(wet).connect(limit); dull.type = "highshelf"; dull.frequency.value = 2600; dull.gain.value = -9;
    one.connect(dull).connect(limit); two.connect(limit); toRoom.gain.value = .3; dull.connect(toRoom); toRoom.connect(echo);
    const far = c.createGain(); far.gain.value = .4; two.connect(far); far.connect(echo);
    return { effects: one, music: two, room: toRoom };
  }
  /** The browser permits sound only after the first click or key. */
  function wake() {
    if (!isOn || !navigator.userActivation?.hasBeenActive) return false;
    if (!context) { context = new AudioContext(); ({ effects, music, room } = mixer(context)); level(); }
    if (context.state === "suspended") context.resume();
    return true;
  }
  /** The ear hears a square as an even step. */
  function level() { if (context) for (const [bus, name] of [[effects, "effects"], [music, "music"]]) bus.gain.setTargetAtTime(isOn ? volume[name] ** 2 * 1.6 : 0, context.currentTime, .03); }

  function isEarly(name) { const now = performance.now(); if (now - (last[name] ?? -1e9) < (GAPS[name] ?? NEW_GAP)) return true; last[name] = now; return false; }
  function play(name) { if (volume.effects > 0 && wake() && !isEarly(name)) SOUNDS[name](context, effects, context.currentTime + .005); }

  /** @param near 0 to 1: how near the place is to the middle of the view
      @param side -1 to 1: from the left to the right */
  function hit(name, near, side = 0) {
    if (near <= .05 || volume.effects <= 0 || !wake()) return;
    const now = context.currentTime; busy = busy.filter(x => x > now);
    if (busy.length >= MOST || isEarly(name)) return;
    busy.push(now + .25);
    const gain = context.createGain(), pan = context.createStereoPanner();
    gain.gain.value = near; pan.pan.value = Math.max(-1, Math.min(1, side)) * .7; gain.connect(pan).connect(effects);
    SOUNDS[name](context, gain, now + .005);
  }

  let shower = null;
  /** The rain goes on until the level is 0. The level is 0 to 1. */
  function rain(level) {
    if (level === (shower?.level ?? 0)) return;
    if (!shower) { if (!wake()) return; const gain = context.createGain(); gain.gain.value = 0; gain.connect(effects); shower = { gain, end: V.rain(context, gain) }; }
    shower.level = level; shower.gain.gain.setTargetAtTime(level, context.currentTime, level ? 1.2 : .25);
    if (!level) { shower.end(context.currentTime + 2); shower = null; }
  }

  return { play, hit, rain, SOUNDS, parts: { either, row, brass, knock, crowd }, mixer, volume,
    get isOn() { return isOn; }, toggle() { isOn = !isOn; localStorage.setItem("realm-sound", isOn ? "on" : "off"); level(); play("select"); },
    set(name, value) { volume[name] = value; localStorage.setItem(KEY, JSON.stringify(volume)); if (!isOn) { isOn = true; localStorage.setItem("realm-sound", "on"); } wake(); level(); },
    /** Where the music plays, or null if nobody can hear it. */
    get stage() { return volume.music > 0 && wake() && context.state === "running" ? { context, out: music } : null; }, /** Where the wind and the sea play, or null. */ get outdoors() { return volume.effects > 0 && wake() && context.state === "running" ? { context, out: effects } : null; } };
})();
