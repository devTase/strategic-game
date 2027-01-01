package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.BeforeEach;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** A town with battalions and three rivals that stand still, so only the conquest changes something. */
abstract class ConquestScene {
    static final int P = Realm.PLAYER;
    static final int ASHFORD = 1;
    static final int GOLDFEN = 2;
    static final int THORNWICK = 3;
    static final int MINUTE = 600;

    Realm realm;
    Lord lord;

    @BeforeEach
    void start() {
        realm = land(7, 19);
        realm.rivals.clear();
        lord = realm.lords.getFirst();
    }

    static Realm land(long seed, int level) {
        Realm realm = new Realm(seed, Realm.SIZE, 3, Level.NORMAL);
        Lord lord = realm.lords.getFirst();
        for (Age age : Age.values()) if (Upgrades.first(age) <= level) lord.age = age;
        realm.centre(P).level = level;
        for (int i = 0; i < Recruits.slots(level); i++) {
            Battalion battalion = new Battalion(++lord.host.lastBattalion, Arm.values()[i]);
            battalion.soldiers = battalion.target = Recruits.most(level);
            lord.host.battalions.add(battalion);
        }
        return realm;
    }

    String order(Order order) {
        return realm.execute(P, order).text();
    }

    void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    Dominion dominion() {
        return lord.host.dominion;
    }

    void fill() {
        for (Battalion battalion : lord.host.battalions) battalion.soldiers = battalion.target = Recruits.most(realm.upgrades.town(lord));
    }

    /** The battle that goes on ends soon, because one side runs away. */
    void end(boolean isWon) {
        War war = lord.host.war;
        if (!war.isBegun) assertEquals("", order(new Order.Begin()));
        for (Block block : war.blocks) if (war.corps(block).side != (isWon ? 0 : 1)) block.morale = -1;
        for (int i = 0; i < 200 && !war.isPaid; i++) realm.advance();
        assertTrue(war.isPaid);
        assertEquals(isWon ? 0 : 1, war.winner);
    }

    void fight(int town, Odds odds, boolean isWon) {
        fill();
        lord.host.rests.clear();
        assertEquals("", order(new Order.Declare(town, odds)));
        end(isWon);
        assertEquals("", order(new Order.Withdraw()));
        fill();
    }

    void rule(int town) {
        fight(town, Odds.HARD, true);
        assertEquals("", order(new Order.Conquer(town)));
    }

    Hero berta(int level) {
        Hero hero = new Hero(Champion.BERTA);
        hero.level = level;
        lord.heroes.add(hero);
        return hero;
    }

    /** The next attack or rebellion for a ruled town. */
    Assault attack() {
        for (int i = 0; i < Conquest.CALM && dominion().assault == null; i++) realm.advance();
        assertNotNull(dominion().assault);
        return dominion().assault;
    }

    Map<?, ?> view() {
        return (Map<?, ?>) BattalionTest.view(realm).get("conquest");
    }

    Map<?, ?> town(int id) {
        for (Object town : (List<?>) RealmView.state(realm, P, 0).get("towns")) if (((Map<?, ?>) town).get("id").equals(id)) return (Map<?, ?>) town;
        throw new AssertionError("The player does not know town " + id);
    }

    boolean hasNews(String text) {
        return lord.notices.stream().anyMatch(n -> n.text().equals(text));
    }

    int buildings(int town) {
        return realm.census.sites(town).size();
    }
}
