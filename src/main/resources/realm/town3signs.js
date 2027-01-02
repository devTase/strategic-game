"use strict";
/* The medals above the buildings of the town in 3D. Each one has a sign that tells what the building does, and its edge has the colour of the owner. */
{
  /** The lines of a sign on an area of 32 x 32: a text is a form, [width, text] a line, and a text with "-" before it a hole. */
  const SIGNS = {
    TOWN_CENTER: ["M5 24L4 10L11 16L16 6L21 16L28 10L27 24Z", "M6 26H26V28H6Z", "-M16 18l2 2.5l-2 2.5l-2-2.5Z"],
    HOUSE: ["M16 5L29 17H25V27H7V17H3Z", "-M13.5 27V19.5H18.5V27Z"],
    MILL: [[1.8, "M16 29V9"], "M16 3q3 3 0 7q-3-4 0-7", ...[10, 15, 20].flatMap(y => [`M16.6 ${y + 4}q0-6 7-6.5q0 6-7 6.5`, `M15.4 ${y + 4}q0-6-7-6.5q0 6 7 6.5`])],
    LUMBER_CAMP: [[2.6, "M9 28L20 7"], "M15.5 9.5L21 4Q28 6 28 15Q23 12.5 18.5 15Z"],
    MINING_CAMP: [[2.6, "M9 28L19 10"], "M7 8Q17 2 28 14Q29 17 28.5 19Q22 10 16.5 10Q11 8 7 8Z"],
    BARRACKS: [[2.6, "M7 7L24 24"], [2.6, "M25 7L8 24"], [2.2, "M18.5 25.5L25.5 18.5"], [2.2, "M13.5 25.5L6.5 18.5"], [2.8, "M24 24L27 27"], [2.8, "M8 24L5 27"]],
    ARCHERY_RANGE: [[2.4, "M9 4Q27 7 28 23"], [1.1, "M9 4L28 23"], [1.9, "M5 27L24 8"], "M27 5L25.5 12L20 6.5Z", [1.7, "M4 23.5L5 27L8.5 28"]],
    STABLE: ["M11 29Q10 21 15 17.5L10.5 19.5Q8.5 21 7 19Q5 17 6.5 15L13 7L13.5 3L17 6Q26 8 26 19Q26 25 24 29Z", "-M14.5 10.5a1.2 1.2 0 1 0 .1 0Z"],
    WATCH_TOWER: ["M9 4H12.5V7H14.5V4H17.5V7H19.5V4H23V12H9Z", "M11 13H21L22.5 28H9.5Z", "-M15 17H17V22H15Z"],
    HERO_HALL: ["M16 4Q27 5 26 17L25 27L19 29V20L24 16H8L13 20V29L7 27L6 17Q5 5 16 4Z", "-M15.2 5H16.8V15H15.2Z"],
    MARKET: [[2, "M16 5V27"], [2, "M5 9H27"], [2.4, "M10 28H22"], "M2 19H13Q11.5 24 7.5 24Q3.5 24 2 19Z", "M19 19H30Q28.5 24 24.5 24Q20.5 24 19 19Z", [1.1, "M7.5 9L3 19M7.5 9L12 19M24.5 9L20 19M24.5 9L29 19"]],
    BLACKSMITH: ["M10 9H28V12Q21 13 20 18L23 23H26V27H9V23H12L15 18Q12 16.5 10 15.5Q4 15 3 10H10Z"],
    CASTLE: ["M3 9H6V12H8V9H11V16H13V12H15V14H17V12H19V16H21V9H24V12H26V9H29V28H3Z", "-M13 28V22Q16 17.5 19 22V28Z", "M15.4 3H16.6V12H15.4Z", "M16 3L22 5L16 7.5Z"],
    CHURCH: ["M14 3H18V10H25V14H18V29H14V14H7V10H14Z"],
    SIEGE_WORKSHOP: [[2.2, "M4 24H28"], [2, "M10 23L16 12L22 23"], [2.4, "M26 20L9 7"], "M8 2.5a4 4 0 1 0 .1 0Z", "M8 23.5a3.2 3.2 0 1 0 .1 0Z", "M24 23.5a3.2 3.2 0 1 0 .1 0Z"],
    MONUMENT: ["M16 3L19.5 12L29 12.5L21.5 18.5L24 28L16 22.5L8 28L10.5 18.5L3 12.5L12.5 12Z"],
    DOCK: [[2.2, "M16 9V27"], [2, "M10 13H22"], [2.4, "M5 19Q7 28 16 28Q25 28 27 19"], [2, "M16 3.5a2.8 2.8 0 1 0 .1 0Z"], "M2.5 21L5 15.5L9 20Z", "M29.5 21L27 15.5L23 20Z"],
    VILLAGE_GREEN: [[2, "M16 5V29"], [1.5, "M16 5Q6 12 5 25M16 5Q11 14 11 27M16 5Q26 12 27 25M16 5Q21 14 21 27"], "M16 2a2.6 2.6 0 1 0 .1 0Z"],
    MEAD_HALL: ["M2 5L11 3Q11 15 21 19Q26 21 30 18Q29 26 21 26Q6 25 2 5Z", "-M3.5 11.5L12 8.5L12.5 10L4 13.2Z", "-M17.5 16L14.5 24.5L16 25L19 17Z"],
    TOURNEY_GROUND: [[2.4, "M4 28L27 5"], "M29 3L27 9L23 5Z", "M6 5H19V13Q18 19 12.5 22Q7 19 6 13Z", "-M11.5 7H13.5V19H11.5Z", "-M8 11H17V13H8Z"],
    GREAT_OAK: ["M14 29Q15 22 14.5 19Q8 21 6.5 16.5Q2 13 7 9.5Q8 4 14 5Q19 1.5 22.5 6Q28 7 27 12Q29 17 23.5 18.5Q20 21 17.5 19Q17 23 18.5 29Z"],
    DEEP_FORGE: [[2.8, "M16 15V29"], "M6 6H24L27 9.5L24 15H6Z", "-M10 9H11.5V12H10Z"],
    CARAVANSERAI: ["M3 27Q4 18 6 17Q8 9 12 15Q15 8 19 15Q21 19 24 15L24 8Q25 5 30 7L29 10L27 10Q27 19 22 21V28H20V22H10V28H8V20Q5 21 5 27Z"],
    MUSEUM: ["M12 3H20V5L18.5 7V10Q25 13 24 19Q23 25 19 27V29H13V27Q9 25 8 19Q7 13 13.5 10V7L12 5Z", [1.7, "M12.5 7Q6 7 8.5 14M19.5 7Q26 7 23.5 14"], "-M9 17H23V18.5H9Z"],
    OIL_CAULDRON: ["M5 11H27V14H26Q27 25 16 26Q5 25 6 14H5Z", [1.9, "M9 25L7 29M23 25L25 29"], "M12 9Q9 6 12 2Q13 5 15 6Q14 8 15 9Z", "M18 9Q16 6 19 3Q20 6 22 7Q21 8 21 9Z"],
    BALLISTA: [[2.4, "M4 14Q16 1 28 14"], [1.1, "M4 14L16 21L28 14"], [2.8, "M16 9V29"], "M16 2L19 9H13Z"],
    WELL: [[1.8, "M7 12Q16 -4 25 12"], "M6 12H26L23.5 28H8.5Z", "-M7.5 17H24.5V18.5H7.5Z", "-M8.3 23H23.7V24.5H8.3Z"],
    GRANARY: ["M12 4H20L18.5 9Q27 14 26 22Q25 28 16 28Q7 28 6 22Q5 14 13.5 9Z", "-M12.5 9H19.5V10.5H12.5Z", "-M16 14q3 3 0 9q-3-6 0-9"],
    TAVERN: ["M6 10Q5 5 9 6Q11 3 14 5Q18 3 20 6Q23 6 22 10V28H6Z", [2.4, "M22 13H27V23H22"], "-M9.5 14H11V25H9.5Z", "-M13.5 14H15V25H13.5Z", "-M17.5 14H19V25H17.5Z"],
    LIGHTHOUSE: ["M13 11H19L21.5 28H10.5Z", "M12.5 4H19.5V9.5H12.5Z", "-M12 16H20.2V18.5H12Z", "M10 6L2 3V10Z", "M22 6L30 3V10Z"],
    INFIRMARY: ["M16 28Q3 19 4 11Q5 5 10.5 5Q14.5 5 16 9Q17.5 5 21.5 5Q27 5 28 11Q29 19 16 28Z", "-M14.5 10H17.5V13.5H21V16.5H17.5V20H14.5V16.5H11V13.5H14.5Z"],
    TRAINING_YARD: [[2.4, "M16 5a11 11 0 1 0 .1 0Z"], [2.2, "M16 10.5a5.5 5.5 0 1 0 .1 0Z"], "M16 14a2 2 0 1 0 .1 0Z", [1.8, "M16 16L28 4"]],
    BEACON: ["M17 2Q18 8 22 11Q26 16 22 21H10Q6 16 10 11Q12 13 13 13Q12 7 17 2Z", "M7 22H25L22 26H10Z", [2, "M16 25V30"]],
    MENAGERIE: ["M16 15Q23 18 23 24Q22 29 16 26.5Q10 29 9 24Q9 18 16 15Z", "M6 11a2.7 3.5 0 1 0 .1 0Z", "M26 11a2.7 3.5 0 1 0 .1 0Z", "M12 4.5a2.8 3.8 0 1 0 .1 0Z", "M20 4.5a2.8 3.8 0 1 0 .1 0Z"],
    TREASURY: ["M5 14Q5 6 16 6Q27 6 27 14V15H5Z", "M5 16.5H27V27H5Z", "-M13.5 14H18.5V21H13.5Z", "M15 16H17V19.5H15Z"],
    UNIVERSITY: ["M15.3 8Q10 4 3 6V25Q10 23 15.3 27Z", "M16.7 8Q22 4 29 6V25Q22 23 16.7 27Z"],
    FISH: ["M3 16Q9 7.5 18 9.5Q22 10.5 24 14L30 9Q28 16 30 23L24 18Q22 21.5 18 22.5Q9 24.5 3 16Z", "-M8.6 13.2a1.3 1.3 0 1 0 .1 0Z"],
    TENT: ["M7 14Q7 4 16 4Q25 4 25 14Q25 18 21.5 20V26H10.5V20Q7 18 7 14Z", "-M12 11.5a2.7 2.9 0 1 0 .1 0Z", "-M20 11.5a2.7 2.9 0 1 0 .1 0Z", "-M15.3 26V22H16.7V26Z"]
  };
  /** Houses are many, so their medals are smaller and go away first when the camera rises. */
  const SMALL = .62, HOUSE_FAR = 260, FAR = 560;
  const LEAST = 17, MOST = 24, SHARP = 3, EDGE = 1.3;
  /** A place with fish has a medal too, because nobody sees it from far away. */
  const typeOf = thing => thing.structure ?? thing.growth, sizeOf = thing => Realm.rules.structures[thing.structure]?.size ?? 1, WATER = "#4f93a8";
  const isSeen = ({ x, y }, size) => Boolean(Realm.explored[(y + size / 2 | 0) * Realm.rules.size + (x + size / 2 | 0)]);

  const medals = new Map(), paths = new Map();
  const pathOf = text => { if (!paths.has(text)) paths.set(text, new Path2D(text)); return paths.get(text); };
  function sign(g, parts) {
    g.lineCap = g.lineJoin = "round"; g.fillStyle = g.strokeStyle = "#f2e5c3";
    for (const part of parts) {
      if (Array.isArray(part)) { g.lineWidth = part[0]; g.stroke(pathOf(part[1])); continue; }
      const isHole = part[0] === "-"; g.globalCompositeOperation = isHole ? "destination-out" : "source-over"; g.fill(pathOf(isHole ? part.slice(1) : part));
    }
  }
  function round(g, r, fill) { g.beginPath(); g.arc(0, 0, r, 0, 7); g.fillStyle = fill; g.fill(); }
  /** One medal with the radius 1: gold, the colour of the town, dark oak, and the sign. Its point shows the building. */
  function medal(structure, colour) {
    const size = Math.ceil(MOST * SHARP * EDGE) * 2, canvas = document.createElement("canvas"), face = document.createElement("canvas"); canvas.width = canvas.height = face.width = face.height = size;
    const f = face.getContext("2d"); f.translate(size / 2, size / 2); f.scale(MOST * SHARP * .038, MOST * SHARP * .038); f.translate(-16, -16); sign(f, SIGNS[structure]);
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
