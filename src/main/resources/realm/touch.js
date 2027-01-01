"use strict";
/* The fingers on the map. One finger moves the map, a tap selects or gives an order, a finger that holds still is the right button, and two fingers zoom. */
/** The box that selects a group, for the mouse and for a finger. */
const Lasso = {
  box: document.getElementById("box"),
  /** A mouse that moves less than this many pixels made a click. */
  LEAST: 6,

  draw({ startX, startY, x, y }) {
    const isBox = Math.hypot(x - startX, y - startY) > this.LEAST; this.box.hidden = !isBox;
    if (isBox) Object.assign(this.box.style, { left: `${Math.min(x, startX)}px`, top: `${Math.min(y, startY)}px`, width: `${Math.abs(x - startX)}px`, height: `${Math.abs(y - startY)}px` });
  },
  /** Selects the people in the box. False if there is no box, because that was a click. */
  end({ startX, startY, x, y }, isMore) {
    if (this.box.hidden) return false;
    this.box.hidden = true;
    const units = MapView.inBox(Math.min(x, startX), Math.min(y, startY), Math.max(x, startX), Math.max(y, startY)).filter(u => !Realm.isTame(u) && u.kind !== "LURKER").map(u => u.id);
    if (units.length) { Sound.play("select"); Main.choose(isMore ? [...Main.chosenUnits().map(u => u.id), ...units] : units); } else if (!isMore) Main.choose([]);
    return true;
  },
};

/** What a finger needs a button for: a mouse has the shift key and the right button. */
const Fingers = {
  /** MORE: a tap on people adds them or takes them out, and a box adds too. FLAG: the next tap puts the flag of the building. */
  tool: null,
  /** The middle of a person is this many pixels above the feet, and a finger can miss it by so many. */
  MIDDLE: 14, MISS: 26,

  /** The angle by which a finger turns around the other one, in radians. Near fingers give no angle, because it would jump. */
  twist(other, from, to) {
    if (Math.hypot(to.x - other.x, to.y - other.y) < 60) return 0;
    const turn = Math.atan2(to.y - other.y, to.x - other.x) - Math.atan2(from.y - other.y, from.x - other.x);
    return Math.atan2(Math.sin(turn), Math.cos(turn));
  },

  isPerson(unit) { const rule = Realm.rules.kinds[unit.kind]; return !rule.isShip && !rule.isTrader && !Realm.isTame(unit) && unit.kind !== "LURKER"; },
  middleOf(unit) { const [x, y] = MapView.toScreen(unit.x, unit.y); return [x, y - this.MIDDLE * MapView.camera.zoom]; },
  /** The own person at this place. On open ground the nearest one counts, because people are smaller than a finger. */
  personAt(x, y) {
    const thing = MapView.pick(x, y, t => !t.charm);
    if (thing) return thing.kind && thing.owner === 0 && this.isPerson(thing) ? thing : null;
    const gap = unit => { const [ux, uy] = this.middleOf(unit); return Math.hypot(ux - x, uy - y); }, r = this.MISS * 2;
    const [best] = MapView.inBox(x - r, y - r, x + r, y + r).filter(u => this.isPerson(u) && gap(u) <= this.MISS).sort((a, b) => gap(a) - gap(b));
    return best ?? null;
  },
  /** Selects a person, or with {@code isMore} adds it to the others or takes it out. */
  choose(unit, isMore) {
    if (!isMore) { Main.click(...this.middleOf(unit), false); return; }
    const ids = new Set(Main.chosenUnits().map(u => u.id));
    if (!ids.delete(unit.id)) ids.add(unit.id);
    Sound.play("select"); Main.choose([...ids]);
  },

  /** The tool that fits the selection: more people, or the flag of a building that trains. */
  offer() {
    if (!matchMedia("(pointer: coarse)").matches) return null;
    if (Main.chosenUnits().length) return ["MORE", "sign:people", "Select more people"];
    const site = Main.chosenSite();
    return site?.built === 1 && Object.values(Realm.rules.kinds).some(k => k.home === site.structure) ? ["FLAG", "sign:sagaflag", "Put the flag for new people"] : null;
  },
  button() {
    const [name, sign, label] = this.offer() ?? [];
    if (this.tool !== name || Realm.ghost || Realm.isAiming) this.tool = null;
    return name && h("button", { key: name, class: "order tool", title: label, "aria-label": label, "aria-pressed": String(this.tool === name), onclick: () => this.take(name) },
      h("canvas", { picture: sign, "aria-hidden": "true" }), name === "MORE" && h("em", {}, "+"));
  },
  take(name) { const isOn = this.tool === name; Realm.ghost = null; Realm.isAiming = false; this.tool = isOn ? null : name; Panel.draw(); },
};

