# Files of the great battle and the town in 3D

These tools make the files that the page loads. They are not in the jar, and the game does not need them.

| Task | Command |
|---|---|
| Install | `npm install` |
| Soldiers, villagers, animals and machines | `node bake.mjs <folder with the models> ../../src/main/resources/realm/war3/figures.bin` |
| Animals and monsters of the town | `node beasts.mjs <folder with the models> ../../src/main/resources/realm/war3/beasts.bin` |
| Pictures of the ground and of the walls and roofs | `node pictures.mjs <folder with the JPG files> ../../src/main/resources/realm/war3` |
| Three.js, only the parts that the page uses | `node three.mjs ../../src/main/resources/realm/three.min.js` |

- Get the models and the pictures from the sources in [LICENSES.md](../../src/main/resources/realm/war3/LICENSES.md). Each new one must be CC0 and needs a line there.
- The folder with the models has one folder for each pack: `universal-base-characters`, `modular-character-outfits-fantasy`, `universal-animation-library`, `universal-animation-library-2`, `horse-look/horse.glb` and `animals-cc0` with the files of Poly Pizza (the name is the last part of the address). The pictures are the JPG files of Poly Haven with 1K.
- If the page uses a new `THREE.X`, add it to `NAMES` in `three.mjs` and build again (`DeepBattlePageTest`).

| File | Task |
|---|---|
| `rig.mjs` | Reads a model with its bones |
| `pose.mjs`, `clips.mjs` | Movements |
| `body.mjs` | People and the horse |
| `village.mjs` | Villagers with their tools and loads, deer and wolves |
| `gear.mjs`, `engine.mjs` | Helmets, shields, weapons, cloaks and machines |
| `shape.mjs` | Tools for forms, and fewer triangles for soldiers that are far away |
| `bake.mjs` | Makes `figures.bin` |
| `clay.mjs` | Bodies of animals: balls and limbs that melt together, and the skin around them |
| `gait.mjs` | How animals stand, walk, run, hit and die |
| `wildlife.mjs`, `slender.mjs` | Bear and boar with the tools for fur, eyes and claws, and the slim animals |
| `giants.mjs`, `stones.mjs`, `demons.mjs` | Giants with the movements of a person, giants of stone, wood and mud, and demons |
| `flyers.mjs`, `wings.mjs` | Birds, griffin and the small dragon, and wings of skin |
| `dragon.mjs`, `pinions.mjs` | The great dragon, and its wings that fold |
| `crawlers.mjs`, `wax.mjs` | Spider, toad, serpents, hydra, tortoise and the wax of the story |
| `beasts.mjs` | Makes `beasts.bin` |
| `pack.mjs` | Writes a file with models |

A new animal is a function that gives `names`, `clips` and `make(level)`, and a line in `MAKERS` of `beasts.mjs`. Its model looks to +Z, one unit is one metre, and its feet stand on y = 0. Then give it a line in `BEASTS` of `town3beasts.js`.
