package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.BeforeEach;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A town of level 5 and three rivals that stand still, so only the clan changes something. */
abstract class ClanScene {
    static final int P = Realm.PLAYER;
    static final int ASHFORD = 1;
    static final int GOLDFEN = 2;
    static final int THORNWICK = 3;
    static final long DAY = 20_000;
    static final Banner BANNER = new Banner(Weave.PLAIN, Emblem.OAK, 1, 5);

    Realm realm;
    Lord me;
    Fellowship fellowship;

    @BeforeEach
    void aSmallValley() {
        use(new Realm(5, Realm.SIZE, 3, Level.NORMAL));
    }

    /** All towns have the Feudal Age and level 5. */
    void use(Realm one) {
        realm = one;
        realm.rivals.clear();
        me = realm.lords.getFirst();
        fellowship = me.fellowship;
        for (Lord lord : realm.lords) {
            lord.age = Age.FEUDAL;
            realm.centre(lord.id).level = 5;
            Arrays.fill(lord.stock, 400);
        }
        realm.dawn(DAY);
    }

    void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    void until(int tick) {
        while (realm.ticks() < tick) realm.advance();
    }

    String order(ClanOrder order) {
        return realm.execute(P, order).text();
    }

    void does(ClanOrder order) {
        assertEquals("", order(order));
    }

    /** The player joins a clan with these towns. */
    Clan join(Integer... towns) {
        Clan clan = new Clan(++fellowship.lastClan, "Oaken Shield", BANNER, List.of(towns));
        fellowship.others.clear();
        fellowship.others.add(clan);
        does(new ClanOrder.Join(clan.number));
        return clan;
    }

    Chase boss(Behemoth boss, int most, int health) {
        fellowship.chase = new Chase(1, boss, most, 7, 2000, 100);
        fellowship.chase.health = health;
        return fellowship.chase;
    }

    /** All chance of the clan is in the middle. */
    void calm() {
        fellowship.luck = new Random() {
            @Override
            public double nextDouble() {
                return .5;
            }

            @Override
            public int nextInt(int bound) {
                return bound / 2;
            }
        };
    }

    Map<?, ?> tab() {
        return (Map<?, ?>) ClanView.add(new HashMap<>(), realm).get("clan");
    }

    boolean hasNews(String text) {
        return me.notices.stream().anyMatch(n -> n.text().equals(text));
    }
}
