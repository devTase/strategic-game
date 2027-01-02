"use strict";
/* The soft instruments of the calm music and of the messages. Each one comes slowly, has few high tones and goes away in a large echo. */
{
  const V = Voices, { pitch, tone, hiss } = V, halls = new WeakMap();

  /** A gain that comes in `rise` seconds, stays until the end of the note, and goes away in `fall` seconds. */
  function swell(c, out, at, { len, level, rise, fall }) {
    const gain = c.createGain(), full = at + Math.max(len, rise);
    gain.gain.value = 0; gain.gain.setValueAtTime(0, at);
    gain.gain.linearRampToValueAtTime(level * .6, at + rise * .5); gain.gain.linearRampToValueAtTime(level, at + rise); gain.gain.setValueAtTime(level, full);
    gain.gain.linearRampToValueAtTime(level * .3, full + fall * .45); gain.gain.linearRampToValueAtTime(0, full + fall); gain.connect(out);
    return [gain, full + fall + .02];
  }
  function wave(c, out, at, end, { f, type = "sine", level = 1, side = 0 }) {
    const source = c.createOscillator(), much = c.createGain(), pan = c.createStereoPanner();
    source.type = type; source.frequency.value = f; much.gain.value = level; pan.pan.value = side;
    source.connect(much).connect(pan).connect(out); source.start(at); source.stop(end);
    return source;
  }
  /** The voice of a singer is never quite still. The sway comes late. */
  function sway(c, source, at, end, much) {
    const slow = c.createOscillator(), depth = c.createGain();
    slow.frequency.value = 4.6; depth.gain.setValueAtTime(0, at); depth.gain.linearRampToValueAtTime(much, at + 1.4); slow.connect(depth).connect(source.frequency); slow.start(at); slow.stop(end);
  }

  /** Long strings far away, below a dark filter that opens and closes again. */
  function pad(c, out, at, note, level, len, { rise = 2.4, fall = 3.4, light = 1 } = {}) {
    const f = pitch(note), [gain, end] = swell(c, out, at, { len, level, rise, fall }), body = c.createBiquadFilter();
    body.type = "lowpass"; body.Q.value = .3; body.frequency.setValueAtTime(140 + f, at); body.frequency.linearRampToValueAtTime(180 + f * 2.2 * light, at + Math.max(rise, len * .6)); body.frequency.linearRampToValueAtTime(140 + f, end); body.connect(gain);
    for (const [k, side] of [[.9972, -.6], [1.0028, .6]]) wave(c, body, at, end, { f: f * k, type: "sawtooth", level: .5, side });
    wave(c, body, at, end, { f, level: .7 });
  }
  /** Some people who sing "oo" in a stone hall. */
  function choir(c, out, at, note, level, len) {
    const f = pitch(note), [gain, end] = swell(c, out, at, { len, level, rise: Math.min(1.1, len * .5), fall: 1.8 });
    for (const [centre, q, part] of [[430, 3, 1], [840, 5, .34]]) {
      const mouth = c.createBiquadFilter(), much = c.createGain(); mouth.type = "bandpass"; mouth.frequency.value = Math.max(centre, f); mouth.Q.value = q; much.gain.value = part; mouth.connect(much).connect(gain);
      for (const [k, side] of [[.996, -.5], [1.004, .5]]) sway(c, wave(c, mouth, at, end, { f: f * k, type: "triangle", level: .8, side }), at, end, f * .006);
    }
  }
  /** A piano with felt on its strings: round, and without the hit of the hammer. */
  function felt(c, out, at, note, level, len = 3.2) {
    const f = pitch(note);
    tone(c, out, at, { f, len, level, rise: .016 }); tone(c, out, at, { f: f * 2.002, len: len * .45, level: level * .17, rise: .012 }); tone(c, out, at, { f: f * 3.01, len: len * .2, level: level * .05, rise: .01 });
  }
  /** A low whistle of wood with some breath. */
  function whistle(c, out, at, note, level, len) {
    const f = pitch(note), [gain, end] = swell(c, out, at, { len: len * .82, level, rise: Math.min(.3, len * .3), fall: .6 });
    for (const [type, part] of [["sine", .8], ["triangle", .24]]) sway(c, wave(c, gain, at, end, { f, type, level: part }), at, end, f * .005);
    hiss(c, out, at, { f: f * 1.5, q: 2, len: Math.max(.4, len * .8), level: level * .1, rise: .12 });
  }
  /** Horns behind a hill, for the large moments. */
  function warm(c, out, at, note, level, len) {
    const f = pitch(note), [gain, end] = swell(c, out, at, { len, level, rise: Math.min(.2, .09 + len * .1), fall: .7 }), body = c.createBiquadFilter();
    body.type = "lowpass"; body.Q.value = .4; body.frequency.setValueAtTime(f * 1.3, at); body.frequency.linearRampToValueAtTime(f * 2.6, at + .25); body.frequency.linearRampToValueAtTime(f * 1.4, end); body.connect(gain);
    for (const [k, side] of [[.998, -.4], [1.002, .4]]) wave(c, body, at, end, { f: f * k, type: "sawtooth", level: .5, side });
    wave(c, body, at, end, { f, level: .6 });
  }
  /** A large drum in the next valley: more air than skin. */
  function deep(c, out, at, level, f = 46) {
    tone(c, out, at, { f: f * 1.6, to: f, len: 1.3, level, rise: .014 }); tone(c, out, at, { f: f * 3.2, to: f * 2, len: .22, level: level * .16, rise: .01 });
  }

  function hallOf(c) { if (!halls.has(c)) halls.set(c, V.hall(c, 4.6)); return halls.get(c); }
  /** The air of the calm music: fewer high tones, a soft second answer after each note, and a large hall. */
  function haze(c, out) {
    const into = c.createGain(), soft = c.createBiquadFilter(), late = c.createDelay(1), again = c.createGain(), dark = c.createBiquadFilter(), hall = c.createConvolver(), wet = c.createGain(), answer = c.createGain();
    soft.type = "lowpass"; soft.frequency.value = 2400; soft.Q.value = .3; dark.type = "lowpass"; dark.frequency.value = 1300; late.delayTime.value = .58; again.gain.value = .36; answer.gain.value = .3; wet.gain.value = .9; hall.buffer = hallOf(c);
    into.connect(soft).connect(out); soft.connect(late).connect(dark).connect(again).connect(late); dark.connect(answer).connect(out); soft.connect(hall); dark.connect(hall); hall.connect(wet).connect(out);
    return { into, end() {} };
  }

  Object.assign(V, { pad, choir, felt, whistle, warm, deep, haze });
}
