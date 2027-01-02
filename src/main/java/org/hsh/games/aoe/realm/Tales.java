package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

/**
 * The dragon, the tournament and the plague. They come only to the player, one after the other, and never near a night
 * of the red moon. Without an answer the town takes the careful way, so nobody loses a game because of them.
 */
final class Tales {
    /** Nothing comes before this tick, and the pause after each tale. */
    private static final int FIRST = 5400;
    private static final int PAUSE = 2700;
    private static final int MORE_PAUSE = 1800;
    /** The longest tale is over before the red moon. */
    private static final int BEFORE_NIGHT = 3000;
    static final int ANSWER_TICKS = 600;

    private static final int LEAST_FARMS = 4;
    private static final double SPEED = .34;
    private static final double FAR = 42;
    private static final int FIRE_TICKS = 16;
    /** The health of the dragon in the first age, and its growth with each age. */
    private static final double HEALTH = 200;
    private static final double GROWTH = .35;
    /** The part of the fields that burns. An angry dragon burns more. */
    private static final double BURN = .25;
    private static final double BURN_ANGRY = .4;
    private static final int LEAST_BURN = 2;
    private static final int MOST_BURN = 8;
    /** Each burnt field also costs so much food of the store. */
    private static final int LOST_FOOD = 40;
    private static final double HOUSE_DAMAGE = .5;
    private static final double HOUSE_LEFT = .2;
    private static final double HEAT = 2.2;
    private static final int HEAT_DAMAGE = 10;
    /** It flies low over the fields, so arrows go a little farther than on the ground. */
    private static final double LOW = 2;
    /** From below, its armour does not help. */
    private static final int BELLY = Kind.DRAGON.armour;
    /** Archers without work run to a field in danger from this distance. */
    private static final double CALL = 16;
    private static final Price DRAGON_LOOT = new Price(0, 0, 260, 0);
    private static final int DRAGON_GEMS = 12;
    private static final int EGG_CHANCE = 30;

    static final int ROUNDS = 3;
    static final int RIDE_TICKS = 75;
    /** Tiles from the middle of the lists to their ends. */
    static final int LISTS_LONG = 5;
    static final int LISTS_WIDE = 2;
    private static final double LEAST_LISTS = 9;
    private static final double MOST_LISTS = 32;
    private static final int TRIES = 260;
    /** The strength of the knights in the first age, and the growth with each age. */
    private static final double[] KNIGHTS = {46, 60, 78};
    private static final double KNIGHT_GROWTH = .28;
    private static final int LEAST_CHANCE = 10;
    private static final int MOST_CHANCE = 92;
    private static final int[] PURSE = {130, 320, 700};
    private static final int[] PURSE_GEMS = {3, 9, 22};
    private static final int[] LESSONS = {40, 80, 160};
    private static final int REST_TICKS = 900;

    private static final int LEAST_VILLAGERS = 12;
    /** The part of the villagers who are sick at the start. */
    private static final double SICK = .25;
    static final double SICK_WORK = .5;
    static final double SICK_WALK = .75;
    private static final int BED_TICKS = 900;
    private static final int WORK_TICKS = 1500;
    private static final int CURE_TICKS = 60;
    private static final int SPREAD_SECONDS = 10;
    private static final int SPREAD_CHANCE = 55;
    private static final double SPREAD_RANGE = 7;
    private static final int DEATH_CHANCE = 25;
    /** At most one of so many villagers dies. */
    private static final int DEATH_PART = 8;
    private static final int THANKS_TICKS = 900;

    private final Realm realm;

    Tales(Realm realm) {
        this.realm = realm;
    }

    /** Each tick. */
    void advance() {
        Lord lord = realm.lords.getFirst();
        Tale tale = realm.tale;
        boolean isSecond = realm.ticks() % Realm.TICKS_PER_SECOND == 0;
        if (lord.isFallen) return;
        if (tale == null) {
            if (isSecond) check(lord);
            return;
        }
        if (tale.askedUntil > 0) {
            if (realm.ticks() >= tale.askedUntil) answer(lord, tale, careful(tale), null);
            return;
        }
        switch (tale.omen) {
            case DRAGON -> fly(lord, tale);
            case TOURNEY -> ride(lord, tale);
            case PLAGUE -> {
                if (isSecond) sicken(lord, tale);
            }
        }
    }

