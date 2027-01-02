"use strict";
/* The sound of the land: wind, sea and leaves that never stop, and single birds, waves and drops. What the player looks at decides how loud each one is. */
const Nature = {};
{
  /** Each bed is noise through two filters, which comes and goes slowly. The level is for a place that is full of it. */
  const BEDS = {
    wind: { filters: [["lowpass", 420], ["highpass", 90]], level: .085, slow: .07, much: .45, speed: .8 },
    sea: { filters: [["lowpass", 620], ["highpass", 70]], level: .17, slow: .11, much: .6, speed: .6 },
    leaves: { filters: [["lowpass", 2600], ["highpass", 900]], level: .02, slow: .13, much: .6, speed: 1 },
  };
  let beds = null, next = 0;

  function open({ context: c, out }) {
    const made = { context: c };
    for (const [name, { filters, level, slow, much, speed }] of Object.entries(BEDS)) {
      const gain = c.createGain(), breath = c.createGain(), turn = c.createOscillator(), depth = c.createGain(); gain.gain.value = 0;
      turn.frequency.value = slow; depth.gain.value = much * .5; breath.gain.value = 1 - much * .5; turn.connect(depth).connect(breath.gain); turn.start(); breath.connect(gain).connect(out);
      for (const side of [-.7, .7]) Voices.endless(c, breath, Voices.noise(), { level, speed: speed * (1 + side * .1), side, filters, ends: [] });
      made[name] = gain;
    }
    return made;
  }
  function set(levels) {
    if (!beds) { const stage = Sound.outdoors; if (!stage) return; beds = open(stage); }
    for (const name of Object.keys(BEDS)) beds[name].gain.setTargetAtTime(levels[name] ?? 0, beds.context.currentTime, 1.3);
  }

  /** How much forest and water is near the middle of the view, from 0 to 1. */
  function around() {
    const [x, y] = MapView.toMap(innerWidth / 2, innerHeight / 2), n = Realm.rules.size; let trees = 0, water = 0;
    for (let i = 0; i < 24; i++) {
      const a = x + (Math.random() - .5) * 18 | 0, b = y + (Math.random() - .5) * 18 | 0;
      if (a < 0 || b < 0 || a >= n || b >= n || !Realm.explored[b * n + a]) continue;
      if (Realm.nodeAt(a, b)?.growth === "TREE") trees++; else if ("ow".includes(Ground.codeAt(a, b))) water++;
    }
    return { trees: Math.min(1, trees / 12), water: Math.min(1, water / 12) };
  }
  const side = () => Math.random() * 2 - 1;
  function call({ trees, water }, isCold) {
    if (isCold) { if (Math.random() < .3) Sound.hit("gust", .4 + Math.random() * .4, side()); return; }
    if (water > .25 && Math.random() < .5) Sound.hit("wave", water, side() / 2);
    else if (trees && Math.random() < .15 + trees * .6) Sound.hit("bird", .3 + Math.random() * .5, side());
  }

  /** @param place "LAND", "DEEP" for a dungeon, or null where nobody hears the land
      @param isFight true while the own people fight: then no bird sings */
  Nature.tick = (now, place, isFight) => {
    if (!place) { if (beds) set({}); next = 0; return; }
    if (now < next) return;
    next = now + 2200 + Math.random() * 3600;
    if (place === "DEEP") { set({ wind: .35 }); Sound.hit("drip", .4 + Math.random() * .5, side()); return; }
    const { weather, id } = Realm.state.season, isWet = weather === "RAIN" || weather === "STORM", isCold = weather === "SNOW" || id === "WINTER", near = around();
    set({ wind: weather === "STORM" || weather === "SNOW" ? 1 : isCold ? .8 : .5, sea: near.water, leaves: isCold ? 0 : near.trees });
    if (!isFight && !isWet) call(near, isCold);
  };
}
