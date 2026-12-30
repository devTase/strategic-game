package org.hsh.games.aoe.realm;

import java.util.List;

/** The seasons and the weather, the ice on the rivers and the festivals. */
final class Skies {
    /** The town hears about the winter this long before it. */
    private static final int WARNING = 600;
    /** The rivers freeze so long after the start of the winter. */
    private static final int FROST = 200;
    /** The shortest and the longest time of one weather. */
    private static final int LEAST = 500;
    private static final int MOST = 1100;

    private final Realm realm;

    Skies(Realm realm) {
        this.realm = realm;
    }

    /** One time each second. */
    void advance() {
        int tick = realm.ticks();
        Lord player = realm.lords.getFirst();
        int passed = tick - realm.seasonAt;
        if (passed >= realm.season.ticks) turn(realm.season.next());
        else if (realm.season == Season.AUTUMN && passed == realm.season.ticks - WARNING) player.tell(Notice.Tone.ALARM, "Winter comes in one minute. Farms will rest, so fill your stores.", -1, -1);
        else if (realm.season == Season.WINTER && passed >= FROST && !realm.isFrozen) freeze();
        if (tick >= realm.weatherUntil) change();
        if (!player.isFallen && !player.isFeastDone && feast(player) >= realm.season.amount(player)) celebrate(player);
    }

    private void turn(Season season) {
        realm.season = season;
        realm.seasonAt = realm.ticks();
        if (season == Season.SPRING) {
            realm.years++;
            thaw();
        }
        change();
        Lord player = realm.lords.getFirst();
        player.isFeastDone = false;
        player.feastFrom = player.deeds[season.duty.ordinal()];
        player.tell(season == Season.WINTER ? Notice.Tone.ALARM : Notice.Tone.GOOD, "It is " + season.label.toLowerCase() + ". " + season.effect + ".", -1, -1);
    }

    private void change() {
        realm.weather = Weather.roll(realm.season, realm.skyLuck);
        realm.weatherUntil = realm.ticks() + LEAST + realm.skyLuck.nextInt(MOST - LEAST);
    }

    /** Rivers, lakes and the edge of the sea become ice. Ships there go to the deep water. */
    void freeze() {
        realm.isFrozen = true;
        for (Unit unit : List.copyOf(realm.units.values())) if (unit.kind.isShip() && realm.isIce(unit.tileX(), unit.tileY())) move(unit);
        realm.lords.getFirst().tell(Notice.Tone.ALARM, "The rivers freeze. You can walk over the ice, and your enemies can too.", -1, -1);
    }

    /** Everybody on the ice goes to the land before it breaks. */
    void thaw() {
        if (!realm.isFrozen) return;
        List<Unit> group = realm.units.values().stream().filter(u -> !u.kind.isShip() && realm.isIce(u.tileX(), u.tileY())).toList();
        realm.isFrozen = false;
        group.forEach(this::move);
    }

    private void move(Unit unit) {
        int tile = realm.freeTile(unit.tileX(), unit.tileY(), unit.kind.isShip());
        realm.census.jump();
        unit.x = tile % realm.size + .5;
        unit.y = tile / realm.size + .5;
        unit.stand();
    }

    /** The work of a farm now, in percent. */
    int farm() {
        return realm.season.farm * realm.weather.farm / 100;
    }

    double speed(Unit unit) {
        return (unit.kind.isShip() ? realm.weather.sail : realm.weather.walk) / 100.0;
    }

    /** What the town did for the festival of this season. */
    int feast(Lord lord) {
        return lord.deeds[realm.season.duty.ordinal()] - lord.feastFrom;
    }

    private void celebrate(Lord lord) {
        Season season = realm.season;
        lord.isFeastDone = true;
        lord.feasts++;
        Price loot = Merchant.scaled(lord, season.loot);
        lord.refund(loot);
        lord.gems += season.gems;
        realm.fortune.show(lord, season.feast, loot, season.gems);
        lord.tell(Notice.Tone.GOOD, "Your town celebrates the " + season.feast + ".", -1, -1);
        switch (season) {
            case SPRING -> realm.stable.find(lord, false, -1, -1);
            case SUMMER -> realm.fortune.open(lord, false, -1, -1);
            case AUTUMN -> realm.treasure.piece(lord, -1, -1);
            case WINTER -> realm.fortune.open(lord, true, -1, -1);
        }
    }
}
