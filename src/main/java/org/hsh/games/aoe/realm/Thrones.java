package org.hsh.games.aoe.realm;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * The black tower and its throne. Demons guard it while no town holds it. When their lord is defeated and the soldiers of
 * one town stand alone at the tower for some seconds, this town takes the throne, and in the same way another town takes
 * it from the holder. The throne makes its town stronger, slowly up to a limit.
 */
final class Thrones {
    /** Soldiers take the tower and defend it from this distance to its middle. */
    static final double RANGE = 7;
    static final int SECONDS = 20;
    /** The bonus grows by one step after this time, up to the last step. */
    static final int STEP_TICKS = 3000;
    static final int STEPS = 6;
    /** More work and harder hits: at once, and for each step. */
    private static final double BONUS = .04;
    private static final double MORE = .02;
    /** Gold for each second: at once, and for each step. */
    private static final double GOLD = 1;
    private static final double MORE_GOLD = .4;
    /** The player gets gems after this time on the throne, with a chest each third time. The sixth one is royal. */
    static final int PRIZE_TICKS = 3000;
    static final int GEMS = 6;
    private static final int CHEST = 3;
    /** The first demon comes back after a moment, and then one after each of these. */
    private static final int RETURN_TICKS = 300;
    private static final int BOSS_TICKS = 6000;
    /** After the fall of the holder. */
    private static final int SOON = 1800;
    /** The demons are stronger for each age of the player after this one. */
    private static final Age BASE = Age.CASTLES;
    private static final double GROWTH = .1;
    /** A priest gives this health to each demon near it in a second. */
    private static final int CHANT = 4;
    private static final double CHANT_RANGE = 5;
    private static final double[][] POSTS = {{-5, 6}, {5, 6}, {-9, 0}, {9, 0}, {0, -8}};

    /** Who guards the village: a kind and how many of them. */
    private record Guard(Kind kind, int count) {
    }

    private static final List<Guard> GUARDS = List.of(new Guard(Kind.GOREHORN, 3), new Guard(Kind.IMP, 8), new Guard(Kind.EMBERWING, 4), new Guard(Kind.ASH_PRIEST, 2));

    private final Realm realm;
    final Boons boons;
    private final Raids raids;

    Thrones(Realm realm) {
        this.realm = realm;
        boons = new Boons(realm);
        raids = new Raids(realm);
    }

    boolean isHolder(int owner) {
        return realm.throne != null && owner >= 0 && realm.throne.holder == owner;
    }

    /** The black tower and the ruins stand for ever. */
    boolean isTower(int site) {
        return realm.throne != null && realm.throne.site == site;
    }

    /** Nobody builds in the village. */
    boolean isTaken(int x, int y) {
        return realm.throne != null && realm.throne.gap(x + .5, y + .5) < Hollow.RADIUS;
    }

    /** True if this soldier is on the way to the tower or guards it, so its town must not use it for something else. */
    boolean isAway(Unit unit) {
        Throne throne = realm.throne;
        return throne != null && (throne.raid != null && throne.raid.lord == unit.owner && throne.raid.people.contains(unit.id) || throne.holder == unit.owner && throne.garrison.contains(unit.id));
    }

    // --- What the throne gives

    int step() {
        return realm.throne.holder == Realm.WILD ? 0 : Math.min(STEPS, (realm.ticks() - realm.throne.since) / STEP_TICKS);
    }

    /** What the throne adds to the work and the strength of this town, as a part of one. */
    double bonus(Lord lord) {
        return isHolder(lord.id) ? bonus() : 0;
    }

    double bonus() {
        return bonus(step());
    }

    static double bonus(int step) {
        return BONUS + MORE * step;
    }

    /** Gold for each second. */
    double gold() {
        return gold(step());
    }

    static double gold(int step) {
        return GOLD + MORE_GOLD * step;
    }

    // --- Each second

    void advance() {
        Throne throne = realm.throne;
        if (throne == null) return;
        if (throne.holder >= 0 && realm.lords.get(throne.holder).isFallen) release();
        if (throne.holder == Realm.WILD) wild();
        else reign(realm.lords.get(throne.holder));
        contest();
        boons.advance();
        raids.advance();
    }

