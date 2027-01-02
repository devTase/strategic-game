"use strict";
/* What the player chose in the town in 3D: a thin line around the thing itself. The chosen forms go into the stencil first, and then the same forms, moved a little to all sides, paint only what is outside of them. */
{
  const { MOVE, PLACE } = War3.moves, LEVEL = -1.7, WAYS = 8, ROOM = 64;
  /** The colours of the line: of the player, of an enemy, and of a friend. */
  const TONES = { own: { r: 1, g: .93, b: .74 }, foe: { r: .93, g: .34, b: .25 }, friend: { r: .62, g: .88, b: .46 } }, TREE = [1.05, .95, .72];
  const toneOf = owner => owner === 0 || owner == null ? TONES.own : Realm.isEnemy(0, owner) ? TONES.foe : TONES.friend;
  /** The bright line, and the soft dark edge that shows it on bright land: how wide in points of the screen, how strong, and how bright. */
  const LINES = [[1.7, 1, 1], [3.4, .42, 0]];
  const ALWAYS = 519, NOT_EQUAL = 517, REPLACE = 7681;

  const SIDE = `uniform vec2 pixel; uniform float wide; void aside() { if (wide > 0.) { float a = float(gl_InstanceID % ${WAYS}) * ${(Math.PI * 2 / WAYS).toFixed(5)}; gl_Position.xy += vec2(cos(a), sin(a)) * wide * pixel * gl_Position.w; } }`;
  const THING = `${SIDE} uniform vec3 tone; varying vec3 vTone; varying vec2 vHigh; void main() { vec4 spot = modelMatrix * vec4(position, 1.); vTone = tone; vHigh = vec2(position.y, spot.y); gl_Position = projectionMatrix * viewMatrix * spot; aside(); }`;
  const BODY = `${MOVE} ${SIDE} varying vec3 vTone; varying vec2 vHigh; void main() { ${PLACE} vTone = iTeam.rgb; vHigh = vec2(0.); gl_Position = projectionMatrix * viewMatrix * vec4(transformed, 1.); aside(); }`;
  /** A building that is not complete ends at {@code top}, and nothing shows below the land or the sea. */
  const INK = "varying vec3 vTone; varying vec2 vHigh; uniform float top, low, strong, bright; void main() { if (vHigh.x > top || vHigh.y < low) discard; gl_FragColor = vec4(vTone * bright, strong); }";

  /** Three paints for one form: the one for the stencil, and the two lines. */
  function paints(vertexShader, pixel, more = {}, defines = {}) {
    const shared = { pixel, top: { value: 1e5 }, low: { value: -1e5 }, ...more };
    return [[0, 0, 0], ...LINES].map(([wide, strong, bright]) => new THREE.ShaderMaterial({
      vertexShader, fragmentShader: INK, defines, uniforms: { ...shared, wide: { value: wide }, strong: { value: strong }, bright: { value: bright } }, transparent: true, depthTest: false, depthWrite: false, colorWrite: wide > 0, side: THREE.DoubleSide,
      stencilWrite: true, stencilRef: 1, stencilFunc: wide > 0 ? NOT_EQUAL : ALWAYS, stencilZPass: REPLACE
    }));
  }
  /** The drawings of these paints: {@code forms} has the form for the stencil and the one for the lines. */
  const meshes = (scene, forms, materials) => materials.map((material, i) => { const mesh = new THREE.Mesh(forms[Math.min(i, 1)], material); Object.assign(mesh, { frustumCulled: false, renderOrder: 50 + i }); scene.add(mesh); return mesh; });

  /** The line around one building, ship or stone. */
  class Edge {
    constructor(scene, geometry, pixel) {
      this.tone = { value: new THREE.Vector3() }; this.source = geometry;
      this.forms = [1, WAYS].map(count => { const g = new THREE.InstancedBufferGeometry(); g.setIndex(geometry.index); g.setAttribute("position", geometry.attributes.position); g.instanceCount = count; return g; });
      this.meshes = meshes(scene, this.forms, paints(THING, pixel, { tone: this.tone }));
    }
    set({ x, y, z, turn, size = 1, roll = 0, built }, high, { r, g, b }, low) {
      this.tone.value.set(r, g, b);
      for (const mesh of this.meshes) { mesh.position.set(x, y, z); mesh.rotation.set(0, turn, roll, "YXZ"); mesh.scale.setScalar(size); mesh.material.uniforms.top.value = built < 1 ? Math.max(.3, high * built) : 1e5; mesh.material.uniforms.low.value = low; }
    }
    end() { for (const mesh of this.meshes) { mesh.removeFromParent(); mesh.material.dispose(); } for (const g of this.forms) g.dispose(); }
  }

  /** The lines around all chosen people of one model at one distance. */
  class Troop {
    constructor(scene, { film, levels }, level, pixel) {
      this.count = 0; this.forms = [1, WAYS].map(() => { const g = new THREE.InstancedBufferGeometry(), { faces, points } = levels[level]; g.setIndex(faces); for (const [name, attribute] of points) g.setAttribute(name, attribute); return g; });
      this.grow(ROOM); this.meshes = meshes(scene, this.forms, paints(BODY, pixel, { film: { value: film } }, level > 1 ? { FAR: "" } : {}));
    }
    /** Both forms read the same numbers, and the one for the lines takes each of them for all its sides. */
    grow(room) {
      const old = this.arrays; this.room = room; this.arrays = ["iPlace", "iFilm", "iTeam"].map((_, i) => { const array = new Float32Array(room * 4); if (old) array.set(old[i]); return array; });
      this.forms.forEach((g, i) => { g.dispose(); ["iPlace", "iFilm", "iTeam"].forEach((name, k) => g.setAttribute(name, new THREE.InstancedBufferAttribute(this.arrays[k], 4, false, i ? WAYS : 1))); });
    }
    add(x, y, z, turn, one, two, mix, size, { r, g, b }, parts) {
      if (this.count === this.room) this.grow(this.room * 2); const at = this.count++ * 4, [a, f, t] = this.arrays; a.set([x, y, z, turn], at); f.set([one, two, mix, size], at); t.set([r, g, b, parts], at);
    }
    send() { this.forms.forEach((g, i) => { g.instanceCount = this.count * (i ? WAYS : 1); if (this.count) for (const name of ["iPlace", "iFilm", "iTeam"]) g.attributes[name].needsUpdate = true; }); for (const mesh of this.meshes) mesh.visible = this.count > 0; }
    end() { for (const mesh of this.meshes) { mesh.removeFromParent(); mesh.material.dispose(); } for (const g of this.forms) g.dispose(); }
  }

  class Outline {
    constructor(scene) { Object.assign(this, { scene, pixel: { value: new THREE.Vector2() }, edges: new Map(), troops: new Map() }); }
    /** Buildings, ships, carts and the growths of the land. */
    things({ things, fleet, size: [width, height] }) {
      this.pixel.value.set(2 / width, 2 / height); const left = new Set(this.edges.keys());
      if (Realm.selection.size) {
        for (const [thing, group, one] of things.shapes) if (Realm.selection.has(thing.id)) this.edge(thing, group, one, left, one.y - .2);
        for (const group of fleet.groups) for (const one of group.list) if (one.unit && Realm.selection.has(one.unit.id)) this.edge(one.unit, group, one, left, Math.max(LEVEL, one.y - .2));
      }
      for (const id of left) { this.edges.get(id).end(); this.edges.delete(id); }
    }
    edge({ id, owner }, group, one, left, low) {
      let edge = this.edges.get(id); if (edge && edge.source !== group.geometry) { edge.end(); edge = null; } if (!edge) this.edges.set(id, edge = new Edge(this.scene, group.geometry, this.pixel));
      left.delete(id); edge.set(one, group.high, toneOf(owner), low);
    }
    clear() { for (const troop of this.troops.values()) troop.count = 0; }
    /** Somebody with a model, with the same numbers as his picture. */
    person(model, level, owner, [x, y, z, turn, one, two, mix, size, , parts]) {
      const key = `${model} ${level}`; if (!this.troops.has(key)) this.troops.set(key, new Troop(this.scene, War3.kinds.get(model), level, this.pixel)); this.troops.get(key).add(x, y, z, turn, one, two, mix, size, toneOf(owner), parts);
    }
    send() { for (const troop of this.troops.values()) troop.send(); }
    end() { for (const one of [...this.edges.values(), ...this.troops.values()]) one.end(); this.edges.clear(); this.troops.clear(); }
  }
  /** A tree in the forest has no form of its own, so there is light on the land below it. */
  Town3.guests.moving.push((show, now) => { for (const id of Realm.selection) { const node = Realm.nodes.get(id); if (node?.growth === "TREE") show.aura(`chosen ${id}`, { x: node.x + .5, y: node.y + .5, r: .7, tone: TREE, part: .8 }, now); } });
  Town3.Outline = Outline;
}
