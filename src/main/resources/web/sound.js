"use strict";
/* Short sounds from oscillators, so the page needs no files. The browser permits sound only after a click. */
const Sound = (() => {
  const NOTES = {
    order: [[520, 0, .05]], refused: [[170, 0, .11]], good: [[523, 0, .08], [784, .08, .13]], bad: [[330, 0, .1], [220, .1, .18]],
    alarm: [[660, 0, .12], [440, .16, .12], [660, .32, .12]], phase: [[392, 0, .1], [523, .1, .1], [659, .2, .1], [1046, .3, .3]],
    coins: [[1318, 0, .05], [1760, .05, .06], [2093, .1, .12]], loot: [[523, 0, .08], [659, .07, .08], [880, .14, .2]], hit: [[140, 0, .09], [90, .03, .14]],
    epic: [[440, 0, .1], [659, .1, .1], [880, .2, .12], [1318, .32, .35]], legend: [[392, 0, .14], [523, .13, .14], [659, .26, .14], [784, .39, .16], [1046, .54, .2], [1568, .74, .7]],
    won: [[523, 0, .14], [659, .14, .14], [784, .28, .14], [1046, .42, .5]], lost: [[392, 0, .2], [311, .2, .2], [233, .4, .5]],
  };
  const GAP = 250;
  let context, last = 0, isOn = localStorage.getItem("sound") !== "off";

  function play(name) {
    const now = performance.now();
    if (!isOn || !navigator.userActivation?.hasBeenActive || name !== "alarm" && now - last < GAP) return;
    last = now;
    context ??= new AudioContext();
    context.resume();
    for (const [pitch, from, length] of NOTES[name]) {
      const tone = context.createOscillator(), volume = context.createGain(), at = context.currentTime + from;
      tone.type = "triangle";
      tone.frequency.value = pitch;
      volume.gain.setValueAtTime(.09, at);
      volume.gain.exponentialRampToValueAtTime(.0008, at + length);
      tone.connect(volume).connect(context.destination);
      tone.start(at);
      tone.stop(at + length);
    }
  }

  return { play, get isOn() { return isOn; }, toggle() { isOn = !isOn; localStorage.setItem("sound", isOn ? "on" : "off"); play("order"); } };
})();
