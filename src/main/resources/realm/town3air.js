"use strict";
/* The air above the town in 3D: the smoke of the fires, the flames of a house that burns, and dust. The graphics card moves all of it. */
{
  const PUFFS = 32, FLAMES = 12, WIND = [1, .32], ROOM = 64, DUST = 900, GLOW = 4;
  const MOVE = `
    attribute vec4 iSpot; attribute vec4 iPuff; attribute vec4 iWay; uniform float clock, night; uniform vec2 wind; varying vec2 vAt; varying vec4 vAir; varying float vSeed; varying vec3 vTone;
    void main() {
      bool isFire = iPuff.y > .5 && iPuff.y < 1.5, isSpark = iPuff.y > 4.5, isGlow = iPuff.y > 3.5 && !isSpark, isBreath = iPuff.y > 2.5 && iPuff.y < 3.5, isDust = iPuff.y > 1.5; float life = isFire ? .9 : isBreath ? 1.15 : isDust ? 1.7 : 11., t = isDust ? clamp((clock - iPuff.x) / life, 0., 1.) : fract(clock / life + iPuff.x), seed = iPuff.z, age = t * life, big = iSpot.w;
      /* Hot air goes up fast, and then the wind takes it. */
      float rise = isFire ? t * 3.4 * big : big * (2.2 * (1. - exp(-age * .5)) + age * 1.65 - .25), drift = isFire ? t * .5 : .075 * age * age + age * .2;
      if (isDust) { rise = big * (.25 + t * .8); drift = age * .5; }
      /* Fire from a mouth is fast first, and then it rolls over the land and goes up. */
      if (isBreath) { rise = big * t * t * 1.3; drift = age * .3; }
      if (isSpark) { rise = 0.; drift = age * .15; vTone = mod(floor(vec3(iWay.w / 4096., iWay.w / 64., iWay.w)), 64.) / 63.; }
      vec3 p = iSpot.xyz + iWay.xyz * (1. - pow(1. - t, 2.6)) + vec3(0., rise, 0.) + vec3(wind.x, 0., wind.y) * drift * (.75 + .5 * seed);
      p.xz += vec2(sin(clock * .7 + seed * 20. + t * 5.), cos(clock * .6 + seed * 31. + t * 4.)) * (isFire ? .25 : isBreath ? t * big * .35 : .14 + t * 1.1);
      float size = isFire ? big * (1.25 - t * .95) : isBreath ? big * (.16 + 1.15 * pow(t, .7)) : isDust ? big * (.35 + t * 1.5) : big * (.62 + 5.4 * pow(t, .8)); float turn = seed * 6.3 + t * (seed - .5) * 3.; vec2 c = position.xy; c = vec2(cos(turn) * c.x - sin(turn) * c.y, sin(turn) * c.x + cos(turn) * c.y);
      /* The light of a fire in the night stays at its house, and it is never still. */
      if (isGlow) { p = iSpot.xyz; size = big; c = position.xy; }
      if (isSpark) size = big * (1. - t * .6);
      vec4 view = viewMatrix * vec4(p, 1.); view.xy += c * size; gl_Position = projectionMatrix * view;
      /* A flame stands on the roof and not in it, so its depth is a little nearer. */
      if (isFire || isGlow) { view.z += big * (isGlow ? .55 : 1.6); vec4 near = projectionMatrix * view; gl_Position.z = near.z / near.w * gl_Position.w; }
      vAt = position.xy; vSeed = seed;
      float thick = isSpark ? step(iPuff.x, clock) * sin(t * 3.14159) : isGlow ? night * (.62 + .05 * sin(clock * 6. + seed * 40.) + .04 * sin(clock * 17. + seed * 90.)) : isFire ? smoothstep(0., .15, t) * (1. - t) : isBreath ? step(iPuff.x, clock) * smoothstep(0., .03, t) * pow(1. - t, .8) * .8 : isDust ? step(iPuff.x, clock) * (1. - t) * (1. - t) * .42 : smoothstep(0., .008, t) * pow(1. - t, 1.5) * .4; vAir = vec4(iPuff.y, t, thick * iPuff.w, c.y);
    }`;
  const PAINT = `
    varying vec2 vAt; varying vec4 vAir; varying float vSeed; varying vec3 vTone; uniform sampler2D tNoise; uniform vec3 light, shade; uniform float night;
    void main() {
      float r = length(vAt); if (r > 1.) discard; float a = texture2D(tNoise, vAt * .21 + vSeed * 3. + vAir.y * .12).r, b = texture2D(tNoise, vAt * .55 - vSeed * 5. - vAir.y * .2).r, body = smoothstep(1., .15, r + (a * .6 + b * .4 - .5) * 1.1);
      if (vAir.x > 4.5) { float near = 1. - r; gl_FragColor = vec4(vTone * 1.6 + near * near * .8, near * near * vAir.z); }
      else if (vAir.x > 3.5) { float near = 1. - r; gl_FragColor = vec4(1.5, .52, .13, near * near * vAir.z); }
      else if (vAir.x > 2.5) {
        /* White in the throat, then orange, and dark smoke at the end. */
        float cold = vAir.y + r * .25 + (a - .5) * .5; vec3 fire = mix(vec3(3.2, 2.3, 1.1), vec3(2.3, .72, .1), smoothstep(.05, .4, cold)); fire = mix(fire, vec3(.75, .12, .02), smoothstep(.4, .72, cold));
        gl_FragColor = vec4(mix(fire, vec3(.05, .042, .038), smoothstep(.68, .95, cold)), body * vAir.z);
      }
      else if (vAir.x > 1.5) gl_FragColor = vec4(mix(vec3(.3, .24, .17), vec3(.5, .42, .31), a) * mix(vec3(1.), vec3(.42, .16, .15), night), body * vAir.z);
      else if (vAir.x > .5) { vec3 fire = mix(vec3(1., .78, .3), vec3(.85, .2, .03), smoothstep(.1, .8, vAir.y + r * .4)); gl_FragColor = vec4(fire * 1.5, body * vAir.z * .9); }
      else { vec3 c = mix(shade, light, smoothstep(-.7, .8, vAir.w + (a - .5) * .9)); gl_FragColor = vec4(c * mix(vec3(1.), vec3(.36, .14, .14), night), body * vAir.z); }
      if (gl_FragColor.a < .004) discard;
    }`;

  /** Many soft spots that one drawing shows. */
  class Cloud {
    constructor(scene, uniforms, room) {
      const plane = new THREE.PlaneGeometry(2, 2), g = this.geometry = new THREE.InstancedBufferGeometry(); g.setIndex(plane.index); g.setAttribute("position", plane.attributes.position); g.instanceCount = 0;
      this.mesh = new THREE.Mesh(g, new THREE.ShaderMaterial({ uniforms, vertexShader: MOVE, fragmentShader: PAINT, transparent: true, depthWrite: false })); this.mesh.frustumCulled = false; this.mesh.renderOrder = 5; scene.add(this.mesh); this.grow(room);
    }
    grow(room) {
      this.room = room; this.geometry.dispose();
      [this.spot, this.puff, this.way] = ["iSpot", "iPuff", "iWay"].map(name => { const part = new THREE.InstancedBufferAttribute(new Float32Array(room * 4), 4); this.geometry.setAttribute(name, part); return part; });
    }
    send(count) { this.geometry.instanceCount = count; this.mesh.visible = count > 0; this.spot.needsUpdate = this.puff.needsUpdate = this.way.needsUpdate = true; }
    end() { this.mesh.removeFromParent(); this.geometry.dispose(); this.mesh.material.dispose(); }
  }

  class Air {
    constructor(scene) {
      const colour = (...c) => ({ value: new THREE.Color(...c) });
      this.uniforms = { clock: { value: 0 }, night: Town3.night, wind: { value: new THREE.Vector2(...WIND) }, tNoise: { value: War3.noise }, light: colour(.6, .585, .56), shade: colour(.33, .322, .31) };
      this.smoke = new Cloud(scene, this.uniforms, ROOM); this.dust = new Cloud(scene, this.uniforms, DUST); this.next = 0;
      for (let i = 0; i < DUST; i++) this.dust.puff.setXYZW(i, 1e6, 2, 0, 1); this.dust.send(DUST);
    }
    /** All places with smoke and fire. Who is on fire has both, and kind 4 is the light of a house in the night. */
    set(vents) {
      const list = vents.flatMap(v => v.kind === GLOW ? [[v, GLOW, 1, 1]] : v.kind ? [[v, 1, FLAMES, 1], [v, 0, PUFFS, 1.5]] : [[v, 0, PUFFS, 1]]), count = list.reduce((sum, l) => sum + l[2], 0), { smoke } = this; if (count > smoke.room) smoke.grow(count * 2); let i = 0;
      for (const [v, kind, many, thick] of list) for (let k = 0; k < many; k++, i++) { smoke.spot.setXYZW(i, v.x, v.y, v.z, v.size); smoke.puff.setXYZW(i, k / many + v.seed, kind, (k * .618 + v.seed) % 1, thick); }
      smoke.send(count);
    }
    /** Dust below feet, hooves, wheels and hammers. The oldest one makes room. */
    kick(x, y, z, size = 1) {
      this.throw([x, y, z, size], 2, [0, 0, 0], Math.min(1, .5 + size * .25));
    }
    /** One flame from the mouth of a monster. {@code go} is its way, and no two go the same one. */
    blow([x, y, z], go, size) { const wide = size * .5, off = () => (Math.random() - .5) * wide; this.throw([x, y, z, size * .8], 3, [go[0] * (.8 + Math.random() * .3) + off(), go[1] + off() * .5, go[2] * (.8 + Math.random() * .3) + off()], 1); }
    /** A small light in a colour. Each part of {@code tone} is from 0 to 1. */
    spark(spot, go, size, tone) { this.throw([...spot, size], 5, go, 1, tone.reduce((sum, c) => sum * 64 + Math.round(Math.max(0, Math.min(1, c)) * 63), 0)); }
    throw(spot, kind, way, thick, tone = 0) {
      const { dust } = this, i = this.next; this.next = (i + 1) % DUST;
      dust.spot.setXYZW(i, ...spot); dust.way.setXYZW(i, ...way, tone); dust.puff.setXYZW(i, this.uniforms.clock.value, kind, Math.random(), thick); dust.send(DUST);
    }
    advance(seconds) { this.uniforms.clock.value += seconds; }
    end() { this.smoke.end(); this.dust.end(); }
  }
  Town3.Air = Air;
}
