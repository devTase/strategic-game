/* All that flies: birds, dragons and the moth. Their place above the land comes from the page, so they fly around the height 0 of their own. */
import { EMBER, FUR, SCALE, Shape, TEAM } from './shape.mjs';
import { V } from './rig.mjs';
import { Clay, spots } from './clay.mjs';
import { Pose } from './pose.mjs';
import { Walker, X, Z, film, keys, rigOf, wave } from './gait.mjs';
import { beast, claws, coat, eye, hide, sides, spike } from './wildlife.mjs';
import { flap, wing } from './wings.mjs';

/** Feathers that start at the bones of the wing and point back. They lie in two rows. */
function plumage(root, k, { span, chord, tone, tip, count = 15 }) {
  const on = x => { const t = Math.max(0, Math.min(1, (x / span - .34) / .16)), s = k > 0 ? 'l' : 'r'; return [[`wing_${s}`, 1 - t], [`tip_${s}`, t]].filter(b => b[1] > .01); }, parts = [],
    arm = x => V(root.x + k * x, root.y + Math.sin(x / span * 2.4) * span * .05, root.z + Math.sin(Math.min(1, x / span * 1.25) * Math.PI) * span * .08);
  parts.push(Shape.bar([0, .25, .5, .75, .95].map(t => arm(t * span)), [.05, .045, .034, .022, .006].map(r => r * span * 1.05), 6, { mat: FUR, bone: p => on(Math.abs(p.x - root.x)), colour: tone }));
  for (const [row, size, lift] of [[0, 1, 0], [1, .55, .012]]) for (let i = 0; i < count; i++) {
    const t = (i + .6) / count, x = t * span * .97, a = .12 + Math.max(0, t - .52) * 2.5, long = chord * size * (.85 + .5 * Math.sin(t * Math.PI * .9)) * (1 + Math.max(0, t - .55) * 1.15), from = arm(x).add(V(0, lift * span, 0)),
      way = V(k * Math.sin(a), -.03, -Math.cos(a)), side = V(Math.cos(a) * k, 0, Math.sin(a)), wide = span / count * (row ? .85 : 1.0), c = row ? tone : i % 2 ? tone : tone.map(x => x * .82);
    parts.push(Shape.grid(2, 4, (u, v) => from.clone().addScaledVector(way, long * (v - .06)).addScaledVector(side, (u - .5) * wide * (1 - v ** 3 * .7) * 1.9).add(V(0, Math.sin(u * Math.PI) * wide * .1 - v * v * long * .05, 0)), { mat: FUR, bone: () => on(x), colour: c }, true)
      .each(v => (tip && v.at.clone().sub(from).dot(way) > long * .6 ? { colour: tip } : {})));
  }
  return parts;
}
/** A bird. {@code r} is how thick its body is. */
function bird({ long, r, span, chord, paint, tone, tip, tail, beak, eyes, head = r * .72, face, more = () => [], seconds = .8, neck = 1, glide = .25 }) {
  const hz = long * .42, bones = rigOf({ root: [null, 0, 0, 0], chest: ['root', 0, 0, long * .1], neck: ['chest', 0, r * .25, long * .28], head: ['neck', 0, r * .5 * neck, hz * neck],
    jaw: ['head', 0, r * .4 * neck, hz * neck + head * .6], tail1: ['root', 0, 0, -long * .3], wing_l: ['chest', r * .5, r * .45, long * .14], wing_r: ['chest', -r * .5, r * .45, long * .14], tip_l: ['wing_l', span * .42, 0, 0],
      tip_r: ['wing_r', -span * .42, 0, 0], legs: ['root', 0, -r * .7, -long * .08] });
  for (const [name, b] of bones) if (name.startsWith('tip')) b.at = bones.get(b.parent).at.clone().add(V(span * .42 * (name === 'tip_l' ? 1 : -1), 0, 0));
  const clay = new Clay({ cell: long * .03, melt: long * .14, look: { mat: FUR, colour: paint } }), h = bones.get('head').at;
  clay.limb('root', [0, 0, -long * .34], [0, 0, 0], r * .4, r).limb('chest', [0, 0, 0], [0, 0, long * .16], r, r * .95).limb('neck', [0, r * .1, long * .22], [0, h.y, h.z - head * .2], r * .75, head * .85)
    .ball('head', [0, h.y, h.z], [head * .92, head * .95, head * 1.05], { melt: long * .05, ...(face ? { colour: face } : {}) });
  const parts = [spike('head', beak.map(([y, z]) => [0, h.y + y * head, h.z + z * head]), head * .36, { colour: [.09, .075, .05] }, 7),
    ...sides.map(([, k]) => eye('head', [k * head * .62, h.y + head * .28, h.z + head * .68], head * .17, { colour: eyes }))];
  for (const [s, k] of sides) { parts.push(...plumage(bones.get(`wing_${s}`).at, k, { span, chord, tone, tip })); for (const d of [-.3, .1, .5]) parts.push(spike('legs',
    [[k * r * .4, -r * .75, -long * .06], [k * r * (.45 + d * .3), -r * 1.35, -long * .02 + d * r * .6], [k * r * (.45 + d * .5), -r * 1.5, long * .05 + d * r * .4]], r * .1, { colour: [.16, .11, .04] }, 4)); }
  const count = 7; for (let i = 0; i < count; i++) { const a = (i / (count - 1) - .5) * tail.fan,
    w = tail.wide ?? long * .08; parts.push(Shape.grid(2, 4, (u, v) => V(Math.sin(a) * v * tail.long + (u - .5) * w * (1 - v ** 4 * .6), (i % 2) * .006 * long + r * .05 - (tail.drop ?? 0) * v * v,
      -long * .28 - Math.cos(a) * v * tail.long), { mat: FUR, bone: 'tail1', colour: tail.tone ?? tone }, true)); }
  const pose = (name, t) => {
    const p = new Pose(bones), beat = { STAND: wave(t, 2), WALK: wave(t), RUN: wave(t), HIT: wave(t, 2), DIE: 0 }[name], all = name === 'STAND' ? keys(t, [0, 1], [.3, 1], [.5, glide], [.75, glide], [1, 1]) : 1;
    if (name === 'DIE') { const f = Math.min(1, t * 1.5); return flap(p.bend('root', Z, 150 * f).move('root', V(0, 0, 0)), 1 - f * .7, .9 * f, .8); }
    p.move('root', V(0, -beat * r * .5 * all, 0)).bend('root', X, { STAND: -14, WALK: 0, RUN: 6, HIT: keys(t, [0, 0], [.3, -35], [.5, 28], [1, 0]) }[name]).bend('neck', X, { STAND: 14, WALK: 0, RUN: -6, HIT: 0 }[name]).bend('tail1', X, beat * 6);
    if (name === 'HIT') p.move('root', V(0, 0, keys(t, [0, 0], [.3, -.4], [.5, .9], [1, 0]) * long)).bend('jaw', X, 18); return flap(p, 1, beat * all + .12, .95);
  };
  const clips = [['STAND', seconds * 3.4], ['WALK', seconds], ['RUN', seconds * .8], ['HIT', 1.1],
    ['DIE', 1.2]].map(([name, s]) => film(name, s, t => pose(name, t), { isLoop: name !== 'DIE', ...(name === 'WALK' ? { pace: 3 } : name === 'RUN' ? { pace: 6 } : {}) }));
  return beast({ bones }, clay, [...parts, ...more({ h, head, r, long, bones })], clips);
}
const hook = [[.15, .6], [.12, 1.15], [-.1, 1.5], [-.5, 1.52]],
  ribbon = ({ h, r, long }) => [Shape.grid(12, 1, (u, v) => { const a = u * Math.PI * 2; return V(Math.sin(a) * r * .84, h.y * .6 + Math.cos(a) * r * .84, long * .28 + v * long * .05 + Math.cos(a) * r * .1); },
    { mat: TEAM, bone: 'neck', colour: [1, 1, 1] }, true)];
