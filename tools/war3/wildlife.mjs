/* Animals with four legs: bears, boars and all others. Lengths are in metres, and each one looks to +Z. */
import { FUR, PLAIN, Shape, TEAM } from './shape.mjs';
import { V } from './rig.mjs';
import { Clay, spots } from './clay.mjs';
import { Walker, X, turned } from './gait.mjs';
import { candles, WAX } from './wax.mjs';

export const LEVELS = [2700, 900, 320, 110], FAR = 56;
export const sides = [['l', 1], ['r', -1]];
/** A tooth, a horn or a claw: a bar that ends in a point. */
export function spike(bone, points, thick, look = {}, n = 6) { const list = points.map(p => V(...p)); return Shape.bar(list, list.map((_, i) => thick * Math.max(.02, 1 - (i / (list.length - 1)) ** 1.3)), n,
  { mat: PLAIN, bone, colour: [.42, .36, .26], ...look }); }
export const eye = (bone, [x, y, z], r, look = {}) => Shape.lathe([[.01, r], [r * .7, r * .7], [r, 0], [r * .7, -r * .7], [.01, -r]], 7, { mat: PLAIN, bone, colour: [.012, .009, .008], ...look }).move(x, y, z);

/** Only a tame animal has the parts of this group. */
export const TAME = 1;
/** A band of cloth in the colour of the town. */
export function ring(bone, [x, y, z], rx, ry, wide, tilt = 0, group = 0) {
  const turn = turned(X, tilt), middle = V(x, y, z), place = (u, v) => V(Math.sin(u * Math.PI * 2) * rx, Math.cos(u * Math.PI * 2) * ry, (v - .5) * wide).applyQuaternion(turn).add(middle);
  return Shape.grid(16, 2, place, { mat: TEAM, bone, group, colour: [1, 1, 1] }, true);
}

/** The coat of an animal: darker above, lighter below, with soft spots. */
export const coat = (base, { belly = 1.35, back = .8, patch = .35, grain = 4 } = {}) => (p,
  n) => { const k = (n.y > 0 ? 1 + (back - 1) * n.y : 1 - (belly - 1) * n.y) * (1 - patch / 2 + patch * spots(p.x * grain, p.y * grain, p.z * grain)); return base.map(x => x * k); };

/** The skin of an animal around the bones of a walker. */
export function hide(walker, clay, { legs, more }) {
  const at = name => walker.bones.get(name).at;
  for (const [name, leg] of walker.legs) { const thick = legs[name[0]]; for (let i = 0; i < 3; i++) clay.limb(leg[i], at(leg[i]), at(leg[i + 1]), thick[i], thick[i + 1]); const paw = at(leg[3]),
    k = name.endsWith('l') ? 1 : -1; legs.paw?.(clay, leg[3], paw, k); }
  more(clay, at); return clay;
}
/** {@code most} has the triangles of the body for each distance, and {@code keep} which part of the other forms stays. */
function levelsOf(body, parts, { most = [...LEVELS, FAR], keep = [1, .6, .25, .12, .06] } = {}) {
  return most.map((count, i) => {
    const shape = new Shape().add(body.simpler(count));
    for (const part of parts) shape.add(part.thinner(Math.max(4, part.faces.length / 3 * keep[i])));
    return shape;
  });
}
/** All distances of one animal. The file has the root of each colour, so dark ones keep their steps. */
export function beast(walker, clay, parts, clips, detail) {
  const shapes = levelsOf(clay.shape(), parts, detail);
  for (const v of new Set(shapes.flatMap(s => s.vertices))) v.colour = v.colour.map(x => Math.sqrt(Math.max(0, x)));
  return { names: [...walker.bones.keys()], clips, make: i => shapes[i] };
}

export const claws = (bone, { x, y, z }, k, n, wide, long, thick) => Array.from({ length: n },
  (_, i) => { const a = (i / (n - 1) - .5) * wide; return spike(bone, [[x + a, y + long * .25, z], [x + a * 1.1, y + long * .22, z + long * .6], [x + a * 1.15, y - long * .1, z + long]], thick, { colour: [.07, .06, .05] }, 5); });

