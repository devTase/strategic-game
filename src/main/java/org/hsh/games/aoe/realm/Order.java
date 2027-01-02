package org.hsh.games.aoe.realm;

import java.util.List;

/** All that a player can do. {@code units} are the numbers of the units that get the order. */
public sealed interface Order {
    /** Takes a prize that waits for the player. */
    sealed interface Reward extends Order {
    }

    /** What the player does with the Crown Pass. */
    sealed interface Premium extends Reward {
    }

    /** What the player does with the event of the week. */
    sealed interface Fete extends Reward permits FairOrder {
    }

    /** Something with the soldiers who live in the castle. */
    sealed interface Castle extends Order permits CastleOrder {
    }

    /** Changes who is in a squad. */
    sealed interface Muster extends Order {
        int squad();
    }

    /** The number of one kind in a squad. */
    record Enlist(int squad, Kind kind, int count) implements Muster {
    }

    /** Puts a hero in a squad, or takes the hero out. */
    record Appoint(int squad, Champion hero, boolean isIn) implements Muster {
    }

    /** Builds the best squad with this number of soldiers from who is there. */
    record PickBest(int squad, int size) implements Muster {
    }

    /** Something with the things and the parts in the inventory, or with the heroes in the hall. */
    sealed interface Outfit extends Order {
    }

    /** What the town on the throne of the black tower takes from it. */
    sealed interface Reign extends Reward {
    }

    /** Something that the group in the dungeon does. */
    sealed interface Descent extends Order {
    }

    /** Something that a building does for the player at once. */
    sealed interface Service extends Order {
    }

    /** Something that a ship does with people. */
    sealed interface Voyage extends Order {
    }

    /** Something that trade carts do without more orders. */
    sealed interface Peddle extends Order {
    }

    /** What the player does with the clan of his town. */
    sealed interface Union extends Order permits ClanOrder {
    }

    /** What the player does with ornaments and clothes. */
    sealed interface Adorn extends Order permits DecorOrder {
    }

    /** Something in the unknown sea. */
    sealed interface Sail extends Order permits SeaOrder {
    }

    /** Something for the university. */
    sealed interface Study extends Order {
    }

    /** What the player does with his battalions for the great battles. */
    sealed interface Campaign extends Order {
    }

    /** An order on the field of a great battle. {@code corps} are the numbers of the battalions there. */
    sealed interface Command extends Campaign {
    }

    /** A decision about a town that the player broke or rules. */
    sealed interface Rule extends Campaign {
    }

    /** The player rules this broken town. */
    record Conquer(int town) implements Rule {
    }

    /** Takes the loot of a broken town and leaves it. */
    record Plunder(int town) implements Rule {
    }

    /** Sets a ruled town free. */
    record Release(int town) implements Rule {
    }

    /** Sends a hero to govern a ruled town. {@code hero} is null to call the hero back. */
    record Govern(int town, Champion hero) implements Rule {
    }

    /** The answer to an attack on a ruled town: a great battle, or the hero and the guard fight alone. */
    record Defend(boolean isBattle) implements Rule {
    }

    /** Something that the player asks the {@link Lurker} to do. */
    sealed interface Lurk extends Order {
    }

    /** Sends the lurker out to explore, or calls him home. */
    record CallLurker(boolean isOut) implements Lurk {
    }

    /** The lurker goes to a place and explores from there. */
    record SendLurker(double x, double y) implements Lurk {
    }

    record Move(List<Integer> units, double x, double y) implements Order {
    }

    /** Soldiers and heroes go into an own galleon. */
    record Board(List<Integer> units, int ship) implements Voyage {
    }

    /** Ships bring all their people to the coast that is nearest to a place. */
    record Land(List<Integer> ships, double x, double y) implements Voyage {
    }

    /** These people of a ship go out at the coast that is nearest to it. Without people, all of them. */
    record Unload(int ship, List<Integer> people) implements Voyage {
    }

    /** As {@link Move}, but the units fight each enemy on the way. */
    record March(List<Integer> units, double x, double y) implements Order {
    }

    /** {@code target} is a node or an own farm. */
    record Gather(List<Integer> units, int target) implements Order {
    }

    /** Puts a new building on the map and sends the villagers there. */
    record Build(List<Integer> units, Structure structure, int x, int y) implements Order {
    }

    /** A line of pieces of a wall, or of spikes, between two tiles, both included. What stands there already becomes a part of the wall. */
    record Wall(List<Integer> units, int fromX, int fromY, int toX, int toY, Structure piece) implements Order {
        Wall(List<Integer> units, int fromX, int fromY, int toX, int toY) {
            this(units, fromX, fromY, toX, toY, Structure.WALL);
        }
    }

    /** An egg that is not ready costs gems. */
    record Hatch(int egg) implements Order {
    }

    /** Gives an animal to a hero. {@code hero} is null if it stays in the stable. */
    record Follow(Beast beast, Champion hero) implements Order {
    }

