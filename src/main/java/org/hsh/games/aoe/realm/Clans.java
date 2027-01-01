package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * The clan of the player: who is in it, its peace, its points and its levels. A member is a town, and this class never
 * asks who plays it. {@link Chases} has the boss of the clan, {@link Alms} the help and {@link Ordeals} the fight.
 */
final class Clans {
    /** The level of a town that can be in a clan, and the most towns of a clan. */
    static final int LEVEL = 5;
    static final int MOST = 8;
    /** So many clans wait for the player, with so many towns. A small map has fewer. */
    private static final int OFFERS = 3;
    private static final int TOWNS = 4;
    /** The trust of a town that comes into the clan of the player. */
    static final double TRUST = 45;
    static final int GEMS = 10;
    /** Each of so many levels brings a royal chest. */
    static final int ROYAL = 5;

    private final Realm realm;
    private final Lord lord;
    private final Fellowship fellowship;

    Clans(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
        this.fellowship = lord.fellowship;
        if (fellowship.luck == null) fellowship.luck = new Random(seed());
    }

    /** Each map gives different clans, and the same map always the same ones. */
    private long seed() {
        Site home = realm.centre(lord.id);
        return home == null ? 47 : 47L * home.x + 8191L * home.y + realm.size;
    }

    Reply execute(ClanOrder order) {
        if (lord.id != Realm.PLAYER) return Reply.no("Only your town can do this.");
        return switch (order) {
            case ClanOrder.Join o -> join(o.clan());
            case ClanOrder.Found o -> found(o);
            case ClanOrder.Invite o -> invite(o.lord());
            case ClanOrder.Quit o -> quit();
            case ClanOrder.Ask o -> new Alms(realm, lord).ask(o.stuff());
            case ClanOrder.Aid o -> new Alms(realm, lord).answer(o.isYes());
            case ClanOrder.Assail o -> new Ordeals(realm, lord).start(o);
            case ClanOrder.Smite o -> new Ordeals(realm, lord).smite();
            case ClanOrder.Brace o -> new Ordeals(realm, lord).brace();
            case ClanOrder.Retreat o -> new Ordeals(realm, lord).retreat();
            case ClanOrder.TakeLevel o -> takeLevel();
            case ClanOrder.Cheer o -> cheer();
        };
    }

    // --- Who is in the clan

    /** Null if the player can join or make a clan now, or the reason why not. */
    String obstacle() {
        if (realm.upgrades.town(lord) < LEVEL) return "A clan needs a town center of level " + LEVEL + ".";
        return fellowship.day < fellowship.freeDay ? "You can join or make a clan again tomorrow." : null;
    }

    private Reply join(int number) {
        if (fellowship.clan != null) return Reply.no("Leave your clan first.");
        String obstacle = obstacle();
        if (obstacle != null) return Reply.no(obstacle);
        Clan clan = fellowship.others.stream().filter(c -> c.number == number).findFirst().orElse(null);
        if (clan == null) return Reply.no("This clan is not there any more.");
        if (clan.towns.size() >= MOST) return Reply.no("This clan has " + MOST + " towns already.");
        clan.towns.removeIf(t -> !isFree(t));
        fellowship.others.remove(clan);
        enter(clan);
        return Reply.OK;
    }

    private Reply found(ClanOrder.Found o) {
        if (fellowship.clan != null) return Reply.no("Leave your clan first.");
        String name = Heraldry.clean(o.name());
        String obstacle = obstacle();
        if (obstacle == null) obstacle = Heraldry.obstacle(fellowship, name);
        if (obstacle != null) return Reply.no(obstacle);
        if (!o.banner().isGood()) return Reply.no("Choose two different colours.");
        enter(new Clan(++fellowship.lastClan, name, o.banner(), List.of()));
        return Reply.OK;
    }

    private void enter(Clan clan) {
        fellowship.clan = clan;
        clan.towns.addFirst(lord.id);
        for (int town : others()) unite(town);
        fellowship.pleaAt = realm.ticks() + Alms.PAUSE;
        new Chases(realm, lord).begin();
    }

    /** From now on these two have peace. What was between them before stays below it. */
    private void unite(int town) {
        Bond bond = realm.bond(lord.id, town);
        bond.isClan = true;
        bond.clanUntil = 0;
        bond.proposal = null;
    }

    /** The members without the player himself. */
    List<Integer> others() {
        return fellowship.clan == null ? List.of() : fellowship.clan.towns.stream().filter(t -> t != lord.id).toList();
    }

    private Reply invite(int town) {
        if (fellowship.clan == null) return Reply.no("You are in no clan.");
        if (town < 0 || town >= realm.lords.size() || town == lord.id) return Reply.no("There is no such town.");
        Lord other = realm.lords.get(town);
        if (other.isFallen) return Reply.no("This town has fallen.");
        if (realm.envoys.isRuled(town)) return Reply.no("You rule " + other.name() + ". Set it free first.");
        if (fellowship.clan.towns.contains(town)) return Reply.no(other.name() + " is in your clan already.");
        if (fellowship.clan.towns.size() >= MOST) return Reply.no("Your clan has " + MOST + " towns already.");
        if (realm.bond(lord.id, town).trust(town) < TRUST) return Reply.no("They do not trust you enough. Gifts and trade help.");
        for (Clan clan : fellowship.others) clan.towns.remove((Integer) town);
        fellowship.clan.towns.add(town);
        unite(town);
        new Chases(realm, lord).welcome(other);
        lord.tell(Notice.Tone.GOOD, other.name() + " joins your clan.", -1, -1);
        return Reply.OK;
    }

