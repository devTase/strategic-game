/* Clay: soft forms that melt into each other, as muscles do. One skin lies around all of them, and each point of it follows the bones of the forms below. */
import { Shape } from './shape.mjs';
import { V } from './rig.mjs';

const clamp = (x, a, b) => Math.max(a, Math.min(b, x)), mix = (a, b, t) => a + (b - a) * t;
/** Chance that is always the same for a place, and soft spots from it. */
const chance = (x, y, z) => { const n = Math.sin(x * 127.1 + y * 311.7 + z * 74.7) * 43758.5453; return n - Math.floor(n); };
export function spots(x, y, z) {
  const i = Math.floor(x), j = Math.floor(y), k = Math.floor(z), soft = t => t * t * (3 - 2 * t), u = soft(x - i), v = soft(y - j), w = soft(z - k);
  const edge = (b, c) => mix(chance(i, j + b, k + c), chance(i + 1, j + b, k + c), u), side = c => mix(edge(0, c), edge(1, c), v);
  return mix(side(0), side(1), w);
}

/** The distance to a round bar with two ends of a different size. {@code wide} makes it flat. */
function farFrom(form, x, y, z) {
  const { a, d, length, r0, r1, wide, least } = form, px = (x - a.x) / wide[0], py = (y - a.y) / wide[1], pz = (z - a.z) / wide[2];
  const t = length ? clamp((px * d.x + py * d.y + pz * d.z) / length, 0, 1) : 0, qx = px - d.x * t, qy = py - d.y * t, qz = pz - d.z * t;
  return (Math.sqrt(qx * qx + qy * qy + qz * qz) - (r0 + (r1 - r0) * t)) * least;
}

export class Clay {
  /** {@code cell} is the size of the smallest detail, and {@code melt} how far two forms flow together. */
  constructor({ cell, melt, rough = 0, grain = 6, look }) { Object.assign(this, { cell, melt, rough, grain, look }); this.forms = []; this.holes = []; }

  limb(bone, from, to, r0, r1 = r0, more = {}) { this.forms.push(this.form(bone, from, to, r0, r1, more)); return this; }
  ball(bone, at, r, more = {}) { return this.limb(bone, at, at, 1, 1, { ...more, wide: Array.isArray(r) ? r : [r, r, r] }); }
  /** Takes clay away: a mouth, or the place of an eye. */
  hole(bone, from, to, r0, r1 = r0, more = {}) { this.holes.push(this.form(bone, from, to, r0, r1, more)); return this; }
  form(bone, from, to, r0, r1, { wide = [1, 1, 1], melt = this.melt, ...look }) {
    const [a, b] = [from, to].map(p => V(...(p.toArray?.() ?? p))), d = b.clone().sub(a).divide(V(...wide));
    return { bone, a, b, d, length: d.lengthSq(), r0, r1, wide, least: Math.min(...wide), melt, look: { ...this.look, ...look } };
  }

  /** Below 0 is inside. */
  at(x, y, z) {
    let far = 1e9;
    for (const form of this.forms) { const d = farFrom(form, x, y, z), k = form.melt, h = Math.max(0, k - Math.abs(far - d)) / k; far = Math.min(far, d) - h * h * k / 4; }
    for (const form of this.holes) { const d = -farFrom(form, x, y, z), k = form.melt, h = Math.max(0, k - Math.abs(far - d)) / k; far = Math.max(far, d) + h * h * k / 4; }
    return far;
  }
  slope(p, e = this.cell * .5) { return V(this.at(p.x + e, p.y, p.z) - this.at(p.x - e, p.y, p.z), this.at(p.x, p.y + e, p.z) - this.at(p.x, p.y - e, p.z), this.at(p.x, p.y, p.z + e) - this.at(p.x, p.y, p.z - e)).normalize(); }

  /** The values at the corners of all cells. A block far from the skin gets only one value. */
  field() {
    const { cell } = this, low = V(1e9, 1e9, 1e9), high = V(-1e9, -1e9, -1e9), BLOCK = 6;
    for (const { a, b, r0, r1, wide } of this.forms) for (const p of [a, b]) { const r = V(...wide).multiplyScalar(Math.max(r0, r1)).addScalar(this.melt + cell * 2); low.min(p.clone().sub(r)); high.max(p.clone().add(r)); }
    const n = high.clone().sub(low).divideScalar(cell * BLOCK).ceil().multiplyScalar(BLOCK).addScalar(1), values = new Float32Array(n.x * n.y * n.z).fill(1), reach = cell * BLOCK * .9 + this.melt * .5;
    for (let k = 0; k < n.z; k += BLOCK) for (let j = 0; j < n.y; j += BLOCK) for (let i = 0; i < n.x; i += BLOCK) {
      const middle = this.at(low.x + (i + BLOCK / 2) * cell, low.y + (j + BLOCK / 2) * cell, low.z + (k + BLOCK / 2) * cell), isNear = Math.abs(middle) < reach * 2;
      for (let c = k; c < Math.min(n.z, k + BLOCK); c++) for (let b = j; b < Math.min(n.y, j + BLOCK); b++) for (let a = i; a < Math.min(n.x, i + BLOCK); a++) values[(c * n.y + b) * n.x + a] = isNear ? this.at(low.x + a * cell,
        low.y + b * cell, low.z + c * cell) : middle;
    }
    return { low, n, values };
  }

