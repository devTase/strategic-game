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
    EMBERS: { mood: "PEACE", style: "LOFI", beat: .4, meter: 4, root: 50, key: {},
      A: ["Dm G7 C Am Dm G7 C C", "z2 A2 d2 f e|d4 B2 A2|G4 c2 e2|e6 z2|f3 e d2 A2|B2 c B G4|E2 G2 c4|c4 z4"],
      B: ["F C Dm Am F C G7 Am", "a4 c2 f2|e4 g2 e2|f2 e2 d4|c4 A4|A2 c2 f3 g|g4 e4|d2 e2 f2 d2|c3 B A4"] },
    MOSS: { mood: "PEACE", style: "LOFI", beat: .42, meter: 4, root: 45, key: {},
      A: ["Am F C G7 Am F Dm Em", "e3 d c2 A2|A4 z4|G2 c2 e3 d|d6 z2|z2 e2 a2 g2|f3 e c4|d2 f2 a2 f2|e8"],
      B: ["F G7 Em Am F G7 Am Am", "a4 f2 c2|b3 a g4|g2 f2 e2 B2|c2 d2 e4|f2 a2 c'4|b2 a2 g2 d2|e4 c4|A8"] },
    CANDLES: { mood: "PEACE", style: "LOFI", beat: .38, meter: 4, root: 43, key: { F: 1 },
      A: ["G Em C D7 G Em Am D7", "B2 d2 g4|g2 f2 e4|e3 d c2 G2|A6 z2|z4 d2 g2|b3 a g4|a2 g2 e2 c2|d8"],
      B: ["C Bm Am G C Bm Am D7", "e4 g4|f3 e d4|c2 e2 a2 g2|g4 d4|g2 e2 c4|d2 f2 b4|a3 g e4|f4 d4"] },
    FIRST_SNOW: { mood: "PEACE", style: "LOFI", beat: .44, meter: 4, root: 50, key: { B: -1 },
      A: ["Dm Bb F C7 Dm Bb Gm Am", "f3 e d4|d2 c2 B4|A2 c2 f4|e6 z2|a3 g f4|f2 d2 B2 d2|g4 d4|e4 c4"],
      B: ["Bb C7 Am Dm Gm C7 F F", "b4 f4|g2 e2 c4|c2 e2 a4|a2 f2 d4|B2 d2 g4|b2 g2 e4|f8|z4 c4"] },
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
  const REST = { FOLK: [9, 22], LOFI: [2, 5] }, KEY = "realm-music", FORMS = { PEACE: "AABA", BATTLE: "AABB", NIGHT: "AABB", BOSS: "AABB", DUNGEON: "AB", ARENA: "AABB" };
  const STEPS = { C: 0, D: 2, E: 4, F: 5, G: 7, A: 9, B: 11 };

  /** The bars of a part: the chord, and the notes with their place and length in eighths. */
  function read({ key }, [chords, text]) {
    const bars = text.split("|");
    return chords.split(" ").map((name, i) => {
      const [, letter, flat, minor, seven] = /^([A-G])(b?)(m?)(7?)$/.exec(name), root = 48 + (STEPS[letter] - (flat ? 1 : 0) + 12) % 12, notes = [];
      let at = 0;
      for (const [, tone, octave, length] of bars[i].matchAll(/([A-Ga-gz])([,']?)(\d*)/g)) {
        const eighths = Number(length || 1), upper = tone.toUpperCase();
        if (tone !== "z") notes.push({ at, eighths, note: 60 + STEPS[upper] + (key[upper] ?? 0) + (tone === upper ? 0 : 12) + (octave === "'" ? 12 : octave ? -12 : 0) });
        at += eighths;
      }
      return { chord: [root, root + (minor ? 3 : 4), root + 7], seventh: root + (minor || seven ? 10 : 11), notes, length: at };
    });
  }

  const near = (level, part = .12) => level * (1 + (Math.random() - .5) * 2 * part);
  /** The calm style: an electric piano, a soft bass and slow drums below the lute or the flute. The second half of each beat comes late. */
  function lofi(c, out, start, tune, { chord: [root, third, fifth], seventh, notes }, { turn, index, isLast }) {
    const step = tune.beat, at = x => start + (x + (x % 2 ? .24 : 0)) * step + Math.random() * .014, tones = [third, fifth, seventh];
    const chord = (x, level, long) => tones.forEach((n, i) => V.keys(c, out, at(x) + i * .012, n, near(level), long * step));
    const lead = (voice, shift, level, long) => { for (const n of notes) voice(c, out, at(n.at) + .01, n.note + shift, near(level), n.eighths * step * long); };
    if (isLast) { chord(0, .07, 9); V.bass(c, out, at(0), root - 12, .15, 7 * step); return; }
    chord(0, .06, 5); if (index % 2) chord(5, .038, 3);
    V.bass(c, out, at(0), root - 12, near(.17), 3 * step); V.bass(c, out, at(5), root - 12, near(.11), step); V.bass(c, out, at(6), fifth - 12, near(.12), 2 * step);
    // The first bars are without drums.
    if (turn > 0 || index > 3) {
      for (const [x, level] of [[0, .3], [5, .2]]) V.tone(c, out, at(x), { f: 118, to: 46, len: .24, level: near(level) });
      for (const x of [2, 6]) { V.hiss(c, out, at(x) + .012, { f: 1500, q: .6, len: .15, level: near(.14) }); V.tone(c, out, at(x) + .012, { f: 205, to: 150, len: .09, level: .06 }); }
      for (let x = 0; x < 8; x++) V.hiss(c, out, at(x), { f: 5200, q: 1.1, len: .05, level: near(x % 2 ? .03 : .05, .3) });
    }
    const singer = ["lute", "keys", "flute", "both"][turn % 4];
    if (singer === "lute" || singer === "both") lead(V.pluck, -12, .17, 3);
    if (singer === "keys") lead(V.keys, 0, .06, 1.6);
    if (singer === "flute" || singer === "both") lead(V.flute, 0, singer === "both" ? .035 : .055, 1);
  }

  /** Plays one bar. `turn` is the number of the part in this tune, and `age` goes from 0 to 9. */
  function bar(c, out, start, tune, parts, how) {
    if (tune.style === "LOFI") { lofi(c, out, start, tune, parts, how); return; }
    const { chord: [root, third, fifth], notes, length } = parts, { mood, turn, index, age, isLast } = how;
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
  let song = null, before = null, rest = 0, foughtAt = -1e9, isBossFight = false, list = [], nature = 0, held = null, style = localStorage.getItem(KEY) ?? "LOFI";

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
    if (Warfield.isOpen) return "BATTLE";
    if (Arena.isOpen && Realm.state.duel && Realm.state.duel.winner < 0) return "ARENA";
    if (Council.isOpen && Realm.state.clan.fight) return "BOSS";
    if (Dungeon.isOpen && Realm.state.delve) return "DUNGEON";
    if (Realm.state.siege.isNight) return "NIGHT";
    return now - foughtAt < CALM ? isBossFight ? "BOSS" : "BATTLE" : Throne.isNear() ? "DUNGEON" : "PEACE";
  }

  /** The tunes of a mood in a new order each time, so none comes two times before the others. */
  function choose(wish) {
    const all = Object.keys(TUNES).filter(name => (wish !== "PEACE" || (TUNES[name].style ?? "FOLK") === style) && TUNES[name].mood === (wish === "ARENA" ? "BATTLE" : wish) && (wish !== "ARENA" || TUNES[name].meter === 6));
    let next = list.find(name => all.includes(name) && (name !== before || all.length === 1));
    if (!next) { list = [...list.filter(name => !all.includes(name)), ...all.sort(() => Math.random() - .5)]; next = list.find(name => all.includes(name) && (name !== before || all.length === 1)); }
    list.splice(list.indexOf(next), 1); before = next;
    return next;
  }

  function stop(seconds) {
    if (!song) return;
    const { gain, context } = song; gain.gain.setTargetAtTime(0, context.currentTime, seconds / 4); leave(seconds * 1.5); song = null;
  }
  /** The notes that already have a time still play, and then the song lets everything go. */
  function leave(seconds) {
    const { gain, tape, context } = song; tape?.end(context.currentTime + seconds); setTimeout(() => gain.disconnect(), seconds * 1000);
  }
  /** In a pause the music waits, and then the same tune goes on. */
  function wait() { if (song) { const { mood, tune, bars, index } = song; held = { mood, tune, bars, index: Math.max(0, index - 1) }; stop(.5); } }
  function begin({ context, out }, wish) {
    const old = held?.mood === wish ? held : null, tune = old?.tune ?? TUNES[choose(wish)], gain = context.createGain(), tape = tune.style === "LOFI" ? V.tape(context, gain) : null; gain.connect(out);
    const bars = old?.bars ?? [...FORMS[wish]].flatMap((part, turn) => read(tune, tune[part]).map(b => ({ ...b, turn })));
    held = null; song = { context, gain, tape, out: tape?.into ?? gain, tune, mood: wish, bars, index: old?.index ?? 0, at: context.currentTime + .15 };
  }

  function tick() {
    const now = performance.now();
    if (!Realm.state || document.hidden) { stop(.6); Sound.rain(0); return; }
    pour();
    if (!Realm.state.speed) { wait(); return; }
    listen(now); sing(now);
    const stage = Sound.stage;
    if (!stage) { stop(.6); return; }
    const wish = mood(now);
    if (song && song.mood !== wish) { stop(wish === "PEACE" ? 3 : 1); rest = wish === "PEACE" ? now + 4000 : 0; }
    if (!song) { if (wish !== "PEACE" || held || now >= rest) begin(stage, wish); return; }
    // The page was busy for some time, so the music goes on from here.
    if (song.at < stage.context.currentTime) song.at = stage.context.currentTime + .05;
    while (song && song.at < stage.context.currentTime + AHEAD) {
      const { tune, bars, index } = song, b = bars[index], isLast = wish === "PEACE" && index === bars.length - 1;
      bar(stage.context, song.out, song.at, tune, b, { mood: wish, turn: b.turn, index, age: Realm.state.age, isLast });
      song.at += b.length * tune.beat; song.index++;
      if (song.index < bars.length) continue;
      const { at } = song, long = at - stage.context.currentTime + 3, [least, most] = REST[style]; leave(long);
      if (wish === "PEACE") { song = null; rest = now + (long + least + Math.random() * (most - least)) * 1000; }
      else { begin(stage, wish); song.at = at; }
    }
  }

  /** The rain stays until the weather changes. Nobody hears it below the ground. */
  function pour() {
    const { speed, season: { weather } } = Realm.state, isWet = weather === "RAIN" || weather === "STORM";
    Sound.rain(!isWet || !speed || Warfield.isOpen || Dungeon.isOpen && Realm.state.delve ? 0 : weather === "STORM" ? 1 : .7);
  }

  /** Birds in the trees, waves at the coast and drops of water below the ground. */
  function sing(now) {
    if (now < nature) return;
    nature = now + 1400 + Math.random() * 3600;
    if (Dungeon.isOpen && Realm.state.delve) { Sound.hit("drip", .4 + Math.random() * .6, Math.random() * 2 - 1); return; }
    if (now - foughtAt < CALM || !Realm.state.speed || Arena.isOpen || Warfield.isOpen) return;
    const { weather, id } = Realm.state.season;
    if (weather === "RAIN" || weather === "STORM") return;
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
  return { TUNES, FORMS, read, bar,
    get style() { return style; }, set style(name) { if (name === style) return; style = name; localStorage.setItem(KEY, name); held = null; if (song?.mood === "PEACE") stop(1); rest = 0; },
    get now() { return song && Object.keys(TUNES).find(name => TUNES[name] === song.tune); }, get mood() { return song?.mood ?? null; } };
})();
