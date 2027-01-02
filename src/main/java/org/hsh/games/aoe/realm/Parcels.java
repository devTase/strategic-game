package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The packs of the shop. Only the player buys them, so they do not change the rivals. */
final class Parcels {
    /** Real days until the same pack is there again. */
    static final int DAYS = 7;
    /** How long a feast, the drums or the fast builders help: 30 minutes. */
    static final int TICKS = 30 * 60 * Realm.TICKS_PER_SECOND;
    /** Buildings and levels are so much faster. */
    static final double MASONS = .5;

    private final Realm realm;
    private final Lord lord;
    private final Shop shop;

    Parcels(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
        shop = lord.shop;
    }

    /** How much faster the builders are now, as a part of one. */
    static double masons(Lord lord, int tick) {
        return lord.shop.masonsUntil > tick ? MASONS : 0;
    }

    // --- The order

    Reply buy(Parcel parcel) {
        String obstacle = obstacle(parcel);
        if (obstacle != null) return Reply.no(obstacle);
        if (lord.gems < parcel.price) return Reply.no("You need " + (parcel.price - lord.gems) + " more gems.");
        lord.gems -= parcel.price;
        shop.bought.put(parcel, lord.day);
        open(parcel);
        return Reply.OK;
    }

    /** A load is there at all times, and it grows with the age as a pack does. */
    Reply buy(Stuff stuff, Load load) {
        if (realm.centre(lord.id) == null) return Reply.no("You have no town center.");
        if (lord.gems < load.price) return Reply.no("You need " + (load.price - lord.gems) + " more gems.");
        lord.gems -= load.price;
        lord.refund(Price.only(stuff, Merchant.scaled(lord, load.amount)));
        return Reply.OK;
    }

    /** Null if the player can buy this pack now. The price is not a part of this. */
    private String obstacle(Parcel parcel) {
        if (realm.centre(lord.id) == null) return "You have no town center.";
        Long day = shop.bought.get(parcel);
        if (parcel == Parcel.BEGINNER) {
            if (day != null) return "You have this pack already.";
            return realm.upgrades.town(lord) >= Upgrades.SAFE ? "This pack is only for towns below level " + Upgrades.SAFE + "." : null;
        }
        long left = day == null ? 0 : day + DAYS - lord.day;
        if (left > 0) return "This pack comes back in " + left + (left == 1 ? " day." : " days.");
        boolean isFull = parcel.soldiers > 0 && new Keep(realm, lord).castle() == null && realm.people(lord.id) + parcel.soldiers > realm.room(lord.id);
        return isFull ? "You need room for " + parcel.soldiers + " more people." : null;
    }

    private void open(Parcel parcel) {
        Price loot = Merchant.scaled(lord, parcel.loot);
        lord.refund(loot);
        realm.fortune.show(lord, parcel.label, loot, 0);
        if (parcel.hasRoyalChest) realm.fortune.open(lord, true, -1, -1);
        if (parcel.soldiers > 0) bring(parcel.soldiers);
        help(parcel);
    }

    /** They go into the castle, or to the town center of a town without one. */
    private void bring(int soldiers) {
        if (new Keep(realm, lord).castle() == null) Levy.stand(realm, lord.id, soldier(), soldiers);
        else lord.quarters.add(soldier(), soldiers, 0);
    }

    /** What goes on already gets longer. */
    private void help(Parcel parcel) {
        int now = realm.ticks();
        if (parcel.help == Goods.FEAST) lord.feastUntil = Math.max(lord.feastUntil, now) + TICKS;
        else if (parcel.help == Goods.DRUMS) lord.drumsUntil = Math.max(lord.drumsUntil, now) + TICKS;
        else callMasons(now);
    }

    /** The levels that go on are ready sooner too. */
    private void callMasons(int now) {
        boolean isNew = masons(lord, now) == 0;
        shop.masonsUntil = Math.max(shop.masonsUntil, now) + TICKS;
        if (!isNew) return;
        for (Site site : realm.census.sites(lord.id)) {
            if (site.owner == lord.id && site.levelAt > now) site.levelAt = now + (int) Math.ceil((site.levelAt - now) / (1 + MASONS));
        }
    }

    /** The newest foot soldier of the barracks. */
    private Kind soldier() {
        return Arrays.stream(Kind.values()).filter(k -> k.home == Structure.BARRACKS && k.age.compareTo(lord.age) <= 0).max(Comparator.comparing(k -> k.age)).orElseThrow();
    }

    // --- The time

    /** If the clock of the computer goes back, a pack does not wait longer than its days. */
    void dawn() {
        shop.bought.replaceAll((parcel, day) -> Math.min(day, lord.day));
    }

    /** One time each second. The player spends the gems of the game first. */
    void check() {
        shop.paid = Math.min(shop.paid, lord.gems);
    }

    /** The gems that the player paid for belong to the player, and not to the town. */
    static void keep(Lord from, Lord to) {
        to.shop.paid = Math.min(from.shop.paid, from.gems);
        to.gems += to.shop.paid;
    }

    // --- For the page

    static List<Object> rules() {
        return Arrays.stream(Parcel.values()).map(p -> (Object) Map.of("id", p, "label", p.label, "price", p.price, "royal", p.hasRoyalChest, "soldiers", p.soldiers, "text", p.text)).toList();
    }

    /** The Beginner Pack is not there when the town has it or is too large for it. */
    Map<String, Object> view() {
        List<Object> packs = new ArrayList<>();
        for (Parcel parcel : Parcel.values()) {
            String obstacle = obstacle(parcel);
            if (parcel == Parcel.BEGINNER && obstacle != null) continue;
            Map<String, Object> one = new LinkedHashMap<>();
            one.put("id", parcel);
            one.put("loot", RealmView.price(Merchant.scaled(lord, parcel.loot)));
            one.put("hold", obstacle);
            packs.add(one);
        }
        List<Object> loads = Arrays.stream(Load.values()).map(l -> (Object) List.of(l, l.label, l.price, Merchant.scaled(lord, l.amount))).toList();
        return Map.of("packs", packs, "loads", loads, "soldier", soldier(), "masons", Math.max(0, shop.masonsUntil - realm.ticks()));
    }
}
