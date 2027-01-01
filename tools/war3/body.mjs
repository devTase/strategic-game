/* Puts bodies, clothes and equipment together: one shape for each kind of soldier and each distance. */
import { existsSync } from 'node:fs';
import { Quaternion } from 'three';
import { V, mesh, open, skeleton } from './rig.mjs';
import { Pose } from './pose.mjs';
import { BARE, BEARD, CHEST, COAT, HAIR, HOOD, HORN, LEATHER, SKIN, Shape, TEAM, WOOL } from './shape.mjs';
import * as gear from './gear.mjs';

export const HORSE = .5;
const ARMS = /^(upperarm|lowerarm)_/, HANDS = /^(hand|index|middle|ring|pinky|thumb)_/, FINGER = /^(index|middle|ring|pinky|thumb)_\d\d_(?:leaf_)?([lr])$/;
const strongest = v => v.bones.reduce((a, b) => b[1] > a[1] ? b : a)[0], light = c => (c[0] + c[1] + c[2]) / 3;
/** A little larger than the body, so it is a cloth above it. */
const wear = (mat, out, more = {}) => v => ({ mat, at: v.at.clone().addScaledVector(v.normal, out), ...more });

/** {@code sex} is `Male` or `Female`. A woman is smaller, so her neck and her hands are at a different place. */
export async function models(folder, sex = 'Male') {
  const file = path => { const full = `${folder}/${path}`; if (!existsSync(full)) throw new Error(`Missing: ${full}. README.md tells where to get it.`); return full; };
  const outfits = 'modular-character-outfits-fantasy/Modular Character Outfits - Fantasy[Standard]', part = name => open(file(`${outfits}/Exports/glTF (Godot-Unreal)/Modular Parts/${name}.gltf`)), paint = file(`${outfits}/Textures/Peasant/T_Peasant_BaseColor.png`);
  const man = await open(file(`universal-base-characters/Exports/Godot - UE/${sex}.glb`)), moves = await open(file('universal-animation-library/Universal Animation Library[Standard]/Unreal-Godot/UAL1_Standard.glb')), fights = await open(file('universal-animation-library-2/Universal Animation Library 2[Standard]/Unreal-Godot/UAL2_Standard.glb')), horse = await open(file('horse-look/horse.glb'));
  const skin = man.root.listTextures().find(t => /BaseColor/.test(t.getName()) && t.getName().includes(`Human_${sex}`)).getImage();
  return {
    isWoman: sex === 'Female', moves, fights, horse, bones: skeleton(man), from: skeleton(moves), steed: skeleton(horse, HORSE),
    body: (await mesh(man, { isWanted: n => n === `Human_${sex}_Body`, picture: Buffer.from(skin) }))[0], hair: (await mesh(man, { isWanted: n => n.startsWith('Hair') }))[0],
    eyes: (await mesh(man, { isWanted: n => n.includes('_Eyes') }))[0], brows: (await mesh(man, { isWanted: n => n.includes('Eyebrows') }))[0],
    shirt: (await mesh(await part(`${sex}_Peasant_Body`), { picture: paint }))[0], legs: (await mesh(await part(`${sex}_Peasant_Legs`), { picture: paint }))[0], feet: (await mesh(await part(`${sex}_Peasant_Feet`), { picture: paint }))[0], hood: (await mesh(await part(`${sex}_Ranger_Head_Hood`)))[0],
    coat: (await mesh(horse, { scale: HORSE })).map(round)
  };
}

/** The free horse has flat faces. Normals that vertices at one place share make it round. */
function round(part) {
  const shape = new Shape(); Object.assign(shape, { vertices: part.vertices, faces: part.faces }); shape.smooth();
  return part;
}

/** The bones of a soldier without fingers and eyes, and with the string of the bow. */
export function manBones(bones) {
  const kept = new Map([...bones].filter(([name]) => name !== 'root' && !/^(index|middle|ring|pinky|thumb|ball_leaf)/.test(name)));
  kept.get('pelvis').parent = null;
  return kept.set('string', { at: gear.STRING.clone(), turn: new Quaternion(), parent: 'hand_l' });
}

