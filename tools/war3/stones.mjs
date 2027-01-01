/* Giants of stone, wood and mud, and the friends among them. */
import { EMBER, FUR, HIDE, LAVA, PLAIN, ROCK, Shape, TEAM, WOOD } from './shape.mjs';
import { V } from './rig.mjs';
import { spots } from './clay.mjs';
import { X, Y, turned } from './gait.mjs';
import { club, crown, gaze, giant, kilt, scars, skull, toes, tusks } from './giants.mjs';
import { coat, eye, sides, spike } from './wildlife.mjs';

/** Stone with moss on all that looks up. */
const mossy = (stone, moss, much = .35) => (p, n) => { const k = .65 + .7 * spots(p.x * 5, p.y * 5, p.z * 5),
  green = n.y * .8 + spots(p.x * 7 + 9, p.y * 7, p.z * 7) * .9 > 1.25 - much; return (green ? moss : stone).map(x => x * k); };
const STONE = [.17, .165, .15], MOSS = [.065, .085, .028];
/** Boulders that lie on the body: [bone, [x, y, z] from the bone, size]. Each one is there for both sides if its bone ends in "_". */
const boulders = (clay, at, list, look = {}) => { for (const [bone, [x, y, z], r] of list) for (const [s, k] of bone.endsWith('_') ? sides : [['', 1]]) { const o = at(bone + s); clay.ball(bone + s, [o.x + x * k, o.y + y, o.z + z],
  r, { melt: .022, ...look }); } };
const lump = (r, a = 1, b = 1, c = 1) => [r * a, r * b, r * c];
const ROCKS = [
  ['upperarm_', [.02, .05, -.01], lump(.15, 1, .85, 1)], ['upperarm_', [.17, 0, .0], lump(.1, 1.15)], ['lowerarm_', [.08, .0, 0], lump(.115, 1.15)], ['lowerarm_', [.2, .0, .01], lump(.105, 1, 1.05)],
    ['spine_03', [-.13, .03, .13], lump(.15, 1, .9, .6)], ['spine_03', [.13, .05, .12], lump(.155, 1, .85, .6)],
  ['spine_03', [-.1, .16, -.1], lump(.17, 1, .8)], ['spine_03', [.12, .13, -.12], lump(.16)], ['spine_01', [0, .04, .06], lump(.17, 1.1, .8)], ['thigh_', [.01, -.14, .03], lump(.125, 1, 1.2)],
    ['calf_', [0, -.06, .03], lump(.115, 1, 1.1)], ['calf_', [0, -.28, .0], lump(.12, 1, .9)]
];
const STOUT = { belly: .19, chest: .24, shoulder: .13, upper: [.1, .09], lower: [.11, .1], hand: .1, thigh: [.13, .1], calf: [.1, .1], foot: .1, fingers: 3 };
const rocky = { melt: .03, rough: .03, grain: 9, mat: ROCK };
const boulderHead = (look = {}) => (c, { y, z }) => c.ball('Head', [0, y + .05, z + .02], [.12, .125, .12], { melt: .03, ...look }).limb('Head', [-.08, y + .11, z + .1], [.08, y + .1, z + .1], .035, .04, { melt: .02, ...look })
  .ball('Head', [0, y - .03, z + .08], [.095, .05, .07], { melt: .015, ...look });
export const coals = (at, colour, { x = .05, y = .062, z = .135, r = .02 } = {}) => sides.map(([, k]) => eye('Head', [k * x, at('Head').y + y, at('Head').z + z], r, { mat: EMBER, colour }));
const tuft = (bone, at, n, r, colour, tall = .1) => Array.from({ length: n },
  (_, i) => { const a = i * 2.4, d = r * Math.sqrt((i + .5) / n),
    o = at(bone); return (base => spike(bone, [base, [base[0] + Math.cos(a) * .02, base[1] + tall * .6, base[2] + Math.sin(a) * .02], [base[0] + Math.cos(a) * .06, base[1] + tall, base[2] + Math.sin(a) * .06]], .012,
      { mat: FUR, colour }, 3))([o.x + Math.cos(a) * d, o.y + .24, o.z - .08 + Math.sin(a) * d * .7]); });

