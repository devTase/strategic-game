"use strict";
/* The bosses of the story, one drawing for each, and the shots of Tallow and of the moth. */
{
  const { flame, drips, facing, swing, hop, strike, wave, WAX, SHADE, LIGHT } = StoryFoes, { eye } = Monsters;
  const bite = o => o.act == null ? 0 : Math.max(0, Math.sin(o.act * 3.1416));
  /** The part of the health that is gone. A picture in a window has all its health. */
  const burnt = o => { const unit = o.id && Realm.units.get(o.id); return unit ? 1 - unit.hp / unit.maxHp : 0; };

  // --- People in their own clothes

  Object.assign(Figures.HEROES, {
    RUSK: { tunic: "#6b3a2a", shade: "#4a261b", hat: "rusk", hair: "#2a1812", skin: "#d59a6a", skinDark: "#a87448", beard: null, sash: "#c8372c", cape: "#7a2620", weapon: "scimitar", back: "pack" },
    RUSK_BARE: { tunic: "#6b3a2a", shade: "#4a261b", hat: "bald", hair: "#2a1812", skin: "#d59a6a", skinDark: "#a87448", sash: "#c8372c", cape: "#7a2620" },
    TALLOW: { tunic: "#4a2f58", shade: "#33203e", hat: "candles", skin: "#ece2c6", skinDark: "#c4b590", long: true, sleeves: false, cape: "#2c1c36", weapon: "candlestaff", trim: "#e6dcc0" },
    TALLOW_BARE: { tunic: "#6a5a72", shade: "#4c4054", hat: "bald", hair: "#b8ab88", skin: "#ece2c6", skinDark: "#c4b590", long: true },
    REGENT: { tunic: "#a82a34", shade: "#7a1c26", hat: "waxcrown", skin: "#f6e8c8", skinDark: "#d4bf8c", long: true, sleeves: false, cape: "#c8323c", weapon: "greatsword", trim: "#f0c040" },
    SNIP: { tunic: "#7a5a3a", shade: "#5a4028", hat: "hair", hair: "#d9602f" },
    OONA_WALK: { tunic: "#5b7348", shade: "#435636", hat: "scarf", hair: "#d9d6cc", long: true, sash: "#e2d3b0", weapon: "ladle" }
  });
  Object.assign(Figures.HATS, {
    rusk(p) { p.area([[-3, -20], [-2.8, -24], [3.6, -24], [3.8, -22.6], [-1, -22.8], [-1.6, -19]], "#2a1812"); p.limb([[1, -20.4], [2.6, -19.6], [5.4, -20.8]], "#2a1812", 1.5); p.oval(.4, -24.4, 9.4, 2.3, "#3a2620"); p.area([[-4, -24.4], [-3.4, -30.6], [.4, -29.4], [4, -31], [5, -24.4]], "#4c332a"); p.limb([[-4, -25.4], [5, -25.4]], "#c8372c", 1.6); p.g.beginPath(); p.g.moveTo(-2, -26); p.g.quadraticCurveTo(-6, -35, -12.4, -34); p.g.quadraticCurveTo(-8, -28, -2, -26); p.g.fillStyle = "#e8c24a"; p.g.fill(); },
    candles(p) { p.limb([[-3, -20], [-3.2, -24]], "#d8cda8", 2.2); p.area([[-3.6, -23], [-3.2, -25.6], [4.2, -25.6], [4.6, -23]], "#d8cda8"); for (const [x, t] of [[-3, 3], [-.6, 5], [1.8, 6.4], [4.2, 3.4]]) { p.limb([[x, -25], [x, -25 - t]], LIGHT, 1.7); flame(p, x, -25.6 - t, .42, x); } },
    waxcrown(p) { p.area([[-3.4, -19], [-3.6, -24], [3.8, -24], [3.8, -23], [-1.4, -22.4], [-1.8, -18.6]], "#c99a4a"); p.area([[-3.8, -23.6], [-5, -30], [-2, -27], [.4, -31.4], [2.8, -27], [5.8, -29.6], [4.6, -23.6]], "#f0c040"); p.area([[.4, -31.4], [2.8, -27], [5.8, -29.6], [4.6, -23.6], [.6, -23.6]], "#cf9826"); p.limb([[-3.4, -24], [-3.4, -19.6]], "#f0c040", 1.3); p.limb([[4.4, -24], [4.4, -21]], "#cf9826", 1.2); }
  });
  Object.assign(Figures.TOOLS, {
    candlestaff(p) { p.limb([[0, 12], [0, -14]], "#8a6a2a", 1.8); p.limb([[-4.4, -14], [4.4, -14]], "#c8a040", 1.6); for (const [x, t] of [[-4, 4], [0, 7], [4, 4]]) { p.limb([[x, -14.6], [x, -14.6 - t]], LIGHT, 2); flame(p, x, -15 - t, .6, x); } },
    ladle(p) { p.limb([[0, 6], [0, -9]], "#8a6238", 1.6); p.oval(0, -11, 2.4, 3, "#a5774a"); }
  });

  /** Somebody in clothes, with something behind and something in front. */
  const person = (hero, before, after) => (o, p) => {
    before?.(o, p); Figures.draw(p.g, { ...o, kind: "HERO", hero, glow: null, colour: "#7a2b22" });
    if (after) { p.g.save(); facing(o, p); after(o, p); p.g.restore(); }
  };
  /** Candles that fly around him. In the last battle each one is a life. */
  function candles(o, p, count, isFront) {
    for (let i = 0; i < count; i++) {
      const a = performance.now() / 1500 + i * 6.283 / count, y = Math.sin(a); if (y > 0 !== isFront) continue;
      const x = Math.cos(a) * 17, h = -20 + y * 5 + wave(400, i) * 1.4; p.limb([[x, h], [x, h - 6]], LIGHT, 2.8); p.limb([[x + .9, h], [x + .9, h - 5]], SHADE, .8); flame(p, x, h - 6.6, .75, i);
    }
  }
  const lives = o => o.id ? Realm.state.story.candles + 1 : 3;

  // --- The wax boar

  function boar(o, p) {
    facing(o, p); const s = swing(o), b = bite(o), soft = burnt(o);
    p.oval(0, 1, 24 + soft * 8, 7 + soft * 2, "rgb(240 226 180 / .6)"); for (const [x, k, c] of [[-13, 1, SHADE], [9, -1, SHADE], [-8, -1, WAX], [14, 1, WAX]]) { p.limb([[x, -12], [x + s * k * 4, -1.4]], c, 6.4); p.oval(x + s * k * 4 + 1, -1, 3.6, 2, "#7a5a34"); }
    p.g.translate(b * 3, -hop(o) * 1.6);
    p.oval(-2, -19, 21, 13 - soft, WAX); p.oval(-2, -14, 19, 8.6, SHADE); p.oval(-4, -23, 16, 8, LIGHT); for (let i = 0; i < 6; i++) { const x = -17 + i * 5; p.limb([[x, -29 - Math.sin(i * .6) * 2.4], [x - 1.4, -34 - Math.sin(i * .6) * 3]], "#3a2a1c", 1.1); flame(p, x - 1.4, -34 - Math.sin(i * .6) * 3, .62 + soft * .4, i); }
    drips(p, [[-18, -18, 9 + soft * 5, 3.4], [-10, -13, 8 + soft * 4, 3], [0, -12, 9 + soft * 3, 3.4], [7, -16, 8 + soft * 5, 3]]);
    p.oval(17, -20, 10.4, 9.6, WAX); p.area([[10, -26], [8, -35], [15, -29]], SHADE); p.area([[16, -28.6], [18, -36], [22, -27]], WAX); p.oval(25, -17.4, 6.4, 5.6, LIGHT); p.oval(29.4, -17.4, 3, 4.2, "#dfa88a"); p.oval(29.8, -18.8, .8, 1.1, "#6b3226"); p.oval(29.8, -16, .8, 1.1, "#6b3226");
    for (const [k, c] of [[-3, "#d9cfb0"], [0, "#fffaf0"]]) p.limb([[21 + k, -12], [27 + k, -11 + b], [30 + k, -20]], c, 2.6); eye(p, 19, -23, 2.7, "#c8452a", 0, SHADE); p.limb([[15, -27], [22, -25]], "#a88c4c", 2); p.limb([[-22, -22], [-28, -25 + s * 2], [-26, -29]], SHADE, 2.4);
  }

  // --- The toll ogre

  function ogre(o, p) {
    facing(o, p); const s = swing(o), a = strike(o), isCounting = o.act == null && o.step == null && Math.sin(performance.now() / 2600) > .1, skin = "#93aa78", dark = "#6a7f58", light = "#b4c89a";
    p.limb([[-7, -18], [-9 - s * 4, -8], [-8 - s * 5, -2]], dark, 10); p.limb([[7, -18], [9 + s * 4, -8], [9 + s * 5, -2]], skin, 10); for (const x of [-7 - s * 5, 12 + s * 5]) p.oval(x, -1, 6, 2.6, "#4a3a28"); p.g.translate(0, -hop(o) * 2);
    p.limb([[-13, -44], [-20, -32], [-14, -22]], dark, 8.4); p.oval(0, -30, 18, 17, skin); p.oval(5, -27, 13.4, 13, light); p.area([[-17, -34], [-4, -20], [-6, -12], [-16, -16]], "#8c2f2a"); p.area([[17, -34], [12, -20], [13, -12], [17, -17]], "#a83c34"); p.limb([[-16, -17], [17, -17]], "#5a3a20", 3.4); p.oval(4, -17, 3.4, 3.4, "#ffd95c"); p.oval(-11, -12, 5, 6, "#a5774a"); p.limb([[-14, -16.6], [-8, -16.6]], "#5a3a20", 1.4); p.oval(-11, -11.6, 1.7, 1.7, "#ffd95c");
    for (let i = 0; i < 6; i++) { const x = -9 + i * 4.2; p.oval(x + 2, -41 + Math.sin(i / 5 * 3.14) * 5, 2.4, 2.4, i % 2 ? "#ffd95c" : "#e0ac30"); }
    p.oval(3, -53, 11, 10.4, skin); p.oval(5, -47, 11.4, 6.6, dark); p.area([[-6, -56], [-17, -61], [-15, -51], [-6, -49]], skin); p.area([[-8, -55], [-14, -58], [-13, -52.6]], "#a87a62"); eye(p, 5, -56, 3, "#d8932c", 0, dark); eye(p, 11.4, -55.4, 2.2, "#d8932c", 1, dark); p.limb([[0, -60], [7, -58.6], [14, -59.6]], "#4a5a38", 2); p.oval(9.4, -51.6, 4, 3.2, light);
    p.area([[-2, -46.4], [14, -46.8], [11, -42.6], [1, -42.4]], "#4a1f1c"); for (const x of [0, 11.6]) p.area([[x - 1.4, -43.4], [x + 1.6, -43.4], [x + .4, -49.6]], "#f8f0d4"); p.area([[-7, -61], [-5, -70], [12, -71], [14, -62], [3, -64.6]], "#8c2f2a"); p.area([[-8, -60.6], [3, -64], [16, -61.4], [14, -64.6], [3, -67.4], [-6, -64]], "#5a1c18"); p.area([[1, -71], [7, -71], [7, -66.6], [1, -66.6]], "#f4e4b4");
    if (isCounting) { p.limb([[13, -42], [21, -36], [17, -47]], skin, 8); for (let i = 0; i < 1 + Math.floor(performance.now() / 420) % 4; i++) p.limb([[14 + i * 2.6, -49], [13.6 + i * 3, -54]], light, 2.2); return; }
    p.g.save(); p.g.translate(20 + a * 4, -34 + a * 8); p.g.rotate(a * 1.5 + .35); p.limb([[0, 6], [0, -28]], "#7d5a36", 4.6); p.area([[-9, -30], [15, -34], [16, -24], [-8, -20]], "#c8372c"); for (const x of [-4, 3, 10]) p.area([[x - 1.6, -30.4 - x * .15], [x + 1.6, -31 - x * .15], [x + 2.4, -22.4 - x * .15], [x - .8, -21.8 - x * .15]], "#fbf4e2"); p.g.restore(); p.limb([[13, -43], [19, -38], [20 + a * 4, -33 + a * 8]], skin, 8.6);
  }

  // --- The great moth

  function moth(o, p) {
    facing(o, p); const beat = wave(o.step == null && o.act == null ? 190 : 75), lift = 15 + wave(520) * 2.4, b = bite(o); p.g.translate(0, -lift);
    const wing = (k, front) => { const f = .62 + beat * .3; p.g.save(); p.g.translate(k * 3, -26); p.g.scale(k * f, 1); p.area([[0, 0], [10, -24], [30, -34], [40, -25], [36, -8], [22, 3], [4, 6]], front ? "#7a6872" : "#54464f"); p.area([[0, 4], [20, 4], [30, 14], [26, 27], [14, 28], [3, 15]], front ? "#69575f" : "#463a42"); p.area([[8, -14], [28, -28], [36, -22], [32, -11], [18, -3]], front ? "#94818a" : "#69575f"); p.oval(25, -17, 6, 6, "#c8952c"); p.oval(25, -17, 3.8, 3.8, "#24161e"); p.oval(24, -18.4, 1.3, 1.3, "#fff0c0"); p.oval(17, 15, 3.6, 3.6, "#c8952c"); p.oval(17, 15, 2, 2, "#24161e"); for (const t of [0, 1, 2, 3]) p.limb([[33 + t * 1.6, -33 + t * 7], [36 + t * 1.2, -35 + t * 7]], "#b0a0a8", 1.3); p.g.restore(); };
    wing(-1, false); wing(1, false); p.oval(-4, -14, 7, 12, "#8a7c80", .35); for (let i = 0; i < 4; i++) p.limb([[-10, -16 + i * 4], [2 - i, -14 + i * 4]], "#5d5058", 1.4); p.oval(1, -27, 8.4, 9, "#a8989a"); for (let i = 0; i < 9; i++) { const a = i * .7; p.limb([[1 + Math.cos(a) * 7, -27 + Math.sin(a) * 7.6], [1 + Math.cos(a) * 10, -27 + Math.sin(a) * 10.6]], "#c8baba", 1.6); }
    for (const [x, k] of [[-4, 0], [1, 1.5], [6, 3]]) p.limb([[x, -20], [x + 5 + b * 5, -13 + wave(300, k)], [x + 3 + b * 8, -7 + wave(260, k) * 2]], "#2a1e24", 1.5);
    p.oval(6, -38, 7.6, 7, "#6d6066"); for (const [x, y, r] of [[3, -39, 4], [11, -38.4, 3.3]]) { p.oval(x, y, r, r * 1.15, "#1c1014"); p.oval(x + .3, y, r * .76, r * .9, "#e0502a"); p.oval(x - .6, y - r * .4, r * .3, r * .3, "#ffe8b0"); } p.limb([[8, -33], [9 + b * 6, -28 + b * 3], [12 + b * 8, -29 + b * 3]], "#2a1a1c", 1.4);
    for (const k of [0, 1]) { const x = 3 + k * 6, tip = wave(420, k) * 2; for (let i = 0; i < 7; i++) { const t = i / 7, px = x + (k ? 12 : -2) * t + tip * t, py = -44 - 17 * t; p.limb([[px - 3.6 * (1 - t), py - 2], [px, py], [px + 3.6 * (1 - t), py - 2]], "#c8baba", 1); } p.limb([[x, -43], [x + (k ? 12 : -2) + tip, -61]], "#8a7c80", 1.5); }
    wing(1, true); for (let i = 0; i < 6; i++) { const t = (performance.now() / 1900 + i * .17) % 1; p.oval(Math.sin(i * 2.4) * 24, -20 + t * 32, 1.3 * (1 - t) + .3, 1.3 * (1 - t) + .3, "rgb(30 22 26 / .7)"); }
  }

  // --- The long thread

  /** It burns down: the part of its body that is gone is ash and light. */
  function thread(o, p) {
    facing(o, p); const gone = burnt(o) * .72, b = bite(o), n = 17, first = Math.floor(gone * n), at = i => [-40 + i * 3.7 + Math.sin(i * .5 + performance.now() / 420) * 2, -7 - Math.max(0, Math.sin(i * .58 + performance.now() / 300 * (o.step == null ? .3 : 1))) * 10 - Math.max(0, i - 11) * 5.2];
    for (let i = first; i < n; i++) { const [x, y] = at(i); p.oval(x, .6, 8, 3, "rgb(16 10 6 / .24)"); }
    for (let i = first; i < n; i++) { const [x, y] = at(i); p.oval(x, y, 8.6, 8, "#6d5232"); p.oval(x + .6, y - .8, 7.6, 7, i % 2 ? "#d8c092" : "#c4a872"); p.limb([[x - 4.4, y + 4], [x + 3.4, y - 6]], "#8a6c42", 1.5); p.limb([[x - .6, y + 5.6], [x + 5.6, y - 3]], "#a88858", 1.2); if (i % 4 === 1) drips(p, [[x, y + 3, 5, 2.4]]); }
    const [tx, ty] = at(first); p.oval(tx - 5, ty, 5, 5.4, "#2a1a10"); p.oval(tx - 6, ty, 3.4, 3.8, "#ff7a1e"); flame(p, tx - 7, ty + 1, 1.9 + gone * 1.6, 3);
    const [hx, hy] = at(n - 1); p.g.save(); p.g.translate(hx + 3 + b * 7, hy - 6 + b * 6); p.oval(0, 0, 13, 10.6, "#5a432a"); p.oval(.4, -1, 12, 9.6, "#e0ca9c"); p.oval(-2, -4, 9, 4.6, "#f4e4bc"); for (const x of [-9, -5]) p.limb([[x, -7], [x - 5, -14], [x - 9, -12]], "#c4a872", 1.8);
    p.area([[2, 1], [13, -1 - b * 3], [12.4, 5 + b * 3], [3, 6 + b * 2]], "#2a0e06"); for (const [x, k] of [[5, 1], [8.6, 1], [11.6, 1]]) { p.area([[x - 1.4, .2 - b * 2], [x + 1.4, 0 - b * 2.4], [x, 3.4 - b * 2]], "#fff0c8"); } for (const [x, y, r] of [[-1, -3.6, 3.2], [6.4, -4.4, 2.6]]) { p.oval(x, y, r + 1, r + .8, "#3a2210"); p.oval(x, y, r, r * .8, "#ff9a2a"); p.oval(x + .4, y, r * .3, r * .7, "#2a0e04"); } drips(p, [[-6, 5, 6, 2.6], [2, 6.4, 4, 2]]); p.g.restore();
  }

  Object.assign(Figures.MONSTERS, {
    RUSK: person("RUSK"), DRIPSNOUT: boar, GRABB: ogre, LAMPBLACK: moth, LONG_THREAD: thread,
    TALLOW: person("TALLOW", (o, p) => candles(o, p, 2, false), (o, p) => candles(o, p, 2, true)),
    REGENT: person("REGENT", null, (o, p) => { drips(p, [[-5, -14, 6, 1.9], [4.6, -12, 6, 1.7], [-7.4, -8, 6, 2], [7, -7, 5, 1.8]]); }),
    TALLOW_LAST: person("TALLOW", (o, p) => { p.oval(0, 0, 21, 9, "rgb(255 130 40 / .25)"); for (let i = 0; i < 9; i++) { const a = i * .698, x = Math.cos(a) * 20, y = Math.sin(a) * 8.4; if (y < 0) { p.limb([[x, y], [x, y - 5 - i % 3 * 2]], LIGHT, 2.4); flame(p, x, y - 6 - i % 3 * 2, .7, i); } } candles(o, p, lives(o), false); },
      (o, p) => { for (let i = 0; i < 9; i++) { const a = i * .698, x = Math.cos(a) * 20, y = Math.sin(a) * 8.4; if (y >= 0) { p.limb([[x, y], [x, y - 5 - i % 3 * 2]], LIGHT, 2.4); flame(p, x, y - 6 - i % 3 * 2, .7, i); } } candles(o, p, lives(o), true); })
  });
  Object.assign(Figures.BODIES, {
    RUSK: { tall: 60, wide: 16, scale: 1.4 }, DRIPSNOUT: { tall: 70, wide: 46, scale: 1.55 }, GRABB: { tall: 108, wide: 34, scale: 1.5 }, TALLOW: { tall: 80, wide: 26, scale: 1.7 },
    LAMPBLACK: { tall: 128, wide: 52, scale: 1.7 }, REGENT: { tall: 80, wide: 22, scale: 1.9 }, LONG_THREAD: { tall: 86, wide: 62, scale: 1.45 }, TALLOW_LAST: { tall: 100, wide: 42, scale: 2.1 }
  });

  // --- Shots

  /** A ball of hot wax that Tallow throws. */
  function wax(g, ax, ay, bx, by, t) {
    const k = Math.min(1, t), put = q => [ax + (bx - ax) * q, ay - 56 + (by - ay + 46) * q - Math.sin(q * 3.1416) * 26];
    if (t <= 1) for (let i = 7; i >= 0; i--) { const [x, y] = put(Math.max(0, k - i * .04)); g.fillStyle = ["#fff8de", "#ffd98a", "#ff9a2e", "rgb(255 120 40 / .5)"][Math.min(3, i >> 1)]; g.beginPath(); g.arc(x, y, 6 - i * .6, 0, 7); g.fill(); }
    if (t < .92) return;
    const q = Math.min(1, (t - .92) / .48); g.globalAlpha = 1 - q; g.fillStyle = "#ffb45a"; g.beginPath(); g.ellipse(bx, by, 6 + q * 20, 3 + q * 10, 0, 0, 7); g.fill(); g.fillStyle = LIGHT;
    for (let i = 0; i < 8; i++) { g.beginPath(); g.arc(bx + Math.cos(i * .785) * q * 24, by - 4 + Math.sin(i * .785) * q * 11 - Math.sin(q * 3.14) * 12, 2.6 * (1 - q) + .5, 0, 7); g.fill(); } g.globalAlpha = 1;
  }
  /** Black dust from the wings of the moth. */
  function soot(g, ax, ay, bx, by, t) {
    if (t > 1.4) return; const q = t / 1.4;
    for (let i = 0; i < 14; i++) { const a = i * 2.4, r = q * (18 + i % 4 * 8); g.fillStyle = `rgb(34 26 30 / ${(1 - q) * .6})`; g.beginPath(); g.ellipse(bx + Math.cos(a) * r, by - 8 + Math.sin(a) * r * .5 - q * 12, 5 + q * 7, 4 + q * 5, 0, 0, 7); g.fill(); }
  }
  Object.assign(StoryFoes, { wax, soot });
}
