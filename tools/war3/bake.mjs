/* Makes `figures.bin` for the great battles in 3D from the free models: node bake.mjs <folder with the packs> <file to write> */
import { writeFileSync } from 'node:fs';
import { DataUtils } from 'three';
import { MeshoptSimplifier } from 'meshoptimizer';
import { V } from './rig.mjs';
import { HORSE, hood, manBones, models, person, plain, steed } from './body.mjs';
import { CREW, actor, archer, machine, rider, spearman, swordsman } from './clips.mjs';
import * as gear from './gear.mjs';
import { onager } from './engine.mjs';
import { beast, villagers } from './village.mjs';
import { CHEST, TEAM } from './shape.mjs';

/** The number of sides of the equipment, and the triangles of a body and of a horse, for each distance. */
const LEVELS = [[20, 5200, 2000], [10, 1300, 800], [6, 380, 260], [4, 110, 90]];
/** From very far a soldier is some pixels high. Then his complete form gets simpler, to about so many triangles. */
const FAR = { SWORD: 110, SPEAR: 110, BOW: 90, RIDER: 170, MACHINE: 300, WORKER: 110, WOMAN: 110, DEER: 60, WOLF: 60 };
const [folder, target] = process.argv.slice(2);
await MeshoptSimplifier.ready;
const m = await models(folder), bones = manBones(m.bones), man = actor(m, bones);

/** The face keeps more of its form than the clothes. */
const dressed = (n, count, extra = []) => { const [skin, clothes] = person(m); for (const e of extra) clothes.add(e); return plain(skin.weld().simpler(count * .42).add(clothes.weld().simpler(count * .58)), bones); };
const bare = new Map([['plain', LEVELS.map(([n, c]) => dressed(n, c))], ['hood', LEVELS.map(([n, c]) => dressed(n, c, [hood(m)]))]]);
const copy = shape => ({ vertices: shape.vertices.map(v => ({ ...v, at: v.at.clone(), normal: v.normal.clone() })), faces: shape.faces });
const start = (kind, level) => { const shape = gear.belt(LEVELS[level][0]); return shape.add(copy(bare.get(kind)[level])); };

function soldier(level, weapon) {
  const n = LEVELS[level][0], shape = start('plain', level).add(gear.skirt(n, level < 3 ? CHEST : TEAM, .6)).add(gear.helmet(n)).add(gear.shield(n));
  if (level < 3) shape.add(gear.skirt(n, TEAM, .52, -.012)).add(gear.cloak(n));
  return weapon === 'spear' ? shape.add(gear.spear(n)) : shape.add(gear.sword(n)).add(gear.axe(n));
}
function bowman(level) { const n = LEVELS[level][0]; return start('hood', level).add(gear.skirt(n, TEAM, .66)).add(gear.bow(n)).add(gear.quiver(n)).add(gear.sword(n)); }

const seat = V(0, Math.max(...m.coat[0].vertices.filter(v => Math.abs(v.at.z + .12) < .12).map(v => v.at.y)) + .1, -.12);
const rename = (shape, prefix) => shape.each(v => ({ bones: v.bones.map(([b, w]) => [prefix + b, w]) }));
function horseman(level) {
  const n = LEVELS[level][0], shape = start('plain', level).add(gear.skirt(n, CHEST, .78)).add(gear.helmet(n)).add(gear.shield(n, .4)).add(gear.cloak(n)).add(gear.spear(n, 1.0, 1.7));
  // The knees of a rider are wide, so the shirt is shorter.
  return shape.add(rename(steed(m).weld().simpler(LEVELS[level][2]), 'h_'));
}
function engine(level) {
  const shape = onager(LEVELS[level][0]);
  for (let i = 0; i < CREW.length; i++) { const one = start('plain', Math.min(3, level + 1)); one.add(gear.skirt(LEVELS[level][0], TEAM, .66)); shape.add(rename(one, `c${i}_`)); }
  return shape;
}

const names = [...bones.keys()], KINDS = {
  SWORD: { names, clips: swordsman(man), make: l => soldier(l, 'sword') }, SPEAR: { names, clips: spearman(man), make: l => soldier(l, 'spear') }, BOW: { names, clips: archer(man), make: bowman },
  RIDER: { names: [...names, ...[...m.steed.keys()].map(b => `h_${b}`)], clips: rider(man, m, seat), make: horseman },
  MACHINE: { names: ['base', 'arm', ...CREW.flatMap((_, i) => names.map(b => `c${i}_${b}`))], clips: machine(man, onager.PIVOT), make: engine },
  WORKER: await villagers(folder, 'Male', LEVELS), WOMAN: await villagers(folder, 'Female', LEVELS),
  DEER: await beast(`${folder}/animals-cc0/T6Cs7tmMHJ.glb`, 'DEER', LEVELS), WOLF: await beast(`${folder}/animals-cc0/P1gU3Qkr9r.glb`, 'WOLF', LEVELS)
};

// --- The file: the length of a text, the text with the places of all parts, and the parts

const parts = []; let size = 0;
function put(array) { const bytes = Buffer.from(array.buffer, array.byteOffset, array.byteLength), at = size; parts.push(bytes); size += bytes.length; const gap = (4 - size % 4) % 4; if (gap) { parts.push(Buffer.alloc(gap)); size += gap; } return [at, array.length]; }

/** Only the bones that move some vertex. */
function used(shapes, names) { const list = new Set(shapes.flatMap(s => s.vertices.flatMap(v => v.bones.map(b => b[0])))); return names.filter(n => list.has(n)); }

function pack(shape, names) {
  const count = shape.vertices.length, at = new Float32Array(count * 3), normal = new Int8Array(count * 4), colour = new Uint8Array(count * 4), joint = new Uint8Array(count * 4), weight = new Uint8Array(count * 4), look = new Int8Array(count * 4), index = new Map(names.map((n, i) => [n, i]));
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
  for (const { name, seconds, isLoop, poses } of clips) {
    list.push({ name, seconds, isLoop, first: row, count: poses.length });
    for (const pose of poses) { names.forEach((n, b) => { const e = (pose.matrix ? pose.matrix(n) : pose(n)).elements; for (let r = 0; r < 3; r++) for (let c = 0; c < 4; c++) { const x = e[c * 4 + r]; if (!Number.isFinite(x)) throw new Error(`${name} ${n}`); data[(row * names.length + b) * 12 + r * 4 + c] = DataUtils.toHalfFloat(x); } }); row++; }
  }
  return { rows, clips: list, data: put(data) };
}

const head = { kinds: {} };
for (const [kind, { names, clips, make }] of Object.entries(KINDS)) {
  const shapes = LEVELS.map((_, level) => make(level)); shapes.push(make(LEVELS.length - 1).weld().simpler(FAR[kind])); const own = used(shapes, names);
  head.kinds[kind] = { bones: own.length, ...film(clips, own), levels: shapes.map(s => pack(s, own)) };
  console.log(kind, 'bones', own.length, 'rows', head.kinds[kind].rows, 'triangles', shapes.map(s => s.faces.length / 3).join(' '));
}
const text = Buffer.from(JSON.stringify(head)), room = Buffer.alloc((4 - text.length % 4) % 4, ' '), first = Buffer.alloc(4); first.writeUInt32LE(text.length + room.length);
writeFileSync(target, Buffer.concat([first, text, room, ...parts]));
console.log(target, Math.round((4 + text.length + size) / 1024), 'KB', 'horse', HORSE);
