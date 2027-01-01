"use strict";
/* What flies and lies above the field in 3D: arrows, stones, dust, banners, the marks of the chosen battalions and the blue zone. */
{
  const ARROWS = 1700, STUCK = 1400, STONES = 60, PUFFS = 420, BANNERS = 120, MARKS = 460, BLOCKS_FOR_BANNER = 6, FLEE = 4;
  const GLOW = { meet: null, RALLY: "#d8b25a", HASTE: "#8fb8a0", BIND: "#8fa9bd", WARD: "#7f97b8", STRIKE: "#c4693c", FURY: "#b8503c" };

  /** Copies of one form with two lists of four numbers each. */
  class Copies {
    constructor(scene, form, material, most) {
      const g = new THREE.InstancedBufferGeometry(); g.setIndex(form.index); for (const [name, attribute] of Object.entries(form.attributes)) g.setAttribute(name, attribute);
      this.lists = ["iOne", "iTwo"].map(name => { const a = new THREE.InstancedBufferAttribute(new Float32Array(most * 4), 4); a.setUsage(THREE.DynamicDrawUsage); g.setAttribute(name, a); return a; });
      this.mesh = new THREE.Mesh(g, material); this.mesh.frustumCulled = false; this.most = most; this.count = 0; scene.add(this.mesh);
    }
    add(a, b, c, d, e, f, g, h) { if (this.count >= this.most) return; const i = this.count++; this.lists[0].setXYZW(i, a, b, c, d); this.lists[1].setXYZW(i, e, f, g, h); }
    send() { this.mesh.geometry.instanceCount = this.count; this.mesh.visible = this.count > 0; for (const a of this.lists) a.needsUpdate = true; this.count = 0; }
    end() { this.mesh.removeFromParent(); this.mesh.geometry.dispose(); this.mesh.material.dispose(); }
  }

  const FOG = `float haze = 1. - exp(-fogDensity * fogDensity * vFar * vFar);`;
  function puffs(scene) {
    const fog = scene.fog;
    return new THREE.ShaderMaterial({ transparent: true, depthWrite: false, uniforms: { tNoise: { value: War3.noise }, fogColor: { value: fog.color }, fogDensity: { value: fog.density } },
      vertexShader: `attribute vec4 iOne; attribute vec4 iTwo; varying vec2 vAt; varying vec4 vTwo; varying float vFar; void main() { vAt = position.xy; vTwo = iTwo; vec4 p = viewMatrix * vec4(iOne.xyz, 1.); vFar = -p.z; p.xy += position.xy * iOne.w; p.z += iOne.w * .6; gl_Position = projectionMatrix * p; }`,
      fragmentShader: `varying vec2 vAt; varying vec4 vTwo; varying float vFar; uniform sampler2D tNoise; uniform vec3 fogColor; uniform float fogDensity; void main() { ${FOG} float soft = smoothstep(1., .1, length(vAt)) * smoothstep(.15, .75, texture2D(tNoise, vAt * .35 + vTwo.w).r * 1.2); gl_FragColor = vec4(mix(vTwo.rgb, fogColor, haze), soft * .34 * smoothstep(3., 14., vFar));
        #include <colorspace_fragment>
      }` });
  }
  /** A mark on the ground. It takes the height of the land from the same picture as the grass. */
  function marks(land) {
    return new THREE.ShaderMaterial({ transparent: true, depthWrite: false, polygonOffset: true, polygonOffsetFactor: -2, polygonOffsetUnits: -2, uniforms: { tHeight: { value: land.map }, wide: { value: new THREE.Vector2(land.columns, land.rows) } },
      vertexShader: `attribute vec4 iOne; attribute vec4 iTwo; varying vec2 vAt; varying vec4 vColour; varying float vRing; uniform sampler2D tHeight; uniform vec2 wide; void main() { vAt = position.xy; vColour = iTwo; vRing = step(iOne.w, -50.); float turn = vRing > .5 ? 0. : iOne.w, s = sin(turn), c = cos(turn); vec2 p = position.xy * vec2(iOne.z, vRing > .5 ? iOne.z : iOne.z * 1.25), spot = iOne.xy + vec2(c * p.x - s * p.y, s * p.x + c * p.y); float high = textureLod(tHeight, (spot + ${War3.EDGE}. + ${War3.STEP / 2}.) / ${War3.STEP}. / wide, 0.).r; gl_Position = projectionMatrix * viewMatrix * vec4(spot.x, max(high, -1.6) + .45, spot.y, 1.); }`,
      fragmentShader: `varying vec2 vAt; varying vec4 vColour; varying float vRing; void main() { float far = length(vAt), edge = max(abs(vAt.x), abs(vAt.y)); float a = vRing > .5 ? smoothstep(.86, .95, far) * smoothstep(1., .96, far) : smoothstep(1., .8, edge); gl_FragColor = vec4(vColour.rgb, a * vColour.a);
        #include <colorspace_fragment>
      }` });
  }

  /** Two forms: a pole with an iron top, and a cloth that the wind moves. */
  function poles(scene) { const form = new THREE.CylinderGeometry(.07, .09, 10.4, 5); form.translate(0, 5.2, 0); return new Copies(scene, form, placed(new THREE.MeshStandardMaterial({ color: "#2e2116", roughness: .9 })), BANNERS); }
  function cloths(scene, clock) {
    const form = new THREE.PlaneGeometry(1, 1, 9, 5); form.translate(.5, 0, 0); const material = placed(new THREE.MeshStandardMaterial({ roughness: .95, side: THREE.DoubleSide }), clock); return new Copies(scene, form, material, BANNERS);
  }
  function placed(material, clock) {
    material.onBeforeCompile = shader => {
      if (clock) shader.uniforms.clock = clock; const wave = clock ? "vec3 q = vec3(position.x * 4.3, position.y * 2.5 * (1. - position.x * .22) + 8.6 - position.x * position.x * .9, 0.); float a = clock * 4. + iOne.x + iOne.z - position.x * 5.; q.z = sin(a) * .55 * position.x; q.x -= position.x * .35 * abs(sin(a * .5));" : "vec3 q = position;";
      shader.vertexShader = `attribute vec4 iOne; attribute vec4 iTwo; varying vec3 vCloth; varying vec2 vAt; ${clock ? "uniform float clock;" : ""}\n${shader.vertexShader}`.replace("#include <begin_vertex>", `${wave} float s = sin(iOne.w), c = cos(iOne.w); vec3 transformed = vec3(c * q.x + s * q.z, q.y, c * q.z - s * q.x) + iOne.xyz; vCloth = iTwo.rgb; vAt = position.xy;`);
      if (clock) shader.fragmentShader = `varying vec3 vCloth; varying vec2 vAt;\n${shader.fragmentShader}`.replace("#include <color_fragment>", "float band = step(.34, abs(vAt.y)); diffuseColor.rgb = mix(vCloth, vec3(.33, .29, .21), band * .75) * (.82 + .18 * sin(vAt.x * 60.) * sin(vAt.y * 60.));");
    };
    material.customProgramCacheKey = () => `banner${Boolean(clock)}`; return material;
  }

  class Effects {
    constructor(scene, land) {
      const arrow = new THREE.CylinderGeometry(.03, .03, 1.5, 4); Object.assign(this, { scene, land, clock: { value: 0 }, matrix: new THREE.Matrix4(), turn: new THREE.Quaternion(), way: new THREE.Vector3(), at: new THREE.Vector3(), one: new THREE.Vector3(1, 1, 1), up: new THREE.Vector3(0, 1, 0), stuck: 0, known: new WeakSet() });
      const wood = new THREE.MeshStandardMaterial({ color: "#4a3a28", roughness: .9 }), stone = new THREE.MeshStandardMaterial({ color: "#5b574f", roughness: .95, flatShading: true }); this.arrows = new THREE.InstancedMesh(arrow, wood, ARROWS); this.ground = new THREE.InstancedMesh(arrow, wood, STUCK); this.stones = new THREE.InstancedMesh(new THREE.IcosahedronGeometry(.85, 1), stone, STONES);
      for (const mesh of [this.arrows, this.ground, this.stones]) { mesh.count = 0; mesh.frustumCulled = false; mesh.castShadow = true; scene.add(mesh); }
      this.dust = new Copies(scene, new THREE.PlaneGeometry(2, 2), puffs(scene), PUFFS); this.marks = new Copies(scene, new THREE.PlaneGeometry(2, 2, 8, 8), marks(land), MARKS); this.poles = poles(scene); this.cloths = cloths(scene, this.clock); this.poles.mesh.castShadow = this.cloths.mesh.castShadow = false; this.zone = this.area(); scene.add(this.zone);
    }

    /** The place where the player can put the battalions. */
    area() {
      const [first, last, edge] = Realm.rules.war.zone, { H } = this.land, wide = last + 90 - first + 80, high = H - 2 * edge + 180, form = new THREE.PlaneGeometry(wide, high, 60, 100).rotateX(-Math.PI / 2).translate(first - 80 + wide / 2, 0, H / 2), at = form.attributes.position;
      for (let i = 0; i < at.count; i++) at.setY(i, Math.max(-1.6, this.land.height(at.getX(i), at.getZ(i))) + .7);
      const mesh = new THREE.Mesh(form, new THREE.ShaderMaterial({ transparent: true, depthWrite: false, side: THREE.DoubleSide, uniforms: { size: { value: new THREE.Vector2(wide, high) } }, vertexShader: "varying vec2 vAt; void main() { vAt = uv; gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.); }",
        fragmentShader: `varying vec2 vAt; uniform vec2 size; void main() { vec2 gap = min(vAt, 1. - vAt) * size; float edge = min(gap.x, gap.y); gl_FragColor = vec4(.2, .36, .58, .07 + .5 * smoothstep(5., 2.5, edge) + .16 * smoothstep(40., 0., edge));
          #include <colorspace_fragment>
        }` })); mesh.visible = false; return mesh;
    }

    aim(mesh, i, x, high, y, dx, dh, dy) { this.turn.setFromUnitVectors(this.up, this.way.set(dx, dh, dy).normalize()); mesh.setMatrixAt(i, this.matrix.compose(this.at.set(x, high, y), this.turn, this.one)); }
    shots(arrows, time) {
      let n = 0, stones = 0; const { land } = this;
      for (const a of arrows) {
        const t = (time - a.at) / a.life; if (t < 0) continue;
        const x = a.x + (a.tx - a.x) * t, y = a.y + (a.ty - a.y) * t, from = land.height(a.x, a.y) + (a.isStone ? 8 : 3.2), to = land.height(a.tx, a.ty) + .6, tall = a.high * 1.5, high = from + (to - from) * t + Math.sin(t * Math.PI) * tall, climb = to - from + Math.cos(t * Math.PI) * Math.PI * tall;
        if (a.isStone) { if (stones < STONES) this.aim(this.stones, stones++, x, high, y, Math.sin(time / 90), 1, Math.cos(time / 90)); } else if (n < ARROWS) this.aim(this.arrows, n++, x, high, y, a.tx - a.x, climb, a.ty - a.y);
        if (t > .9 && !a.isStone && !this.known.has(a) && Math.random() < .2) { this.known.add(a); this.aim(this.ground, this.stuck++ % STUCK, a.tx, to + .1, a.ty, a.tx - a.x, -tall * 2, a.ty - a.y); this.ground.count = Math.min(STUCK, this.stuck); this.ground.instanceMatrix.needsUpdate = true; }
      }
      this.arrows.count = n; this.stones.count = stones; this.arrows.instanceMatrix.needsUpdate = this.stones.instanceMatrix.needsUpdate = true;
    }
    smoke(dust, time) { const isWhite = this.land.year.snow > 0, c = isWhite ? [.62, .65, .68] : [.23, .18, .12]; for (const d of dust) { const t = (time - d.at) / d.life, size = d.wide * (.5 + t * .9) * .8; this.dust.add(d.x, this.land.height(d.x, d.y) + size * .45 + t * 2, d.y, size, ...c, d.at % 97 / 97); } this.dust.send(); }

    /** One banner for some blocks. It stands behind the first row. */
    banners(blocks, army) {
      let i = 0;
      for (const b of blocks.values()) {
        const troop = army.troops.get(b.id); if (!troop || b.state >= FLEE || !troop.count || (b.id + b.corps.id) % BLOCKS_FOR_BANNER || i++ >= BANNERS) continue;
        const who = Math.min(troop.count - 1, troop.cols + (troop.cols >> 1)), x = troop.x[who], y = troop.y[who], high = this.land.height(x, y), team = army.teamOf(b.corps);
        this.poles.add(x, high, y, 0, 0, 0, 0, 0); this.cloths.add(x, high, y, -.6 + Math.sin(this.clock.value * .3 + x) * .25, team.r, team.g, team.b, 0);
      }
      this.poles.send(); this.cloths.send();
    }
    /** A light ground below the chosen battalions, and the rings of the powers. */
    light(blocks, chosen, hovered, blasts, time, size) {
      for (const b of blocks.values()) { const isChosen = chosen.has(b.corps.id); if (b.state >= FLEE || !isChosen && hovered !== b.corps.id) continue; const turn = b.degrees * Math.PI / 180; if (isChosen) this.marks.add(b.x, b.y, 8.6 * size, turn, .85, .68, .36, .3); else this.marks.add(b.x, b.y, 8.6 * size, turn, .8, .8, .78, .14); }
      for (const one of blasts) { const colour = GLOW[one.kind]; if (!colour) continue; const t = (time - one.at) / 1200, c = new THREE.Color(colour); this.marks.add(one.x, one.y, (one.kind === "STRIKE" ? 110 : 200) * (.3 + t * .7), -99, c.r, c.g, c.b, (1 - t) * .8); }
      this.marks.send();
    }
    draw(play, army, { chosen, hovered, isPlacing, seconds }) { this.clock.value += seconds; this.zone.visible = isPlacing; this.shots(play.arrows, play.time); this.smoke(play.dust, play.time); this.banners(play.blocks, army); this.light(play.blocks, chosen, hovered, play.blasts, play.time, play.size); }
    end() { for (const copies of [this.dust, this.marks, this.poles, this.cloths]) copies.end(); for (const mesh of [this.arrows, this.ground, this.stones, this.zone]) { mesh.removeFromParent(); mesh.geometry.dispose(); mesh.material.dispose(); } }
  }
  War3.Effects = Effects;
}