export const stoneGiant = (m, man) => giant(m, man, { ...rocky, frame: { leg: .8, torso: 1.05, wide: 1.5, arm: 1.2, hunch: .14, hips: 1.5 }, body: STOUT, colour: mossy(STONE, MOSS, .5), head: boulderHead(),
  more: (c, at) => boulders(c, at, ROCKS), clips: { hit: 'SLAM', isArmed: false, arms: 10, slow: 1.6 }, parts: at => [coals(at, [.2, .75, .8]), tuft('spine_03', at, 22, .2, [.06, .1, .025])] });
export const colossus = (m, man) => giant(m, man, {
  ...rocky, mat: LAVA, frame: { leg: .86, torso: 1.1, wide: 1.65, arm: 1.25, hunch: .1, hips: 1.6 }, body: { ...STOUT, chest: .27, hand: .115, shoulder: .15 }, colour: mossy([.045, .04, .038], [.06, .052, .048]),
    head: boulderHead(), more: (c, at) => boulders(c, at, [...ROCKS, ['upperarm_', [.0, .15, -.03], lump(.11, .9, 1.4)], ['spine_03', [0, .24, -.13], lump(.13, 1, 1.3)]]),
  clips: { hit: 'SLAM', isArmed: false, arms: 10, slow: 1.9 }, parts: at => [coals(at, [1, .35, .05], { r: .026 }),
    sides.flatMap(([s, k]) => [0, 1, 2].map(i => { const o = at(`upperarm_${s}`); return spike(`upperarm_${s}`, [[o.x + k * (i - 1) * .07, o.y + .14, o.z - .03], [o.x + k * ((i - 1) * .1 + .02), o.y + .27 + (i === 1) * .08, o.z - .06]], .05, { mat: ROCK, colour: [.04, .036, .034] }, 5); }))]
});
/** A friend: small, round, and green. */
export const golem = (m, man) => giant(m, man, { ...rocky, frame: { leg: .62, torso: .95, wide: 1.5, arm: 1.15, hunch: .05, hips: 1.5 }, body: { ...STOUT, belly: .24 }, colour: mossy([.15, .145, .13], [.075, .105, .03], .8),
  head: boulderHead(), more: (c, at) => boulders(c, at, ROCKS), clips: { hit: 'SLAM', isArmed: false, arms: 14, slow: 1.25 },
    parts: at => [coals(at, [.55, .5, .12], { r: .024 }), tuft('Head', at, 9, .09, [.07, .12, .03], .09).map(s => s.move(0, -.09, .08)), tuft('spine_03', at, 18, .2, [.07, .12, .03]), sash(at, .2)] });
/** The cloth of the town around the neck of a friend. */
const sash = (at, r, bone = 'spine_03', up = .2) => Shape.grid(20, 2,
  (u, v) => { const a = u * Math.PI * 2, o = at(bone); return V(Math.sin(a) * r * (1 + v * .18), o.y + up - v * .09 - Math.max(0, Math.cos(a)) * .07, o.z + .02 + Math.cos(a) * r * (.95 + v * .15)); },
    { mat: TEAM, bone, colour: [1, 1, 1] }, true);

const BARK = coat([.085, .06, .04], { patch: .8, grain: 8, back: 1 });
const CROWN = [[0, .5, -.06, .28], [.34, .38, -.08, .24], [-.35, .4, -.06, .25], [.14, .72, -.1, .22], [-.19, .7, -.02, .21], [0, .42, -.34, .25], [.2, .38, .17, .17], [-.18, .37, .18, .17], [.5, .28, -.12, .14],
  [-.52, .3, -.1, .15]];
/** Loose leaves make the edge of the crown soft. */
const leaves = at => { const o = at('Head'), all = new Shape(); for (let i = 0; i < 230; i++) { const [x, y, z, r] = CROWN[i % CROWN.length], a = i * 2.4, up = 1 - ((i * .618) % 1) * 1.7,
  flat = Math.sqrt(Math.max(0, 1 - up * up)), k = 1.02 + (i % 5) * .05, p = V(x + Math.cos(a) * flat * r * k, o.y + y + up * r * .78 * k, o.z + z + Math.sin(a) * flat * r * k), d = V(Math.cos(a * 3) * .055, -.035 - (i % 3) * .015, Math.sin(a * 3) * .055), e = V(-d.z, .03, d.x), c = .6 + (i % 7) * .12;
  all.add(Shape.grid(1, 1, (u, v) => p.clone().addScaledVector(d, u * 1.5 - .7).addScaledVector(e, (v - .5) * 1.1), { mat: FUR, bone: 'Head', colour: [.08 * c, .115 * c, .032 * c] }, true)); } return all; };
