/* The equipment of an early medieval army, made here: helmets, round shields, mail, spears, swords, axes and bows. {@code n} is the number of sides. */
import { Quaternion } from 'three';
import { V } from './rig.mjs';
import { AXE, CHEST, CLOAK, HELMET, IRON, LEATHER, LINEN, SHIELD, SWORD, Shape, TEAM, WOOD } from './shape.mjs';

/** The middle of each fist in the rest pose, where the arms go to the sides. A shaft in it goes along Z. */
export const GRIP = { r: V(-.815, 1.395, -.03), l: V(.815, 1.395, -.03) };
const between = (a, b, x) => Math.max(0, Math.min(1, (x - a) / (b - a)));

export function helmet(n) {
  const look = { mat: IRON, bone: 'Head', group: HELMET }, shape = new Shape();
  shape.add(Shape.lathe([[.101, 1.69, 1.27], [.104, 1.72, 1.27], [.099, 1.77, 1.25], [.082, 1.815, 1.2], [.05, 1.853, 1.12], [.012, 1.882, 1]], n, look));
  if (n > 6) shape.add(Shape.lathe([[.106, 1.688, 1.27], [.11, 1.698, 1.27], [.106, 1.71, 1.27]], n, { ...look, colour: [.62, .55, .45] }));
  shape.add(Shape.box([-.011, 1.632, .124], [.011, 1.71, .137], look));
  // Mail hangs from the edge and leaves the face free.
  shape.add(Shape.lathe([[.104, 1.695, 1.25], [.112, 1.62, 1.2], [.15, 1.54, 1.1]], n, { ...look, mat: CHEST, colour: [.8, .8, .8] }, .17, .83));
  return shape.move(0, 0, .008);
}

/** A round shield of boards with an iron boss. It is in front of the knuckles of the left hand. */
export function shield(n, radius = .43) {
  const shape = new Shape(), bone = 'hand_l', { l } = GRIP, face = { mat: SHIELD, bone }, place = (r, x) => (u) => { const a = u * Math.PI * 2; return V(l.x + x, l.y + Math.cos(a) * r, l.z + Math.sin(a) * r); };
  const disc = (rings, look, isBack) => Shape.grid(n, rings.length - 1, (u, v) => { const [r, x] = rings[Math.round(v * (rings.length - 1))]; return place(r, x)(isBack ? 1 - u : u); }, look);
  const painted = disc([[.06, .125], [radius * .55, .118], [radius, .1]], face).each(v => ({ uv: [(v.at.z - l.z) / radius, (v.at.y - l.y) / radius] }));
  shape.add(painted).add(disc([[.0, .085], [radius, .085]], { mat: WOOD, bone, colour: [.8, .8, .8] }, true));
  shape.add(disc([[radius, .1], [radius + .008, .092], [radius, .085]], { mat: LEATHER, bone }));
  if (n > 6) shape.add(disc([[.012, .19], [.05, .172], [.068, .13], [.088, .122]], { mat: IRON, bone }));
  return shape;
}

