"use strict";
/* The frames around the picture of the player: one for each event of the week. Each picture is 32 x 32 with an open middle. */
const Frames = {};
{
  const { poly, oval, stroke } = Pictures.pen, pen = Pictures.pen, pic = (name, props) => Panel.picture(name, props);
  /** The face begins here. */
  const IN = 6;
  function border(dark, light) { const { g } = pen; for (const [colour, wide, at] of [[dark, 4.4, 4.2], [light, 1.5, 3.4]]) { g.strokeStyle = colour; g.lineWidth = wide; g.lineJoin = "round"; g.strokeRect(at, at, 32 - at * 2, 32 - at * 2); } }
  const turned = (x, y, turn, paint) => { const { g } = pen; g.save(); g.translate(x, y); g.rotate(turn); paint(); g.restore(); };
  const corners = paint => [[4, 4, 0], [28, 4, 1.571], [28, 28, 3.142], [4, 28, 4.712]].forEach(([x, y, turn]) => turned(x, y, turn, paint));

  const ear = () => { stroke([[-4, 0], [4, 0]], "#9a6a1e", 1.2); for (let i = 0; i < 3; i++) for (const s of [-1, 1]) turned(-2.4 + i * 2.6, s * 1.3, s * .5, () => oval(0, 0, 1.9, 1.1, i % 2 ? "#ffe08a" : "#e8b83a")); };
  const lamp = colour => { const { g } = pen; g.save(); g.shadowColor = colour; g.shadowBlur = 14; oval(0, 2.6, 2.7, 3.1, colour); g.restore(); oval(-.6, 2, 1, 1.6, "#fff3c0"); stroke([[-1.5, -.4], [1.5, -.4]], "#5a2a16", 1.3); stroke([[-1.3, 5.6], [1.3, 5.6]], "#5a2a16", 1.2); };

  Object.assign(Pictures.SIGNS, {
    frameTABLE() {
      border("#6f8a34", "#a3bf56");
      for (let i = 0; i < 4; i++) { const at = 7 + i * 6; turned(at, 3.6, .16, ear); turned(28.4, at, 1.73, ear); turned(32 - at, 28.4, 3.3, ear); turned(3.6, 32 - at, 4.87, ear); }
      for (const s of [-1, 1]) { poly([[16, 28.4], [16 + s * 6, 25.4], [16 + s * 6, 31.4]], "#c8382c"); poly([[16, 28.4], [16 + s * 4, 31.8], [16 + s * 1.4, 32]], "#8f2219"); } oval(16, 28.4, 1.7, 1.7, "#f0705e");
    },
    frameMILESTONE() {
      border("#a87a2a", "#ffe08a"); const { g } = pen; g.save(); g.setLineDash([.8, 2]); g.strokeStyle = "#4a3210"; g.lineWidth = 1.6; g.strokeRect(5, 5, 22, 22); g.restore();
      for (const [x, y, turn] of [[16, 4, 0], [28, 16, 1.571], [16, 28, 3.142], [4, 16, 4.712]]) turned(x, y, turn, () => { poly([[0, -4.4], [3.4, 2], [0, .6]], "#c0392b"); poly([[0, -4.4], [-3.4, 2], [0, .6]], "#ff8a6a"); });
      corners(() => { oval(0, 0, 3.1, 3.1, "#a87a2a"); oval(0, 0, 2, 2, "#1d5a66"); oval(-.5, -.6, .8, .8, "#a9e0e6"); });
    },
    frameHAMMER() {
      border("#77736a", "#cbc6b6");
      for (let i = 0; i < 4; i++) for (const [x, y] of [[7 + i * 6, 4], [7 + i * 6, 28], [4, 7 + i * 6], [28, 7 + i * 6]]) { poly([[x - 2.7, y - 2.3], [x + 2.7, y - 2.3], [x + 2.7, y + 2.3], [x - 2.7, y + 2.3]], (i + (y === 4)) % 2 ? "#b3ae9e" : "#989384"); stroke([[x - 2.3, y - 1.9], [x + 2.3, y - 1.9]], "#e6e1d0", .8); }
      corners(() => { poly([[-3.6, -3.6], [4, -3.6], [4, 1], [1, 4], [-3.6, 4]], "#d6d0be"); poly([[-2, -2], [2, -2], [-2, 2]], "#8a8576"); });
      poly([[12, 1], [20, 1], [18.6, 7.4], [13.4, 7.4]], "#e6e1d0"); poly([[16, 1], [20, 1], [18.6, 7.4], [16, 7.4]], "#b3ae9e"); stroke([[14.6, 4], [17.4, 4]], "#6b675d", 1.3);
    },
    frameHORNS() {
      border("#5d7288", "#dbe8f2");
      for (const s of [-1, 1]) { const at = ([x, y]) => [16 + s * x, y]; for (const [colour, wide] of [["#3c4c5c", 3.4], ["#eef5fa", 2.1]]) { stroke([[1.6, 5], [6, 2.6], [11, 2.4], [14.4, -.4]].map(at), colour, wide); stroke([[6, 2.6], [6.6, -.6]].map(at), colour, wide * .8); stroke([[11, 2.4], [14.8, 5.4]].map(at), colour, wide * .8); stroke([[13, 14], [14.6, 20], [12.4, 25]].map(at), colour, wide * .7); } }
      poly([[16, .8], [19, 4.4], [16, 8.6], [13, 4.4]], "#4a90b8"); poly([[16, .8], [16, 8.6], [13, 4.4]], "#a9dcf4"); corners(() => oval(0, 0, 1.6, 1.6, "#f4faff")); for (const x of [10, 16, 22]) oval(x, 28, 1.5, 1.5, x === 16 ? "#a9dcf4" : "#eef5fa");
    },
    frameLANTERNS() {
      border("#4a2414", "#a8582a"); for (const [x, y, colour] of [[4, 3, "#ff9a4a"], [12, 1.6, "#ffcf5a"], [20, 1.6, "#ff7a5a"], [28, 3, "#ffcf5a"], [4, 12, "#ff7a5a"], [28, 12, "#ff9a4a"], [4, 20.6, "#ffcf5a"], [28, 20.6, "#ff7a5a"], [9, 25.4, "#ff9a4a"], [16, 25.8, "#ffcf5a"], [23, 25.4, "#ff9a4a"]]) turned(x, y, 0, () => lamp(colour));
    },
    frameCROWN() {
      border("#a87820", "#ffe9a4"); corners(() => { poly([[-3.4, -3.4], [3.6, -3.4], [0, 0], [-3.4, 3.6]], "#f0c850"); oval(-1.2, -1.2, 1.2, 1.2, "#c23a3a"); });
      poly([[10, 7.4], [8.6, -.4], [12.6, 2.8], [16, -1], [19.4, 2.8], [23.4, -.4], [22, 7.4]], "#f0c850"); poly([[16, -1], [19.4, 2.8], [23.4, -.4], [22, 7.4], [16, 7.4]], "#d09a30"); oval(16, 4.2, 1.3, 1.5, "#54bdd2"); for (const y of [13, 20]) for (const x of [4, 28]) oval(x, y, 1.3, 1.3, "#fff3c0");
    },
    frameLANCE() {
      border("#7a2f24", "#e0b050");
      for (const s of [-1, 1]) { const at = ([x, y]) => [16 + s * x, y]; stroke([[-13, 31], [13.4, 1.6]].map(at), "#3a1d14", 3.6); pen.g.save(); pen.g.beginPath(); pen.g.rect(0, 0, 32, 32); pen.g.rect(IN, IN, 32 - IN * 2, 32 - IN * 2); pen.g.clip("evenodd"); stroke([[-13, 31], [13.4, 1.6]].map(at), s > 0 ? "#f4e6c0" : "#d8a24a", 2.3); pen.g.restore(); poly([[12, 5], [15.8, -.6], [15, 6]].map(at), "#dfe6ec"); poly([[10.4, 5.6], [5.6, 2], [8, 8.6]].map(at), s > 0 ? "#c0392b" : "#3f7a5a"); }
      poly([[11, 23.4], [21, 23.4], [21, 28], [16, 32], [11, 28]], "#e0b050"); poly([[12.4, 24.8], [19.6, 24.8], [19.6, 27.6], [16, 30.2], [12.4, 27.6]], "#8f2f22");
    }
  });
  // A lance goes only over the border, so the face stays free.
  const open = name => { const paint = Pictures.SIGNS[name]; Pictures.SIGNS[name] = () => { paint(); pen.g.clearRect(IN, IN, 32 - IN * 2, 32 - IN * 2); }; };
  open("frameLANCE");

  /** What a badge with this frame needs more. */
  const classOf = frame => frame ? "framed" : "", around = frame => frame && pic(`sign:frame${frame}`, { key: "frame", class: "frame" });
  const own = () => Realm.state.fair.frame;
  /** The pass gives a golden frame to a picture without one. */
  const worn = frame => frame ?? (CrownPass.isActive() ? "CROWN" : null);

  /** The frames in the window for the name and the picture. */
  function section(now, pick) {
    const { events } = Realm.rules.fair, { frames } = Realm.state.fair, plain = worn(null) ? "Golden frame" : "No frame";
    return h("section", { key: "Frames" }, h("h2", {}, "Frames"), h("div", { class: "faces frames", role: "group", "aria-label": "Frames" },
      h("button", { key: "none", type: "button", "aria-pressed": String(!now), "aria-label": plain, title: plain, onclick: () => pick(null) }, worn(null) ? pic("sign:frameCROWN") : h("span", { class: "none" })),
      Object.entries(events).map(([id, e]) => { const hasIt = frames.includes(id); return h("button", { key: id, type: "button", class: hasIt ? null : "unknown", disabled: !hasIt, "aria-pressed": String(now === id), "aria-label": e.frame, title: hasIt ? e.frame : `${e.frame}: last step of ${e.label}`, onclick: () => pick(id) }, pic(`sign:frame${id}`)); })));
  }

  Object.assign(Frames, { classOf, around, own, worn, section });
}
