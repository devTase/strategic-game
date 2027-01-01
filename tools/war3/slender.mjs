/* Animals with slim legs: cat, lynx, badger, fox, ram and unicorn. They share one plan, and each one has its own numbers. */
import { FUR, PLAIN, Shape, TEAM } from './shape.mjs';
import { V } from './rig.mjs';
import { Clay, spots } from './clay.mjs';
import { Walker } from './gait.mjs';
import { beast, claws, coat, eye, hide, sides, spike } from './wildlife.mjs';

/** The plan. {@code high} is the height of the shoulder, and all other numbers are parts of it. */
export function slim({ high: h, long = 1.1, leg = [.1, .06, .042, .04], thigh = [.17, .085, .045, .042], chest = .25, waist = .2, flat = .8, neck = [.24, .28, .15, .12], tail = [], tails = tail.length - 1, tailParent = 'hips',
  paw = .055, paint, paws = paint, dark = [.012, .01, .009], rough = .012, grain = 20, head, more = () => [], gaits = {}, also }) {
  const w = chest * .55, c = long * .42, b = -long * .5, top = .82,
    bones = { root: [null, 0, top, 0], hips: ['root', 0, top, b + .1], chest: ['root', 0, top, c - .12], neck: ['chest', 0, top + .1, c + .06], head: ['neck', 0, top + .1 + neck[0], c + .06 + neck[1]] };
  bones.jaw = ['head', 0, bones.head[2] - .05, bones.head[3] + .06]; tail.slice(0, -1).forEach(([y, z], i) => { bones[`tail${i + 1}`] = [i ? `tail${i}` : tailParent, 0, y, z]; });
  const scaled = Object.fromEntries(Object.entries(bones).map(([name, [parent, ...at]]) => [name, [parent, ...at.map(x => x * h)]])), S = list => list.map(p => p.map(x => x * h));
  const walker = new Walker({ bones: scaled, tails, front: S([[w, .8, c], [w * 1.08, .5, c - .1], [w, .17, c - .01], [w, .035, c + .03]]),
    back: S([[w * .9, .8, b + .08], [w * 1.1, .5, b + .2], [w * .95, .25, b - .07], [w * .95, .035, b + .01]]) });
  const clay = new Clay({ cell: h * .026, melt: h * .11, rough: rough * h, grain: grain / h, look: { mat: FUR, colour: paint } }), [hy, hz] = [bones.head[2], bones.head[3]];
  hide(walker, clay, { legs: { f: leg.map(x => x * h), h: thigh.map(x => x * h),
    paw: (k, bone, { x, y, z }) => paw && k.ball(bone, [x, y, z + .02 * h], [paw * h, paw * .7 * h, paw * 1.5 * h], { melt: .03 * h, colour: paws }) }, more: k => {
    k.limb('hips', [0, top * h, (b + .06) * h], [0, top * h, 0], waist * h, (waist + chest) / 2 * h, { wide: [flat, 1, 1] })
      .limb('chest', [0, (top - .01) * h, 0], [0, (top - .01) * h, (c - .02) * h], (waist + chest) / 2 * h, chest * h, { wide: [flat * .95, 1, 1] });
    k.limb('neck', [0, (top + .04) * h, c * h], [0, (hy - .01) * h, (hz - .02) * h], neck[2] * h, neck[3] * h);
    tail.slice(0, -1).forEach(([y, z, r], i) => { const [y1, z1, r1] = tail[i + 1]; k.limb(`tail${i + 1}`, [0, y * h, z * h], [0, y1 * h, z1 * h], r * h, r1 * h, { melt: .05 * h }); }); head?.(k, hy * h, hz * h, h);
  } });
  const parts = more({ h, hy: hy * h, hz: hz * h, walker, c, b, top, chest, dark }), { walk = {}, run = {}, hit = {} } = gaits;
  return beast(walker, clay, parts, walker.clips({ walk: { seconds: .5 + h * .35, stride: .62 * h, lift: .11 * h, stance: .6, ...walk }, run: { seconds: .3 + h * .22, stride: 1.25 * h, lift: .2 * h, stance: .32, ...run },
    hit: { way: 'bite', far: .5, ...hit }, wide: chest * flat * h, also }));
}
/** A head with a short muzzle and standing ears, as cats and foxes have it. */
const face = ({ r = .12, long = .1, thin = .05, ear = [.07, .17, .05], jaw = .035, nose = [.012, .01, .009], muzzle, wide = 1, ears }) => (k, y, z, h) => {
  const look = muzzle ? { colour: muzzle } : {}; k.ball('head', [0, y + .03 * h, z + .02 * h], [r * wide * h, r * .95 * h, r * 1.1 * h], { melt: .06 * h })
    .limb('head', [0, y + .005 * h, z + .07 * h], [0, y - .02 * h, z + (r + long) * h], r * .68 * h, thin * h, { melt: .05 * h, ...look });
  k.limb('jaw', [0, y - .05 * h, z + .05 * h], [0, y - .055 * h, z + (r + long * .8) * h], jaw * 1.2 * h, jaw * .8 * h, { melt: .012 * h, ...look })
    .ball('head', [0, y - .005 * h, z + (r + long + thin * .9) * h], thin * .36 * h, { melt: .01 * h, mat: PLAIN, colour: nose });
  for (const [, s] of sides) k.limb('head', [s * ear[0] * .9 * h, y + r * .7 * h, z - .01 * h], [s * ear[0] * 1.35 * h, y + (r * .7 + ear[1]) * h, z - .03 * h], ear[2] * h, ear[2] * .12 * h,
    { wide: [1, 1, .42], melt: .025 * h, ...(ears ? { colour: ears } : {}) });
};
const eyes = ({ h, hy, hz }, x, y, z, r, colour) => sides.map(([, s]) => eye('head', [s * x * h, hy + y * h, hz + z * h], r * h, colour ? { colour } : {}));
const paws = (o, n = 4) => o.walker.legs.flatMap(([name, leg]) => { const { x, z } = o.walker.bones.get(leg[3]).at; return claws(leg[3], { x, y: .02 * o.h, z: z + .09 * o.h }, 1, n, .06 * o.h, .035 * o.h, .006 * o.h); });
/** A band of cloth in the colour of the town around the neck: these animals belong to somebody. */
export function collar({ h, hy, hz, c, top }, r, at = .45) {
  const y = (top + .06) * h * (1 - at) + hy * at, z = (c + .02) * h * (1 - at) + hz * at, tilt = Math.atan2(hy - (top + .06) * h, hz - (c + .02) * h);
  return Shape.grid(14, 2, (u, v) => band(u, v, r * h, .06 * h, y, z, tilt), { mat: TEAM, bone: 'neck', colour: [1, 1, 1] }, true);
}
const band = (u, v, r, wide, y, z, tilt) => { const a = u * Math.PI * 2, s = (v - .5) * wide,
  up = Math.cos(a) * r; return V(Math.sin(a) * r, y + up * Math.cos(tilt) + s * Math.sin(tilt), z - up * Math.sin(tilt) + s * Math.cos(tilt)); };

