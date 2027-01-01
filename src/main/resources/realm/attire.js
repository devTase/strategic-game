"use strict";
/* The look of the clothes for the heroes: a colour changes the coat, and a set changes the coat, the trim and the hat. All else stays as the hero has it. */
const Attire = {};
{
  /** A coat has the width of the body at its height: the shoulders, the belt, the end of the coat, and the end of a long one. */
  const wideAt = y => y < -12 ? 3.9 + (y + 18.6) * .09 : y < -7 ? 4.5 + (y + 12) * .12 : 5.1 + (y + 7) * .13;
  const darker = tone => `color-mix(in srgb, ${tone} 74%, black)`, GONE = { mail: false, sash: undefined, sleeves: false }, CREAM = "#efe6cd";
  const hairOf = look => look.hair ?? "#5a3f28", wasBald = look => look.hat === "bald";
  /** The hair that a hat leaves free. */
  function hair(p, look, isLow = false) {
    if (wasBald(look.own)) { p.limb([[-2.9, -21.6], [-2.2, -23.4]], hairOf(look), 1.9); return; }
    const isLong = ["long", "flowers", "circlet", "veil", "antlers", "highcrown", "tail", "braids"].includes(look.own.hat);
    p.area([[-3.1, isLong ? -15.6 : -20.2], [-3.5, -23.4], [-1, isLow ? -24.4 : -25.6], [2.6, isLow ? -24.4 : -25.4], [3.6, -23], [-.8, -22.8], [-1.4, isLong ? -16 : -20.8]], hairOf(look));
  }
  const bottom = look => look.long ? -1.8 : -7.2;

  /** What only a set has on its coat. The belt of the body is there already. */
  const COATS = {
    HARVEST_DRESS(p, look) {
      for (const x of [-2.6, 2.6]) p.limb([[x * .7, -18], [x, -12]], "#c8a24a", 1); p.limb([[-4.6, -11.3], [4.6, -11.3]], "#dca83c", 2.3);
      for (let i = 0; i < 6; i++) { const x = -4 + i * 1.6; p.limb([[x, -11.2], [x + .5, -9]], "#f0cb62", .8); p.oval(x + .5, -8.8, .6, 1, "#f6dc8a"); }
      for (const x of [-3.4, -.6, 2.4]) p.oval(x, bottom(look) + 1, .7, .6, "#c8452e");
    },
    LANTERN_WATCH(p, look) {
      p.limb([[.2, -18.4], [.4, bottom(look)]], "#1f242b", .9); for (const y of [-16.6, -14.6, -9.4]) p.oval(1.4, y, .5, .5, "#d8b25c");
      p.area([[-4, -18.8], [4, -18.8], [3.4, -16.8], [0, -15.8], [-3.6, -16.8]], "#2b323b");
      p.oval(-3.4, -8.6, 4.4, 4.4, "rgb(255 200 90 / .34)"); p.limb([[-3.4, -11.4], [-3.4, -10]], "#8a6a2a", .7); p.area([[-4.6, -10.2], [-2.2, -10.2], [-1.9, -7], [-4.9, -7]], "#8a6a2a");
      p.oval(-3.4, -8.5, .95, 1.1, "#ffe9a0");
    },
    TOURNEY_SILKS(p, look) {
      const end = bottom(look); p.area([[.1, -18.6], [3.9, -18.6], [4.5, -12], [5.1, -7], [wideAt(end), end], [.1, end]], "#34363c");
      p.area([[2.6, -18.6], [3.9, -18.6], [4.5, -12], [5.1, -7], [wideAt(end), end], [3.4, end]], "#25272c");
      p.area([[-3.2, -16.6], [-1.6, -18], [0, -16.6], [-1.6, -15.2]], "#34363c"); p.area([[.8, -14.6], [2.4, -16], [4, -14.6], [2.4, -13.2]], CREAM);
      p.limb([[-4.5, -11.3], [4.5, -11.3]], "#d8b25c", 1.5); const k = look.long ? 6 : 4;
      for (let i = 0; i < k; i++) { const x = -wideAt(end) + (i + .5) * wideAt(end) * 2 / k; p.area([[x - .9, end], [x + .9, end], [x, end + 1.7]], x < 0 ? CREAM : "#34363c"); }
    },
    LAMP_MINER(p, look) {
      p.area([[-3.6, -17], [-1.4, -17.4], [-1.2, -14.6], [-3.5, -14.2]], "#a87c4a"); p.area([[1, -10], [3.6, -10.2], [3.9, -7.6], [1.2, -7.4]], "#8f9468");
      for (const [x, y] of [[-3.5, -16.9], [-1.5, -17.2], [-1.3, -14.7], [-3.4, -14.4], [1.1, -9.9], [3.6, -10], [3.7, -7.8]]) p.oval(x, y, .35, .35, "#f0dcae");
      if (look.long) p.area([[-4.4, -5.6], [-2, -5.6], [-2, -3], [-4.8, -3]], "#a87c4a");
      p.limb([[-4.6, -11.6], [0, -10.9], [4.6, -11.6]], "#dcc28a", 1.9); for (let x = -4; x < 4.4; x += 1.3) p.limb([[x, -12], [x + .7, -10.6]], "#a8884e", .6);
      p.limb([[3.2, -11.2], [3.8, -7.6]], "#dcc28a", 1.2);
    },
    TITAN_HIDE(p, look) {
      for (let y = -17.4, r = 0; y < bottom(look) - .6; y += 2.5, r++) {
        const w = wideAt(y) - .5;
        for (let x = -w + (r % 2 ? 1.3 : 0); x <= w; x += 2.6) {
          p.area([[x - 1.4, y - 1], [x + 1.4, y - 1], [x + 1.2, y + .8], [x, y + 2], [x - 1.2, y + .8]], x > 1 ? "#4f5240" : r % 2 ? "#788060" : "#68704f");
          p.limb([[x - 1, y - .6], [x + .5, y - .6]], "rgb(226 232 190 / .35)", .5);
        }
      }
      p.limb([[-4.6, -11.3], [4.6, -11.3]], "#3c2c1c", 1.7); p.oval(.4, -11.3, 1.4, 1.3, "#d8cba4"); for (const x of [-3.9, 3.9]) p.oval(x, -18, 2, 1.5, "#6f8a3e");
    },
    HEARTH_KEEPER(p, look) {
      const end = bottom(look), seam = [[.3, -18.2], [-.4, -15], [.9, -12.6], [-.2, -9.6], [.6, -7.4], ...(look.long ? [[-.3, -4.4], [.4, -2]] : [])];
      p.limb(seam, "rgb(255 130 40 / .35)", 3.6); p.limb(seam, "#ff9a36", 1.3); p.limb(seam, "#fff0b8", .5);
      p.limb([[-wideAt(end), end], [wideAt(end), end]], "#ff9a36", .9); p.limb([[-4.5, -11.3], [-1, -11.3]], "#b8693c", 1.7); p.limb([[1.6, -11.3], [4.5, -11.3]], "#b8693c", 1.7);
      for (const x of [-3.5, 3.5]) p.oval(x, -18, 1.6, 1.2, "#b8693c");
    },
    CROWN_GARDENER(p, look) {
      const end = look.long ? -2.6 : -6.4; p.area([[-2.3, -16.6], [2.4, -16.6], [3, -11.4], [3.6, end], [-3.4, end], [-2.9, -11.4]], CREAM);
      p.area([[1, -16.6], [2.4, -16.6], [3, -11.4], [3.6, end], [1.6, end]], "#cfc5a8"); for (const x of [-2, 2]) p.limb([[x, -16.6], [x * 1.3, -18.6]], CREAM, .9);
      p.limb([[-4.4, -11.4], [4.4, -11.4]], "#8a5a30", 1.3); p.area([[-2, -10.2], [1.6, -10.2], [1.4, -7.6], [-1.8, -7.6]], "#ddd3b4"); p.limb([[-1, -9.8], [-1.3, -12.4]], "#4f7a3e", .7);
      p.oval(-1.3, -12.9, 1, .9, "#d8566e"); p.limb([[.6, -9.8], [.9, -11.8]], "#aeb4ba", .9);
    },
    MOONLIT_MASQUE(p, look) {
      const end = bottom(look);
      for (const [x, y, r] of [[-2.8, -16.6, .7], [2.4, -14.6, .6], [-.8, -13.4, .45], [-3.2, -9.4, .6], [1.4, -9, .7], [3.6, -11.6, .4], ...(look.long ? [[-3, -5, .6], [.6, -4, .7], [3.6, -5.6, .5]] : [])]) {
        p.limb([[x - r * 1.5, y], [x + r * 1.5, y]], "#eef2ff", .45); p.limb([[x, y - r * 1.5], [x, y + r * 1.5]], "#eef2ff", .45);
      }
      p.limb([[-wideAt(end), end], [wideAt(end), end]], "#c9d0e0", .9); p.limb([[-4.5, -11.3], [4.5, -11.3]], "#c9d0e0", 1.3); p.oval(-.3, -17.6, 1.5, 1.4, "#e8ecf6");
      p.oval(.3, -17.9, 1.1, 1.1, "#232c4a");
    },
  };

  const HATS = {
    HARVEST_DRESS(p, look) {
      hair(p, look, true); p.oval(.3, -24.1, 7.4, 2, "#b98a34"); p.oval(.2, -24.5, 7.2, 1.8, "#e6c368"); p.area([[-3, -24.6], [-2.2, -28], [0, -29], [2.4, -28], [3.6, -24.6]], "#eecf78");
      p.area([[.8, -28.8], [2.4, -28], [3.6, -24.6], [1.2, -24.4]], "#c89c42"); p.limb([[-3, -25.2], [3.5, -25.2]], "#8a4a28", 1.1);
      for (const [x, y] of [[-3.6, -25.4], [-2, -26.4], [-4.6, -24.4]]) { p.oval(x, y, 1.5, 1.4, "#d8402c"); p.oval(x, y, .5, .5, "#2a1410"); }
    },
    LANTERN_WATCH(p, look, isBack) {
      p.area([[-4.4, -17], [-4.2, -23.6], [-1.4, -27.6], [2.4, -27], [4.4, -24], [4, -22.6], [1, -24], [-.9, -21.6], [-1.3, -17.4]], "#2b323b");
      p.area([[-1.4, -27.6], [2.4, -27], [4.4, -24], [4, -22.6], [1, -24]], "#3b444f"); if (isBack) p.area([[-4.2, -17], [-3.6, -24], [3.6, -24], [4, -17.6]], "#2b323b");
      else p.area([[-1, -24], [3.7, -23.6], [3.7, -22.6], [-1, -22.6]], "rgb(10 12 18 / .4)");
    },
    TOURNEY_SILKS(p, look, isBack) {
      const { g } = p; p.area([[-3.2, -20.4], [-3.1, -25], [.5, -27.6], [4, -25], [4.2, -21.8]], "#c9d0d6"); p.area([[.6, -27.6], [4, -25], [4.2, -21.8], [1.4, -22.4]], "#949ca4");
      if (!isBack) {
        p.area([[-1.3, -23.2], [4, -23.2], [3.8, -20.2], [1.2, -18.8], [-1, -20]], "#e6ebef"); p.limb([[-.4, -22.3], [3.4, -22.3]], "#23262b", .9);
        p.limb([[1.4, -21], [1.4, -19.6]], "#8a929a", .6);
      }
      for (const [x, y, c, w] of [[-9, -25, "#d9cdae", 3.6], [-8, -29, CREAM, 3]]) {
        g.beginPath(); g.moveTo(.4, -27.4); g.quadraticCurveTo(-3, y - 6, x, y); g.strokeStyle = c; g.lineWidth = w; g.lineCap = "round"; g.stroke();
      }
      p.oval(.5, -27.6, 1.1, .9, "#d8b25c");
    },
    LAMP_MINER(p, look, isBack) {
      hair(p, look, true); p.area([[-3.5, -23], [-3, -25.8], [.4, -27.6], [3.8, -25.8], [4.3, -23]], "#8a5c34"); p.area([[.6, -27.6], [3.8, -25.8], [4.3, -23], [1.2, -23]], "#664122");
      p.limb([[-3.8, -23], [5.2, -23]], "#54341c", 1.5); p.limb([[-3.3, -24.6], [4, -24.6]], "#3c2614", .8); if (isBack) return; p.oval(2.6, -25, 4.6, 4.6, "rgb(255 214 110 / .36)");
      p.oval(2.6, -25, 1.9, 1.9, "#8a7a5a"); p.oval(2.6, -25, 1.3, 1.3, "#fff3c0");
    },
    TITAN_HIDE(p, look, isBack) {
      p.area([[-4.8, -16.4], [-4.6, -23.8], [-1.6, -27.4], [2.8, -26.8], [4.8, -23.6], [3.6, -22.6], [.6, -23.8], [-1, -21], [-1.5, -16.8]], "#5b6b36");
      if (isBack) p.area([[-4.4, -16.8], [-3.6, -24], [3.8, -24], [4, -17.4]], "#5b6b36");
      for (const [x, y, r] of [[-3.4, -23.4, 1.6], [-1, -26.6, 1.7], [2, -26.6, 1.5], [-3.6, -19.6, 1.5], [3.8, -24.2, 1.1]]) {
        p.oval(x, y, r, r * .8, "#7f9a44"); p.oval(x - .4, y - .4, r * .45, r * .35, "#a9c464");
      }
      p.area([[-2, -27.4], [-3.8, -32], [-1, -30], [-.4, -27.6]], "#6d4c30"); p.area([[1.6, -27.2], [3.8, -31.6], [3.6, -28.6], [3, -26.8]], "#573a22");
      p.limb([[-4.4, -22], [-4.2, -18]], "#4a3524", 1);
    },
    HEARTH_KEEPER(p, look, isBack) {
      hair(p, look); p.limb([[-3.3, -23.9], [3.8, -23.7]], "#8a4a28", 1.9); p.limb([[-3.3, -24.2], [3.8, -24]], "#d88a54", .9);
      for (const [x, t] of [[-1.6, 1.9], [.7, 3.4], [2.8, 1.9]]) p.area([[x - .8, -24.2], [x, -24.2 - t], [x + .8, -24.2]], "#d88a54"); if (isBack) return;
      p.oval(.8, -24.4, 2, 2, "rgb(255 150 50 / .4)"); p.oval(.8, -24.3, .8, .9, "#ffd070");
    },
    CROWN_GARDENER(p, look) {
      hair(p, look); for (let i = 0; i < 9; i++) { const a = 3.3 + i * .38, x = .4 + Math.cos(a) * 4, y = -23.7 + Math.sin(a) * 2.4; p.oval(x, y, 1.5, 1, i % 2 ? "#4f7a3e" : "#6f9a4e", a); }
      for (const [x, y, c] of [[-3.2, -24.4, "#e8788c"], [-1.3, -25.8, "#f8e6e0"], [.9, -26.2, "#d8405c"], [2.9, -25.2, "#f0a0ac"], [3.9, -23.8, "#d8405c"]]) {
        p.oval(x, y, 1.45, 1.35, c); p.oval(x - .2, y - .2, .6, .5, "rgb(120 20 40 / .45)");
      }
    },
    MOONLIT_MASQUE(p, look, isBack) {
      hair(p, look); if (isBack) { p.limb([[-3, -22.4], [3.6, -22]], "#b4bccd", 1); return; }
      p.area([[-2.2, -23.4], [1, -23], [4.2, -23.6], [4, -21], [2.2, -20.3], [.9, -21], [-.6, -20.3], [-2, -21]], "#e6ebf4");
      p.area([[1, -23], [4.2, -23.6], [4, -21], [2.2, -20.3], [.9, -21]], "#b4bccd"); for (const x of [-.6, 2.1]) p.oval(x, -21.9, .75, .55, "#1a2036");
      p.limb([[-2, -23], [-3.4, -23.4]], "#b4bccd", .7); p.g.beginPath(); p.g.arc(-2.9, -26, 1.9, .5, 4.9); p.g.arc(-2, -26.5, 1.5, 4.6, .9, true); p.g.fillStyle = "#eef2ff"; p.g.fill();
    },
  };

  /** The coat, the trim and the sleeves of each set. */
  const SETS = {
    HARVEST_DRESS: { tunic: "#dccda2", shade: "#b7a678", trim: "#c8a24a", sleeve: "#efe6cd" }, LANTERN_WATCH: { tunic: "#6c7580", shade: "#4c545e", long: true, sleeve: "#5b646e" },
    TOURNEY_SILKS: { tunic: CREAM, shade: "#34363c", sleeve: "#34363c" }, LAMP_MINER: { tunic: "#7d5d3c", shade: "#5c4228", sleeve: "#8f9468" }, TITAN_HIDE: { tunic: "#5c6346", shade: "#464b34", sleeve: "#5a4630" },
    HEARTH_KEEPER: { tunic: "#8b8884", shade: "#686560", sleeve: "#76736e" }, CROWN_GARDENER: { tunic: "#58693a", shade: "#414f2a", sleeve: "#6b7d48" }, MOONLIT_MASQUE: { tunic: "#232c4a", shade: "#171d33", sleeve: "#2f3a60" },
  };
  for (const id of Object.keys(SETS)) Figures.HATS[id] = HATS[id];

  /** The look of a hero in clothes. The cape always has the colour of the town, so everybody sees whose hero this is. */
  function wear(own, id) {
    const tone = Realm.rules.decor.attires.find(a => a.id === id)?.tone;
    if (tone) return { ...own, tunic: tone, shade: darker(tone), cap: own.hat === "feather" ? own.shade : own.cap, cape: undefined };
    return SETS[id] ? { ...own, ...GONE, trim: undefined, ...SETS[id], own, hat: id, coat: COATS[id], cape: undefined } : own;
  }
  /** What each hero of the town wears. A hero of a different town has the own clothes, because the cape tells who is who. */
  Attire.worn = {};
  Figures.fashion.wear = (o, own) => { const id = o.attire ?? (o.hero && o.colour === colourOf(0) ? Attire.worn[o.hero] : null); return id ? wear(own, id) : own; };
  Object.assign(Attire, { SETS, COATS, HATS, wear });
}
