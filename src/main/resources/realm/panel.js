"use strict";
/* Pictures for the buttons, and everything around the map: resources, orders, selection, messages and menu. */
const Pictures = (() => {
  let g;
  const poly = (points, colour) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); g.fillStyle = colour; g.fill(); };
  const oval = (x, y, rx, ry, colour) => { g.beginPath(); g.ellipse(x, y, rx, ry, 0, 0, 7); g.fillStyle = colour; g.fill(); };
  const stroke = (points, colour, width) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.strokeStyle = colour; g.lineWidth = width; g.lineCap = "round"; g.lineJoin = "round"; g.stroke(); };
  /** All of these fill an area of 32 x 32. */
  const SIGNS = {
    food() { oval(16, 18, 11, 10, "#a9282f"); oval(12, 14, 4, 3.4, "#e0656a"); stroke([[16, 9], [17, 4]], "#5a3a20", 2.2); poly([[17, 6], [25, 2], [23, 8]], "#6d9a3c"); },
    wood() { for (const [x, y] of [[5, 22], [13, 22], [9, 15]]) { stroke([[x, y], [x + 12, y - 5]], "#7a5230", 7); stroke([[x, y - 2], [x + 12, y - 7]], "#a5774a", 1.6); oval(x + 13, y - 5, 3.2, 3.6, "#dcb680"); oval(x + 13, y - 5, 1.4, 1.6, "#a5774a"); } },
    gold() { for (const [x, y] of [[4, 23], [15, 23], [9.5, 15]]) { poly([[x, y + 5], [x + 2, y], [x + 11, y], [x + 13, y + 5]], "#c8952c"); poly([[x + 2, y], [x + 4, y - 3], [x + 11, y - 3], [x + 11, y]], "#ffe08a"); } },
    stone() { poly([[3, 24], [7, 12], [16, 8], [21, 15], [19, 27], [8, 28]], "#a7a69e"); poly([[7, 12], [16, 8], [21, 15], [12, 17]], "#d6d4ca"); poly([[18, 27], [20, 18], [27, 17], [30, 24], [26, 28]], "#8b8a84"); poly([[20, 18], [27, 17], [26, 21]], "#c0beb4"); },
    people() { oval(12, 10, 4.4, 4.8, "#d9a877"); poly([[4, 28], [6, 17], [18, 17], [20, 28]], "#2f6fd0"); oval(22, 12, 3.8, 4.2, "#c08f60"); poly([[19, 28], [18, 18], [27, 18], [29, 28]], "#b99a68"); },
    attack() { stroke([[8, 25], [24, 6]], "#e3e6ea", 3.4); stroke([[7, 19], [14, 25]], "#b48a3a", 2.6); stroke([[9, 23], [5, 28]], "#5a3a20", 3); },
    armour() { poly([[6, 6], [26, 6], [25, 18], [16, 28], [7, 18]], "#8f979f"); poly([[8.5, 8.5], [16, 8.5], [16, 24.6], [9.4, 17]], "#c3cad0"); },
    reach() { g.beginPath(); g.arc(9, 16, 12, -1.1, 1.1); g.strokeStyle = "#8a5a30"; g.lineWidth = 2.6; g.stroke(); stroke([[14, 5], [14, 27]], "#e6dcc2", 1); stroke([[4, 16], [28, 16]], "#d9c9a0", 1.8); poly([[27, 13], [31, 16], [27, 19]], "#c3cad0"); },
    skull() { poly([[7, 14], [9, 7], [16, 4], [23, 7], [25, 14], [22, 20], [21, 26], [11, 26], [10, 20]], "#efe6d0"); poly([[16, 4], [23, 7], [25, 14], [22, 20], [21, 26], [17, 26], [19, 16]], "#cfc4a8"); oval(12, 14.4, 2.9, 3.2, "#3a1a12"); oval(20, 14.4, 2.9, 3.2, "#3a1a12"); oval(12, 14.8, 1.1, 1.1, "#ff7a4a"); oval(20, 14.8, 1.1, 1.1, "#ff7a4a"); poly([[16, 17], [14.6, 20], [17.4, 20]], "#3a1a12"); for (const x of [13, 16, 19]) stroke([[x, 22.4], [x, 26]], "#3a1a12", 1); },
    guard() { poly([[7, 30], [9, 15], [23, 15], [25, 30]], "#a7a69e"); poly([[5, 16], [5, 9], [9, 9], [9, 12], [14, 12], [14, 9], [18, 9], [18, 12], [23, 12], [23, 9], [27, 9], [27, 16]], "#c6c4b8"); poly([[14, 30], [14, 23], [18, 23], [18, 30]], "#3a2819"); stroke([[19, 7], [29, 2]], "#d9c9a0", 1.8); poly([[27, 0], [32, .6], [29, 5]], "#e3e6ea"); },
    leave() { SIGNS.guard(); poly([[1, 20], [7, 20], [7, 13], [12, 13], [12, 20], [18, 20], [9.5, 30]], "#d8b25c"); },
    noguard() { SIGNS.reach(); stroke([[5, 5], [27, 27]], "#e0503a", 3.6); },
    march() { stroke([[5, 27], [22, 8]], "#e3e6ea", 3.2); stroke([[5, 19], [13, 27]], "#b48a3a", 2.6); poly([[17, 18], [30, 21], [21, 30]], "#d8b25c"); },
    stop() { poly([[11, 5], [21, 5], [27, 11], [27, 21], [21, 27], [11, 27], [5, 21], [5, 11]], "#a5382a"); stroke([[11, 16], [21, 16]], "#f0e4c8", 3.4); },
    remove() { stroke([[9, 9], [23, 23]], "#d0553c", 4); stroke([[23, 9], [9, 23]], "#d0553c", 4); },
    tools() { stroke([[7, 26], [20, 9]], "#7d5a36", 3); poly([[13, 8], [20, 2], [29, 10], [25, 14], [20, 10], [17, 13]], "#aeb4ba"); stroke([[25, 26], [12, 10]], "#96704a", 3); poly([[4, 9], [10, 4], [16, 10], [11, 15]], "#8f959b"); },
    cart() { poly([[3, 10], [26, 10], [23, 20], [6, 20]], "#8a6238"); stroke([[3, 10], [26, 10]], "#b98048", 2.4); stroke([[26, 12], [31, 7]], "#7d5a36", 2.4); for (const x of [9, 20]) { oval(x, 23, 5, 5, "#4a3420"); oval(x, 23, 3, 3, "#a5774a"); } oval(10, 8, 4, 3.4, "#c9b58a"); oval(17, 7, 4.4, 3.8, "#b89e6c"); },
    walls() { for (const [x, y, w] of [[3, 20, 12], [16, 20, 13], [3, 13, 6], [10, 13, 12], [23, 13, 6]]) { poly([[x, y], [x + w, y], [x + w, y + 6], [x, y + 6]], "#a7a69e"); poly([[x, y], [x + w, y], [x + w, y + 1.6], [x, y + 1.6]], "#cfcdc2"); } for (const x of [3, 12, 21]) poly([[x, 6], [x + 7, 6], [x + 7, 12], [x, 12]], "#b8b6ac"); },
    gem() { poly([[8, 7], [24, 7], [30, 14], [16, 28], [2, 14]], "#3aa0b8"); poly([[8, 7], [16, 14], [2, 14]], "#8fe0ee"); poly([[8, 7], [24, 7], [16, 14]], "#c8f4fa"); poly([[2, 14], [16, 14], [16, 28]], "#54bdd2"); poly([[24, 7], [30, 14], [16, 14]], "#5fc4d8"); },
    heart() { g.beginPath(); g.moveTo(16, 28); g.bezierCurveTo(-4, 14, 6, 0, 16, 10); g.bezierCurveTo(26, 0, 36, 14, 16, 28); g.fillStyle = "#c23a3a"; g.fill(); oval(10.5, 10.5, 2.6, 2.2, "#f09a90"); },
    star() { poly(Array.from({ length: 10 }, (_, i) => { const r = i % 2 ? 6 : 14, a = i * Math.PI / 5 - Math.PI / 2; return [16 + Math.cos(a) * r, 17 + Math.sin(a) * r]; }), "#f0c850"); },
    chest() { box("#8a5a2c", "#a56e38", "#e0b24a"); },
    royal() { box("#6b3f86", "#8a58a8", "#f6d470"); poly([[10, 7], [9, 0], [13, 3.4], [16, -1], [19, 3.4], [23, 0], [22, 7]], "#f0c850"); },
    weapon() { this.attack(); },
    coat() { poly([[9, 5], [13, 8], [19, 8], [23, 5], [29, 11], [25, 16], [24, 28], [8, 28], [7, 16], [3, 11]], "#8f979f"); poly([[13, 8], [19, 8], [18, 28], [14, 28]], "#c3cad0"); stroke([[8, 21], [24, 21]], "#6d4a2a", 2.4); },
    boots() { for (const x of [3, 16]) { poly([[x + 2, 5], [x + 9, 5], [x + 9, 19], [x + 14, 22], [x + 14, 27], [x + 1, 27]], "#7d5232"); poly([[x + 1, 5], [x + 10, 5], [x + 10, 9], [x + 1, 9]], "#b98048"); stroke([[x + 1, 27], [x + 14, 27]], "#3a2616", 2); } },
    charm() { g.beginPath(); g.arc(16, 9, 9, .5, 2.6, true); g.strokeStyle = "#d8b25c"; g.lineWidth = 1.8; g.stroke(); oval(16, 20, 8, 8.6, "#c8952c"); oval(16, 20, 5.4, 6, "#b23a44"); oval(14, 17.6, 1.8, 1.8, "#f0a0a0"); },
    board() { poly([[4, 5], [28, 5], [28, 27], [4, 27]], "#7a5230"); poly([[7, 8], [17, 7], [18, 20], [8, 21]], "#efe2bd"); poly([[18, 11], [26, 12], [25, 24], [17, 23]], "#e2d1a0"); for (const y of [11, 14, 17]) stroke([[9.5, y], [15, y - .4]], "#8a6a40", 1.2); for (const y of [15, 18]) stroke([[19.6, y], [24, y + .4]], "#8a6a40", 1.2); oval(12, 8.4, 1.5, 1.5, "#c23a3a"); oval(22, 12.6, 1.5, 1.5, "#c23a3a"); },
    squad() { stroke([[9, 29], [9, 3]], "#6d4a2a", 2.4); poly([[10, 4], [27, 4], [22, 11], [27, 18], [10, 18]], "#d8b25c"); poly([[10, 4], [27, 4], [26, 5.6], [10, 5.6]], "#f0d28a"); },
    merchant() { poly([[3, 32], [6, 22], [13, 19], [19, 19], [26, 22], [29, 32]], "#7b3f6b"); poly([[13, 19], [19, 19], [16, 27]], "#e6d3a8"); oval(16, 13.5, 5.6, 6.6, "#d9a877"); poly([[10.4, 14], [21.6, 14], [20, 20], [16, 22.6], [12, 20]], "#8a6a4a"); oval(16, 16.4, 2.4, .9, "#c08f60"); oval(13.8, 12.6, .8, .9, "#2a1a10"); oval(18.2, 12.6, .8, .9, "#2a1a10"); oval(16, 8.6, 10.6, 2.6, "#5a2c4e"); poly([[9, 8.6], [11, 2.6], [20, 1.6], [23, 8.6]], "#7b3f6b"); stroke([[21, 7], [27, 1]], "#e8b83a", 2); oval(25, 27, 4.6, 4.4, "#c8952c"); oval(25, 27, 2.8, 2.6, "#ffe08a"); },
    feast() { poly([[3, 23], [29, 23], [26, 28], [6, 28]], "#8a6238"); oval(15, 18, 10, 7, "#b5682e"); oval(12, 15, 5, 2.6, "#d98d4a"); stroke([[23, 14], [28, 8]], "#f0e4c8", 3); oval(28.6, 6.6, 2, 2, "#f0e4c8"); oval(27, 9.4, 1.8, 1.8, "#f0e4c8"); for (const x of [8, 14]) stroke([[x, 9], [x + 1.4, 6], [x - .6, 3]], "#e6dcc2", 1.2); },
    drums() { oval(16, 25, 11, 4.4, "#5a2618"); poly([[5, 13], [27, 13], [27, 25], [5, 25]], "#a5382a"); for (const x of [5, 12.4, 19.8]) { stroke([[x, 14], [x + 3.7, 27]], "#f0d28a", 1.3); stroke([[x + 7.3, 14], [x + 3.7, 27]], "#f0d28a", 1.3); } oval(16, 13, 11, 4.4, "#d8b25c"); oval(16, 12.6, 9.4, 3.4, "#f0e4c8"); stroke([[4, 2], [14, 11.6]], "#7a5230", 2); stroke([[28, 2], [18, 11.6]], "#7a5230", 2); oval(14, 11.6, 1.8, 1.5, "#c9b58a"); oval(18, 11.6, 1.8, 1.5, "#c9b58a"); },
    truce() { stroke([[8, 30], [8, 3]], "#6d4a2a", 2.4); poly([[9, 4], [28, 6], [24, 12], [28, 19], [9, 18]], "#f4ecd8"); poly([[9, 13], [26, 14.6], [28, 19], [9, 18]], "#d8ccb0"); stroke([[14, 12.6], [17, 9], [21, 9.6]], "#7d9a4c", 1.6); for (const [x, y] of [[15, 9.4], [18, 11.4], [20.6, 7.6]]) oval(x, y, 1.9, 1.1, "#8fae58"); },
    ally() { g.lineWidth = 3.6; for (const [x, c] of [[11.6, "#d8b25c"], [20.4, "#f0d28a"]]) { g.beginPath(); g.arc(x, 17, 7.6, 0, 7); g.strokeStyle = c; g.stroke(); } g.beginPath(); g.arc(11.6, 17, 7.6, -.9, .3); g.strokeStyle = "#d8b25c"; g.stroke(); poly([[12.6, 4], [16, 1], [19.4, 4], [16, 8]], "#c23a3a"); },
    den() { poly([[2, 29], [4, 15], [10, 6], [18, 3], [26, 9], [30, 20], [30, 29]], "#8b8478"); poly([[4, 15], [10, 6], [18, 3], [16, 10], [8, 14]], "#b9b1a0"); g.beginPath(); g.moveTo(9, 29); g.lineTo(9, 19); g.quadraticCurveTo(16, 8, 23, 19); g.lineTo(23, 29); g.closePath(); g.fillStyle = "#150d08"; g.fill(); oval(13, 21, 1.6, 2, "#ffb04a"); oval(19, 21, 1.6, 2, "#ffb04a"); },
    horn() { g.beginPath(); g.moveTo(3, 11); g.quadraticCurveTo(8, 28, 25, 18); g.lineTo(30, 27); g.quadraticCurveTo(6, 36, 1, 13); g.closePath(); g.fillStyle = "#f4ead0"; g.fill(); g.strokeStyle = "#5a3a20"; g.lineWidth = 1.6; g.stroke(); poly([[23, 17], [27, 14], [32, 26], [28, 29]], "#d8a83a"); stroke([[8, 21], [6, 25]], "#d8a83a", 2.6); for (const [x, y] of [[13, 9], [20, 6], [27, 8]]) stroke([[x, y], [x + 1, y - 5]], "#ffe08a", 2); },
    /* What waits behind a door. */
    spikes() { for (const x of [4, 12, 20]) { poly([[x, 25], [x + 4, 5], [x + 8, 25]], "#c3cad0"); poly([[x + 4, 25], [x + 4, 5], [x + 8, 25]], "#7d858d"); } poly([[2, 25], [30, 25], [30, 29], [2, 29]], "#5a3a20"); },
    drop() { g.beginPath(); g.moveTo(16, 2); g.bezierCurveTo(30, 18, 26, 29, 16, 29); g.bezierCurveTo(6, 29, 2, 18, 16, 2); g.fillStyle = "#4cb4d8"; g.fill(); oval(12, 20, 2.6, 4.4, "#c8f0fa"); },
    unknown() { g.font = "700 29px Georgia, serif"; g.textAlign = "center"; g.fillStyle = "#e0b0ff"; g.fillText("?", 16, 26); },
    /* The relics. */
    LAMP() { oval(16, 17, 14, 14, "rgb(255 200 90 / .28)"); poly([[10, 10], [22, 10], [24, 25], [8, 25]], "#ffd66e"); g.beginPath(); g.moveTo(16, 12); g.quadraticCurveTo(22, 19, 16, 24); g.quadraticCurveTo(10, 19, 16, 12); g.fillStyle = "#ff8a2e"; g.fill(); for (const x of [9, 16, 23]) stroke([[x, 10], [x === 9 ? 8 : x === 23 ? 24 : 16, 25]], "#6b4a20", 1.6); poly([[7, 25], [25, 25], [26, 29], [6, 29]], "#8a5f28"); poly([[8, 10], [24, 10], [16, 4]], "#8a5f28"); g.beginPath(); g.arc(16, 4, 3, 0, 7); g.strokeStyle = "#d8b25c"; g.lineWidth = 1.6; g.stroke(); },
    CROWN() { poly([[4, 25], [3, 9], [10, 16], [16, 5], [22, 16], [29, 9], [28, 25]], "#e8b83a"); poly([[16, 5], [22, 16], [29, 9], [28, 25], [16, 25]], "#c8952c"); poly([[4, 25], [28, 25], [28, 29], [4, 29]], "#a87820"); for (const [x, y] of [[3, 8], [16, 4], [29, 8]]) oval(x, y, 2.2, 2.2, "#8ff0c0"); oval(16, 21, 3, 3.4, "#3ec48a"); oval(8, 22, 2, 2.2, "#c23a3a"); oval(24, 22, 2, 2.2, "#c23a3a"); },
    SILK() { oval(16, 16, 11, 9, "#d8c8ee"); for (let i = -4; i < 5; i++) stroke([[7 + Math.abs(i) * .5, 16 + i * 1.9], [25 - Math.abs(i) * .5, 14 + i * 1.9]], i % 2 ? "#a78fce" : "#f6efff", 1.4); poly([[4, 5], [28, 5], [28, 8], [4, 8]], "#8a5a30"); poly([[4, 24], [28, 24], [28, 27], [4, 27]], "#8a5a30"); g.beginPath(); g.moveTo(25, 19); g.quadraticCurveTo(32, 24, 24, 31); g.strokeStyle = "#f6efff"; g.lineWidth = 1.4; g.stroke(); },
    DISC() { for (let i = 0; i < 12; i++) { const a = i * Math.PI / 6; stroke([[16 + Math.cos(a) * 11, 16 + Math.sin(a) * 11], [16 + Math.cos(a) * 15, 16 + Math.sin(a) * 15]], "#f0c850", 2.4); } oval(16, 16, 11.4, 11.4, "#c8952c"); oval(16, 16, 9.4, 9.4, "#ffe08a"); oval(16, 16, 6, 6, "#c8952c"); oval(16, 16, 4, 4, "#54d0d0"); oval(14.6, 14.6, 1.4, 1.4, "#e8ffff"); },
    HEART() { g.save(); g.shadowColor = "#ff5a1e"; g.shadowBlur = 40; SIGNS.heart(); g.restore(); stroke([[16, 11], [14, 16], [18, 19], [15, 25]], "#ffb63a", 1.8); stroke([[8, 13], [11, 17], [9, 20]], "#ff8a2e", 1.4); stroke([[24, 13], [21, 17], [23, 20]], "#ff8a2e", 1.4); },
    route() { SIGNS.cart(); poly([[1, 25], [9, 25], [9, 21.6], [15, 27.4], [9, 32], [9, 29], [1, 29]], "#d8b25c"); },
    age() { poly([[5, 27], [5, 11], [9, 11], [9, 14], [13, 14], [13, 11], [19, 11], [19, 14], [23, 14], [23, 11], [27, 11], [27, 27]], "#c9bfa4"); poly([[13, 27], [13, 21], [16, 18], [19, 21], [19, 27]], "#3a2819"); stroke([[16, 11], [16, 2]], "#5a3a20", 1.6); poly([[16, 2], [24, 4.6], [16, 7]], "#d8b25c"); },
  };
  const STUFF = ["food", "wood", "gold", "stone"];
  SIGNS.arena = () => { for (const k of [1, -1]) { g.save(); g.translate(16, 16); g.scale(k, 1); g.translate(-16, -16); stroke([[7, 26], [24, 5]], "#e3e6ea", 3); stroke([[6.4, 20], [13, 26]], "#d8b25c", 2.4); stroke([[7.6, 25], [4.6, 29]], "#5a3a20", 2.8); g.restore(); } };
  SIGNS.great = () => { for (let i = 0; i < 8; i++) stroke([[20 + Math.cos(i * .785) * 5, 11 + Math.sin(i * .785) * 5], [20 + Math.cos(i * .785) * 11, 11 + Math.sin(i * .785) * 11]], "#ffcf5a", 2.2); stroke([[5, 28], [20, 11]], "#7d5a36", 3.4); poly([[13, 9], [20, 3], [28, 12], [21, 18]], "#c6cacf"); poly([[20, 3], [28, 12], [24.6, 15], [17, 6]], "#8f959b"); };
  ["#8a6a48", "#b9753a", "#b9c2ca", "#e8b83a", "#8fd0e8", "#c98cf0"].forEach((metal, i) => { SIGNS[`rank${i}`] = () => {
    if (i > 2) for (const k of [-1, 1]) for (let n = 0; n < 4; n++) { g.save(); g.translate(16 + k * (11.6 + Math.sin(n) * 1.6), 25 - n * 5.4); g.rotate(k * (.5 - n * .22)); oval(0, 0, 1.9, 3.8, "#6d9a3c"); g.restore(); }
    poly([[7, 5], [25, 5], [24.4, 17], [16, 28], [7.6, 17]], "#2a1c11"); poly([[8.6, 6.6], [23.4, 6.6], [23, 16.4], [16, 25.8], [9, 16.4]], metal); poly([[16, 6.6], [23.4, 6.6], [23, 16.4], [16, 25.8]], "rgb(0 0 0 / .2)");
    if (!i) return; const star = (x, y, r) => poly(Array.from({ length: 10 }, (_, k) => [x + Math.sin(k * .628) * (k % 2 ? r * .45 : r), y - Math.cos(k * .628) * (k % 2 ? r * .45 : r)]), "#fff8e0"); if (i === 1) star(16, 14.6, 4.6); else if (i === 2) { star(13, 13.4, 3.4); star(19, 13.4, 3.4); } else { star(16, 10.8, 3.2); star(12.6, 15.8, 3.2); star(19.4, 15.8, 3.2); }
    if (i > 3) poly([[9, 4.6], [8, -1], [12.4, 1.8], [16, -2], [19.6, 1.8], [24, -1], [23, 4.6]], "#f0cc6a"); }; });
  // The levels
  const arrow = (x, y, r, colour) => { poly([[x, y - r], [x + r, y + r * .1], [x + r * .45, y + r * .1], [x + r * .45, y + r], [x - r * .45, y + r], [x - r * .45, y + r * .1], [x - r, y + r * .1]], colour); };
  SIGNS.level = () => { poly([[16, 1.4], [29, 8.6], [29, 23.4], [16, 30.6], [3, 23.4], [3, 8.6]], "#d8b25c"); poly([[16, 4.4], [26.4, 10.2], [26.4, 21.8], [16, 27.6], [5.6, 21.8], [5.6, 10.2]], "#3a2616"); arrow(16, 15, 8.4, "#1d3a12"); arrow(16, 14.2, 8, "#8fd45c"); };
  SIGNS.levels = () => { for (const [x, y, r] of [[9, 20, 7], [23, 20, 7], [16, 11, 8.6]]) { arrow(x, y + 1.2, r + 1, "#16240f"); arrow(x, y, r, "#8fd45c"); } };
  // The dragon, the tournament and the plague
  SIGNS.dragon = () => { poly([[5, 27], [8, 15], [6, 9], [12, 12], [13, 4], [18, 10], [25, 13], [30, 19], [29, 22], [21, 21], [24, 24], [17, 25], [15, 29]], "#4a4550"); poly([[8, 15], [6, 9], [12, 12], [13, 4], [18, 10]], "#c2552a"); poly([[5, 27], [8, 18], [12, 21], [12, 29]], "#d07a34"); oval(19, 14.6, 2, 1.5, "#ffd84a"); stroke([[19.4, 13.4], [19.4, 15.8]], "#1c1410", .9); oval(27.4, 18, .9, .7, "#1c1410"); poly([[24, 24], [31, 24], [28, 27], [31, 30], [22, 28]], "#ff9a2e"); };
  SIGNS.tourney = () => { for (const k of [1, -1]) { g.save(); g.translate(16, 16); g.scale(k, 1); g.translate(-16, -16); stroke([[4, 29], [27, 4]], k > 0 ? "#e6dcc2" : "#d8b25c", 2.6); poly([[25, 8.4], [29.4, 1.6], [28, 9.8]], "#c3cad0"); g.restore(); } poly([[8, 8], [24, 8], [23.4, 19], [16, 28], [8.6, 19]], "#2a1c11"); poly([[9.6, 9.6], [16, 9.6], [16, 25.8], [10, 18.4]], "#2f6fd0"); poly([[16, 9.6], [22.4, 9.6], [22, 18.4], [16, 25.8]], "#f0e6cc"); };
  SIGNS.plague = () => { poly([[7, 12], [13, 5], [20, 5], [25, 11], [31, 25], [18, 20], [12, 22], [7, 18]], "#e0d3b4"); poly([[18, 20], [31, 25], [24.6, 15]], "#b9a684"); oval(17, 13, 4, 4, "#3a2a18"); oval(17, 13, 2.8, 2.8, "#8fc43c"); poly([[2, 9], [28, 5], [27.4, 7.6], [3, 12]], "#7a5c40"); poly([[8, 9], [10, 1], [21, 0], [23, 7]], "#8f6d4c"); for (const [x, y, r] of [[5, 26, 2.6], [11, 28, 1.7], [4, 20, 1.4]]) oval(x, y, r, r, "#8fc43c"); };
  ["#e9e4d6", "#3f8f45", "#2b2b30"].forEach((cloth, i) => { SIGNS[`knight${i}`] = () => { poly([[6, 14], [9, 6], [16, 3], [23, 6], [26, 14], [24, 26], [16, 30], [8, 26]], "#9aa2aa"); poly([[16, 3], [23, 6], [26, 14], [24, 26], [16, 30]], "#737b83"); poly([[8, 14], [24, 14], [23.4, 17.6], [8.6, 17.6]], "#17120d"); for (const y of [21, 24]) stroke([[12, y], [20, y]], "#3a4048", 1.3); poly([[13, 5], [11, -2], [19, -2], [28, 5], [26, 10], [19, 4]], cloth); }; });
  // Seasons, weather and the red moon
  SIGNS.ward = () => { g.save(); g.shadowColor = "#9fe6ff"; g.shadowBlur = 26; oval(16, 25, 14, 5, "rgb(150 226 255 / .35)"); g.restore(); g.lineWidth = 2; g.strokeStyle = "#e9fbff"; g.beginPath(); g.ellipse(16, 25, 14, 5, 0, 0, 7); g.stroke();
    poly([[9, 25], [9, 17], [16, 11], [23, 17], [23, 25]], "#d8b25c"); poly([[7, 18], [16, 9.5], [25, 18]], "#a2482e"); oval(16, 21, 2.2, 2.6, "#5a3a20");
    g.fillStyle = "rgb(170 232 255 / .3)"; g.beginPath(); g.moveTo(2, 25); g.bezierCurveTo(2, -3, 30, -3, 30, 25); g.closePath(); g.fill(); g.strokeStyle = "#bdf0ff"; g.lineWidth = 1.8; g.beginPath(); g.moveTo(2, 25); g.bezierCurveTo(2, -3, 30, -3, 30, 25); g.stroke(); stroke([[8, 13], [12, 8]], "#ffffff", 2); };
  SIGNS.SPRING = () => { stroke([[4, 28], [14, 18], [28, 12]], "#5a3a20", 2.6); stroke([[14, 18], [17, 8]], "#5a3a20", 1.8); for (const [x, y, r] of [[17, 8, 4.6], [25, 12, 4.6], [9, 21, 3.8]]) { for (let i = 0; i < 5; i++) oval(x + Math.cos(i * 1.257 - 1.57) * r * .62, y + Math.sin(i * 1.257 - 1.57) * r * .62, r * .5, r * .5, "#f6b8c8"); oval(x, y, r * .3, r * .3, "#f0c850"); } };
  SIGNS.SUMMER = () => { for (let i = 0; i < 8; i++) { const a = i * .785; stroke([[16 + Math.cos(a) * 10.4, 16 + Math.sin(a) * 10.4], [16 + Math.cos(a) * 14, 16 + Math.sin(a) * 14]], "#f6c454", 2.8); } oval(16, 16, 7.6, 7.6, "#ffd84a"); oval(14, 14, 3, 2.6, "#fff3b8"); };
  SIGNS.AUTUMN = () => { poly([[16, 2], [19.4, 9], [25, 6.4], [23.6, 13], [30, 15.6], [23, 19.4], [24.6, 25], [17.4, 23], [16, 26], [14.6, 23], [7.4, 25], [9, 19.4], [2, 15.6], [8.4, 13], [7, 6.4], [12.6, 9]], "#d0642a"); poly([[16, 2], [19.4, 9], [25, 6.4], [23.6, 13], [30, 15.6], [23, 19.4], [24.6, 25], [17.4, 23], [16, 26]], "#b04a20"); stroke([[16, 7], [16, 31]], "#f0b860", 1.4); stroke([[16, 18], [24, 13]], "#f0b860", 1); stroke([[16, 18], [8, 13]], "#f0b860", 1); };
  SIGNS.WINTER = () => { for (let i = 0; i < 3; i++) { const a = i * 1.047, c = Math.cos(a), s = Math.sin(a); stroke([[16 - c * 13, 16 - s * 13], [16 + c * 13, 16 + s * 13]], "#dff2fa", 2.2); for (const k of [-1, 1]) for (const d of [-.6, .6]) stroke([[16 + c * 8 * k, 16 + s * 8 * k], [16 + c * 8 * k + Math.cos(a + d) * 4.6 * k, 16 + s * 8 * k + Math.sin(a + d) * 4.6 * k]], "#a8dcf0", 1.7); } };
  const cloud = colour => { oval(11, 13, 7, 6, colour); oval(20, 11, 8, 7, colour); oval(16, 16, 13, 5, colour); };
  SIGNS.RAIN = () => { cloud("#b9c6d0"); for (const x of [8, 15, 22]) stroke([[x + 1.6, 23], [x - .6, 29]], "#5cb8e0", 2); };
  SIGNS.STORM = () => { cloud("#7d8a98"); poly([[17, 17], [10, 25], [15, 25], [12, 32], [22, 22.6], [17, 22.6], [21, 17]], "#ffd84a"); };
  SIGNS.SNOW = () => { cloud("#dfe8ee"); for (const [x, y] of [[9, 25], [16, 28], [23, 25]]) oval(x, y, 1.9, 1.9, "#fff"); };
  SIGNS.moon = () => { oval(16, 16, 14.4, 14.4, "rgb(200 40 24 / .3)"); oval(16, 16, 11, 11, "#c9412c"); oval(14, 14, 8, 8, "#e0654a"); for (const [x, y, r] of [[12, 12, 2.2], [19, 18, 2.8], [18, 10.6, 1.4], [11, 19.4, 1.6]]) oval(x, y, r, r * .9, "#a5301f"); };
  // Eggs, one colour for each rarity
  [["#e8dcc0", "#b99a68"], ["#a9dcea", "#4a94ae"], ["#d6b4ee", "#8a4fb4"], ["#ffd873", "#c8642a"]].forEach(([shell, spot], i) => { SIGNS[`egg${i}`] = () => {
    if (i > 2) { g.save(); g.shadowColor = "#ffc84a"; g.shadowBlur = 8; } g.beginPath(); g.moveTo(16, 3); g.bezierCurveTo(24, 3, 27.4, 14, 26.6, 20); g.bezierCurveTo(26, 27, 21, 29.6, 16, 29.6); g.bezierCurveTo(11, 29.6, 6, 27, 5.4, 20); g.bezierCurveTo(4.6, 14, 8, 3, 16, 3); g.fillStyle = shell; g.fill(); if (i > 2) g.restore();
    for (const [x, y, r] of [[11, 13, 2.4], [20, 10.4, 1.8], [18, 19, 3], [10.4, 22, 1.8], [23, 23, 1.7]]) i > 2 ? poly([[x, y - r * 1.3], [x + r, y], [x, y + r * 1.3], [x - r, y]], spot) : oval(x, y, r, r * .9, spot); oval(11, 9.6, 2.2, 3.4, "rgb(255 255 255 / .55)"); }; });
  // The hunt and the museum
  SIGNS.piece = () => { poly([[4, 5], [13, 7], [20, 4], [28, 6], [27, 14], [29, 21], [27, 28], [18, 26], [11, 29], [4, 26], [6, 18]], "#e2cf9a"); poly([[20, 4], [28, 6], [27, 14], [29, 21], [27, 28], [18, 26], [20, 16]], "#cdb678"); g.setLineDash([2.4, 2.6]); stroke([[8, 23], [12, 15], [18, 18], [22, 12]], "#7a4a24", 1.6); g.setLineDash([]); stroke([[20, 9], [25, 14]], "#c9322a", 2.2); stroke([[25, 9], [20, 14]], "#c9322a", 2.2); };
  SIGNS.museum = () => { poly([[2, 12], [16, 3], [30, 12]], "#e0d6bc"); poly([[6, 11], [16, 5], [26, 11]], "#b8ab8c"); for (const x of [5, 11.6, 18.2, 24.8]) poly([[x, 13], [x + 3, 13], [x + 3, 25], [x, 25]], "#efe8d6"); poly([[2, 25], [30, 25], [30, 29], [2, 29]], "#c9bfa4"); };
  SIGNS.GOLDEN_CROWN = () => { SIGNS.CROWN(); oval(16, 21, 2.2, 2.2, "#c23a3a"); };
  SIGNS.SCEPTRE = () => { stroke([[7, 28], [21, 11]], "#c8952c", 3.6); stroke([[7, 28], [21, 11]], "#ffe08a", 1.2); oval(23, 8.6, 6, 6, "#e08a24"); oval(21.6, 7, 2.4, 2.2, "#ffd27a"); };
  SIGNS.SIGNET = () => { g.beginPath(); g.arc(16, 19, 9, 0, 7); g.strokeStyle = "#e8b83a"; g.lineWidth = 3.6; g.stroke(); poly([[9, 5], [23, 5], [25, 11], [16, 16], [7, 11]], "#b8242e"); poly([[9, 5], [23, 5], [16, 10]], "#ee7a78"); };
  SIGNS.SICKLE = () => { g.beginPath(); g.moveTo(11, 21); g.bezierCurveTo(-2, 6, 16, -3, 28, 7); g.bezierCurveTo(17, 3, 9, 10, 14, 19); g.closePath(); g.fillStyle = "#dfe6ec"; g.fill(); stroke([[12, 20], [18, 29]], "#7a5230", 4); };
  SIGNS.CAULDRON = () => { oval(16, 18, 12, 10, "#a8692a"); oval(12, 17, 4, 6, "#cf9250"); oval(16, 10, 11, 3.4, "#5a3416"); oval(16, 9.6, 12, 3.2, "rgb(207 146 80 / .9)"); oval(16, 9.8, 9.4, 2.2, "#3a200c"); stroke([[8, 26], [6, 30]], "#a8692a", 2.6); stroke([[24, 26], [26, 30]], "#a8692a", 2.6); };
  SIGNS.HARVEST_IDOL = () => { poly([[10, 30], [12, 14], [20, 14], [22, 30]], "#c89a4a"); oval(16, 9, 5.4, 6, "#dcb468"); for (const k of [-1, 1]) { stroke([[16 + k * 4, 17], [16 + k * 11, 10]], "#c89a4a", 2.8); for (let i = 0; i < 3; i++) oval(16 + k * (10.6 + i * .7), 8 - i * 2.4, 1.4, 1.8, "#f0d060"); } oval(14, 8.4, .9, .9, "#3a2410"); oval(18, 8.4, .9, .9, "#3a2410"); };
  SIGNS.HORNED_HELM = () => { for (const k of [-1, 1]) { g.save(); g.translate(16, 0); g.scale(k, 1); g.beginPath(); g.moveTo(8, 16); g.bezierCurveTo(15, 16, 16, 9, 13, 3); g.bezierCurveTo(13, 9, 10, 11, 7, 11); g.closePath(); g.fillStyle = "#efe4c8"; g.fill(); g.restore(); } poly([[7, 25], [7, 15], [11, 8], [21, 8], [25, 15], [25, 25]], "#9aa4ae"); poly([[16, 8], [21, 8], [25, 15], [25, 25], [16, 25]], "#727c86"); poly([[14.4, 8], [17.6, 8], [17.6, 28], [14.4, 28]], "#d8b25c"); stroke([[7, 18], [25, 18]], "#d8b25c", 2); };
  SIGNS.WAR_HORN = () => { g.save(); g.scale(1, .92); SIGNS.horn(); g.restore(); stroke([[8, 21], [12, 17.6]], "#e8b83a", 2.4); stroke([[17, 24], [18, 19]], "#e8b83a", 2.4); };
  SIGNS.RUNE_AXE = () => { stroke([[9, 30], [19, 4]], "#6d4a2a", 3.2); g.beginPath(); g.moveTo(16, 8); g.bezierCurveTo(23, 3, 30, 7, 30, 15); g.bezierCurveTo(27, 19, 19, 20, 13, 16); g.closePath(); g.fillStyle = "#c3cad0"; g.fill(); stroke([[21, 9], [23, 15]], "#4ac8e8", 1.5); stroke([[25.4, 9], [24, 12], [27, 15]], "#4ac8e8", 1.5); };
  SIGNS.COMPASS = () => { oval(16, 16, 13, 13, "#c8952c"); oval(16, 16, 10.4, 10.4, "#1d2c4a"); poly([[16, 6.6], [18, 16], [14, 16]], "#e0503a"); poly([[16, 25.4], [18, 16], [14, 16]], "#f4ead0"); for (const [x, y] of [[10, 11], [22, 12], [11, 21], [21, 21]]) oval(x, y, .9, .9, "#ffe08a"); };
  SIGNS.LANTERN = () => { g.beginPath(); g.arc(16, 7, 4.4, 3.14, 0); g.strokeStyle = "#8a6a2a"; g.lineWidth = 1.8; g.stroke(); poly([[9, 11], [16, 5], [23, 11]], "#8a6a2a"); poly([[10, 11], [22, 11], [23, 26], [9, 26]], "#ffcf5a"); poly([[14, 15], [18, 15], [19, 23], [13, 23]], "#fff6c8"); for (const x of [10, 16, 22]) stroke([[x, 11], [x, 26]], "#6d5020", 1.4); poly([[8, 26], [24, 26], [25, 29], [7, 29]], "#8a6a2a"); };
  SIGNS.SEA_SHELL = () => { for (let i = -3; i <= 3; i++) { g.beginPath(); g.moveTo(16, 28); g.quadraticCurveTo(16 + i * 5.4, 18, 16 + i * 3.7, 6 + Math.abs(i) * 1.9); g.quadraticCurveTo(16 + (i + 1) * 3.7, 5 + Math.abs(i) * 1.9, 16 + (i + 1) * 3, 12); g.closePath(); g.fillStyle = i % 2 ? "#f4b8a4" : "#f8d8c8"; g.fill(); } oval(16, 28, 4.4, 2.2, "#e08a74"); };
  // A medal hangs on a ribbon. Its number is its metal: nothing, bronze, silver or gold.
  ["#4a3a2a", "#b9753a", "#b9c2ca", "#f0c04a"].forEach((metal, i) => { SIGNS[`medal${i}`] = () => {
    const isReal = i > 0; poly([[8, 1], [15, 1], [18, 14], [13, 16]], isReal ? "#2f6fd0" : "#2c241c"); poly([[24, 1], [17, 1], [14, 14], [19, 16]], isReal ? "#8c2f2a" : "#241c16");
    oval(16, 20.6, 9.6, 9.6, isReal ? "rgb(0 0 0 / .35)" : "#120b06"); oval(16, 20, 9.2, 9.2, metal); oval(16, 20, 6.8, 6.8, isReal ? "rgb(0 0 0 / .16)" : "#33271c");
    poly(Array.from({ length: 10 }, (_, k) => { const r = k % 2 ? 2.4 : 5.6, a = k * Math.PI / 5 - Math.PI / 2; return [16 + Math.cos(a) * r, 20.4 + Math.sin(a) * r]; }), isReal ? "#fff6d8" : "#4a3a2a"); }; });
  function box(front, lid, band) {
    poly([[4, 15], [28, 15], [27, 28], [5, 28]], front); poly([[4, 15], [6, 7], [26, 7], [28, 15]], lid); stroke([[4, 15], [28, 15]], band, 2);
    for (const x of [9, 23]) stroke([[x, 8], [x, 27]], band, 2); poly([[13.4, 12.6], [18.6, 12.6], [18.6, 19.4], [13.4, 19.4]], "#ffe08a"); poly([[15.3, 14.6], [16.7, 14.6], [16.7, 17.6], [15.3, 17.6]], "#4a2e16");
  }

  function paint(canvas, picture) {
    const [type, name, more] = picture.split(":"), size = 128;
    canvas.width = canvas.height = size;
    g = canvas.getContext("2d");
    if (type === "sign") { g.scale(size / 32, size / 32); SIGNS[name](); return; }
    if (type === "stuff") { g.scale(size / 32, size / 32); SIGNS[STUFF[name]](); return; }
    if (type === "door") {
      const chamber = Realm.rules.chambers[name] ?? name, sign = { FOES: "attack", HOARD: "chest", TRAP: "spikes", SPRING: "drop", SECRET: "unknown", TREASURE: "chest", BOSS: "skull" }[name], metal = name === "BOSS" ? "#c9453a" : name === "SECRET" ? "#9a72c8" : "#b98f3e";
      canvas.setAttribute("title", chamber); canvas.width = 112; canvas.height = 144; g.scale(3.5, 3.5);
      const arch = k => { g.beginPath(); g.moveTo(16 - 13 * k, 41); g.lineTo(16 - 13 * k, 17); g.quadraticCurveTo(16 - 13 * k, 17 - 14 * k, 16, 17 - 14 * k); g.quadraticCurveTo(16 + 13 * k, 17 - 14 * k, 16 + 13 * k, 17); g.lineTo(16 + 13 * k, 41); g.closePath(); };
      arch(1.16); g.fillStyle = "#8b8478"; g.fill(); arch(1.04); g.fillStyle = "#4b453d"; g.fill(); arch(.94); const wood = g.createLinearGradient(3, 0, 29, 0); wood.addColorStop(0, name === "BOSS" ? "#6b2a20" : "#8a5f38"); wood.addColorStop(1, name === "BOSS" ? "#3a120e" : "#52361d"); g.fillStyle = wood; g.fill();
      for (const x of [9.5, 16, 22.5]) stroke([[x, 6], [x, 41]], "rgb(20 10 4 / .5)", .9); for (const y of [30, 37]) stroke([[4.4, y], [27.6, y]], metal, 2); oval(25, 34, 1.5, 1.5, "#ffe08a");
      oval(16, 18, 10, 10, "rgb(20 12 7 / .9)"); g.beginPath(); g.arc(16, 18, 10, 0, 7); g.strokeStyle = metal; g.lineWidth = 1; g.stroke(); g.translate(8.5, 10.5); g.scale(.47, .47); SIGNS[sign]();
      if (name === "HOARD") { g.translate(17, 0); g.scale(.62, .62); SIGNS.attack(); }
      return;
    }
    if (type === "mission") { canvas.width = 288; g.scale(1.5, 1.5); Scenes.paint(g, name); return; }
    if (type === "hero") {
      g.translate(size * .44, size * .95); g.scale(3.35, 3.35);
      Figures.draw(g, { kind: "HERO", hero: name, colour: colourOf(more || 0), heading: .6, step: null, act: null, load: null });
      return;
    }
    if (type === "pet") {
      const { tall, wide } = Figures.BODIES[name], isFlying = name === "FALCON", k = Math.min(size * .8 / tall, size * .42 / wide) * (isFlying ? 2.1 : name === "DRAKE" ? 1.45 : 1.1); g.translate(size / 2, isFlying ? size * .52 + 26 * k : size * .5 + tall * k * .4); g.scale(k, k);
      Figures.draw(g, { kind: name, stage: Number(more ?? 1), colour: colourOf(0), heading: .6, step: null, act: null, load: null }); return;
    }
    if (type === "unit") {
      const isRider = Figures.RIDERS.has(name), isMachine = Figures.MACHINES.has(name), body = Figures.BODIES[name], isBeast = Boolean(body), scale = isRider ? 2.5 : isMachine ? 2.7 : body ? Math.min(3.8, size * .43 / body.wide, size * .84 / body.tall) : 3.8;
      g.translate(size / 2, size * (isRider ? .95 : isMachine ? .8 : isBeast ? Math.min(.94, .5 + body.tall * scale / size * .5) : .96)); g.scale(scale, scale);
      Figures.draw(g, { kind: name, colour: colourOf(Realm.rules.kinds[name].home || name === "HERO" ? more ?? 0 : -1), heading: .6, step: null, act: null, tool: name === "VILLAGER" ? "axe" : undefined, load: null });
      return;
    }
    const p = type === "site" ? Art.building(name, Number(more ?? 0), 1, Realm.rules.structures[name].size) : Art.growth(name, 1);
    const isDen = Boolean(Realm.rules.dens[name]), wide = type === "site" ? Realm.rules.structures[name].size * 64 : isDen ? 104 : 56, tall = type === "site" ? p.extra.height + Realm.rules.structures[name].size * 32 : isDen ? 88 : name === "TREE" ? 76 : name === "CHEST" ? 48 : 40;
    const scale = size * .94 / Math.max(wide, tall), low = type === "site" ? Realm.rules.structures[name].size * 32 : isDen ? 22 : name === "TREE" ? 10 : 16;
    g.translate(size / 2, size / 2 + (tall / 2 - low) * scale); g.scale(scale, scale); g.drawImage(p.canvas, p.x, p.y, p.width, p.height); if (p.extra?.turn) Art.bow(g, ...p.extra.turn, .5, 0);
  }
  return { paint };
})();

