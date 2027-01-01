/* How animals move: the bones of an animal with four legs, and its clips. Nothing here comes from a file. */
import { Quaternion } from 'three';
import { V } from './rig.mjs';
import { Pose, turnOf } from './pose.mjs';

export const X = V(1, 0, 0), Y = V(0, 1, 0), Z = V(0, 0, 1), FPS = 10;
export const soft = t => t * t * (3 - 2 * t), wave = (t, k = 1, at = 0) => Math.sin((t * k + at) * Math.PI * 2);
export const turned = (axis, degrees) => new Quaternion().setFromAxisAngle(axis, degrees * Math.PI / 180);
/** The value at this moment, between the keys [time, value]. */
export function keys(t, ...list) {
  let i = 0; while (i < list.length - 2 && list[i + 1][0] <= t) i++;
  const [a, one] = list[i], [b, two] = list[i + 1]; return one + (two - one) * soft(Math.max(0, Math.min(1, (t - a) / (b - a))));
}
/** {@code pace} is the way in metres that the feet make in one second. */
export function film(name, seconds, pose, { isLoop = true, pace } = {}) {
  const count = Math.max(2, Math.round(seconds * FPS)), poses = Array.from({ length: count }, (_, i) => pose(i / (isLoop ? count : count - 1))); if (isLoop) poses.push(poses[0]);
  return { name, seconds, isLoop, poses, ...(pace ? { pace } : {}) };
}
/** Bones from a list of names with [parent, x, y, z]. */
export const rigOf = list => new Map(Object.entries(list).map(([name, [parent, x, y, z]]) => [name, { at: V(x, y, z), parent, turn: new Quaternion() }]));

/** Three joints of a leg. The last one goes to {@code goal}, and the middle one keeps its side. */
export function reach(pose, [a, b, c], goal) {
  const rest = n => pose.bones.get(n).at, one = rest(b).clone().sub(rest(a)), two = rest(c).clone().sub(rest(b)), line = rest(c).clone().sub(rest(a)).normalize(),
    side0 = one.clone().addScaledVector(line, -one.dot(line)).normalize();
  const from = pose.at.get(a), way = goal.clone().sub(from), [p, q] = [one.length(), two.length()], far = Math.max(Math.abs(p - q) * 1.05, Math.min(way.length(), (p + q) * .995)), d = way.normalize();
  const side = side0.clone().applyQuaternion(pose.turn.get(a)); side.addScaledVector(d, -side.dot(d)).normalize();
  const cos = Math.max(-1, Math.min(1, (p * p + far * far - q * q) / (2 * p * far))), joint = d.clone().multiplyScalar(cos).addScaledVector(side, Math.sqrt(1 - cos * cos)),
    low = d.clone().multiplyScalar(far).addScaledVector(joint, -p).normalize();
  pose.turn.set(a, turnOf(one, side0, joint, side)); pose.turn.set(b, turnOf(two, side0, low, side)); pose.join(a);
}

/** The place of a foot in a step: on the ground it goes back, and then it swings to the front. */
function footAt(u, { stride, lift, stance, curl = 40 }) {
  if (u < stance) return { z: stride * (.5 - u / stance), y: 0, pitch: 0 };
  const s = (u - stance) / (1 - stance); return { z: stride * (soft(s) - .5), y: lift * Math.sin(s * Math.PI), pitch: curl * Math.sin(Math.min(1, s * 1.35) * Math.PI) };
}
/** Which foot goes when. */
const WALK = { h_l: 0, f_l: .25, h_r: .5, f_r: .75 }, GALLOP = { h_l: 0, h_r: .1, f_l: .48, f_r: .6 };

export class Walker {
  /** {@code legs} has four points for a front and a back leg of the left side: shoulder, elbow, wrist and paw. */
  constructor({ bones, front, back, step, tails = 0 }) {
    const list = { ...bones }; this.legs = [];
    for (const [name, points, parent] of [['f', front, 'chest'], ['h', back, 'hips']]) for (const side of ['l', 'r']) {
      const k = side === 'l' ? 1 : -1, leg = [1, 2, 3, 4].map(i => `${name}_${side}${i}`); points.forEach(([x, y, z], i) => { list[leg[i]] = [i ? leg[i - 1] : parent, x * k, y, z]; }); this.legs.push([`${name}_${side}`, leg]);
    }
    Object.assign(this, { bones: rigOf(list), step, tails }); this.high = front[0][1];
  }
  pose() { return new Pose(this.bones); }
  /** All feet go to their places. {@code foot(name)} gives how far each one is from its place in the rest. */
  stand(pose, foot = this.foot ?? (() => null)) {
    for (const [name, leg] of this.legs) {
      const { x = 0, y = 0, z = 0, pitch = 0 } = foot(name) ?? {}, paw = this.bones.get(leg[3]).at.clone().add(V(x, y, z)), up = this.bones.get(leg[2]).at.clone().sub(this.bones.get(leg[3]).at),
        q = new Quaternion().setFromAxisAngle(X, pitch * Math.PI / 180);
      reach(pose, leg, paw.clone().add(up.applyQuaternion(q))); pose.turn.set(leg[2], q.clone()); pose.join(leg[2]); pose.turn.set(leg[3], new Quaternion().setFromAxisAngle(X, pitch * 1.3 * Math.PI / 180)); pose.join(leg[3]);
    }
    return pose;
  }
  sway(pose, t, k, lift = 0) { for (let i = 1; i <= this.tails; i++) pose.bend(`tail${i}`, Y, wave(t, 1, -i * .12) * k).bend(`tail${i}`, X, lift / this.tails); return pose; }

