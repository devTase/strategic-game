/* Giants: bodies with two legs in other proportions than a man. They use the free clips of people, slower and with more weight. Their size comes from the page. */
import { Quaternion } from 'three';
import { HIDE, IRON, LEATHER, Shape, WOOD } from './shape.mjs';
import { V } from './rig.mjs';
import { Clay } from './clay.mjs';
import { actor } from './clips.mjs';
import { X, Z, film, keys } from './gait.mjs';
import { beast, coat, eye, sides, spike } from './wildlife.mjs';

/** The bones of a man with other legs, arms and shoulders. {@code hunch} brings the head to the front. */
function bonesOf(man, { leg = 1, torso = 1, wide = 1, arm = 1, hunch = 0, neck = 1, hips = 1, extra = {} }) {
  const pelvis = man.get('pelvis').at.y, out = new Map(), lift = y => y <= pelvis ? y * leg : pelvis * leg + (y - pelvis) * torso;
  for (const [name, { at, parent }] of man) {
    if (name === 'string') continue; const p = at.clone(), k = Math.max(0, (at.y - pelvis) / .6), side = Math.sign(at.x), isArm = /arm|hand/.test(name); p.y = lift(at.y); p.z += hunch * k * k;
    if (isArm) { p.y = lift(1.43); p.x = side * (.18 * wide + (Math.abs(at.x) - .18) * arm); p.z = hunch * .62 + (at.z + .05); } else if (/thigh|calf|foot|ball/.test(name)) p.x = side * .08 * hips * (name.startsWith('thigh') ? 1.15 : 1.35);
    if (name === 'Head') { p.y = out.get('neck_01').at.y + .08 * neck; p.z = out.get('neck_01').at.z + .05 + hunch * .25; }
    out.set(name, { at: p, parent, turn: new Quaternion() });
  }
  for (const [name, [parent, x, y, z]] of Object.entries(extra)) out.set(name, { at: out.get(parent).at.clone().add(V(x, y, z)), parent, turn: new Quaternion(), isExtra: true });
  return out;
}

/** The flesh of a giant. All numbers are for a body of 1.8 metres. */
function flesh(clay, at, { belly = .2, chest = .22, shoulder = .11, upper = [.085, .07], lower = [.078, .055], hand = .065, thigh = [.11, .08], calf = [.085, .055], foot = .07, fingers = 3, hump = 0 }) {
  const p = n => at(n).toArray(), top = at('spine_03'), pelvis = at('pelvis'), mid = at('spine_02');
  clay.ball('pelvis', [0, pelvis.y + .02, pelvis.z], [thigh[0] * 1.7, .13, thigh[0] * 1.35]).ball('spine_01', [0, mid.y - .03, mid.z + belly * .3], [belly, belly * 1.0, belly * .95])
    .limb('spine_03', [0, mid.y + .03, mid.z], [0, top.y + .05, top.z + .01], chest * .92, chest, { wide: [1.12, 1, .8] });
  if (hump) clay.ball('spine_03', [0, top.y + .16, top.z - .1], [chest * 1.1, hump, chest * .8]);
  clay.limb('neck_01', [0, top.y + .12, top.z + .03], p('Head'), .1, .085);
  for (const [s, k] of sides) {
    const a = at(`upperarm_${s}`), b = at(`lowerarm_${s}`), c = at(`hand_${s}`), h = at(`thigh_${s}`), f = at(`foot_${s}`), t = at(`ball_${s}`);
    clay.ball('spine_03', [k * chest * .48, top.y + .03, top.z + chest * .62], [chest * .52, chest * .4, chest * .28], { melt: .05 }).limb(`clavicle_${s}`, [k * .05, top.y + .17, top.z - .03], a.toArray(), .07, shoulder * .8)
      .ball(`upperarm_${s}`, a.toArray(), shoulder);
    clay.limb(`upperarm_${s}`, a.toArray(), b.toArray(), upper[0], upper[1]).limb(`lowerarm_${s}`, [b.x + k * .03, b.y, b.z], c.toArray(), lower[0], lower[1])
      .ball(`hand_${s}`, [c.x + k * hand * .6, c.y - .005, c.z + .005], [hand, hand * .62, hand * .9], { melt: .03 });
    for (let i = 0; i < fingers; i++) { const z = c.z + (i - (fingers - 1) / 2) * hand * .68; clay.limb(`hand_${s}`, [c.x + k * hand * 1.2, c.y, z], [c.x + k * hand * 2.1, c.y - hand * .75, z], hand * .33,
      hand * .24, { melt: .018 }); }
    clay.limb(`hand_${s}`, [c.x + k * hand * .5, c.y, c.z + hand * .8], [c.x + k * hand * 1.3, c.y - hand * .5, c.z + hand * 1.25], hand * .32, hand * .25, { melt: .018 });
    clay.limb(`thigh_${s}`, h.toArray(), p(`calf_${s}`), thigh[0], thigh[1]).limb(`calf_${s}`, p(`calf_${s}`), [f.x, f.y + .03, f.z], calf[0], calf[1])
      .ball(`calf_${s}`, [f.x, (at(`calf_${s}`).y + f.y) / 2 + .06, f.z - .015], [calf[0] * .85, .12, calf[0] * .9])
        .limb(`foot_${s}`, [f.x, foot * .75, f.z], [t.x * 1.08, foot * .62, t.z + .07], foot, foot * .85, { wide: [1, .8, 1], melt: .05 });
  }
}