    private static Choice careful(Tale tale) {
        return switch (tale.omen) {
            case DRAGON -> Choice.HIDE;
            case TOURNEY -> tale.wins > 0 ? Choice.LEAVE : Choice.DECLINE;
            case PLAGUE -> Choice.WORK;
        };
    }

    private void check(Lord lord) {
        int tick = realm.ticks();
        if (realm.taleAt == 0) realm.taleAt = Math.max(FIRST, tick + PAUSE);
        if (tick < realm.taleAt || realm.siege.isNight() || realm.night.nextAt > 0 && realm.night.nextAt - tick < BEFORE_NIGHT || lord.delve != null || lord.duel != null || lord.host.war != null) return;
        List<Omen> omens = Arrays.stream(Omen.values()).filter(o -> canCome(lord, o)).toList();
        if (omens.isEmpty()) return;
        Omen omen = Omen.pick(omens, realm.lastOmen, lord.luck(tick));
        if (omen == null) end();
        else start(lord, omen);
    }

    boolean canCome(Lord lord, Omen omen) {
        return switch (omen) {
            case DRAGON -> realm.ward == null && lord.age.compareTo(Age.FEUDAL) >= 0 && fields(lord).size() >= LEAST_FARMS;
            case TOURNEY -> !riders(lord).isEmpty();
            case PLAGUE -> villagers(lord).size() >= LEAST_VILLAGERS;
        };
    }

    void start(Lord lord, Omen omen) {
        Tale tale = new Tale(++realm.lastTale, omen, realm.ticks() + ANSWER_TICKS);
        realm.lastOmen = omen;
        if (omen == Omen.TOURNEY && !findLists(lord, tale)) {
            end();
            return;
        }
        if (omen == Omen.PLAGUE) {
            List<Unit> all = new ArrayList<>(villagers(lord));
            Collections.shuffle(all, lord.luck(realm.ticks()));
            for (Unit unit : all.subList(0, (int) Math.ceil(all.size() * SICK))) tale.sick.add(unit.id);
        }
        realm.tale = tale;
    }

    private void end() {
        realm.tale = null;
        realm.taleAt = realm.ticks() + PAUSE + realm.lords.getFirst().luck(realm.ticks()).nextInt(MORE_PAUSE);
    }

    private Site home(Lord lord) {
        return realm.census.sites(lord.id).stream().filter(s -> s.owner == lord.id && s.isReady && s.structure == Structure.TOWN_CENTER).findFirst().orElse(null);
    }

    // --- The answer

    /** What the player can choose now. */
    static List<Choice> choices(Tale tale) {
        return switch (tale.omen) {
            case DRAGON -> List.of(Choice.PAY, Choice.HIDE, Choice.DEFEND);
            case TOURNEY -> tale.wins == 0 ? List.of(Choice.JOIN, Choice.DECLINE) : List.of(Choice.RIDE, Choice.LEAVE);
            case PLAGUE -> List.of(Choice.CURE, Choice.REST, Choice.WORK);
        };
    }

    Price price(Lord lord, Tale tale, Choice choice) {
        Price price = Merchant.scaled(lord, choice == Choice.CURE ? choice.price.times(tale.sick.size()) : choice.price);
        return choice == Choice.CURE && hasChurch(lord) ? price.part(.5) : price;
    }

    private boolean hasChurch(Lord lord) {
        return realm.census.sites(lord.id).stream().anyMatch(s -> s.owner == lord.id && s.isReady && s.structure == Structure.CHURCH);
    }

    Reply decide(Lord lord, Choice choice, Champion champion) {
        Tale tale = realm.tale;
        if (lord.id != Realm.PLAYER || tale == null || tale.askedUntil == 0 || !choices(tale).contains(choice)) return Reply.no("Nobody waits for this answer.");
        if (choice == Choice.JOIN && riders(lord).stream().noneMatch(h -> h.champion == champion)) return Reply.no("This hero cannot ride now.");
        Price price = price(lord, tale, choice);
        if (!lord.canPay(price)) return Reply.no(lord.missing(price));
        lord.pay(price);
        answer(lord, tale, choice, champion);
        return Reply.OK;
    }

