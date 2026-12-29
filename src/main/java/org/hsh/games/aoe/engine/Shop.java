package org.hsh.games.aoe.engine;

import java.util.ArrayList;
import java.util.List;

/** What a player can buy with diamonds. Diamonds come only from the game: nothing here costs money. */
public final class Shop {
    /** Items that are always there. */
    public enum Item {
        TICKET(Prize.tickets(1), 100), SPEED_1H(Prize.booster(Booster.SPEED_1H, 1), 20), SPEED_8H(Prize.booster(Booster.SPEED_8H, 1), 120),
        RUSH(Prize.booster(Booster.RUSH, 1), 50), SHIELD(Prize.booster(Booster.SHIELD, 1), 40), STREET(Prize.cache(Cache.STREET), 15),
        CHROME(Prize.cache(Cache.CHROME), 60), GOLD(Prize.cache(Cache.GOLD), 180), PRISM(Prize.cache(Cache.PRISM), 500);

        public final Prize prize;
        public final int price;

        Item(Prize prize, int price) {
            this.prize = prize;
            this.price = price;
        }
    }

    /** Contents of the offers. */
    private enum Pack {
        BUILDER("Builder pack", Prize.booster(Booster.SPEED_1H, 4), Prize.booster(Booster.SPEED_5M, 10)),
        NIGHT("Night shift", Prize.booster(Booster.SPEED_8H, 2)),
        CONTACTS("Black book", Prize.tickets(5)),
        SMUGGLER("Smuggler run", Prize.cache(Cache.CHROME, 3)),
        VAULT("Vault job", Prize.cache(Cache.GOLD), Prize.cache(Cache.STREET, 3)),
        ARMOURY("Armoury", Prize.gear(Slot.WEAPON, Rarity.EPIC), Prize.gear(Slot.ARMOUR, Rarity.EPIC)),
        CLINIC("Chrome clinic", Prize.gear(Slot.IMPLANT, Rarity.EPIC), Prize.gear(Slot.GADGET, Rarity.EPIC)),
        BOOM("Boom town", Prize.booster(Booster.RUSH, 3), Prize.cache(Cache.CHROME));

        private final String label;
        private final List<Prize> prizes;

        Pack(String label, Prize... prizes) {
            this.label = label;
            this.prizes = List.of(prizes);
        }
    }

    private static final int OFFERS = 3;
    private static final int OFFER_TICKS = 8 * Pace.HOUR;
    /** Ticks that the player gets free when a work is almost complete. */
    public static final int FREE_TICKS = 3 * Pace.HOUR / 60;

    private Shop() {
    }

    /** Price of a prize in the permanent part of the shop. */
    private static int normalPrice(Prize prize) {
        for (Item item : Item.values()) {
            if (item.prize.kind() == prize.kind() && item.prize.id().equals(prize.id())) return (int) (item.price * prize.amount());
        }
        return switch (prize.kind()) {
            case BOOSTER -> (int) (2 * prize.amount());
            case GEAR -> 30 * prize.rarity().price;
            default -> throw new IllegalArgumentException("No price for " + prize);
        };
    }

    private static Deal deal(World world, Pack pack, int from, int to) {
        int normal = pack.prizes.stream().mapToInt(Shop::normalPrice).sum();
        int discount = world.random.nextInt(from / 5, to / 5 + 1) * 5;
        return new Deal(pack.label, pack.prizes, normal, Math.max(1, normal * (100 - discount) / 100), false);
    }

    static void advance(World world, Faction f) {
        Account a = f.account;
        if (world.tick() >= a.dealsUntil) {
            boolean first = a.dealsUntil == 0;
            a.dealsUntil = world.tick() + OFFER_TICKS;
            a.deals.clear();
            List<Pack> packs = new ArrayList<>(List.of(Pack.values()));
            for (int i = 0; i < OFFERS; i++) a.deals.add(deal(world, packs.remove(world.random.nextInt(packs.size())), 25, 50));
            if (first) a.deals.set(0, new Deal("Newcomer pack", List.of(Prize.tickets(5), Prize.cache(Cache.CHROME, 2), Prize.booster(Booster.SPEED_1H, 4)), 700, 90, false));
        }
        if (a.flash != null && (a.flash.sold() || world.tick() >= a.flashUntil)) a.flash = null;
        // The short offer waits until the player is there to see it.
        if (a.isHere() && a.flash == null && --a.flashWait <= 0) {
            a.flash = deal(world, Pack.values()[world.random.nextInt(Pack.values().length)], 60, 75);
            a.flashUntil = world.tick() + f.pace().offer;
            a.flashWait = world.random.nextInt(Pace.HOUR / 2, 2 * Pace.HOUR);
        }
    }

    /** @param index position of the offer, or -1 for the short one */
    static Result buyDeal(World world, Faction f, int index) {
        Account a = f.account;
        if (index < -1 || index >= a.deals.size() || index < 0 && a.flash == null) return Result.no("This offer is over.");
        Deal deal = index < 0 ? a.flash : a.deals.get(index);
        if (deal.sold()) return Result.no("You have this offer already.");
        if (a.diamonds < deal.price()) return Result.no("You need " + deal.price() + " diamonds.");
        a.diamonds -= deal.price();
        if (index < 0) a.flash = null;
        else a.deals.set(index, deal.asSold());
        Living.give(world, f, deal.name(), deal.prizes());
        return Result.ok("");
    }

    static Result buy(World world, Faction f, Item item) {
        if (f.account.diamonds < item.price) return Result.no("You need " + item.price + " diamonds.");
        f.account.diamonds -= item.price;
        Living.grant(world, f, item.prize);
        return Result.ok(item.prize.label() + " is in your bag.");
    }

    /** Diamonds that finish a work now. */
    public static int hurryPrice(int ticks) {
        return ticks <= FREE_TICKS ? 0 : Math.max(1, (int) Math.ceil(ticks / (3.0 * Pace.HOUR / 60)));
    }
}
