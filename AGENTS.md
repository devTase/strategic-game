# Neon Rebellion

A strategy game for the console, in Java 21: one human against 2 to 5 bots. The language of the game, the code and the documents is English.

## Commands

| Task | Command |
|---|---|
| Build and run all tests | `mvn -B package` |
| Run one test class | `mvn -B test -Dtest=WarTest` |
| Play in a terminal | `./play` (builds the jar again if a source is newer) |
| Play as an agent | `NEON_HOME=<temporary folder> ./play --plain --seed 7` |
| Show the city page | `./play --web --no-open --port 7788 --seed 7` |
| Examine the balance | `./play --simulate --level hard --matches 60 --seed 1` (`--mode chaos` for a different mode) |

- In plain mode, write one line of words to the standard input. `wait 60` moves the clock, `up down left right enter esc tab back` are keys, and other words are typed letter by letter. The screen prints after each line, and `>` shows the selected row.
- A line with `?` at the bottom is an open question. `y` and `n` answer it.
- Example: `printf 'enter down down down down down down enter\n3 enter down enter\nwait 13\n1\n' | NEON_HOME=$(mktemp -d) ./play --plain --seed 7` starts a match, builds two buildings and shows the first page.
- Always set `NEON_HOME` when you run the game. Without it, you change the real saves in `~/.neon-rebellion`.

## Structure

| Package | Task | Can use |
|---|---|---|
| `engine` | All rules of the game | nothing else |
| `bots` | Decisions of the computer players | `engine` |
| `console` | Screens and keys | `engine`, `bots`, root |
| `web` | Local server and data for the browser page | `engine`, `bots`, root |
| root | Start, match session, simulation, saves | all |

- `World.advance()` moves the game one tick: one minute in the game, one second at speed 1x.
- `World.execute()` is the only way to act. The human and the bots send the same `Command` records and see the same `PlayerView`.

## Rules

- The engine and the bots have no threads, no clock and no output. All chance comes from `world.random` or from the seeded `random` of the bot. The same seed must give the same match.
- Do not iterate over `Map.of`, `Map.copyOf` or `HashMap` in the engine or the bots: their order changes between runs. Use `EnumMap` or a list.
- A bot never gets a `World` or a `Faction` of a rival. If a bot needs a fact, a human must be able to see it too. Difficulty changes how well a bot thinks, never its resources.
- A command examines everything first and changes the state last. A refused command changes nothing, and its message tells the player what is missing.
- Put numbers for the balance in `Rules` or in the enum of the item, not in the logic.
- Everything in a `World` is saved with Java serialization, and saves of older versions must open (`StorageTest` has a real one). Do not change a `serialVersionUID`, and do not rename or remove a saved class or enum value. A new field is 0 or null in an old save: give it a value in `readObject` if that is not correct.
- The page in `src/main/resources/web` gets its data only from `CityView`, and `CityView` only from a `PlayerView`. It has no libraries and loads nothing from the internet.
- The page has two maps on one canvas: `tactical.js` (the main one) and `skyline.js`. Both have the same functions, and `app.js` does not know which one it uses. If you add something to one map, add it to the other one too.
- On the maps of the page, a neon colour shows which player controls something. Do not use it for other things.
- Draw only with `Canvas`, and only with characters that are one column wide. Emoji break the alignment.
- Each page must work at 80x24. Use the additional space of a larger window, but do not need it.
- Do not add a text that repeats what the screen already shows.

## Before you finish

- Run `mvn -B package`. The tests press random keys and send random commands, so a new page or command is partly covered, but add a test for its rule.
- If you changed a page, look at it in plain mode.
- If you changed a number, a rule or a bot, run the simulation on all three levels and compare the wins of each style before and after. Known weakness: Warlord on normal and Ghost on hard win less than the others (about 1 of 10 and 1 of 13 matches with 4 bots).