    private void answer(Lord lord, Tale tale, Choice choice, Champion champion) {
        int tick = realm.ticks();
        tale.askedUntil = 0;
        tale.choice = choice;
        switch (choice) {
            case PAY, HIDE, DEFEND -> arrive(lord, tale);
            case JOIN -> {
                mount(lord, tale, champion);
                tilt(lord, tale);
            }
            case RIDE -> tilt(lord, tale);
            case DECLINE -> end();
            case LEAVE -> goHome(lord, tale);
            case CURE -> tale.endsAt = tick + CURE_TICKS;
            case REST -> tale.endsAt = tick + BED_TICKS;
            case WORK -> tale.endsAt = tick + WORK_TICKS;
        }
    }

    // --- The dragon

    private List<Site> fields(Lord lord) {
        return realm.census.sites(lord.id).stream().filter(s -> s.owner == lord.id && s.isReady && s.structure == Structure.FARM).toList();
    }

    private void arrive(Lord lord, Tale tale) {
        Site home = home(lord);
        if (home == null) {
            end();
            return;
        }
        double side = lord.luck(realm.ticks()).nextDouble() * 2 * Math.PI;
        tale.dragon = new Unit(0, Realm.WILD, Kind.DRAGON, home.centreX() + Math.cos(side) * FAR, home.centreY() + Math.sin(side) * FAR);
        tale.dragon.most = tale.dragon.hp = (int) Math.round(HEALTH * (1 + GROWTH * lord.age.ordinal()));
        tale.awayX = home.centreX() - Math.cos(side) * FAR;
        tale.awayY = home.centreY() - Math.sin(side) * FAR;
        if (tale.choice == Choice.PAY) {
            tale.prey.add(home.id);
            lord.tell(Notice.Tone.NEWS, "The dragon comes for its tribute.", tale.dragon.x, tale.dragon.y);
            return;
        }
        List<Site> all = new ArrayList<>(fields(lord));
        int count = Math.clamp((int) Math.round(all.size() * (tale.choice == Choice.DEFEND ? BURN_ANGRY : BURN)), LEAST_BURN, MOST_BURN);
        if (tale.choice == Choice.DEFEND) all.addAll(realm.census.sites(lord.id).stream().filter(s -> s.owner == lord.id && s.isReady && s.structure == Structure.HOUSE).toList());
        // From field to field, always the nearest one, so it does not fly from side to side.
        double x = tale.dragon.x;
        double y = tale.dragon.y;
        while (tale.prey.size() < count && !all.isEmpty()) {
            double fromX = x;
            double fromY = y;
            Site next = Collections.min(all, Comparator.comparingDouble(s -> Math.hypot(s.centreX() - fromX, s.centreY() - fromY)));
            all.remove(next);
            tale.prey.add(next.id);
            x = next.centreX();
            y = next.centreY();
        }
        lord.tell(Notice.Tone.ALARM, "The dragon is here.", tale.dragon.x, tale.dragon.y);
    }

    private void fly(Lord lord, Tale tale) {
        Unit dragon = tale.dragon;
        int tick = realm.ticks();
        if (tale.choice == Choice.DEFEND && !tale.isLeaving && tick % Realm.TICKS_PER_SECOND == 0) {
            call(lord, tale);
            shoot(lord, tale);
        }
        if (realm.tale != tale || tick < tale.fireUntil) return;
        if (tale.isLeaving) {
            if (move(dragon, tale.awayX, tale.awayY)) end();
            return;
        }
        while (!tale.prey.isEmpty() && !realm.sites.containsKey(tale.prey.getFirst())) tale.prey.removeFirst();
        if (tale.prey.isEmpty()) {
            tale.isLeaving = true;
            if (tale.choice != Choice.PAY) lord.tell(Notice.Tone.NEWS, "The dragon flies away. It burned " + tale.burnt + (tale.burnt == 1 ? " building." : " buildings."), -1, -1);
            return;
        }
        Site site = realm.sites.get(tale.prey.getFirst());
        if (realm.isWarded(Realm.WILD, dragon.x, dragon.y)) {
            tale.isLeaving = true;
            lord.tell(Notice.Tone.GOOD, "The ring of light drives the dragon away.", dragon.x, dragon.y);
            return;
        }
        if (!move(dragon, site.centreX(), site.centreY())) return;
        tale.prey.removeFirst();
        if (tale.choice == Choice.PAY) return;
        tale.fireUntil = tick + FIRE_TICKS;
        if (!Works.isWet(realm, site)) burn(lord, tale, site);
    }

