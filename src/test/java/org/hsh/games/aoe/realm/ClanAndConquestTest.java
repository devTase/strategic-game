package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** A town is a member of the clan of the player, or he rules it, and never both. */
class ClanAndConquestTest extends ConquestScene {
    private static final long DAY = 20_000;
    private static final Banner BANNER = new Banner(Weave.PLAIN, Emblem.OAK, 1, 5);

    private void found() {
        realm.dawn(DAY);
        assertEquals("", order(new ClanOrder.Found("The Lanterns", BANNER)));
    }

    @Test
    void aRuledTownHasNoPlaceInTheClan() {
        rule(ASHFORD);
        found();
        realm.bond(P, ASHFORD).trust(ASHFORD, Bond.MOST);
        assertEquals("You rule " + realm.lords.get(ASHFORD).name() + ". Set it free first.", order(new ClanOrder.Invite(ASHFORD)));
        assertEquals(List.of(P), lord.fellowship.clan.towns);
    }

    @Test
    void aRuledTownLeavesTheClansThatWait() {
        realm.dawn(DAY);
        run(Realm.TICKS_PER_SECOND);
        assertTrue(lord.fellowship.others.stream().anyMatch(c -> c.towns.contains(ASHFORD)));
        rule(ASHFORD);
        run(Realm.TICKS_PER_SECOND);
        assertTrue(lord.fellowship.others.stream().noneMatch(c -> c.towns.contains(ASHFORD)));
    }

    @Test
    void aMemberHasNothingToFear() {
        fight(ASHFORD, Odds.HARD, true);
        assertEquals(0, dominion().resistance(ASHFORD));
        found();
        realm.bond(P, ASHFORD).trust(ASHFORD, Bond.MOST);
        assertEquals("", order(new ClanOrder.Invite(ASHFORD)));
        assertEquals(realm.lords.get(ASHFORD).name() + " is in your clan.", order(new Order.Conquer(ASHFORD)));
        run(Realm.TICKS_PER_SECOND);
        assertEquals(Resolve.MOST, dominion().resistance(ASHFORD));
        lord.host.rests.clear();
        fill();
        assertEquals("You have peace with this town.", order(new Order.Declare(ASHFORD, Odds.EASY)));
    }

    @Test
    void aTownThatIsFreeAgainCanComeIntoTheClan() {
        rule(ASHFORD);
        found();
        assertEquals("", order(new Order.Release(ASHFORD)));
        realm.bond(P, ASHFORD).trust(ASHFORD, Bond.MOST);
        assertEquals("", order(new ClanOrder.Invite(ASHFORD)));
        assertFalse(realm.isEnemy(P, ASHFORD));
    }
}
