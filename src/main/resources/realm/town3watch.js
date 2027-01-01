"use strict";
/* The guards on the walls of the town in 3D. They walk on the walls of stone and look at the land. Only the picture has them: they do not shoot, and nobody can hit them. The guards of a watch tower are real. */
{
  const { UNIT, TILE } = Town3, { METRE } = War3;
  /** One piece of a wall out of so many is the home of a guard. */
  const HOMES = 4;
  /** Tiles that a guard walks in one second, how far he goes from his home, and how long he looks at the land. */
  const PACE = .5, FAR = 9, LOOK = [2.5, 8], ASIDE = .13, NEXT = 400;
  const AROUND = Art.SIDES, tileOf = (x, y) => y * Realm.rules.size + x;
  const angle = a => Math.atan2(Math.sin(a), Math.cos(a));

  class Watch {
    constructor(folk, things) { Object.assign(this, { folk, things, still: new Map(), guards: new Map(), posts: [], floors: new Map(), next: 0 }); }
    forget() { this.guards.clear(); this.floors.clear(); this.posts = []; this.next = 0; }

    /** All walls with a walk that the player sees, and everybody who belongs on them. */
    look() {
      const { land } = this.folk, [left, top] = land.corner, homes = new Set(); this.floors.clear(); this.posts = [];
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
      if (site.structure === "WALL" && Town3.lookOf(site) % HOMES === 0) { homes.add(site.id); if (!this.guards.has(site.id)) this.guards.set(site.id, this.guard(site)); }
    }
    /** The soldiers whom the player sent to this tower. */
    tower(site, y) {
      (site.guards ?? []).forEach(([id, kind], i) => { const a = i * 2.1 + .8; this.stand(site.id * 8 + i, kind && Town3.Folk.has({ kind }) ? kind : "ARCHER", site.owner, site.x + .5 + Math.cos(a) * .25, site.y + .5 + Math.sin(a) * .25, y, a); });
    }
    castle(site, ground) { Town3.castle.POSTS.forEach(([x, y, z], i) => this.stand(site.id * 8 + i, "ARCHER", site.owner, site.x + 2 + x / TILE, site.y + 2 + z / TILE, ground + y * METRE, Math.atan2(z, x))); }
    stand(id, kind, owner, x, y, floor, turn) { const one = this.still.get(id) ?? this.folk.extra(kind, id, owner); this.still.set(id, one); this.posts.push({ one, x, y, floor, turn }); }

    /** Two archers stand on the house of each gate. */
    gate(site, step, ground) {
      const a = this.things.turnOf(site) * Math.PI / 180; [-.8, .8].forEach((x, i) => { const z = .85; this.stand(site.id * 8 + i, "ARCHER", site.owner, site.x + .5 + (x * Math.cos(a) + z * Math.sin(a)) / TILE, site.y + .5 + (z * Math.cos(a) - x * Math.sin(a)) / TILE, ground + Town3.gates.roofOf(step) * METRE, Math.PI / 2 - a); });
    }
    guard(site) { return { one: this.folk.extra("ARCHER", site.id, site.owner), home: site, at: [site.x, site.y], from: null, to: null, part: 0, wait: site.id % 5, steps: 0 }; }
    /** The next piece of the wall. At the end of his way a guard stops and looks, and then he goes back. */
    choose(g) {
      const [x, y] = g.at, ways = AROUND.map(([dx, dy]) => [x + dx, y + dy]).filter(([a, b]) => this.floors.has(tileOf(a, b)) && !this.isCorner(x, y, a, b)), on = ways.filter(w => !g.from || w[0] !== g.from[0] || w[1] !== g.from[1]);
      if (!ways.length) { g.wait = 5; return; }
      const isEnd = !on.length || g.steps >= FAR; if (isEnd) { g.wait = LOOK[0] + (g.home.id * 7 + g.steps * 3) % 10 / 10 * (LOOK[1] - LOOK[0]); g.steps = 0; }
      g.to = isEnd && g.from && this.floors.has(tileOf(...g.from)) ? g.from : (on.length ? on : ways)[(g.home.id + g.steps) % (on.length || ways.length)]; g.part = 0; g.steps++;
    }
    /** Walls do not meet at a corner if a piece beside it joins them. */
    isCorner(x, y, a, b) { return a !== x && b !== y && (this.floors.has(tileOf(a, y)) || this.floors.has(tileOf(x, b))); }

    advance(seconds, now) {
      if (now > this.next) { this.next = now + NEXT; this.look(); }
      const time = Realm.state.speed ? seconds : 0;
      for (const g of this.guards.values()) this.step(g, time);
      for (const { one, turn } of this.posts) { one.turn = turn + Math.sin(now / 4000 + one.tall * 9 + turn) * .5; one.phase = (one.phase + time / one.clips.STAND.seconds) % 1; }
    }
    step(g, seconds) {
      const { one } = g; let name = "STAND", turn = one.turn;
      if (g.wait > 0) { g.wait -= seconds; turn = this.outside(g); }
      else {
        if (!g.to || !this.floors.has(tileOf(...g.to))) this.choose(g); if (g.to && g.wait <= 0) {
          const [dx, dy] = [g.to[0] - g.at[0], g.to[1] - g.at[1]]; name = "WALK"; turn = Math.atan2(dy, dx); g.part += seconds * PACE / Math.hypot(dx, dy);
          if (g.part >= 1) { g.from = g.at; g.at = g.to; g.to = null; g.part = 0; }
        }
      }
      if (name !== one.clip) { const clip = one.clips[one.clip]; one.old = clip.first + Math.round(one.phase * (clip.count - 1)); one.fade = 1; one.clip = name; }
      one.fade = Math.max(0, one.fade - seconds / .25); one.turn += angle(turn - one.turn) * Math.min(1, seconds * 5); one.phase = (one.phase + seconds / one.clips[name].seconds * (name === "WALK" ? PACE * UNIT / 2.9 : 1)) % 1;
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
  Town3.Watch = Watch;
}
