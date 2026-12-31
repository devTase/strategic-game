"use strict";
/* The soldiers of a great battle. Each kind is painted one time, as rows of some soldiers in each step of a walk and of a fight.
   The field then has only copies of these rows, so thousands of them need no more time than some hundred. */
const WarPaint = {};
{
  /** Steps of a walk and of a blow. The pictures of a row are: stand, the walk, the blow. */
  const STEPS = 6, PICTURES = 1 + 2 * STEPS;
  /** A person has this height on the field, in its units and in the units of the figures. */
  const TALL = 3.7, DRAWN = 29;
  /** Room above, below and beside the feet of a row, in units of the field. */
  const ABOVE = 9, BELOW = 1.6, BESIDE = 4;
  const SHARP = [1, 2, 4, 8, 14];
  /** The length of a row. */
  const WIDE = 17;
  /** In a battle also those wear the colour of their town who have their own clothes on the map. */
  const CLOTHES = {
    ARCHER: { tunic: "owner", hat: "hood", weapon: "bow" }, LONGBOWMAN: { tunic: "owner", hat: "feather", hair: "#8a5a30", weapon: "bow", sash: true }, CROSSBOWMAN: { tunic: "owner", hat: "kettle", weapon: "crossbow", sash: true },
    YEOMAN: { tunic: "owner", hat: "kettle", shield: "round", weapon: "halberd", sash: true }, HAMMERER: { tunic: "owner", hat: "helmet", mail: true, sleeves: true, beard: "#8a4a2a", weapon: "maul", sash: true },
    BERSERKER: { tunic: "owner", hat: "hair", hair: "#c98a3a", beard: "#c98a3a", weapon: "axe", shield: "round", sash: true }
  };
  for (const [kind, look] of Object.entries(CLOTHES)) Figures.HEROES[`WAR_${kind}`] = look;

  /** How a block of each arm stands: soldiers in a row, and rows. */
  const RANKS = { FOOT: [10, 10], SPEARS: [10, 10], ARCHERS: [10, 9], RIDERS: [5, 6], MACHINES: [2, 3], LARGE: [5, 6] };
  const isLarge = kind => Boolean(Figures.MONSTERS[kind]);
  const ranksOf = corps => RANKS[isLarge(corps.kind) ? "LARGE" : corps.arm];

  const sheets = new Map(), poses = new Map();
  let work = 0;

  function canvasOf(width, height) { const canvas = document.createElement("canvas"); canvas.width = Math.ceil(width); canvas.height = Math.ceil(height); return [canvas, canvas.getContext("2d")]; }

  function figure(g, look, isLeft, step, act) {
    const isDressed = look.owner >= 0 && CLOTHES[look.kind];
    if (isDressed) g.scale(1 / 1.22, 1 / 1.22);
    Figures.draw(g, { id: 1, kind: look.kind, hero: isDressed ? `WAR_${look.kind}` : undefined, colour: look.colour, heading: isLeft ? Math.PI - .3 : .3, step, act, tool: look.arm === "ARCHERS" ? "bow" : undefined, load: null });
  }

  /** One soldier in all pictures, large and sharp. The rows are made of these. */
  function poseOf(look, isLeft) {
    const key = `${look.key} ${isLeft}`;
    if (poses.has(key)) return poses.get(key);
    const k = TALL / DRAWN * SHARP.at(-1), wide = 80 * k, tall = 78 * k, list = [];
    for (let i = 0; i < PICTURES; i++) {
      const [canvas, g] = canvasOf(wide, tall); g.translate(wide / 2, tall - 10 * k); g.scale(k, k);
      figure(g, look, isLeft, i > 0 && i <= STEPS ? (i - 1) / STEPS : null, i > STEPS ? (i - 1 - STEPS + .5) / STEPS : null);
      list.push(canvas);
    }
    const pose = { list, k, wide, tall };
    poses.set(key, pose);
    return pose;
  }

  /** The rows of one kind for one size of the picture. {@code size} is how much room a soldier has. */
  function sheetOf(look, isLeft, sharp, size) {
    const key = `${look.key} ${isLeft} ${sharp} ${size}`;
    if (sheets.has(key)) return sheets.get(key);
    // Only some of them in each frame, so the picture never stops.
    if (work <= 0) return null;
    work--;
    const [count] = look.ranks, gap = WIDE * size / count, wide = WIDE * size + 2 * BESIDE, tall = ABOVE + BELOW, pose = poseOf(look, isLeft), k = sharp / SHARP.at(-1), random = randomOf(count * 31 + look.key.length);
    const [canvas, g] = canvasOf(wide * sharp, tall * sharp * PICTURES);
    g.imageSmoothingQuality = "high";
    const at = Array.from({ length: count }, (_, i) => ({ x: BESIDE + (i + .5) * gap + (random() - .5) * gap * .5, y: (random() - .5) * 1.1, late: Math.floor(random() * STEPS) }));
    for (let picture = 0; picture < PICTURES; picture++) for (const one of at) {
      const step = picture === 0 ? 0 : picture <= STEPS ? 1 + (picture - 1 + one.late % 2) % STEPS : 1 + STEPS + (picture - 1 - STEPS + one.late) % STEPS;
      const w = pose.wide * k, h = pose.tall * k;
      g.drawImage(pose.list[step], one.x * sharp - w / 2, (picture * tall + ABOVE + one.y) * sharp - h + 10 * pose.k * k, w, h);
    }
    const sheet = { canvas, sharp, gap, wide, tall };
    sheets.set(key, sheet);
    return sheet;
  }

  /** The best sheet that is ready, for this many pixels in one unit. */
  function find(look, isLeft, scale, size) {
    const wish = SHARP.findIndex(x => x >= scale * .9), index = wish < 0 ? SHARP.length - 1 : wish;
    const best = sheetOf(look, isLeft, SHARP[index], size);
    if (best) return best;
    for (const other of SHARP) { const sheet = sheets.get(`${look.key} ${isLeft} ${other} ${size}`); if (sheet) return sheet; }
    return null;
  }

  function lookOf(corps, owner) {
    const id = corps.side ? owner : 0;
    return { key: `${corps.kind} ${id}`, kind: corps.kind, arm: corps.arm, owner: id, colour: id < 0 ? "#8c3a2c" : colourOf(id), ranks: ranksOf(corps) };
  }

  /** One row with its middle at (x, y) in pixels. Who fell is missing at the front. */
  function row(g, sheet, picture, count, isLeft, x, y, scale) {
    const { canvas, sharp, gap, wide, tall } = sheet, full = Math.round((wide - 2 * BESIDE) / gap), lost = (full - count) * gap, from = isLeft && lost > 0 ? lost : 0, width = wide - lost;
    g.drawImage(canvas, from * sharp, picture * tall * sharp, width * sharp, tall * sharp, x + (from - wide / 2) * scale, y - ABOVE * scale, width * scale, tall * scale);
  }

  /** One soldier who falls, from standing (0) to the ground (1). */
  function fall(g, look, isLeft, part, x, y, scale) {
    const pose = poseOf(look, isLeft), k = scale / SHARP.at(-1);
    g.save(); g.translate(x, y); g.scale(1, 1 - part * .25); g.rotate((isLeft ? 1 : -1) * part * 1.5);
    g.drawImage(pose.list[0], -pose.wide * k / 2, -pose.tall * k + 10 * pose.k * k, pose.wide * k, pose.tall * k); g.restore();
  }

  /** Before each frame: so many new sheets can be painted in it. */
  function start() { work = 2; }
  function clear() { sheets.clear(); poses.clear(); }

  Object.assign(WarPaint, { STEPS, find, lookOf, row, fall, start, clear, canvasOf });
}
