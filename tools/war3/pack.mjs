/* The file with the models: the length of a text, the text with the places of all parts, and the parts. */
import { writeFileSync } from 'node:fs';
import { DataUtils } from 'three';

const parts = []; let size = 0;
function put(array) { const bytes = Buffer.from(array.buffer, array.byteOffset, array.byteLength),
  at = size; parts.push(bytes); size += bytes.length; const gap = (4 - size % 4) % 4; if (gap) { parts.push(Buffer.alloc(gap)); size += gap; } return [at, array.length]; }

/** Only the bones that move some vertex. */
function used(shapes, names) { const list = new Set(shapes.flatMap(s => s.vertices.flatMap(v => v.bones.map(b => b[0])))); return names.filter(n => list.has(n)); }

function pack(shape, names) {
  const count = shape.vertices.length, at = new Float32Array(count * 3), normal = new Int8Array(count * 4), colour = new Uint8Array(count * 4), joint = new Uint8Array(count * 4), weight = new Uint8Array(count * 4),
    look = new Int8Array(count * 4), index = new Map(names.map((n, i) => [n, i]));
  shape.vertices.forEach((v, i) => {
    at.set(v.at.toArray(), i * 3); normal.set(v.normal.toArray().map(x => Math.round(x * 127)), i * 4); colour.set(v.colour.map(x => Math.round(Math.min(1, x) * 255)), i * 4);
    const sum = v.bones.reduce((s, b) => s + b[1], 0); let left = 255;
    v.bones.slice(0, 4).forEach(([b, w], k, all) => { const part = k === all.length - 1 ? left : Math.min(left, Math.round(w / sum * 255)); joint[i * 4 + k] = index.get(b); weight[i * 4 + k] = part; left -= part; });
    look.set([v.mat, v.group, ...v.uv.map(x => Math.max(-127, Math.min(127, Math.round(x * 127))))], i * 4);
  });
  return { count, at: put(at), normal: put(normal), colour: put(colour), joint: put(joint), weight: put(weight), look: put(look), faces: put(count < 65536 ? new Uint16Array(shape.faces) : new Uint32Array(shape.faces)) };
}

/** Three points of the picture for each bone, and one line for each moment. */
function film(clips, names) {
  const rows = clips.reduce((n, c) => n + c.poses.length, 0), data = new Uint16Array(rows * names.length * 12), list = []; let row = 0;
  for (const { name, seconds, isLoop, pace, poses } of clips) {
    list.push({ name, seconds, isLoop, pace, first: row, count: poses.length });
    for (const pose of poses) { names.forEach((n, b) => { const e = (pose.matrix ? pose.matrix(n) : pose(n))
      .elements; for (let r = 0; r < 3; r++) for (let c = 0; c < 4; c++) { const x = e[c * 4 + r]; if (!Number.isFinite(x)) throw new Error(`${name} ${n}`); data[(row * names.length + b) * 12 + r * 4 + c] = DataUtils.toHalfFloat(x); } }); row++; }
  }
  return { rows, clips: list, data: put(data) };
}

/** Writes all kinds. Each one has the names of its bones, its clips, and {@code make(level)} for its form at each distance. */
export function write(target, kinds, levels) {
  const head = { kinds: {} };
  for (const [kind, { names, clips, make }] of Object.entries(kinds)) {
    const shapes = Array.from({ length: levels }, (_, level) => make(level)), own = used(shapes, names);
    head.kinds[kind] = { bones: own.length, ...film(clips, own), levels: shapes.map(s => pack(s, own)) };
    console.log(kind, 'bones', own.length, 'rows', head.kinds[kind].rows, 'triangles', shapes.map(s => s.faces.length / 3).join(' '));
  }
  const text = Buffer.from(JSON.stringify(head)), room = Buffer.alloc((4 - text.length % 4) % 4, ' '), first = Buffer.alloc(4); first.writeUInt32LE(text.length + room.length);
  writeFileSync(target, Buffer.concat([first, text, room, ...parts]));
  console.log(target, Math.round((4 + text.length + size) / 1024), 'KB');
}
