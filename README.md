# Hearth and Crown

A medieval strategy game for the browser, in the style of the classic games of this type. You start with a town center, four villagers and a scout. Gather food, wood, gold and stone, build a town, train an army, lead heroes and go through ten ages. 99 other towns in the same world do the same.

The name is not final.

## Play

You need Java 21 or later and Maven.

```bash
./play
```

On Windows:

```bash
mvn -DskipTests clean package
java -jar target/neon-rebellion.jar
```

The game opens in your browser and works only on your computer. The card at the top left shows the next goal.

| Control | Result |
|---|---|
| Click | Selects. Drag for a group, two clicks for all of the same type |
| Right click | Order: walk, gather, build, attack. For a building: where new units go |
| Drag with the right button, arrow keys, two fingers | Move the map |
| Wheel, pinch, `+` and `-` | Zoom |
| `X`, then click | March: the soldiers fight every enemy on the way |
| Right click on a watch tower | The selected soldiers on foot guard it |
| Right click on the market, the town center or the dock of a friend | The selected carts or merchant ships trade there, again and again |
| Right click on a camp with goods | The nearest of the selected carts goes there first, and all of them look for deals |
| Right click on your own cart or merchant ship | The selected soldiers or warships go with it and protect it |
| Right click on the entrance of a dungeon | The selected heroes and soldiers go in |
| Right click on fish | The selected fishing boats bring it to the dock |
| Right click on your own galleon | The selected soldiers and heroes go on board, up to 100 |
| Right click on land with a loaded galleon | It sails to the nearest coast, and everybody goes on land |
| Wall, then drag from one point to another | Build a line of wall. The ends hold on to towers and other walls. Two clicks do the same |
| Spikes, then drag | Put a line of spikes in the way of your enemies |
| Town, Heroes, War or World at the bottom left | All windows and lists. A red number is what waits for you |
| World, then Ranking, then a click on a town | Show this town |
| `Q` to `B` | The orders on the card at the bottom |
| `Escape` | Close the last thing that is open, then end the selection, then the menu |
| Click on your picture at the top left | Change your name and your picture |
| `H` | Town center |
| `Y` | Heroes, what they wear, and the chests |
| `Control` + `1` to `4` | The selected soldiers and heroes are now this squad |
| `1` to `4` | Select the squad. Press again to see its place |
| `M` | Missions |
| `M`, then Chart, or the button of the dock | The chart of the unknown sea |
| `1`, `2`, `3` in a fight at sea | Fire, brace, turn |
| `N` | The other towns: truces, alliances, gifts, tributes and your clan |
| `1`, `2` | In the fight with the boss of the clan: the great blow and the shields |
| `U` | The dungeons and your relics |
| `L` | The companions: eggs and animals |
| `I` | The museum: the treasure map, the collections and the medals |
| `J` | The arena. In a duel, `1` is the great blow and `2` is the shield |
| In a great battle | `1` to `5` choose a battalion, `A` all, right click go or attack, `Q` `W` `E` line, wedge and shield wall, `H` hold, `F` let them decide, `R` powers of the heroes, `P` pause, mouse wheel zoom |
| `K` | Sound and music off or on. The menu has a volume for each |
| `O` | The merchant, the gift and the tasks of the day |
| `.` | Next villager without work |
| `P` | Pause |

On a phone or a tablet:

| Finger | Result |
|---|---|
| One finger that moves | Move the map |
| Tap | Select. With your people selected: walk, gather or attack |
| Hold still | The same as a right click, for example a tower to guard or a building to repair |
| Hold, then move | Select a group |
| Two fingers | Zoom |
| Hold an order | Show its price |

The game opens in Portuguese. To play in English, open the menu and click English. The browser remembers your choice.

The game saves automatically in `~/.neon-rebellion/realm.sav`. When you close the page, the town continues slowly: your villagers bring some resources for a maximum of 8 hours, squads continue their missions, and nobody attacks you. A town from the first version opens again in its small valley. For each town on a smaller map, the game offers to move it to the world with 100 towns. Your people, heroes, buildings and resources come with you, and the rivals of the old map stay there. You can also do this later with Menu, Move to the world. The old game stays in `realm-before-world.sav`. A town from before the sea opens too, but only new land can bring a sea there.

