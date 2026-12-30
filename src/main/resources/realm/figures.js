"use strict";
/* People and animals. They are drawn again in each frame, so they can walk and work. The feet are at (0, 0). */
const Figures = (() => {
  const SKIN = "#d9a877", SKIN_DARK = "#b98656", LINE = "rgb(28 18 10 / .55)";
  let g;

  const limb = (points, colour, width) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.strokeStyle = colour; g.lineWidth = width; g.lineCap = "round"; g.lineJoin = "round"; g.stroke(); };
  const area = (points, colour) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); g.fillStyle = colour; g.fill(); };
  const oval = (x, y, rx, ry, colour, turn = 0) => { g.beginPath(); g.ellipse(x, y, rx, ry, turn, 0, 7); g.fillStyle = colour; g.fill(); };

  /** The arm goes up slowly and comes down fast. */
  const strike = phase => phase < .6 ? -2.3 * (phase / .6) : -2.3 + 3 * Math.min(1, (phase - .6) / .18);

  function bones() { return { skin: "#e6dfca", skinDark: "#bdb498", legs: ["#b5ac90", "#ded6be"] }; }
  const OUTFITS = {
    VILLAGER: { tunic: "#b99a68", shade: "#8f7347", hat: "hair", hair: "#5a3a20" },
    MILITIA: { tunic: "owner", shade: null, hat: "helmet", mail: true, shield: "round", weapon: "sword" },
    SPEARMAN: { tunic: "owner", shade: null, hat: "cap", shield: "tall", weapon: "spear" },
    ARCHER: { tunic: "#5d7040", shade: "#43542c", hat: "hood", weapon: "bow" },
    SWORDSMAN: { tunic: "owner", hat: "helmet", mail: true, sleeves: true, shield: "tall", weapon: "sword" },
    HALBERDIER: { tunic: "owner", hat: "kettle", mail: true, sleeves: true, weapon: "halberd" },
    CROSSBOWMAN: { tunic: "#7a5b36", shade: "#5a4226", hat: "kettle", weapon: "crossbow", sash: true },
    GUNNER: { tunic: "owner", hat: "feather", hair: "#3a2a1c", weapon: "gun", sash: "#e8dcb8" },
    ROYAL_GUARD: { tunic: "owner", hat: "plume", mail: true, sleeves: true, shield: "round", weapon: "sword", trim: "#e8c766" },
    MONK: { tunic: "#6d5236", shade: "#513b26", hat: "bald", hair: "#5a3a20", weapon: "staff", long: true, sash: true },
    KNIGHT: { tunic: "owner", hat: "plume", mail: true, sleeves: true, weapon: "lance" },
    ROYAL_KNIGHT: { tunic: "owner", hat: "crown", mail: true, sleeves: true, weapon: "lance", trim: "#e8c766" },
    YEOMAN: { tunic: "#6f7a3c", shade: "#525a2a", hat: "kettle", shield: "round", weapon: "halberd", sash: true },
    BERSERKER: { tunic: "#8a6a4a", shade: "#674c32", hat: "hair", hair: "#c98a3a", beard: "#c98a3a", weapon: "axe", shield: "round", sash: true },
    LANCER: { tunic: "owner", hat: "helmet", mail: true, sleeves: true, weapon: "lance", shield: "tall" },
    LONGBOWMAN: { tunic: "#3f6a3a", shade: "#2c4d28", hat: "feather", hair: "#8a5a30", weapon: "bow", sash: true, cape: "#2f5230" },
    HAMMERER: { tunic: "#6b6460", shade: "#4c4643", hat: "helmet", mail: true, sleeves: true, beard: "#8a4a2a", weapon: "maul", sash: true },
    CAMEL_ARCHER: { tunic: "#e0d0a8", shade: "#bba77c", hat: "scarf", weapon: "bow", sash: true },
    BANDIT: { tunic: "#5b3f35", shade: "#402a22", hat: "mask", weapon: "axe", hair: "#2a1c14" },
    BANDIT_ARCHER: { tunic: "#4d4a3c", shade: "#36342a", hat: "mask", weapon: "bow", hair: "#2a1c14" },
    SKELETON: { tunic: "#4f4638", shade: "#372f26", hat: "skull", ...bones(), weapon: "sword" },
    SKELETON_ARCHER: { tunic: "#3f4a44", shade: "#2b332f", hat: "skull", ...bones(), weapon: "bow" },
    BANDIT_QUEEN: { tunic: "#4a2a26", shade: "#331b18", hat: "circlet", hair: "#c4502c", sleeves: true, weapon: "sword", shield: "round", trim: "#e8c766", cape: "#8c3a2c" },
    GHOUL: { tunic: "#4a2420", shade: "#32160f", hat: "bald", hair: "#2a1712", skin: "#a9b08c", skinDark: "#838a68", legs: ["#6f7658", "#949b78"], weapon: "claws" },
    REAVER: { tunic: "#5a1414", shade: "#3a0b0b", hat: "helmet", skin: "#d8cdb0", skinDark: "#a89c80", mail: true, sleeves: true, long: true, weapon: "scythe", trim: "#ff5a3a", cape: "#7a1212" },
    BONE_KING: { tunic: "#3d3554", shade: "#2a2440", hat: "skull", crown: true, ...bones(), mail: true, long: true, weapon: "soul", trim: "#7fd0a6", cape: "#241d38" },
  };

  /** Each hero has its own clothes. The cape has the colour of the town. */
  const HEROES = {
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
  };
  const GLOW = { COMMON: "214 200 170", RARE: "126 190 214", EPIC: "190 140 224", LEGENDARY: "246 196 84" };
  /** Enemies that do not have the size of a person: the height, half of the width, and how much larger they are drawn. */
  const BODIES = {
    DEER: { tall: 22, wide: 14 }, WOLF: { tall: 18, wide: 14 }, BOAR: { tall: 18, wide: 14 }, BEAR: { tall: 27, wide: 19 }, SPIDER: { tall: 19, wide: 18 }, SPIDER_QUEEN: { tall: 48, wide: 42, scale: 2.2 }, TROLL: { tall: 50, wide: 17 },
    GREAT_BEAR: { tall: 50, wide: 34, scale: 1.85 }, BANDIT_QUEEN: { tall: 47, wide: 16, scale: 1.5 }, BONE_KING: { tall: 62, wide: 20, scale: 1.9 }, STONE_GIANT: { tall: 84, wide: 32, scale: 1.25 }, DRAGON: { tall: 82, wide: 62, scale: 1.3 }, TREANT: { tall: 128, wide: 50, scale: 1.45 }, HYDRA: { tall: 116, wide: 72, scale: 1.75 }, COLOSSUS: { tall: 142, wide: 54, scale: 2.1 },
    TAME_WOLF: { tall: 22, wide: 15 }, FALCON: { tall: 44, wide: 13 }, TAME_BEAR: { tall: 28, wide: 20 }, WHITE_STAG: { tall: 32, wide: 16 }, GRIFFIN: { tall: 44, wide: 25 }, DRAKE: { tall: 46, wide: 32 }, REAVER: { tall: 58, wide: 18, scale: 1.55 },
    CART: { tall: 30, wide: 27 }, FISHING_BOAT: { tall: 36, wide: 21 }, MERCHANT_SHIP: { tall: 62, wide: 34 }, GALLEY: { tall: 58, wide: 38 }, GALLEON: { tall: 84, wide: 46 }, PIRATE: { tall: 60, wide: 36 },
  };
  /** How large a tame animal is in each stage of its life. */
  const GROWN = [.68, .88, 1.12];
  const RIDERS = new Set(["SCOUT", "KNIGHT", "ROYAL_KNIGHT", "LANCER", "CAMEL_ARCHER"]), MACHINES = new Set(["RAM", "CATAPULT", "CANNON"]), SHIPS = new Set(["FISHING_BOAT", "MERCHANT_SHIP", "GALLEY", "GALLEON", "PIRATE"]);

  function tool(name, x, y, angle) {
    g.save(); g.translate(x, y); g.rotate(angle);
    if (name === "sword") { limb([[0, 1], [0, -11]], "#e3e6ea", 1.7); limb([[-2, 0], [2, 0]], "#b48a3a", 1.4); limb([[0, 0], [0, 2.4]], "#5a3a20", 1.6); }
    else if (name === "spear") { limb([[0, 9], [0, -15]], "#7d5a36", 1.2); area([[-1.5, -14], [0, -19.5], [1.5, -14]], "#dfe3e7"); }
    else if (name === "axe") { limb([[0, 2], [0, -9.5]], "#7d5a36", 1.3); area([[-.4, -10], [4.6, -11.4], [4.6, -5.8], [-.4, -7]], "#c6cacf"); }
    else if (name === "pick") { limb([[0, 2], [0, -9.5]], "#7d5a36", 1.3); g.beginPath(); g.moveTo(-5, -7.4); g.quadraticCurveTo(0, -12, 5.4, -7.4); g.strokeStyle = "#aeb4ba"; g.lineWidth = 1.6; g.stroke(); }
    else if (name === "hammer") { limb([[0, 2], [0, -8]], "#7d5a36", 1.3); area([[-3, -10], [3, -10], [3, -6.6], [-3, -6.6]], "#8f959b"); }
    else if (name === "hoe") { limb([[0, 4], [0, -13]], "#7d5a36", 1.2); area([[0, -13], [5, -12], [4.6, -9.6], [0, -11.6]], "#aeb4ba"); }
    else if (name === "halberd") { limb([[0, 10], [0, -18]], "#7d5a36", 1.3); area([[-1.2, -18], [0, -24], [1.2, -18]], "#dfe3e7"); area([[.4, -18], [5.6, -19.4], [5.8, -12.6], [.4, -14]], "#c6cacf"); limb([[-.4, -16], [-3, -16.6]], "#aeb4ba", 1.4); }
    else if (name === "lance") { limb([[0, 9], [0, -25]], "#8a6a40", 1.5); area([[-1.3, -24], [0, -29.5], [1.3, -24]], "#dfe3e7"); }
    else if (name === "staff") { limb([[0, 10], [0, -15]], "#7d5a36", 1.5); g.beginPath(); g.arc(2, -15.4, 2.4, Math.PI, 5.4); g.strokeStyle = "#7d5a36"; g.lineWidth = 1.5; g.stroke(); }
    else if (name === "crystal") { limb([[0, 10], [0, -14]], "#cfd6dc", 1.4); oval(0, -17, 4.4, 4.4, "rgb(150 226 240 / .35)"); area([[0, -21], [2.3, -17], [0, -13], [-2.3, -17]], "#aeeaf4"); }
    else if (name === "maul") { limb([[0, 4], [0, -12]], "#7d5a36", 1.8); area([[-4.4, -16], [4.4, -16], [4.4, -10], [-4.4, -10]], "#8f959b"); area([[.8, -16], [4.4, -16], [4.4, -10], [.8, -10]], "#6b7077"); }
    else if (name === "bright") { limb([[0, 1], [0, -14.5]], "rgb(255 232 150 / .45)", 4.6); limb([[0, 1], [0, -14]], "#fffbe6", 2); limb([[-2.8, 0], [2.8, 0]], "#e8b83a", 1.7); limb([[0, 0], [0, 2.8]], "#5a3a20", 1.8); }
    else if (name === "soul") { limb([[0, 1], [0, -15]], "rgb(120 230 170 / .4)", 4.6); limb([[0, 1], [0, -14.5]], "#c8f6dc", 1.9); limb([[-3, 0], [3, 0]], "#6b7077", 1.7); limb([[0, 0], [0, 2.8]], "#2a2440", 1.8); }
    else if (name === "crossbow" || name === "gun") { g.rotate(-angle); if (name === "gun") { limb([[-6, 1.4], [2, 0]], "#7d5a36", 2.6); limb([[0, -.4], [12, -1.4]], "#6b7077", 1.9); } else { limb([[-5, 1], [7, 0]], "#7d5a36", 2.2); g.beginPath(); g.moveTo(5, -6.4); g.quadraticCurveTo(9.4, 0, 5, 6.4); g.strokeStyle = "#565b62"; g.lineWidth = 1.6; g.stroke(); limb([[5, -6.4], [1, 0], [5, 6.4]], "#e6dcc2", .5); } }
    else if (name === "claws") for (const x of [-2, 0, 2]) limb([[x * .5, 0], [x, -4.6]], "#e8e0c4", 1);
    else if (name === "scythe") { limb([[0, 9], [0, -18]], "#3a2a22", 1.6); g.beginPath(); g.moveTo(-1, -18); g.quadraticCurveTo(8, -21, 12, -11); g.quadraticCurveTo(7, -16.4, -1, -15); g.closePath(); g.fillStyle = "#ff6a4a"; g.fill(); }
    else if (name === "bow") { g.beginPath(); g.arc(-3, 0, 8.4, -1.15, 1.15); g.strokeStyle = "#6d4524"; g.lineWidth = 1.5; g.stroke(); limb([[.4, -7.6], [.4, 7.6]], "#e6dcc2", .5); }
    g.restore();
  }

  function burden(load, x, y) {
    if (load === 1) for (let i = 0; i < 3; i++) { limb([[x - 6, y - i * 1.9], [x + 5, y - 2.4 - i * 1.9]], ["#6d4a2a", "#7d5835", "#8d6640"][i], 2.2); oval(x + 5.2, y - 2.4 - i * 1.9, 1, 1.1, "#d0a870"); }
    else if (load === 0) { oval(x, y - 1, 4.2, 3.6, "#94683a"); for (let i = 0; i < 5; i++) oval(x - 2.6 + i * 1.3, y - 3.4 - i % 2, 1.2, 1.2, "#b23a44"); }
    else { oval(x, y - 1, 4.2, 3.6, "#7d6a4c"); for (let i = 0; i < 4; i++) oval(x - 2.3 + i * 1.5, y - 3.6 - i % 2, 1.4, 1.2, load === 2 ? "#eec24c" : "#bfc0bc"); }
  }

  /** @param o {kind, owner colour, heading, step, act, tool, load} — step and act are phases from 0 to 1, or null */
  function person(o) {
    const look = HEROES[o.hero] ?? OUTFITS[o.kind] ?? OUTFITS.VILLAGER, isBack = Math.sin(o.heading) < -.3;
    const skin = look.skin ?? SKIN, skinDark = look.skinDark ?? SKIN_DARK, legs = look.legs ?? ["#4a3826", "#5d4730"], isCaped = o.hero || look.cape;
    const tunic = look.tunic === "owner" ? o.colour : look.tunic, shade = look.shade ?? "rgb(0 0 0 / .28)";
    const swing = o.step == null ? 0 : Math.sin(o.step * 6.283), bob = o.step == null ? 0 : Math.abs(Math.cos(o.step * 6.283)) * 1.1;
    const lean = o.act == null ? 0 : o.tool === "bow" ? 0 : .1 + Math.max(0, Math.sin(o.act * 6.283)) * .12;
    g.scale(Math.cos(o.heading) < 0 ? -1 : 1, 1);
    // Legs.
    limb([[-1.3, -9], [-1.6 - swing * 3.2, -4.4], [-1.8 - swing * 4.4, -.6 - Math.max(0, -swing) * 1.6]], legs[0], look.legs ? 1.7 : 2.6);
    limb([[1.3, -9], [1.6 + swing * 3.2, -4.4], [1.8 + swing * 4.4, -.6 - Math.max(0, swing) * 1.6]], legs[1], look.legs ? 1.7 : 2.6);
    g.translate(0, -bob); g.rotate(lean);
    if (isCaped && !isBack) cape(look.cape ?? o.colour, swing);
    if (o.load != null && !isBack) burden(o.load, -5.4, -15.5);
    // The arm behind the body.
    const free = o.act != null && o.tool !== "bow" ? strike(o.act) * .8 : -swing * .7;
    limb([[-2.6, -17], [-2.6 + Math.sin(-free) * 5, -17 + Math.cos(free) * 6]], look.sleeves ? "#7f868d" : skinDark, 2);
    // Body.
    area([[-3.9, -18.6], [3.9, -18.6], [4.5, -12], [5.1, -7], [-5.1, -7], [-4.5, -12]], tunic);
    area([[.6, -18.6], [3.9, -18.6], [4.5, -12], [5.1, -7], [1.4, -7]], shade);
    if (look.long) { area([[-5, -8], [5, -8], [5.8, -1.6], [-5.8, -1.6]], tunic); area([[1.4, -8], [5, -8], [5.8, -1.6], [1.8, -1.6]], shade); }
    if (look.mail) { area([[-3.9, -18.6], [3.9, -18.6], [4.2, -15.4], [-4.2, -15.4]], "#9aa0a6"); }
    if (o.kind === "VILLAGER") area([[-3.9, -18.6], [-1.6, -18.6], [2.4, -11.6], [-.2, -11.6]], o.colour); // a sash in the colour of the player
    limb([[-4.5, -11.4], [4.5, -11.4]], "#4a3018", 1.3);
    if (look.trim) { limb([[-4.8, -7.3], [4.8, -7.3]], look.trim, 1.1); limb([[0, -18], [0, -8]], look.trim, .9); }
    if (look.sash) limb([[-3.4, -18], [3.6, -11.6]], look.sash === true ? o.colour : look.sash, 1.8);
    if (isCaped && isBack) cape(look.cape ?? o.colour, swing);
    if (o.kind === "ARCHER") limb([[-3.4, -18], [3.6, -11.6]], o.colour, 1.8);
    if (o.load != null && isBack) burden(o.load, 0, -15);
    // Head.
    oval(.5, -21.8, 3.1, 3.4, isBack ? look.hair ?? (look.skin ? skinDark : "#5a3a20") : skin);
    if (!isBack) { oval(2, -21.9, .45, .55, "#2a1a10"); oval(-.6, -21.9, .4, .5, "#2a1a10"); }
    if (look.hat === "hair") area([[-2.9, -21.4], [-2.6, -24.6], [0, -25.9], [3, -24.9], [3.6, -22.9], [.4, -23.6], [-1.2, -21.4]], look.hair);
    else if (look.hat === "skull") {
      if (!isBack) { oval(2.1, -22.2, 1, 1.2, "#1d1712"); oval(-.8, -22.2, .9, 1.1, "#1d1712"); if (look.crown) { oval(2.2, -22.2, .5, .5, "#8ff0bc"); oval(-.7, -22.2, .45, .45, "#8ff0bc"); } area([[-1, -19.8], [2.8, -19.8], [2.3, -17.4], [-.4, -17.4]], skin); for (const x of [0, .9, 1.8]) limb([[x, -19.4], [x, -18]], "#3a3026", .5); }
      if (!look.mail && !isBack) for (const y of [-16.8, -15, -13.2]) limb([[-2.4, y], [2.8, y + .3]], skinDark, .9);
      if (look.crown) area([[-3, -23.8], [-3.6, -28.6], [-1.3, -26.2], [.5, -30], [2.4, -26.2], [4.8, -28.6], [4, -23.8]], "#c9a23e");
    }
    else if (look.hat === "helmet") { area([[-3, -22], [-2.6, -25], [.5, -27.2], [3.6, -25], [4, -22.4]], "#b6bcc2"); area([[.5, -27.2], [3.6, -25], [4, -22.4], [1.4, -22.2]], "#878e96"); if (!isBack) limb([[1.8, -23.4], [1.8, -20.8]], "#9aa0a6", .9); }
    else if (look.hat === "cap") { area([[-3.2, -22.4], [-2, -25.6], [2.6, -25.6], [4.2, -22.4]], "#8a6a40"); limb([[-3.4, -22.4], [4.4, -22.4]], "#6a4c2a", 1.2); }
    else if (look.hat === "hood") area([[-3.4, -19], [-3.4, -23.6], [0, -26.4], [3.4, -24.6], [3.2, -23.2], [0, -23.8], [-1.4, -19]], look.cap ?? "#43542c");
    else if (look.hat === "kettle") { area([[-2.8, -23], [-1.8, -26.2], [2.6, -26.2], [3.7, -23]], "#aeb4ba"); limb([[-4.6, -22.8], [5.4, -22.8]], "#8f979f", 1.5); }
    else if (look.hat === "plume" || look.hat === "crown") {
      if (look.hair) area([[-3.4, -17], [-3.4, -23], [-1, -25], [3, -25], [3.4, -22.8], [-1.2, -22.6], [-1.6, -17]], look.hair);
      else { area([[-3, -20.6], [-2.8, -25], [.5, -27.2], [3.8, -25], [4, -22.4]], "#c3cad0"); area([[.5, -27.2], [3.8, -25], [4, -22.4], [1.4, -22.2]], "#949ba3"); }
      if (look.hat === "plume") { g.beginPath(); g.moveTo(.6, -27); g.quadraticCurveTo(-3, -34, -7.4, -28); g.quadraticCurveTo(-3.4, -29, .6, -27); g.fillStyle = o.colour; g.fill(); }
      else area([[-3.2, -24], [-3.4, -28.4], [-1.4, -26.4], [.5, -29.4], [2.4, -26.4], [4.4, -28.4], [4, -24]], "#f0c850");
    }
    else if (look.hat === "feather") { area([[-3, -21.6], [-2.8, -24], [3.4, -24], [3.6, -22.8], [-1, -22.8], [-1.4, -20.4]], look.hair); area([[-4.4, -23.6], [-2, -26.8], [3, -26.6], [5.6, -23.6]], shade); g.beginPath(); g.moveTo(-1, -25); g.quadraticCurveTo(-5, -31, -9, -28.6); g.strokeStyle = "#f0e4c8"; g.lineWidth = 1.7; g.stroke(); }
    else if (look.hat === "scarf") { area([[-3.6, -18.6], [-3.4, -23.6], [0, -26], [3.6, -24], [3.6, -22.8], [0, -23.2], [-1.4, -18.6]], "#a8552f"); }
    else if (look.hat === "circlet") { area([[-3.8, -14], [-3.4, -23.4], [0, -26], [3.4, -24.4], [3.2, -22.8], [-.6, -23], [-1.4, -14]], look.hair); limb([[-3, -23.6], [3.6, -23.6]], "#9fd4e0", 1.1); oval(1.8, -23.6, .9, .9, "#e8fbff"); }
    else if (look.hat === "bald") { limb([[-2.9, -21.6], [-2.2, -23.6]], look.hair, 1.9); if (isBack) limb([[-2.6, -21], [3.4, -21]], look.hair, 2); }
    else if (look.hat === "mask") { area([[-2.8, -22.6], [-2, -25.4], [2.6, -25.4], [3.7, -22.8]], look.hair); if (!isBack) area([[-2.4, -21.2], [3.6, -21.2], [2.6, -18.4], [-1.4, -18.4]], "#6b2f28"); }
    if (look.beard && !isBack) area([[-1.4, -20.8], [3.6, -20.8], [2.6, -15.6], [.8, -14.4], [-.8, -16]], look.beard);
    // Shield on the far arm, weapon in the near one.
    if (look.shield === "round") { oval(-3.4, -13.4, 4.1, 4.6, "#6d4a2a"); oval(-3.4, -13.4, 3.3, 3.8, o.colour); oval(-3.4, -13.4, 1.2, 1.3, "#d6d9dc"); }
    if (look.shield === "tall") { area([[-7, -17.4], [-.6, -17.4], [-.8, -11], [-3.8, -7], [-6.8, -11]], "#6d4a2a"); area([[-6.2, -16.6], [-1.4, -16.6], [-1.6, -11.2], [-3.8, -8.2], [-6, -11.2]], o.colour); limb([[-3.8, -16.6], [-3.8, -8.4]], "#e8dcb8", .9); }
    const held = o.tool ?? look.weapon;
    let angle = o.act != null ? strike(o.act) : LONG.has(held) ? -.5 : -.3 + swing * .5;
    if (held === "bow") {
      limb([[2.6, -17], [8, -17]], skin, 2.1); tool("bow", 9.6, -17, 0);
      if (o.act != null && o.act < .6) { limb([[-2.4, -17], [1.4 - o.act * 5, -17]], skinDark, 2); limb([[1 - o.act * 5, -17], [12, -17]], "#d9c9a0", .8); }
      return;
    }
    if (held === "crossbow" || held === "gun") {
      const kick = o.act != null && o.act > .6 && o.act < .75 ? -1.8 : 0;
      tool(held, 6 + kick, -16.4, 0); limb([[-2, -17], [5 + kick, -15.6]], SKIN_DARK, 2); limb([[2.8, -17], [1 + kick, -14.6]], SKIN, 2);
      if (held === "gun" && o.act != null && o.act > .6 && o.act < .7) oval(20, -18, 3.4, 2.6, "#ffd873");
      return;
    }
    const hx = 2.8 + Math.sin(-angle + .5) * 6, hy = -17 + Math.cos(angle - .5) * 6;
    limb([[2.8, -17], [hx, hy]], look.sleeves ? "#9aa0a6" : skin, 2.2);
    if (held) tool(held, hx, hy, LONG.has(held) && o.act == null ? .06 : held === "lance" ? 1.35 : held === "spear" ? 1.4 : angle + 1.2 + (o.act == null ? -.9 : 0));
  }

  const LONG = new Set(["spear", "halberd", "lance", "staff", "crystal"]);
  function cape(colour, swing) {
    area([[-4, -18.8], [3, -18.8], [1.4, -6], [-1.4 - swing, -2.4], [-7.6 - swing * 1.6, -3.2], [-5.6, -11]], colour);
    area([[-4, -18.8], [-1, -18.8], [-3.4, -10], [-5 - swing, -2.8], [-7.6 - swing * 1.6, -3.2], [-5.6, -11]], "rgb(0 0 0 / .2)");
  }

  /** Rams, catapults and cannons. The wheels turn while the machine moves. */
  function machine(o) {
    g.scale(Math.cos(o.heading) < 0 ? -1 : 1, 1);
    const turn = o.step == null ? .4 : o.step * 6.283, hit = o.act == null ? 0 : o.act < .7 ? -o.act * .5 : 1 - (o.act - .7) * 3;
    const wheel = (x, y, r) => { g.beginPath(); g.arc(x, y, r, 0, 7); g.fillStyle = "#4a3420"; g.fill(); g.beginPath(); g.arc(x, y, r * .72, 0, 7); g.fillStyle = "#8a6238"; g.fill(); for (let i = 0; i < 4; i++) limb([[x - Math.cos(turn + i * .785) * r * .8, y - Math.sin(turn + i * .785) * r * .8], [x + Math.cos(turn + i * .785) * r * .8, y + Math.sin(turn + i * .785) * r * .8]], "#4a3420", 1); oval(x, y, 1.2, 1.2, "#c6cacf"); };
    if (o.kind === "RAM") {
      wheel(-9, -6, 4.4); wheel(10, -6, 4.4);
      limb([[-16 + hit * 7, -11], [17 + hit * 7, -11]], "#6d4a2a", 5); area([[16 + hit * 7, -14.4], [23 + hit * 7, -11], [16 + hit * 7, -7.6]], "#9aa0a6");
      for (const x of [-14, 13]) limb([[x, -7], [x, -24]], "#5a4028", 2.2); wheel(-12, -3, 4.8); wheel(7, -3, 4.8); limb([[-15, -8], [14, -8]], "#7d5a36", 3);
      area([[-18, -22], [-12, -31], [13, -31], [18, -22]], "#8a6a42"); area([[-18, -22], [18, -22], [17, -18.6], [-17, -18.6]], "#6a4e2e"); for (let x = -12; x < 16; x += 6) limb([[x, -30.6], [x + 1.6, -19]], "rgb(50 32 16 / .5)", .9); area([[-3, -31], [5, -31], [6.4, -19], [-3.6, -19]], o.colour);
      return;
    }
    if (o.kind === "CATAPULT") {
      wheel(-10, -7, 4.6); wheel(11, -7, 4.6); limb([[-16, -9], [16, -9]], "#6d4a2a", 3.6); limb([[-8, -9], [0, -27], [8, -9]], "#5a4028", 2.8); limb([[0, -27], [0, -9]], "#5a4028", 1.8);
      const a = o.act == null ? 2.75 : o.act < .7 ? 2.75 : 2.75 - Math.min(1, (o.act - .7) * 8) * 1.9, x = Math.cos(a) * 24, y = -19 - Math.sin(a) * 24;
      limb([[-x * .3, -19 + Math.sin(a) * 7], [x, y]], "#96704a", 2.8); oval(-x * .32, -18 + Math.sin(a) * 7, 4, 4, "#77706a"); oval(x, y, 3.6, 2.6, "#4a3420"); if (o.act == null || o.act < .72) oval(x, y - 2.4, 2.7, 2.7, "#a7a69e");
      wheel(-11, -3.4, 5); wheel(9, -3.4, 5); limb([[-17, -8], [15, -8]], "#7d5a36", 3.4); area([[1, -27], [11, -24.6], [1, -21]], o.colour);
      return;
    }
    const kick = o.act != null && o.act > .7 ? -(1 - (o.act - .7) / .3) * 4 : 0; g.translate(kick, 0);
    wheel(2, -8, 6.6); limb([[-18, -2], [0, -9]], "#6d4a2a", 4); area([[-9, -16.6], [16, -19.4], [16.6, -12.4], [-8, -7.4]], "#4d5258"); area([[-9, -16.6], [16, -19.4], [16.2, -17], [-8.8, -13.6]], "#7f868d"); oval(16.4, -15.9, 1.6, 3.9, "#2a2c30"); oval(-9.4, -12, 4, 4.8, "#4d5258"); limb([[2, -18.6], [2.6, -9]], "#b48a3a", 1.8); limb([[11, -19], [11.6, -11.6]], "#b48a3a", 1.8);
    wheel(0, -5.4, 7); area([[-17, -3], [-17, -14], [-10, -11.6], [-17, -9]], o.colour);
    if (o.act != null && o.act > .7 && o.act < .82) { oval(22, -17, 6, 4.6, "#ffd873"); oval(27, -18, 6, 5, "rgb(220 214 204 / .7)"); }
  }

  /** An animal with four legs. */
  function beast(o, { long, tall, body, belly, legs, neck, head, width = 1 }) {
    const phase = o.step == null ? 0 : o.step * 6.283, bob = o.step == null ? 0 : Math.abs(Math.sin(phase)) * 1.2;
    g.scale(Math.cos(o.heading) < 0 ? -1 : 1, 1);
    for (const [x, shift, colour] of [[-long * .8, 0, legs[1]], [long * .7, 2.6, legs[1]], [-long * .6, 3.1, legs[0]], [long * .86, 5.7, legs[0]]]) {
      const s = o.step == null ? 0 : Math.sin(phase + shift) * tall * .42;
      limb([[x, -tall], [x + s * .4 + .4, -tall * .5], [x + s, -.4]], colour, 1.7 * width);
    }
    g.translate(0, -bob);
    oval(0, -tall - long * .16, long * 1.06, long * .44, body); oval(-long * .1, -tall + long * .06, long * .8, long * .2, belly);
    const reach = o.act != null ? Math.sin(o.act * 6.283) * 2.4 : o.step == null ? 0 : Math.sin(phase) * .6;
    limb([[long * .74, -tall - long * .2], [long * neck[0] + reach, -tall - long * neck[1]]], body, long * .42);
    head(long * neck[0] + reach, -tall - long * neck[1]);
  }

  const facing = o => g.scale(Math.cos(o.heading) < 0 ? -1 : 1, 1);

  const BEASTS = {
    BOAR: { long: 8, tall: 5, body: "#5b4636", belly: "#46352a", legs: ["#3f3026", "#30241c"], neck: [1, .28], width: 1.3, head(x, y) {
      for (let i = 0; i < 6; i++) limb([[-6 + i * 2.2, -8.6 - Math.sin(i * .6) * .8], [-7 + i * 2.2, -11.4]], "#2c211a", 1.1);
      oval(x + 1.6, y, 4, 3.2, "#5b4636"); oval(x + 5.4, y + 1.1, 1.8, 1.7, "#7a5e4c"); limb([[x + 4, y + 2], [x + 5.6, y - .6]], "#f0e8d2", 1.1); oval(x + 2.4, y - 1, .5, .5, "#1c1410"); area([[x - 1, y - 2], [x - .6, y - 5], [x + 1.2, y - 2.6]], "#46352a"); } },
    BEAR: { long: 11.5, tall: 8, body: "#6a4a30", belly: "#52371f", legs: ["#553a24", "#412b1a"], neck: [1.05, .42], width: 2.6, head(x, y) {
      oval(-1, -14.6, 7, 3.6, "#74533a"); oval(x + 1.5, y, 4.6, 4.2, "#6a4a30"); oval(x + 5.4, y + 1.2, 2.6, 2, "#94714f"); oval(x + 7.4, y + .6, .9, .8, "#1c1410"); oval(x + 3, y - 1, .55, .55, "#1c1410"); for (const e of [-1.4, 1.8]) oval(x + e, y - 3.8, 1.5, 1.5, "#52371f"); } },
    GREAT_BEAR: { long: 11.5, tall: 8, body: "#4b3a34", belly: "#372924", legs: ["#3d2e29", "#2c211d"], neck: [1.05, .5], width: 2.9, head(x, y) {
      oval(-1, -14.8, 7.6, 4.2, "#5a4840"); for (const s of [-4, -1.8, .4]) limb([[s, -16.4], [s + 1.8, -11.6]], "#a08a7a", .7);
      oval(x + 1.5, y, 4.8, 4.4, "#4b3a34"); oval(x + 5.4, y + 1.2, 2.7, 2.1, "#8a705e"); area([[x + 4, y + 2.4], [x + 7.2, y + 2.4], [x + 5.6, y + 4.2]], "#8c2c22"); for (const t of [4.6, 6.4]) limb([[x + t, y + 2.4], [x + t, y + 3.6]], "#f4ecd6", .7);
      oval(x + 7.4, y + .4, 1, .9, "#1c1410"); oval(x + 3, y - 1.1, .7, .7, "#ffb63a"); for (const e of [-1.4, 1.8]) oval(x + e, y - 4, 1.6, 1.6, "#372924"); } },
  };

  function spider(o) {
    facing(o);
    const phase = o.step == null ? 0 : o.step * 6.283, reach = o.act == null ? 0 : Math.max(0, Math.sin(o.act * 6.283)) * 3;
    const leg = (i, isFar) => { const k = i - 1.5, x = 1.6 + k * 1.6, s = o.step == null ? 0 : Math.sin(phase + i * 2.2 + (isFar ? 3.1 : 0)) * 1.8; limb([[x, -6], [x + k * 4.4, isFar ? -14.4 : -12.6], [x + k * 7.4 + s, isFar ? -3.4 : .6]], isFar ? "#211a22" : "#3b2f3c", 1.5); };
    for (let i = 0; i < 4; i++) leg(i, true);
    oval(-6.4, -8.4, 7.4, 5.8, "#362b38"); oval(-7.6, -10, 4.4, 2.6, "#4b3d4e"); area([[-9, -11.4], [-5, -11.4], [-7, -8.6], [-5, -5.8], [-9, -5.8], [-7, -8.6]], o.kind === "SPIDER" ? "#c23c2c" : "#f0c850");
    if (o.kind === "SPIDER_QUEEN") area([[1.4 + reach, -9.4], [.8 + reach, -13], [2.6 + reach, -11], [3.8 + reach, -14], [5 + reach, -11], [6.6 + reach, -12.6], [6 + reach, -9]], "#f0c850");
    oval(3 + reach, -6.6, 4, 3.4, "#3b2f3c"); for (const [x, y] of [[5.4, -8], [6.6, -7], [4.2, -8.6], [6.2, -5.8]]) oval(x + reach, y, .7, .7, "#ff6a4a"); limb([[6.4 + reach, -5], [8 + reach, -2.8]], "#e6dcc2", 1);
    for (let i = 0; i < 4; i++) leg(i, false);
  }

  function troll(o) {
    facing(o);
    const s = o.step == null ? 0 : Math.sin(o.step * 6.283), bob = o.step == null ? 0 : Math.abs(Math.cos(o.step * 6.283)) * 1.6, a = o.act == null ? -.2 + s * .2 : strike(o.act);
    limb([[-4, -15], [-5 - s * 4, -7], [-4 - s * 6, -1.4]], "#4f5c40", 6.4); limb([[4, -15], [6 + s * 4, -7], [6 + s * 6, -1.4]], "#66754f", 6.4);
    g.translate(0, -bob);
    limb([[-7, -32], [-12 - s * 2, -22], [-9 - s * 3, -12]], "#4f5c40", 5);
    area([[-11, -31], [-4, -39], [7, -37], [11, -27], [9, -13], [-8, -13], [-12, -21]], "#6d7d55"); area([[3, -37.6], [7, -37], [11, -27], [9, -13], [4, -13], [6, -25]], "#5a6946"); oval(2, -21, 7.4, 7.6, "#8a996c");
    area([[-9, -16], [10, -16], [8, -8], [3, -10], [-1, -7], [-5, -10], [-8, -8]], "#6d4a2a"); limb([[-9, -16], [10, -16]], "#3a2616", 1.8);
    for (const [x, y] of [[-7, -31], [-4, -35], [-9, -26]]) oval(x, y, 1.3, 1, "#4c5a3a");
    oval(9, -38, 5.4, 5.6, "#75865b"); area([[5, -41], [1, -45], [6, -36]], "#6d7d55"); limb([[13, -38], [17.4, -35.6]], "#8a996c", 3); limb([[7.6, -33.8], [13, -33.8]], "#3a2616", 1.1); limb([[9, -34], [8.6, -37]], "#f0e8d2", 1.3); limb([[12, -34], [12.2, -36.2]], "#f0e8d2", 1.3); oval(10.4, -39.4, 1.1, 1.1, "#ffd84a"); oval(10.8, -39.4, .5, .6, "#1c1410"); limb([[7.4, -42], [13.4, -41]], "#4c5a3a", 1.7);
    const x = 7 + Math.sin(-a + .4) * 13, y = -31 + Math.cos(a - .4) * 13;
    g.save(); g.translate(x, y); g.rotate(a + 1.1); limb([[0, 4], [0, -9]], "#6d4a2a", 3.4); limb([[0, -9], [0, -19]], "#7d5835", 7); for (const [px, py] of [[-3.6, -12], [3.6, -15], [-3, -19]]) limb([[px, py], [px * 1.8, py - 1]], "#c6cacf", 1.4); g.restore();
    limb([[7, -31], [(7 + x) / 2 + 2, (-31 + y) / 2 + 2], [x, y]], "#75865b", 5.6);
  }

  function giant(o) {
    facing(o);
    const s = o.step == null ? 0 : Math.sin(o.step * 6.283), bob = o.step == null ? 0 : Math.abs(Math.cos(o.step * 6.283)) * 1.4, lift = o.act == null ? 0 : o.act < .6 ? o.act / .6 : Math.max(0, 1 - (o.act - .6) / .15);
    const isHot = o.kind === "COLOSSUS", now = performance.now(), tone = isHot ? [82, 62, 58] : [128, 126, 118];
    const rock = (x, y, w, tall, light = 0) => { const c = k => `rgb(${tone.map(v => v + light + k).join(" ")})`; area([[x - w, y + tall * .2], [x - w * .7, y - tall * .8], [x + w * .1, y - tall], [x + w * .8, y - tall * .7], [x + w, y + tall * .3], [x + w * .4, y + tall], [x - w * .6, y + tall * .9]], c(0)); area([[x + w * .1, y - tall], [x + w * .8, y - tall * .7], [x + w, y + tall * .3], [x + w * .4, y + tall], [x + w * .2, y]], c(-30)); area([[x - w * .7, y - tall * .8], [x + w * .1, y - tall], [x - w * .1, y - tall * .5], [x - w * .6, y - tall * .3]], c(24)); };
    const moss = (x, y, w) => { if (isHot) { for (let i = 0; i < 4; i++) { const t = (now / 900 + i * .27 + x * .1) % 1, fx = x + (i - 1.5) * w * .5; oval(fx + Math.sin(now / 200 + i) * 1.4, y - t * w * 1.7, w * .42 * (1 - t), w * .6 * (1 - t), i % 2 ? "rgb(255 196 70 / .85)" : "rgb(255 108 36 / .8)"); } return; } oval(x, y, w, w * .4, "#6d8a3c"); oval(x - w * .3, y - w * .16, w * .5, w * .24, "#8aa850"); };
    rock(-8 - s * 5, -6 - Math.max(0, -s) * 3, 7, 7, -22); rock(-7 - s * 3, -17, 6, 6, -16);
    rock(8 + s * 5, -6 - Math.max(0, s) * 3, 7.4, 7); rock(7 + s * 3, -17, 6.4, 6);
    g.translate(0, -bob);
    rock(-17 - s * 2, -36 - lift * 8, 6, 8, -22); rock(-19 - s * 3, -22 - lift * 22, 6.4, 7, -18);
    rock(0, -28, 13, 9, -8); rock(0, -42, 17, 12); moss(-9, -52, 8); moss(3, -54, 6); limb([[-5, -46], [-1, -38], [-4, -32]], "rgb(255 170 70 / .75)", 1.3); limb([[6, -44], [4, -37]], "rgb(255 170 70 / .6)", 1.1);
    rock(6, -58, 7.4, 7, 8); moss(4, -64, 5); if (isHot) for (const line of [[[-12, -44], [-7, -36], [-9, -30], [-3, -24]], [[10, -46], [6, -39], [11, -33], [8, -25]], [[-3, -50], [1, -44], [-1, -39]], [[17, -40], [20, -32]], [[20, -24], [23, -18]], [[-19, -26], [-17, -19]], [[7, -20], [9, -12]], [[-7, -19], [-9, -10]]]) { limb(line, "rgb(255 92 24 / .55)", 3); limb(line, "#ffd05a", 1.1); }
    oval(6.4, -58.4, 1.5, 1.2, "#ffb63a"); oval(10.4, -58, 1.3, 1.1, "#ffb63a"); limb([[5, -54], [11, -54]], "#4a4640", 1.2);
    rock(18 + s * 2, -37 - lift * 10, 6.4, 8, 4); moss(18 + s * 2, -44 - lift * 10, 4); rock(21 + s * 3, -21 - lift * 32, 7.4, 7.6, 6);
  }

  /** An old oak that walks on its roots. */
  function treant(o) {
    facing(o);
    const s = o.step == null ? 0 : Math.sin(o.step * 6.283), now = performance.now(), sway = Math.sin(now / 900) * 1.2, lift = o.act == null ? 0 : o.act < .6 ? o.act / .6 : Math.max(0, 1 - (o.act - .6) / .15);
    const bark = "#5d4530", dark = "#433022", light = "#7a5e40", leaf = (x, y, r, k = 0) => { oval(x, y, r, r * .8, ["#3f6428", "#4f7a30", "#66933a"][k]); oval(x - r * .25, y - r * .25, r * .55, r * .4, ["#4f7a30", "#66933a", "#86b04a"][k]); };
    for (const [x, d] of [[-9, -1], [-3, 1], [4, -1], [10, 1]]) limb([[x * .5, -18], [x + d * s * 2, -8], [x * 1.7 + d * s * 4, -.6]], x % 2 ? dark : bark, 5.4);
    for (const [x, d] of [[-14, 1], [15, -1]]) limb([[x * .4, -14], [x * .8, -5], [x * 1.3 + d * s * 3, 0]], light, 3);
    limb([[-7, -40], [-17, -44 - lift * 10], [-21 - s, -28 - lift * 26]], dark, 5); for (const [x, y] of [[-24, -23], [-20, -21], [-17, -23]]) limb([[-21 - s, -28 - lift * 26], [x - s, y - lift * 32]], dark, 1.8);
    leaf(-15, -62 + sway, 12); leaf(12, -64 - sway, 13); leaf(0, -72 + sway * .5, 13);
    area([[-9, -10], [-8, -34], [-11, -52], [-3, -48], [2, -56], [5, -47], [12, -51], [9, -32], [11, -10]], bark); area([[4, -10], [5, -34], [5, -47], [12, -51], [9, -32], [11, -10]], dark); for (const line of [[[-5, -14], [-4, -26], [-6, -36]], [[1, -12], [2, -22]], [[-1, -42], [0, -48]]]) limb(line, light, 1.2);
    oval(-1, -38, 2.2, 1.7, "#1c120a"); oval(6, -38, 2.2, 1.7, "#1c120a"); oval(-1, -38, 1.2, 1, "#ffd84a"); oval(6, -38, 1.2, 1, "#ffd84a"); area([[-3, -30], [2, -32], [8, -30], [6, -25], [3, -27], [0, -25]], "#1c120a"); limb([[-4, -41.4], [1, -40]], dark, 1.6); limb([[9, -41.4], [5, -40]], light, 1.6);
    leaf(-9, -60 - sway, 9, 1); leaf(8, -58 + sway, 9, 1); leaf(-2, -66, 10, 1); leaf(4, -75 + sway, 7, 2); leaf(-13, -68, 6, 2); leaf(17, -67 - sway, 6, 2); for (const [x, y] of [[-6, -57], [12, -60], [2, -69], [-16, -60]]) oval(x, y, 1.2, 1.5, "#c98a2c");
    limb([[8, -40], [19, -42 - lift * 12], [22 + s, -25 - lift * 32]], bark, 5.4); limb([[9, -41], [18, -43 - lift * 12]], light, 1.2); for (const [x, y] of [[19, -19], [23, -17], [27, -20]]) limb([[22 + s, -25 - lift * 32], [x + s, y - lift * 38]], bark, 2);
  }

  /** Five heads on one body. */
  function hydra(o) {
    facing(o);
    const now = performance.now(), s = o.step == null ? 0 : Math.sin(o.step * 6.283), bite = o.act == null ? 0 : Math.max(0, Math.sin(o.act * 3.1416)), hide = "#2f6b5c", low = "#1f4a42", belly = "#b9c27a";
    g.beginPath(); g.moveTo(-12, -13); g.bezierCurveTo(-26, -9, -26, 0, -38, -5 + Math.sin(now / 450) * 3); g.lineWidth = 6; g.lineCap = "round"; g.strokeStyle = hide; g.stroke();
    limb([[-9, -11], [-12 - s * 3, -5], [-9 - s * 4, -.4]], low, 5); limb([[9, -11], [12 + s * 3, -5], [14 + s * 4, -.4]], low, 5);
    const neck = (i, isFar) => {
      const w = Math.sin(now / 620 + i * 1.7) * 2.6, lunge = bite * (i % 2 ? 1 : .45), bx = -2 + i * 3.4, x = [-7, 5, 15, 25, 31][i] + w + lunge * 7, y = [-50, -60, -52, -42, -28][i] + Math.cos(now / 540 + i) * 1.8 + lunge * 9, skin = isFar ? low : hide;
      g.beginPath(); g.moveTo(bx, -19); g.bezierCurveTo(bx - 3 + i * 2, -34, x - 12, y + 12, x - 3, y); g.lineWidth = 6.4; g.strokeStyle = skin; g.stroke(); if (!isFar) { g.beginPath(); g.moveTo(bx + 2, -18); g.bezierCurveTo(bx - 1 + i * 2, -33, x - 10, y + 13, x - 1.4, y + 1.6); g.lineWidth = 1.8; g.strokeStyle = belly; g.stroke(); }
      area([[x - 6, y - 3.4], [x + 2, y - 4.4], [x + 9.4, y - .8], [x + 9, y + .8], [x - 4, y + 2]], skin); area([[x - 4, y + 1.8], [x + 8, y + 1.4 + lunge * 3.4], [x + 6.4, y + 3 + lunge * 4], [x - 3, y + 4]], low); limb([[x + 5, y + .8], [x + 5.4, y + 2.4]], "#f4ecd4", .9);
      area([[x - 6, y - 3], [x - 11, y - 7.4], [x - 3, y - 4]], "#c9a23e"); oval(x + 2, y - 2, 1.2, .9, "#ffde4a"); oval(x + 2.3, y - 2, .5, .8, "#1c1410"); if (lunge > .3) oval(x + 11, y + 2, 2.4, 1.6, "rgb(176 230 90 / .8)");
    };
    neck(0, true); neck(2, true);
    oval(0, -15, 16, 10, hide); oval(5, -11, 10.4, 5.6, belly); for (let i = 0; i < 4; i++) limb([[-1 + i * 4, -14], [-1.6 + i * 4, -7.6]], "#8f9a56", .8); for (const [x, y] of [[-13, -21], [-7, -24.4], [-1, -25.6]]) area([[x - 2.6, y + 2], [x - 2, y - 4.4], [x + 2.4, y + 1.4]], "#c9a23e");
    limb([[-11, -11], [-15 + s * 3, -5], [-12 + s * 4, 0]], hide, 6); limb([[11, -11], [15 - s * 3, -5], [18 - s * 4, 0]], hide, 5.6);
    neck(1, false); neck(3, false); neck(4, false);
  }

  /** Gold and cloth for an animal that is grown up. */
  const pride = (o, long, tall) => { if (o.stage > 0) area([[-long * .5, -tall - 6.4], [long * .4, -tall - 6.4], [long * .5, -tall + 1.6], [-long * .6, -tall + 1.6]], o.colour); if (o.stage > 1) limb([[-long * .6, -tall + 1.4], [long * .5, -tall + 1.4]], "#f0c850", 1.3); };

  function tameWolf(o) {
    const [body, belly, low, back] = o.stage > 1 ? ["#4a4e5a", "#8f929c", "#3b3e48", "#2c2e37"] : ["#8d8a80", "#d8d2c0", "#77736a", "#5c5951"];
    beast(o, { long: 8, tall: 7, body, belly, legs: [low, back], neck: [1.14, .66], width: 1.1, head(x, y) {
      pride(o, 8, 7); limb([[-7, -9], [-12, -9.4], [-14.4, -12.6]], low, 3); oval(x + 1.2, y, 3.3, 2.6, body); area([[x + 2.6, y - 1.1], [x + 6.8, y + .6], [x + 2.4, y + 1.9]], belly); oval(x + 6.5, y + .5, .8, .7, "#1c1a1a");
      for (const e of [-.8, 1.4]) area([[x + e - 1.1, y - 1.6], [x + e, y - 5.4], [x + e + 1.2, y - 1.8]], low); oval(x + 2.6, y - .6, .6, .6, "#6ad0ff"); limb([[x - 2.6, y + 1.4], [x - .4, y + 3.4]], o.colour, 1.8); } });
  }
  function tameBear(o) {
    beast(o, { long: 11.5, tall: 8, body: "#8a5f3a", belly: "#6d4826", legs: ["#74502f", "#573a20"], neck: [1.05, .42], width: 2.6, head(x, y) {
      pride(o, 11, 9); if (o.stage > 1) { area([[x - 2.6, y - 4.4], [x + 3.4, y - 4.6], [x + 4.4, y - .6], [x - 2.4, y]], "#b6bcc2"); limb([[-9, -17], [-2, -18.6], [6, -17]], "#b6bcc2", 2.6); }
      oval(x + 1.5, y, 4.6, 4.2, "#8a5f3a"); oval(x + 5.4, y + 1.2, 2.6, 2, "#c0986c"); oval(x + 7.4, y + .6, .9, .8, "#1c1410"); oval(x + 3, y - 1, .6, .6, "#1c1410"); for (const e of [-1.4, 1.8]) { oval(x + e, y - 3.8, 1.6, 1.6, "#6d4826"); oval(x + e, y - 3.8, .8, .8, "#c0986c"); } limb([[x - 3.4, y + 2.6], [x - .8, y + 4.6]], o.colour, 2); } });
  }
  function stag(o) {
    const glow = .3 + Math.sin(performance.now() / 700) * .1; if (o.stage > 0) { g.fillStyle = `rgb(210 240 255 / ${glow * .5})`; g.beginPath(); g.ellipse(0, -11, 19, 15, 0, 0, 7); g.fill(); }
    beast(o, { long: 8.6, tall: 10, body: "#f0ece2", belly: "#ffffff", legs: ["#dcd6c8", "#bdb7a9"], neck: [1.2, 1.05], head(x, y) {
      pride(o, 7, 10); oval(x + 1.6, y, 3.1, 2, "#f0ece2", .3); oval(x + 4, y + .7, 1, .8, "#6d5a48"); oval(x + 2, y - .5, .5, .6, "#3a5a78");
      const horn = o.stage > 1 ? "#f0c850" : "#cdbb98"; if (o.stage) for (const k of [0, 1.7]) { limb([[x - .4 + k, y - 1.5], [x - 2.4 + k * 1.6, y - 6.6], [x + k * 2.4, y - 10.4]], horn, 1.1); limb([[x - 1.8 + k * 1.3, y - 5], [x - 4.6 + k * 1.6, y - 7.6]], horn, .9); limb([[x - 1.6 + k * 1.7, y - 7.8], [x + 2.4 + k * 1.4, y - 8.6]], horn, .9); }
      else for (const k of [0, 1.8]) oval(x - .6 + k, y - 2.6, .8, 1.8, "#dcd6c8"); limb([[x - 2.6, y + 2], [x, y + 3.2]], o.colour, 1.5); oval(-9.4, -11.6, 1.8, 1.4, "#fff"); } });
  }
  function falcon(o) {
    facing(o); const now = performance.now(), flap = Math.sin(now / 95) * (o.stage > 1 ? .75 : 1), y = -26 + Math.sin(now / 420) * 2.4 + (o.act == null ? 0 : Math.max(0, Math.sin(o.act * 3.14)) * 15), dark = o.stage > 1 ? "#3c4a68" : "#6b4a30", pale = o.stage > 1 ? "#b9d2ee" : "#e0c8a0";
    const wing = (k, colour) => { area([[1, y - 1], [-4 * k, y - 4 - flap * 8], [-12 * k, y - 3 - flap * 13], [-10 * k, y + 1 - flap * 7], [-5, y + 2]], colour); limb([[1, y - 1], [-4 * k, y - 4 - flap * 8], [-12 * k, y - 3 - flap * 13]], dark, 1); };
    wing(.72, dark); area([[-6, y], [-13, y - 1.6], [-12.4, y + 2.6]], dark); oval(0, y, 6.4, 3, pale); oval(-1, y - 1, 5.6, 2, dark); oval(6, y - 1.8, 2.6, 2.3, dark); oval(6.8, y - 1.2, 1.6, 1.2, pale); area([[8, y - 2], [11, y - .8], [8, y]], "#f0b83a"); oval(6.8, y - 2.4, .5, .5, "#fff"); limb([[-1, y + 2.8], [-1.4, y + 5]], "#f0b83a", .9); if (o.stage > 0) limb([[3.4, y - 2.4], [3.8, y + 1.2]], o.colour, 1.7); wing(1, o.stage > 1 ? "#5a6e96" : "#8d6642");
  }
  function griffin(o) {
    const flap = Math.sin(performance.now() / (o.step == null ? 620 : 210)), body = "#c8964a", feather = o.stage > 1 ? "#f4e6c0" : "#e8dcc4";
    beast(o, { long: 11, tall: 10, body, belly: "#a87834", legs: ["#b08240", "#8a6430"], neck: [1.1, .8], width: 1.7, head(x, y) {
      limb([[-10, -13], [-17, -11], [-18, -17]], "#b08240", 1.8); oval(-18, -18, 2, 2.4, "#7a5226"); pride(o, 9, 10);
      const wing = (k, colour) => { const up = 13 + flap * 7; area([[3, -14], [-3 * k, -15 - up], [-19 * k, -19 - up], [-17 * k, -12 - up * .6], [-13 * k, -9 - up * .5], [-6, -11]], colour); for (let i = 1; i < 4; i++) limb([[-1 - i * 1.6, -14], [-(5 + i * 4) * k, -13 - up * (.9 - i * .08)]], "rgb(110 80 40 / .5)", .7); };
      wing(.7, "#b9a888"); oval(x - 1, y + 2, 4.4, 5, feather); oval(x + 1.6, y - 1.6, 4, 3.6, feather); area([[x + 4.4, y - 3], [x + 9, y - .4], [x + 7.6, y + 2], [x + 4.4, y + .8]], "#e8a83a"); oval(x + 3, y - 2.4, .7, .7, "#1c1410"); area([[x - 1, y - 4.4], [x - 2.6, y - 8.6], [x + 1.4, y - 5]], feather); if (o.stage > 1) area([[x - 1.6, y - 4.6], [x - 1.4, y - 9], [x + .4, y - 6.8], [x + 1.8, y - 9.6], [x + 3.2, y - 6.8], [x + 5, y - 9], [x + 4.8, y - 4.6]], "#f0c850"); wing(1, feather); } });
  }

  function dragon(o) {
    facing(o);
    const now = performance.now(), s = o.step == null ? 0 : Math.sin(o.step * 6.283), flap = Math.sin(now / (o.step == null && o.act == null ? 700 : 260)), breath = o.act == null ? 0 : Math.max(0, Math.sin(o.act * 3.1416)), isOwn = o.kind === "DRAKE", hide = isOwn ? "#3f7a52" : "#46424c", low = isOwn ? "#2a5638" : "#322f38";
    const wing = (x, y, k, membrane, bone) => { const up = 26 + flap * (o.isFlying ? 24 : 9), tip = [x - 30 * k, y - up - 6], mid = [x - 8 * k, y - up - 12]; area([[x, y], mid, tip, [x - 34 * k, y - up + 16], [x - 25 * k, y - up + 17], [x - 24 * k, y - up + 27], [x - 15 * k, y - up + 24], [x - 12 * k, y - 2]], membrane); for (const end of [tip, [x - 34 * k, y - up + 16], [x - 24 * k, y - up + 27]]) limb([mid, end], bone, 1.2); limb([[x, y], mid], bone, 2.6); };
    g.beginPath(); g.moveTo(-14, -16); g.bezierCurveTo(-30, -10, -34, -2, -47, -9 + Math.sin(now / 500) * 3); g.lineWidth = 5.4; g.lineCap = "round"; g.strokeStyle = hide; g.stroke(); const ty = -9 + Math.sin(now / 500) * 3; area([[-45, ty - 1], [-54, ty - 6], [-52, ty + 4]], "#c2552a");
    wing(3, -26, .8, isOwn ? "#a8782a" : "#7a3220", isOwn ? "#2a5638" : "#2a272f");
    if (o.isFlying) { limb([[-9, -14], [-19, -9], [-28, -11]], low, 4.6); limb([[11, -14], [6, -7.4], [0, -8]], low, 4); }
    else { limb([[-9, -14], [-11 - s * 3, -7], [-8 - s * 4, -.6]], low, 5); limb([[11, -14], [13 + s * 3, -7], [15 + s * 4, -.6]], low, 4.4); }
    oval(0, -19, 19, 10, hide); oval(3, -14.6, 14, 5, "#d07a34"); for (let i = 0; i < 5; i++) limb([[-6 + i * 4.4, -17.6], [-7 + i * 4.4, -11.4]], "#a85a26", .8);
    if (o.isFlying) { limb([[-13, -15], [-22, -11.4], [-31, -14]], hide, 5.4); limb([[14, -15], [10, -8.4], [4, -9.6]], hide, 4.6); }
    else { limb([[-13, -15], [-16 + s * 3, -7], [-12 + s * 4, -.2]], hide, 6); limb([[14, -15], [18 - s * 3, -7], [20 - s * 4, -.2]], hide, 5.2); }
    const hx = 31 + breath * 5, hy = -40 + breath * 7;
    g.beginPath(); g.moveTo(13, -21); g.bezierCurveTo(26, -22, 20, -38, hx - 4, hy); g.lineWidth = 8.4; g.strokeStyle = hide; g.stroke(); g.beginPath(); g.moveTo(17, -18.6); g.bezierCurveTo(28, -21, 23.4, -35, hx - 1.4, hy + 2.6); g.lineWidth = 2.6; g.strokeStyle = "#d07a34"; g.stroke();
    for (const [x, y] of [[-12, -27], [-5, -29.6], [2, -30], [9, -28.4], [16.4, -27]]) area([[x - 2.4, y + 1.6], [x - 1.4, y - 4.4], [x + 2.4, y + 1.6]], "#c2552a");
    area([[hx - 6, hy - 4], [hx + 3, hy - 5], [hx + 13, hy - .6], [hx + 12.4, hy + 1.6], [hx - 4, hy + 3]], hide); area([[hx - 4, hy + 2.6], [hx + 11, hy + 2.4 + breath * 4], [hx + 9, hy + 4 + breath * 5], [hx - 3, hy + 5]], low); if (breath > .2) oval(hx + 9, hy + 3 + breath * 2, 3.4, 2, "#ffb03a");
    for (const y of [-4, -2]) limb([[hx - 4, hy + y], [hx - 13, hy + y - 5]], "#e6dcc2", 1.7); oval(hx + 3.4, hy - 2.2, 1.4, 1, "#ffd84a"); limb([[hx + 3.6, hy - 3], [hx + 3.6, hy - 1.4]], "#1c1410", .7);
    if (isOwn) limb([[16, -24.6], [22, -20.4]], o.colour, 3);
    wing(-1, -27, 1, isOwn ? "#d8a240" : "#a2472a", isOwn ? "#356a48" : "#3a3640");
  }

  /** A horse in front of a cart. A cart on its way home has gold in it. */
  function cart(o) {
    facing(o);
    const phase = o.step == null ? .4 : o.step * 6.283, colour = o.colour, isFull = o.load != null, ahead = { ...o, heading: 0 };
    const wheel = (x, y, r) => { oval(x, y, r, r, "#3c2917"); oval(x, y, r * .74, r * .74, "#a5774a"); for (let i = 0; i < 4; i++) limb([[x - Math.cos(phase + i * .785) * r * .8, y - Math.sin(phase + i * .785) * r * .8], [x + Math.cos(phase + i * .785) * r * .8, y + Math.sin(phase + i * .785) * r * .8]], "#4a3420", 1); oval(x, y, 1.1, 1.1, "#c6cacf"); };
    g.save(); g.translate(14, 0); g.scale(.82, .82);
    beast(ahead, { long: 11, tall: 12.5, width: 1.4, body: "#7d5636", belly: "#64432a", legs: ["#5f3f26", "#482e1b"], neck: [1.12, .9], head(x, y) {
      oval(x + 2, y, 4, 2.2, "#7d5636", .55); area([[x - 1.6, y - 2], [x - .6, y - 5], [x + .6, y - 2.2]], "#64432a"); limb([[x - 2, y - 2], [x - 5, y + 5]], "#2e1c10", 2.4); limb([[-11, -16], [-14, -11], [-14.4, -5]], "#2e1c10", 2.4); limb([[7, -20], [6, -9]], "#4a3018", 2); } });
    g.restore();
    wheel(-9, -5.6, 5.4); limb([[-2, -9], [21, -11.4]], "#5e4228", 1.8);
    area([[-23, -17], [1, -17], [-1, -8], [-21, -8]], "#8a6238"); area([[-23, -17], [1, -17], [.8, -14.8], [-22.6, -14.8]], "#b98048"); for (const x of [-17, -11, -5]) limb([[x, -16], [x + .4, -8.6]], "rgb(50 32 16 / .45)", .8);
    if (isFull) {
      area([[-20, -17], [-19, -24], [-8, -24], [-7, -17]], "#6d4522"); area([[-20, -17], [-19, -24], [-17.6, -24], [-18, -17]], "#e0b24a"); area([[-9.6, -17], [-9.8, -24], [-8, -24], [-7, -17]], "#e0b24a"); for (let i = 0; i < 6; i++) oval(-17.4 + i * 1.8, -24.6 - i % 2, 1.5, 1.2, "#ffe08a"); oval(-3.6, -19, 3.4, 3.2, "#c9b58a");
    } else { area([[-22, -17], [-19, -26], [-6, -27.6], [0, -17]], "#e6d9b8"); area([[-10, -27.2], [-6, -27.6], [0, -17], [-6, -17]], "#c2b28c"); }
    area([[-23, -17], [-15.6, -17], [-16, -11.6], [-19.4, -9.6], [-22.4, -11.6]], colour);
    wheel(-13, -3.6, 5.8);
  }

  /** The numbers of a ship: half of its length, the height of its side, its colours, and its sails as [place, width, height]. */
  const RIGS = {
    FISHING_BOAT: { long: 16, side: 6, wood: "#8a6238", rim: "#c08f5a", masts: [[1, 11, 22]], sail: "#e6d9b8" },
    MERCHANT_SHIP: { long: 28, side: 12, wood: "#7d5432", rim: "#d8b25c", masts: [[-2, 25, 38]], sail: "#efe4c8" },
    GALLEY: { long: 33, side: 8, wood: "#6d4a2a", rim: "owner", masts: [[1, 25, 38]], sail: "owner", oars: 7, ram: true },
    GALLEON: { long: 39, side: 17, wood: "#5e4028", rim: "#e8c766", masts: [[-19, 17, 44], [2, 26, 58], [22, 17, 42]], sail: "#f0e8d2", ports: 5, castle: 9 },
    PIRATE: { long: 30, side: 10, wood: "#3f2c22", rim: "#6b4a34", masts: [[-7, 24, 40]], sail: "#2c2628", oars: 5, isTorn: true },
  };

  /** Ships look to the left or to the right, and they rock on the water. */
  function ship(o) {
    const { long, side, wood, rim, masts, sail, oars = 0, ports = 0, castle = 4, ram, isTorn } = RIGS[o.kind], now = performance.now(), isMoving = o.step != null, seed = (o.id ?? 0) * 1.3, rock = Math.sin(now / 900 + seed), colour = rim === "owner" ? o.colour : rim;
    facing(o);
    // The water around the hull, and the way behind it.
    for (const [k, a] of [[1.12, .16], [.96, .24]]) oval(0, 1, long * k, long * .25 * k, `rgb(16 44 60 / ${a})`);
    if (isMoving) for (let i = 0; i < 4; i++) { const t = (now / 1100 + i / 4) % 1; g.strokeStyle = `rgb(236 246 246 / ${.6 * (1 - t)})`; g.lineWidth = 1.4; g.beginPath(); g.moveTo(-long * .8 - t * long * .8, -1 - t * 4); g.quadraticCurveTo(-long * .7 - t * long * .7, 1, -long * .8 - t * long * .8, 3 + t * 6); g.stroke(); }
    g.translate(0, rock * .7); g.rotate(rock * .018);
    const bow = long, stern = -long * .92, deck = x => -side - (Math.abs(x) / long) ** 2 * side * .5;
    if (oars) for (let i = 0; i < oars; i++) { const x = -long * .62 + i * long * 1.2 / oars, sweep = isMoving ? Math.sin(now / 260) * 4 : 0; limb([[x, -side * .55], [x - 3 + sweep, 4.4]], "#b98f5c", 1.1); }
    // Masts and sails stand behind the side of the ship.
    for (const [x, wide, tall] of masts) {
      const top = deck(x) - tall, fill = isMoving ? 4.6 : 1.8, y0 = top + 3, y1 = deck(x) - (wide > 14 ? 9 : 5), cloth = sail === "owner" ? o.colour : sail;
      limb([[x, deck(x) + 2], [x, top - 3]], "#5a3f26", wide > 14 ? 2 : 1.4);
      const shape = () => { g.beginPath(); g.moveTo(x - wide * .5, y0); g.lineTo(x + wide * .5, y0); g.quadraticCurveTo(x + wide * .5 + fill, (y0 + y1) / 2, x + wide * .46, y1); if (isTorn) { g.lineTo(x + wide * .26, y1 - 5); g.lineTo(x + wide * .1, y1 + 1); g.lineTo(x - wide * .14, y1 - 4); } else g.quadraticCurveTo(x, y1 - 3, x - wide * .46, y1); g.quadraticCurveTo(x - wide * .5 + fill, (y0 + y1) / 2, x - wide * .5, y0); g.closePath(); };
      shape(); g.fillStyle = cloth; g.fill();
      g.save(); shape(); g.clip();
      if (sail === "owner") for (const k of [-.3, 0, .3]) area([[x + wide * k - 2, y0], [x + wide * k + 1.6, y0], [x + wide * k + 1.6 + fill, y1], [x + wide * k - 2 + fill, y1]], "rgb(255 246 222 / .72)");
      else if (!isTorn) area([[x - wide, (y0 + y1) / 2 - 3], [x + wide, (y0 + y1) / 2 - 3], [x + wide, (y0 + y1) / 2 + 4], [x - wide, (y0 + y1) / 2 + 4]], o.colour);
      else { oval(x + 1.6, (y0 + y1) / 2 - 1, 4.4, 4.6, "#d8cdb4"); oval(x + .2, (y0 + y1) / 2 - 1.6, 1.1, 1.3, "#2c2628"); oval(x + 3.4, (y0 + y1) / 2 - 1.6, 1.1, 1.3, "#2c2628"); limb([[x - 3.4, (y0 + y1) / 2 + 7], [x + 6.4, (y0 + y1) / 2 + 3.4]], "#d8cdb4", 1.4); limb([[x + 6.4, (y0 + y1) / 2 + 7], [x - 3.4, (y0 + y1) / 2 + 3.4]], "#d8cdb4", 1.4); }
      area([[x + wide * .16, y0], [x + wide, y0], [x + wide, y1], [x + wide * .22, y1]], "rgb(40 24 10 / .13)"); g.restore();
      limb([[x - wide * .54, y0], [x + wide * .54, y0]], "#6d4a2a", 1.5);
      const wave = Math.sin(now / 240 + seed) * 1.4; area([[x, top - 3], [x - 9, top - 1.4 + wave], [x, top + 1]], o.colour);
    }
    // The hull, from the back to the front.
    const hull = () => { g.beginPath(); g.moveTo(stern, deck(stern) - castle * .6); g.quadraticCurveTo(0, -side * .72, bow + 2, deck(bow) - 2); g.quadraticCurveTo(bow * .92, 1, bow * .62, 3); g.quadraticCurveTo(0, 6, stern * .8, 3); g.quadraticCurveTo(stern * 1.02, 0, stern, deck(stern) - castle * .6); g.closePath(); };
    hull(); g.fillStyle = wood; g.fill(); g.save(); hull(); g.clip();
    for (let i = 1; i < side / 2.6; i++) { g.strokeStyle = "rgb(24 14 6 / .32)"; g.lineWidth = .7; g.beginPath(); g.moveTo(stern - 2, deck(stern) - castle * .6 + i * 3.4); g.quadraticCurveTo(0, -side * .72 + i * 3, bow + 2, deck(bow) - 2 + i * 3.4); g.stroke(); }
    area([[stern - 4, 1], [bow + 4, 1], [bow + 4, 8], [stern - 4, 8]], "rgb(10 34 48 / .5)"); g.restore();
    if (castle > 4) { area([[stern - 1, deck(stern) - castle], [stern + 17, deck(stern) - castle + 3], [stern + 17, -side * .8], [stern + 1, -side]], "#6f4d30"); for (const x of [3, 8, 13]) area([[stern + x, deck(stern) - 4], [stern + x + 2.6, deck(stern) - 3.6], [stern + x + 2.6, deck(stern)], [stern + x, deck(stern) - .4]], "#ffd873"); limb([[stern - 1, deck(stern) - castle], [stern + 17, deck(stern) - castle + 3]], colour, 1.8); }
    g.beginPath(); g.moveTo(stern, deck(stern) - castle * .6); g.quadraticCurveTo(0, -side * .72, bow + 2, deck(bow) - 2); g.strokeStyle = colour; g.lineWidth = 2; g.lineCap = "round"; g.stroke();
    if (ram) { area([[bow - 3, -2], [bow + 8, 1], [bow - 5, 3]], "#c8952c"); for (let i = 0; i < 5; i++) { const x = -long * .5 + i * long * .24; oval(x, -side * .78, 2.9, 3, "#6d4a2a"); oval(x, -side * .78, 2.2, 2.3, i % 2 ? "#e8dcb8" : o.colour); } }
    if (ports) for (let i = 0; i < ports; i++) { const x = -long * .4 + i * long * .24; area([[x, -side * .56], [x + 4, -side * .56], [x + 4, -side * .3], [x, -side * .3]], "#1d130b"); limb([[x + 2, -side * .42], [x + 2, -side * .42 + 3]], "#565b62", 1.6); if (o.act != null && o.act > .6 && o.act < .74) { oval(x + 2, -side * .1, 4.4, 3.4, "#ffd873"); oval(x + 2, side * .2, 5, 3.6, "rgb(220 214 204 / .65)"); } }
    if (o.kind === "MERCHANT_SHIP") for (const [x, c] of [[-17, "#c9b58a"], [-11, "#a87a4a"], [9, "#c9b58a"], [15, "#8d6640"]]) { area([[x - 3, deck(x) - 4], [x + 3, deck(x) - 4], [x + 3, deck(x) + 2.6], [x - 3, deck(x) + 2.6]], c); if (o.load != null) oval(x, deck(x) - 4.4, 3, 1.4, "#ffe08a"); }
    if (o.kind === "FISHING_BOAT") {
      if (o.load != null) for (let i = 0; i < 4; i++) oval(-10 + i * 2.6, -7.6 - i % 2, 2, .9, "#c3d2d8", .3);
      oval(-5, -11.6, 2.2, 2.4, "#d9a877"); area([[-8, -9.6], [-2, -9.6], [-1.6, -5], [-8.4, -5]], "#b99a68"); area([[-8, -13], [-2, -13], [-3.6, -15], [-6.4, -15]], "#d8c08a");
      if (o.act != null) { const t = Math.sin(o.act * 3.1416), x = 13 + t * 8; limb([[-3, -9], [x, -12 + t * 9]], "#d9c9a0", .8); g.strokeStyle = "rgb(226 214 178 / .85)"; g.lineWidth = .7; for (let i = 0; i < 4; i++) { g.beginPath(); g.moveTo(x - 6 + i * 4, -8 + t * 9); g.lineTo(x - 5 + i * 3.4, 3); g.stroke(); } oval(x, 3.6, 7, 2.4, "rgb(236 246 246 / .5)"); }
      else limb([[-3, -9], [9, -15]], "#7d5a36", 1);
    }
  }

  const TAME = { TAME_WOLF: tameWolf, FALCON: falcon, TAME_BEAR: tameBear, WHITE_STAG: stag, GRIFFIN: griffin, DRAKE(o) { g.scale(.52, .52); dragon(o); } };

  function draw(context, o) {
    g = context;
    g.save();
    if (SHIPS.has(o.kind)) { ship(o); g.restore(); return; }
    const isRider = RIDERS.has(o.kind), isMachine = MACHINES.has(o.kind), size = BODIES[o.kind], isBeast = isRider || Boolean(size) && !OUTFITS[o.kind];
    if (o.hero && o.glow) { g.strokeStyle = `rgb(${GLOW[o.glow]} / .85)`; g.lineWidth = 1.6; g.beginPath(); g.ellipse(0, 0, 12, 6, 0, 0, 7); g.fillStyle = `rgb(${GLOW[o.glow]} / .2)`; g.fill(); g.stroke(); }
    const wide = isMachine ? 20 : isRider ? 15 : size ? size.wide * .86 : 7;
    if (!o.isFlying) oval(isBeast ? 3 : 2.4, .3, wide, isMachine ? 7 : size ? wide * .33 : isBeast ? 4 : 2.8, "rgb(16 16 6 / .32)");
    if (size?.scale) g.scale(size.scale, size.scale);
    if (TAME[o.kind]) { const k = GROWN[o.stage ?? 1]; g.scale(k, k); o = { stage: 1, ...o }; TAME[o.kind](o); g.restore(); return; }
    if (o.hero) g.scale(1.22, 1.22);
    if (o.kind === "DEER") beast(o, { long: 8, tall: 9, body: "#a87a4a", belly: "#dcc39a", legs: ["#8a6038", "#6f4c2c"], neck: [1.2, 1.05], head(x, y) {
      oval(x + 1.6, y, 2.9, 1.9, "#a87a4a", .3); oval(x + 3.8, y + .7, 1, .8, "#4a3220"); limb([[x - .4, y - 1.4], [x - 1.6, y - 5.4], [x + .6, y - 8]], "#d8c39c", 1); limb([[x + .8, y - 1.6], [x + 1.4, y - 5.8], [x + 4, y - 7.6]], "#d8c39c", 1); limb([[x - 1.4, y - 5], [x - 3.6, y - 6.8]], "#d8c39c", .9);
      oval(-9, -11, 1.6, 1.2, "#efe2c6"); } });
    else if (o.kind === "WOLF") beast(o, { long: 7.5, tall: 6.5, body: "#6f7178", belly: "#a5a49e", legs: ["#5c5e66", "#45474e"], neck: [1.15, .62], head(x, y) {
      oval(x + 1.4, y, 2.9, 2.2, "#6f7178"); area([[x + 2.6, y - 1.1], [x + 6.4, y + .5], [x + 2.4, y + 1.6]], "#8d8d90"); oval(x + 6.2, y + .4, .7, .6, "#1c1a1a"); area([[x - .4, y - 1.4], [x + .3, y - 4.6], [x + 1.6, y - 1.9]], "#55575e"); oval(x + 2.4, y - .6, .5, .5, "#f0c040");
      limb([[-7, -8.6], [-12, -6.8], [-13.4, -4.2]], "#5c5e66", 2.4); } });
    else if (BEASTS[o.kind]) beast(o, BEASTS[o.kind]);
    else if (o.kind === "SPIDER" || o.kind === "SPIDER_QUEEN") spider(o);
    else if (o.kind === "TROLL") troll(o);
    else if (o.kind === "STONE_GIANT" || o.kind === "COLOSSUS") giant(o);
    else if (o.kind === "TREANT") treant(o);
    else if (o.kind === "HYDRA") hydra(o);
    else if (o.kind === "DRAGON") dragon(o);
    else if (o.kind === "CART") cart(o);
    else if (isMachine) machine(o);
    else if (isRider) {
      const isCamel = o.kind === "CAMEL_ARCHER", isKnight = o.kind !== "SCOUT" && !isCamel, coat = { SCOUT: ["#8a5a34", "#744a2a", "#6f4626", "#54351d"], KNIGHT: ["#5a4436", "#463428", "#4a372c", "#33251c"], ROYAL_KNIGHT: ["#e2dccc", "#c2baa6", "#cbc3b0", "#9f9784"], LANCER: ["#a3643a", "#824c2a", "#8a5230", "#643a20"], CAMEL_ARCHER: ["#c89a5e", "#a87c46", "#b0854c", "#8a6636"] }[o.kind];
      g.save();
      beast(o, { long: 12, tall: 13.5, width: 1.4, body: coat[0], belly: coat[1], legs: [coat[2], coat[3]], neck: isCamel ? [1.3, 1.25] : [1.12, 1], head(x, y) {
        if (isCamel) { oval(-8, -19.4, 5.4, 5.6, coat[0]); oval(-9, -21, 2.6, 2.4, coat[1]); limb([[x - 1, y + 1], [x - 4, y + 9]], coat[1], 1.6); }
        if (isKnight) { area([[-13, -20], [9, -20], [12, -13], [10, -4.4], [4, -7], [-2, -4.4], [-8, -7], [-13, -4.4]], o.colour); limb([[10, -4.6], [4, -7.2], [-2, -4.6], [-8, -7.2], [-13, -4.6]], o.kind === "KNIGHT" ? "#e8dcb8" : "#f0c850", 1.2); }
        oval(x + 2, y, 4, 2.2, coat[0], .55); if (isKnight) area([[x - 1, y - 2.6], [x + 3.4, y - 1.8], [x + 5.4, y + 1.4], [x + 1, y - .2]], "#b6bcc2"); area([[x - 1.6, y - 2], [x - .6, y - 5], [x + .6, y - 2.2]], coat[1]); limb([[x - 2, y - 2], [x - 5, y + 5]], "#2e1c10", 2.4); limb([[-12, -17], [-16, -12], [-16.4, -5]], "#2e1c10", 2.8);
        area([[-5, -21.6], [4, -21.6], [5, -11.4], [-6, -11.4]], o.colour); limb([[0, -20], [2, -10.4]], "#4a3826", 2.6); } });
      g.restore();
      if (o.isAlone) { g.restore(); return; }
      g.translate(-1, -13.5); g.scale(.86, .86); const isRiding = { ...o, kind: isKnight || isCamel ? o.kind : "MILITIA", step: null };
      g.beginPath(); g.rect(-40, -60, 90, 52); g.clip(); person(isRiding);
    } else person(o);
    g.restore();
  }

  return { draw, RIDERS, MACHINES, SHIPS, HEROES, BODIES };
})();
