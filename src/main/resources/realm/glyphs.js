"use strict";
/* The signs of the interface as one family: cut from bone, brass and iron, with the light from above. A sign that is not here keeps its own picture, in sober colours. */
const Glyphs = {};
{
  /** The materials: the light and the dark end of each one. */
  const TONES = {
    bone: ["#f6eed8", "#b5a27c"], brass: ["#f4d58c", "#a8762c"], iron: ["#e3e7e9", "#858e94"], rust: ["#e08a70", "#9c3a2a"], leaf: ["#c3d79a", "#62813f"], oak: ["#d3a578", "#7c5231"], apple: ["#dc7f6c", "#8c2c2a"],
    ice: ["#e4f1f6", "#7fa9bd"], gem: ["#c6ecf2", "#3f8ba0"], rose: ["#f0cfd0", "#b0707c"], ember: ["#f3b873", "#b2502a"],
  };
  const SWORD = ["M25.4 3L29 3L29 6.6L14.2 21.4L10.6 17.8Z", "-M25.8 5.2L26.8 6.2L13.6 19.4L12.6 18.4Z", [2.6, "M7.4 16.2L15.8 24.6"], [2.8, "M10.6 21.4L6.2 25.8"], "M5 24.6a2.3 2.3 0 1 0 .1 0Z"];
  const TOWER = ["M3 7H6.5V10H9V7H12.5V10H15V7H18.5V14H17V29H4.5V14H3Z", "-M8.8 29V23Q10.8 20 12.8 23V29Z", "-M10 15.5H11.6V19H10Z"];
  const CART = ["M3 10H25L22.5 19.5H6.5Z", "-M5 12.4H23V13.8H5Z", [2.2, "M25 11.5L30.5 8"], [-5, "M9 20a4 4 0 1 0 .1 0Z"], [-5, "M20 20a4 4 0 1 0 .1 0Z"], [2.2, "M9 20a4 4 0 1 0 .1 0Z"], [2.2, "M20 20a4 4 0 1 0 .1 0Z"]];
  const MAP = ["M3 6.5L12 3.5L20 6.5L29 3.5V25.5L20 28.5L12 25.5L3 28.5Z", [-1, "M12 4V26M20 6V28"]];
  const CLOUD = ["M9 20Q3 20 3 14.6Q3 10 8 9.6Q10 4 16 4Q22 4 23.6 9Q29 9.4 29 14.6Q29 20 23 20Z"], HEART = ["M16 28Q3 19 4 11Q5 5 10.5 5Q14.5 5 16 9Q17.5 5 21.5 5Q27 5 28 11Q29 19 16 28Z"];
  const BUST = ["M16 9.4a4.3 4.7 0 1 0 .1 0Z", "M6.6 29.5Q7 20.4 16 20.4Q25 20.4 25.4 29.5Z"], HELM = ["M16 4Q27 5 26 17L25 27L19 29V20L24 16H8L13 20V29L7 27L6 17Q5 5 16 4Z", "-M15.2 5H16.8V15H15.2Z"];
  const petals = Array.from({ length: 5 }, (_, i) => { const a = i * 1.2566 - 1.5708; return `M${(16 + Math.cos(a) * 7.4).toFixed(1)} ${(16 + Math.sin(a) * 7.4 - 5).toFixed(1)}a5 5 0 1 0 .1 0Z`; });
  const rays = Array.from({ length: 8 }, (_, i) => { const c = Math.cos(i * .7854), s = Math.sin(i * .7854); return `M${16 + c * 10.4} ${16 + s * 10.4}L${16 + c * 14} ${16 + s * 14}`; }).join("");
  const flake = Array.from({ length: 6 }, (_, i) => { const at = (r, a) => `${16 + Math.cos(i * 1.0472 + a) * r} ${16 + Math.sin(i * 1.0472 + a) * r}`; return `M16 16L${at(13.4, 0)}M${at(12, .32)}L${at(8, 0)}L${at(12, -.32)}`; }).join("");

  /** Layers of a material and its parts on an area of 32 x 32: a text is a form, [width, text] a line, and a text with "-" before it or a width below 0 a hole in its layer. */
  const SIGNS = {
    // The goods
    food: [["leaf", ["M16.6 9Q17 3 24.6 2.4Q24 8.6 16.6 9Z"]], ["apple", ["M16 11Q20 8 24 9.6Q28.6 11.6 28 18Q27 26 21 29Q18.6 30 16 28.8Q13.4 30 11 29Q5 26 4 18Q3.4 11.6 8 9.6Q12 8 16 11Z", [-1.5, "M8 17Q8.2 14 10.6 13"]]], ["oak", [[1.9, "M16 11.6Q16 7.4 13.6 5"]]]],
    wood: [["oak", ["M3 13L21 6.4Q26 5.6 27 10Q27.4 14 24 15.4L8 21Q3 21.6 2 17.6Q1.8 14.4 3 13Z", [-1.1, "M8 14L20 9.6M9.6 17.4L18 14.4"], [-1.1, "M23.4 8.4a2.7 2.9 0 1 0 .1 0Z"]]], ["oak", [[-2, "M9 21.4L25 15.6"], "M10 21.6L26 16Q30 16 30.4 20Q30.6 24 27 25.4L13 30Q9 30 8.4 26.4Q8.4 23 10 21.6Z", [-1.1, "M15 23.4L24 20.2M16 26.6L22 24.6"], [-1.1, "M26.6 18.4a2.5 2.7 0 1 0 .1 0Z"]]]],
    gold: [["brass", ["M11 5H21L24 13H8Z", "-M12.4 7H19.6L20.2 8.6H11.8Z", "M4.4 15.6H13.6L16 26H1.6Z", "-M5.8 17.8H12.2L12.6 19.4H5.4Z", "M18.4 15.6H27.6L30.4 26H16.8Z", "-M19.8 17.8H26.2L26.6 19.4H19.4Z"]]],
    stone: [["iron", ["M9.5 5L21 4L25 12.6L19.6 14.4L8 13.6Z", "M2.4 17L8.4 15.4L15 16.4L15.6 27.6L4 28Z", "M17.6 16.6L26 14.6L30 20L28.4 27.6H18Z", [-1, "M12 7.4L19 6.8M5.4 19.4L11 18.6M20.4 19L25.4 17.8"]]]],
    gem: [["gem", ["M8.4 5H23.6L30 12.6L16 28.6L2 12.6Z", [-1, "M2.6 12.6H29.4M10.4 12.6L16 27M21.6 12.6L16 27M10.4 12.6L12.4 5.4M21.6 12.6L19.6 5.4"]]]],
    people: [["bone", ["M21.6 6a3.8 4.2 0 1 0 .1 0Z", "M15 26Q15.4 16.4 21.7 16.4Q29 16.4 29.6 26Z", [-2.4, "M11 9a4.3 4.7 0 1 0 .1 0Z"], [-2.4, "M2 28.6Q2.4 19.8 11 19.8Q19.6 19.8 20 28.6Z"], "M11 9a4.3 4.7 0 1 0 .1 0Z", "M2 28.6Q2.4 19.8 11 19.8Q19.6 19.8 20 28.6Z"]]],
    // The numbers of a soldier and a building
    attack: [["bone", SWORD]], armour: [["iron", ["M16 2.6L27.4 6V15.6Q27 24.6 16 29.8Q5 24.6 4.6 15.6V6Z", "-M15.2 6.4H16.8V25.8H15.2Z", "-M8 13H24V14.6H8Z"]]], skull: [["bone", ["M16 3Q27 3 27 14Q27 19 23 21.5V28H9V21.5Q5 19 5 14Q5 3 16 3Z", "-M11.3 11a3 3.3 0 1 0 .1 0Z", "-M20.7 11a3 3.3 0 1 0 .1 0Z", "-M16 18L18 22H14Z", "-M12.6 24H14V28.5H12.6Z", "-M15.3 24H16.7V28.5H15.3Z", "-M18 24H19.4V28.5H18Z"]]],
    reach: [["bone", [[2.6, "M9 4Q27 7 28 23"], [1.1, "M9 4L28 23"], [2, "M5 27L24 8"], "M27.4 4.6L25.6 12L20 6.4Z", [1.8, "M4 23L5 27L9 28"]]]], heart: [["rust", HEART]], star: [["brass", ["M16 3L19.5 12L29 12.5L21.5 18.5L24 28L16 22.5L8 28L10.5 18.5L3 12.5L12.5 12Z"]]],
    // Soldiers on walls and in the castle
    guard: [["iron", TOWER], ["brass", ["M25 5L31 12.4H27V22H23V12.4H19.4Z"]]], garrison: [["iron", TOWER], ["brass", ["M25.4 2.6L31.4 9.4V12.6L25.4 6L19.6 12.4V9.2Z", "M25.4 9.6L31.4 16.4V19.6L25.4 13L19.6 19.4V16.2Z", "M25.4 16.6L31.4 23.4V26.6L25.4 20L19.6 26.4V23.2Z"]]],
    leave: [["iron", TOWER], ["brass", ["M25 24L31 16.6H27V7H23V16.6H19.4Z"]]], allleave: [["iron", TOWER], ["brass", ["M25.4 26.4L31.4 19.6V16.4L25.4 23L19.6 16.6V19.8Z", "M25.4 19.4L31.4 12.6V9.4L25.4 16L19.6 9.6V12.8Z", "M25.4 12.4L31.4 5.6V2.4L25.4 9L19.6 2.6V5.8Z"]]],
    garrisoned: [["iron", ["M3 6H7V9.4H10V6H14V9.4H18V6H22V9.4H25V6H29V28.6H3Z", "-M16 13a3 3.3 0 1 0 .1 0Z", "-M9.8 28.8Q10 20.8 16 20.8Q22 20.8 22.2 28.8Z"]]], gohome: [["iron", ["M12 6H15.5V9.4H18.6V6H22.4V9.4H25.5V6H29V28.6H12Z", "-M18.4 28.8V21.6Q20.6 18 22.8 21.6V28.8Z", [-2.4, "M1.5 13H7V9L15 16L7 23V19H1.5Z"]]], ["brass", ["M1.5 13H7V9L15 16L7 23V19H1.5Z"]]],
    group: [["bone", ["M7.4 4a3.5 3.9 0 1 0 .1 0Z", "M.8 22.6Q1 13.6 7.4 13.6Q14 13.6 14.2 22.6Z", "M24.6 4a3.5 3.9 0 1 0 .1 0Z", "M17.8 22.6Q18 13.6 24.6 13.6Q31 13.6 31.2 22.6Z", [-2.2, BUST[0]], [-2.2, BUST[1]], ...BUST]]], noguard: [["bone", [[2.6, "M9 4Q27 7 28 23"], [1.1, "M9 4L28 23"], [2, "M5 27L24 8"], [-5, "M5 5L27 27"]]], ["rust", [[3, "M5 5L27 27"]]]],
    // Orders
    march: [["bone", [...SWORD, [-2.6, "M17 21.6H23V18L30.6 24.6L23 31V27.6H17Z"]]], ["brass", ["M17 21.6H23V18L30.6 24.6L23 31V27.6H17Z"]]], stop: [["rust", ["M11 3.6H21L28.4 11V21L21 28.4H11L3.6 21V11Z", "-M9 14H23V18H9Z"]]], remove: [["rust", [[3.8, "M8.6 8.6L23.4 23.4M23.4 8.6L8.6 23.4"]]]],
    tools: [["iron", ["M14.4 6.8L20.6 2.8L29.4 10.6L25.2 15.4L21.4 12Q18.4 8.6 14.4 6.8Z", "M2.6 14Q4 6.6 11.8 3.6L15.4 8.6L9.2 14.6Q6.6 13 2.6 14Z"]], ["oak", [[2.8, "M7.6 27.6L20 12.6"], [-4.4, "M14 14.4L20 21"], [2.8, "M24.6 27.6L12.6 12.8"]]]], walls: [["iron", ["M3 5H8V9H12.5V5H19.5V9H24V5H29V12H3Z", "M3 13.6H13V19H3Z", "M14.6 13.6H29V19H14.6Z", "M3 20.6H8V26H3Z", "M9.6 20.6H21V26H9.6Z", "M22.6 20.6H29V26H22.6Z"]]],
    cart: [["oak", ["M6 9Q8 4 12 5.6Q15 2.6 18 5.6Q22 4.6 23 9Z", ...CART]]], route: [["oak", CART], ["brass", ["M5 3.4H16V.6L23.6 5L16 9.2V6.6H5Z"]]], shift: [["bone", ["M16 1.6L21 7.6H17.6V14.4H24.4V11L30.4 16L24.4 21V17.6H17.6V24.4H21L16 30.4L11 24.4H14.4V17.6H7.6V21L1.6 16L7.6 11V14.4H14.4V7.6H11Z"]]], return: [["bone", ["M11 4V10H19Q29 10.6 29 20V28H24V21Q24 15.6 19 15.4H11V21.6L2 12.8Z"]]],
    level: [["brass", [[2, "M16 2.6L27.8 9.3V22.7L16 29.4L4.2 22.7V9.3Z"]]], ["bone", ["M16 7.6L23.4 16H18.8V24H13.2V16H8.6Z"]]], levels: [["leaf", ["M16 3L27 14V19.4L16 8.6L5 19.4V14Z", "M16 13L27 24V29.4L16 18.6L5 29.4V24Z"]]], age: [["brass", ["M3 9H6V12H8V9H11V16H13V12H15V14H17V12H19V16H21V9H24V12H26V9H29V28H3Z", "-M13 28.4V22Q16 17.5 19 22V28.4Z", "M15.3 3H16.7V12H15.3Z", "M16 3L22.6 5.2L16 7.8Z"]]],
    // The windows
    town: [["bone", ["M20 3.6L24 8V28H15.6V8Z", "-M19 11H20.8V14.6H19Z", [-2.4, "M9.4 11.4L17.6 19.4V28.4H2V19.4Z"], "M9.6 11L18.6 19.6H16.4V28H3V19.6H.8Z", "-M8 28.4V23H11.4V28.4Z", [-2, "M25 17L31 22V28.4H20V22Z"], "M25.4 16L31.6 22H30V28H20.6V22H19.2Z", "-M24.2 28.4V24.4H26.8V28.4Z"]]], helmet: [["bone", HELM]], army: [["bone", HELM]],
    squad: [["oak", [[2.2, "M8 3V30"]]], ["brass", ["M9.6 4H28L23.2 10.5L28 17H9.6Z", "-M12 6.4H21.6V8H12Z"]]], board: [["bone", ["M8 3.6H24.6Q29 3.6 29 9H25V24.6Q25 28.4 21 28.4H7Q3 28.4 3 23H8Z", [-1.5, "M12 10H21M12 14.6H21M12 19.2H18"]]]], arena: [["bone", [[2.6, "M7 5L23 22"], [-4.6, "M25 5L9 22"], [2.6, "M25 5L9 22"], [2.2, "M18.5 24.6L25.5 17.6"], [2.2, "M13.5 24.6L6.5 17.6"], [3, "M23.6 23L27 26.6"], [3, "M8.4 23L5 26.6"]]]],
    merchant: [["brass", [[2, "M16 4V27"], [2, "M5 8.6H27"], [2.6, "M10 28H22"], "M2 19H13Q11.5 24 7.5 24Q3.5 24 2 19Z", "M19 19H30Q28.5 24 24.5 24Q20.5 24 19 19Z", [1.1, "M7.5 9L3 19M7.5 9L12 19M24.5 9L20 19M24.5 9L29 19"]]]], shop: [["bone", ["M5 4H27L30 12H2Z", [-1.1, "M11 4L9 12M21 4L23 12M16 4V12"], "M2 13.4H9Q8.6 17.4 5.5 17.4Q2.4 17.4 2 13.4Z", "M9.4 13.4H15.7Q15.4 17.4 12.5 17.4Q9.8 17.4 9.4 13.4Z", "M16.3 13.4H22.6Q22.2 17.4 19.5 17.4Q16.6 17.4 16.3 13.4Z", "M23 13.4H30Q29.6 17.4 26.5 17.4Q23.4 17.4 23 13.4Z", "M5 19.4H27V28.4H5Z", "-M8 21.6H16V28.6H8Z"]]],
    bag: [["oak", ["M12 3.6H20L18.4 8Q27.4 13 27.4 21.4Q27 28.4 16 28.4Q5 28.4 4.6 21.4Q4.6 13 13.6 8Z", "-M12 8.6H20V10.2H12Z"]], ["brass", ["M16 15a4.6 4.6 0 1 0 .1 0Z", "-M15.2 17H16.8V22.4H15.2Z"]]], study: [["bone", ["M15.3 8Q10 4 2.6 6V25.4Q10 23 15.3 27.4Z", "M16.7 8Q22 4 29.4 6V25.4Q22 23 16.7 27.4Z", [-1.1, "M5.6 11Q9.6 10.4 12.6 12.4M5.6 15.4Q9.6 14.8 12.6 16.8M26.4 11Q22.4 10.4 19.4 12.4M26.4 15.4Q22.4 14.8 19.4 16.8"]]]],
    museum: [["bone", ["M2 11.4L16 3L30 11.4V13.4H2Z", "-M16 6.4a2 2 0 1 0 .1 0Z", "M5 15H8.6V24.6H5Z", "M11.6 15H15V24.6H11.6Z", "M17 15H20.4V24.6H17Z", "M23.4 15H27V24.6H23.4Z", "M2 26H30V29H2Z"]]], throne: [["iron", ["M10 30L12 13H9.4V4H12.6V7.4H14.6V2H17.4V7.4H19.4V4H22.6V13H20L22 30Z"]], ["ember", ["M16 14.6Q18.6 18 16 22.6Q13.4 18 16 14.6Z"]]],
    saga: [["bone", ["M13.6 29.4H2.6Q4 22 12 19Q17.6 17 15 14.2Q13 12 18 9L21 10.2Q18 13 22 15.4Q27.6 19 18.6 23.4Q13.4 25.6 13.6 29.4Z"]], ["brass", [[1.7, "M20.4 10.6V2"], "M20.6 1.8L29.4 4.8L20.6 8Z"]]], sagaflag: [["brass", ["M6 2.6H26V5H6Z"]], ["bone", ["M7.4 6.4H24.6V22L16 29.4L7.4 22Z", "-M16 9.6L18 14.4L22.4 15L19 18.4L20 23L16 20.6L12 23L13 18.4L9.6 15L14 14.4Z"]]],
    piece: [["bone", [...MAP, [-1.4, "M6 21Q9 15 14 18Q18 20 21 14"], [-1.9, "M22.6 9.4L26.4 13.4M26.4 9.4L22.6 13.4"]]]], seachart: [["bone", [...MAP, "-M16 8.6L18 14L23.4 16L18 18L16 23.4L14 18L8.6 16L14 14Z"]]], den: [["iron", ["M2 28.6Q3 14 9 8Q15 2 21 6Q29 12 30 28.6Z", "-M9.6 28.8V20Q16 10.6 22.4 20V28.8Z"]]], COMPASS: [["brass", [[2, "M16 3a13 13 0 1 0 .1 0Z"]]], ["bone", ["M16 6L19.4 16L16 26L12.6 16Z", "-M16 17.4H18L16 23.4L14 17.4Z"]]],
    CROWN: [["brass", ["M4.4 22.6L2.6 8.6L10 15L16 4.6L22 15L29.4 8.6L27.6 22.6Z", "M4.6 24.4H27.4V28H4.6Z"]]], rule: [["brass", ["M5 2.6H27V5H5Z"]], ["bone", ["M6.4 6.4H25.6V22L16 29.4L6.4 22Z", "-M10.4 20L9.6 12L13 15L16 10L19 15L22.4 12L21.6 20Z"]]], beauty: [["rose", [...petals, "-M16 13.4a2.7 2.7 0 1 0 .1 0Z"]]], story: [["ember", ["M17 2Q18.4 8.6 23 12.4Q28 17.6 24.4 24.4Q21.6 29.6 16 29.6Q10.4 29.6 7.6 24.4Q4.4 17.6 9 12.6Q11.6 15 12.8 15.6Q11.6 8 17 2Z", "-M16.4 18Q20.4 22 18.6 25.6Q16.4 28.4 13.8 25.8Q12 22.4 16.4 18Z"]]],
    // What occurs
    feast: [["brass", ["M7.6 3.6H24.4Q24.4 15.4 17.6 17.4V24L22.4 26.6V29H9.6V26.6L14.4 24V17.4Q7.6 15.4 7.6 3.6Z", "-M10 7H22V8.6H10Z"]]], drums: [["rust", ["M5 12.4Q16 18.6 27 12.4V24Q16 31 5 24Z", [-1.3, "M6 15L10.5 27.4L16 17.4L21.5 27.4L26 15"]]], ["bone", ["M5 10Q16 4 27 10Q16 16 5 10Z", [2, "M8 2.4L14.6 8M25 2L18.6 8"]]]], horn: [["bone", ["M2 5L11 3Q11 15 21 19Q26 21 30 18Q29 26 21 26Q6 25 2 5Z", "-M3.5 11.5L12 8.5L12.5 10L4 13.2Z", "-M17.5 16L14.5 24.5L16 25L19 17Z"]]],
    truce: [["leaf", [[1.6, "M5 29Q12 16 27 5"], "M12 18Q6 16 6 9Q13 10 12 18Z", "M17.4 12.6Q12 9 14 2.5Q20 6 17.4 12.6Z", "M14.4 19Q21 15.6 25 20.6Q19.6 25 14.4 19Z", "M20.4 13Q26 9 30 13Q26 18 20.4 13Z", "M9 24Q15.4 22.6 18 28Q12 31 9 24Z"]]], ally: [["brass", [[3, "M11.4 8.6a7.6 7.6 0 1 0 .1 0Z"], [-5, "M20.6 8.6a7.6 7.6 0 0 0 -5 13.4"], [3, "M20.6 8.6a7.6 7.6 0 1 0 .1 0Z"], [-4.6, "M15.6 10a7.6 7.6 0 0 1 2.2 2.4"], [3, "M14 9a7.6 7.6 0 0 1 4.8 6"]]]],
    ward: [["bone", ["M16 11.6L25 19H22.6V26H9.4V19H7Z", "-M14.6 26.4V21.4H17.4V26.4Z"]], ["ice", [[1.9, "M3 27Q3 4 16 4Q29 4 29 27"], [1.9, "M2 28.6H30"]]]], spikes: [["iron", ["M2 24L6.4 4L10.8 24Z", "M11.6 24L16 4L20.4 24Z", "M21.2 24L25.6 4L30 24Z", "M2 25.6H30V28.6H2Z"]]], drop: [["ice", ["M16 2.4Q27 16 26 21Q25 29.4 16 29.4Q7 29.4 6 21Q5 16 16 2.4Z", [-1.5, "M10 21Q10.6 25 14 26"]]]], unknown: [["bone", [[3.8, "M10 11.4Q10 4.8 16 4.8Q22.4 4.8 22.4 10.6Q22.4 14 18.6 16Q16 17.6 16 21"], "M16 24.4a2.4 2.4 0 1 0 .1 0Z"]]],
    SPRING: [["rose", [...petals, "-M16 13.4a2.7 2.7 0 1 0 .1 0Z"]]], SUMMER: [["brass", ["M16 8.6a7.4 7.4 0 1 0 .1 0Z", [2.4, rays]]]], AUTUMN: [["ember", ["M16 2L19.4 9L25 6.4L23.6 13L30 15.6L23 19.4L24.6 25L17.4 23V30H14.6V23L7.4 25L9 19.4L2 15.6L8.4 13L7 6.4L12.6 9Z", [-1, "M16 9V23M16 18L21 14M16 18L11 14"]]]], WINTER: [["ice", [[2, flake]]]],
    RAIN: [["iron", CLOUD], ["ice", [[2.2, "M10 23L8 28.6M17 23L15 28.6M24 23L22 28.6"]]]], STORM: [["iron", CLOUD], ["brass", ["M18.6 15L10 24H15L12.4 31.4L22.4 21.4H17.4L21 15Z"]]], SNOW: [["iron", CLOUD], ["ice", ["M9 23a2 2 0 1 0 .1 0Z", "M16 26a2 2 0 1 0 .1 0Z", "M23 23a2 2 0 1 0 .1 0Z"]]], moon: [["rust", ["M16 3.6a12.4 12.4 0 1 0 .1 0Z", "-M11 8.6a2.6 2.6 0 1 0 .1 0Z", "-M20 15a3.4 3.4 0 1 0 .1 0Z", "-M11.6 19a2 2 0 1 0 .1 0Z"]]],
    // The slots of a hero
    coat: [["iron", ["M9 4L12.5 7.4H19.5L23 4L30 10L25.8 16L24.6 28.4H7.4L6.2 16L2 10Z", [-1.3, "M16 9V28M9 17Q12.6 19.6 15 17.4M23 17Q19.4 19.6 17 17.4M9.6 23H22.4"]]]], boots: [["oak", ["M8 3H18V16.6Q19 19 24.6 20.4Q28 21.6 28 25.4H7Q9 15 8 3Z", "M7 27H28V29.4H7Z", "-M7 6.6H19V8.2H7Z"]]], charm: [["brass", [[1.7, "M6 2.6Q8 12.6 16 13Q24 12.6 26 2.6"], "M16 12L23.4 19.6L16 29.6L8.6 19.6Z"]], ["rust", ["M16 16L19.8 19.8L16 25L12.2 19.8Z"]]],
  };

  for (const [name, parts] of Object.entries(SiteSigns.ALL)) SIGNS[`site${name}`] = [["bone", parts]];

  const forms = new Map(), done = new Map(), SIZE = 128;
  const formOf = text => { if (!forms.has(text)) forms.set(text, new Path2D(text)); return forms.get(text); };
  const sheet = () => { const canvas = document.createElement("canvas"); canvas.width = canvas.height = SIZE; return canvas; };
  /** Cuts the parts of one layer out of one colour. The medals of the 3D town use it too. */
  function cut(g, parts, colour) {
    g.lineCap = g.lineJoin = "round"; g.fillStyle = g.strokeStyle = colour;
    for (const part of parts) {
      const isLine = Array.isArray(part), isHole = isLine ? part[0] < 0 : part[0] === "-"; g.globalCompositeOperation = isHole ? "destination-out" : "source-over";
      if (isLine) { g.lineWidth = Math.abs(part[0]); g.stroke(formOf(part[1])); } else g.fill(formOf(isHole ? part.slice(1) : part));
    }
    g.globalCompositeOperation = "source-over";
  }
  /** Light on the upper edges of what is on the canvas, and a shadow on the lower ones. */
  function raise(canvas, depth = 2.6) {
    const g = canvas.getContext("2d"), own = sheet(), o = own.getContext("2d"); o.drawImage(canvas, 0, 0, SIZE, SIZE);
    for (const [dy, colour] of [[depth, "rgb(255 250 232 / .5)"], [-depth, "rgb(20 10 2 / .42)"]]) {
      const edge = sheet(), e = edge.getContext("2d"); e.drawImage(own, 0, 0); e.globalCompositeOperation = "destination-out"; e.drawImage(own, 0, dy); e.globalCompositeOperation = "source-in"; e.fillStyle = colour; e.fillRect(0, 0, SIZE, SIZE);
      g.save(); g.setTransform(canvas.width / SIZE, 0, 0, canvas.height / SIZE, 0, 0); g.globalCompositeOperation = "source-over"; g.drawImage(edge, 0, 0); g.restore();
    }
  }
  function make(layers) {
    const canvas = sheet(), g = canvas.getContext("2d");
    for (const [tone, parts] of layers) {
      const layer = sheet(), l = layer.getContext("2d"), metal = l.createLinearGradient(0, 3, 0, 29); metal.addColorStop(0, TONES[tone][0]); metal.addColorStop(1, TONES[tone][1]); l.scale(SIZE / 32, SIZE / 32); cut(l, parts, metal); raise(layer);
      g.shadowColor = "rgb(0 0 0 / .55)"; g.shadowBlur = 5; g.shadowOffsetY = 3; g.drawImage(layer, 0, 0);
    }
    return canvas;
  }
  function signOf(name) { if (!done.has(name)) done.set(name, make(SIGNS[name])); return done.get(name); }
  for (const name of Object.keys(SIGNS)) Pictures.SIGNS[name] = () => Pictures.pen.g.drawImage(signOf(name), 0, 0, 32, 32);

  /** Things and places keep more of their colour than the signs for a power, a research or a number. */
  const THINGS = /^(sea|keepsake|toy|pack|egg|rank|medal|glory|knight|face|m[A-Z]|candle|chest|royal|[A-Z_]+$)/, NONE = /^(frame|face|arm|form|gems|b(ATTACK|HEALTH|ARMOUR|UNDEAD|SOLDIERS|BOSSES)$)/;
  /** Takes the loud colours out of a picture, and gives it the light of the others. */
  function calm(canvas, name) {
    if (SIGNS[name] || NONE.test(name)) return;
    sober(canvas, THINGS.test(name) ? .38 : .72); raise(canvas, 1.8);
  }
  /** Mixes the colours of a picture with the one of old bone. */
  function sober(canvas, part = .34) {
    const g = canvas.getContext("2d"), own = document.createElement("canvas"); own.width = canvas.width; own.height = canvas.height; own.getContext("2d").drawImage(canvas, 0, 0);
    g.save(); g.setTransform(1, 0, 0, 1, 0, 0); g.globalAlpha = part; g.globalCompositeOperation = "color"; g.fillStyle = "#b9a578"; g.fillRect(0, 0, canvas.width, canvas.height);
    g.globalAlpha = 1; g.globalCompositeOperation = "destination-in"; g.drawImage(own, 0, 0); g.restore();
  }
  Object.assign(Glyphs, { cut, calm, sober, names: Object.keys(SIGNS) });
}
