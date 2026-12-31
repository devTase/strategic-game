package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

/**
 * The wars of the player: who can be the enemy, how a battle begins, and what a town gets after it. A war has its own
 * place and its own soldiers. It changes nothing in the other town, so the rivals stay as they are.
 */
final class Campaigns {
    /** The number of the wild as an enemy. */
    static final int WILD = -1;
    /** A great enemy waits so long, and the next one comes after a win or if nobody goes. */
    private static final int STAY = 18_000;
    private static final int REST_WON = 3000;
    private static final int REST = 6000;
    private static final Price LOOT = new Price(900, 500, 700, 200);
    private static final double GOLDHAND = 1.2;
    /** A small army fights a small enemy, and the prize is smaller too. Only a large part brings chests and laurels. */
    private static final double GREAT_PART = .3;
    /** Who holds the field brings a part of the fallen home. */
    private static final double WOUNDED = .35;
    private static final double HEALED = .25;
    private static final double RETREAT = .1;
    /** Two times the lesson of a duel. */
    private static final int LESSON = 100;
    /** The two rows of an army, and the place between two battalions. */
    private static final double FRONT = 420;
    private static final double SECOND = 310;
    private static final double GAP = 215;

    private final Realm realm;
    private final Lord lord;
    private final Host host;

    Campaigns(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
        this.host = lord.host;
    }

    /** One time each second: recruits come, and great enemies come and go. */
    void check() {
        Recruits muster = new Recruits(realm, lord);
        if (!muster.isOpen()) return;
        muster.pass(Realm.TICKS_PER_SECOND);
        host.rests.replaceAll((foe, left) -> left - Realm.TICKS_PER_SECOND);
        host.rests.values().removeIf(left -> left <= 0);
        if (host.war != null || (host.menaceLeft -= Realm.TICKS_PER_SECOND) > 0) return;
        if (host.menace != null) {
            host.menace = null;
            host.menaceLeft = REST;
            return;
        }
        host.menace = host.lastMenace = host.lastMenace.next();
        host.menaceLeft = STAY;
        lord.tell(Notice.Tone.NEWS, host.menace.label + " offers you a battle.", -1, -1);
    }

    /** Each tick, as many times as the player wants. */
    void advance() {
        War war = host.war;
        for (int i = 0; i < war.pace && war.isBegun && !war.isPaid; i++) {
            new Warfare(war).advance();
            if (war.winner >= 0 && war.tick >= war.closesAt) finish(war);
        }
    }

    // --- The enemy

    /** Null if a war against this town is possible. */
    String obstacle(int foe) {
        if (foe == WILD) return host.menace == null ? "No great enemy is in the land now." : null;
        if (foe < 0 || foe >= realm.lords.size() || foe == lord.id || !World.knows(realm, lord, realm.lords.get(foe))) return "You do not know this town.";
        if (realm.lords.get(foe).isFallen) return "This town has fallen.";
        if (host.rests.containsKey(foe)) return "This town needs time for a new army.";
        return realm.isEnemy(lord.id, foe) ? null : "You have peace with this town.";
    }

    /** The ticks until this town has a new army. */
    int rest(int foe) {
        return host.rests.getOrDefault(foe, 0);
    }

    List<Battalion> ready() {
        return host.battalions.stream().filter(b -> b.ready() >= War.LEAST / 2).toList();
    }

    /** The battalions of the enemy. They stay the same until the next war, so the player can prepare. */
    List<Arm> arms(int foe) {
        int count = Math.max(1, ready().size());
        if (foe == WILD) return host.menace.arms.subList(0, count);
        Random luck = new Random(7919L * (foe + 1) + 104_729L * host.wars);
        List<Arm> arms = new ArrayList<>(List.of(favourite(realm.lords.get(foe).folk)));
        while (arms.size() < count) {
            Arm arm = Arm.values()[luck.nextInt(Arm.values().length)];
            if (arms.stream().filter(a -> a == arm).count() < 2) arms.add(arm);
        }
        return arms;
    }

    private static Arm favourite(Folk folk) {
        return switch (folk) {
            case HEARTH -> Arm.SPEARS;
            case NORTH, STONE -> Arm.FOOT;
            case LION, SAND -> Arm.RIDERS;
            case WOOD -> Arm.ARCHERS;
        };
    }