## Features

- A world with 99 other towns, as on a server. You meet your neighbours first, and all towns build and fight, also far from you. You can also choose a smaller map with 0 to 3 rivals
- Rival towns on three levels. They gather, build, explore, attack and defend with the same prices and rules as you, and they also fight each other
- Rivals build a wall with gates around their town, close its holes and repair it. Bring rams, catapults or cannons: arrows do almost nothing to a wall
- A town without a town center falls. The town center is the strongest building of a young town, so you have some minutes to defend or repair it. You win when all rivals have fallen
- Truces, alliances, gifts and tributes. You can buy peace or sell it. Each town remembers what you do: gifts and trade bring trust, and a broken word loses it in all towns
- Trade carts that go over the map by themselves, look for deals and bring food, wood, stone and gold home. Camps with goods come and go. A longer way brings more, and so does a camp near enemies
- A giant black tower in the middle of the world, in an abandoned village full of demons. Defeat Old Gnash and hold the tower for 20 seconds to take its throne: you get more strength, work and gold for as long as you hold it, gems and chests, and one of three powers. Other towns want it too
- A lurker who lives in your town center. Send him out from there, and he uncovers the land by himself, tells you what he sees and sometimes brings something home. Right-click to send him to a place. He runs from enemies, and if they catch him he needs 3 minutes
- Great battles from town level 19: raise battalions of foot, spears, archers, riders and machines, up to 20,000 soldiers in each one. Choose a hero to lead them, march against a rival or a great enemy from the wild, and command them on a battlefield with hills, woods and rivers. A win brings loot, gems, chests and a rank from Captain to Legend. A defeat costs only soldiers
- An ally opens its gates, shows you what it sees, and does not attack you. You win together with your ally
- Trade carts and merchant ships that bring gold from the towns of your friends. A longer way brings more. Bandits, pirates and enemies rob them, and you can do the same to others
- A sea in the middle of the land, with fish, docks, fishing boats, merchant ships, war galleys, galleons and pirates. The rival towns use it too
- Galleons that carry up to 100 soldiers and heroes over the sea. If one sinks, half of the soldiers swim to the coast and the heroes rest in the hall
- Two sizes of land, large and huge, with forests, lakes, a river with fords, deer, bandit camps and treasure chests. Each new game makes a different one
- Dungeons on the map: an old mine, a crypt, a nest of spiders, a sunken temple and the vault of a dragon. A hero and up to 11 others go from room to room. You choose the doors: monsters, treasure, traps, healing water or something unknown. Time in there goes 1, 2 or 4 times as fast, as you like. At the end is a boss with a relic, and a relic makes your town better for the whole game
- Six peoples: Hearthlanders, Northmen, Lion Knights, Forest Folk, Mountain Folk and Sand Riders. Each one has a bonus, a building and a soldier that no other people has. The rivals have different peoples
- A smaller map grows when your people come near its edge, up to 25 times its area. The new land has snow, dry plains, rivers, camps and chests
- Land that you do not know is dark, and you see units only near your own. The nearest towns are on your map from the start, but not their armies
- A small map of the land around the place that you look at. Drag on it to travel. Your town and the bosses stay at its edge
- Your own name and picture, in the lists and above your town. Each hero and each animal that you find gives you one more picture
- A list of the towns with their place, points and level: the best three, and the ones around you
- 12 types of enemies that appear on the whole map during the game: wolves, boars, bears, bandits, skeletons, giant spiders, trolls, giant toads, ogres and the cyclops. They become stronger with the ages, bring gold, and never appear in the heart of a town
- Four seasons in a year of 18 minutes. The land, the trees and the roofs change, and there is rain, snow and storms. Farms bring more in the autumn and nothing in the winter, so fill your stores. In the winter the rivers freeze, and everybody can walk over the ice
- A festival in each season, with a task for the town and a prize
- Eggs from bosses, dungeons and chests. They hatch in your stable into one of 20 companions, in four categories: from a wolf, a raven or a badger to a unicorn, a phoenix, a dragon and the Grumbler with its great burp. Each one helps in its own way, follows a hero, fights, gets levels and grows up two times. A hurt animal rests and comes back
- Treasure maps in three pieces. A hero follows three clues and digs at the X, but somebody guards the treasure
- A museum for 12 old things in four collections. A complete collection makes your town better for the whole game. 12 medals in bronze, silver and gold bring gems
- A university with 57 researches in four branches: war, farming, economy and discovery. Each step makes one thing better for the whole game, and the last research of each branch is the largest. The research goes on while you are away
- Nights of the red moon. Hordes attack in waves, more each time, and the Red Reaver leads the last one. The prize grows with the waves that you hold. Spikes, cauldrons with hot oil and ballista towers help you
- A ring of light around your town (button at the top, or the key `0`). For 10 minutes no enemy can come in or hurt somebody there. It is free again 10 minutes after its end, or costs gems before that. It breaks if you attack a town.
- Levels for each building, up to 32. Each level makes the building stronger and gives more: faster work, faster training, more people in a house, better arrows or more from trade. The level of your town center is the level of your town, and each age opens new levels
- A list at the right side shows all your buildings and their levels. One click raises a building, one button raises all that you can pay, and you can fold the list away
- A small town is safe: until level 10 no enemy can attack it. If you attack a town, you lose this protection for 10 minutes
- Three events with a decision for you. A dragon wants to burn your fields: pay, hide or shoot it down. The king invites a hero to a tournament with three knights, and you choose after each one if you ride again. A plague comes to the town: buy medicine, send the sick to bed or work on
- An arena for duels of heroes and squads against the other towns. Time your great blow, and lift the shield against theirs. Nobody dies there. Points bring you from Novice to Legend, and each new rank and each third win in a row brings a prize
- Music that follows the game: lofi or medieval tunes for the village (you choose in the menu), drums for a battle, and its own music for bosses, dungeons and the arena. More instruments join in later ages. All sound is made by the page
- 4 world bosses that wake up for 12 minutes and need more than one normal army. Ask a town at peace for help. Its army waits near the boss for your attack, and the loot is shared by the damage of each town
- 8 bosses, from a great bear to a dragon. Some are very ugly: a toad with mushrooms on its back, the king of the ogres and a monster with a hundred eyes. Everybody hears where they live. Who defeats one gets resources, gems and a chest
- Walls and gates that you drag from tower to tower. Your people walk through a gate, and enemies must break the wall
- Five materials for walls, gates and towers: wood, timber, stone, brick and marble. A new age improves all that you have
- Watch towers with up to three guards. A tower shoots at every enemy in its circle, but only when a guard is on it. Archers hit harder, and more guards shoot faster
- Villagers repair buildings, and soldiers go back to their place after a fight
- 10 ages, from the Dark Age to the Golden Age. Each one gives new buildings, new soldiers or more power, and the town gets a new look five times
- 50 heroes to collect, in five rarities. They get levels in fights and stars from cards, each one has a talent, and a hero who falls comes back
- Six mythic heroes, who are very hard to get: about one royal chest in 120 has one, and 30 runes call one. Titans and dungeons leave runes
- One power for each hero, on the round button beside the picture of the hero: a storm, a rain of arrows, ice that stops everybody, an earthquake against walls, a shield wall, a prayer and six more. Each mythic hero has a power that nobody else has, such as a falling star or the fire of a dragon. The button shines when it is a good moment. The heroes of the other towns have powers too
- A weapon, armour, boots and a charm for each hero, from chests, dungeons, the merchant and your own smith. Rare things have buffs, also against animals, the dead, giants, bandits, bosses or other towns. One click gives a hero, or all heroes, the best things. Gold and gems come only from the game
- An inventory with your things, materials and treasures. Enemies, bosses, dungeons and missions leave materials. With them you make things and change their buffs, and four things of one category become a better one
- Heroes that you do not need: recycle some of one category into one of the next
- 4 squads. A hero makes the soldiers of its squad stronger, they walk together, and one click trains the soldiers that are missing
- A window for the squads: choose the heroes and the number of soldiers of each kind, or let the game build the best squad. Free soldiers join at once, and one click trains the others
- 9 missions for squads with a hero. They take 3 minutes, 12 minutes or 3 hours, and bring resources, gems, experience and chests
- A merchant with six wares that change after 12 minutes: resources, things and cards for heroes, chests, a feast for the villagers and drums for the soldiers. Two of the wares are always on sale
- Sagas: a road with 30 prizes, for 28 days. What you do brings fame, and fame opens the next prize. A hero or an animal waits in the middle, and a legendary one at the end: a dragon, Sir Cedric or Queen Maerwyn. You get all prizes that you reached, also if you forget to take them, and then the next saga begins. Everything is free
- A story in eight chapters, The Last Flame. Somebody steals the fire from all hearths, and only yours still burns. Old Oona, the apprentice Snip and Dame Hesper Rook go with you: free a prisoner, light beacons, hold a toll house, follow a trail of wax and find a cat that does not want to be found. A boss waits at the end of each chapter, and two heroes and a hearth cat come only from here. Click on the mission at the top to see its place, and open the tab "Story" in the window of the saga to read all dialogues again
- Conquer towns: a win in a great battle takes resistance from a town, more for a harder one. A town without resistance gives up, and you choose: rule it, or take a large loot one time. A ruled town keeps its people, has peace with you, shows you what it sees and sends food, wood, gold and stone all the time. You can rule 1 town from town level 19 and 6 at level 32. Send a hero to govern it: it sends more and stays calm. A town without a hero rebels after some time, and others attack your towns. You have 5 minutes to answer: defend it in a great battle, or let the hero and the guard fight alone with the chance that you see
- A clan with other towns, from level 5. Join one near you, or make your own with a name and a banner. Its towns have peace with you and help you. Together you fight an enormous boss with health for some days: you attack it three times each day, and the others also attack while you are away. Lift the shields at the correct moment, and then hit. Each town gets a prize for its part
- Events of the week: From town level 3, a new event begins each 7 days: a feast, a walk past the last milestone, a work of masons, a hunt for the white stag, a market of lanterns and a tournament. Each one asks for different work and gives prizes in six steps. The last step gives a frame for your picture and an ornament for your town
- Toys on the map: Each event has its own small game near your town: pull a stubborn turnip, turn a crooked signpost, drop a swinging stone, follow silver tracks, find the ring below the cups, or hit the straw knight beside his shield
- The table of the week: You play against 20 other towns for points. At the end, your place gives gems and a chest
- The event is a tab in the window of the saga. You choose the frame in your profile (click your name)
- Ornaments for your town: draw roads, hedges and paths with the mouse, and place fountains, statues, flower beds, trees, lamps and flags. They change with the seasons and the ages: the fountain freezes in the winter, the lamps shine in the red night, and a cat sleeps on the bench. They cost little and stop nobody. Choose a villager and go one page back in the menu to build (X)
- The beauty of your town has six levels, from Tidy Hamlet to Jewel of the Land. Each one brings gems and clothes. Rare ornaments come only for deeds: a titan leaves its footprint, and five chests bring a cairn with a key
- Clothes for your heroes: eight colours and eight sets, from the Harvest Dress to the Moonlit Masque. Hold the mouse over one in the window of a hero, and you see the hero in it before you put it on
- The unknown sea: from the Age of Castles, send a squad away from your dock with your own galleon or a borrowed ship. You uncover an old chart point by point: eight kinds of islands, strange events with two answers, things that float, and six monsters with their own attack. In a fight you fire, brace or turn at the correct moment. Four peoples trade with you and become your friends
- Colonies on islands that you explored. Each one sends goods, has a special good for the full town and gets four buildings with five levels. Nobody can attack a colony, but a storm can stop its work for some minutes
- A gift for each day that you play. After seven days the gifts start again, and a missed day loses nothing
- Three tasks each day for gems, and a chest for all three
- 40 buildings, from the house to the castle and the monument. Six of them belong to one people each
- Nine buildings with one special task each: a well that mends houses, a granary for the winter, a tavern with soldiers for gold, a lighthouse, an infirmary, a training yard for heroes, a beacon that warns you and calls your soldiers, a garden for animals and a treasury that makes gold
- 21 types of people, machines and ships, from the villager to the royal knight and the galleon, and one more for each people
- A blacksmith with 6 crafts, and a market where prices move
- 36 goals, from the first berries to the last rival

