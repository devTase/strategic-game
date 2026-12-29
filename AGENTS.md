# Neon Rebellion

A strategy game for the browser and the console, in Java 21: one human against bots. A quick match has an end. The living city (`Mode.LIVING`, browser only) has no end and follows the real clock. The language of the game, the code and the documents is English.

## Commands

| Task | Command |
|---|---|
| Build and run all tests | `mvn -B package` |
| Run one test class | `mvn -B test -Dtest=WarTest` |
| Play in a terminal | `./play` (builds the jar again if a source is newer) |
| Play as an agent | `NEON_HOME=<temporary folder> ./play --plain --seed 7` |
| Play in the browser | `NEON_HOME=<temporary folder> ./play --web --no-open --port 7788 --seed 7` |
| Examine the balance | `./play --simulate --level hard --matches 60 --seed 1` (`--mode chaos` for a different mode) |
| Examine the pace of the living city | `./play --simulate --mode living --ticks 241920 --seed 3` (14 days, some seconds) |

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
| `web` | Local server, data and orders for the browser page | `engine`, `bots`, root |
| root | Start, match session, simulation, saves | all |

- `World.advance()` moves the game one tick: one minute in the game, one second at speed 1x.
- In the living city one tick is 5 real seconds. `LivingCity` compares the ticks with the clock and does the missing ones, also after some days. `Pace` has the times of both games.
- `Account` has what only the living city has: heroes, squads, bag, coins, goals and shop. Its commands are the `Command.Living` records, and `Living` executes them. A match refuses them.
- `World.execute()` is the only way to act. The human and the bots send the same `Command` records and see the same `PlayerView`.

## Rules

- The engine and the bots have no threads, no clock and no output. All chance comes from `world.random` or from the seeded `random` of the bot. The same seed must give the same match. A change for the living city must not change a quick match: compare the simulation before and after.
- Do not iterate over `Map.of`, `Map.copyOf` or `HashMap` in the engine or the bots: their order changes between runs. Use `EnumMap` or a list.
- A bot never gets a `World` or a `Faction` of a rival. If a bot needs a fact, a human must be able to see it too. Difficulty changes how well a bot thinks, never its resources.
- A command examines everything first and changes the state last. A refused command changes nothing, and its message tells the player what is missing.
- Put numbers for the balance in `Rules` or in the enum of the item, not in the logic.
- Everything in a `World` is saved with Java serialization, and saves of older versions must open (`StorageTest` has a real one). Do not change a `serialVersionUID`, and do not rename or remove a saved class or enum value. A new field is 0 or null in an old save: give it a value in `readObject` if that is not correct.
- The page in `src/main/resources/web` gets its data only from `CityView`, `BaseView` and `CityLife`, and these only from a `PlayerView`. It has no libraries and loads nothing from the internet.
- The page sends each order as `POST /api/<order>/<parts>`, and `Actions` makes a `Command` from it. A new `Command` needs a line in `Actions`, a place in a panel, and a key in the console.
- The page describes its elements with `h()`, and `patch()` changes only what is different. Do not use `innerHTML`: it destroys a slider while the player moves it, and names come from players.
- `PlayedMatch` saves and ends the match of a person for the console and for the page. `WebGame` stops the clock when no page asks for the state.
- The panels of the living city are in `living.js`, the drawings of heroes and things in `heroes.js`, and the prizes, the fight and the return in `show.js`. The page shows each new `reveal` number one time.
- A length of time on the page goes through `clock()` or `left()`, a time in the news through `when()`, and an income through `rate()`. They know which of the two games runs.
- Diamonds come only from the game. Do not add real money or a payment.
- The page has two maps on one canvas: `tactical.js` (the main one) and `skyline.js`. Both have the same functions (`hit` for a district, `hitBase` for a base, `placeOfBoss` for the boss), and `app.js` does not know which one it uses. If you add something to one map, add it to the other one too.
- On the maps of the page, a neon colour shows which player controls something. Do not use it for other things. The colours of rarity are only for panels and prizes.
- Draw only with `Canvas`, and only with characters that are one column wide. Emoji break the alignment.
- Each page must work at 80x24. Use the additional space of a larger window, but do not need it.
- Do not add a text that repeats what the screen already shows.

## Before you finish

- Run `mvn -B package`. The tests press random keys and send random commands, so a new page or command is partly covered, but add a test for its rule.
- If you changed a page of the console, look at it in plain mode. If you changed the browser page, look at it in a browser at 1440x900 and 1024x768, with both maps, in a match and in the living city.
- Do not build in `target` while a game runs from its jar: the game then breaks. Copy the repository to a different folder and build there.
- If you changed a number, a rule or a bot, run the simulation on all three levels and compare the wins of each style before and after. Known weakness: Warlord on normal wins about 1 of 14 matches with 4 bots, and Ghost on hard 1 of 7. Architect wins the most (4 to 5 of 10).
