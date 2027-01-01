"use strict";
/* All guests of the town in 3D: things, people and light that are no units and no buildings, such as camps, ornaments, toys and the powers of heroes. Each file of such things puts its functions in `Town3.guests`. */
{
  const { METRE } = War3, NO_CLOTH = { r: .5, g: .5, b: .5 };
  /** {@code still} runs four times each second, {@code moving} for each picture, and {@code marks} paints on the canvas above it. */
  const guests = { still: [], moving: [], marks: [] };

  class Show {
    constructor(stage) { const { scene, land, things, folk, air } = stage; Object.assign(this, { stage, scene, land, things, folk, air, groups: new Set(), people: new Map(), lights: new Map() }); things.show = folk.show = this; }

    // --- Things

    /** The drawing of one form. {@code form} makes it with a mason, only one time. */
    group(key, form, seed = 5) { return this.things.group(key, () => { const m = new Town3.Mason(seed); form(m); return m.geometry(); }); }
    one(tx, ty, { turn = 0, size = 1, roll = 0, up = 0, owner = null, seed = 0, built = 1 }) {
      const { things } = this, at = things.place(tx, ty); if (!things.isNear(at)) return null;
      return { ...at, y: at.y + up * METRE, turn, size, roll, built, hurt: 0, seed, team: owner === null ? NO_CLOTH : things.teamOf(owner) };
    }
    /** Something that stays at its place. The player can select {@code thing}. */
    stand(key, form, tx, ty, about = {}) {
      const one = this.one(tx, ty, about); if (!one) return null; const group = this.group(key, form, about.look); group.list.push(one); this.things.breathe(group, one); if (about.thing) this.things.shapes.push([about.thing, group, one]); return one;
    }
    /** Something that moves, so it gets its place for each picture. */
    move(key, form, tx, ty, about = {}) { const one = this.one(tx, ty, about); if (!one) return null; const group = this.group(`unit ${key}`, form, about.look); this.groups.add(group); group.list.push(one); return one; }
    /** A fire or a smoke at a place, until the next look at the map. */
    vent(tx, ty, up, size, kind = 0, seed = 0) { const at = this.things.place(tx, ty); if (this.things.isNear(at)) this.things.vents.push({ x: at.x, y: at.y + up * METRE, z: at.z, size, kind, seed }); }
    still() { for (const act of guests.still) act(this); }

    // --- Light

    light(key, make, about, now) { let one = this.lights.get(key); if (!one) this.lights.set(key, one = make()); one.isNew = true; one.set(about, now); }
    aura(key, about, now) { this.light(`aura ${key}`, () => new Town3.Aura(this.scene, this.land), about, now); }
    pillar(key, about, now) { this.light(`pillar ${key}`, () => new Town3.Beam(this.scene, this.land, false), about, now); }
    dome(key, about, now) { this.light(`dome ${key}`, () => new Town3.Beam(this.scene, this.land, true), about, now); }
    /** One small light that goes up or away. {@code up} is in metres, and {@code go} in units of the field. */
    spark(tx, ty, up, tone, size = .5, go = [0, 3, 0]) { const { x, y, z } = this.things.place(tx, ty); this.air.spark([x, y + up * METRE, z], go, size, tone); }

    // --- People who are only in the picture

    person(id, kind, tx, ty, { turn = 0, clip = "STAND", owner = -1, up = null, rise = 0, phase = null, extra = 0 } = {}) {
      let one = this.people.get(id); if (one?.kind !== kind) this.people.set(id, one = { ...this.folk.extra(kind, Math.abs(Math.trunc(id.length * 7 + id.charCodeAt(id.length - 1))), owner), kind, turn });
      Town3.Folk.change(one, clip in one.clips ? clip : "STAND"); Object.assign(one, { isNew: true, tx, ty, rise, extra, beat: phase, floor: up === null ? undefined : this.things.place(tx, ty).y + up * METRE }); one.wish = turn; return one;
    }
    walk(seconds) {
      for (const [id, one] of this.people) {
        if (!one.isNew) { this.people.delete(id); continue; } one.isNew = false; one.fade = Math.max(0, one.fade - seconds / .22); one.turn += War3.shortTurn(one.wish - one.turn) * Math.min(1, seconds * 8);
        one.phase = one.beat ?? (one.phase + (Realm.state.speed ? seconds : 0) / one.clips[one.clip].seconds) % 1;
      }
    }
    write(lens) { for (const one of this.people.values()) this.folk.put(one, one.tx, one.ty, one.phase, lens, one.floor); }

    // --- One picture

    advance(seconds, now) {
      for (const g of this.groups) g.list.length = 0; for (const act of guests.moving) act(this, now, seconds); for (const g of this.groups) g.write(); this.walk(seconds);
      for (const [key, one] of this.lights) { if (!one.isNew) { one.end(); this.lights.delete(key); } one.isNew = false; }
    }
    /** The same guests on a new piece of land. */
    settle(land) { this.land = land; this.dark(); }
    dark() { for (const one of this.lights.values()) one.end(); this.lights.clear(); }
    end() { this.dark(); this.people.clear(); }
  }
  /** How many things come in this picture if there are {@code rate} in one second. */
  const many = (seconds, rate) => { const n = Realm.state.speed ? seconds * rate : 0; return Math.floor(n) + (Math.random() < n % 1 ? 1 : 0); };
  /** Shots that have their own fire: each one gets the show, the shot, and the part of its way. */
  const blasts = {};
  Object.assign(Town3, { Show, guests, many, blasts });
}
