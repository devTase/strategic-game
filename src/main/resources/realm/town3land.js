"use strict";
/* The land of the town in 3D: a window of the map around the camera. It uses the ground of the great battle, and takes its water, sand and roads from the map. */
{
  /** The window has so many tiles on each side, and one tile has so many units. */
  const SPAN = 192, UNIT = Town3.TILE * War3.METRE;
  const SHORE = 10, LEVEL = -1.7, RELIEF = 3.4;
  const { smoothstep } = War3;
  const WATER = "wof", isWater = code => WATER.includes(code);

  /** The code of each tile of the window, and how far it is to the next coast: more than 0 on land. */
  function survey([left, top]) {
    const codes = new Array(SPAN * SPAN), far = new Float32Array(SPAN * SPAN).fill(99);
    for (let y = 0; y < SPAN; y++) for (let x = 0; x < SPAN; x++) codes[y * SPAN + x] = Ground.codeAt(left + x, top + y) ?? "g";
    const isInside = (x, y) => x >= 0 && y >= 0 && x < SPAN && y < SPAN, wet = (x, y) => isWater(codes[y * SPAN + x]);
    const isCoast = (x, y) => [[-1, 0], [0, -1], [1, 0], [0, 1]].some(([dx, dy]) => isInside(x + dx, y + dy) && wet(x, y) !== wet(x + dx, y + dy));
    for (let y = 0; y < SPAN; y++) for (let x = 0; x < SPAN; x++) if (isCoast(x, y)) far[y * SPAN + x] = .5;
    // Two walks over all tiles give the way to the coast.
    const look = (i, j, step) => { if (far[j] + step < far[i]) far[i] = far[j] + step; };
    for (let y = 0; y < SPAN; y++) for (let x = 0; x < SPAN; x++) { const i = y * SPAN + x; if (x) look(i, i - 1, 1); if (y) { look(i, i - SPAN, 1); if (x) look(i, i - SPAN - 1, 1.41); if (x < SPAN - 1) look(i, i - SPAN + 1, 1.41); } }
    for (let y = SPAN - 1; y >= 0; y--) for (let x = SPAN - 1; x >= 0; x--) { const i = y * SPAN + x; if (x < SPAN - 1) look(i, i + 1, 1); if (y < SPAN - 1) { look(i, i + SPAN, 1); if (x) look(i, i + SPAN - 1, 1.41); if (x < SPAN - 1) look(i, i + SPAN + 1, 1.41); } }
    for (let i = 0; i < far.length; i++) if (isWater(codes[i])) far[i] = codes[i] === "f" ? -.2 : -far[i];
    return { codes, far, hasWater: codes.some(isWater) };
  }

  class Land extends War3.Land {
    /** {@code corner} is the first tile of the window. */
    constructor(scene, corner, season) {
      const map = survey(corner), wide = SPAN * UNIT;
      super(scene, { size: [wide, wide, 0, 1, 0], river: map.hasWater ? [0, 0] : [], hills: [], woods: [], corner, map, shadeOf: forest(corner) }, 1, season);
      this.corner = corner; this.tread();
    }

    // --- Between tiles and units

    toUnits(x, y) { return [(x - this.corner[0]) * UNIT, (y - this.corner[1]) * UNIT]; }
    toTiles(x, y) { return [x / UNIT + this.corner[0], y / UNIT + this.corner[1]]; }
    /** A number of the tiles around a place, soft between their middles. */
    blend(list, x, y) {
      const a = Math.max(0, Math.min(SPAN - 1.001, x / UNIT - .5)), b = Math.max(0, Math.min(SPAN - 1.001, y / UNIT - .5)), i = a | 0, j = b | 0, u = a - i, v = b - j, k = j * SPAN + i;
      return (list[k] * (1 - u) + list[k + 1] * u) * (1 - v) + (list[k + SPAN] * (1 - u) + list[k + SPAN + 1] * u) * v;
    }
    gap(x, y) { return this.field.map.hasWater ? this.blend(this.field.map.far, x, y) * UNIT : 1e4; }
    shade(x, y) { return this.blend(this.field.shadeOf, x, y) - .2; }
    isWood() { return false; }
    /** Hills that are soft enough for houses, and a shore to the water. */
    form(x, y) {
      const [left, top] = this.field.corner, u = x / UNIT + left, v = y / UNIT + top, gap = this.gap(x, y), calm = smoothstep(0, 40, gap), hill = (this.cloud(u / 23, v / 23) * .75 + this.cloud(u / 7 + 9, v / 7) * .25) * RELIEF;
      return hill * calm + (smoothstep(-SHORE, SHORE, gap) - 1) * 4.4 - (1 - smoothstep(-34, -SHORE, gap)) * 3;
    }
    lines(size) { const list = []; for (let x = -War3.EDGE; x <= size + War3.EDGE; x += War3.STEP) list.push(x); return list; }

    // --- The paint: sand is blue in the picture of the wear, snow is green, and bare earth is red

    paint() {
      const material = super.paint(), before = material.onBeforeCompile;
      material.onBeforeCompile = shader => {
        before(shader);
        shader.fragmentShader = shader.fragmentShader.replace("colour = mix(colour, vec3(.11, .018, .012), worn.g * .55 * (.4 + c));", "colour = mix(colour, mud * vec3(1.9, 1.75, 1.4) + .05, smoothstep(.2, .7, worn.b + (c - .5) * .3));")
          .replace("float white = year.y *", "float white = max(year.y, smoothstep(.2, .7, worn.g + (c - .5) * .3)) *");
      };
      material.customProgramCacheKey = () => "townland"; return material;
    }
    /** One flat piece for all water. The land is only below it where the map has water. */
    water() {
      const mesh = super.water(), wide = this.W + 2 * War3.EDGE; mesh.geometry.dispose(); Object.assign(mesh.material, { roughness: .3, envMapIntensity: .8 }); mesh.geometry = new THREE.PlaneGeometry(wide, wide).rotateX(-Math.PI / 2).translate(this.W / 2, LEVEL, this.H / 2); return mesh;
    }

    /** Sand, snow and earth of the map, the yards around the buildings, and the ways that feet make between them. */
    tread() {
      const { codes } = this.field.map, { ink } = this, k = this.wear.width / SPAN, tone = { s: "rgb(0 0 230)", n: "rgb(0 230 0)", d: "rgb(120 0 0)" }; ink.globalCompositeOperation = "source-over"; ink.fillStyle = "#000"; ink.fillRect(0, 0, this.wear.width, this.wear.height); ink.globalCompositeOperation = "lighter";
      for (let y = 0; y < SPAN; y++) for (let x = 0; x < SPAN; x++) { const colour = tone[codes[y * SPAN + x]]; if (colour) { ink.fillStyle = colour; ink.fillRect(x * k, y * k, k, k); } }
      for (const site of Realm.sites.values()) this.yard(site, k); this.stains.needsUpdate = true;
    }
    yard(site, k) {
      const { size, isBarrier } = Realm.rules.structures[site.structure], half = size / 2, [x, y] = [site.x + half, site.y + half], [ux, uy] = this.toUnits(x, y); if (ux < 0 || uy < 0 || ux > this.W || uy > this.H) return;
      if (isBarrier) { this.stain(ux, uy, UNIT * 1.1, .3); return; }
      const wide = (size * .5 + .55) * UNIT; this.stain(ux, uy, wide * 1.35, .55); this.stain(ux, uy, wide, .5);
      if (site.structure === "TOWN_CENTER") this.stain(ux, uy, wide * 2, .6); else if (site.structure !== "FARM") this.road(site, [x, y], k);
    }
    /** The way from a building to the nearest town center, if it is not far. */
    road(site, [x, y], k) {
      const home = Realm.towns.filter(t => t.owner === site.owner).map(t => [t.x + 2, t.y + 2]).sort((a, b) => Math.hypot(a[0] - x, a[1] - y) - Math.hypot(b[0] - x, b[1] - y))[0]; if (!home || Math.hypot(home[0] - x, home[1] - y) > 26) return;
      const at = ([a, b]) => this.toUnits(a, b).map(c => c / UNIT * k), [a, b] = [at([x, y]), at(home)], bend = (site.id % 7 - 3) * .05, { ink } = this;
      for (const [w, tone] of [[1.25, 50], [.6, 70]]) { ink.strokeStyle = `rgb(${tone} 0 0)`; ink.lineWidth = w * k; ink.lineCap = "round"; ink.beginPath(); ink.moveTo(...a); ink.quadraticCurveTo((a[0] + b[0]) / 2 + (b[1] - a[1]) * bend, (a[1] + b[1]) / 2 - (b[0] - a[0]) * bend, ...b); ink.stroke(); }
    }
  }

  /** How much forest is around each tile, for the leaves on the ground. */
  function forest([left, top]) {
    const list = new Float32Array(SPAN * SPAN), n = Realm.rules.size;
    for (let y = 1; y < SPAN - 1; y++) for (let x = 1; x < SPAN - 1; x++) {
      const tx = left + x, ty = top + y; if (tx < 0 || ty < 0 || tx >= n || ty >= n || Realm.nodeAt(tx, ty)?.growth !== "TREE") continue;
      for (let v = -1; v < 2; v++) for (let u = -1; u < 2; u++) list[(y + v) * SPAN + x + u] += u || v ? .1 : .32;
    }
    return list;
  }

  // --- What the player knows and sees, as a small picture with one point for each tile

  class Veil {
    constructor() {
      this.now = new Float32Array(SPAN * SPAN * 2); this.data = new Uint8Array(SPAN * SPAN * 4); this.picture = new THREE.DataTexture(this.data, SPAN, SPAN); this.picture.magFilter = this.picture.minFilter = THREE.LinearFilter; this.isNew = true; this.wait = 0;
      this.uniforms = { tVeil: { value: this.picture }, tMist: { value: War3.noise }, veilWide: { value: new THREE.Vector2(SPAN * UNIT, SPAN * UNIT) }, mistClock: { value: 0 } };
    }
    /** The light comes and goes softly, as on the other map. */
    advance(seconds, [left, top]) {
      this.uniforms.mistClock.value += seconds; this.wait += seconds; if (this.wait < .05 && !this.isNew) return;
      const n = Realm.rules.size, part = this.isNew ? 1 : Math.min(1, this.wait * 5), { now, data } = this; this.wait = 0; this.isNew = false;
      for (let y = 0, i = 0; y < SPAN; y++) for (let x = 0; x < SPAN; x++, i++) {
        const tx = left + x, ty = top + y, tile = tx < 0 || ty < 0 || tx >= n || ty >= n ? -1 : ty * n + tx, known = tile >= 0 && Realm.explored[tile] ? 1 : 0, seen = known && Realm.visible[tile] ? 1 : 0;
        now[i * 2] += (known - now[i * 2]) * part; now[i * 2 + 1] += (seen - now[i * 2 + 1]) * part; data[i * 4] = now[i * 2] * 255; data[i * 4 + 1] = now[i * 2 + 1] * 255;
      }
      this.picture.needsUpdate = true;
    }
    cover(scene) { scene.traverse(one => { if (one.material?.isMeshStandardMaterial) Town3.veil(one.material, this.uniforms); }); }
    end() { this.picture.dispose(); }
  }
  Object.assign(Town3, { Land, Veil, SPAN, UNIT });
}
