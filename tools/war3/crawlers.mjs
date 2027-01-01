/* Spiders, toads, serpents, the hydra, the gazer, the tortoise, and the small house of wax. */
import { EMBER, FUR, HIDE, PLAIN, ROCK, SCALE, Shape, WOOD } from './shape.mjs';
import { V } from './rig.mjs';
import { Clay, spots } from './clay.mjs';
import { Pose } from './pose.mjs';
import { Walker, X, Y, Z, film, keys, reach, rigOf, wave } from './gait.mjs';
import { beast, boar, claws, coat, eye, hide, ring, sides, spike, TAME } from './wildlife.mjs';
import { WAX, flame } from './wax.mjs';

const TIMES = { STAND: 3.4, WALK: 1, RUN: .6, HIT: 1.1, DIE: 1.3 };
/** The five clips of something that has its own way to move. {@code paces} are the metres in a second for WALK and RUN. */
const five = (bones, move, paces, times = {}) => Object.entries({ ...TIMES, ...times })
  .map(([name, s]) => film(name, s, t => move(new Pose(bones), name, t), { isLoop: name !== 'DIE', ...(paces[name] ? { pace: paces[name] } : {}) }));

// --- Spiders

export function spider() {
  const list = { root: [null, 0, .46, 0], belly: ['root', 0, .5, -.16], fang_l: ['root', .05, .42, .3], fang_r: ['root', -.05, .42, .3] }, legs = [];
  for (const [s, k] of sides) [[.62, .78], [.9, .32], [.9, -.3],
    [.64, -.85]].forEach(([x, z], i) => { const n = `leg_${s}${i}`, o = V(k * .12, .44, .17 - i * .1), f = V(k * x, .0, z), knee = o.clone().lerp(f, .42).setY(.92),
      low = o.clone().lerp(f, .8).setY(.42); list[`${n}a`] = ['root', ...o.toArray()]; list[`${n}b`] = [`${n}a`, ...knee.toArray()]; list[`${n}c`] = [`${n}b`, ...f.toArray()]; legs.push([n, k, i, o, knee, low, f]); });
  const bones = rigOf(list), dark = coat([.05, .038, .03], { patch: .8, grain: 9 }), clay = new Clay({ cell: .026, melt: .06, rough: .02, grain: 18, look: { mat: FUR, colour: dark } });
  clay.ball('root', [0, .46, .1], [.17, .13, .2]).ball('root', [0, .47, .25], [.11, .1, .09])
    .ball('belly', [0, .58, -.44], [.29, .26, .36], { colour: (p, n) => Math.abs(p.x) < .05 + .06 * Math.sin(p.z * 22) && n.y > .3 ? [.26, .17, .08] : dark(p, n) });
  for (const [n, , , o, knee, low, f] of legs) clay.limb(`${n}a`, o, knee, .05, .036, { melt: .03 }).limb(`${n}b`, knee, low, .036, .024, { melt: .02 }).limb(`${n}b`, low, f, .024, .011, { melt: .02 });
  const parts = sides.flatMap(([s, k]) => [spike(`fang_${s}`, [[k * .05, .43, .31], [k * .065, .34, .37], [k * .03, .25, .34]], .034, { colour: [.03, .02, .018] }, 6),
    ...[[.03, .55, .31, .02], [.065, .54, .285, .016], [.03, .505, .335, .014], [.085, .5, .27, .013]].map(([x, y, z, r]) => eye('root', [k * x, y, z], r, { mat: EMBER, colour: [.5, .05, .012] }))]);
  const move = (p, name, t) => {
    if (name === 'DIE') { const f = Math.min(1, t * 1.6); p.bend('root', Z, 178 * f).move('root', V(0, -.18 * f, 0)); for (const [n, k] of legs) p.bend(`${n}a`, Z, k * 40 * f).bend(`${n}b`, Z, -k * 75 * f); return p; }
    const hit = name === 'HIT' ? keys(t, [0, 0], [.35, 1], [.5, -.6], [1, 0]) : 0, stride = { WALK: .34, RUN: .5 }[name] ?? 0;
    p.move('root', V(0, wave(t, name === 'STAND' ? 1 : 2) * .012 + hit * .1, -hit * .25)).bend('root', X, -hit * 22).bend('belly', X, wave(t, name === 'STAND' ? 2 : 1) * 3);
    for (const [n, k, i, , , , f] of legs) { const u = (t + ((i + (k > 0)) % 2) * .5 + i * .06) % 1, isUp = u > .6, z = stride * (isUp ? (u - .6) / .4 - .5 : .5 - u / .6),
      y = isUp && stride ? Math.sin((u - .6) / .4 * Math.PI) * .16 : 0, goal = f.clone().add(V(0, y, z)); if (i === 0 && hit > 0) goal.add(V(-k * .2 * hit, .62 * hit, .1 * hit));
      reach(p, [`${n}a`, `${n}b`, `${n}c`], goal); } return p;
  };
  return beast({ bones }, clay, parts, five(bones, move, { WALK: .34 / .6 / .7, RUN: .5 / .6 / .36 }, { WALK: .7, RUN: .36 }));
}