    int soldiers(int foe, Odds odds) {
        double crowd = foe == WILD ? host.menace.crowd : 1;
        return (int) Math.round(ready().stream().mapToInt(Battalion::ready).sum() * odds.men * crowd / 10) * 10;
    }

    // --- The start

    Reply declare(int foe, Odds odds) {
        Recruits muster = new Recruits(realm, lord);
        if (!muster.isOpen()) return Reply.no("Your town center needs level " + Recruits.FIRST + ".");
        if (host.war != null) return Reply.no("Your battalions are in a war already.");
        String obstacle = obstacle(foe);
        if (obstacle != null) return Reply.no(obstacle);
        if (ready().isEmpty()) return Reply.no("Raise a battalion first.");
        for (Battalion battalion : ready()) {
            Hero hero = battalion.hero == null ? null : lord.hero(battalion.hero);
            if (hero != null && hero.unit == Hero.AWAY) return Reply.no(hero.champion.label + " is away. Choose another hero.");
        }
        start(foe, odds, Recruits.most(muster.level()));
        return Reply.OK;
    }

    private void start(int foe, Odds odds, int most) {
        Menace menace = foe == WILD ? host.menace : null;
        List<Arm> arms = arms(foe);
        int number = ++host.wars;
        long seed = 31L * realm.ticks() + 7919L * number + 13L * foe;
        War war = new War(number, menace == null ? realm.lords.get(foe).name() : menace.label, foe, menace, odds, most, seed);
        muster(war, foe, soldiers(foe, odds), arms);
        place(war, 0);
        place(war, 1);
        new Warfare(war).count();
        host.war = war;
    }

    /** The battalions of the player, and then the ones of the enemy. */
    private void muster(War war, int foe, int enemies, List<Arm> arms) {
        Skills skills = new Skills(realm, lord);
        for (Battalion b : ready()) {
            Kind kind = b.arm.kind(lord.folk);
            add(war, new Corps(war.corps.size(), 0, b.id, b.arm, kind, b.hero, skills.own(b, kind, war), b.ready()));
        }
        for (Arm arm : arms) {
            Kind kind = war.menace == null ? arm.kind(realm.lords.get(foe).folk) : war.menace.kind(arm);
            add(war, new Corps(war.corps.size(), 1, 0, arm, kind, null, skills.enemy(war), enemies / arms.size()));
        }
    }

    private static void add(War war, Corps corps) {
        war.corps.add(corps);
        corps.heading = corps.side == 0 ? 0 : Math.PI;
        int count = Math.max(1, (int) Math.round((double) corps.start / war.men));
        for (int i = 0; i < count; i++) {
            int men = (int) ((long) corps.start * (i + 1) / count - (long) corps.start * i / count);
            Block block = new Block(war.blocks.size(), corps.id, men);
            block.slot = i;
            block.heading = corps.heading;
            war.blocks.add(block);
        }
    }

    /** Riders stand at the two ends of the first row. Who shoots stands behind it. */
    private static void place(War war, int side) {
        for (boolean isRanged : new boolean[]{false, true}) {
            List<Corps> row = new ArrayList<>(war.corps.stream().filter(c -> c.side == side && c.arm.isRanged() == isRanged).sorted(Comparator.comparing(c -> c.arm != Arm.RIDERS)).toList());
            if (row.size() > 2 && row.get(1).arm == Arm.RIDERS) row.add(row.remove(1));
            for (int i = 0; i < row.size(); i++) {
                double x = isRanged ? SECOND : FRONT;
                set(war, row.get(i), side == 0 ? x : Field.WIDE - x, Field.HIGH / 2 + (i - (row.size() - 1) / 2.0) * GAP);
            }
        }
    }

    /** Puts a battalion and all its blocks at a place. */
    static void set(War war, Corps corps, double x, double y) {
        corps.place(x, y);
        List<Block> blocks = war.blocks.stream().filter(b -> b.corps == corps.id).toList();
        corps.blocks = blocks.size();
        Warfare warfare = new Warfare(war);
        for (Block block : blocks) {
            double[] place = warfare.place(corps, block);
            block.x = place[0];
            block.y = place[1];
        }
    }

    // --- The end

    /** Everybody who can still walk goes home. Who is in a fight pays for it. */
    void retreat(War war) {
        for (Block block : war.blocks) if (war.corps(block).side == 0 && block.posture == Posture.FIGHT) block.men *= 1 - RETREAT;
        war.isRetreat = true;
        new Warfare(war).finish(1);
    }

