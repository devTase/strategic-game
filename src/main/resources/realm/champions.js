"use strict";
/* The clothes of all heroes, and what only heroes have: their hats, weapons and wings. figures.js draws the people. */
{
  /** Each hero has its own clothes. The cape has the colour of the town. */
  Object.assign(Figures.HEROES, {
    HESPER: { tunic: "#6a7486", shade: "#4a5262", hat: "rook", hair: "#1f1a1c", skin: "#8a5638", skinDark: "#6d4028", mail: true, sleeves: true, shield: "tall", weapon: "halberd", trim: "#e8c766" },
    OONA: { tunic: "#5b7348", shade: "#435636", hat: "scarf", hair: "#d9d6cc", long: true, sash: "#e2d3b0", weapon: "hearthstaff", back: "embers", trim: "#ffb040" },
    ODO: { tunic: "#6f7a3c", shade: "#525a2a", hat: "feather", hair: "#8a8478", weapon: "sword" },
    BERTA: { tunic: "#8a5432", shade: "#663c22", hat: "hair", hair: "#b5512a", weapon: "maul", sleeves: false },
    WYNN: { tunic: "#8fa05a", shade: "#6d7c42", hat: "hair", hair: "#e0bc62", weapon: "bow" },
    HILDA: { tunic: "#ddd2b6", shade: "#b7aa8c", hat: "scarf", hair: "#c9703c", weapon: "spear", long: true },
    GARRICK: { tunic: "#8d959d", shade: "#666d75", hat: "helmet", mail: true, sleeves: true, shield: "tall", weapon: "sword" },
    ROWENA: { tunic: "#4b4238", shade: "#352e26", hat: "hood", cap: "#8c2f2a", weapon: "bow" },
    TANCRED: { tunic: "#cf9f3a", shade: "#a47b26", hat: "feather", hair: "#3a2a1c", weapon: "axe", trim: "#fff0b0" },
    ANSELM: { tunic: "#7a5b3a", shade: "#5a4128", hat: "bald", hair: "#c9c2b4", weapon: "staff", long: true, beard: "#d8d2c4" },
    ISOLDE: { tunic: "#e4e6ea", shade: "#b4bac4", hat: "circlet", hair: "#cfd6dc", weapon: "crystal", long: true, trim: "#9fd4e0" },
    ULRIC: { tunic: "#6a4a34", shade: "#4c3322", hat: "helmet", hair: "#a3622e", weapon: "maul", beard: "#a3622e", sleeves: true },
    MAERWYN: { tunic: "#f0e8d6", shade: "#c8bca0", hat: "crown", hair: "#7a3a1e", mail: true, weapon: "bright", trim: "#e8c766", long: true },
    CEDRIC: { tunic: "#c3cad2", shade: "#8b949e", hat: "crown", hair: "#d9b45a", mail: true, sleeves: true, weapon: "bright", shield: "round", trim: "#e8c766" },

    PIP: { tunic: "#b08a5a", shade: "#8a6840", hat: "cap", hair: "#c9703c", weapon: "fork" },
    MARTHA: { tunic: "#c9b48e", shade: "#a08c68", hat: "bun", hair: "#8a8478", weapon: "hoe", long: true, sash: "#f4ecd8" },
    EDMUND: { tunic: "#7a6a4a", shade: "#5a4d34", hat: "wide", cap: "#5a4128", hair: "#3a2a1c", weapon: "bow", back: "quiver" },
    GODA: { tunic: "#7f8f6a", shade: "#5f6d4e", hat: "flowers", hair: "#6a4a2e", weapon: "sickle", long: true },
    BALDWIN: { tunic: "#5f6a78", shade: "#454e5a", hat: "kettle", weapon: "halberd", sleeves: true, beard: "#6a5038" },
    TILDA: { tunic: "#6a5236", shade: "#4c3a26", hat: "tail", hair: "#2a1c14", weapon: "bow", skin: "#c08a5c", skinDark: "#9a6a42" },
    OSRIC: { tunic: "#a89a84", shade: "#82765f", hat: "bald", hair: "#4a3828", beard: "#4a3828", weapon: "hammer", sash: "#6a4a2e" },
    JORY: { tunic: "#4a7a86", shade: "#345a64", hat: "wide", cap: "#d8c48a", hair: "#a3622e", beard: "#a3622e", weapon: "harpoon" },

    LEOFRIC: { tunic: "#5a5048", shade: "#403832", hat: "lamp", weapon: "pick", beard: "#2e2218", sleeves: true },
    SUNNIVA: { tunic: "#e8eef2", shade: "#b8c4cc", hat: "furs", cap: "#c9b8a0", hair: "#f0dc9a", weapon: "bow", cape: "#8fb4c8" },
    BARNABY: { tunic: "#a8483a", shade: "#7e3228", hat: "feather", hair: "#5a3a20", beard: "#5a3a20", weapon: "staff", back: "pack", trim: "#e8c766" },
    RAGNA: { tunic: "#6a7278", shade: "#4c5358", hat: "braids", hair: "#b8482a", weapon: "hammer", shield: "round", mail: true, sleeves: true },
    FULK: { tunic: "#4a5a3a", shade: "#344028", hat: "feather", hair: "#1e1610", weapon: "bow", back: "falcon", trim: "#c8a860" },
    ELSWYTH: { tunic: "#3a3a46", shade: "#282832", hat: "veil", cap: "#f0ece0", weapon: "mace", shield: "tall", long: true, trim: "#f0ece0" },
    MORCANT: { tunic: "#3f7a5a", shade: "#2c5840", hat: "jester", cap: "#d8a83a", hair: "#a3622e", weapon: "flute", trim: "#d8a83a" },
    ZAHRA: { tunic: "#d8b070", shade: "#ae8a50", hat: "turban", cap: "#2f8f8a", weapon: "bow", skin: "#a8703e", skinDark: "#82542c", sash: "#2f8f8a" },

    ALARIC: { tunic: "#4a4440", shade: "#34302c", hat: "wolf", weapon: "axe", beard: "#b0aaa0", cape: "#6f7178", sleeves: true },
    BRYNJA: { tunic: "#7a5236", shade: "#583a26", hat: "horns", hair: "#e6c878", weapon: "twinaxe", cape: "#5a3c26", mail: true },
    CASSIAN: { tunic: "#2e2a3a", shade: "#1e1b28", hat: "wide", cap: "#2e2a3a", hair: "#1e1610", weapon: "rapier", trim: "#c8a860", plume: "#d8dce2" },
    THEODORA: { tunic: "#f0ece0", shade: "#c4beac", hat: "veil", cap: "#5a3a78", weapon: "crozier", long: true, trim: "#e8c766" },
    GWENDOLYN: { tunic: "#9ab0a8", shade: "#728a82", hat: "long", hair: "#dfe6ea", weapon: "silverbow", mail: true, back: "quiver", trim: "#e6ecf0" },
    TORSTEN: { tunic: "#77706a", shade: "#56504b", hat: "greathelm", weapon: "maul", shield: "tall", mail: true, sleeves: true, trim: "#aeb4ba" },
    RASHID: { tunic: "#2c3a6a", shade: "#1e284c", hat: "turban", cap: "#e8e0cc", weapon: "starstaff", skin: "#8a5a34", skinDark: "#6a4224", beard: "#2a1c14", long: true, trim: "#e8d488" },
    IVETTE: { tunic: "#2a2430", shade: "#1a161f", hat: "hood", cap: "#3a3044", weapon: "daggers", cape: "#241e2c", sash: "#8c2f4a" },

    ALDRIC: { tunic: "#d8dce2", shade: "#9aa2ac", hat: "greathelm", weapon: "greatsword", shield: "tall", mail: true, sleeves: true, long: true, trim: "#e8c766", isRoyal: true },
    FREYDIS: { tunic: "#a8c8dc", shade: "#7a9cb2", hat: "horns", hair: "#f4f0e4", weapon: "iceaxe", mail: true, long: true, cape: "#e8eef2", trim: "#dff2fa" },
    KASIMIR: { tunic: "#8c2f3a", shade: "#662028", hat: "furs", cap: "#e8c04a", hair: "#2a1c14", beard: "#2a1c14", weapon: "scimitar", long: true, trim: "#ffd873", cape: "#e2ab35" },
    ELEANOR: { tunic: "#c85a72", shade: "#9a3f54", hat: "flowers", hair: "#6a2e1a", weapon: "rosebow", long: true, trim: "#f8d8dc", blooms: "#ff8a9c" },
    WULFGAR: { tunic: "#5a5e66", shade: "#40434a", hat: "wolf", weapon: "greatsword", beard: "#e6e2d8", cape: "#3c3f46", mail: true, sleeves: true, pelt: "#d8d6d0" },
    ORLA: { tunic: "#3a5a7a", shade: "#28405a", hat: "long", hair: "#8fd0e8", weapon: "stormstaff", long: true, trim: "#ffe04a", back: "bolts" },

    AURELIA: { tunic: "#fff2cc", shade: "#e0c27a", hat: "sun", hair: "#ffcf5a", weapon: "sunspear", mail: true, long: true, trim: "#ffb52e", back: "wings", cape: "#ffdf8a" },
    MORWEN: { tunic: "#2a2e3a", shade: "#181b24", hat: "deep", cap: "#1c1f2a", skin: "#cfe0dc", skinDark: "#94aaa6", weapon: "reaper", long: true, trim: "#7fe8c0", back: "wisps", cape: "#14161e" },
    BRANOK: { tunic: "#4a4e5c", shade: "#32353f", hat: "highcrown", hair: "#e8e4dc", beard: "#e8e4dc", weapon: "starmaul", mail: true, sleeves: true, trim: "#ff9a3c", back: "stones", cape: "#5a2a22" },
    LINNEA: { tunic: "#4f8a4a", shade: "#356434", hat: "antlers", hair: "#8a5a2e", weapon: "thornbow", long: true, trim: "#c8f08a", back: "leaves", cape: "#3a6a34" },
    VALDRIC: { tunic: "#7a1f1a", shade: "#541210", hat: "dragon", weapon: "flameblade", mail: true, sleeves: true, trim: "#ff9a3c", back: "dragonwings", cape: "#3a0f0c" },
    OPHIRA: { tunic: "#4a3a7a", shade: "#33285a", hat: "circlet", hair: "#f0e6ff", weapon: "hourstaff", long: true, trim: "#ffd873", skin: "#7a4e30", skinDark: "#5c3820", back: "clock", cape: "#2c2250" },
  });

  /** Hair under a hat: short, or down to the shoulders. */
  const hair = ({ area }, colour, isLong) => area([[-3, isLong ? -16 : -20.4], [-3.4, -23.4], [-1, -25.4], [2.6, -25.2], [3.4, -23], [-.8, -22.8], [-1.4, isLong ? -16 : -20.8]], colour);
  const bowl = ({ area }, light, dark) => { area([[-3, -21], [-2.8, -25], [.5, -27.2], [3.8, -25], [4, -22.4]], light); area([[.5, -27.2], [3.8, -25], [4, -22.4], [1.4, -22.2]], dark); };

  Object.assign(Figures.HATS, {
    bun(p, look) { hair(p, look.hair); p.oval(-2.2, -26, 1.9, 1.7, look.hair); },
    tail(p, look) { hair(p, look.hair); p.limb([[-2.6, -24.6], [-5.6, -22.6], [-5.4, -17.6]], look.hair, 2); p.limb([[-2.6, -23.8], [3.4, -23.6]], "#b23a44", .9); },
    long(p, look) { hair(p, look.hair, true); p.limb([[-2.6, -22], [-4.4, -17], [-3.8, -12.6]], look.hair, 2.4); p.limb([[-2.8, -23.6], [3.6, -23.4]], look.trim, .8); },
    braids(p, look) { hair(p, look.hair); for (const x of [-3.2, 3.2]) { p.limb([[x, -21.6], [x * 1.2, -17], [x, -13.4]], look.hair, 1.8); p.oval(x, -13.2, 1, .8, "#e8c766"); } p.limb([[-3, -23.4], [3.6, -23.2]], "#c6cacf", 1.1); },
    flowers(p, look) { hair(p, look.hair, true); for (let i = 0; i < 5; i++) { p.oval(-2.8 + i * 1.6, -24 - Math.sin(i * .8) * 1.2, 1.1, 1, i % 2 ? "#f4ecd8" : look.blooms ?? "#e0b43a"); p.oval(-2.8 + i * 1.6, -24 - Math.sin(i * .8) * 1.2, .4, .4, "#7a4a1a"); } },
    wide(p, look) {
      hair(p, look.hair); p.area([[-2.6, -24.4], [-2, -27.6], [2.6, -27.6], [3.4, -24.4]], look.cap); p.limb([[-6, -23.8], [7, -23.8]], look.cap, 1.7); p.limb([[-2.6, -24.9], [3.3, -24.9]], "rgb(0 0 0 / .3)", 1);
      if (look.plume) { p.g.beginPath(); p.g.moveTo(-1, -25); p.g.quadraticCurveTo(-6, -32, -10, -26.6); p.g.strokeStyle = look.plume; p.g.lineWidth = 2.2; p.g.stroke(); }
    },
    lamp(p) { bowl(p, "#9a7a4a", "#74582f"); p.oval(3.4, -25.4, 3.6, 3.6, "rgb(255 220 120 / .35)"); p.oval(3.2, -25.4, 1.4, 1.4, "#fff0b0"); },
    furs(p, look) { hair(p, look.hair, true); p.area([[-2.6, -24.6], [-1.8, -28.4], [2.6, -28.4], [3.6, -24.6]], look.cap); for (let i = 0; i < 6; i++) p.oval(-3 + i * 1.4, -24.2, 1.3, 1.3, i % 2 ? "#f6f0e2" : "#ded4c0"); },
    veil(p, look) { p.area([[-4.4, -14.6], [-3.6, -23.6], [-.4, -26.2], [3.2, -24.8], [3.4, -23], [-.6, -23.4], [-1.6, -18.4], [-1.2, -14.6]], look.cap); p.limb([[-1, -23.6], [3.4, -23.4]], look.trim, 1); },
    rook(p) { p.area([[-3, -20.6], [-2.8, -25], [.5, -27.2], [3.8, -25], [4, -22.4]], "#a8b2be"); p.area([[.5, -27.2], [3.8, -25], [4, -22.4], [1.4, -22.2]], "#78828f"); p.area([[-2.4, -26], [-2.6, -31], [-1.2, -31], [-1.2, -29.6], [0, -29.6], [0, -31], [1.4, -31], [1.4, -29.6], [2.6, -29.6], [2.6, -31], [4, -31], [3.6, -26]], "#e8c766"); p.limb([[-3, -23], [4, -22.8]], "#e8edf2", .9); },
    jester(p, look) { hair(p, look.hair); p.area([[-3.2, -23.4], [-6.6, -27.6], [-1.6, -26.6], [.6, -30], [2.4, -26.4], [6.8, -27], [3.8, -23.2]], look.cap); p.area([[-3.2, -23.4], [-6.6, -27.6], [-1.6, -26.6], [.2, -23.4]], "#8c2f3a"); for (const [x, y] of [[-6.6, -27.4], [.6, -30], [6.8, -26.8]]) p.oval(x, y, 1, 1, "#ffe9a4"); },
    turban(p, look) { p.oval(.2, -24.6, 4.1, 2.9, look.cap); p.limb([[-3.4, -25], [0, -26.6], [3.8, -24]], "rgb(0 0 0 / .2)", .9); p.limb([[-3.6, -23.6], [.4, -24.6], [3.6, -25.6]], "rgb(255 255 255 / .3)", .9); p.oval(2.6, -25, 1, 1.2, "#e8c04a"); },
    wolf(p, look) {
      const fur = look.pelt ?? "#7d7f86"; p.area([[-4.6, -15], [-4, -24], [-1.2, -27], [3.2, -26], [6, -23.6], [3, -22.8], [-.6, -23], [-1.6, -18]], fur);
      for (const x of [-2.4, .6]) p.area([[x - 1, -26], [x, -30], [x + 1.6, -26.2]], fur); p.oval(5.6, -24, .8, .7, "#1c1a1a"); p.oval(2.6, -25, .6, .6, "#f0c040");
    },
    horns(p, look) { hair(p, look.hair, true); bowl(p, "#b6bcc2", "#878e96"); for (const [x, k] of [[-2.8, -1], [3.8, 1]]) { p.limb([[x, -24.6], [x + k * 3, -26], [x + k * 3.4, -30]], "#efe6cc", 1.9); } p.limb([[-3, -22.4], [4, -22.4]], "#c8a860", 1); },
    greathelm(p, look, isBack) { p.area([[-3.2, -18.4], [-3.2, -26], [.5, -27.4], [4.2, -26], [4.4, -18.4]], "#c6ccd2"); p.area([[.9, -27.2], [4.2, -26], [4.4, -18.4], [1.2, -18.4]], "#98a0a8"); if (!isBack) { p.limb([[-1.4, -22.4], [3.8, -22.4]], "#20242a", 1); p.limb([[1.4, -25.8], [1.4, -18.8]], look.trim, .9); } if (look.isRoyal) p.area([[-3.3, -25.4], [-3.6, -29.4], [-1.4, -27.6], [.5, -30.6], [2.4, -27.6], [4.6, -29.4], [4.3, -25.4]], "#f0c850"); },
    sun(p, look) { for (let i = 0; i < 9; i++) { const a = -2.9 + i * .33; p.limb([[.4 + Math.cos(a) * 5, -23.4 + Math.sin(a) * 5], [.4 + Math.cos(a) * (i % 2 ? 7.6 : 9.6), -23.4 + Math.sin(a) * (i % 2 ? 7.6 : 9.6)]], "#ffcf4a", 1.3); } hair(p, look.hair, true); p.limb([[-3.2, -23.6], [3.6, -23.4]], "#fff6d8", 1.3); p.oval(1.4, -23.8, 1.1, 1.1, "#ff9a2e"); },
    deep(p, look, isBack) { p.area([[-4.6, -16], [-4.2, -24], [-1, -28.4], [3.4, -26], [4.6, -22.6], [3.4, -21.2], [.4, -23.6], [-1, -20], [-1, -16]], look.cap); if (!isBack) for (const x of [2.1, -.3]) { p.oval(x, -21.8, 1.4, 1.2, "rgb(127 232 192 / .4)"); p.oval(x, -21.8, .6, .6, "#c8ffe6"); } },
    highcrown(p, look) { hair(p, look.hair, true); p.area([[-3.4, -23.8], [-4.2, -30], [-1.8, -27], [.5, -32.4], [2.8, -27], [5.2, -30], [4.4, -23.8]], "#8f9aa8"); p.area([[.5, -32.4], [2.8, -27], [5.2, -30], [4.4, -23.8], [.8, -23.8]], "#6a7482"); for (const x of [-2.2, .6, 3.2]) p.oval(x, -25.2, .8, .8, "#ffa23c"); },
    antlers(p, look) { for (const k of [-1, 1]) { p.limb([[.4 + k * 2, -25], [.4 + k * 5, -29], [.4 + k * 4.4, -34]], "#c8a870", 1.4); p.limb([[.4 + k * 4.6, -28.6], [.4 + k * 8, -30.6]], "#c8a870", 1.2); p.limb([[.4 + k * 4.8, -31], [.4 + k * 7.2, -34]], "#c8a870", 1.1); } hair(p, look.hair, true); for (let i = 0; i < 6; i++) p.oval(-3 + i * 1.3, -24.4 - Math.sin(i * .6), 1.3, .8, i % 2 ? "#8fd45c" : "#5fa83c", i); },
    dragon(p, look, isBack) { p.area([[-3.4, -19.6], [-3.4, -25], [-6.4, -29.4], [-1, -27.4], [3.4, -26], [7, -23.4], [4, -22.4], [-1, -22.8]], "#8c2a20"); p.area([[-1, -27.4], [3.4, -26], [7, -23.4], [2, -24.4]], "#c8452e"); for (const x of [-3, -.8, 1.4]) p.area([[x - .8, -26.4], [x - 1.4, -30], [x + 1, -26.2]], "#ffc060"); if (!isBack) { p.oval(3.4, -24.4, .8, .7, "#ffe04a"); for (const x of [2.4, 4.2]) p.area([[x - .6, -22.6], [x, -20.8], [x + .6, -22.6]], "#f6efdc"); } }
  });

  /** A blade from the hand up, with a light around it. */
  const blade = (p, light, colour, tall = 14, width = 2) => { if (light) p.limb([[0, 1], [0, -tall - .5]], light, width + 3); p.limb([[0, 1], [0, -tall]], colour, width); };
  const grip = (p, colour) => { p.limb([[-2.8, 0], [2.8, 0]], colour, 1.7); p.limb([[0, 0], [0, 2.8]], "#5a3a20", 1.8); };
  const arc = (p, colour, width, r = 8.6) => { p.g.beginPath(); p.g.arc(-3, 0, r, -1.2, 1.2); p.g.strokeStyle = colour; p.g.lineWidth = width; p.g.stroke(); };
  const string = p => p.limb([[.1, -8], [.1, 8]], "#f4ecd8", .5);

  Object.assign(Figures.TOOLS, {
    hearthstaff(p) { p.limb([[0, 10], [0, -12]], "#7d5a36", 1.7); p.oval(0, -16, 6, 6.4, "rgb(255 170 60 / .32)"); p.area([[-3, -12], [-3.6, -15], [3.6, -15], [3, -12]], "#3a3430"); p.area([[-2.6, -15], [0, -23], [2.6, -15]], "#ff9a2e"); p.area([[-1.2, -15], [0, -19.4], [1.2, -15]], "#fff0b0"); },
    fork(p) { p.limb([[0, 9], [0, -12]], "#7d5a36", 1.3); p.limb([[-2.6, -18], [-2.6, -13], [2.6, -13], [2.6, -18]], "#aeb4ba", 1.1); p.limb([[0, -12], [0, -18]], "#aeb4ba", 1.1); },
    sickle(p) { p.limb([[0, 2], [0, -4]], "#7d5a36", 1.6); p.g.beginPath(); p.g.arc(3.4, -6, 4.4, 2.8, 6); p.g.strokeStyle = "#dfe3e7"; p.g.lineWidth = 1.6; p.g.stroke(); },
    harpoon(p) { p.limb([[0, 5], [0, -14]], "#8a6a40", 1.4); p.area([[-2.2, -12.4], [0, -19], [2.2, -12.4], [0, -14]], "#dfe3e7"); },
    mace(p) { p.limb([[0, 2], [0, -9]], "#6b7077", 1.5); for (let i = 0; i < 6; i++) p.limb([[0, -11], [Math.cos(i * 1.05) * 3.8, -11 + Math.sin(i * 1.05) * 3.8]], "#c6cacf", 1.3); p.oval(0, -11, 2.2, 2.2, "#aeb4ba"); },
    flute(p) { p.limb([[-1, 2], [3, -9]], "#c8965a", 1.9); for (const t of [.3, .5, .7]) p.oval(-1 + 4 * t, 2 - 11 * t, .5, .5, "#4a2e18"); },
    twinaxe(p) { p.limb([[0, 6], [0, -14]], "#6d4a2a", 1.6); for (const k of [-1, 1]) p.area([[k * .4, -13.4], [k * 5.4, -16], [k * 6.2, -10.6], [k * 5, -6.4], [k * .4, -9]], k < 0 ? "#dfe3e7" : "#aeb4ba"); },
    rapier(p) { blade(p, null, "#f2f5f8", 16, 1); p.g.beginPath(); p.g.arc(0, 0, 2.6, 0, 3.14); p.g.strokeStyle = "#e8c04a"; p.g.lineWidth = 1.2; p.g.stroke(); p.limb([[-2.6, 0], [2.6, 0]], "#e8c04a", 1); },
    crozier(p) { p.limb([[0, 10], [0, -14]], "#e2ab35", 1.5); p.g.beginPath(); p.g.arc(2.6, -15.6, 3, 2.9, 7.4); p.g.strokeStyle = "#ffd873"; p.g.lineWidth = 1.6; p.g.stroke(); p.oval(2.8, -15.4, 1.1, 1.1, "#fff6d8"); },
    silverbow(p) { arc(p, "rgb(230 244 255 / .45)", 4); arc(p, "#e6ecf0", 1.6); string(p); },
    starstaff(p) { p.limb([[0, 10], [0, -14]], "#c8a860", 1.4); p.oval(0, -18, 5, 5, "rgb(255 236 150 / .3)"); for (let i = 0; i < 4; i++) p.limb([[Math.cos(i * .785) * 3.8, -18 + Math.sin(i * .785) * 3.8], [-Math.cos(i * .785) * 3.8, -18 - Math.sin(i * .785) * 3.8]], "#fff0a8", 1); },
    stormstaff(p) { p.limb([[0, 6], [0, -13]], "#5a6a7a", 1.5); p.oval(0, -16, 4.8, 4.8, "rgb(140 220 255 / .35)"); p.limb([[1.8, -21], [-1.4, -16.6], [1.6, -16], [-1.4, -11.4]], "#ffe04a", 1.5); },
    daggers(p) { blade(p, null, "#cfd4da", 8, 1.6); grip(p, "#8c2f4a"); p.limb([[-8, -1], [-10.6, -7.6]], "#cfd4da", 1.5); p.limb([[-9.4, -.4], [-6.8, -1.4]], "#8c2f4a", 1.3); },
    greatsword(p) { blade(p, null, "#eef1f4", 18, 2.8); p.limb([[0, -1], [0, -16]], "#aeb6be", .8); p.limb([[-4, 0], [4, 0]], "#c8a860", 1.9); p.limb([[0, 0], [0, 4]], "#5a3a20", 1.8); },
    iceaxe(p) { p.limb([[0, 6], [0, -14]], "#cfe4ee", 1.6); p.oval(3, -11.4, 6, 6, "rgb(150 220 250 / .3)"); p.area([[0, -15], [6.6, -17.4], [5.4, -12.4], [7.6, -8.4], [3, -7], [0, -8.4]], "#a9dcf4"); p.area([[0, -15], [6.6, -17.4], [3, -12]], "#e6f7ff"); },
    scimitar(p) { p.area([[-1, 0], [-1.6, -7], [1, -13], [5, -16], [3, -10], [1.6, -5], [1.2, 0]], "#f2f0e4"); p.limb([[-1.4, -7], [1.2, -13], [5, -16]], "#ffd873", .8); grip(p, "#ffc94a"); },
    rosebow(p) { arc(p, "#7a4a2a", 1.7); string(p); for (const a of [-1, -.35, .35, 1]) p.oval(-3 + Math.cos(a) * 8.6, Math.sin(a) * 8.6, 1.5, 1.4, "#ff8a9c"); },
    sunspear(p) { p.limb([[0, 10], [0, -16]], "#e2ab35", 1.5); p.oval(0, -20, 6.4, 6.4, "rgb(255 210 90 / .35)"); p.area([[-2.6, -16], [0, -27], [2.6, -16], [0, -14]], "#fff2b8"); for (const k of [-1, 1]) p.limb([[0, -16], [k * 4.4, -19]], "#ffb52e", 1.4); },
    reaper(p) { p.limb([[0, 10], [0, -20]], "#3a4048", 1.6); for (const [w, c] of [[5, "rgb(127 232 192 / .35)"], [2, "#d8fff0"]]) { p.g.beginPath(); p.g.moveTo(-1, -19); p.g.quadraticCurveTo(9, -23, 13, -11); p.g.strokeStyle = c; p.g.lineWidth = w; p.g.stroke(); } },
    starmaul(p) { p.limb([[0, 5], [0, -12]], "#4a3a30", 2); p.oval(0, -14.6, 8.4, 8, "rgb(255 140 50 / .3)"); p.area([[-5.6, -18], [-1, -20.4], [5, -18.6], [6, -12], [1, -9], [-5.4, -10.6]], "#3e4350"); p.limb([[-4, -16], [-.6, -14], [1, -17], [4, -13]], "#ffa23c", 1.4); p.limb([[-2, -11], [-.6, -14]], "#ffa23c", 1.1); },
    thornbow(p) { arc(p, "rgb(180 255 130 / .35)", 5, 9.4); arc(p, "#5a7a34", 1.9, 9.4); string(p); for (const a of [-1.1, -.5, .5, 1.1]) p.oval(-3 + Math.cos(a) * 10, Math.sin(a) * 9.6, 2, 1, "#a8e868", a); },
    flameblade(p) { p.area([[-3.4, -1], [-4.4, -8], [-2, -12], [-2.6, -17], [0, -22], [2.8, -16.6], [2, -12], [4.4, -7.6], [3.2, -1]], "rgb(255 130 40 / .55)"); blade(p, "rgb(255 210 90 / .7)", "#fff6d8", 15, 2.2); grip(p, "#3a0f0c"); },
    hourstaff(p) { p.limb([[0, 10], [0, -12]], "#e2ab35", 1.5); p.oval(0, -17, 6, 6.6, "rgb(200 170 255 / .35)"); p.area([[-3, -22], [3, -22], [.5, -17], [3, -12], [-3, -12], [-.5, -17]], "#efe6ff"); p.area([[-1.8, -20], [1.8, -20], [0, -17.2]], "#ffc94a"); p.area([[-2.4, -12.4], [2.4, -12.4], [0, -15]], "#ffc94a"); for (const y of [-22, -12]) p.limb([[-3.4, y], [3.4, y]], "#e2ab35", 1.4); }
  });

  /** One side of a pair of wings: feathers or skin between bones. */
  const wing = (p, k, points, colour) => p.area(points.map(([x, y]) => [x * k - 1, y]), colour);

  Object.assign(Figures.BACKS, {
    embers(p, look, swing) { for (const [x, y, r] of [[-9, -14, 1.5], [9, -22, 1.2], [-7, -26, 1], [10, -11, 1.3], [-10, -20, .9]]) { p.oval(x, y - swing * 1.4, r * 2.2, r * 2.2, "rgb(255 140 40 / .3)"); p.oval(x, y - swing * 1.4, r, r, "#ffc44a"); } },
    quiver(p) { p.limb([[-6, -11], [-3, -19]], "#6d4a2a", 3.2); for (const x of [-4, -2.8, -1.6]) p.limb([[x, -19], [x + .8, -22]], "#f0e4c8", 1); },
    pack(p) { p.oval(-6.4, -14, 4.4, 5.4, "#8a6238"); p.oval(-6.8, -19.4, 3.8, 1.8, "#c8a878"); p.limb([[-10, -14], [-3, -14]], "#5a3a20", 1); p.oval(-9.6, -9.8, 1.4, 1.6, "#c6cacf"); },
    falcon(p) { p.oval(-4.6, -21.6, 1.9, 2.9, "#6d5236", .3); p.oval(-4, -25, 1.5, 1.4, "#e8dcc0"); p.area([[-2.8, -25.4], [-1.4, -24.6], [-2.8, -24.2]], "#e2ab35"); p.limb([[-5.6, -19.6], [-7.4, -16.4]], "#4c3822", 1.8); },
    bolts(p) { for (const [x, y, k] of [[-8, -24, 1], [8, -27, -1]]) p.limb([[x, y], [x + 2 * k, y + 4], [x - k, y + 5], [x + k, y + 9]], "#ffe97a", 1.1); },
    wings(p, look, swing) { for (const k of [-1, 1]) { const up = swing * 1.4; wing(p, k, [[0, -17], [7, -27 - up], [15, -31 - up], [13.6, -24], [14, -19], [10.4, -17], [10, -13], [5, -13]], "rgb(255 236 170 / .85)"); wing(p, k, [[0, -17], [7, -24 - up], [12, -27 - up], [9, -19], [5, -15]], "#fffbe8"); } },
    dragonwings(p, look, swing) { for (const k of [-1, 1]) { const up = swing * 1.6; wing(p, k, [[0, -17], [6, -29 - up], [16, -32 - up], [14.4, -24], [15, -17], [10, -18.4], [8.4, -12], [4.4, -14.6]], "#8c2a20"); for (const [x, y] of [[16, -32 - up], [15, -17], [8.4, -12]]) p.limb([[6 * k - 1, -29 - up], [x * k - 1, y]], "#4a100c", 1.1); p.limb([[-1, -17], [6 * k - 1, -29 - up]], "#4a100c", 1.8); } },
    wisps(p, look, swing) { for (const [x, y, r] of [[-9, -16, 2.2], [9, -24, 1.7], [-7, -28, 1.5], [10, -10, 1.6]]) { p.oval(x, y + swing, r * 1.9, r * 1.9, "rgb(127 232 192 / .28)"); p.oval(x, y + swing, r * .8, r * .8, "#d8fff0"); p.limb([[x, y + swing], [x - 1, y + swing + r * 3]], "rgb(127 232 192 / .5)", 1); } },
    stones(p, look, swing) { for (const [x, y, r] of [[-10, -20, 2.8], [10, -26, 2.2], [-8, -31, 1.9], [11, -13, 1.8]]) { const at = y - swing * 1.2; p.area([[x - r, at], [x - r * .3, at - r], [x + r, at - r * .4], [x + r * .7, at + r * .8], [x - r * .5, at + r]], "#4e5464"); p.limb([[x - r * .5, at], [x + r * .5, at - r * .2]], "#ffa23c", .9); } },
    leaves(p, look, swing) { for (let i = 0; i < 9; i++) { const a = i * .7 + swing * .2, r = 9 + i % 3 * 2; p.oval(Math.cos(a) * r, -18 + Math.sin(a) * r * .95, 2, 1, i % 2 ? "#a8e868" : "#6fbf4a", a + .8); } },
    clock(p) { const at = -21; p.oval(-.4, at, 11.4, 11.4, "rgb(190 160 255 / .2)"); p.g.beginPath(); p.g.arc(-.4, at, 11, 0, 7); p.g.strokeStyle = "#ffd873"; p.g.lineWidth = 1.2; p.g.stroke(); for (let i = 0; i < 12; i++) { const a = i * .5236; p.limb([[-.4 + Math.cos(a) * 9, at + Math.sin(a) * 9], [-.4 + Math.cos(a) * 11, at + Math.sin(a) * 11]], "#ffe9a4", 1); } }
  });
}
