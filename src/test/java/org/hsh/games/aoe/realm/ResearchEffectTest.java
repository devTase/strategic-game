package org.hsh.games.aoe.realm;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Each research must change the number that its text names. A new research does not compile here without a measurement. */
class ResearchEffectTest {
    private static final int P = Realm.PLAYER;

    private Realm realm;
    private Lord lord;
    private Site centre;

    @ParameterizedTest
    @EnumSource(Research.class)
    void eachStepChangesTheNumberThatItsTextNames(Research research) {
        double before = town(research, 0);
        for (int step = 1; step <= research.steps; step++) {
            double now = town(research, step);
            double sum = research.part * step;
            boolean isPercent = research.text.contains("#%") && research != Research.GREENHOUSES;
            double expected = !isPercent ? before + sum : research == Research.HAGGLING ? before * (1 - sum / 100) : before * (1 + sum / 100);
            if (research == Research.IRRIGATION) expected = before + sum;
            assertEquals(expected, now, Math.max(1e-6, expected * .02), research.effect(step));
            assertNotEquals(before, now, 1e-6, research.effect(step));
        }
    }

    /** A new town with so many steps, and the number that this research changes. A time counts as a speed. */
    private double town(Research research, int steps) {
        realm = new Realm(5, Realm.SIZE, 1, Level.NORMAL);
        realm.rivals.clear();
        realm.taleAt = Integer.MAX_VALUE;
        realm.units.values().removeIf(u -> u.owner == Realm.WILD);
        lord = realm.lords.getFirst();
        lord.folk = research.branch == Branch.ECONOMY || research.branch == Branch.FARMING ? Folk.NORTH : Folk.STONE;
        Arrays.fill(lord.stock, 100_000);
        lord.known.fill();
        centre = realm.centre(P);
        lord.studies[research.ordinal()] = steps;
        return switch (research.branch) {
            case WAR -> war(research);
            case FARMING -> farming(research);
            case ECONOMY -> economy(research);
            case DISCOVERY -> discovery(research);
        };
    }

    private double war(Research research) {
        return switch (research) {
            case DRILL_BOOKS -> training(Structure.BARRACKS, Site.Item.of(Kind.MILITIA));
            case FOOTWORK -> blow(Kind.SWORDSMAN);
            case LONG_RANGES -> blow(Kind.GUNNER);
            case SADDLES -> blow(Kind.KNIGHT);
            case NAVAL_GUNS -> blow(Kind.GALLEON);
            case ART_OF_WAR -> blow(Kind.MILITIA);
            case GUNNERY -> strongTower();
            case MEDICINE -> healing();
            case WAR_CHEST -> bounty();
            case SIEGE_CRAFT -> realm.might.damage(add(Kind.RAM), raise(Structure.HOUSE)) + (double) Structure.HOUSE.armour();
            case REPAIR_CREWS -> repair();
            case CHAIN_OF_COMMAND -> led();
            case MONSTER_LORE -> realm.might.damage(add(Kind.CANNON), realm.add(Realm.WILD, Kind.DEER, 10, 10));
            case PLATE -> realm.might.armour(add(Kind.SWORDSMAN));
            default -> throw new AssertionError(research);
        };
    }

    private double farming(Research research) {
        return switch (research) {
            case CROP_ROTATION -> work(Stuff.FOOD, null);
            case HUNTING_LORE -> work(Stuff.FOOD, Growth.BERRIES);
            case WIDE_NETS -> work(Stuff.FOOD, Growth.FISH);
            case FORESTRY, LAND_OF_PLENTY -> work(Stuff.WOOD, Growth.TREE);
            case NURSERIES -> training(Structure.HOUSE, Site.Item.of(Kind.VILLAGER));
            case STRONG_BACKS -> realm.might.load(add(Kind.VILLAGER));
            // Small numbers are not exact after the rounding of a hit, so this is the strength of the hit.
            case PITCHFORKS -> blow(Kind.VILLAGER);
            case VILLAGE_PLANS -> realm.room(P);
            case IRRIGATION -> farm(Season.SUMMER);
            case GREENHOUSES -> farm(Season.WINTER);
            case FOOTPATHS -> realm.might.speed(add(Kind.VILLAGER));
            case ORCHARDS -> income(Stuff.FOOD);
            default -> throw new AssertionError(research);
        };
    }

