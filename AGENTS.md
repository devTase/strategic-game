# Hearth and Crown, and Neon Rebellion

Two strategy games in one jar, in Java 21. The language of the games, the code and the documents is English.

- **Hearth and Crown** is the main game: a medieval game in real time for the browser, in the style of Age of Empires. It is in the package `realm`. All new work goes here. Draw everything yourself: do not copy pictures, names or sounds of a different game.
- **Neon Rebellion** is the game from before: one human against bots, in the browser and the console. A quick match has an end. The living city (`Mode.LIVING`, browser only) has no end and follows the real clock. Its good parts (heroes, squads, missions) are now in the main game. Do not add to it.

## Commands

| Task | Command |
|---|---|
| Build and run all tests | `mvn -B package` |
| Run one test class | `mvn -B test -Dtest=WarTest` |
| Play | `./play` (builds the jar again if a source is newer) |
| Play for a test | `NEON_HOME=<temporary folder> ./play --no-open --port 7790 --seed 7` |
| Play as an admin, with gems that never end | `./play --admin` |
| Neon Rebellion in a terminal | `./play --console` |
| Neon Rebellion as an agent | `NEON_HOME=<temporary folder> ./play --plain --seed 7` |
| Neon Rebellion in the browser | `NEON_HOME=<temporary folder> ./play --web --no-open --port 7788 --seed 7` |
| Examine the balance | `./play --simulate --level hard --matches 60 --seed 1` (`--mode chaos` for a different mode) |
| Examine the pace of the living city | `./play --simulate --mode living --ticks 241920 --seed 3` (14 days, some seconds) |

- In plain mode, write one line of words to the standard input. `wait 60` moves the clock, `up down left right enter esc tab back` are keys, and other words are typed letter by letter. The screen prints after each line, and `>` shows the selected row.
- A line with `?` at the bottom is an open question. `y` and `n` answer it.
- Example: `printf 'enter down down down down down down enter\n3 enter down enter\nwait 13\n1\n' | NEON_HOME=$(mktemp -d) ./play --plain --seed 7` starts a match, builds two buildings and shows the first page.
- Always set `NEON_HOME` when you run the game. Without it, you change the real saves in `~/.neon-rebellion`.

## Structure

| Package | Task | Can use |
|---|---|---|
| `realm` | All rules of Hearth and Crown | nothing else |
| `engine` | All rules of Neon Rebellion | nothing else |
| `bots` | Decisions of the computer players | `engine` |
| `console` | Screens and keys | `engine`, `bots`, root |
| `web` | Local server, data and orders for the browser page | `engine`, `bots`, root |
| root | Start, match session, simulation, saves | all |

- `WebServer` serves one `Page`: `RealmGame` (files in `src/main/resources/realm`) or `WebGame` (files in `src/main/resources/web`).
- `World.advance()` moves the game one tick: one minute in the game, one second at speed 1x.
- In the living city one tick is 5 real seconds. `LivingCity` compares the ticks with the clock and does the missing ones, also after some days. `Pace` has the times of both games.
- `Account` has what only the living city has: heroes, squads, bag, coins, goals and shop. Its commands are the `Command.Living` records, and `Living` executes them. A match refuses them.
- `World.execute()` is the only way to act. The human and the bots send the same `Command` records and see the same `PlayerView`.

## Rules of Hearth and Crown

