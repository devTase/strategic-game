"use strict";
/* The instruments. Each one plays into a node of a context at a time, and no file is necessary: all sound is code. */
const Voices = (() => {
  const RATE = 32000, strings = new Map();
  let dust;
  /** The frequency of a note. 60 is the C in the middle, and each step is a half tone. */
  const pitch = note => 440 * 2 ** ((note - 69) / 12);

  function noise() {
    if (dust) return dust;
    dust = new AudioBuffer({ length: RATE * 2, sampleRate: RATE });
    const data = dust.getChannelData(0);
    for (let i = 0; i < data.length; i++) data[i] = Math.random() * 2 - 1;
    return dust;
  }

  /** The echo of a stone hall: noise that becomes quiet, different for the two ears. */
  function hall(c, seconds) {
    const buffer = c.createBuffer(2, c.sampleRate * seconds, c.sampleRate);
    for (let k = 0; k < 2; k++) {
      const data = buffer.getChannelData(k); let low = 0;
      for (let i = 0; i < data.length; i++) { const t = i / data.length; low += (Math.random() * 2 - 1 - low) * (.55 - .4 * t); data[i] = low * (1 - t) ** 2.6 * Math.min(1, i / 240); }
    }
    return buffer;
  }

  /** Comes in `rise` seconds and then fades away. */
  function fade(c, out, at, len, level, rise = .006) {
    const gain = c.createGain(); gain.gain.value = 0;
    gain.gain.setValueAtTime(0, at); gain.gain.linearRampToValueAtTime(level, at + rise); gain.gain.exponentialRampToValueAtTime(level / 900, at + Math.max(len, rise + .01));
    gain.connect(out);
    return gain;
  }
  /** Stays for the full length, as long as somebody blows or bows. */
  function hold(c, out, at, len, level, rise, fall) {
    const gain = c.createGain(), end = at + Math.max(len, rise);
    // A sound can start one sample before its time. It must be silent then too, or there is a click.
    gain.gain.value = 0;
    gain.gain.setValueAtTime(0, at); gain.gain.linearRampToValueAtTime(level, at + rise); gain.gain.setValueAtTime(level, end); gain.gain.linearRampToValueAtTime(0, end + fall);
    gain.connect(out);
    return [gain, end + fall];
  }

  /** A tone that can slide from `f` to `to`. */
  function tone(c, out, at, { f, to, type = "sine", len, level, rise }) {
    const wave = c.createOscillator(); wave.type = type;
    wave.frequency.setValueAtTime(f, at); if (to) wave.frequency.exponentialRampToValueAtTime(to, at + len);
    wave.connect(fade(c, out, at, len, level, rise)); wave.start(at); wave.stop(at + len + .02);
  }
  /** Noise through a filter that can slide from `f` to `to`. */
  function hiss(c, out, at, { f, to, q = 1, type = "bandpass", len, level, rise }) {
    const source = c.createBufferSource(), filter = c.createBiquadFilter();
    source.buffer = noise(); source.loop = true; filter.type = type; filter.Q.value = q;
    filter.frequency.setValueAtTime(f, at); if (to) filter.frequency.exponentialRampToValueAtTime(to, at + len);
    source.connect(filter).connect(fade(c, out, at, len, level, rise)); source.start(at, Math.random() * 1.8); source.stop(at + len + .02);
  }
  /** A deep voice of an animal: a rough tone through a throat that opens and closes. */
  function growl(c, out, at, { f, len, level }) {
    const wave = c.createOscillator(), rough = c.createOscillator(), depth = c.createGain(), throat = c.createBiquadFilter(), [gain, end] = hold(c, out, at, len * .55, level * .62, len * .24, len * .45);
    wave.type = "sawtooth"; wave.frequency.setValueAtTime(f * .8, at); wave.frequency.linearRampToValueAtTime(f * 1.25, at + len * .3); wave.frequency.linearRampToValueAtTime(f * .55, end);
    rough.type = "square"; rough.frequency.value = 27; depth.gain.value = f * .3; rough.connect(depth).connect(wave.frequency);
    throat.type = "lowpass"; throat.Q.value = 5; throat.frequency.setValueAtTime(240, at); throat.frequency.linearRampToValueAtTime(950, at + len * .35); throat.frequency.linearRampToValueAtTime(200, end);
    wave.connect(throat).connect(gain);
    for (const x of [wave, rough]) { x.start(at); x.stop(end); }
    hiss(c, out, at, { f: 420, to: 180, q: .8, len: len * 1.1, level: level * .5, rise: len * .25 });
  }
  /** A plate or a blade: tones that do not agree. The high ones end first. */
  function metal(c, out, at, { f, len, level }) {
    [[1, 1], [1.48, .6], [2.26, .24], [3.11, .08]].forEach(([k, part]) => tone(c, out, at, { f: f * k * .8, len: len * part, level: level * part * .36 }));
  }
  function bell(c, out, at, { f, len, level }) {
    [[.5, .7, 1], [1, 1, .8], [1.19, .22, .5], [1.5, .2, .5], [2, .22, .4]].forEach(([k, part, long]) => tone(c, out, at, { f: f * k, len: len * long * 1.2, level: level * part * .36, rise: .02 }));
  }

  /** A string that somebody plucks (Karplus and Strong): the shape of the string goes round and becomes softer each time. */
  function string(note) {
    let made = strings.get(note);
    if (made) return made;
    // A high string would end at once with the full filter, so it gets a smaller part of the sample before.
    const wish = pitch(note), wave = 2 * Math.PI * wish / RATE, much = Math.min(.25, 5 / (wish * wave * wave)), part = (1 - Math.sqrt(1 - 4 * much)) / 2;
    const size = Math.round(RATE / wish - part), data = new Float32Array(RATE * 2.4), loss = Math.exp(-1.5 / wish);
    let low = 0, sum = 0;
    for (let i = 0; i < size; i++) { const x = i / size; low += (Math.random() * 2 - 1 - low) * .55; data[i] = (x < .17 ? x / .17 : (1 - x) / .83) + low * .3; sum += data[i]; }
    for (let i = 0; i < size; i++) data[i] -= sum / size;
    for (let i = size; i < data.length; i++) data[i] = loss * ((1 - part) * data[i - size] + part * data[Math.max(0, i - size - 1)]);
    let top = 0; for (const x of data) top = Math.max(top, Math.abs(x));
    for (let i = 0; i < data.length; i++) data[i] *= Math.min(1, (data.length - i) / 2400) / top;
    const buffer = new AudioBuffer({ length: data.length, sampleRate: RATE }); buffer.copyToChannel(data, 0);
    // The size is a full number, so the speed corrects the rest of the pitch.
    made = { buffer, speed: wish * (size + part) / RATE }; strings.set(note, made);
    return made;
  }
  function pluck(c, out, at, note, level, len = 2.2) {
    const { buffer, speed } = string(note), source = c.createBufferSource();
    source.buffer = buffer; source.playbackRate.value = speed; 
    const [gain, end] = hold(c, out, at, Math.min(len, 2.2) * .8, level, .002, Math.min(len, 2.2) * .2);
    source.connect(gain); source.start(at); source.stop(end);
  }

  function shake(c, wave, at, end, f, much, after) {
    const slow = c.createOscillator(), depth = c.createGain();
    slow.frequency.value = 5.1; depth.gain.setValueAtTime(0, at); depth.gain.linearRampToValueAtTime(f * much, at + after); slow.connect(depth).connect(wave.frequency); slow.start(at); slow.stop(end);
  }
  function flute(c, out, at, note, level, len) {
    const f = pitch(note), [gain, end] = hold(c, out, at, len * .9, level, .05, .09), wave = c.createOscillator(), over = c.createOscillator(), soft = c.createGain();
    wave.type = "triangle"; soft.gain.value = .16; over.frequency.value = f * 2; wave.frequency.setValueAtTime(f * .985, at); wave.frequency.linearRampToValueAtTime(f, at + .05);
    wave.connect(gain); over.connect(soft).connect(gain); shake(c, wave, at, end, f, .006, .5);
    for (const x of [wave, over]) { x.start(at); x.stop(end); }
    hiss(c, out, at, { f: f * 2, q: 1.6, len: .12, level: level * .35, rise: .02 });
  }
  function fiddle(c, out, at, note, level, len) {
    const f = pitch(note), [gain, end] = hold(c, out, at, len * .94, level, Math.min(.12, len * .3), .12), body = c.createBiquadFilter();
    body.type = "lowpass"; body.frequency.value = Math.min(3200, 900 + f * 2.2); body.Q.value = .8; body.connect(gain);
    for (const k of [.9985, 1.0015]) { const wave = c.createOscillator(); wave.type = "sawtooth"; wave.frequency.value = f * k; shake(c, wave, at, end, f, .005, .35); wave.connect(body); wave.start(at); wave.stop(end); }
  }
  function horn(c, out, at, note, level, len) {
    const f = pitch(note), [gain, end] = hold(c, out, at, len * .86, level * .7, .11, .3), body = c.createBiquadFilter();
    body.type = "lowpass"; body.Q.value = 1.2; body.frequency.setValueAtTime(f * 1.2, at); body.frequency.linearRampToValueAtTime(f * 2.8, at + .18); body.frequency.linearRampToValueAtTime(f * 2.4, end); body.connect(gain);
    for (const [k, type] of [[1, "sawtooth"], [1.003, "sawtooth"], [.5, "triangle"]]) { const wave = c.createOscillator(); wave.type = type; wave.frequency.setValueAtTime(f * k * .97, at); wave.frequency.linearRampToValueAtTime(f * k, at + .06); wave.connect(body); wave.start(at); wave.stop(end); }
  }
  /** The low string of a hurdy-gurdy, which never stops. */
  function drone(c, out, at, note, level, len) {
    const [gain, end] = hold(c, out, at, len, level, .7, .9), body = c.createBiquadFilter();
    body.type = "lowpass"; body.frequency.value = 520; body.connect(gain);
    for (const k of [1, 1.004, 1.5]) { const wave = c.createOscillator(); wave.type = "sawtooth"; wave.frequency.value = pitch(note) * k; wave.connect(body); wave.start(at); wave.stop(end); }
  }
  function drum(c, out, at, level, f = 78) {
    tone(c, out, at, { f: f * 1.9, to: f, len: .5, level: level * .7, rise: .01 });
    hiss(c, out, at, { f: 500, type: "lowpass", len: .07, level: level * .24 });
  }
  function rattle(c, out, at, level) { hiss(c, out, at, { f: 7800, q: 1.4, len: .07, level }); }

  /** An electric piano: the second wave makes the start bright, and then the tone becomes round. */
  function keys(c, out, at, note, level, len) {
    const f = pitch(note), wave = c.createOscillator(), over = c.createOscillator(), depth = c.createGain(), end = at + len + .02;
    wave.frequency.value = f; over.frequency.value = f; depth.gain.setValueAtTime(f * 1.3, at); depth.gain.exponentialRampToValueAtTime(f * .08, at + Math.min(len, .9));
    over.connect(depth).connect(wave.frequency); wave.connect(fade(c, out, at, len, level, .012));
    for (const x of [wave, over]) { x.start(at); x.stop(end); }
    tone(c, out, at, { f: f * 4, len: .22, level: level * .07 });
  }
  function bass(c, out, at, note, level, len) {
    const [gain, end] = hold(c, out, at, len * .85, level, .02, .09);
    for (const [type, part] of [["sine", 1], ["triangle", .35]]) { const wave = c.createOscillator(), much = c.createGain(); wave.type = type; wave.frequency.value = pitch(note); much.gain.value = part; wave.connect(much).connect(gain); wave.start(at); wave.stop(end); }
  }

  const loops = new Map();
  /** A sound without an end: some seconds of small hits. A hit that is longer than the rest goes on at the start, so nobody hears where it begins again. */
  function loop(name, seconds, perSecond, hit) {
    if (loops.has(name)) return loops.get(name);
    const buffer = new AudioBuffer({ numberOfChannels: 2, length: RATE * seconds, sampleRate: RATE }), size = buffer.length;
    for (let k = 0; k < 2; k++) {
      const data = buffer.getChannelData(k);
      for (let i = 0; i < seconds * perSecond; i++) { const start = Math.random() * size | 0; hit().forEach((x, j) => { data[(start + j) % size] += x; }); }
    }
    loops.set(name, buffer);
    return buffer;
  }
  /** Repeats a sound until `ends` stops it. */
  function endless(c, out, buffer, { level, speed = 1, side = 0, filters = [], ends }) {
    const source = c.createBufferSource(), gain = c.createGain(), pan = c.createStereoPanner(); let last = source;
    source.buffer = buffer; source.loop = true; source.playbackRate.value = speed; gain.gain.value = level; pan.pan.value = side;
    for (const [type, f] of filters) { const filter = c.createBiquadFilter(); filter.type = type; filter.frequency.value = f; filter.Q.value = .5; last = last.connect(filter); }
    last.connect(gain).connect(pan).connect(out); source.start(0, Math.random() * buffer.duration); ends.push(source);
  }
  /** Rain that does not stop: far away it is one soft sound, and near it is single drops. */
  function rain(c, out) {
    const ends = [], drops = loop("rain", 7, 70, () => { const f = 900 + Math.random() * 2600, loud = Math.random() ** 3; return Array.from({ length: 420 }, (_, i) => loud * Math.exp(-i / 75) * Math.sin(2 * Math.PI * f * i / RATE)); });
    for (const [speed, side] of [[.83, -.7], [1.07, .7]]) endless(c, out, noise(), { level: .05, speed, side, filters: [["highpass", 380], ["lowpass", 2300]], ends });
    endless(c, out, drops, { level: .07, filters: [["lowpass", 3400]], ends });
    return at => { for (const x of ends) x.stop(at); };
  }
  /** An old tape and an old record: no high tones, a pitch that is never quite still, and some dust. */
  function tape(c, out) {
    const ends = [], soft = c.createBiquadFilter(), reel = c.createDelay(.1), much = c.createGain();
    soft.type = "lowpass"; soft.frequency.value = 3000; soft.Q.value = .4; reel.delayTime.value = .02; much.gain.value = .76; soft.connect(reel).connect(much).connect(out);
    for (const [f, sway] of [[.55, .0011], [5.3, .00006]]) { const slow = c.createOscillator(), depth = c.createGain(); slow.frequency.value = f; depth.gain.value = sway; slow.connect(depth).connect(reel.delayTime); slow.start(); ends.push(slow); }
    endless(c, out, loop("dust", 9, 7, () => { const loud = .25 + Math.random() ** 4; return Array.from({ length: 60 }, (_, i) => loud * (Math.random() * 2 - 1) * Math.exp(-i / 12)); }), { level: .05, filters: [["highpass", 700]], ends });
    endless(c, out, noise(), { level: .0022, filters: [["highpass", 1200], ["lowpass", 6000]], ends });
    return { into: soft, end(at) { for (const x of ends) x.stop(at); } };
  }

  return { noise, endless, keys, bass, rain, tape, pitch, hall, tone, hiss, growl, metal, bell, pluck, flute, fiddle, horn, drone, drum, rattle };
})();
