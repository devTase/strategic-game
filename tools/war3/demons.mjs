/* The demons of the black tower. */
import { EMBER, FUR, HIDE, IRON, LAVA, PLAIN, Shape } from './shape.mjs';
import { V } from './rig.mjs';
import { Z, turned, wave } from './gait.mjs';
import { crown, giant, haft, horns, inHand, kilt, skull, toes, tusks } from './giants.mjs';
import { coals } from './stones.mjs';
import { coat, sides, spike } from './wildlife.mjs';
import { WINGS, flap, wing } from './wings.mjs';

const EMBERS = coat([.04, .026, .024], { patch: .6 }), RED = coat([.2, .03, .02], { belly: 1.3, back: .6, patch: .6, grain: 7 });
const tailOf = (at, colour, mat = HIDE) => { const o = at('pelvis'); return Shape.bar([V(0, o.y, o.z - .1), V(0, o.y - .18, o.z - .3), V(.03, o.y - .4, o.z - .5), V(.05, o.y - .45, o.z - .75), V(.04, o.y - .36, o.z - .92)],
  [.06, .05, .036, .022, .004], 8, { mat, bone: 'pelvis', colour }); };
const hoofed = at => sides.map(([s]) => { const t = at(`ball_${s}`); return Shape.lathe([[.001, 0], [.085, 0], [.075, .07], [.05, .11]], 9, { mat: PLAIN, bone: `foot_${s}`, colour: [.02, .016, .014] })
  .move(t.x * 1.06, 0, t.z + .03); });

export const gorehorn = (m, man) => giant(m, man, {
  mat: LAVA, rough: .02, frame: { leg: .95, torso: 1.1, wide: 1.5, arm: 1.12, hunch: .16, hips: 1.3 },
    body: { belly: .19, chest: .255, shoulder: .135, upper: [.1, .085], lower: [.098, .07], hand: .08, thigh: [.135, .085], calf: [.085, .055], foot: .07, hump: .15 }, colour: EMBERS,
  head: (c, { y, z }) => { c.ball('Head', [0, y + .06, z + .01], [.115, .11, .125]).limb('Head', [0, y + .03, z + .1], [0, y - .05, z + .23], .09, .068, { melt: .04 })
    .limb('Head', [0, y - .05, z + .06], [0, y - .11, z + .2], .06, .045, { melt: .02 }).ball('Head', [0, y - .035, z + .285], [.06, .042, .02], { melt: .015 });
    for (const [, k] of sides) c.limb('Head', [k * .1, y + .05, z - .02], [k * .21, y + .04, z - .04], .035, .01, { wide: [1, .6, 1] }); },
  parts: at => [coals(at, [1, .4, .06], { x: .068, y: .07, z: .125, r: .017 }), horns(at, [[.07, .13, -.01], [.19, .19, .0], [.28, .28, .06], [.27, .42, .1]], .042, { colour: [.05, .042, .036] }), hoofed(at),
    kilt(at, { r: .22, low: .48, colour: [.3, .24, .2] }), cleaver(at), tailOf(at, [.035, .024, .022]), tuftOn(at)]
});
const tuftOn = at => Array.from({ length: 30 }, (_, i) => { const t = i / 29, x = ((i * 5) % 7 - 3) * .022, o = at('spine_03'), y = o.y + .38 - t * .24,
  z = o.z + .01 - t * .25; return spike('spine_03', [[x, y - .04, z], [x * 1.4, y + .06, z - .04], [x * 1.8, y + .06, z - .13]], .022, { mat: FUR, colour: [.02, .015, .013] }, 3); });
const cleaver = at => { const P = (y, z, x) => V(...inHand(at, [x, y, z])),
  edge = [[.03, .3], [.14, .36], [.19, .62], [.15, .86], [.02, .9], [-.03, .9], [-.03, .3]];
  const blade = Shape.grid(1, edge.length - 1, (u, v) => { const i = Math.round(v * (edge.length - 1)), [y, z] = edge[i]; return P(u < .5 ? -.02 : y, z, 0); }, { mat: IRON, bone: 'hand_r', colour: [.75, .72, .7] }, true);
  return [haft(at, [[-.16, .02], [0, .02], [.34, .022]]), blade]; };