export const falcon = () => bird({ long: .62, r: .095, span: .68, chord: .24, paint: (p, n) => n.y < 0 ? (spots(p.x * 50, p.y * 50, p.z * 50) > .6 ? [.1, .07, .05] : [.42, .36, .27]) : [.085, .07, .062], tone: [.1, .078, .062],
  tip: [.04, .034, .03], tail: { long: .26, fan: .5 }, beak: hook, eyes: [.02, .015, .01], more: ribbon });
export const raven = () => bird({ long: .66, r: .1, span: .66, chord: .24, paint: coat([.014, .014, .017]), tone: [.013, .013, .017], tail: { long: .26, fan: .6 }, beak: [[.1, .6], [.12, 1.3], [-.05, 1.85], [-.2, 1.95]],
  eyes: [.005, .005, .005], more: ribbon });
export const owl = () => bird({ long: .58, r: .14, span: .7, chord: .3, paint: (p, n) => coat(spots(p.x * 38, p.y * 20, p.z * 38) > .58 ? [.1, .065, .04] : [.3, .22, .14])(p, n), tone: [.19, .13, .08], tip: [.09, .06, .04],
  tail: { long: .18, fan: .7 }, head: .125, neck: .75, face: (p, n) => n.z > .5 ? [.46, .38, .28] : [.2, .14, .09], beak: [[.0, .85], [-.1, 1.15], [-.35, 1.2]], eyes: [.5, .26, .02], seconds: 1,
    more: o => [...ribbon(o), ...sides.map(([, k]) => spike('head', [[k * .07, o.h.y + .085, o.h.z], [k * .095, o.h.y + .15, o.h.z - .01], [k * .1, o.h.y + .19, o.h.z - .03]], .025,
      { mat: FUR, colour: [.11, .075, .045] }, 4))] });
