/* The wings of the great dragon: an arm, a hand with four long fingers, and the skin between them. They fold like a sail. */
import { Quaternion } from 'three';
import { HIDE, PLAIN, SCALE, Shape } from './shape.mjs';
import { V } from './rig.mjs';
import { turnOf } from './pose.mjs';
import { Z } from './gait.mjs';
import { sides, spike } from './wildlife.mjs';

const ARM = V(.24, 1.7, .36), ELBOW = V(1.05, 2.02, -.1), WRIST = V(2.05, 2.22, .52), BODY = V(.2, 1.34, -.95);
const TIPS = [V(4.75, 2.3, -.3), V(4.1, 2.02, -1.65), V(3.05, 1.84, -2.55), V(1.75, 1.72, -2.75)];
const mirror = (p, k) => V(p.x * k, p.y, p.z);
/** The bones of both wings, for the list of a walker. */
export const BEARING = Object.fromEntries(sides.flatMap(([s, k]) => [[`arm_${s}`, 'chest', ARM], [`low_${s}`, `arm_${s}`, ELBOW], ...TIPS.map((_, i) => [`fin${i}_${s}`, `low_${s}`, WRIST])].map(([name, parent, p]) => [name, [parent, ...mirror(p, k).toArray()]])));

const UP = V(0, 1, 0), FOLD = [V(.34, .58, -.74), V(.02, .58, .81), V(.1, -.06, -.99), V(.13, -.17, -.97), V(.16, -.29, -.94), V(.18, -.42, -.89)];
const REST = [ELBOW.clone().sub(ARM), WRIST.clone().sub(ELBOW), ...TIPS.map(tip => tip.clone().sub(WRIST))], NAMES = ['arm', 'low', 'fin0', 'fin1', 'fin2', 'fin3'];
/** How far each part turns to come from the open wing to the folded one. The upper side of the skin then looks to the other wing. */
const FOLDS = new Map(sides.map(([s, k]) => [s, REST.map((rest, i) => turnOf(mirror(rest, k), UP, mirror(FOLD[i], k), V(-.88 * k, .45, 0)))]));

/** {@code open} is 0 for folded wings and 1 for open ones, {@code beat} lifts them, and {@code bend} makes the ends come later. */
export function spread(pose, open, beat, bend = 0) {
  const chest = pose.turn.get('chest');
  for (const [s, k] of sides) {
    NAMES.forEach((name, i) => {
      const far = [.62, 1, 1.18, 1.14, 1.08, 1.0][i], lag = [0, .4, 1, 1, .9, .7][i], lift = new Quaternion().setFromAxisAngle(Z, k * (beat * far + bend * lag) * .9);
      pose.turn.set(`${name}_${s}`, new Quaternion().slerp(FOLDS.get(s)[i], 1 - open).premultiply(lift).premultiply(chest));
    });
    pose.join(`arm_${s}`); pose.join('chest');
  }
  return pose;
}

const mix = (a, b, t) => a.clone().lerp(b, t);
/** The skin between two lines. Its free end goes in, as cloth between the sticks of a tent. */
function sail(one, two, bonesOf, look, { deep = .2, sag = .05 } = {}) {
  const cloth = Shape.grid(8, 8, (u, v) => {
    const p = mix(one(u), two(u), v), pull = Math.sin(v * Math.PI); p.lerp(mix(one(0), two(0), v), pull * u ** 3 * deep); p.y -= pull * sag * (1 - u * .4) * Math.sin(Math.min(1, u * 1.2) * Math.PI); return p;
  }, { ...look, bone: bonesOf }, true);
  // The skin is darker and thicker near the hand.
  return cloth.each(v => ({ colour: look.colour.map(x => x * (.55 + .45 * Math.min(1, v.at.distanceTo(one(0)) / 1.6))) }));
}
/** How near a point is to each of two lines, as the weight of their bones. */
function between(lines) {
  return p => {
    const far = lines.map(([bone, a, b]) => { const d = b.clone().sub(a), t = Math.max(0, Math.min(1, p.clone().sub(a).dot(d) / d.lengthSq())); return [bone, p.distanceTo(a.clone().addScaledVector(d, t))]; }), sum = far.reduce((s, [, d]) => s + 1 / (d + .012) ** 1.6, 0);
    return far.map(([bone, d]) => [bone, 1 / (d + .012) ** 1.6 / sum]).filter(([, w]) => w > .03);
  };
}

/** One wing with its bones, its claw and its skin. */
function pinion(s, k, { skin, arm, horn }) {
  const [a, e, w, b] = [ARM, ELBOW, WRIST, BODY].map(p => mirror(p, k)), tips = TIPS.map(p => mirror(p, k)), name = n => `${n}_${s}`, bow = (tip, t) => mix(w, tip, t).add(V(0, .16 * Math.sin(t * Math.PI), 0));
  const bar = (bone, points, thick, n = 8) => Shape.bar(points, thick, n, { mat: SCALE, bone, colour: arm });
  const parts = [bar(name('arm'), [mix(a, b, .1), mix(a, e, .35).add(V(0, .03, 0)), mix(a, e, .8), e], [.17, .135, .085, .08]), bar(name('low'), [e, mix(e, w, .3), mix(e, w, .8), w], [.08, .085, .055, .062]),
    ...tips.map((tip, i) => bar(name(`fin${i}`), [0, .1, .34, .66, 1].map(t => bow(tip, t)), [.055, .04, .03, .02, .004], 6)),
    spike(name('low'), [w, w.clone().add(V(.03 * k, .14, .12)), w.clone().add(V(.02 * k, .2, .27)), w.clone().add(V(0, .16, .38))].map(p => p.toArray()), .05, { mat: PLAIN, colour: horn }, 6)];
  const look = { mat: HIDE, colour: skin }, finger = i => [name(`fin${i}`), w, tips[i]];
  for (let i = 0; i < 3; i++) parts.push(sail(u => bow(tips[i], u), u => bow(tips[i + 1], u), between([finger(i), finger(i + 1)]), look));
  // From the last finger to the arm and the body.
  const inner = u => u < .5 ? mix(w, e, u * 2) : mix(e, mix(a, b, .9), u * 2 - 1);
  const near = between([finger(3), [name('low'), e, w], [name('arm'), a, e], ['hips', b, b.clone().add(V(0, 0, -.1))], ['chest', a, mix(a, b, .6)]]);
  parts.push(sail(u => bow(tips[3], u), inner, near, look, { deep: .1, sag: .1 }), sail(u => mix(e, a, u), u => mix(e, mix(a, b, .9), u), near, look, { deep: 0, sag: .04 }));
  return parts;
}
export const pinions = look => sides.flatMap(([s, k]) => pinion(s, k, look));