export function bear() {
  const walker = new Walker({
    bones: { root: [null, 0, .98, 0], hips: ['root', 0, .98, -.45], chest: ['root', 0, 1.02, .3], neck: ['chest', 0, 1.14, .62], head: ['neck', 0, 1.18, .98], jaw: ['head', 0, 1.1, 1.06],
      tail1: ['hips', 0, 1.06, -.86] }, tails: 1,
    front: [[.24, .98, .48], [.27, .55, .38], [.25, .16, .44], [.25, .07, .54]], back: [[.2, .92, -.5], [.25, .52, -.34], [.22, .17, -.66], [.22, .07, -.54]]
  });
  const clay = new Clay({ cell: .032, melt: .16, rough: .028, grain: 11, look: { mat: FUR, colour: coat([.105, .058, .03], { belly: .9, back: 1.15, patch: .5 }) } }), muzzle = coat([.2, .135, .08], { belly: 1, back: .8 });
  hide(walker, clay, {
    legs: { f: [.2, .155, .115, .1], h: [.27, .17, .11, .1], paw: (c, bone, { x, y, z }) => c.ball(bone, [x, y + .015, z + .05], [.125, .08, .17], { melt: .08 }) },
    more: c => c.limb('hips', [0, 1, -.6], [0, 1, -.1], .39, .43, { wide: [.95, 1, 1] }).limb('chest', [0, 1.03, -.1], [0, 1.02, .45], .44, .37, { wide: [.88, 1, 1] }).ball('chest', [0, 1.34, .28], [.24, .2, .32])
      .ball('hips', [0, 1.04, -.66], [.33, .33, .3])
      .limb('neck', [0, 1.1, .5], [0, 1.16, .86], .31, .23).ball('head', [0, 1.2, 1.0], [.2, .18, .2]).limb('head', [0, 1.14, 1.12], [0, 1.1, 1.31], .115, .078, { colour: muzzle, melt: .09 })
        .limb('jaw', [0, 1.06, 1.06], [0, 1.035, 1.27], .075, .05, { colour: muzzle, melt: .03 }).ball('head', [0, 1.135, 1.375], [.04, .03, .03], { melt: .02, colour: [.015, .012, .01] })
      .ball('head', [.15, 1.37, .96], [.062, .07, .035], { melt: .05 }).ball('head', [-.15, 1.37, .96], [.062, .07, .035], { melt: .05 }).ball('tail1', [0, 1.08, -.95], [.07, .09, .08])
  });
  const at = n => walker.bones.get(n).at, parts = [eye('head', [.088, 1.215, 1.165], .019), eye('head', [-.088, 1.215, 1.165], .019), ring('neck', [0, 1.13, .74], .285, .29, .09, -8, TAME)];
  for (const [side, k] of sides) { for (const leg of ['f', 'h']) { const p = at(`${leg}_${side}4`); parts.push(...claws(`${leg}_${side}4`, { x: p.x, y: .05, z: p.z + .19 }, k, 5, .17, .085, .014)); } parts.push(spike('head',
    [[.042 * k, 1.07, 1.3], [.044 * k, 1.03, 1.305], [.04 * k, 1.0, 1.295]], .012)); }
  return beast(walker, clay, parts, walker.clips({ walk: { seconds: 1.15, stride: .8, lift: .16, stance: .62 }, run: { seconds: .62, stride: 1.35, lift: .28, stance: .36 }, hit: { way: 'paw', seconds: 1.3 }, wide: .4 }));
}