/** A bird of fire: dark embers in the body, and light at the ends of the feathers. */
export const phoenix = () => bird({ long: 1.25, r: .17, span: 1.45, chord: .55, paint: coat([.42, .085, .016], { back: .7 }), tone: [.4, .07, .014], tip: [.75, .3, .035],
  tail: { long: 1.35, fan: .75, wide: .1, drop: .35, tone: [.62, .17, .02] }, beak: hook, eyes: [.9, .6, .2], seconds: 1.1,
    more: o => [...Array(6)].map((_, i) => spike('head', [[0, o.h.y + .1, o.h.z + .02 - i * .03], [(i % 2 - .5) * .05, o.h.y + .26 - i * .015, o.h.z - .07 - i * .05], [(i % 2 - .5) * .09, o.h.y + .36 - i * .03, o.h.z - .18 - i * .06]], .018, { mat: EMBER, colour: [.9, .3, .03] }, 4))
      .concat([...Array(9)].map((_, i) => { const a = (i / 8 - .5) * .8; return Shape.bar([0, .5, .8, 1].map(t => V(Math.sin(a) * t * 1.5, -.33 * t * t + .01, -.35 - Math.cos(a) * t * 1.5)), [.005, .007, .02, .002], 4, { mat: EMBER, bone: 'tail1', colour: [.8, .22, .02] }); })) });

// --- Dragons

/** Four legs, a long neck, a tail and two wings. */
const dragonBones = () => new Walker({
  bones: { root: [null, 0, 1.02, 0], hips: ['root', 0, 1.0, -.5], chest: ['root', 0, 1.06, .32], neck: ['chest', 0, 1.24, .62], neck2: ['neck', 0, 1.6, .92], head: ['neck2', 0, 1.9, 1.1], jaw: ['head', 0, 1.84, 1.17],
    tail1: ['hips', 0, .98, -.8], tail2: ['tail1', 0, .82, -1.35], tail3: ['tail2', 0, .66, -1.95], wing_l: ['chest', .2, 1.32, .25], wing_r: ['chest', -.2, 1.32, .25], tip_l: ['wing_l', .2 + .42 * 1.55, 1.32 + .28 * 1.55, .2],
      tip_r: ['wing_r', -.2 - .42 * 1.55, 1.32 + .28 * 1.55, .2] }, tails: 3,
  front: [[.24, .98, .42], [.31, .6, .28], [.28, .2, .4], [.28, .05, .5]], back: [[.24, .95, -.5], [.34, .56, -.28], [.27, .24, -.62], [.27, .05, -.5]]
});

