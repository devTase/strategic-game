"use strict";
/* Trees and grass of a battle in 3D. A tree is a trunk with many small cards of leaves, and the grass is only near the camera. */
{
  const LEAVES = { SPRING: ["#4f6131", "#61713a", "#3f5029"], SUMMER: ["#46552b", "#566434", "#394824"], AUTUMN: ["#8a5f2a", "#9c7434", "#6d4322"], WINTER: null };
  const KINDS = 3, REACH = 115, TUFTS = 120000, GONE = 5;

  /** One card: a twig with leaves, or only the twig in the winter. */
  function card(season, random) {
    const canvas = document.createElement("canvas"); canvas.width = canvas.height = 256; const g = canvas.getContext("2d"), leaves = LEAVES[season]; g.translate(128, 128); g.lineCap = "round";
    const twig = (x, y, turn, long, wide) => { const a = x + Math.cos(turn) * long, b = y + Math.sin(turn) * long; g.strokeStyle = leaves ? "#3a3022" : ["#4a4238", "#5b544b"][wide > 3 ? 0 : 1]; g.lineWidth = wide; g.beginPath(); g.moveTo(x, y); g.lineTo(a, b); g.stroke(); if (wide > 1.2) for (let i = 0; i < 3; i++) twig(x + (a - x) * (.4 + i * .3), y + (b - y) * (.4 + i * .3), turn + (random() - .5) * 2, long * .62, wide * .6); };
    for (let i = 0; i < 6; i++) twig(0, 0, i * 1.05 + random(), 52, 4.5);
    if (leaves) for (let i = 0; i < 520; i++) { const turn = random() * 6.3, far = Math.sqrt(random()) * 116, k = .7 + random() * .6; g.save(); g.translate(Math.cos(turn) * far, Math.sin(turn) * far); g.rotate(random() * 6.3); g.fillStyle = leaves[i % 3]; g.globalAlpha = 1; g.filter = `brightness(${(.7 + random() * .55).toFixed(2)})`; g.beginPath(); g.ellipse(0, 0, 8.5 * k, 4.6 * k, 0, 0, 7); g.fill(); g.restore(); }
    const texture = new THREE.CanvasTexture(canvas); texture.colorSpace = THREE.SRGBColorSpace; texture.anisotropy = 4; return texture;
  }

  /** The form of one tree, one unit high. The normals go away from the crown, so the light makes it round. */
  function form(random) {
    const at = [], normal = [], uv = [], dark = [], faces = { wood: [], leaf: [] }, v = (p, n, t, d) => { at.push(...p); normal.push(...n); uv.push(...t); dark.push(d); return at.length / 3 - 1; };
    const bar = (a, b, r0, r1) => { const first = at.length / 3, n = 6; for (let j = 0; j < 2; j++) for (let i = 0; i <= n; i++) { const t = i / n * 6.2832, p = j ? b : a, r = j ? r1 : r0; v([p[0] + Math.cos(t) * r, p[1], p[2] + Math.sin(t) * r], [Math.cos(t), .1, Math.sin(t)], [i / n * 2, p[1] * 5], 1); } for (let i = 0; i < n; i++) faces.wood.push(first + i, first + i + n + 1, first + i + 1, first + i + 1, first + i + n + 1, first + i + n + 2); };
    const lean = [(random() - .5) * .07, .26, (random() - .5) * .07]; bar([0, -.08, 0], lean, .032, .022); const crowns = [[lean[0], .7, lean[2], .26], [lean[0], .5, lean[2], .28]];
    for (let i = 0; i < 7; i++) { const t = i * .9 + random() * .7, far = .16 + random() * .1, end = [lean[0] + Math.cos(t) * far, .32 + random() * .36, lean[2] + Math.sin(t) * far]; bar(lean, end, .015, .005); crowns.push([...end, .15 + random() * .06]); }
    bar(lean, [lean[0], .78, lean[2]], .02, .005);
    for (const [cx, cy, cz, r] of crowns) for (let i = 0; i < (r > .25 ? 22 : 12); i++) {
      const a = random() * 6.3, b = Math.acos(random() * 1.9 - .9), d = [Math.sin(b) * Math.cos(a), Math.cos(b), Math.sin(b) * Math.sin(a)], far = r * (.5 + random() * .5), p = [cx + d[0] * far, cy + d[1] * far * .95, cz + d[2] * far], k = .1 + random() * .045, x = new THREE.Vector3(random() - .5, random() - .5, random() - .5).normalize(), y = new THREE.Vector3(random() - .5, random() - .5, random() - .5).cross(x).normalize();
      const out = new THREE.Vector3(p[0], (p[1] - .5) * 1.2, p[2]).normalize(), shade = Math.min(1, .42 + .75 * Math.hypot(p[0], p[1] - .52, p[2]) / .36) * (.75 + .3 * Math.max(0, d[1])), ids = [[-1, -1], [1, -1], [1, 1], [-1, 1]].map(([s, t]) => v([p[0] + (x.x * s + y.x * t) * k, p[1] + (x.y * s + y.y * t) * k, p[2] + (x.z * s + y.z * t) * k], out.toArray(), [(s + 1) / 2, (t + 1) / 2], shade)); faces.leaf.push(ids[0], ids[1], ids[2], ids[0], ids[2], ids[3]);
    }
    return { at, normal, uv, dark, faces };
  }

  const STAND = `attribute vec4 iPlace; attribute vec4 iLook; attribute float aDark; varying float vDark; varying vec2 vLook; uniform float clock; vec3 turned(vec3 p) { float s = sin(iPlace.w), c = cos(iPlace.w); return vec3(c * p.x + s * p.z, p.y, c * p.z - s * p.x); }`;
  const PLACE = `vec3 transformed = turned(position * vec3(iLook.w, 1., iLook.w) * iLook.x) + iPlace.xyz; transformed.xz += sin(clock * 1.3 + iPlace.x + position.y * 5.) * position.y * position.y * .35; vDark = aDark; vLook = iLook.yz;`;
  /** Trees above soldiers are like a net, so the player sees who is below them. */
  const NET = `if (fract(52.98 * fract(dot(floor(gl_FragCoord.xy), vec2(.0671, .00584)))) > vLook.y) discard;`;

  class Flora {
    constructor(scene, land, number) {
      const random = randomOf(number * 31 + 9); Object.assign(this, { scene, land, clock: { value: 0 }, meshes: [], trees: [], next: 0 }); this.leaf = card(land.season, random); this.plant(random);
      for (let kind = 0; kind < KINDS; kind++) this.kind(form(random), this.trees.filter((_, i) => i % KINDS === kind)); this.grass(random);
    }
    plant(random) {
      const { land } = this, { W, H } = land, put = (x, y, size) => { if (land.gap(x, y) > 46) this.trees.push({ x, y, size, wide: .9 + random() * .35, turn: random() * 6.3, tint: random(), net: 1 }); };
      for (const [x, y, wide, high] of land.field.woods) for (let v = -high; v < high; v += 15) for (let u = -wide; u < wide; u += 16) { const tx = x + u + random() * 14, ty = y + v + random() * 13; if (land.constructor.depth([x, y, wide, high], tx, ty) > .02) put(tx, ty, 19 + random() * 10); }
      // Groves around the field show where it ends, and go up the far hills.
      for (let i = 0; i < 2600; i++) { const turn = random() * 6.3, far = 1.06 + random() ** 1.6 * 1.5, x = W / 2 + Math.cos(turn) * W * .68 * far, y = H / 2 + Math.sin(turn) * H * .74 * far; if (x > -70 && x < W + 70 && y > -70 && y < H + 70 || land.cloud(x / 130, y / 130) < .47) continue; put(x, y, 20 + random() * 12); }
    }
    kind(one, trees) {
      const place = new THREE.InstancedBufferAttribute(new Float32Array(trees.length * 4), 4), look = new THREE.InstancedBufferAttribute(new Float32Array(trees.length * 4), 4);
      trees.forEach((t, i) => { place.setXYZW(i, t.x, this.land.height(t.x, t.y), t.y, t.turn); look.setXYZW(i, t.size, t.tint, 1, t.wide); t.slot = { look, i }; });
      for (const [part, faces] of Object.entries(one.faces)) {
        const g = new THREE.InstancedBufferGeometry(); g.setAttribute("position", new THREE.Float32BufferAttribute(one.at, 3)); g.setAttribute("normal", new THREE.Float32BufferAttribute(one.normal, 3)); g.setAttribute("uv", new THREE.Float32BufferAttribute(one.uv, 2)); g.setAttribute("aDark", new THREE.Float32BufferAttribute(one.dark, 1)); g.setIndex(faces); g.setAttribute("iPlace", place); g.setAttribute("iLook", look); g.instanceCount = trees.length;
        const map = part === "leaf" ? this.leaf : War3.pictures.bark, mesh = new THREE.Mesh(g, this.paint(map, part === "leaf")); mesh.customDepthMaterial = this.shadow(map, part === "leaf"); Object.assign(mesh, { castShadow: true, receiveShadow: true, frustumCulled: false }); this.scene.add(mesh); this.meshes.push(mesh);
      }
    }
    paint(map, isLeaf) {
      const isWhite = this.land.year.snow > 0, material = new THREE.MeshStandardMaterial({ map, roughness: .95, metalness: 0, side: isLeaf ? THREE.DoubleSide : 0, alphaTest: isLeaf ? .42 : 0, envMapIntensity: .55 });
      material.onBeforeCompile = shader => {
        shader.uniforms.clock = this.clock; shader.vertexShader = `${STAND}\n${shader.vertexShader}`.replace("#include <beginnormal_vertex>", "vec3 objectNormal = turned(normal);").replace("#include <begin_vertex>", PLACE);
        shader.fragmentShader = `varying float vDark; varying vec2 vLook;\n${shader.fragmentShader}`.replace("#include <map_fragment>", `#include <map_fragment>\n${NET} diffuseColor.rgb *= vDark * mix(vec3(.78, .84, .74), vec3(1.18, 1.06, .86), vLook.x)${isWhite ? "; diffuseColor.rgb = mix(diffuseColor.rgb, vec3(.62, .65, .69), smoothstep(.3, .9, vDark) * .4)" : ""};`)
          .replace("#include <normal_fragment_begin>", isLeaf ? "vec3 normal = normalize(vNormal); vec3 nonPerturbedNormal = normal;" : "#include <normal_fragment_begin>");
      };
      material.customProgramCacheKey = () => `tree${isLeaf}${isWhite}`; return material;
    }
    shadow(map, isLeaf) {
      const material = new THREE.MeshDepthMaterial({ depthPacking: THREE.RGBADepthPacking, map: isLeaf ? map : null, alphaTest: isLeaf ? .42 : 0, side: THREE.DoubleSide });
      material.onBeforeCompile = shader => { shader.uniforms.clock = this.clock; shader.vertexShader = `${STAND}\n${shader.vertexShader}`.replace("#include <begin_vertex>", PLACE); };
      material.customProgramCacheKey = () => `treeShadow${isLeaf}`; return material;
    }

    /** Blades that always stand around the place where the player looks. */
    grass(random) {
      const at = [], tip = [], spots = new Float32Array(TUFTS * 4), { land } = this; for (let i = 0; i < 5; i++) { const t = i * 1.3, x = Math.cos(t) * .2, z = Math.sin(t) * .2, s = Math.sin(t * 2.1) * .04, c = Math.cos(t * 2.1) * .04; at.push(x - s, 0, z - c, x + s, 0, z + c, x * 3.1, .7 + .3 * Math.sin(i * 2.3), z * 3.1); tip.push(0, 0, 1); }
      for (let i = 0; i < TUFTS; i++) spots.set([random() * 2 * REACH, random() * 2 * REACH, random() * 6.3, random()], i * 4);
      const g = new THREE.InstancedBufferGeometry(); g.setAttribute("position", new THREE.Float32BufferAttribute(at, 3)); g.setAttribute("normal", new THREE.Float32BufferAttribute(at.map((_, i) => i % 3 === 1 ? 1 : 0), 3)); g.setAttribute("aTip", new THREE.Float32BufferAttribute(tip, 1)); g.setAttribute("iSpot", new THREE.InstancedBufferAttribute(spots, 4)); g.instanceCount = TUFTS;
      const material = new THREE.MeshStandardMaterial({ roughness: 1, side: THREE.DoubleSide, envMapIntensity: .8 }), { tint, snow } = land.year; this.middle = { value: new THREE.Vector2() };
      material.onBeforeCompile = shader => {
        Object.assign(shader.uniforms, { clock: this.clock, middle: this.middle, tHeight: { value: land.map }, tWear: { value: land.stains }, tNoise: { value: War3.noise }, tint: { value: new THREE.Color(...tint) }, wide: { value: new THREE.Vector4(land.W, land.H, land.columns, land.rows) } });
        shader.vertexShader = `attribute float aTip; attribute vec4 iSpot; varying vec3 vBlade; uniform float clock; uniform vec2 middle; uniform vec4 wide; uniform vec3 tint; uniform sampler2D tHeight, tWear, tNoise;\n${shader.vertexShader}`
          .replace("#include <begin_vertex>", `vec2 low = middle - ${REACH}., spot = low + mod(iSpot.xy - low, ${2 * REACH}.); float far = length(spot - middle) / ${REACH}., noise = textureLod(tNoise, spot / 210. + .3, 0.).r; vec2 about = textureLod(tHeight, (spot + ${War3.EDGE}. + ${War3.STEP / 2}.) / ${War3.STEP}. / wide.zw, 0.).rg; float high = about.r;
            float worn = textureLod(tWear, vec2(spot.x / wide.x, 1. - spot.y / wide.y), 0.).r, size = (.4 + iSpot.w * .6) * (1. - smoothstep(.55, 1., far)) * (1. - smoothstep(.1, .55, worn)) * smoothstep(38., 50., about.g) * (.5 + noise) * ${snow ? ".8" : "1.15"};
            float s = sin(iSpot.z), c = cos(iSpot.z); vec3 p = position * vec3(1.1, 1., 1.1) * size; vec3 transformed = vec3(spot.x + c * p.x + s * p.z, high + p.y - .03, spot.y + c * p.z - s * p.x); transformed.xz += aTip * size * .22 * sin(clock * 1.9 + spot.x * .07 + spot.y * .05 + iSpot.w * 2.);
            vBlade = mix(tint * .28, mix(tint * vec3(.95, .9, .8), vec3(.3, .25, .13), step(.72, iSpot.w) * .7), aTip) * (.55 + .7 * noise)${snow ? " + aTip * .12" : ""};`);
        shader.fragmentShader = `varying vec3 vBlade;\n${shader.fragmentShader}`.replace("#include <color_fragment>", "diffuseColor.rgb = vBlade;").replace("#include <normal_fragment_begin>", "vec3 normal = normalize((viewMatrix * vec4(0., 1., 0., 0.)).xyz); vec3 nonPerturbedNormal = normal;");
      };
      const mesh = new THREE.Mesh(g, material); mesh.receiveShadow = true; mesh.frustumCulled = false; this.blades = mesh; this.scene.add(mesh); this.meshes.push(mesh);
    }

    advance(seconds, now, target, distance, blocks) {
      this.clock.value += seconds; this.middle.value.set(target.x, target.z); this.blades.visible = distance < 420;
      if (now < this.next) return; this.next = now + 250; const busy = new Set(), key = (x, y) => Math.round(x / 22) * 1e4 + Math.round(y / 22);
      for (const b of blocks) if (b.state < GONE && this.land.isWood(b.x, b.y)) for (let i = -1; i < 2; i++) for (let j = -1; j < 2; j++) busy.add(key(b.x + i * 22, b.y + j * 22));
      for (const t of this.trees) { const net = busy.has(key(t.x, t.y)) ? .3 : 1; if (net !== t.net) { t.net = net; t.slot.look.setZ(t.slot.i, net); t.slot.look.needsUpdate = true; } }
    }
    end() { for (const mesh of this.meshes) { mesh.removeFromParent(); mesh.geometry.dispose(); mesh.material.dispose(); } this.leaf.dispose(); }
  }
  War3.Flora = Flora;
}
