"use strict";
/* Short sounds without files. Tools and weapons are noise, and messages are notes. */
const Sound = (() => {
  const NOTES = { select: [[392, 0, .05]], order: [[330, 0, .05], [440, .05, .06]], refused: [[150, 0, .12]], coin: [[988, 0, .06], [1319, .06, .16]], ready: [[523, 0, .09], [659, .08, .14]],
    door: [[110, 0, .3], [73, .16, .5]], horn: [[196, 0, .3], [294, .22, .6]],
    boss: [[82, 0, .7], [87, .12, .8], [62, .5, 1.1]], alarm: [[440, 0, .16], [349, .18, .16], [440, .36, .22]], age: [[262, 0, .22], [330, .2, .22], [392, .4, .22], [523, .6, .6]] };
  const HITS = { chop: [900, .06, .16], pick: [2600, .05, .1], hammer: [1300, .05, .12], clash: [3400, .09, .13], arrow: [5200, .12, .05] };
  const last = {};
  let context, noise, isOn = localStorage.getItem("realm-sound") !== "off";

  function wake() {
    if (!isOn || !navigator.userActivation?.hasBeenActive) return false;
    if (!context) {
      context = new AudioContext();
      noise = context.createBuffer(1, context.sampleRate / 4, context.sampleRate);
      const data = noise.getChannelData(0);
      for (let i = 0; i < data.length; i++) data[i] = Math.random() * 2 - 1;
    }
    context.resume();
    return true;
  }
  function volume(level, at, length) {
    const gain = context.createGain();
    gain.gain.setValueAtTime(level, at); gain.gain.exponentialRampToValueAtTime(.0005, at + length);
    gain.connect(context.destination);
    return gain;
  }
  function play(name) {
    if (!wake()) return;
    for (const [pitch, from, length] of NOTES[name]) {
      const tone = context.createOscillator(), at = context.currentTime + from;
      tone.type = name === "age" || name === "alarm" || name === "boss" || name === "horn" || name === "door" ? "sawtooth" : "triangle"; tone.frequency.value = pitch;
      tone.connect(volume(tone.type === "sawtooth" ? .035 : .08, at, length)); tone.start(at); tone.stop(at + length);
    }
  }
  /** @param near 0 to 1: how near the place is to the middle of the view */
  function hit(name, near) {
    const now = performance.now();
    if (near <= .05 || now - (last[name] ?? 0) < 130 || !wake()) return;
    last[name] = now;
    const [pitch, length, level] = HITS[name], source = context.createBufferSource(), filter = context.createBiquadFilter();
    source.buffer = noise; filter.type = "bandpass"; filter.frequency.value = pitch * (.9 + Math.random() * .2); filter.Q.value = 2.4;
    source.connect(filter).connect(volume(level * near, context.currentTime, length)); source.start(0, Math.random() * .1, length);
  }
  return { play, hit, get isOn() { return isOn; }, toggle() { isOn = !isOn; localStorage.setItem("realm-sound", isOn ? "on" : "off"); play("select"); } };
})();
