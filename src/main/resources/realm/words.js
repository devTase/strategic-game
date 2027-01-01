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
  const KEEP = "\u2060", KEPT = /\u2060([^\u2060]*)\u2060/g;
  /** What stands for a kept text during the translation: this sign, and a letter that gives its place in the list. */
  const SEAT = "\uE000", SEATS = /\uE000(.)/g, FIRST_LETTER = 0xE100;
  const NUMBER = /\d+(?:[.,:]\d+)*/g;
  /** The signs in a key, and what they match. */
  const SIGNS = new Map([["{}", "(.+?)"], ["#", "(\\d+(?:[.,:]\\d+)*)"]]);
  /** The page remembers this number of texts at most. */
  const MOST = 4000;
  /** The translations by their key, by their key in small letters, and the ones with {}. */
  const exact = new Map(), anyCase = new Map(), patterns = [];
  /** What the page said before. */
  const said = new Map();
  let isSorted = false;

  const hasLetters = text => /\p{L}{2}/u.test(text), lowerFirst = text => text[0].toLowerCase() + text.slice(1);
  /** 12,340 and 0.5 are 12 340 and 0,5. A time such as 3:05 stays. */
  const number = text => text.replace(/(\d),(?=\d{3}(?!\d))/g, "$1\u00a0").replace(/(\d)\.(?=\d)/g, "$1,");
  const literal = text => text.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
  /** A part that can stay as it is: a name, or a number. */
  const isName = text => text.split(" ").every(word => !/^\p{Ll}/u.test(word));

  // --- The translations

  function learnPattern(key, text) {
    const parts = key.split(/(\{\}|#)/), fixed = parts.filter(p => !SIGNS.has(p));
    patterns.push({
      text,
      signs: parts.filter(p => SIGNS.has(p)),
      size: fixed.join("").length,
      longest: fixed.reduce((a, b) => b.length > a.length ? b : a, ""),
      test: new RegExp(`^${parts.map(p => SIGNS.get(p) ?? literal(p)).join("")}$`, "su"),
    });
  }
  function learn(key, text) {
    if (key.includes("{}")) { learnPattern(key, text); return; }
    if (!exact.has(key)) exact.set(key, text);
    if (!anyCase.has(key.toLowerCase())) anyCase.set(key.toLowerCase(), text);
  }
  /** "Mossback, the Stone Giant" is only "Mossback" on the map. */
  function learnShortName(key, text) {
    const [name, title, more] = key.split(", "), mine = text.split(", ");
    if (title?.startsWith("the ") && !more && mine.length === 2 && !/[.:!?]/.test(key)) learn(name, mine[0]);
  }
  function add(list) {
    for (const [key, text] of Object.entries(list)) { learn(key, text); learnShortName(key, text); }
    isSorted = false; said.clear();
  }

  // --- The search. Each function gives the Portuguese, or null if it finds nothing.

  /** Puts the words and the numbers at the signs of a translation. */
  function fill(text, words, numbers) {
    let nextWord = 0, nextNumber = 0;
    return text.replace(/\{(\d?)\}|#(\d?)/gu, (sign, wordAt, numberAt, at) => {
      if (sign[0] === "#") return number(numbers[numberAt || nextNumber++]);
      const word = words[wordAt || nextWord++];
      // "Hilda, a Pastora, junta-se a ti": a name with a comma needs a second one.
      const hasTitle = /^[^,]+, (?:[oa]s? )?\p{Lu}[^,]*$/u.test(word), goesOn = /^ \p{L}/u.test(text.slice(at + sign.length));
      return hasTitle && goesOn ? `${word},` : word;
    });
  }

  /** Gives a translation the small letters of the English text. */
  function inCaseOf(text, mine) {
    if (text === text.toLowerCase()) return mine.toLowerCase();
    return text[0] === text[0].toLowerCase() ? lowerFirst(mine) : mine;
  }
  /** A text that is a key itself, with its numbers as #. */
  function byKey(text) {
    const numbers = text.match(NUMBER) ?? [], key = text.replace(NUMBER, "#");
    const same = exact.get(text) ?? exact.get(key);
    if (same !== undefined) return fill(same, [], numbers);
    const near = anyCase.get(key.toLowerCase());
    return near === undefined ? null : fill(inCaseOf(text, near), [], numbers);
  }

  /** The pattern with the most fixed text comes first. */
  function byPattern(text) {
    if (!isSorted) { patterns.sort((a, b) => b.size - a.size); isSorted = true; }
    for (const pattern of patterns) {
      const mine = text.includes(pattern.longest) ? match(pattern, text) : null;
      if (mine !== null) return mine;
    }
    return null;
  }
  function match(pattern, text) {
    const found = pattern.test.exec(text)?.slice(1); if (!found) return null;
    const words = found.filter((_, i) => pattern.signs[i] === "{}"), numbers = found.filter((_, i) => pattern.signs[i] === "#");
    // A name has no sentence in it.
    if (words.some(word => /[.!?:] /.test(word))) return null;
    const mine = words.map(find);
    if (words.some((word, i) => mine[i] === null && !isName(word))) return null;
    return fill(pattern.text, mine.map((word, i) => word ?? words[i]), numbers);
  }

  /** A text with signs around it, such as "+12 food:". */
  function inSigns(text, search) {
    const [, before, core, after] = /^([^\p{L}]*)(.*?)([^\p{L}]*)$/su.exec(text);
    const mine = before || after ? search(core) : null;
    return mine === null ? null : number(before) + mine + number(after);
  }

  /** Where a text has parts that stand one after the other, and what stands between them in Portuguese. */
  const CUTS = [
    { cut: /(?<=[.!?]) (?=\S)/, join: " " },
    { cut: / · /, join: " · " },
    { cut: /: (?=\S)/, join: ": " },
    { cut: /, /, join: ", ", isList: true },
    { cut: / and /, join: " e ", isList: true },
  ];
  function byParts(text) {
    for (const { cut, join, isList } of CUTS) {
      const parts = text.split(cut); if (parts.length < 2) continue;
      const mine = parts.map(find), left = parts.filter((_, i) => mine[i] === null);
      // A sentence that is half in Portuguese is worse than one in English, so a list can keep only names.
      if (left.length === parts.length || isList && !left.every(isName)) continue;
      left.forEach(miss);
      return mine.map((part, i) => part ?? parts[i]).join(join);
    }
    return null;
  }

  function find(text) {
    if (!hasLetters(text)) return byKey(text) ?? number(text);
    return byKey(text) ?? inSigns(text, byKey) ?? byPattern(text) ?? byParts(text) ?? inSigns(text, find);
  }

  // --- What the page calls

  function miss(text) { if (hasLetters(text) && Words.missing.size < MOST) Words.missing.add(text); }
  function findOrMiss(text) {
    const mine = find(text); if (mine === null) miss(text);
    return mine ?? text;
  }

  function translate(text) {
    const kept = [], seated = text.replace(KEPT, (_, name) => SEAT + String.fromCharCode(FIRST_LETTER + kept.push(name) - 1));
    const [, before, core, after] = /^(\s*)(.*?)(\s*)$/s.exec(seated); if (!core) return seated;
    return (before + findOrMiss(core) + after).replace(SEATS, (_, letter) => kept[letter.charCodeAt(0) - FIRST_LETTER]);
  }

  /** The text in the language of the player. */
  function say(words) {
    const text = String(words);
    if (Words.language === "en") return text.replaceAll(KEEP, "");
    if (said.has(text)) return said.get(text);
    if (said.size > MOST) said.clear();
    const mine = translate(text); said.set(text, mine);
    return mine;
  }
  /** For a name that a person typed, and for a text that is translated already. */
  const keep = text => KEEP + text + KEEP;

  function turn(language) { localStorage.setItem("language", language); location.reload(); }

  /** The labels in index.html. */
  function start() {
    document.documentElement.lang = Words.language;
    for (const box of document.querySelectorAll("[aria-label]")) box.setAttribute("aria-label", say(box.getAttribute("aria-label")));
  }
  addEventListener("DOMContentLoaded", start);

  Object.assign(Words, { add, say, keep, turn });
}
