"use strict";
/* The soldiers on the walls of the town in 3D. In the town of the player all of them are real: he sent them there (garrison.js), and they shoot. In the other towns they walk on the walls of stone and look at the land, and only the picture has them. The guards of a watch tower are always real. */
{
  const { UNIT, TILE } = Town3, { METRE, shortTurn } = War3;
  /** One piece of a wall out of so many is the home of a guard. */
  const HOMES = 4;
  /** Tiles that a guard walks in one second, how far he goes from his home, and how long he looks at the land. */
  const PACE = .5, FAR = 9, LOOK = [2.5, 8], ASIDE = .13, NEXT = 400;
  /** In this town only real soldiers stand on walls. Someone alone on a piece of a wall walks this far, and runs back to his place when enemies come so near. */
  const OWN = 0, STROLL = 3, ALARM = 13, HURRY = 3, BESIDE = .22;
  /** Places on the house of a gate: along it and ahead, in metres. */
  const GATE_PLACES = [[-.8, .85], [.8, .85], [-.8, -.6], [.8, -.6]];
  const AROUND = Art.SIDES, tileOf = (x, y) => y * Realm.rules.size + x;

  class Watch {
    constructor(folk, things) { Object.assign(this, { folk, things, still: new Map(), guards: new Map(), posts: [], floors: new Map(), next: 0, foes: [] }); }
    forget() { this.guards.clear(); this.floors.clear(); this.posts = []; this.next = 0; }

    /** All walls with a walk that the player sees, and everybody who belongs on them. */
    look() {
      const { land } = this.folk, [left, top] = land.corner, homes = new Set(); this.floors.clear(); this.posts = []; this.foes = [...Realm.units.values()].filter(u => u.kind !== "DEER" && Realm.isEnemy(OWN, u.owner));
      for (const site of Realm.sites.values()) {
        const { size } = Realm.rules.structures[site.structure], isNear = site.x > left && site.y > top && site.x < left + Town3.SPAN - 1 && site.y < top + Town3.SPAN - 1;
        if (site.built < 1 || !isNear || site.owner && !Realm.visible[tileOf(site.x, site.y)]) continue;
        const ground = land.height(...land.toUnits(site.x + size / 2, site.y + size / 2));
        if (site.structure === "CASTLE") this.castle(site, ground); else this.wall(site, ground, homes);
      }
      for (const id of this.guards.keys()) if (!homes.has(id)) this.guards.delete(id);
    }
    wall(site, ground, homes) {
      const step = Art.styleOf(MapView.ageOf(site.owner)), floor = Town3.walls.floorOf(site.structure, step); if (floor === null) return;
      if (site.structure === "WATCH_TOWER") { this.tower(site, ground + floor * METRE); return; }
      this.floors.set(tileOf(site.x, site.y), { site, y: ground + floor * METRE });
      if (site.structure === "GATE") this.gate(site, step, ground);
      if (site.owner === OWN) { if (site.structure === "WALL") this.manned(site, ground + floor * METRE, homes); return; }
      if (site.structure === "WALL" && Town3.lookOf(site) % HOMES === 0) { homes.add(site.id); if (!this.guards.has(site.id)) this.guards.set(site.id, this.guard(site)); }
    }
    /** The real soldiers on a piece of a wall. Two of them stand side by side, and one alone can walk a little. */
    manned(site, y, homes) {
      const list = site.guards ?? [], out = this.things.outside(site) ?? [0, 1], turn = Math.atan2(out[1], out[0]), [first] = list;
      if (list.length === 1 && first[0] % 2) { homes.add(site.id); const old = this.guards.get(site.id); if (old?.soldier === first[0]) old.home = site; else this.guards.set(site.id, { ...this.guard(site, first[1]), soldier: first[0] }); return; }
      list.forEach(([id, kind], i) => { const aside = list.length > 1 ? (i - .5) * 2 * BESIDE : 0; this.stand(`real ${id}`, kind, OWN, site.x + .5 - out[1] * aside + out[0] * .06, site.y + .5 + out[0] * aside + out[1] * .06, y, turn, site); });
    }
    /** The soldiers whom the player sent to this tower. */
    tower(site, y) {
      (site.guards ?? []).forEach(([id, kind], i) => { const a = i * 2.1 + .8; this.stand(site.id * 8 + i, kind && Town3.Folk.has({ kind }) ? kind : "ARCHER", site.owner, site.x + .5 + Math.cos(a) * .25, site.y + .5 + Math.sin(a) * .25, y, a, site); });
    }
    /** Who stands on a castle or a gate: real soldiers in the own town, and {@code many} archers of the picture in all others. */
    crew(site, many) { return site.owner === OWN ? (site.guards ?? []).map(([id, kind]) => [`real ${id}`, kind]) : Array.from({ length: many }, (_, i) => [site.id * 8 + i, "ARCHER"]); }
    castle(site, ground) { const { POSTS } = Town3.castle; this.crew(site, 5).forEach(([id, kind], i) => { const [x, y, z] = POSTS[i % POSTS.length]; this.stand(id, kind, site.owner, site.x + 2 + x / TILE, site.y + 2 + z / TILE, ground + y * METRE, Math.atan2(z, x), site); }); }
    stand(id, kind, owner, x, y, floor, turn, site) { const one = this.still.get(id) ?? this.folk.extra(kind, typeof id === "string" ? Number(id.slice(5)) : id, owner); this.still.set(id, one); this.posts.push({ one, x, y, floor, turn, site, kind }); }

    /** They stand on the house of the gate. */
    gate(site, step, ground) {
      const a = this.things.turnOf(site) * Math.PI / 180; this.crew(site, 2).forEach(([id, kind], i) => { const [x, z] = GATE_PLACES[i % GATE_PLACES.length]; this.stand(id, kind, site.owner, site.x + .5 + (x * Math.cos(a) + z * Math.sin(a)) / TILE, site.y + .5 + (z * Math.cos(a) - x * Math.sin(a)) / TILE, ground + Town3.gates.roofOf(step) * METRE, Math.PI / 2 - a, site); });
    }
    guard(site, kind = "ARCHER") { return { one: this.folk.extra(kind, site.id, site.owner), kind, home: site, at: [site.x, site.y], from: null, to: null, part: 0, wait: site.id % 5, steps: 0 }; }
    /** The next piece of the wall. At the end of his way a guard stops and looks, and then he goes back. */
    choose(g) {
      const [x, y] = g.at, ways = AROUND.map(([dx, dy]) => [x + dx, y + dy]).filter(([a, b]) => this.floors.has(tileOf(a, b)) && !this.isCorner(x, y, a, b)), on = ways.filter(w => !g.from || w[0] !== g.from[0] || w[1] !== g.from[1]);
      if (!ways.length) { g.wait = 5; return; }
      const isEnd = !on.length || g.steps >= (g.soldier ? STROLL : FAR); if (isEnd) { g.wait = LOOK[0] + (g.home.id * 7 + g.steps * 3) % 10 / 10 * (LOOK[1] - LOOK[0]); g.steps = 0; }
      g.to = isEnd && g.from && this.floors.has(tileOf(...g.from)) ? g.from : (on.length ? on : ways)[(g.home.id + g.steps) % (on.length || ways.length)]; g.part = 0; g.steps++;
    }
    /** Walls do not meet at a corner if a piece beside it joins them. */
    isCorner(x, y, a, b) { return a !== x && b !== y && (this.floors.has(tileOf(a, y)) || this.floors.has(tileOf(x, b))); }

    advance(seconds, now) {
      if (now > this.next) { this.next = now + NEXT; this.look(); }
      const time = Realm.state.speed ? seconds : 0;
      for (const g of this.guards.values()) this.step(g, time, now);
      for (const post of this.posts) this.hold(post.one, post, time, now);
    }
    /** Somebody at his place looks around, and looks at the enemy when he shoots. */
    hold(one, { site, turn, kind }, time, now) {
      const shot = site?.owner === OWN ? Garrison.shotOf(site, now) : null, isMine = shot && (!Realm.rules.kinds[shot.by] || shot.by === kind), name = isMine ? "SHOOT" in one.clips ? "SHOOT" : "HIT" : "STAND";
      if (isMine && one.clip !== name) one.phase = 0; Town3.Folk.change(one, name); one.fade = Math.max(0, one.fade - time / .25);
      const wish = isMine ? Math.atan2(shot.toY - shot.fromY, shot.toX - shot.fromX) : turn + Math.sin(now / 4000 + one.tall * 9 + turn) * .5; one.turn += shortTurn(wish - one.turn) * Math.min(1, time * 6); one.phase = (one.phase + time / one.clips[name].seconds) % 1;
    }
    /** A real soldier goes back to his place when an enemy is near. Answers true while he stands there. */
    answers(g, time, now) {
      const { home } = g, [x, y] = g.at; if (!this.foes.some(u => Math.hypot(u.x - home.x, u.y - home.y) < ALARM)) { g.isCalled = false; return false; }
      g.isCalled = true; g.wait = 0; if (x === home.x && y === home.y && !g.to) { const out = this.things.outside(home) ?? [0, 1]; this.hold(g.one, { site: home, turn: Math.atan2(out[1], out[0]), kind: g.kind }, time, now); return true; }
      if (!g.to) { const near = AROUND.map(([dx, dy]) => [x + dx, y + dy]).filter(([a, b]) => this.floors.has(tileOf(a, b)) && !this.isCorner(x, y, a, b)).sort((a, b) => Math.hypot(a[0] - home.x, a[1] - home.y) - Math.hypot(b[0] - home.x, b[1] - home.y)); if (near.length) { g.to = near[0]; g.part = 0; } }
      return false;
    }
    step(g, seconds, now) {
      if (g.soldier && this.answers(g, seconds, now)) return; const { one } = g, pace = PACE * (g.isCalled ? HURRY : 1); let name = "STAND", turn = one.turn;
      if (g.wait > 0) { g.wait -= seconds; turn = this.outside(g); }
      else {
        if (!g.to || !this.floors.has(tileOf(...g.to))) this.choose(g); if (g.to && g.wait <= 0) {
          const [dx, dy] = [g.to[0] - g.at[0], g.to[1] - g.at[1]]; name = "WALK"; turn = Math.atan2(dy, dx); g.part += seconds * pace / Math.hypot(dx, dy);
          if (g.part >= 1) { g.from = g.at; g.at = g.to; g.to = null; g.part = 0; }
        }
      }
      Town3.Folk.change(one, name); one.fade = Math.max(0, one.fade - seconds / .25); one.turn += shortTurn(turn - one.turn) * Math.min(1, seconds * 5); one.phase = (one.phase + seconds / one.clips[name].seconds * (name === "WALK" ? pace * UNIT / 2.9 : 1)) % 1;
    }
    /** The way from the town to the land, as the teeth of the wall. */
    outside(g) { const out = this.things.outside(g.home); return out ? Math.atan2(out[1], out[0]) : g.one.turn; }

    write(lens) {
      for (const { one, x, y, floor } of this.posts) this.folk.put(one, x, y, one.phase, lens, floor);
      for (const g of this.guards.values()) {
        const here = this.floors.get(tileOf(...g.at)); if (!here) { this.guards.delete(g.home.id); continue; }
        const there = g.to && this.floors.get(tileOf(...g.to)) || here, [x, y] = g.at, dx = there.site.x - x, dy = there.site.y - y, t = g.part;
        this.folk.put(g.one, x + .5 + dx * t - Math.sin(g.one.turn) * ASIDE, y + .5 + dy * t + Math.cos(g.one.turn) * ASIDE, g.one.phase, lens, here.y + (there.y - here.y) * t);
      }
    }
  }
  /** How high the bow of a shot is above the land, in metres. */
  Watch.highOf = shot => {
    const site = Garrison.siteOf(shot); if (!site) return 1.5; if (site.structure === "CASTLE") return Town3.castle.POSTS[2][1] + 1.5;
    const step = Art.styleOf(MapView.ageOf(site.owner)); return (site.structure === "GATE" ? Town3.gates.roofOf(step) : Town3.walls.floorOf(site.structure, step)) + 1.5;
  };
  Town3.Watch = Watch;
}
