package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.List;

/**
 * The time without the player. The villagers work slowly, missions and tired heroes go on with full speed, and
 * everybody gets healthy. The rivals and the bandits rest too, so nobody loses something.
 */
final class Absence {
    /** The villagers do this part of their work, and only for so many seconds. */
    private static final double WORK_PART = 32;
    private static final int WORK_SECONDS = 8 * 3600;
    private static final int MAX_REST = 30 * 24 * 3600;

    private final Realm realm;
    private final Lord lord;

    Absence(Realm realm) {
        this.realm = realm;
        this.lord = realm.lords.getFirst();
    }

    Away pass(long seconds) {
        int prize = lord.prize;
        lord.fair.isAsleep = true;
        List<Integer> stock = work(Math.min(seconds, Passes.wasActive(lord, seconds) ? Passes.HOURS * 3600 : WORK_SECONDS));
        if (!lord.isFallen) rest((int) (Math.min(seconds, MAX_REST) * Realm.TICKS_PER_SECOND));
        return new Away(seconds, stock, prize);
    }

    private List<Integer> work(long seconds) {
        List<Integer> stock = new ArrayList<>();
        Conquest conquest = new Conquest(realm, lord);
        Colonies colonies = new Colonies(realm, lord);
        for (Stuff stuff : Stuff.values()) {
            double income = (lord.income[stuff.ordinal()] + conquest.perSecond(stuff)) * seconds + colonies.sent(stuff, seconds);
            double gain = lord.isFallen ? 0 : income / WORK_PART * (1 + lord.gain(Research.NIGHT_CLERKS));
            lord.stock[stuff.ordinal()] += gain;
            stock.add((int) Math.round(gain));
        }
        return stock;
    }

    private void rest(int passed) {
        for (Hero hero : lord.heroes) {
            hero.readyAt -= passed;
            hero.powerAt -= passed;
        }
        for (Site site : realm.census.sites(lord.id)) if (site.owner == lord.id && site.levelAt > 0) site.levelAt = Math.max(realm.ticks() + 1, site.levelAt - passed);
        new Recruits(realm, lord).pass(passed);
        for (Squad squad : lord.squads) squad.endsAt -= passed;
        lord.eggs.replaceAll(e -> e.sooner(passed));
        for (Pet pet : lord.pets) pet.readyAt -= passed;
        lord.boardUntil -= passed;
        lord.waresUntil -= passed;
        for (Unit unit : realm.census.units(lord.id)) if (unit.owner == lord.id) unit.hp = unit.maxHp();
        for (Unit unit : realm.voyages.aboard(lord.id)) unit.hp = unit.maxHp();
        lord.lurker.rest(realm, lord, passed);
        realm.quests.check(lord);
        realm.merchant.check(lord);
        elsewhere(passed);
    }

    /** What goes on outside the map. */
    private void elsewhere(int passed) {
        new Academy(realm, lord).work(passed);
        new Clans(realm, lord).rest(passed);
        new Expeditions(realm, lord).rest(passed);
    }
}