const spotted = (base, dot, size, much) => { const fur = coat(base); return (p, n) => spots(p.x * size, p.y * size, p.z * size) > much ? dot : fur(p, n); };
export const cat = () => slim({
  high: .62, long: 1.15, chest: .2, waist: .18, neck: [.22, .24, .12, .1], leg: [.09, .055, .042, .04], thigh: [.15, .08, .045, .042], tail: [[.86, -.56, .045], [1, -.78, .042], [1.25, -.88, .04], [1.5, -.84, .03]],
    paint: coat([.022, .018, .017], { patch: .5 }),
  head: face({ r: .135, long: .035, thin: .06, ear: [.075, .15, .06] }), more: o => [...eyes(o, .055, .045, .135, .02, [.5, .32, .05]), ...paws(o), collar(o, .135)], gaits: { hit: { way: 'paw', seconds: .9 } }
});
export const lynx = () => slim({
  high: .8, long: 1.0, chest: .21, waist: .18, neck: [.2, .22, .14, .12], leg: [.1, .065, .052, .05], thigh: [.17, .09, .055, .05], paw: .07, tail: [[.88, -.5, .05], [.84, -.64, .05], [.78, -.74, .045]],
    paint: spotted([.2, .125, .065], [.045, .028, .018], 17, .7), paws: coat([.24, .17, .1]),
  head: face({ r: .135, long: .04, thin: .065, ear: [.085, .16, .06], muzzle: coat([.34, .28, .21]), wide: 1.05 }),
    more: o => [...eyes(o, .055, .05, .14, .017, [.35, .28, .05]), ...paws(o), collar(o, .155), ...sides.flatMap(([, s]) => [spike('head', [[s * .11 * o.h, o.hy + .24 * o.h, o.hz - .03 * o.h], [s * .12 * o.h, o.hy + .36 * o.h, o.hz - .05 * o.h]], .01 * o.h, { colour: dark }), spike('head', [[s * .1 * o.h, o.hy - .02 * o.h, o.hz + .02 * o.h], [s * .15 * o.h, o.hy - .1 * o.h, o.hz], [s * .15 * o.h, o.hy - .17 * o.h, o.hz]], .045 * o.h, { mat: FUR, colour: [.3, .24, .17] })])],
      gaits: { hit: { way: 'paw', seconds: .95 } }
});
const dark = [.018, .014, .012];
const stripes = (p, n) => p.z > .36 ? (Math.abs(Math.abs(p.x) - .055) < .026 && p.y > .2 ? dark : [.55, .52, .46]) : n.y < -.1 || p.y < .2 ? dark : coat([.16, .15, .14], { back: .9, patch: .7, grain: 20 })(p, n);
export const badger = () => slim({
  high: .44, long: 1.5, chest: .33, waist: .34, flat: 1, neck: [.02, .26, .25, .19], leg: [.15, .1, .08, .07], thigh: [.2, .12, .08, .07], paw: .1, tail: [[.84, -.8, .08], [.74, -.98, .08], [.64, -1.1, .05]], paint: stripes,
    paws: dark, rough: .03, grain: 14,
  head: face({ r: .17, long: .17, thin: .07, ear: [.13, .06, .06], jaw: .05 }), more: o => [...eyes(o, .1, .05, .15, .018), ...paws(o, 5), collar(o, .29, .2)], gaits: { walk: { seconds: .5 }, run: { seconds: .36 } }
});
export const fox = () => slim({
  high: .72, long: 1.05, chest: .19, waist: .15, neck: [.2, .22, .14, .105], leg: [.085, .05, .036, .034], thigh: [.14, .07, .04, .036], tail: [[.84, -.52, .05], [.86, -.75, .1], [.94, -1.05, .12], [1.1, -1.35, .03]],
    paint: foxPaint, paws: dark,
  head: face({ r: .115, long: .14, thin: .03, ear: [.07, .17, .055], muzzle: (p, n) => n.y < .1 ? [.5, .45, .38] : [.23, .09, .034], ears: dark }),
    more: o => [...eyes(o, .05, .04, .12, .015, [.3, .17, .03]), ...paws(o), collar(o, .15), ...sides.flatMap(([, s]) => brush(o.h, s))]
});
const foxPaint = (p, n) => p.z < -.86 ? [.62, .58, .5] : p.y < .25 ? dark : n.y < -.5 && p.z > -.3 ? [.45, .38, .3] : coat([.25, .098, .036], { back: .85 })(p, n);
/** The second and the third tail. */
function brush(h, s) {
  const line = Array.from({ length: 9 }, (_, i) => { const t = i / 8; return V(s * (.02 + .34 * t ** .8) * h, (.84 + .1 * t + .32 * t * t) * h, (-.5 - .72 * t) * h); }),
    thick = line.map((_, i) => { const t = i / 8; return (.03 + .1 * Math.sin(Math.min(1, t * 1.15) * Math.PI * .8)) * h * (t > .95 ? .15 : 1); });
  return [Shape.bar(line, thick, 9, { mat: FUR, bone: p => [[p.z < -.75 * h ? 'tail2' : 'tail1', 1]] }).each(v => ({ colour: v.at.z < -1.0 * h ? [.62, .58, .5] : [.33, .115, .033] }))];
}
export const ram = () => slim({
  high: .95, long: 1.0, chest: .3, waist: .31, flat: .9, neck: [.16, .24, .2, .13], leg: [.1, .05, .036, .034], thigh: [.16, .07, .038, .034], paw: 0, tail: [[.86, -.56, .07], [.74, -.62, .05]], tails: 1,
    paint: coat([.42, .37, .29], { belly: .8, patch: .5, grain: 9 }), rough: .05, grain: 11,
  head: (k, y, z, h) => k.limb('head', [0, y + .03 * h, z], [0, y - .1 * h, z + .2 * h], .105 * h, .06 * h, { melt: .05 * h, colour: coat([.06, .045, .035]), rough: 0 })
    .ball('head', [.14 * h, y + .01 * h, z - .01 * h], [.075 * h, .025 * h, .035 * h], { melt: .03 * h, colour: dark, rough: 0 })
      .ball('head', [-.14 * h, y + .01 * h, z - .01 * h], [.075 * h, .025 * h, .035 * h], { melt: .03 * h, colour: dark, rough: 0 }),
  more: o => [...eyes(o, .08, .03, .09, .015), collar(o, .235, .4), ...sides.map(([, s]) => curl(o, s)), ...hooves(o)], gaits: { hit: { way: 'butt', far: .7 } }
});
const curl = ({ h, hy, hz }, s) => spike('head', Array.from({ length: 15 },
  (_, i) => { const t = i / 14, a = -.6 + t * 6.1, r = (.17 - .075 * t) * h; return [s * (.065 + .17 * t) * h, hy + .05 * h + Math.cos(a) * r - .05 * h,
    hz - .09 * h - Math.sin(a) * -r - .0 * h]; }), .06 * h, { colour: [.2, .165, .11] }, 8);
