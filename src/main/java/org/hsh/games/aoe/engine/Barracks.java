package org.hsh.games.aoe.engine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Heroes, their equipment and the squads. */
final class Barracks {
    static final int DRAW_PRICE = 100;
    static final int TEN_DRAWS_PRICE = 900;
    static final int LEGEND_AFTER = 50;
    static final double LEGEND_CHANCE = 0.03;
    static final double EPIC_CHANCE = 0.17;

    private Barracks() {
    }

    /** A higher phase permits stronger heroes. After the first new beginning only the maximum counts. */
    static int levelCap(Faction f) {
        return f.account.stars > 0 ? Hero.MAX_LEVEL : Math.min(Hero.MAX_LEVEL, 10 * (f.phase.level() + 1));
    }

    static int squadsOpen(Faction f) {
        return f.account.stars > 0 ? Squad.COUNT : (int) f.account.squads.stream().filter(s -> f.phase.level() >= Squad.phaseOf(f.account.squads.indexOf(s))).count();
    }

    // --- New heroes ---

    static Result draw(World world, Faction f, int count) {
        Account a = f.account;
        if (count != 1 && count != 10) return Result.no("Draw 1 or 10.");
        boolean free = count == 1 && world.tick() >= a.nextFreeDraw;
        if (free) a.nextFreeDraw = world.tick() + Pace.DAY;
        else if (a.tickets >= count) a.tickets -= count;
        else {
            int price = count == 1 ? DRAW_PRICE : TEN_DRAWS_PRICE;
            if (a.diamonds < price) return Result.no("You need " + price + " diamonds or " + count + (count == 1 ? " ticket." : " tickets."));
            a.diamonds -= price;
        }
        List<Prize> prizes = new ArrayList<>();
        boolean hasEpic = false;
        for (int i = 0; i < count; i++) {
            Rarity rarity = roll(world, a, count == 10 && i == 9 && !hasEpic);
            hasEpic |= rarity != Rarity.RARE;
            prizes.add(join(world, f, rarity));
        }
        Living.reveal(f, count == 1 ? "New contact" : "Ten new contacts", prizes);
        return Result.ok("");
    }

    private static Rarity roll(World world, Account a, boolean atLeastEpic) {
        double luck = world.random.nextDouble();
        if (luck < LEGEND_CHANCE || ++a.drawsWithoutLegend >= LEGEND_AFTER) {
            a.drawsWithoutLegend = 0;
            return Rarity.LEGENDARY;
        }
        return atLeastEpic || luck < LEGEND_CHANCE + EPIC_CHANCE ? Rarity.EPIC : Rarity.RARE;
    }

    static Prize join(World world, Faction f, Rarity rarity) {
        List<HeroType> all = List.of(HeroType.values()).stream().filter(t -> t.rarity == rarity).toList();
        return join(world, f, all.get(world.random.nextInt(all.size())));
    }

    private static Prize join(World world, Faction f, HeroType type) {
        Hero hero = f.account.heroes.get(type);
        if (hero != null) {
            hero.shards += Hero.COPY;
            return Prize.hero(type, Hero.COPY);
        }
        f.account.heroes.put(type, new Hero(type));
        if (type.rarity == Rarity.LEGENDARY) world.say(LogEntry.Kind.EVENT, f.name() + " wins a legendary hero: " + type.label + "!");
        for (int i = 0; i < squadsOpen(f); i++) {
            Squad squad = f.account.squads.get(i);
            if (squad.isHome() && squad.heroes.size() < Squad.HEROES) {
                squad.heroes.add(type);
                break;
            }
        }
        return Prize.hero(type, 0);
    }

    // --- Growth ---

    static Result level(Faction f, HeroType type, int times) {
        Hero hero = f.account.heroes.get(type);
        if (hero == null) return Result.no("You do not have " + type.label + ".");
        if (hero.level >= levelCap(f)) return Result.no(hero.level >= Hero.MAX_LEVEL ? type.label + " has the maximum level." : "Reach the next phase to train heroes more.");
        int before = hero.level;
        while (hero.level - before < times && hero.level < levelCap(f) && f.account.gold >= hero.levelPrice()) {
            f.account.gold -= hero.levelPrice();
            hero.level++;
            f.stats().heroLevels++;
        }
        return hero.level == before ? Result.no("You need " + hero.levelPrice() + " gold.") : Result.ok(type.label + " is level " + hero.level + " now.");
    }

    static Result star(Faction f, HeroType type) {
        Hero hero = f.account.heroes.get(type);
        if (hero == null) return Result.no("You do not have " + type.label + ".");
        if (hero.stars >= Hero.MAX_STARS) return Result.no(type.label + " has all stars.");
        if (hero.shards < hero.shardsNeeded()) return Result.no("You need " + (hero.shardsNeeded() - hero.shards) + " more shards of " + type.label + ".");
        hero.shards -= hero.shardsNeeded();
        hero.stars++;
        return Result.ok(type.label + " has " + hero.stars + (hero.stars == 1 ? " star now." : " stars now."));
    }

