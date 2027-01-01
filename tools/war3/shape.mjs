/* A mesh while it is made: vertices with a material, a group and bones, and the simple forms for the equipment. */
import { MeshoptSimplifier } from 'meshoptimizer';
import { V } from './rig.mjs';

/** What the shader paints. The same numbers are in `war3shader.js`. */
export const SKIN = 0, HAIR = 1, WOOL = 2, TEAM = 3, MAIL = 4, IRON = 5, LEATHER = 6, WOOD = 7, SHIELD = 8, COAT = 9, HORN = 10, LINEN = 11, CHEST = 12, GLOW = 13, FUR = 14, SCALE = 15, ROCK = 16, PLAIN = 17, EMBER = 18, LAVA = 19, HIDE = 20;
/** Parts that only some of the soldiers have. Group 0 is always there. */
export const HELMET = 1, BARE = 2, CLOAK = 3, BEARD = 4, SWORD = 5, AXE = 6, HOOD = 7;

const GREY = [1, 1, 1];

export class Shape {
  constructor() { this.vertices = []; this.faces = []; }
  add({ vertices, faces }) { const first = this.vertices.length; this.vertices.push(...vertices); for (const f of faces) this.faces.push(f + first); return this; }

  /** A part of a model: only the faces whose vertices are all good. {@code dress} gives each one its material, and can move it. */
  static cut(part, isGood, dress) {
    const shape = new Shape(), places = new Map(), good = part.vertices.map(isGood);
    for (let i = 0; i < part.faces.length; i += 3) {
      const three = part.faces.slice(i, i + 3);
      if (three.every(v => good[v])) for (const v of three) { if (!places.has(v)) { places.set(v, shape.vertices.length); const one = part.vertices[v]; shape.vertices.push({ colour: GREY, group: 0, ...one, at: one.at.clone(), normal: one.normal.clone(), uv: [0, 0], ...dress(one) }); } shape.faces.push(places.get(v)); }
    }
    return shape;
  }

  /** A grid of points. {@code place(u, v)} gives the point, and both go from 0 to 1. */
  static grid(wide, high, place, look, isTwoSided = false) {
    const shape = new Shape();
    for (let j = 0; j <= high; j++) for (let i = 0; i <= wide; i++) shape.vertices.push(vertex(place(i / wide, j / high), look, i / wide, j / high));
    for (let j = 0; j < high; j++) for (let i = 0; i < wide; i++) { const a = j * (wide + 1) + i, b = a + wide + 1; shape.faces.push(a, b, a + 1, a + 1, b, b + 1); }
    shape.smooth();
    if (isTwoSided) { shape.add(shape.back()); shape.isSheet = true; }
    return shape;
  }
  /** Turns a line of [radius, height] around the axis Y. The line goes down, so the outside is what people see. */
  static lathe(points, n, look, from = 0, to = 1) {
    const line = points[0][1] < points.at(-1)[1] ? [...points].reverse() : points;
    return Shape.grid(n, line.length - 1, (u, v) => { const [r, y, k = 1] = line[Math.round(v * (line.length - 1))], a = (from + (to - from) * u) * Math.PI * 2; return V(Math.sin(a) * r, y, Math.cos(a) * r * k); }, look);
  }
  /** A round bar along some points. {@code thick} can be one number for each point. */
  static bar(points, thick, n, look) {
    const r = i => Array.isArray(thick) ? thick[i] : thick;
    return Shape.grid(n, points.length - 1, (u, v) => {
      const i = Math.round(v * (points.length - 1)), d = points[Math.min(points.length - 1, i + 1)].clone().sub(points[Math.max(0, i - 1)]).normalize(), x = (Math.abs(d.y) < .9 ? V(0, 1, 0) : V(1, 0, 0)).cross(d).normalize(), y = d.clone().cross(x), a = u * Math.PI * 2;
      return points[i].clone().addScaledVector(x, Math.cos(a) * r(i)).addScaledVector(y, Math.sin(a) * r(i));
    }, look);
  }
  static box([x0, y0, z0], [x1, y1, z1], look) {
    const shape = new Shape(), c = (i, j, k) => V(i ? x1 : x0, j ? y1 : y0, k ? z1 : z0);
    for (const q of [[c(0, 0, 1), c(1, 0, 1), c(1, 1, 1), c(0, 1, 1)], [c(1, 0, 0), c(0, 0, 0), c(0, 1, 0), c(1, 1, 0)], [c(1, 0, 1), c(1, 0, 0), c(1, 1, 0), c(1, 1, 1)], [c(0, 0, 0), c(0, 0, 1), c(0, 1, 1), c(0, 1, 0)], [c(0, 1, 1), c(1, 1, 1), c(1, 1, 0), c(0, 1, 0)], [c(0, 0, 0), c(1, 0, 0), c(1, 0, 1), c(0, 0, 1)]]) {
      const first = shape.vertices.length; shape.vertices.push(...q.map(p => vertex(p, look, 0, 0))); shape.faces.push(first, first + 1, first + 2, first, first + 2, first + 3);
    }
    return shape.smooth(false);
  }