/** Closes the hands. After this the fingers are a part of the hand. */
function fist(parts, bones) {
  const pose = new Pose(bones);
  for (const side of ['l', 'r']) for (const finger of ['index', 'middle', 'ring', 'pinky']) [70, 85, 50].forEach((degrees, i) => pose.bend(`${finger}_0${i + 1}_${side}`, V(0, 0, 1), side === 'r' ? degrees : -degrees));
  for (const side of ['l', 'r']) pose.bend(`thumb_01_${side}`, V(side === 'r' ? .8 : -.8, 0, side === 'r' ? 1 : -1), 35);
  for (const v of parts.flatMap(p => p.vertices)) {
    if (!v.bones.some(([b]) => FINGER.test(b))) continue;
    const at = V(0, 0, 0); for (const [b, w] of v.bones) at.addScaledVector(v.at.clone().applyMatrix4(pose.matrix(b)), w); v.at = at;
  }
}
/** Only the bones that a soldier has. */
export function plain(shape, bones) {
  return shape.each(v => {
    const sums = new Map();
    for (const [name, w] of v.bones) { let b = name.replace(FINGER, 'hand_$2').replace('ball_leaf', 'ball'); if (b === 'root') b = 'pelvis'; if (!bones.has(b)) throw new Error(`No bone ${b}`); sums.set(b, (sums.get(b) ?? 0) + w); }
    return { bones: [...sums].sort((a, b) => b[1] - a[1]).slice(0, 4) };
  });
}

/** Folds of the clothes: light and dark compared with the middle of the picture. */
function folds(shape) {
  const mean = shape.vertices.reduce((s, v) => s + light(v.colour), 0) / shape.vertices.length;
  return shape.each(v => { const k = Math.max(.35, Math.min(1, .8 * (light(v.colour) / mean) ** .6)); return { colour: [k, k, k] }; });
}

/** The head and the hands of a man, and then his clothes. */
export function person(m) {
  if (!m.isFist) { fist([m.body], m.bones); m.isFist = true; }
  return [skin(m), clothes(m)];
}
function skin(m) {
  const head = v => /^(Head|neck)/.test(strongest(v)) && v.at.y > (m.isWoman ? 1.42 : 1.49), beard = v => !m.isWoman && v.at.y > 1.575 && v.at.y < 1.672 && v.at.z > .015 && strongest(v) === 'Head' && !(Math.abs(v.at.x) < .028 && v.at.y > 1.638 && v.at.y < 1.657);
  const shape = Shape.cut(m.body, v => head(v) || HANDS.test(strongest(v)), () => ({ mat: SKIN }));
  shape.add(Shape.cut(m.eyes, () => true, () => ({ mat: HORN, colour: [.5, .45, .4] }))).add(Shape.cut(m.brows, () => true, wear(HAIR, .001, { colour: [.7, .7, .7] })));
  return shape.add(Shape.cut(m.hair, () => true, wear(HAIR, 0, { group: BARE }))).add(Shape.cut(m.body, beard, v => wear(HAIR, .008 + .02 * Math.max(0, Math.min(1, (1.65 - v.at.y) * 14)), { group: BEARD, colour: [.9, .9, .9] })(v)));
}
function clothes(m) {
  const shape = new Shape();
  shape.add(folds(Shape.cut(m.body, v => ARMS.test(strongest(v)) || Math.abs(v.at.x) > .15 && Math.abs(v.at.x) < .75 && v.at.y > 1.3, wear(WOOL, .016, { colour: [.9, .9, .9] }))));
  shape.add(folds(Shape.cut(m.shirt, () => true, wear(CHEST, .006)))).add(folds(Shape.cut(m.legs, () => true, wear(WOOL, .002)))).add(folds(Shape.cut(m.feet, () => true, wear(LEATHER, 0))));
  return shape;
}
export const hood = m => Shape.cut(m.hood, () => true, wear(WOOL, .004, { group: HOOD, colour: [.8, .8, .8] }));

export function steed(m) {
  const shape = new Shape(), look = { Main: [COAT, 1], Main_Dark: [COAT, .55], Main_Light: [COAT, 1.25], Muzzle: [COAT, .4], Hair: [HAIR, .5], Hooves: [HORN, 1], Eye_Black: [HORN, .2], Eye_White: [HORN, .6] };
  for (const part of m.coat) { const [mat, k] = look[part.material.replace(/\.\d+$/, '')]; shape.add(Shape.cut(part, () => true, () => ({ mat, colour: [k, k, k].map(x => Math.min(1, x * .8)) }))); }
  const cloth = Shape.cut(m.coat[0], v => v.at.z > -.62 && v.at.z < .36 && v.at.y > 1.08, wear(TEAM, .03, { colour: [.85, .85, .85] }));
  return shape.add(cloth).add(Shape.cut(m.coat[0], v => v.at.z > -.4 && v.at.z < .2 && v.at.y > 1.36, wear(LEATHER, .06)));
}
