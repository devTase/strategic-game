"use strict";
/* The light of a battle in 3D: a sky with clouds, one low sun with shadows, and the haze that hides the edge of the land. */
{
  const LOOK = {
    SPRING: { top: "#5d7c96", low: "#b9c3c4", cloud: "#dfe1de", sun: "#ffe9cc", power: 3.1, high: .62, haze: .00033 }, SUMMER: { top: "#5b7d9e", low: "#c5c6bb", cloud: "#e8e4d8", sun: "#ffe2b8", power: 3.5, high: .7, haze: .00028 },
    AUTUMN: { top: "#66757f", low: "#bdb8a8", cloud: "#cfc9bb", sun: "#ffd7a4", power: 2.9, high: .44, haze: .0004 }, WINTER: { top: "#7c8a95", low: "#c3cacf", cloud: "#dadfe2", sun: "#ffeedd", power: 2.3, high: .42, haze: .00048 }
  };
  /** The night of the red moon: its light is the sun of this picture. */
  const MOON = { sun: "#ff7f5e", power: .62, fill: "#a04a4a", haze: "#3a181a", around: .5 };
  const SHADOWS = 4096;

  class Sky {
    constructor(scene, renderer, season, from = [-.55, LOOK[season].high, .62]) {
      const look = LOOK[season], low = new THREE.Color(look.low), toSun = new THREE.Vector3(...from).normalize(); Object.assign(this, { scene, toSun, clock: { value: 0 }, night: { value: 0 } });
      this.dome = new THREE.Mesh(new THREE.SphereGeometry(5000, 48, 24), this.paint(look, toSun)); this.dome.frustumCulled = false;
      scene.fog = new THREE.FogExp2(low, look.haze);
      const small = new THREE.Scene(); small.add(this.dome); const maker = new THREE.PMREMGenerator(renderer); this.around = maker.fromScene(small, 0, 1, 9000); maker.dispose(); scene.environment = this.around.texture; scene.environmentIntensity = .62;
      this.sun = new THREE.DirectionalLight(look.sun, look.power); this.sun.castShadow = true; this.sun.shadow.mapSize.set(SHADOWS, SHADOWS); this.sun.shadow.bias = -.0006; this.sun.shadow.normalBias = .35;
      this.fill = new THREE.HemisphereLight(look.low, season === "WINTER" ? "#8f979c" : "#4b4634", .55); scene.add(this.dome, this.sun, this.sun.target, this.fill);
      this.day = { sun: this.sun.color.clone(), power: look.power, fill: this.fill.color.clone(), haze: low.clone(), around: scene.environmentIntensity };
    }
    /** From the day (0) to the night of the red moon (1). */
    dim(night) {
      if (night === this.night.value) return; this.night.value = night; const { day, sun, fill, scene } = this, between = (a, b) => a + (b - a) * night;
      for (const [light, from, to] of [[sun.color, day.sun, MOON.sun], [fill.color, day.fill, MOON.fill], [scene.fog.color, day.haze, MOON.haze]]) light.copy(from).lerp(new THREE.Color(to), night);
      sun.intensity = day.power * between(1, MOON.power); scene.environmentIntensity = day.around * between(1, MOON.around);
    }
    paint(look, toSun) {
      return new THREE.ShaderMaterial({
        side: THREE.BackSide, depthWrite: false, fog: false, uniforms: { top: { value: new THREE.Color(look.top) }, low: { value: new THREE.Color(look.low) }, cloud: { value: new THREE.Color(look.cloud) }, glow: { value: new THREE.Color(look.sun) }, toSun: { value: toSun }, tNoise: { value: War3.noise }, clock: this.clock, night: this.night },
        vertexShader: "varying vec3 vWay; void main() { vWay = normalize(position); gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.); gl_Position.z = gl_Position.w * .99999; }",
        fragmentShader: `varying vec3 vWay; uniform vec3 top, low, cloud, glow, toSun; uniform sampler2D tNoise; uniform float clock, night;
          void main() {
            vec3 way = normalize(vWay); float up = max(0., way.y), sun = max(0., dot(way, toSun)); vec3 c = mix(low, top, pow(up, .55)); vec2 at = way.xz / (up + .16) * .085 + clock * .0006;
            float a = texture2D(tNoise, at).r * .55 + texture2D(tNoise, at * 2.7 + .2).r * .3 + texture2D(tNoise, at * 7.1).r * .15, b = texture2D(tNoise, at + toSun.xz * .012).r * .55 + texture2D(tNoise, (at + toSun.xz * .012) * 2.7 + .2).r * .3 + .075;
            float thick = smoothstep(.4, .66, a) * smoothstep(0., .16, up); c = mix(c, cloud * (.78 + clamp((a - b) * -1.6, -.3, .3)), thick * .9);
            c += glow * (pow(sun, 260.) * .7 + pow(sun, 9.) * .16) * (1. - thick * .6); c = mix(c, vec3(.16, .035, .04) * (.35 + dot(c, vec3(.33))) + vec3(1.2, .3, .2) * smoothstep(.9988, .9994, sun), night); gl_FragColor = vec4(c, 1.);
            #include <tonemapping_fragment>
            #include <colorspace_fragment>
          }` });
    }
    /** The shadows are sharp where the player looks. */
    advance(seconds, target, size) {
      this.clock.value += seconds; const { sun } = this, { camera } = sun.shadow, step = size * 2 / SHADOWS * 8, x = Math.round(target.x / step) * step, z = Math.round(target.z / step) * step;
      sun.target.position.set(x, target.y, z); sun.position.copy(sun.target.position).addScaledVector(this.toSun, 900);
      if (this.size !== size) { this.size = size; Object.assign(camera, { left: -size, right: size, top: size, bottom: -size, near: 100, far: 2400 }); camera.updateProjectionMatrix(); }
    }
    end() { this.scene.remove(this.dome, this.sun, this.sun.target, this.fill); this.dome.geometry.dispose(); this.dome.material.dispose(); this.sun.shadow.dispose(); this.around.dispose(); }
  }
  War3.Sky = Sky;
}