const hooves = ({ walker, h }, colour = dark) => walker.legs.map(([, leg]) => { const { x, z } = walker.bones.get(leg[3])
  .at; return Shape.lathe([[.001, .0], [.05 * h, .0], [.042 * h, .06 * h], [.03 * h, .085 * h]], 8, { mat: PLAIN, bone: leg[3], colour }).move(x, 0, z + .01 * h); });
export const unicorn = () => slim({
  high: 1.5, long: 1.05, chest: .215, waist: .2, flat: .85, neck: [.42, .25, .15, .085], leg: [.085, .046, .03, .028], thigh: [.15, .065, .034, .029], paw: 0, rough: .003,
    paint: coat([.56, .53, .48], { belly: .9, back: 1, patch: .2 }), tail: [[.9, -.5, .03], [.78, -.62, .05], [.55, -.68, .055], [.28, -.68, .02]],
  head: (k, y, z, h) => k.limb('head', [0, y + .0 * h, z + .0 * h], [0, y - .13 * h, z + .25 * h], .088 * h, .05 * h, { wide: [.8, 1, 1], melt: .05 * h })
    .limb('jaw', [0, y - .05 * h, z + .05 * h], [0, y - .155 * h, z + .22 * h], .045 * h, .034 * h, { melt: .02 * h })
      .ball('head', [0, y - .145 * h, z + .275 * h], [.042 * h, .05 * h, .035 * h], { melt: .03 * h, colour: [.2, .17, .16] })
        .limb('head', [.05 * h, y + .06 * h, z - .01 * h], [.065 * h, y + .16 * h, z - .0 * h], .026 * h, .006 * h, { melt: .02 * h })
          .limb('head', [-.05 * h, y + .06 * h, z - .01 * h], [-.065 * h, y + .16 * h, z], .026 * h, .006 * h, { melt: .02 * h }),
  more: o => [...eyes(o, .062, .005, .085, .014), collar(o, .135, .35), ...hooves(o, [.12, .1, .08]), horn(o), ...mane(o)], gaits: { hit: { way: 'butt', far: .5 } }
});
const horn = ({ h, hy, hz }) => spike('head', Array.from({ length: 12 }, (_, i) => { const t = i / 11; return [Math.sin(t * 40) * .003 * h, hy + (.06 + .3 * t) * h, hz + (.07 + .17 * t) * h]; }), .02 * h,
  { colour: [.55, .42, .2] }, 6);
/** Hair along the neck: locks that hang to one side. */
const mane = ({ h, hy, hz, top, c }) => Array.from({ length: 22 },
  (_, i) => { const t = i / 21, y = (top + .2) * h * (1 - t) + (hy + .07 * h) * t, z = (c - .03) * h * (1 - t) + (hz - .05 * h) * t,
    s = i % 3 ? 1 : -1; return spike(t > .85 ? 'head' : 'neck', [[0, y, z], [s * .07 * h, y - .01 * h, z - .03 * h], [s * .12 * h, y - .12 * h, z - .03 * h], [s * .11 * h, y - .24 * h, z - .01 * h]], .03 * h,
      { mat: FUR, colour: [.62, .6, .57] }, 4); });