/** The picture of each mission, 192 x 85. */
const Scenes = (() => {
  const W = 192, H = 85.4;
  let g;
  const poly = (points, colour) => { g.beginPath(); points.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); g.fillStyle = colour; g.fill(); };
  const oval = (x, y, rx, ry, colour) => { g.beginPath(); g.ellipse(x, y, rx, ry, 0, 0, 7); g.fillStyle = colour; g.fill(); };
  function sky(high, low) { const s = g.createLinearGradient(0, 0, 0, H); s.addColorStop(0, high); s.addColorStop(1, low); g.fillStyle = s; g.fillRect(0, 0, W, H); }
  function hills(base, height, colour, shift) { const points = [[0, H]]; for (let x = 0; x <= W; x += 6) points.push([x, base - height * (.5 + .5 * Math.sin(x * .035 + shift) * Math.cos(x * .017 + shift * 2))]); points.push([W, H]); poly(points, colour); }
  function mountains(base, colour, snow, tops) { for (const [x, top, half] of tops) { poly([[x - half, base], [x, top], [x + half, base]], colour); const k = .36; poly([[x - half * k, top + (base - top) * k], [x, top], [x + half * k, top + (base - top) * k], [x + half * .12, top + (base - top) * .28], [x - half * .1, top + (base - top) * .42]], snow); } }
  function figure(kind, x, y, scale, isLeft, colour) { g.save(); g.translate(x, y); g.scale(scale, scale); Figures.draw(g, { kind, colour: colour ?? colourOf(0), heading: isLeft ? Math.PI - .5 : .5, step: null, act: null, load: null }); g.restore(); }
  function art(p, x, y, scale) { g.save(); g.translate(x, y); g.scale(scale, scale); g.drawImage(p.canvas, p.x, p.y, p.width, p.height); g.restore(); }
  const house = (name, x, y, scale, age = 2) => art(Art.building(name, age, 1, Realm.rules.structures[name].size), x, y, scale), tree = (seed, x, y, scale) => art(Art.growth("TREE", seed), x, y, scale);
  const SCENES = {
    WOLVES() { sky("#2b3350", "#8a6d78"); oval(150, 18, 9, 9, "#f2e8c4"); hills(54, 16, "#38473f", 1); hills(66, 8, "#2d3a2a", 3); for (const [s, x, y] of [[1, 18, 62], [2, 44, 58], [3, 72, 63], [4, 128, 60], [5, 158, 64], [6, 182, 60]]) tree(s, x, y, .62); figure("WOLF", 96, 74, 1.5, true, colourOf(-1)); figure("WOLF", 134, 80, 1.7, true, colourOf(-1)); },
    MERCHANTS() { sky("#8fc0dc", "#f0e2b8"); hills(52, 18, "#8fae68", 2); hills(64, 8, "#6f9448", 0); poly([[0, 74], [W, 64], [W, 78], [0, H]], "#c4a878"); house("MARKET", 158, 50, .34); figure("VILLAGER", 30, 80, 1.3); g.save(); g.translate(48, 48); g.scale(1.15, 1.15); poly([[3, 10], [26, 10], [23, 20], [6, 20]], "#8a6238"); for (const x of [9, 20]) { oval(x, 23, 5, 5, "#4a3420"); oval(x, 23, 3, 3, "#a5774a"); } oval(10, 8, 5, 4.4, "#c9b58a"); oval(18, 7, 5, 4.4, "#b85c3c"); g.restore(); figure("SPEARMAN", 100, 78, 1.35); },
    PILGRIMS() { sky("#f0c890", "#f6ecd0"); oval(40, 40, 13, 13, "#fff4d0"); hills(56, 20, "#b6b070", 4); hills(68, 8, "#92a058", 1); poly([[0, H], [70, 66], [150, 58], [162, 60], [96, 72], [60, H]], "#d9c498"); house("CHURCH", 156, 50, .4); for (const [x, y] of [[40, 80], [66, 76], [90, 72]]) figure("MONK", x, y, 1.2); },
    FORT() { sky("#54324a", "#d8794c"); hills(50, 20, "#5a4038", 2); hills(70, 8, "#4a3a28", 5); for (let x = 60; x < 150; x += 7) poly([[x, 66], [x, 40], [x + 3.4, 34], [x + 6.8, 40], [x + 6.8, 66]], x % 2 ? "#6d4a2a" : "#7a5633"); poly([[96, 66], [96, 46], [116, 46], [116, 66]], "#2a1a10"); house("TENT", 34, 60, .7); figure("BANDIT", 84, 78, 1.35, true, colourOf(-1)); figure("BANDIT_ARCHER", 130, 79, 1.35, true, colourOf(-1)); },
    RUINS() { sky("#9aa8a0", "#dcd8bc"); hills(56, 16, "#7d8c64", 3); hills(68, 8, "#66784a", 0); for (const [x, top] of [[36, 22], [64, 40], [124, 16], [152, 32]]) { poly([[x, 68], [x + 1, top + 3], [x + 5, top], [x + 9, top + 4], [x + 11, top + 1], [x + 12, 68]], "#b8b6a8"); poly([[x + 8, 68], [x + 8, top + 4], [x + 11, top + 1], [x + 12, 68]], "#94927f"); poly([[x - 2, 68], [x + 14, 68], [x + 14, 72], [x - 2, 72]], "#a4a292"); } poly([[120, 18], [168, 34], [168, 40], [120, 24]], "#c6c4b4"); tree(9, 14, 70, .5); art(Art.growth("CHEST", 1), 94, 70, .8); },
    TOURNAMENT() { sky("#7db4dc", "#e6ecd8"); hills(54, 12, "#86ab5c", 1); poly([[0, 62], [W, 62], [W, H], [0, H]], "#a8bc68"); for (let i = 0; i < 8; i++) { const x = 6 + i * 24; poly([[x, 60], [x, 30], [x + 1.6, 30], [x + 1.6, 60]], "#6d4a2a"); poly([[x + 1.6, 31], [x + 14, 35], [x + 1.6, 39]], i % 2 ? "#f0e4c8" : "#d8b25c"); } poly([[0, 66], [W, 66], [W, 68.4], [0, 68.4]], "#8a6238"); figure("KNIGHT", 58, 80, 1.15); figure("KNIGHT", 134, 80, 1.15, true, "#e8e0cc"); },
    BEAST() { sky("#101a2c", "#3c5a66"); oval(38, 18, 8, 8, "#dfe8e0"); mountains(56, "#26343e", "#5a6e78", [[20, 26, 40], [160, 20, 50]]); poly([[0, 54], [W, 54], [W, H], [0, H]], "#1b3440"); const skin = "#2f6b52"; for (const [x, r] of [[128, 15], [156, 11], [178, 7]]) { g.beginPath(); g.arc(x, 66, r, Math.PI, 0); g.lineWidth = r * .62; g.strokeStyle = skin; g.stroke(); } g.beginPath(); g.moveTo(98, 70); g.bezierCurveTo(108, 50, 74, 48, 84, 28); g.lineWidth = 12; g.strokeStyle = skin; g.stroke(); poly([[92, 18], [96, 32], [78, 36], [58, 32], [60, 27], [76, 20]], "#3a7d60"); poly([[92, 18], [100, 10], [96, 24]], "#c8b06a"); oval(80, 25, 2.2, 2.2, "#ffd84a"); for (const y of [70, 76, 81]) poly([[20, y], [W - 14, y], [W - 40, y + 1.4], [44, y + 1.4]], "rgb(170 210 220 / .22)"); },
    CROWN() { sky("#a8c8dc", "#eef2f0"); mountains(66, "#7d8ea0", "#f4f8fa", [[36, 14, 54], [150, 8, 62], [96, 28, 50]]); hills(74, 10, "#e8eef0", 2); g.save(); g.translate(96, 60); oval(0, 9, 22, 4, "rgb(90 110 130 / .35)"); poly([[-17, 8], [-20, -12], [-9, -3], [0, -18], [9, -3], [20, -12], [17, 8]], "#e8b83a"); poly([[-17, 8], [17, 8], [17, 3], [-17, 3]], "#b8842a"); for (const [x, y, c] of [[-20, -13, "#c23a3a"], [0, -19, "#3aa0b8"], [20, -13, "#c23a3a"]]) oval(x, y, 2.6, 2.6, c); g.restore(); },
    ISLAND() { sky("#8ba4b0", "#d6dcd4"); poly([[0, 56], [W, 56], [W, H], [0, H]], "#5b8494"); g.save(); g.beginPath(); g.ellipse(126, 62, 52, 9, 0, 0, 7); g.fillStyle = "#cbb98a"; g.fill(); g.beginPath(); g.ellipse(126, 58, 44, 8, 0, 0, 7); g.fillStyle = "#7b9a54"; g.fill(); g.restore(); mountains(57, "#8d8a80", "#b8b6aa", [[132, 26, 24]]); for (const [s, x, y] of [[2, 98, 60], [5, 112, 63], [7, 152, 61]]) tree(s, x, y, .55); poly([[18, 70], [54, 70], [47, 78], [25, 78]], "#6d4a2a"); poly([[35, 68], [35, 40], [37, 40], [37, 68]], "#4a3420"); poly([[38, 42], [56, 62], [38, 64]], "#f0e4c8"); for (const [x, y, w] of [[60, 48, 46], [150, 40, 60], [20, 58, 40], [170, 66, 44]]) oval(x, y, w, 5, "rgb(236 240 236 / .4)"); },
  };
  return { paint(canvas, name) { g = canvas; SCENES[name](); } };
})();