// --- Toads

export function toad() {
  const walker = new Walker({ bones: { root: [null, 0, .5, 0], hips: ['root', 0, .46, -.3], chest: ['root', 0, .56, .2], neck: ['chest', 0, .66, .36], head: ['neck', 0, .7, .4], jaw: ['head', 0, .56, .3] },
    front: [[.34, .46, .28], [.5, .28, .22], [.42, .1, .38], [.42, .02, .46]], back: [[.3, .42, -.3], [.62, .4, .06], [.52, .1, -.34], [.55, .02, -.1]] });
  const skin = (p, n) => { const k = .6 + .8 * spots(p.x * 6, p.y * 6, p.z * 6); return (n.y < -.15 && p.y < .55 ? [.3, .26, .15] : spots(p.x * 4 + 5, p.y * 4, p.z * 4) > .62 ? [.055, .05, .025] : [.13, .125, .05]).map(x => x * k); },
    clay = new Clay({ cell: .032, melt: .13, rough: .02, grain: 15, look: { mat: HIDE, colour: skin } });
  hide(walker, clay, { legs: { f: [.13, .09, .06, .05], h: [.17, .13, .07, .05], paw: (c, bone, { x, z }) => { const k = Math.sign(x); for (const a of [-.5, 0, .5]) c.limb(bone, [x, .035, z], [x + k * (.06 + a * .12) + k * a * .05, .025, z + .2 - Math.abs(a) * .08], .03, .022, { melt: .04 }); } },
    more: c => { c.ball('hips', [0, .47, -.24], [.42, .32, .38]).ball('chest', [0, .5, .12], [.47, .37, .4]).limb('head', [-.15, .68, .38], [.15, .68, .38], .2, .2, { wide: [1, .85, 1.35] })
      .limb('jaw', [-.16, .52, .36], [.16, .52, .36], .17, .17, { wide: [1, .8, 1.5], melt: .035 }); for (const [, k] of sides) c.ball('head', [k * .2, .87, .4], [.085, .085, .09], { melt: .05 });
      for (let i = 0; i < 46; i++) { const a = i * 2.4, r = .1 + .32 * Math.sqrt((i % 23) / 23), x = Math.cos(a) * r, z = Math.sin(a) * r * 1.15 - .1,
        q = .022 + (i % 4) * .009; let y = 1; while (y > .3 && c.at(x, y, z) > 0) y -= .012; c.ball(z > 0 ? 'chest' : 'hips', [x, y, z], [q, q * .8, q], { melt: .03 }); } } });
  const parts = sides.flatMap(([, k]) => [eye('head', [k * .235, .885, .435], .062, { colour: [.42, .26, .03] }),
    Shape.box([k * .285 - .008, .87, .4], [k * .285 + .008, .895, .485], { mat: PLAIN, bone: 'head', colour: [.005, .005, .005] })]);
  for (const s of ['l', 'r']) parts.push(ring(`f_${s}2`, [walker.bones.get(`f_${s}3`).at.x * 1.04, .19, .34], .1, .1, .07, 62, TAME));
  const jump = (t, far, high) => { const pose = walker.pose(), air = t > .25 && t < .75 ? Math.sin((t - .25) / .5 * Math.PI) : 0,
    crouch = keys(t, [0, 0], [.2, 1], [.3, 0], [.72, 0], [.84, 1], [1, 0]); pose.move('root', V(0, air * high - crouch * .09, 0)).bend('root', X, keys(t, [0, 0], [.3, -20], [.7, 14], [.85, 0], [1, 0]));
    const on = t < .25 ? -t * far : t > .75 ? (1 - t) * far : keys(t, [.25, -.25 * far], [.75, .25 * far]);
    return walker.stand(pose, n => ({ z: on - (n[0] === 'h' ? air * .28 : -air * .1), y: air * high * (n[0] === 'h' ? .75 : .95), pitch: n[0] === 'h' ? air * 60 : 0 })); };
  const bite = t => { const pose = walker.pose(), b = keys(t, [0, 0], [.3, -1], [.5, 1], [1, 0]); pose.move('root', V(0, -.05 * Math.abs(b), b * .26)).bend('neck', X, b < 0 ? b * 18 : 6 * b).bend('jaw', X, keys(t, [0, 0], [.34, 40], [.5, 30], [.62, 0], [1, 0])); return walker.stand(pose); },
    still = t => walker.stand(walker.pose().move('root', V(0, wave(t) * .008, 0)).bend('jaw', X, Math.max(0, wave(t, 4)) * 3));
  return beast(walker, clay, parts, [film('STAND', 4, still), film('WALK', 1.1, t => jump(t, .9, .22), { pace: .9 / 1.1 }), film('RUN', .8, t => jump(t, 1.6, .42), { pace: 2 }), film('HIT', 1.1, bite),
    film('DIE', 1.4, t => walker.die(t, .4), { isLoop: false })]);
}

