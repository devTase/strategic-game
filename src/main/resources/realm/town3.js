"use strict";
/* The town in 3D. This small file is always there. It loads the other files only when the player wants the 3D view, and the 2D map goes on if something does not work. */
const Town3 = { stage: null };
{
  const PARTS = ["town3mason.js", "town3paint.js", "town3homes.js", "town3walls.js", "town3gate.js", "town3castle.js", "town3works.js", "town3great.js", "town3yards.js", "town3land.js", "town3auras.js", "town3show.js", "town3powers.js", "town3names.js", "town3throne.js", "town3camps.js", "town3tales.js", "town3story.js", "town3charms.js", "town3statues.js", "town3far.js", "town3toys.js", "town3shoals.js", "town3patrol.js", "town3things.js", "town3air.js", "town3beasts.js", "town3folk.js", "town3watch.js", "town3fleet.js", "town3outline.js", "town3lens.js", "town3signs.js", "town3marks.js", "town3stage.js"], KEY = "realm-town-view";
  /** A drag of this many pixels turns the camera by one radian, and a tilt is in degrees for each pixel. */
  const TURN = 260, TILT = .22;
  const flat = { ...MapView }, canvas = document.createElement("canvas"), loaded = new Set();
  let files = null, isWanted = read() === "deep", isStarting = false;
  canvas.id = "town3"; canvas.hidden = true; canvas.setAttribute("aria-hidden", "true"); MapView.canvas.before(canvas);

  function read() { return War3.remembered(KEY); }

  async function load() {
    await War3.ready();
    for (const name of PARTS) if (!loaded.has(name)) { await War3.script(name); loaded.add(name); }
    await Promise.all([Town3.loadPaint(), Town3.Beasts.load()]);
  }

  /** The functions of the map in 3D. All others stay the ones of the 2D map. */
  const deep = {
    start() { flat.start(); if (Town3.stage) { leave(); enter(); } },
    stretch(dx, dy) { flat.stretch(dx, dy); Town3.stage.stretch(dx, dy); },
    draw(now, seconds) { try { Town3.stage.draw(now, seconds); } catch (error) { fail(error); } },
    resize: () => flat.fit(),
    look: (x, y) => Town3.stage.lens.lookAt(x, y),
    pan: (dx, dy) => Town3.stage.lens.pan(dx, dy),
    slide: (dx, dy) => Town3.stage.lens.slide(dx, dy),
    zoom(by, sx = innerWidth / 2, sy = innerHeight / 2) { Town3.stage.lens.zoom(by, sx, sy); },
    pick: (sx, sy, accepts) => Town3.stage.pick(sx, sy, accepts),
    inBox: (...box) => Town3.stage.inBox(...box),
    toMap: (sx, sy) => Town3.stage.lens.toMap(sx, sy),
    toScreen: (x, y) => Town3.stage.lens.spot(x, y),
    mark: (x, y, kind) => Town3.stage.marks.add(x, y, kind)
  };

  async function enter() {
    if (Town3.stage || isStarting || !War3.isPossible) return; isStarting = true;
    try {
      await (files ??= load()); if (!isWanted) return;
      Town3.stage = new Town3.Stage(canvas, MapView.canvas); canvas.hidden = false; Object.assign(MapView, deep);
    } catch (error) { files = null; fail(error); } finally { isStarting = false; Panel.draw(); }
  }
  function leave() { const { stage } = Town3; if (!stage) return; Town3.stage = null; canvas.hidden = true; Object.assign(MapView, flat, { start }); stage.end(); }
  /** Something does not work, so the map is in 2D again. The player can try again. */
  function fail(error) { console.warn("The town is in 2D.", error); leave(); isWanted = false; Main.refuse("The 3D view does not work now"); Panel.draw(); }

  /** The 2D map starts first. The 3D view takes its place when it is ready. */
  function start() { flat.start(); if (isWanted) enter(); }
  MapView.start = start;

  function toggle() { isWanted = !isWanted; War3.remember(KEY, isWanted); if (isWanted) enter(); else leave(); Panel.draw(); }
  const button = after => War3.isPossible && h("button", { class: "deep", key: "deep", "aria-pressed": String(isWanted), "aria-busy": String(isStarting), title: isWanted ? "Turn the camera: hold the right button, then drag with the left one too" : null, onclick: () => { toggle(); after?.(); } }, "3D");

  // --- Both buttons together, the middle button or Option turn and tilt the camera

  const LEFT = 1, RIGHT = 2, BOTH = LEFT | RIGHT;
  let drag = null;
  const isMine = e => Town3.stage && e.target === MapView.canvas && (e.button === 1 || e.button === 0 && e.altKey);
  function take(e) { e.preventDefault(); e.stopImmediatePropagation(); }
  function hold(e, isBoth) { take(e); drag = { x: e.clientX, y: e.clientY, isBoth }; MapView.canvas.setPointerCapture(e.pointerId); MapView.canvas.classList.add("moving"); }
  /** The second button comes as a move. The order or the box of the first button ends there, so its release does nothing. */
  function join(e) {
    if (drag || !Town3.stage || e.target !== MapView.canvas || (e.buttons & BOTH) !== BOTH) return;
    MapView.canvas.dispatchEvent(new PointerEvent("pointercancel", { pointerId: e.pointerId })); hold(e, true);
  }
  /** With both buttons the camera turns. If only the right one stays down, it moves the map again. */
  function move(e) {
    join(e); if (!drag) return; take(e); const dx = e.clientX - drag.x, dy = e.clientY - drag.y; Object.assign(drag, { x: e.clientX, y: e.clientY });
    if (!Town3.stage) return; if (!drag.isBoth || (e.buttons & BOTH) === BOTH) Town3.stage.lens.spin(dx / TURN, dy * TILT); else if (e.buttons & RIGHT) MapView.pan(-dx, -dy);
  }
  addEventListener("pointerdown", e => { if (isMine(e)) hold(e, false); }, true);
  addEventListener("pointermove", move, true);
  for (const name of ["pointerup", "pointercancel"]) addEventListener(name, e => { if (!drag) return; take(e); drag = null; MapView.canvas.classList.remove("moving"); }, true);

  Object.defineProperties(Town3, Object.getOwnPropertyDescriptors({ button, fail }));
}