    private Reply quit() {
        if (fellowship.clan == null) return Reply.no("You are in no clan.");
        leave();
        fellowship.freeDay = fellowship.day + 1;
        return Reply.OK;
    }

    private void leave() {
        for (int town : others()) {
            Bond bond = realm.bond(lord.id, town);
            bond.isClan = false;
            bond.clanUntil = realm.ticks() + Envoys.WARNING;
        }
        fellowship.clan.towns.remove((Integer) lord.id);
        if (!fellowship.clan.towns.isEmpty()) fellowship.others.add(fellowship.clan);
        fellowship.clan = null;
        fellowship.chase = null;
        fellowship.plea = null;
        fellowship.ordeal = null;
        fellowship.left.clear();
    }

    /** The town goes to a different map. It takes the prizes that wait, and nothing else of its clan. */
    void depart() {
        while (fellowship.clan != null && fellowship.clan.waiting() > 0) takeLevel();
        if (fellowship.clan != null) leave();
        lord.fellowship = new Fellowship();
        lord.fellowship.day = fellowship.day;
    }

    // --- Points and prizes

    void earn(int points) {
        int before = fellowship.clan.level();
        fellowship.clan.points += points;
        if (fellowship.clan.level() > before) lord.tell(Notice.Tone.GOOD, "Your clan is now level " + fellowship.clan.level() + ".", -1, -1);
    }

    private Reply takeLevel() {
        if (fellowship.clan == null || fellowship.clan.waiting() <= 0) return Reply.no("No prize of your clan waits.");
        int level = ++fellowship.clan.taken;
        lord.gems += GEMS;
        realm.fortune.open(lord, isRoyal(level), -1, -1);
        return Reply.OK;
    }

    static boolean isRoyal(int level) {
        return level % ROYAL == 0;
    }

    private Reply cheer() {
        if (fellowship.falls.isEmpty()) return Reply.no("There is nothing to see.");
        fellowship.falls.removeFirst();
        return Reply.OK;
    }

    // --- Time

    /** One time each second. */
    void check() {
        for (Clan clan : fellowship.others) clan.towns.removeIf(t -> !isFree(t));
        fellowship.others.removeIf(c -> c.towns.isEmpty());
        if (fellowship.clan == null) {
            if (obstacle() == null) look();
            return;
        }
        fellowship.clan.towns.removeIf(t -> realm.lords.get(t).isFallen);
        fellowship.left.keySet().removeIf(t -> !fellowship.clan.towns.contains(t));
        new Chases(realm, lord).check();
        new Alms(realm, lord).check();
    }

    /** A new real day. The caller counts the days, and more than one can be over. */
    void dawn(long day) {
        long passed = fellowship.day == 0 ? 0 : day - fellowship.day;
        if (passed == 0 && fellowship.day != 0) return;
        // The clock of the computer can go back.
        if (passed < 0) fellowship.freeDay = Math.min(fellowship.freeDay, day);
        fellowship.day = day;
        if (fellowship.clan != null) new Chases(realm, lord).pass((int) Math.min(passed, Chases.LONGEST));
    }

    /** The time without the player. */
    void rest(int passed) {
        fellowship.askAt -= passed;
    }

    // --- The clans that wait for the player

    /** A town that the player rules has no place in a clan. */
    private boolean isFree(int town) {
        return !realm.lords.get(town).isFallen && !realm.envoys.isRuled(town);
    }

    /** Finds more clans when there are not enough of them. The nearest towns are in them, some in each one. */
    private void look() {
        List<Lord> free = realm.lords.stream().filter(l -> l != lord && isFree(l.id)).toList();
        int wished = free.isEmpty() ? 0 : Math.clamp(free.size() / TOWNS, 1, OFFERS);
        int missing = wished - fellowship.others.size();
        if (missing <= 0) return;
        List<Integer> nearest = free.stream().filter(l -> fellowship.others.stream().noneMatch(c -> c.towns.contains(l.id)))
                .sorted(Comparator.comparingDouble(this::gap)).limit((long) missing * TOWNS).map(l -> l.id).toList();
        for (int first = 0; first < Math.min(missing, nearest.size()); first++) {
            List<Integer> towns = new ArrayList<>();
            for (int i = first; i < nearest.size(); i += missing) towns.add(nearest.get(i));
            Heraldry.Arms arms = arms();
            fellowship.others.add(new Clan(++fellowship.lastClan, arms.name(), arms.banner(), towns));
        }
    }

    private double gap(Lord other) {
        Site home = realm.centre(lord.id);
        Site site = realm.centre(other.id);
        return home == null || site == null ? Double.MAX_VALUE : Math.hypot((double) home.x - site.x, (double) home.y - site.y);
    }

    /** A name that no other clan has. */
    private Heraldry.Arms arms() {
        List<Heraldry.Arms> free = Heraldry.ALL.stream().filter(a -> fellowship.others.stream().noneMatch(c -> c.name.equalsIgnoreCase(a.name()))).toList();
        return free.get(fellowship.luck.nextInt(free.size()));
    }
}