## Neon Rebellion

The game that was here before. Its best parts (heroes, squads, missions) are now in the medieval game too.

A cyberpunk strategy game for the browser and the console. You lead a crew against rival bosses that the computer plays. They build, trade, spy, raid and make alliances with the same rules as you.

There are two ways to play:

- **Living city** (browser): one city without an end, for some minutes at a time. You collect heroes, dress them and send out squads. The city follows the real clock and continues while the game is closed.
- **Quick match** (browser and console): a race of 30 to 90 minutes, or without a time limit, against 1 to 5 rivals.

### Play

You need Java 21 or later and Maven.

```bash
./play --web
```

The game opens in your browser and works only on your computer.

- **Living city:** choose a name and an origin and press Begin. The card on the map shows the next goal. `1` to `8` open the panels, and `M` changes the map.
- **Quick match:** choose your match and press Start: the tips on the map show the first steps. `1` to `9` open the panels, `P` pauses, `+` and `-` change the speed, and `M` changes the map. The match waits when you close the page.

Click on a district or a base to attack it.

To play in a terminal of 80x24 or more:

```bash
./play --console
```

On Windows, use the same options:

```bash
mvn -DskipTests clean package
java -jar target/neon-rebellion.jar --web
```

In the terminal, move with the arrow keys, confirm with Enter, and change the page with the number keys and `O`. `Y` and `N` answer a question. The bottom line shows the keys of each page, and `?` opens the help. Time runs on its own: `P` pauses it, and `+` and `-` change the speed.

