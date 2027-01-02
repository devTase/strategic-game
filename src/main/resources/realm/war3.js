"use strict";
/* Great battles in 3D. This small file is always there. It loads the library, the models and the other files only when a battle opens, and the 2D picture takes over if something does not work. */
const War3 = { stage: null };
{
  const PARTS = ["three.min.js", "war3shader.js", "war3crowd.js", "war3land.js", "war3sky.js", "war3flora.js", "war3army.js", "war3camera.js", "war3effects.js"], KEY = "realm-battle-view";
  const SLOW = 23, FRAMES = 45, MOST_RATIO = 2, LEAST_RATIO = .7, LIGHT = 1.12, AHEAD = 110;
  const loaded = new Set();
  let files = null, turn = 0, isFlat = remembered(KEY) === "flat", canShow = null, engine = null;

  /** The view that the player chose last time, "deep" or "flat". Some browsers keep nothing. */
  function remembered(key) { try { return localStorage.getItem(key); } catch (e) { console.warn(e); return null; } }
  function remember(key, isDeep) { try { localStorage.setItem(key, isDeep ? "deep" : "flat"); } catch (e) { console.warn(e); } }
  function choose(isDeep) { isFlat = !isDeep; remember(KEY, isDeep); }
  /** Three.js needs WebGL 2. */
  function isPossible() { return canShow ??= Boolean(document.createElement("canvas").getContext("webgl2")); }

  const script = name => new Promise((resolve, reject) => { const one = document.createElement("script"); one.src = name; one.onload = resolve; one.onerror = () => { one.remove(); reject(new Error(`${name} did not load`)); }; document.head.append(one); });
  async function load() {
    for (const name of PARTS) if (!loaded.has(name)) { await script(name); loaded.add(name); }
    await Promise.all([War3.loadCrowd(), War3.loadLand()]);
  }
  /** The library and the models, once for the battles and the town. After a fault, the next call tries again. */
  async function ready() { try { await (files ??= load()); } catch (error) { files = null; throw error; } }

  /** What paints on a canvas. A canvas has only one, so a view keeps its own for all its pictures. */
  function engineOf(canvas, onLost) {
    const one = new THREE.WebGLRenderer({ canvas, antialias: true, stencil: true, powerPreference: "high-performance" });
    Object.assign(one, { toneMapping: THREE.ACESFilmicToneMapping, toneMappingExposure: LIGHT }); Object.assign(one.shadowMap, { enabled: true, type: THREE.PCFShadowMap });
    canvas.addEventListener("webglcontextlost", e => { e.preventDefault(); onLost(); }); return one;
  }

  /** How many pixels a picture has for one point of the screen. It gets less sharp when {@code SLOW} milliseconds for a frame are not enough. */
  class Sharpness {
    constructor() { Object.assign(this, { ratio: Math.min(MOST_RATIO, devicePixelRatio || 1), millis: 0, frames: 0 }); }
    measure(seconds) {
      this.millis += seconds * 1000; if (++this.frames < FRAMES) return;
      const mean = this.millis / this.frames; this.millis = this.frames = 0;
      if (mean > SLOW && this.ratio > LEAST_RATIO && document.hasFocus()) this.ratio = Math.max(LEAST_RATIO, this.ratio * .85);
    }
  }

  /** The camera begins some steps before the first battalion of the player. */
  function startOf(corps) { const own = corps.filter(c => c.side === 0).map(c => c.at[0]); return own.length ? Math.min(...own) + AHEAD : 0; }

  /** One battle with its land, its light and its soldiers. */
  class Stage {
    constructor(canvas, war, season) {
      if (engine?.domElement !== canvas) engine = engineOf(canvas, () => { canShow = false; });
      const scene = new THREE.Scene(); Object.assign(this, { scene, renderer: engine, sharpness: new Sharpness() });
      this.sky = new War3.Sky(scene, engine, season); this.faces = War3.portraits(engine, scene.environment, colourOf(0));
      this.land = new War3.Land(scene, war.field, war.number, season); this.flora = new War3.Flora(scene, this.land, war.number);
      this.army = new War3.Army(scene, this.land, war.number); this.army.remember(WarPlay.fallen);
      this.effects = new War3.Effects(scene, this.land); this.lens = new War3.Lens(this.land, startOf([...WarPlay.corps.values()]));
    }
    resize(width, height, ratio) {
      const k = Math.min(this.sharpness.ratio, ratio) / ratio, w = Math.round(width * k), h = Math.round(height * k);
      if (this.wide !== w || this.high !== h) { this.wide = w; this.high = h; this.renderer.setSize(w, h, false); }
      this.lens.resize(width, height, ratio);
    }
    /** {@code about} has the chosen battalions and what is below the mouse. */
    draw(seconds, about) {
      const { lens, land, army } = this, now = performance.now(); lens.advance(seconds);
      const { far } = lens.now, target = lens.target();
      land.advance(seconds, now); this.flora.advance(seconds, now, lens.before(target), far, WarPlay.blocks.values()); this.sky.advance(seconds, target, Math.max(70, Math.min(900, far * 1.15)));
      army.advance(seconds * WarPlay.pace, WarPlay.blocks, WarPlay.size, about.isBegun); army.write(lens); this.effects.draw(WarPlay, army, { ...about, seconds });
      this.renderer.render(this.scene, lens.camera); this.sharpness.measure(seconds);
    }
    /** The colour of a battalion for its flag. */
    inkOf(c) { return `#${this.army.teamOf(c).clone().multiplyScalar(1.7).getHexString()}`; }
    end() { for (const one of [this.effects, this.army, this.flora, this.land, this.sky]) one.end(); this.renderer.renderLists.dispose(); }
  }

  /** Answers true when the 3D picture is ready, and false when the battle needs the 2D picture. Null is for a battle that is gone. */
  async function begin(canvas, war, season) {
    const mine = ++turn; end();
    try {
      await ready(); if (mine !== turn) return null;
      War3.stage = new Stage(canvas, war, season); return true;
    } catch (error) { console.warn("The battle is in 2D.", error); if (mine !== turn) return null; end(); return false; }
  }
  const { pen, SIGNS } = Pictures;
  for (const arm of ["FOOT", "SPEARS", "ARCHERS", "RIDERS", "MACHINES"]) for (const isLeader of [0, 1]) SIGNS[`face${arm}${isLeader}`] = () => { const face = War3.stage?.faces[arm + isLeader]; if (face) pen.g.drawImage(face, 0, 0, 32, 32); };
  function end() { const { stage } = War3; War3.stage = null; stage?.end(); }

  Object.defineProperties(War3, Object.getOwnPropertyDescriptors({ script, ready, engineOf, Sharpness, remembered, remember, begin, end() { turn++; end(); }, choose, get isPossible() { return isPossible(); }, get isWanted() { return !isFlat && isPossible(); } }));
}
