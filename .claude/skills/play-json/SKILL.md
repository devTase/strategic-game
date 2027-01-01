---
name: play-json
description: Play and test Hearth and Crown without a browser, with words in and JSON out. Use it to prove a change of a rule, an order, a number or a view of the game, to find faults, or when somebody asks to play the game as an agent.
---

# Play with JSON

- Give the lines to the game, and it builds itself if the code is new: `printf 'state\n' | NEON_HOME=<temporary folder> ./play --json --seed 7`
- Each line gets one line of JSON. The game is saved at the end, and the next call with the same folder goes on with it.
- Write `orders` first. It lists all commands and orders.
- Look: `state`, `near TREE`, `place HOUSE`. For all other data: `view`, then `view story` or `view rules.structures.HOUSE`.
- Act: `gather <node> <units>`, `build HOUSE <x> <y> <units>`, `train <site> VILLAGER`. Take the numbers from `state`, `near` and `place`.
- Time moves only with `wait <seconds>`. Its answer has the new state and the news. `day` starts the next day.
- `"ok":false` gives the reason in `text`. Prove also that a wrong order is refused.
- For the late game, add `--admin`, then write `complete` (all buildings) and `levy KNIGHT` (100 soldiers).
- For a fast test, write `new 0 NORMAL 240`: a small map without rivals.
- To compare before and after a change, use the same seed and the same lines in two new folders.
- To see the same game on the map: `NEON_HOME=<the same folder> ./play --no-open --port 7790`. Do not write to it with JSON at the same time.
- This does not prove pictures, sound or clicks. For a change of the page, also use the browser.