export function boar({ isWax = false } = {}) {
  const walker = new Walker({
    bones: { root: [null, 0, .66, 0], hips: ['root', 0, .64, -.3], chest: ['root', 0, .7, .2], neck: ['chest', 0, .74, .4], head: ['neck', 0, .7, .62], jaw: ['head', 0, .6, .68], tail1: ['hips', 0, .74, -.58],
      tail2: ['tail1', 0, .6, -.64] }, tails: 2,
    front: [[.14, .6, .3], [.16, .36, .24], [.14, .14, .29], [.14, .03, .31]], back: [[.13, .58, -.36], [.16, .38, -.24], [.13, .19, -.44], [.13, .03, -.38]]
  });
  const clay = new Clay({ cell: .022, melt: .1, rough: .02, grain: 16, look: isWax ? { mat: PLAIN, colour: WAX } : { mat: FUR, colour: coat([.075, .052, .036], { belly: .9, back: .7, patch: .5, grain: 7 }) } }),
    snout = isWax ? WAX : coat([.11, .075, .058]);
  hide(walker, clay, {
    legs: { f: [.13, .07, .042, .04], h: [.17, .09, .045, .04], paw: (c, bone, { x, y, z }) => c.limb(bone, [x, y + .03, z + .01], [x, .03, z + .03], .038, .045, { melt: .03, mat: PLAIN, colour: [.03, .024, .02] }) },
    more: c => c.limb('hips', [0, .68, -.4], [0, .68, 0], .24, .28, { wide: [.82, 1, 1] }).limb('chest', [0, .7, 0], [0, .7, .32], .29, .28, { wide: [.8, 1.06, 1] }).ball('chest', [0, .92, .22], [.11, .13, .26])
      .limb('neck', [0, .74, .36], [0, .72, .56], .25, .19, { wide: [.85, 1, 1] }).limb('head', [0, .71, .6], [0, .6, .86], .155, .075, { melt: .07 }).limb('head', [0, .6, .84], [0, .555, 1.0], .07, .058, { colour: snout })
        .limb('jaw', [0, .58, .68], [0, .515, .9], .075, .04, { melt: .03 }).ball('head', [0, .55, 1.02], [.058, .056, .018], { melt: .015, colour: [.05, .034, .03] })
      .limb('tail1', [0, .74, -.6], [0, .6, -.66], .022, .016, { melt: .03 }).limb('tail2', [0, .6, -.66], [0, .48, -.67], .016, .024, { melt: .02 }).ball('head', [.105, .86, .58], [.045, .085, .028], { melt: .03 })
        .ball('head', [-.105, .86, .58], [.045, .085, .028], { melt: .03 })
  });
  const parts = [ring('neck', [0, .73, .49], .2, .235, .07, 5, TAME)];
  for (const [, k] of sides) parts.push(eye('head', [.088 * k, .715, .735], .013), spike('jaw', [[.055 * k, .53, .87], [.095 * k, .55, .9], [.11 * k, .6, .89], [.1 * k, .655, .86]], .015));
  if (isWax) { parts.push(...candles(z => z > .36 ? 'neck' : z > -.05 ? 'chest' : 'hips', [[0, .95, .3, .2, .045], [.1, .93, .12, .14, .04], [-.09, .93, .05, .24, .045], [.03, .9, -.14, .17, .04], [-.1, .86, -.3, .12, .036], [.09, .86, -.32, .2, .04]])); for (let i = 0; i < 18; i++) { const k = i % 2 ? 1 : -1,
    z = .5 - i * .055, y = .58 - (i % 3) * .03; parts.push(spike(z > -.05 ? 'chest' : 'hips', [[k * .2, y + .1, z], [k * .2, y, z], [k * .17, y - .13 - (i % 4) * .03, z]], .024, { colour: [.5, .42, .27] }, 5)); } }
  // The hard hair along the back.
  if (!isWax) for (let i = 0; i < 26; i++) { const t = i / 25, z = .56 - t * .9, y = .92 + Math.sin(Math.min(1, t * 1.6) * Math.PI) * .115 - t * .02,
    x = ((i * 7) % 5 - 2) * .012; parts.push(spike(z > .36 ? 'neck' : z > -.05 ? 'chest' : 'hips', [[x, y - .05, z], [x * 1.5, y + .06, z - .05], [x * 2, y + .1, z - .12]], .016, { mat: FUR, colour: [.035, .025, .02] }, 3)); }
  return beast(walker, clay, parts, walker.clips({ walk: { seconds: .8, stride: .52, lift: .09, stance: .6 }, run: { seconds: .46, stride: .95, lift: .16, stance: .36 }, hit: { way: 'butt', far: .55 }, wide: .24 }));
}
