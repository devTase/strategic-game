"use strict";
/* The story: who speaks, the mission at the top, the tab in the window of the saga, and the show at the end of a chapter. */
const Story = { isTab: false, isBusy: false };
{
  const $ = id => document.getElementById(id), pic = (name, props) => Panel.picture(name, props);
  /** Milliseconds for one line, the same if somebody else waits to speak, and the time before the show, so that everybody sees how the boss goes away. */
  const LINE_TIME = 12000, SHORT_TIME = 5000, SHOW_AFTER = 1500;
  /** The talk that comes next, its line, and how long somebody could read it. */
  let at = 0, line = 0, spent = 0, last = 0, seen = 0, ended = null, endedAt = 0, picked = null;

  const rules = () => Realm.rules.story, now = () => Realm.state.story, chapters = () => rules().chapters;
  const linesOf = ([chapter, moment]) => chapters()[chapter].lines[moment], nameOf = kind => Realm.rules.kinds[kind].label.split(",")[0];
  const isFoe = kind => kind.startsWith("WAX_") || chapters().some(c => c.boss === kind);

  // --- The dialogue

  function receive(s, isStart) {
    const time = performance.now(), gone = Math.min(1000, time - last); last = time;
    StoryLand.receive(s, isStart);
    if (isStart) { at = s.story.heard; line = 0; spent = 0; seen = s.story.chapter; ended = null; picked = null; hide(); return; }
    if (s.story.chapter > seen) endChapter(s.story, time);
    Story.isBusy = ended != null || Show.isOpen || Jubilee.isBusy;
    if (!isFree()) { hide(); return; }
    if (ended != null) { hide(); if (time - endedAt > SHOW_AFTER) Show.open(ended); return; }
    const talk = s.story.talks[at]; if (!talk) { hide(); return; }
    if ($("story").hidden) { $("story").hidden = false; speak(talk); }
    if (s.speed) spent += gone;
    if (spent > (at + 1 < s.story.talks.length ? SHORT_TIME : LINE_TIME)) next();
  }
  /** The show waits for some moments. All that somebody said before the fall of the boss is too old now. */
  function endChapter({ chapter, talks }, time) {
    ended = seen; endedAt = time; seen = chapter;
    at = Math.max(at, talks.findIndex(([c, moment]) => c === ended && moment === "FALL")); line = 0; spent = 0;
  }
  /** Nobody speaks over a window, a menu or a battle. */
  const isFree = () => !Books.all.some(b => b.isOpen) && !Panel.isMenuOpen && $("menu").hidden && !document.hidden;
  function hide() { $("story").hidden = true; }

  function speak(talk) {
    const lines = linesOf(talk), [who, text] = lines[line]; spent = 0;
    if (talk[1] === "BOSS" && !line) Sound.play("roar");
    Sound.play(`voice${who}`);
    patch($("story"), h("button", { key: `${at} ${line}`, class: `says ${who}`, onclick: next }, pic(`talker:${who}`),
      h("span", { class: "words" }, h("b", {}, rules().speakers[who]), h("span", { class: "text" }, Words.say(text).split(" ").flatMap((word, i) => [h("i", { fill: `${i * 45}ms` }, Words.keep(word)), " "]))),
      lines.length > 1 && h("span", { class: "dots", "aria-label": `${line + 1} of ${lines.length}` }, lines.map((_, i) => h("i", { class: i === line ? "on" : null })))),
      h("button", { key: "skip", class: "skip", title: "Skip. You can read it again in the saga", "aria-label": "Skip the dialogue", onclick: finish }, "×"));
  }
  function next() {
    const talk = now().talks[at]; if (!talk) return;
    if (++line < linesOf(talk).length) speak(talk); else finish();
  }
  function finish() { at++; line = 0; spent = 0; hide(); Main.order("listen", at); }

  // --- The end of a chapter

  const Show = {
    isOpen: false,
    open(chapter) { Books.close(); ended = null; Show.isOpen = Story.isBusy = true; $("chapter").hidden = false; passFirstLine(chapter); Show.draw(chapter); Sound.play("chapter"); $("chapter").querySelector(".main").focus(); },
    close() { if (!Show.isOpen) return; Show.isOpen = Story.isBusy = false; $("chapter").hidden = true; },
    draw(i) {
      const c = chapters()[i], [who, text] = c.lines.FALL[0];
      patch($("chapter"), h("div", { class: "end", key: i }, h("div", { class: "embers", "aria-hidden": "true" }, Array.from({ length: 26 }, (_, n) => h("i", { fill: `${n * 137 % 100}%`, ink: `${-(n * 0.43 % 6).toFixed(2)}s` }))),
        h("ol", { class: "candles", "aria-label": `${i + 1} of ${chapters().length} chapters` }, chapters().map((_, n) => h("li", { class: n === i ? "new" : null }, pic(n <= i ? "sign:candle" : "sign:candle0")))),
        h("div", { class: "podium" }, h("span", { class: "beams" }), pic(`foe:${c.boss}`)), h("p", { class: "soft" }, `Chapter ${i + 1} complete`), h("h1", {}, c.title),
        h("blockquote", {}, pic(`talker:${who}`), h("p", {}, `“${text}”`)), prizes(c, true), h("button", { class: "main", onclick: Show.close }, "Continue")));
    }
  };

  /** The show has the first line of the fall, so the dialogue goes on with the second one. */
  function passFirstLine(chapter) {
    if (chapters()[chapter].lines.FALL.length > 1) line = 1; else { at++; Main.order("listen", at); }
  }

  const RANKS = { RARE: "Rare", EPIC: "Epic", LEGENDARY: "Legendary" };
  /** The picture and the name of a hero or an animal that comes, or null. */
  function friendOf({ hero, beast }, isLarge) {
    if (hero) { const { label, title } = Realm.rules.heroes[hero]; return [`hero:${hero}`, `${label} ${title}`]; }
    if (beast) { const { kind, names } = Realm.rules.beasts[beast]; return [`pet:${kind}:${isLarge ? 0 : 1}`, names[0]]; }
    return null;
  }
  /** What the boss of a chapter gives. A friend is the largest prize. */
  function prizes(c, isLarge) {
    const { chests, royals, gear } = c.bounty, friend = friendOf(c.bounty, isLarge);
    const one = (picture, label, text) => h("li", { title: label }, pic(picture), h("b", {}, text));
    return h("ul", { class: "prizes", "aria-label": "Prizes" }, friend && h("li", { class: "friend" }, pic(friend[0]), h("b", {}, friend[1], isLarge && h("small", {}, "joins you"))), one("sign:gem", "Gems", `+${c.gems}`), chests > 0 && one("sign:chest", "Chest", chests > 1 && `×${chests}`), royals > 0 && one("sign:royal", "Royal chest", royals > 1 && `×${royals}`), gear && one("sign:armour", `${RANKS[gear]} thing for a hero`, RANKS[gear]));
  }

  // --- The mission at the top

  function progress({ done, amount, unit }) {
    const two = n => `${Math.floor(n / 60)}:${String(n % 60).padStart(2, "0")}`;
    return unit === "seconds" ? `${two(done)}/${two(amount)}` : unit === "percent" ? `${done}%` : amount > 1 && `${done}/${amount}`;
  }
  /** A click goes to the place, or to the story if the mission has none. */
  function goal(step) {
    if (step.place === undefined) return [step.label, step.amount > 1 && h("b", {}, `${step.done}/${step.amount}`)];
    return h("button", { class: "quest", key: "story", onclick: () => step.place ? look(step.place) : open() }, pic("sign:story"), h("span", {}, step.label), progress(step) && h("b", {}, progress(step)));
  }
  function look([x, y]) { MapView.look(x, y); MapView.mark(x, y, "move"); Sound.play("select"); }
  /** The flame on the small map. */
  const place = () => now().step?.place ?? null;

  function card(unit) {
    const c = chapters().find(c => c.boss === unit.kind); if (!c) return null;
    return [pic(`unit:${unit.kind}`, { class: "face" }), h("div", { class: "lair" }, h("h2", {}, Realm.rules.kinds[unit.kind].label), h("div", { class: "life" }, Panel.meter(unit.hp / unit.maxHp), h("p", {}, `${unit.hp}/${unit.maxHp}`)), h("p", {}, `Bring ${c.army} soldiers or more`), prizes(c))];
  }

  // --- The tab in the window of the saga

  function open() { Story.isTab = true; Jubilee.isTab = false; Saga.open(); }
  const tabs = () => h("div", { class: "tabs", role: "tablist" }, ["Saga", "Story", "Event"].map((label, i) => h("button", { key: label, role: "tab", "aria-selected": String(i === (Jubilee.isTab ? 2 : Story.isTab ? 1 : 0)), onclick: () => { Story.isTab = i === 1; Jubilee.isTab = i === 2; Saga.draw(); if (i === 2) Jubilee.center(); } }, label, i === 2 && Jubilee.waiting() > 0 && h("b", {}, Jubilee.waiting()))));

  function page() {
    const present = Math.min(now().chapter, chapters().length - 1), i = Math.min(picked ?? present, present);
    return h("div", { class: "book road story", key: "story" }, h("header", {}, h("h1", {}, "The Last Flame"), tabs(), h("button", { class: "plain close", onclick: Saga.close }, "Close")),
      h("div", { class: "both" }, h("ol", { class: "chapters", "aria-label": "Chapters" }, chapters().map((c, n) => h("li", { key: n }, h("button", { disabled: n > present, "aria-current": n === i ? "true" : null, onclick: () => { picked = n; Saga.draw(); } }, pic(n < now().chapter ? "sign:candle" : "sign:candle0"), h("span", {}, h("small", {}, `Chapter ${n + 1}`), n <= present && h("b", {}, c.title)))))),
        h("section", { key: i, class: "chapter" }, h("h2", {}, chapters()[i].title), missions(i), words(i))));
  }
  function missions(i) {
    const c = chapters()[i], isOver = i < now().chapter, act = isOver ? c.acts.length + 1 : now().act, { step } = now();
    const row = (label, n, prize) => h("li", { key: n, class: n < act ? "done" : n === act ? "now" : "far" }, h("span", { class: "state", "aria-label": n < act ? "Complete" : null }, n < act ? "✓" : n + 1), n === act && step?.place ? h("button", { onclick: () => { Saga.close(); look(step.place); } }, label) : h("span", {}, label), n === act && progress(step) && h("em", {}, progress(step)), prize);
    return h("ol", { class: "missions" }, c.acts.map((label, n) => row(label, n, h("span", { class: "gems" }, pic("sign:gem"), rules().gems))), row(c.finale, c.acts.length, prizes(c)));
  }
  /** All that somebody said, to read it again. */
  function words(i) {
    const all = now().talks.slice(0, Math.max(now().heard, at)).filter(([c]) => c === i).flatMap(linesOf);
    return h("ul", { class: "said", "aria-label": "Dialogues" }, all.map(([who, text], n) => h("li", { key: n, class: who === all[n - 1]?.[0] ? "again" : null }, pic(`talker:${who}`), h("p", {}, h("b", {}, rules().speakers[who]), text))));
  }

  const { poly, oval, stroke } = Pictures.pen, candle = () => { oval(16, 28, 9, 3, "#6b4a24"); poly([[11, 12], [21, 12], [22, 27], [10, 27]], "#efe2b8"); poly([[17, 12], [21, 12], [22, 27], [18, 27]], "#c9b57e"); oval(16, 12, 5, 1.8, "#fff8de"); stroke([[12, 13], [12, 18]], "#fff8de", 2); stroke([[16, 12], [16, 9]], "#3a2a1c", 1.4); };
  Object.assign(Pictures.SIGNS, {
    story() { oval(16, 17, 14, 14, "rgb(255 150 40 / .22)"); poly([[7, 20], [9, 12], [13, 14], [15, 2], [21, 10], [23, 8], [25, 19], [22, 27], [16, 30], [10, 27]], "#ff8a1e"); poly([[11, 21], [13, 16], [16, 10], [20, 16], [21, 22], [16, 28]], "#ffc44a"); poly([[14, 23], [16, 17], [18, 23], [16, 27]], "#fff6d0"); },
    candle0() { candle(); }, candle() { candle(); oval(16, 6, 7, 7, "rgb(255 190 80 / .35)"); poly([[13, 8], [16, 0], [19, 8], [16, 11]], "#ff9a2e"); poly([[14.6, 8], [16, 3.6], [17.4, 8], [16, 10]], "#fff0b0"); }
  });
  Books.all.push(Show);
  Object.assign(Story, { receive, goal, place, card, isFoe, open, tabs, page, Show });
}
