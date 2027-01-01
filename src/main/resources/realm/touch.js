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

{
  /** Milliseconds until a finger that stays still is the right button, and the pixels that a still finger can move. */
  const HOLD = 420, STILL = 10;
  const canvas = MapView.canvas, ring = document.getElementById("hold"), fingers = new Map();
  /** What the fingers do: wait, move, box, place, line, zoom, or rest until all of them are gone. */
  let mode = null, first = null, timer = 0, isLineStart = false;

  const isHeld = () => !ring.hidden;
  function wait(finger) {
    mode = "wait"; clearTimeout(timer);
    timer = setTimeout(() => { if (mode !== "wait") return; Object.assign(ring.style, { left: `${finger.x}px`, top: `${finger.y}px` }); ring.hidden = false; navigator.vibrate?.(12); }, HOLD);
  }
  function stop() { clearTimeout(timer); ring.hidden = true; Lasso.box.hidden = true; }

  function down(e) {
    if (!Realm.state) return;
    canvas.setPointerCapture(e.pointerId);
    const finger = { x: e.clientX, y: e.clientY, startX: e.clientX, startY: e.clientY }; fingers.set(e.pointerId, finger);
    if (fingers.size > 1) { if (mode === "line" && isLineStart) Realm.ghost.from = null; stop(); mode = fingers.size === 2 ? "zoom" : "rest"; return; }
    first = finger;
    if (!Realm.ghost) { wait(finger); return; }
    Main.moveGhost(finger.x, finger.y); mode = "place";
    if (!Realm.isLine(Realm.ghost.structure)) return;
    mode = "line"; isLineStart = !Realm.ghost.from; if (isLineStart) Realm.ghost.from = [Realm.ghost.x, Realm.ghost.y];
  }

  /** Two fingers hold the same two places of the map. */
  function zoom(finger, x, y) {
    const other = [...fingers.values()].find(f => f !== finger), gap = (a, b) => Math.max(20, Math.hypot(a - other.x, b - other.y));
    const midX = (finger.x + other.x) / 2, midY = (finger.y + other.y) / 2, factor = gap(x, y) / gap(finger.x, finger.y);
    MapView.pan(midX - (x + other.x) / 2, midY - (y + other.y) / 2); MapView.zoom(factor, (x + other.x) / 2, (y + other.y) / 2);
  }

  function move(e) {
    const finger = fingers.get(e.pointerId); if (!finger) return;
    const { clientX: x, clientY: y } = e;
    if (mode === "zoom") zoom(finger, x, y);
    if (mode === "wait" && Math.hypot(x - finger.startX, y - finger.startY) > STILL) { mode = isHeld() ? "box" : "move"; clearTimeout(timer); ring.hidden = true; finger.x = finger.startX; finger.y = finger.startY; }
    if (mode === "move") MapView.pan(finger.x - x, finger.y - y);
    finger.x = x; finger.y = y;
    if (mode === "box") Lasso.draw(finger);
    if ((mode === "place" || mode === "line") && Realm.ghost) Main.moveGhost(x, y);
  }

  function up(e) {
    const finger = fingers.get(e.pointerId), last = mode, held = isHeld(); if (!finger) return;
    fingers.delete(e.pointerId); mode = fingers.size ? "rest" : null;
    if (finger !== first || last === "zoom" || last === "rest") { stop(); return; }
    clearTimeout(timer); ring.hidden = true;
    if (last === "box") Lasso.end(finger, false);
    else if (last === "wait") held ? Main.direct(finger.x, finger.y) : tap(finger.x, finger.y);
    else if (last === "place" && Realm.ghost) Main.build(false);
    else if (last === "line" && Realm.ghost?.from && !(isLineStart && Realm.ghost.from[0] === Realm.ghost.x && Realm.ghost.from[1] === Realm.ghost.y)) Main.endWall(isLineStart);
  }
  function cancel(e) { fingers.delete(e.pointerId); mode = fingers.size ? "rest" : null; stop(); }

  /** With own people selected a tap on the ground, on an enemy or on something to gather is an order. All other things are selected. */
  function tap(x, y) {
    if (Realm.isAiming) { Main.march(x, y, false); return; }
    const thing = MapView.pick(x, y), units = Main.chosenUnits(), isFood = thing?.growth || thing?.structure === "FARM" && thing.owner === 0 && units.some(u => u.kind === "VILLAGER");
    const isEnemy = thing && thing.owner !== undefined && thing.structure !== "RUIN" && Realm.isEnemy(0, thing.owner), isLurker = [...Realm.selection].some(id => Realm.units.get(id)?.kind === "LURKER");
    if (units.length && (!thing || isFood || isEnemy) || isLurker && !thing) Main.direct(x, y); else Main.click(x, y, false);
  }

  // These listeners come before the ones of the mouse, and a finger never gets to them.
  for (const [name, act] of [["pointerdown", down], ["pointermove", move], ["pointerup", up], ["pointercancel", cancel]]) canvas.addEventListener(name, e => { if (e.pointerType !== "touch") return; e.stopImmediatePropagation(); act(e); }, { capture: true });

  /** A finger that holds still on an order shows its price, and it does not give the order. */
  const orders = document.getElementById("orders"); let pressedAt = 0;
  orders.addEventListener("pointerdown", e => { pressedAt = e.pointerType === "touch" ? performance.now() : 0; }, { capture: true });
  orders.addEventListener("click", e => { if (pressedAt && performance.now() - pressedAt > HOLD) { e.stopPropagation(); e.preventDefault(); } pressedAt = 0; }, { capture: true });
}
