/* Cinderwing, the great dragon. It stands on four legs, sleeps with folded wings, flies from place to place, and breathes fire. */
import { EMBER, PLAIN, SCALE, Shape } from './shape.mjs';
import { V } from './rig.mjs';
import { Clay, spots } from './clay.mjs';
import { Walker, X, Y, Z, film, keys, soft, wave } from './gait.mjs';
import { beast, claws, eye, hide, sides, spike } from './wildlife.mjs';
import { BEARING, pinions, spread } from './pinions.mjs';

const DARK = [.046, .039, .035], ASH = [.09, .07, .055], PLATE = [.14, .1, .062], HORN = [.06, .05, .04];

/** The middle of the body from the head to the end of the tail: the bone, y and z. */
const LINE = [['neck3', 2.66, 1.5], ['neck3', 2.42, 1.4], ['neck2', 2.2, 1.31], ['neck2', 1.98, 1.2], ['neck', 1.78, 1.04], ['neck', 1.6, .84], ['chest', 1.42, .55], ['chest', 1.35, .2], ['root', 1.27, -.15],
  ['hips', 1.2, -.55], ['hips', 1.16, -.95], ['tail1', 1.08, -1.35], ['tail1', .98, -1.75], ['tail2', .85, -2.15], ['tail2', .72, -2.55], ['tail3', .58, -2.95], ['tail3', .47, -3.35], ['tail4', .38, -3.75],
  ['tail4', .32, -4.15], ['tail5', .29, -4.6]];
/** One place on this line. {@code back} looks away from the belly. */
function along(t) {
  const u = Math.min(.9999, t) * (LINE.length - 1), i = u | 0, [bone, y, z] = LINE[i], [, y1, z1] = LINE[i + 1], way = V(0, y1 - y, z1 - z).normalize();
  return { bone, at: V(0, y + (y1 - y) * (u - i), z + (z1 - z) * (u - i)), way, back: V(0, -way.z, way.y) };
}
/** The place where a line from the inside goes through the skin. */
function onSkin(clay, from, way) { const p = from.clone(); for (let i = 0; i < 80 && clay.at(p.x, p.y, p.z) < 0; i++) p.addScaledVector(way, .012); return p; }

const bones = () => new Walker({
  bones: {
    root: [null, 0, 1.27, -.15], hips: ['root', 0, 1.18, -.75], chest: ['root', 0, 1.38, .35], neck: ['chest', 0, 1.56, .8], neck2: ['neck', 0, 1.92, 1.16], neck3: ['neck2', 0, 2.34, 1.37], head: ['neck3', 0, 2.72, 1.52], jaw: ['head', 0, 2.72, 1.62],
    tail1: ['hips', 0, 1.12, -1.15], tail2: ['tail1', 0, .92, -1.95], tail3: ['tail2', 0, .65, -2.75], tail4: ['tail3', 0, .43, -3.55], tail5: ['tail4', 0, .31, -4.3], ...BEARING
  }, tails: 5,
  front: [[.34, 1.3, .5], [.56, .82, .26], [.48, .3, .46], [.48, .08, .58]], back: [[.3, 1.14, -.8], [.52, .76, -.46], [.43, .34, -1.02], [.43, .08, -.84]]
});

/** Dark scales with lighter flanks, as burnt wood. */
function paint(p, n) {
  const wide = spots(p.x * 2.2, p.y * 2.2, p.z * 2.2), fine = spots(p.x * 9, p.y * 9, p.z * 9), flank = Math.max(0, .55 - Math.abs(n.y)) * wide * 1.5;
  return DARK.map((x, i) => (x + (ASH[i] - x) * Math.min(1, flank + Math.max(0, -n.y) * .7)) * (.6 + .8 * fine));
}