  back() {
    const { length } = this.vertices, faces = []; for (let i = 0; i < this.faces.length; i += 3) faces.push(this.faces[i], this.faces[i + 2], this.faces[i + 1]);
    return { vertices: this.vertices.slice(0, length).map(v => ({ ...v, normal: v.normal.clone().negate() })), faces };
  }
  turn(q) { for (const v of this.vertices) { v.at.applyQuaternion(q); v.normal.applyQuaternion(q); } return this; }
  move(x, y, z) { for (const v of this.vertices) v.at.add(V(x, y, z)); return this; }
  each(change) { this.vertices.forEach((v, i) => Object.assign(v, change(v, i))); return this; }

  /** Normals from the faces. Vertices at the same place share one, if {@code isRound}. */
  smooth(isRound = true) {
    const key = v => isRound ? v.at.toArray().map(x => Math.round(x * 2e4)).join() : this.vertices.indexOf(v), sums = new Map(), keys = this.vertices.map(key);
    for (let i = 0; i < this.faces.length; i += 3) { const [a, b, c] = this.faces.slice(i, i + 3), n = this.vertices[b].at.clone().sub(this.vertices[a].at).cross(this.vertices[c].at.clone().sub(this.vertices[a].at)); for (const v of [a, b, c]) { if (!sums.has(keys[v])) sums.set(keys[v], V(0, 0, 0)); sums.get(keys[v]).add(n); } }
    this.vertices.forEach((v, i) => { const n = sums.get(keys[i]); if (n?.lengthSq()) v.normal = n.clone().normalize(); });
    return this;
  }

  /** One vertex for each place, if the material is the same. Without this, nothing can get simpler. */
  weld() {
    const places = new Map(), to = [], list = [];
    this.vertices.forEach((v, i) => { const key = `${v.at.toArray().map(x => Math.round(x * 5e3)).join()} ${v.mat} ${v.group}`; if (!places.has(key)) { places.set(key, list.length); list.push(v); } to[i] = places.get(key); });
    this.vertices = list; this.faces = this.faces.map(f => to[f]);
    this.faces = this.faces.filter((_, i) => { const [a, b, c] = this.faces.slice(i - i % 3, i - i % 3 + 3); return a !== b && b !== c && a !== c; });
    return this.smooth();
  }
  /** The same form with about so many triangles. */
  simpler(count) {
    if (this.faces.length / 3 <= count) return this;
    const at = new Float32Array(this.vertices.flatMap(v => v.at.toArray())), more = new Float32Array(this.vertices.flatMap(v => [...v.normal.toArray(), ...v.colour]));
    const [faces] = MeshoptSimplifier.simplifyWithAttributes(new Uint32Array(this.faces), at, 3, more, 6, [.3, .3, .3, .2, .2, .2], null, Math.round(count) * 3, 1, ['Prune']);
    const shape = new Shape(), places = new Map();
    for (const f of faces) { if (!places.has(f)) { places.set(f, shape.vertices.length); shape.vertices.push(this.vertices[f]); } shape.faces.push(places.get(f)); }
    return shape;
  }
  /** As {@code simpler}, but a sheet gets simpler on one side, and the other side is its copy. Together they would fall into holes. */
  thinner(count) {
    if (!this.isSheet || this.faces.length / 3 <= count) return this.simpler(count);
    const front = new Shape(); front.vertices = this.vertices.slice(0, this.vertices.length / 2); front.faces = this.faces.slice(0, this.faces.length / 2);
    const shape = new Shape(); shape.add(front.simpler(Math.max(2, count / 2))); return shape.add(shape.back());
  }
}

function vertex(at, { mat, bone, group = 0, colour = GREY }, u, v) { return { at, normal: V(0, 1, 0), uv: [u, v], colour, mat, group, bones: typeof bone === 'function' ? bone(at) : [[bone, 1]] }; }
