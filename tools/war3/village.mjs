/* The people of the town, their tools and what they carry, and the animals of the forest. */
import { V, clip, mesh, open, skeleton, worldsAt } from './rig.mjs';
import { hood, manBones, models, person, plain } from './body.mjs';
import { Pose } from './pose.mjs';
import { actor, take } from './clips.mjs';
import * as gear from './gear.mjs';
import { COAT, GLOW, HAIR, HORN, IRON, LEATHER, LINEN, Shape, TEAM, WOOD, WOOL } from './shape.mjs';

/** Parts that only some villagers have. `town3folk.js` has the same numbers. */
const SACK = 1, BASKET = 3, PICK = 5, HOE = 10, HAMMER = 11, LOGS = 12, LURKER = 13;
const { r } = gear.GRIP, hand = (mat, group, colour = [1, 1, 1]) => ({ mat, bone: 'hand_r', group, colour });
const shaft = (from, to, thick, n, group) => Shape.bar([V(r.x, r.y, r.z + from), V(r.x, r.y, r.z + to)], thick, Math.max(3, n / 2 | 0), hand(WOOD, group));

/** An iron head that lies across the end of the shaft: points of [away from the shaft, along it, thickness]. */
function head(points, group, wide = .02) {
  return Shape.grid(points.length - 1, 4, (u, v) => { const [x, z, thick] = points[Math.round(u * (points.length - 1))], a = v * Math.PI * 2; return V(r.x - x, r.y + Math.sin(a) * wide, r.z + z + Math.cos(a) * thick); }, hand(IRON, group), true);
}
const pick = n => shaft(-.25, .62, .016, n, PICK).add(head([[-.27, .5, .002], [-.14, .57, .014], [0, .6, .024], [.14, .57, .014], [.27, .5, .002]], PICK));
const hoe = n => shaft(-.45, .85, .015, n, HOE).add(head([[-.03, .84, .012], [.05, .84, .014], [.17, .78, .045], [.19, .76, .05]], HOE, .012));
const hammer = n => shaft(-.1, .27, .014, n, HAMMER).add(Shape.box([r.x - .07, r.y - .026, r.z + .25], [r.x + .06, r.y + .026, r.z + .305], hand(IRON, HAMMER)));

const front = (mat, group, colour) => ({ mat, bone: 'spine_03', group, colour });
const sack = n => Shape.lathe([[.01, -.19], [.15, -.17], [.19, -.04], [.16, .1], [.06, .17], [.08, .22], [.01, .21]], n, front(LINEN, SACK, [.72, .66, .56])).move(0, 1.17, .36);
const basket = n => Shape.lathe([[.01, -.13], [.14, -.13], [.2, .08], [.185, .09], [.01, .05]], n, front(WOOD, BASKET, [1, .9, .7])).move(0, 1.1, .36);
function logs(n) { const shape = new Shape(); for (const [y, z, k] of [[1.08, .3, .07], [1.07, .43, .065], [1.19, .36, .068]]) shape.add(Shape.bar([V(-.42, y, z), V(.44, y + .015, z)], k, Math.max(4, n / 2 | 0), front(WOOD, LOGS, [.44, .4, .36]))).add(Shape.lathe([[.001, .002], [k, 0]], Math.max(4, n / 2 | 0), front(LINEN, LOGS, [.5, .41, .3])).each(v => ({ at: V(.44 + v.at.y, y + .015 + v.at.x, z + v.at.z), normal: V(1, 0, 0) }))); return shape; }

/** What the lurker has on his long way: a staff, a lantern in the left hand, a cloak and a pack with a blanket. */
function journey(n, home, l) {
  const side = (mat, colour) => ({ mat, bone: 'hand_l', group: LURKER, colour }), back = (mat, colour) => ({ mat, bone: 'spine_03', group: LURKER, colour }), few = Math.max(4, n / 2 | 0);
  const along = (line, look) => Shape.lathe(line, few, look).each(v => ({ at: V(l.x + v.at.y, l.y - v.at.x, l.z + v.at.z), normal: V(v.normal.y, -v.normal.x, v.normal.z) }));
  const shape = shaft(-1.12, .78, .017, n, LURKER).move(home.x, home.y, home.z);
  shape.add(along([[.008, .02], [.008, .14]], side(IRON))).add(along([[.02, .13], [.075, .17], [.07, .185]], side(IRON, [.5, .5, .5]))).add(along([[.05, .185], [.055, .24], [.05, .3]], side(GLOW))).add(along([[.07, .3], [.07, .325], [.001, .325]], side(IRON, [.5, .5, .5])));
  shape.add(gear.cloak(n).each(() => ({ mat: LINEN, group: LURKER, colour: [.25, .32, .18] })));
  shape.add(Shape.box([-.17, 1.06, -.42], [.17, 1.46, -.2], back(LEATHER, [1.3, 1.2, 1]))).add(Shape.bar([V(-.25, 1.5, -.3), V(.25, 1.5, -.3)], .075, few, back(LINEN, [.55, .48, .38])));
  return shape;
}

