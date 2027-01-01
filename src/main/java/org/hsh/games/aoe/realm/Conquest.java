package org.hsh.games.aoe.realm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * The rules for the towns that the player conquers. A great battle takes resistance from a town, and at 0 the player rules
 * it or takes its loot. {@link Envoys#isRuled} is the only sign on the map: everything else asks it. Only the player rules
 * towns, and all chance here is his, so the rivals stay as they are until the first conquest.
 */
final class Conquest {
    /** The level of the town center for each town that the player can rule. */
    private static final int[] LEVELS = {19, 22, 25, 28, 30, 32};
    /** What a town sends in one minute. A hero adds this part for each level. */
    private static final Price GIFTS = new Price(40, 30, 30, 10);
    static final double PER_LEVEL = .02;
    /** The loot of a broken town, compared with a fair battle. */
    private static final double PLUNDER = 3.2;
    /** Between two attacks, and the time for an answer. */
    static final int CALM = 12_000;
    static final int ANSWER = 3000;
    /** The guard alone wins with this chance in percent. A hero adds 1 for each level. */
    static final int GUARD = 50;
    /** One of the nearest enemies attacks. */
    private static final int NEAREST = 3;
    /** A town that got free does not forget who ruled it. */
    private static final double ANGER = 30;

    private final Realm realm;
    private final Lord lord;
    private final Dominion dominion;

    Conquest(Realm realm, Lord lord) {
        this.realm = realm;
        this.lord = lord;
        this.dominion = lord.host.dominion;
    }

    private String name(int town) {
        return realm.lords.get(town).name();
    }

    private void tell(Notice.Tone tone, String text, int town) {
        Site centre = realm.centre(town);
        lord.tell(tone, text, centre == null ? -1 : centre.centreX(), centre == null ? -1 : centre.centreY());
    }

    private void fate(Fate.Verdict verdict, int town, int war) {
        dominion.fate = new Fate(dominion.fate == null ? 1 : dominion.fate.number() + 1, verdict, town, war);
    }

    // --- Time

    /** One time each second. During a battle of the player nobody attacks and nobody rebels. */
    void check() {
        loseFallenTowns();
        growResistance();
        for (Stuff stuff : Stuff.values()) lord.stock[stuff.ordinal()] += perSecond(stuff);
        if (lord.host.war != null || dominion.fiefs.isEmpty()) return;
        dominion.fiefs.forEach(f -> f.pass(Realm.TICKS_PER_SECOND));
        if (dominion.assault == null) begin();
        else await(dominion.assault);
    }

    private void loseFallenTowns() {
        for (Fief fief : List.copyOf(dominion.fiefs)) {
            if (realm.lords.get(fief.town).isFallen) lose(fief, name(fief.town) + " has fallen. You do not rule it any more.", 0);
        }
    }

    private void growResistance() {
        dominion.resolves.values().forEach(r -> r.pass(Realm.TICKS_PER_SECOND));
        // Who comes into the clan of the player has nothing to fear any more.
        dominion.resolves.entrySet().removeIf(e -> e.getValue().left >= Resolve.MOST || realm.lords.get(e.getKey()).isFallen || isInClan(e.getKey()));
    }

    /** What all ruled towns send in one second. Nothing comes while a battle waits, so nobody leaves one open for this. */
    double perSecond(Stuff stuff) {
        War war = lord.host.war;
        if (war != null && (!war.isFight() || war.pace == 0)) return 0;
        return dominion.fiefs.stream().mapToDouble(f -> GIFTS.of(stuff) * bonus(f.hero)).sum() / 60;
    }

    private double bonus(Champion hero) {
        return hero == null ? 1 : 1 + PER_LEVEL * lord.hero(hero).level;
    }

    /** What a town sends in one minute with this hero, or without one. */
    List<Integer> gifts(Champion hero) {
        List<Integer> gifts = new ArrayList<>();
        for (Stuff stuff : Stuff.values()) gifts.add((int) Math.round(GIFTS.of(stuff) * bonus(hero)));
        return gifts;
    }

    // --- Attacks

    private void begin() {
        dominion.calm -= Realm.TICKS_PER_SECOND;
        Fief rebel = dominion.fiefs.stream().filter(f -> f.unrest >= Fief.MOST_UNREST).findFirst().orElse(null);
        if (rebel != null) {
            dominion.assault = new Assault(rebel.town, rebel.town, null, ANSWER);
            tell(Notice.Tone.ALARM, name(rebel.town) + " rebels.", rebel.town);
        } else if (dominion.calm <= 0) attack();
    }

    /** One of the enemies near a ruled town. Without an enemy somebody comes from the wild. */
    private void attack() {
        Random luck = lord.luck(realm.ticks());
        int town = dominion.fiefs.get(luck.nextInt(dominion.fiefs.size())).town;
        List<Lord> foes = nearestFoes(town);
        dominion.assault = foes.isEmpty()
                ? new Assault(town, Campaigns.WILD, Menace.values()[luck.nextInt(Menace.values().length)], ANSWER)
                : new Assault(town, foes.get(luck.nextInt(foes.size())).id, null, ANSWER);
        tell(Notice.Tone.ALARM, foe(dominion.assault) + " will attack " + name(town) + ".", town);
    }

    private List<Lord> nearestFoes(int town) {
        Site home = realm.centre(town);
        return realm.lords.stream().filter(l -> l.id != town && canAttack(l) && World.knows(realm, lord, l) && realm.centre(l.id) != null)
                .sorted(Comparator.comparingDouble(l -> way(realm.centre(l.id), home))).limit(NEAREST).toList();
    }

    private static double way(Site from, Site to) {
        return Math.hypot(from.centreX() - to.centreX(), from.centreY() - to.centreY());
    }

    /** A town that gave up attacks nobody. */
    private boolean canAttack(Lord foe) {
        return !foe.isFallen && realm.isEnemy(lord.id, foe.id) && dominion.resistance(foe.id) > 0;
    }

    String foe(Assault assault) {
        return assault.menace == null ? name(assault.foe) : assault.menace.label;
    }

    /** "The Trolls of the North" are "the Trolls of the North" in the middle of a text. */
    private String inText(Assault assault) {
        String name = foe(assault);
        return name.startsWith("The ") ? "the" + name.substring(3) : name;
    }

    private void await(Assault assault) {
        boolean isOver = !assault.isRebellion() && assault.menace == null && !canAttack(realm.lords.get(assault.foe));
        if (isOver) {
            lord.tell(Notice.Tone.GOOD, name(assault.town) + " is safe from " + inText(assault) + " again.", -1, -1);
            rest();
            return;
        }
        assault.left -= Realm.TICKS_PER_SECOND;
        if (assault.left <= 0) fightAlone(assault);
    }

    /** The next attack comes after a full pause. */
    private void rest() {
        dominion.assault = null;
        dominion.calm = CALM;
    }

    /** The chance of the hero and the guard in percent. */
    int chance(Fief fief) {
        return GUARD + (fief.hero == null ? 0 : lord.hero(fief.hero).level);
    }

    private void fightAlone(Assault assault) {
        Fief fief = dominion.fief(assault.town);
        boolean isWon = lord.luck(realm.ticks()).nextInt(100) < chance(fief);
        settle(fief, assault, isWon, 0);
    }

    private void settle(Fief fief, Assault assault, boolean isWon, int war) {
        if (!isWon) {
            lose(fief, name(fief.town) + " is free again. You do not rule it any more.", war);
            return;
        }
        fief.calm();
        fief.held++;
        String guard = fief.hero == null ? "The guard holds " : fief.hero.label + " holds ";
        String holds = war == 0 ? guard : "You hold ";
        String against = assault.isRebellion() ? "." : " against " + inText(assault) + ".";
        tell(Notice.Tone.GOOD, holds + name(fief.town) + against, fief.town);
        fate(Fate.Verdict.HELD, fief.town, war);
        rest();
    }

    /** The town is an enemy again, and nobody else rules it. */
    private void lose(Fief fief, String text, int war) {
        tell(Notice.Tone.ALARM, text, fief.town);
        part(fief, Pact.WAR);
        realm.bond(lord.id, fief.town).trust(fief.town, -ANGER);
        fate(Fate.Verdict.LOST, fief.town, war);
    }

    /** Ends the rule. The hero comes home. */
    private void part(Fief fief, Pact pact) {
        new Governors(realm, lord).callBack(fief);
        dominion.fiefs.remove(fief);
        for (Fief other : dominion.fiefs) join(other.town, fief.town, Pact.WAR);
        join(lord.id, fief.town, pact);
        if (dominion.assault != null && dominion.assault.town == fief.town) rest();
    }

    private void join(int one, int two, Pact pact) {
        Bond bond = realm.bond(one, two);
        bond.pact = pact;
        bond.until = pact == Pact.TRUCE ? realm.ticks() + Envoys.TRUCE_TICKS : 0;
        bond.isEnding = false;
        bond.proposal = null;
        bond.refusal = null;
    }

    // --- Battles

    boolean isDefence(War war) {
        return dominion.assault != null && dominion.assault.war == war.number;
    }

    /** What a battle changes for its towns. {@code isGreat} is false for a small army. */
    void judge(War war, boolean isGreat) {
        boolean isWon = war.winner == 0;
        if (isDefence(war)) {
            settle(dominion.fief(dominion.assault.town), dominion.assault, isWon, war.number);
            return;
        }
        if (war.menace != null || war.number <= dominion.strangers || dominion.fief(war.owner) != null) return;
        Resolve resolve = dominion.resolves.computeIfAbsent(war.owner, id -> new Resolve());
        resolve.fought(isWon && isGreat ? war.odds.breach : 0);
        if (!isWon) return;
        boolean isBroken = resolve.left == 0;
        Fate.Verdict change = isBroken ? Fate.Verdict.BROKEN : Fate.Verdict.WEAKER;
        fate(isGreat ? change : Fate.Verdict.FIRM, war.owner, war.number);
        if (isBroken) tell(Notice.Tone.GOOD, name(war.owner) + " gives up.", war.owner);
    }

    // --- Orders

    Reply execute(Order.Rule order) {
        return switch (order) {
            case Order.Conquer o -> conquer(o.town());
            case Order.Plunder o -> plunder(o.town());
            case Order.Release o -> release(o.town());
            case Order.Govern o -> new Governors(realm, lord).govern(dominion.fief(o.town()), o.hero());
            case Order.Defend o -> defend(o.isBattle());
        };
    }

    /** Towns that a town center of this level can rule. */
    static int most(int level) {
        int most = 0;
        for (int need : LEVELS) if (level >= need) most++;
        return most;
    }

    int most() {
        return most(realm.upgrades.town(lord));
    }

    /** The level for one more town, or 0. */
    int next() {
        int most = most();
        return most < LEVELS.length ? LEVELS[most] : 0;
    }

    private boolean isInClan(int town) {
        return realm.bond(lord.id, town).isClan;
    }

    /** Null if the player can decide about this town now. */
    private String obstacle(int town) {
        if (town <= Realm.PLAYER || town >= realm.lords.size()) return "There is no such town.";
        if (dominion.fief(town) != null) return "You rule " + name(town) + " already.";
        if (isInClan(town)) return name(town) + " is in your clan.";
        return dominion.resistance(town) == 0 ? null : name(town) + " still resists.";
    }

    private Reply conquer(int town) {
        String obstacle = obstacle(town);
        if (obstacle != null) return Reply.no(obstacle);
        int most = most();
        if (dominion.fiefs.size() >= most) {
            String more = next() == 0 ? "" : " One more at level " + next() + ".";
            return Reply.no("Your town can rule only " + most + (most == 1 ? " town." : " towns.") + more);
        }
        if (dominion.fiefs.isEmpty()) dominion.calm = CALM;
        // The towns of one ruler have peace with each other too.
        for (Fief other : dominion.fiefs) join(other.town, town, Pact.RULED);
        join(lord.id, town, Pact.RULED);
        dominion.resolves.remove(town);
        dominion.fiefs.add(new Fief(town));
        tell(Notice.Tone.GOOD, "You rule " + name(town) + " now.", town);
        fate(Fate.Verdict.RULED, town, 0);
        return Reply.OK;
    }

    Price loot() {
        return Merchant.scaled(lord, Campaigns.LOOT).scaled(PLUNDER);
    }

    private Reply plunder(int town) {
        String obstacle = obstacle(town);
        if (obstacle != null) return Reply.no(obstacle);
        dominion.resolves.remove(town);
        lord.refund(loot());
        return Reply.OK;
    }

    private Reply release(int town) {
        Fief fief = dominion.fief(town);
        if (fief == null) return Reply.no("You do not rule this town.");
        if (lord.host.war != null && isDefence(lord.host.war)) return Reply.no("Your battalions are in a war.");
        part(fief, Pact.TRUCE);
        tell(Notice.Tone.NEWS, name(town) + " is free, and you have a truce.", town);
        return Reply.OK;
    }

    private Reply defend(boolean isBattle) {
        Assault assault = dominion.assault;
        if (assault == null) return Reply.no("Nobody attacks your towns.");
        if (isBattle) return new Campaigns(realm, lord).defend(assault);
        if (lord.host.war != null) return Reply.no("Your battalions are in a war.");
        fightAlone(assault);
        return Reply.OK;
    }

    /** The town of the player goes to another land. The other towns stay, and the governors come with him. */
    void leave() {
        Dominion after = new Dominion();
        after.strangers = lord.host.wars;
        if (!dominion.fiefs.isEmpty()) lord.tell(Notice.Tone.NEWS, "The towns that you ruled stay behind. Their governors are home.", -1, -1);
        Governors governors = new Governors(realm, lord);
        dominion.fiefs.forEach(governors::callBack);
        lord.host.dominion = after;
    }
}