- `Realm.advance()` moves the game one tick, and 10 ticks are one second at speed 1x. `Labour` has the work of villagers, `Battle` the fights, `Paths` the ways, `Rival` the decisions of a computer player, `Ring` the line of its wall, `MapMaker` the valley, `Fortune` the chests, `Quests` the squads on missions, `Merchant` the wares, `Daily` the gift and the tasks of the day, `Wilds` the enemies and bosses that appear, `Envoys` the truces, alliances and tributes, `Council` what a rival thinks about them, `Caravans` the trade, `Sea` the fish, the docks and the pirates, `Depths` the dungeons, `Arena` the duels, `Valley` the move of a small town to a large land, `Horizon` the new land at the edge of the map, `Skies` the seasons and the weather, `Stable` the eggs and companions, `Treasure` the maps and the hunt, `Museum` the collections and medals, `Siege` the nights of the red moon, `Wards` the ring of light around the town of the player, `Tales` the dragon, the tournament and the plague, `Powers` the powers of the heroes, `Sagas` the road of prizes, `Absence` the time without the player, and `Upgrades` the levels of the buildings.
- `Realm.execute(player, Order)` is the only way to act. It examines everything first. A refused order changes nothing, and its `Reply` tells the player why.
- Owner 0 is the person, the next numbers are the rivals (1 to 3 on a normal map, 1 to 99 in a world), and -1 is the wild (bandits and animals). A `Lord` has what one town owns and knows.
- A `Rival` acts only with `Realm.execute()`. It uses only its own town, explored land, buildings that its `Lord` `knows` and units that `isVisible`. `Level` changes how fast and how large it thinks, never its resources.
- `Ring` gives the line of the wall around the town of a `Rival`, and the places for its gates. The rival keeps only the `radius`, so the line moves with the land. It builds the gates first, then the wall in parts, and nobody is closed in. Trees and mines on the line count as wall until they are gone.
- The wall of a rival is work for some villagers only. Barriers do not count in `build()`, so a wall never stops the houses and farms. If you change `WOOD_FOR_TOWN` or `WOOD_WISH_FOR_WALL`, compare the age, the villagers and the holes of the towns after 20, 30 and 40 minutes: the walls must close after about 30 to 40 minutes, and the towns must not grow much slower.
- A worker goes to its work with `Labour.route`, not `Realm.route`: from the far edge of the correct tile it cannot touch its work, and it would wait there without end.
- `Might` calculates all damage, armour, speed and work. It adds the age, the crafts, the talents of heroes and the monument. Do not calculate them in a different place.
- A step to the next age needs the `landmarks()` of the age before. `Structure.landmark()` gives the age of a landmark, or null. Walls and gates are not landmarks.
- `Upgrades` has all numbers and rules of the levels, up to 32. Three levels belong to each age (`first` and `last`), and the last age has five. The level of a town is the level of its town center: `realm.upgrades.town(lord)`. No other building can be above it.
- A step to the next age needs the last level of the present age, and gives the first level of the new one. If you write a test that goes to the next age, set `centre.level` first.
- `Perk` tells what a level of each building gives, and `Structure.perk()` is null for a building without levels. Walls, gates and spikes have none: they get a better material with each age. Ask `Upgrades.best`, `room` or `bonus` for the effect, and do not calculate it in a different place.
- The health of a building is `site.most`. It includes the material and the level, so do not use `hp(age)` for a building on the map.
- A `Rival` raises its buildings with `Order.Improve`, the town center first and the others only behind an army. If you change a price or a time there, measure four things before and after: the ages after 30 minutes, all goals of a good player (`RealmTest`), the minute in which a town that does nothing falls, and the levels after 25, 50 and 75 minutes.
- A `Hero` belongs to the `Lord` and stays when its unit falls. `Unit.hero` is null for all others. A hero needs no room.
- There are 48 heroes. No two of them have the same talent and the same power together, and each mythic one has a power that nobody else has (`PowerTest`). A new `Champion` needs a look in `champions.js`.
- Only heroes are `Rarity.MYTHIC`: things, eggs and the merchant never are. Only the player finds them, with `lord.luck()`: one royal chest in `Fortune.MYTHIC_ROYAL` has one, one other chest in `Fortune.MYTHIC`, and `Runes.NEED` runes call one. A titan leaves 3 runes and a dungeon 1 (`Runes`).
- An `Order.UsePower` starts the `Power` of a hero, and it finds its targets itself. `Hero.powerAt` is the tick when the hero can use it again. A power without a target is refused, so it is never lost.
- A `Spell` is one power that goes on now, in `realm.spells`. Bonuses for damage, speed and work stay in `Might`, and the shield wall is in `Battle.hit`. They ask `Powers.has`. `Unit.heldUntil` stops the steps of a unit, and `Unit.frozenUntil` stops all that it does. A boss is free again after a quarter of the time.
- A power that hurts must use `Powers.enemies`: it asks `isEnemy`, `isVisible` and `isWarded`. A new `Power` needs a case in `start`, `canHelp` and `isWorth`. A `Rival` uses a power when `Powers.isWorth` is true, and the button of the player shines at the same time.
- A power can defeat a boss, and its chest can bring a new hero. Thus do not iterate over `lord.heroes` itself while you give orders.
- A power changes how fast a town falls. If you change its numbers, compare the minute in which a town that does nothing falls, and the waves that a town holds in the nights, before and after.
- A `Lord` has 4 `Squad`s. A unit has the number of its squad, and a unit on a mission is not in `realm.units`: it waits in `Squad.journey`. Use `realm.people()` to count people, because it includes them. A hero on a mission has `Hero.AWAY` as its unit.
- `Pack` has the groups of enemies for each age, and `Boss` the bosses in the order of their strength. A town can expect the three strongest ones of its age. `Boss.army` is the number of soldiers that wins, and half of it must lose (`WildsTest`). Nobody appears nearer to a town center than `Wilds.HEART`. `Wilds` uses `realm.wildLuck`, and a unit with `isRoaming` counts for the maximum of the map.
- Only a building that `canShoot()` shoots. A watch tower needs a guard for that. A guard is not in `realm.units`: it waits in `Site.guards`. Use `realm.people()` to count people, and `realm.leave()` to bring guards to the ground.
- `Material` has the name, the health and the price of walls, gates and towers for each age. Use `structure.label(age)`, `hp(age)` and `price(age)`, and `site.most` for the health of one building. `Site.improve` runs for each new age.
- A `WALL` or a `GATE` is a building of one tile. `Orders.line` gives the tiles of a line, and `lineOf` in `main.js` must give the same ones. `Paths` does not permit a step through a corner, so a diagonal line is closed too.
- `isOpen(x, y, owner)` is true for a gate of this owner, and `isOpen(x, y)` for no gate. A way with `breaks` can go through walls of others: the unit attacks the first one and remembers its target in `Unit.quarry`.
- `Lord.heard` has the buildings of the rival towns that the player knows from the start. Only the player hears about them, and never about units.
- A `Bond` has the pact, the trust and the open proposal of two towns: `realm.bond(a, b)`. Ask `realm.isEnemy(a, b)` before each attack, and never compare owners. `isAlly` shares the view, and `isOpen` lets friends through a gate.
- A rival makes peace only through `Council`, with the same orders as the player. The numbers for its answers are there, and `Level.temper` changes them. A no puts its reason in `Bond.refusal`, and the page shows it.
- A ship (`Kind.isShip`) moves only on `Terrain.isWet`, all others only on land. Use `isOpen(x, y, unit)`, `freeTile(x, y, isShip)` and `canCome`, so nobody looks for a way that does not exist. A search without a result is expensive: `Unit.lostUntil` stops a soldier from doing it again at once.
- `Den` has the five dungeons, `Chamber` the rooms, `Relic` what a boss guards, and `Delve` one visit. An entrance is a node (`Den.of(node.growth)`), and it goes away when a group goes in. `Depths` uses `realm.deepLuck`, not `random`.
- People in a dungeon are in `Delve.people` and not in `realm.units`, as on a mission. They come back with new numbers. `Den.NEED` is the strength that a group needs for each age: with it, a group must win about 80 to 100% of the visits and lose some soldiers. If you change damage, health or `NEED`, measure this again.
- The player lets time in a dungeon go 1, 2 or 4 times as fast (`Order.Hurry`, `Lord.pace`), and the map keeps its speed. Thus all ticks of a visit come from `delve.time(realm)`, never from `realm.ticks()`. The fight itself is the same at each speed. `Descents` executes the orders of the group (`Order.Descent`), and `DelveView` has their data for the page.
- A `Duel` has two `Side`s. The fighters are copies with full health and a number below 0, so nobody on the map loses anything. `Rank` has the ranks and their prizes, and `Arena` the numbers of a duel. The computer players duel only each other, and `Level.nerve` tells how often they lift the shield in time.
- A titan is a `Boss` with `isTitan()`. `Wilds.rise` brings one each 25 minutes, for the age of the player, and `Boss.health(age)` makes it stronger in later ages. The goal: one army of a normal town of the computer loses, and two win. If you change damage or health, measure this again.
- `Unit.harm` counts the damage of each town to a boss, and `Battle.defeat` shares the loot by it. A `Bond.Call` is the request for help against a boss. `Rival.answer` says yes or no with a reason, and `Rival.hunt` brings the army: it waits near the boss until the friend attacks.
- `Folk` has the peoples. Only the people that has a `seat` and a `soldier` can build and train them. The numbers for a bonus are in `Folk` and `Relic`, and only `Might` uses them for damage, speed and work. In a new game all towns have different peoples; in a save from before, all are `HEARTH`.
- A year has 10,800 ticks (`Season`). In the winter farms give nothing, and `Realm.isFrozen` opens rivers and lakes (`Terrain.WATER`) for people on foot. Before the ice breaks, `Skies` moves everybody to the land. A river is a part of the wall of some towns, so in the winter these towns are open. Do not test closed walls in the winter.
- The winter must not kill a rival: `Rival.season` gives its farmers other work, and they go back in the spring. If you change food or farms, compare the towns after 60 minutes, which include three winters.
- A `Pet` belongs to the `Lord`, as a hero does, and its unit follows the unit of its `master`. The player cannot give orders to a tame animal (`Kind.isTame`), and it needs no room. When it falls, `Stable.tire` sends it to the stable.
- Only the player has eggs, maps, finds, medals and nights. Their chance comes from `lord.luck()`, so they do not change the rivals. The seasons are for all.
- `Museum` gives the bonus of a complete `Trove` only to a town with the building `MUSEUM`. `Might` uses it.
- `Unit.horde` is the wave of a unit of the horde, or 0. The horde attacks the buildings of the player, but never the town center, and it is gone in the morning. The balance to keep: a normal town of the computer holds almost all waves of each night, loses some buildings, and never falls. The first night comes after 25 minutes or later, and the next one 15 minutes after the end of the last one.
- `Realm.ward` is the ring of light, or null. Only the player has it, so it does not change the rivals. While it is up, `Realm.isWarded(owner, x, y)` closes this place for enemies: `isOpen` stops them, `Battle` refuses their targets and hits, and `Wards` pushes out who is in it. A new way to hurt somebody must ask `isWarded` too.
- With a ring no rival starts an attack on the player, and the red moon waits. The ring breaks when the player hits a building of another town. The balance to keep: no building in the ring loses health.
- `Realm.shelter()` gives the town of the player a free ring without an end until its town center has level `Upgrades.SAFE`. `RealmGame` calls it for each game. The engine alone does not, so tests and simulations have war from the start. An attack on a town breaks it for some minutes. At level 10 it becomes a normal ring for its last 10 minutes.
- `Sagas` gives the player one `Saga` after the other, each for 28 real days. The first one starts on the day that the player comes, so nobody comes too late, and at the end the town gets all prizes that it did not take. `Chronicle` has the state. Only the player has a saga, so it does not change the rivals.
- What a town does gives fame: `Duty.share` of a duty gives `Duty.fame`, and the tasks and the gift of the day give the most. Fame never goes away. The pace to keep: only playing gives about 120 to 160 fame in an hour, and a player who comes for half an hour on 17 to 20 of the 28 days reaches the end.
- The prizes of the road are in `Step.ALL`. A new `Saga` needs one friend in the middle and one legendary friend at the end (a hero or an animal), and an entry in `LOOKS` and `NEAR` of `sagaland.js`.
- All orders that take a prize that waits are an `Order.Reward`, and `Rewards` executes them. `RewardView` has their data for the page.
- The town center has more health than a castle, so one attack does not end a game at once: without a defence it stands about 1 to 4 minutes after the first hit. If you change its health or the armies, measure this again, and also how many rivals fall: with 6,000 almost none of them do.
- `Tales` brings one `Omen` at a time, only to the player, and never near a night of the red moon. The player answers with an `Order.Decide` and a `Choice`. Without an answer the town takes the careful way. The balance to keep: no tale destroys a building or a town. The dragon leaves a part of the health of each house, and it flees if the towers and archers hurt it enough.
- `Tales` uses `lord.luck()`, so it does not change the rivals. The dragon of a tale is not a unit: `Tale` in `tale.js` draws it above the map from the data in `RealmView`.
- `SPIKES` are flat: everybody walks over them, and they are not a target. Orders for a line (`Order.Wall`) take `WALL` or `SPIKES`. `Structure.fitsInWall` tells which buildings close a wall.
- A `Rival` hunts a boss that is near its villagers if it has the army for it. Without this, the boss eats all villagers and the town stops.
- A trader (`Kind.isTrader`) repeats its way until the peace ends or its place is gone. `Caravans.gold` gives the gold of a trip. Who destroys a loaded trader gets the gold.
- `MapMaker` puts the sea in the middle, and each town must have a coast for a dock and a way by land to all others (`SeaTest`). If you change the sea, test more seeds.
- `Quests`, `Merchant` and `Daily` use `lord.luck()` for their chance, not the `random` of the realm. Thus they do not change the game of the others. Only a chest uses `random`.
- Only the player has the merchant, the gifts and the tasks. The rivals do not use them, so a change there does not change the rivals.
- `Realm.dawn(day)` starts a new real day, and `RealmGame` counts the days. A `Duty` counts in `lord.deeds` where it occurs. Put a new `Duty` at the end of its enum, and offer it only to a town that can do it.
- `Realm.rest(seconds)` gives the time without the player: a small part of the income for a maximum of 8 hours, missions and the rest of heroes at full speed, and no enemies. The engine has no clock, so `RealmGame` measures this time. Its tests give it a clock.
- An age or a craft needs no room, so it goes before a unit in the queue that waits for room.
- `Wardrobe` has the things of the heroes. A hero keeps the same part of the health when armour comes or goes, so clothes do not heal.
- `Persona` has the name and the picture of the player, and its own rules for them. `Lord.name()` gives the name, and it is "You" until the player chooses one. The page takes it from `me` in the state, because it can change during a game. A new game keeps both.
- A picture of the player is a name that `Pictures.paint` knows. The free ones are in `Persona.FACES`, and a hero or an animal gives its own picture.
- `Admin` fills the gems of the player. Only the option `--admin` of the start turns it on, and the page cannot ask for it: keep this rule when the game goes online.
- Diamonds are for Neon Rebellion, gems for this game. Both come only from the game. Do not add real money or a payment.
- Each game has its own `size` (`Realm.WORLD`, `Realm.SIZE`, `Realm.HUGE`, or `Realm.SMALL` in saves of the first version). All except a world grow during the game. Use `realm.size` in the logic, and do not keep it or a tile number for later. It must be a multiple of 8, because the page paints the ground in parts of 8 tiles.
- `Horizon` adds 80 tiles to the map, up to `LIMIT`. New land on the low side moves everything: `Realm.stretch` does this. If you add a class or a field with a place on the map, move it there. The page gets the new `land` and `shift` from `RealmView` and does the same in `stretch` of `main.js`.
- The page adds its `shift` to orders with a place (`move@80-0`), because the land can grow while an order is on its way. A new order with a place needs an entry in `PLACED` (`main.js`) and in `RealmGame.moved`.
- A new game is a world (`Realm.isWorld()`): 1,200 tiles on each side and 99 rivals. `World` has its rules: `homes` puts a town in each part of a grid and the player near the middle, `join` makes tracks and fords so that each town has a way by land to its neighbours, and `Country` gives the land. Only the 8 nearest rivals have the level that the player chose.
- Towns hear only about other towns that are near or that have a pact with them: ask `World.hears(realm, one, two)` before news, attacks and duels. The page gets only the towns that `World.knows`, but the points of all of them. What the player must find (chests, dungeons, enemies, bosses) comes from `World.spot`, in a distance of `World.AROUND` tiles.
- A town on a different map can go to the world (`canMove`, `Valley`). It takes its people, heroes, level and near buildings, and gets the price of the far ones back. `Storage.keepOldLand` keeps the old game in `realm-before-world.sav`.
- `Census` has the units and buildings of each owner, who is near a place, and the nodes that changed. Do not look at all of `realm.units` or `realm.sites` for one town. Change these maps only with `enlist`, `put` and `remove` of `Realm`.
- `Sight` keeps the tiles that a town knows and sees, in blocks of 32 x 32, and `Lookout` fills it. In a world the towns take turns, and a rival looks each 15 ticks. `Queue` has the open tiles of a search for a way. `Paths.isClosed` stops a long search for a place that is closed. Each search must ask it, also for soldiers and for the nearest place: one unit that searches the full map again and again makes a world 2 to 3 times slower.
- The speed to keep in a world: the start takes about 1 second, and one tick 3 ms at the start and about 12 ms after 37 minutes. Speed 4x needs less than 25 ms. The save has about 35 MB, so a world saves each 120 seconds and not each 30. The balance to keep: after 45 minutes not more than about 5 of the 99 rivals have fallen.
- The large map has 57,600 tiles and 12,000 nodes, and a map that has grown to its limit 1,440,000 tiles and 300,000 nodes. Do not look at all of them for each unit or each frame: use `Realm.nodeAt()`, `siteAt()` and, on the page, `nodesIn()`.
- The engine has no threads, no clock and no output. All chance comes from the seeded `random`. The same seed must give the same game. Do not iterate over a `HashMap`.
- Put numbers for the balance in `Structure`, `Kind`, `Pack`, `Boss`, `Growth`, `Age`, `Craft`, `Champion`, `Rarity`, `Level`, `Den`, `Chamber`, `Relic`, `Folk`, `Rank`, `Mission`, `Goods`, `Gift`, `Duty`, `Goal`, `Season`, `Weather`, `Beast`, `Pet`, `Egg`, `Trove`, `Medal`, `Omen`, `Choice`, `Perk`, `Power`, `Saga`, `Treat`, `Step` or at the top of `Sagas`, `Siege`, `Wards`, `Tales`, `Powers` or `Upgrades`, not in the logic.
- Everything in a `Realm` is saved with Java serialization in `realm.sav`, and saves of older versions must open (`RivalTest`, `WildsTest`, `HorizonTest`, `CouncilTest`, `ArenaTest` and `SeasonTest` have nine real ones). Give a new field a value in `Realm.readObject` or `Lord.update`. Do not change a `serialVersionUID`, and do not rename or remove a saved class or enum value.
- The page gets its data only from `RealmView`, and this shows only what the player can see. The page asks 10 times each second, so nodes and known land are in the answer only when they change. If you change a node, give it a new `revision`.
- The page sends `POST /api/<order>/<parts>/<units>`, and `RealmGame` makes an `Order` from it.
- Files of the page: `ground.js` (land), `buildings.js` (buildings, trees and stones), `figures.js` (people and animals), `champions.js` (clothes, hats and weapons of the heroes), `monsters.js` (toads, ogres, the cyclops, the one with a hundred eyes and the mud titan), `map.js` (camera, fog, what is below the mouse), `panel.js` (bars and orders), `scenes.js` (the pictures of the missions), `hall.js` (heroes, bag, chests and prizes), `roster.js` (the cards of all heroes, by rarity), `missions.js` (missions), `merchant.js` (merchant, gifts and tasks of the day), `council.js` (the other towns), `dungeon.js` (the rooms of a dungeon), `dens.js` (the list of the dungeons and relics), `arena.js` (duels and ranking), `sky.js` (weather, light of the red moon, and the signs for the season and the night), `stable.js` (eggs and companions), `museum.js` (map, collections and medals), `voices.js` (instruments), `sound.js` (mixer and short sounds), `music.js` (tunes, and which one plays), `tale.js` (dragon, tournament and plague), `levels.js` (levels of the buildings), `powers.js` (buttons and signs of the powers), `spells.js` (their pictures on the map), `powersounds.js` (their sounds), `wonders.js` (pictures, signs and sounds of the mythic powers), `saga.js` (the window of the saga), `sagaland.js` (the land behind its road), `main.js` (data, mouse and keys). A new file needs a line in `index.html` and its name in the list of `RealmGame`. The pictures and the sound are code: there are no image or sound files.
- `smallmap.js` has the small map and what the page learns about the land. It shows 150 tiles around the camera (`SPAN`), and never the complete map. The own town, bosses and events outside of it stand at its edge (`pin`). `persona.js` has the window for the name and the picture, and `Persona.badge(id)` gives the small picture of each town for the lists. `ranking.js` has the list of the towns: in a world the best 3, and 5 around the player.
- A click finds the pixel of the picture, not its tile. A new building or growth needs a picture in `Art`, and nothing else to be selected. The picture of a wall depends on its neighbours (`maskOf` in `map.js`). A new `Kind` needs clothes in `figures.js` (or a function in `MONSTERS` and a size in `BODIES`, if it is not a person), a new ship needs an entry in `RIGS` and `BODIES`, and a new `Champion` in `champions.js`. A new `Mission` needs a picture in `Scenes` (`scenes.js`). A new `Den` needs a picture in `GROWTHS` (`buildings.js`) and a room in `LOOKS` and `props` (`dungeon.js`), and a new `Relic` a sign with its name (`panel.js`).
- `Ground.turn` changes the season of the land. The painted parts stay until there is time for new ones, so a change never stops the page. A new growth or building must look right in all four seasons: `isWhite` in `buildings.js` puts snow on roofs, and `growth` gets the season for trees.
- A window over the map (`Hall`, `Missions`, `Stable` and others) must be in `Books` (`main.js`). `Books.close()` closes all of them. `LETTERS` has the letter that opens and closes a window. All letters are in use.
- The six powers of the mythic heroes are in `wonders.js`, all others in the files below.
- A new `Power` needs a sign with the name `p` and its name and an entry in `NOISE` (`powers.js`), an entry in `LIGHT` and in `AIR` or `GROUND` (`spells.js`), and a sound (`powersounds.js`).
- A shot that is not an arrow or a ball needs an entry in `BLASTS` (`map.js`).
- A shot of a building has the name of its structure as `by`, and a shot of a unit the name of its kind.
- A new `Beast` needs a function in `TAME` and a size in `BODIES` (`figures.js`). It has three stages. A new `Find` needs a sign with its name (`panel.js`).
- A new sound is a function in `SOUNDS` (`sound.js`). `Sound.play` is for the player, and `MapView.noise` for a place on the map: it is quieter far from the middle, and silent in a pause. A name that can repeat fast needs an entry in `GAPS`. A new shot needs an entry in `SHOTS` (`map.js`), if it is not an arrow.
- A tune in `music.js` is text: 8 bars for each part, one chord for each bar, and all bars of a tune have the same length. The strong beats must be notes of the chord. `Music.mood` tells what plays: peace, battle, boss, dungeon, arena or night. Write your own tunes.
- The music in peace has two styles: `LOFI` (the default) and `FOLK`. The player chooses in the menu. A tune with `style: "LOFI"` plays through `Voices.tape`, which must get its `end`. In a pause the music waits (`held`), and then the same tune goes on.
- A click or an order is one soft tap (`tap` in `sound.js`). The player hears it all the time, so keep it low and short.
- A sound without an end, such as the rain (`Sound.rain`), is a loop and not many short sounds. It must stop in a pause.
- You cannot hear the sound, so measure it: `Sound.mixer` and `Music.bar` also work with an `OfflineAudioContext`. The peak must stay below 0 dB, the music at about -26 dB on average, and blades above it.
- The buildings have five looks for the ten ages (`styleOf` in `buildings.js`). Look at a new building in all five.
- Blue shows the player, purple, yellow, teal and the colours in `CLOTHS` (`map.js`) the rivals, and red-brown the bandits. Do not use these colours of cloth for other things.
- `Steward` (in the tests) is a simple player that reaches the goals of the first ages. For all ages, add a `Rival` for the player to `realm.rivals`. Use them to test a change of the balance, and to make a large town for a look at the page.
- The balance to keep: easy rivals do not destroy a town that defends itself, the first attack comes after about 20 minutes or later, and hard rivals win more than normal ones.

## Rules of Neon Rebellion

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

- If you changed Hearth and Crown, play it in a browser at 1440x900 and 1024x768 with real clicks: gather, build, train, march and fight. A drag with the right button must not give an order.
- Run `mvn -B package`. The tests press random keys and send random commands, so a new page or command is partly covered, but add a test for its rule.
- If you changed a page of the console, look at it in plain mode. If you changed the browser page, look at it in a browser at 1440x900 and 1024x768, with both maps, in a match and in the living city.
- Do not build in `target` while a game runs from its jar: the game then breaks. Copy the repository to a different folder and build there.
- If you changed a number, a rule or a bot, run the simulation on all three levels and compare the wins of each style before and after. Known weakness: Warlord on normal wins about 1 of 14 matches with 4 bots, and Ghost on hard 1 of 7. Architect wins the most (4 to 5 of 10).