// --- Serpents and necks

/** A row of bones along a line. */
const chain = (name, points, parent) => Object.fromEntries(points.slice(0, -1).map(([x, y, z], i) => [`${name}${i}`, [i ? `${name}${i - 1}` : parent, x, y, z]]));
const tube = (clay, name, points, thick, look) => points.slice(1).forEach((p, i) => clay.limb(`${name}${i}`, points[i], p, thick(i / (points.length - 1)), thick((i + 1) / (points.length - 1)), look));
const snakePoints = n => Array.from({ length: n }, (_, i) => { const t = i / (n - 1); return [0, t < .32 ? .14 + .95 * Math.sin((1 - t / .32) * Math.PI / 2) ** 1.4 : .13,
  t < .32 ? .62 - Math.sin(t / .32 * Math.PI) * .22 - t * 1.1 : .27 - (t - .32) * 3.3]; });
/** {@code finish} adds the head and all things on the body. */
function serpent({ thick, mat, paint, rough = .01, finish, cell = .03 }) {
  const points = snakePoints(13), bones = rigOf({ root: [null, ...points[4]], head: ['n3', ...points[0]], jaw: ['head', 0, points[0][1] - .03, points[0][2] + .05], n0: ['root', ...points[4]], n1: ['n0', ...points[3]],
    n2: ['n1', ...points[2]], n3: ['n2', ...points[1]], ...chain('b', points.slice(4), 'root') }), clay = new Clay({ cell, melt: .07, rough, grain: 14, look: { mat, colour: paint } });
  [4, 3, 2, 1].forEach((i, k) => clay.limb(`n${k}`, points[i], points[i - 1], thick(i / 12), thick((i - 1) / 12))); tube(clay, 'b', points.slice(4), t => thick((4 + t * 8) / 12)); const parts = finish(clay, points, bones);
  const move = (p, name, t) => { const k = { STAND: .35, WALK: 1, RUN: 1.25, HIT: .4, DIE: 0 }[name],
    f = name === 'DIE' ? Math.min(1, t * 1.5) : 0; for (let i = 0; i < 8; i++) p.bend(`b${i}`, Y, Math.cos((t - i * .15) * Math.PI * 2) * 24 * k * (i ? 1 : .5)); const sway = wave(t) * 7;
    for (let i = 0; i < 4; i++) p.bend(`n${i}`, Y, sway * (i % 2 ? -1 : 1)).bend(`n${i}`, X, name === 'HIT' ? keys(t, [0, 0], [.35, -13], [.5, 22], [.65, 14], [1, 0]) : name === 'RUN' ? 7 : 0);
    p.bend('head', X, name === 'HIT' ? keys(t, [0, 0], [.35, 32], [.5, -70], [1, 0]) : name === 'RUN' ? -24 : 0).bend('jaw', X, name === 'HIT' ? keys(t, [0, 0], [.35, 42], [.5, 34], [.62, 0], [1, 0]) : 2);
    if (f) p.bend('n0', X, 62 * f).bend('n2', X, 20 * f).bend('n0', Z, 24 * f).bend('head', X, -30 * f); return p; };
  return beast({ bones }, clay, parts, five(bones, move, { WALK: 1.2, RUN: 2.6 }, { WALK: 1.3, RUN: .8 }));
}
const fat = (r0, r1) => t => r0 * (.72 + .5 * Math.sin(Math.min(1, t * 1.5) * Math.PI)) * (1 - t ** 3) + r1;
export const landSerpent = () => serpent({
  thick: fat(.125, .015), mat: SCALE, paint: (p, n) => { const k = .7 + .6 * spots(p.x * 9, p.y * 9,
    p.z * 9); return (n.y < -.3 || n.z > .6 ? [.32, .3, .17] : Math.sin(p.z * 17) > .45 ? [.03, .07, .06] : [.06, .14, .11]).map(x => x * k); },
  finish: (c, [h], bones) => { const [, y, z] = h; c.ball('head', [0, y + .03, z + .05], [.115, .085, .14], { melt: .05 }).limb('head', [0, y + .02, z + .12], [0, y - .01, z + .3], .075, .05, { wide: [1.15, .8, 1], melt: .05 })
    .limb('jaw', [0, y - .05, z + .06], [0, y - .06, z + .26], .05, .03, { wide: [1.3, .7, 1], melt: .015 });
    const fin = (bone, a, b, k) => Shape.grid(5, 4, (u, v) => V(k * (.07 + .13 * u * (.4 + Math.sin(v * Math.PI) * .7)), a + (b - a) * v + .04 * u * v, z - .0 - .15 * u - (v > .9 || v < .1 ? 0 : .02 * Math.sin(v * 20))), { mat: HIDE, bone, colour: [.2, .2, .07] }, true);
    const parts = sides.flatMap(([, k]) => [eye('head', [k * .085, y + .055, z + .14], .018, { colour: [.55, .4, .05] }), fin('head', y - .08, y + .14, k), ...[.2, .27].map(d => spike('head', [[k * .045, y - .03, z + d], [k * .045, y - .07, z + d + .01], [k * .04, y - .1, z + d]], .01, {}, 4))]);
    for (let i = 0; i < 14; i++) { const d = .18 - i * .16, bone = `b${Math.max(0, Math.min(7, Math.floor((i * .16 + .12) / .275)))}`,
      tall = .09 * Math.sin((i + 2) / 17 * Math.PI) + .03; parts.push(spike(bone, [[0, .22, d], [0, .25 + tall * .6, d - .05], [0, .25 + tall, d - .11]], .03, { mat: HIDE, colour: [.18, .18, .06] }, 4));
      } parts.push(ring('n2', [0, bones.get('n3').at.y - .07, bones.get('n3').at.z - .03], .135, .135, .06, -75)); return parts; }
});
/** A worm of wax. Its tail burns like a candle. */
export const threadWorm = () => serpent({
  thick: t => .15 * (.9 + .12 * Math.sin(t * 75)) * (1 - t ** 5 * .85), mat: PLAIN, paint: WAX, rough: .012,
    finish: (c, [h], bones) => { const [, y, z] = h; c.ball('head', [0, y + .02, z + .03], [.15, .15, .16])
      .hole('head', [0, y - .0, z + .24], [0, y, z + .08], .1, .06, { melt: .03 });
      const parts = [...Array(12)].map((_, i) => { const a = i * Math.PI / 6; return spike('head', [[Math.sin(a) * .105, y + Math.cos(a) * .105, z + .15], [Math.sin(a) * .09, y + Math.cos(a) * .09, z + .23], [Math.sin(a) * .045, y + Math.cos(a) * .045, z + .25]], .018, { colour: [.14, .09, .05] }, 5); });
      for (let i = 0; i < 16; i++) { const d = .1 - i * .15, k = i % 2 ? 1 : -1; parts.push(spike(`b${Math.max(0, Math.min(7, Math.floor((i * .15 + .17) / .275)))}`, [[k * .13, .15, d], [k * .16, .07, d], [k * .17, .01, d]], .022, { colour: [.45, .37, .22] }, 5)); } const end = [0, .2, -2.02];
      parts.push(Shape.bar([V(0, .13, -1.9), V(0, .17, -1.98), V(...end)], [.012, .01, .008], 4, { mat: PLAIN, bone: 'b7', colour: [.01, .01, .01] }), flame('b7', end, .05)); return parts; }
});