/** The spikes along the back of a dragon. */
function ridgeOf(colour) {
  const ridge = [['neck2', 1.98, 1.0], ['neck2', 1.84, .88], ['neck', 1.68, .78], ['neck', 1.55, .66], ['neck', 1.47, .52], ['chest', 1.42, .36], ['chest', 1.38, .2], ['chest', 1.35, .04], ['hips', 1.33, -.14],
    ['hips', 1.31, -.32], ['hips', 1.28, -.5], ['tail1', 1.22, -.7], ['tail1', 1.12, -.9], ['tail1', 1.03, -1.1], ['tail2', .94, -1.35], ['tail2', .86, -1.55], ['tail2', .79, -1.75], ['tail3', .72, -2.0], ['tail3', .68, -2.25]];
  return ridge.map(([bone, y, z], i) => {
    const tall = .12 * Math.sin((i + 2) / 21 * Math.PI) + .04;
    return spike(bone, [[0, y - .05, z], [0, y + tall * .6, z - .05], [0, y + tall, z - .11]], .032, { mat: SCALE, colour }, 4);
  });
}

/** The small green dragon of the stable. It stands on four legs, and when it runs it beats its wings. The great one is in dragon.mjs. */
export function greenDrake() {
  const walker = dragonBones(), tone = [.062, .078, .042], belly = [.2, .17, .1], skin = [.088, .085, .042];
  const paint = (p, n) => { const k = .7 + .6 * spots(p.x * 5, p.y * 5, p.z * 5), isLow = n.y < -.35 || n.z > .6 && p.y > 1.1 && p.z < 1.05; return (isLow ? belly : tone).map(x => x * k); },
    clay = new Clay({ cell: .034, melt: .15, rough: .012, grain: 14, look: { mat: SCALE, colour: paint } });
  hide(walker, clay, { legs: { f: [.16, .1, .07, .065], h: [.23, .125, .075, .07], paw: (c, bone, { x, y, z }) => c.ball(bone, [x, y + .005, z + .04], [.1, .055, .14], { melt: .06 }) }, more: c => c
    .limb('hips', [0, 1.0, -.55], [0, 1.02, -.05], .28, .32, { wide: [.95, 1, 1] }).limb('chest', [0, 1.04, -.05], [0, 1.08, .42], .33, .31, { wide: [.95, 1.08, 1] }).limb('neck', [0, 1.16, .5], [0, 1.6, .92], .23, .135)
      .limb('neck2', [0, 1.6, .92], [0, 1.9, 1.08], .135, .1)
    .ball('head', [0, 1.93, 1.13], [.125, .1, .15], { melt: .06 }).limb('head', [0, 1.91, 1.2], [0, 1.86, 1.5], .088, .058, { wide: [1, .8, 1], melt: .06 })
      .limb('jaw', [0, 1.84, 1.16], [0, 1.79, 1.44], .062, .036, { wide: [1.1, .7, 1], melt: .02 }).limb('head', [-.085, 1.99, 1.2], [.085, 1.99, 1.2], .03, .03, { melt: .03 })
    .limb('tail1', [0, 1.0, -.7], [0, .82, -1.35], .22, .12).limb('tail2', [0, .82, -1.35], [0, .66, -1.95], .12, .065).limb('tail3', [0, .66, -1.95], [0, .6, -2.6], .065, .018) });
  const at = n => walker.bones.get(n).at, dark = tone.map(x => x * .45 + .01),
    parts = sides.flatMap(([s, k]) => [eye('head', [.088 * k, 1.955, 1.24], .019, { mat: EMBER, colour: [.8, .4, .05] }),
      spike('head', [[.07 * k, 2.0, 1.08], [.13 * k, 2.08, .95], [.15 * k, 2.11, .78], [.12 * k, 2.16, .64]], .034, { colour: [.1, .085, .065] }, 7),
        spike('head', [[.11 * k, 1.9, 1.08], [.17 * k, 1.91, .98], [.2 * k, 1.9, .88]], .022, { colour: [.1, .085, .065] }, 5),
          ...[1.3, 1.37, 1.44].map(z => spike('head', [[.05 * k, 1.84, z], [.052 * k, 1.8, z + .01], [.045 * k, 1.765, z + .005]], .011, {}, 4)),
            ...wing([`wing_${s}`, `tip_${s}`], at(`wing_${s}`), k, { size: 1.55, skin, arm: tone, mat: SCALE, fingers: 5 })]);
  for (const [, leg] of walker.legs) { const p = at(leg[3]); parts.push(...claws(leg[3], { x: p.x, y: .03, z: p.z + .13 }, 1, 4, .13, .07, .014)); }
  parts.push(...ridgeOf(dark));
  parts.push(Shape.grid(14, 2, (u, v) => { const a = u * Math.PI * 2; return V(Math.sin(a) * .2, 1.4 + Math.cos(a) * .15 + v * .05, .76 - Math.cos(a) * .14 + v * .04); },
    { mat: TEAM, bone: 'neck', colour: [1, 1, 1] }, true));
  const also = (pose, name, t) => {
    if (name === 'HIT') pose.bend('neck2', X, keys(t, [0, 0], [.3, -18], [.5, 16], [1, 0]));
    const open = { STAND: .12, WALK: .1, RUN: 1, HIT: keys(t, [0, .1], [.3, 1], [.6, .8], [1, .1]), DIE: .35 * t }[name];
    const beat = { STAND: wave(t, 1) * .08, WALK: wave(t, 2) * .1, RUN: wave(t) * .9, HIT: keys(t, [0, 0], [.3, .7], [.5, -.4], [1, 0]), DIE: -.3 * t }[name];
    return flap(pose, open, beat, .9);
  };
  return beast(walker, clay, parts, walker.clips({ walk: { seconds: 1.2, stride: .8, lift: .17, stance: .62 }, run: { seconds: .8, stride: 1.5, lift: .3, stance: .34 }, hit: { way: 'bite', seconds: 1.4, far: .3 }, wide: .36,
    still: 5.2, also }));
}