const shaft = (side, from, to, r, n, look) => Shape.bar([V(GRIP[side].x, GRIP[side].y, GRIP[side].z + from), V(GRIP[side].x, GRIP[side].y, GRIP[side].z + to)], r, n, look);
export function spear(n, back = .95, front = 1.45) {
  const bone = 'hand_r', { r } = GRIP, shape = shaft('r', -back, front, .0145, Math.max(3, n / 2 | 0), { mat: WOOD, bone }), iron = { mat: IRON, bone };
  const tip = Shape.grid(4, 3, (u, v) => { const wide = [.013, .032, .022, .001][Math.round(v * 3)], a = u * Math.PI * 2; return V(r.x + Math.cos(a) * .008, r.y + Math.sin(a) * wide, r.z + front - .02 + v * .3); }, iron);
  return shape.add(tip);
}
export function sword(n) {
  const bone = 'hand_r', group = SWORD, { r } = GRIP, blade = Shape.grid(4, 2, (u, v) => { const wide = [.027, .022, .002][Math.round(v * 2)], a = u * Math.PI * 2; return V(r.x + Math.sin(a) * wide, r.y + Math.cos(a) * .005, r.z + .07 + v * .74); }, { mat: IRON, bone, group, colour: [1.0, 1.0, 1.0] });
  blade.add(Shape.box([r.x - .055, r.y - .012, r.z + .052], [r.x + .055, r.y + .012, r.z + .072], { mat: IRON, bone, group, colour: [.6, .5, .35] }));
  return n > 6 ? blade.add(Shape.box([r.x - .03, r.y - .014, r.z - .085], [r.x + .03, r.y + .014, r.z - .055], { mat: IRON, bone, group, colour: [.6, .5, .35] })).add(shaft('r', -.06, .055, .014, 5, { mat: LEATHER, bone, group })) : blade;
}
export function axe(n) {
  const bone = 'hand_r', group = AXE, { r } = GRIP, shape = shaft('r', -.16, .56, .014, Math.max(3, n / 2 | 0), { mat: WOOD, bone, group });
  const head = (s) => Shape.grid(2, 1, (u, v) => V(r.x - .015 - v * .15, r.y + s * (1 - v) * .014, r.z + .47 + (u - .5) * (.05 + v * .16)), { mat: IRON, bone, group }, true);
  return shape.add(head(1)).add(head(-1));
}
/** The string has a bone of its own, so the archer can pull it. */
export function bow(n) {
  const { l } = GRIP, limb = Shape.bar(Array.from({ length: n > 6 ? 11 : 5 }, (_, i, k = (n > 6 ? 10 : 4)) => { const t = i / k * 2 - 1; return V(l.x - .26 * t * t, l.y, l.z + t * .78); }), Array.from({ length: n > 6 ? 11 : 5 }, (_, i, k = (n > 6 ? 10 : 4)) => .017 - .011 * Math.abs(i / k * 2 - 1)), n > 6 ? 5 : 3, { mat: WOOD, bone: 'hand_l' });
  const string = Shape.bar([-1, 0, 1].map(t => V(l.x - .26, l.y, l.z + t * .78)), .0035, 3, { mat: LINEN, bone: at => Math.abs(at.z - l.z) < .1 ? [['string', 1]] : [['hand_l', 1]] });
  return limb.add(string);
}
export const STRING = GRIP.l.clone().add(V(-.26, 0, 0));
export function quiver(n) {
  const bone = 'pelvis', lean = new Quaternion().setFromAxisAngle(V(1, 0, 0), -.5), shape = Shape.lathe([[.001, -.28], [.045, -.28], [.055, .2], [.045, .2]], n, { mat: LEATHER, bone });
  for (const [x, z] of [[0, 0], [.02, .015], [-.02, .01], [.01, -.02]].slice(0, n > 6 ? 4 : 1)) shape.add(Shape.bar([V(x, .1, z), V(x * 1.5, .36, z * 1.5)], [.004, .016], 4, { mat: LINEN, bone }));
  return shape.turn(lean).move(-.2, .9, -.05);
}

/** The lower part of a shirt. It hangs from the belt and follows both legs. */
export function skirt(n, mat, low, out = 0) {
  const bone = at => { const down = between(1, low, at.y) * .8, left = between(-.1, .1, at.x); return [['pelvis', 1 - down], ['thigh_l', down * left], ['thigh_r', down * (1 - left)]].filter(b => b[1] > .001); };
  const rows = n > 6 ? 4 : 2;
  return Shape.grid(n, rows, (u, v) => { const a = u * Math.PI * 2, r = .172 + v * .1 + out, fold = n > 8 ? 1 + .05 * v * Math.cos(a * 6) : 1; return V(Math.sin(a) * r * fold * 1.04, 1.04 + (low - 1.04) * v, Math.cos(a) * r * fold * (.84 + .14 * v) - .012); }, { mat, bone, colour: [.86, .86, .86] }, true);
}
export function belt(n) { return Shape.lathe([[.17, 1.035, .84], [.186, 1.035, .84], [.186, .995, .84], [.17, .995, .84]], n, { mat: LEATHER, bone: 'pelvis', colour: [.7, .7, .7] }).move(0, 0, -.012); }

export function cloak(n) {
  const bone = at => { const t = between(1.45, .95, at.y); return [['spine_03', 1 - t], ['pelvis', t]].filter(b => b[1] > .001); };
  return Shape.grid(n > 6 ? 8 : 3, n > 6 ? 6 : 2, (u, v) => {
    const a = (u - .5) * (2.5 - v * .7), r = .17 + v * .13 + (n > 6 ? Math.cos(u * 25) * .014 * v : 0), y = 1.53 - v * .92 - Math.cos(a * .8) * .02;
    return V(Math.sin(a) * (r + .045), y, -Math.cos(a) * r * (.85 + v * .35) - .025);
  }, { mat: TEAM, bone, group: CLOAK, colour: [.8, .8, .8] }, true);
}