    /** True if the dragon is there. */
    private static boolean move(Unit dragon, double x, double y) {
        double gap = Math.hypot(x - dragon.x, y - dragon.y);
        double part = gap <= SPEED ? 1 : SPEED / gap;
        dragon.x += (x - dragon.x) * part;
        dragon.y += (y - dragon.y) * part;
        return part == 1;
    }

    /** A burnt field is there, but its farmer must build it again. The other buildings never fall. */
    private void burn(Lord lord, Tale tale, Site site) {
        tale.burnt++;
        if (site.structure == Structure.FARM) {
            site.isReady = false;
            site.work = 0;
            site.hp = Math.max(1, site.most / 10);
            lord.stock[Stuff.FOOD.ordinal()] = Math.max(0, lord.stock[Stuff.FOOD.ordinal()] - Merchant.scaled(lord, LOST_FOOD));
            for (Unit unit : List.copyOf(realm.units.values())) if (unit.owner == lord.id && unit.job == site.id && unit.task != Task.FIGHT) realm.rebuild(unit, site);
        } else {
            site.hp = Math.max(Math.min(site.hp, site.most * HOUSE_LEFT), site.hp - site.most * HOUSE_DAMAGE);
        }
        for (Unit unit : realm.units.values()) {
            if (unit.owner == lord.id && Math.hypot(unit.x - site.centreX(), unit.y - site.centreY()) <= HEAT) unit.hp = Math.max(1, unit.hp - HEAT_DAMAGE);
        }
    }

    /** The archers without work run to the next field of the dragon. */
    private void call(Lord lord, Tale tale) {
        Site site = tale.prey.isEmpty() ? null : realm.sites.get(tale.prey.getFirst());
        if (site == null) return;
        List<Integer> archers = realm.census.units(lord.id).stream().filter(u -> u.owner == lord.id && u.reach() >= 3 && u.kind.isFoot() && u.task == Task.IDLE)
                .filter(u -> Math.hypot(u.x - site.centreX(), u.y - site.centreY()) <= CALL && Math.hypot(u.x - site.centreX(), u.y - site.centreY()) > u.reach()).map(u -> u.id).toList();
        if (!archers.isEmpty()) realm.execute(lord.id, new Order.Move(archers, site.centreX(), site.centreY()));
    }

    /** One second of arrows from the towers and the archers near the dragon. */
    private void shoot(Lord lord, Tale tale) {
        Unit dragon = tale.dragon;
        double harm = 0;
        for (Site site : realm.sites.values()) {
            if (site.owner != lord.id || !site.isReady || !site.canShoot() || site.structure == Structure.OIL_CAULDRON || Math.hypot(site.centreX() - dragon.x, site.centreY() - dragon.y) > site.structure.range() + LOW) continue;
            harm += (double) (realm.might.damage(site, dragon) + BELLY) * Realm.TICKS_PER_SECOND * Math.max(1, site.crew().size()) / site.structure.pause();
            realm.shots.add(new Realm.Shot(realm.ticks(), site.centreX(), site.centreY(), dragon.x, dragon.y, null, site.structure));
        }
        for (Unit unit : Stream.concat(realm.units.values().stream(), Garrison.all(realm, lord.id).stream()).toList()) {
            if (unit.owner != lord.id || unit.reach() < 3 || !unit.kind.isAlert() || unit.task == Task.FIGHT || Math.hypot(unit.x - dragon.x, unit.y - dragon.y) > unit.reach() + LOW) continue;
            harm += (double) (realm.might.damage(unit, dragon) + BELLY) * Realm.TICKS_PER_SECOND / unit.kind.pause;
            realm.shots.add(new Realm.Shot(realm.ticks(), unit.x, unit.y, dragon.x, dragon.y, unit.kind));
        }
        dragon.hp -= (int) Math.round(harm);
        if (dragon.hp > 0) return;
        dragon.hp = 1;
        tale.isLeaving = true;
        tale.fireUntil = 0;
        Price loot = Merchant.scaled(lord, DRAGON_LOOT);
        lord.refund(loot);
        lord.gems += DRAGON_GEMS;
        realm.fortune.show(lord, "You drive the dragon away", loot, DRAGON_GEMS);
        realm.fortune.open(lord, false, dragon.x, dragon.y);
        realm.stable.perhaps(lord, EGG_CHANCE, true, dragon.x, dragon.y);
    }

