/* What each kind of soldier does. The legs and the back come from the free clips. The arms get new goals here, so they hold shields, spears and bows. */
import { Quaternion } from 'three';
import { V, clip, worldsAt } from './rig.mjs';
import { Pose } from './pose.mjs';
import { GRIP, STRING } from './gear.mjs';

const FPS = 12, Y = V(0, 1, 0), X = V(1, 0, 0), soft = t => t * t * (3 - 2 * t);
/** The value at this moment, between the keys [time, value]. */
function between(t, keys) {
  let i = 0; while (i < keys.length - 2 && keys[i + 1][0] <= t) i++;
  const [a, one] = keys[i], [b, two] = keys[i + 1], k = soft(Math.max(0, Math.min(1, (t - a) / (b - a))));
  return typeof one === 'number' ? one + (two - one) * k : one.clone().lerp(two, k);
}

/** The moments of one clip: {@code pose(t)} with t from 0 to 1. */
export const take = (name, seconds, pose, isLoop = true) => { const count = Math.max(2, Math.round(seconds * FPS)), poses = Array.from({ length: count }, (_, i) => pose(i / (isLoop ? count : count - 1))); if (isLoop) poses.push(poses[0]); return { name, seconds, isLoop, poses }; };

export function actor(m, bones) {
  const cache = new Map(), library = name => { if (!cache.has(name)) { const source = m.fights.root.listAnimations().some(a => a.getName() === name) ? m.fights : m.moves; cache.set(name, { source, clip: clip(source, name) }); } return cache.get(name); };
  const from = m.from, chest = bones.get('spine_03').at;
  return {
    bones, length: name => library(name).clip.length,
    base: (name, t) => { const { source, clip: c } = library(name); return Pose.of(bones, source, from, c, t * c.length); },
    /** A place beside the chest, which moves with it. */
    near: (pose, v, part = 1) => v.clone().addScaledVector(pose.at.get('spine_03').clone().sub(chest), part)
  };
}

const wave = (t, k = 1) => Math.sin(t * k * Math.PI * 2);
const SHIELD = { guard: [V(.1, 1.24, .4), V(0, 1, .08), V(.12, .02, 1)], rest: [V(.36, .98, .2), V(-.25, .2, 1), V(1, .1, .35)], run: [V(.26, 1.16, .3), V(-.1, .9, .35), V(.6, 0, .8)], back: [V(.4, 1.0, .05), V(0, .3, 1), V(1, 0, -.1)] };
const hold = (a, pose, side, [at, shaft, knuckles], more = V(0, 0, 0)) => pose.hand(side, a.near(pose, at.clone().add(more)), shaft, knuckles);

/** Spears: upright in peace, level in a fight. */
const SPEAR = { rest: [V(-.34, 1.05, .2), V(0, 1, .03), V(-.3, 0, 1)], run: [V(-.3, 1.08, .12), V(.02, .62, .8), V(0, -.8, .6)], level: [V(-.27, 1.16, .02), V(.07, .1, 1), V(0, -1, .1)] };
const thrust = (t, high) => [between(t, [[0, V(-.27, 1.16, .02)], [.3, V(-.3, 1.2 + high, -.2)], [.48, V(-.14, 1.3 + high, .5)], [.62, V(-.16, 1.28 + high, .42)], [1, V(-.27, 1.16, .02)]]), V(.07, .1 - high * .3, 1), V(0, -1, .1)];
/** Swords and axes: a blow from above and one from the side. */
const BLADE = { rest: [V(-.33, .93, .12), V(.05, -.35, 1), V(-.2, -1, .2)], run: [V(-.36, 1.12, .12), V(-.1, .7, .6), V(-.2, -.6, 1)], ready: [V(-.3, 1.36, .14), V(.15, .9, .2), V(0, -.2, 1)] };
const above = t => [between(t, [[0, V(-.3, 1.36, .14)], [.3, V(-.3, 1.72, -.06)], [.5, V(-.08, 1.3, .52)], [.62, V(.02, 1.08, .46)], [1, V(-.3, 1.36, .14)]]), between(t, [[0, V(.15, .9, .2)], [.3, V(.1, .5, -.8)], [.5, V(.1, .25, 1)], [.62, V(.3, -.5, .9)], [1, V(.15, .9, .2)]]), between(t, [[0, V(0, -.2, 1)], [.3, V(0, .9, .4)], [.5, V(.1, -.7, .5)], [1, V(0, -.2, 1)]])];
const aside = t => [between(t, [[0, V(-.3, 1.36, .14)], [.3, V(-.55, 1.42, -.05)], [.5, V(-.12, 1.3, .55)], [.64, V(.2, 1.22, .38)], [1, V(-.3, 1.36, .14)]]), between(t, [[0, V(.15, .9, .2)], [.3, V(-.9, .3, -.4)], [.5, V(-.2, .15, 1)], [.64, V(1, .05, .4)], [1, V(.15, .9, .2)]]), V(.1, -.3, 1)];
const turned = (pose, degrees, lean = 0) => pose.bend('spine_01', Y, degrees).bend('spine_01', X, lean);

