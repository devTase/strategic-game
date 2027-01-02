"use strict";
/* Light in the town in 3D that is no thing: rings and signs that lie on the land, pillars of light, and the dome over a town. */
{
  const { UNIT } = Town3, LIFT = .32, SEA = -1.7, SIDES = 72, STEP = 7;
  /** What a ring on the land shows. The numbers are the ones in the shader. */
  const KINDS = ["RING", "RUNES", "CRACKS", "CLOCK", "DASHES", "SCORCH", "ROOTS", "CROSS", "WAVE"];
  const FLAT = "attribute vec2 aAt; varying vec2 vAt; void main() { vAt = aAt; gl_Position = projectionMatrix * viewMatrix * vec4(position, 1.); }";
  const PAINT = `
    varying vec2 vAt; uniform vec3 tone; uniform float kind, part, age, clock, wide; uniform sampler2D tNoise; const float TURN = 6.28318;
    float ray(float a, float at, float thin) { float d = abs(fract(a - at + .5) - .5) * TURN; return smoothstep(thin, thin * .3, d); }
    void main() {
      float r = length(vAt), a = atan(vAt.y, vAt.x) / TURN + .5; if (r > 1.) discard; vec2 spot = vAt * wide;
      float cloud = texture2D(tNoise, spot * .012 + clock * .008).r, fine = texture2D(tNoise, spot * .05).r, hair = .8 / wide;
      float edge = smoothstep(1. - hair * 2., 1. - hair, r) * smoothstep(1., 1. - hair * .6, r), inner = smoothstep(.45, 1., r) * (.35 + cloud * .9);
      vec3 light = tone * (edge * .8 + inner * .17 + .05 * cloud); vec4 dark = vec4(0.);
      if (kind == 1.) {
        /* Signs go around slowly between two thin lines. */
        float band = (1. - r) * wide, many = floor(wide * .9), at = fract(a * many + clock * .05), cell = floor(a * many + clock * .05), up = (band - 2.2) / 3.;
        float mark = step(0., up) * step(up, 1.) * max(smoothstep(.1, .05, abs(at - .5)), smoothstep(.14, .07, abs(up - .25 - .5 * fract(cell * .618))) * step(abs(at - .5), .28));
        light += tone * (mark * .75 + smoothstep(.35, .1, abs(band - 6.2)) * .5 + smoothstep(5., 0., band) * .3);
      } else if (kind == 2.) {
        float crack = abs(texture2D(tNoise, spot * .021).r - .5) + abs(texture2D(tNoise, spot * .05 + .3).r - .5) * .25, open = (1. - r) * .07;
        dark = vec4(.02, .014, .01, smoothstep(open, open * .5, crack) * .92); light = light * .5 + vec3(1.5, .42, .08) * smoothstep(open * .35, 0., crack) * (1. - r);
      } else if (kind == 3.) {
        light += tone * (step(.84, r) * step(r, .96) * ray(fract(a * 12.), 0., .5) * .8 + step(r, .78) * ray(a, -age * .08, .03 / max(r, .08)) + step(r, .5) * ray(a, -age * .0095, .05 / max(r, .08)));
      } else if (kind == 4.) light *= .35 + .9 * step(fract(a * floor(wide * 1.1) + clock * .35), .58);
      else if (kind == 5.) { float burnt = smoothstep(1., .35, r + (cloud - .5) * .8); dark = vec4(mix(vec3(.018, .014, .012), vec3(.07, .06, .055), fine), burnt * .86); light = tone * smoothstep(.56, .62, fine) * burnt * .55; }
      else if (kind == 6.) { float root = abs(texture2D(tNoise, vec2(a * 3., r * .22)).r - .5); dark = vec4(.05, .034, .018, smoothstep(.05, .02, root) * (1. - r * .6) * step(r, age / 8.)); }
      else if (kind == 7.) { vec2 q = abs(mat2(.707, .707, -.707, .707) * vAt); float cross = step(min(q.x, q.y), .11 + fine * .05) * step(max(q.x, q.y), .9); dark = vec4(.34, .03, .02, cross * .9); light = vec3(0.); }
      else if (kind == 8.) { float line = abs(r - (.12 + age * .84)) * wide; light = tone * smoothstep(.42, .05, line) * (.45 + .9 * cloud); }
      gl_FragColor = vec4((light * (1. - dark.a * .6) + dark.rgb * dark.a) * part, dark.a * part);
    }`;
  const colourOf = tone => new THREE.Color(...tone), noise = () => ({ value: War3.noise });
  /** Light adds to the picture, and what is dark covers it. */
  const glow = (vertexShader, fragmentShader, uniforms) => new THREE.ShaderMaterial({ vertexShader, fragmentShader, uniforms, transparent: true, depthWrite: false, premultipliedAlpha: true, side: THREE.DoubleSide, polygonOffset: true, polygonOffsetFactor: -3, polygonOffsetUnits: -6 });

  /** A round sign that lies on the land, over hills too, and on the sea. */
  class Aura {
    constructor(scene, land) {
      this.land = land; this.uniforms = { tone: { value: null }, kind: { value: 0 }, part: { value: 0 }, age: { value: 0 }, clock: { value: 0 }, wide: { value: 1 }, tNoise: noise() };
      this.mesh = new THREE.Mesh(new THREE.BufferGeometry(), glow(FLAT, PAINT, this.uniforms)); this.mesh.frustumCulled = false; this.mesh.renderOrder = 2; scene.add(this.mesh);
    }
    /** {@code r} is in tiles. The form is new only if the place is. */
    set({ x, y, r, kind = "RING", tone = [1, 1, 1], part = 1, age = 0 }, now) {
      const { uniforms: u } = this, sign = `${x.toFixed(2)} ${y.toFixed(2)} ${r.toFixed(2)}`; u.tone.value = colourOf(tone); u.kind.value = KINDS.indexOf(kind); u.part.value = part; u.age.value = age; u.clock.value = now / 1000; u.wide.value = Math.max(.1, r * UNIT);
      if (sign !== this.sign) { this.sign = sign; this.lay(...this.land.toUnits(x, y), Math.max(.1, r * UNIT)); }
    }
    lay(cx, cy, wide) {
      const rings = Math.max(5, Math.ceil(wide / STEP)), g = this.mesh.geometry, isSame = this.rings === rings;
      if (!isSame) this.mould(rings);
      const { position, aAt } = g.attributes;
      for (let j = 0, i = 0; j <= rings; j++) for (let k = 0; k <= SIDES; k++, i++) { const u = aAt.getX(i) * wide, v = aAt.getY(i) * wide; position.setXYZ(i, cx + u, Math.max(this.land.height(cx + u, cy + v), SEA) + LIFT, cy + v); }
      position.needsUpdate = true;
    }
    mould(rings) {
      const at = [], ids = [], row = SIDES + 1, { geometry: g } = this.mesh; this.rings = rings; g.dispose();
      for (let j = 0; j <= rings; j++) for (let k = 0; k <= SIDES; k++) { const a = k / SIDES * Math.PI * 2; at.push(Math.cos(a) * j / rings, Math.sin(a) * j / rings); }
      for (let j = 0; j < rings; j++) for (let k = 0; k < SIDES; k++) { const i = j * row + k; ids.push(i, i + 1, i + row, i + 1, i + row + 1, i + row); }
      g.setAttribute("aAt", new THREE.Float32BufferAttribute(at, 2)); g.setAttribute("position", new THREE.Float32BufferAttribute(new Float32Array(at.length / 2 * 3), 3)); g.setIndex(ids);
    }
    end() { this.mesh.removeFromParent(); this.mesh.geometry.dispose(); this.mesh.material.dispose(); }
  }

  const ROUND = "varying vec3 vSide, vEye; varying float vHigh; varying vec3 vSpot; void main() { vec4 spot = modelMatrix * vec4(position, 1.); vHigh = position.y; vSpot = position; vSide = normalize(mat3(modelMatrix) * normal); vEye = normalize(cameraPosition - spot.xyz); gl_Position = projectionMatrix * viewMatrix * spot; }";
  /** A pillar is bright in the middle and goes out at its top. A dome is bright at its edge, and light runs up on it. */
  const SHINE = `
    varying vec3 vSide, vEye, vSpot; varying float vHigh; uniform vec3 tone; uniform float part, clock, isDome; uniform sampler2D tNoise;
    void main() {
      float face = abs(dot(normalize(vSide), normalize(vEye))), light;
      if (isDome > .5) { float a = atan(vSpot.z, vSpot.x) / 6.28318, wave = texture2D(tNoise, vec2(a * 2., vHigh * .35 - clock * .03)).r; light = pow(1. - face, 3.) * .55 + smoothstep(.56, .7, wave) * .09 * (1. - vHigh) + .018; }
      else light = face * face * (1. - vHigh) * (1. - vHigh) * smoothstep(0., .1, vHigh) * (.75 + .25 * texture2D(tNoise, vec2(vSpot.x * .3, vHigh * .6 - clock * .2)).r);
      gl_FragColor = vec4(tone * light * part, 0.);
    }`;
  /** A pillar of light or a dome. */
  class Beam {
    constructor(scene, land, isDome) {
      this.land = land; this.uniforms = { tone: { value: null }, part: { value: 0 }, clock: { value: 0 }, isDome: { value: isDome ? 1 : 0 }, tNoise: noise() };
      const form = isDome ? new THREE.SphereGeometry(1, 48, 16, 0, Math.PI * 2, 0, Math.PI / 2) : new THREE.CylinderGeometry(1.25, 1, 1, 20, 1, true).translate(0, .5, 0);
      this.mesh = new THREE.Mesh(form, glow(ROUND, SHINE, this.uniforms)); this.mesh.frustumCulled = false; this.mesh.renderOrder = 6; scene.add(this.mesh);
    }
    /** {@code r} is in tiles, and {@code high} and {@code up} are in units of the field. */
    set({ x, y, r, high, up = 0, tone = [1, 1, 1], part = 1 }, now) {
      const { uniforms: u, mesh } = this, [a, b] = this.land.toUnits(x, y); u.tone.value = colourOf(tone); u.part.value = part; u.clock.value = now / 1000;
      mesh.scale.set(r * UNIT, high, r * UNIT); mesh.position.set(a, this.land.height(a, b) + up, b);
    }
    end() { this.mesh.removeFromParent(); this.mesh.geometry.dispose(); this.mesh.material.dispose(); }
  }
  Object.assign(Town3, { Aura, Beam });
}