    static Result cityHero(Faction f, HeroType type) {
        if (!f.account.heroes.containsKey(type)) return Result.no("You do not have " + type.label + ".");
        f.account.cityHero = type;
        return Result.ok(type.label + " leads your city now.");
    }

    // --- Equipment ---

    static Gear find(Faction f, int id) {
        return f.account.gear.stream().filter(g -> g.id() == id).findFirst().orElse(null);
    }

    static Result equip(Faction f, HeroType type, int id) {
        Gear gear = find(f, id);
        if (gear == null || !f.account.heroes.containsKey(type)) return Result.no("You do not have that.");
        wear(f, type, gear);
        return Result.ok(type.label + " wears " + gear.slot().nameOf(gear.rarity()) + ".");
    }

    private static void wear(Faction f, HeroType type, Gear gear) {
        f.account.gear.stream().filter(g -> g.wornBy == type && g.slot() == gear.slot()).forEach(g -> g.wornBy = null);
        gear.wornBy = type;
    }

    static Result unequip(Faction f, int id) {
        Gear gear = find(f, id);
        if (gear == null || gear.wornBy == null) return Result.no("Nobody wears that.");
        gear.wornBy = null;
        return Result.ok(gear.slot().nameOf(gear.rarity()) + " is in your bag.");
    }

    /** The best pieces go to the strongest heroes. */
    static Result autoEquip(Faction f) {
        Account a = f.account;
        if (a.gear.isEmpty()) return Result.no("Your bag has no equipment.");
        a.gear.forEach(g -> g.wornBy = null);
        List<Hero> order = strongest(a);
        for (Slot slot : Slot.values()) {
            List<Gear> best = a.gear.stream().filter(g -> g.slot() == slot).sorted(Comparator.comparingDouble(Gear::bonus).reversed()).toList();
            for (int i = 0; i < Math.min(best.size(), order.size()); i++) best.get(i).wornBy = order.get(i).type();
        }
        return Result.ok("Your strongest heroes wear the best equipment.");
    }

    private static List<Hero> strongest(Account a) {
        return a.heroes.values().stream().sorted(Comparator.comparingDouble((Hero h) -> h.power()).reversed()).toList();
    }

    static Result upgrade(Faction f, int id) {
        Gear gear = find(f, id);
        if (gear == null) return Result.no("You do not have that.");
        if (gear.level >= Gear.MAX_LEVEL) return Result.no("This piece has the maximum level.");
        if (f.account.gold < gear.upgradePrice()) return Result.no("You need " + gear.upgradePrice() + " gold.");
        f.account.gold -= gear.upgradePrice();
        gear.level++;
        return Result.ok(gear.slot().nameOf(gear.rarity()) + " is level " + gear.level + " now.");
    }

    static Result scrap(Faction f, int id) {
        Gear gear = find(f, id);
        if (gear == null) return Result.no("You do not have that.");
        if (gear.wornBy != null) return Result.no(gear.wornBy.label + " wears that.");
        f.account.gear.remove(gear);
        f.account.gold += gear.scrapPrice();
        return Result.ok("You get " + gear.scrapPrice() + " gold for the parts.");
    }

    /** Sells all pieces in the bag up to a rarity. What a hero wears stays. */
    static Result scrapAll(Faction f, Rarity upTo) {
        List<Gear> old = f.account.gear.stream().filter(g -> g.wornBy == null && g.rarity().compareTo(upTo) <= 0).toList();
        if (old.isEmpty()) return Result.no("There is nothing to sell.");
        long gold = old.stream().mapToLong(Gear::scrapPrice).sum();
        f.account.gear.removeAll(old);
        f.account.gold += gold;
        return Result.ok("You sell " + old.size() + (old.size() == 1 ? " piece" : " pieces") + " for " + gold + " gold.");
    }

    // --- Squads ---

    static Squad open(Faction f, int index) {
        return index >= 0 && index < squadsOpen(f) ? f.account.squads.get(index) : null;
    }

    static String problem(Faction f, int index) {
        Squad squad = open(f, index);
        if (squad == null) return "This squad opens in phase " + Squad.phaseOf(Math.clamp(index, 0, Squad.COUNT - 1)) + ".";
        if (squad.marching) return "This squad is on a march.";
        if (squad.hours > 0) return "This squad is on an expedition.";
        return squad.heroes.isEmpty() ? "This squad has no hero." : null;
    }

