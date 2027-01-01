/* Wings of skin with fingers, for dragons and demons, and how all wings move. */
import { HIDE, Shape } from './shape.mjs';
import { V } from './rig.mjs';
import { Y, Z } from './gait.mjs';
import { sides } from './wildlife.mjs';

/** A wing with fingers and skin. {@code bones} are the inner and the outer part, and {@code root} where it starts. */
export function wing(bones, root, k, { size = 1, skin = [.09, .02, .015], arm = [.05, .03, .026], mat = HIDE, fingers = 4 } = {}) {
  const P = (x, y, z) => V(root.x + k * x * size, root.y + y * size, root.z + z * size), elbow = P(.42, .28, -.06), wrist = P(.9, .36, 0),
    on = p => { const t = Math.max(0, Math.min(1, (Math.abs(p.x - root.x) / size - .3) / .25)); return [[bones[0], 1 - t], [bones[1], t]].filter(b => b[1] > .01); },
      parts = [Shape.bar([P(0, 0, 0), elbow, wrist], [.05 * size, .038 * size, .026 * size], 7, { mat, bone: on, colour: arm })];
  const tips = Array.from({ length: fingers }, (_, i) => { const a = .25 - i * (1.55 / (fingers - 1)) - .15; return P(.9 + Math.cos(a) * (1.0 - i * .1), .36 + Math.sin(a) * (1.02 - i * .05), -.06 - i * .05); }),
    base = P(.06, -.34, -.05);
  for (const tip of tips) parts.push(Shape.bar([wrist, wrist.clone().lerp(tip, .5).add(V(0, .05 * size, .01)), tip], [.02 * size, .014 * size, .003], 5, { mat, bone: on, colour: arm }));
  const edges = [[wrist, tips[0]], ...tips.slice(1).map(tip => [wrist, tip]), [elbow, base]];
  for (let i = 0; i < edges.length - 1; i++) { const [[a, b], [c, d]] = [edges[i],
    edges[i + 1]]; parts.push(Shape.grid(6, 5, (u, v) => { const one = a.clone().lerp(b, u),
      two = c.clone().lerp(d, u); return one.lerp(two, v).lerp(wrist, Math.sin(v * Math.PI) * u * u * .16).add(V(0, u > .6 ? 0 : .05 * size * Math.sin(u * 1.6 * Math.PI) * (a === c ? 1 : .3), 0));
      }, { mat, bone: on, colour: skin }, true)); }
  parts.push(Shape.grid(5, 5, (u, v) => P(0, 0, 0).lerp(elbow, u).lerp(base.clone(), v * (1 - u * .85)).lerp(wrist, v * u * .1), { mat, bone: on, colour: skin }, true)); return parts;
}
export const WINGS = { wing_l: ['spine_03', .09, .12, -.16], wing_r: ['spine_03', -.09, .12, -.16], tip_l: ['wing_l', .42, .28, -.06], tip_r: ['wing_r', -.42, .28, -.06] };
/** Folds the wings back, and beats them. {@code open} is 0 for folded. */
export const flap = (pose, open, beat, size = 1) => { for (const [s, k] of sides) pose.bend(`wing_${s}`, Y, k * (1 - open) * 62).bend(`wing_${s}`, Z, k * (beat * 42 * size + (1 - open) * 18))
  .bend(`tip_${s}`, Y, k * (1 - open) * 40).bend(`tip_${s}`, Z, k * beat * 22); return pose; };