    private double economy(Research research) {
        return switch (research) {
            case DEEP_SHAFTS -> work(Stuff.GOLD, Growth.GOLD);
            case QUARRY_WEDGES, GILDED_AGE -> work(Stuff.STONE, Growth.STONE);
            case CRANES -> build();
            case LEDGERS -> sale();
            case LIBRARIES -> study();
            case HOT_FORGES -> training(Structure.BLACKSMITH, Site.Item.of(Craft.BLADES, 1));
            case MASTER_MASONS -> level();
            case TRADE_ROUTES -> trade();
            case COURT_SCHOLARS -> training(Structure.TOWN_CENTER, Site.Item.of(Age.FEUDAL));
            case SHIPYARDS -> training(Structure.SIEGE_WORKSHOP, Site.Item.of(Kind.RAM));
            case HAGGLING -> wares();
            case PATRONS -> visitors();
            case TREASURY -> income(Stuff.GOLD);
            case NIGHT_CLERKS -> away();
            default -> throw new AssertionError(research);
        };
    }

    private double discovery(Research research) {
        return switch (research) {
            case HERO_TALES -> lesson();
            case SPARRING, AGE_OF_LEGENDS -> realm.might.blow(hero(Champion.values()[0]), null);
            case ROAD_MAPS -> mission();
            case SPYGLASS -> sight();
            case TORCHES -> realm.might.blow(lord, add(Kind.SWORDSMAN), Kind.TROLL);
            case HOT_BATHS -> rest();
            case SQUAD_TACTICS -> realm.quests.strength(lord, List.of(add(Kind.CANNON), add(Kind.CANNON), add(Kind.CANNON)));
            case NEW_SAILS -> realm.might.speed(add(Kind.GALLEY));
            case MARCHING_SONGS -> realm.might.speed(add(Kind.KNIGHT));
            case LOCKPICKS -> dungeon();
            case PACK_MULES -> offers();
            case TREASURE_LORE -> chests();
            case FOCUS -> power();
            case WARM_NESTS -> egg();
            default -> throw new AssertionError(research);
        };
    }

    // --- The town

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private Unit add(Kind kind) {
        int tile = realm.freeTile(centre.x + 6, centre.y + 6);
        return realm.add(P, kind, tile % realm.size + .5, tile / realm.size + .5);
    }

    private Unit hero(Champion champion) {
        Unit unit = add(Kind.HERO);
        unit.hero = new Hero(champion);
        unit.hero.unit = unit.id;
        unit.hp = unit.hero.hp();
        lord.heroes.add(unit.hero);
        return unit;
    }

    private Site raise(Structure structure) {
        return realm.raise(P, structure, centre.x + 10, centre.y + 10);
    }

    private double gold(Runnable work) {
        double before = lord.stock[Stuff.GOLD.ordinal()];
        work.run();
        return lord.stock[Stuff.GOLD.ordinal()] - before;
    }

    /** The work of a building at one item in 180 ticks. */
    private double training(Structure structure, Site.Item item) {
        Site site = structure == Structure.TOWN_CENTER || structure == Structure.HOUSE ? centre : raise(structure);
        site.level = 1;
        realm.raise(P, Structure.HOUSE, centre.x - 10, centre.y - 10).level = 1;
        site.queue.add(item);
        int start = realm.ticks();
        run(150);
        assertFalse(site.queue.isEmpty());
        return (double) site.progress / (realm.ticks() - start);
    }

    private double blow(Kind kind) {
        return realm.might.blow(add(kind), null);
    }

    private double work(Stuff stuff, Growth growth) {
        Unit unit = add(Kind.VILLAGER);
        unit.jobGrowth = growth;
        return 1_000_000.0 / realm.might.pace(unit, stuff, 100_000);
    }

    // --- War

    private double strongTower() {
        Site tower = raise(Structure.WATCH_TOWER);
        // Many shots of a tower would be the same number, so its level makes them large.
        tower.level = 2500;
        return realm.might.damage(tower, add(Kind.VILLAGER));
    }

    private double healing() {
        raise(Structure.CHURCH);
        Unit weak = add(Kind.KNIGHT);
        weak.hp = 10;
        run(10);
        return weak.hp;
    }

    private double bounty() {
        Unit by = add(Kind.KNIGHT);
        Unit ogre = realm.add(Realm.WILD, Kind.CYCLOPS, by.x, by.y + 1);
        return gold(() -> realm.battle().hit(ogre, 10_000, by, P, by.id));
    }

    private double led() {
        Unit hero = hero(Champion.values()[0]);
        Unit soldier = add(Kind.MILITIA);
        hero.squad = soldier.squad = 1;
        double alone = soldier.kind.attack;
        // A hero gives 10% without the research.
        return realm.might.blow(soldier, null) - .1 * alone;
    }

    private double repair() {
        Site house = raise(Structure.CASTLE);
        house.hp = 100;
        return builder(house, () -> house.hp);
    }

    private double builder(Site site, java.util.function.DoubleSupplier number) {
        Unit unit = realm.add(P, Kind.VILLAGER, site.x - .5, site.y + .5);
        assertTrue(realm.execute(P, new Order.Help(List.of(unit.id), site.id)).ok());
        run(30);
        double before = number.getAsDouble();
        run(60);
        return number.getAsDouble() - before;
    }