const Panel = (() => {
  const $ = id => document.getElementById(id);
  const KEYS = ["Q", "W", "E", "R", "T", "A", "S", "D", "F", "G", "Z", "X", "C", "V", "B"];
  /** The buildings have three pages. */
  const HOMES = [["HOUSE", "MILL", "LUMBER_CAMP", "MINING_CAMP", "FARM", "HERO_HALL", "MARKET", "CHURCH", "TOWN_CENTER", "MONUMENT"], ["BARRACKS", "ARCHERY_RANGE", "STABLE", "WATCH_TOWER", "BLACKSMITH", "CASTLE", "SIEGE_WORKSHOP", "WALL", "GATE", "DOCK"], ["SPIKES", "OIL_CAULDRON", "BALLISTA", "MUSEUM"]];
  const PAGES = [["site:HOUSE", "Buildings for the town"], ["site:BARRACKS", "Buildings for war and sea"], ["site:OIL_CAULDRON", "Traps and the museum"]];
  const CRAFTS = { BLADES: "attack", POINTS: "reach", MAIL: "armour", TOOLS: "tools", CARTS: "cart", WALLS: "walls" };
  const STUFF = ["food", "wood", "gold", "stone"];
  /** What the new kinds are for. */
  const TRAVEL = { CART: "Goes to a market or a town center at peace with you, and brings gold. A longer way brings more", MERCHANT_SHIP: "Goes to a dock at peace with you, and brings gold. A longer way brings more", FISHING_BOAT: "Catches fish and brings them to the dock" };
  const picture = (name, props) => h("canvas", { picture: name, "aria-hidden": "true", ...props });
  let shown = [], tip = null, page = 0;
  const wish = { rivals: 3, level: "NORMAL", size: 240, folk: null };
  let hasChosen = false;
  /** The people of the player. */
  const ownFolk = () => Realm.rules.folks[Realm.rules.folk[0]];

  const canPay = price => price.every((p, i) => p <= Realm.state.stock[i]);

  function top() {
    const s = Realm.state, idle = s.workers[4];
    patch($("top"),
      s.stock.map((amount, i) => h("div", { class: "stuff", title: `${STUFF[i][0].toUpperCase()}${STUFF[i].slice(1)}. ${i ? "Villagers" : "Villagers and boats"}: ${s.workers[i]}` }, picture(`stuff:${i}`), h("b", {}, amount), h("small", {}, s.workers[i] || ""))),
      h("div", { class: `stuff ${s.people >= s.room ? "short" : ""}`, title: "People and room for people" }, picture("sign:people"), h("b", {}, `${s.people}/${s.room}`)),
      h("button", { class: "stuff", key: "gems", title: "Gems. Open your heroes (Y)", onclick: () => Hall.open() }, picture("sign:gem"), h("b", {}, s.gems)),
      Levels.town(),
      h("span", { class: "age", title: `Age ${s.age + 1} of ${Realm.rules.ages.length}` }, Realm.rules.ages[s.age].label),
      idle > 0 && h("button", { class: "idle", key: "idle", title: "Next villager without work (.)", onclick: () => Main.nextIdle() }, picture("unit:VILLAGER"), h("b", {}, idle)),
      h("div", { class: "speeds", key: "speeds", role: "group", "aria-label": "Speed" }, [[0, "Pause"], [1, "1×"], [2, "2×"], [4, "4×"]].map(([speed, label]) =>
        h("button", { "aria-pressed": String(s.speed === speed), onclick: () => Main.order("speed", speed) }, label))),
      h("button", { class: "plain", key: "menu", onclick: () => menu(true) }, "Menu"));
    const goal = $("goal"); goal.hidden = !s.goal;
    if (s.goal) patch(goal, s.goal.label, s.goal.amount > 1 && h("b", {}, `${s.goal.done}/${s.goal.amount}`));
  }

  const squadFace = x => x.leader ? `hero:${x.leader}` : x.face ? `unit:${x.face}` : "sign:squad";

  function squad(x) {
    return h("li", { key: `squad${x.number}`, class: "team" }, h("button", { class: `hero ${x.leader ? Realm.rules.heroes[x.leader].rarity : "COMMON"} ${x.mission ? "resting" : ""}`, "aria-label": `Squad ${x.number}`, "aria-pressed": String(!x.mission && x.count > 0 && Main.isChosen(x)), title: x.mission ? Realm.rules.missions[x.mission].label : `Squad ${x.number}: ${x.count} units. Two clicks show the place`, onclick: () => Main.toSquad(x.number) },
      picture(squadFace(x)), h("b", { class: "number" }, x.number), h("em", {}, x.count), x.mission ? h("small", {}, clock(x.left)) : h("i", { fill: `${x.hp * 100}%` })),
      x.missing > 0 && h("button", { class: `more ${canPay(x.price) ? "" : "poor"}`, title: `Train ${x.missing} missing`, onclick: () => Main.order("refill", x.number) }, `+${x.missing}`));
  }

  /** The squads, and the heroes who are in no squad, for a fast look and a fast click. */
  function heroes() {
    const s = Realm.state, box = $("heroes"), squads = s.squads.filter(x => x.count || x.missing), led = new Set(squads.flatMap(x => x.units));
    const hasHall = [...Realm.sites.values()].some(x => x.owner === 0 && x.structure === "HERO_HALL" && x.built === 1), places = Realm.rules.ages[s.age].heroes - s.heroes.filter(x => x.unit).length;
    const list = s.heroes.filter(x => x.unit > 0 && !led.has(x.unit) || x.rest > 0), canGo = hasHall && s.squads.some(Missions.isReady), ready = s.heroes.filter(x => !x.unit && !x.rest);
    box.hidden = s.lords[0][2] || !squads.length && !list.length && !(hasHall && ready.length && places > 0);
    patch(box, squads.map(squad), list.map(x => { const unit = Realm.units.get(x.unit), rule = Realm.rules.heroes[x.id]; return h("li", { key: x.id }, h("button", { class: `hero ${rule.rarity} ${x.unit ? "" : "resting"}`, title: `${rule.label} ${rule.title}`, onclick: () => x.unit ? Main.toHero(x.unit) : Hall.open(x.id), ondblclick: () => Hall.open(x.id) },
      picture(`hero:${x.id}`), h("b", {}, x.level), x.unit ? h("i", { fill: `${unit ? unit.hp / unit.maxHp * 100 : 0}%` }) : h("small", {}, clock(x.rest)))); }),
      hasHall && ready.length > 0 && places > 0 && h("li", { key: "call" }, h("button", { class: "call", onclick: () => Hall.open(ready[0].id) }, "Call a hero")),
      canGo && h("li", { key: "board" }, h("button", { class: "call", onclick: () => Missions.open() }, "Missions")));
  }

  /** A friend of the player has a sign. */
  function signOf(id) { const pact = Council.townOf(id)?.pact; return pact && pact !== "WAR" && h("em", { title: pact === "ALLIANCE" ? "Your ally" : "Truce" }, picture(pact === "ALLIANCE" ? "sign:ally" : "sign:truce")); }

  /** Who is in this game, and how strong each town is. */
  function lords() {
    const s = Realm.state, box = $("lords"); box.hidden = s.lords.length < 2;
    if (box.hidden) return;
    patch(box, s.lords.map(([, score, isFallen], id) => ({ id, score, isFallen })).sort((a, b) => a.isFallen - b.isFallen || b.score - a.score || a.id - b.id).map(l =>
      h("li", { key: l.id, class: l.isFallen ? "gone" : null }, h("button", { disabled: Boolean(l.isFallen), title: l.isFallen ? "This town has fallen" : "Show this town", onclick: () => Main.toTown(l.id) }, h("i", { ink: colourOf(l.id) }), h("span", {}, Realm.rules.names[l.id]), !l.isFallen && h("small", { title: "Level of the town" }, s.lords[l.id][3]), signOf(l.id), h("b", {}, l.isFallen ? "–" : l.score)))));
  }

  /** The orders for the selection, each with its place in the grid. */
  function orders() {
    const units = Main.chosenUnits(), site = Main.chosenSite(), age = Realm.state.age, list = [], pet = [...Realm.selection].map(id => Realm.units.get(id)).find(u => u && Realm.isTame(u));
    const put = (slot, order) => list.push({ slot, ...order });
    if (units.some(u => u.kind === "VILLAGER")) {
      [...HOMES[page].map((name, i) => [name, i]), [ownFolk().seat, 13]].forEach(([name, i]) => {
        const rule = Realm.rules.structures[name], made = Realm.madeOf(name, age);
        put(i, { picture: `site:${name}`, label: made.label, price: made.price, text: rule.effect, lock: rule.age > age ? Realm.rules.ages[rule.age].label : null, isOn: Realm.ghost?.structure === name, act: () => Main.place(name) });
      });
      const next = (page + 1) % HOMES.length; put(12, { picture: PAGES[next][0], label: PAGES[next][1], act: () => { page = next; tip = null; Realm.ghost = null; drawOrders(); } });
    }
    if (pet?.owner === 0) put(0, { picture: "sign:egg1", label: "Companions", act: () => Stable.open() });
    if (units.length) put(10, { picture: "sign:stop", label: "Stop", act: () => Main.command("stop") });
    if (units.some(Main.isSoldier)) put(11, { picture: "sign:march", label: "March", text: "Walk to a place and fight every enemy on the way", isOn: Realm.isAiming, act: () => Main.aim() });
    if (units.some(Main.canJoin) && !units.some(u => u.kind === "VILLAGER")) {
      const own = Realm.state.squads.find(Main.isChosen);
      for (const x of Realm.state.squads) put(x.number - 1, { picture: "sign:squad", mark: x.number, label: `Squad ${x.number}`, text: x === own ? null : x.mission ? "This squad is on a mission" : x.count ? `These units take the place of the ${x.count} in it now` : `Key ${x.number} selects them again`, isOn: x === own, act: () => Main.form(x.number) });
      if (own?.missing) put(5, { picture: `unit:${own.face}`, mark: "+", label: `Train ${own.missing} missing`, price: own.price, act: () => Main.order("refill", own.number) });
      if (own) put(6, { picture: "sign:board", label: "Missions", act: () => Missions.open(own.number) });
      if (own) put(7, { picture: "sign:people", label: "End this squad", text: "The units stay", act: () => Main.order("form", own.number) });
    }
    if (site && site.built === 1) {
      Object.entries(Realm.rules.kinds).filter(([, k]) => k.home === site.structure).forEach(([name, kind], i) =>
        put(site.structure === "MARKET" ? 3 : i, { picture: `unit:${name}`, label: kind.label, price: kind.price, lock: kind.age > age ? Realm.rules.ages[kind.age].label : null, stats: kind, text: TRAVEL[name], act: isMany => Main.train(site, name, isMany ? 5 : 1) }));
      const next = Realm.rules.ages[age + 1];
      if (site.structure === "TOWN_CENTER" && next) put(5, { picture: "sign:age", label: next.label, price: next.price, text: news(age + 1), needs: needs(age) ?? (Realm.state.level < Realm.rules.levels.last[age] ? `The Town Center needs level ${Realm.rules.levels.last[age]} first` : null), act: () => Main.order("advance", site.id) });
    }
    if (site?.built === 1 && Realm.rules.structures[site.structure].guards) {
      const most = Realm.rules.structures[site.structure].guards;
      if (site.guards.length < most) put(0, { picture: "sign:guard", label: "Send a guard", text: "Each guard makes it shoot faster, and archers hit harder", act: () => Main.sendGuard(site) });
      if (site.guards.length) put(1, { picture: "sign:leave", label: "All guards come down", act: () => Main.order("leave", site.id, 0) });
    }
    if (site?.built === 1 && site.structure === "BLACKSMITH") Object.entries(Realm.rules.crafts).forEach(([name, craft], i) => {
      const level = Realm.state.crafts[i], step = craft.levels[level];
      put(i, { picture: `sign:${CRAFTS[name]}`, label: craft.label, pips: [level, craft.levels.length], text: craft.effect, price: step?.price, lock: step && step.age > age ? Realm.rules.ages[step.age].label : null, isDone: !step, act: () => Main.order("research", site.id, name) });
    });
    if (site?.built === 1 && site.structure === "MARKET") [0, 1, 3].forEach((stuff, i) => {
      const [cost, gain] = Realm.state.rates[stuff], name = STUFF[stuff], n = Realm.rules.trade;
      put(i, { picture: `stuff:${stuff}`, mark: "+", label: `Buy ${n} ${name}`, price: [0, 0, cost, 0], act: isMany => Main.repeat(isMany ? 5 : 1, "buy", name.toUpperCase()) });
      put(i + 5, { picture: `stuff:${stuff}`, mark: "−", label: `Sell ${n} ${name}`, price: [0, 1, 2, 3].map(k => k === stuff ? n : 0), text: `You get ${gain} gold`, act: isMany => Main.repeat(isMany ? 5 : 1, "sell", name.toUpperCase()) });
    });
    if (site?.built === 1 && site.structure === "HERO_HALL") {
      put(0, { picture: `hero:${Realm.state.heroes[0]?.id ?? "ODO"}`, label: "Heroes", act: () => Hall.open() });
      put(1, { picture: "sign:chest", label: "Chest", text: "A card of a hero or a thing for a hero", price: [0, 0, Realm.rules.chest.gold, 0], act: () => Main.order("chest", "normal") });
      put(2, { picture: "sign:royal", label: "Royal chest", text: "Always rare or better", gems: Realm.rules.chest.gems, act: () => Main.order("chest", "royal") });
      put(3, { picture: "sign:board", label: "Missions", text: "Work for a squad with a hero", act: () => Missions.open() });
    }
    if (site?.built === 1 && site.structure === "MUSEUM") put(0, { picture: "sign:museum", label: "Museum", text: "Maps, collections and medals", act: () => Museum.open() });
    if (site && !units.length) Levels.orders(site, put);
    if (units.length || site) put(14, { picture: "sign:remove", label: units.length && units.every(u => u.hero) ? "Send to the hall" : "Delete", act: () => Main.remove() });
    return list;
  }

  /** What a new age brings. */
  function news(age) {
    const rule = Realm.rules.ages[age], before = Realm.rules.ages[age - 1], all = [...Object.values(Realm.rules.structures), ...Object.values(Realm.rules.kinds)].filter(x => x.age === age && (!x.folk || x.folk === Realm.rules.folk[0])).map(x => x.label);
    const tower = Realm.rules.structures.WATCH_TOWER.ages, walls = Realm.rules.structures.WALL.ages;
    if (walls[age].label !== walls[age - 1].label) all.push(`${walls[age].label} and ${tower[age].label}`);
    if (rule.bonus > before.bonus) all.push(`${rule.bonus - before.bonus}% more power for soldiers and villagers`);
    if (rule.people > before.people) all.push(`up to ${rule.people} people`);
    if (rule.heroes > before.heroes) all.push(`${rule.heroes} heroes at the same time`);
    if (Object.values(Realm.rules.crafts)[0].levels.some(l => l.age === age && l !== Object.values(Realm.rules.crafts)[0].levels[0])) all.push("better work of the blacksmith");
    return `New: ${all.join(", ")}`;
  }
  function needs(age) {
    const { landmarks, landmarksNeeded } = Realm.rules.ages[age], own = new Set([...Realm.sites.values()].filter(x => x.owner === 0 && x.built === 1).map(x => Realm.rules.structures[x.structure].label));
    if (landmarks.filter(l => own.has(l)).length >= landmarksNeeded) return null;
    return landmarks.length > landmarksNeeded ? `Build two of these first: ${landmarks.join(", ")}` : `Build this first: ${landmarks.join(", ")}`;
  }

  function drawOrders() {
    shown = orders();
    const slots = Array.from({ length: 15 }, (_, i) => shown.find(o => o.slot === i));
    patch($("orders"), slots.map((order, i) => order
      ? h("button", { key: order.picture + order.label, class: `order ${order.lock ? "locked" : order.isDone ? "done" : order.price && !order.isPart && !canPay(order.price) || order.gems > Realm.state.gems || order.needs ? "poor" : ""}`, "aria-label": order.label, "aria-pressed": order.isOn == null ? null : String(order.isOn),
        onclick: e => run(order, e.shiftKey), onpointerenter: () => { tip = order.slot; drawTip(); }, onpointerleave: () => { tip = null; drawTip(); }, onfocus: null }, picture(order.picture + (order.picture.startsWith("site") ? `:${Realm.state.age}` : "")), h("kbd", {}, KEYS[i]), order.mark && h("em", {}, order.mark), order.pips && h("span", { class: "pips" }, Array.from({ length: order.pips[1] }, (_, k) => h("i", { class: k < order.pips[0] ? "on" : null }))))
      : h("span", { key: `empty${i}` })));
    drawTip();
  }

  function run(order, isMany) {
    if (order.lock) { Main.refuse(`You need the ${order.lock}.`); return; }
    if (order.isDone) { Main.refuse("This is the best level."); return; }
    order.act(isMany);
  }

  function drawTip() {
    const order = shown.find(o => o.slot === tip), box = $("tip");
    box.hidden = !order;
    if (!order) return;
    patch(box, h("h3", {}, order.label), order.price && h("ul", { class: "price" }, priceOf(order.price)), order.gems && h("ul", { class: "price" }, h("li", { class: order.gems > Realm.state.gems ? "short" : null }, picture("sign:gem"), order.gems)), order.stats && facts(order.stats), order.text && h("p", {}, order.text), order.needs && h("p", { class: "warn" }, order.needs), order.lock && h("p", { class: "warn" }, `Needs the ${order.lock}`));
  }
  const priceOf = price => price.map((p, i) => p > 0 && h("li", { class: p > Realm.state.stock[i] ? "short" : null }, picture(`stuff:${i}`), p));
  const facts = kind => kind.attack > 0 && h("ul", { class: "stats" }, kind.attack > 0 && h("li", { title: "Attack" }, picture("sign:attack"), kind.attack), h("li", { title: "Armour" }, picture("sign:armour"), kind.armour), kind.reach > 0 && h("li", { title: "Range" }, picture("sign:reach"), kind.reach));
  const meter = (part, isGold) => h("div", { class: `meter ${isGold ? "gold" : ""}` }, h("i", { fill: `${Math.max(0, Math.min(1, part)) * 100}%` }));

  const nameOf = u => Realm.isTame(u) ? Realm.beastOf(u).names[u.stage] : u.hero ? Realm.rules.heroes[u.hero].label : Realm.rules.kinds[u.kind].label;
  const faceOf = (u, owner = 0) => Realm.isTame(u) ? `pet:${u.kind}:${u.stage}` : u.hero ? `hero:${u.hero}:${owner}` : `unit:${u.kind}:${owner}`;

  /** The name of a rival. The things of the player and of nobody need none. */
  const owner = thing => thing.owner > 0 && h("p", { class: "owner" }, h("i", { ink: colourOf(thing.owner) }), Realm.rules.names[thing.owner]);

  function chosen() {
    const box = $("chosen"), ids = [...Realm.selection], units = ids.map(id => Realm.units.get(id)).filter(Boolean);
    if (units.length > 1) {
      patch(box, h("ul", { class: "crowd" }, units.slice(0, 60).map(u => h("li", { key: u.id }, h("button", { class: "mini", "aria-label": nameOf(u), onclick: e => Main.choose(e.shiftKey ? ids.filter(id => id !== u.id) : [u.id]) }, picture(faceOf(u)), h("i", { fill: `${u.hp / u.maxHp * 100}%` }))))));
      return;
    }
    if (units.length === 1) {
      if (Realm.rules.bosses[units[0].kind]) { patch(box, boss(units[0].id, units[0].kind, units[0])); return; }
      const [u] = units, mine = u.owner === 0 && Realm.state.heroes.find(x => x.unit === u.id), kind = mine ? { ...mine, reach: Realm.rules.heroes[u.hero].reach } : Realm.rules.kinds[u.kind];
      patch(box, picture(faceOf(u, u.owner), { class: "face" }), h("div", { class: "facts" }, h("h2", {}, nameOf(u)), owner(u), (u.hero || Realm.isTame(u)) && h("p", {}, `Level ${u.level}`), meter(u.hp / u.maxHp), h("p", {}, `${u.hp}/${u.maxHp}`), kind.attack > 0 && (!u.hero || mine) && facts(kind),
        u.amount > 0 && h("ul", { class: "stats" }, h("li", {}, picture(`stuff:${u.load}`), u.amount))),
        u.hero && h("div", { class: "facts wide" }, h("p", {}, Realm.rules.heroes[u.hero].talent), mine && h("ul", { class: "worn" }, mine.gear.map(x => h("li", { class: x.rarity, title: `${x.name}: ${x.effect}` }, picture(Hall.signOf(x.slot))))), mine && h("button", { class: "plain", onclick: () => Hall.open(u.hero) }, "Equipment")));
      return;
    }
    const site = Realm.sites.get(ids[0]), node = Realm.nodes.get(ids[0]);
    if (site) {
      const rule = Realm.rules.structures[site.structure], made = Realm.madeOf(site.structure, MapView.ageOf(site.owner));
      patch(box, picture(`site:${site.structure}:${MapView.ageOf(site.owner)}`, { class: "face" }), h("div", { class: "facts" }, h("h2", {}, made.label), owner(site), meter(site.hp / Realm.hpOf(site)), h("p", {}, `${site.hp}/${Realm.hpOf(site)}`),
        site.built < 1 && [h("p", {}, "Under construction"), meter(site.built, true)]), Levels.facts(site), site.built === 1 && rule.guards > 0 && site.guards && guards(site, rule), site.queue && queue(site));
    } else if (node && Realm.denOf(node)) entrance(node);
    else if (node) {
      const rule = Realm.rules.growths[node.growth];
      patch(box, picture(`growth:${node.growth}`, { class: "face" }), h("div", { class: "facts" }, h("h2", {}, rule.label), rule.stuff >= 0 ? h("ul", { class: "stats" }, h("li", {}, picture(`stuff:${rule.stuff}`), node.amount)) : h("p", {}, "Send a hero to open it")));
    } else {
      const lair = Realm.state.bosses.find(b => b[0] === Realm.lair), unit = lair && Realm.units.get(lair[0]);
      patch(box, lair && boss(lair[0], lair[1], unit));
    }
  }

  /** A boss: its loot, how much each town did against it, and the friends who can come. The unit is null while nobody sees it. */
  function boss(id, name, unit) {
    const rule = Realm.rules.bosses[name], parts = Realm.state.bosses.find(b => b[0] === id)?.[5] ?? [], friends = Realm.state.towns.filter(t => t.pact !== "WAR" && !Realm.state.lords[t.id][2]);
    return [picture(`unit:${name}`, { class: "face" }), h("div", { class: "lair" }, h("h2", {}, Realm.rules.kinds[name].label),
      unit && h("div", { class: "life" }, meter(unit.hp / unit.maxHp), h("p", {}, `${unit.hp}/${unit.maxHp}`)),
      h("div", { class: "both" }, facts(Realm.rules.kinds[name]), h("p", {}, `Bring ${rule.army} soldiers or more`)),
      h("div", { class: "both" }, spoils(rule), parts.some(Boolean) && h("ul", { class: "parts", title: "The damage of each town. The loot has the same parts" }, parts.map((part, owner) => part > 0 && h("li", {}, h("i", { ink: colourOf(owner) }), `${part}%`)))),
      rule.isTitan && h("div", { class: "both" }, friends.length ? friends.map(t => plead(t, id)) : Realm.state.towns.some(t => !Realm.state.lords[t.id][2]) && h("button", { class: "plain", onclick: () => Council.open() }, "Make peace to get help"))) ];
  }
  function plead(town, id) {
    const call = town.call?.boss === id && town.call.isMine ? town.call : null, name = Realm.rules.names[town.id];
    if (call && call.isYes !== false) return h("p", { key: town.id, class: "helper" }, h("i", { ink: colourOf(town.id) }), call.isYes == null ? `${name} thinks about it` : call.isThere ? `${name} waits for your attack` : `${name} is on its way`);
    return h("button", { key: town.id, class: "plain", title: call?.reason, onclick: async () => { if (await Main.order("arms", town.id, id)) Sound.play("horn"); } }, `Ask ${name} for help`);
  }

  /** A dungeon: what it needs, what waits at its end, and the squads that can go. */
  function entrance(node) {
    const den = Realm.rules.dens[node.growth], relic = Realm.rules.relics.find(r => r.id === den.relic), need = den.needs[Realm.state.age], led = Realm.state.squads.filter(x => x.leader && x.count && !x.mission);
    patch($("chosen"), picture(`growth:${node.growth}`, { class: "face" }), h("div", { class: "facts" }, h("h2", {}, den.label), h("ul", { class: "stats" }, h("li", { title: "The strength that your group needs" }, picture("sign:attack"), need), h("li", { title: `${relic.label}. ${relic.effect}` }, picture(`sign:${den.relic}`), relic.label)), led.length ? led.map(x => { const power = powerOf(x.units); return h("button", { key: x.number, class: "plain send", onclick: () => Main.explore(node, x.units) }, `Send squad ${x.number}`, h("b", { class: power < need * .7 ? "bad" : power >= need ? "good" : null }, power)); }) : h("p", {}, "Right click here with a hero and soldiers")));
  }
  /** The strength of a group in a dungeon: its 12 best people. */
  function powerOf(ids) {
    const all = ids.map(id => Realm.units.get(id)).filter(Boolean).map(u => (Realm.state.powers[u.hero || u.kind] ?? 0) * Math.sqrt(u.hp / u.maxHp));
    return Math.round(all.sort((a, b) => b - a).slice(0, Realm.rules.party).reduce((sum, x) => sum + x, 0));
  }

  /** What a town gets for a boss, and how many soldiers it needs. */
  function spoils(boss) {
    const goods = boss.loot.map((amount, i) => [amount, `stuff:${i}`]).concat([[boss.gems, "sign:gem"]]).filter(([amount]) => amount > 0);
    return h("ul", { class: "stats spoils" }, goods.map(([amount, name]) => h("li", {}, picture(name), amount)), h("li", { title: boss.chest === "royal" ? "Royal chest" : "Chest" }, picture(`sign:${boss.chest}`)));
  }

  function guards(site, rule) {
    const isOwn = site.owner === 0, face = ([id, kind, hp]) => [picture(`unit:${kind}:${site.owner}`), h("i", { fill: `${hp / Realm.rules.kinds[kind].hp * 100}%` })];
    return h("div", { class: "facts wide" }, h("ul", { class: "stats" }, h("li", { title: "Range" }, picture("sign:reach"), rule.range)),
      site.guards.length ? h("ul", { class: "crowd" }, site.guards.map(x => h("li", { key: x[0] }, isOwn ? h("button", { class: "mini", title: "Come down", onclick: () => Main.order("leave", site.id, x[0]) }, face(x)) : h("span", { class: "mini" }, face(x))))) : h("p", { class: "warn" }, isOwn ? "It does not shoot without a guard" : "No guards"));
  }

  /** The bosses that live in this land now. */
  function bosses() {
    return [...Realm.state.bosses].sort((a, b) => (b[4] > 0) - (a[4] > 0)).map(b => h("button", { key: `boss${b[0]}`, class: `hero boss ${b[4] ? "titan" : ""}`, title: Realm.rules.kinds[b[1]].label + (b[4] ? `. It goes back to sleep in ${clock(b[4])}` : ""), onclick: () => Main.toBoss(b) }, picture(`unit:${b[1]}`), b[4] > 0 && h("small", {}, clock(b[4]))));
  }

  function queue(site) {
    const { kinds, crafts, ages } = Realm.rules, label = name => (kinds[name] ?? crafts[name] ?? ages.find(a => a.id === name)).label;
    return h("div", { class: "queue" }, h("div", { class: "now" }, label(site.queue[0]), site.isWaiting ? h("span", { class: "warn" }, "No room: build a house") : meter(site.progress, true)),
      h("ol", {}, site.queue.map((name, i) => h("li", {}, h("button", { class: "mini", title: `Cancel ${label(name)}`, onclick: () => Main.order("cancel", site.id, i) }, picture(kinds[name] ? `unit:${name}` : crafts[name] ? `sign:${CRAFTS[name]}` : "sign:age"))))));
  }

  function notices(list) {
    patch($("notices"), list.map(n => h("li", { key: n.key, class: n.tone }, n.x >= 0 ? h("button", { onclick: () => MapView.look(n.x, n.y) }, n.text) : n.text)));
  }

  function menu(isOpen) {
    const box = $("menu"); box.hidden = !isOpen;
    if (!isOpen) return;
    const HELP = [["Click", "Select. Drag for a group, two clicks for all of the same type"], ["Right click", "Order: walk, gather, build, attack. For a building: where new units go"], ["Drag with the right button", "Move the map. Also with the arrows or two fingers"], ["Wheel, pinch, + −", "Zoom"],
      ["March, then click", "Soldiers fight every enemy on the way"], ["Wall, then drag", "Build a line of pieces. It holds on to towers and other walls. Two clicks do the same"], ["L and I", "Your companions, and the museum with your maps and medals"], ["Gate on a wall", "Your people and your friends walk through it"], ["Name at the bottom right", "Show this town"], ["N", "The other towns: truces, alliances and gifts"], ["Cart or merchant ship", "Right click on the market or the dock of a town at peace"], ["Right click on your own trader", "Soldiers walk with it and protect it"], ["Boat, then right click on fish", "It catches them and brings them to the dock"], ["Right click on a watch tower", "Soldiers on foot guard it. Only then it shoots"], ["Q to B", "The orders at the bottom left. With Shift: 5 units, or more than one building"], ["H", "Town center"], ["Y", "Your heroes, their things and the chests"], ["Treasure chest", "Send a hero to it with the right button"], ["Dungeon", "Send a hero with soldiers into it. Choose the doors, and use the war cry when it is dangerous"], ["U", "The dungeons and your relics"], ["J", "The arena. 1 is the great blow, 2 is the shield"], [".", "Next villager without work"], ["Control + 1 to 4", "The selection is a squad. Its number selects it again"], ["Control + 5 to 9", "Remember a group in the same way"], ["M", "Missions for your squads"], ["O", "The merchant, the gift and the tasks of the day"], ["P", "Pause"], ["K", "Sound and music off or on"]];
    patch(box, h("div", {}, h("h1", {}, "Hearth and Crown"), h("dl", {}, HELP.flatMap(([a, b]) => [h("dt", {}, a), h("dd", {}, b)])),
      h("div", { class: "volumes" }, [["effects", "Sounds"], ["music", "Music"]].map(([name, label]) => h("label", {}, label, h("input", { type: "range", min: 0, max: 100, step: 5, value: Math.round(Sound.volume[name] * 100), oninput: e => { Sound.set(name, e.target.value / 100); $("menu").querySelector(".mute").textContent = "Sound on"; }, onchange: () => name === "effects" && Sound.play("coin") }))),
        h("div", { class: "speeds", role: "group", "aria-label": "Style of the music" }, [["LOFI", "Lofi"], ["FOLK", "Medieval"]].map(([style, label]) => h("button", { "aria-pressed": String(Music.style === style), onclick: () => { Music.style = style; menu(true); } }, label)))),
      h("div", { class: "row" }, h("button", { class: "main", onclick: () => menu(false) }, "Continue"), h("button", { class: "mute", onclick: () => { Sound.toggle(); menu(true); } }, Sound.isOn ? "Sound on" : "Sound off"),
        Realm.state.isSmall && h("button", { onclick: offer }, "Larger map"), h("button", { onclick: ask }, "New game"))));
    box.querySelector(".main").focus();
  }
  /** A town from the first version can go to the large map with everything that it has. */
  function offer() {
    $("menu").hidden = false;
    patch($("menu"), h("div", {}, h("h1", {}, "A larger land"), h("p", {}, "Your town is still in the first small valley. The large land has six times more ground, three rival towns and treasure chests."), h("p", {}, "Your people, buildings and resources come with you."),
      h("div", { class: "row" }, h("button", { class: "main", onclick: async e => { e.currentTarget.disabled = true; await Main.order("widen"); menu(false); } }, "Move my town"), h("button", { onclick: () => menu(false) }, "Stay here"))));
    $("menu").querySelector(".main").focus();
  }

  /** After some time without the player. */
  function welcome(away) {
    const gains = away.stock.map((amount, i) => amount > 0 && h("li", {}, picture(`stuff:${i}`), `+${amount}`));
    $("menu").hidden = false;
    patch($("menu"), h("div", { class: "end" }, picture("site:TOWN_CENTER:" + Realm.state.age), h("h1", {}, "Welcome back"), h("p", {}, `You were away for ${span(away.seconds * Realm.rules.ticksPerSecond)}. ${gains.some(Boolean) ? "Your villagers brought this home:" : "Your town was quiet."}`),
      gains.some(Boolean) && h("ul", { class: "gains" }, gains),
      h("div", { class: "row" }, h("button", { class: "main", onclick: () => { menu(false); Main.order("welcome"); if (Realm.state.isSmall) offer(); else if (Realm.state.daily.isGiftReady) Merchant.open(); } }, "Continue"))));
    $("menu").querySelector(".main").focus();
  }

  /** The people decides one bonus, one building and one soldier for the whole game. */
  function folks() {
    return h("div", { class: "folks", role: "group", "aria-label": "Your people" }, Object.entries(Realm.rules.folks).map(([id, f]) => h("button", { key: id, "aria-pressed": String(wish.folk === id), onclick: () => { wish.folk = id; ask(); } },
      h("span", {}, picture(`site:${f.seat}:3`), picture(`unit:${f.soldier}`)), h("b", {}, f.label), h("small", {}, f.effect), h("small", { class: "own" }, `${Realm.rules.structures[f.seat].label}, ${Realm.rules.kinds[f.soldier].label}`))));
  }

  function ask() {
    wish.folk ??= Realm.rules.folk[0];
    const choice = (name, list) => h("div", { class: "speeds", role: "group", "aria-label": name }, list.map(([value, label]) => h("button", { "aria-pressed": String(wish[name] === value), onclick: () => { wish[name] = value; ask(); } }, label)));
    const isOver = Realm.state.isWon || Realm.state.lords[0][2] || Realm.state.tick < 600;
    patch($("menu"), h("div", { class: "broad" }, h("h1", {}, "New game"), folks(), h("dl", { class: "choices" }, h("dt", {}, "Rivals"), h("dd", {}, choice("rivals", [[0, "None"], [1, "1"], [2, "2"], [3, "3"]])),
      h("dt", {}, "Map"), h("dd", {}, choice("size", [[240, "Large"], [320, "Huge"]])),
      wish.rivals > 0 && [h("dt", {}, "Level"), h("dd", {}, choice("level", [["EASY", "Easy"], ["NORMAL", "Normal"], ["HARD", "Hard"]]))]),
      !isOver && h("p", { class: "warn" }, "The town that you have now is lost."),
      h("div", { class: "row" }, h("button", { class: "main", onclick: () => { menu(false); hasChosen = true; Main.order("new", wish.rivals, wish.level, wish.size, wish.folk); } }, "Start"), h("button", { onclick: () => menu(true) }, "Back"))));
  }

  /** The first game begins with the choice of a people. */
  function first() { if (hasChosen || Realm.state.tick > 100) return; $("menu").hidden = false; ask(); $("menu").querySelector(".main").focus(); }

  /** The end of the war. The player can stay and look at the valley. */
  function end(how) {
    const isWon = how === "won", friend = Realm.state.towns.find(t => t.pact === "ALLIANCE"), seconds = Math.floor(Realm.state.tick / Realm.rules.ticksPerSecond), two = n => String(n).padStart(2, "0"); $("menu").hidden = false;
    patch($("menu"), h("div", { class: "end" }, picture(isWon ? "sign:age" : "sign:remove"), h("h1", {}, isWon ? "Victory" : "Your town has fallen"),
      h("p", {}, `${isWon ? friend ? `Nobody is left against you and ${Realm.rules.names[friend.id]}. The valley is yours` : "All your rivals have fallen. The valley is yours" : "Your last town center is gone"} after ${two(Math.floor(seconds / 3600))}:${two(Math.floor(seconds / 60) % 60)}:${two(seconds % 60)}.`),
      h("div", { class: "row" }, h("button", { class: "main", onclick: ask }, "New game"), h("button", { onclick: () => menu(false) }, isWon ? "Stay in this valley" : "Look at the map"))));
    $("menu").querySelector(".main").focus();
  }

  return {
    draw() { top(); heroes(); lords(); drawOrders(); chosen(); Hall.draw(); Missions.draw(); Merchant.draw(); Council.draw(); Dungeon.draw(); Arena.draw(); Stable.draw(); Museum.draw(); Sky.show(); Tale.draw(); }, notices, menu, end, offer, first, welcome, meter, picture, squadFace, bosses,
    get isMenuOpen() { return !$("menu").hidden; },
    /** True if the key belongs to an order. */
    key(letter, isMany) { const order = shown.find(o => KEYS[o.slot] === letter); if (order) run(order, isMany); return Boolean(order); },
  };
})();