  still(t, seconds) {
    const breath = wave(t, Math.round(seconds / 2.6)), pose = this.pose().move('root', V(0, breath * .006 * this.high - .01 * this.high, 0));
    pose.bend('neck', Y, keys(t, [0, 0], [.3, 0], [.42, 22], [.58, 22], [.72, -12], [.85, -12], [1, 0])).bend('neck', X, breath * 1.5);
    return this.stand(this.sway(pose, t, 9));
  }
  walk(t, { nod = 5, ...step }) {
    const { high } = this, pose = this.pose().move('root', V(wave(t) * .012 * high, wave(t, 2) * .018 * high, 0)).bend('root', Z, wave(t) * 2).bend('chest', Y, wave(t, 1, .2) * 4).bend('hips', Y, -wave(t, 1, .2) * 4)
      .bend('neck', X, wave(t, 2, .15) * nod);
    return this.stand(this.sway(pose, t, 12), name => footAt((t + WALK[name]) % 1, step));
  }
  run(t, { leap = .12, ...step }) {
    const { high } = this, pose = this.pose().move('root', V(0, (wave(t, 1, .62) * .5 + .3) * leap * high, 0)).bend('root', X, wave(t, 1, .1) * 7).bend('hips', X, wave(t, 1, .35) * 10).bend('neck', X, -wave(t, 1, .05) * 9);
    return this.stand(this.sway(pose, t, 6, 30), name => footAt((t + GALLOP[name]) % 1, step));
  }
  /** One attack: the animal goes back, and then it bites, pushes with the head or strikes with a paw. */
  hit(t, { way = 'bite', far = .3 }) {
    const { high } = this, back = keys(t, [0, 0], [.3, -.5], [.5, 1], [.66, .7], [1, 0]), pose = this.pose().move('root', V(0, 0, back * far * high)), isBite = way === 'bite';
    if (way === 'paw') {
      const up = keys(t, [0, 0], [.32, 1], [.5, .15], [1, 0]); pose.bend('root', X, -24 * up).move('root', V(0, .16 * up * high, 0)).bend('neck', X, 16 * up).bend('jaw', X, 22 * up);
      return this.stand(pose, name => name === 'f_r' ? { y: keys(t, [0, 0], [.32, .85], [.5, .25], [.7, 0], [1, 0]) * high, z: keys(t, [0, 0], [.32, .25], [.5, .75], [.7, .2], [1, 0]) * high,
        x: keys(t, [0, 0], [.32, -.2], [.5, .25], [1, 0]) * high, pitch: -40 * up } : name === 'f_l' ? { y: up * .3 * high, z: up * .1 * high } : null);
    }
    pose.bend('neck', X, isBite ? keys(t, [0, 0], [.3, -22], [.5, 14], [1, 0]) : keys(t, [0, 0], [.3, 34], [.5, -16], [1, 0])).bend('head', X, isBite ? keys(t, [0, 0], [.3, -14], [.5, 6], [1, 0]) : 0)
      .bend('jaw', X, isBite ? keys(t, [0, 0], [.34, 36], [.5, 4], [1, 0]) : 6);
    return this.stand(pose);
  }
  /** It falls on its side. */
  die(t, wide) {
    const fall = soft(Math.min(1, t * 1.7)), pose = this.pose(); pose.at.get('root').y += (wide - pose.at.get('root').y) * fall - Math.sin(fall * Math.PI) * .03; pose.at.get('root').x += fall * this.high * .25; pose.join('root');
    this.stand(pose, () => null); pose.turn = new Map(this.pose().turn); pose.bend('root', Z, -86 * fall).bend('neck', X, 16 * fall).bend('jaw', X, 14 * fall);
    for (const [name, leg] of this.legs) { const k = name.startsWith('f') ? 1 : -1; pose.bend(leg[0], X, -16 * k * fall).bend(leg[1], X, 20 * k * fall * t); } return pose;
  }
  /** {@code also(pose, name, t)} moves what is not a leg, such as wings or ears. */
  clips({ walk, run, hit, wide, still = 5.2, also = pose => pose }) {
    const way = ({ stride, stance, seconds }) => ({ pace: stride / stance / seconds }), make = film, all = (name, seconds, pose, more) => make(name, seconds, t => also(pose(t), name, t), more);
    return this.list(all, way, { walk, run, hit, wide, still });
  }
  list(film, way, { walk, run, hit, wide, still }) {
    return [film('STAND', still, t => this.still(t, still)), film('WALK', walk.seconds, t => this.walk(t, walk), way(walk)), film('RUN', run.seconds, t => this.run(t, run), way(run)),
      film('HIT', hit.seconds ?? 1.1, t => this.hit(t, hit)), film('DIE', 1.5, t => this.die(t, wide), { isLoop: false })];
  }
}