    void finish(War war) {
        boolean isWon = war.winner == 0;
        new Warfare(war).count();
        war.isPaid = true;
        for (Corps corps : war.corps) if (corps.side == 1) war.beaten += fallen(corps);
        for (Corps corps : war.corps) if (corps.side == 0) bury(war, corps, fallen(corps), isWon);
        if (isWon) win(war);
        else host.lost++;
    }

    private static int fallen(Corps corps) {
        return corps.start - (int) Math.round(corps.men);
    }

    private void bury(War war, Corps corps, int fallen, boolean isWon) {
        Hero hero = corps.hero == null ? null : lord.hero(corps.hero);
        double part = (isWon ? WOUNDED : 0) + (hero != null && hero.champion.talent == Talent.HEALER ? HEALED : 0);
        int saved = (int) (fallen * part);
        war.fallen += fallen - saved;
        war.saved += saved;
        Battalion battalion = host.battalion(corps.battalion);
        if (battalion != null) battalion.lose(fallen - saved);
        // Without a win a hero learns only from the enemies who fell, so nobody gets a lesson for a retreat at once.
        double lesson = isWon ? 1 : (double) war.beaten / war.start(1);
        if (hero != null) learn(hero, (int) (LESSON * lord.age.ordinal() * part(war.start(0)) * war.odds.loot * lesson));
    }

    private void learn(Hero hero, int lesson) {
        int before = hero.hp();
        if (!hero.learn(lesson)) return;
        Unit unit = realm.units.get(hero.unit);
        if (unit != null) unit.hp += hero.hp() - before;
        lord.tell(Notice.Tone.GOOD, hero.champion.label + " is now level " + hero.level + ".", -1, -1);
    }

    private void win(War war) {
        double part = part(war.start(0));
        boolean isGolden = war.corps.stream().anyMatch(c -> c.hero != null && c.hero.talent == Talent.GOLDHAND);
        war.loot = loot(war.odds, part).scaled(isGolden ? GOLDHAND : 1);
        war.gems = gems(war.odds, part);
        war.chests = great(war.odds.chests, part);
        war.royals = great(war.odds.royals, part);
        host.won++;
        host.laurels += great(war.odds.laurels, part);
        lord.did(Duty.WAR, great(1, part));
        promote(war);
        lord.refund(war.loot);
        lord.gems += war.gems;
        host.add(new Triumph(war.number, war.foe, war.owner, war.odds, war.start(0), war.start(1), war.fallen, war.tick / 600));
        rest(war);
    }

    /** Who lost needs time for a new army. */
    private void rest(War war) {
        if (war.menace == null) {
            host.rests.put(war.owner, REST_WON);
            return;
        }
        host.menace = null;
        host.menaceLeft = REST_WON;
    }

    private void promote(War war) {
        int best = Glory.of(host.laurels).ordinal();
        for (int i = host.glory + 1; i <= best; i++) {
            war.gems += Glory.values()[i].gems;
            war.royals++;
            war.isNewGlory = true;
        }
        host.glory = Math.max(host.glory, best);
    }

    /** The part of the largest army that the town can have. */
    double part(int soldiers) {
        int level = new Recruits(realm, lord).level();
        return Math.clamp((double) soldiers / ((long) Recruits.most(level) * Recruits.slots(level)), 0, 1);
    }

    Price loot(Odds odds, double part) {
        return Merchant.scaled(lord, LOOT).scaled(odds.loot * part);
    }

    static int gems(Odds odds, double part) {
        return (int) Math.round(odds.gems * part);
    }

    /** What only a great battle gives. */
    static int great(int number, double part) {
        return part < GREAT_PART ? 0 : number;
    }

    /** The town leaves the field. A battle that goes on ends with a retreat, and one that did not begin costs nothing. */
    Reply leave() {
        War war = host.war;
        if (war == null) return Reply.no("Your battalions are at home.");
        if (war.isFight()) {
            retreat(war);
            return Reply.OK;
        }
        if (war.isBegun && !war.isPaid) finish(war);
        host.war = null;
        // The chests have the chance of the player, so they do not change the game of the others.
        Fortune fortune = new Fortune(realm, lord.luck(realm.ticks()));
        IntStream.range(0, war.chests).forEach(i -> fortune.open(lord, false, -1, -1));
        IntStream.range(0, war.royals).forEach(i -> fortune.open(lord, true, -1, -1));
        return Reply.OK;
    }
}
