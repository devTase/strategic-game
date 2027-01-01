"use strict";
/* The monsters of the unknown sea and the five waters behind them. A scene has 900 x 340 points, and the water begins at SURFACE. A monster looks to the left, with [0, 0] at the water. */
const Leviathans = {};
{
  const W = 900, H = 340, SURFACE = 226, { poly, line, oval, ring, blob, trace, inside, at, down, shade, glow, mix, clamp, ease, arm, bend, eye } = Brush;

  // --- The waters. They do not move, so the page paints each of them one time.

  const clouds = (random, colour, count = 8, low = 110) => { for (let i = 0; i < count; i++) { const x = random() * W, y = 20 + random() * low; for (let k = 0; k < 6; k++) oval(x + k * 20, y + random() * 9, 30, 8 + random() * 7, colour); } };
  const fill = (from, to, ...colours) => { Brush.g.fillStyle = down(from, to, ...colours); Brush.g.fillRect(0, from, W, to - from); };
  const stars = (random, low, count) => { for (let i = 0; i < count; i++) oval(random() * W, random() * low, .6 + random(), .6 + random(), `rgb(255 250 230 / ${.25 + random() * .6})`); };
  const SEAS = {
    NEAR_BLUE(random) { fill(0, SURFACE, "#5fb4e0", "#a8dcec", "#f4ecc8"); glow(760, 60, 190, "rgb(255 244 190 / .9)"); oval(760, 60, 26, 26, "#fff8d8"); clouds(random, "rgb(255 255 255 / .34)"); for (const [x, wide] of [[90, 90], [470, 60]]) blob([[x - wide, SURFACE], [x - wide * .5, SURFACE - 14], [x, SURFACE - 22], [x + wide * .6, SURFACE - 12], [x + wide, SURFACE]], "#7fa8a8"); fill(SURFACE - 2, H, "#4fb0c8", "#2c86ac", "#195f86"); },
    FOG_SHELF(random) { fill(0, SURFACE, "#5f7a74", "#8fa596", "#c4ceb4"); for (let i = 0; i < 6; i++) { const x = 70 + i * 160, y = 130 + random() * 60; line([[x, SURFACE], [x, y]], "#4a5a54", 3); glow(x, y, 46, "rgb(255 220 130 / .7)"); oval(x, y, 4, 6, "#ffe9a8"); } clouds(random, "rgb(226 236 220 / .28)", 14, 200); fill(SURFACE - 2, H, "#6c8f86", "#3f655f", "#264640"); },
    ICE_TEETH(random) { fill(0, SURFACE, "#0f1e3a", "#23486a", "#8fb8c8"); stars(random, 120, 90); for (let i = 0; i < 3; i++) for (let k = 0; k < 130; k++) { const g = Brush.g, x = i * 290 - 30 + k * 3, y = 40 + i % 2 * 22 + Math.sin(k * .055 + i * 2) * 20; g.globalAlpha = Math.sin(k / 130 * Math.PI) * (.84 + .16 * Math.sin(k * .37 + i)); g.fillStyle = shade(0, y, 0, y + 96, "rgb(90 240 170 / 0)", "rgb(90 240 170 / .5)", "rgb(90 210 210 / .16)", "rgb(90 200 220 / 0)"); g.fillRect(x, y, 3, 96); g.globalAlpha = 1; } for (const [x, tall, wide] of [[60, 74, 70], [180, 44, 50], [470, 54, 60], [840, 84, 80]]) { poly([[x - wide, SURFACE], [x - wide * .4, SURFACE - tall * .6], [x, SURFACE - tall], [x + wide * .5, SURFACE - tall * .5], [x + wide, SURFACE]], "#a8d4e4"); poly([[x, SURFACE - tall], [x + wide * .5, SURFACE - tall * .5], [x + wide, SURFACE], [x + 8, SURFACE]], "#6a9cba"); } fill(SURFACE - 2, H, "#4a88a4", "#245c7c", "#123a56"); },
    WARM_DARK(random) { fill(0, SURFACE, "#120a14", "#35141c", "#8a2e1c"); stars(random, 90, 40); for (const [x, tall, wide] of [[120, 84, 130], [800, 104, 150]]) { poly([[x - wide, SURFACE], [x - 18, SURFACE - tall], [x + 18, SURFACE - tall], [x + wide, SURFACE]], "#1c0f14"); glow(x, SURFACE - tall, 60, "rgb(255 110 40 / .8)"); oval(x, SURFACE - tall, 17, 3.4, "#ffb050"); } clouds(random, "rgb(60 26 28 / .4)", 10, 120); fill(SURFACE - 2, H, "#3a1a24", "#200f18", "#4a160e"); for (let i = 0; i < 26; i++) glow(random() * W, SURFACE + 40 + random() * 80, 16 + random() * 20, "rgb(255 90 30 / .35)"); },
    EDGE(random) { fill(0, SURFACE, "#050714", "#121a3c", "#4a3f7c"); stars(random, SURFACE, 240); glow(470, 70, 210, "rgb(150 120 230 / .35)"); for (let i = 0; i < 3; i++) trace([[0, 50 + i * 20], [240, 90 + i * 14], [520, 60 + i * 20], [W, 110 + i * 16]], "rgb(200 190 255 / .07)", 26); oval(150, 70, 30, 30, "#cfc4f0"); oval(162, 64, 27, 27, "#10163a"); fill(SURFACE - 2, H, "#2c2c62", "#151a42", "#080a20"); for (let i = 0; i < 120; i++) oval(random() * W, SURFACE + 6 + random() * 110, .8 + random(), .6 + random() * .6, `rgb(230 226 255 / ${.3 + random() * .6})`); }
  };
  const shines = { NEAR_BLUE: "220 250 255", FOG_SHELF: "220 236 224", ICE_TEETH: "210 244 255", WARM_DARK: "255 140 80", EDGE: "190 184 255" }, deep = { NEAR_BLUE: "#2580a8", FOG_SHELF: "#35574f", ICE_TEETH: "#1d506e", WARM_DARK: "#241019", EDGE: "#141840" };
  const papers = new Map();
  function water(id, scale) {
    const key = `${id} ${scale}`;
    if (!papers.has(key)) {
      const canvas = document.createElement("canvas"); canvas.width = Math.round(W * scale); canvas.height = Math.round(H * scale);
      const g = canvas.getContext("2d"), kept = Brush.on(g); g.scale(scale, scale); SEAS[id](randomOf(id.length * 7)); Brush.on(kept);
      if (papers.size > 4) papers.clear();
      papers.set(key, canvas);
    }
    return papers.get(key);
  }
  /** Waves that move. They go in front of all that swims. */
  function waves(id, now, y = SURFACE, much = 1) {
    for (let row = 0; row < 4; row++) {
      const low = y + 8 + row * 24, step = 46 + row * 14, shift = now / (46 - row * 7) * (row % 2 ? 1 : -1) % step;
      for (let x = -step + shift; x < W + step; x += step) trace([[x, low], [x + step * .25, low - 3 - row], [x + step * .5, low], [x + step * .72, low + 1.5]], `rgb(${shines[id]} / ${(.34 - row * .05) * much})`, 1.6 + row * .5);
    }
  }
  /** The water that hides what is below it. */
  function front(id, now, from, to, y) {
    const all = [[from, y + 150]]; for (let x = from; x <= to; x += 12) all.push([x, y + Math.sin(x / 26 + now / 420) * 3.4 + Math.sin(x / 11 + now / 300) * 1.4]); all.push([to, y + 150]);
    poly(all, down(y - 4, y + 110, `color-mix(in srgb, ${deep[id]} 78%, white)`, deep[id], deep[id])); line(all.slice(1, -1), `rgb(${shines[id]} / .7)`, 2.2);
  }

  // --- The monsters. p: up is 0 to 1 while an attack comes, beat its part or -1, open, hurt, and strike: 1 to 0 after a hit on the ship.

  const MONSTERS = {
    /** The claw over the ship must be the brightest thing of the picture. */
    PINCHBOTTOM(p, now) {
      const bob = Math.sin(now / 800) * 3 + (p.open ? 16 : 0), up = ease(p.up);
      for (const k of [-1, 1]) for (let i = 0; i < 3; i++) arm(bend([k * (60 + i * 20), -20 + bob], [k * (110 + i * 22), -56 + bob], [k * (140 + i * 24), -20], [k * (132 + i * 30), 34], 10), 10, 5, "#a8452c");
      at(40, -66 + bob, 1, () => { poly([[-20, 0], [-15, -72], [15, -72], [20, 0]], shade(-20, 0, 20, 0, "#fbf4e0", "#cfc4a8")); for (const y of [-14, -42]) poly([[-19 + (-y) * .06, y], [-17.6 + (-y) * .06, y - 14], [17.6 - (-y) * .06, y - 14], [19 - (-y) * .06, y]], "#c8432e"); poly([[-12, -72], [-12, -90], [12, -90], [12, -72]], "#ffe9a8"); poly([[-17, -90], [0, -108], [17, -90]], "#7a2a1e"); line([[-19, -72], [19, -72]], "#4a3a30", 4); glow(0, -81, 60, "rgb(255 226 130 / .9)", p.open ? .2 : .8 + .2 * Math.sin(now / 300)); const turn = Math.sin(now / 1300); if (!p.open) poly([[0, -84], [-170, -110 + turn * 26], [-170, -66 + turn * 26], [0, -78]], shade(0, 0, -170, 0, "rgb(255 240 170 / .34)", "rgb(255 240 170 / 0)")); });
      blob([[-120, -6 + bob], [-104, -48 + bob], [-52, -76 + bob], [20, -82 + bob], [84, -64 + bob], [118, -16 + bob], [96, 26 + bob], [0, 40 + bob], [-96, 26 + bob]], down(-84, 40, "#f08a5a", "#d05a38", "#8a3422"));
      for (const [x, y, r] of [[-60, -50, 9], [-20, -62, 12], [30, -58, 8], [74, -40, 11], [10, -36, 7]]) oval(x, y + bob, r, r * .6, "rgb(255 210 170 / .35)"); trace([[-110, 0 + bob], [-60, 16 + bob], [0, 20 + bob], [70, 14 + bob], [108, -4 + bob]], "rgb(80 24 12 / .5)", 3);
      for (const x of [-74, -40]) { line([[x + 4, -52 + bob], [x, -84 + bob]], "#c05032", 7); eye(x, -90 + bob, 10, "#3a6f8a", p.open ? .35 : 1, -.5); } trace([[-84, -14 + bob], [-62, p.open ? -20 + bob : -8 + bob], [-38, -14 + bob]], "#5a1c10", 4);
      const claw = (x, y, k, gape, turn) => at(x, y, k, () => { blob([[30, 10], [4, 20], [-34, 16], [-58, -2], [-40, 2], [-20, -2], [24, -14]], "#f09060"); at(0, 0, 1, () => blob([[22, -4], [0, -26], [-38, -30], [-62, -14], [-40, -14], [-10, -8]], "#e06a40"), -gape * .5); for (const a of [-44, -30, -16]) poly([[a - 4, 1], [a + 4, 0], [a, -7]], "#fff0d0"); }, turn);
      arm(bend([90, -30 + bob], [150, -70 + bob], [140, -110], [120, -96 + bob], 10), 13, 11, "#c05032"); claw(116, -102 + bob, .74, .4, 1.1);
      const x = mix(-110, -330, up), y = mix(-46, -168, Math.sin(up * 2.4)) + bob + p.strike * 110; arm(bend([-92, -24 + bob], [-140, -60 + bob], [x + 90, y + 60], [x + 24, y + 6], 14), 16, 13, "#c05032"); if (p.up > 0) glow(x - 10, y, 78, "rgb(255 200 90 / .7)", .4 + up * .6); claw(x, y, 1.08 + up * .3, .3 + up * .9, p.up > 0 ? -.35 : .1);
    },
    BURBLEBACK(p, now) {
      const up = ease(p.up), rise = -up * 86 + (p.open ? 20 : 0) + Math.sin(now / 900) * 3 + p.strike * 60, turn = up * .32;
      at(0, rise, 1, () => {
        poly([[150, -10], [196, -50], [226, -62], [214, -30], [236, -8], [200, -8], [160, 20]], "#33566e"); blob([[-170, 4], [-158, -40], [-112, -74], [-30, -92], [60, -78], [130, -40], [170, 0], [120, 44], [-20, 62], [-130, 46]], down(-94, 60, "#6f9cb4", "#4a7690", "#35586e"));
        inside([[-170, 4], [-158, -40], [-112, -74], [-30, -92], [60, -78], [130, -40], [170, 0], [120, 44], [-20, 62], [-130, 46]], () => { blob([[-180, 14], [-110, 14], [20, 30], [130, 20], [100, 70], [-140, 70]], "#dfe8dc"); for (let i = 0; i < 9; i++) trace([[-160 + i * 24, 22 + i % 2 * 3], [-140 + i * 25, 36], [-130 + i * 26, 60]], "rgb(80 110 120 / .35)", 2); });
        for (const [x, y, k] of [[-112, -70, 1], [-60, -86, 1.3], [-8, -92, 1.2], [44, -82, 1]]) { oval(x, y, 24 * k, 9 * k, "#5a8a3c"); oval(x - 5, y - 4, 17 * k, 6 * k, "#82b050"); }
        for (const [x, y, colour] of [[-122, -84, "#e84a5a"], [-98, -92, "#f6a0b4"], [-74, -104, "#e84a5a"], [-46, -108, "#fff0e0"], [-22, -110, "#e84a5a"], [6, -108, "#f6c84a"], [34, -98, "#f6a0b4"], [56, -90, "#e84a5a"]]) { line([[x, y + 14], [x, y]], "#3f6a2c", 2); oval(x, y, 7, 6.4, colour); ring(x, y, 3, 2.8, "rgb(120 20 40 / .5)", 1.4); } poly([[-90, -92], [-90, -116], [-62, -118], [-62, -96]], "#c8a068"); poly([[-96, -114], [-77, -132], [-56, -116]], "#a8452c");
        eye(-124, -14, 9, "#3a5a3a", p.open ? .3 : p.up > .1 ? .7 : 1, -.4); trace([[-168, 8], [-146, 16], [-110, 10], [-84, 20]], "#22404f", 4); oval(-104, 8, 10, 6, "rgb(230 120 120 / .3)"); blob([[-60, 30], [-20, 34], [-44, 74], [-76, 82]], "#3f6a84");
        for (let i = 0; i < 9; i++) { const t = (now / 900 + i / 9) % 1, side = (i % 3 - 1) * 24; oval(-4 + side * t, -100 - Math.sin(t * 2.6) * 62, 4 * (1 - t * .5), 5 * (1 - t * .5), `rgb(225 246 255 / ${.8 * (1 - t)})`); }
      }, turn);
      if (p.up > 0) at(-150 - up * 70, 34, .35 + up * .75, () => { const all = [[120, 10], [60, -40], [0, -104], [-62, -132], [-112, -112], [-124, -74], [-96, -92], [-66, -84], [-58, -44], [-84, 10]]; blob(all, down(-130, 10, "#8fdcec", "#3f9fc4", "#2580a8")); trace([[0, -104], [-62, -132], [-112, -112], [-124, -74]], "#f4fdff", 9); trace([[40, -20], [-10, -70], [-56, -98]], "rgb(255 255 255 / .55)", 4); for (let i = 0; i < 7; i++) oval(-128 + i * 15, -66 - Math.sin(i + now / 120) * 9 - i * 7, 6, 5, "rgb(255 255 255 / .85)"); });
    },
    /** First there is only the lamp. When it goes out, her eyes and her teeth are there. */
    DIMLIGHT(p, now) {
      const up = ease(p.up), isOut = p.beat >= 0, bob = Math.sin(now / 1000) * 5 + (p.open ? 26 : 0), x = -up * 90 - p.strike * 60;
      const light = isOut ? Math.max(0, 1 - p.up * 5) : p.open ? .3 : 1, lamp = [-176 + x * .3, -96 + bob + Math.sin(now / 700) * 7];
      blob([[-118 + x, 8 + bob], [-110 + x, -60 + bob], [-60 + x, -104 + bob], [10, -112 + bob], [90, -76 + bob], [150, -16 + bob], [120, 44], [0, 64], [-90 + x, 50]], down(-112, 60, "#4a3f6c", "#2f284a", "#1b1730")); poly([[130, -24 + bob], [196, -66 + bob], [184, -10 + bob], [204, 34 + bob], [134, 20 + bob]], "#3a3158"); blob([[20, -106 + bob], [44, -146 + bob], [70, -130 + bob], [92, -76 + bob]], "#5a4d84");
      for (let i = 0; i < 9; i++) { const a = [[-20, -70], [14, -84], [50, -62], [84, -36], [110, -6], [30, -30], [-2, -44], [66, -10], [20, 6]][i]; oval(a[0], a[1] + bob, 3.4, 3.4, `rgb(150 240 230 / ${.5 + .3 * Math.sin(now / 500 + i)})`); }
      const gape = 10 + up * 38, MOUTH = [[-128 + x, -24 + bob - gape * .4], [-88 + x, -34 + bob - gape * .5], [-36 + x, -18 + bob], [-60 + x, 18 + bob + gape * .3], [-104 + x, 26 + bob + gape * .5], [-130 + x, 10 + bob + gape * .3]]; blob(MOUTH, "#120a1c"); inside(MOUTH, () => { for (let i = 0; i < 7; i++) { const a = -126 + x + i * 15; poly([[a, -50 + bob - gape * .4], [a + 11, -50 + bob - gape * .4], [a + 5, -8 + bob]], "#e8f4e0"); poly([[a + 4, 44 + bob + gape * .5], [a + 15, 44 + bob + gape * .5], [a + 9, 8 + bob]], "#cfe0cc"); } });
      const shine = isOut ? 1 : .18; for (const [ex, ey, r] of [[-66, -66, 14], [-24, -76, 11]]) { glow(ex + x, ey + bob, 40, "rgb(255 90 120 / .9)", isOut ? .9 : 0); eye(ex + x, ey + bob, r, isOut ? "#ff3a5a" : "#6a5a94", p.open ? .25 : shine > .5 ? 1 : .4, -.4); }
      trace([[6, -108 + bob], [-60, -170 + bob], [-130 + x * .2, -160 + bob], lamp], "#5a4d84", 6); glow(...lamp, p.isSmall ? 34 : 130, "rgb(255 232 150 / .9)", light); oval(...lamp, 14, 15, light > .1 ? "#fff6cc" : "#3a3540"); ring(...lamp, 14, 15, "#8a7a5a", 2.4); if (light > .5) { oval(lamp[0] - 4, lamp[1] - 2, 1.8, 2.2, "#8a5a20"); oval(lamp[0] + 4, lamp[1] - 2, 1.8, 2.2, "#8a5a20"); trace([[lamp[0] - 5, lamp[1] + 4], [lamp[0], lamp[1] + 7], [lamp[0] + 5, lamp[1] + 4]], "#8a5a20", 1.6); }
    },
    HOARBELLY(p, now) {
      const breath = Math.sin(now / 1100) * 3 + (p.open ? 14 : 0), up = ease(p.up), back = up * 14;
      poly([[-190, 30], [-176, 8], [190, 4], [210, 30], [120, 60], [-120, 60]], "#bfe4f2"); poly([[-190, 30], [210, 30], [120, 60], [-120, 60]], "#7fb4d0");
      blob([[-104, 16], [-116, -50], [-92, -112 + breath], [-36, -150 + breath], [30, -148 + breath], [104, -104], [160, -34], [196, 14], [60, 24]], down(-150, 24, "#a88468", "#836048", "#5c4232")); for (let i = 0; i < 6; i++) trace([[20 + i * 24, -130 + i * 17], [34 + i * 24, -100 + i * 17], [30 + i * 24, -70 + i * 14]], "rgb(50 30 20 / .28)", 4); blob([[160, -20], [214, -34], [226, -4], [180, 14]], "#6f5040");
      at(-60 + back, -96 + breath, 1, () => {
        blob([[-52, 4], [-44, -34], [-8, -52], [30, -40], [44, 0], [26, 36], [-26, 42]], "#9c7a60"); for (const k of [-34, 4]) eye(k, -18, 8, "#3a5a74", p.open ? .2 : p.up > 0 ? 1 : .55, -.4); for (const k of [-34, 4]) trace([[k - 12, -30 + (k < 0 ? 0 : 2)], [k, -34], [k + 12, -30]], "#5c4232", 5);
        const puff = up * 9; oval(-34 - puff, 14, 24 + puff, 18 + puff * .6, "#c8a888"); oval(4 + puff, 14, 24 + puff, 18 + puff * .6, "#bf9c7c"); oval(-16, 2, 10, 7, "#3a2620"); for (const [x, y] of [[-46, 10], [-36, 18], [-24, 12], [2, 12], [14, 18], [22, 10]]) oval(x, y, 1.8, 1.8, "#5c4232");
        for (const k of [-30, -2]) { poly([[k - 7, 24], [k + 7, 24], [k + 2, 84], [k - 4, 80]], "#fff6dc"); line([[k + 4, 28], [k, 78]], "#d8c8a0", 2); } for (let i = 0; i < 8; i++) { const x = -52 + i * 11.4; poly([[x - 5, 26 + i % 2 * 4], [x + 5, 26 + i % 2 * 4], [x, 46 + i % 3 * 9]], i % 2 ? "#dff6ff" : "#a8dcf2"); } if (p.up > 0) oval(-18, 34, 9 + up * 6, 7 + up * 7, "#1f1210");
      });
      for (const k of [-84, 40]) blob([[k - 8, -20], [k + 24, -14], [k + 14, 20], [k - 34, 26], [k - 40, 14]], "#6f5040");
      for (let i = Math.max(0, p.beat); i < 3 && p.beat >= 0; i++) { const isNext = i === p.beat, x = isNext ? mix(-130, -360, up) : -116 + i * 46, y = isNext ? mix(-90, -110, up) - Math.sin(up * 3.1) * 50 : -168 - i * 4 + Math.sin(now / 200 + i) * 4, k = isNext ? 1.25 : .8; if (isNext) glow(x, y, 70, "rgb(190 240 255 / .9)", .9); at(x, y, k, () => { poly([[-22, -12], [-6, -22], [20, -14], [24, 10], [4, 22], [-20, 14]], "#bfeafc"); poly([[-6, -22], [20, -14], [24, 10], [2, 2]], "#7fbcdc"); line([[-18, -10], [-4, -18]], "#fff", 3); }, now / 400 + i); }
    },
    /** It must be clear when nobody may shoot: it is round, red and loud. */
    KETTLEWYRM(p, now) {
      const isHot = p.beat === 0, swell = isHot ? .5 + ease(p.up) * .5 : 0, up = p.beat === 1 ? ease(p.up) : 0, bob = Math.sin(now / 700) * 5 + (p.open ? 22 : 0), heat = isHot ? "#ff5a2a" : "#c8402c", shake = isHot ? Math.sin(now / 22) * 2.4 : 0;
      for (const [x, tall, w] of [[150, 46, 17], [64, 78, 24]]) { arm(bend([x + 50, 40], [x + 46, -tall * 1.6 + bob], [x - 46, -tall * 1.6 + bob], [x - 50, 40], 22), w + swell * 12, w + swell * 12, heat); arm(bend([x + 44, 40], [x + 40, -tall * 1.4 + bob], [x - 40, -tall * 1.4 + bob], [x - 44, 40], 22), w * .4, w * .4, "#ffb070"); for (let i = -2; i <= 2; i++) poly([[x + i * 17 - 8, -tall * 1.16 - w + bob + Math.abs(i) * 10], [x + i * 17, -tall * 1.16 - w - 20 + bob + Math.abs(i) * 10], [x + i * 17 + 8, -tall * 1.16 - w + bob + Math.abs(i) * 10]], "#7a1c18"); }
      const head = [-88 - up * 190 - p.strike * 40 + shake, -112 + bob + up * 46]; arm(bend([-10, 46], [18, -70 + bob], [-20 - up * 40, -140 + bob], head, 20), 30 + swell * 16, 25 + swell * 12, heat); arm(bend([-22, 46], [2, -60 + bob], [-34 - up * 40, -124 + bob], head, 20), 12, 9, "#ffc07a"); if (isHot) glow(...head, 120, "rgb(255 120 40 / .9)", swell);
      at(...head, 1 + swell * .4, () => { blob([[30, 14], [24, -22], [-10, -34], [-46, -20], [-64, 0], [-44, 18], [-6, 26]], heat); poly([[14, -28], [34, -54], [28, -20]], "#7a1c18"); poly([[-4, -32], [6, -58], [14, -28]], "#7a1c18"); eye(-16, -10, 9, "#ffd24a", p.open ? .25 : 1, -.4); for (const k of [-54, -46]) oval(k, -8, 2.2, 2.6, "#3a0c0a"); if (isHot) { oval(-62, 4, 7, 8, "#2a0808"); } else { poly([[-64, 4], [-20, 10 + up * 6], [-44, 18 + up * 26]], "#2a0808"); for (const k of [-54, -42, -30]) poly([[k - 4, 6], [k + 4, 7], [k, 16 + up * 4]], "#fff0d0"); } });
      if (isHot) for (let i = 0; i < 9; i++) { const t = (now / 420 + i / 9) % 1; oval(head[0] - 74 - t * 90, head[1] - t * 30 + Math.sin(i * 2) * 10, 7 + t * 24, 5 + t * 16, `rgb(250 244 236 / ${.75 * (1 - t)})`); }
      for (let i = 0; i < 5; i++) { const t = (now / 1900 + i / 5) % 1; oval(-10 + i * 46, -60 - t * 80 + bob, 6 + t * 16, 4 + t * 10, `rgb(250 240 230 / ${.35 * (1 - t)})`); }
    },
    YAWN(p, now) {
      const isIn = p.beat === 0, isWide = p.beat === 1, wide = 1 + (isIn ? ease(p.up) * .25 : isWide ? .35 : 0) - (p.open ? .3 : 0), drift = Math.sin(now / 1300) * 4;
      for (let i = 0; i < 4; i++) ring(0, 26, 210 - i * 30 + Math.sin(now / 700 + i) * 5, 46 - i * 6, `rgb(150 140 220 / ${.3 - i * .05})`, 5);
      blob([[-176, 34], [-168, -40 + drift], [-112, -104 + drift], [0, -132 * wide + drift], [112, -104 + drift], [168, -40 + drift], [176, 34], [0, 66]], down(-150, 60, "#5f5a9c", "#3c3874", "#211f4a")); for (let i = 0; i < 16; i++) { const a = 3.3 + i * .185; oval(Math.cos(a) * 146, 6 + Math.sin(a) * 104 * wide, 5 + i % 3 * 2, 4 + i % 2 * 2, "rgb(190 184 240 / .22)"); }
      const MOUTH = [[-124, 22], [-108, -26 * wide], [-52, -66 * wide], [0, -76 * wide], [52, -66 * wide], [108, -26 * wide], [124, 22], [0, 44]]; blob(MOUTH.map(([x, y]) => [x * 1.08, y * 1.08]), "#c86a8a"); blob(MOUTH, "#0c0920");
      inside(MOUTH, () => { const all = Brush.g.createRadialGradient(0, -10, 4, 0, -10, 120); all.addColorStop(0, isWide ? "#ff8a5a" : "#3a2a6a"); all.addColorStop(1, "rgb(12 9 32 / 0)"); Brush.g.fillStyle = all; Brush.g.fillRect(-130, -110, 260, 170); for (let i = 0; i < 4; i++) ring(0, -8, 24 + (i * 30 + (isIn ? -now / 14 : now / 90)) % 120, 14 + (i * 18 + (isIn ? -now / 24 : now / 150)) % 70, "rgb(150 140 230 / .35)", 3); blob([[-40, 46], [-30, 14], [0, 4 + Math.sin(now / 260) * 3], [30, 14], [40, 46]], "#d8708c"); line([[0, 10], [0, 44]], "#a84a68", 3); for (let i = -3; i <= 3; i++) poly([[i * 32 - 11, -96 * wide + Math.abs(i) * 15], [i * 32 + 11, -96 * wide + Math.abs(i) * 15], [i * 32, -52 * wide + Math.abs(i) * 13]], "#f4ecd0"); });
      for (const k of [-1, 1]) { const y = -108 * wide + drift; eye(k * 62, y, 19, "#d8b25c", p.open ? .14 : p.beat >= 0 ? .75 : .42, -.4); blob([[k * 62 - 27, y - 2], [k * 62 - 20, y - 22], [k * 62 + 20, y - 22], [k * 62 + 27, y - 2], [k * 62, y - (p.beat >= 0 ? 11 : 4)]], "#4a4686"); }
      if (isIn) for (let i = 0; i < 14; i++) { const t = (now / 620 + i / 14) % 1, x = mix(-430, -50, t), y = mix(-130 + i * 16, -10, t); line([[x, y], [x + 34 * (1 - t) + 6, y + (-10 - y) * .06]], `rgb(225 220 255 / ${.2 + t * .6})`, 2.4); }
    }
  };

  /** One monster with its feet in the water. The caller selects the canvas with Brush. */
  function draw(id, pose, now) {
    const p = { up: 0, beat: -1, open: false, hurt: 0, gone: 0, strike: 0, ...pose }, g = Brush.g;
    g.save(); if (p.hurt) g.translate(Math.sin(now / 15) * 5 * p.hurt, 0);
    if (p.gone > 0) { g.globalAlpha = 1 - ease(clamp(p.gone * 1.3 - .3)); g.translate(0, p.gone * 190); }
    MONSTERS[id](p, now); g.restore();
  }

  Object.assign(Leviathans, { W, H, SURFACE, draw, water, waves, front, KINDS: Object.keys(MONSTERS), WATERS: Object.keys(SEAS) });
}