    // --- The tournament

    /** The heroes who can ride: on the map without a fight, or in the hall and not tired. */
    List<Hero> riders(Lord lord) {
        return lord.heroes.stream().filter(h -> h.unit == 0 ? h.readyAt <= realm.ticks() && realm.quests.hall(lord) != null : h.unit > 0 && realm.units.containsKey(h.unit)).toList();
    }

    /** Parts of 100 for the hero against the next knight. */
    int chance(Lord lord, Hero hero, int wins) {
        double own = hero.attack() * 5 + hero.hp() / 6.0 + hero.armour() * 8;
        double knight = KNIGHTS[wins] * (1 + KNIGHT_GROWTH * lord.age.ordinal());
        return Math.clamp(Math.round(100 * own * own / (own * own + knight * knight)), LEAST_CHANCE, MOST_CHANCE);
    }

    static Price purse(Lord lord, int wins) {
        return Price.only(Stuff.GOLD, wins == 0 ? 0 : Merchant.scaled(lord, PURSE[wins - 1]));
    }

    static int gems(int wins) {
        return wins == 0 ? 0 : PURSE_GEMS[wins - 1];
    }

    /** Free ground near the town that the player knows. */
    private boolean findLists(Lord lord, Tale tale) {
        Site home = home(lord);
        if (home == null) return false;
        Random luck = lord.luck(realm.ticks());
        for (int i = 0; i < TRIES; i++) {
            double turn = luck.nextDouble() * 2 * Math.PI;
            double far = LEAST_LISTS + (MOST_LISTS - LEAST_LISTS) * i / TRIES;
            int x = (int) (home.centreX() + Math.cos(turn) * far);
            int y = (int) (home.centreY() + Math.sin(turn) * far);
            if (!isFree(lord, x, y) || !realm.hasWay(home, y * realm.size + x)) continue;
            tale.listsX = x + .5;
            tale.listsY = y + .5;
            return true;
        }
        return false;
    }

    private boolean isFree(Lord lord, int x, int y) {
        for (int ty = y - LISTS_WIDE; ty <= y + LISTS_WIDE; ty++) {
            for (int tx = x - LISTS_LONG; tx <= x + LISTS_LONG; tx++) {
                if (!realm.isInside(tx, ty) || !realm.isOpen(tx, ty) || realm.siteAt(tx, ty) != null || realm.nodeAt(tx, ty) != null || !realm.terrain(tx, ty).canBuild || !lord.known.has(tx, ty) || lord.decor.at(tx, ty) != null) return false;
            }
        }
        return true;
    }

    /** True if the lists of a tournament are on this tile, so nobody builds there. */
    boolean isTaken(int x, int y) {
        Tale tale = realm.tale;
        return tale != null && tale.omen == Omen.TOURNEY && Math.abs(x + .5 - tale.listsX) <= LISTS_LONG && Math.abs(y + .5 - tale.listsY) <= LISTS_WIDE;
    }

    private void mount(Lord lord, Tale tale, Champion champion) {
        Hero hero = lord.hero(champion);
        tale.hero = champion;
        tale.rider = realm.units.remove(hero.unit);
        if (tale.rider != null) tale.rider.rest();
        hero.unit = Hero.AWAY;
    }

    private void tilt(Lord lord, Tale tale) {
        tale.rideAt = realm.ticks();
        tale.isHit = lord.luck(realm.ticks()).nextInt(100) < chance(lord, lord.hero(tale.hero), tale.wins);
    }