export const gnash = (m, man) => giant(m, man, {
  frame: { leg: .84, torso: 1.16, wide: 1.7, arm: 1.16, hunch: .14, hips: 1.6, extra: {} },
    body: { belly: .31, chest: .29, shoulder: .16, upper: [.125, .1], lower: [.12, .085], hand: .092, thigh: [.155, .11], calf: [.11, .075], foot: .088, hump: .12 }, colour: RED, rough: .014,
  head: skull({ r: .125, brow: .038, jaw: .115, out: .06, nose: [.03, .03], ears: [.12, .035] }), clips: { arms: 20, slow: 1.6 },
  more: (c, at) => { const o = at('spine_01'); c.hole('spine_01', [-.17, o.y + .1, o.z + .41], [.17, o.y + .1, o.z + .41], .075, .075, { melt: .03, wide: [1, 1, 1.3] }); },
  parts: at => [coals(at, [1, .55, .08], { x: .055, y: .066, z: .15, r: .017 }), tusks(at, { x: .065, out: .235, long: .09, thick: .018 }),
    horns(at, [[.08, .13, .0], [.2, .22, -.02], [.27, .36, .03], [.22, .52, .1]], .046, { colour: [.06, .045, .035] }), toes(at), maw(at), crown(at), hammer(at), kilt(at, { r: .32, low: .46, flat: .95, colour: [.32, .22, .18] }),
      tailOf(at, [.17, .026, .018]), pads(at)]
});
/** The mouth on the belly: fire behind two rows of teeth. */
const maw = at => { const o = at('spine_01'), parts = [Shape.grid(8, 3, (u, v) => { const x = (u - .5) * .36; return V(x, o.y + .1 + (v - .5) * .15, o.z + .325 - x * x * 1.3); }, { mat: EMBER, bone: 'spine_01', colour: [.45, .075, .008] }, true)]; for (let i = 0; i < 9; i++) { const x = (i - 4) * .042,
  far = .375 - x * x * 1.3; for (const d of [1, -1]) parts.push(spike('spine_01', [[x, o.y + .1 + d * .072, o.z + far], [x, o.y + .1 + d * .035, o.z + far + .012], [x, o.y + .1 - d * .005, o.z + far + .002]],
    .017)); } return parts; };
const hammer = at => [haft(at, [[-.3, .026], [0, .026], [.95, .03]]),
  Shape.bar([V(...inHand(at, [0, -.205, .9])), V(...inHand(at, [0, -.2, .9])), V(...inHand(at, [0, -.16, .9])), V(...inHand(at, [0, .16, .9])), V(...inHand(at, [0, .2, .9])), V(...inHand(at, [0, .205, .9]))],
    [.001, .09, .13, .13, .09, .001], 8, { mat: IRON, bone: 'hand_r', colour: [.6, .55, .52] })];
const pads = at => sides.flatMap(([s, k]) => { const o = at(`upperarm_${s}`); return [Shape.lathe([[.01, .1], [.1, .075], [.165, .01], [.18, -.05]], 11, { mat: IRON, bone: `upperarm_${s}`, colour: [.5, .44, .42] })
  .turn(turned(Z, -k * 28)).move(o.x + k * .03, o.y + .09, o.z),
    ...[-1, 0, 1].map(i => spike(`upperarm_${s}`, [[o.x + k * .06, o.y + .15, o.z + i * .09], [o.x + k * .13, o.y + .28, o.z + i * .12]], .028, { mat: IRON, colour: [.5, .44, .42] }, 5))]; });

