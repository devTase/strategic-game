"use strict";
/* The medals above the buildings of the town in 3D. Each one has a sign that tells what the building does, and its edge has the colour of the owner. */
{
  const SIGNS = SiteSigns.MEDALS;
  /** Houses are many, so their medals are smaller and go away first when the camera rises. */
  const SMALL = .62, HOUSE_FAR = 260, FAR = 560;
  const LEAST = 17, MOST = 24, SHARP = 3, EDGE = 1.3;
  /** A place with fish has a medal too, because nobody sees it from far away. */
  const typeOf = thing => thing.structure ?? thing.growth, sizeOf = thing => Realm.rules.structures[thing.structure]?.size ?? 1, WATER = "#4f93a8";
  const isSeen = ({ x, y }, size) => Boolean(Realm.explored[(y + size / 2 | 0) * Realm.rules.size + (x + size / 2 | 0)]);

  const medals = new Map();
  function round(g, r, fill) { g.beginPath(); g.arc(0, 0, r, 0, 7); g.fillStyle = fill; g.fill(); }
  /** One medal with the radius 1: gold, the colour of the town, dark oak, and the sign. Its point shows the building. */
  function medal(structure, colour) {
    const size = Math.ceil(MOST * SHARP * EDGE) * 2, canvas = document.createElement("canvas"), face = document.createElement("canvas"); canvas.width = canvas.height = face.width = face.height = size;
    const f = face.getContext("2d"); f.translate(size / 2, size / 2); f.scale(MOST * SHARP * .038, MOST * SHARP * .038); f.translate(-16, -16); Glyphs.cut(f, SIGNS[structure], "#f2e5c3");
    const g = canvas.getContext("2d"), gold = g.createLinearGradient(0, -1, 0, 1), oak = g.createRadialGradient(0, -.4, .1, 0, 0, .9); g.translate(size / 2, size / 2); g.scale(MOST * SHARP, MOST * SHARP);
    gold.addColorStop(0, "#ffdf8c"); gold.addColorStop(.5, "#d19a3a"); gold.addColorStop(1, "#8a5f22"); oak.addColorStop(0, "#4a3626"); oak.addColorStop(1, "#1d130b");
    g.shadowColor = "rgb(0 0 0 / .6)"; g.shadowBlur = 8; g.beginPath(); g.moveTo(-.3, .85); g.lineTo(0, 1.25); g.lineTo(.3, .85); g.fillStyle = "#b8832f"; g.fill(); round(g, 1, gold); g.shadowBlur = 0; round(g, .87, "#1d130b"); round(g, .84, colour); round(g, .75, oak);
    g.setTransform(1, 0, 0, 1, 0, 0); g.shadowColor = "rgb(0 0 0 / .7)"; g.shadowBlur = 3; g.shadowOffsetY = 2; g.drawImage(face, 0, 0); return canvas;
  }
  function medalOf(thing) {
    const { owner } = thing, structure = typeOf(thing), colour = structure === "FISH" ? WATER : `#${War3.sober(colourOf(owner)).clone().multiplyScalar(1.5).getHexString()}`, key = `${structure} ${colour}`;
    if (!medals.has(key)) medals.set(key, medal(structure, colour)); return medals.get(key);
  }

  /** All medals of this picture, from the farthest to the nearest. */
  function places(stage) {
    const { lens } = stage, { camera } = lens, list = [];
    for (const [site, group, one] of stage.things.shapes) {
      const type = typeOf(site), middle = sizeOf(site) / 2; if (!SIGNS[type] || !isSeen(site, middle * 2)) continue;
      const isHouse = type === "HOUSE" || type === "FISH", high = type === "FISH" ? 5 : one.y + group.high * Math.max(.4, one.built), far = Math.hypot(camera.position.x - one.x, camera.position.y - high, camera.position.z - one.z), most = isHouse ? HOUSE_FAR : FAR; if (far > most) continue;
      const [x, y] = lens.spot(site.x + middle, site.y + middle, high - lens.land.height(one.x, one.z)); if (x < -40 || y < -40 || x > lens.width + 40 || y > lens.height + 60) continue;
      const r = Math.max(LEAST, Math.min(MOST, 3400 / far)) * (isHouse ? SMALL : 1); list.push({ site, far, x, y: y - r * 1.5, r, clear: Math.min(1, (most - far) / most * 6) });
    }
    return list.sort((a, b) => b.far - a.far);
  }
  function draw(g, stage, now) {
    const list = places(stage);
    for (const one of list) { one.y += Math.sin(now / 900 + one.site.id) * 1.5; const half = one.r * EDGE; g.globalAlpha = one.clear * (one.site.built < 1 ? .6 : 1); g.drawImage(medalOf(one.site), one.x - half, one.y - half, half * 2, half * 2); }
    g.globalAlpha = 1; return list;
  }
  /** The building or the fish whose medal is at a pixel. */
  const hit = (list, sx, sy, accepts) => list.findLast(({ site, x, y, r }) => Math.hypot(sx - x, sy - y) < r + 2 && (Realm.sites.has(site.id) || Realm.nodes.has(site.id)) && accepts(site))?.site ?? null;
  Town3.Signs = { draw, hit, SIGNS, medal };
}