  /** One vertex in each cell that the skin goes through, and one face for each edge that it cuts. */
  skin() {
    const { low, n, values } = this.field(), { cell } = this, step = [1, n.x, n.x * n.y], places = new Map(), points = [], faces = [];
    const corners = Array.from({ length: 8 }, (_, c) => [c & 1, c >> 1 & 1, c >> 2 & 1]), place = (i, j, k) => (k * n.y + j) * n.x + i;
    for (let k = 0; k < n.z - 1; k++) for (let j = 0; j < n.y - 1; j++) for (let i = 0; i < n.x - 1; i++) {
      const at = place(i, j, k), inside = corners.filter(([a, b, c]) => values[at + a + b * step[1] + c * step[2]] < 0).length; if (inside === 0 || inside === 8) continue;
      places.set(at, points.length); points.push(this.settle(V(low.x + (i + .5) * cell, low.y + (j + .5) * cell, low.z + (k + .5) * cell)));
    }
    for (const at of places.keys()) for (let axis = 0; axis < 3; axis++) {
      const isIn = values[at] < 0, [b, c] = [step[(axis + 1) % 3], step[(axis + 2) % 3]]; if (isIn === values[at + step[axis]] < 0) continue;
      const four = [at, at - b, at - b - c, at - c].map(p => places.get(p)); if (four.includes(undefined)) continue;
      const [p, q, r, s] = isIn ? four : four.reverse(); faces.push(p, q, r, p, r, s);
    }
    return { points, faces };
  }
  /** Moves a point onto the skin, but not far. */
  settle(p) { for (let i = 0; i < 3; i++) p.addScaledVector(this.slope(p), -clamp(this.at(p.x, p.y, p.z), -this.cell, this.cell) * .9); return p; }

  /** How much each form has to say about a point. */
  shares(p, spread) {
    const list = this.forms.map(form => [form, farFrom(form, p.x, p.y, p.z)]), least = Math.min(...list.map(l => l[1])), good = list.map(([form, d]) => [form, Math.exp((least - d) / spread)]).filter(l => l[1] > .03),
      sum = good.reduce((s, l) => s + l[1], 0);
    return good.map(([form, w]) => [form, w / sum]);
  }
  vertex(p) {
    const normal = this.slope(p), { melt, cell } = this, bones = new Map(), colour = [0, 0, 0]; let first = null, most = 0;
    for (const [form, w] of this.shares(p, melt * .35)) { bones.set(form.bone, (bones.get(form.bone) ?? 0) + w); }
    for (const [form, w] of this.shares(p, melt * .12)) { if (w > most) { most = w; first = form.look; } const paint = typeof form.look.colour === 'function' ? form.look.colour(p,
      normal) : form.look.colour; paint.forEach((x, i) => { colour[i] += x * w; }); }
    // Folds between two forms get less light.
    const gap = cell * 5, light = clamp(this.at(p.x + normal.x * gap, p.y + normal.y * gap, p.z + normal.z * gap) / gap, 0, 1), rough = first.rough ?? this.rough, grain = first.grain ?? this.grain;
    const bump = rough ? (spots(p.x * grain, p.y * grain, p.z * grain) * .65 + spots(p.x * grain * 2.3, p.y * grain * 2.3, p.z * grain * 2.3) * .35 - .5) * rough : 0, heavy = [...bones].sort((a, b) => b[1] - a[1]).slice(0, 4);
    return { at: p.clone().addScaledVector(normal, bump), normal, uv: [0, 0], colour: colour.map(x => x * (.5 + .5 * light) * (rough ? 1 + bump / rough * .7 : 1)), mat: first.mat, group: first.group ?? 0, bones: heavy };
  }
  shape() {
    const { points, faces } = this.skin(), shape = new Shape(); shape.vertices = points.map(p => this.vertex(p)); shape.faces = faces;
    return shape.smooth();
  }
}
