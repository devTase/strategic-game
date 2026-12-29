package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The peoples: one bonus, one building and one soldier for each. */
class FolkTest {
    private static final int P = Realm.PLAYER;

    private static Realm realm(Folk folk) {
        Realm realm = new Realm(5, Realm.SIZE, 3, Level.NORMAL, folk);
        Arrays.fill(realm.lords.getFirst().stock, 5000);
        return realm;
    }

    private static List<Integer> villagers(Realm realm) {
        return realm.units.values().stream().filter(u -> u.owner == P && u.kind == Kind.VILLAGER).map(u -> u.id).toList();
    }

    /** Builds this near the town center, or gives the reason why not. */
    private static Reply build(Realm realm, Structure structure) {
        Site home = realm.sites.values().stream().filter(s -> s.owner == P && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();
        Reply reply = null;
        for (int y = home.y - 9; y < home.y + 12; y++) {
            for (int x = home.x - 9; x < home.x + 12; x++) {
                reply = realm.execute(P, new Order.Build(villagers(realm), structure, x, y));
                if (reply.ok()) return reply;
            }
        }
        return reply;
    }

    @Test
    void allTownsHaveDifferentPeoples() {
        for (Folk folk : Folk.values()) {
            Realm realm = realm(folk);
            assertEquals(folk, realm.lords.getFirst().folk);
            Set<Folk> all = new HashSet<>();
            for (Lord lord : realm.lords) all.add(lord.folk);
            assertEquals(realm.lords.size(), all.size());
        }
    }

    @ParameterizedTest
    @EnumSource(Folk.class)
    void onlyThisPeopleHasItsBuildingAndItsSoldier(Folk folk) {
        Realm realm = realm(folk);
        Lord lord = realm.lords.getFirst();
        lord.age = Age.FEUDAL;
        for (Folk other : Folk.values()) {
            if (other == folk) continue;
            Reply no = build(realm, other.seat);
            assertFalse(no.ok());
            assertTrue(no.text().contains(other.label), no.text());
        }
        assertTrue(build(realm, Structure.HOUSE).ok());
        assertTrue(build(realm, folk.seat).ok());
        Site seat = realm.sites.values().stream().filter(s -> s.owner == P && s.structure == folk.seat).findFirst().orElseThrow();
        for (int i = 0; i < 6000 && !seat.isReady(); i++) realm.advance();
        assertTrue(seat.isReady());
        assertTrue(realm.execute(P, new Order.Train(seat.id, folk.soldier)).ok());
        for (int i = 0; i < 3000; i++) realm.advance();
        assertTrue(realm.units.values().stream().anyMatch(u -> u.owner == P && u.kind == folk.soldier));
    }

    @Test
    void theBonusWorks() {
        Realm forest = realm(Folk.WOOD);
        Realm hill = realm(Folk.STONE);
        assertTrue(forest.might.pace(villager(forest), Stuff.WOOD, 1000) < hill.might.pace(villager(hill), Stuff.WOOD, 1000));
        assertTrue(forest.might.pace(villager(forest), Stuff.STONE, 1000) > hill.might.pace(villager(hill), Stuff.STONE, 1000));
        Realm north = realm(Folk.NORTH);
        assertTrue(blow(north, Kind.SWORDSMAN) > blow(hill, Kind.SWORDSMAN));
        assertEquals(blow(north, Kind.KNIGHT), blow(hill, Kind.KNIGHT));
        assertTrue(blow(realm(Folk.LION), Kind.KNIGHT) > blow(hill, Kind.KNIGHT));
    }

    private static Unit villager(Realm realm) {
        return realm.units.get(villagers(realm).getFirst());
    }

    private static double blow(Realm realm, Kind kind) {
        Unit home = villager(realm);
        return realm.might.blow(realm.add(P, kind, home.x, home.y), null);
    }

    @Test
    void theRivalsBuildTheirOwnBuilding() {
        Realm realm = new Realm(2, Realm.SIZE, 3, Level.NORMAL, Folk.HEARTH);
        for (int i = 0; i < 28 * 600; i++) realm.advance();
        assertTrue(realm.lords.stream().skip(1).filter(l -> l.hasSeat).count() >= 2);
        assertTrue(realm.sites.values().stream().filter(s -> s.owner > 0 && Folk.of(s.structure) != null).allMatch(s -> Folk.of(s.structure) == realm.lords.get(s.owner).folk));
    }
}
