# Files of the great battle and the town in 3D

These tools make the files that the page loads. They are not in the jar, and the game does not need them.

| Task | Command |
|---|---|
| Install | `npm install` |
| Soldiers, villagers, animals and machines | `node bake.mjs <folder with the models> ../../src/main/resources/realm/war3/figures.bin` |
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
| `bake.mjs` | Puts all in one file |
