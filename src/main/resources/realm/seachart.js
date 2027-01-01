"use strict";
/* The chart of the unknown sea: a tab in the window of the missions. The paper is in seapaper.js, and what stands beside it in seapanel.js. */
const Sea = { rules: null, isTab: false };
{
  const pic = (name, props) => Panel.picture(name, props), number = n => n.toLocaleString("en-US");
  /** What the player sees of a point where no ship was. */
  const SIGNS = { ISLAND: "An island", EVENT: "Something strange", FIND: "Something floats there", MONSTER: "Something large", CALM: "Calm water" };
  let marks = [], byId = new Map(), sheet = null, picked = null, ship = { left: -1, at: 0 }, where = "", centred = null;
  const seenAt = new Map(), now = () => Realm.state?.sea, markOf = id => byId.get(id);

  function receive(s, isStart) {
    const { sea } = s;
    if (isStart) reset(s.seaRules);
    if (sea?.marks) keep(sea.marks, isStart);
    SeaFight.receive(sea, isStart); SeaShow.receive(sea, isStart);
    if (!sea) { Sea.isTab = false; return; }
    if (sea.ship) { if (sea.ship.left !== ship.left) ship = { left: sea.ship.left, at: performance.now() }; board(s, sea.ship); }
    follow(sea.ship);
  }
  function reset(rules) { Sea.rules = rules; marks = []; byId = new Map(); seenAt.clear(); sheet = picked = null; where = ""; SeaPanel.reset(); }
  /** The sheet follows the ship, but the player can look at a different one while it waits. */
  function follow(own) {
    const place = own ? `${own.number} ${own.target} ${own.mark} ${own.phase}` : "home"; if (place === where) return;
    where = place; sheet = picked = null;
  }
  /** Keeps the points, and when the page saw each of them for the first time. */
  function keep(all, isStart) {
    const time = isStart || !marks.length ? -1e9 : performance.now(); for (const m of all) { const key = `${m.id}${m.isFound}`; if (!seenAt.has(key)) seenAt.set(key, time); }
    marks = all; byId = new Map(all.map(m => [m.id, m]));
  }
  /** All lists of the page show the squad of the ship as they show one on a mission. */
  function board(s, own) {
    const [id, count] = own.people; Realm.rules.missions.SEA ??= { label: "On the unknown sea" };
    Object.assign(s.squads[id - 1], { mission: "SEA", left: own.left, count, leader: own.heroes[0] ?? null, missing: 0 });
  }
  const has = hero => Boolean(now()?.ship?.heroes.includes(hero));

  async function act(...parts) { const isDone = await Main.order("sea", ...parts); if (isDone) Missions.draw(); return isDone; }
  function open() { Missions.open(null, true); }
  function pick(id) { picked = id; const colony = now().colonies.find(c => c.mark === id); SeaPanel.show(colony ? "COLONIES" : "SHIP", colony?.number); Missions.draw(); }

  // --- The window

  const seaOf = id => markOf(id)?.sea ?? 1, present = () => { const own = now().ship; return own ? seaOf(own.phase === "SAILING" ? own.target : own.mark) : nearest()?.sea ?? 1; };
  const shown = () => Math.min(now().seas, sheet ?? present()), labelOf = m => m.label ?? SIGNS[m.sign], waterLabel = sea => Sea.rules.waters[(sea - 1) % Sea.rules.waters.length][1];

  const tabs = () => h("div", { class: "tabs", role: "tablist", key: "tabs" }, [["Missions", false], ["Chart", true]].map(([label, is]) => (!is || now()) && h("button", { key: label, role: "tab", "aria-selected": String(Sea.isTab === is), onclick: () => Missions.turn(is) }, label, is && waits() && h("i", { title: "The ship waits for you" }))));
  /** The ship does not go on without the player. */
  const waits = () => now().ship?.phase === "WAITING" || now().ship?.phase === "FIGHTING";

  function pages() {
    const at = shown(), step = (by, label, sign) => h("button", { class: "turn", "aria-label": label, disabled: at + by < 1 || at + by > now().seas, onclick: () => { sheet = at + by; picked = null; Sound.play("select"); Missions.draw(); } }, sign);
    return h("div", { class: "sheets", key: "sheets" }, now().seas > 1 && step(-1, "The sea before", "‹"), h("h1", {}, waterLabel(at)), now().seas > 1 && step(1, "The next sea", "›"));
  }
  function draw() {
    if (SeaFight.isOn) return SeaFight.draw();
    return h("div", { key: "chart", class: "book chart" },
      h("header", {}, tabs(), pages(), h("span", { class: "purse" }, Realm.state.stock.map((amount, i) => [pic(`stuff:${i}`), number(amount)])), h("button", { class: "plain close", onclick: Missions.close }, "Close")),
      h("div", { class: "left", key: "left" }, h("div", { class: "paper", key: "paper" }, h("canvas", { id: "seachart", "aria-label": `Chart of ${waterLabel(shown())}` }), h("div", { class: "points" }, marks.filter(m => m.sea === shown()).map(point))), SeaPanel.strip()),
      SeaPanel.draw());
  }
  function point(m) {
    const [x, y] = SeaPaper.spot(m), way = wayTo(m.id), isHere = now().ship?.mark === m.id, label = labelOf(m);
    return h("button", { key: m.id, class: `point ${m.land && m.isFound ? "wide" : ""} ${way ? "near" : ""}`, place: `${x / SeaPaper.W * 100} ${y / SeaPaper.H * 100}`, "aria-label": label, "aria-pressed": String(target()?.id === m.id), title: [label, isHere ? "The ship is here" : way && clock(way[1])].filter(Boolean).join(". "), onclick: () => pick(m.id) });
  }

  const wayTo = id => now().ways.find(w => w[0] === id);
  /** The nearest new point, first of those ahead of the ship. */
  function nearest(sea) {
    const ahead = markOf(now().ship?.mark)?.lines ?? [], far = id => ahead.includes(id) ? 0 : 1;
    const near = now().ways.filter(([id]) => !markOf(id)?.isFound && (!sea || seaOf(id) === sea)).sort((a, b) => far(a[0]) - far(b[0]) || a[1] - b[1])[0];
    return near ? markOf(near[0]) : null;
  }
  /** The point that the player selected, or a new one on the sheet that he looks at. */
  const target = () => picked != null ? markOf(picked) ?? null : nearest(sheet) ?? nearest();

  function frame(time) {
    if (!Sea.isOpen) return;
    requestAnimationFrame(frame);
    if (SeaFight.isOn) { SeaFight.frame(time); return; }
    const canvas = document.getElementById("seachart"), s = now(); if (!canvas || !s) return;
    center(canvas);
    SeaPaper.paint(canvas, { sea: shown(), marks, near: new Set(s.ways.map(w => w[0])), colonies: new Map(s.colonies.map(c => [c.mark, coloured(c)])), ship: s.ship, progress: progress(time), seenAt }, time);
    for (const view of document.querySelectorAll(".seaview")) SeaPanel.paint(view, time);
  }
  /** On a small phone the sheet is wider than the screen: it moves to the point that matters, and then the finger moves it. */
  function center(canvas) {
    const m = target() ?? markOf(now().ship?.mark), place = `${shown()} ${m?.id}`; if (place === centred?.place && canvas === centred.canvas) return;
    centred = { place, canvas }; if (m?.sea === shown()) canvas.parentElement.scrollLeft = SeaPaper.spot(m)[0] / SeaPaper.W * canvas.clientWidth - canvas.parentElement.clientWidth / 2;
  }
  /** The engine moves the ship one time each second, and the page moves it all the time. */
  const progress = time => { const own = now().ship; return own?.length ? Brush.clamp(1 - (own.left - Math.min(10, (time - ship.at) / 100 * Realm.state.speed)) / own.length) : 0; };
  const coloured = c => ({ left: c.left, storm: c.storm, flag: c.flag, huts: Object.fromEntries(c.huts.map(x => [x.id, x.level])) });

  const waterOf = () => SeaPaper.waterOf(seaOf(now()?.ship?.mark));
  Object.assign(Sea, { receive, has, act, open, tabs, waits, draw, frame, pick, target, wayTo, markOf, labelOf, coloured, waterOf, progress, loot: yields => SeaPanel.loot(yields) });
  Object.defineProperty(Sea, "isOpen", { get: () => Missions.isOpen && Sea.isTab });
}