/** A cloth around the hips that follows both legs. */
export function kilt(at, { low = .5, r = .2, flat = .85, colour = [.5, .42, .36], mat = LEATHER, tear = .05 }) {
  const y = at('pelvis').y + .07, z = at('pelvis').z + .015, bone = p => { const down = Math.max(0, Math.min(1, (y - p.y) / (y - low))) * .85,
    left = Math.max(0, Math.min(1, p.x / .16 + .5)); return [['pelvis', 1 - down], ['thigh_l', down * left], ['thigh_r', down * (1 - left)]].filter(b => b[1] > .001); };
  return Shape.grid(26, 4, (u, v) => { const a = u * Math.PI * 2,
    k = r * (1 + v * .28) * (1 + .05 * v * Math.cos(a * 7)); return V(Math.sin(a) * k, y + (low - y) * v + (v > .9 ? Math.sin(u * 61) * tear : 0), z + Math.cos(a) * k * flat); }, { mat, bone, colour }, true);
}
/** What the right hand holds. It goes along Z in the rest pose. {@code rings} are its thickness: [place, radius]. */
export function haft(at, rings, look = {}, n = 9) {
  const c = at('hand_r'), x = c.x - .07, y = c.y - .04, z = c.z + .01; return Shape.bar(rings.map(([d]) => V(x, y, z + d)), rings.map(r => r[1]), n, { mat: WOOD, bone: 'hand_r', ...look });
}
export const inHand = (at, [x, y, z]) => { const c = at('hand_r'); return [c.x - .07 + x, c.y - .04 + y, c.z + .01 + z]; };
function club(at, { long = .75, thick = .07, studs = 9 } = {}) {
  const parts = [haft(at, [[-.14, .018], [0, .022], [long * .45, .035], [long * .75, thick], [long * .95, thick * .95], [long, thick * .4]])];
  for (let i = 0; i < studs; i++) { const a = i * 2.4, d = long * (.62 + .32 * (i % 3) / 2),
    r = thick * .8; parts.push(spike('hand_r', [inHand(at, [Math.cos(a) * r, Math.sin(a) * r, d]), inHand(at, [Math.cos(a) * r * 2, Math.sin(a) * r * 2, d + .01])], .014, { mat: IRON, colour: [1, 1, 1] }, 5)); } return parts;
}

/** The clips of a giant. {@code arms} keeps the arms away from a large belly, and {@code also} moves the bones that a man does not have. */
function moves(bones, m, { arms = 12, slow = 1.3, lean = 0, hit = 'Sword_Attack', idle = 'Idle_Loop', walk = 'Walk_Loop', leg = 1, isArmed = true, also = p => p }) {
  const a = actor(m, bones), extra = [...bones].filter(([, b]) => b.isExtra), free = pose => pose.bend('spine_01', X, lean).bend('neck_01', X, -lean).bend('upperarm_l', Z, arms).bend('upperarm_r', Z, -arms);
  const all = (pose, name, t) => { for (const [bone, { parent }] of extra) { pose.turn.set(bone, pose.turn.get(parent).clone()); pose.join(parent); } return also(pose, name, t); };
  const carry = pose => isArmed ? pose.hand('r', pose.at.get('hand_r').clone().add(V(-.02, .06, .08)), V(-.5, .55, .6), V(-.2, -.5, .6)) : pose;
  const clip = (name, from, k = slow, more, change = p => p) => film(name, a.length(from) * k, t => all(change(free(a.base(from, t))), name, t), more);
  return [clip('STAND', idle, slow, {}, carry), clip('WALK', walk, slow, { pace: 1.35 * leg / slow }, carry), clip('RUN', 'Jog_Fwd_Loop', slow, { pace: 3.7 * leg / slow }, carry),
    hit === 'SLAM' ? film('HIT', 1.25 * slow, t => all(slam(a, free, t), 'HIT', t)) : clip('HIT', hit, slow), clip('DIE', 'Death01', slow * .8, { isLoop: false })];
}
/** Both arms go up and come down on the ground before the giant. */
function slam(a, free, t) {
  const up = keys(t, [0, 0], [.35, 1], [.5, -1], [.68, -.8], [1, 0]), pose = free(a.base('Idle_Loop', t)).bend('spine_01', X, -up * 22).bend('spine_02', X, -up * 14), chest = pose.at.get('spine_03');
  for (const [s, k] of sides) {
    const wide = Math.abs(a.bones.get(`upperarm_${s}`).at.x), goal = chest.clone()
      .add(V(k * wide * .8, keys(t, [0, -.5], [.35, .62], [.5, -.62], [.68, -.62], [1, -.5]), keys(t, [0, .12], [.35, .05], [.5, .6], [.68, .58], [1, .12])));
    pose.hand(s, goal, V(k * .2, .1 + Math.max(0, up), 1), V(0, -1, .3));
  }
  return pose;
}