    /** Starts the hunt for the treasure of a complete map. */
    record ReadMap() implements Order {
    }

    /** Takes the gems for the next level of a medal. */
    record TakeMedal(Medal medal) implements Reward {
    }

    /** Raises the ring of light around the town, or gives it more time. */
    record RaiseWard() implements Order {
    }

    /** The hero uses the {@link Power}. */
    record UsePower(Champion hero) implements Order {
    }

    /** The answer to the dragon, the tournament or the plague. {@code hero} rides in the tournament, and is null for all others. */
    record Decide(Choice choice, Champion hero) implements Order {
    }

    /** Sends villagers to a building that is not complete. */
    record Help(List<Integer> units, int site) implements Order {
    }

    /** {@code target} is a unit or a building. A deer is a target too. */
    record Attack(List<Integer> units, int target) implements Order {
    }

    /** Villagers bring what they carry to this building. */
    record Deliver(List<Integer> units, int site) implements Order {
    }

    record Stop(List<Integer> units) implements Order {
    }

    record Train(int site, Kind kind) implements Order {
    }

    record Advance(int site) implements Order {
    }

    /** The next level for each of these buildings, as long as the town can pay. */
    record Improve(List<Integer> sites) implements Order {
    }

    /** Takes one item out of the queue of a building and gives its price back. */
    record Cancel(int site, int index) implements Order {
    }

    /** {@code node} is 0 for a normal place. */
    record Rally(int site, double x, double y, int node) implements Order {
    }

    /** Removes an own unit or building. A building that is not complete gives its price back. */
    record Remove(int id) implements Order {
    }

    /** The next level of a craft in the blacksmith. */
    record Research(int site, Craft craft) implements Order {
    }

    /** 100 pieces for gold, or gold for 100 pieces, on the market. */
    record Trade(Stuff stuff, boolean isSale) implements Order {
    }

    /** Buys a chest in the hall of heroes: a normal one for gold, or a royal one for gems. */
    record OpenChest(boolean isRoyal) implements Order {
    }

    /** Calls a hero from the hall to the map. */
    record Summon(Champion hero) implements Order {
    }

    /** Gives a thing from the bag to a hero. What the hero had there goes back to the bag. */
    record Equip(Champion hero, int gear) implements Outfit {
    }

    /** Gives a hero all things from the inventory that are better. {@code hero} is null for all heroes, the rarest and strongest first. */
    record EquipBest(Champion hero) implements Outfit {
    }

    record SellMany(List<Integer> gears) implements Outfit {
    }

    /** {@code part} is null for all materials. */
    record SellParts(Part part) implements Outfit {
    }

    /** Makes a new thing from materials. */
    record Forge(Slot slot, Rarity rarity) implements Outfit {
    }

    /** Makes one better thing from some of the same category. */
    record Fuse(List<Integer> gears) implements Outfit {
    }

    /** Gives a thing new traits. */
    record Reforge(int gear) implements Outfit {
    }

    /** Makes one hero of the next category from some of the same category. */
    record Recycle(List<Champion> heroes) implements Outfit {
    }

    /** The name and the picture of the player. */
    record Introduce(String name, String face) implements Order {
    }

    /** Puts a thing of a hero in the bag. */
    record TakeOff(Champion hero, Slot slot) implements Outfit {
    }

    record SellGear(int gear) implements Outfit {
    }

    /** These units are the squad with this number from now on. Without units the squad is empty. */
    record Form(int squad, List<Integer> units) implements Order {
    }

    /** A duel in the arena. {@code squad} is 0 for a duel of two heroes, and {@code hero} is null for a duel of squads. */
    record Challenge(int lord, int squad, Champion hero) implements Order {
    }

    /** The hero in the arena lifts the weapon for a great blow. */
    record GreatBlow() implements Order {
    }

    /** The people in the arena lift their shields for a moment. */
    record LiftShield() implements Order {
    }

    /** Ends the visit in the arena. During a fight the other town wins. */
    record LeaveArena() implements Order {
    }

    /** Asks a town at peace for help against a boss. */
    record CallToArms(int lord, int boss) implements Order {
    }

    /** The answer to such a call. {@code reason} tells why not. */
    record AnswerCall(int lord, boolean isYes, String reason) implements Order {
    }

    /** Trains who is missing in a squad. */
    record Refill(int squad) implements Order {
    }

    /** Sends a squad with a hero on a mission of the board. */
    record Send(int squad, int offer) implements Order {
    }

    /** Buys one of the wares of the merchant. */
    record Buy(int ware) implements Order {
    }

    /** Pays gems for new wares. */
    record Renew() implements Order {
    }

    record TakeGift() implements Reward {
    }

    /** Starts the Crown Pass, or renews it in its last days. */
    record BuyPass() implements Premium {
    }

    /** Buys one pack in the shop. */
    record BuyParcel(Parcel parcel) implements Reward {
    }