const root = (bone, points, r0, r1 = r0 * .3) => Shape.bar(points.map(p => V(...p)), points.map((_, i) => r0 + (r1 - r0) * i / (points.length - 1)), 6, { mat: WOOD, bone, colour: [.55, .48, .42] });
export const treant = (m, man) => giant(m, man, {
  mat: ROCK, colour: BARK, rough: .03, grain: 13, melt: .07, frame: { leg: .95, torso: 1.25, wide: 1.15, arm: 1.3, hunch: .06, hips: 1.3 },
    body: { belly: .17, chest: .2, shoulder: .09, upper: [.075, .055], lower: [.06, .05], hand: .06, thigh: [.1, .075], calf: [.075, .07], foot: .07, fingers: 4 }, clips: { hit: 'SLAM', isArmed: false, arms: 8, slow: 1.8 },
  head: (c, { y, z }) => { c.limb('Head', [0, y - .05, z], [0, y + .2, z - .02], .12, .13).limb('Head', [-.08, y + .09, z + .1], [.08, y + .09, z + .1], .025, .025, { melt: .03 })
    .limb('Head', [0, y + .07, z + .11], [0, y + .01, z + .17], .018, .024, { melt: .03 }).hole('Head', [-.045, y - .045, z + .14], [.045, y - .045, z + .14], .018, .018, { melt: .02 });
    for (const [, k] of sides) c.hole('Head', [k * .05, y + .055, z + .135], [k * .052, y + .055, z + .135], .022, .022, { melt: .015 }); },
  more: (c, at) => { const o = at('Head'), leaf = { mat: FUR, rough: .11, grain: 8, melt: .05,
    colour: (p, n) => { const k = (.5 + spots(p.x * 9, p.y * 9, p.z * 9)) * (.75 + .35 * n.y); return [.075 * k, .105 * k, .03 * k]; } }; for (const [x, y, z, r] of CROWN) c.ball('Head', [x, o.y + y, o.z + z],
      [r, r * .78, r], leaf); },
  parts: at => [leaves(at), coals(at, [.8, .5, .1], { y: .058, z: .13, r: .016 }),
    sides.flatMap(([s, k]) => { const o = at(`foot_${s}`), a = at(`upperarm_${s}`); return [...[0, .9, -.9, 2.3].map(t => root(`foot_${s}`, [[o.x, .07, o.z + .05], [o.x + Math.sin(t) * .12, .05, o.z + .05 + Math.cos(t) * .14], [o.x + Math.sin(t) * .24, .005, o.z + .05 + Math.cos(t) * .26]], .035)), root(`upperarm_${s}`, [[a.x, a.y, a.z], [a.x + k * .04, a.y + .2, a.z - .05], [a.x + k * .14, a.y + .34, a.z - .06]], .035), root(`upperarm_${s}`, [[a.x + k * .03, a.y + .17, a.z - .05], [a.x - k * .05, a.y + .3, a.z - .1]], .02)]; }),
      [...Array(7)].map((_, i) => root('Head', [[Math.sin(i * 2) * .04, at('Head').y - .07, at('Head').z + .1], [Math.sin(i * 2) * .06, at('Head').y - .2, at('Head').z + .15],
        [Math.sin(i * 2) * .05, at('Head').y - .3 - (i % 3) * .04, at('Head').z + .12]], .022))]
});

