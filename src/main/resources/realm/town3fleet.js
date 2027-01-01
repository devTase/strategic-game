"use strict";
/* What moves and is made of wood in the town in 3D: ships, trade carts, rams and cannons. */
{
  const { V } = Town3, WATER = -1.7, SIDES = [-1, 1];
  /** Cloth in the colour of the town, and cloth without a colour. */
  const OWN = 1, LINEN = 2;
  const TAR = [.5, .4, .32], OAK = [.8, .66, .52], IRON = [.16, .16, .17];
  /** Length, width, and height of the side in metres, the mast, and what else a ship has. */
  const SHIPS = {
    FISHING_BOAT: { long: 5.6, wide: 1.9, high: .75, mast: 3.6, sail: 2.1, hasNet: true }, MERCHANT_SHIP: { long: 9.4, wide: 3.2, high: 1.25, mast: 6.4, sail: 4, hasLoad: true }, GALLEY: { long: 12, wide: 2.7, high: 1.1, mast: 6.4, sail: 4.2, oars: 7, hasShields: true },
    GALLEON: { long: 13.5, wide: 4.2, high: 2.2, mast: 8.6, sail: 5, hasLoad: true, hasShields: true }, PIRATE: { long: 10.6, wide: 2.7, high: 1.1, mast: 6, sail: 4, oars: 5, isDark: true }
  };
  const PARTS = 14, STRAKES = 5;

  /** A point of the side: {@code t} goes from the back (-1) to the front (1), and {@code s} from the keel (0) to the edge (1). */
  function side(ship, t, s, out) {
    const body = Math.pow(Math.max(0, 1 - Math.abs(t) ** 2.4), .62), rise = Math.abs(t) ** 4 * ship.high * 1.25, keel = -ship.high * .55 + Math.abs(t) ** 3 * ship.high * .75;
    return V(out * ship.wide / 2 * body * Math.sin(s * 1.45) ** .8, keel + (ship.high + rise - keel) * s ** 1.15, t * ship.long / 2);
  }
  function hull(m, ship) {
    for (const out of SIDES) for (let i = 0; i < PARTS; i++) for (let k = 0; k < STRAKES; k++) {
      const t = i / PARTS * 2 - 1, u = (i + 1) / PARTS * 2 - 1, a = side(ship, t, k / STRAKES, out), b = side(ship, u, k / STRAKES, out), c = side(ship, u, (k + 1) / STRAKES, out), d = side(ship, t, (k + 1) / STRAKES, out), lap = V(out * .035, 0, 0), colour = m.vary(.1);
      a.add(lap); b.add(lap); const outer = out > 0 ? [b, a, d, c] : [a, b, c, d], inner = out > 0 ? [a, b, c, d] : [b, a, d, c];
      m.quad(...outer, "PLANKS", { colour, dark: [.72, 1] }).quad(...inner, "PLANKS", { colour: colour.map(x => x * .55) });
    }
    for (const out of SIDES) for (let i = 0; i < PARTS; i++) m.beam(side(ship, i / PARTS * 2 - 1, 1, out), side(ship, (i + 1) / PARTS * 2 - 1, 1, out), .1, { rough: .03 });
    for (const end of SIDES) { const top = side(ship, end, 1, 1); m.beam(side(ship, end * .97, .2, 1), top, .16); m.beam(top, V(0, top.y + ship.high * .55, top.z + end * .18), .15, { end: .6 }); }
    const { wide, long, high } = ship; for (let i = -4; i <= 4; i++) { const z = i / 4 * long * .32, half = side(ship, i / 4 * .64, .55, 1).x; m.box(-half, high * .18, z - long * .045, half, high * .24, z + long * .045, "PLANKS", { colour: m.vary(.15).map(c => c * .8) }); }
    return wide;
  }
  /** A square sail with the wind in it. Every second strip has the colour of the town. */
  function rig(m, { mast, sail, high, long, isDark }) {
    const z = long * .04, low = mast * .36, columns = 8, rows = 5; m.beam(V(0, 0, z), V(0, mast, z), .17, { end: .6 }); m.beam(V(-sail / 2 - .15, mast * .93, z + .1), V(sail / 2 + .15, mast * .93, z + .1), .11);
    const place = (i, j) => { const u = i / columns - .5, v = j / rows; return V(u * sail * (1 - v * .06), low + (mast * .92 - low) * v, z + .14 + Math.cos(u * 3) * Math.sin(v * 2.9 + .12) * sail * .2); };
    for (let i = 0; i < columns; i++) for (let j = 0; j < rows; j++) {
      const isOwn = (i >> 1) % 2 === 0, colour = [1, 1, 1].map(c => c * (isDark ? .3 : 1)); m.cloth = isOwn ? OWN : LINEN; const four = [place(i, j), place(i + 1, j), place(i + 1, j + 1), place(i, j + 1)];
      m.quad(...four, "PLASTER", { colour }).quad(four[1], four[0], four[3], four[2], "PLASTER", { colour: colour.map(c => c * .8) });
    }
    m.cloth = 0; m.dye(...TAR); for (const s of SIDES) { m.beam(V(0, mast * .95, z), V(s * .7, high, z - long * .22), .025); m.beam(place(s < 0 ? 0 : columns, 0), V(s * .8, high, z - long * .3), .025); } m.beam(V(0, mast * .97, z), V(0, high * 1.9, long * .47), .025); m.beam(V(0, mast * .97, z), V(0, high * 1.9, -long * .47), .025);
  }
  function oars(m, ship) {
    for (let i = 0; i < ship.oars; i++) for (const out of SIDES) { const t = (i / (ship.oars - 1) - .5) * 1.05, from = side(ship, t, .95, out), to = V(out * (ship.wide * .5 + 1.9), -ship.high * .35, from.z - .5); m.dye(...OAK).beam(from, to, .06); m.beam(to, to.clone().lerp(from, -.22), .05, { wide: .17 }); }
  }
  function shields(m, ship) {
    for (let i = 0; i < 8; i++) for (const out of SIDES) { const t = (i / 7 - .5) * 1.1, at = side(ship, t, .86, out); m.turn(0); m.cloth = i % 2; m.colour = i % 2 ? [1, 1, 1] : OAK; const ring = Array.from({ length: 10 }, (_, k) => V(at.x + out * .09, at.y + Math.sin(k * .6283) * .36, at.z + Math.cos(k * .6283) * .36)); for (let k = 1; k < 9; k++) m.tri(ring[0], ring[out > 0 ? k + 1 : k], ring[out > 0 ? k : k + 1], "PLANKS"); m.cloth = 0; }
  }
  function load(m, high) { m.dye(...OAK); for (const [x, z] of [[-.4, -1.5], [.4, -1.7], [0, -2.3], [.35, 1.7]]) m.box(x - .33, high * .2, z - .33, x + .33, high * .2 + .62, z + .33, "PLANKS"); m.cloth = LINEN; m.dye(.8); for (const [x, z] of [[-.45, 1.5], [0, 2.1]]) m.rock(x, high * .2 + .25, z, .42, "PLASTER", .8); m.cloth = 0; }
  function net(m) { m.dye(.5, .46, .38).rock(0, .35, -1.3, .5, "THATCH", .5); m.dye(...OAK).lathe(.2, 1.3, [[.24, .15], [.3, .55], [.26, .56], [.2, .25]], 9, "PLANKS"); }

  function ship(m, kind) {
    const about = SHIPS[kind]; m.dye(...(about.isDark ? TAR.map(c => c * .7) : OAK)); hull(m, about); m.dye(...OAK); rig(m, about); if (about.oars) oars(m, about); if (about.hasShields) shields(m, about); if (about.hasLoad) load(m, about.high); if (about.hasNet) net(m);
  }

  // --- On land

  function wheel(m, x, z, r) {
    const ring = a => V(x, r + Math.sin(a) * r * .93, z + Math.cos(a) * r * .93); m.dye(...TAR);
    for (let i = 0; i < 12; i++) m.beam(ring(i / 12 * 6.283), ring((i + 1) / 12 * 6.283), .09, { rough: .02, wide: .08 }); for (let i = 0; i < 4; i++) m.beam(ring(i / 8 * 6.283), ring((i + 4) / 8 * 6.283), .055); m.beam(V(x - .13, r, z), V(x + .13, r, z), .17);
  }
  /** The cart stands behind the one who pulls it. */
  function cart(m, isFull) {
    const z = -1.75; for (const s of SIDES) { wheel(m, s * .68, z, .52); m.dye(...OAK).beam(V(s * .42, .72, z + .7), V(s * .36, .95, .1), .07); m.box(s * .52 - .03, .62, z - .85, s * .52 + .03, 1.08, z + .75, "PLANKS"); }
    m.dye(...OAK).box(-.55, .58, z - .85, .55, .66, z + .75, "PLANKS").box(-.55, .62, z - .88, .55, 1.08, z - .82, "PLANKS"); m.dye(...TAR).beam(V(-.68, .52, z), V(.68, .52, z), .09); if (!isFull) return;
    m.cloth = LINEN; m.dye(.85); for (const [x, y, d] of [[-.25, .9, -.5], [.27, .88, -.45], [0, .9, .1], [.05, 1.25, -.4], [-.2, .92, .5]]) m.rock(x, y, z + d, .33, "PLASTER", .85); m.cloth = 0;
  }
  function ram(m) {
    for (const s of SIDES) for (const z of [-1.5, 0, 1.5]) { wheel(m, s * 1.05, z, .45); m.dye(...OAK).beam(V(s * .9, .4, z), V(s * .9, 2, z), .16); m.beam(V(s * .95, 1.95, z), V(0, 2.75, z), .14); }
    m.dye(...OAK); for (const s of SIDES) m.beam(V(s * .9, .5, -1.9), V(s * .9, .5, 1.9), .2).beam(V(s * .9, 2, -1.9), V(s * .9, 2, 1.9), .16); m.dye(.7, .58, .46); for (const s of SIDES) m.slope(s, 4.2, [0, 2.9], [1.25, 1.9], "PLANKS", { thick: .1, sag: .03, flare: 0 });
    m.dye(...TAR).beam(V(0, 1.1, -2), V(0, 1.1, 2.7), .42, { skin: "LOGS" }); m.dye(...IRON).beam(V(0, 1.1, 2.6), V(0, 1.1, 3.05), .46, { end: .5, skin: "PLASTER" });
  }
  function cannon(m) {
    for (const s of SIDES) { wheel(m, s * .6, 0, .6); m.dye(...OAK).beam(V(s * .3, .75, .5), V(s * .3, .2, -1.7), .18); } m.dye(...IRON);
    const line = [[.24, -.8], [.22, -.2], [.17, 1.3], [.21, 1.34], [.2, 1.45]], n = 10, ring = ([r, z]) => Array.from({ length: n }, (_, i) => V(Math.cos(i / n * 6.283) * r, .88 + Math.sin(i / n * 6.283) * r + z * .06, z));
    for (let j = 0; j < line.length - 1; j++) { const a = ring(line[j]), b = ring(line[j + 1]); for (let i = 0; i < n; i++) m.quad(a[i], a[(i + 1) % n], b[(i + 1) % n], b[i], "PLASTER"); }
  }
  const FORMS = { RAM: ram, CANNON: cannon, CART: m => cart(m, false), FULL_CART: m => cart(m, true), ...Object.fromEntries(Object.keys(SHIPS).map(kind => [kind, m => ship(m, kind)])) };

  class Fleet {
    constructor(things) { Object.assign(this, { things, ways: new Map(), groups: new Set() }); }
    static has(unit) { return unit.kind in FORMS; }
    advance(seconds, now) {
      for (const g of this.groups) g.list.length = 0; for (const id of this.ways.keys()) if (!Realm.units.has(id)) this.ways.delete(id);
      for (const unit of Realm.units.values()) if (Fleet.has(unit)) this.put(unit, seconds, now); for (const g of this.groups) g.write();
    }
    put(unit, seconds, now) {
      const { things } = this, isShip = unit.kind in SHIPS, at = things.place(unit.x, unit.y); if (!things.isNear(at)) return; const wish = Town3.wayOf(unit.heading), old = this.ways.get(unit.id) ?? wish, turn = old + Math.atan2(Math.sin(wish - old), Math.cos(wish - old)) * Math.min(1, seconds * (isShip ? 2.5 : 6)); this.ways.set(unit.id, turn);
      const name = unit.kind === "CART" && unit.amount > 0 ? "FULL_CART" : unit.kind, group = things.group(`unit ${name}`, () => { const m = new Town3.Mason(5); FORMS[name](m); return m.geometry(); }), beat = now / 1000 + unit.id; this.groups.add(group); if (isShip) at.y = WATER + Math.sin(beat * 1.1) * .12;
      group.list.push({ ...at, turn: Math.PI / 2 - turn, built: 1, hurt: 0, seed: unit.id % 97 / 97, team: things.teamOf(unit.owner), roll: isShip ? Math.sin(beat * .9) * .035 : 0 });
    }
  }
  Object.assign(Town3, { Fleet, hasModel: unit => Town3.Folk.has(unit) || Fleet.has(unit) });
}