    /** Buys an amount of one resource in the shop. */
    record BuyLoad(Stuff stuff, Load load) implements Reward {
    }

    /** Takes the gems of the days with the pass. */
    record TakePassGems() implements Premium {
    }

    /** The town raises its cheapest building itself, or stops to do it. */
    record AutoRaise(boolean isOn) implements Premium {
    }

    /** The player heard what somebody of the story said, or did not want to. The first one is 1. */
    record Listen(int talk) implements Reward {
    }

    /** Takes the gems for a task of the day that is complete. The first one is 0. */
    record Claim(int errand) implements Reward {
    }

    /** Takes the prize of a step of the saga. The first one is 1, and the one after the last is the next chest behind the end of the road. */
    record TakeStep(int step) implements Reward {
    }

    /** Soldiers on foot go up on a tower and guard it. */
    record Enter(List<Integer> units, int site) implements Order {
    }

    /** A guard comes down from a tower. {@code unit} is 0 for all of them. */
    record Leave(int site, int unit) implements Order {
    }

    /** Carts or merchant ships trade with a market, a town center or a dock of a town at peace. */
    record Route(List<Integer> units, int site) implements Order {
    }

    /** Carts look for deals on the map, again and again. {@code deal} is the one that the nearest cart takes first, or 0. */
    record Seek(List<Integer> units, int deal) implements Peddle {
    }

    /** Soldiers follow an own unit and fight everybody who comes near. */
    record Escort(List<Integer> units, int unit) implements Order {
    }

    /** {@code price} is what the other town pays if it says yes. */
    record Propose(int lord, Wish wish, Price price) implements Order {
    }

    /** The answer to the open proposal of another town. */
    record Answer(int lord, boolean isYes) implements Order {
    }

    /** Ends a truce or an alliance after one more minute. */
    record EndPeace(int lord) implements Order {
    }

    /** A gift of 100 pieces for another town. */
    record Give(int lord, Stuff stuff) implements Order {
    }

    /** Sends heroes and their soldiers into a dungeon. {@code node} is its entrance. */
    record Explore(List<Integer> units, int node) implements Order {
    }

    /** The group in the dungeon goes through one of its doors. The first one is 0. */
    record OpenDoor(int door) implements Descent {
    }

    /** The group in the dungeon gets healthier and hits two times as fast for some seconds. */
    record WarCry() implements Descent {
    }

    /** Time in dungeons goes 1, 2 or 4 times as fast as on the map. */
    record Hurry(int pace) implements Descent {
    }

    /** The group comes out of the dungeon with what it has. */
    record ClimbOut() implements Descent {
    }

    /** A soldier from the tavern, for gold. */
    record Hire(int site, Kind kind) implements Service {
    }

    /** The beacon calls all soldiers without work. */
    record CallGuards(int site) implements Service {
    }

    /** Starts the next step of a research. */
    record StartStudy(org.hsh.games.aoe.realm.Research research) implements Study {
    }

    /** Stops the research that goes on. The town gets the price back. */
    record StopStudy() implements Study {
    }

    /** The university chooses its next research itself, or not. */
    record AutoStudy(boolean isOn) implements Study {
    }

    /** The holder of the throne takes one of the powers of the tower. */
    record ChooseBoon(Boon boon) implements Reign {
    }

    record UseBoon() implements Reign {
    }

    /** Ends the mission of a squad without a prize. */
    record Recall(int squad) implements Order {
    }

    /** A new battalion of this kind. */
    record Raise(Arm arm) implements Campaign {
    }

    /** Pays for the soldiers that are missing in a battalion, or with 0 in all of them. */
    record Fill(int battalion) implements Campaign {
    }

    /** Sends the soldiers of a battalion home, so there is room for a new one. */
    record Disband(int battalion) implements Campaign {
    }

    /** {@code hero} is null for no leader. */
    record Lead(int battalion, Champion hero) implements Campaign {
    }

    /** A war against a town, or with -1 against the great enemy from the wild. */
    record Declare(int foe, Odds odds) implements Campaign {
    }

    /** Leaves the field. During a fight it is a retreat. */
    record Withdraw() implements Campaign {
    }

    /** Puts a battalion at a place of the field before the battle begins. */
    record Deploy(int corps, double x, double y) implements Command {
    }

    record Begin() implements Command {
    }

    /** Time in the battle stands still, or goes 1, 2 or 4 times as fast as on the map. */
    record Tempo(int pace) implements Command {
    }

    record Drive(List<Integer> corps, double x, double y) implements Command {
    }

    record Storm(List<Integer> corps, int target) implements Command {
    }

    /** The battalions hold this place, or decide themselves again. */
    record Stance(List<Integer> corps, Will will) implements Command {
    }

    record Array(List<Integer> corps, Formation formation) implements Command {
    }

    /** The hero of a battalion uses his {@link Feat}. */
    record Inspire(int corps) implements Command {
    }
}
