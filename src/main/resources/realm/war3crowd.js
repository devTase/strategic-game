"use strict";
/* The crowds of a battle in 3D: the file with the models, and one list of soldiers for each kind and each distance. */
{
  /** A man of 1.8 metres has this height on the field, as in the 2D picture. */
  const MAN = 3.7, METRE = MAN / 1.8, ROOM = 1024, SHADOW = 2;
  /** So many pixels high is a man at the end of each level of detail. */
  const SHARP = [120, 46, 20, 9], LAST_LEVEL = SHARP.length;
  /** The level of detail for a man who is so many pixels high. */
  const levelOf = pixels => { const level = SHARP.findIndex(least => pixels > least); return level < 0 ? LAST_LEVEL : level; };
  let kinds = null, noise = null;

  const numbers = { at: [Float32Array, 3, false], normal: [Int8Array, 4, true], colour: [Uint8Array, 4, true], joint: [Uint8Array, 4, false], weight: [Uint8Array, 4, true], look: [Int8Array, 4, false] };
  const NAMES = { at: "position", normal: "normal", colour: "aShade", joint: "aJoint", weight: "aWeight", look: "aLook" };

  /** Reads a file with models: the length of a text, the text with all places, and the numbers. */
  function read(buffer) {
    const length = new DataView(buffer).getUint32(0, true), head = JSON.parse(new TextDecoder().decode(new Uint8Array(buffer, 4, length))), first = 4 + length, part = (Type, [at, count]) => new Type(buffer, first + at, count);
    return new Map(Object.entries(head.kinds).map(([name, kind]) => {
      const film = new THREE.DataTexture(part(Uint16Array, kind.data), kind.bones * 3, kind.rows, THREE.RGBAFormat, THREE.HalfFloatType); film.needsUpdate = true;
      const levels = kind.levels.map(level => ({ faces: new THREE.BufferAttribute(part(level.count < 65536 ? Uint16Array : Uint32Array, level.faces), 1), points: Object.entries(numbers).map(([key, [Type, size, isPart]]) => [NAMES[key], new THREE.BufferAttribute(part(Type, level[key]), size, isPart)]) }));
      return [name, { film, levels, clips: Object.fromEntries(kind.clips.map(c => [c.name, c])) }];
    }));
  }

  /** Soft spots for dirt, rust and cloth. */
  function spots() {
    const n = 256, random = randomOf(5), data = new Uint8Array(n * n * 4), layers = [8, 16, 32, 64, 128].map(size => ({ size, grid: Float32Array.from({ length: size * size }, random) })), smooth = t => t * t * (3 - 2 * t);
    for (let y = 0; y < n; y++) for (let x = 0; x < n; x++) {
      let sum = 0, weight = 0;
      layers.forEach(({ size, grid }, i) => { const u = x / n * size, v = y / n * size, a = u | 0, b = v | 0, p = smooth(u - a), q = smooth(v - b), at = (i, j) => grid[(j % size) * size + i % size], k = .62 ** i; sum += k * ((at(a, b) * (1 - p) + at(a + 1, b) * p) * (1 - q) + (at(a, b + 1) * (1 - p) + at(a + 1, b + 1) * p) * q); weight += k; });
      data.fill(Math.max(0, Math.min(255, ((sum / weight - .5) * 1.9 + .5) * 255)), (y * n + x) * 4, (y * n + x) * 4 + 4);
    }
    const texture = new THREE.DataTexture(data, n, n); texture.wrapS = texture.wrapT = THREE.RepeatWrapping; texture.magFilter = THREE.LinearFilter; texture.minFilter = THREE.LinearMipmapLinearFilter; texture.generateMipmaps = true; texture.needsUpdate = true;
    return texture;
  }

  /** Adds the models of one file. The soldiers are there first, and the town brings its animals later. */
  async function load(file = "war3/figures.bin") {
    const answer = await fetch(file); if (!answer.ok) throw new Error(`${file}: ${answer.status}`);
    kinds = new Map([...kinds ?? [], ...read(await answer.arrayBuffer())]); noise ??= spots();
  }

  /** A list of soldiers of one kind at one distance. It grows when more of them come. */
  class Crowd {
    constructor(scene, kind, level) {
      const { film, levels } = kind, { faces, points } = levels[level];
      this.geometry = new THREE.InstancedBufferGeometry(); this.geometry.setIndex(faces); for (const [name, attribute] of points) this.geometry.setAttribute(name, attribute);
      this.mesh = new THREE.Mesh(this.geometry, War3.crowd(film, noise, level > 1)); this.mesh.customDepthMaterial = War3.shadow(film);
      Object.assign(this.mesh, { frustumCulled: false, castShadow: level >= SHADOW, receiveShadow: true }); this.dark = level < SHADOW ? this.shade(levels[SHADOW]) : null; this.grow(ROOM); scene.add(this.mesh); this.count = 0;
    }
    /** From near, a simple form makes the shadow. It is only in the map of the shadows, never in the picture. */
    shade({ faces, points }) {
      const form = new THREE.InstancedBufferGeometry(); form.setIndex(faces); for (const [name, attribute] of points) form.setAttribute(name, attribute);
      const mesh = new THREE.Mesh(form, this.mesh.material); Object.assign(mesh, { customDepthMaterial: this.mesh.customDepthMaterial, frustumCulled: false, castShadow: true, onBeforeRender: () => { form.instanceCount = 0; }, onBeforeShadow: () => { form.instanceCount = this.count; } });
      this.mesh.add(mesh); return form;
    }
    grow(room) {
      this.room = room;
      this.parts = ["iPlace", "iFilm", "iTeam"].map((name, i) => { const part = new THREE.InstancedBufferAttribute(new Float32Array(room * 4), 4); part.setUsage(THREE.DynamicDrawUsage); this.geometry.setAttribute(name, part); this.dark?.setAttribute(name, part); return part; }); this.geometry.dispose(); this.dark?.dispose();
    }
    clear() { this.count = 0; }
    /** Writes one soldier: place, turn, the two moments of the film and the mix, size, colours, and its parts. */
    add(x, y, z, turn, one, two, mix, size, team, parts) {
      if (this.count === this.room) this.double();
      const i = this.count++ * 4, [a, b, c] = this.parts.map(p => p.array);
      a[i] = x; a[i + 1] = y; a[i + 2] = z; a[i + 3] = turn; b[i] = one; b[i + 1] = two; b[i + 2] = mix; b[i + 3] = size; c[i] = team.r; c[i + 1] = team.g; c[i + 2] = team.b; c[i + 3] = parts;
    }
    double() { const old = this.parts.map(p => p.array); this.grow(this.room * 2); this.parts.forEach((p, i) => p.array.set(old[i])); }
    send() {
      this.geometry.instanceCount = this.count; this.mesh.visible = this.count > 0;
      if (this.count) for (const p of this.parts) { p.clearUpdateRanges(); p.addUpdateRange(0, this.count * 4); p.needsUpdate = true; }
    }
    end() { this.mesh.removeFromParent(); this.geometry.dispose(); this.dark?.dispose(); this.mesh.material.dispose(); this.mesh.customDepthMaterial.dispose(); }
  }

  Object.defineProperties(War3, Object.getOwnPropertyDescriptors({ MAN, METRE, LAST_LEVEL, levelOf, Crowd, loadCrowd: load, get kinds() { return kinds; }, get noise() { return noise; } }));
}
