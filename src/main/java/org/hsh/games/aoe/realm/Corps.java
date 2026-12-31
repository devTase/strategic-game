package org.hsh.games.aoe.realm;

import java.io.Serializable;

/** One battalion in a battle. Its middle walks to a goal, and its blocks follow and fight. */
final class Corps implements Serializable {
    private static final long serialVersionUID = 1;

    /** What the soldiers and their hero can do more than plain ones. {@code zeal} makes the feat of the hero longer or harder. */
    record Skill(double hit, double guard, double pace, double heart, double zeal) implements Serializable {
    }

    final int id;
    /** 0 for the town that asked for the war, 1 for its enemy. */
    final int side;
    /** The number of the {@link Battalion}, or 0 for an enemy. */
    final int battalion;
    final Arm arm;
    final Kind kind;
    /** A hero of the player, or null. {@code hasLeader} is true for a leader of the enemy too. */
    final Champion hero;
    final Skill skill;
    final int start;
    Will will = Will.AUTO;
    Formation formation = Formation.LINE;
    /** The number of the battalion that it attacks, or -1. */
    int prey = -1;
    double x;
    double y;
    double heading;
    double goalX;
    double goalY;
    /** The feat is ready from this tick on, and it was useful since the other one, or 0. */
    int featAt;
    int wishAt;
    int hasteUntil;
    int wardUntil;
    int furyUntil;
    int boundUntil;
    /** The last feat, for the page. */
    int featNumber;
    /** The page and the orders need these sums of its blocks. They are new in each tick. */
    int blocks;
    double men;
    double standing;
    double middleX;
    double middleY;
    private transient double sumX;
    private transient double sumY;
    int fighting;

    Corps(int id, int side, int battalion, Arm arm, Kind kind, Champion hero, Skill skill, int start) {
        this.id = id;
        this.side = side;
        this.battalion = battalion;
        this.arm = arm;
        this.kind = kind;
        this.hero = hero;
        this.skill = skill;
        this.start = start;
    }

    boolean isStanding() {
        return standing > 0;
    }

    void place(double toX, double toY) {
        x = goalX = middleX = toX;
        y = goalY = middleY = toY;
    }

    void clear() {
        men = standing = sumX = sumY = 0;
        blocks = fighting = 0;
    }

    /** One more block that stands. */
    void count(Block block) {
        standing += block.men;
        blocks++;
        if (block.posture == Posture.FIGHT) fighting++;
        sumX += block.x;
        sumY += block.y;
    }

    /** The middle of the blocks that stand. It stays when nobody stands. */
    void middle() {
        if (blocks == 0) return;
        middleX = sumX / blocks;
        middleY = sumY / blocks;
    }

    void go(double toX, double toY) {
        will = Will.GO;
        prey = -1;
        goalX = toX;
        goalY = toY;
    }

    void stop(Will wish) {
        will = wish;
        prey = -1;
        goalX = x = middleX;
        goalY = y = middleY;
    }

    void storm(int target) {
        will = Will.STORM;
        prey = target;
    }

    double gap(Corps other) {
        return Math.hypot(middleX - other.middleX, middleY - other.middleY);
    }
}