function body(walker) {
  const clay = new Clay({ cell: .036, melt: .17, rough: .016, grain: 15, look: { mat: SCALE, colour: paint } });
  const foot = (c, bone, { x, z }) => { for (const a of [-1, 0, 1]) c.limb(bone, [x, .1, z], [x + a * .11, .05, z + .2 - Math.abs(a) * .05], .085, .045, { melt: .05 }); c.limb(bone, [x, .09, z], [x, .05, z - .14], .07, .035, { melt: .05 }); };
  return hide(walker, clay, { legs: { f: [.25, .15, .1, .085], h: [.33, .18, .1, .09], paw: foot }, more: c => { trunk(c); neckAndTail(c); head(c); } });
}
function trunk(c) {
  c.limb('chest', [0, 1.28, .12], [0, 1.4, .58], .42, .38, { wide: [.92, 1.12, 1] }).limb('root', [0, 1.26, -.45], [0, 1.27, .1], .31, .38, { wide: [.95, 1.05, 1] }).limb('hips', [0, 1.17, -1.0], [0, 1.2, -.5], .29, .32);
  for (const [s, k] of sides) {
    c.ball('chest', [.22 * k, 1.66, .33], [.17, .13, .2], { melt: .1 });
    c.ball('chest', [.27 * k, 1.5, .42], [.2, .3, .3]).ball(`h_${s}1`, [.36 * k, 1.05, -.72], [.17, .31, .29]).ball(`f_${s}1`, [.44 * k, 1.1, .4], [.13, .24, .18]);
    c.ball(`h_${s}3`, [.44 * k, .4, -1.02], [.06, .1, .08], { melt: .08 }).ball(`f_${s}2`, [.55 * k, .84, .22], [.08, .11, .1], { melt: .08 });
  }
}
function neckAndTail(c) {
  const P = i => [0, LINE[i][1], LINE[i][2]], thick = [.15, .155, .17, .19, .225, .28, .3, 0, 0, 0, .27, .24, .205, .175, .145, .118, .094, .072, .052, .03];
  for (let i = 0; i < LINE.length - 1; i++) if (thick[i] && thick[i + 1]) c.limb(LINE[i][0], P(i), P(i + 1), thick[i], thick[i + 1], { wide: [.92, 1, 1], melt: i > 12 ? .08 : .15 });
}
function head(c) {
  c.ball('head', [0, 2.84, 1.68], [.17, .145, .25], { melt: .1 }).limb('head', [0, 2.83, 1.82], [0, 2.75, 2.34], .135, .088, { wide: [1, .72, 1], melt: .08 }).ball('head', [0, 2.785, 2.37], [.088, .058, .075], { melt: .05 });
  c.limb('jaw', [0, 2.67, 1.6], [0, 2.585, 2.26], .125, .07, { wide: [1.05, .55, 1], melt: .03 }).ball('jaw', [0, 2.57, 2.27], [.06, .05, .06], { melt: .04 });
  for (const [, k] of sides) {
    c.limb('head', [.1 * k, 2.95, 1.55], [.125 * k, 2.915, 1.95], .055, .03, { melt: .05 }).ball('head', [.14 * k, 2.74, 1.64], [.07, .1, .15], { melt: .08 });
    c.ball('head', [.05 * k, 2.835, 2.36], [.03, .03, .05], { melt: .03 }).limb('head', [.05 * k, 2.89, 2.0], [.045 * k, 2.83, 2.3], .03, .022, { melt: .05 });
  }
}

/** Horns, teeth and eyes. */
function face() {
  const teeth = k => [...Array(9).keys()].flatMap(i => {
    const z = 1.88 + i * .058, x = (.122 - i * .0052) * k, long = i === 7 ? .1 : i % 3 === 0 ? .07 : .048;
    return [spike('head', [[x, 2.755 - i * .006, z], [x * 1.04, 2.755 - i * .006 - long * .6, z + .008], [x * .98, 2.755 - i * .006 - long, z - .004]], .014, {}, 4),
      spike('jaw', [[x * .84, 2.665 - i * .009, z - .02], [x * .9, 2.665 - i * .009 + long * .5, z - .012], [x * .86, 2.665 - i * .009 + long * .85, z - .02]], .012, {}, 4)];
  });
  const horns = k => [[[.11, 2.95, 1.6], [.2, 3.07, 1.38], [.27, 3.12, 1.1], [.27, 3.2, .82], [.21, 3.36, .6]], [[.16, 2.84, 1.52], [.28, 2.87, 1.34], [.34, 2.84, 1.12], [.34, 2.88, .94]], [[.17, 2.74, 1.52], [.26, 2.7, 1.38], [.31, 2.62, 1.22]],
    [[.11, 2.6, 1.68], [.17, 2.53, 1.55], [.19, 2.44, 1.42]]].map((line, i) => spike('head', line.map(([x, y, z]) => [x * k, y, z]), [.066, .042, .032, .024][i], { colour: HORN }, 8 - i));
  const brows = k => [1.64, 1.75, 1.86].map((z, i) => spike('head', [[.12 * k, 2.95 - i * .012, z], [.145 * k, 3.02 - i * .016, z - .05], [.15 * k, 3.06 - i * .022, z - .12]], .026, { colour: HORN }, 5));
  const nose = [[2.84, 2.3, .09], [2.87, 2.16, .06]].map(([y, z, tall]) => spike('head', [[0, y, z], [0, y + tall * .6, z - .01], [0, y + tall, z - .05]], .026, { colour: HORN }, 5));
  return [...nose, ...sides.flatMap(([, k]) => [...teeth(k), ...horns(k), ...brows(k), eye('head', [.132 * k, 2.872, 1.9], .03, { mat: EMBER, colour: [.62, .3, .035] }),
    spike('jaw', [[.05 * k, 2.55, 2.22], [.055 * k, 2.48, 2.2], [.05 * k, 2.43, 2.14]], .022, { colour: HORN }, 5), Shape.box([.045 * k - .012, 2.835, 2.405], [.045 * k + .012, 2.85, 2.42], { mat: PLAIN, bone: 'head', colour: [.004, .004, .004] })])];
}

