package org.hsh.games.aoe.realm;

import java.util.List;

/** The heroes who govern the towns of the player. Who governs does nothing else until the player calls him back. */
record Governors(Realm realm, Lord lord) {
    /** Null calls the hero of this town back. */
    Reply govern(Fief fief, Champion champion) {
        if (fief == null) return Reply.no("You do not rule this town.");
        if (champion == null) {
            if (fief.hero == null) return Reply.no("Nobody governs " + realm.lords.get(fief.town).name() + ".");
            callBack(fief);
            return Reply.OK;
        }
        Hero hero = lord.hero(champion);
        String obstacle = hero == null ? "You do not have this hero." : obstacle(hero);
        if (obstacle != null) return Reply.no(obstacle);
        callBack(fief);
        for (Battalion battalion : lord.host.battalions) if (battalion.hero == champion) battalion.hero = null;
        leaveMap(hero);
        hero.unit = Hero.AWAY;
        fief.hero = champion;
        return Reply.OK;
    }

    private String obstacle(Hero hero) {
        String label = hero.champion.label;
        Fief fief = lord.host.dominion.of(hero.champion);
        if (fief != null) return busy(fief);
        if (hero.unit == Hero.AWAY) return label + " is away. Choose another hero.";
        if (hero.unit == 0 && hero.readyAt > realm.ticks()) return label + " still rests.";
        boolean isInWar = lord.host.war != null && lord.host.battalions.stream().anyMatch(b -> b.hero == hero.champion);
        return isInWar ? "Your battalions are in a war." : null;
    }

    private void leaveMap(Hero hero) {
        Unit unit = realm.units.get(hero.unit);
        if (unit == null) return;
        hero.squad = unit.squad;
        realm.units.remove(unit.id);
        realm.census.remove(unit);
    }

    /** The hero is in the hall at once. */
    void callBack(Fief fief) {
        Hero hero = fief.hero == null ? null : lord.hero(fief.hero);
        fief.hero = null;
        if (hero == null) return;
        hero.unit = 0;
        hero.readyAt = 0;
    }

    private String busy(Fief fief) {
        return fief.hero.label + " governs " + realm.lords.get(fief.town).name() + ". Call this hero back first.";
    }

    /** Each order of a town comes through here, so a hero who governs is refused for all other work. */
    Reply execute(Order order, Orders orders) {
        Reply busy = refusal(order);
        return busy != null ? busy : orders.execute(order);
    }

    /** Null if no hero of this order governs a town. */
    private Reply refusal(Order order) {
        if (lord.host.dominion.fiefs.isEmpty()) return null;
        return heroes(order).stream().map(lord.host.dominion::of).filter(f -> f != null).findFirst().map(f -> Reply.no(busy(f))).orElse(null);
    }

    /** The heroes that an order gives something to do. */
    private static List<Champion> heroes(Order order) {
        return switch (order) {
            case Order.Summon o -> List.of(o.hero());
            case Order.Appoint o -> List.of(o.hero());
            case Order.UsePower o -> List.of(o.hero());
            case Order.Recycle o -> o.heroes();
            case Order.Lead o when o.hero() != null -> List.of(o.hero());
            case Order.Challenge o when o.hero() != null -> List.of(o.hero());
            case Order.Decide o when o.hero() != null -> List.of(o.hero());
            default -> List.of();
        };
    }
}
