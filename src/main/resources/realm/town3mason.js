"use strict";
/* The tools to make buildings in 3D: boards, beams, roofs and stones. One building is one list of points, in metres, and its middle is on the ground. */
{
  /** The pictures of `war3/town.webp`, from the top to the bottom, and how many metres one of them shows. */
  const SKINS = ["PLASTER", "PLANKS", "LOGS", "BEAM", "THATCH", "SHINGLES", "SLATE", "STONE", "RUBBLE", "SOIL"], METRES = { PLASTER: 3, PLANKS: 2, LOGS: 1.7, BEAM: 1.2, THATCH: 2.2, SHINGLES: 3.2, SLATE: 3, STONE: 3, RUBBLE: 2.3, SOIL: 3, ROCK: 3, SMOOTH: 3 };
  /** The skins that have no picture of their own, with the number that the paint knows. */
  const PLAIN = { SMOOTH: 4, ROCK: -1 }, pictureOf = skin => Math.max(0, SKINS.indexOf(skin === "ROCK" ? "SOIL" : skin));
  const V = (x, y, z) => new THREE.Vector3(x, y, z), UP = V(0, 1, 0);
  const mix = (a, b, t) => a + (b - a) * t;
  /** The matrix that turns something around the middle and then moves it. */
  const placed = (degrees, x = 0, y = 0, z = 0) => new THREE.Matrix4().makeRotationY(degrees * Math.PI / 180).setPosition(x, y, z);

  class Mason {
    constructor(seed = 1) { Object.assign(this, { at: [], normal: [], uv: [], skin: [], tint: [], faces: [], random: randomOf(seed * 7919 + 13), colour: [1, 1, 1], cloth: 0, vents: [], base: new THREE.Matrix4() }); this.turn(0); }
    /** All that comes next turns around the middle and moves. */
    turn(degrees, x = 0, y = 0, z = 0) { this.frame = this.base.clone().multiply(placed(degrees, x, y, z)); return this; }
    /** All that {@code act} makes has its own middle at {@code place}, and each {@code turn} in it starts from there. */
    inside(place, act) {
      const { base, frame } = this;
      this.base = this.frame = frame.clone().multiply(place);
      act();
      return Object.assign(this, { base, frame });
    }
    /** The colour of all that comes next. 1 is the colour of the picture. */
    dye(r, g = r, b = r) { this.colour = [r, g, b]; return this; }
    /** Colours go a little up and down, so no two boards are the same. */
    vary(part = .18) { const k = 1 + (this.random() - .5) * 2 * part; return this.colour.map(c => c * k); }

    /** Smoke comes out here, or flames if {@code kind} is 1. */
    vent(x, y, z, size = 1, kind = 0) { const p = V(x, y, z).applyMatrix4(this.frame); this.vents.push([p.x, p.y, p.z, size, kind].map((c, i) => i < 3 ? c * War3.METRE : c)); return this; }

    /** The skin "SMOOTH" has no picture: metal, wax, paint and things that grow. "ROCK" is the picture of the soil in grey. */
    point(p, n, u, v, skin, colour) {
      const q = p.clone().applyMatrix4(this.frame), m = n.clone().transformDirection(this.frame);
      this.at.push(q.x, q.y, q.z); this.normal.push(m.x, m.y, m.z); this.uv.push(u, v); this.skin.push(pictureOf(skin), this.cloth || (PLAIN[skin] ?? 0)); this.tint.push(...colour);
      return this.at.length / 3 - 1;
    }
    /** A flat piece with the corners a, b, c, d, seen against the clock. {@code dark} is the light at the lower and at the upper edge, and {@code size} how many metres one picture shows. */
    quad(a, b, c, d, skin, { colour = this.colour, dark = [1, 1], rows = 1, from = [this.random() * 9, this.random() * 9], isAcross = false, size = METRES[skin] } = {}) {
      const n = b.clone().sub(a).cross(d.clone().sub(a)).normalize(), wide = a.distanceTo(b) / size, high = a.distanceTo(d) / size; let last = null;
      for (let j = 0; j <= rows; j++) {
        const t = j / rows, k = typeof dark === "function" ? dark(t) : mix(dark[0], dark[1], t), shade = colour.map(x => x * k), v = from[1] + high * t, place = u => isAcross ? [v, u] : [u, v];
        const one = this.point(a.clone().lerp(d, t), n, ...place(from[0]), skin, shade), two = this.point(b.clone().lerp(c, t), n, ...place(from[0] + wide), skin, shade);
        if (last) this.faces.push(last[0], last[1], two, last[0], two, one);
        last = [one, two];
      }
      return this;
    }
    /** A thin piece between four points that are there already, seen from both sides. */
    twoSided([a, b, c, d]) { this.faces.push(a, b, c, a, c, d, b, a, c, c, a, d); return this; }
    tri(a, b, c, skin, { colour = this.colour, dark = [1, 1] } = {}) {
      const n = b.clone().sub(a).cross(c.clone().sub(a)).normalize(), x = b.clone().sub(a).normalize(), y = n.clone().cross(x), size = METRES[skin];
      this.faces.push(...[a, b, c].map((p, i) => { const d = p.clone().sub(a), k = dark[i === 2 ? 1 : 0]; return this.point(p, n, d.dot(x) / size, d.dot(y) / size, skin, colour.map(q => q * k)); }));
      return this;
    }

    /** A box between two corners. The side on the ground is never seen. */
    box(x0, y0, z0, x1, y1, z1, skin, { dark = [1, 1], colour = this.vary(.08), rows = 1, isAcross = false } = {}) {
      const c = (i, j, k) => V(i ? x1 : x0, j ? y1 : y0, k ? z1 : z0), about = { dark, colour, rows, isAcross };
      this.quad(c(0, 0, 1), c(1, 0, 1), c(1, 1, 1), c(0, 1, 1), skin, about).quad(c(1, 0, 0), c(0, 0, 0), c(0, 1, 0), c(1, 1, 0), skin, about);
      this.quad(c(1, 0, 1), c(1, 0, 0), c(1, 1, 0), c(1, 1, 1), skin, about).quad(c(0, 0, 0), c(0, 0, 1), c(0, 1, 1), c(0, 1, 0), skin, about);
      this.quad(c(0, 1, 1), c(1, 1, 1), c(1, 1, 0), c(0, 1, 0), skin, { ...about, dark: [dark[1], dark[1]] });
      return y0 > .05 ? this.quad(c(0, 0, 0), c(1, 0, 0), c(1, 0, 1), c(0, 0, 1), skin, { ...about, dark: [dark[0] * .6, dark[0] * .6] }) : this;
    }
    /** A window: dark in the day, and with the light of a fire in the night. */
    pane(...corners) { const { cloth } = this; this.cloth = 3; this.box(...corners, "LOGS", { colour: [1, 1, 1] }); this.cloth = cloth; return this; }
    /** A piece of wood from one place to another. It is a little crooked, as an axe makes it. */
    beam(a, b, thick, { skin = "BEAM", wide = thick, colour = this.vary(), rough = .12, end = 1 } = {}) {
      const way = b.clone().sub(a).normalize(), side = (Math.abs(way.y) > .95 ? V(1, 0, 0) : UP.clone().cross(way)).normalize(), up = way.clone().cross(side), shake = () => 1 + (this.random() - .5) * 2 * rough;
      const ring = (p, k) => [[-1, -1], [1, -1], [1, 1], [-1, 1]].map(([i, j]) => p.clone().addScaledVector(side, i * wide / 2 * shake() * k).addScaledVector(up, j * thick / 2 * shake() * k)), one = ring(a, 1), two = ring(b, end);
      for (let i = 0; i < 4; i++) { const j = (i + 1) % 4; this.quad(one[i], one[j], two[j], two[i], skin, { colour }); }
      const bright = colour.map(c => c * 1.25);
      return this.quad(two[0], two[1], two[2], two[3], skin, { colour: bright }).quad(one[1], one[0], one[3], one[2], skin, { colour: bright });
    }
    /** A round form around an upright axis: a line of [radius, height] from the bottom to the top. */
    lathe(x, z, line, n, skin, { colour = this.colour, rough = 0, dark = () => 1, isFlat = false } = {}) {
      const size = METRES[skin], first = this.at.length / 3, far = line.map((_, j) => line.slice(1, j + 1).reduce((s, p, i) => s + Math.hypot(p[0] - line[i][0], p[1] - line[i][1]), 0)), most = Math.max(...line.map(p => p[0])), turns = Math.max(1, Math.round(most * 6.283 / size)), push = Array.from({ length: n }, () => 1 + (this.random() - .5) * 2 * rough);
      line.forEach(([r, y], j) => {
        const p = line[Math.max(0, j - 1)], q = line[Math.min(line.length - 1, j + 1)], slope = V(0, q[1] - p[1], -(q[0] - p[0])).normalize(), k = dark(y);
        for (let i = 0; i <= n; i++) { const a = i / n * Math.PI * 2, s = Math.sin(a), c = Math.cos(a), one = r * push[i % n]; this.point(V(x + s * one, y, z + c * one), V(s * slope.y, slope.z, c * slope.y), isFlat ? s * r / size : i / n * turns, isFlat ? c * r / size : far[j] / size, skin, colour.map(t => t * k)); }
      });
      for (let j = 0; j < line.length - 1; j++) for (let i = 0; i < n; i++) { const a = first + j * (n + 1) + i, b = a + n + 1; this.faces.push(a, a + 1, b, a + 1, b + 1, b); }
      return this;
    }
    /** A round log that stands. Its top is a point or flat. */
    log(x, z, radius, y0, y1, { point = 0, n = 7, colour = this.vary(.22), skin = "BEAM", lean = 0 } = {}) {
      const dark = y => .45 + .55 * Math.min(1, (y - y0) / 1.1);
      return this.lathe(x + lean, z, [[radius * 1.06, y0], [radius * 1.02, y0 + .5], [radius, y1 - point], ...(point ? [[.015, y1]] : [[radius * .9, y1], [0, y1 + .01]])], n, skin, { colour, rough: .07, dark });
    }
    rock(x, y, z, size, skin = "STONE", flat = .75) {
      const ball = new THREE.IcosahedronGeometry(1, 1), at = ball.attributes.position, places = new Map(), first = [];
      for (let i = 0; i < at.count; i++) {
        const key = [at.getX(i), at.getY(i), at.getZ(i)].map(t => t.toFixed(3)).join();
        if (!places.has(key)) places.set(key, .72 + this.random() * .5); const k = places.get(key) * size;
        first.push(V(x + at.getX(i) * k, y + at.getY(i) * k * flat, z + at.getZ(i) * k));
      }
      const colour = this.vary(.15); for (let i = 0; i < first.length; i += 3) this.tri(first[i], first[i + 1], first[i + 2], skin, { colour: colour.map(c => c * (first[i].y > y ? 1 : .7)) });
      ball.dispose(); return this;
    }

    /** One half of a roof: thick, a little soft, and ragged at the lower edge. {@code ridge} and {@code eave} are [distance from the middle, height]. */
    slope(side, long, ridge, eave, skin, { thick = .28, sag = .12, flare = .1, ragged = .07, colour = this.colour, columns = Math.max(6, Math.ceil(long * 1.6)), rows = 6 } = {}) {
      const size = METRES[skin], shake = Array.from({ length: columns + 1 }, () => this.random() - .5), steep = Math.hypot(eave[0] - ridge[0], eave[1] - ridge[1]), out = V(side * (ridge[1] - eave[1]), eave[0] - ridge[0], 0).normalize();
      const place = (u, v, deep) => {
        const z = (u - .5) * long, bow = sag * (1 - (2 * u - 1) ** 2), edge = v === 1 ? shake[Math.round(u * columns)] * ragged * 2 : 0, x = mix(ridge[0], eave[0], v) + edge * .6, y = mix(ridge[1], eave[1], v) - bow * (1 - v * .5) - Math.sin(v * Math.PI) * sag * .6 + flare * v ** 3 - edge;
        return V(side * x, y, z).addScaledVector(out, -deep);
      };
      const sheet = (deep, isUnder) => {
        const first = this.at.length / 3;
        for (let j = 0; j <= rows; j++) for (let i = 0; i <= columns; i++) {
          const u = i / columns, v = j / rows, a = place(Math.min(1, u + .01), v, deep).sub(place(Math.max(0, u - .01), v, deep)), b = place(u, Math.min(1, v + .01), deep).sub(place(u, Math.max(0, v - .01), deep)), n = a.cross(b).normalize(); if (n.y < 0 !== isUnder) n.negate();
          const dirt = isUnder ? .35 : .78 + .22 * Math.min(1, v * 4) + (this.random() - .5) * .1; this.point(place(u, v, deep), n, u * long / size, -v * steep / size, skin, colour.map(c => c * dirt));
        }
        for (let j = 0; j < rows; j++) for (let i = 0; i < columns; i++) { const a = first + j * (columns + 1) + i, b = a + columns + 1, isFront = (side > 0) !== isUnder; this.faces.push(...(isFront ? [a, a + 1, b, a + 1, b + 1, b] : [a, b, a + 1, a + 1, b, b + 1])); }
      };
      sheet(0, false); sheet(thick, true);
      const edge = (p, q, r, s) => side > 0 ? this.quad(p, q, r, s, skin, { colour: colour.map(c => c * .7) }) : this.quad(q, p, s, r, skin, { colour: colour.map(c => c * .7) });
      for (let i = 0; i < columns; i++) { const u = i / columns, w = (i + 1) / columns; edge(place(w, 1, thick), place(u, 1, thick), place(u, 1, 0), place(w, 1, 0)); }
      for (let j = 0; j < rows; j++) { const v = j / rows, w = (j + 1) / rows; edge(place(1, v, thick), place(1, w, thick), place(1, w, 0), place(1, v, 0)); edge(place(0, w, thick), place(0, v, thick), place(0, v, 0), place(0, w, 0)); }
      return this;
    }

    /** All points in the form that the graphics card needs, in the units of the field. */
    geometry() {
      const g = new THREE.BufferGeometry(), put = (name, list, size) => g.setAttribute(name, new THREE.Float32BufferAttribute(list, size));
      put("position", this.at.map(x => x * War3.METRE), 3); put("normal", this.normal, 3); put("uv", this.uv, 2); put("aSkin", this.skin, 2); put("aTint", this.tint, 3);
      g.setIndex(this.faces); g.computeBoundingBox(); g.computeBoundingSphere(); g.userData.vents = this.vents; return g;
    }
  }
  Object.assign(Town3, { Mason, SKINS, V, placed });
}
