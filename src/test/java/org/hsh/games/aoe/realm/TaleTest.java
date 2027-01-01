package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The dragon, the tournament and the plague. */
class TaleTest {
    private static final int P = Realm.PLAYER;

    private Realm realm = new Realm(5, Realm.SIZE, 1, Level.NORMAL);
    private Lord lord = realm.lords.getFirst();
    private final List<Site> farms = new ArrayList<>();

    @BeforeEach
    void aTownWithFields() {
        realm.rivals.clear();
        realm.units.values().removeIf(u -> u.owner != P);
        Site home = home();
        lord.age = Age.GUILDS;
        for (int i = 0; lord.stock.length > i; i++) lord.stock[i] = 5000;
        lord.known.fill();
        for (int r = 6; r < 26 && farms.size() < 8; r += 4) {
            for (int[] d : new int[][]{{r, 0}, {-r, 0}, {0, r}, {0, -r}, {r, r}, {-r, -r}, {r, -r}, {-r, r}}) {
                if (farms.size() == 8 || realm.obstacle(lord, Structure.FARM, home.x + d[0], home.y + d[1]) != null) continue;
                Site farm = realm.place(P, Structure.FARM, home.x + d[0], home.y + d[1]);
                farm.finish();
                farms.add(farm);
            }
        }
        for (int i = 0; i < 14; i++) add(Kind.VILLAGER, 5, 5);
        realm.taleAt = Integer.MAX_VALUE;
        realm.night.nextAt = Integer.MAX_VALUE;
        assertEquals(8, farms.size());
    }

