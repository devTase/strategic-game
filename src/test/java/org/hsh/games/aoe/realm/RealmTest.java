package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;

class RealmTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(7);
    private final Steward steward = new Steward(realm);
    private final Lord lord = realm.lords.getFirst();
    private final Site centre = steward.site(Structure.TOWN_CENTER);

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    private Reply order(Order order) {
        return realm.execute(P, order);
    }

    private List<Integer> ids(int count) {
        return steward.villagers().stream().limit(count).map(u -> u.id).toList();
    }

    private Unit villager() {
        return steward.villagers().getFirst();
    }

    /** All facts that the page can see, and all places. Two equal texts are two equal games. */
    private static String picture(Realm realm) {
        return RealmView.state(realm, P, 0).toString();
    }

    @Test
    void theSameSeedGivesTheSameGame() {
        Steward one = new Steward(new Realm(3));
        Steward two = new Steward(new Realm(3));
        one.play(4000);
        two.play(4000);
        assertEquals(picture(one.realm), picture(two.realm));
        assertNotEquals(picture(new Realm(3)), picture(new Realm(4)));
    }

    @Test
    void aSavedGameContinuesTheSame() throws Exception {
        steward.play(3000);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(realm);
        }
        Realm copy;
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            copy = (Realm) in.readObject();
        }
        run(1500);
        for (int i = 0; i < 1500; i++) copy.advance();
        assertEquals(picture(realm), picture(copy));
    }

    @Test
    void aBuilderAtTheFarEdgeOfItsTileStillFinishes() {
        Unit builder = villager();
        builder.x = centre.x + 6.5;
        builder.y = centre.y + 6.1;
        assertTrue(order(new Order.Build(List.of(builder.id), Structure.HOUSE, centre.x + 7, centre.y + 7)).ok());
        run(Structure.HOUSE.work + 100);
        assertTrue(realm.siteAt(centre.x + 7, centre.y + 7).isReady);
    }

    @Test
    void eachMapHasEverythingThatAStartNeeds() {
        LongStream.range(0, 30).parallel().forEach(seed -> {
            Realm map = new Realm(seed);
            Steward player = new Steward(map);
            for (Growth growth : new Growth[]{Growth.TREE, Growth.BERRIES}) assertNotNull(player.nearest(growth), growth + " at the start of map " + seed);
            map.lords.getFirst().known.fill();
            for (Growth growth : new Growth[]{Growth.TREE, Growth.BERRIES, Growth.GOLD, Growth.STONE}) {
                Node node = player.nearest(growth);
                Site home = player.site(Structure.TOWN_CENTER);
                assertTrue(Math.hypot(node.x - home.x, node.y - home.y) < 20, growth + " is far on map " + seed);
                assertTrue(map.execute(P, new Order.Gather(List.of(player.villagers().getFirst().id), node.id)).ok(), growth + " has no way on map " + seed);
            }
            Unit scout = map.units.values().stream().filter(u -> u.kind == Kind.SCOUT).findFirst().orElseThrow();
            for (Site site : map.sites.values()) {
                assertTrue(map.route(scout, site.x, site.y, site.structure.size, 1), "No way to " + site.structure + " on map " + seed);
            }
        });
    }

    @Test
    void villagersGatherAndBringItHomeWithoutMoreOrders() {
        assertTrue(order(new Order.Gather(ids(4), steward.nearest(Growth.TREE).id)).ok());
        run(1500);
        assertTrue(lord.stock[Stuff.WOOD.ordinal()] >= 260, "Wood " + lord.stock[Stuff.WOOD.ordinal()]);
        assertEquals(200, lord.stock[Stuff.FOOD.ordinal()]);
        assertTrue(steward.villagers().stream().allMatch(u -> u.job != 0));
    }

    @Test
    void aGroupUsesMoreThanOneBush() {
        order(new Order.Gather(ids(4), steward.nearest(Growth.BERRIES).id));
        assertTrue(steward.villagers().stream().map(u -> u.job).distinct().count() > 1);
    }

    @Test
    void anEmptyTreeSendsTheVillagerToTheNextOne() {
        Node tree = steward.nearest(Growth.TREE);
        order(new Order.Gather(ids(1), tree.id));
        Node chosen = realm.nodes.get(villager().job);
        chosen.amount = 1;
        run(700);
        assertFalse(realm.nodes.containsKey(chosen.id));
        assertTrue(realm.isOpen(chosen.x, chosen.y), "The tile is free now");
        assertNotEquals(chosen.id, villager().job);
        assertEquals(Growth.TREE, villager().jobGrowth);
    }

    @Test
    void aBuildingCostsWoodAndNeedsWork() {
        assertTrue(steward.build(Structure.HOUSE, centre.x - 5, centre.y).ok());
        assertEquals(175, lord.stock[Stuff.WOOD.ordinal()]);
        assertEquals(5, realm.room(P));
        run(600);
        assertTrue(steward.site(Structure.HOUSE).isReady);
        assertEquals(10, realm.room(P));
    }

    @Test
    void builtCampsAndFarmsGiveWorkToTheirBuilders() {
        lord.stock[Stuff.WOOD.ordinal()] = 500;
        Node tree = steward.nearest(Growth.TREE);
        steward.build(Structure.LUMBER_CAMP, tree.x, tree.y);
        run(900);
        assertTrue(steward.villagers().stream().filter(u -> u.jobGrowth == Growth.TREE).count() >= 2);
        steward.build(Structure.FARM, centre.x + 6, centre.y);
        run(900);
        assertEquals(1, steward.villagers().stream().filter(u -> u.job != 0 && u.job == steward.site(Structure.FARM).id).count(), "One farm has one farmer");
        double food = lord.stock[Stuff.FOOD.ordinal()];
        run(1500);
        assertTrue(lord.stock[Stuff.FOOD.ordinal()] > food);
    }

    @Test
    void aRefusedOrderChangesNothing() {
        String before = picture(realm);
        Site tent = realm.sites.values().stream().filter(s -> s.structure == Structure.TENT).findFirst().orElseThrow();
        List<Order> orders = List.of(
                new Order.Build(ids(1), Structure.HOUSE, centre.x, centre.y),
                new Order.Build(ids(1), Structure.STABLE, centre.x + 6, centre.y),
                new Order.Build(ids(1), Structure.TENT, centre.x + 6, centre.y),
                new Order.Build(ids(1), Structure.HOUSE, -4, 200),
                new Order.Build(List.of(), Structure.HOUSE, centre.x + 6, centre.y),
                new Order.Train(centre.id, Kind.MILITIA), new Order.Train(tent.id, Kind.BANDIT), new Order.Train(centre.id, Kind.BANDIT),
                new Order.Advance(centre.id), new Order.Attack(ids(4), tent.id), new Order.Attack(ids(4), villager().id),
                new Order.Move(List.of(-3, 99_999), 5, 5), new Order.Gather(ids(2), 99_999), new Order.Help(ids(2), centre.id),
                new Order.Deliver(ids(2), centre.id), new Order.Cancel(centre.id, 0), new Order.Remove(centre.id), new Order.Remove(tent.id));
        for (Order order : orders) {
            Reply reply = order(order);
            assertFalse(reply.ok(), order.toString());
            assertTrue(reply.text().endsWith("."), "A reason for the player: " + order);
        }
        assertEquals(before, picture(realm));
    }

    @Test
    void aFullTownWaitsForHousesAndTellsIt() {
        order(new Order.Train(centre.id, Kind.VILLAGER));
        assertEquals(150, lord.stock[Stuff.FOOD.ordinal()]);
        run(300);
        assertEquals(4, steward.villagers().size(), "4 villagers and 1 scout need 5 places");
        assertTrue(lord.notices.stream().anyMatch(n -> n.text().contains("houses")));
        realm.raise(P, Structure.HOUSE, centre.x - 6, centre.y);
        run(250);
        assertEquals(5, steward.villagers().size());
    }

    @Test
    void aCancelledUnitGivesItsPriceBack() {
        order(new Order.Train(centre.id, Kind.VILLAGER));
        order(new Order.Cancel(centre.id, 0));
        assertEquals(200, lord.stock[Stuff.FOOD.ordinal()]);
        assertTrue(centre.queue.isEmpty());
    }

    @Test
    void newVillagersWorkAtTheRallyPoint() {
        realm.raise(P, Structure.HOUSE, centre.x - 6, centre.y);
        Node berries = steward.nearest(Growth.BERRIES);
        order(new Order.Rally(centre.id, berries.x + .5, berries.y + .5, berries.id));
        order(new Order.Train(centre.id, Kind.VILLAGER));
        run(220);
        assertEquals(Growth.BERRIES, steward.villagers().getLast().jobGrowth);
    }

    @Test
    void newSoldiersDoNotStandOnEachOther() {
        for (int i = 0; i < 4; i++) realm.raise(P, Structure.HOUSE, centre.x - 9 + 2 * i, centre.y - 6);
        Site barracks = realm.raise(P, Structure.BARRACKS, centre.x + 6, centre.y + 6);
        lord.stock[Stuff.FOOD.ordinal()] = lord.stock[Stuff.GOLD.ordinal()] = 2000;
        for (int i = 0; i < 8; i++) order(new Order.Train(barracks.id, Kind.MILITIA));
        run(1900);
        assertEquals(8, steward.soldiers().size());
        assertEquals(8, steward.soldiers().stream().map(u -> u.tileY() * realm.size + u.tileX()).distinct().count());
    }

    @Test
    void hunterTurnsADeerIntoFood() {
        Unit deer = realm.add(Realm.WILD, Kind.DEER, centre.x + 7.5, centre.y + 2.5);
        run(5);
        assertTrue(order(new Order.Attack(ids(2), deer.id)).ok());
        run(1500);
        assertFalse(realm.units.containsKey(deer.id));
        assertTrue(lord.stock[Stuff.FOOD.ordinal()] > 200);
    }

    @Test
    void aVillagerFightsAWolfAndThenWorksAgain() {
        order(new Order.Gather(ids(4), steward.nearest(Growth.BERRIES).id));
        run(100);
        Unit wolf = realm.add(Realm.WILD, Kind.WOLF, villager().x + 1, villager().y);
        run(600);
        assertFalse(realm.units.containsKey(wolf.id));
        assertTrue(steward.villagers().stream().allMatch(u -> u.jobGrowth == Growth.BERRIES && u.task != Task.FIGHT));
        assertTrue(lord.notices.stream().anyMatch(n -> n.tone() == Notice.Tone.ALARM));
    }

    @Test
    void spearsAreForRidersAndArrowsReachFar() {
        assertTrue(Kind.SPEARMAN.bonusAgainst(Kind.SCOUT) > 0);
        assertEquals(0, Kind.SPEARMAN.bonusAgainst(Kind.MILITIA));
        Unit archer = realm.add(P, Kind.ARCHER, centre.x + 8.5, centre.y + 8.5);
        Unit bandit = realm.add(Realm.WILD, Kind.BANDIT, centre.x + 12.5, centre.y + 8.5);
        run(14);
        assertTrue(bandit.hp < Kind.BANDIT.hp, "It shoots before they meet");
        assertEquals(Kind.ARCHER.hp, archer.hp);
    }

    @Test
    void archersMakeALineAndNotAPile() {
        List<Integer> archers = new ArrayList<>();
        for (int i = 0; i < 6; i++) archers.add(realm.add(P, Kind.ARCHER, centre.x + 6.5 + i % 3, centre.y + 6.5 + i / 3).id);
        Unit bandit = realm.add(Realm.WILD, Kind.BANDIT, centre.x + 16.5, centre.y + 7.5);
        bandit.hp = 5000;
        bandit.wait = 5000;
        lord.known.add(bandit.tileX(), bandit.tileY());
        archers.forEach(id -> {
            realm.units.get(id).task = Task.FIGHT;
            realm.units.get(id).target = bandit.id;
        });
        run(150);
        assertTrue(archers.stream().map(realm.units::get).map(u -> u.tileY() * realm.size + u.tileX()).distinct().count() >= 5);
        assertTrue(bandit.hp < 5000 - 6 * Kind.ARCHER.attack);
    }

    @Test
    void arrowsDestroyATentButHardlyAHouse() {
        // One after the other: an archer whose building fell goes on with the next one.
        assertTrue(hpAfterOneArcher(Structure.HOUSE) > Structure.HOUSE.hp * .8);
        assertTrue(hpAfterOneArcher(Structure.TENT) <= 0);
    }

    private double hpAfterOneArcher(Structure structure) {
        Site site = realm.raise(Realm.WILD, structure, centre.x + 9, centre.y + 6);
        Unit archer = realm.add(P, Kind.ARCHER, site.x - 2.5, site.y + .5);
        archer.task = Task.FIGHT;
        archer.target = site.id;
        run(1000);
        double hp = site.hp;
        realm.remove(site);
        realm.remove(archer);
        return hp;
    }

    @Test
    void nobodyWalksThroughWaterTreesOrWalls() {
        for (int part = 0; part < 60; part++) {
            steward.play(50);
            for (Unit unit : realm.units.values()) {
                // Who is on the ground of a new building walks out of it.
                boolean isLeaving = unit.isWalking() && realm.sites.values().stream().anyMatch(s -> s.covers(unit.tileX(), unit.tileY()));
                assertTrue(isLeaving || realm.isOpen(unit.tileX(), unit.tileY()), unit.kind + " " + unit.x + " " + unit.y);
            }
        }
    }

    @Test
    void thePageNeverSeesHiddenUnits() {
        long wild = realm.units.values().stream().filter(u -> u.owner == Realm.WILD).count();
        List<?> units = (List<?>) RealmView.state(realm, P, 0).get("units");
        assertTrue(wild > 20);
        assertTrue(units.size() < 15, "Only what is near the town: " + units.size());
    }

    @Test
    void thePageGetsOnlyWhatIsNew() {
        long revision = (long) RealmView.state(realm, P, 0).get("revision");
        assertEquals(List.of(), RealmView.state(realm, P, revision).get("nodes"));
        assertFalse(RealmView.state(realm, P, revision).containsKey("explored"));
        order(new Order.Gather(ids(1), steward.nearest(Growth.BERRIES).id));
        run(300);
        assertEquals(1, ((List<?>) RealmView.state(realm, P, revision).get("nodes")).size());
    }

    @Test
    void aSimplePlayerReachesTheGoalsOfTheFirstAges() {
        LongStream.of(1, 2, 7).parallel().forEach(seed -> {
            Steward player = new Steward(new Realm(seed));
            player.realm.shelter();
            player.play(36_000);
            assertTrue(player.lord().goal >= Goal.GUILDS.ordinal(), "Map " + seed + ": " + player.log);
        });
    }

    @Test
    void aGoodPlayerReachesAllAgesAndAllGoals() {
        LongStream.of(1, 2).parallel().forEach(seed -> {
            Realm map = new Realm(seed);
            Lord player = map.lords.getFirst();
            map.rivals.add(new Rival(P, Level.HARD));
            for (int minute = 0; minute < 130 && player.goal < Goal.values().length; minute++) {
                for (int i = 0; i < 600; i++) {
                    map.advance();
                    if (i % 50 == 0) Steward.command(map);
                }
            }
            assertEquals(Goal.values().length, player.goal, "Map " + seed + ", " + player.age);
            assertEquals(Age.GOLDEN, player.age);
        });
    }

    @Test
    void randomOrdersNeverBreakTheGame() {
        Random random = new Random(5);
        Realm wild = new Realm(11);
        Lord rich = wild.lords.getFirst();
        rich.age = Age.POWDER;
        rich.gems = 5000;
        for (Structure structure : new Structure[]{Structure.HERO_HALL, Structure.MARKET, Structure.BLACKSMITH, Structure.WATCH_TOWER}) wild.raise(P, structure, centre.x + 12 + 4 * structure.ordinal() % 12, centre.y + 10);
        for (int i = 0; i < 4000; i++) {
            if (i % 400 == 0) wild.dawn(i / 400 + 1);
            if (i % 400 == 0) for (Stuff stuff : Stuff.values()) rich.stock[stuff.ordinal()] += 500;
            List<Integer> all = new ArrayList<>(wild.units.keySet());
            List<Integer> places = new ArrayList<>(wild.sites.keySet());
            List<Integer> nodes = new ArrayList<>(wild.nodes.keySet());
            List<Integer> group = List.of(all.get(random.nextInt(all.size())), all.get(random.nextInt(Math.min(6, all.size()))));
            int site = places.get(random.nextInt(places.size()));
            double x = random.nextDouble() * 100 - 2;
            double y = random.nextDouble() * 100 - 2;
            int home = wild.sites.values().iterator().next().x;
            int homeY = wild.sites.values().iterator().next().y;
            wild.execute(P, switch (random.nextInt(27)) {
                case 0 -> new Order.Move(group, x, y);
                case 1 -> new Order.Gather(group, nodes.get(random.nextInt(nodes.size())));
                case 2, 3 -> new Order.Build(group, Structure.values()[random.nextInt(Structure.values().length)], home + random.nextInt(24) - 12, homeY + random.nextInt(24) - 12);
                case 4 -> new Order.Help(group, site);
                case 5 -> new Order.Attack(group, random.nextBoolean() ? site : all.get(random.nextInt(all.size())));
                case 6 -> new Order.Deliver(group, site);
                case 7, 8 -> new Order.Train(site, Kind.values()[random.nextInt(Kind.values().length)]);
                case 9 -> new Order.Cancel(site, random.nextInt(4) - 1);
                case 11 -> new Order.Research(site, Craft.values()[random.nextInt(Craft.values().length)]);
                case 12 -> new Order.Trade(Stuff.values()[random.nextInt(Stuff.values().length)], random.nextBoolean());
                case 13 -> new Order.OpenChest(random.nextBoolean());
                case 14 -> new Order.Summon(Champion.values()[random.nextInt(Champion.values().length)]);
                case 15 -> random.nextInt(3) == 0 ? new Order.TakeOff(Champion.values()[random.nextInt(Champion.values().length)], Slot.values()[random.nextInt(Slot.values().length)]) : new Order.Equip(Champion.values()[random.nextInt(Champion.values().length)], random.nextInt(60));
                case 16 -> random.nextInt(4) == 0 ? new Order.SellGear(random.nextInt(60)) : new Order.March(group, x, y);
                case 21 -> new Order.Recall(random.nextInt(6));
                case 18 -> new Order.Form(random.nextInt(6), random.nextInt(5) == 0 ? List.of() : all.stream().filter(id -> random.nextInt(3) == 0).toList());
                case 19 -> new Order.Refill(random.nextInt(6));
                case 20 -> new Order.Send(random.nextInt(6), rich.lastOffer - random.nextInt(4));
                case 22 -> new Order.Buy(rich.lastWare - random.nextInt(6));
                case 23 -> random.nextBoolean() ? new Order.Claim(random.nextInt(5) - 1) : random.nextBoolean() ? new Order.Renew() : new Order.TakeGift();
                case 24 -> random.nextInt(4) == 0 ? new Order.Introduce("Name " + random.nextInt(9), Persona.FACES.get(random.nextInt(Persona.FACES.size()))) : new Order.Enter(all, places.get(random.nextInt(places.size())));
                case 26 -> new Order.Wall(group, home + random.nextInt(24) - 12, homeY + random.nextInt(24) - 12, home + random.nextInt(24) - 12, homeY + random.nextInt(24) - 12);
                case 25 -> new Order.Leave(site, random.nextInt(3) == 0 ? group.getFirst() : 0);
                case 10 -> new Order.Rally(site, x, y, nodes.get(random.nextInt(nodes.size())));
                default -> random.nextInt(8) == 0 ? new Order.Remove(random.nextBoolean() ? site : group.getFirst()) : new Order.Gather(group, site);
            });
            for (int t = 0; t < 5; t++) wild.advance();
            for (Stuff stuff : Stuff.values()) assertTrue(rich.stock[stuff.ordinal()] >= 0);
            for (Unit unit : wild.units.values()) assertTrue(unit.hp > 0 && wild.isInside(unit.tileX(), unit.tileY()));
            assertTrue(wild.people(P) <= rich.age.people);
            assertTrue(rich.gems >= 0 && rich.bag.size() <= Fortune.BAG + Slot.values().length * rich.heroes.size());
            assertTrue(rich.heroesOut() <= rich.age.heroes);
        }
        assertFalse(picture(wild).isEmpty());
    }
}