/** Half eagle and half lion. */
export function griffin() {
  const brown = coat([.21, .125, .055]), white = coat([.42, .36, .28], { patch: .6, grain: 12 });
  const walker = new Walker({ bones: { root: [null, 0, .95, 0], hips: ['root', 0, .93, -.45], chest: ['root', 0, 1.0, .28], neck: ['chest', 0, 1.15, .5], head: ['neck', 0, 1.47, .7], jaw: ['head', 0, 1.42, .78], tail1: ['hips', 0, .98, -.72], tail2: ['tail1', 0, .78, -1.02], wing_l: ['chest', .18, 1.24, .22], wing_r: ['chest', -.18, 1.24, .22], tip_l: ['wing_l', .18 + .42 * 1.9, 1.24, .22], tip_r: ['wing_r', -.18 - .42 * 1.9, 1.24, .22] },
    tails: 2, front: [[.18, .92, .38], [.22, .56, .28], [.2, .2, .38], [.2, .05, .44]], back: [[.18, .9, -.48], [.23, .54, -.28], [.19, .25, -.58], [.19, .05, -.5]] });
  const clay = new Clay({ cell: .03, melt: .13, rough: .012, grain: 14, look: { mat: FUR, colour: (p, n) => (p.z > .24 && p.y > .78 ? white : brown)(p, n) } });
  hide(walker, clay, { legs: { f: [.15, .08, .048, .045], h: [.2, .1, .058, .055], paw: (c, bone, { x, y, z }) => c.ball(bone, [x, y, z + .03], [.075, .05, .11], { melt: .05, ...(bone.startsWith('f') ? { colour: [.3, .2, .05] } : {}) }) },
    more: c => c.limb('hips', [0, .94, -.5], [0, .95, -.05], .22, .235).limb('chest', [0, .97, -.05], [0, 1.02, .36], .25, .27).limb('neck', [0, 1.1, .42], [0, 1.45, .66], .225, .135).ball('head', [0, 1.49, .71], [.12, .12, .14])
      .limb('tail1', [0, .98, -.66], [0, .76, -1.02], .05, .035, { melt: .07 }).limb('tail2', [0, .76, -1.02], [0, .8, -1.38], .03, .025, { melt: .03 })
        .ball('tail2', [0, .83, -1.42], [.055, .055, .1], { melt: .03, colour: [.07, .04, .02] }) });
  const at = n => walker.bones.get(n).at, parts = [spike('head', [[0, 1.5, .8], [0, 1.51, .93], [0, 1.44, 1.01], [0, 1.36, 1.0]], .06, { colour: [.34, .2, .03] }, 8),
    spike('jaw', [[0, 1.43, .78], [0, 1.41, .88], [0, 1.4, .93]], .035, { colour: [.28, .16, .03] }, 6)];
  for (const [s, k] of sides) parts.push(eye('head', [k * .085, 1.53, .8], .019, { colour: [.5, .28, .02] }),
    spike('head', [[k * .07, 1.57, .68], [k * .09, 1.68, .64], [k * .1, 1.75, .58]], .03, { mat: FUR, colour: [.3, .24, .17] }, 5),
      ...plumage(at(`wing_${s}`), k, { span: 1.9, chord: .68, tone: [.2, .12, .055], tip: [.07, .045, .028] }));
  for (const [, leg] of walker.legs) { const p = at(leg[3]); parts.push(...claws(leg[3], { x: p.x, y: .03, z: p.z + .11 }, 1, 4, .1, .06, .012)); }
  parts.push(Shape.grid(14, 2, (u, v) => { const a = u * Math.PI * 2; return V(Math.sin(a) * .22, 1.24 + Math.cos(a) * .17 + v * .05, .53 - Math.cos(a) * .13 + v * .04); }, { mat: TEAM, bone: 'neck', colour: [1, 1, 1] }, true));
  const also = (pose, name, t) => flap(pose, { STAND: .05, WALK: .05, RUN: 1, HIT: keys(t, [0, .1], [.3, .9], [1, .1]), DIE: .3 * t }[name],
    { STAND: .05, WALK: .05 + wave(t, 2) * .06, RUN: wave(t) * .9, HIT: keys(t, [0, 0], [.3, .8], [.5, -.3], [1, 0]), DIE: -.3 * t }[name], .9);
  return beast(walker, clay, parts, walker.clips({ walk: { seconds: 1.05, stride: .75, lift: .14, stance: .61 }, run: { seconds: .7, stride: 1.5, lift: .28, stance: .33 }, hit: { way: 'paw', seconds: 1.2 }, wide: .27, also }));
}

