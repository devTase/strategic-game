"use strict";
/* The islands of the unknown sea and the colonies on them. An island has about 220 x 130 points around [0, 0], and 0 is the water. */
const Isles = {};
{
  const { poly, line, oval, ring, blob, trace, inside, at, down, shade, glow, mix } = Brush;
  const waves = (now, rx, ry, colour) => { for (let i = 0; i < 3; i++) { const t = (now / 3600 + i / 3) % 1; ring(0, 6, rx + t * 16, ry + t * 5, `rgb(${colour} / ${.5 * (1 - t)})`, 1.6); } };
  /** The beach and the land above it. */
  function ground(now, sand, land, shore = "235 255 250") {
    oval(0, 8, 116, 30, "rgb(120 220 210 / .28)"); waves(now, 104, 25, shore);
    blob([[-100, 6], [-70, -10], [-10, -16], [60, -13], [100, 4], [70, 20], [0, 26], [-66, 22]], sand);
    blob([[-78, 0], [-52, -22], [0, -32], [48, -24], [78, -2], [40, 10], [-36, 11]], land);
  }
  function palm(x, y, k, now, lean = 1) {
    at(x, y, k, () => {
      const sway = Math.sin(now / 1100 + x) * 2, top = [lean * 12 + sway, -52];
      oval(4, 1, 13, 4, "rgb(20 30 10 / .3)"); Brush.arm(Brush.bend([0, 0], [lean * 2, -20], [lean * 4, -36], top, 8), 4, 2.4, "#8a6a42"); for (let i = 1; i < 6; i++) { const t = i / 6; line([[mix(0, top[0], t * t) - 3, -52 * t], [mix(0, top[0], t * t) + 3, -52 * t - 1]], "#6b4f2e", 1); }
      for (let i = 0; i < 7; i++) { const a = -3 + i * .48 + Math.sin(now / 900 + i) * .04, dx = Math.cos(a) * 30, dy = Math.sin(a) * 13; trace([top, [top[0] + dx * .6, top[1] + dy - 9], [top[0] + dx, top[1] + dy + 9]], i % 2 ? "#3f8f3c" : "#5fb04a", 5); }
      for (const dx of [-3, 2]) oval(top[0] + dx, top[1] + 4, 3, 3, "#7a4a22");
    });
  }
  function bush(x, y, k, colour = "#4f9440") { oval(x, y, 11 * k, 7 * k, "#2f6a30"); oval(x - 3 * k, y - 3 * k, 8 * k, 5.4 * k, colour); }
  function gull(x, y, k, now, colour = "#fff") { const f = Math.sin(now / 130 + x) * 3; trace([[x - 7 * k, y - f * k], [x - 2 * k, y - 3 * k], [x, y], [x + 2 * k, y - 3 * k], [x + 7 * k, y - f * k]], colour, 1.8 * k); }

  const LOOKS = {
    PALM(now) {
      ground(now, "#f2dfa6", down(-34, 12, "#7cc050", "#4d9040")); oval(26, 4, 20, 5, "#8ed8d0");
      bush(-40, -14, 1.1); bush(42, -12, 1); palm(-30, -14, 1, now, -1); palm(4, -22, 1.25, now, 1); palm(34, -12, .9, now, 1);
      for (let i = 0; i < 3; i++) { const t = now / 1700 + i * 2.1; at(10 + Math.cos(t) * 46, -74 + Math.sin(t * 1.7) * 9, .8, () => gull(0, 0, 1, now + i * 90, ["#e8482e", "#3a8ae0", "#f0b428"][i])); }
    },
    CORAL(now) {
      oval(0, 8, 118, 32, "rgb(120 230 220 / .35)"); waves(now, 106, 27, "235 255 250");
      oval(0, 4, 100, 27, "#f6c4b4"); oval(0, 4, 94, 23, "#e8907e"); oval(0, 5, 72, 16, "#f4e2b8"); oval(0, 6, 64, 13, "#3fc2c4"); oval(-8, 4, 40, 7, "#7fe4dc");
      for (let i = 0; i < 17; i++) { const a = i * .37 + .2, x = Math.cos(a) * 84, y = 4 + Math.sin(a) * 20, k = .8 + (y + 20) / 60, colour = ["#ff8a94", "#f4657c", "#ffb0a0", "#d8568a"][i % 4]; for (const [dx, dy] of [[-7, -13], [0, -19], [7, -12], [3, -9]]) trace([[x, y], [x + dx * .4 * k, y + dy * .6 * k], [x + dx * k, y + dy * k]], colour, 3.6 * k); oval(x, y - 19 * k, 2.2 * k, 2.2 * k, "#ffe0d8"); }
      palm(-52, -6, .62, now, -1); palm(56, -5, .56, now, 1); oval(4 + Math.sin(now / 1400) * 24, 7, 5, 2, "#f0b428"); oval(-16 + Math.cos(now / 1700) * 18, 9, 4, 1.6, "#e8482e");
    },
    MUSHROOM(now) {
      ground(now, "#9c9a78", down(-34, 12, "#5a7a52", "#34523e"), "210 235 215"); bush(-56, -6, .9, "#58805a"); bush(58, -6, .9, "#58805a");
      const one = (x, y, k, cap, spot) => at(x, y, k, () => { const s = .55 + .25 * Math.sin(now / 900 + x); glow(0, -44, 52, spot, s); blob([[-8, 2], [-5, -26], [-6, -44], [6, -44], [5, -26], [9, 2]], shade(-8, 0, 9, 0, "#f0e8d0", "#b4a88c")); blob([[-34, -38], [-26, -58], [0, -70], [26, -58], [34, -38], [18, -35], [0, -37], [-18, -35]], cap); for (let i = -3; i <= 3; i++) line([[i * 3, -38], [i * 7.6, -37]], "rgb(40 20 30 / .25)", 1.4); for (const [a, b, r] of [[-15, -53, 4.4], [4, -61, 5], [18, -48, 3.6], [-4, -47, 3]]) oval(a, b, r, r * .7, spot); });
      one(-36, -6, .72, "#7f5ab0", "#c8a8ff"); one(40, -5, .66, "#4a8f9c", "#a8f0e8"); one(3, -12, 1.22, "#c0503e", "#ffe0a0");
      for (let i = 0; i < 7; i++) { const t = (now / 5200 + i * .37) % 1; oval(-70 + i * 23 + Math.sin(now / 800 + i) * 5, -8 - t * 74, 1.8, 1.8, `rgb(200 255 220 / ${.8 * (1 - t)})`); }
      for (let i = 0; i < 3; i++) oval(-54 + i * 54 + Math.sin(now / 2400 + i) * 12, -2 + i % 2 * 6, 40, 7, "rgb(214 228 216 / .22)");
    },
    BIRD(now) {
      oval(0, 8, 106, 27, "rgb(130 190 190 / .28)"); waves(now, 90, 22, "235 250 250");
      poly([[-76, 14], [-70, -28], [-50, -44], [-44, -74], [-20, -84], [-6, -50], [12, -58], [22, -92], [48, -88], [58, -44], [74, -30], [82, 12], [30, 22], [-36, 22]], shade(-76, 0, 82, 0, "#c9c0a8", "#a59c86", "#756e60"));
      for (const all of [[[-62, 12], [-56, -24], [-44, -40]], [[-20, 18], [-24, -30], [-18, -78]], [[20, 18], [14, -20], [26, -84]], [[56, 14], [50, -20], [52, -44]]]) line(all, "rgb(60 54 44 / .35)", 2.4); for (let i = 0; i < 9; i++) line([[-64 + i * 15, 4 - i % 3 * 16], [-52 + i * 15, 2 - i % 3 * 16]], "rgb(245 240 220 / .5)", 2);
      for (const [x, y] of [[-32, -80], [35, -90], [-62, -34], [66, -34], [2, -52]]) { blob([[x - 11, y + 3], [x - 12, y - 5], [x, y - 2], [x + 12, y - 5], [x + 11, y + 3]], "#8a6336"); for (let i = -2; i < 3; i++) line([[x + i * 4, y + 3], [x + i * 5 + 3, y - 5]], "#5f4222", 1); oval(x - 3, y - 4, 3, 3.6, "#f4f0e0"); oval(x + 3, y - 4, 3, 3.6, "#dfe8ea"); }
      for (let i = 0; i < 6; i++) { const t = now / (1500 + i * 130) + i * 1.05; gull(Math.cos(t) * (52 + i * 7), -70 + Math.sin(t * 1.3) * 26, .8 + i % 3 * .2, now + i * 70); }
      for (let i = 0; i < 3; i++) { const t = (now / 6000 + i / 3) % 1; line([[-60 + t * 130 + i * 8, -84 + t * 76 + Math.sin(t * 20) * 5], [-54 + t * 130 + i * 8, -87 + t * 76 + Math.sin(t * 20) * 5]], "#fff", 2); }
    },
    ICE(now) {
      oval(0, 8, 112, 28, "rgb(190 230 250 / .3)"); waves(now, 98, 24, "230 245 255");
      const blue = down(-96, 18, "#f6feff", "#b4e0f4", "#6fa8d4"); poly([[-98, 12], [-84, -8], [-62, -14], [-46, -52], [-30, -34], [-10, -94], [16, -50], [28, -66], [54, -16], [82, -10], [98, 10], [50, 22], [-40, 23]], blue);
      poly([[-10, -94], [16, -50], [10, -6], [-6, -20]], "rgb(70 120 180 / .35)"); poly([[28, -66], [54, -16], [40, 0], [26, -24]], "rgb(70 120 180 / .32)"); poly([[-46, -52], [-30, -34], [-32, -4], [-44, -16]], "rgb(70 120 180 / .3)"); for (const all of [[[-10, -92], [-22, -44]], [[28, -64], [18, -34]], [[-46, -50], [-56, -18]]]) line(all, "rgb(255 255 255 / .8)", 2);
      glow(-4, 2, 40, "rgb(255 176 80 / .9)", .7 + .15 * Math.sin(now / 500)); blob([[-20, 12], [-18, -6], [-4, -16], [10, -6], [13, 12]], "#3a2430"); blob([[-13, 12], [-11, -1], [-4, -7], [5, -1], [7, 12]], "#ffb050"); oval(-3, 9, 6, 5, "#fff0b8");
      for (const [x, k] of [[-72, 1], [66, 1.1]]) at(x, 4, k, () => { oval(0, -6, 4.4, 7, "#26303c"); oval(0, -5, 2.8, 5, "#f8fbff"); oval(0, -13, 3.2, 3.2, "#26303c"); poly([[2, -13], [7, -12], [2, -11.4]], "#f0a030"); });
      for (let i = 0; i < 6; i++) { const s = (now / 900 + i * .7) % 3; if (s < 1) oval([-60, -28, -8, 20, 46, 74][i], [-20, -42, -74, -52, -24, -8][i], 2.6 * Math.sin(s * 3.14), 2.6 * Math.sin(s * 3.14), "#fff"); }
    },
    DROWNED(now) {
      oval(0, 8, 114, 30, "rgb(90 160 150 / .3)");
      const roof = (x, y, wide, tall, colour) => { poly([[x - wide, y], [x - wide * .7, y - tall], [x + wide * .7, y - tall], [x + wide, y]], colour); for (let i = 1; i < 4; i++) line([[x - wide * (1 - i * .08), y - tall * i / 4], [x + wide * (1 - i * .08), y - tall * i / 4]], "rgb(20 20 20 / .25)", 1.4); ring(x, y + 1, wide * 1.15, 5, "rgb(225 250 245 / .55)", 1.6); };
      const tower = (x, y, wide, tall) => { poly([[x - wide, y], [x - wide, y - tall], [x + wide, y - tall], [x + wide, y]], shade(x - wide, 0, x + wide, 0, "#a8b4a4", "#64756c")); poly([[x - wide - 4, y - tall], [x, y - tall - 32], [x + wide + 4, y - tall]], "#3f7f72"); line([[x, y - tall - 32], [x, y - tall - 40]], "#d8b25c", 2); blob([[x - wide * .6, y - tall * .5], [x - wide * .6, y - tall * .78], [x, y - tall * .9], [x + wide * .6, y - tall * .78], [x + wide * .6, y - tall * .5]], "#26352f"); at(x, y - tall * .8, 1, () => { oval(0, 6, 5, 6, "#c8952c"); oval(0, 12, 6.4, 2, "#8a6420"); }, Math.sin(now / 700) * .22); for (let i = 0; i < 4; i++) oval(x - wide + 3 + i * 5, y - 4 - i % 2 * 5, 4, 3, "#4f7a4a"); ring(x, y + 1, wide * 1.6, 5, "rgb(225 250 245 / .55)", 1.6); };
      roof(-64, 4, 26, 17, "#8a5a44"); tower(-22, 2, 13, 54); roof(20, -2, 22, 15, "#7a4f52"); tower(50, 5, 10, 36); roof(4, 18, 30, 16, "#96644a"); poly([[72, 10], [70, -8], [82, -12], [92, -4], [92, 12]], "#8f9a8a");
      for (let i = 0; i < 4; i++) { const t = (now / 2600 + i / 4) % 1; oval(-40 + i * 30, 16 - t * 8, 2.4 * (1 - t), 2.4 * (1 - t), "rgb(220 250 255 / .8)"); }
    },
    FIRE(now) {
      oval(0, 8, 114, 29, "rgb(255 120 60 / .16)"); waves(now, 102, 25, "255 214 180");
      blob([[-100, 6], [-70, -8], [0, -14], [64, -11], [100, 4], [70, 20], [0, 26], [-66, 22]], "#35302f"); glow(0, -74, 60, "rgb(255 120 40 / .8)", .7 + .2 * Math.sin(now / 420));
      poly([[-72, 6], [-38, -36], [-17, -74], [-6, -70], [8, -71], [17, -75], [36, -38], [74, 6], [20, 14], [-30, 14]], shade(-70, 0, 74, 0, "#6a5a54", "#463a38", "#241c1c")); oval(0, -73, 17, 4.6, "#ff8a2a"); oval(0, -73, 11, 2.6, "#ffe08a");
      const flow = .7 + .3 * Math.sin(now / 600); trace([[4, -70], [9, -46], [2, -30], [12, -12], [6, 10]], "#c8341a", 8); trace([[4, -70], [9, -46], [2, -30], [12, -12], [6, 10]], `rgb(255 180 70 / ${flow})`, 3.6); trace([[-8, -69], [-18, -44], [-15, -30]], "#e2571e", 4);
      for (let i = 0; i < 5; i++) { const t = (now / 5200 + i / 5) % 1; oval(Math.sin(i * 2 + t * 4) * 7 + t * 24, -80 - t * 48, 7 + t * 17, 6 + t * 12, `rgb(120 104 100 / ${.5 * (1 - t)})`); } for (let i = 0; i < 6; i++) { const t = (now / 1300 + i / 6) % 1; oval(Math.sin(i * 2.4) * 30 * t, -76 - Math.sin(t * 3.14) * 24, 1.6, 1.6, `rgb(255 200 90 / ${1 - t})`); }
      for (const x of [-62, 58]) { line([[x, 4], [x + 2, -22]], "#1a1414", 4); line([[x + 1, -10], [x + 11, -22]], "#1a1414", 2.6); line([[x + 1, -14], [x - 8, -26]], "#1a1414", 2.4); }
    },
    TURTLE(now) {
      const breath = Math.sin(now / 1500) * 2; oval(0, 10, 122, 30, "rgb(120 200 200 / .28)"); waves(now, 110, 26, "235 255 250");
      for (const [x, y, turn] of [[-62, 14, .5], [66, 15, -.5]]) oval(x + Math.sin(now / 1500) * 3, y, 28, 9, "#5f8a5a", turn); poly([[88, 8], [112, 12], [90, 16]], "#5f8a5a");
      blob([[-82, 10], [-98, -8], [-120, -10], [-132, 0], [-126, 12], [-100, 18], [-80, 18]], down(-12, 18, "#8fb878", "#5f8a5a")); line([[-122, -1], [-116, 1], [-110, -1]], "#26341e", 2.4); trace([[-131, 7], [-122, 10], [-112, 8]], "#3f5f3a", 1.8); oval(-128, 1, 1.2, 1, "#3f5f3a");
      at(0, breath * .5, 1, () => {
        blob([[-92, 14], [-84, -14], [-48, -38], [0, -48], [50, -38], [84, -14], [92, 14], [0, 22]], down(-48, 20, "#8a7a4c", "#5f5234")); for (const [x, y, k] of [[-64, -4, 1], [-34, -2, 1.1], [0, 0, 1.15], [34, -2, 1.1], [64, -4, 1]]) poly([[x - 13 * k, y + 2], [x - 7 * k, y - 10 * k], [x + 7 * k, y - 10 * k], [x + 13 * k, y + 2], [x + 7 * k, y + 13], [x - 7 * k, y + 13]], "#a8945c");
        blob([[-70, -18], [-44, -40], [0, -52], [46, -41], [70, -18], [34, -12], [-30, -12]], down(-52, -10, "#86c258", "#4f9040")); bush(-46, -26, 1); bush(48, -26, 1);
        for (const [x, y, k] of [[-22, -36, 1], [6, -40, 1.25], [30, -34, .9]]) { line([[x, y], [x, y - 20 * k]], "#6b4a2a", 4 * k); oval(x, y - 28 * k, 15 * k, 13 * k, "#3f7f38"); oval(x - 4 * k, y - 32 * k, 10 * k, 8 * k, "#68b04c"); }
      });
      for (let i = 0; i < 2; i++) { const t = (now / 3400 + i / 2) % 1; Brush.g.globalAlpha = 1 - t; Brush.g.font = `700 ${9 + t * 7}px Palatino, Georgia, serif`; Brush.g.fillStyle = "#fff8de"; Brush.g.fillText("z", -116 + t * 16, -16 - t * 26); Brush.g.globalAlpha = 1; }
    }
  };

  // --- The colony. A building looks different at the levels 1, 3 and 5.

  const stage = level => level >= 5 ? 3 : level >= 3 ? 2 : 1;
  function hut(x, y, k, wall, roof) {
    at(x, y, k, () => { oval(3, 1, 17, 5, "rgb(10 14 8 / .35)"); poly([[-12, 0], [-12, -13], [6, -13], [6, 0]], wall); poly([[6, 0], [6, -13], [13, -10], [13, -1]], "rgb(40 24 12 / .75)"); poly([[-15, -12], [-4, -25], [14, -22], [16, -9], [7, -12]], roof); line([[-15, -12], [-4, -25], [14, -22]], "rgb(255 244 210 / .35)", 1.6); poly([[-6, 0], [-6, -9], [0, -9], [0, 0]], "#3a2412"); oval(-9.4, -7.4, 1.8, 2, "#ffe08a"); });
  }
  const HUTS = {
    SIGNAL(level, now) { const s = stage(level), tall = 16 + s * 11, x = -84; oval(x, 6, 13, 4, "rgb(10 14 8 / .35)"); for (const k of [-1, 1]) line([[x + k * 8, 6], [x + k * 4, 6 - tall]], s > 1 ? "#8f8a80" : "#7a5430", s > 2 ? 6 : 3.6); if (s > 2) poly([[x - 9, 6], [x - 6, 6 - tall], [x + 6, 6 - tall], [x + 9, 6]], "#a39c8c"); line([[x - 8, 6 - tall], [x + 8, 6 - tall]], "#4a3018", 4); glow(x, -tall - 4, 20 + s * 7, "rgb(255 170 60 / .9)", .8); const f = Math.sin(now / 90) * 2; poly([[x - 5 - s, 4 - tall], [x - 3, -6 - tall], [x + f, -12 - s * 4 - tall], [x + 4, -5 - tall], [x + 5 + s, 4 - tall]], "#ff8a2a"); poly([[x - 3, 4 - tall], [x + f * .5, -5 - s * 2 - tall], [x + 3, 4 - tall]], "#fff0a8"); },
    CAMP(level) { const s = stage(level); hut(-34, 14, 1 + s * .08, "#c9a068", "#9c6a34"); if (s > 1) hut(-56, 12, .86, "#c9a068", "#8a5a2c"); for (let i = 0; i < 1 + s * 2; i++) oval(-15 + i * 7, 15 + i % 2 * 3, 3.6, 4.4, i % 2 ? "#b9853e" : "#8a5f2c"); if (s > 2) { poly([[-46, -4], [-46, -18], [-28, -18], [-28, -4]], "#b08a58"); poly([[-50, -16], [-37, -32], [-24, -16]], "#7a4a24"); } },
    WORKSHOP(level, now) { const s = stage(level); hut(26, 15, 1.05 + s * .1, s > 2 ? "#d8cfb8" : "#bda27c", s > 1 ? "#3f6fb8" : "#7f6a4a"); const x = 36, y = -14 - s * 2; for (let i = 0; i < 3; i++) { const t = (now / 2600 + i / 3) % 1; oval(x + t * 9, y - t * 24, 3 + t * 5, 3 + t * 4, `rgb(235 232 224 / ${.55 * (1 - t)})`); } if (s > 2) { line([[10, 15], [10, -14]], "#4a3018", 2.4); poly([[10, -14], [24, -10], [10, -5]], "#d8b25c"); } },
    WALL(level) { const s = stage(level); for (let i = 0; i < 9; i++) { const a = -.3 + i * .19, x = 20 + Math.cos(a) * 84, y = 8 + Math.sin(a) * 22; poly([[x - 9, y + 4], [x - 8, y - 5 - s * 4], [x + 8, y - 6 - s * 4], [x + 9, y + 4]], i % 2 ? "#a29a8a" : "#8d8677"); line([[x - 8, y - 5 - s * 4], [x + 8, y - 6 - s * 4]], "rgb(250 246 230 / .5)", 1.8); if (s > 2 && i % 2) poly([[x - 4, y - 16], [x - 4, y - 22], [x + 4, y - 22], [x + 4, y - 16]], "#b7ae9c"); } }
  };
  function jetty() { for (let i = 0; i < 5; i++) line([[58 + i * 11, 22 + i * 2], [58 + i * 11, 31 + i * 2]], "#4a3018", 3); poly([[52, 18], [106, 28], [103, 34], [48, 24]], "#a87a48"); for (let i = 1; i < 7; i++) line([[52 + i * 8, 18 + i * 1.5], [48 + i * 8, 24 + i * 1.5]], "#6b4826", 1.2); }
  function flag(x, y, colour, now) { const w = Math.sin(now / 260) * 2; line([[x, y], [x, y - 32]], "#4a3018", 2.4); poly([[x, y - 32], [x + 10, y - 31 + w], [x + 20, y - 30 - w], [x + 20, y - 20 - w], [x + 10, y - 21 + w], [x, y - 21]], colour); }
  const FLAGS = { PATCHWRIGHTS: "#c86a3a", HUMFOLK: "#8a6ac0", SNAILHERDS: "#4aa87a", CORKKEEPERS: "#d8b25c" };

  function storm(now) {
    for (let i = 0; i < 26; i++) { const t = (now / 520 + i * .37) % 1, x = -100 + i * 8; line([[x + 10 - t * 12, -70 + t * 92], [x + 7 - t * 12, -60 + t * 92]], "rgb(200 220 240 / .5)", 1.4); }
    for (const [x, y, r] of [[-62, -78, 30], [-24, -88, 36], [20, -84, 34], [60, -76, 28]]) oval(x + Math.sin(now / 900 + x) * 4, y, r, r * .5, "#4a5260"); for (const [x, y, r] of [[-40, -84, 24], [6, -92, 26], [44, -84, 22]]) oval(x, y, r, r * .4, "#6a7484");
    if (now % 4100 < 130) { glow(0, -40, 120, "rgb(220 230 255 / .9)", .6); line([[10, -76], [2, -50], [12, -48], [0, -14]], "#fffbe0", 3); }
  }
  /** One island on the canvas of Brush. colony: {huts: levels by name, left, storm, flag} or null. */
  function draw(kind, now, colony = null) {
    LOOKS[kind](now); if (!colony) return;
    if (colony.left > 0) { jetty(); at(-30, 16, 1, () => { poly([[-14, 0], [0, -22], [14, 0]], "#d8c9a3"); poly([[0, -22], [14, 0], [5, 0]], "#a8946a"); }); flag(0, 18, "#e8e0cc", now); return; }
    const has = name => colony.huts[name] > 0;
    if (has("WALL")) HUTS.WALL(colony.huts.WALL); if (has("SIGNAL")) HUTS.SIGNAL(colony.huts.SIGNAL, now); HUTS.CAMP(colony.huts.CAMP); if (has("WORKSHOP")) HUTS.WORKSHOP(colony.huts.WORKSHOP, now); jetty(); flag(-2, 20, "#3f7fd8", now); if (colony.flag) flag(8, 22, FLAGS[colony.flag], now + 400);
    if (colony.storm > 0) storm(now);
  }

  Object.assign(Isles, { draw, KINDS: Object.keys(LOOKS), HUTS: Object.keys(HUTS), FLAGS });
}
