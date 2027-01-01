"use strict";
/* The news from the unknown sea: a short show for each large moment, over the map or over the chart. */
const SeaShow = {};
{
  const box = document.getElementById("seashow"), $ = id => document.getElementById(id), pic = (name, props) => Panel.picture(name, props), TIME = 6500;
  const isle = r => `sign:seaisle${r.subject}`, face = r => `talker:${r.subject}`, beast = r => `sign:seabeast${r.subject}`, thing = r => `sign:sea${r.subject}`;
  /** The picture, the words above the name, the colour, and the sound. The large ones also come above the chart. */
  const KINDS = {
    EVENT: [thing, "The ship waits for your answer", "RARE", "seabell"], FIND: [thing, "Something in the water", "RARE", "seafind"], CALM: [() => "sign:seachart", "The unknown sea", "RARE", "seabell"], PLACE: [isle, "Your people explored", "RARE", "seafind"],
    ISLAND: [isle, "New island", "EPIC", "seaisland", true], TREASURE: [r => isIsle(r) ? isle(r) : thing(r), "Treasure", "LEGENDARY", "seatreasure", true], TRIBE: [face, "New people", "LEGENDARY", "seatribe", true], MONSTER: [beast, "In the way of your ship", "EPIC", "roar"],
    WIN: [beast, "Monster defeated", "LEGENDARY", "seawon", true], LOSS: [beast, "The ship turns for home", "COMMON", "defeat", true], DIVE: [beast, "It got away", "RARE", "seadive", true], TRADE: [face, "First trade", "EPIC", "seatrade", true],
    FRIEND: [face, "New friends", "LEGENDARY", "seatribe", true], FAMILY: [face, "Family", "LEGENDARY", "seatribe", true], SEA: [() => "sign:seachart", "A new sea", "LEGENDARY", "seanew", true], COLONY: [isle, "New colony", "LEGENDARY", "seacolony", true]
  };
  const isIsle = r => Isles.KINDS.includes(r.subject), pictureOf = r => KINDS[r.type]?.[0](r);
  let last = 0, waiting = [], shown = null, shownAt = null, trades = new Map();

  function receive(s, isStart) {
    if (isStart || !s) { last = Math.max(0, ...(s?.reports ?? []).map(r => r.number)); waiting = []; trades = tradesOf(s); hide(); return; }
    for (const r of s.reports) if (r.number > last) { last = r.number; hear(r); }
    trades = tradesOf(s);
    // The chart itself tells the small things.
    if (Sea.isOpen) { waiting = waiting.filter(isLarge); if (shownAt != null && !isLarge(shown)) hide(); }
    if (shownAt != null && performance.now() - shownAt > (waiting.length ? TIME * .6 : TIME)) hide();
    if (shownAt == null && waiting.length && !isBusy()) show(waiting.shift());
  }
  const isLarge = r => Boolean(KINDS[r.type][4]);
  const tradesOf = s => new Map((s?.tribes ?? []).map(t => [t.id, t.trades]));
  /** Other shows, dialogues of a chapter and battles come first. */
  const isBusy = () => Story.isBusy || Jubilee.isBusy || SeaFight.isOn && Sea.isOpen || !$("prize").hidden || !$("battle").hidden || !$("conquest").hidden || !$("chapter").hidden;
  function hear(r) {
    const kind = KINDS[r.type]; if (!kind || r.type === "TRADE" && trades.get(r.subject) > 0) return;
    const isFight = ["WIN", "LOSS", "DIVE"].includes(r.type);
    if (!Sea.isOpen || isLarge(r) && !isFight) { waiting.push(r); return; }
    if (!isFight) Sound.play(r.type === "EVENT" ? r.yields.length ? "seafind" : "select" : kind[3]);
  }
  function hide() { shownAt = null; box.hidden = true; }
  function show(r) {
    const [picture, words, rank, sound] = KINDS[r.type]; shown = r; shownAt = performance.now(); box.hidden = false;
    const isTold = ["TRIBE", "TRADE", "FRIEND"].includes(r.type);
    patch(box, h("button", { key: r.number, class: `find ${rank} ${r.type === "LOSS" ? "lost" : ""}`, onclick: () => { hide(); if (!Sea.isOpen) Sea.open(); } }, h("span", { class: "rays" }), pic(picture(r)),
      h("span", { class: "words" }, h("small", {}, words), h("b", {}, r.title), r.text && h("span", {}, isTold ? `“${r.text}”` : r.text), r.yields.length > 0 && Sea.loot(r.yields))));
    Sound.play(sound);
  }

  // Islands and monsters as small pictures for the lists and the shows.
  const small = (k, low, paint) => () => { const kept = Brush.on(Pictures.pen.g); Brush.g.save(); Brush.g.translate(16, low); Brush.g.scale(k, k); paint(); Brush.g.restore(); Brush.on(kept); };
  for (const id of Isles.KINDS) Pictures.SIGNS[`seaisle${id}`] = small(.14, 21, () => Isles.draw(id, 900));
  for (const id of Leviathans.KINDS) Pictures.SIGNS[`seabeast${id}`] = small(id === "DIMLIGHT" ? .074 : .088, 22, () => Leviathans.draw(id, { isSmall: true }, 900));

  Object.assign(SeaShow, { receive, pictureOf, KINDS });
}