    private void reign(Lord lord) {
        Throne throne = realm.throne;
        lord.stock[Stuff.GOLD.ordinal()] += gold();
        throne.longest[lord.id] = Math.max(throne.longest[lord.id], realm.ticks() - throne.since);
        if (lord.id == Realm.PLAYER) realm.wards.keepAway();
        if (realm.ticks() < throne.prizeAt) return;
        throne.prizeAt += PRIZE_TICKS;
        throne.prizes++;
        if (lord.id != Realm.PLAYER) return;
        lord.gems += GEMS;
        realm.fortune.show(lord, "The throne gives you a prize", Price.FREE, GEMS);
        if (throne.prizes % CHEST == 0) realm.fortune.open(lord, throne.prizes % (2 * CHEST) == 0, -1, -1);
    }

    // --- The demons

    private List<Unit> demons() {
        return realm.census.units(Realm.WILD).stream().filter(u -> u.kind.isDemon()).toList();
    }

    /** The lord of the tower, or null while it is defeated. */
    Unit boss() {
        return realm.units.get(realm.throne.boss);
    }

    /** All demons of a tower that nobody attacked. */
    void fill() {
        for (Guard guard : GUARDS) for (int i = 0; i < guard.count; i++) raise(guard.kind);
        raise(Kind.GNASH);
    }

    private int health(Kind kind) {
        return (int) Math.round(kind.hp * (1 + GROWTH * Math.max(0, realm.lords.getFirst().age.ordinal() - BASE.ordinal())));
    }

    private void raise(Kind kind) {
        Throne throne = realm.throne;
        double[] post = kind == Kind.GNASH ? new double[]{0, 5} : POSTS[throne.luck.nextInt(POSTS.length)];
        int spread = kind == Kind.GNASH ? 1 : 5;
        int tile = realm.freeTile((int) (throne.x + post[0]) + throne.luck.nextInt(spread) - spread / 2, (int) (throne.y + post[1]) + throne.luck.nextInt(spread) - spread / 2);
        Unit unit = realm.add(Realm.WILD, kind, tile % realm.size + .5, Math.floorDiv(tile, realm.size) + .5);
        unit.most = unit.hp = health(kind);
        if (kind == Kind.GNASH) throne.boss = unit.id;
    }

    /** While no town is there, the demons come out of the ground again, one after the other, and their lord at the end. */
    private void wild() {
        List<Unit> demons = demons();
        Throne throne = realm.throne;
        chant(demons);
        if (throne.boss != 0 && boss() == null) {
            throne.boss = 0;
            throne.bossAt = realm.ticks() + BOSS_TICKS;
        }
        if (realm.ticks() % RETURN_TICKS != 0 || realm.census.near(throne.x, throne.y, Hollow.RADIUS).stream().anyMatch(u -> u.owner >= 0)) return;
        for (Unit unit : demons) if (unit.hp == unit.most) unit.most = unit.hp = health(unit.kind);
        Guard missing = GUARDS.stream().filter(g -> demons.stream().filter(u -> u.kind == g.kind).count() < g.count).findFirst().orElse(null);
        if (missing != null) raise(missing.kind);
        if (throne.boss != 0 || realm.ticks() < throne.bossAt) return;
        raise(Kind.GNASH);
        tell(Notice.Tone.NEWS, Kind.GNASH.label + " is in the black tower again.");
    }

    private void chant(List<Unit> demons) {
        for (Unit priest : demons) {
            if (priest.kind != Kind.ASH_PRIEST) continue;
            for (Unit unit : demons) if (unit.kind != Kind.GNASH && Math.hypot(unit.x - priest.x, unit.y - priest.y) <= CHANT_RANGE) unit.hp = Math.min(unit.maxHp(), unit.hp + CHANT);
        }
    }

    // --- Who takes the tower

    /** The holder keeps the throne as long as somebody of it, or of an ally, stands there. */
    private void contest() {
        Throne throne = realm.throne;
        int[] count = new int[realm.lords.size()];
        boolean isGuarded = false;
        for (Unit unit : realm.census.near(throne.x, throne.y, RANGE)) {
            if (!unit.kind.isSoldier() || unit.kind.isShip() || unit.pet != null) continue;
            if (unit.owner < 0) isGuarded |= unit.kind.isDemon();
            else if (canTake(unit.owner) || unit.owner == throne.holder) count[unit.owner]++;
        }
        int best = 0;
        for (int i = 1; i < count.length; i++) if (count[i] > count[best]) best = i;
        int first = best;
        boolean isBusy = Arrays.stream(count).filter(c -> c > 0).count() > 1 && realm.lords.stream().anyMatch(l -> count[l.id] > 0 && realm.isEnemy(l.id, first));
        boolean isDefended = throne.holder >= 0 && realm.lords.stream().anyMatch(l -> count[l.id] > 0 && (l.id == throne.holder || realm.envoys.standsWith(l.id, throne.holder)));
        boolean isClosed = isGuarded || throne.holder == Realm.WILD && boss() != null || throne.holder >= 0 && !realm.isEnemy(first, throne.holder);
        throne.isContested = isBusy || isDefended && count[first] > 0 && first != throne.holder;
        if (count[first] == 0 || isClosed || isDefended) fall();
        else if (!isBusy) rise(first);
    }

