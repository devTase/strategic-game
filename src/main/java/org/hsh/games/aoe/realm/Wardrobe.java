package org.hsh.games.aoe.realm;

import java.util.Comparator;
import java.util.List;

/** The things of the heroes of one town: what they wear, and what waits in the inventory. */
final class Wardrobe {
    private final Realm realm;
    private final Lord lord;

    Wardrobe(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
    }

    Reply execute(Order.Outfit order) {
        return switch (order) {
            case Order.Equip o -> equip(o);
            case Order.EquipBest o -> equipBest(o);
            case Order.TakeOff o -> takeOff(o);
            case Order.SellGear o -> sell(List.of(o.gear()));
            case Order.SellMany o -> sell(o.gears());
            case Order.SellParts o -> new Smithy(realm, lord).sell(o);
            case Order.Forge o -> new Smithy(realm, lord).forge(o);
            case Order.Fuse o -> new Smithy(realm, lord).fuse(o);
            case Order.Reforge o -> new Smithy(realm, lord).reforge(o);
            case Order.Recycle o -> new Smithy(realm, lord).recycle(o);
        };
    }

    private Reply equip(Order.Equip o) {
        Hero hero = lord.hero(o.hero());
        Gear gear = find(o.gear());
        if (hero == null || gear == null) return Reply.no("This is not in your inventory.");
        give(hero, gear);
        return Reply.OK;
    }

    private void give(Hero hero, Gear gear) {
        int before = hero.hp();
        lord.bag.remove(gear);
        Gear old = hero.gear.put(gear.slot(), gear);
        if (old != null) lord.bag.add(old);
        fit(hero, before);
    }

    /** The rarest and strongest hero chooses first. What this one puts back is for the next ones. */
    private Reply equipBest(Order.EquipBest o) {
        if (o.hero() != null && lord.hero(o.hero()) == null) return Reply.no("This hero is not in your town.");
        List<Hero> heroes = o.hero() != null ? List.of(lord.hero(o.hero()))
                : lord.heroes.stream().sorted(Comparator.comparing((Hero h) -> h.champion.rarity).thenComparing(Hero::strength).reversed()).toList();
        boolean isBetter = false;
        for (Hero hero : heroes) for (Slot slot : Slot.values()) isBetter |= improve(hero, slot);
        return isBetter ? Reply.OK : Reply.no("There is nothing better in your inventory.");
    }

    private boolean improve(Hero hero, Slot slot) {
        Gear best = lord.bag.stream().filter(g -> g.slot() == slot).max(Comparator.comparingInt(Gear::worth)).orElse(null);
        Gear worn = hero.gear.get(slot);
        if (best == null || worn != null && worn.worth() >= best.worth()) return false;
        give(hero, best);
        return true;
    }

    private Reply takeOff(Order.TakeOff o) {
        Hero hero = lord.hero(o.hero());
        if (hero == null || !hero.gear.containsKey(o.slot())) return Reply.no("This hero does not wear it.");
        if (lord.bag.size() >= Fortune.BAG) return Reply.no("Your inventory is full.");
        int before = hero.hp();
        lord.bag.add(hero.gear.remove(o.slot()));
        fit(hero, before);
        return Reply.OK;
    }

    private Reply sell(List<Integer> ids) {
        List<Gear> things = lord.bag.stream().filter(g -> ids.contains(g.id())).toList();
        if (things.isEmpty()) return Reply.no("This is not in your inventory.");
        lord.bag.removeAll(things);
        lord.stock[Stuff.GOLD.ordinal()] += things.stream().mapToInt(g -> g.rarity().gold).sum();
        return Reply.OK;
    }

    /** The hero keeps the same part of the health, so nobody gets healthy by a change of clothes. */
    private void fit(Hero hero, int before) {
        Unit unit = unit(hero);
        if (unit != null) unit.hp = Math.clamp(Math.round((double) unit.hp * hero.hp() / before), 1, hero.hp());
    }

    /** Also in a dungeon, on a mission or on a ship. Null in the hall. */
    private Unit unit(Hero hero) {
        if (hero.unit != Hero.AWAY) return realm.units.get(hero.unit);
        return realm.voyages.away(lord.id).stream().filter(u -> u.hero == hero).findFirst().orElse(null);
    }

    private Gear find(int id) {
        return lord.bag.stream().filter(g -> g.id() == id).findFirst().orElse(null);
    }
}