export const imp = (m, man) => giant(m, man, {
  frame: { leg: .7, torso: .85, wide: 1.05, arm: 1.05, hunch: .14, hips: 1.1 },
    body: { belly: .155, chest: .15, shoulder: .07, upper: [.05, .042], lower: [.045, .035], hand: .05, thigh: [.075, .05], calf: [.05, .035], foot: .05 }, colour: RED,
      head: skull({ r: .14, brow: .03, jaw: .1, out: .03, nose: [.022, .06], ears: [.24, .05] }), clips: { arms: 8, slow: .95, lean: 8 },
  parts: at => [coals(at, [1, .6, .1], { x: .06, y: .066, z: .155, r: .021 }), horns(at, [[.07, .17, .02], [.1, .25, .03], [.09, .32, .07]], .026, { colour: [.06, .045, .035] }),
    tusks(at, { x: .05, out: .185, long: .03, thick: .01 }), toes(at), kilt(at, { r: .165, low: .44, colour: [.3, .22, .18] }), tailOf(at, [.17, .026, .018]), trident(at)]
});
const trident = at => [haft(at, [[-.5, .014], [.6, .014]]), Shape.bar([-.1, 0, .1].map(x => V(...inHand(at, [x, 0, .6]))), [.01, .014, .01], 5, { mat: IRON, bone: 'hand_r', colour: [.8, .76, .74] }),
  ...[-.1, 0, .1].map(x => spike('hand_r', [inHand(at, [x, 0, .6]), inHand(at, [x * 1.1, 0, .72]), inHand(at, [x, 0, .84 + (x ? 0 : .05)])], .014, { mat: IRON, colour: [.8, .76, .74] }, 5))];

export const emberwing = (m, man) => giant(m, man, {
  frame: { leg: .95, torso: 1.05, wide: 1.25, arm: 1.15, hunch: .16, hips: 1.2, extra: WINGS },
    body: { belly: .17, chest: .215, shoulder: .1, upper: [.078, .062], lower: [.072, .05], hand: .068, thigh: [.105, .07], calf: [.072, .05], foot: .062 }, colour: coat([.07, .028, .024], { patch: .6 }), rough: .014,
  head: skull({ r: .115, brow: .034, jaw: .088, out: .07, nose: [.026, .04], ears: [.15, .034] }),
    clips: { isArmed: false, hit: 'Zombie_Scratch', arms: 8, slow: 1.1, lean: 8,
      also: (pose, name, t) => flap(pose, { STAND: .25, WALK: .3, RUN: .95, HIT: 1, DIE: .9 - t * .5 }[name], name === 'DIE' ? -.5 * t : { STAND: .12, WALK: .15, RUN: 1, HIT: .7 }[name] * wave(t, name === 'RUN' ? 2 : 1), .8) },
  parts: at => [coals(at, [1, .45, .06], { x: .05, y: .066, z: .14, r: .018 }), glow(at), horns(at, [[.07, .13, 0], [.13, .22, -.05], [.14, .32, -.15]], .03, { colour: [.05, .04, .035] }), toes(at),
    kilt(at, { r: .185, low: .5, colour: [.3, .22, .18] }), tailOf(at, [.06, .024, .02]), sides.flatMap(([s, k]) => wing([`wing_${s}`, `tip_${s}`], at(`wing_${s}`), k, { skin: [.12, .028, .016], arm: [.05, .024, .02] }))]
});
/** Fire that shines through cracks of the belly. */
const glow = at => { const o = at('spine_01'); return [...Array(7)].map((_, i) => { const a = (i - 3) * .2,
  y = o.y - .06 + (i % 2) * .05; return Shape.bar([0, .5, 1].map(t => V(Math.sin(a + Math.sin(t * 7 + i) * .06) * .168, y + t * .17, o.z + .05 + Math.cos(a) * .168 * (1 - .06 * Math.abs(t - .4)))), [.004, .013, .003], 4,
    { mat: EMBER, bone: 'spine_01', colour: [.7, .17, .02] }); }); };