/** High spikes along the back, two rows of small ones beside them, and four blades at the end of the tail. */
function ridge(clay) {
  const parts = [];
  for (let i = 0; i < 44; i++) {
    const t = .01 + i / 44 * .97, { bone, at, way, back } = along(t), tall = (.1 + .16 * Math.sin(Math.min(1, t * 1.9) * Math.PI) ** 1.5) * (i % 2 ? .72 : 1) * (1.05 - t * .45), top = onSkin(clay, at, back), P = (up, on) => top.clone().addScaledVector(back, up).addScaledVector(way, on).toArray();
    parts.push(spike(bone, [P(-.03, -.02), P(tall * .55, tall * .3), P(tall, tall * .95)], .045 * (1.1 - t * .6), { mat: SCALE, colour: HORN }, 5));
    for (const [, k] of sides) {
      const out = back.clone().multiplyScalar(.72).add(V(k * .7, 0, 0)).normalize(), low = onSkin(clay, at, out), Q = (up, on) => low.clone().addScaledVector(out, up).addScaledVector(way, on).toArray(), small = tall * .38;
      parts.push(spike(bone, [Q(-.02, -.02), Q(small * .6, small * .4), Q(small, small * 1.2)], .034 * (1.1 - t * .6), { mat: SCALE, colour: HORN }, 4));
    }
  }
  for (const [x, y, long] of [[.16, .04, .34], [-.16, .04, .34], [.1, .13, .28], [-.1, .13, .28]]) parts.push(spike('tail5', [[0, .3, -4.42], [x * .8, .3 + y * .8, -4.5 - long * .4], [x * 1.5, .3 + y * 1.6, -4.5 - long]], .035, { colour: HORN }, 5));
  return parts;
}
/** Wide plates lie over each other from the throat to the belly. */
function plates(clay) {
  return [...Array(30).keys()].map(i => {
    const t = .03 + i * .0158, { bone, at, way, back } = along(t), wide = (.62 + .25 * Math.min(1, i / 14)) * 1.05;
    return Shape.grid(6, 2, (u, v) => {
      const a = (u - .5) * 2 * wide, out = back.clone().multiplyScalar(-Math.cos(a)).add(V(Math.sin(a), 0, 0)), start = at.clone().addScaledVector(way, (v - .5) * .125);
      return onSkin(clay, start, out).addScaledVector(out, .004 + .022 * v * Math.cos(a * 1.4));
    }, { mat: SCALE, bone, colour: PLATE.map(x => x * (.8 + .4 * spots(i * 3.1, 1, 1))) }, true);
  });
}

/** The neck takes its turn in three parts, and the head looks the other way. */
function bow(pose, neck, head, side = 0) {
  for (const name of ['neck', 'neck2', 'neck3']) pose.bend(name, X, neck / 3).bend(name, Y, side / 3);
  return pose.bend('head', X, head).bend('head', Y, side * .3);
}
const tail = (pose, t, k, lift = 0) => { for (let i = 1; i <= 5; i++) pose.bend(`tail${i}`, Y, wave(t, 1, -i * .13) * k).bend(`tail${i}`, X, lift / 5); return pose; };