function shieldBearer(a, weapon, one, two, seconds) {
  const both = (name, left, right) => t => { const pose = a.base(name, t); hold(a, pose, 'l', left, V(0, wave(t, 2) * .008, 0)); return hold(a, pose, 'r', right, V(0, wave(t, 2) * .01, 0)); };
  const blow = (move, twist) => t => { const pose = turned(a.base('Sword_Idle', t), between(t, [[0, -12], [.3, -twist], [.52, twist * .7], [1, -12]]), between(t, [[0, 6], [.3, 0], [.5, 14], [1, 6]])); hold(a, pose, 'l', SHIELD.guard, between(t, [[0, V(0, 0, 0)], [.5, V(.1, -.03, -.1)], [1, V(0, 0, 0)]])); const [at, shaft, knuckles] = move(t); return pose.hand('r', a.near(pose, at, .6), shaft, knuckles); };
  return [
    take('STAND', 2.5, both('Idle_Loop', SHIELD.rest, weapon.rest)), take('GUARD', 1.7, t => { const pose = turned(a.base('Sword_Idle', t), -10, 5); hold(a, pose, 'l', SHIELD.guard); return hold(a, pose, 'r', weapon.level ?? weapon.ready); }),
    take('WALK', a.length('Walk_Loop'), both('Walk_Loop', SHIELD.rest, weapon.rest)), take('RUN', a.length('Jog_Fwd_Loop'), both('Jog_Fwd_Loop', SHIELD.run, weapon.run)),
    take('HIT', seconds, blow(one, 26)), take('HIT2', seconds * 1.15, blow(two, 34)), take('SHOOT', seconds, blow(one, 20)),
    take('FLEE', a.length('Sprint_Loop'), t => hold(a, a.base('Sprint_Loop', t), 'l', SHIELD.back)), ...deaths(a)
  ];
}
function deaths(a) {
  const fall = (turn, left) => t => { const pose = a.base('Death01', t); return turn ? pose.bend('pelvis', Y, turn * soft(t)).move('pelvis', V(left * soft(t), 0, 0)) : pose; };
  return [take('DIE', 1.9, fall(0, 0), false), take('DIE2', 1.7, fall(110, .3), false)];
}

export const spearman = a => shieldBearer(a, SPEAR, t => thrust(t, 0), t => thrust(t, .22), 1.25);
export const swordsman = a => shieldBearer(a, BLADE, above, aside, 1.2);

