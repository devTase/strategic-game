"use strict";
/* The places with fish in the sea of the 3D town. Fish swim below the top of the water, one jumps now and then, waves go away from it, and gulls fly above. So the player finds them from far away. */
{
  const { V, TILE, guests, many } = Town3, { SIDES } = Town3.parts, { METRE } = War3;
  /** The top of the sea, in units of the field. {@code FAR} is the distance in which fish and gulls are in the picture. */
  const LEVEL = -1.7, FAR = 330, SWIM = 9, JUMP = 2300, LONG = 1250, HIGH = 2.3, WIDE = 2.6, SILVER = [1.5, 1.7, 1.8], FOAM = [.34, .38, .38];

  /** The nose is at +Z. */
  function fish(m) {
    const back = [.3, .42, .48]; m.dye(...SILVER).beam(V(0, 0, -.5), V(0, .02, .1), .22, { skin: "SMOOTH", wide: .13, end: 1.5, rough: .02 }).beam(V(0, .02, .1), V(0, 0, .62), .33, { skin: "SMOOTH", wide: .19, end: .25, rough: .02 });
    m.dye(...back).beam(V(0, .13, -.45), V(0, .17, .4), .08, { skin: "SMOOTH", wide: .12 }); for (const s of SIDES) m.twoSided([V(0, 0, -.45), V(0, s * .06, -.5), V(0, s * .3, -.86), V(0, s * .08, -.66)].map(p => m.point(p, V(1, 0, 0), 0, 0, "SMOOTH", back)));
  }
  /** One wing and a half of the body. Both halves of a gull move apart from each other. */
  function wing(m, s) {
    m.dye(1.55, 1.55, 1.5); m.beam(V(0, -.01, -.5), V(0, 0, -.1), .05, { skin: "SMOOTH", end: 2.8, rough: .02 }).beam(V(0, 0, -.1), V(0, .03, .34), .14, { skin: "SMOOTH", end: .6, rough: .02 }); m.dye(1.6, 1.1, .3).beam(V(0, .01, .3), V(0, -.02, .5), .05, { skin: "SMOOTH", end: .2 });
    const white = [1.35, 1.36, 1.36], dark = [.16, .17, .18], edge = [[0, .2, -.16], [.55, .24, -.12], [1.05, .1, -.16], [1.35, -.1, -.2]]; for (let i = 0; i < 3; i++) { const [[a, b, c], [d, e, f]] = [edge[i], edge[i + 1]], up = x => x < .6 ? x * .22 : .13 - (x - .6) * .1; m.twoSided([V(s * a, up(a), c), V(s * d, up(d), f), V(s * d, up(d), e), V(s * a, up(a), b)].map(p => m.point(p, V(0, 1, 0), 0, 0, "SMOOTH", i === 2 ? dark : white))); }
  }
  const WINGS = SIDES.map(s => [`gull ${s}`, m => wing(m, s), s]);

  const spotOf = (x, y, a, metres) => [x + Math.cos(a) * metres / TILE, y + Math.sin(a) * metres / TILE];
  /** Puts something on the water: {@code up} is in metres above it. */
  function float(show, key, form, [x, y], up, about) { const one = show.move(key, form, x, y, about); if (one) one.y = LEVEL + up * METRE; return one; }
  function swim(show, { id }, x, y, now) {
    for (let i = 0; i < SWIM; i++) { const isBack = i % 2, way = isBack ? -1 : 1, a = way * now / (1500 + i * 130) + i * 2.1 + id, r = .7 + i % 4 * .45; float(show, "fish", fish, spotOf(x, y, a, r), -.06 + Math.sin(now / 420 + i * 1.9) * .07, { turn: way > 0 ? -a : Math.PI - a, size: .9 + i % 3 * .15 }); }
  }
  /** Each jump goes a different way. */
  function jump(show, { id }, x, y, now, seconds) {
    const time = now + id * 777, t = time % JUMP / LONG, a = Math.floor(time / JUMP) * 2.4 + id; if (t > 1) return; const at = spotOf(x, y, a, (t - .5) * WIDE), up = Math.sin(t * Math.PI) * HIGH - .25;
    float(show, "jumper", fish, at, up, { turn: Math.PI / 2 - a, size: 1.7 }); if (t < .1 || t > .88) for (let n = many(seconds, 60); n > 0; n--) { const { x: u, z } = show.things.place(...at); show.air.spark([u, LEVEL + .3, z], [Math.random() * 6 - 3, 5 + Math.random() * 6, Math.random() * 6 - 3], .5, [.6, .72, .76]); }
  }
  function gulls(show, { id }, x, y, now) {
    for (let i = 0; i < 2; i++) { const a = now / (2700 + i * 420) + i * 2.3 + id, r = 3.6 + i * 1.1, glide = Math.sin(now / 1900 + i * 2 + id) > .2 ? .12 : Math.sin(now / 95 + i) * .42; for (const [key, form, s] of WINGS) float(show, key, form, spotOf(x, y, a, r), 6.5 + i * 1.3 + Math.sin(now / 900 + i) * .6, { turn: -a, roll: s * glide, size: 1.05 }); }
  }
  guests.moving.push((show, now, seconds) => {
    const { camera } = show.stage.lens; for (const [node, , one] of show.things.shapes) {
      if (node.growth !== "FISH" || Math.hypot(camera.position.x - one.x, camera.position.y - one.y, camera.position.z - one.z) > FAR) continue; const x = node.x + .5, y = node.y + .5;
      swim(show, node, x, y, now); jump(show, node, x, y, now, seconds); gulls(show, node, x, y, now);
      for (const i of [0, 1]) { const t = (now / 3400 + node.id * .37 + i / 2) % 1; show.aura(`shoal ${node.id} ${i}`, { x, y, r: 1.25, tone: FOAM, part: .9 * (1 - t) * Math.min(1, t * 5), age: t, kind: "WAVE" }, now); }
    }
  });
}
