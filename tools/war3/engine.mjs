/* A machine that throws stones: a frame of beams on four wheels, and one arm that swings up. */
import { V } from './rig.mjs';
import { IRON, LINEN, Shape, WOOD } from './shape.mjs';

export function onager(n) {
  const base = { mat: WOOD, bone: 'base' }, arm = { mat: WOOD, bone: 'arm', colour: [.85, .85, .85] }, shape = new Shape(), beam = (a, b, look = base) => shape.add(Shape.box(a, b, look));
  for (const s of [-1, 1]) {
    const x = s * .52; beam([x - .08, .42, -1.35], [x + .08, .62, 1.35]);
    shape.add(Shape.bar([V(x, .55, .95), V(x, 1.62, .18)], .065, Math.max(4, n / 3 | 0), base)).add(Shape.bar([V(x, .55, -.55), V(x, 1.62, .12)], .065, Math.max(4, n / 3 | 0), base));
    for (const z of [-1, .95]) shape.add(wheel(n).move(s * .74, .42, z));
  }
  for (const z of [-1.3, 0, 1.2]) beam([-.55, .44, z - .07], [.55, .6, z + .07]);
  beam([-.6, 1.52, .06], [.6, 1.68, .24]);
  shape.add(Shape.bar([V(-.6, .66, 0), V(.6, .66, 0)], .13, Math.max(5, n / 2 | 0), { mat: LINEN, bone: 'base' }));
  // The arm waits flat on the frame, with the stone behind.
  shape.add(Shape.bar([V(0, .68, 0), V(0, .74, -1.2), V(0, .8, -1.75)], [.085, .07, .055], Math.max(4, n / 3 | 0), arm)).add(Shape.lathe([[.001, 0], [.16, .03], [.22, .14], [.2, .14], [.001, .06]], Math.max(5, n / 2 | 0), arm).move(0, .78, -1.85));
  return shape;
}
onager.PIVOT = V(0, .66, 0);

function wheel(n) {
  const look = { mat: WOOD, bone: 'base', colour: [.75, .75, .75] }, round = (r, x) => u => { const a = u * Math.PI * 2; return V(x, Math.cos(a) * r, Math.sin(a) * r); }, sides = Math.max(6, n);
  const shape = Shape.grid(sides, 3, (u, v) => round(.42, [-.06, -.06, .06, .06][Math.round(v * 3)])(u), look);
  for (const s of [-1, 1]) shape.add(Shape.grid(sides, 1, (u, v) => round(v ? .42 : .001, s * .06)(s > 0 ? 1 - u : u), look)).add(Shape.grid(Math.max(5, n / 2 | 0), 1, (u, v) => round(v ? .09 : .001, s * .09)(s > 0 ? 1 - u : u), { mat: IRON, bone: 'base' }));
  return shape;
}