export function archer(a) {
  const low = [V(.34, .98, .16), V(-.1, .55, .9), V(.3, -1, .2)], string = (pose, at) => { const hand = pose.at.get('hand_l').clone().add(STRING.clone().sub(a.bones.get('hand_l').at).applyQuaternion(pose.turn.get('hand_l'))); pose.turn.set('string', new Quaternion()); pose.at.set('string', at ?? hand); return pose; };
  const held = (name, right) => t => { const pose = a.base(name, t); hold(a, pose, 'l', low); if (right) hold(a, pose, 'r', right); return string(pose); };
  const shoot = t => {
    const pose = turned(a.base('Sword_Idle', t), -52, -5), aim = V(.03, .42, 1).normalize(), at = a.near(pose, V(.03, 1.62, .6), .5), up = V(-.15, 1, -.42);
    pose.bend('neck_01', Y, 46).hand('l', at, up, aim, V(.9, -.6, 0));
    const nock = at.clone().addScaledVector(aim, -.2), cheek = at.clone().addScaledVector(aim, -.62), hip = a.near(pose, V(-.24, 1.05, .0), 1);
    const right = between(t, [[0, nock], [.34, cheek], [.5, cheek], [.55, cheek.clone().add(V(-.08, .02, -.1))], [.74, hip], [1, nock]]);
    pose.hand('r', right, V(.3, 1, -.3), aim, V(-1, .1, -.3));
    return string(pose, t < .51 ? right.clone().addScaledVector(aim, .08) : null);
  };
  const idle = held('Idle_Loop');
  return [take('STAND', 2.5, idle), take('GUARD', 2.5, idle), take('WALK', a.length('Walk_Loop'), held('Walk_Loop')), take('RUN', a.length('Jog_Fwd_Loop'), held('Jog_Fwd_Loop')), take('HIT', 1.2, t => { const pose = a.base('Sword_Idle', t); hold(a, pose, 'l', low); const [at, shaft, k] = above(t); return string(pose.hand('r', a.near(pose, at, .6), shaft, k)); }), take('HIT2', 1.2, idle), take('SHOOT', 2.6, shoot), take('FLEE', a.length('Sprint_Loop'), held('Sprint_Loop')), ...deaths(a).map(d => ({ ...d, poses: d.poses.map(p => string(p)) }))];
}

// --- Riders: the bones of the horse have `h_` before their name

/** A man on the back of a horse. {@code seat} is the place of his hips on a horse that stands. */
export function rider(a, m, seat) {
  const clips = new Map(['Idle', 'Walk', 'Gallop', 'Death', 'Attack_Headbutt'].map(n => [n, clip(m.horse, n)])), steed = m.steed, back = steed.get('Torso').at;
  const horse = (name, t) => { const c = clips.get(name), at = worldsAt(m.horse, c, t * c.length), pose = new Pose(steed); for (const [bone, b] of steed) { const w = at(bone); pose.turn.set(bone, w.turn.multiply(b.turn.clone().invert())); pose.at.set(bone, w.at.multiplyScalar(.5)); } return pose; };
  const sit = (steed, lean) => {
    const pose = new Pose(a.bones), by = steed.at.get('Torso').clone().sub(back); by.z *= .5; pose.move('pelvis', seat.clone().sub(a.bones.get('pelvis').at).add(by)).bend('spine_01', X, lean);
    for (const [side, s] of [['l', 1], ['r', -1]]) pose.foot(side, seat.clone().add(by).add(V(.33 * s, -.74, .06)), V(.55 * s, .1, 1));
    return pose;
  };
  const at = (pose, v) => v.clone().add(pose.at.get('spine_03')).sub(a.bones.get('spine_03').at), set = (pose, side, [p, shaft, k]) => pose.hand(side, at(pose, p), shaft, k);
  const ride = (name, lean, right) => t => { const h = horse(name, t), man = sit(h, lean); set(man, 'l', [V(.3, 1.12, .22), V(-.1, 1, .25), V(.9, 0, .5)]); set(man, 'r', right(t)); return { h, man }; };
  const up = () => [V(-.36, 1.1, .22), V(-.04, 1, .1), V(-.3, 0, 1)], couch = () => [V(-.3, 1.16, .1), V(.05, .02, 1), V(0, -1, .1)], stab = t => [between(t, [[0, V(-.32, 1.5, -.1)], [.45, V(-.2, 1.42, .48)], [1, V(-.32, 1.5, -.1)]]), V(.06, -.32, 1), V(0, -.2, 1)];
  const fall = left => t => { const h = horse('Death', t), k = soft(Math.min(1, t * 1.4)), man = sit(h, -20 * k); man.bend('pelvis', V(0, 0, 1), -95 * left * k).move('pelvis', V(left * .95 * k, -1.18 * k, -.3 * k)); return { h, man }; };
  return [take('STAND', 3.3, ride('Idle', 0, up)), take('GUARD', 3.3, ride('Idle', 4, up)), take('WALK', 1.17, ride('Walk', 2, up)), take('RUN', .58, ride('Gallop', 14, couch)), take('HIT', 1, ride('Attack_Headbutt', 10, stab)), take('HIT2', 1.3, ride('Idle', 10, stab)), take('SHOOT', 1, ride('Idle', 8, stab)), take('FLEE', .58, ride('Gallop', 24, couch)), take('DIE', 1.5, fall(1), false), take('DIE2', 1.5, fall(-1), false)]
    .map(c => ({ ...c, poses: c.poses.map(({ h, man }) => name => name.startsWith('h_') ? h.matrix(name.slice(2)) : man.matrix(name)) }));
}