    private void ride(Lord lord, Tale tale) {
        if (realm.ticks() < tale.rideAt + RIDE_TICKS) return;
        tale.rideAt = 0;
        Hero hero = lord.hero(tale.hero);
        if (!tale.isHit) {
            hero.unit = 0;
            hero.squad = tale.rider == null ? hero.squad : tale.rider.squad;
            hero.readyAt = realm.ticks() + REST_TICKS;
            lord.tell(Notice.Tone.ALARM, hero.champion.label + " falls from the horse and rests in the hall.", tale.listsX, tale.listsY);
            end();
            return;
        }
        if (hero.learn(lord, LESSONS[tale.wins])) lord.tell(Notice.Tone.GOOD, hero.champion.label + " is now level " + hero.level + ".", tale.listsX, tale.listsY);
        tale.wins++;
        if (tale.wins == ROUNDS) goHome(lord, tale);
        else tale.askedUntil = realm.ticks() + ANSWER_TICKS;
    }

    private void goHome(Lord lord, Tale tale) {
        Hero hero = lord.hero(tale.hero);
        hero.unit = 0;
        if (tale.rider != null) {
            int tile = realm.freeTile((int) tale.listsX, (int) tale.listsY);
            tale.rider.x = tile % realm.size + .5;
            int row = tile / realm.size;
            tale.rider.y = row + .5;
            tale.rider.hp = tale.rider.maxHp();
            realm.enlist(tale.rider);
            hero.unit = tale.rider.id;
        }
        Price loot = purse(lord, tale.wins);
        lord.refund(loot);
        lord.gems += gems(tale.wins);
        realm.fortune.show(lord, tale.wins == ROUNDS ? hero.champion.label + " wins the tournament" : hero.champion.label + " wins " + tale.wins + " of " + ROUNDS + " rides", loot, gems(tale.wins));
        if (tale.wins == ROUNDS) realm.fortune.open(lord, true, tale.listsX, tale.listsY);
        end();
    }

    // --- The plague

    private List<Unit> villagers(Lord lord) {
        return realm.census.units(lord.id).stream().filter(u -> u.owner == lord.id && u.kind == Kind.VILLAGER).toList();
    }

    boolean isSick(Unit unit) {
        return realm.tale != null && unit.kind == Kind.VILLAGER && realm.tale.sick.contains(unit.id);
    }

    /** Who is in bed does not work, but still runs or fights if somebody says so. */
    boolean isInBed(Unit unit) {
        return isSick(unit) && realm.tale.choice == Choice.REST && Stream.of(Task.IDLE, Task.GATHER, Task.CARRY, Task.BUILD).anyMatch(t -> t == unit.task);
    }

    private void sicken(Lord lord, Tale tale) {
        tale.sick.removeIf(id -> !realm.units.containsKey(id));
        if (realm.ticks() < tale.endsAt) {
            if (tale.choice == Choice.WORK && realm.ticks() % (SPREAD_SECONDS * Realm.TICKS_PER_SECOND) == 0) spread(lord, tale);
            return;
        }
        int dead = tale.choice == Choice.WORK ? die(lord, tale) : 0;
        if (tale.choice == Choice.CURE) lord.feastUntil = Math.max(lord.feastUntil, realm.ticks()) + THANKS_TICKS;
        if (dead == 0) lord.tell(Notice.Tone.GOOD, "The plague is over. Everybody is healthy.", -1, -1);
        else lord.tell(Notice.Tone.ALARM, "The plague is over. " + dead + (dead == 1 ? " villager is dead." : " villagers are dead."), -1, -1);
        end();
    }

    private void spread(Lord lord, Tale tale) {
        Random luck = lord.luck(realm.ticks());
        if (luck.nextInt(100) >= SPREAD_CHANCE) return;
        List<Unit> healthy = villagers(lord).stream().filter(u -> !tale.sick.contains(u.id))
                .filter(u -> tale.sick.stream().map(realm.units::get).anyMatch(s -> Math.hypot(s.x - u.x, s.y - u.y) <= SPREAD_RANGE)).toList();
        if (!healthy.isEmpty()) tale.sick.add(healthy.get(luck.nextInt(healthy.size())).id);
    }

    private int die(Lord lord, Tale tale) {
        Random luck = lord.luck(realm.ticks());
        int most = villagers(lord).size() / DEATH_PART;
        int dead = 0;
        for (int id : List.copyOf(tale.sick)) {
            if (dead >= most || luck.nextInt(100) >= DEATH_CHANCE) continue;
            realm.remove(realm.units.get(id));
            dead++;
        }
        return dead;
    }
}
