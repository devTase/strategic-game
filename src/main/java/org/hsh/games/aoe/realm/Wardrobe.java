package org.hsh.games.aoe.realm;

/** The things of the heroes of one town: what they wear, and what waits in the bag. */
final class Wardrobe {
    private final Realm realm;
    private final Lord lord;

    Wardrobe(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
    }

    Reply equip(Order.Equip o) {
        Hero hero = lord.hero(o.hero());
        Gear gear = find(o.gear());
        if (hero == null || gear == null) return Reply.no("This is not in your bag.");
        int before = hero.hp();
        lord.bag.remove(gear);
        Gear old = hero.gear.put(gear.slot(), gear);
        if (old != null) lord.bag.add(old);
        fit(hero, before);
        return Reply.OK;
    }

    Reply takeOff(Order.TakeOff o) {
        Hero hero = lord.hero(o.hero());
        if (hero == null || !hero.gear.containsKey(o.slot())) return Reply.no("This hero does not wear it.");
        if (lord.bag.size() >= Fortune.BAG) return Reply.no("Your bag is full.");
        int before = hero.hp();
        lord.bag.add(hero.gear.remove(o.slot()));
        fit(hero, before);
        return Reply.OK;
    }

    Reply sell(Order.SellGear o) {
        Gear gear = find(o.gear());
        if (gear == null) return Reply.no("This is not in your bag.");
        lord.bag.remove(gear);
        lord.stock[Stuff.GOLD.ordinal()] += gear.rarity().gold;
        return Reply.OK;
    }

    /** The hero keeps the same part of the health, so nobody gets healthy by a change of clothes. */
    private void fit(Hero hero, int before) {
        Unit unit = realm.units.get(hero.unit);
        if (unit != null) unit.hp = Math.clamp(Math.round((double) unit.hp * hero.hp() / before), 1, hero.hp());
    }

    private Gear find(int id) {
        return lord.bag.stream().filter(g -> g.id() == id).findFirst().orElse(null);
    }
}