// --- A machine and the three men around it

export const CREW = [[V(-1.15, 0, -1.3), 25], [V(1.2, 0, -1.1), -30], [V(1.25, 0, .9), 200]];
export function machine(a, pivot) {
  const crew = (names, t) => CREW.map(([at, degrees], i) => a.base(names[i], (t + i * .31) % 1).bend('pelvis', Y, degrees).move('pelvis', at));
  const scene = (names, arm, spread = 0) => t => { const men = crew(names, t); if (spread) men.forEach((p, i) => p.move('pelvis', V(CREW[i][0].x * spread * t, 0, 0))); return { men, arm: typeof arm === 'number' ? arm : arm(t) }; };
  const idle = ['Idle_Loop', 'Idle_FoldArms_Loop', 'Idle_Talking_Loop'], push = ['Push_Loop', 'Push_Loop', 'Walk_Loop'], work = ['Interact', 'Fixing_Kneeling', 'Idle_Loop'];
  const fling = t => between(t, [[0, 0], [.06, 82], [.12, 76], [.2, 76], [.7, 0], [1, 0]]), dead = ['Death01', 'Death01', 'Death01'];
  const bent = (t) => { const s = scene(dead, 30 * t)(0); s.men = CREW.map(([at, degrees]) => a.base('Death01', Math.min(.999, t)).bend('pelvis', Y, degrees).move('pelvis', at)); return s; };
  return [take('STAND', 2.9, scene(idle, 0)), take('GUARD', 2.9, scene(idle, 0)), take('WALK', 1.33, scene(push, 0)), take('RUN', 1.33, scene(push, 0)), take('HIT', 2, scene(work, 0)), take('HIT2', 2, scene(work, 0)), take('SHOOT', 3.9, scene(work, fling)), take('FLEE', 1, scene(['Sprint_Loop', 'Sprint_Loop', 'Sprint_Loop'], 0)), take('DIE', 1.9, bent, false), take('DIE2', 1.9, bent, false)]
    .map(c => ({ ...c, poses: c.poses.map(({ men, arm }) => name => {
      if (name === 'arm') return Pose.around(pivot, X, -arm);
      const [, i, bone] = /^(?:c(\d)_)?(.*)$/.exec(name);
      return i ? men[i].matrix(bone) : Pose.around(V(0, 0, 0), X, 0);
    }) }));
}
export { GRIP };