export async function villagers(folder, sex, levels) {
  const m = await models(folder, sex), bones = manBones(m.bones), { isWoman } = m, home = bones.get('hand_r').at.clone().add(V(-.075, -.035, .01)).sub(r);
  const make = level => {
    const [n, count] = levels[level], [skin, clothes] = person(m); clothes.add(hood(m).each(() => ({ mat: isWoman ? LINEN : WOOL }))); const shape = plain(skin.weld().simpler(count * .42).add(clothes.weld().simpler(count * .58)), bones);
    shape.add(gear.belt(n)).add(gear.skirt(n, isWoman ? WOOL : TEAM, isWoman ? .2 : .62)); if (isWoman) shape.add(apron(n));
    for (const tool of [gear.axe(n), pick(n), hoe(n), hammer(n)]) shape.add(tool.move(home.x, home.y, home.z));
    if (!isWoman) shape.add(journey(n, home, bones.get('hand_l').at.clone().add(V(.075, -.035, .01)))); return shape.add(sack(n)).add(basket(n)).add(logs(n));
  };
  return { names: [...bones.keys()], clips: isWoman ? work(actor(m, bones)) : [...work(actor(m, bones)), ...wander(actor(m, bones))], make };
}
/** The cloth in the colour of the town. */
const apron = n => { const half = gear.skirt(n, TEAM, .5, .012); return half.each(v => ({ at: v.at.clone().setZ(v.at.z > 0 ? v.at.z : v.at.z * .96) })); };

const X = V(1, 0, 0);
/** What villagers do all day. The names are the ones in `town3folk.js`. */
function work(a) {
  const loop = (name, clip, change = p => p) => take(name, a.length(clip), t => change(a.base(clip, t), t)), one = (name, clip, seconds) => take(name, seconds, t => a.base(clip, t), false);
  const strike = (low, far) => (pose, t) => {
    const k = t < .45 ? t / .45 : t < .58 ? 1 - (t - .45) / .13 : 0, at = V(-.24, 1.28 - low + .42 * k, .46 + far - .25 * k); return pose.hand('r', a.near(pose, at, .8), V(.15, .25 + k, 1 - k * .9), V(0, -.6 + k, 1));
  };
  return [loop('STAND', 'Idle_Loop'), loop('TALK', 'Idle_Talking_Loop'), loop('WALK', 'Walk_Loop'), loop('RUN', 'Jog_Fwd_Loop'), loop('CARRY', 'Walk_Carry_Loop'), loop('CHOP', 'TreeChopping_Loop'), loop('MINE', 'TreeChopping_Loop', p => p.bend('spine_01', X, 24)),
    loop('REAP', 'Farm_Harvest'), loop('SOW', 'Farm_PlantSeed'), take('BUILD', 1.1, t => strike(0, 0)(a.base('Idle_Loop', t), t)), take('KNEEL', 1.1, t => strike(.5, .05)(a.base('Fixing_Kneeling', .5), t)),
    take('HIT', 1.2, t => strike(-.1, .1)(a.base('Sword_Idle', t), t)), one('DIE', 'Death01', 1.9)];
}

/** The lurker leans on his staff. On his way he puts it on the ground at each second step. */
function wander(a) {
  const hold = (base, seconds, move) => t => { const pose = a.base(base, t), swing = move * Math.sin(t / seconds * Math.PI * 2); return pose.hand('r', a.near(pose, V(-.3, 1.22 + Math.abs(swing) * .3, .3 + swing), .8), V(.05, 1, .12 - swing * .8), V(0, 0, 1)); };
  const still = a.length('Idle_Loop'), run = a.length('Jog_Fwd_Loop'); return [take('LEAN', still, hold('Idle_Loop', still, 0)), take('WANDER', run, hold('Jog_Fwd_Loop', run, .16))];
}

// --- Animals

const COATS = {
  DEER: { scale: .42, fur: { Main: [COAT, .9], Main_Dark: [COAT, .5], Main_Light: [COAT, 1.25], Hooves: [HORN, .8], Eye_Lighter: [HORN, .6], Eye_Black: [HORN, .2], Eye_White: [HORN, .6] } },
  WOLF: { scale: .34, fur: { Main: [COAT, .62], Main_Light: [COAT, 1.05], Eyes_Black: [HORN, .2], Nose: [HORN, .2] } }
};
export async function beast(file, name, levels) {
  const model = await open(file), { scale, fur } = COATS[name], bones = skeleton(model, scale), parts = await mesh(model, { scale }), names = [...bones.keys()].slice(0, 60);
  const make = level => {
    const shape = new Shape(); for (const part of parts) { const [mat, k] = fur[part.material.replace(/\.\d+$/, '')] ?? [HAIR, .5]; shape.add(Shape.cut(part, () => true, () => ({ mat, colour: [k, k, k].map(x => Math.min(1, x * .8)) }))); }
    return shape.weld().simpler(levels[level][1]);
  };
  const film = (to, from, isLoop = true) => { const c = clip(model, from); return take(to, c.length, t => { const at = worldsAt(model, c, t * c.length), pose = new Pose(bones); for (const [bone, b] of bones) { const w = at(bone); pose.turn.set(bone, w.turn.multiply(b.turn.clone().invert())); pose.at.set(bone, w.at.multiplyScalar(scale)); } return pose; }, isLoop); };
  const hit = name === 'DEER' ? 'Attack_Headbutt' : 'Attack', find = one => model.root.listAnimations().map(a => a.getName()).find(n => n === one || n.endsWith(`|${one}`));
  return { names, make, clips: [film('STAND', find('Idle')), film('EAT', find('Eating')), film('WALK', find('Walk')), film('RUN', find('Gallop')), film('HIT', find(hit)), film('DIE', find('Death'), false)] };
}