    private Site home() {
        return realm.sites.values().stream().filter(s -> s.owner == P && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();
    }

    private Unit add(Kind kind, int dx, int dy) {
        int tile = realm.freeTile(home().x + dx, home().y + dy);
        return realm.add(P, kind, tile % realm.size + .5, tile / realm.size + .5);
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    @Test
    void theDragonIsARareTale() {
        int tales = 200;
        int dragons = 0;
        for (int i = 0; i < tales; i++) {
            realm.tale = null;
            realm.lastOmen = null;
            realm.ward = null;
            realm.taleAt = -1;
            while (realm.ticks() % Realm.TICKS_PER_SECOND != 0) realm.tales.advance();
            realm.tales.advance();
            if (realm.tale != null && realm.tale.omen == Omen.DRAGON) dragons++;
        }
        assertTrue(dragons > 0 && dragons < tales / 8, "it came " + dragons + " times");
    }

    private void begin(Omen omen) {
        realm.tales.start(lord, omen);
        assertNotNull(realm.tale);
    }

    private Reply decide(Choice choice) {
        return realm.execute(P, new Order.Decide(choice, null));
    }

    private void finish() {
        for (int i = 0; i < 4000 && realm.tale != null; i++) realm.advance();
        assertNull(realm.tale);
    }

    private long burnt() {
        return farms.stream().filter(f -> !f.isReady).count();
    }

    private Hero hero() {
        Hero hero = new Hero(Champion.CEDRIC);
        hero.level = 20;
        lord.heroes.add(hero);
        Unit unit = add(Kind.HERO, 4, 4);
        unit.hero = hero;
        unit.hp = hero.hp();
        hero.unit = unit.id;
        return hero;
    }

    @Test
    void aTributeKeepsTheFields() {
        begin(Omen.DRAGON);
        double food = lord.stock[0];
        assertTrue(decide(Choice.PAY).ok());
        assertTrue(lord.stock[0] < food);
        finish();
        assertEquals(0, burnt());
    }

    @Test
    void whoHidesLosesSomeFieldsAndTheFarmersBuildThemAgain() {
        Unit farmer = realm.units.values().stream().filter(u -> u.kind == Kind.VILLAGER).findFirst().orElseThrow();
        realm.execute(P, new Order.Help(List.of(farmer.id), farms.getFirst().id));
        farmer.job = farms.getFirst().id;
        farmer.task = Task.GATHER;
        farmer.target = farmer.job;
        begin(Omen.DRAGON);
        realm.tale.askedUntil = 0;
        realm.tale.choice = Choice.HIDE;
        realm.tale.dragon = new Unit(0, Realm.WILD, Kind.DRAGON, farms.getFirst().centreX() + 2, farms.getFirst().centreY());
        realm.tale.prey.add(farms.getFirst().id);
        run(20);
        assertEquals(1, burnt());
        assertEquals(Task.BUILD, farmer.task);
        run(1200);
        assertEquals(0, burnt());
        assertEquals(farms.getFirst().id, farmer.job);
    }

    @Test
    void withoutAnAnswerTheTownHides() {
        begin(Omen.DRAGON);
        assertFalse(decide(Choice.WORK).ok());
        run(Tales.ANSWER_TICKS + 1);
        assertEquals(Choice.HIDE, realm.tale.choice);
        finish();
        assertEquals(2, burnt());
        assertFalse(decide(Choice.HIDE).ok());
    }

    @Test
    void towersAndArchersDriveTheDragonAway() {
        for (Site farm : farms) for (int i = 0; i < 7; i++) realm.add(P, Kind.ARCHER, farm.centreX(), farm.centreY());
        int gems = lord.gems;
        begin(Omen.DRAGON);
        assertTrue(decide(Choice.DEFEND).ok());
        finish();
        assertTrue(lord.gems >= gems + 12);
        assertTrue(burnt() < 3);
    }

    @Test
    void aWeakTownThatShootsLosesMoreFields() {
        realm.units.values().removeIf(u -> u.kind.reach > 0);
        int people = (int) realm.people(P);
        begin(Omen.DRAGON);
        decide(Choice.DEFEND);
        finish();
        assertEquals(3, burnt());
        assertTrue(home().hp == home().most);
        assertEquals(people, realm.people(P), "Nobody dies");
    }

    @Test
    void theRingOfLightStopsTheDragon() {
        begin(Omen.DRAGON);
        assertTrue(realm.execute(P, new Order.RaiseWard()).ok());
        decide(Choice.DEFEND);
        finish();
        for (Site farm : farms) assertTrue(farm.isReady || !realm.ward.covers(farm.centreX(), farm.centreY()));
        assertFalse(realm.tales.canCome(lord, Omen.DRAGON));
    }

    @Test
    void aHeroRidesAndComesBackWithThePurse() {
        assertFalse(realm.tales.canCome(lord, Omen.TOURNEY));
        Hero hero = hero();
        begin(Omen.TOURNEY);
        assertFalse(realm.execute(P, new Order.Decide(Choice.JOIN, Champion.ODO)).ok());
        double gold = lord.stock[2];
        assertTrue(realm.execute(P, new Order.Decide(Choice.JOIN, Champion.CEDRIC)).ok());
        assertTrue(lord.stock[2] < gold);
        assertEquals(Hero.AWAY, hero.unit);
        realm.tale.isHit = true;
        gold = lord.stock[2];
        run(Tales.RIDE_TICKS + 1);
        assertEquals(1, realm.tale.wins);
        assertTrue(decide(Choice.LEAVE).ok());
        assertNull(realm.tale);
        assertTrue(realm.units.containsKey(hero.unit));
        assertEquals(gold + Tales.purse(lord, 1).gold(), lord.stock[2]);
    }

    @Test
    void whoFallsLosesThePurse() {
        Hero hero = hero();
        begin(Omen.TOURNEY);
        realm.execute(P, new Order.Decide(Choice.JOIN, Champion.CEDRIC));
        realm.tale.isHit = true;
        run(Tales.RIDE_TICKS + 1);
        double gold = lord.stock[2];
        assertTrue(decide(Choice.RIDE).ok());
        realm.tale.isHit = false;
        finish();
        assertEquals(0, hero.unit);
        assertTrue(hero.readyAt > realm.ticks());
        assertEquals(gold, lord.stock[2]);
    }

    @Test
    void threeWinsEndTheTournament() {
        hero();
        begin(Omen.TOURNEY);
        realm.execute(P, new Order.Decide(Choice.JOIN, Champion.CEDRIC));
        for (int i = 0; i < Tales.ROUNDS; i++) {
            if (i > 0) assertTrue(decide(Choice.RIDE).ok());
            realm.tale.isHit = true;
            run(Tales.RIDE_TICKS + 1);
        }
        assertNull(realm.tale);
        assertTrue(lord.gems >= Tales.gems(Tales.ROUNDS));
    }

    @Test
    void medicineEndsThePlagueAndBedStopsIt() {
        begin(Omen.PLAGUE);
        int sick = realm.tale.sick.size();
        assertTrue(sick >= 3);
        int people = realm.people(P);
        assertTrue(decide(Choice.CURE).ok());
        finish();
        assertTrue(lord.feastUntil > realm.ticks());

        begin(Omen.PLAGUE);
        Unit unit = realm.units.get(realm.tale.sick.iterator().next());
        decide(Choice.REST);
        assertTrue(realm.tales.isInBed(unit));
        double x = unit.x;
        realm.execute(P, new Order.Move(List.of(unit.id), unit.x + 6, unit.y));
        run(80);
        assertNotEquals(x, unit.x, "Who is sick can still run away");
        assertEquals(sick, realm.tale.sick.size());
        finish();
        assertEquals(people, realm.people(P));
    }

    @Test
    void whoWorksOnRisksSomeLives() {
        int all = (int) realm.people(P);
        int most = all;
        for (int i = 0; i < 5; i++) {
            begin(Omen.PLAGUE);
            Unit unit = realm.units.get(realm.tale.sick.iterator().next());
            assertTrue(realm.tales.isSick(unit));
            decide(Choice.WORK);
            finish();
            assertTrue(realm.people(P) >= most - 2);
            most = (int) realm.people(P);
        }
        assertTrue(most < all);
    }

    @Test
    void aTaleComesFromTimeToTimeButNotNearTheRedMoon() {
        hero();
        realm.taleAt = 0;
        run(20);
        assertTrue(realm.taleAt > 5000);
        realm.taleAt = realm.ticks();
        realm.night.nextAt = realm.ticks() + 1000;
        run(100);
        assertNull(realm.tale);
        realm.night.nextAt = realm.ticks() + 9000;
        run(20);
        assertNotNull(realm.tale);
        Omen first = realm.tale.omen;
        finish();
        assertTrue(realm.taleAt > realm.ticks() + 2000);
        realm.taleAt = realm.ticks();
        run(20);
        assertNotEquals(first, realm.tale.omen);
    }

    @Test
    void aTaleGoesOnAfterASaveAndOnNewLand() throws IOException, ClassNotFoundException {
        begin(Omen.DRAGON);
        decide(Choice.HIDE);
        run(30);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ObjectOutputStream stream = new ObjectOutputStream(out)) {
            stream.writeObject(realm);
        }
        try (ObjectInputStream stream = new ObjectInputStream(new ByteArrayInputStream(out.toByteArray()))) {
            realm = (Realm) stream.readObject();
        }
        lord = realm.lords.getFirst();
        double x = realm.tale.dragon.x;
        realm.stretch(80, 0, realm.size + 80);
        assertEquals(x + 80, realm.tale.dragon.x);
        finish();
        assertEquals(2, realm.sites.values().stream().filter(s -> s.structure == Structure.FARM && !s.isReady).count());
    }
}
