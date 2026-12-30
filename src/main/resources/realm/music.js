"use strict";
/* The music. The tunes are notes in text, and the instruments change with the age of the town and with what happens. */
const Music = (() => {
  const V = Voices;
  /** A letter is a note and a number its length in eighths: C is the C in the middle, c is one octave higher, c' two, and z is silence.
      `key` has the half tones of the letters that are not the white key. Each tune has a part A and a part B, and one chord for each bar. */
  const TUNES = {
    HEARTH: { mood: "PEACE", beat: .4, meter: 6, root: 50, key: {},
      A: ["Dm C Dm Am Dm C Am Dm", "A2 d d2 e|e2 d c2 G|A2 d f2 e|c2 d e3|f2 g a2 f|g2 e c2 e|e2 d c2 B|d6"],
      B: ["F C G Dm F C Am Dm", "a3 c'2 a|g3 e2 g|b2 a g2 d|f2 e d3|a3 c'2 a|g2 a g2 e|c2 d e2 c|d6"] },
    ORCHARD: { mood: "PEACE", beat: .36, meter: 3, root: 43, key: {},
      A: ["G F G Dm C G F G", "d4 B2|c2 A4|B2 d2 g2|f2 e2 d2|e4 g2|d4 B2|c2 B2 A2|G6"],
      B: ["C G F C C G F G", "g4 e2|g2 a2 b2|a4 f2|g6|e2 f2 g2|d4 B2|A2 c2 A2|G6"] },
    RIVER: { mood: "PEACE", beat: .42, meter: 4, root: 45, key: {},
      A: ["Am G F Em Am G Em Am", "A2 c2 e3 d|d2 B2 G4|A2 c2 f3 e|e6 z2|e2 a2 a3 g|g2 d2 B4|B2 c B G2 B2|A8"],
      B: ["F C G Am F C Em Am", "f4 a4|g3 e c4|d2 e2 d2 B2|c2 B2 A4|f4 a4|g2 e2 g4|e3 d B4|A8"] },
    MARKET_DAY: { mood: "PEACE", beat: .24, meter: 6, root: 50, key: { F: 1 },
      A: ["D C D Am D C Am D", "d2 f a2 f|g2 e c2 e|d2 f a2 b|a2 g e3|d2 f a2 f|g2 e c2 e|e2 c A2 c|d3 d3"],
      B: ["G D C D G D C D", "b2 a g2 b|a2 f d3|e2 g c'2 g|a6|b2 a g2 b|a2 f d2 f|g2 e c2 e|d6"] },
    BANNERS: { mood: "BATTLE", beat: .23, meter: 4, root: 38, key: { B: -1 },
      A: ["Dm Dm Bb C Dm Dm Gm Am", "D3 D F2 A2|A3 G F2 D2|F2 B2 d3 c|c4 G4|D3 D F2 A2|d3 c A4|B2 A2 G2 B2|A8"],
      B: ["F C Gm Dm F C Am Dm", "c3 A F2 A2|G3 E C4|B3 A G2 B2|A6 z2|c3 A F2 A2|G2 c2 e4|e2 c2 A2 c2|d8"] },
    IRON_GATE: { mood: "BATTLE", beat: .2, meter: 6, root: 40, key: { F: 1 },
      A: ["Em D Em Bm C D Bm Em", "E2 G B2 e|d2 A F3|E2 G B2 e|f2 d B3|e2 c G2 c|d2 f a3|f2 d B2 d|e6"],
      B: ["G D Am Em C D Bm Em", "g2 d B2 d|f2 d A3|e2 c A2 c|B6|g2 e c2 e|f2 a f2 d|d2 B F2 B|e6"] },
    RED_MOON: { mood: "NIGHT", beat: .24, meter: 4, root: 38, key: { B: -1 },
      A: ["Dm Dm Bb Am Gm Dm Am Dm", "D2 A2 d4|f2 e2 d4|d2 B2 F4|E2 A2 c4|G2 B2 d4|f2 d2 A4|c2 A2 E4|D8"],
      B: ["F C Dm Bb Gm Dm Am Dm", "c2 f2 c4|e2 c2 G4|f2 e2 d4|f2 d2 B4|g2 f2 d4|a4 f4|e2 d2 c4|d8"] },
    OLD_POWER: { mood: "BOSS", beat: .32, meter: 4, root: 36, key: { E: -1, A: -1, B: -1 },
      A: ["Cm Cm Ab Gm Cm Ab Fm Gm", "C4 E2 D2|C4 G4|A4 G2 E2|G6 z2|c4 B2 A2|A2 G2 E4|F2 A2 c2 A2|G8"],
      B: ["Fm Cm Ab Gm Fm Cm Gm Cm", "c4 A4|G2 E2 C4|c2 e2 c2 A2|B4 G4|c4 A4|G2 c2 e4|d2 B2 G2 B2|c8"] },
    DEEP: { mood: "DUNGEON", beat: .46, meter: 4, root: 40, key: {},
      A: ["Em F Em Em Am F Dm Em", "E4 z4|F2 E2 C4|B,4 E4|z8|A4 c4|c2 A2 F4|F2 E2 D4|E8"],
      B: ["Am Em F Em Am Dm F Em", "c4 A4|B6 z2|A2 F2 C4|E8|z4 A4|F4 D4|C2 F2 A4|z4 E4"] },
  };
  /** A town in peace has some time without music. */
  const REST = [9, 22], FORMS = { PEACE: "AABA", BATTLE: "AABB", NIGHT: "AABB", BOSS: "AABB", DUNGEON: "AB", ARENA: "AABB" };
  const STEPS = { C: 0, D: 2, E: 4, F: 5, G: 7, A: 9, B: 11 };

  /** The bars of a part: the chord, and the notes with their place and length in eighths. */
  function read({ key }, [chords, text]) {
    const bars = text.split("|");
    return chords.split(" ").map((name, i) => {
      const [, letter, flat, minor] = /^([A-G])(b?)(m?)$/.exec(name), root = 48 + (STEPS[letter] - (flat ? 1 : 0) + 12) % 12, notes = [];
      let at = 0;
      for (const [, tone, octave, length] of bars[i].matchAll(/([A-Ga-gz])([,']?)(\d*)/g)) {
        const eighths = Number(length || 1), upper = tone.toUpperCase();
        if (tone !== "z") notes.push({ at, eighths, note: 60 + STEPS[upper] + (key[upper] ?? 0) + (tone === upper ? 0 : 12) + (octave === "'" ? 12 : octave ? -12 : 0) });
        at += eighths;
      }
      return { chord: [root, root + (minor ? 3 : 4), root + 7], notes, length: at };
    });
  }

  const near = (level, part = .12) => level * (1 + (Math.random() - .5) * 2 * part);
  /** Plays one bar. `turn` is the number of the part in this tune, and `age` goes from 0 to 9. */
  function bar(c, out, start, tune, { chord: [root, third, fifth], notes, length }, { mood, turn, index, age, isLast }) {
    const step = tune.beat, isLoud = mood === "BATTLE" || mood === "BOSS" || mood === "ARENA" || mood === "NIGHT", at = x => start + x * step + Math.random() * .008;
    const lead = (voice, shift, level, long = 1) => { for (const n of notes) voice(c, out, at(n.at), n.note + shift, near(level) * (n.at === 0 ? 1.12 : 1), n.eighths * step * long); };
    const strum = (x, tones, level) => tones.forEach((n, i) => V.pluck(c, out, at(x) + i * .022, n, near(level), 2));

    if (!isLoud) {
      const isDeep = mood === "DUNGEON";
      // The harp or the lute below the tune
      if (isLast) strum(0, [root - 12, root, fifth, root + 12, third + 12], .1);
      else if (isDeep) { V.pluck(c, out, at(0), root - 12, .16, 2.4); if (index % 2) V.pluck(c, out, at(5), fifth, .08, 2.4); }
      else if (tune.meter === 3) { V.pluck(c, out, at(0), root - 12, near(.12), 2); strum(2, [third, fifth, root + 12], .055); strum(4, [third, fifth, root + 12], .045); }
      else (tune.meter === 6 ? [root - 12, fifth - 12, root, third, root, fifth - 12] : [root - 12, fifth - 12, root, third, fifth, third, root, fifth - 12]).forEach((n, i) => V.pluck(c, out, at(i), n, near(i ? .06 : .115), 1.8));
      // Who sings: one after the other, and in the end together
      const singer = isDeep ? "lute" : ["lute", "flute", age >= 2 ? "fiddle" : "flute", "both"][turn % 4];
      if (singer === "lute" || singer === "both") lead(V.pluck, isDeep ? 0 : -12, isDeep ? .17 : .19, 3);
      if (singer === "flute" || singer === "both") lead(V.flute, 0, singer === "both" ? .06 : .085);
      if (singer === "fiddle") lead(V.fiddle, -12, .085);
      if (isDeep && index % 2 === 0) V.drone(c, out, start, tune.root, .022, length * step * 2);
      if (!isDeep && age >= 3 && index % 2 === 0) V.drone(c, out, start, tune.root, .013, length * step * 2 - .6);
      if (!isDeep && age >= 5 && turn % 2) V.fiddle(c, out, start, third, .014, length * step);
      if (!isDeep && turn > 0 && !isLast) { V.drum(c, out, at(0), .09); V.drum(c, out, at(tune.meter === 6 ? 3 : 4), .05, 96); if (step < .3) for (const x of [2, 5]) V.rattle(c, out, at(x), .02); }
      return;
    }

    const isBoss = mood === "BOSS", isSix = tune.meter === 6, half = length / 2;
    // The drums carry the fight
    for (const [x, level, f] of isBoss ? [[0, .42, 46], [3, .2, 60], [4, .34, 46], [7, .2, 60]] : isSix ? [[0, .36, 58], [2, .14, 90], [3, .26, 66], [5, .16, 90]] : [[0, .36, 56], [3, .2, 76], [4, .28, 60], [6, .16, 88], [7, .16, 88]]) V.drum(c, out, at(x), near(level), f);
    if (!isBoss) for (let x = 0; x < length; x++) V.rattle(c, out, at(x), near(x % 2 ? .018 : .03));
    if (isBoss && index % 4 === 0) V.bell(c, out, start, { f: V.pitch(tune.root + 12), len: 3.5, level: .12 });
    // Low strings on each beat, and long chords in the later ages
    for (let x = 0; x < length; x += isBoss ? 2 : 1) V.fiddle(c, out, at(x), x % (isSix ? 3 : 4) === 0 ? root - 12 : x % 2 ? root : fifth - 12, near(x % (isSix ? 3 : 4) ? .026 : .04), step * (isBoss ? 1.7 : .7));
    if (isBoss || age >= 4) for (const n of [third, fifth]) V.fiddle(c, out, start, n, .016, length * step);
    if (mood === "ARENA") { lead(turn % 2 ? V.fiddle : V.flute, 0, turn % 2 ? .08 : .11); strum(0, [root, third, fifth], .07); strum(half, [root, third, fifth], .055); return; }
    if (turn % 2 === 0) lead(V.horn, -12, isBoss ? .1 : .085); else { lead(V.fiddle, 0, .075); lead(V.horn, -12, .05); }
  }

  // --- What plays now

  /** The music looks this far into the future, in seconds. */
  const AHEAD = .8, TICK = 250, CALM = 9000;
  let song = null, before = null, rest = 0, foughtAt = -1e9, isBossFight = false, list = [], nature = 0;

  /** True if somebody fights with one of the own people. A hunt and one wolf are not a battle. */
  function listen(now) {
    let count = 0, isBoss = false;
    for (const unit of Realm.units.values()) {
      if (unit.task !== "FIGHT") continue;
      const target = Realm.units.get(unit.target) ?? Realm.sites.get(unit.target);
      if (!target || unit.owner !== 0 && target.owner !== 0 || target.kind === "DEER") continue;
      count++; if (Realm.rules.bosses[unit.kind] || Realm.rules.bosses[target.kind]) isBoss = true;
    }
    if (count > 2 || isBoss) { isBossFight = isBoss || isBossFight && now - foughtAt < CALM; foughtAt = now; }
  }
  function mood(now) {
    if (Arena.isOpen && Realm.state.duel && Realm.state.duel.winner < 0) return "ARENA";
    if (Dungeon.isOpen && Realm.state.delve) return "DUNGEON";
    if (Realm.state.siege.isNight) return "NIGHT";
    return now - foughtAt < CALM ? isBossFight ? "BOSS" : "BATTLE" : "PEACE";
  }

  /** The tunes of a mood in a new order each time, so none comes two times before the others. */
  function choose(wish) {
    const all = Object.keys(TUNES).filter(name => TUNES[name].mood === (wish === "ARENA" ? "BATTLE" : wish) && (wish !== "ARENA" || TUNES[name].meter === 6));
    let next = list.find(name => all.includes(name) && (name !== before || all.length === 1));
    if (!next) { list = [...list.filter(name => !all.includes(name)), ...all.sort(() => Math.random() - .5)]; next = list.find(name => all.includes(name) && (name !== before || all.length === 1)); }
    list.splice(list.indexOf(next), 1); before = next;
    return next;
  }

  function stop(seconds) {
    if (!song) return;
    const { gain, context } = song; song = null;
    gain.gain.setTargetAtTime(0, context.currentTime, seconds / 4); setTimeout(() => gain.disconnect(), seconds * 1500);
  }
  function begin({ context, out }, wish) {
    const tune = TUNES[choose(wish)], gain = context.createGain(); gain.connect(out);
    const bars = [...FORMS[wish]].flatMap((part, turn) => read(tune, tune[part]).map(b => ({ ...b, turn })));
    song = { context, gain, tune, mood: wish, bars, index: 0, at: context.currentTime + .15 };
  }

  function tick() {
    const now = performance.now();
    if (!Realm.state || document.hidden) { stop(.6); return; }
    listen(now); sing(now);
    const stage = Sound.stage;
    if (!stage) { stop(.6); return; }
    const wish = mood(now);
    if (song && song.mood !== wish) { stop(wish === "PEACE" ? 3 : 1); rest = wish === "PEACE" ? now + 4000 : 0; }
    if (!song) { if (wish !== "PEACE" || now >= rest) begin(stage, wish); return; }
    // The page was busy for some time, so the music goes on from here.
    if (song.at < stage.context.currentTime) song.at = stage.context.currentTime + .05;
    while (song && song.at < stage.context.currentTime + AHEAD) {
      const { tune, bars, index } = song, b = bars[index], isLast = wish === "PEACE" && index === bars.length - 1;
      bar(stage.context, song.gain, song.at, tune, b, { mood: wish, turn: b.turn, index, age: Realm.state.age, isLast });
      song.at += b.length * tune.beat; song.index++;
      if (song.index < bars.length) continue;
      const { gain, at } = song, long = (at - stage.context.currentTime + 3) * 1000; setTimeout(() => gain.disconnect(), long);
      if (wish === "PEACE") { song = null; rest = now + long + (REST[0] + Math.random() * (REST[1] - REST[0])) * 1000; }
      else { begin(stage, wish); song.at = at; }
    }
  }

  /** Birds in the trees, waves at the coast and drops of water below the ground. */
  function sing(now) {
    if (now < nature) return;
    nature = now + 1400 + Math.random() * 3600;
    if (Dungeon.isOpen && Realm.state.delve) { Sound.hit("drip", .4 + Math.random() * .6, Math.random() * 2 - 1); return; }
    if (now - foughtAt < CALM || !Realm.state.speed || Arena.isOpen) return;
    const { weather, id } = Realm.state.season;
    if (weather === "RAIN" || weather === "STORM") { nature = now + 2300; Sound.hit("rain", 1, Math.random() * .6 - .3); return; }
    if (weather === "SNOW" || id === "WINTER" && Math.random() < .3) { Sound.hit("gust", .5 + Math.random() * .5, Math.random() * 2 - 1); return; }
    const [x, y] = MapView.toMap(innerWidth / 2, innerHeight / 2), n = Realm.rules.size; let trees = 0, water = 0;
    for (let i = 0; i < 24; i++) {
      const a = x + (Math.random() - .5) * 18 | 0, b = y + (Math.random() - .5) * 18 | 0;
      if (a < 0 || b < 0 || a >= n || b >= n || !Realm.explored[b * n + a]) continue;
      if (Realm.nodeAt(a, b)?.growth === "TREE") trees++; else if ("ow".includes(Ground.codeAt(a, b))) water++;
    }
    if (water > 3 && Math.random() < .7) Sound.hit("wave", Math.min(1, water / 12), Math.random() - .5);
    else if (trees && id !== "WINTER" && Math.random() < .3 + trees / 12) Sound.hit("bird", .5 + Math.random() * .5, Math.random() * 2 - 1);
  }

  setInterval(tick, TICK);
  return { TUNES, FORMS, read, bar, get now() { return song && Object.keys(TUNES).find(name => TUNES[name] === song.tune); }, get mood() { return song?.mood ?? null; } };
})();