/** An enormous moth, black as soot, with eyes on its wings. */
export function moth() {
  const bones = rigOf({ root: [null, 0, 0, 0], chest: ['root', 0, 0, .1], neck: ['chest', 0, .03, .3], head: ['neck', 0, .03, .38], tail1: ['root', 0, -.02, -.1], wing_l: ['chest', .1, .08, .12], wing_r: ['chest', -.1, .08, .12], tip_l: ['wing_l', .6, .08, .12], tip_r: ['wing_r', -.6, .08, .12] }),
    clay = new Clay({ cell: .026, melt: .07, rough: .025, grain: 18, look: { mat: FUR, colour: coat([.04, .034, .032], { patch: .7 }) } });
  clay.ball('chest', [0, .02, .12], [.15, .15, .19], { colour: coat([.1, .085, .07]) }).ball('head', [0, .03, .36], [.085, .08, .08]).limb('tail1', [0, 0, -.05], [0, -.1, -.62], .13, .045);
  const parts = sides.flatMap(([, k]) => [eye('head', [k * .062, .05, .4], .036, { mat: EMBER, colour: [.9, .35, .04] }),
    ...[0, 1].map(() => Shape.bar([V(k * .03, .09, .4), V(k * .12, .2, .55), V(k * .24, .22, .66)], [.01, .008, .004], 4, { mat: FUR, bone: 'head', colour: [.12, .1, .08] })),
      ...[...Array(9)].map((_, i) => { const t = (i + 2) / 11; return Shape.bar([V(k * (.03 + .21 * t), .09 + .16 * t ** .6, .4 + .26 * t), V(k * (.03 + .21 * t) + k * .05, .09 + .16 * t ** .6 - .04, .44 + .26 * t)], [.005, .002], 3, { mat: FUR, bone: 'head', colour: [.12, .1, .08] }); }),
        ...[0, 1, 2].map(i => Shape.bar([V(k * .08, -.08, .2 - i * .1), V(k * .2, -.16, .24 - i * .13), V(k * .22, -.34, .2 - i * .15)], [.014, .01, .004], 4, { mat: FUR, bone: 'chest', colour: [.05, .04, .036] }))]);
  const spot = (u, v, x, y, r) => Math.hypot((u - x) * 1.6, v - y) / r;
  for (const [s, k] of sides) for (const [near, far, dip, x, y] of [[V(.06, .08, .22), V(1.35, .2, .55), -.62, .62, .5], [V(.06, .06, .05), V(.95, .1, -.75), -.55, .55, .45]]) parts.push(Shape.grid(18, 14, (u, v) => { const along = near.clone().lerp(far, u); along.z += Math.sin(u * Math.PI) * .12 + v * dip * (.45 + .75 * Math.sin(Math.min(1, u * 1.15) * Math.PI * .62)) + (v > .9 ? Math.sin(u * 40) * .025 : 0); along.y -= v * .05; along.x = k * (along.x - v * u * .12); return along; }, { mat: FUR, bone: p => { const t = Math.max(0, Math.min(1, (Math.abs(p.x) - .45) / .25)); return [[`wing_${s}`, 1 - t], [`tip_${s}`, t]].filter(b => b[1] > .01); }, colour: [.06, .05, .045] }, true)
    .each((v, i) => { const u = (i % 19) / 18, w = Math.floor(i / 19) / 14, d = spot(u, w, x, y, .2),
      edge = w > .86 || u > .95; return { mat: d < .28 ? EMBER : FUR,
        colour: d < .28 ? [.8, .3, .04] : d < .62 ? [.012, .01, .01] : d < .95 ? [.34, .24, .12] : edge ? [.2, .15, .1] : [.07, .055, .048].map(c => c * (.6 + .8 * spots(u * 14, w * 9, 3))) }; }));
  const pose = (name, t) => { const p = new Pose(bones), beat = wave(t, { STAND: 3, WALK: 1, RUN: 1, HIT: 2, DIE: 0 }[name]); if (name === 'DIE') { const f = Math.min(1, t * 1.5); return flap(p.bend('root', X, 20 * f), 1, .5 - .7 * f, .9); } p.move('root', V(0, -beat * .07, name === 'HIT' ? keys(t, [0, 0], [.35, -.3], [.55, .6], [1, 0]) : 0))
    .bend('root', X, name === 'RUN' ? 8 : -18 + (name === 'HIT' ? keys(t, [0, 0], [.35, -20], [.55, 20], [1, 0]) : 0)).bend('tail1', X, 8 + beat * 8); return flap(p, 1, beat * .85 + .2, .95); };
  return beast({ bones }, clay, parts, [['STAND', 3.3], ['WALK', 1.0], ['RUN', .8], ['HIT', 1.4],
    ['DIE', 1.3]].map(([name, s]) => film(name, s, t => pose(name, t), { isLoop: name !== 'DIE', ...(name === 'WALK' ? { pace: 2.4 } : name === 'RUN' ? { pace: 4.5 } : {}) })));
}