    // --- Farming and economy

    private double farm(Season season) {
        realm.season = season;
        realm.weather = Weather.CLEAR;
        return realm.might.farm(lord);
    }

    private double income(Stuff stuff) {
        double before = lord.stock[stuff.ordinal()];
        run(600);
        return lord.stock[stuff.ordinal()] - before;
    }

    private double build() {
        Site site = raise(Structure.BARRACKS);
        site.isReady = false;
        site.work = 0;
        return builder(site, () -> site.work);
    }

    private double sale() {
        raise(Structure.MARKET);
        return gold(() -> assertTrue(realm.execute(P, new Order.Trade(Stuff.STONE, true)).ok()));
    }

    private double study() {
        raise(Structure.UNIVERSITY).level = 1;
        lord.study = new Study(Research.CRANES, Price.FREE, 100_000);
        run(100);
        return lord.study.ticks - lord.study.left;
    }

    private double level() {
        assertTrue(realm.execute(P, new Order.Improve(List.of(centre.id))).ok());
        return 100_000.0 / (centre.levelAt - realm.ticks());
    }

    private double trade() {
        raise(Structure.MARKET).level = 1;
        realm.bond(P, 1).pact = Pact.TRUCE;
        realm.bond(P, 1).until = Integer.MAX_VALUE;
        Site goal = realm.centre(1);
        Unit cart = realm.add(P, Kind.CART, goal.x - .5, goal.y - .5);
        assertTrue(realm.execute(P, new Order.Route(List.of(cart.id), goal.id)).ok());
        run(2);
        return cart.amount;
    }

    private double wares() {
        realm.merchant.renew(lord);
        return lord.wares.stream().mapToInt(Ware::fullGold).sum();
    }

    private double visitors() {
        raise(Structure.MUSEUM).level = 1;
        lord.finds.addAll(List.of(Find.values()));
        return income(Stuff.GOLD);
    }

    private double away() {
        lord.income[Stuff.FOOD.ordinal()] = 10;
        double before = lord.stock[Stuff.FOOD.ordinal()];
        realm.rest(3600);
        return lord.stock[Stuff.FOOD.ordinal()] - before;
    }

    // --- Discovery

    private double lesson() {
        Unit unit = hero(Champion.values()[0]);
        unit.hero.level = 20;
        Unit foe = realm.add(Realm.WILD, Kind.CYCLOPS, unit.x, unit.y + 1);
        realm.battle().hit(foe, 10_000, unit, P, unit.id);
        return unit.hero.experience;
    }

    private double mission() {
        raise(Structure.HERO_HALL);
        run(10);
        hero(Champion.values()[0]).squad = 1;
        realm.quests.send(lord, lord.squad(1), lord.offers.getFirst());
        return 100_000.0 / (lord.squad(1).endsAt - realm.ticks());
    }

    /** How far somebody sees who stands alone. */
    private double sight() {
        int x = centre.x > realm.size / 2 ? centre.x - 35 : centre.x + 35;
        realm.add(P, Kind.SCOUT, x + .5, centre.y + .5);
        run(5);
        int far = 0;
        while (lord.view.has(x, centre.y + far + 1)) far++;
        return far;
    }

    private double rest() {
        Unit unit = hero(Champion.values()[0]);
        realm.tire(unit);
        return 100_000.0 / (unit.hero.readyAt - realm.ticks());
    }

    /** The gold of the first room without a fight. */
    private double dungeon() {
        lord.delve = new Delve(1, Den.values()[0], 1, new ArrayList<>(List.of(add(Kind.KNIGHT))), 10, 10);
        lord.delve.doors.clear();
        lord.delve.doors.add(Chamber.TREASURE);
        realm.depths.go(lord, 0);
        return lord.delve.gold;
    }

    private double offers() {
        raise(Structure.HERO_HALL);
        lord.age = Age.GOLDEN;
        run(10);
        return lord.offers.stream().mapToInt(o -> o.loot().sum()).sum();
    }

    private double chests() {
        double sum = 0;
        for (int i = 0; i < 40; i++) {
            realm.fortune.open(lord, false, -1, -1);
            sum += lord.prizes.getLast().gold();
        }
        return sum;
    }

    private double power() {
        Champion champion = Arrays.stream(Champion.values()).filter(c -> c.power == Power.WIND).findFirst().orElseThrow();
        Unit unit = hero(champion);
        assertTrue(realm.execute(P, new Order.UsePower(champion)).ok());
        return 100_000.0 / (unit.hero.powerAt - realm.ticks());
    }

    private double egg() {
        realm.stable.find(lord, false, -1, -1);
        return 100_000.0 / (lord.eggs.getFirst().readyAt() - realm.ticks());
    }
}
