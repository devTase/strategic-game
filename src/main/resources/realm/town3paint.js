"use strict";
/* The paint of the town in 3D: all walls and roofs are one picture with layers, so one building is one drawing. The veil hides the land that nobody knows. */
{
  let skins = null, bumps = null;
  /** How dark the night of the red moon is now. All windows look at it. */
  const night = { value: 0 };

  /** Cuts a picture with all layers below each other into the layers. */
  async function layersOf(name, isColour) {
    const image = await new THREE.ImageLoader().loadAsync(`war3/${name}.webp`), size = image.width, depth = image.height / size, canvas = document.createElement("canvas"); canvas.width = canvas.height = size;
    const g = canvas.getContext("2d", { willReadFrequently: true }), data = new Uint8Array(size * size * 4 * depth);
    for (let i = 0; i < depth; i++) { g.drawImage(image, 0, -i * size); data.set(g.getImageData(0, 0, size, size).data, i * size * size * 4); }
    const texture = new THREE.DataArrayTexture(data, size, size, depth); texture.wrapS = texture.wrapT = THREE.RepeatWrapping; texture.magFilter = THREE.LinearFilter; texture.minFilter = THREE.LinearMipmapLinearFilter;
    texture.generateMipmaps = true; texture.anisotropy = 8; if (isColour) texture.colorSpace = THREE.SRGBColorSpace; texture.needsUpdate = true; return texture;
  }
  async function loadPaint() { [skins, bumps] = await Promise.all([layersOf("town", true), layersOf("town-normal", false)]); }

  // --- Buildings

  /** The second number of {@code aSkin} is 0 for the picture, 1 for cloth of the town, 2 for plain cloth, 3 for a window with a fire behind it and 4 for a smooth thing. {@code iState}: how much is built (in units of height), the snow, the damage, and a number for small differences. {@code iCloth} is the colour of the town. */
  const HEAD = "attribute vec2 aSkin; attribute vec3 aTint; attribute vec4 iState; attribute vec3 iCloth; varying vec2 vSkinUv; flat varying vec2 vSkin; varying vec3 vTint; flat varying vec4 vState; flat varying vec3 vCloth; varying vec3 vSpot;";
  const PAINT = `
    precision highp sampler2DArray; uniform sampler2DArray skins, bumps; uniform sampler2D tNoise; uniform float white, night;
    varying vec2 vSkinUv; flat varying vec2 vSkin; varying vec3 vTint; flat varying vec4 vState; flat varying vec3 vCloth; varying vec3 vSpot; float rough; bool isPane() { return abs(vSkin.y - 3.) < .5; }
    vec3 wallOf(vec3 up) {
      float cloth = clamp(vSkin.y, 0., 1.);
      if (vSpot.y > vState.x) discard;
      vec3 c = texture(skins, vec3(vSkinUv, vSkin.x)).rgb; if (vSkin.y < -.5) c = vec3(dot(c, vec3(.3, .6, .1))) * 2.2; c *= vTint; float a = texture2D(tNoise, vSpot.xz / 31. + vSpot.y / 23. + vState.w).r, b = texture2D(tNoise, vSpot.zx / 7. + vSpot.y / 9.).r; rough = .93;
      c *= .74 + .5 * a; if (vSkin.y > .5) { float weave = texture2D(tNoise, vSkinUv * 6.).r; c = isPane() ? vec3(.012, .01, .009) : (vSkin.y > 3.5 ? vec3(.56, .53, .47) : vSkin.y > 1.5 ? vec3(.5, .44, .34) * 1.6 : vCloth) * vTint * (.42 + .3 * b + .16 * weave); rough = 1.; }
      /* Green and damp near the ground and on old roofs, and black where fire was. */
      c = mix(c, c * vec3(.62, .74, .5), smoothstep(.55, .85, b * .5 + a * .6) * .5 * (1. - cloth)); c = mix(c, vec3(.012), vState.z * smoothstep(.75 - vState.z * .5, .95, a * .7 + b * .5));
      float snow = white * smoothstep(.45, .7, up.y + (b - .5) * .3) * (1. - cloth * .5); c = mix(c, vec3(.66, .69, .74) * (.85 + .2 * b), snow * .94); return c;
    }`;
  const BUMP = `{
      vec3 p = -vViewPosition, dx = dFdx(p), dy = dFdy(p); vec2 ux = dFdx(vSkinUv), uy = dFdy(vSkinUv); float det = ux.x * uy.y - uy.x * ux.y;
      vec3 t = (dx * uy.y - dy * ux.y) * sign(det), s = (dy * ux.x - dx * uy.x) * sign(det); vec3 bump = texture(bumps, vec3(vSkinUv, vSkin.x)).xyz * 2. - 1.;
      if (abs(det) > 1e-12 && vSkin.y < .5) normal = normalize(normal * max(.3, bump.z) + normalize(t) * bump.x * 1.15 + normalize(s) * bump.y * 1.15);
    }`;

  function masonry(isSnowy) {
    const material = new THREE.MeshStandardMaterial({ shadowSide: THREE.DoubleSide, roughness: 1, metalness: 0, envMapIntensity: .75 });
    material.onBeforeCompile = shader => {
      Object.assign(shader.uniforms, { skins: { value: skins }, bumps: { value: bumps }, tNoise: { value: War3.noise }, white: { value: isSnowy ? 1 : 0 }, night });
      shader.vertexShader = `${HEAD}\n${shader.vertexShader}`.replace("#include <begin_vertex>", "#include <begin_vertex>\nvSkinUv = uv; vSkin = aSkin; vTint = aTint; vState = iState; vCloth = iCloth; vSpot = position;");
      shader.fragmentShader = `${PAINT}\n${shader.fragmentShader}`.replace("#include <color_fragment>", "diffuseColor.rgb = wallOf(normalize((vec4(normalize(vNormal), 0.) * viewMatrix).xyz));").replace("#include <roughnessmap_fragment>", "float roughnessFactor = rough;").replace("#include <normal_fragment_maps>", BUMP).replace("#include <emissivemap_fragment>", "if (isPane()) totalEmissiveRadiance += vec3(2.1, .78, .2) * night * (.7 + .3 * vState.w);");
    };
    material.customProgramCacheKey = () => "masonry"; return material;
  }
  /** The shadow of a building that is not complete ends where the building ends. */
  function masonryShadow() {
    const material = new THREE.MeshDepthMaterial({ depthPacking: THREE.RGBADepthPacking });
    material.onBeforeCompile = shader => {
      shader.vertexShader = `attribute vec4 iState; varying vec2 vRise;\n${shader.vertexShader}`.replace("#include <begin_vertex>", "#include <begin_vertex>\nvRise = vec2(position.y, iState.x);");
      shader.fragmentShader = `varying vec2 vRise;\n${shader.fragmentShader}`.replace("void main() {", "void main() {\nif (vRise.x > vRise.y) discard;");
    };
    material.customProgramCacheKey = () => "masonryShadow"; return material;
  }

  // --- The veil

  /** The same veil lies over everything: land that nobody knows is hidden, and land that nobody sees now is darker. */
  function veil(material, about) {
    if (material.isVeiled) return; material.isVeiled = true;
    const before = material.onBeforeCompile, key = material.customProgramCacheKey.call(material);
    material.onBeforeCompile = (shader, renderer) => {
      before.call(material, shader, renderer); Object.assign(shader.uniforms, about);
      shader.fragmentShader = `uniform sampler2D tVeil, tMist; uniform vec2 veilWide; uniform float mistClock;\n${shader.fragmentShader}`.replace("#include <fog_fragment>", `#include <fog_fragment>
        { vec3 spot = cameraPosition - vViewPosition * mat3(viewMatrix); vec2 at = spot.xz / veilWide, seen = at.x < 0. || at.y < 0. || at.x > 1. || at.y > 1. ? vec2(0.) : texture2D(tVeil, at).rg;
          float cloud = texture2D(tMist, spot.xz / 260. + mistClock * .004).r * .6 + texture2D(tMist, spot.zx / 90. - mistClock * .006).r * .4; seen.r = smoothstep(.25, .8, seen.r + (cloud - .5) * .35);
          vec3 c = gl_FragColor.rgb; c = mix(vec3(dot(c, vec3(.3, .5, .2))) * vec3(.48, .52, .56), c, .36 + .64 * smoothstep(.1, .9, seen.g)); 
          vec3 mist = vec3(.085, .095, .105) + cloud * .07;
          #ifdef USE_FOG
            mist = mix(mist, fogColor * .8, smoothstep(.1, .75, fogFactor));
          #endif
          gl_FragColor.rgb = mix(mist, c, seen.r); }`);
    };
    material.customProgramCacheKey = () => `veil ${key}`; material.needsUpdate = true;
  }
  Object.assign(Town3, { night, loadPaint, masonry, masonryShadow, veil });
}
