"use strict";
/* The ground of a great battle in 3D: hills, the river with its fords, and the hills far away. The places are the same as in the 2D picture. */
{
  const LIFT = 27, EDGE = 200, STEP = 6, WATER = -1.7, GROWTH = 1.19, FAR = 5200, WEAR = .5;
  /** What the season does to the grass, the dry grass and the snow. */
  const YEAR = { SPRING: { tint: [.2, .31, .13], dry: .08, snow: 0 }, SUMMER: { tint: [.235, .305, .135], dry: .2, snow: 0 }, AUTUMN: { tint: [.33, .3, .15], dry: .45, snow: 0 }, WINTER: { tint: [.34, .34, .25], dry: .5, snow: 1 } };
  const PICTURES = ["grass", "dry", "mud", "wood", "rock", "snow", "grass-normal", "mud-normal", "bark"];
  const smoothstep = (a, b, x) => { const t = Math.max(0, Math.min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); };
  let pictures = null;

  async function loadLand() {
    const loader = new THREE.TextureLoader(), list = await Promise.all(PICTURES.map(name => loader.loadAsync(`war3/${name}.webp`)));
    pictures = Object.fromEntries(PICTURES.map((name, i) => { const t = list[i]; t.wrapS = t.wrapT = THREE.RepeatWrapping; t.anisotropy = 8; if (!name.endsWith("normal")) t.colorSpace = THREE.SRGBColorSpace; return [name, t]; }));
  }

  const HEAD = `
    varying vec3 vPlace; varying vec4 vGround; uniform sampler2D tGrass, tDry, tMud, tWood, tRock, tSnow, tWear, tNoise, tGrassBump, tMudBump; uniform vec3 tint; uniform vec3 year; uniform vec2 wide;
    float muddy; float soaked;
    /* Two sizes of the same picture together do not repeat for the eye. */
    vec3 twice(sampler2D t, vec2 at) { return mix(texture2D(t, at).rgb, texture2D(t, at.yx * .171 + .37).rgb, .45); }
    vec3 groundOf() {
      vec2 at = vPlace.xz / 15.; vec3 n = normalize(cross(dFdx(vPlace), dFdy(vPlace))); float a = texture2D(tNoise, vPlace.xz / 900.).r, b = texture2D(tNoise, vPlace.zx / 210. + .3).r, c = texture2D(tNoise, vPlace.xz / 37.).r;
      vec4 worn = vec4(0.); vec2 spot = vPlace.xz / wide; if (all(greaterThan(spot, vec2(0.))) && all(lessThan(spot, vec2(1.)))) worn = texture2D(tWear, vec2(spot.x, 1. - spot.y));
      vec3 grass = twice(tGrass, at); grass = mix(vec3(dot(grass, vec3(.33))), grass, .55) * tint * 2.1; vec3 dry = twice(tDry, at) * vec3(.33, .33, .2);
      vec3 colour = mix(grass, dry, smoothstep(.62, .2, b * .6 + a * .5 - year.x * .55 + .18) * .8) * (.62 + .5 * a + .3 * c);
      colour = mix(colour, vec3(dot(twice(tWood, at), vec3(.3))) * vec3(.5, .42, .27) + twice(tWood, at) * .12, smoothstep(.2, .7, vGround.x + (c - .5) * .6));
      colour = mix(colour, twice(tRock, at * .5) * .62, smoothstep(.72, .52, abs(n.y) + (c - .5) * .12) * (1. - vGround.y));
      muddy = max(smoothstep(.15, .75, vGround.y + (c - .5) * .5), smoothstep(.12, .75, worn.r * (.75 + c * .6))); muddy = max(muddy, smoothstep(.58, .9, b * .6 + c * .4) * .45);
      vec3 mud = twice(tMud, at) * vec3(.62, .55, .47); colour = mix(colour, mud, muddy); soaked = smoothstep(-.9, -1.7, vPlace.y) * step(.05, vGround.y);
      colour = mix(colour, vec3(.11, .018, .012), worn.g * .55 * (.4 + c)); colour *= 1. - .5 * soaked;
      float white = year.y * smoothstep(.28, .5, 1. - muddy * .85 + (c - .5) * .5 - vGround.x * .25) * smoothstep(.45, .7, abs(n.y)) * (1. - soaked);
      return mix(colour, twice(tSnow, at) * vec3(.8, .83, .88), white * .93);
    }
  `;

  class Land {
    constructor(scene, field, number, season) {
      const [W, H, wide, bend, ford] = field.size ?? Realm.rules.war.field, random = randomOf(number * 97 + 5), n = 64; this.grid = Float32Array.from({ length: n * n }, random);
      Object.assign(this, { W, H, field, river: { wide, bend, ford }, year: YEAR[season], season }); this.measure();
      this.wear = document.createElement("canvas"); this.wear.width = W * WEAR; this.wear.height = H * WEAR; this.ink = this.wear.getContext("2d"); this.ink.fillStyle = "#000"; this.ink.fillRect(0, 0, this.wear.width, this.wear.height); this.ink.globalCompositeOperation = "lighter";
      this.stains = new THREE.CanvasTexture(this.wear); this.stains.minFilter = THREE.LinearFilter; this.stains.generateMipmaps = false;
      this.parts = [this.ground(), ...(field.river.length ? [this.water()] : [])]; scene.add(...this.parts);
    }

    /** Soft spots between 0 and 1. */
    cloud(x, y) {
      const n = 64, g = this.grid, soft = t => t * t * (3 - 2 * t); x = (x % n + n) % n; y = (y % n + n) % n; const i = x | 0, j = y | 0, u = soft(x - i), v = soft(y - j), at = (a, b) => g[(b % n) * n + a % n];
      return (at(i, j) * (1 - u) + at(i + 1, j) * u) * (1 - v) + (at(i, j + 1) * (1 - u) + at(i + 1, j + 1) * u) * v;
    }
    static depth([x, y, wide, high], px, py) { return 1 - ((px - x) / wide) ** 2 - ((py - y) / high) ** 2; }
    gap(x, y) { const { bend } = this.river; return this.field.river.length ? Math.abs(x - this.W / 2 - this.field.river[0] * Math.sin((y - this.H / 2) / bend)) : 1e9; }
    isFord(y) { return Math.abs(Math.abs(y - this.H / 2) - this.field.river[1]) < this.river.ford; }
    shade(x, y) { return this.field.woods.reduce((most, wood) => Math.max(most, Land.depth(wood, x, y)), -1); }
    isWood(x, y) { return this.shade(x, y) > 0; }

    form(x, y) {
      let hill = 0; for (const one of this.field.hills) hill = Math.max(hill, Math.min(1, Land.depth(one, x, y) * 1.6));
      const gap = this.gap(x, y), { wide } = this.river, away = Math.hypot(Math.max(0, -x, x - this.W), Math.max(0, -y, y - this.H)), calm = smoothstep(wide + 6, 170 + away * .55, gap);
      let high = smoothstep(0, 1, hill) * LIFT * (.88 + .24 * this.cloud(x / 60, y / 60)) + ((this.cloud(x / 170, y / 170) - .5) * 9 + (this.cloud(x / 48 + 7, y / 48) - .5) * 1.8) * calm;
      if (away > 0) high += smoothstep(60, 3400, away) * calm * (this.cloud(x / 760 + 3, y / 760) * .8 + this.cloud(x / 260, y / 260 + 5) * .2) * 560 + smoothstep(40, 500, away) * calm * 12;
      if (gap < wide + 16) { const isFord = this.field.river.length && this.isFord(y), edge = Math.min(1, Math.max(0, Math.abs(Math.abs(y - this.H / 2) - (this.field.river[1] ?? 0)) - this.river.ford + 20) / 40), deep = isFord || edge < 1 ? -2.5 - 1.7 * edge : -4.2; high += (deep - high) * smoothstep(wide + 16, wide - 7, gap); }
      return high;
    }
    /** Keeps the heights of the field, because each soldier asks for his place in each frame. */
    measure() {
      this.columns = (this.W + 2 * EDGE) / STEP + 2 | 0; this.rows = (this.H + 2 * EDGE) / STEP + 2 | 0; this.heights = new Float32Array(this.columns * this.rows);
      for (let j = 0; j < this.rows; j++) for (let i = 0; i < this.columns; i++) this.heights[j * this.columns + i] = this.form(i * STEP - EDGE, j * STEP - EDGE);
      const bytes = new Float32Array(this.heights.length * 4); this.heights.forEach((h, i) => { bytes[i * 4] = h; bytes[i * 4 + 1] = Math.min(200, this.gap(i % this.columns * STEP - EDGE, (i / this.columns | 0) * STEP - EDGE)); });
      this.map = new THREE.DataTexture(Uint16Array.from(bytes, half), this.columns, this.rows, THREE.RGBAFormat, THREE.HalfFloatType); this.map.magFilter = this.map.minFilter = THREE.LinearFilter; this.map.needsUpdate = true;
    }
    height(x, y) {
      const a = (x + EDGE) / STEP, b = (y + EDGE) / STEP, i = a | 0, j = b | 0; if (a < 0 || b < 0 || i >= this.columns - 1 || j >= this.rows - 1) return this.form(x, y);
      const u = a - i, v = b - j, k = j * this.columns + i, h = this.heights; return (h[k] * (1 - u) + h[k + 1] * u) * (1 - v) + (h[k + this.columns] * (1 - u) + h[k + this.columns + 1] * u) * v;
    }

    /** Lines that are near each other on the field and far apart behind it. */
    lines(size) { const list = []; for (let x = -EDGE; x <= size + EDGE; x += STEP) list.push(x); let gap = STEP; for (let end = list.at(-1); end < size + FAR;) { gap *= GROWTH; end += gap; list.push(end); } gap = STEP; for (let start = -EDGE; start > -FAR;) { gap *= GROWTH; start -= gap; list.unshift(start); } return list; }
    ground() {
      const xs = this.lines(this.W), ys = this.lines(this.H), wide = xs.length, at = new Float32Array(wide * ys.length * 3), look = new Float32Array(wide * ys.length * 4), faces = new Uint32Array((wide - 1) * (ys.length - 1) * 6); let k = 0;
      ys.forEach((y, j) => xs.forEach((x, i) => { const v = j * wide + i; at.set([x, this.form(x, y), y], v * 3); look.set([Math.max(0, this.shade(x, y) * 1.4 + .25), 1 - smoothstep(this.river.wide + 1, this.river.wide + 22, this.gap(x, y)), 0, 0], v * 4); if (i && j) { faces.set([v - wide - 1, v - 1, v - wide, v - wide, v - 1, v], k); k += 6; } }));
      const geometry = new THREE.BufferGeometry(); geometry.setAttribute("position", new THREE.BufferAttribute(at, 3)); geometry.setAttribute("aGround", new THREE.BufferAttribute(look, 4)); geometry.setIndex(new THREE.BufferAttribute(faces, 1)); geometry.computeVertexNormals();
      const mesh = new THREE.Mesh(geometry, this.paint()); mesh.receiveShadow = true; mesh.frustumCulled = false; return mesh;
    }
    uniforms() { const u = value => ({ value }), p = pictures; return { tGrass: u(p.grass), tDry: u(p.dry), tMud: u(p.mud), tWood: u(p.wood), tRock: u(p.rock), tSnow: u(p.snow), tGrassBump: u(p["grass-normal"]), tMudBump: u(p["mud-normal"]), tWear: u(this.stains), tNoise: u(War3.noise), tint: u(new THREE.Color(...this.year.tint)), year: u(new THREE.Vector3(this.year.dry, this.year.snow, 0)), wide: u(new THREE.Vector2(this.W, this.H)) }; }
    paint() {
      const material = new THREE.MeshStandardMaterial({ roughness: 1, metalness: 0, envMapIntensity: .8 });
      material.onBeforeCompile = shader => {
        Object.assign(shader.uniforms, this.uniforms());
        shader.vertexShader = `attribute vec4 aGround; varying vec3 vPlace; varying vec4 vGround;\n${shader.vertexShader}`.replace("#include <begin_vertex>", "#include <begin_vertex>\nvPlace = position; vGround = aGround;");
        shader.fragmentShader = `${HEAD}\n${shader.fragmentShader}`.replace("#include <color_fragment>", "diffuseColor.rgb = groundOf();").replace("#include <roughnessmap_fragment>", "float roughnessFactor = mix(.97, .6, max(muddy * .55, soaked));")
          .replace("#include <normal_fragment_maps>", `{ vec2 at = vPlace.xz / 15.; vec3 bump = mix(texture2D(tGrassBump, at).xyz, texture2D(tMudBump, at).xyz, muddy) * 2. - 1.; normal = normalize(normal + (viewMatrix * vec4(bump.x, 0., -bump.y, 0.)).xyz * .75); }`);
      };
      return material;
    }
    /** A flat band of water. The picture of its waves moves with the time. */
    water() {
      const rows = 260, geometry = new THREE.PlaneGeometry(1, 1, 1, rows), at = geometry.attributes.position, half = this.river.wide + 15;
      for (let i = 0; i < at.count; i++) { const y = -2600 + (i / 2 | 0) / rows * (this.H + 5200), middle = this.W / 2 + this.field.river[0] * Math.sin((y - this.H / 2) / this.river.bend); at.setXYZ(i, middle + (i % 2 ? half : -half), WATER, y); }
      geometry.computeVertexNormals(); const isIce = this.year.snow > 0, material = new THREE.MeshStandardMaterial({ color: isIce ? "#6f8088" : "#232e29", roughness: isIce ? .35 : .12, metalness: 0, transparent: true, opacity: .9, side: THREE.DoubleSide, envMapIntensity: 1.3 });
      this.clock = { value: 0 };
      material.onBeforeCompile = shader => {
        Object.assign(shader.uniforms, { clock: this.clock, tNoise: { value: War3.noise } });
        shader.vertexShader = `varying vec3 vPlace;\n${shader.vertexShader}`.replace("#include <begin_vertex>", "#include <begin_vertex>\nvPlace = position;");
        shader.fragmentShader = `varying vec3 vPlace; uniform float clock; uniform sampler2D tNoise;\n${shader.fragmentShader}`.replace("#include <normal_fragment_maps>", `{ vec2 a = vPlace.xz / 120. + vec2(0., clock * ${isIce ? "0." : ".012"}), b = vPlace.zx / 47. - vec2(clock * ${isIce ? "0." : ".02"}, 0.); float e = .02; vec2 d = vec2(texture2D(tNoise, a + vec2(e, 0.)).r - texture2D(tNoise, a).r + texture2D(tNoise, b + vec2(0., e)).r - texture2D(tNoise, b).r, texture2D(tNoise, a + vec2(0., e)).r - texture2D(tNoise, a).r + texture2D(tNoise, b + vec2(e, 0.)).r - texture2D(tNoise, b).r); normal = normalize((viewMatrix * vec4(-d.x * .55, 1., -d.y * .55, 0.)).xyz); }`);
      };
      const mesh = new THREE.Mesh(geometry, material); mesh.receiveShadow = true; mesh.frustumCulled = false; return mesh;
    }

    /** Feet and blood change the ground. {@code red} is the blood, from 0 to 1. */
    stain(x, y, size, mud, red = 0) { const k = WEAR, light = this.ink.createRadialGradient(x * k, y * k, 0, x * k, y * k, size * k); light.addColorStop(0, `rgb(${mud * 255} ${red * 255} 0)`); light.addColorStop(1, "rgb(0 0 0)"); this.ink.fillStyle = light; this.ink.fillRect((x - size) * k, (y - size) * k, size * 2 * k, size * 2 * k); this.isStained = true; }
    advance(seconds, now) { if (this.clock) this.clock.value += seconds; if (this.isStained && now > (this.next ?? 0)) { this.stains.needsUpdate = true; this.isStained = false; this.next = now + 400; } }
    end() { for (const mesh of this.parts) { mesh.removeFromParent(); mesh.geometry.dispose(); mesh.material.dispose(); } this.stains.dispose(); this.map.dispose(); }
  }

  const floats = new Float32Array(1), bits = new Int32Array(floats.buffer);
  /** A number in 16 bits for the graphics card. */
  function half(value) { floats[0] = value; const x = bits[0], sign = x >> 16 & 0x8000, power = (x >> 23 & 255) - 112; return power <= 0 ? sign : sign | power << 10 | x >> 13 & 0x3ff; }

  Object.defineProperties(War3, Object.getOwnPropertyDescriptors({ Land, loadLand, smoothstep, EDGE, STEP, get pictures() { return pictures; } }));
}
