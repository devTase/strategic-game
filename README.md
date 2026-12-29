# Neon Rebellion

A cyberpunk strategy game for the console. You lead a crew against 2 to 5 rival bosses that the computer plays. They build, trade, spy, raid and make alliances with the same rules as you.

## Play

You need Java 21 or later and Maven, and a terminal of 80x24 or more.

```bash
./play
```

On Windows:

```bash
mvn -DskipTests clean package
java -jar target/neon-rebellion.jar
```

Move with the arrow keys, confirm with Enter, and change the page with the number keys and `O`. `Y` and `N` answer a question. The bottom line shows the keys of each page, and `?` opens the help. Time runs on its own: `P` pauses it, and `+` and `-` change the speed.

The game saves the match automatically in `~/.neon-rebellion`. A new version of the game opens the saves of older versions.

## See the city in the browser

```bash
./play --web
```

This is the first screen of the browser version: the city with the resources of one player. It has two maps: Tactical shows the city from above, and Skyline shows it from the front. Change the map with the buttons at the top right, or with the `M` key. Bots play the match, and it does not touch your saved match. The page works only on your computer. To play, use the console.

## Win

- **Ascension:** be the first to reach phase 9, Exo-Reality.
- **Domination:** hold 7 of the 12 city districts for 4 minutes.
- **Score:** have the best score when a Blitz (30 minutes) or Standard (90 minutes) match ends. An Endless match has no time limit.

## Features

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
- A city map in a window of 118 columns or more

## Rivals

| Style | Plan |
|---|---|
| Warlord | Large army, raids often |
| Broker | Trades all day, likes alliances |
| Ghost | Spies and sabotage first, then the attack |
| Architect | Runs for the last tech phase |

The level (easy, normal, hard) changes how fast and how well they decide. They never get free resources, and they do not see your army without a spy.

## Development

`mvn package` builds the game and runs the tests. [AGENTS.md](AGENTS.md) has the structure and the rules of the code, for people and for AI agents.

## License

MIT
