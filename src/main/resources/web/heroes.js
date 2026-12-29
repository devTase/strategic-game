"use strict";
/* Portraits of the heroes and pictures of the things in the bag. All are drawn here, so the page needs no image files. */
const Heroes = (() => {
  const p = (d, fill, more) => h("path", { d, fill, stroke: "none", ...more });
  const line = (d, stroke, width = 1.6, more) => h("path", { d, stroke, "stroke-width": width, fill: "none", ...more });
  const dot = (cx, cy, r, fill, more) => h("circle", { cx, cy, r, fill, stroke: "none", ...more });

  const HAIR = {
    mohawk: c => p("M44 34 L41 6 L49 14 L52 2 L57 15 L63 8 L58 34 Q51 25 44 34Z", c),
    buzz: c => p("M33 46 Q31 23 50 22 Q69 23 67 46 L64 38 Q58 31 50 31 Q42 31 36 38Z", c),
    bob: c => p("M29 66 Q25 21 50 19 Q75 21 71 66 L64 68 Q67 44 62 38 Q49 41 38 37 Q33 46 36 68Z", c),
    long: c => [p("M27 98 Q22 20 50 18 Q78 20 73 98 L62 92 L63 42 Q50 32 37 42 L38 92Z", c)],
    spikes: c => p("M32 45 L24 32 L34 31 L31 17 L42 23 L48 9 L54 22 L65 14 L65 29 L76 30 L68 45 Q62 32 50 32 Q38 32 32 45Z", c),
    bun: c => [dot(50, 14, 9, c), p("M32 48 Q30 21 50 21 Q70 21 68 48 Q64 33 50 33 Q36 33 32 48Z", c)],
    slick: c => p("M33 45 Q30 17 54 18 Q72 20 68 46 Q66 34 58 31 Q44 35 33 45Z", c),
    dreads: c => p("M30 82 L25 48 Q26 19 50 19 Q74 19 75 48 L70 82 L66 60 L64 80 L62 40 Q50 32 38 40 L36 80 L34 60Z", c),
    hood: c => p("M18 100 Q16 14 50 10 Q84 14 82 100 L67 90 Q74 34 50 27 Q26 34 33 90Z", c),
    helmet: (c, a) => [p("M29 52 Q27 16 50 15 Q73 16 71 52 L67 52 L65 42 H35 L33 52Z", c), line("M50 15V40", a, 2.5)],
    crown: (c, a) => [p("M30 74 Q26 26 50 24 Q74 26 70 74 L64 72 Q66 44 50 37 Q34 44 36 72Z", c), p("M33 30 L31 11 L41 21 L50 7 L59 21 L69 11 L67 30 Q50 22 33 30Z", a)],
    beard: (c, a) => [p("M34 44 Q32 22 50 21 Q68 22 66 44 L63 36 Q50 29 37 36Z", c), p("M34 54 L41 60 Q50 57 59 60 L66 54 Q67 78 50 90 Q33 78 34 54Z", c)],
  };
  const EYES = {
    plain: a => [line("M39 48.500 L46 49.500M54 49.500 L61 48.500", "#0a0d13", 2), dot(43, 51.500, 1.700, a), dot(57, 51.500, 1.700, a)],
    visor: a => [p("M33 45 H67 L65 55 Q57 57 50 53 Q43 57 35 55Z", "#0a0d13"), line("M37 50H63", a, 2.4)],
    goggles: a => [line("M33 50H67", "#0a0d13", 4), dot(42, 50, 6.500, "#0a0d13"), dot(58, 50, 6.500, "#0a0d13"), dot(42, 50, 4, a), dot(58, 50, 4, a), dot(40.500, 48.500, 1.200, "#fff"), dot(56.500, 48.500, 1.200, "#fff")],
    cyber: a => [line("M39 48.500 L46 49.500", "#0a0d13", 2), dot(43, 51.500, 1.700, "#0a0d13"), p("M52 44H67V57H56Z", "#1a212e"), dot(59, 50.500, 3.200, a), line("M62 57V68", a, 1.2)],
    glow: a => [p("M37 51 L47 48 L46 53Z", a), p("M63 51 L53 48 L54 53Z", a)],
    shades: a => [p("M35 46H48.500V54Q41 57 36 53ZM51.500 46H65L64 53Q59 57 51.500 54Z", "#0a0d13"), line("M35 46H65", a, 1.4)],
  };
  const MASK = {
    mask: a => [p("M35 57 Q50 53 65 57 L62 70 Q50 80 38 70Z", "#1a212e"), line("M43 66H57M44 70H56", a, 1.2)],
    paint: a => p("M36 55H45V58H36ZM55 55H64V58H55Z", a),
    scar: () => line("M58 42 L62 62", "#7c2f2a", 1.4),
    ring: a => [dot(34.500, 58, 2, a), line("M47 68.500H53", "#0a0d13", 1.4)],
  };
  const COAT = {
    coat: (c, a) => [p("M8 122 Q12 92 37 85 L50 100 L63 85 Q88 92 92 122Z", c), p("M37 85 L50 101 L42 122 L28 96ZM63 85 L50 101 L58 122 L72 96Z", "rgb(255 255 255 / .12)"), line("M50 101V122", a, 1.6)],
    armour: (c, a) => [p("M6 122 Q8 92 36 86 H64 Q92 92 94 122Z", c), p("M5 108 Q8 84 33 86 L30 108ZM95 108 Q92 84 67 86 L70 108Z", "rgb(255 255 255 / .16)"), line("M36 96H64M40 104H60", a, 2.4)],
    suit: (c, a) => [p("M10 122 Q14 94 38 86 L50 92 L62 86 Q86 94 90 122Z", c), p("M43 88 L50 94 L57 88 L54 122H46Z", "#e8e2d4"), p("M48 95H52L54 116L50 121L46 116Z", a)],
    cape: (c, a) => [p("M4 122 Q10 84 40 84 H60 Q90 84 96 122Z", c), p("M36 82 Q50 92 64 82 L67 90 Q50 102 33 90Z", a)],
  };
  // Skin, hair colour, coat colour, light. Then the parts.
  const LOOK = {
    DEX: ["#c98b62", "#ff7a45", "#29405a", "#ffb347", "spikes", "plain", "paint", "coat"], MAKO: ["#7d523a", "#1c2027", "#39424f", "#6fd3ff", "buzz", "plain", "scar", "armour"],
    FUSE: ["#e0ab84", "#f2d14b", "#5a3a2a", "#ff5b3d", "bob", "goggles", "", "coat"], PICO: ["#f0c8a4", "#58e0c1", "#2b2f45", "#58e0c1", "bun", "visor", "", "coat"],
    RIVET: ["#9a6a4a", "#b34a2e", "#5c4a24", "#ffc531", "helmet", "plain", "ring", "armour"], JUNO: ["#8a5a40", "#241a2e", "#1d5548", "#7dffb0", "slick", "shades", "ring", "suit"],
    UMBRA: ["#d9b6a0", "#1a1626", "#2a1f45", "#b48bff", "hood", "glow", "", "cape"], VESPER: ["#6d4433", "#d8356f", "#3c1530", "#ff7db0", "long", "plain", "ring", "cape"],
    KESTREL: ["#e6b48e", "#e9edf4", "#1f4a63", "#54d6ff", "mohawk", "visor", "", "coat"], BASTION: ["#5f4130", "#2a3038", "#4a5566", "#ff9b3d", "helmet", "cyber", "scar", "armour"],
    TORQUE: ["#b5774f", "#2f8f6a", "#40352a", "#a8ff5c", "dreads", "goggles", "", "armour"], HALO: ["#f1cdb0", "#f7f3e8", "#7c2230", "#fff0a8", "bob", "cyber", "mask", "coat"],
    NYX: ["#cfd6e6", "#0f1526", "#101a33", "#39f0ff", "bob", "visor", "mask", "cape"], RAIJIN: ["#d79a70", "#fff36b", "#2b2358", "#fff36b", "spikes", "glow", "paint", "armour"],
    EMPRESS: ["#f0cfb4", "#190f18", "#6a1230", "#ffd36b", "crown", "plain", "ring", "cape"], SAINT: ["#c79a7c", "#e6e2d8", "#3b2c1c", "#ffb52e", "beard", "shades", "", "suit"],
  };
  const BACK = {
    RARE: ["#16314d", "#22517f"], EPIC: ["#2c1a4a", "#54308a"], LEGENDARY: ["#4a2c0a", "#96601a"], COMMON: ["#232a35", "#3a4454"],
  };

  /** The light comes from the right, so the left half of the face is darker. */
  function portrait(hero) {
    const [skin, hair, coat, light, style, eyes, extra, body] = LOOK[hero.id], [low, high] = BACK[hero.rarity];
    const behind = style === "long" || style === "hood" || style === "dreads";
    return h("svg", { class: "portrait", viewBox: "0 0 100 120", role: "img", "aria-label": hero.name },
      p("M0 0H100V120H0Z", low), p("M100 0V120H22Z", high), dot(50, 50, 39, light, { opacity: .16 }), line("M0 104L104 0M-8 84L84 -8", light, .8, { opacity: .5 }),
      behind && HAIR[style](hair, light), p("M41 66H59V92L50 98L41 92Z", skin), p("M41 66H59V78Q50 86 41 76Z", "rgb(0 0 0 / .35)"),
      COAT[body](coat, light),
      p("M34 44 Q34 26 50 26 Q66 26 66 44 L65 59 Q62 70 50 76 Q38 70 35 59Z", skin), p("M50 26 Q34 26 34 44 L35 59 Q38 70 50 76Z", "rgb(0 0 0 / .22)"),
      line("M50.500 51 L49 60 L52 61", "rgb(0 0 0 / .4)", 1.2), line("M45 67 Q50 69 55 66.500", "rgb(0 0 0 / .6)", 1.5),
      EYES[eyes](light), extra && MASK[extra](light), !behind && HAIR[style](hair, light), style === "hood" && p("M33 90 Q26 34 50 27 L50 33 Q33 40 38 88Z", "rgb(0 0 0 / .45)"));
  }

  // --- Things ---

  const box = (c, a) => [p("M6 19 L24 10 L42 19 L24 28Z", a), p("M6 19 L24 28V44L6 35Z", c), p("M42 19 L24 28V44L42 35Z", c, { opacity: .7 }), line("M15 14.500 L33 23.500V39M24 28V44", "rgb(0 0 0 / .4)", 1.6)];
  const PICTURES = {
    GOLD: [dot(24, 24, 17, "#ffb52e"), dot(24, 24, 12.500, "#c97d10"), p("M24 14L31 24L24 34L17 24Z", "#ffd77a")],
    DIAMONDS: [p("M12 10H36L45 21L24 43L3 21Z", "#39d5ff"), p("M12 10L17 21H3ZM36 10L31 21H45ZM17 21H31L24 43Z", "#a5efff"), p("M12 10H36L31 21H17Z", "#e6fbff")],
    TICKETS: [p("M4 14H44V21A4 4 0 0 0 44 29V36H4V29A4 4 0 0 0 4 21Z", "#d948ff"), line("M31 15V35", "#fff", 1.6, { "stroke-dasharray": "3 3" }), p("M17 18L19.500 23L25 23.500L21 27L22 32.500L17 29.500L12 32.500L13 27L9 23.500L14.500 23Z", "#fff")],
    POINTS: [p("M10 5H14V44H10Z", "#e8e2d4"), p("M14 7H41L34 16L41 26H14Z", "#ff5c9a")],
    "CACHE:STREET": box("#6b7688", "#98a4b8"), "CACHE:CHROME": box("#2f7fc4", "#79c3ff"), "CACHE:GOLD": box("#6a3bb0", "#c08bff"), "CACHE:PRISM": box("#d08a16", "#ffd77a"),
    "BOOSTER:SPEED_5M": clockFace("#98a4b8", "5m"), "BOOSTER:SPEED_1H": clockFace("#4aa3ff", "1h"), "BOOSTER:SPEED_8H": clockFace("#b56bff", "8h"),
    "BOOSTER:RUSH": [p("M27 3L9 27H22L18 45L39 19H26Z", "#ffb52e")], "BOOSTER:SHIELD": [p("M24 4L41 10V23Q41 37 24 45Q7 37 7 23V10Z", "#4aa3ff"), p("M24 4V45Q7 37 7 23V10Z", "#8cc7ff")],
    WEAPON: a => [p("M5 40L31 10L43 5L38 17L11 45Z", a), line("M8 31L18 41", "#0a0d13", 3), line("M12 38L37 11", "rgb(255 255 255 / .55)", 1.4)],
    ARMOUR: a => [p("M14 6L24 11L34 6L45 15L39 24L36 21V43H12V21L9 24L3 15Z", a), p("M14 6L24 11V43H12V21L9 24L3 15Z", "rgb(255 255 255 / .22)"), line("M18 25H30M18 31H30", "#0a0d13", 2)],
    IMPLANT: a => [p("M13 13H35V35H13Z", a), line("M18 13V5M24 13V5M30 13V5M18 43V35M24 43V35M30 43V35M13 18H5M13 24H5M13 30H5M43 18H35M43 24H35M43 30H35", a, 2.2), dot(24, 24, 6, "#0a0d13"), dot(24, 24, 2.600, "#fff")],
    GADGET: a => [p("M24 4L41 14V34L24 44L7 34V14Z", a), p("M24 4V44L7 34V14Z", "rgb(255 255 255 / .22)"), dot(24, 24, 8, "#0a0d13"), dot(24, 24, 3.500, "#fff")],
  };
  function clockFace(colour, text) {
    return [dot(24, 26, 18, colour), dot(24, 26, 14, "#0e131b"), p("M20 2H28V8H20Z", colour), h("text", { x: 24, y: 31, "text-anchor": "middle", fill: "#fff", stroke: "none", "font-size": 13, "font-weight": 700 }, text)];
  }
  const COLOUR = { COMMON: "#98a4b8", RARE: "#4aa3ff", EPIC: "#b56bff", LEGENDARY: "#ffb52e" };

  /** Picture of a prize, a coin or a piece of equipment. */
  function picture(kind, id = "", rarity = "COMMON", label = "") {
    if (kind === "GOODS") return h("svg", { class: "goods", viewBox: "0 0 24 24", role: "img", "aria-label": label }, h("path", { d: ICONS[codeOf(id)] }));
    const drawing = kind === "GEAR" ? PICTURES[id.split(":")[0]](COLOUR[rarity]) : PICTURES[id ? kind + ":" + id : kind];
    return h("svg", { class: "thing", viewBox: "0 0 48 48", role: "img", "aria-label": label }, drawing);
  }
  const codeOf = id => state.life.market.prices.find(r => r.id === id).code;

  return { portrait, picture };
})();