    /** A small town is safe from all attacks, so it cannot have the throne: who sits on it must be able to lose. */
    boolean canTake(int owner) {
        return owner != Realm.PLAYER || !realm.hasShelter || realm.upgrades.town(realm.lords.getFirst()) >= Upgrades.SAFE;
    }

    private void fall() {
        realm.throne.seconds = Math.max(0, realm.throne.seconds - 1);
        if (realm.throne.seconds == 0) realm.throne.taker = Realm.WILD;
    }

    private void rise(int owner) {
        Throne throne = realm.throne;
        if (throne.taker != owner) {
            throne.seconds = Math.max(0, throne.seconds - 2);
            if (throne.seconds > 0) return;
            throne.taker = owner;
            if (throne.holder >= 0) realm.lords.get(throne.holder).tell(Notice.Tone.ALARM, realm.lords.get(owner).name() + " is at your throne.", throne.x, throne.doorY());
        }
        if (++throne.seconds >= SECONDS) take(realm.lords.get(owner));
    }

    private void take(Lord lord) {
        Throne throne = realm.throne;
        int before = throne.holder;
        for (Unit unit : demons()) realm.remove(unit);
        crown(lord.id);
        throne.reigns++;
        if (lord.id == Realm.PLAYER) realm.wards.giveUp();
        for (Lord other : realm.lords) {
            boolean isWinner = other == lord;
            boolean isLoser = other.id == before;
            if (isWinner) other.tell(Notice.Tone.GOOD, "The throne of the black tower is yours. Choose its power.", throne.x, throne.doorY());
            else if (isLoser) other.tell(Notice.Tone.ALARM, lord.name() + " takes your throne.", throne.x, throne.doorY());
            else if (hears(other)) other.tell(Notice.Tone.NEWS, lord.name() + " is on the throne of the black tower.", throne.x, throne.doorY());
        }
        raids.settle(lord);
    }

    private void crown(int owner) {
        Throne throne = realm.throne;
        boons.end();
        raids.home(throne.holder);
        throne.holder = owner;
        throne.since = realm.ticks();
        throne.prizeAt = realm.ticks() + PRIZE_TICKS;
        throne.prizes = 0;
        throne.boon = null;
        throne.boonAt = 0;
        throne.taker = Realm.WILD;
        throne.seconds = 0;
        throne.isContested = false;
        throne.boss = 0;
    }

    /** The town of the holder fell, so the demons take their tower again. */
    private void release() {
        crown(Realm.WILD);
        realm.throne.bossAt = realm.ticks() + SOON;
        tell(Notice.Tone.NEWS, "The throne of the black tower is empty. The demons come back.");
    }

    /** The player always knows who is on the throne. The others hear it if they live near the tower. */
    boolean hears(Lord lord) {
        if (lord.isFallen) return false;
        Site home = realm.centre(lord.id);
        return lord.id == Realm.PLAYER || home != null && realm.throne.gap(home.centreX(), home.centreY()) <= Raids.REACH;
    }

    private void tell(Notice.Tone tone, String text) {
        for (Lord lord : realm.lords) if (hears(lord)) lord.tell(tone, text, realm.throne.x, realm.throne.doorY());
    }

    // --- Orders

    /** Who attacks the tower goes to its door and fights everybody who stands there. */
    Order.March march(List<Integer> units) {
        return new Order.March(units, realm.throne.x, realm.throne.doorY());
    }

    Reply execute(Lord lord, Order.Reign order) {
        if (!isHolder(lord.id)) return Reply.no("You are not on the throne.");
        return switch (order) {
            case Order.ChooseBoon o -> choose(o.boon());
            case Order.UseBoon o -> boons.use(lord);
        };
    }

    private Reply choose(Boon boon) {
        if (realm.throne.boon != null) return Reply.no("You have a power of the tower already.");
        realm.throne.boon = Objects.requireNonNull(boon);
        return Reply.OK;
    }
}
