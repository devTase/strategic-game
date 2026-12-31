package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** The board with missions in the hall of heroes, and the squads that are away. */
final class Quests {
    /** The board has new missions after this time. */
    private static final int BOARD_TICKS = 6000;
    /** Missions become harder and pay more by this part with each age. */
    private static final double AGE = .35;
    /** Success in percent of a squad that has the strength that the mission needs. */
    private static final int CHANCE = 80;
    static final int MIN_CHANCE = 20;
    /** A squad leaves from this distance to the hall or to a town center. */
    private static final double HOME = 16;
    /** After a defeat one of this many soldiers does not come back. */
    private static final int LOSS = 4;
    /** The chance in percent that a squad brings a piece of a treasure map. */
    private static final int PIECE_CHANCE = 45;
    /** The way home of a squad that the player calls back. */
    private static final int WAY_HOME = 200;

    private final Realm realm;

    Quests(Realm realm) {
        this.realm = realm;
    }

    /** One time each second. */
    void check(Lord lord) {
        for (Squad squad : lord.squads) if (squad.journey != null && realm.ticks() >= squad.endsAt) finish(lord, squad);
        if (hall(lord) == null || !lord.offers.isEmpty() && realm.ticks() < lord.boardUntil) return;
        lord.offers.clear();
        for (Mission.Length length : Mission.Length.values()) lord.offers.add(offer(lord, length, null));
        lord.boardUntil = realm.ticks() + BOARD_TICKS;
    }

    /** Null if the town has none. */
    Site hall(Lord lord) {
        return realm.census.sites(lord.id).stream().filter(s -> s.owner == lord.id && s.isReady && s.structure == Structure.HERO_HALL).findFirst().orElse(null);
    }

    private Offer offer(Lord lord, Mission.Length length, Mission last) {
        Random luck = lord.luck(realm.ticks());
        List<Mission> all = Arrays.stream(Mission.values()).filter(m -> m.length == length && m != last).toList();
        Mission mission = all.get(luck.nextInt(all.size()));
        double factor = 1 + AGE * lord.age.ordinal();
        double pay = factor * (.85 + .3 * luck.nextDouble()) * (1 + lord.gain(Research.PACK_MULES));
        Price loot = new Price(tens(mission.loot.food() * pay), tens(mission.loot.wood() * pay), tens(mission.loot.gold() * pay), tens(mission.loot.stone() * pay));
        return new Offer(++lord.lastOffer, mission, (int) Math.round(length.need * factor), loot, mission.gems + lord.age.ordinal(), (int) Math.round(mission.lesson * factor));
    }

    private static int tens(double value) {
        return (int) Math.round(value / 10) * 10;
    }

    /** The units of a squad that are on the map. */
    List<Unit> units(Lord lord, int number) {
        return realm.census.units(lord.id).stream().filter(u -> u.owner == lord.id && u.squad == number).toList();
    }

    /** The strongest hero leads. Null if there is none. */
    static Unit leader(List<Unit> units) {
        Unit best = null;
        for (Unit unit : units) if (unit.hero != null && (best == null || unit.hero.level > best.hero.level)) best = unit;
        return best;
    }

    int strength(Lord lord, List<Unit> units) {
        double sum = 0;
        for (Unit unit : units) {
            double base = unit.hero != null ? 12 + 3 * unit.hero.level + 4 * unit.hero.stars + 2 * unit.hero.gear.size()
                    : unit.kind.price.sum() / 10.0 * (1 + lord.age.bonus / 100.0 + .03 * lord.craftLevels());
            sum += base * unit.hp / unit.maxHp();
        }
        return (int) Math.round(sum * (1 + lord.gain(Research.SQUAD_TACTICS)));
    }

    /** Success in percent. */
    static int chance(int strength, Offer offer) {
        return Math.min(100, CHANCE * strength / offer.need());
    }

    boolean isHome(Lord lord, List<Unit> units) {
        List<Site> homes = realm.census.sites(lord.id).stream().filter(s -> s.owner == lord.id && s.isReady && (s.structure == Structure.HERO_HALL || s.structure == Structure.TOWN_CENTER)).toList();
        List<Unit> aboard = realm.voyages.aboard(lord.id);
        return units.stream().allMatch(u -> !aboard.contains(u) && homes.stream().anyMatch(s -> Math.hypot(s.centreX() - u.x, s.centreY() - u.y) <= HOME));
    }

    void send(Lord lord, Squad squad, Offer offer) {
        List<Unit> people = units(lord, squad.number);
        squad.journey = new Squad.Journey(offer, new ArrayList<>(people), chance(strength(lord, people), offer));
        squad.endsAt = realm.ticks() + (int) Math.round(offer.mission().length.ticks / (1 + lord.gain(Research.ROAD_MAPS)));
        for (Unit unit : people) {
            unit.rest();
            realm.units.remove(unit.id);
            if (unit.hero != null) unit.hero.unit = Hero.AWAY;
        }
        lord.offers.replaceAll(o -> o == offer ? offer(lord, offer.mission().length, offer.mission()) : o);
        lord.missions++;
    }

    void recall(Squad squad) {
        squad.isRecalled = true;
        squad.endsAt = Math.min(squad.endsAt, realm.ticks() + WAY_HOME);
    }

    private void finish(Lord lord, Squad squad) {
        Offer offer = squad.journey.offer();
        List<Unit> people = squad.journey.people();
        boolean isRecalled = squad.isRecalled;
        boolean isLost = !isRecalled && lord.luck(realm.ticks()).nextInt(100) >= squad.journey.chance();
        squad.journey = null;
        squad.isRecalled = false;
        int before = people.size();
        if (isLost) people.removeIf(u -> u.hero == null && lord.luck(realm.ticks()).nextInt(LOSS) == 0);
        Site home = hall(lord);
        if (home == null) home = realm.census.sites(lord.id).stream().filter(s -> s.owner == lord.id && s.structure == Structure.TOWN_CENTER).findFirst().orElseThrow();
        realm.welcome(home, people);
        if (isRecalled) {
            lord.tell(Notice.Tone.NEWS, "Squad " + squad.number + " is home again.", home.centreX(), home.centreY());
            return;
        }
        for (Unit unit : people) {
            if (isLost) unit.hp = Math.max(1, unit.hp / 2);
            if (unit.hero == null) continue;
            int hp = unit.hero.hp();
            if (unit.hero.learn(lord, isLost ? offer.lesson() / 3 : offer.lesson())) unit.hp += unit.hero.hp() - hp;
        }
        if (!isLost) {
            lord.did(Duty.MISSION, 1);
            Spoils.mission(realm, lord);
        }
        realm.fortune.reward(lord, offer, isLost, before - people.size());
        lord.tell(isLost ? Notice.Tone.ALARM : Notice.Tone.GOOD, "Squad " + squad.number + (isLost ? " comes home without success." : " comes home with its prize."), home.centreX(), home.centreY());
        if (!isLost) realm.treasure.perhaps(lord, PIECE_CHANCE, home.centreX(), home.centreY());
        if (!isLost && offer.mission().hasChest) realm.fortune.open(lord, offer.mission().isLong(), home.centreX(), home.centreY());
    }
}