/** Five necks on one heavy body. */
export function hydra() {
  const necks = [[-.34, .42, -52], [-.18, .1, -24], [0, 0, 0], [.18, .1, 24], [.34, .42, 52]],
    list = { root: [null, 0, .72, 0], hips: ['root', 0, .7, -.5], chest: ['root', 0, .8, .3], tail1: ['hips', 0, .68, -.85], tail2: ['tail1', 0, .5, -1.4], tail3: ['tail2', 0, .32, -2.0] },
      lines = necks.map(([x, low, turn], i) => { const a = turn * Math.PI / 180, high = 1 - low * .45, P = (r, y) => [x * .8 + Math.sin(a) * r, y, .42 + Math.cos(a) * r - low * .2],
        points = [P(0, .92), P(.34, 1.16 * high + .1), P(.42, 1.62 * high + .1), P(.42, 2.05 * high + .05), P(.68, 2.2 * high)];
        Object.assign(list, Object.fromEntries(points.map(([a1, b1, c1], k) => [`k${i}_${k}`, [k ? `k${i}_${k - 1}` : 'chest', a1, b1, c1]]))); list[`jaw${i}`] = [`k${i}_4`, points[4][0], points[4][1] - .05, points[4][2]];
        return { points, a }; });
  const walker = new Walker({ bones: list, tails: 3, front: [[.36, .72, .34], [.5, .46, .24], [.44, .18, .36], [.44, .05, .44]], back: [[.34, .7, -.5], [.52, .46, -.34], [.44, .2, -.62], [.44, .05, -.5]] }),
    teal = [.042, .068, .06], clay = new Clay({ cell: .042, melt: .13, rough: .014, grain: 12,
      look: { mat: SCALE, colour: (p, n) => { const k = .65 + .7 * spots(p.x * 5, p.y * 5, p.z * 5); return (n.y < -.35 || n.z > .55 && p.y > .8 ? [.25, .24, .13] : spots(p.x * 3 + 4, p.y * 3, p.z * 3) > .64 ? [.02, .05, .055] : teal)
        .map(x => x * k); } } });
  hide(walker, clay, { legs: { f: [.2, .14, .11, .1], h: [.25, .16, .11, .1], paw: (c, bone, { x, y, z }) => c.ball(bone, [x, y + .01, z + .05], [.14, .07, .17], { melt: .07 }) },
    more: c => { c.limb('hips', [0, .72, -.5], [0, .76, 0], .4, .46, { wide: [1.08, .92, 1] }).limb('chest', [0, .78, 0], [0, .84, .34], .46, .38, { wide: [1.15, .95, 1] }).limb('tail1', [0, .68, -.75], [0, .5, -1.4], .28, .16)
      .limb('tail2', [0, .5, -1.4], [0, .32, -2.0], .16, .08).limb('tail3', [0, .32, -2.0], [0, .22, -2.6], .08, .02);
      lines.forEach(({ points: p, a }, i) => { const r = [.16, .12, .1, .088, .08],
        f = (d, y, x = 0) => [p[4][0] + Math.sin(a) * d + Math.cos(a) * x, p[4][1] + y, p[4][2] + Math.cos(a) * d - Math.sin(a) * x]; for (let k = 0; k < 4; k++) c.limb(`k${i}_${k}`, p[k], p[k + 1], r[k], r[k + 1], { melt: .06 });
        const on = `k${i}_4`; c.ball(on, f(.04, .01), [.105, .088, .115], { melt: .04 }).limb(on, f(.08, 0), f(.27, -.035), .07, .045, { melt: .04 })
          .limb(`jaw${i}`, f(.05, -.065), f(.23, -.095), .048, .028, { melt: .012 }); }); } });
  const parts = lines.flatMap(({ points: p, a }, i) => { const on = `k${i}_4`,
    f = (d, y, x) => [p[4][0] + Math.sin(a) * d + Math.cos(a) * x, p[4][1] + y, p[4][2] + Math.cos(a) * d - Math.sin(a) * x];
    return sides.flatMap(([, k]) => [eye(on, f(.11, .045, k * .068), .016, { mat: EMBER, colour: [.8, .55, .08] }), spike(on, [f(0, .06, k * .05), f(-.1, .13, k * .08), f(-.2, .15, k * .08)], .024, { colour: [.14, .13, .09] }, 5), ...[.17, .24].map(d => spike(on, [f(d, -.045, k * .038), f(d + .01, -.085, k * .038), f(d, -.115, k * .032)], .01, {}, 4))])
      .concat([1, 2, 3].map(j => { const q = p[j]; return spike(`k${i}_${j}`, [[q[0] - Math.sin(a) * .08, q[1], q[2] - Math.cos(a) * .08], [q[0] - Math.sin(a) * .17, q[1] + .05, q[2] - Math.cos(a) * .17]], .035, { mat: SCALE, colour: [.02, .05, .05] }, 4); })); });
  for (let i = 0; i < 13; i++) { const z = .2 - i * .19, y = z > -.7 ? 1.19 - Math.max(0, -z - .2) * .2 : 1.0 + (z + .7) * .42; parts.push(spike(z > -.1 ? 'chest' : z > -.75 ? 'hips' : z > -1.4 ? 'tail1' : 'tail2', [[0, y - .08, z], [0, y + .05, z - .06], [0, y + .12, z - .14]], .05, { mat: SCALE, colour: [.02, .05, .05] }, 4)); } for (const [, leg] of walker.legs) { const p = walker.bones.get(leg[3])
    .at; parts.push(...claws(leg[3], { x: p.x, y: .03, z: p.z + .17 }, 1, 4, .17, .07, .017)); }
  const also = (pose, name, t) => { for (let i = 0; i < 5; i++) { const go = name === 'HIT' ? keys((t + [.1, .0, .18, .05, .14][i]) % 1, [0, 0], [.3, -1], [.48, 1], [.7, 0], [1, 0]) : 0,
    f = name === 'DIE' ? Math.min(1, t * 1.5) : 0; for (let k = 0; k < 4; k++) pose.bend(`k${i}_${k}`, Z, wave(t, 1, i * .21 - k * .14) * 6).bend(`k${i}_${k}`, X, wave(t, 1, i * .37 - k * .1) * 5 + go * 14 + f * 20);
    pose.bend(`k${i}_4`, X, -go * 42).bend(`jaw${i}`, X, name === 'HIT' ? Math.max(0, -go) * 38 + Math.max(0, go) * 24 : 4 + 4 * wave(t, 1, i * .2)); } return pose; };
  return beast(walker, clay, parts, walker.clips({ walk: { seconds: 1.3, stride: .7, lift: .13, stance: .64 }, run: { seconds: .8, stride: 1.05, lift: .2, stance: .45, leap: .05 }, hit: { way: 'bite', seconds: 1.5, far: .16 },
    wide: .5, also }));
}

