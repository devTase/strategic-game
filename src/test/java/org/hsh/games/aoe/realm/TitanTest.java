package org.hsh.games.aoe.realm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The bosses that need more than one town, and the help of friends. */
class TitanTest {
    private static final int P = Realm.PLAYER;

    private final Realm realm = new Realm(5, Realm.SIZE, 3, Level.NORMAL);
    private final Lord lord = realm.lords.getFirst();
    private final Lord other = realm.lords.get(1);
    private final Bond bond = realm.bond(P, 1);

    @BeforeEach
    void onlyThePlayerActs() {
        realm.rivals.clear();
        lord.age = Age.FEUDAL;
    }

    private Unit rise() {
        realm.wilds.rise();
        return realm.wilds.bosses().stream().filter(u -> Boss.of(u.kind).isTitan()).findFirst().orElseThrow();
    }

    private void truce() {
        bond.pact = Pact.TRUCE;
        bond.until = realm.ticks() + 50_000;
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) realm.advance();
    }

    @Test
    void aTitanComesFarFromAllTownsAndLeaves() {
        Unit titan = rise();
        assertEquals(Kind.TREANT, titan.kind);
        for (Site site : realm.sites.values()) {
            if (site.structure == Structure.TOWN_CENTER) assertTrue(Math.hypot(site.centreX() - titan.x, site.centreY() - titan.y) > 30);
        }
        realm.wilds.rise();
        assertEquals(1, realm.wilds.bosses().stream().filter(u -> Boss.of(u.kind).isTitan()).count(), "One at a time");
        titan.leavesAt = realm.ticks() + 5;
        run(20);
        assertFalse(realm.units.containsKey(titan.id));
    }

    @Test
    void nobodyFightsATitanInTheFirstAge() {
        lord.age = Age.DARK;
        realm.wilds.rise();
        assertTrue(realm.wilds.bosses().isEmpty());
    }

    @Test
    void aTitanIsStrongerInALaterAge() {
        int young = rise().maxHp();
        assertEquals(Kind.TREANT.hp, young);
        assertTrue(Boss.TREANT.health(Age.GUILDS) > young);
    }

    @Test
    void theLootIsSharedByDamage() {
        truce();
        double trust = bond.trust(1);
        Unit titan = rise();
        double gold = lord.stock[Stuff.GOLD.ordinal()];
        int gems = lord.gems;
        double theirs = other.stock[Stuff.GOLD.ordinal()];
        Unit soldier = realm.add(P, Kind.SPEARMAN, titan.x, titan.y);
        run(5);
        titan.harm = null;
        titan.harm(P, 750);
        titan.harm(1, 250);
        assertEquals(.75, titan.part(P), .001);
        titan.hp = 1;
        assertTrue(realm.execute(P, new Order.Attack(List.of(soldier.id), titan.id)).ok());
        for (int i = 0; i < 100 && realm.units.containsKey(titan.id); i++) realm.advance();
        assertFalse(realm.units.containsKey(titan.id));
        double won = lord.stock[Stuff.GOLD.ordinal()] - gold;
        double given = other.stock[Stuff.GOLD.ordinal()] - theirs;
        assertTrue(won > 2 * given && given > 100, won + " and " + given);
        assertTrue(lord.gems > gems);
        assertEquals(1, lord.titans);
        assertEquals(1, other.titans);
        assertTrue(bond.trust(1) > trust, "They fought together");
    }

    @Test
    void theHarmIsForgottenWhenTheTitanIsHealthyAgain() {
        Unit titan = rise();
        titan.harm(P, 100);
        run(20);
        assertEquals(0, titan.part(P));
    }

    @Test
    void onlyAFriendCanHelp() {
        Unit titan = rise();
        Order call = new Order.CallToArms(1, titan.id);
        assertFalse(realm.execute(P, call).ok(), "They are at war");
        truce();
        assertFalse(realm.execute(P, new Order.CallToArms(1, -5)).ok());
        assertTrue(realm.execute(P, call).ok());
        assertFalse(realm.execute(P, call).ok(), "They think about it");
        assertFalse(realm.execute(P, new Order.AnswerCall(1, true, null)).ok(), "The player asked, so the player cannot answer");
        assertTrue(realm.execute(1, new Order.AnswerCall(P, false, "Their army is away.")).ok());
        assertFalse(realm.execute(P, call).ok(), "They said no a moment ago");
        realm.units.remove(titan.id);
        run(20);
        assertNull(bond.call);
    }

    @Test
    void aFriendlyTownAnswersAndGoesThere() {
        realm.rivals.add(new Rival(1, Level.NORMAL));
        truce();
        bond.trust(1, 80);
        Site home = realm.sites.values().stream().filter(s -> s.owner == 1 && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();
        for (int i = 0; i < 40; i++) {
            int tile = realm.freeTile(home.x + 1, home.y + home.structure.size + 1);
            realm.add(1, Kind.SPEARMAN, tile % realm.size + .5, tile / realm.size + .5);
        }
        Unit titan = rise();
        assertTrue(realm.execute(P, new Order.CallToArms(1, titan.id)).ok());
        run(200);
        assertEquals(Boolean.TRUE, bond.call.isYes(), bond.call.reason());
        for (int i = 0; i < 4000 && !bond.call.isThere(); i++) realm.advance();
        assertTrue(bond.call.isThere());
        assertEquals(titan.maxHp(), titan.hp, "The friend waits for the attack of the player");
    }
}