/** One giant: its numbers, its flesh and what it wears. */
export function giant(m, man, { frame = {}, body = {}, colour, mat = HIDE, rough = .01, grain = 14, cell = .026, melt = .075, head, parts = () => [], clips = {}, more }) {
  const bones = bonesOf(man, frame), at = n => bones.get(n).at, clay = new Clay({ cell, melt, rough, grain, look: { mat, colour } });
  if (body) flesh(clay, at, body); head?.(clay, at('Head'), at); more?.(clay, at);
  return beast({ bones }, clay, parts(at).flat(), moves(bones, m, { leg: frame.leg, ...clips }));
}

// --- Heads and faces

/** A heavy head with a brow, a jaw and a nose. Everything is beside the bone of the head. */
const skull = ({ r = .12, brow = .03, jaw = .09, out = .05, nose = [.03, .05], ears = [.1, .03], low = .05 }) => (c, { y, z }) => {
  c.ball('Head', [0, y + .07, z + .02], [r, r * 1.05, r * 1.1], { melt: .05 }).limb('Head', [-r * .6, y + .1, z + r * .95], [r * .6, y + .1, z + r * .95], brow, brow, { melt: .035 })
    .ball('Head', [0, y - low + .01, z + r * .45 + out], [jaw * 1.15, jaw * .75, jaw], { melt: .05 });
  c.limb('Head', [0, y + .075, z + r * 1.02], [0, y + .035, z + r * 1.12 + nose[1] * .5], nose[0] * .7, nose[0], { melt: .025 })
    .hole('Head', [-jaw * .7, y - low + .012, z + r * .5 + out + jaw], [jaw * .7, y - low + .012, z + r * .5 + out + jaw], .011, .011, { melt: .012 });
  for (const [, k] of sides) { c.limb('Head', [k * r * .85, y + .05, z - .01], [k * (r + ears[0]), y + .05 + ears[0] * .55, z - .03 - ears[0] * .3], ears[1], ears[1] * .25, { wide: [1, 1, .5], melt: .03 }); c.hole('Head',
    [k * r * .42, y + .068, z + r * 1.06], [k * r * .46, y + .066, z + r * 1.06], .019, .019, { melt: .02 }); }
};
const gaze = (at, { r = .12, x = .42, y = .066, out = .93, size = .014, colour = [.45, .28, .05] }) => sides.map(([, k]) => eye('Head', [k * r * x, at('Head').y + y, at('Head').z + r * out + .012], size, { colour }));
const tusks = (at, { x = .045, low = .045, out = .2, long = .07, thick = .014,
  up = 1 }) => sides.map(([, k]) => { const { y, z } = at('Head');
  return spike('Head', [[k * x, y - low, z + out - .015], [k * x * 1.2, y - low + long * .5 * up, z + out + .012], [k * x * 1.15, y - low + long * up, z + out]], thick); });
export const horns = (at, points, thick, look) => sides.map(([, k]) => { const { y, z } = at('Head'); return spike('Head', points.map(([a, b, c]) => [k * a, y + b, z + c]), thick, look, 8); });
/** Hair or fur of single locks between two places. */
const tufts = (bone, count, place, colour) => Array.from({ length: count },
  (_, i) => { const [root, way] = place(i / (count - 1), i); return spike(bone, [root, root.map((x, j) => x + way[j] * .55), root.map((x, j) => x + way[j] + (j === 1 ? -.02 : 0))], .014, { colour }, 3); });
const toes = at => sides.flatMap(([s, k]) => [-.03, .005, .04].map(d => { const { x, z } = at(`ball_${s}`); return spike(`foot_${s}`, [[x * 1.08 + d * k, .045, z + .11], [x * 1.08 + d * k, .035, z + .145], [x * 1.08 + d * k, .012, z + .16]], .013, { colour: [.09, .075, .05] }, 5); }));