/** A floating body with one mouth and many eyes. */
export function gazer() {
  const stalks = Array.from({ length: 11 }, (_, i) => { const a = (i / 11) * Math.PI * 2 + .2, r = i % 2 ? .3 : .17; return { x: Math.sin(a) * r, z: Math.cos(a) * r - .06, tall: .34 + (i * 7 % 5) * .05 }; }),
    arms = Array.from({ length: 9 }, (_, i) => { const a = (i / 9) * Math.PI * 2; return { x: Math.sin(a) * .27, z: Math.cos(a) * .25, long: .55 + (i * 5 % 4) * .1 }; }),
      list = { root: [null, 0, 0, 0], jaw: ['root', 0, -.1, -.1] };
  stalks.forEach(({ x, z, tall }, i) => { const y = Math.sqrt(Math.max(0, .25 - x * x - z * z)); list[`s${i}a`] = ['root', x, y - .05, z]; list[`s${i}b`] = [`s${i}a`, x * 1.45, y + tall * .55, z * 1.3]; });
  arms.forEach(({ x, z, long }, i) => { list[`t${i}a`] = ['root', x, -.35, z]; list[`t${i}b`] = [`t${i}a`, x * 1.2, -.35 - long * .45, z * 1.2]; });
  const bones = rigOf(list), at = n => bones.get(n).at, flesh = (p,
    n) => { const k = .65 + .7 * spots(p.x * 7, p.y * 7, p.z * 7); return (n.y < -.2 ? [.2, .12, .09] : spots(p.x * 5, p.y * 5 + 3, p.z * 5) > .62 ? [.08, .045, .055] : [.16, .085, .085]).map(x => x * k);
    }, clay = new Clay({ cell: .032, melt: .07, rough: .025, grain: 12, look: { mat: HIDE, colour: flesh } });
  clay.ball('root', [0, .03, 0], [.5, .47, .48]).limb('root', [-.17, .31, .37], [.17, .31, .37], .05, .05).ball('jaw', [0, -.24, .1], [.38, .24, .36], { melt: .03 }).hole('root', [-.24, -.15, .5], [.24, -.15, .5], .105, .105, { melt: .03, wide: [1, 1, 2.2] });
  stalks.forEach(({ x, z, tall }, i) => { const a = at(`s${i}a`), b = at(`s${i}b`), e = V(x * 1.6, b.y + tall * .45, z * 1.4 + .05); clay.limb(`s${i}a`, a, b, .046, .032, { melt: .04 }).limb(`s${i}b`, b, e, .032, .03, { melt: .03 }).ball(`s${i}b`, e.toArray(), [.064, .064, .064], { melt: .02 }); });
  arms.forEach(({ x, z, long }, i) => { const a = at(`t${i}a`), b = at(`t${i}b`); clay.limb(`t${i}a`, a, b, .06, .036, { melt: .05 }).limb(`t${i}b`, b, [x * 1.5, b.y - long * .5, z * 1.5], .036, .012, { melt: .03 }); });
  const parts = [eye('root', [0, .15, .4], .15, { colour: [.42, .36, .27] }), eye('root', [0, .15, .495], .07, { mat: EMBER, colour: [.5, .28, .03] }), eye('root', [0, .15, .55], .03, { colour: [.004, .004, .004] }),
    Shape.grid(8, 3, (u, v) => { const x = (u - .5) * .6; return V(x, -.15 + (v - .5) * .2, .34 - x * x * .9); }, { mat: HIDE, bone: 'root', colour: [.1, .008, .008] }, true)];
  stalks.forEach(({ x, z, tall }, i) => { const y = at(`s${i}b`).y + tall * .45; parts.push(eye(`s${i}b`, [x * 1.6, y, z * 1.4 + .078], .046, { colour: [.48, .42, .32] }), eye(`s${i}b`, [x * 1.6, y, z * 1.4 + .112], .022, { mat: EMBER, colour: [.45, .22, .02] })); });
  for (let i = 0; i < 11; i++) { const x = (i - 5) * .05, z = .485 - x * x * 1.2; parts.push(spike('root', [[x, -.045, z - .01], [x, -.1, z + .012], [x, -.15 - (i % 2) * .03, z]], .022, {}, 5),
    spike('jaw', [[x, -.265, z - .03], [x, -.21, z - .01], [x, -.16 + (i % 2) * .02, z - .02]], .02, {}, 5)); }
  const move = (p, name, t) => { const f = name === 'DIE' ? Math.min(1, t * 1.5) : 0,
    go = name === 'HIT' ? keys(t, [0, 0], [.35, -1], [.5, 1], [1, 0]) : 0;
    p.move('root', V(0, wave(t) * .06 * (1 - f) + f * .1, go * .35)).bend('root', X, { STAND: 0, WALK: 6, RUN: 14, HIT: go * 14, DIE: -60 * f }[name]).bend('root', Z, wave(t, 1, .2) * 3 + f * 40).bend('jaw', X, name === 'HIT' ? keys(t, [0, 0], [.35, 30], [.5, 2], [1, 0]) : 3 + wave(t) * 2);
    stalks.forEach((_, i) => p.bend(`s${i}a`, Z, wave(t, 1, i * .23) * 11 + f * 40).bend(`s${i}a`, X, wave(t, 1, i * .31) * 9).bend(`s${i}b`, Z, wave(t, 2, i * .23) * 10));
    arms.forEach((_, i) => p.bend(`t${i}a`, X, wave(t, 1, i * .19) * 14 + (name === 'RUN' ? 30 : name === 'WALK' ? 14 : 0)).bend(`t${i}a`, Z, wave(t, 1, i * .27) * 10)
      .bend(`t${i}b`, X, wave(t, 1, i * .19 - .2) * 22)); return p; };
  return beast({ bones }, clay, parts, five(bones, move, { WALK: 1, RUN: 2.4 }, { STAND: 3.6, WALK: 1.8, RUN: 1.1, HIT: 1.4 }));
}

