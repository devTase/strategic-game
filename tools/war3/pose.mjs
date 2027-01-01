/* One moment of a body. Each bone has its place and how far it turned away from the rest pose, so bodies of a different size can use the same clip. */
import { Matrix4, Quaternion, Vector3 } from 'three';
import { V, worldsAt } from './rig.mjs';

const basis = (along, bend) => { const x = along.clone().normalize(), y = bend.clone().addScaledVector(x, -bend.dot(x)).normalize(); return new Matrix4().makeBasis(x, y, x.clone().cross(y)); };
/** The turn that brings two directions of the rest pose to two new ones. The first one is exact. */
export const turnOf = (along0, bend0, along, bend) => new Quaternion().setFromRotationMatrix(basis(along, bend).multiply(basis(along0, bend0).transpose()));
const UP = V(0, 1, 0), FRONT = V(0, 0, 1);

export class Pose {
  constructor(bones) { this.bones = bones; this.turn = new Map(); this.at = new Map(); for (const [name, b] of bones) { this.turn.set(name, new Quaternion()); this.at.set(name, b.at.clone()); } }

  /** The pose of a clip for these bones. {@code source} is the model of the clip, and {@code from} its skeleton. */
  static of(bones, source, from, clip, time, ground = true) {
    const pose = new Pose(bones), at = worldsAt(source, clip, time), hips = at('pelvis').at, size = bones.get('pelvis').at.y / from.get('pelvis').at.y;
    for (const name of bones.keys()) if (from.has(name)) pose.turn.set(name, at(name).turn.multiply(from.get(name).turn.clone().invert()));
    const step = hips.sub(from.get('pelvis').at).multiplyScalar(size); if (ground) { step.x = 0; step.z *= .3; }
    pose.at.get('pelvis').add(step);
    pose.join('pelvis');
    return pose;
  }

  /** The matrix of a part that turns around an axle. */
  static around(pivot, axis, degrees) { const q = new Quaternion().setFromAxisAngle(axis, degrees * Math.PI / 180); return new Matrix4().compose(pivot.clone().sub(pivot.clone().applyQuaternion(q)), q, new Vector3(1, 1, 1)); }

  children(name) { return [...this.bones].filter(([, b]) => b.parent === name).map(([child]) => child); }
  /** Puts all bones below this one at its end again. */
  join(name) { for (const child of this.children(name)) { this.at.set(child, this.bones.get(child).at.clone().sub(this.bones.get(name).at).applyQuaternion(this.turn.get(name)).add(this.at.get(name))); this.join(child); } return this; }
  /** Turns a bone and all that hangs on it. A body without this bone stays as it is. */
  bend(name, axis, degrees) {
    if (!this.bones.has(name)) return this;
    const q = new Quaternion().setFromAxisAngle(axis, degrees * Math.PI / 180), each = one => { this.turn.get(one).premultiply(q); this.children(one).forEach(each); };
    each(name); return this.join(name);
  }
  move(name, by) { this.at.get(name).add(by); return this.join(name); }

  /** Two bones that reach a place. {@code toward} tells to which side the joint in the middle goes. */
  reach(upper, lower, end, goal, toward, bend0) {
    const rest = n => this.bones.get(n).at, one = rest(lower).clone().sub(rest(upper)), two = rest(end).clone().sub(rest(lower)), a = one.length(), b = two.length();
    const from = this.at.get(upper), way = goal.clone().sub(from), far = Math.min(way.length(), (a + b) * .995), d = way.normalize(), side = toward.clone().addScaledVector(d, -toward.dot(d)).normalize();
    const cos = Math.max(-1, Math.min(1, (a * a + far * far - b * b) / (2 * a * far))), joint = d.clone().multiplyScalar(cos).addScaledVector(side, Math.sqrt(1 - cos * cos)), low = d.clone().multiplyScalar(far).addScaledVector(joint, -a).normalize();
    const fold = low.clone().addScaledVector(joint, -low.dot(joint)); if (fold.lengthSq() < 1e-6) fold.copy(side).negate();
    this.turn.set(upper, turnOf(one, bend0, joint, fold));
    this.turn.set(lower, turnOf(two, bend0, low, fold.clone().addScaledVector(low, -fold.dot(low))));
    return this.join(upper);
  }
  /** The hand goes to {@code goal} and holds a shaft in the direction {@code shaft}. Its knuckles look to {@code knuckles}. */
  hand(side, goal, shaft, knuckles, elbow = V(side === 'l' ? .6 : -.6, -1, -.3)) {
    const out = V(side === 'l' ? 1 : -1, 0, 0);
    this.reach(`upperarm_${side}`, `lowerarm_${side}`, `hand_${side}`, goal, elbow, FRONT);
    this.turn.set(`hand_${side}`, turnOf(FRONT, out, shaft, knuckles));
    // The lower arm takes a part of the turn of the hand, as a real one does.
    const arm = this.turn.get(`lowerarm_${side}`), along = this.at.get(`hand_${side}`).clone().sub(this.at.get(`lowerarm_${side}`)).normalize(), full = turnOf(out, FRONT, along, shaft);
    if (Math.abs(along.dot(shaft.clone().normalize())) < .9) arm.slerp(full, .5);
    return this;
  }
  foot(side, goal, knee = V(side === 'l' ? .5 : -.5, 0, 1)) {
    this.reach(`thigh_${side}`, `calf_${side}`, `foot_${side}`, goal, knee, V(0, 0, -1));
    for (const name of ['foot', 'ball']) this.turn.set(`${name}_${side}`, new Quaternion().setFromAxisAngle(UP, side === 'l' ? .3 : -.3));
    return this.join(`foot_${side}`);
  }

  /** The matrix for the vertices of each bone. */
  matrix(name) { const q = this.turn.get(name); return new Matrix4().compose(this.at.get(name).clone().sub(this.bones.get(name).at.clone().applyQuaternion(q)), q, new Vector3(1, 1, 1)); }
}
