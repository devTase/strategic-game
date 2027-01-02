"use strict";
/* The paint of the soldiers in 3D. The graphics card moves their bones from a film of all clips, and paints mail, iron, wool, wood and shields without pictures. */
{
  const MOVE = `
    attribute vec4 aJoint; attribute vec4 aWeight; attribute vec4 aLook; attribute vec4 iPlace; attribute vec4 iFilm; attribute vec4 iTeam;
    uniform sampler2D film;
    mat4 boneOf(float joint, float row) {
      ivec2 at = ivec2(int(joint) * 3, int(row)); vec4 a = texelFetch(film, at, 0), b = texelFetch(film, at + ivec2(1, 0), 0), c = texelFetch(film, at + ivec2(2, 0), 0);
      return mat4(a.x, b.x, c.x, 0., a.y, b.y, c.y, 0., a.z, b.z, c.z, 0., a.w, b.w, c.w, 1.);
    }
    mat4 poseOf(float row) {
      #ifdef FAR
        return boneOf(aJoint.x, row);
      #else
        return boneOf(aJoint.x, row) * aWeight.x + boneOf(aJoint.y, row) * aWeight.y + boneOf(aJoint.z, row) * aWeight.z + boneOf(aJoint.w, row) * aWeight.w;
      #endif
    }
    mat4 bodyOf() {
      #ifdef FAR
        return poseOf(iFilm.z < .5 ? iFilm.x : iFilm.y);
      #else
        return poseOf(iFilm.x) * (1. - iFilm.z) + poseOf(iFilm.y) * iFilm.z;
      #endif
    }
    /* A soldier without this part has all its points at one place, so nothing is painted. */
    bool isThere() { return aLook.y < .5 || mod(floor(floor(iTeam.w) / exp2(aLook.y)), 2.) > .5; }
    vec3 turned(vec3 v) { float s = sin(iPlace.w), c = cos(iPlace.w); return vec3(c * v.x + s * v.z, v.y, c * v.z - s * v.x); }
  `;
  const PLACE = `mat4 body = bodyOf(); vec3 transformed = isThere() ? turned((body * vec4(position, 1.)).xyz * iFilm.w) + iPlace.xyz : vec3(0., -9999., 0.);`;

  /** The number of each material is the same as in `tools/war3/shape.mjs`, and the bits of what somebody wears as in `WEAR` of `war3army.js`. */
  const PAINT = `
    const int SKIN = 0, HAIR = 1, WOOL = 2, TEAM = 3, MAIL = 4, IRON = 5, LEATHER = 6, WOOD = 7, SHIELD = 8, COAT = 9, HORN = 10, CHEST = 12, GLOW = 13, FUR = 14, SCALE = 15, ROCK = 16, PLAIN = 17, EMBER = 18, LAVA = 19, HIDE = 20; const float WEARS_MAIL = 256., IS_DEAD = 512.;
    flat varying vec3 vLook; varying vec2 vForm; varying vec3 vRest; varying vec3 vShade; flat varying vec3 vTeam; flat varying float vSeed;
    uniform sampler2D noise;
    bool has(float part) { return mod(floor(vLook.z / part), 2.) > .5; }
    float rough, metal; float hash(float x) { return fract(sin(x * 127.1 + 3.7) * 43758.5453); }
    vec3 one(float seed, vec3 a, vec3 b, vec3 c, vec3 d) { return seed < .3 ? a : seed < .55 ? b : seed < .8 ? c : d; }
    vec3 wool(float seed) { return one(seed, vec3(.115, .078, .047), vec3(.17, .145, .105), vec3(.085, .088, .07), vec3(.13, .07, .04)); }
    /* Rings of iron. From far away they are only a dark grey. */
    vec3 mail(vec2 at, float near) { at *= 95.; at.x += step(1., mod(at.y, 2.)) * .5; float ring = length(fract(at) - .5); return vec3(.125, .128, .132) * mix(.8, smoothstep(.1, .34, ring) * smoothstep(.56, .42, ring) * 1.25 + .2, near); }
    vec3 shieldOf(vec2 at, float seed, vec3 team, float dirt) {
      float a = atan(at.y, at.x), r = length(at), k = hash(seed * 5.); vec3 light = vec3(.5, .44, .33), dark = vec3(.05, .042, .035); float on;
      if (k < .3) on = step(0., at.x * at.y); else if (k < .5) on = step(.5, fract(a / 6.2832 * 4. + r * .55)); else if (k < .7) on = step(abs(at.x), .16) + step(abs(at.y), .16); else if (k < .85) on = step(.62, r) * step(r, .84); else on = 0.;
      vec3 paint = mix(team, hash(seed * 9.) < .7 ? light : dark, clamp(on, 0., 1.)), boards = vec3(.2, .135, .078);
      float plank = smoothstep(.0, .05, abs(fract(at.x * 3.5) - .5) * 2. - .02); return mix(boards, paint, smoothstep(.26, .5, dirt + .12)) * (.62 + .38 * plank);
    }
    /* Animals and monsters: fur, scales, rock, smooth things such as horns, and embers. Their colours are in the model. */
    vec2 slant(vec3 p) { return vec2(p.x * .8 + p.z * .9, p.y * .9 + p.x * .45 - p.z * .35); }
    vec3 wildOf(int mat, vec2 at, vec3 paint, float fine, float wide, float near) {
      if (mat == EMBER) return paint * 2.6;
      if (mat == HIDE) { rough = .62; return paint * (.62 + .76 * mix(wide, fine, .5 * near)); }
      if (mat == LAVA) { rough = .9; float vein = abs(texture2D(noise, at * .55 + .3).r - .5);
        float heat = smoothstep(.45, .62, texture2D(noise, at * .31 + .7).r); return mix(vec3(3.2, .62, .05) * (.25 + heat), paint * (.5 + .8 * fine), smoothstep(.002, .016 + .008 * heat, vein)); }
      if (mat == PLAIN) { rough = .42; return paint * (.8 + .4 * wide); }
      if (mat == ROCK) { rough = .95; float crack = smoothstep(.02, .1, abs(texture2D(noise, at * .9 + .3).r - .5)); return paint * (.45 + .55 * crack) * (.6 + .8 * fine); }
      if (mat == SCALE) { rough = .68;
        vec2 cell = at * vec2(26., 34.); cell.x += step(1., mod(cell.y, 2.)) * .5; float gap = length((fract(cell) - .5) * vec2(1., .9)); return paint * mix(.85, 1.15 - .75 * smoothstep(.28, .56, gap), near) * (.75 + .5 * wide); }
      rough = .88; float hair = texture2D(noise, at * vec2(34., 9.)).r; return paint * mix(1., .45 + 1.1 * hair, near * .8) * (.7 + .6 * wide);
    }
    /* Small hills and folds of the skin, from the same soft spots. */
    vec3 bumped(vec3 n, vec3 eye) {
      int mat = int(vLook.x + .5); if (mat < FUR || mat == PLAIN || mat == EMBER) return n; vec2 at = slant(vRest); bool isRock = mat == ROCK || mat == LAVA, isFur = mat == FUR;
      float h = texture2D(noise, at * (isRock ? vec2(2.2) : isFur ? vec2(16., 5.) : vec2(9.))).r * (isRock ? .09 : isFur ? .022 : .016);
      /* The same way as the bumps of the library: the height changes along the picture, and the normal turns against it. */
      vec3 dx = dFdx(eye), dy = dFdy(eye), a = cross(dy, n), b = cross(n, dx); float k = dot(dx, a); return normalize(abs(k) * n - sign(k) * (dFdx(h) * a + dFdy(h) * b) * .9);
    }
    vec3 paintOf(vec3 shade) {
      int mat = int(vLook.x + .5); vec2 at = abs(vRest.z) > abs(vRest.x) ? vRest.xy : vRest.zy; if (mat >= FUR) at = slant(vRest); float seed = vSeed, near = clamp(1.6 - length(fwidth(vRest)) * 420., 0., 1.);
      float fine = texture2D(noise, at * 5.3 + seed).r, wide = texture2D(noise, at * 1.1 + seed * 3.).r, mud = smoothstep(.55, .0, vRest.y + wide * .35 - .12) * .75; vec3 c; rough = .92; metal = 0.;
      bool isMail = mat == MAIL || mat == CHEST && has(WEARS_MAIL);
      if (mat == SKIN) { c = shade * vec3(.62, .5, .44); rough = .62; }
      else if (mat == HAIR) c = one(hash(seed * 3.), vec3(.05, .03, .018), vec3(.14, .075, .03), vec3(.2, .13, .06), vec3(.022, .018, .016)) * shade * (.7 + fine * .6);
      else if (isMail) { c = mail(at, near) * shade; rough = .58; metal = .7; }
      else if (mat == CHEST) c = wool(hash(seed * 7.)) * 1.25 * shade * (.75 + .5 * fine) * (.82 + .18 * smoothstep(.0, .25, abs(fract(vRest.x * 11.) - .5)));
      else if (mat == WOOL) c = wool(hash(seed * 11.)) * shade * (.75 + .5 * fine);
      else if (mat == TEAM) c = vTeam * shade * (.52 + .5 * fine) * (.75 + .35 * wide);
      else if (mat == IRON) { float worn = smoothstep(.5, .95, fine * .5 + wide * .6) * .55; c = mix(vec3(.25, .255, .26) * (.8 + .3 * wide), vec3(.1, .07, .05), worn) * shade; rough = .46 + .18 * fine; metal = .85; }
      else if (mat == LEATHER) { c = vec3(.085, .05, .028) * shade * (.7 + .7 * wide); rough = .7; }
      else if (mat == WOOD) c = vec3(.19, .125, .07) * shade * (.65 + .6 * texture2D(noise, at * vec2(9., 1.3)).r);
      else if (mat == SHIELD) { c = shieldOf(vForm, seed, vTeam, fine * .5 + wide * .5) * (.75 + .4 * wide); rough = .75; }
      else if (mat == COAT) { c = one(hash(seed * 13.), vec3(.13, .062, .03), vec3(.07, .038, .022), vec3(.36, .345, .315), vec3(.028, .023, .02)) * shade * (.8 + .35 * wide); rough = .55; }
      else if (mat == HORN) c = vec3(.05, .042, .035) * shade;
      else if (mat == GLOW) c = vec3(3.4, 1.35, .28);
      else if (mat >= FUR) c = wildOf(mat, at, shade * shade, fine, wide, near);
      else c = vec3(.42, .37, .28) * shade * (.7 + .5 * fine);
      if (mat == SKIN && has(IS_DEAD)) c = vec3(dot(c, vec3(.4))) * vec3(.95, 1.02, .9);
      #ifdef FAR
        if (mat == WOOL || mat == MAIL || mat == CHEST) c = mix(c, vTeam * 1.2, .4);
      #endif
      rough = mix(rough, .95, mud); metal *= 1. - mud; return mix(c, vec3(.075, .056, .036), mud);
    }
  `;

  /** A normal material that moves and paints a crowd. */
  function crowd(film, noise, isFar) {
    const material = new THREE.MeshStandardMaterial({ roughness: 1, metalness: 1, envMapIntensity: .85 });
    material.defines = { ...material.defines, ...(isFar ? { FAR: "" } : {}) };
    material.onBeforeCompile = shader => {
      Object.assign(shader.uniforms, { film: { value: film }, noise: { value: noise } });
      shader.vertexShader = `${MOVE} attribute vec4 aShade; flat varying vec3 vLook; varying vec2 vForm; varying vec3 vRest; varying vec3 vShade; flat varying vec3 vTeam; flat varying float vSeed;\n${shader.vertexShader}`
        .replace("#include <beginnormal_vertex>", "vec3 objectNormal = turned(mat3(bodyOf()) * normal);")
        .replace("#include <begin_vertex>", `${PLACE} vLook = vec3(aLook.x, aLook.y, floor(iTeam.w)); vForm = aLook.zw / 127.; vRest = position; vShade = aShade.rgb; vTeam = iTeam.rgb; vSeed = fract(iTeam.w);`);
      shader.fragmentShader = `${PAINT}\n${shader.fragmentShader}`
        .replace("#include <color_fragment>", "diffuseColor.rgb = paintOf(vShade);").replace("#include <normal_fragment_maps>", "normal = bumped(normal, -vViewPosition);").replace("#include <roughnessmap_fragment>", "float roughnessFactor = rough;").replace("#include <metalnessmap_fragment>", "float metalnessFactor = metal;");
    };
    material.customProgramCacheKey = () => `crowd${isFar}`;
    return material;
  }
  /** The same bodies for the map of the shadows. */
  function shadow(film) {
    const material = new THREE.MeshDepthMaterial({ depthPacking: THREE.RGBADepthPacking });
    material.defines = { FAR: "" };
    material.onBeforeCompile = shader => { shader.uniforms.film = { value: film }; shader.vertexShader = `${MOVE}\n${shader.vertexShader}`.replace("#include <begin_vertex>", PLACE); };
    material.customProgramCacheKey = () => "crowdShadow";
    return material;
  }

  Object.assign(War3, { crowd, shadow, moves: { MOVE, PLACE } });
}
