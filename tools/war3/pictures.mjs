/* Makes the small pictures of the ground from the ones of Poly Haven: node pictures.mjs <folder with the JPG files> <folder to write> */
import sharp from 'sharp';

const [from, to] = process.argv.slice(2), SIZE = 1024;
const GROUND = { grass: 'leafy_grass', dry: 'withered_grass', mud: 'brown_mud_03', wood: 'forest_leaves_02', rock: 'aerial_rocks_02', snow: 'snow_02', bark: 'jolcham_oak_bark_01' };
for (const [name, source] of Object.entries(GROUND)) {
  const colour = source === 'forest_leaves_02' ? `${source}_diffuse_1k.jpg` : `${source}_diff_1k.jpg`, size = name === 'bark' ? 512 : SIZE;
  await sharp(`${from}/${colour}`).resize(size, size).webp({ quality: 74 }).toFile(`${to}/${name}.webp`);
  if (['grass', 'mud'].includes(name)) await sharp(`${from}/${source}_nor_gl_1k.jpg`).resize(512, 512).webp({ quality: 80 }).toFile(`${to}/${name}-normal.webp`);
}

/* The walls and roofs of the town: one picture below the other, in the order of SKINS in `town3mason.js`. The number makes a dark picture lighter. */
const TOWN = [['white_rough_plaster', .8], ['weathered_planks', 1.5], ['dark_wooden_planks', 1.3], ['rough_wood', 1], ['thatch_roof_angled', 1.9], ['roof_slates_02', .85], ['grey_roof_01', 1.15], ['castle_wall_slates', .9], ['old_stone_wall', .95], ['farm_soil', 1]];
async function strip(ending, size, change, quality) {
  const layers = await Promise.all(TOWN.map(async ([name, light], i) => ({ input: await change(sharp(`${from}/${name}_${ending}_1k.jpg`).resize(size, size), light).png().toBuffer(), left: 0, top: i * size })));
  return sharp({ create: { width: size, height: size * TOWN.length, channels: 3, background: '#808080' } }).composite(layers).webp({ quality });
}
await (await strip('diff', SIZE, (picture, light) => picture.linear(light, 0), 72)).toFile(`${to}/town.webp`);
await (await strip('nor_gl', 512, picture => picture, 80)).toFile(`${to}/town-normal.webp`);