{
  /** Milliseconds until a finger that stays still is the right button, and the pixels that a still finger can move. */
  const HOLD = 420, STILL = 10;
  const canvas = MapView.canvas, ring = document.getElementById("hold"), fingers = new Map();
  /** What the fingers do: wait, move, box, place, line, adorn, zoom, or rest until all of them are gone. */
  let mode = null, first = null, timer = 0, isLineStart = false;

  const isHeld = () => !ring.hidden;
  function hold({ x, y }) {
    if (mode !== "wait") return;
    Object.assign(ring.style, { left: `${x}px`, top: `${y}px` }); ring.hidden = false;
    navigator.vibrate?.(12);
  }
  function endHold() { clearTimeout(timer); ring.hidden = true; }
  function stop() { endHold(); Lasso.box.hidden = true; }

  // --- A finger comes

  function down(e) {
    if (!Realm.state) return;
    canvas.setPointerCapture(e.pointerId);
    const finger = { x: e.clientX, y: e.clientY, startX: e.clientX, startY: e.clientY };
    fingers.set(e.pointerId, finger);
    if (fingers.size > 1) { interrupt(); return; }
    first = finger;
    if (Ornaments.isInHand()) { mode = "adorn"; Ornaments.press(finger.x, finger.y); }
    else if (Realm.ghost) startBuilding(finger);
    else if (!Realm.isAiming && Toys.press(finger.x, finger.y)) mode = "rest";
    else wait(finger);
  }
  /** One more finger ends what the first one did. */
  function interrupt() {
    if ((mode === "line" && isLineStart || mode === "adorn") && Realm.ghost) Realm.ghost.from = null;
    stop(); mode = fingers.size === 2 ? "zoom" : "rest";
  }
  function startBuilding({ x, y }) {
    Main.moveGhost(x, y);
    if (!Realm.isLine(Realm.ghost.structure)) { mode = "place"; return; }
    mode = "line"; isLineStart = !Realm.ghost.from;
    if (isLineStart) Realm.ghost.from = [Realm.ghost.x, Realm.ghost.y];
  }
  function wait(finger) {
    mode = "wait"; clearTimeout(timer);
    timer = setTimeout(() => hold(finger), HOLD);
  }

  // --- A finger moves

  /** Two fingers hold the same two places of the map, and in 3D they turn it. */
  function zoom(finger, x, y) {
    const other = [...fingers.values()].find(f => f !== finger), gap = (a, b) => Math.max(20, Math.hypot(a - other.x, b - other.y));
    const oldX = (finger.x + other.x) / 2, oldY = (finger.y + other.y) / 2, newX = (x + other.x) / 2, newY = (y + other.y) / 2;
    const factor = gap(x, y) / gap(finger.x, finger.y);
    MapView.pan(oldX - newX, oldY - newY); MapView.zoom(factor, newX, newY);
    Town3.stage?.lens.spin(-Fingers.twist(other, finger, { x, y }), 0);
  }

  /** The finger no longer waits. What it does now begins at the place where it came down. */
  function startMoving(finger) {
    mode = isHeld() ? "box" : "move"; endHold();
    finger.x = finger.startX; finger.y = finger.startY;
  }

  function move(e) {
    const finger = fingers.get(e.pointerId); if (!finger) return;
    const { clientX: x, clientY: y } = e;
    if (mode === "zoom") zoom(finger, x, y);
    if (mode === "wait" && Math.hypot(x - finger.startX, y - finger.startY) > STILL) startMoving(finger);
    if (mode === "move") MapView.pan(finger.x - x, finger.y - y);
    finger.x = x; finger.y = y;
    if (mode === "box") Lasso.draw(finger);
    if (mode === "adorn" && Ornaments.isInHand()) Ornaments.follow(x, y);
    if ((mode === "place" || mode === "line") && Realm.ghost) Main.moveGhost(x, y);
  }

  // --- A finger goes

  function lift(e) { fingers.delete(e.pointerId); mode = fingers.size ? "rest" : null; }
  function cancel(e) { lift(e); stop(); }

  function up(e) {
    const finger = fingers.get(e.pointerId); if (!finger) return;
    const last = mode, wasHeld = isHeld();
    if (finger !== first || last === "zoom" || last === "rest") { cancel(e); return; }
    lift(e); endHold();
    if (last === "box") Lasso.end(finger, Fingers.tool === "MORE");
    else if (last === "line") Main.endLine(isLineStart);
    else if (last === "adorn") Ornaments.release();
    else if (last === "place" && Realm.ghost) Main.build(false);
    else if (last === "wait" && wasHeld && join(finger.x, finger.y)) return;
    else if (last === "wait" && wasHeld) Main.direct(finger.x, finger.y);
    else if (last === "wait") tap(finger.x, finger.y);
  }

  /** With own people selected a tap on the ground or an ornament, on an enemy or on work is an order. All other things are selected. */
  function tap(x, y) {
    if (Realm.isAiming) { Main.march(x, y, false); return; }
    if (Fingers.tool) { use(x, y); return; }
    const units = Main.chosenUnits(), thing = MapView.pick(x, y, t => !t.charm || !units.length);
    const isOrder = thing ? units.length && (isWork(thing, units) || isFoe(thing)) : units.length || isLurkerChosen();
    const person = !isOrder && !thing && Fingers.personAt(x, y);
    if (isOrder) Main.direct(x, y); else if (person) Fingers.choose(person, false); else Main.click(x, y, false);
  }
  /** The tap after a button. An order ends the choice of more people, and the flag is put one time. */
  function use(x, y) {
    const person = Fingers.tool === "MORE" && Fingers.personAt(x, y);
    if (person) { Fingers.choose(person, true); return; }
    Fingers.tool = null; Main.direct(x, y); Panel.draw();
  }
  /** A finger that held still on own people adds them. False if it is the right button, as everywhere else. */
  function join(x, y) {
    const units = Main.chosenUnits(), person = Realm.selection.size === units.length && units.every(u => Fingers.isPerson(u)) && Fingers.personAt(x, y);
    if (person) Fingers.choose(person, true);
    return Boolean(person);
  }
  /** A farm, and an own building that is not complete or has lost health, have work for a villager. */
  const needsHands = site => site.owner === 0 && Boolean(site.structure) && (site.structure === "FARM" || site.built < 1 || site.hp < Realm.hpOf(site));
  const isWork = (thing, units) => thing.growth || needsHands(thing) && units.some(u => u.kind === "VILLAGER");
  const isFoe = thing => thing.owner !== undefined && thing.structure !== "RUIN" && Realm.isEnemy(0, thing.owner);
  const isLurkerChosen = () => [...Realm.selection].some(id => Realm.units.get(id)?.kind === "LURKER");

  // These listeners come before the ones of the mouse, and a finger never gets to them.
  for (const [name, act] of [["pointerdown", down], ["pointermove", move], ["pointerup", up], ["pointercancel", cancel]]) {
    canvas.addEventListener(name, e => {
      if (e.pointerType !== "touch") return;
      e.stopImmediatePropagation(); act(e);
    }, { capture: true });
  }

  /** A finger that holds still on an order shows its price, and it does not give the order. Delete is in the rail. */
  let pressedAt = 0;
  for (const box of [document.getElementById("orders"), document.getElementById("rail")]) {
    box.addEventListener("pointerdown", e => { pressedAt = e.pointerType === "touch" ? performance.now() : 0; }, { capture: true });
    box.addEventListener("click", e => {
      if (pressedAt && performance.now() - pressedAt > HOLD) { e.stopPropagation(); e.preventDefault(); }
      pressedAt = 0;
    }, { capture: true });
  }
}
