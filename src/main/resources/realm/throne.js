"use strict";
/* The throne of the black tower: its panel, its power, the crown of the holder and the sounds. The pictures on the map are in gloom.js. */
const Throne = {};
{
  const pic = (name, props) => Panel.picture(name, props), rules = () => Realm.rules.throne, now = () => Realm.state?.throne;
  const boonOf = id => rules().boons.find(b => b.id === id), signOf = id => `sign:boon${id}`, nameOf = id => Realm.rules.names[id];
  const NOISE = { FIRE: "great", PACT: "roar", BLESSING: "prayer" };
  const isMine = () => now()?.holder === 0, isTower = site => site?.structure === "BLACK_TOWER", isPlace = site => isTower(site) || site?.structure === "RUIN";

  async function use() { const { boon } = now(); if (await Main.order("unleash")) Sound.play(NOISE[boon]); }
  async function choose(id) { if (await Main.order("boon", id)) Sound.play("select"); }

  // --- The panel of the tower

  const town = (id, ...more) => h("p", { class: "ruler" }, Persona.badge(id), h("b", {}, nameOf(id)), ...more);
  function longest(throne) {
    const best = throne.best.filter(([id, ticks]) => id !== throne.holder || ticks > throne.held);
    return best.length > 0 && h("ul", { class: "reigns", title: "Longest time on the throne" }, best.map(([id, ticks]) => h("li", { key: id }, Persona.badge(id), clock(ticks))));
  }
  /** Who stands at the tower now. Without somebody there it tells what is necessary. */
  function siege(throne) {
    if (throne.taker >= 0) return [h("p", { class: throne.taker === 0 ? "gain" : "warn" }, throne.isContested ? "Enemies fight at the tower" : throne.taker === 0 ? "You take the throne" : `${nameOf(throne.taker)} takes the throne`), Panel.meter(throne.seconds / rules().seconds, true)];
    if (throne.isContested) return h("p", { class: "warn" }, "Enemies fight at the tower");
    if (isMine()) return h("p", {}, "Leave soldiers here to keep it");
    if (!throne.canTake) return h("p", { class: "warn" }, `Your town needs level ${rules().safe} to take the throne`);
    return h("p", {}, throne.hasBoss ? `Defeat Old Gnash and his demons, then hold the tower for ${rules().seconds} seconds` : throne.holder < 0 ? `Defeat the demons and hold the tower for ${rules().seconds} seconds` : `Defeat its guards and hold the tower for ${rules().seconds} seconds`);
  }
  /** The bonus now, or its way from the first moment to the limit while nobody has it. */
  const grown = (throne, i, value, unit) => throne.holder < 0 ? `+${rules().least[i]} to ${rules().most[i]}${unit}` : `+${value}${unit}`;
  const gains = throne => h("ul", { class: "boost" }, h("li", { title: "More work and harder hits" }, pic("sign:attack"), grown(throne, 0, throne.bonus, "%")), h("li", { title: "Gold for each second" }, pic("stuff:2"), grown(throne, 1, throne.gold, "/s")), throne.holder >= 0 && h("li", { title: "How far the bonus has grown" }, pic("sign:levels"), `${throne.step}/${rules().steps}`),
    throne.prize != null && h("li", { title: throne.prizes % 3 === 2 ? "The next gems and a chest" : "The next gems" }, pic(throne.prizes % 3 === 2 ? "sign:chest" : "sign:gem"), clock(throne.prize)));
  function power(throne) {
    if (throne.holder < 0) return h("p", { class: "boons" }, rules().boons.map(b => h("span", { key: b.id, title: `${b.label}: ${b.effect}` }, pic(signOf(b.id)), h("em", {}, b.label))));
    const boon = throne.boon && boonOf(throne.boon); if (!boon) return isMine() && h("p", { class: "gain" }, "Choose a power of the tower");
    return h("p", { class: "boons" }, h("span", { title: boon.effect }, pic(signOf(boon.id)), boon.label), throne.called > 0 && h("b", {}, clock(throne.called)), throne.blessed > 0 && h("b", {}, clock(throne.blessed)));
  }
  function panel(box, site) {
    const throne = now();
    if (!isTower(site) || !throne) { patch(box, pic(`site:${site.structure}`, { class: "face" }), h("div", { class: "facts" }, h("h2", {}, Realm.rules.structures[site.structure].label))); return; }
    patch(box, pic("site:BLACK_TOWER", { class: "face" }), h("div", { class: "facts tower", key: "tower" }, h("h2", {}, "The Black Tower"), throne.holder < 0 ? h("p", {}, "The demons hold it") : town(throne.holder, h("span", {}, clock(throne.held))), longest(throne)),
      h("div", { class: "facts wide tower", key: "wide" }, gains(throne), power(throne), siege(throne)));
  }
  /** The powers to choose from, or the one that the town has. */
  function orders(put) {
    const throne = now(); if (!isMine() || !isTower(Realm.sites.get([...Realm.selection][0]))) return;
    if (!throne.boon) { rules().boons.forEach((b, i) => put(i, { picture: signOf(b.id), label: b.label, text: `${b.effect}. You keep this power for as long as you have the throne`, act: () => choose(b.id) })); return; }
    const boon = boonOf(throne.boon); put(0, { picture: signOf(boon.id), label: boon.label, text: boon.effect, isWaiting: throne.wait > 0, mark: throne.wait ? Math.ceil(throne.wait / 10) : null, act: use });
  }

  // --- The button above the map: the way to the tower, and the time on the throne

  function select() { const { site, place: [x, y] } = now(); Main.choose([site]); MapView.look(x - 5, y - 5); }
  function button() {
    const throne = now(), box = document.getElementById("throne"); box.hidden = !throne || Boolean(Realm.state.lords[0][2]); if (box.hidden) return;
    if (!isMine()) { box.className = "far"; patch(box, h("button", { key: "far", title: `The Black Tower. ${throne.holder < 0 ? "Demons hold it" : `${nameOf(throne.holder)} is on its throne`}`, onclick: select }, pic(throne.holder < 0 ? "sign:throne" : "sign:CROWN"), throne.holder >= 0 && Persona.badge(throne.holder))); return; }
    const boon = throne.boon && boonOf(throne.boon), isLate = throne.taker > 0;
    box.className = isLate ? "late" : ""; patch(box, h("button", { key: "place", title: "Your throne. Show the tower", onclick: select }, pic("sign:CROWN"), h("b", {}, isLate ? `${throne.seconds}/${rules().seconds}` : clock(throne.held))),
      boon ? h("button", { key: boon.id, class: throne.wait ? "resting" : "", title: `${boon.label}: ${boon.effect}`, onclick: use }, pic(signOf(boon.id)), throne.wait > 0 && h("small", {}, clock(throne.wait))) : h("button", { key: "choose", onclick: select }, h("b", {}, "Choose a power")));
  }

  // --- What the other parts of the page ask

  /** The crown beside the name of the holder. */
  const crown = id => now()?.holder === id && h("em", { class: "crown", title: `On the throne for ${clock(now().held)}` }, pic("sign:CROWN"));
  /** True if the camera looks at the village of the demons. */
  function isNear() {
    const throne = now(); if (!throne || throne.holder >= 0) return false;
    const [x, y] = MapView.toScreen(...throne.place), { clientWidth: w, clientHeight: tall } = MapView.canvas; return x > w * .1 && x < w * .9 && y > 0 && y < tall * 1.1;
  }

  let last = null;
  function receive(s, isStart) {
    const throne = s.throne, state = throne && { holder: throne.holder, taker: throne.taker };
    if (!isStart && last && state) {
      if (state.holder !== last.holder) Sound.play(state.holder === 0 ? "throne" : last.holder === 0 ? "defeat" : "horn");
      else if (state.taker !== last.taker && state.taker >= 0) Sound.play(state.taker === 0 ? "drums" : last.holder === 0 ? "alarm" : "warn");
    }
    last = state;
  }

  const V = Voices, { row, brass } = Sound.parts;
  Object.assign(Sound.SOUNDS, {
    throne: (c, o, t) => { V.growl(c, o, t, { f: 46, len: 1.6, level: .22 }); V.bell(c, o, t + .1, { f: 196, len: 3, level: .16 }); brass(c, o, t + .5, [[[50, 57], .3], [[53, 57, 62], .3], [[57, 62, 65, 69], 1.1]]); V.drum(c, o, t + .5, .3); V.drum(c, o, t + 1.1, .34); row(c, o, t + 1.2, [74, 77, 81, 86], .1, .08, 1.4); },
    drums: (c, o, t) => { [0, .3, .45, .75, 1.05, 1.2].forEach((x, i) => V.drum(c, o, t + x, i % 3 ? .22 : .34, i % 3 ? 90 : 60)); V.horn(c, o, t + .1, 45, .09, .9); }
  });

  // --- The signs, 32 x 32

  const { poly, oval, stroke } = Pictures.pen, pen = Pictures.pen, S = Pictures.SIGNS;
  Object.assign(S, {
    throne() { poly([[11, 30], [12, 13], [9, 11], [9, 5], [12.4, 8], [14, 3], [16, 7.6], [18, 3], [19.6, 8], [23, 5], [23, 11], [20, 13], [21, 30]], "#6b6470"); poly([[17, 6], [18, 3], [19.6, 8], [23, 5], [23, 11], [20, 13], [21, 30], [17, 30]], "#46414c"); poly([[4, 30], [5, 19], [8, 14], [11, 19], [11, 30]], "#5a545f"); poly([[21, 30], [21, 21], [24, 16], [27, 21], [28, 30]], "#3c3841"); for (const [x, y] of [[14.4, 15], [18, 15]]) poly([[x - 1.5, y - 2], [x + 1.5, y], [x, y + 2.4]], "#ffb23a"); poly([[13, 30], [13, 25], [16, 21], [19, 25], [19, 30]], "#ff8a2a"); oval(16, 4, 3, 3, "#7fe04a"); },
    boonFIRE() { for (const [x, y, k] of [[9, 20, .8], [22, 25, 1], [18, 11, .66]]) { poly([[x - 4 * k, y - 2 * k], [x + 11 * k, y - 20 * k], [x + 4 * k, y + 3 * k]], "#d8521e"); poly([[x - 2 * k, y - 2 * k], [x + 7 * k, y - 13 * k], [x + 3 * k, y + 2 * k]], "#ffb63a"); oval(x, y, 5 * k, 5 * k, "#ff8a2a"); oval(x, y, 2.8 * k, 2.8 * k, "#fff0b8"); } },
    boonPACT() { poly([[9, 13], [3, 9], [2, 1], [7, 7], [13, 8]], "#d9cba4"); poly([[23, 13], [29, 9], [30, 1], [25, 7], [19, 8]], "#d9cba4"); poly([[7, 12], [12, 6], [20, 6], [25, 12], [24, 22], [16, 30], [8, 22]], "#8a3a34"); poly([[16, 6], [20, 6], [25, 12], [24, 22], [16, 30]], "#642628"); poly([[9, 13], [15, 16], [11, 18.6]], "#ffd27a"); poly([[23, 13], [17, 16], [21, 18.6]], "#ffd27a"); poly([[10, 21], [22, 21], [16, 27]], "#1d0d10"); for (const x of [11.6, 15, 18.4]) poly([[x, 21], [x + 2.4, 21], [x + 1.2, 24.6]], "#efe4bc"); },
    boonBLESSING() { oval(16, 17, 14, 14, "rgb(140 224 92 / .22)"); stroke([[16, 30], [16, 9]], "#c3cad0", 4.6); stroke([[16, 28], [16, 9]], "#f2f5f7", 1.6); stroke([[9, 22], [23, 22]], "#8a6a2c", 3); poly([[13, 10], [16, 1], [19, 10]], "#eef2f5"); for (const [x, y, k] of [[6, 14, 1], [26, 14, 1], [8, 5, .7], [24, 5, .7]]) { pen.g.save(); pen.g.translate(x, y); pen.g.scale(k, k); poly([[-3, 4], [-3.4, 0], [0, -6], [3.4, 0], [3, 4]], "#5da83a"); poly([[-1.4, 4], [-1.6, 1], [0, -2], [1.6, 1], [1.4, 4]], "#d6ffb0"); pen.g.restore(); } }
  });

  Object.assign(Throne, { select, panel, orders, button, crown, isNear, isPlace, receive });
}
