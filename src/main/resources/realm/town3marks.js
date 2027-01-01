"use strict";
/* The marks above the picture of the town in 3D: rings, bars, the place of a new building, the rally point, the arrows and all that has no model. They are on the canvas of the 2D map. */
{
  const { UNIT } = Town3, { METRE } = War3, GROUND = .25, MARK_TIME = 700, SHOT_TIME = 380;
  const FREE = "rgb(120 200 90 / .42)", TAKEN = "rgb(214 60 40 / .55)", NAMES = ["food", "wood", "gold", "stone"];
  /** One tile of the 2D map is so many pixels wide, so its pictures get the correct size. */
  const TILE = 45;
  const ringOf = owner => owner === 0 ? "#f4ead0" : Realm.isEnemy(0, owner) ? "#e0604a" : "#a5dc7c";
  const isSeen = (x, y) => Boolean(Realm.visible[(y | 0) * Realm.rules.size + (x | 0)]);

  class Marks {
    constructor(canvas, stage) { Object.assign(this, { g: canvas.getContext("2d"), stage, list: [], medals: [] }); }
    get lens() { return this.stage.lens; }
    add(x, y, kind) { this.list.push({ x, y, kind, at: performance.now() }); }
    stretch(dx, dy) { for (const m of this.list) { m.x += dx; m.y += dy; } }

    // --- Lines on the ground

    /** A line over the land, also when a part of it is behind the camera. */
    trace(points, isClosed = true) {
      const { g } = this; let isOpen = false; g.beginPath();
      for (const [x, y] of points) { const at = this.lens.spot(x, y, GROUND); if (at[0] < -1e5) { isOpen = false; continue; } if (isOpen) g.lineTo(...at); else g.moveTo(...at); isOpen = true; }
      if (isClosed) g.closePath();
    }
    circle(x, y, r) { this.trace(Array.from({ length: 30 }, (_, i) => [x + Math.cos(i / 30 * 2 * Math.PI) * r, y + Math.sin(i / 30 * 2 * Math.PI) * r])); }
    square(x, y, size, edge = 0) { this.trace([[x - edge, y - edge], [x + size + edge, y - edge], [x + size + edge, y + size + edge], [x - edge, y + size + edge]]); }
    line(colour, width) { this.g.strokeStyle = colour; this.g.lineWidth = width; this.g.stroke(); }

    bar(x, y, wide, part) {
      const { g } = this; g.fillStyle = "rgb(12 8 4 / .75)"; g.fillRect(x - wide / 2 - 1, y - 1, wide + 2, 5);
      g.fillStyle = part > .6 ? "#6fa04a" : part > .3 ? "#c99c3a" : "#b8452f"; g.fillRect(x - wide / 2, y, wide * Math.max(0, Math.min(1, part)), 3);
    }

    // --- One picture

    draw(now, seconds, [width, height, ratio]) {
      const { g } = this; g.setTransform(ratio, 0, 0, ratio, 0, 0); g.clearRect(0, 0, width, height);
      this.chosen(); this.pictures(now); this.arrows(now); Sky.draw(g, width, height, now, seconds, MapView.camera, ratio, [], true);
      this.medals = Town3.Signs.draw(g, this.stage, now); this.bars(); for (const paint of Town3.guests.marks) paint(this, now); this.orders(now); this.ghost(); this.rally(now); this.list = this.list.filter(m => now - m.at < MARK_TIME);
    }
    chosen() {
      for (const id of Realm.selection) {
        const unit = Realm.units.get(id), site = Realm.sites.get(id), node = Realm.nodes.get(id);
        if (unit) { const wide = Figures.BODIES[unit.kind]?.wide ?? (Figures.MACHINES.has(unit.kind) ? 22 : Figures.RIDERS.has(unit.kind) ? 18 : 11); this.circle(unit.x, unit.y, wide / TILE); this.line(ringOf(unit.owner), 1.6); }
        if (node) { this.circle(node.x + .5, node.y + .5, .6); this.line("#f0cf62", 1.6); }
        if (site) { const rule = Realm.rules.structures[site.structure]; this.square(site.x, site.y, rule.size, .08); this.line(ringOf(site.owner), 1.8); if (site.built === 1) this.reach(site.structure, site.x, site.y, !Realm.isEnemy(0, site.owner)); }
      }
    }
    /** How far a building shoots. */
    reach(structure, x, y, isOwn = true) {
      const { range, size } = Realm.rules.structures[structure]; if (!range) return;
      this.circle(x + size / 2, y + size / 2, range + size / 2); this.g.setLineDash([7, 7]); this.line(isOwn ? "rgb(244 234 208 / .55)" : "rgb(224 96 74 / .55)", 1.4); this.g.setLineDash([]);
    }

    /** The pictures of the 2D map for all that has no model, such as the bosses. */
    pictures(now) {
      const list = []; for (const unit of Realm.units.values()) if (!Town3.hasModel(unit)) { const [x, y] = this.lens.spot(unit.x, unit.y); if (x > -200 && y > -50 && x < this.lens.width + 200 && y < this.lens.height + 300) list.push([unit, x, y]); }
      const { g } = this; for (const [unit, x, y] of list.sort((a, b) => a[2] - b[2])) {
        const size = this.lens.scaleAt(...this.lens.land.toUnits(unit.x, unit.y)) * UNIT / TILE, isWork = unit.task === "FIGHT" && !unit.isWalking;
        g.save(); g.translate(x, y); g.scale(size, size);
        Figures.draw(g, { id: unit.id, kind: unit.kind, stage: unit.stage, hero: unit.hero, colour: colourOf(unit.owner), heading: unit.heading, step: unit.isWalking ? (now + unit.id * 97) / 800 % 1 : null, act: isWork ? (now + unit.id * 97) / 1700 % 1 : null, load: unit.amount > 0 ? unit.load : null, heads: Voyage.heads(unit) }); g.restore();
      }
    }

    /** Who hits the ground throws up dust around the place. */
    quake({ toX, toY }) { for (let i = 0; i < 9; i++) this.stage.kick(toX + Math.cos(i * .7) * (.4 + i % 3 * .4), toY + Math.sin(i * .7) * (.4 + i % 3 * .4), 3); }
    /** The rays of monsters start at the head, which is in front of the body. */
    beastly(s, t) {
      const { lens } = this, { high, ahead } = Town3.Beasts.mouthOf(s.by), dx = s.toX - s.fromX, dy = s.toY - s.fromY, first = Math.min(.6, ahead / Math.max(.1, Math.hypot(dx, dy)));
      const size = lens.scaleAt(...lens.land.toUnits(s.toX, s.toY)) * METRE;
      return Town3.Beasts.shot(this.g, s, t, q => { const way = first + (1 - first) * q; return [...lens.spot(s.fromX + dx * way, s.fromY + dy * way, (high * (1 - q) + q) * METRE), size]; });
    }
    arrows(now) {
      const { g, lens } = this; for (const s of Realm.shots.values()) {
        const t = (now - s.at) / SHOT_TIME; if (t < 0) continue; if (t > 1.4) { Realm.shots.delete(s.key); continue; }
        if (!s.isHeard) { s.isHeard = true; MapView.noise(MapView.soundOf(s.by), s.fromX, s.fromY); if (Town3.Beasts.isQuake(s.by)) this.quake(s); if (Town3.Beasts.isFire(s.by)) this.stage.breathe(s, now, this.stage.folk.strike(s)); } if (t > 1) continue;
        const blast = Town3.blasts[s.by]; if (blast) { blast(this.stage.show, s, t); continue; }
        if (this.beastly(s, t)) continue;
        const isStone = ["CATAPULT", "CANNON", "GALLEON"].includes(s.by), isHouse = s.by in Realm.rules.structures, start = (isHouse ? 5.5 : 1.5) * METRE;
        const place = q => lens.spot(s.fromX + (s.toX - s.fromX) * q, s.fromY + (s.toY - s.fromY) * q, start * (1 - q) + METRE * (s.high ??= Tale.lift(s.toX, s.toY) ? 9 : 1) * q + Math.sin(q * Math.PI) * (isStone ? 12 : 4)), [x, y] = place(t), [px, py] = place(Math.max(0, t - .09)); if (x < -1e5 || px < -1e5) continue;
        if (isStone) { g.fillStyle = "#4c4a46"; g.beginPath(); g.arc(x, y, Math.max(1.5, .3 * lens.scaleAt(...lens.land.toUnits(s.toX, s.toY))), 0, 7); g.fill(); } else { g.beginPath(); g.moveTo(px, py); g.lineTo(x, y); this.line("rgb(38 28 18 / .9)", 1.4); }
      }
    }

    bars() {
      for (const unit of Realm.units.values()) {
        const isChosen = Realm.selection.has(unit.id); if (Realm.rules.bosses[unit.kind] || !isChosen && (unit.hp >= unit.maxHp || unit.kind === "DEER")) continue;
        const tall = Town3.hasModel(unit) ? (Figures.SHIPS.has(unit.kind) ? 5 : Figures.RIDERS.has(unit.kind) ? 2.9 : this.stage.folk.topOf(unit) + .3) * METRE : Figures.BODIES[unit.kind]?.tall / TILE * UNIT || 4, [x, y] = this.lens.spot(unit.x, unit.y, tall); if (x > -50) this.bar(x, y, unit.hero ? 30 : 22, unit.hp / unit.maxHp);
      }
      for (const site of Realm.sites.values()) {
        const rule = Realm.rules.structures[site.structure], isWork = site.built < 1, most = Realm.hpOf(site); if (!isWork && !Realm.selection.has(site.id) && site.hp >= most || rule.isBarrier && isWork && !site.built) continue;
        if (!isSeen(site.x + rule.size / 2, site.y + rule.size / 2) && site.owner) continue; const [x, y] = this.lens.spot(site.x + rule.size / 2, site.y + rule.size / 2, (Town3.walls.topOf(site.structure, Art.styleOf(MapView.ageOf(site.owner))) ?? Math.min(9, 2 + rule.size * 1.6)) * METRE); if (x > -200) this.bar(x, y, 20 + rule.size * 14, isWork ? site.built : site.hp / most);
      }
    }
    orders(now) { for (const m of this.list) { const t = (now - m.at) / MARK_TIME; if (t >= 1) continue; this.circle(m.x, m.y, .55 * (1 - t * .7)); this.line(`rgb(${m.kind === "attack" ? "224 76 54" : "244 226 150"} / ${1 - t})`, 2.2); } }

    // --- The place of a new building

    ghost() {
      const { ghost } = Realm; if (!ghost?.structure || ghost.x == null) return; if (Realm.isLine(ghost.structure)) { this.wall(ghost); return; }
      const { size } = Realm.rules.structures[ghost.structure], fits = ghost.structure !== "DOCK" || Realm.isCoast(ghost.x, ghost.y); this.reach(ghost.structure, ghost.x, ghost.y);
      for (let v = 0; v < size; v++) for (let u = 0; u < size; u++) this.tile(ghost.x + u, ghost.y + v, fits && Realm.isFree(ghost.x + u, ghost.y + v, ghost.structure));
    }
    tile(x, y, isFree) { this.square(x, y, 1); this.g.fillStyle = isFree ? FREE : TAKEN; this.g.fill(); }
    /** All tiles of a new wall, and its price. */
    wall(ghost) {
      const free = Realm.lineOf(ghost).filter(([x, y]) => { const isFree = Realm.isFree(x, y, ghost.structure); if (isFree || !Realm.walls.has(y * Realm.rules.size + x)) this.tile(x, y, isFree); return isFree; }); if (!free.length) return;
      const price = Realm.madeOf(ghost.structure, Realm.state.age).price.map(p => p * free.length), isPoor = price.some((p, i) => p > Realm.state.stock[i]), text = price.map((p, i) => p && `${p} ${NAMES[i]}`).filter(Boolean).map(Words.say).join(", ");
      const [x, y] = this.lens.spot(ghost.x + .5, ghost.y + .5, 3 * METRE), { g } = this; g.font = "600 14px Georgia, serif"; g.textAlign = "center"; g.textBaseline = "middle"; const wide = g.measureText(text).width + 18;
      g.fillStyle = "rgb(20 21 24 / .9)"; g.beginPath(); g.roundRect(x - wide / 2, y - 28, wide, 24, 4); g.fill(); g.fillStyle = isPoor ? "#ff8a6c" : "#f4ead0"; g.fillText(text, x, y - 15.5);
    }
    rally(now) {
      const { g } = this;
      for (const id of Realm.selection) {
        const site = Realm.sites.get(id); if (!site?.rally) continue;
        const half = Realm.rules.structures[site.structure].size / 2; this.trace([[site.x + half, site.y + half], site.rally], false);
        g.setLineDash([5, 5]); g.lineDashOffset = -now / 60; this.line("rgb(244 234 208 / .6)", 1.2); g.setLineDash([]);
        this.flag(now, site.rally);
      }
    }
    /** A flag that moves in the wind. */
    flag(now, place) {
      const { g } = this, [x, y] = this.lens.spot(...place), [, top] = this.lens.spot(...place, 2.6 * METRE), tall = (y - top) * .4; if (x < -1e5) return;
      g.beginPath(); g.moveTo(x, y); g.lineTo(x, top); this.line("#4a3320", 2);
      g.fillStyle = `#${War3.sober(colourOf(0)).clone().multiplyScalar(1.7).getHexString()}`; g.beginPath(); g.moveTo(x, top);
      g.quadraticCurveTo(x + tall * .8, top + Math.sin(now / 300) * 3, x + tall * 1.5, top + tall * .3); g.lineTo(x, top + tall); g.fill();
    }
  }
  Town3.Marks = Marks;
}