const scars = { belly: 1.25, back: .85, patch: .7, grain: 9 };
export const troll = (m, man) => giant(m, man, {
  frame: { leg: .84, torso: 1.06, wide: 1.45, arm: 1.22, hunch: .2, hips: 1.3 },
    body: { belly: .2, chest: .235, shoulder: .125, upper: [.095, .08], lower: [.1, .07], hand: .085, thigh: [.125, .09], calf: [.095, .065], foot: .08, hump: .12 },
  colour: coat([.1, .115, .08], scars), rough: .022, grain: 15, head: skull({ r: .115, brow: .034, jaw: .1, out: .065, nose: [.034, .11], ears: [.13, .034] }), clips: { arms: 10, lean: 8 },
  parts: at => [gaze(at, { r: .115 }), tusks(at, { x: .055, out: .225, long: .075 }), toes(at), kilt(at, { r: .24, low: .44 }), club(at),
    tufts('spine_03', 18, (t, i) => [[(i % 3 - 1) * .05, at('spine_03').y + .33 - t * .2, at('spine_03').z - .1 - t * .16], [0, .07, -.07]], [.03, .032, .022])]
});
/** Only a king has the parts of this group. */
const KING = 2, GOLD = { mat: IRON, colour: [1, .74, .34] };
export const crown = at => {
  const { y, z } = at('Head'), on = (a, r, up) => [Math.sin(a) * r, y + up, z + .01 + Math.cos(a) * r * 1.07], parts = [Shape.grid(20, 1, (u, v) => V(...on(u * Math.PI * 2, .122, .13 + v * .05)), { ...GOLD, bone: 'Head' }, true)];
  for (let i = 0; i < 8; i++) parts.push(spike('Head', [on(i * Math.PI / 4, .122, .17), on(i * Math.PI / 4, .135, .27)], .022, GOLD, 4)); return parts;
};
export const ogre = (m, man) => giant(m, man, {
  frame: { leg: .82, torso: 1.1, wide: 1.5, arm: 1.1, hunch: .08, hips: 1.5 }, body: { belly: .3, chest: .25, shoulder: .13, upper: [.105, .09], lower: [.1, .075], hand: .082, thigh: [.145, .1], calf: [.1, .07], foot: .08 },
  colour: coat([.22, .14, .088], scars), rough: .01, head: skull({ r: .12, brow: .032, jaw: .11, out: .04, nose: [.036, .05], ears: [.07, .03] }), clips: { arms: 20 },
  parts: at => [gaze(at, {}), tusks(at, { x: .06, out: .205, long: .06, thick: .016 }), toes(at), kilt(at, { r: .305, low: .42, flat: .95 }), club(at, { long: .85, thick: .085, studs: 14 }), strap(at, .3),
    crown(at).map(s => s.each(() => ({ group: KING })))]
});
/** A belt over one shoulder. */
const strap = (at, r) => { const { y, z } = at('spine_02'); return Shape.grid(22, 1,
  (u, v) => { const a = u * Math.PI * 2, x = Math.sin(a) * r * .98, up = Math.sin(a) * .24; return V(x, y + .06 + up + (v - .5) * .055, z + .06 + Math.cos(a) * (r * .95) * (.92 - Math.max(0, Math.sin(a)) * .1)); },
    { mat: LEATHER, bone: p => [[p.y > y + .06 ? 'spine_03' : 'spine_01', 1]], colour: [.8, .7, .6] }, true); };
export const cyclops = (m, man) => giant(m, man, {
  frame: { leg: .92, torso: 1.06, wide: 1.42, arm: 1.12, hunch: .1, hips: 1.35 },
    body: { belly: .235, chest: .25, shoulder: .13, upper: [.1, .085], lower: [.098, .07], hand: .078, thigh: [.13, .095], calf: [.098, .066], foot: .076 },
  colour: coat([.27, .15, .11], scars), head: (c, p, at) => { skull({ r: .125, brow: .02, jaw: .095, out: .04, nose: [.03, .04], ears: [.06, .028] })(c, p, at); c.hole('Head', [0, p.y + .095, p.z + .165], [0, p.y + .095, p.z + .165], .047, .047, { melt: .02 })
    .limb('Head', [-.07, p.y + .15, p.z + .125], [.07, p.y + .15, p.z + .125], .026, .026, { melt: .03 }); }, clips: { arms: 14 },
  parts: at => { const { y, z } = at('Head'); return [eye('Head', [0, y + .095, z + .115], .045, { colour: [.5, .45, .36] }), eye('Head', [0, y + .095, z + .144], .022, { colour: [.3, .16, .03] }),
    eye('Head', [0, y + .095, z + .158], .011), spike('Head', [[0, y + .16, z + .08], [0, y + .24, z + .12], [0, y + .33, z + .13]], .03, {}, 8), tusks(at, { x: .05, out: .2, long: .05 }), toes(at), kilt(at, { r: .25, low: .46 }),
      club(at, { long: .95, thick: .095, studs: 16 })]; }
});
export { flesh, gaze, skull, tufts, toes, club, tusks, scars };