function still(walker, t) {
  const breath = wave(t, 2), look = keys(t, [0, 0], [.3, 0], [.42, 26], [.6, 26], [.75, -18], [.88, -18], [1, 0]), pose = walker.pose().move('root', V(0, breath * .012, 0)).bend('chest', X, breath * .8);
  bow(pose, 6 + breath * 2, 4 - breath * 2, look).bend('jaw', X, 4 + Math.max(0, breath) * 4);
  return walker.stand(spread(tail(pose, t, 7), .04 + .03 * breath, 0));
}
/** It rises, takes air, and then the fire comes for a long moment. */
function breathe(walker, t) {
  const rise = keys(t, [0, 0], [.26, 1], [.38, .1], [.74, .1], [1, 0]), blow = keys(t, [0, 0], [.26, 0], [.36, 1], [.74, 1], [.9, 0], [1, 0]), side = blow * wave(t, 2, .1) * 9;
  const pose = walker.pose().move('root', V(0, rise * .1 - blow * .1, -rise * .22 - blow * .2)).bend('root', X, -9 * rise + 4 * blow);
  bow(pose, 2 - 30 * rise + 8 * blow, 4 + 20 * rise + 32 * blow, side).bend('jaw', X, 8 + 30 * blow + 6 * rise);
  return walker.stand(spread(tail(pose, t, 9, 8 * blow), keys(t, [0, .04], [.28, .95], [.74, .8], [1, .04]), keys(t, [0, 0], [.28, .75], [.42, .35], [.74, .45], [1, 0])));
}
/** In the air the legs hang back, and the body goes against the wings. */
function fly(walker, t) {
  const beat = Math.cos((t < .58 ? t / .58 * .5 : .5 + (t - .58) / .42 * .5) * Math.PI * 2), pose = walker.pose().move('root', V(0, -beat * .16, 0)).bend('root', X, -4 + beat * 3);
  for (const s of ['l', 'r']) pose.bend(`f_${s}1`, X, 62).bend(`f_${s}2`, X, -46).bend(`f_${s}3`, X, 50).bend(`h_${s}1`, X, 74).bend(`h_${s}2`, X, -30).bend(`h_${s}3`, X, 52);
  bow(pose, 62 - beat * 4, -44 + beat * 4).bend('jaw', X, 5);
  return spread(tail(pose, t, 5, 16), 1 - Math.max(0, -wave(t, 1, .3)) * .12, beat * .78 + .12, wave(t, 1, .02) * .3);
}
/** The legs give way, and the neck falls last. */
function die(walker, t) {
  const down = soft(Math.min(1, t * 1.9)), last = soft(Math.max(0, Math.min(1, t * 1.9 - .55))), pose = walker.pose().move('root', V(.1 * down, -.86 * down, 0)).bend('root', Z, -10 * down);
  bow(pose, -30 * Math.sin(down * Math.PI) + 104 * last, -52 * last, 24 * last).bend('jaw', X, 26 * down).bend('head', Z, 24 * last);
  return spread(walker.stand(tail(pose, 0, 0, -6 * down)), .05 + .6 * down, -.3 * last + .5 * Math.sin(down * Math.PI));
}

export function cinderwing() {
  const walker = bones(), clay = body(walker), parts = [...face(), ...ridge(clay), ...plates(clay), ...pinions({ skin: [.05, .021, .017], arm: DARK.map(x => x * 1.15), horn: HORN })];
  for (const [name, leg] of walker.legs) { const { x, z } = walker.bones.get(leg[3]).at; parts.push(...claws(leg[3], { x, y: .035, z: z + (name[0] === 'f' ? .2 : .19) }, 1, 3, .24, .17, .034)); }
  const clips = [film('STAND', 6.4, t => still(walker, t)), film('WALK', 1.7, t => fly(walker, t)), film('HIT', 3, t => breathe(walker, t)), film('DIE', 2.4, t => die(walker, t), { isLoop: false })];
  return beast(walker, clay, parts, clips, { most: [13000, 4200, 1300, 380, 150], keep: [1, .7, .35, .16, .08] });
}