/** An old tortoise. A small tree grows on its shell. */
export function tortoise() {
  const walker = new Walker({ bones: { root: [null, 0, .42, 0], hips: ['root', 0, .36, -.3], chest: ['root', 0, .38, .25], neck: ['chest', 0, .4, .46], head: ['neck', 0, .55, .68], jaw: ['head', 0, .5, .72], tail1: ['hips', 0, .3, -.6] },
    tails: 1, front: [[.3, .36, .34], [.44, .24, .34], [.4, .1, .42], [.4, .03, .46]], back: [[.28, .34, -.36], [.42, .24, -.3], [.38, .11, -.44], [.38, .03, -.4]] });
  const skin = coat([.13, .12, .07], { patch: .7, grain: 9 }), plate = (p, n) => { const a = Math.atan2(p.x, p.z), h = p.y, c = Math.min(Math.abs(Math.sin(a * 4.5)), Math.abs(Math.sin((h - .5) * 13))),
    k = .6 + .8 * spots(p.x * 6, p.y * 6, p.z * 6), moss = n.y > .5 && spots(p.x * 5 + 2, p.y * 5, p.z * 5) > .45; return (moss ? [.07, .1, .03] : c < .16 && n.y < .93 ? [.035, .028, .018] : [.15, .1, .05]).map(x => x * k);
    }, clay = new Clay({ cell: .028, melt: .08, rough: .012, grain: 15, look: { mat: SCALE, colour: skin } });
  hide(walker, clay, { legs: { f: [.13, .11, .09, .085], h: [.14, .11, .09, .085], paw: (c, bone, { x, z }) => c.ball(bone, [x, .045, z + .02], [.1, .055, .12], { melt: .05 }) },
    more: c => c.ball('root', [0, .46, 0], [.52, .4, .64], { mat: ROCK, colour: plate, rough: .016, melt: .03 }).ball('root', [0, .34, 0], [.56, .09, .68], { mat: ROCK, colour: plate, melt: .05 })
      .limb('neck', [0, .38, .4], [0, .55, .68], .12, .09).ball('head', [0, .575, .74], [.1, .09, .13]).limb('jaw', [0, .52, .72], [0, .51, .83], .055, .035, { melt: .02 }).limb('tail1', [0, .3, -.55], [0, .2, -.8], .07, .012) });
  const trunk = [V(0, .8, -.05), V(.03, 1.0, -.06), V(-.02, 1.2, -.03), V(.04, 1.36, -.06)], look = { mat: WOOD, bone: 'root', colour: [.55, .48, .4] }, parts = [Shape.bar(trunk, [.06, .045, .036, .02], 7, look), Shape.bar([trunk[1], V(.14, 1.16, 0), V(.2, 1.3, .03)], [.026, .018, .008], 5, look), Shape.bar([trunk[2], V(-.14, 1.3, -.1)], [.022, .008], 5, look)], crown = new Clay({ cell: .045, melt: .05, rough: .09, grain: 11, look: { mat: FUR, colour: (p, n) => { const k = (.5 + spots(p.x * 9, p.y * 9, p.z * 9)) * (.75 + .35 * n.y); return [.075 * k, .11 * k, .03 * k]; } } });
  for (const [x, y, z, r] of [[.04, 1.5, -.06, .18], [.23, 1.38, .04, .14], [-.17, 1.4, -.1, .15], [0, 1.4, .1, .13]]) crown.ball('root', [x, y, z], [r, r * .8, r]); parts.push(crown.shape().simpler(700));
  for (const [, k] of sides) parts.push(eye('head', [k * .078, .605, .8], .016));
  for (const [, leg] of walker.legs) { const p = walker.bones.get(leg[3]).at; parts.push(...claws(leg[3], { x: p.x, y: .02, z: p.z + .1 }, 1, 4, .11, .045, .014)); } parts.push(ring('neck', [0, .45, .53], .125, .125, .06, 35));
  return beast(walker, clay, parts, walker.clips({ walk: { seconds: 1.5, stride: .34, lift: .07, stance: .68, nod: 3 }, run: { seconds: .9, stride: .5, lift: .1, stance: .5, leap: .05 },
    hit: { way: 'bite', seconds: 1.2, far: .35 }, wide: .45, still: 5.2 }));
}

