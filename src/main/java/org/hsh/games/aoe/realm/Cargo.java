package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.List;

/** The load of the ship at sea: what comes on board, and what the town gets when the ship is home. */
final class Cargo {
    /** The food of one barrel. */
    static final int BARREL = 100;
    /** Gems for an ornament that the town has already. */
    private static final int TWICE = 20;

    private final Realm realm;
    private final Lord lord;
    private final Atlas atlas;
    private final Expedition ship;

    Cargo(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
        atlas = lord.atlas;
        ship = atlas.expedition;
    }

    /** Takes all of this on board, for the age of the town. Returns what the page shows. */
    List<Yield> take(List<Yield> yields) {
        List<Yield> taken = new ArrayList<>();
        for (Yield one : yields) {
            Yield real = one.scaled(lord);
            take(real);
            taken.add(real);
        }
        return taken;
    }

    private void take(Yield one) {
        int amount = one.amount();
        Mark mark = atlas.mark(ship.mark);
        switch (one.type()) {
            case FOOD, WOOD, GOLD, STONE -> ship.goods[one.type().stuff().ordinal()] += amount;
            case GEMS -> ship.gems += amount;
            case BARRELS -> ship.barrels += amount;
            case CHEST -> ship.chests += amount;
            case ROYAL -> ship.royals += amount;
            case HULL -> ship.hull = Math.clamp(ship.hull + amount / 100.0, .01, 1);
            case LESSON -> teach(amount);
            case LATE -> ship.late += amount * Realm.TICKS_PER_SECOND;
            case HASTE -> ship.haste *= amount / 100.0;
            case KEEPSAKE -> keepsake(mark.land.tribe.keepsake);
            default -> draw(one.type(), mark);
        }
    }

    /** A people gives its ornament one time. The town gets gems for a second one. */
    private void keepsake(Ornament what) {
        if (!Ornaments.give(realm, lord, what)) lord.gems += TWICE;
    }

    /** Something new on the chart. */
    private void draw(Yield.Type type, Mark mark) {
        Charts charts = new Charts(atlas);
        switch (type) {
            case WRECK -> charts.addWreck(mark);
            case ISLE -> charts.addIsland(mark);
            case SIGHT -> charts.showFar(mark);
            case PEACE -> calm(charts, charts.monster(mark));
            default -> throw new IllegalArgumentException("No picture for " + type);
        }
    }

    private static void calm(Charts charts, Mark monster) {
        monster.isDone = true;
        monster.sign = Mark.Sign.CALM;
        if (monster.isFound) charts.show(monster);
    }

    /** Experience for each hero on board. */
    private void teach(int lesson) {
        for (Unit unit : ship.people) {
            if (unit.hero == null) continue;
            int hp = unit.hero.hp();
            if (unit.hero.learn(lord, lesson)) unit.hp += unit.hero.hp() - hp;
        }
    }

    /** The town gets everything, and the chests open now. */
    void unload(Site home) {
        Price goods = ship.price();
        Price loot = new Price(goods.food() + BARREL * ship.barrels, goods.wood(), goods.gold(), goods.stone());
        lord.refund(loot);
        lord.gems += ship.gems;
        if (loot.sum() + ship.gems > 0) realm.fortune.show(lord, "Back from the unknown sea", loot, ship.gems);
        // These chests have their own chance, so they do not change the ones of the others.
        Fortune fortune = new Fortune(realm, atlas.luck);
        for (int i = 0; i < ship.chests + ship.royals; i++) fortune.open(lord, i >= ship.chests, home.centreX(), home.centreY());
    }
}
