"use strict";
/* The language of the page. The game and the page write English, and this file gives the text that the player reads.
   A key of a translation can have # for a number and {} for a name or a different text. They come in the same order, or with their number: {1} {0}. */
const Words = {
  /** "pt" or "en". Only a new load of the page changes it, because pictures on the map have text too. */
  language: localStorage.getItem("language") ?? "pt",
  /** Texts without a translation, for a check. The page shows them in English. */
  missing: new Set(),
};

{
  /** An invisible sign around a text that nobody translates, such as the name that the player typed. */
  const KEEP = "\u2060", KEPT = /\u2060([^\u2060]*)\u2060/g, NUMBER = /\d+(?:[.,:]\d+)*/g;
  const MOST = 4000, exact = new Map(), low = new Map(), patterns = [], known = new Map();
  let isSorted = false;

  const hasLetters = text => /\p{L}{2}/u.test(text), lowerFirst = text => text[0].toLowerCase() + text.slice(1);
  /** 12,340 and 0.5 are 12 340 and 0,5. A time such as 3:05 stays. */
  const number = text => text.replace(/(\d),(?=\d{3}(?!\d))/g, "$1\u00a0").replace(/(\d)\.(?=\d)/g, "$1,");
  const literal = text => text.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");

  function pattern(key, text) {
    const parts = key.split(/(\{\}|#)/), fixed = parts.filter(p => p !== "{}" && p !== "#");
    patterns.push({ text, kinds: parts.filter(p => p === "{}" || p === "#"), size: fixed.join("").length, mark: fixed.reduce((a, b) => b.length > a.length ? b : a, ""),
      test: new RegExp(`^${parts.map(p => p === "{}" ? "(.+?)" : p === "#" ? "(\\d+(?:[.,:]\\d+)*)" : literal(p)).join("")}$`, "su") });
  }
  function learn(key, text) {
    if (key.includes("{}")) { pattern(key, text); return; }
    if (!exact.has(key)) exact.set(key, text);
    if (!low.has(key.toLowerCase())) low.set(key.toLowerCase(), text);
  }
  function add(list) {
    for (const [key, text] of Object.entries(list)) {
      learn(key, text);
      // "Mossback, the Stone Giant" is only "Mossback" on the map.
      const [name, rest, more] = key.split(", "), mine = text.split(", ");
      if (rest?.startsWith("the ") && !more && mine.length === 2 && !/[.:!?]/.test(key)) learn(name, mine[0]);
    }
    isSorted = false; known.clear();
  }

  function fill(text, words, numbers) {
    let w = 0, n = 0;
    return text.replace(/\{(\d?)\}|#(\d?)/gu, (sign, word, digit, at) => {
      if (sign[0] === "#") return number(numbers[digit || n++]);
      const mine = words[word || w++];
      // "Hilda, a Pastora, junta-se a ti": a name with a comma needs a second one.
      return /^[^,]+, (?:[oa]s? )?\p{Lu}[^,]*$/u.test(mine) && /^ \p{L}/u.test(text.slice(at + sign.length)) ? mine + "," : mine;
    });
  }

  function whole(text) {
    const numbers = text.match(NUMBER) ?? [], key = text.replace(NUMBER, "#"), same = exact.get(text) ?? exact.get(key);
    if (same !== undefined) return fill(same, [], numbers);
    const near = low.get(key.toLowerCase()); if (near === undefined) return null;
    return fill(text === text.toLowerCase() ? near.toLowerCase() : text[0] === text[0].toLowerCase() ? lowerFirst(near) : near, [], numbers);
  }
  /** A part that can stay as it is: a name, or a number. */
  const isName = text => text.split(" ").every(word => !/^\p{Ll}/u.test(word));
  function byPattern(text) {
    if (!isSorted) { patterns.sort((a, b) => b.size - a.size); isSorted = true; }
    for (const p of patterns) {
      if (!text.includes(p.mark)) continue;
      const found = p.test.exec(text)?.slice(1);
      // A name has no sentence in it.
      if (!found || found.some((part, i) => p.kinds[i] === "{}" && /[.!?:] /.test(part))) continue;
const words = found.filter((_, i) => p.kinds[i] === "{}"), mine = words.map(find);
      if (words.some((word, i) => mine[i] === null && !isName(word))) continue;
      return fill(p.text, mine.map((word, i) => word ?? words[i]), found.filter((_, i) => p.kinds[i] === "#"));
    }
    return null;
  }
  /** A text with signs around it, such as "+12 food:". */
  function inSigns(text, search) {
    const [, before, core, after] = /^([^\p{L}]*)(.*?)([^\p{L}]*)$/su.exec(text), mine = before || after ? search(core) : null;
    return mine === null ? null : number(before) + mine + number(after);
  }
  /** Parts that stand one after the other: sentences, or a list. */
  function byParts(text) {
    for (const [cut, join, isList] of [[/(?<=[.!?]) (?=\S)/, " "], [/ · /, " · "], [/: (?=\S)/, ": "], [/, /, ", ", true], [/ and /, " e ", true]]) {
      const parts = text.split(cut); if (parts.length < 2) continue;
      const mine = parts.map(find), left = parts.filter((_, i) => mine[i] === null);
      // A sentence that is half in Portuguese is worse than one in English, so a list can keep only names.
      if (left.length === parts.length || isList && !left.every(isName)) continue;
      left.forEach(miss); return mine.map((part, i) => part ?? parts[i]).join(join);
    }
    return inSigns(text, find);
  }

  function find(text) {
    if (!hasLetters(text)) return whole(text) ?? number(text);
    return whole(text) ?? inSigns(text, whole) ?? byPattern(text) ?? byParts(text);
  }
  /** A part of a text. Names stay the same, so a part without a translation is not always a fault. */
  const inner = text => { const mine = find(text); if (mine === null) miss(text); return mine ?? text; };

  function miss(text) { if (hasLetters(text) && Words.missing.size < MOST) Words.missing.add(text); }

  function translate(text) {
    const names = []; text = text.replace(KEPT, (_, name) => `\uE000${String.fromCharCode(0xE100 + names.push(name) - 1)}`);
    const [, before, core, after] = /^(\s*)(.*?)(\s*)$/s.exec(text); if (!core) return text;
    return (before + inner(core) + after).replace(/\uE000(.)/g, (_, sign) => names[sign.charCodeAt(0) - 0xE100]);
  }

  /** The text in the language of the player. */
  function say(text) {
    text = String(text); if (Words.language === "en") return text.replaceAll(KEEP, "");
    let mine = known.get(text); if (mine !== undefined) return mine;
    if (known.size > MOST) known.clear();
    mine = translate(text); known.set(text, mine);
    return mine;
  }
  /** For a name that a person typed, and for a text that is translated already. */
  const keep = text => KEEP + text + KEEP;

  function turn(language) { localStorage.setItem("language", language); location.reload(); }

  /** The labels in index.html. */
  function start() { document.documentElement.lang = Words.language; for (const box of document.querySelectorAll("[aria-label]")) box.setAttribute("aria-label", say(box.getAttribute("aria-label"))); }
  addEventListener("DOMContentLoaded", start);

  Object.assign(Words, { add, say, keep, turn });
}
