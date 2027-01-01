/* Makes `figures.bin` for the great battles in 3D from the free models: node bake.mjs <folder with the packs> <file to write> */
import { MeshoptSimplifier } from 'meshoptimizer';
import { V } from './rig.mjs';
import { HORSE, hood, manBones, models, person, plain, steed } from './body.mjs';
import { CREW, actor, archer, machine, rider, spearman, swordsman } from './clips.mjs';
import * as gear from './gear.mjs';
import { onager } from './engine.mjs';
import { beast, villagers } from './village.mjs';
import { write } from './pack.mjs';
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

/** From very far the simplest form gets simpler again. */
const far = ([kind, one]) => [kind, { ...one, make: level => level < LEVELS.length ? one.make(level) : one.make(LEVELS.length - 1).weld().simpler(FAR[kind]) }];
write(target, Object.fromEntries(Object.entries(KINDS).map(far)), LEVELS.length + 1); console.log('horse', HORSE);