/** A boar of wax with candles on its back. */
export const candleBoar = () => boar({ isWax: true });
/** A small house of wax that melts. It stands still. */
export function waxHouse() {
  const bones = rigOf({ root: [null, 0, 0, 0] }), clay = new Clay({ cell: .07, melt: .12, rough: .03, grain: 4, look: { mat: PLAIN, colour: WAX } });
  clay.limb('root', [0, .25, 0], [0, 1.25, 0], 1.02, .92, { wide: [1, 1, .85] }).limb('root', [0, 1.5, 0], [0, 2.75, 0], 1.12, .12, { wide: [1, 1, .9], colour: (p, n) => WAX(p, n).map((x, i) => x * [.92, .75, .55][i]) }).limb('root', [.55, 1.7, -.2], [.55, 2.75, -.2], .2, .17);
  for (let i = 0; i < 26; i++) { const a = i * .2417, r = 1.06, x = Math.sin(a) * r, z = Math.cos(a) * r * .88, low = .5 + ((i * 7) % 5) * .17; clay.limb('root', [x * 1.04, 1.55, z * 1.04], [x * 1.0, 1.5 - low, z * 1.0], .085, .05, { melt: .06 }); } for (let i = 0; i < 14; i++) { const a = i * .449; clay.ball('root', [Math.sin(a) * 1.18, .03, Math.cos(a) * 1.02], [.3, .1 + (i % 3) * .03, .28]); } clay.hole('root', [0, .0, 1.1], [0, .7, 1.1], .3, .28, { melt: .06, wide: [1, 1, 1.2] });
  for (const k of [-1, 1]) clay.hole('root', [k * .58, .95, .9], [k * .58, 1.02, .9], .16, .16, { melt: .05, wide: [1, 1, 1.6] });
  const parts = [Shape.box([-.3, 0, .62], [.3, 1.02, .66], { mat: WOOD, bone: 'root', colour: [.5, .4, .3] }),
    ...[-1, 1].map(k => Shape.box([k * .58 - .17, .78, .62], [k * .58 + .17, 1.2, .64], { mat: EMBER, bone: 'root', colour: [.75, .32, .05] })), flame('root', [.55, 2.96, -.2], .13)];
  return beast({ bones }, clay, parts, ['STAND', 'WALK', 'RUN', 'HIT', 'DIE'].map(name => film(name, 1, () => new Pose(bones), { isLoop: name !== 'DIE' })));
}
