/* Wax, its flames and its candles: for the boar, the worm and the house of the story. */
import { EMBER, PLAIN, Shape } from './shape.mjs';
import { spots } from './clay.mjs';

export const WAX = (p, n) => { const k = .8 + .4 * spots(p.x * 6, p.y * 12, p.z * 6); return [.5 * k, .42 * k, .27 * k]; };
const FLAME = { mat: EMBER, colour: [1, .34, .05] };
export const flame = (bone, [x, y, z], r) => Shape.lathe([[.001, r * 3.4], [r * .45, r * 2], [r * .8, r * .9], [r * .55, r * .2], [.001, 0]], 7, { ...FLAME, bone }).move(x, y, z);
/** {@code bone} gives the bone for a place along the back, and the list has [x, y, z, height, radius]. */
export const candles = (bone, list) => list.flatMap(([x, y, z, tall, r]) => [Shape.lathe([[.001, tall], [r * .7, tall], [r, tall * .85], [r * .95, tall * .3], [r * 1.5, .0], [r * 1.3, -.05]], 8, { mat: PLAIN, bone: bone(z), colour: [.58, .5, .34] }).move(x, y, z),
  flame(bone(z), [x, y + tall + .012, z], r * .5)]);
