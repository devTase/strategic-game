/* Makes `beasts.bin` with the animals and monsters of the town in 3D: node beasts.mjs <folder with the models> <file to write> [kinds] */
import { MeshoptSimplifier } from 'meshoptimizer';
import { manBones, models } from './body.mjs';
import { write } from './pack.mjs';
import * as heavy from './wildlife.mjs';
import * as slim from './slender.mjs';
import * as giants from './giants.mjs';
import * as rocks from './stones.mjs';
import * as demons from './demons.mjs';
import * as air from './flyers.mjs';
import { cinderwing } from './dragon.mjs';
import * as low from './crawlers.mjs';

const MAKERS = { BEAR: heavy.bear, BOAR: heavy.boar, HEARTH_CAT: slim.cat, TAME_LYNX: slim.lynx, TAME_BADGER: slim.badger, THREE_TAILS: slim.fox, TAME_RAM: slim.ram, TAME_UNICORN: slim.unicorn, TROLL: giants.troll,
  OGRE: giants.ogre, CYCLOPS: giants.cyclops,
  STONE_GIANT: rocks.stoneGiant, COLOSSUS: rocks.colossus, MOSS_GOLEM: rocks.golem, TREANT: rocks.treant, SLUDGE: rocks.sludge, GRUMBLER: rocks.grumbler, GOREHORN: demons.gorehorn, GNASH: demons.gnash, IMP: demons.imp,
    EMBERWING: demons.emberwing,
  FALCON: air.falcon, TAME_RAVEN: air.raven, TAME_OWL: air.owl, PHOENIX: air.phoenix, DRAGON: cinderwing, DRAKE: air.greenDrake, GRIFFIN: air.griffin, LAMPBLACK: air.moth,
  SPIDER: low.spider, TOAD: low.toad, LAND_SERPENT: low.landSerpent, LONG_THREAD: low.threadWorm, HYDRA: low.hydra, GAZER: low.gazer, TORTOISE: low.tortoise, DRIPSNOUT: low.candleBoar, WAX_HOUSE: low.waxHouse };
const [folder, target, only] = process.argv.slice(2);
await MeshoptSimplifier.ready;
const m = await models(folder), man = manBones(m.bones);
const kinds = Object.entries(MAKERS).filter(([name]) => !only || only.split(',').includes(name)).map(([name, make]) => [name, make.length === 2 ? make(m, man) : make()]);
for (const [name, one] of kinds) for (let i = 0; i < 5; i++) { const bad = one.make(i)
  .vertices.filter(v => ![...v.at.toArray(), ...v.normal.toArray(), ...v.colour].every(Number.isFinite)); if (bad.length) throw new Error(`${name} ${i}: ${bad.length} bad points, mat ${bad[0].mat} ${JSON.stringify(bad[0])}`); }
write(target, Object.fromEntries(kinds), 5);
