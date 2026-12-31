"use strict";
/* The pictures of the university: the building in all ages, and the signs of its researches. */
{
  const { yard, shadow, box, top, gable, turret, glass, door, windowAt, shape, line, css, dark, roofOf, bodyOf, baseOf, tones } = Art.kit, at = Art.at;

  /** The observatory: a round tower with a dome, a dark slit and a telescope that looks at the sky. */
  function dome(g, u, v, z, colour, isWhite) {
    const [x, y] = at(u, v, z), r = 20, light = g.createRadialGradient(x - 8, y - 14, 2, x, y - 4, 27);
    light.addColorStop(0, css(colour, 58)); light.addColorStop(.5, css(colour)); light.addColorStop(1, css(colour, -62));
    g.fillStyle = light; g.beginPath(); g.ellipse(x, y, r, r / 2, 0, 0, Math.PI); g.ellipse(x, y, r, r * 1.12, 0, Math.PI, 0); g.fill();
    for (const k of [-.62, .08, .7]) { g.strokeStyle = css(colour, -52, .55); g.lineWidth = .8; g.beginPath(); g.ellipse(x, y, r * Math.abs(k), r * 1.12, 0, k < 0 ? Math.PI : -Math.PI / 2, k < 0 ? Math.PI * 1.5 : 0); g.stroke(); }
    if (isWhite) { g.fillStyle = "rgb(238 243 250 / .94)"; g.beginPath(); g.ellipse(x, y - 9, r * .84, r * .72, 0, Math.PI, 0); g.quadraticCurveTo(x + 8, y - 4, x, y - 9); g.quadraticCurveTo(x - 8, y - 3, x - r * .84, y - 9); g.fill(); }
    shape([[x - 13, y - 2], [x - 9.6, y - 18], [x - 4.4, y - 20.6], [x - 5.6, y + 2]], "#14100d");
    line([[x - 6, y - 7], [x - 21, y - 21]], "#5a3f1c", 6); line([[x - 6, y - 7], [x - 21, y - 21]], "#d8a94a", 3.8); line([[x - 18, y - 18.2], [x - 23, y - 22.8]], "#f4dc94", 6.4); line([[x - 21.8, y - 21.8], [x - 23.4, y - 23.2]], "#8fd0e8", 4.6);
  }

  /** Rings of brass around a small world. */
  function globe(g, u, v) {
    const [x, y] = at(u, v);
    g.fillStyle = "rgb(20 16 8 / .3)"; g.beginPath(); g.ellipse(x + 4, y, 11, 4.4, 0, 0, 7); g.fill();
    shape([[x - 7, y], [x - 4, y - 10], [x + 4, y - 10], [x + 7, y]], "#a59e8c"); shape([[x + 1, y], [x + 1, y - 10], [x + 4, y - 10], [x + 7, y]], "#7f7868");
    const world = g.createRadialGradient(x - 2, y - 21, 1, x, y - 19, 7); world.addColorStop(0, "#9fd4e0"); world.addColorStop(1, "#2d6478"); g.fillStyle = world; g.beginPath(); g.arc(x, y - 19, 5.4, 0, 7); g.fill();
    g.fillStyle = "#7fa452"; g.beginPath(); g.ellipse(x - 1.4, y - 20, 2.6, 1.9, .5, 0, 7); g.fill();
    for (const [rx, ry, turn] of [[10, 10, 0], [10, 3.4, -.5], [3.4, 10, .45]]) { g.strokeStyle = "#7a5a20"; g.lineWidth = 2; g.beginPath(); g.ellipse(x, y - 19, rx, ry, turn, 0, 7); g.stroke(); g.strokeStyle = "#e8c260"; g.lineWidth = 1.1; g.stroke(); }
  }

  /** A table with open books for a lesson under the sky. */
  function lesson(g, u, v) {
    box(u, v, u + .62, v + .34, 0, 8, "planks"); top(u - .04, v - .04, u + .66, v + .38, 9, [150, 112, 70]);
    for (const [du, dv, cover] of [[.16, .16, "#8c2f2a"], [.44, .18, "#2f5d50"]]) {
      const [x, y] = at(u + du, v + dv, 10);
      shape([[x - 7, y], [x, y + 3.4], [x + 7, y], [x, y - 3.4]], cover); shape([[x - 5.8, y - 1.2], [x, y + 1.6], [x, y - 3.8]], "#f4ead0"); shape([[x + 5.8, y - 1.2], [x, y + 1.6], [x, y - 3.8]], "#d9cba6");
    }
  }

  /** The large hall behind, the observatory on the left, and the door with its steps in front. */
  Art.PLANS.UNIVERSITY = age => {
    const { g, isWhite } = Art.kit, body = age > 2 ? bodyOf(age) : age ? "stone" : "logs", upper = age > 2 ? body : "plaster", roof = roofOf(age), colour = [tones.THATCH, tones.TILES, tones.COPPER, tones.COPPER, tones.GILT][age];
    yard(3, [146, 136, 104], .7); shadow(.3, .3, 2.75, 1.7, 76);
    box(.95, .35, 2.72, 1.55, 0, 6, baseOf(age)); box(1, .4, 2.68, 1.5, 6, 30, body); box(1, .4, 2.68, 1.5, 30, 50, upper);
    for (const u of [1.12, 2.3]) glass("left", u, u + .24, 1.5, 11, 25);
    for (const u of [1.14, 1.5, 1.94, 2.32]) windowAt("left", u, u + .2, 1.5, 35, 46);
    for (const v of [.55, 1.05]) { glass("right", v, v + .24, 2.68, 11, 25); windowAt("right", v, v + .22, 2.68, 35, 46); }
    gable(1, .4, 2.68, 1.5, 50, 32, "u", roof, "plaster", .1);
    turret(.72, 1.12, .43, 0, 66, body); turret(.72, 1.12, .47, 62, 68, baseOf(age)); dome(g, .72, 1.12, 68, colour, isWhite);
    windowAt("left", .55, .72, 1.52, 40, 54);
    for (let i = 0; i < 3; i++) box(1.5 - i * .05 + .1, 1.5, 2.2 + i * .05 - .1, 2.02 - i * .08 + .1, i * 2, i * 2 + 2, baseOf(age));
    box(1.6, 1.5, 2.1, 1.86, 6, 32, body); door("left", 1.72, 1.98, 1.87, 26); gable(1.6, 1.42, 2.1, 1.86, 32, 17, "v", roof, "plaster", .07);
    globe(g, .62, 2.36); lesson(g, 1.85, 2.42);
    if (age > 1) for (const [u, v] of [[1.3, 2.3], [2.72, 1.98]]) { const [x, y] = at(u, v); line([[x, y], [x, y - 5]], "#5a3a20", 2); shape([[x - 5, y - 4], [x, y - 20], [x + 5, y - 4]], "#4f7a3a"); shape([[x, y - 20], [x + 5, y - 4], [x + 1, y - 4]], "#3a5c2b"); if (isWhite) shape([[x - 2.6, y - 11], [x, y - 20], [x + 2.6, y - 11]], "#eef3fa"); }
    return { flags: [at(2.72, .95, 84)], height: 112 };
  };

  // --- The signs. The other researches use a picture that the game has already.
  const pen = Pictures.pen, { poly, oval, stroke } = pen, SIGNS = Pictures.SIGNS;
  const book = (x, y, w, tall, cover, edge) => { poly([[x, y], [x + w, y], [x + w, y + tall], [x, y + tall]], cover); poly([[x, y], [x + w, y], [x + w, y + 2], [x, y + 2]], edge); stroke([[x + 1.2, y + tall - 3], [x + w - 1.2, y + tall - 3]], edge, 1.2); };
  const curve = (points, colour, width) => { const { g } = pen; g.beginPath(); g.moveTo(points[0], points[1]); g.bezierCurveTo(...points.slice(2)); g.strokeStyle = colour; g.lineWidth = width; g.lineCap = "round"; g.stroke(); };
  const plus = (x, y, colour = "#8fd45c") => { stroke([[x - 4, y], [x + 4, y]], "#16240f", 5); stroke([[x, y - 4], [x, y + 4]], "#16240f", 5); stroke([[x - 4, y], [x + 4, y]], colour, 2.6); stroke([[x, y - 4], [x, y + 4]], colour, 2.6); };
  Object.assign(SIGNS, {
    study() { poly([[2, 9], [15, 12], [15, 28], [2, 25]], "#7a3426"); poly([[30, 9], [17, 12], [17, 28], [30, 25]], "#5e271c"); poly([[4, 6], [16, 10], [16, 26], [4, 22]], "#f4ead0"); poly([[28, 6], [16, 10], [16, 26], [28, 22]], "#dccfa8"); for (const y of [11, 14.6, 18.2]) { stroke([[6.6, y], [13.4, y + 2]], "#a08c62", 1.2); stroke([[25.4, y], [18.6, y + 2]], "#8a7650", 1.2); } poly([[21, 2], [25, 2], [25, 12], [23, 10], [21, 12]], "#d8b25c"); },
    sDrill() { SIGNS.study(); stroke([[9, 29], [24, 9]], "#20140b", 5); stroke([[9, 29], [24, 9]], "#e3e6ea", 2.6); stroke([[8, 23], [15, 28.6]], "#d8b25c", 2.6); },
    sLaurel() { SIGNS.attack(); for (const k of [-1, 1]) for (let i = 0; i < 6; i++) { const a = 2.7 - i * .42, x = 16 + k * Math.sin(a) * 13, y = 16 - Math.cos(a) * 13; stroke([[x, y], [x + k * 1.6, y - 4]], i % 2 ? "#f0cf7a" : "#c99a3a", 3.6); } },
    sFork() { stroke([[8, 29], [19, 12]], "#8a6238", 3); for (const [x, y] of [[13, 6], [18, 3.6], [23.4, 3.6]]) stroke([[x + 6, y + 9], [x + 2.4, y + 6], [x + 5, y]], "#c3cad0", 2); stroke([[13.6, 10.6], [24, 15.4]], "#8f979f", 2.6); },
    sOrchard() { stroke([[16, 30], [16, 17]], "#6d4a2a", 4.4); oval(16, 12, 13, 10, "#4c7a34"); oval(12, 9.6, 7, 5.4, "#6d9a3c"); for (const [x, y] of [[9, 14], [16, 17], [22, 12], [15, 8], [24, 17]]) { oval(x, y, 2.7, 2.7, "#b8322e"); oval(x - .8, y - .8, .9, .9, "#f09a90"); } },
    sPlenty() { curve([3, 5, 1, 22, 10, 29, 22, 22], "#6d4a2a", 9); curve([3, 5, 1, 22, 10, 29, 22, 22], "#b98048", 5.6); oval(23, 19, 7, 8.4, "#5a3a20"); oval(20, 14, 4.6, 4.6, "#b8322e"); oval(27, 15.6, 4.2, 4.2, "#e0a43a"); oval(24, 22, 4.8, 4.6, "#7a4a8c"); oval(18.6, 22, 3.4, 3.4, "#6d9a3c"); stroke([[26, 11], [29, 4]], "#e8c65a", 2.6); },
    sCrane() { stroke([[8, 30], [8, 4]], "#7a5230", 3.6); stroke([[4, 9], [28, 5]], "#a5774a", 3.4); stroke([[8, 17], [18, 7.4]], "#7a5230", 2.4); stroke([[26, 6], [26, 17]], "#e6dcc2", 1.4); poly([[20, 17], [31, 17], [31, 26], [20, 26]], "#a7a69e"); poly([[20, 17], [31, 17], [31, 19.6], [20, 19.6]], "#d6d4ca"); stroke([[3, 30], [14, 30]], "#5a3a20", 3); },
    sLedger() { stroke([[16, 28], [16, 5]], "#a87820", 2.6); stroke([[4, 9], [28, 9]], "#d8b25c", 2.6); for (const [x, y] of [[6, 21], [26, 18]]) { stroke([[x, 9], [x - 5, y]], "#e6dcc2", 1); stroke([[x, 9], [x + 5, y]], "#e6dcc2", 1); poly([[x - 6, y], [x + 6, y], [x + 3, y + 4], [x - 3, y + 4]], "#c8952c"); } oval(6, 19, 3.6, 2, "#ffe08a"); stroke([[10, 29], [22, 29]], "#a87820", 3); },
    sBooks() { book(3, 5, 6, 23, "#8c2f2a", "#e8c65a"); book(10, 9, 5, 19, "#2f5d50", "#c3d8b0"); book(16, 4, 6, 24, "#2f4f86", "#c8d8f0"); poly([[22.6, 9], [27.6, 7.6], [31.4, 26.6], [26.4, 28]], "#7a4a8c"); stroke([[24.4, 12], [28.4, 11]], "#e8c65a", 1.4); stroke([[1, 29.4], [31, 29.4]], "#8a6238", 3); },
    sTreasury() { SIGNS.gold(); const { g } = pen; g.save(); g.translate(8, -1); g.scale(.5, .5); SIGNS.CROWN(); g.restore(); },
    sGilded() { for (let i = 0; i < 12; i++) { const a = i * .5236; stroke([[16 + Math.cos(a) * 9, 16 + Math.sin(a) * 9], [16 + Math.cos(a) * 15, 16 + Math.sin(a) * 15]], i % 2 ? "#ffe08a" : "#c8952c", 2); } oval(16, 16, 10, 10, "#a87820"); oval(16, 16, 8.4, 8.4, "#f0c850"); poly([[10, 20], [9.4, 12], [13, 15], [16, 10], [19, 15], [22.6, 12], [22, 20]], "#a87820"); },
    sTale() { for (const [x, y, r, c] of [[16, 19, 9, "#c2552a"], [16, 20, 6.4, "#f09a3a"], [16, 22, 3.6, "#ffe08a"]]) poly([[x - r, y + r * .6], [x - r * .7, y - r * .4], [x - r * .2, y + r * .1], [x + r * .1, y - r * 1.8], [x + r * .6, y - r * .3], [x + r, y + r * .5], [x, y + r]], c); stroke([[5, 29], [27, 24]], "#6d4a2a", 4); stroke([[5, 24], [27, 29]], "#8a6238", 4); },
    sSpyglass() { stroke([[5, 26], [14, 19]], "#6d4a2a", 5.4); stroke([[12, 20.6], [21, 13.6]], "#a87820", 7.4); stroke([[19, 15.2], [27, 9]], "#d8b25c", 9.6); oval(28, 8, 3, 5.4, "#8fd0e8"); stroke([[12.6, 17], [16, 21.6]], "#ffe08a", 1.6); },
    sTorch() { stroke([[12, 30], [17, 15]], "#7a5230", 4.4); poly([[11, 15], [23, 17], [21, 21], [12, 19]], "#4a3420"); for (const [r, c] of [[1, "#e0622a"], [.66, "#ffb63a"], [.36, "#fff0b0"]]) poly([[17 - 7 * r, 14], [17 - 8 * r, 14 - 7 * r], [17 - 2 * r, 14 - 5 * r], [18, 15 - 14 * r], [17 + 4 * r, 14 - 6 * r], [17 + 8 * r, 14 - 5 * r], [17 + 6 * r, 15]], c); },
    sPick() { const { g } = pen; g.lineWidth = 3.4; g.strokeStyle = "#c3cad0"; g.beginPath(); g.arc(16, 11, 6.4, Math.PI, 0); g.stroke(); poly([[6, 12], [26, 12], [26, 28], [6, 28]], "#c8952c"); poly([[6, 12], [26, 12], [26, 15], [6, 15]], "#ffe08a"); oval(16, 19, 2.6, 2.6, "#3a2413"); poly([[14.8, 20], [17.2, 20], [18, 25], [14, 25]], "#3a2413"); stroke([[17, 20], [29, 30]], "#20140b", 3.4); stroke([[17, 20], [29, 30]], "#e3e6ea", 1.6); },
    sMule() { poly([[4, 12], [13, 10], [14, 24], [5, 25]], "#8a6238"); poly([[18, 10], [27, 12], [27, 25], [18, 24]], "#a5774a"); stroke([[12, 11], [20, 11]], "#5a3a20", 3.4); poly([[4, 12], [13, 10], [13.4, 15], [4.4, 17]], "#b98048"); poly([[18, 10], [27, 12], [27, 17], [18, 15]], "#c9955c"); oval(9, 20, 1.6, 1.6, "#e8c65a"); oval(22.6, 20, 1.6, 1.6, "#e8c65a"); for (const [x, c] of [[11, "#ffe08a"], [16, "#f0c850"], [21, "#ffe08a"]]) oval(x, 8, 3, 2.4, c); },
    sSail() { stroke([[14, 27], [14, 3]], "#6d4a2a", 2.6); poly([[15.4, 4], [28, 19], [15.4, 21]], "#f4ead0"); poly([[12.6, 7], [12.6, 21], [4, 20]], "#d8ccb0"); poly([[3, 23], [29, 23], [24, 29], [8, 29]], "#8a5a30"); stroke([[2, 31], [9, 30], [16, 31], [23, 30], [30, 31]], "#5cb8e0", 1.8); },
    sSong() { SIGNS.boots(); stroke([[25, 13], [25, 3], [31, 1.6], [31, 11]], "#ffe08a", 2); oval(23, 13, 2.8, 2.2, "#ffe08a"); oval(29, 11, 2.8, 2.2, "#ffe08a"); },
    sLore() { SIGNS.chest(); plus(25, 7, "#ffe08a"); },
    sBath() { poly([[3, 17], [29, 17], [25, 28], [7, 28]], "#9a6a3c"); oval(16, 17, 13, 3.6, "#5cb8e0"); oval(14, 16.4, 7, 1.6, "#c8f0fa"); for (const x of [9, 16, 23]) curve([x, 12, x - 4, 9, x + 4, 7, x, 3], "rgb(240 244 248 / .85)", 1.8); stroke([[4.6, 22], [27.4, 22]], "#5a3a20", 1.6); },
    sFocus() { const { g } = pen; g.save(); g.shadowColor = "#c79bff"; g.shadowBlur = 24; oval(16, 13, 8.6, 8.6, "#8a5fd0"); g.restore(); oval(13.4, 10, 3, 2.4, "#efe0ff"); poly([[8, 22], [24, 22], [27, 29], [5, 29]], "#a87820"); poly([[8, 22], [24, 22], [25, 24], [7, 24]], "#ffe08a"); },
    sLegend() { SIGNS.star(); const { g } = pen; g.save(); g.translate(16, 17.4); g.scale(.52, .52); g.translate(-16, -16); g.shadowColor = "#5a3410"; g.shadowBlur = 8; SIGNS.attack(); g.restore(); },
    sNest() { const { g } = pen; g.save(); g.translate(6.4, 0); g.scale(.6, .6); SIGNS.egg1(); g.restore(); for (let i = 0; i < 9; i++) stroke([[3 + i * 1.6, 20 + i % 3 * 2], [16 + i * 1.5, 29 - i % 3 * 2.4]], i % 2 ? "#b98a4a" : "#8a6238", 2.2); for (let i = 0; i < 6; i++) stroke([[29 - i * 2, 20 + i % 3 * 2], [12 - i, 29 - i % 2 * 3]], i % 2 ? "#d8b06a" : "#7a5230", 2); },
    sClerk() { poly([[11, 14], [18, 14], [18, 28], [11, 28]], "#f4ead0"); poly([[15, 14], [18, 14], [18, 28], [15, 28]], "#d8ccb0"); poly([[14.6, 13], [11.6, 8], [15, 1], [17.6, 8]], "#ffb63a"); poly([[14.6, 12], [13.4, 8.6], [15, 5], [16.2, 8.6]], "#fff6d0"); poly([[5, 27], [24, 27], [21, 31], [8, 31]], "#a87820"); const { g } = pen; g.beginPath(); g.arc(26, 8, 5, .6, 5.2); g.quadraticCurveTo(24, 7, 30, 11); g.fillStyle = "#dfe8f4"; g.fill(); },
    sRepair() { SIGNS.walls(); const { g } = pen; g.save(); g.translate(12, 10); g.scale(.62, .62); SIGNS.tools(); g.restore(); },
    sRoom() { SIGNS.people(); plus(25, 25); },
    sStrong() { poly([[8, 13], [14, 9], [22, 9], [27, 15], [28, 26], [22, 30], [10, 30], [5, 25]], "#c9b58a"); poly([[14, 9], [12, 4], [18, 6], [24, 4], [22, 9]], "#e0cfa2"); stroke([[13, 9.6], [23, 9.6]], "#7a5230", 2.4); poly([[20, 12], [27, 15], [28, 26], [22, 30], [19, 30]], "rgb(70 46 20 / .28)"); }
  });
}