const MUD = coat([.062, .045, .03], { patch: .9, grain: 5, back: 1.1 });
/** A heap of mud with arms. What it ate looks out of it. */
export const sludge = (m, man) => giant(m, man, {
  mat: HIDE, colour: MUD, rough: .045, grain: 8, melt: .12, cell: .03, frame: { leg: .5, torso: 1.15, wide: 1.7, arm: 1.35, hunch: .16, hips: 1.2 },
    body: { belly: .32, chest: .28, shoulder: .15, upper: [.12, .1], lower: [.115, .11], hand: .11, thigh: [.15, .12], calf: [.13, .12], foot: .1 }, clips: { hit: 'SLAM', isArmed: false, arms: 16, slow: 1.7 },
  head: (c, { y, z }) => c.ball('Head', [0, y + .02, z], [.17, .14, .16]).limb('Head', [-.09, y + .07, z + .12], [.09, y + .07, z + .12], .035, .035, { melt: .05 })
    .hole('Head', [-.07, y - .05, z + .17], [.07, y - .05, z + .17], .04, .04, { melt: .03 }),
  more: (c, at) => { const p = at('pelvis'); c.limb('pelvis', [0, .1, p.z - .02], [0, p.y + .1, p.z], .46, .33, { wide: [1, .8, 1] }); for (let i = 0; i < 9; i++) { const a = i * .7,
    r = .42 + (i % 3) * .07; c.ball('pelvis', [Math.sin(a) * r, .05, p.z + Math.cos(a) * r], [.17, .09, .17]); } },
  parts: at => { const p = at('pelvis'), c = at('spine_03'); return [coals(at, [.85, .6, .12], { x: .07, y: .045, z: .165, r: .027 }), gullet(at), wheel('spine_01', [.24, p.y + .2, p.z - .2]),
    ...[[.2, .1, .22, .5], [-.27, .18, .12, -.6], [-.1, .25, -.25, .3], [.1, -.3, .33, -.2]].map(([x, y, z, k]) => bone('spine_02', [x, c.y + y - .2, c.z + z], k)), skullOf('spine_02', [-.17, c.y - .2, c.z + .24])]; }
});
const gullet = at => { const { y, z } = at('Head'), parts = [Shape.grid(8, 3, (u, v) => { const a = (u - .5) * 1.5; return V(Math.sin(a) * .15, y - .06 + (v - .5) * .1 * Math.cos(a), z + .035 + Math.cos(a) * .155); },
  { mat: PLAIN, bone: 'Head', colour: [.012, .007, .005] }, true)]; for (let i = 0; i < 6; i++) { const a = (i - 2.5) * .23; parts.push(spike('Head',
    [[Math.sin(a) * .155, y - .012, z + .04 + Math.cos(a) * .158], [Math.sin(a) * .155, y - .045, z + .045 + Math.cos(a) * .16], [Math.sin(a) * .15, y - .085 - (i % 2) * .02, z + .04 + Math.cos(a) * .158]], .014, {},
      4)); } return parts; };
const bone = (on, [x, y, z], k) => Shape.bar([V(x, y, z), V(x + k * .05, y + .02, z + Math.sign(z) * .03), V(x + k * .3, y + .1, z + Math.sign(z) * .1), V(x + k * .34, y + .12, z + Math.sign(z) * .11)], [.014, .014, .012, .026],
  6, { mat: PLAIN, bone: on, colour: [.4, .35, .26] });
const skullOf = (on, [x, y, z]) => Shape.lathe([[.01, .07], [.05, .055], [.065, .02], [.055, -.02], [.035, -.05], [.03, -.075], [.005, -.078]], 9, { mat: PLAIN, bone: on, colour: [.42, .37, .28] })
  .turn(turned(X, -20)).move(x, y, z);
const wheel = (on, at) => { const s = new Shape(), look = { mat: WOOD, bone: on, colour: [.8, .7, .6] }; s.add(Shape.bar(Array.from({ length: 17 }, (_, i) => V(Math.cos(i * Math.PI / 8) * .2, Math.sin(i * Math.PI / 8) * .2, 0)), Array(17).fill(.018), 5, look)); for (let i = 0; i < 4; i++) { const a = i * Math.PI / 4; s.add(Shape.bar([V(Math.cos(a) * .2, Math.sin(a) * .2, 0), V(-Math.cos(a) * .2, -Math.sin(a) * .2, 0)], [.01, .01], 4, look)); } return s.turn(turned(Y, 50))
  .turn(turned(X, -25)).move(...at); };

export const grumbler = (m, man) => giant(m, man, {
  frame: { leg: .8, torso: 1.05, wide: 1.45, arm: 1.1, hunch: .06, hips: 1.4 }, body: { belly: .29, chest: .24, shoulder: .125, upper: [.1, .085], lower: [.095, .07], hand: .08, thigh: [.135, .1], calf: [.095, .066], foot: .078 },
    colour: coat([.2, .165, .11], scars), head: skull({ r: .125, brow: .028, jaw: .105, out: .035, nose: [.042, .045], ears: [.09, .038] }), clips: { arms: 20 },
  parts: at => [gaze(at, { r: .125, colour: [.05, .04, .03] }), tusks(at, { x: .055, out: .2, long: .04 }), toes(at), kilt(at, { r: .3, low: .44, flat: .95, mat: TEAM, colour: [1, 1, 1] }), club(at, { studs: 0 }), sash(at, .19)]
});