    static Result setSquad(Faction f, int index, List<HeroType> team) {
        Squad squad = open(f, index);
        if (squad == null) return Result.no(problem(f, index));
        if (!squad.isHome()) return Result.no("This squad is not at home.");
        if (team.size() > Squad.HEROES || team.stream().distinct().count() < team.size()) return Result.no("A squad has " + Squad.HEROES + " different heroes at most.");
        for (HeroType type : team) {
            Squad now = f.account.squadOf(type);
            if (!f.account.heroes.containsKey(type)) return Result.no("You do not have " + type.label + ".");
            if (now != null && !now.isHome()) return Result.no(type.label + " is not at home.");
        }
        f.account.squads.stream().filter(s -> s != squad).forEach(s -> s.heroes.removeAll(team));
        squad.heroes.clear();
        squad.heroes.addAll(team);
        return Result.ok("Squad " + (index + 1) + " is ready.");
    }

    /** The strongest heroes go to the first squad, and so on. */
    static Result autoSquads(Faction f) {
        Account a = f.account;
        List<Squad> free = a.squads.subList(0, squadsOpen(f)).stream().filter(Squad::isHome).toList();
        if (free.isEmpty()) return Result.no("No squad is at home.");
        List<HeroType> away = a.squads.stream().filter(s -> !s.isHome()).flatMap(s -> s.heroes.stream()).toList();
        List<HeroType> best = new ArrayList<>(a.heroes.values().stream().filter(h -> !away.contains(h.type()))
                .sorted(Comparator.comparingInt((Hero h) -> a.power(h)).reversed()).map(Hero::type).toList());
        for (Squad squad : free) {
            squad.heroes.clear();
            while (squad.heroes.size() < Squad.HEROES && !best.isEmpty()) squad.heroes.add(best.removeFirst());
        }
        return Result.ok("Your squads are ready.");
    }

    /** Units that go with a squad: the best attackers at home. Sentinels and turrets stay at the base. */
    static Map<UnitType, Integer> escort(Faction f) {
        int room = Math.max(10, Rules.armyRoom(f) / 2);
        List<UnitType> best = new ArrayList<>(List.of(UnitType.RUNNER, UnitType.DRONE, UnitType.MECH, UnitType.CYBORG));
        best.sort(Comparator.comparingDouble((UnitType u) -> (double) u.attack / u.room).reversed());
        Map<UnitType, Integer> army = new EnumMap<>(UnitType.class);
        for (UnitType unit : best) {
            int count = Math.min(f.unitsHome(unit), room / unit.room);
            if (count > 0) army.put(unit, count);
            room -= count * unit.room;
        }
        return army;
    }

    /** Attack of a squad with its units. */
    static double attack(Faction f, List<HeroType> team, Map<UnitType, Integer> army) {
        return Rules.attackPower(f, army) * (1 + f.account.talent(team, Talent.ATTACK)) + f.account.powerOf(team);
    }

    // --- Expeditions ---

    static Result sendExpedition(World world, Faction f, int index, int hours) {
        String problem = problem(f, index);
        if (problem != null) return Result.no(problem);
        if (!Squad.EXPEDITIONS.contains(hours)) return Result.no("Choose the time of the expedition.");
        Squad squad = f.account.squads.get(index);
        squad.hours = hours;
        squad.backAt = world.tick() + hours * Pace.HOUR;
        f.stats().expeditions++;
        return Result.ok("Squad " + (index + 1) + " leaves for " + hours + (hours == 1 ? " hour." : " hours."));
    }

    static Result endExpedition(World world, Faction f, int index) {
        Squad squad = open(f, index);
        if (squad == null || squad.hours == 0) return Result.no("There is no expedition.");
        if (world.tick() < squad.backAt) return Result.no("The expedition needs more time.");
        Living.give(world, f, "Squad " + (index + 1) + " is back", spoils(world, f, squad));
        squad.hours = 0;
        return Result.ok("");
    }

    /** A stronger squad brings more, but time is what counts. */
    private static List<Prize> spoils(World world, Faction f, Squad squad) {
        double luck = 1 + Math.min(1, f.account.powerOf(squad.heroes) / Campaign.need(f.account.stage + 1) / 2) + f.account.talent(squad.heroes, Talent.LOOT);
        List<Prize> prizes = new ArrayList<>();
        prizes.add(Prize.gold(Math.round(Campaign.goldPerHour(world, f) * squad.hours * 0.5 * luck)));
        prizes.addAll(Living.goods(world, f, squad.hours * 0.25 * luck));
        for (int i = 0; i < (squad.hours + 3) / 4; i++) if (world.random.nextDouble() < 0.6) prizes.add(Living.anyGear(world, Rarity.COMMON));
        if (world.random.nextDouble() < squad.hours * 0.05) prizes.add(Prize.cache(Cache.CHROME));
        return prizes;
    }
}
