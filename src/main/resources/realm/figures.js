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

  const OUTFITS = {
    VILLAGER: { tunic: "#b99a68", shade: "#8f7347", hat: "hair", hair: "#5a3a20" },
    MILITIA: { tunic: "owner", shade: null, hat: "helmet", mail: true, shield: "round", weapon: "sword" },
    SPEARMAN: { tunic: "owner", shade: null, hat: "cap", shield: "tall", weapon: "spear" },
    ARCHER: { tunic: "#5d7040", shade: "#43542c", hat: "hood", weapon: "bow" },
    BANDIT: { tunic: "#5b3f35", shade: "#402a22", hat: "mask", weapon: "axe", hair: "#2a1c14" },
    BANDIT_ARCHER: { tunic: "#4d4a3c", shade: "#36342a", hat: "mask", weapon: "bow", hair: "#2a1c14" },
  };

  function tool(name, x, y, angle) {
    g.save(); g.translate(x, y); g.rotate(angle);
    if (name === "sword") { limb([[0, 1], [0, -11]], "#e3e6ea", 1.7); limb([[-2, 0], [2, 0]], "#b48a3a", 1.4); limb([[0, 0], [0, 2.4]], "#5a3a20", 1.6); }
    else if (name === "spear") { limb([[0, 9], [0, -15]], "#7d5a36", 1.2); area([[-1.5, -14], [0, -19.5], [1.5, -14]], "#dfe3e7"); }
    else if (name === "axe") { limb([[0, 2], [0, -9.5]], "#7d5a36", 1.3); area([[-.4, -10], [4.6, -11.4], [4.6, -5.8], [-.4, -7]], "#c6cacf"); }
    else if (name === "pick") { limb([[0, 2], [0, -9.5]], "#7d5a36", 1.3); g.beginPath(); g.moveTo(-5, -7.4); g.quadraticCurveTo(0, -12, 5.4, -7.4); g.strokeStyle = "#aeb4ba"; g.lineWidth = 1.6; g.stroke(); }
    else if (name === "hammer") { limb([[0, 2], [0, -8]], "#7d5a36", 1.3); area([[-3, -10], [3, -10], [3, -6.6], [-3, -6.6]], "#8f959b"); }
    else if (name === "hoe") { limb([[0, 4], [0, -13]], "#7d5a36", 1.2); area([[0, -13], [5, -12], [4.6, -9.6], [0, -11.6]], "#aeb4ba"); }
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
    const look = OUTFITS[o.kind] ?? OUTFITS.VILLAGER, isBack = Math.sin(o.heading) < -.3;
    const tunic = look.tunic === "owner" ? o.colour : look.tunic, shade = look.shade ?? "rgb(0 0 0 / .28)";
    const swing = o.step == null ? 0 : Math.sin(o.step * 6.283), bob = o.step == null ? 0 : Math.abs(Math.cos(o.step * 6.283)) * 1.1;
    const lean = o.act == null ? 0 : o.tool === "bow" ? 0 : .1 + Math.max(0, Math.sin(o.act * 6.283)) * .12;
    g.scale(Math.cos(o.heading) < 0 ? -1 : 1, 1);
    // Legs.
    limb([[-1.3, -9], [-1.6 - swing * 3.2, -4.4], [-1.8 - swing * 4.4, -.6 - Math.max(0, -swing) * 1.6]], "#4a3826", 2.6);
    limb([[1.3, -9], [1.6 + swing * 3.2, -4.4], [1.8 + swing * 4.4, -.6 - Math.max(0, swing) * 1.6]], "#5d4730", 2.6);
    g.translate(0, -bob); g.rotate(lean);
    if (o.load != null && !isBack) burden(o.load, -5.4, -15.5);
    // The arm behind the body.
    const free = o.act != null && o.tool !== "bow" ? strike(o.act) * .8 : -swing * .7;
    limb([[-2.6, -17], [-2.6 + Math.sin(-free) * 5, -17 + Math.cos(free) * 6]], SKIN_DARK, 2);
    // Body.
    area([[-3.9, -18.6], [3.9, -18.6], [4.5, -12], [5.1, -7], [-5.1, -7], [-4.5, -12]], tunic);
    area([[.6, -18.6], [3.9, -18.6], [4.5, -12], [5.1, -7], [1.4, -7]], shade);
    if (look.mail) { area([[-3.9, -18.6], [3.9, -18.6], [4.2, -15.4], [-4.2, -15.4]], "#9aa0a6"); }
    if (o.kind === "VILLAGER") area([[-3.9, -18.6], [-1.6, -18.6], [2.4, -11.6], [-.2, -11.6]], o.colour); // a sash in the colour of the player
    limb([[-4.5, -11.4], [4.5, -11.4]], "#4a3018", 1.3);
    if (o.kind === "ARCHER") limb([[-3.4, -18], [3.6, -11.6]], o.colour, 1.8);
    if (o.load != null && isBack) burden(o.load, 0, -15);
    // Head.
    oval(.5, -21.8, 3.1, 3.4, isBack ? look.hair ?? "#5a3a20" : SKIN);
    if (!isBack) { oval(2, -21.9, .45, .55, "#2a1a10"); oval(-.6, -21.9, .4, .5, "#2a1a10"); }
    if (look.hat === "hair") area([[-2.9, -21.4], [-2.6, -24.6], [0, -25.9], [3, -24.9], [3.6, -22.9], [.4, -23.6], [-1.2, -21.4]], look.hair);
    else if (look.hat === "helmet") { area([[-3, -22], [-2.6, -25], [.5, -27.2], [3.6, -25], [4, -22.4]], "#b6bcc2"); area([[.5, -27.2], [3.6, -25], [4, -22.4], [1.4, -22.2]], "#878e96"); if (!isBack) limb([[1.8, -23.4], [1.8, -20.8]], "#9aa0a6", .9); }
    else if (look.hat === "cap") { area([[-3.2, -22.4], [-2, -25.6], [2.6, -25.6], [4.2, -22.4]], "#8a6a40"); limb([[-3.4, -22.4], [4.4, -22.4]], "#6a4c2a", 1.2); }
    else if (look.hat === "hood") area([[-3.4, -19], [-3.4, -23.6], [0, -26.4], [3.4, -24.6], [3.2, -23.2], [0, -23.8], [-1.4, -19]], "#43542c");
    else if (look.hat === "mask") { area([[-2.8, -22.6], [-2, -25.4], [2.6, -25.4], [3.7, -22.8]], look.hair); if (!isBack) area([[-2.4, -21.2], [3.6, -21.2], [2.6, -18.4], [-1.4, -18.4]], "#6b2f28"); }
    // Shield on the far arm, weapon in the near one.
    if (look.shield === "round") { oval(-3.4, -13.4, 4.1, 4.6, "#6d4a2a"); oval(-3.4, -13.4, 3.3, 3.8, o.colour); oval(-3.4, -13.4, 1.2, 1.3, "#d6d9dc"); }
    if (look.shield === "tall") { area([[-7, -17.4], [-.6, -17.4], [-.8, -11], [-3.8, -7], [-6.8, -11]], "#6d4a2a"); area([[-6.2, -16.6], [-1.4, -16.6], [-1.6, -11.2], [-3.8, -8.2], [-6, -11.2]], o.colour); limb([[-3.8, -16.6], [-3.8, -8.4]], "#e8dcb8", .9); }
    const held = o.tool ?? look.weapon;
    let angle = o.act != null ? strike(o.act) : held === "spear" ? -.5 : -.3 + swing * .5;
    if (held === "bow") {
      limb([[2.6, -17], [8, -17]], SKIN, 2.1); tool("bow", 9.6, -17, 0);
      if (o.act != null && o.act < .6) { limb([[-2.4, -17], [1.4 - o.act * 5, -17]], SKIN_DARK, 2); limb([[1 - o.act * 5, -17], [12, -17]], "#d9c9a0", .8); }
      return;
    }
    const hx = 2.8 + Math.sin(-angle + .5) * 6, hy = -17 + Math.cos(angle - .5) * 6;
    limb([[2.8, -17], [hx, hy]], SKIN, 2.2);
    if (held) tool(held, hx, hy, held === "spear" && o.act == null ? .06 : held === "spear" ? 1.4 : angle + 1.2 + (o.act == null ? -.9 : 0));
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

  function draw(context, o) {
    g = context;
    g.save();
    const isBeast = o.kind === "DEER" || o.kind === "WOLF" || o.kind === "SCOUT";
    oval(isBeast ? 3 : 2.4, .3, o.kind === "SCOUT" ? 15 : isBeast ? 12 : 7, isBeast ? 4 : 2.8, "rgb(16 16 6 / .32)");
    if (o.kind === "DEER") beast(o, { long: 8, tall: 9, body: "#a87a4a", belly: "#dcc39a", legs: ["#8a6038", "#6f4c2c"], neck: [1.2, 1.05], head(x, y) {
      oval(x + 1.6, y, 2.9, 1.9, "#a87a4a", .3); oval(x + 3.8, y + .7, 1, .8, "#4a3220"); limb([[x - .4, y - 1.4], [x - 1.6, y - 5.4], [x + .6, y - 8]], "#d8c39c", 1); limb([[x + .8, y - 1.6], [x + 1.4, y - 5.8], [x + 4, y - 7.6]], "#d8c39c", 1); limb([[x - 1.4, y - 5], [x - 3.6, y - 6.8]], "#d8c39c", .9);
      oval(-9, -11, 1.6, 1.2, "#efe2c6"); } });
    else if (o.kind === "WOLF") beast(o, { long: 7.5, tall: 6.5, body: "#6f7178", belly: "#a5a49e", legs: ["#5c5e66", "#45474e"], neck: [1.15, .62], head(x, y) {
      oval(x + 1.4, y, 2.9, 2.2, "#6f7178"); area([[x + 2.6, y - 1.1], [x + 6.4, y + .5], [x + 2.4, y + 1.6]], "#8d8d90"); oval(x + 6.2, y + .4, .7, .6, "#1c1a1a"); area([[x - .4, y - 1.4], [x + .3, y - 4.6], [x + 1.6, y - 1.9]], "#55575e"); oval(x + 2.4, y - .6, .5, .5, "#f0c040");
      limb([[-7, -8.6], [-12, -6.8], [-13.4, -4.2]], "#5c5e66", 2.4); } });
    else if (o.kind === "SCOUT") {
      g.save();
      beast(o, { long: 12, tall: 13.5, width: 1.4, body: "#8a5a34", belly: "#744a2a", legs: ["#6f4626", "#54351d"], neck: [1.12, 1], head(x, y) {
        oval(x + 2, y, 4, 2.2, "#8a5a34", .55); area([[x - 1.6, y - 2], [x - .6, y - 5], [x + .6, y - 2.2]], "#744a2a"); limb([[x - 2, y - 2], [x - 5, y + 5]], "#2e1c10", 2.4); limb([[-12, -17], [-16, -12], [-16.4, -5]], "#2e1c10", 2.8);
        area([[-5, -21.6], [4, -21.6], [5, -11.4], [-6, -11.4]], o.colour); limb([[0, -20], [2, -10.4]], "#4a3826", 2.6); } });
      g.restore();
      g.translate(-1, -13.5); g.scale(.86, .86); const isRiding = { ...o, kind: "MILITIA", step: null };
      g.beginPath(); g.rect(-20, -34, 40, 26); g.clip(); person(isRiding);
    } else person(o);
    g.restore();
  }

  return { draw };
})();
