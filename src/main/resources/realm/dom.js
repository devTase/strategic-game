"use strict";
/* The panels are descriptions of elements. patch() changes only what is different, so a click never gets lost.
   A number gets its separators here, so all windows write 12,340 in the same way. */
function h(tag, props, ...children) {
  return { tag, props: props ?? {}, children };
}

function patch(parent, ...nodes) {
  nodes = nodes.flat(9).filter(n => n != null && n !== false && n !== "");
  nodes.forEach((node, i) => {
    let element = parent.childNodes[i];
    if (typeof node !== "object") {
      node = Words.say(typeof node === "number" ? node.toLocaleString("en-US") : node);
      if (element?.nodeType !== 3) { const text = document.createTextNode(node); element ? element.replaceWith(text) : parent.append(text); }
      else if (element.data !== node) element.data = node;
      return;
    }
    if (element?.localName !== node.tag || element.key !== node.props.key) {
      const fresh = document.createElement(node.tag);
      element ? element.replaceWith(fresh) : parent.append(fresh);
      element = fresh;
    }
    const before = element.known ?? {};
    for (const name of Object.keys(before)) if (!(name in node.props)) assign(element, name, null);
    for (const [name, value] of Object.entries(node.props)) if (before[name] !== value) assign(element, name, value);
    element.known = node.props;
    if (node.tag !== "canvas") patch(element, node.children);
  });
  while (parent.childNodes.length > nodes.length) parent.lastChild.remove();
}

/** The attributes that a person reads or hears. */
const READ = new Set(["title", "aria-label", "aria-valuetext", "placeholder"]);

function assign(element, name, value) {
  if (name === "key" || name.startsWith("on")) element[name] = value;
  else if (name === "fill") element.style.setProperty("--fill", value);
  else if (name === "ink") element.style.setProperty("--ink", value);
  else if (name === "place") { element.style.left = `${value.split(" ")[0]}%`; element.style.top = `${value.split(" ")[1]}%`; }
  else if (name === "picture") { if (value) Pictures.paint(element, value); }
  else if (typeof value === "boolean" && !name.startsWith("aria-")) element.toggleAttribute(name, value);
  else if (value == null) element.removeAttribute(name);
  else element.setAttribute(name, READ.has(name) ? Words.say(value) : value);
}

/** A phone that stands up has one column: the long pictures stand up too. The same rule is in upright.css. */
const standing = matchMedia("(max-width: 700px) and (orientation: portrait)"), isUpright = () => standing.matches;

/** The windows of the game. Only one of them is open. */
const Books = { all: [], close() { for (const book of this.all) book.close(); } };

/** 3:05 or 2:10:00 */
function clock(ticks) {
  const all = Math.ceil(ticks / Realm.rules.ticksPerSecond), two = n => String(n).padStart(2, "0");
  return all < 3600 ? `${Math.floor(all / 60)}:${two(all % 60)}` : `${Math.floor(all / 3600)}:${two(Math.floor(all / 60) % 60)}:${two(all % 60)}`;
}

/** 12 min or 3 h 5 min */
function span(ticks) {
  const all = Math.round(ticks / Realm.rules.ticksPerSecond / 60), hours = Math.floor(all / 60), minutes = all % 60;
  return [hours && `${hours} h`, (minutes || !hours) && `${minutes} min`].filter(Boolean).join(" ");
}

/** The same seed gives the same numbers, so a tree never changes its shape. */
function randomOf(seed) {
  let s = Math.imul(seed + 1, 2654435761) >>> 0;
  return () => { s = s + 0x6D2B79F5 >>> 0; let t = Math.imul(s ^ s >>> 15, 1 | s); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; };
}