The game saves the match (`match.sav`) and the living city (`city.sav`) automatically in `~/.neon-rebellion`. The browser and the console use the same match, so do not open both at the same time. A new version of the game opens the saves of older versions.

### Living city

- 16 heroes in three rarities, with levels, stars, a talent and four pieces of equipment each
- One city hero that makes a part of your city better
- Up to 4 squads for districts, rivals, the boss and expeditions of 1, 4 or 8 hours
- Missions without end, and spoils that grow for 12 hours
- A bag with caches, equipment and boosters
- A shop with offers that change. You get diamonds only from the game: there is no real money
- Goals for each day, a story with 33 goals, gifts, and seasons of 14 days with a ranking
- A boss that all players fight together
- A plan that the city builds alone
- Five rivals that come and go, sleep at night, chat and offer trades. They are bots: the game has no network play
- A new city after phase 9, with a star that makes you stronger for ever

### Win a quick match

- **Ascension:** be the first to reach phase 9, Exo-Reality.
- **Domination:** hold 7 of the 12 city districts for 4 minutes.
- **Score:** have the best score when a Blitz (30 minutes) or Standard (90 minutes) match ends. An Endless match has no time limit.

### Features of both

- 9 tech phases, 16 buildings, 7 resources and 6 skills
- Operatives with orders that repeat until you change them
- 6 unit types, raids on rivals and a city with 12 districts that you can fortify
- 5 programs: active powers such as an EMP or an overclock
- 5 megaprojects: only one player can own each of them
- Dilemmas: questions with a price and a risk
- Corporate strikes against one base at a time
- 5 origins, each with its own advantage
- Contracts with a time limit and a reward
- Spies, and sabotage that opens the defence of a rival
- Bounties: pay for the next raid on an enemy
- A black market with prices that move with each trade
- Cells: alliances with a shared vault, better income and help in defence
- Truces between two players
- 5 game modes: classic, war zone, gold rush, chaos and hunted
- Random events, 21 achievements and a daily drop with a streak
- A career with levels, titles and records over all matches
- Two maps of the city in the browser, and one in a console window of 118 columns or more

### Rivals

| Style | Plan |
|---|---|
| Warlord | Large army, raids often |
| Broker | Trades all day, likes alliances |
| Ghost | Spies and sabotage first, then the attack |
| Architect | Runs for the last tech phase |

The level (easy, normal, hard) changes how fast and how well they decide. They never get free resources, and they do not see your army without a spy.

## Development

`mvn package` builds the game and runs the tests. [AGENTS.md](AGENTS.md) has the structure and the rules of the code, for people and for AI agents.

`deploy/homelab.sh` installs the game in the homelab, or one version of it with `deploy/homelab.sh <commit>`. It reads the addresses from `~/.config/hearth/homelab.env` (`deploy/homelab.env.example` shows how). Phones and computers in the home network then play at port 30777 of it, all in the same town. The town stays when you install a different version. There is no login, so do not open this port to the internet.

## License

MIT
